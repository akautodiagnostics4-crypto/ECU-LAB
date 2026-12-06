package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class BtDeviceItem(
    val name: String,
    val address: String,
    val isPaired: Boolean,
    val isHc05Candidate: Boolean,
    val rssi: Int? = null
)

sealed class BtConnectionState {
    object Disconnected : BtConnectionState()
    data class Scanning(val foundCount: Int) : BtConnectionState()
    data class Pairing(val deviceName: String, val address: String) : BtConnectionState()
    data class Connecting(val deviceName: String, val address: String) : BtConnectionState()
    data class Connected(val deviceName: String, val address: String) : BtConnectionState()
    data class Error(val message: String) : BtConnectionState()
}

enum class SerialPacketMode(val label: String, val description: String) {
    ArduinoColonCommands(
        label = "Arduino Colon Protocol (Default)",
        description = "VEH:<id> | START | STOP | CAM:1 | CAMINV:0 | RPM:700 | FRP:350 | APP:0 | ECT:85 | VSS:40"
    ),
    KeyValueCommands(
        label = "Legacy Key=Value Commands",
        description = "START\\n | STOP\\n | RPM=800\\n | RAIL=450\\n | ECT=80\\n"
    ),
    Extended11Field(
        label = "Extended 11-Ch CSV Frame",
        description = "\$PROFILE,RPM,FRP,ECT,VSS,APP,CAM,CAMINV,INJ,RUN"
    ),
    Standard6Field(
        label = "Standard 6-Ch CSV Frame",
        description = "\$PROFILE,RPM,ACCEL,FRP,ECT,RUN"
    )
}

/**
 * Bluetooth Connection Manager for AK ECU STIMULATOR.
 * Implements 9600-baud Arduino Uno / HC-05 colon-delimited protocol with 60ms slider throttling,
 * auto-sync support, and live RX acknowledgment tracking.
 */
class Hc05BluetoothController(private val context: Context) {

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val BT_PREFS = "ak_ecu_bt_prefs"
        private const val KEY_LAST_BT_ADDR = "last_bt_address"
        private const val KEY_LAST_BT_NAME = "last_bt_name"
        const val SLIDER_THROTTLE_MS = 60L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val btPrefs = context.getSharedPreferences(BT_PREFS, Context.MODE_PRIVATE)
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private var activeSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var readerJob: Job? = null
    private var lastConnectedDevice: BtDeviceItem? = null
    private var receiverRegistered = false
    private var autoConnectAttempted = false
    @Volatile
    private var demoSimulationEnabled = false
    private val logLock = Any()

    private val lastChannelTxTimeMs = ConcurrentHashMap<String, Long>()
    private val pendingChannelFlushJobs = ConcurrentHashMap<String, Job>()

    private val _connectionState = MutableStateFlow<BtConnectionState>(BtConnectionState.Disconnected)
    val connectionState: StateFlow<BtConnectionState> = _connectionState.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BtDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BtDeviceItem>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BtDeviceItem>>(emptyList())
    val discoveredDevices: StateFlow<List<BtDeviceItem>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _autoReconnect = MutableStateFlow(true)
    val autoReconnect: StateFlow<Boolean> = _autoReconnect.asStateFlow()

    private val _packetMode = MutableStateFlow(SerialPacketMode.ArduinoColonCommands)
    val packetMode: StateFlow<SerialPacketMode> = _packetMode.asStateFlow()

    private val _txLog = MutableStateFlow<List<String>>(emptyList())
    val txLog: StateFlow<List<String>> = _txLog.asStateFlow()

    private val _packetsSentCount = MutableStateFlow(0)
    val packetsSentCount: StateFlow<Int> = _packetsSentCount.asStateFlow()

    private val _packetsReceivedCount = MutableStateFlow(0)
    val packetsReceivedCount: StateFlow<Int> = _packetsReceivedCount.asStateFlow()

    private val _lastArduinoAck = MutableStateFlow<String?>(null)
    val lastArduinoAck: StateFlow<String?> = _lastArduinoAck.asStateFlow()

    private val btBroadcastReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    if (device != null && hasBluetoothPermissions()) {
                        val rawName = device.name ?: ""
                        val isTarget = isTargetBtDevice(rawName)
                        val displayName = sanitizeDisplayName(rawName, device.address)
                        val isBonded = device.bondState == BluetoothDevice.BOND_BONDED
                        val item = BtDeviceItem(
                            name = displayName,
                            address = device.address,
                            isPaired = isBonded,
                            isHc05Candidate = isTarget,
                            rssi = if (rssi != Short.MIN_VALUE.toInt()) rssi else null
                        )
                        if (isBonded) {
                            refreshPairedDevices()
                        } else {
                            val current = _discoveredDevices.value.toMutableList()
                            val existingIndex = current.indexOfFirst { it.address == item.address }
                            if (existingIndex >= 0) {
                                current[existingIndex] = item
                            } else {
                                current.add(item)
                            }
                            _discoveredDevices.value = current.sortedByDescending { it.isHc05Candidate }
                            if (_connectionState.value is BtConnectionState.Scanning) {
                                _connectionState.value = BtConnectionState.Scanning(_discoveredDevices.value.size)
                            }
                        }
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                    if (_connectionState.value !is BtConnectionState.Connected) {
                        _connectionState.value = BtConnectionState.Scanning(_discoveredDevices.value.size)
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                    if (_connectionState.value is BtConnectionState.Scanning) {
                        _connectionState.value = BtConnectionState.Disconnected
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                    if (device != null && hasBluetoothPermissions()) {
                        val rawName = device.name ?: ""
                        val displayName = sanitizeDisplayName(rawName, device.address)
                        when (bondState) {
                            BluetoothDevice.BOND_BONDING -> {
                                _connectionState.value = BtConnectionState.Pairing(displayName, device.address)
                            }
                            BluetoothDevice.BOND_BONDED -> {
                                refreshPairedDevices()
                                _discoveredDevices.value = _discoveredDevices.value.filterNot { it.address == device.address }
                                connectToDevice(
                                    BtDeviceItem(
                                        name = displayName,
                                        address = device.address,
                                        isPaired = true,
                                        isHc05Candidate = isTargetBtDevice(rawName)
                                    )
                                )
                            }
                            BluetoothDevice.BOND_NONE -> {
                                if (_connectionState.value is BtConnectionState.Pairing) {
                                    _connectionState.value = BtConnectionState.Error("Pairing canceled or rejected for $displayName")
                                }
                            }
                        }
                    }
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val current = _connectionState.value
                    if (current is BtConnectionState.Connected) {
                        disconnectInternal()
                        _connectionState.value = BtConnectionState.Disconnected
                        val lastDev = lastConnectedDevice
                        if (_autoReconnect.value && lastDev != null) {
                            scope.launch {
                                delay(2500L)
                                if (_connectionState.value !is BtConnectionState.Connected) {
                                    connectToDevice(lastDev)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    init {
        registerReceiverIfNeeded()
        refreshPairedDevices()
        attemptAutoConnect()
    }

    private fun registerReceiverIfNeeded() {
        if (!receiverRegistered) {
            try {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_FOUND)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                    addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                    addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(btBroadcastReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    context.registerReceiver(btBroadcastReceiver, filter)
                }
                receiverRegistered = true
            } catch (_: Exception) {}
        }
    }

    private fun sanitizeDisplayName(rawName: String?, address: String): String {
        val trimmed = rawName?.trim().orEmpty()
        val suffix = address.replace(":", "").takeLast(4).uppercase(Locale.US)
        if (trimmed.isEmpty()) {
            return "Bluetooth Device ($suffix)"
        }
        val lower = trimmed.lowercase(Locale.US)
        if (lower.contains("hc-05") ||
            lower.contains("hc05") ||
            lower.contains("hc-06") ||
            lower.contains("hc06") ||
            lower.contains("arduino") ||
            lower.contains("bt04") ||
            lower.contains("jdym")
        ) {
            return "ECU LAB Bluetooth ($suffix)"
        }
        return trimmed
    }

    private fun isTargetBtDevice(rawName: String?): Boolean {
        val name = rawName.orEmpty()
        return name.contains("HC", ignoreCase = true) ||
            name.contains("BT", ignoreCase = true) ||
            name.contains("ECU", ignoreCase = true) ||
            name.contains("LAB", ignoreCase = true) ||
            name.contains("ARDUINO", ignoreCase = true)
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasScanPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        _autoReconnect.value = enabled
    }

    fun setSerialPacketMode(mode: SerialPacketMode) {
        _packetMode.value = mode
    }

    fun setDemoSimulationEnabled(enabled: Boolean) {
        demoSimulationEnabled = enabled
        if (enabled && _connectionState.value !is BtConnectionState.Connected) {
            appendLog("DEMO MODE ENABLED — Serial TX simulated locally")
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null) {
            _pairedDevices.value = emptyList()
            return
        }
        try {
            val bonded: Set<BluetoothDevice> = bluetoothAdapter.bondedDevices ?: emptySet()
            val items = bonded.map { device ->
                val rawName = device.name
                BtDeviceItem(
                    name = sanitizeDisplayName(rawName, device.address),
                    address = device.address,
                    isPaired = true,
                    isHc05Candidate = isTargetBtDevice(rawName)
                )
            }.sortedByDescending { it.isHc05Candidate }
            _pairedDevices.value = items
        } catch (_: SecurityException) {
            _pairedDevices.value = emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscoveryScan() {
        registerReceiverIfNeeded()
        refreshPairedDevices()
        if (!hasScanPermissions()) {
            _connectionState.value = BtConnectionState.Error("Bluetooth permission is required to scan")
            return
        }
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _connectionState.value = BtConnectionState.Error("Please turn on Bluetooth to scan for devices")
            return
        }
        try {
            _discoveredDevices.value = emptyList()
            if (bluetoothAdapter.isDiscovering) {
                bluetoothAdapter.cancelDiscovery()
            }
            val started = bluetoothAdapter.startDiscovery()
            if (!started) {
                _isScanning.value = false
            }
        } catch (_: SecurityException) {
            _connectionState.value = BtConnectionState.Error("Bluetooth scan permission denied")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscoveryScan() {
        if (hasScanPermissions() && bluetoothAdapter?.isDiscovering == true) {
            try {
                bluetoothAdapter.cancelDiscovery()
            } catch (_: SecurityException) {}
        }
        _isScanning.value = false
    }

    fun quickConnectHc05() {
        refreshPairedDevices()
        val pairedList = _pairedDevices.value
        val savedAddr = btPrefs.getString(KEY_LAST_BT_ADDR, null)
        val candidate = pairedList.firstOrNull { it.address == savedAddr }
            ?: pairedList.firstOrNull { it.isHc05Candidate }
            ?: pairedList.firstOrNull()
        if (candidate != null) {
            connectToDevice(candidate)
        } else {
            startDiscoveryScan()
        }
    }

    fun attemptAutoConnect(forceRetry: Boolean = false) {
        if (!_autoReconnect.value) return
        if (!hasBluetoothPermissions() || !isBluetoothEnabled()) return
        val currentState = _connectionState.value
        if (currentState is BtConnectionState.Connected ||
            currentState is BtConnectionState.Connecting ||
            currentState is BtConnectionState.Pairing
        ) {
            return
        }
        if (autoConnectAttempted && !forceRetry) return
        autoConnectAttempted = true

        refreshPairedDevices()
        val pairedList = _pairedDevices.value
        val savedAddr = btPrefs.getString(KEY_LAST_BT_ADDR, null)
        val target = pairedList.firstOrNull { it.address == savedAddr }
            ?: pairedList.firstOrNull { it.isHc05Candidate }
        if (target != null) {
            connectToDevice(target)
        }
    }

    @SuppressLint("MissingPermission")
    fun pairAndConnectDevice(deviceItem: BtDeviceItem) {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null) {
            _connectionState.value = BtConnectionState.Error("Bluetooth permission required to pair")
            return
        }
        try {
            stopDiscoveryScan()
            val remoteDevice = bluetoothAdapter.getRemoteDevice(deviceItem.address)
            if (remoteDevice.bondState == BluetoothDevice.BOND_BONDED) {
                connectToDevice(deviceItem.copy(isPaired = true))
            } else {
                _connectionState.value = BtConnectionState.Pairing(deviceItem.name, deviceItem.address)
                val bondInitiated = remoteDevice.createBond()
                if (!bondInitiated) {
                    connectToDevice(deviceItem)
                }
            }
        } catch (e: Exception) {
            _connectionState.value = BtConnectionState.Error("Pairing failed: ${e.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(deviceItem: BtDeviceItem) {
        if (!hasBluetoothPermissions()) {
            _connectionState.value = BtConnectionState.Error("Bluetooth permission required")
            return
        }
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _connectionState.value = BtConnectionState.Error("Bluetooth is turned off")
            return
        }

        scope.launch {
            stopDiscoveryScan()
            disconnectInternal()
            _connectionState.value = BtConnectionState.Connecting(deviceItem.name, deviceItem.address)

            try {
                val device = bluetoothAdapter.getRemoteDevice(deviceItem.address)
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()

                onSocketConnected(socket, deviceItem)
            } catch (e: Exception) {
                try {
                    val device = bluetoothAdapter.getRemoteDevice(deviceItem.address)
                    val fallbackMethod = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    val fallbackSocket = fallbackMethod.invoke(device, 1) as BluetoothSocket
                    fallbackSocket.connect()

                    onSocketConnected(fallbackSocket, deviceItem)
                } catch (_: Exception) {
                    disconnectInternal()
                    _connectionState.value = BtConnectionState.Error(
                        "Unable to connect to ${deviceItem.name}. Make sure the Bluetooth device is powered on."
                    )
                }
            }
        }
    }

    private fun onSocketConnected(socket: BluetoothSocket, deviceItem: BtDeviceItem) {
        activeSocket = socket
        outputStream = socket.outputStream
        lastConnectedDevice = deviceItem.copy(isPaired = true)
        btPrefs.edit()
            .putString(KEY_LAST_BT_ADDR, deviceItem.address)
            .putString(KEY_LAST_BT_NAME, deviceItem.name)
            .apply()
        _connectionState.value = BtConnectionState.Connected(deviceItem.name, deviceItem.address)
        startIncomingReader(socket)
    }

    private fun startIncomingReader(socket: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.US_ASCII))
                while (isActive && socket.isConnected) {
                    val line = reader.readLine() ?: break
                    val clean = line.trim()
                    if (clean.isNotEmpty()) {
                        _packetsReceivedCount.value += 1
                        _lastArduinoAck.value = clean
                        appendLog("RX <- $clean")
                    }
                }
            } catch (_: IOException) {}
        }
    }

    fun disconnect() {
        scope.launch {
            lastConnectedDevice = null
            disconnectInternal()
            _connectionState.value = BtConnectionState.Disconnected
        }
    }

    private fun disconnectInternal() {
        pendingChannelFlushJobs.values.forEach { it.cancel() }
        pendingChannelFlushJobs.clear()
        readerJob?.cancel()
        readerJob = null
        try {
            outputStream?.close()
        } catch (_: IOException) {}
        try {
            activeSocket?.close()
        } catch (_: IOException) {}
        outputStream = null
        activeSocket = null
        _lastArduinoAck.value = null
    }

    private fun useColonFormat(): Boolean = _packetMode.value == SerialPacketMode.ArduinoColonCommands

    fun sendVehicleSelectCommand(arduinoVehId: Int) {
        sendLineToBt(wireLine = "VEH:$arduinoVehId", displayLabel = "VEH:$arduinoVehId\\n")
    }

    fun sendStartCommand() {
        sendLineToBt(wireLine = "START", displayLabel = "START\\n")
    }

    fun sendStopCommand() {
        sendLineToBt(wireLine = "STOP", displayLabel = "STOP\\n")
    }

    fun sendRpmCommand(rpm: Int, immediate: Boolean = false) {
        val wire = if (useColonFormat()) "RPM:$rpm" else "RPM=$rpm"
        sendThrottledChannel(
            channel = "RPM",
            wireLine = wire,
            displayLabel = "$wire\\n",
            forceImmediate = immediate
        )
    }

    fun sendRailCommand(frpBar: Int, immediate: Boolean = false) {
        val wire = if (useColonFormat()) "FRP:$frpBar" else "RAIL=$frpBar"
        sendThrottledChannel(
            channel = "FRP",
            wireLine = wire,
            displayLabel = "$wire\\n",
            forceImmediate = immediate
        )
    }

    fun sendEctCommand(ect: Int, immediate: Boolean = false) {
        val wire = if (useColonFormat()) "ECT:$ect" else "ECT=$ect"
        sendThrottledChannel(
            channel = "ECT",
            wireLine = wire,
            displayLabel = "$wire\\n",
            forceImmediate = immediate
        )
    }

    fun sendSpeedCommand(vssKmh: Int, immediate: Boolean = false) {
        val wire = if (useColonFormat()) "VSS:$vssKmh" else "SPEED=$vssKmh"
        sendThrottledChannel(
            channel = "VSS",
            wireLine = wire,
            displayLabel = "$wire\\n",
            forceImmediate = immediate
        )
    }

    fun sendAccelCommand(accel: Int, immediate: Boolean = false) {
        val wire = if (useColonFormat()) "APP:$accel" else "ACCEL=$accel"
        sendThrottledChannel(
            channel = "APP",
            wireLine = wire,
            displayLabel = "$wire\\n",
            forceImmediate = immediate
        )
    }

    fun sendCamSyncCommand(enabled: Boolean) {
        val v = if (enabled) 1 else 0
        val wire = if (useColonFormat()) "CAM:$v" else "CAM=$v"
        sendLineToBt(wireLine = wire, displayLabel = "$wire\\n")
    }

    fun sendCamPolarityCommand(inverted: Boolean) {
        val v = if (inverted) 1 else 0
        val wire = if (useColonFormat()) "CAMINV:$v" else "CAMINV=$v"
        sendLineToBt(wireLine = wire, displayLabel = "$wire\\n")
    }

    fun sendInjectorCommand(enabled: Boolean) {
        val v = if (enabled) 1 else 0
        val wire = if (useColonFormat()) "INJ:$v" else "INJ=$v"
        sendLineToBt(wireLine = wire, displayLabel = "$wire\\n")
    }

    fun sendTestPing() {
        sendLineToBt(wireLine = "PING", displayLabel = "PING\\n")
    }

    fun sendCustomRawCommand(rawCommand: String) {
        val cleaned = rawCommand.trim()
        if (cleaned.isEmpty()) return
        sendLineToBt(wireLine = cleaned, displayLabel = "$cleaned\\n")
    }

    fun sendObdFaultInjectCommand(dtcCode: String) {
        val cleaned = dtcCode.trim().uppercase()
        if (cleaned.isEmpty()) return
        val wire = if (useColonFormat()) "DTC_INJ:$cleaned" else "DTC_INJ=$cleaned"
        sendLineToBt(wireLine = wire, displayLabel = "$wire\\n")
    }

    fun sendObdFaultClearCommand() {
        val wire = if (useColonFormat()) "DTC_CLR:1" else "DTC_CLR=1"
        sendLineToBt(wireLine = wire, displayLabel = "$wire\\n")
    }

    /**
     * Auto-sync active vehicle profile, CAM state, CAM polarity, and sensor baselines upon HC-05 link.
     */
    fun syncBenchStateOnConnect(
        arduinoVehId: Int,
        camSyncEnabled: Boolean,
        camPolarityInverted: Boolean = false,
        rpm: Int,
        frpBar: Int,
        ectCelsius: Int,
        vssKmh: Int,
        accelPercent: Int
    ) {
        val camFlag = if (camSyncEnabled) 1 else 0
        val camInvFlag = if (camPolarityInverted) 1 else 0
        val payload = if (useColonFormat()) {
            buildString {
                append("VEH:$arduinoVehId\n")
                append("CAM:$camFlag\n")
                append("CAMINV:$camInvFlag\n")
                append("RPM:$rpm\n")
                append("FRP:$frpBar\n")
                append("ECT:$ectCelsius\n")
                append("VSS:$vssKmh\n")
                append("APP:$accelPercent\n")
            }
        } else {
            buildString {
                append("VEH=$arduinoVehId\n")
                append("CAM=$camFlag\n")
                append("CAMINV=$camInvFlag\n")
                append("RPM=$rpm\n")
                append("RAIL=$frpBar\n")
                append("ECT=$ectCelsius\n")
                append("SPEED=$vssKmh\n")
                append("ACCEL=$accelPercent\n")
            }
        }
        sendBatchToBt(
            batchPayload = payload,
            logLabel = "SYNC VEH:$arduinoVehId CAM:$camFlag CAMINV:$camInvFlag RPM:$rpm FRP:$frpBar ECT:$ectCelsius VSS:$vssKmh APP:$accelPercent"
        )
    }

    /**
     * RESET (0) hardware sequence: STOP, RPM:0, FRP:0, VSS:0, APP:0, CAMINV:0 (+ DTC_CLR).
     */
    fun sendResetZeroSequence(clearDtc: Boolean = true) {
        pendingChannelFlushJobs.values.forEach { it.cancel() }
        pendingChannelFlushJobs.clear()
        val payload = if (useColonFormat()) {
            buildString {
                append("STOP\n")
                if (clearDtc) append("DTC_CLR:1\n")
                append("RPM:0\n")
                append("FRP:0\n")
                append("VSS:0\n")
                append("APP:0\n")
                append("CAMINV:0\n")
            }
        } else {
            buildString {
                append("STOP\n")
                if (clearDtc) append("DTC_CLR=1\n")
                append("RPM=0\n")
                append("RAIL=0\n")
                append("SPEED=0\n")
                append("ACCEL=0\n")
                append("CAMINV=0\n")
            }
        }
        sendBatchToBt(
            batchPayload = payload,
            logLabel = "RESET STOP -> RPM:0 -> FRP:0 -> VSS:0 -> APP:0 -> CAMINV:0"
        )
    }

    /**
     * Per-channel 60ms throttle for 9600-baud HC-05 UART protection.
     * Enforces at least SLIDER_THROTTLE_MS between packets per channel while always
     * scheduling a trailing flush so final slider position reaches hardware.
     */
    private fun sendThrottledChannel(
        channel: String,
        wireLine: String,
        displayLabel: String,
        forceImmediate: Boolean
    ) {
        val now = System.currentTimeMillis()
        val lastSent = lastChannelTxTimeMs[channel] ?: 0L
        val elapsed = now - lastSent

        if (forceImmediate || elapsed >= SLIDER_THROTTLE_MS) {
            pendingChannelFlushJobs.remove(channel)?.cancel()
            lastChannelTxTimeMs[channel] = now
            sendLineToBt(wireLine = wireLine, displayLabel = displayLabel)
        } else {
            val remainingDelay = (SLIDER_THROTTLE_MS - elapsed).coerceAtLeast(10L)
            pendingChannelFlushJobs.remove(channel)?.cancel()
            pendingChannelFlushJobs[channel] = scope.launch {
                delay(remainingDelay)
                lastChannelTxTimeMs[channel] = System.currentTimeMillis()
                sendLineToBt(wireLine = wireLine, displayLabel = displayLabel)
            }
        }
    }

    private fun sendLineToBt(wireLine: String, displayLabel: String) {
        val payload = "$wireLine\n"
        val stream = outputStream
        if (stream != null && _connectionState.value is BtConnectionState.Connected) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        stream.write(payload.toByteArray(Charsets.US_ASCII))
                        stream.flush()
                    }
                    _packetsSentCount.value += 1
                    appendLog("TX -> $displayLabel")
                } catch (_: IOException) {
                    disconnectInternal()
                    _connectionState.value = BtConnectionState.Error("Bluetooth link lost")
                }
            }
        } else if (demoSimulationEnabled) {
            recordSimulatedTx(
                logLabel = displayLabel,
                ackMessage = simulatedAckFor(wireLine)
            )
        }
    }

    private fun sendBatchToBt(batchPayload: String, logLabel: String) {
        val stream = outputStream
        if (stream != null && _connectionState.value is BtConnectionState.Connected) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        stream.write(batchPayload.toByteArray(Charsets.US_ASCII))
                        stream.flush()
                    }
                    _packetsSentCount.value += 1
                    appendLog("TX -> $logLabel")
                } catch (_: IOException) {
                    disconnectInternal()
                    _connectionState.value = BtConnectionState.Error("Bluetooth link lost")
                }
            }
        } else if (demoSimulationEnabled) {
            recordSimulatedTx(
                logLabel = logLabel,
                ackMessage = simulatedAckFor(logLabel)
            )
        }
    }

    private fun recordSimulatedTx(logLabel: String, ackMessage: String?) {
        synchronized(logLock) {
            _packetsSentCount.value += 1
            appendLog("DEMO TX -> $logLabel")
            if (ackMessage != null) {
                _packetsReceivedCount.value += 1
                _lastArduinoAck.value = ackMessage
                appendLog("DEMO RX <- $ackMessage")
            }
        }
    }

    private fun simulatedAckFor(command: String): String? {
        val upper = command.uppercase(Locale.US)
        return when {
            upper.startsWith("PING") -> "PONG (DEMO)"
            upper.contains("RESET") -> "OK:RESET (DEMO)"
            upper.contains("START") -> "OK:RUN (DEMO)"
            upper.contains("STOP") -> "OK:STOP (DEMO)"
            upper.startsWith("VEH") -> "OK:${command.substringBefore("\\n")} (DEMO)"
            upper.startsWith("DTC_") -> "OK:${command.substringBefore("\\n")} (DEMO)"
            else -> null
        }
    }

    fun sendEcuFrame(
        arduinoVehId: Int,
        internalCrankPattern: String,
        rpm: Int,
        railBar: Int,
        ectCelsius: Int,
        speedKmh: Int,
        accelPercent: Int,
        camSyncEnabled: Boolean,
        camPolarityInverted: Boolean = false,
        injectorPulseEnabled: Boolean,
        isRunning: Boolean
    ) {
        val mode = _packetMode.value
        val camFlag = if (camSyncEnabled) 1 else 0
        val camInvFlag = if (camPolarityInverted) 1 else 0
        if (mode == SerialPacketMode.ArduinoColonCommands) {
            val batchPayload = buildString {
                append("VEH:$arduinoVehId\n")
                append("CAM:$camFlag\n")
                append("CAMINV:$camInvFlag\n")
                append("RPM:$rpm\n")
                append("FRP:$railBar\n")
                append("ECT:$ectCelsius\n")
                append("VSS:$speedKmh\n")
                append("APP:$accelPercent\n")
                append(if (isRunning) "START\n" else "STOP\n")
            }
            sendBatchToBt(
                batchPayload = batchPayload,
                logLabel = "ECU VEH:$arduinoVehId CAM:$camFlag CAMINV:$camInvFlag RPM:$rpm FRP:$railBar APP:$accelPercent ${if (isRunning) "START" else "STOP"}"
            )
            return
        }

        if (mode == SerialPacketMode.KeyValueCommands) {
            val batchPayload = buildString {
                append("RPM=$rpm\n")
                append("RAIL=$railBar\n")
                append("ECT=$ectCelsius\n")
                append("SPEED=$speedKmh\n")
                append("ACCEL=$accelPercent\n")
                append("CAMINV=$camInvFlag\n")
                append(if (isRunning) "START\n" else "STOP\n")
            }
            sendBatchToBt(
                batchPayload = batchPayload,
                logLabel = "LEGACY ECU RPM=$rpm RAIL=$railBar ${if (isRunning) "START" else "STOP"}"
            )
            return
        }

        val runFlag = if (isRunning) 1 else 0
        val injFlag = if (injectorPulseEnabled) 1 else 0

        val wirePacket = when (mode) {
            SerialPacketMode.Extended11Field ->
                "\$$internalCrankPattern,$rpm,$railBar,$ectCelsius,$speedKmh,$accelPercent,$camFlag,$camInvFlag,$injFlag,$runFlag\n"
            SerialPacketMode.Standard6Field ->
                "\$$internalCrankPattern,$rpm,$accelPercent,$railBar,$ectCelsius,$runFlag\n"
            SerialPacketMode.ArduinoColonCommands,
            SerialPacketMode.KeyValueCommands -> ""
        }

        sendLineToBt(wireLine = wirePacket.trimEnd('\n'), displayLabel = wirePacket.trim())
    }

    /**
     * Sensor-only stimulation frame (NO Crank RPM, NO Cam Sync).
     * Sends only the user-ticked sensors and START/STOP flag.
     */
    fun sendSensorOnlyFrame(
        selectedSensors: Set<String>,
        railBar: Int,
        accelPercent: Int,
        ectCelsius: Int,
        speedKmh: Int,
        isRunning: Boolean
    ) {
        val useColon = useColonFormat()
        val payload = buildString {
            append(if (useColon) "CAM:0\nRPM:0\n" else "SENSOR_MODE=1\n")
            if ("rail" in selectedSensors) append(if (useColon) "FRP:$railBar\n" else "RAIL=$railBar\n")
            if ("accel" in selectedSensors) append(if (useColon) "APP:$accelPercent\n" else "ACCEL=$accelPercent\n")
            if ("ect" in selectedSensors) append(if (useColon) "ECT:$ectCelsius\n" else "ECT=$ectCelsius\n")
            if ("speed" in selectedSensors) append(if (useColon) "VSS:$speedKmh\n" else "SPEED=$speedKmh\n")
            append(if (isRunning) "START\n" else "STOP\n")
        }
        sendBatchToBt(
            batchPayload = payload,
            logLabel = "SENSOR(${selectedSensors.joinToString(",")}) ${if (isRunning) "START" else "STOP"}"
        )
    }

    fun clearLogs() {
        synchronized(logLock) {
            _txLog.value = emptyList()
        }
    }

    private fun appendLog(entry: String) {
        synchronized(logLock) {
            val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
            val current = _txLog.value.toMutableList()
            current.add(0, "[$timestamp] $entry")
            if (current.size > 45) {
                current.removeAt(current.lastIndex)
            }
            _txLog.value = current
        }
    }
}
