package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluetooth.BtConnectionState
import com.example.ui.BootLoadingScreen
import com.example.ui.CategoryVehiclesScreen
import com.example.ui.ContactScreen
import com.example.ui.DemoModeScreen
import com.example.ui.DeviceScreen
import com.example.ui.EcuControlDeckScreen
import com.example.ui.HardwarePinoutScreen
import com.example.ui.Hc05ConnectionBottomSheet
import com.example.ui.HomeScreen
import com.example.ui.LogoSplashScreen
import com.example.ui.ObdFaultInjectorBottomSheet
import com.example.ui.SavedPresetsScreen
import com.example.ui.SensorStimulationScreen
import com.example.ui.SettingsScreen
import com.example.ui.StimulationHistoryScreen
import com.example.ui.VehicleCategoriesScreen
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.CardElevatedSurface
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MetalHighlightEdge
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.StopRed
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AppRoute
import com.example.viewmodel.BootStage
import com.example.viewmodel.EcuLabViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AkEcuStimulatorApp()
            }
        }
    }
}

@Composable
fun AkEcuStimulatorApp(
    viewModel: EcuLabViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val btState by viewModel.btConnectionState.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val isBtScanning by viewModel.isBtScanning.collectAsStateWithLifecycle()
    val autoReconnect by viewModel.autoReconnect.collectAsStateWithLifecycle()
    val packetMode by viewModel.packetMode.collectAsStateWithLifecycle()
    val txLog by viewModel.txLog.collectAsStateWithLifecycle()
    val packetsSent by viewModel.packetsSentCount.collectAsStateWithLifecycle()
    val packetsReceived by viewModel.packetsReceivedCount.collectAsStateWithLifecycle()
    val lastArduinoAck by viewModel.lastArduinoAck.collectAsStateWithLifecycle()
    val savedPresets by viewModel.savedPresets.collectAsStateWithLifecycle()
    val stimulationHistory by viewModel.stimulationHistory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (uiState.bootStage == BootStage.Ready && uiState.currentRoute != AppRoute.Home) {
        BackHandler {
            viewModel.navigateBack()
        }
    }

    Crossfade(
        targetState = uiState.bootStage,
        animationSpec = tween(300),
        label = "boot_stage_transition"
    ) { stage ->
        when (stage) {
            BootStage.LogoSplash -> LogoSplashScreen()
            BootStage.BootLoading -> BootLoadingScreen()
            BootStage.Ready -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = DeepObsidian,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        AkBottomNavBar(
                            currentRoute = uiState.currentRoute,
                            isDemoActive = uiState.isDemoMode && btState !is BtConnectionState.Connected,
                            onSelectHome = { viewModel.navigateHome() },
                            onSelectEcu = { viewModel.openEcuStimulation() },
                            onSelectSensors = { viewModel.openSensorStimulation() },
                            onSelectDemo = { viewModel.navigateTo(AppRoute.DemoMode) },
                            onSelectSettings = { viewModel.navigateTo(AppRoute.Settings) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (uiState.currentRoute) {
                            AppRoute.Home -> {
                                HomeScreen(
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    packetsSent = packetsSent,
                                    packetsReceived = packetsReceived,
                                    lastArduinoAck = lastArduinoAck,
                                    favoriteVehicleIds = uiState.favoriteVehicleIds,
                                    recentVehicleIds = uiState.recentVehicleIds,
                                    onTryAutoConnectBt = { viewModel.tryBluetoothAutoConnect() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onSendQuickPing = { viewModel.sendTestPing() },
                                    onOpenDemoMode = { viewModel.navigateTo(AppRoute.DemoMode) },
                                    onOpenSettings = { viewModel.navigateTo(AppRoute.Settings) },
                                    onSelectEcuStimulation = { viewModel.openEcuStimulation() },
                                    onSelectSensorStimulation = { viewModel.openSensorStimulation() },
                                    onQuickSelectVehicle = { viewModel.selectVehicle(it) }
                                )
                            }

                            AppRoute.EcuCategories -> {
                                VehicleCategoriesScreen(
                                    selectedVehicle = uiState.selectedVehicle,
                                    searchQuery = uiState.vehicleSearchQuery,
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    favoriteVehicleIds = uiState.favoriteVehicleIds.toSet(),
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onSelectCategory = { viewModel.selectVehicleCategory(it) },
                                    onSearchQueryChange = { viewModel.updateVehicleSearchQuery(it) },
                                    onSelectVehicle = { viewModel.selectVehicle(it) },
                                    onToggleFavorite = { viewModel.toggleFavoriteVehicle(it.id) }
                                )
                            }

                            AppRoute.CategoryVehicles -> {
                                CategoryVehiclesScreen(
                                    category = uiState.selectedCategory,
                                    selectedBrandFilter = uiState.selectedBrandFilter,
                                    searchQuery = uiState.vehicleSearchQuery,
                                    selectedVehicle = uiState.selectedVehicle,
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    favoriteVehicleIds = uiState.favoriteVehicleIds.toSet(),
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onSelectBrandFilter = { viewModel.selectBrandFilter(it) },
                                    onSearchQueryChange = { viewModel.updateVehicleSearchQuery(it) },
                                    onSelectVehicle = { viewModel.selectVehicle(it) },
                                    onToggleFavorite = { viewModel.toggleFavoriteVehicle(it.id) }
                                )
                            }

                            AppRoute.EcuControlDeck -> {
                                EcuControlDeckScreen(
                                    uiState = uiState,
                                    btState = btState,
                                    lastArduinoAck = lastArduinoAck,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onSwitchVehicle = { viewModel.openEcuStimulation() },
                                    onSelectCrankingMode = { viewModel.selectCrankingMode(it) },
                                    onRpmChange = { rpm, immediate -> viewModel.updateRpm(rpm, immediate) },
                                    onRailChange = { rail, immediate -> viewModel.updateRailPressure(rail, immediate) },
                                    onCamSyncToggle = { viewModel.toggleCamSync(it) },
                                    onCamPolarityChange = { viewModel.setCamPolarityInverted(it) },
                                    onToggleSensorPick = { viewModel.toggleEcuPickedSensor(it) },
                                    onSensorValueChange = { sensor, v, immediate ->
                                        viewModel.updateSensorValue(sensor, v, immediate)
                                    },
                                    onOpenObdFaultSheet = { viewModel.setShowObdFaultSheet(true) },
                                    onToggleObdFault = { viewModel.toggleObdFault(it) },
                                    onGenerateRandomObdFault = { viewModel.generateRandomObdFault() },
                                    onClearAllObdFaults = { viewModel.clearAllObdFaults() },
                                    onToggleStartStop = { viewModel.toggleEcuStartStop() },
                                    onResetAllToZero = { viewModel.resetAllValuesToZero() },
                                    onTapSavePreset = { viewModel.openSavePresetDialog() },
                                    onSavePresetConfirm = { viewModel.saveCurrentPreset(it) },
                                    onDismissSaveDialog = { viewModel.dismissSavePresetDialog() },
                                    onOpenPinout = { viewModel.openHardwarePinout() },
                                    isFavorite = uiState.selectedVehicle.id in uiState.favoriteVehicleIds,
                                    onToggleFavorite = { viewModel.toggleFavoriteVehicle(uiState.selectedVehicle.id) },
                                    onToggleScopeExpand = { viewModel.toggleScopeExpanded() },
                                    onStartOrStopSequence = { viewModel.startOrStopBenchSequence(it) },
                                    onCancelSequence = { viewModel.cancelBenchSequence() }
                                )
                            }

                            AppRoute.SensorStimulation -> {
                                SensorStimulationScreen(
                                    uiState = uiState,
                                    btState = btState,
                                    lastArduinoAck = lastArduinoAck,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onToggleTickSensor = { viewModel.toggleSensorStimulationTick(it) },
                                    onSensorValueChange = { sensor, v, immediate ->
                                        viewModel.updateSensorValue(sensor, v, immediate)
                                    },
                                    onToggleStartStop = { viewModel.toggleSensorStimulationStartStop() },
                                    onResetAllToZero = { viewModel.resetAllValuesToZero() },
                                    onOpenPinout = { viewModel.openHardwarePinout() }
                                )
                            }

                            AppRoute.BluetoothDevices -> {
                                DeviceScreen(
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    pairedDevices = pairedDevices,
                                    discoveredDevices = discoveredDevices,
                                    isScanning = isBtScanning,
                                    autoReconnect = autoReconnect,
                                    packetMode = packetMode,
                                    txLog = txLog,
                                    packetsSent = packetsSent,
                                    packetsReceived = packetsReceived,
                                    lastDeviceAck = lastArduinoAck,
                                    onRefreshPairedDevices = { viewModel.refreshBluetoothDevices() },
                                    onStartDiscoveryScan = { viewModel.startBtDiscoveryScan() },
                                    onStopDiscoveryScan = { viewModel.stopBtDiscoveryScan() },
                                    onConnectDevice = { viewModel.connectHc05(it) },
                                    onPairAndConnectDevice = { viewModel.pairAndConnectHc05(it) },
                                    onDisconnect = { viewModel.disconnectHc05() },
                                    onToggleAutoReconnect = { viewModel.setAutoReconnect(it) },
                                    onSelectPacketMode = { viewModel.setSerialPacketMode(it) },
                                    onSendCustomCommand = { viewModel.sendCustomSerialCommand(it) },
                                    onSendTestPing = { viewModel.sendTestPing() },
                                    onClearLogs = { viewModel.clearBtLogs() },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            AppRoute.SavedPresets -> {
                                SavedPresetsScreen(
                                    presets = savedPresets,
                                    onLoadPreset = { viewModel.loadPreset(it) },
                                    onDeletePreset = { viewModel.deletePreset(it) },
                                    onBack = { viewModel.navigateBack() }
                                )
                            }

                            AppRoute.StimulationHistory -> {
                                StimulationHistoryScreen(
                                    historyEntries = stimulationHistory,
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onDeleteEntry = { viewModel.deleteHistoryEntry(it) },
                                    onClearAll = { viewModel.clearAllHistory() }
                                )
                            }

                            AppRoute.ContactInfo -> {
                                ContactScreen(
                                    btState = btState,
                                    isDemoMode = uiState.isDemoMode,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) }
                                )
                            }

                            AppRoute.HardwarePinout -> {
                                HardwarePinoutScreen(
                                    uiState = uiState,
                                    btState = btState,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) }
                                )
                            }

                            AppRoute.DemoMode -> {
                                DemoModeScreen(
                                    uiState = uiState,
                                    btState = btState,
                                    txLog = txLog,
                                    packetsSent = packetsSent,
                                    packetsReceived = packetsReceived,
                                    lastArduinoAck = lastArduinoAck,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSheet = { viewModel.setShowBtQuickSheet(true) },
                                    onToggleDemoMode = { viewModel.toggleDemoMode(it) },
                                    onOpenVehicleList = { viewModel.openEcuStimulation() },
                                    onOpenControlDeck = { viewModel.openControlDeckDirect() },
                                    onOpenSensorStimulation = { viewModel.openSensorStimulation() },
                                    onSendTestPing = { viewModel.sendTestPing() },
                                    onClearLogs = { viewModel.clearBtLogs() }
                                )
                            }

                            AppRoute.Settings -> {
                                SettingsScreen(
                                    btState = btState,
                                    autoReconnect = autoReconnect,
                                    isDemoMode = uiState.isDemoMode,
                                    onToggleDemoMode = { viewModel.toggleDemoMode(it) },
                                    onToggleAutoReconnect = { viewModel.setAutoReconnect(it) },
                                    onBack = { viewModel.navigateBack() },
                                    onOpenBluetoothSettings = { viewModel.navigateTo(AppRoute.BluetoothDevices) },
                                    onOpenSavedPresets = { viewModel.navigateTo(AppRoute.SavedPresets) },
                                    onOpenHistory = { viewModel.navigateTo(AppRoute.StimulationHistory) },
                                    onOpenHardwarePinout = { viewModel.openHardwarePinout() },
                                    onOpenContact = { viewModel.navigateTo(AppRoute.ContactInfo) }
                                )
                            }
                        }
                    }

                    if (uiState.showBtQuickSheet) {
                        Hc05ConnectionBottomSheet(
                            btState = btState,
                            pairedDevices = pairedDevices,
                            discoveredDevices = discoveredDevices,
                            isScanning = isBtScanning,
                            packetsSent = packetsSent,
                            packetsReceived = packetsReceived,
                            onDismiss = { viewModel.setShowBtQuickSheet(false) },
                            onStartScan = { viewModel.startBtDiscoveryScan() },
                            onStopScan = { viewModel.stopBtDiscoveryScan() },
                            onConnectPaired = {
                                viewModel.connectHc05(it)
                                viewModel.setShowBtQuickSheet(false)
                            },
                            onPairAndConnect = {
                                viewModel.pairAndConnectHc05(it)
                            },
                            onDisconnect = { viewModel.disconnectHc05() },
                            onSendTestPing = { viewModel.sendTestPing() },
                            onGoToDeviceTab = {
                                viewModel.setShowBtQuickSheet(false)
                                viewModel.navigateTo(AppRoute.BluetoothDevices)
                            }
                        )
                    }

                    if (uiState.showObdFaultSheet) {
                        ObdFaultInjectorBottomSheet(
                            activeFaults = uiState.activeObdFaults,
                            onToggleFault = { viewModel.toggleObdFault(it) },
                            onGenerateRandomFault = { viewModel.generateRandomObdFault() },
                            onClearAllFaults = { viewModel.clearAllObdFaults() },
                            onDismiss = { viewModel.setShowObdFaultSheet(false) }
                        )
                    }

                    if (uiState.showBtConnectFirstDialog) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissBtConnectFirstDialog() },
                            containerColor = CardElevatedSurface,
                            titleContentColor = TextWhite,
                            textContentColor = TextSecondary,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.BluetoothDisabled,
                                    contentDescription = "Connect Bluetooth First",
                                    tint = StopRed
                                )
                            },
                            title = {
                                Text(
                                    text = "Connect Bluetooth first",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = "Bluetooth hardware is not connected. Connect your AK ECU Stimulator Bluetooth unit, or turn on Demo Mode to test without hardware.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        viewModel.dismissBtConnectFirstDialog()
                                        viewModel.setShowBtQuickSheet(true)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                    modifier = Modifier.testTag("bt_connect_first_open_bt")
                                ) {
                                    Text("CONNECT BLUETOOTH", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { viewModel.toggleDemoMode(true) },
                                        modifier = Modifier.testTag("bt_connect_first_enable_demo")
                                    ) {
                                        Text("ENABLE DEMO", color = WarningAmber, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = { viewModel.dismissBtConnectFirstDialog() }) {
                                        Text("CLOSE", color = TextSecondary)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AkBottomNavBar(
    currentRoute: AppRoute,
    isDemoActive: Boolean,
    onSelectHome: () -> Unit,
    onSelectEcu: () -> Unit,
    onSelectSensors: () -> Unit,
    onSelectDemo: () -> Unit,
    onSelectSettings: () -> Unit
) {
    val isEcuRoute = currentRoute in listOf(
        AppRoute.EcuCategories,
        AppRoute.CategoryVehicles,
        AppRoute.EcuControlDeck
    )
    val isSettingsRoute = currentRoute in listOf(
        AppRoute.Settings,
        AppRoute.BluetoothDevices,
        AppRoute.SavedPresets,
        AppRoute.StimulationHistory,
        AppRoute.ContactInfo,
        AppRoute.HardwarePinout
    )

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MetalHighlightEdge)
        )
        NavigationBar(
            containerColor = CardDarkSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            val navItems = listOf(
                Triple("Home", currentRoute == AppRoute.Home, Pair(Icons.Filled.Home, Icons.Outlined.Home)) to onSelectHome,
                Triple("ECU", isEcuRoute, Pair(Icons.Filled.Memory, Icons.Outlined.Memory)) to onSelectEcu,
                Triple("Sensors", currentRoute == AppRoute.SensorStimulation, Pair(Icons.Filled.Sensors, Icons.Outlined.Sensors)) to onSelectSensors,
                Triple("Demo", currentRoute == AppRoute.DemoMode, Pair(Icons.Filled.Science, Icons.Outlined.Science)) to onSelectDemo,
                Triple("Settings", isSettingsRoute, Pair(Icons.Filled.Settings, Icons.Outlined.Settings)) to onSelectSettings
            )

            navItems.forEach { (meta, onClick) ->
                val (label, selected, icons) = meta
                val activeColor = if (label == "Demo" && isDemoActive) WarningAmber else CyanGlow
                val inactiveDemoColor = if (label == "Demo" && isDemoActive) WarningAmber else TextSecondary
                NavigationBarItem(
                    selected = selected,
                    onClick = onClick,
                    icon = {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeColor,
                        selectedTextColor = activeColor,
                        indicatorColor = RecessedWell,
                        unselectedIconColor = inactiveDemoColor,
                        unselectedTextColor = inactiveDemoColor
                    ),
                    modifier = Modifier.testTag("nav_tab_${label.lowercase()}")
                )
            }
        }
    }
}
