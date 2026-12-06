package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.bluetooth.BtConnectionState
import com.example.bluetooth.BtDeviceItem
import com.example.bluetooth.Hc05BluetoothController
import com.example.bluetooth.SerialPacketMode
import com.example.data.BenchPreferencesStore
import com.example.data.BenchSequenceType
import com.example.data.EcuLabDatabase
import com.example.data.EcuPresetEntity
import com.example.data.EcuPresetRepository
import com.example.data.ObdFaultCatalog
import com.example.data.ObdFaultCode
import com.example.data.StimulableSensor
import com.example.data.StimulationHistoryEntity
import com.example.data.StimulationHistoryRepository
import com.example.data.VehicleCatalog
import com.example.data.VehicleCategoryType
import com.example.data.VehicleModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class BootStage {
    LogoSplash,
    BootLoading,
    Ready
}

enum class AppRoute {
    Home,
    EcuCategories,
    CategoryVehicles,
    EcuControlDeck,
    SensorStimulation,
    BluetoothDevices,
    SavedPresets,
    StimulationHistory,
    ContactInfo,
    HardwarePinout,
    DemoMode,
    Settings
}

enum class CrankingModePreset(
    val id: String,
    val title: String,
    val rpm: Int,
    val railBar: Int
) {
    MODE_1("mode1", "MODE 1", 300, 250),
    MODE_2("mode2", "MODE 2", 700, 350),
    MODE_3("mode3", "MODE 3", 1200, 600),
    CUSTOM("custom", "CUSTOM", 800, 350)
}

enum class AccentColorTheme(val label: String) {
    CyberBlue("Electric Blue"),
    EmeraldGreen("Diagnostic Green"),
    RacingAmber("Turbo Amber"),
    CrimsonRed("Motorsport Red")
}

data class EcuControlUiState(
    val bootStage: BootStage = BootStage.LogoSplash,
    val currentRoute: AppRoute = AppRoute.Home,
    val selectedCategory: VehicleCategoryType = VehicleCategoryType.ALL,
    val selectedBrandFilter: String = "ALL",
    val vehicleSearchQuery: String = "",
    val selectedVehicle: VehicleModel = VehicleCatalog.allVehicles.first(),
    val selectedCrankingMode: CrankingModePreset = CrankingModePreset.MODE_2,
    val ecuPickedSensors: Set<StimulableSensor> = setOf(
        StimulableSensor.RAIL_PRESSURE,
        StimulableSensor.COOLANT_TEMP
    ),
    val sensorStimulationTicked: Set<StimulableSensor> = setOf(
        StimulableSensor.RAIL_PRESSURE,
        StimulableSensor.COOLANT_TEMP
    ),
    val isSignalRunning: Boolean = false,
    val isSensorStimulationRunning: Boolean = false,
    val rpm: Int = CrankingModePreset.MODE_2.rpm,            // 0 to 4500 RPM
    val railPressure: Int = CrankingModePreset.MODE_2.railBar, // 0 to 1800 bar
    val ectTemp: Int = 85,                                   // -10 to 120 °C
    val vehicleSpeed: Int = 40,                              // 0 to 160 km/h
    val accelerator: Int = 0,                                // 0 to 100 %
    val camSyncEnabled: Boolean = VehicleCatalog.allVehicles.first().defaultCamSync,
    val camPolarityInverted: Boolean = false,
    val injectorPulseEnabled: Boolean = true,
    val accentTheme: AccentColorTheme = AccentColorTheme.CyberBlue,
    val activeObdFaults: Set<ObdFaultCode> = emptySet(),
    val obdFaultEventLog: List<String> = emptyList(),
    val showObdFaultSheet: Boolean = false,
    val showSaveDialog: Boolean = false,
    val showBtQuickSheet: Boolean = false,
    val showBtConnectFirstDialog: Boolean = false,
    val statusBannerMessage: String? = null,
    val favoriteVehicleIds: List<String> = emptyList(),
    val recentVehicleIds: List<String> = emptyList(),
    val activeBenchSequence: BenchSequenceType? = null,
    val sequenceProgress: Float = 0f,
    val sequenceStatusLabel: String = "",
    val isScopeExpanded: Boolean = true,
    val isDemoMode: Boolean = false
)

class EcuLabViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val RPM_MIN = 0
        const val RPM_MAX = 4500

        const val RAIL_MIN = 0
        const val RAIL_MAX = 1800

        const val ECT_MIN = -10
        const val ECT_MAX = 120

        const val SPEED_MIN = 0
        const val SPEED_MAX = 160

        const val ACCEL_MIN = 0
        const val ACCEL_MAX = 100
    }

    private val database: EcuLabDatabase = Room.databaseBuilder(
        application,
        EcuLabDatabase::class.java,
        "ecu_lab_db"
    ).fallbackToDestructiveMigration(true).build()

    private val repository = EcuPresetRepository(database.ecuPresetDao())
    private val historyRepository = StimulationHistoryRepository(database.stimulationHistoryDao())
    private val benchPrefs = BenchPreferencesStore(application)
    val bluetoothController = Hc05BluetoothController(application)

    private val _uiState = MutableStateFlow(
        EcuControlUiState(
            favoriteVehicleIds = benchPrefs.loadFavoriteIds(),
            recentVehicleIds = benchPrefs.loadRecentIds(),
            isDemoMode = benchPrefs.isDemoModeEnabled()
        )
    )
    val uiState: StateFlow<EcuControlUiState> = _uiState.asStateFlow()

    val savedPresets: StateFlow<List<EcuPresetEntity>> = repository.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val stimulationHistory: StateFlow<List<StimulationHistoryEntity>> = historyRepository.allHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val btConnectionState: StateFlow<BtConnectionState> = bluetoothController.connectionState
    val pairedDevices: StateFlow<List<BtDeviceItem>> = bluetoothController.pairedDevices
    val discoveredDevices: StateFlow<List<BtDeviceItem>> = bluetoothController.discoveredDevices
    val isBtScanning: StateFlow<Boolean> = bluetoothController.isScanning
    val autoReconnect: StateFlow<Boolean> = bluetoothController.autoReconnect
    val packetMode: StateFlow<SerialPacketMode> = bluetoothController.packetMode
    val txLog: StateFlow<List<String>> = bluetoothController.txLog
    val packetsSentCount: StateFlow<Int> = bluetoothController.packetsSentCount
    val packetsReceivedCount: StateFlow<Int> = bluetoothController.packetsReceivedCount
    val lastArduinoAck: StateFlow<String?> = bluetoothController.lastArduinoAck

    private val routeHistory = ArrayDeque<AppRoute>()
    private var benchSequenceJob: Job? = null

    init {
        bluetoothController.setDemoSimulationEnabled(_uiState.value.isDemoMode)
        runBootSequence()
        observeBluetoothConnectionLifecycle()
    }

    private fun runBootSequence() {
        viewModelScope.launch {
            _uiState.update { it.copy(bootStage = BootStage.LogoSplash) }
            delay(2000L)
            _uiState.update { it.copy(bootStage = BootStage.BootLoading) }
            bluetoothController.attemptAutoConnect()
            delay(1500L)
            _uiState.update {
                it.copy(
                    bootStage = BootStage.Ready,
                    currentRoute = AppRoute.Home
                )
            }
            bluetoothController.attemptAutoConnect()
        }
    }

    private fun canTransmitOrSimulate(): Boolean {
        return bluetoothController.connectionState.value is BtConnectionState.Connected || _uiState.value.isDemoMode
    }

    /**
     * Observes Bluetooth connection state:
     * - Automatically turns Demo Mode OFF when real Bluetooth hardware connects
     * - Auto-syncs active vehicle, CAM state, RPM, FRP, ECT, and VSS on connect
     * - Immediately stops cranking and stimulation on disconnect for safety
     */
    private fun observeBluetoothConnectionLifecycle() {
        viewModelScope.launch {
            var wasConnected = false
            bluetoothController.connectionState.collect { btState ->
                val isNowConnected = btState is BtConnectionState.Connected
                if (!wasConnected && isNowConnected) {
                    if (_uiState.value.isDemoMode) {
                        benchPrefs.setDemoModeEnabled(false)
                        bluetoothController.setDemoSimulationEnabled(false)
                        _uiState.update {
                            it.copy(
                                isDemoMode = false,
                                statusBannerMessage = "Bluetooth connected — Demo Mode turned OFF"
                            )
                        }
                    }
                    syncCurrentStateToArduino()
                } else if (wasConnected && !isNowConnected) {
                    cancelBenchSequenceInternal(bannerMessage = null)
                    val hadRunning = _uiState.value.isSignalRunning || _uiState.value.isSensorStimulationRunning
                    if (hadRunning) {
                        _uiState.update {
                            it.copy(
                                isSignalRunning = false,
                                isSensorStimulationRunning = false,
                                statusBannerMessage = "Bluetooth disconnected — Cranking and stimulation stopped"
                            )
                        }
                    }
                }
                wasConnected = isNowConnected
            }
        }
    }

    fun toggleDemoMode(enabled: Boolean) {
        benchPrefs.setDemoModeEnabled(enabled)
        bluetoothController.setDemoSimulationEnabled(enabled)
        val isBtConnected = bluetoothController.connectionState.value is BtConnectionState.Connected
        if (!enabled && !isBtConnected) {
            cancelBenchSequenceInternal(bannerMessage = null)
        }
        _uiState.update {
            it.copy(
                isDemoMode = enabled,
                showBtConnectFirstDialog = false,
                isSignalRunning = if (!enabled && !isBtConnected) false else it.isSignalRunning,
                isSensorStimulationRunning = if (!enabled && !isBtConnected) false else it.isSensorStimulationRunning,
                statusBannerMessage = if (enabled) {
                    "Demo / Offline Mode ON — No hardware needed"
                } else {
                    "Demo Mode OFF — Live Bluetooth required"
                }
            )
        }
        if (enabled && !isBtConnected) {
            syncCurrentStateToArduino()
        }
    }

    private fun syncCurrentStateToArduino() {
        val s = _uiState.value
        bluetoothController.syncBenchStateOnConnect(
            arduinoVehId = s.selectedVehicle.arduinoVehId,
            camSyncEnabled = s.camSyncEnabled,
            camPolarityInverted = s.camPolarityInverted,
            rpm = s.rpm,
            frpBar = s.railPressure,
            ectCelsius = s.ectTemp,
            vssKmh = s.vehicleSpeed,
            accelPercent = s.accelerator
        )
    }

    fun tryBluetoothAutoConnect() {
        bluetoothController.attemptAutoConnect(forceRetry = true)
    }

    fun navigateTo(route: AppRoute) {
        val current = _uiState.value.currentRoute
        if (current != route) {
            routeHistory.addLast(current)
            _uiState.update { it.copy(currentRoute = route) }
            if (route == AppRoute.BluetoothDevices || route == AppRoute.Home) {
                bluetoothController.refreshPairedDevices()
            }
        }
    }

    fun navigateBack(): Boolean {
        return if (routeHistory.isNotEmpty()) {
            val prev = routeHistory.removeLast()
            _uiState.update { it.copy(currentRoute = prev) }
            true
        } else if (_uiState.value.currentRoute != AppRoute.Home) {
            _uiState.update { it.copy(currentRoute = AppRoute.Home) }
            true
        } else {
            false
        }
    }

    fun navigateHome() {
        routeHistory.clear()
        _uiState.update { it.copy(currentRoute = AppRoute.Home) }
    }

    fun openEcuStimulation() {
        navigateTo(AppRoute.EcuCategories)
    }

    fun openControlDeckDirect() {
        navigateTo(AppRoute.EcuControlDeck)
    }

    fun openSensorStimulation() {
        cancelBenchSequenceInternal(bannerMessage = null)
        if (_uiState.value.isSignalRunning) {
            stopEcuStimulationInternal()
        }
        navigateTo(AppRoute.SensorStimulation)
    }

    fun openHardwarePinout() {
        navigateTo(AppRoute.HardwarePinout)
    }

    fun selectVehicleCategory(category: VehicleCategoryType) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedBrandFilter = "ALL"
            )
        }
        if (_uiState.value.currentRoute != AppRoute.CategoryVehicles) {
            navigateTo(AppRoute.CategoryVehicles)
        }
    }

    fun selectBrandFilter(brand: String) {
        _uiState.update { it.copy(selectedBrandFilter = brand) }
    }

    fun updateVehicleSearchQuery(query: String) {
        _uiState.update { it.copy(vehicleSearchQuery = query) }
    }

    fun selectVehicle(vehicle: VehicleModel) {
        cancelBenchSequenceInternal(bannerMessage = null)
        val nextRecentIds = benchPrefs.recordRecentId(vehicle.id)
        val nextRpm = vehicle.defaultRpm.coerceIn(RPM_MIN, RPM_MAX)
        val nextRail = vehicle.defaultRail.coerceIn(RAIL_MIN, RAIL_MAX)
        val nextEct = vehicle.defaultEct.coerceIn(ECT_MIN, ECT_MAX)
        val nextSpeed = vehicle.defaultSpeed.coerceIn(SPEED_MIN, SPEED_MAX)

        _uiState.update {
            it.copy(
                selectedVehicle = vehicle,
                selectedCrankingMode = CrankingModePreset.MODE_2,
                rpm = nextRpm,
                railPressure = nextRail,
                ectTemp = nextEct,
                vehicleSpeed = nextSpeed,
                accelerator = vehicle.defaultAccel.coerceIn(ACCEL_MIN, ACCEL_MAX),
                camSyncEnabled = vehicle.defaultCamSync,
                injectorPulseEnabled = vehicle.defaultInjectorPulse,
                activeObdFaults = emptySet(),
                recentVehicleIds = nextRecentIds
            )
        }

        if (canTransmitOrSimulate()) {
            bluetoothController.sendVehicleSelectCommand(vehicle.arduinoVehId)
            bluetoothController.sendCamSyncCommand(vehicle.defaultCamSync)
        }

        navigateTo(AppRoute.EcuControlDeck)
    }

    fun toggleFavoriteVehicle(vehicleId: String) {
        val nextFavorites = benchPrefs.toggleFavoriteId(vehicleId)
        val isPinned = vehicleId in nextFavorites
        val modelName = VehicleCatalog.findById(vehicleId).modelName
        _uiState.update {
            it.copy(
                favoriteVehicleIds = nextFavorites,
                statusBannerMessage = if (isPinned) "Pinned $modelName to Home" else "Unpinned $modelName"
            )
        }
    }

    fun toggleScopeExpanded() {
        _uiState.update { it.copy(isScopeExpanded = !it.isScopeExpanded) }
    }

    fun selectCrankingMode(mode: CrankingModePreset) {
        cancelBenchSequenceInternal(bannerMessage = null)
        val nextRpm = if (mode == CrankingModePreset.CUSTOM) _uiState.value.rpm else mode.rpm.coerceIn(RPM_MIN, RPM_MAX)
        val nextRail = if (mode == CrankingModePreset.CUSTOM) _uiState.value.railPressure else mode.railBar.coerceIn(RAIL_MIN, RAIL_MAX)

        _uiState.update {
            it.copy(
                selectedCrankingMode = mode,
                rpm = nextRpm,
                railPressure = nextRail
            )
        }
        if (canTransmitOrSimulate() && mode != CrankingModePreset.CUSTOM) {
            if (bluetoothController.packetMode.value == SerialPacketMode.ArduinoColonCommands ||
                bluetoothController.packetMode.value == SerialPacketMode.KeyValueCommands
            ) {
                bluetoothController.sendRpmCommand(nextRpm, immediate = true)
                bluetoothController.sendRailCommand(nextRail, immediate = true)
            } else if (_uiState.value.isSignalRunning) {
                transmitEcuFrame()
            }
        }
    }

    fun toggleEcuPickedSensor(sensor: StimulableSensor) {
        val current = _uiState.value.ecuPickedSensors.toMutableSet()
        if (sensor in current) {
            current.remove(sensor)
        } else {
            current.add(sensor)
        }
        _uiState.update { it.copy(ecuPickedSensors = current) }
    }

    fun setShowObdFaultSheet(show: Boolean) {
        _uiState.update { it.copy(showObdFaultSheet = show) }
    }

    fun toggleObdFault(fault: ObdFaultCode) {
        val current = _uiState.value
        val nextFaults = current.activeObdFaults.toMutableSet()
        if (fault in nextFaults) {
            nextFaults.remove(fault)
            val restored = restoreBaselineForClearedFault(current, fault)
            val logLine = "CLEARED ${fault.code} (${fault.title})"
            _uiState.update {
                restored.copy(
                    activeObdFaults = nextFaults,
                    obdFaultEventLog = (listOf(logLine) + it.obdFaultEventLog).take(12),
                    statusBannerMessage = "DTC Cleared: ${fault.code}"
                )
            }
            if (nextFaults.isEmpty() && canTransmitOrSimulate()) {
                bluetoothController.sendObdFaultClearCommand()
            }
        } else {
            nextFaults.add(fault)
            val faultedState = applyFaultConditionsToState(current, fault)
            val logLine = "INJECTED ${fault.code} — ${fault.faultConditionSummary}"
            _uiState.update {
                faultedState.copy(
                    activeObdFaults = nextFaults,
                    obdFaultEventLog = (listOf(logLine) + it.obdFaultEventLog).take(12),
                    statusBannerMessage = "Fault Injected: ${fault.code} (MIL ON)"
                )
            }
            if (canTransmitOrSimulate()) {
                bluetoothController.sendObdFaultInjectCommand(fault.code)
            }
        }

        if (_uiState.value.isSignalRunning && canTransmitOrSimulate()) {
            transmitEcuFrame()
        }
    }

    fun generateRandomObdFault() {
        val candidate = ObdFaultCatalog.pickRandomCandidate(_uiState.value.activeObdFaults)
        if (candidate in _uiState.value.activeObdFaults) {
            val faultedState = applyFaultConditionsToState(_uiState.value, candidate)
            _uiState.update {
                faultedState.copy(
                    statusBannerMessage = "Fault Active: ${candidate.code} — ${candidate.title}"
                )
            }
            if (_uiState.value.isSignalRunning && canTransmitOrSimulate()) {
                transmitEcuFrame()
            }
        } else {
            toggleObdFault(candidate)
        }
    }

    fun clearAllObdFaults() {
        val current = _uiState.value
        val v = current.selectedVehicle
        val mode = current.selectedCrankingMode
        val restoredRpm = if (mode == CrankingModePreset.CUSTOM) v.defaultRpm else mode.rpm
        val restoredRail = if (mode == CrankingModePreset.CUSTOM) v.defaultRail else mode.railBar

        _uiState.update {
            it.copy(
                activeObdFaults = emptySet(),
                rpm = restoredRpm.coerceIn(RPM_MIN, RPM_MAX),
                railPressure = restoredRail.coerceIn(RAIL_MIN, RAIL_MAX),
                ectTemp = v.defaultEct.coerceIn(ECT_MIN, ECT_MAX),
                vehicleSpeed = v.defaultSpeed.coerceIn(SPEED_MIN, SPEED_MAX),
                accelerator = v.defaultAccel.coerceIn(ACCEL_MIN, ACCEL_MAX),
                camSyncEnabled = v.defaultCamSync,
                obdFaultEventLog = (listOf("ALL DTC CLEARED — MIL OFF") + it.obdFaultEventLog).take(12),
                statusBannerMessage = "All OBD-II DTCs Cleared — Baseline Restored"
            )
        }
        if (canTransmitOrSimulate()) {
            bluetoothController.sendObdFaultClearCommand()
            if (_uiState.value.isSignalRunning) {
                transmitEcuFrame()
            }
        }
    }

    private fun applyFaultConditionsToState(
        state: EcuControlUiState,
        fault: ObdFaultCode
    ): EcuControlUiState {
        val picked = state.ecuPickedSensors.toMutableSet()
        fault.targetSensor?.let { picked.add(it) }

        val nextRpm = fault.simulatedRpmOverride?.coerceIn(RPM_MIN, RPM_MAX) ?: state.rpm
        val nextCamSync = if (fault.disablesCamSync) false else state.camSyncEnabled

        val sensorVal = fault.simulatedSensorValue
        return when (fault.targetSensor) {
            StimulableSensor.RAIL_PRESSURE -> state.copy(
                ecuPickedSensors = picked,
                railPressure = (sensorVal ?: state.railPressure).coerceIn(RAIL_MIN, RAIL_MAX),
                selectedCrankingMode = CrankingModePreset.CUSTOM
            )
            StimulableSensor.ACCELERATOR -> state.copy(
                ecuPickedSensors = picked,
                accelerator = (sensorVal ?: state.accelerator).coerceIn(ACCEL_MIN, ACCEL_MAX)
            )
            StimulableSensor.COOLANT_TEMP -> state.copy(
                ecuPickedSensors = picked,
                ectTemp = (sensorVal ?: state.ectTemp).coerceIn(ECT_MIN, ECT_MAX)
            )
            StimulableSensor.VEHICLE_SPEED -> state.copy(
                ecuPickedSensors = picked,
                vehicleSpeed = (sensorVal ?: state.vehicleSpeed).coerceIn(SPEED_MIN, SPEED_MAX)
            )
            null -> state.copy(
                ecuPickedSensors = picked,
                rpm = nextRpm,
                camSyncEnabled = nextCamSync,
                selectedCrankingMode = if (fault.simulatedRpmOverride != null) CrankingModePreset.CUSTOM else state.selectedCrankingMode
            )
        }
    }

    private fun restoreBaselineForClearedFault(
        state: EcuControlUiState,
        fault: ObdFaultCode
    ): EcuControlUiState {
        val v = state.selectedVehicle
        return when (fault.targetSensor) {
            StimulableSensor.RAIL_PRESSURE -> state.copy(
                railPressure = v.defaultRail.coerceIn(RAIL_MIN, RAIL_MAX)
            )
            StimulableSensor.ACCELERATOR -> state.copy(
                accelerator = v.defaultAccel.coerceIn(ACCEL_MIN, ACCEL_MAX)
            )
            StimulableSensor.COOLANT_TEMP -> state.copy(
                ectTemp = v.defaultEct.coerceIn(ECT_MIN, ECT_MAX)
            )
            StimulableSensor.VEHICLE_SPEED -> state.copy(
                vehicleSpeed = v.defaultSpeed.coerceIn(SPEED_MIN, SPEED_MAX)
            )
            null -> state.copy(
                rpm = if (fault.simulatedRpmOverride != null) v.defaultRpm.coerceIn(RPM_MIN, RPM_MAX) else state.rpm,
                camSyncEnabled = if (fault.disablesCamSync) v.defaultCamSync else state.camSyncEnabled
            )
        }
    }

    fun toggleSensorStimulationTick(sensor: StimulableSensor) {
        val current = _uiState.value.sensorStimulationTicked.toMutableSet()
        if (sensor in current) {
            current.remove(sensor)
            _uiState.update { it.copy(sensorStimulationTicked = current) }
            if (_uiState.value.isSensorStimulationRunning && current.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isSensorStimulationRunning = false,
                        statusBannerMessage = "Select at least 1 sensor to stimulate"
                    )
                }
                bluetoothController.sendStopCommand()
            } else if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            }
        } else {
            current.add(sensor)
            _uiState.update { it.copy(sensorStimulationTicked = current) }
            if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            }
        }
    }

    fun updateSensorValue(sensor: StimulableSensor, newVal: Int, immediate: Boolean = false) {
        when (sensor) {
            StimulableSensor.RAIL_PRESSURE -> updateRailPressure(newVal, immediate)
            StimulableSensor.ACCELERATOR -> updateAccelerator(newVal, immediate)
            StimulableSensor.COOLANT_TEMP -> updateEctTemp(newVal, immediate)
            StimulableSensor.VEHICLE_SPEED -> updateVehicleSpeed(newVal, immediate)
        }
    }

    fun getSensorValue(sensor: StimulableSensor): Int {
        val s = _uiState.value
        return when (sensor) {
            StimulableSensor.RAIL_PRESSURE -> s.railPressure
            StimulableSensor.ACCELERATOR -> s.accelerator
            StimulableSensor.COOLANT_TEMP -> s.ectTemp
            StimulableSensor.VEHICLE_SPEED -> s.vehicleSpeed
        }
    }

    fun updateAccelerator(newAccel: Int, immediate: Boolean = false) {
        cancelBenchSequenceInternal(bannerMessage = null)
        applyAcceleratorInternal(newAccel, immediate)
    }

    private fun applyAcceleratorInternal(newAccel: Int, immediate: Boolean) {
        val clamped = newAccel.coerceIn(ACCEL_MIN, ACCEL_MAX)
        _uiState.update { it.copy(accelerator = clamped) }
        if (_uiState.value.isSignalRunning || _uiState.value.isSensorStimulationRunning) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendAccelCommand(clamped, immediate = immediate)
            } else if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            } else {
                transmitEcuFrame()
            }
        }
    }

    fun updateRpm(newRpm: Int, immediate: Boolean = false) {
        cancelBenchSequenceInternal(bannerMessage = null)
        applyRpmInternal(newRpm, immediate)
    }

    private fun applyRpmInternal(newRpm: Int, immediate: Boolean) {
        val clamped = newRpm.coerceIn(RPM_MIN, RPM_MAX)
        _uiState.update {
            it.copy(
                rpm = clamped,
                selectedCrankingMode = CrankingModePreset.CUSTOM
            )
        }
        if (_uiState.value.isSignalRunning) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendRpmCommand(clamped, immediate = immediate)
            } else {
                transmitEcuFrame()
            }
        }
    }

    fun updateRailPressure(newRail: Int, immediate: Boolean = false) {
        cancelBenchSequenceInternal(bannerMessage = null)
        applyRailPressureInternal(newRail, immediate)
    }

    private fun applyRailPressureInternal(newRail: Int, immediate: Boolean) {
        val clamped = newRail.coerceIn(RAIL_MIN, RAIL_MAX)
        _uiState.update {
            it.copy(
                railPressure = clamped,
                selectedCrankingMode = if (it.currentRoute == AppRoute.EcuControlDeck) CrankingModePreset.CUSTOM else it.selectedCrankingMode
            )
        }
        if (_uiState.value.isSignalRunning || _uiState.value.isSensorStimulationRunning) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendRailCommand(clamped, immediate = immediate)
            } else if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            } else {
                transmitEcuFrame()
            }
        }
    }

    fun updateEctTemp(newEct: Int, immediate: Boolean = false) {
        val clamped = newEct.coerceIn(ECT_MIN, ECT_MAX)
        _uiState.update { it.copy(ectTemp = clamped) }
        if (_uiState.value.isSignalRunning || _uiState.value.isSensorStimulationRunning) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendEctCommand(clamped, immediate = immediate)
            } else if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            } else {
                transmitEcuFrame()
            }
        }
    }

    fun updateVehicleSpeed(newSpeed: Int, immediate: Boolean = false) {
        val clamped = newSpeed.coerceIn(SPEED_MIN, SPEED_MAX)
        _uiState.update { it.copy(vehicleSpeed = clamped) }
        if (_uiState.value.isSignalRunning || _uiState.value.isSensorStimulationRunning) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendSpeedCommand(clamped, immediate = immediate)
            } else if (_uiState.value.isSensorStimulationRunning) {
                transmitSensorOnlyFrame()
            } else {
                transmitEcuFrame()
            }
        }
    }

    fun toggleCamSync(enabled: Boolean) {
        _uiState.update { it.copy(camSyncEnabled = enabled) }
        if (canTransmitOrSimulate()) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendCamSyncCommand(enabled)
            } else if (_uiState.value.isSignalRunning) {
                transmitEcuFrame()
            }
        }
    }

    fun setCamPolarityInverted(inverted: Boolean) {
        _uiState.update { it.copy(camPolarityInverted = inverted) }
        if (canTransmitOrSimulate()) {
            val mode = bluetoothController.packetMode.value
            if (mode == SerialPacketMode.ArduinoColonCommands || mode == SerialPacketMode.KeyValueCommands) {
                bluetoothController.sendCamPolarityCommand(inverted)
            } else if (_uiState.value.isSignalRunning) {
                transmitEcuFrame()
            }
        }
    }

    /**
     * ECU Stimulation Start/Stop:
     * - NEVER displays "via Bluetooth"
     * - If Bluetooth is NOT connected and Demo Mode is OFF, triggers "Connect Bluetooth first".
     */
    fun toggleEcuStartStop() {
        if (!canTransmitOrSimulate()) {
            cancelBenchSequenceInternal(bannerMessage = null)
            _uiState.update {
                it.copy(
                    isSignalRunning = false,
                    showBtConnectFirstDialog = true,
                    statusBannerMessage = "Connect Bluetooth first"
                )
            }
            return
        }

        val nextRunning = !_uiState.value.isSignalRunning
        if (!nextRunning) {
            cancelBenchSequenceInternal(bannerMessage = null)
        }
        val demoSuffix = if (_uiState.value.isDemoMode && bluetoothController.connectionState.value !is BtConnectionState.Connected) " (Demo Mode)" else ""
        _uiState.update {
            it.copy(
                isSignalRunning = nextRunning,
                isSensorStimulationRunning = false,
                statusBannerMessage = if (nextRunning) "ECU Cranking Started$demoSuffix" else "ECU Cranking Stopped$demoSuffix"
            )
        }
        if (nextRunning) {
            transmitEcuFrame()
            recordEcuStimulationHistory()
        } else {
            bluetoothController.sendStopCommand()
        }
    }

    private fun stopEcuStimulationInternal() {
        cancelBenchSequenceInternal(bannerMessage = null)
        _uiState.update { it.copy(isSignalRunning = false) }
        if (canTransmitOrSimulate()) {
            bluetoothController.sendStopCommand()
        }
    }

    fun startOrStopBenchSequence(sequence: BenchSequenceType) {
        if (_uiState.value.activeBenchSequence == sequence) {
            cancelBenchSequenceInternal(bannerMessage = "${sequence.title} stopped")
            return
        }

        if (!canTransmitOrSimulate()) {
            _uiState.update {
                it.copy(
                    showBtConnectFirstDialog = true,
                    statusBannerMessage = "Connect Bluetooth first"
                )
            }
            return
        }

        cancelBenchSequenceInternal(bannerMessage = null)

        val picked = _uiState.value.ecuPickedSensors.toMutableSet()
        if (sequence == BenchSequenceType.PEDAL_RAIL_RAMP) {
            picked.add(StimulableSensor.ACCELERATOR)
            picked.add(StimulableSensor.RAIL_PRESSURE)
        } else {
            picked.add(StimulableSensor.RAIL_PRESSURE)
        }

        val wasRunning = _uiState.value.isSignalRunning
        _uiState.update {
            it.copy(
                isSignalRunning = true,
                isSensorStimulationRunning = false,
                ecuPickedSensors = picked,
                selectedCrankingMode = CrankingModePreset.CUSTOM,
                activeBenchSequence = sequence,
                sequenceProgress = 0f,
                sequenceStatusLabel = "Starting ${sequence.title}...",
                statusBannerMessage = "Auto Sweep: ${sequence.title}"
            )
        }
        if (!wasRunning) {
            transmitEcuFrame()
            recordEcuStimulationHistory()
        }

        benchSequenceJob = viewModelScope.launch {
            val stepDelayMs = 250L
            val totalSteps = (sequence.durationMs / stepDelayMs).toInt().coerceAtLeast(1)

            for (step in 0..totalSteps) {
                if (!isActive || !canTransmitOrSimulate()) {
                    cancelBenchSequenceInternal(bannerMessage = "Sequence stopped — Connection unavailable")
                    return@launch
                }
                val fraction = step.toFloat() / totalSteps.toFloat()
                when (sequence) {
                    BenchSequenceType.CRANK_TO_IDLE -> {
                        val targetRpm = (300f + (850f - 300f) * fraction).roundToInt()
                        val targetFrp = (250f + (380f - 250f) * fraction).roundToInt()
                        applyRpmInternal(targetRpm, immediate = step == 0 || step == totalSteps)
                        applyRailPressureInternal(targetFrp, immediate = step == 0 || step == totalSteps)
                        _uiState.update {
                            it.copy(
                                sequenceProgress = fraction,
                                sequenceStatusLabel = "Crank -> Idle • $targetRpm RPM • $targetFrp bar"
                            )
                        }
                    }

                    BenchSequenceType.RPM_LOAD_SWEEP -> {
                        val tri = if (fraction <= 0.5f) fraction * 2f else (1f - fraction) * 2f
                        val targetRpm = (700f + (3500f - 700f) * tri).roundToInt()
                        val targetFrp = (350f + (1250f - 350f) * tri).roundToInt()
                        applyRpmInternal(targetRpm, immediate = step == 0 || step == totalSteps)
                        applyRailPressureInternal(targetFrp, immediate = step == 0 || step == totalSteps)
                        _uiState.update {
                            it.copy(
                                sequenceProgress = fraction,
                                sequenceStatusLabel = "Load Sweep • $targetRpm RPM • $targetFrp bar"
                            )
                        }
                    }

                    BenchSequenceType.PEDAL_RAIL_RAMP -> {
                        val tri = if (fraction <= 0.5f) fraction * 2f else (1f - fraction) * 2f
                        val targetApp = (90f * tri).roundToInt()
                        val targetFrp = (350f + (1400f - 350f) * tri).roundToInt()
                        val targetRpm = (750f + (2600f - 750f) * tri).roundToInt()
                        applyAcceleratorInternal(targetApp, immediate = step == 0 || step == totalSteps)
                        applyRailPressureInternal(targetFrp, immediate = step == 0 || step == totalSteps)
                        applyRpmInternal(targetRpm, immediate = step == 0 || step == totalSteps)
                        _uiState.update {
                            it.copy(
                                sequenceProgress = fraction,
                                sequenceStatusLabel = "Pedal $targetApp% • FRP $targetFrp bar"
                            )
                        }
                    }
                }
                if (step < totalSteps) {
                    delay(stepDelayMs)
                }
            }

            _uiState.update {
                it.copy(
                    activeBenchSequence = null,
                    sequenceProgress = 0f,
                    sequenceStatusLabel = "",
                    statusBannerMessage = "${sequence.title} complete"
                )
            }
            benchSequenceJob = null
        }
    }

    fun cancelBenchSequence() {
        cancelBenchSequenceInternal(bannerMessage = "Auto bench sequence stopped")
    }

    private fun cancelBenchSequenceInternal(bannerMessage: String?) {
        benchSequenceJob?.cancel()
        benchSequenceJob = null
        if (_uiState.value.activeBenchSequence != null || _uiState.value.sequenceStatusLabel.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    activeBenchSequence = null,
                    sequenceProgress = 0f,
                    sequenceStatusLabel = "",
                    statusBannerMessage = bannerMessage ?: it.statusBannerMessage
                )
            }
        }
    }

    fun toggleSensorStimulationStartStop() {
        if (!canTransmitOrSimulate()) {
            _uiState.update {
                it.copy(
                    isSensorStimulationRunning = false,
                    showBtConnectFirstDialog = true,
                    statusBannerMessage = "Connect Bluetooth first"
                )
            }
            return
        }

        if (!_uiState.value.isSensorStimulationRunning && _uiState.value.sensorStimulationTicked.isEmpty()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Tick sensors first to start stimulation")
            }
            return
        }

        val nextRunning = !_uiState.value.isSensorStimulationRunning
        val demoSuffix = if (_uiState.value.isDemoMode && bluetoothController.connectionState.value !is BtConnectionState.Connected) " (Demo Mode)" else ""
        _uiState.update {
            it.copy(
                isSensorStimulationRunning = nextRunning,
                isSignalRunning = false,
                statusBannerMessage = if (nextRunning) "Sensor Stimulation Started$demoSuffix" else "Sensor Stimulation Stopped$demoSuffix"
            )
        }
        if (nextRunning) {
            transmitSensorOnlyFrame()
            recordSensorStimulationHistory()
        } else {
            bluetoothController.sendStopCommand()
        }
    }

    /**
     * RESET (0): Stops output, zeros RPM, FRP, VSS, and APP, resets Cam Polarity to Normal,
     * clears DTCs, and sends STOP\n, RPM:0\n, FRP:0\n, VSS:0\n, APP:0\n, CAMINV:0\n when connected or in Demo Mode.
     */
    fun resetAllValuesToZero() {
        cancelBenchSequenceInternal(bannerMessage = null)
        val hadDtcs = _uiState.value.activeObdFaults.isNotEmpty()
        _uiState.update {
            it.copy(
                rpm = 0,
                railPressure = 0,
                ectTemp = 0,
                vehicleSpeed = 0,
                accelerator = 0,
                camPolarityInverted = false,
                activeObdFaults = emptySet(),
                isSignalRunning = false,
                isSensorStimulationRunning = false,
                statusBannerMessage = "RESET COMPLETED: ALL VALUES SET TO 0"
            )
        }
        if (canTransmitOrSimulate()) {
            bluetoothController.sendResetZeroSequence(clearDtc = hadDtcs)
        }
    }

    fun dismissBtConnectFirstDialog() {
        _uiState.update { it.copy(showBtConnectFirstDialog = false) }
    }

    private fun transmitEcuFrame() {
        val s = _uiState.value
        val picked = s.ecuPickedSensors
        bluetoothController.sendEcuFrame(
            arduinoVehId = s.selectedVehicle.arduinoVehId,
            internalCrankPattern = s.selectedVehicle.crankPattern,
            rpm = s.rpm,
            railBar = s.railPressure,
            ectCelsius = if (StimulableSensor.COOLANT_TEMP in picked) s.ectTemp else s.selectedVehicle.defaultEct,
            speedKmh = if (StimulableSensor.VEHICLE_SPEED in picked) s.vehicleSpeed else 0,
            accelPercent = if (StimulableSensor.ACCELERATOR in picked) s.accelerator else 0,
            camSyncEnabled = s.camSyncEnabled,
            camPolarityInverted = s.camPolarityInverted,
            injectorPulseEnabled = s.injectorPulseEnabled,
            isRunning = s.isSignalRunning
        )
    }

    private fun transmitSensorOnlyFrame() {
        val s = _uiState.value
        bluetoothController.sendSensorOnlyFrame(
            selectedSensors = s.sensorStimulationTicked.map { it.id }.toSet(),
            railBar = s.railPressure,
            accelPercent = s.accelerator,
            ectCelsius = s.ectTemp,
            speedKmh = s.vehicleSpeed,
            isRunning = s.isSensorStimulationRunning
        )
    }

    fun setShowBtQuickSheet(show: Boolean) {
        if (show) {
            bluetoothController.refreshPairedDevices()
        }
        _uiState.update { it.copy(showBtQuickSheet = show) }
    }

    fun openSavePresetDialog() {
        _uiState.update { it.copy(showSaveDialog = true) }
    }

    fun dismissSavePresetDialog() {
        _uiState.update { it.copy(showSaveDialog = false) }
    }

    fun saveCurrentPreset(customName: String) {
        val s = _uiState.value
        val finalName = customName.trim().ifEmpty {
            "${s.selectedVehicle.brand} ${s.selectedVehicle.modelName} @ ${s.rpm} RPM"
        }
        viewModelScope.launch {
            repository.savePreset(
                EcuPresetEntity(
                    presetName = finalName,
                    vehicleId = s.selectedVehicle.id,
                    brand = s.selectedVehicle.brand,
                    modelName = s.selectedVehicle.modelName,
                    rpm = s.rpm,
                    railPressure = s.railPressure,
                    ectTemp = s.ectTemp,
                    vehicleSpeed = s.vehicleSpeed,
                    accelerator = s.accelerator,
                    camSyncEnabled = s.camSyncEnabled,
                    camPolarityInverted = s.camPolarityInverted,
                    injectorPulseEnabled = s.injectorPulseEnabled
                )
            )
            _uiState.update {
                it.copy(
                    showSaveDialog = false,
                    statusBannerMessage = "Preset '$finalName' saved"
                )
            }
        }
    }

    fun loadPreset(preset: EcuPresetEntity) {
        val vehicle = VehicleCatalog.findById(preset.vehicleId)
        _uiState.update {
            it.copy(
                selectedVehicle = vehicle,
                selectedBrandFilter = vehicle.brand,
                selectedCrankingMode = CrankingModePreset.CUSTOM,
                rpm = preset.rpm.coerceIn(RPM_MIN, RPM_MAX),
                railPressure = preset.railPressure.coerceIn(RAIL_MIN, RAIL_MAX),
                ectTemp = preset.ectTemp.coerceIn(ECT_MIN, ECT_MAX),
                vehicleSpeed = preset.vehicleSpeed.coerceIn(SPEED_MIN, SPEED_MAX),
                accelerator = preset.accelerator.coerceIn(ACCEL_MIN, ACCEL_MAX),
                camSyncEnabled = preset.camSyncEnabled,
                camPolarityInverted = preset.camPolarityInverted,
                injectorPulseEnabled = preset.injectorPulseEnabled,
                currentRoute = AppRoute.EcuControlDeck,
                statusBannerMessage = "Loaded preset: ${preset.presetName}"
            )
        }
        if (canTransmitOrSimulate()) {
            bluetoothController.sendVehicleSelectCommand(vehicle.arduinoVehId)
            bluetoothController.sendCamPolarityCommand(preset.camPolarityInverted)
        }
    }

    fun deletePreset(id: Int) {
        viewModelScope.launch {
            repository.deletePreset(id)
        }
    }

    private fun recordEcuStimulationHistory() {
        val s = _uiState.value
        val pickedSummary = if (s.ecuPickedSensors.isEmpty()) {
            "No Extra Sensors"
        } else {
            s.ecuPickedSensors.joinToString(", ") { sensor ->
                "${sensor.shortLabel}: ${getSensorValue(sensor)} ${sensor.unit}"
            }
        }
        val dtcSuffix = if (s.activeObdFaults.isNotEmpty()) {
            " • DTC: ${s.activeObdFaults.joinToString(",") { it.code }}"
        } else {
            ""
        }
        viewModelScope.launch {
            historyRepository.addEntry(
                StimulationHistoryEntity(
                    modeType = "ECU STIMULATION",
                    vehicleLabel = "${s.selectedVehicle.brand} ${s.selectedVehicle.modelName}",
                    summary = "VEH:${s.selectedVehicle.arduinoVehId} • ${s.rpm} RPM • ${s.railPressure} bar • $pickedSummary$dtcSuffix",
                    rpm = s.rpm,
                    railPressure = s.railPressure,
                    sensorCount = s.ecuPickedSensors.size
                )
            )
        }
    }

    private fun recordSensorStimulationHistory() {
        val s = _uiState.value
        val sensorSummary = s.sensorStimulationTicked.joinToString(", ") { sensor ->
            "${sensor.shortLabel}: ${getSensorValue(sensor)} ${sensor.unit}"
        }
        viewModelScope.launch {
            historyRepository.addEntry(
                StimulationHistoryEntity(
                    modeType = "SENSOR STIMULATION",
                    vehicleLabel = "Sensor Only (No Crank / Cam)",
                    summary = sensorSummary.ifEmpty { "No Sensors Selected" },
                    rpm = 0,
                    railPressure = if (StimulableSensor.RAIL_PRESSURE in s.sensorStimulationTicked) s.railPressure else 0,
                    sensorCount = s.sensorStimulationTicked.size
                )
            )
        }
    }

    fun deleteHistoryEntry(id: Int) {
        viewModelScope.launch {
            historyRepository.deleteEntry(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun refreshBluetoothDevices() {
        bluetoothController.refreshPairedDevices()
    }

    fun startBtDiscoveryScan() {
        bluetoothController.startDiscoveryScan()
    }

    fun stopBtDiscoveryScan() {
        bluetoothController.stopDiscoveryScan()
    }

    fun quickConnectHc05() {
        bluetoothController.quickConnectHc05()
    }

    fun pairAndConnectHc05(device: BtDeviceItem) {
        bluetoothController.pairAndConnectDevice(device)
    }

    fun connectHc05(device: BtDeviceItem) {
        bluetoothController.connectToDevice(device)
    }

    fun disconnectHc05() {
        bluetoothController.disconnect()
    }

    fun setAutoReconnect(enabled: Boolean) {
        bluetoothController.setAutoReconnect(enabled)
    }

    fun setSerialPacketMode(mode: SerialPacketMode) {
        bluetoothController.setSerialPacketMode(mode)
    }

    fun sendCustomSerialCommand(cmd: String) {
        bluetoothController.sendCustomRawCommand(cmd)
    }

    fun sendTestPing() {
        if (!canTransmitOrSimulate()) {
            _uiState.update {
                it.copy(
                    showBtConnectFirstDialog = true,
                    statusBannerMessage = "Connect Bluetooth first"
                )
            }
            return
        }
        bluetoothController.sendTestPing()
        val isDemo = _uiState.value.isDemoMode && bluetoothController.connectionState.value !is BtConnectionState.Connected
        _uiState.update {
            it.copy(
                statusBannerMessage = if (isDemo) "PING simulated (Demo Mode)" else "PING sent to bench unit"
            )
        }
    }

    fun clearBtLogs() {
        bluetoothController.clearLogs()
    }
}
