package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BtConnectionState
import com.example.data.BenchSequenceType
import com.example.data.ObdFaultCode
import com.example.data.StimulableSensor
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrushedMetalBottom
import com.example.ui.theme.ButtonDarkSurface
import com.example.ui.theme.CardDarkSurface
import com.example.ui.theme.CardElevatedSurface
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlossGreenBottom
import com.example.ui.theme.GlossGreenTop
import com.example.ui.theme.GlossRedBottom
import com.example.ui.theme.GlossRedTop
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MetalHighlightEdge
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenBg
import com.example.ui.theme.StopRed
import com.example.ui.theme.TealReadout
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TitaniumSilver
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.brushedMetalPanel
import com.example.ui.theme.carbonFiberBackground
import com.example.viewmodel.CrankingModePreset
import com.example.viewmodel.EcuControlUiState
import com.example.viewmodel.EcuLabViewModel
import kotlin.math.roundToInt

/**
 * Unified Single-Page ECU Control Deck:
 * - Active Vehicle Banner with VEH:<id> Arduino firmware tag + quick SWITCH button
 * - Live Running / Ready Status + Arduino RX acknowledgment badge (NEVER displays "via Bluetooth")
 * - Quick Cranking Modes (MODE 1 / MODE 2 / MODE 3 / CUSTOM) + Cam Sync Switch
 * - Engine RPM (0 - 4500 RPM) & Rail Pressure FRP (0 - 1800 bar / 0.50V - 4.50V)
 * - Unrestricted Multi-Sensor Picker & Live Tuning Sliders (ECT -10..120 °C, VSS 0..160 km/h, MAP, MAF)
 * - OBD-II Diagnostic Fault Injector Strip + Expandable DTC Matrix
 * - Docked Footer with RESET (0) and START / STOP
 */
@Composable
fun EcuControlDeckScreen(
    uiState: EcuControlUiState,
    btState: BtConnectionState,
    lastArduinoAck: String?,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onSwitchVehicle: () -> Unit,
    onSelectCrankingMode: (CrankingModePreset) -> Unit,
    onRpmChange: (Int, Boolean) -> Unit,
    onRailChange: (Int, Boolean) -> Unit,
    onCamSyncToggle: (Boolean) -> Unit,
    onCamPolarityChange: (Boolean) -> Unit,
    onToggleSensorPick: (StimulableSensor) -> Unit,
    onSensorValueChange: (StimulableSensor, Int, Boolean) -> Unit,
    onOpenObdFaultSheet: () -> Unit,
    onToggleObdFault: (ObdFaultCode) -> Unit,
    onGenerateRandomObdFault: () -> Unit,
    onClearAllObdFaults: () -> Unit,
    onToggleStartStop: () -> Unit,
    onResetAllToZero: () -> Unit,
    onTapSavePreset: () -> Unit,
    onSavePresetConfirm: (String) -> Unit,
    onDismissSaveDialog: () -> Unit,
    onOpenPinout: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onToggleScopeExpand: () -> Unit = {},
    onStartOrStopSequence: (BenchSequenceType) -> Unit = {},
    onCancelSequence: () -> Unit = {}
) {
    val isRunning = uiState.isSignalRunning
    val frpVoltageText = StimulableSensor.frpVoltageString(uiState.railPressure)
    var showInlineDtcMatrix by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("ecu_control_deck_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "ECU CONTROL DECK",
                btState = btState,
                isDemoMode = uiState.isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "control_deck_back_button",
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onOpenPinout,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RecessedWell)
                                .border(1.dp, BorderSubtle, CircleShape)
                                .testTag("control_deck_pinout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeveloperBoard,
                                contentDescription = "Arduino Hardware Pinout",
                                tint = GoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onTapSavePreset,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RecessedWell)
                                .border(1.dp, BorderSubtle, CircleShape)
                                .testTag("save_preset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Save ECU Preset",
                                tint = CyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Active Vehicle Banner Card + Live Status & RX Acknowledgment
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .brushedMetalPanel(
                                cornerRadius = 16.dp,
                                borderColor = if (isRunning) SignalGreen else BorderSubtle,
                                borderWidth = if (isRunning) 1.5.dp else 1.dp,
                                elevated = true
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSwitchVehicle() }
                                .testTag("deck_selected_vehicle_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isLightStudio = isLightStudioVehicleDrawable(uiState.selectedVehicle)
                            Image(
                                painter = painterResource(id = vehiclePreviewDrawable(uiState.selectedVehicle)),
                                contentDescription = uiState.selectedVehicle.modelName,
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isLightStudio) Color.White else RecessedWell)
                                    .border(1.dp, CyanGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(if (isLightStudio) 3.dp else 0.dp),
                                contentScale = if (isLightStudio) ContentScale.Fit else ContentScale.Crop
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VehicleBrandBadge(brand = uiState.selectedVehicle.brand, sizeDp = 18.dp)
                                    Text(
                                        text = uiState.selectedVehicle.brand,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CyanGlow,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(RecessedWell)
                                            .border(1.dp, CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "VEH:${uiState.selectedVehicle.arduinoVehId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TealReadout,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = uiState.selectedVehicle.modelName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.selectedVehicle.ecuSystem,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RecessedWell)
                                        .border(
                                            1.dp,
                                            if (isFavorite) GoldAccent.copy(alpha = 0.75f) else BorderSubtle,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .testTag("control_deck_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = if (isFavorite) "Unpin Vehicle" else "Pin Vehicle",
                                        tint = if (isFavorite) GoldAccent else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RecessedWell)
                                        .border(1.dp, CyanGlow.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .clickable { onSwitchVehicle() }
                                        .padding(horizontal = 10.dp)
                                        .testTag("switch_vehicle_button"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = "Switch Vehicle",
                                        tint = CyanGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "SWITCH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanGlow,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        // Compact Telemetry Readout Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RunMetricBox("RPM", "${uiState.rpm}", CyanGlow, Modifier.weight(1f))
                            RunMetricBox(
                                "FRP",
                                "${uiState.railPressure} bar • $frpVoltageText",
                                GoldAccent,
                                Modifier.weight(1.35f)
                            )
                            RunMetricBox(
                                "SENSORS",
                                "${uiState.ecuPickedSensors.size} Active",
                                SignalGreen,
                                Modifier.weight(0.95f)
                            )
                        }

                        // Running Status Pill + Live Arduino RX Ack Strip (NO "via Bluetooth")
                        val isDemoActive = uiState.isDemoMode && btState !is BtConnectionState.Connected
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isRunning) SignalGreenBg else RecessedWell)
                                    .border(
                                        1.dp,
                                        when {
                                            isRunning -> SignalGreen
                                            isDemoActive -> WarningAmber.copy(alpha = 0.75f)
                                            else -> BorderSubtle
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("ecu_run_status_pill"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isDemoActive && isRunning -> "DEMO • RUNNING..."
                                        isRunning -> "RUNNING..."
                                        isDemoActive -> "DEMO • READY"
                                        else -> "READY TO START"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isRunning -> SignalGreen
                                        isDemoActive -> WarningAmber
                                        else -> TitaniumSilver
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    maxLines = 1
                                )
                            }

                            if (!lastArduinoAck.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF062738))
                                        .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("arduino_rx_ack_pill"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "RX: $lastArduinoAck",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TealReadout,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Dual-Channel Crank/Cam Oscilloscope Visualizer
                item {
                    LiveSignalScopeCard(
                        vehicle = uiState.selectedVehicle,
                        rpm = uiState.rpm,
                        railPressure = uiState.railPressure,
                        accelerator = uiState.accelerator,
                        camSyncEnabled = uiState.camSyncEnabled,
                        camPolarityInverted = uiState.camPolarityInverted,
                        isRunning = isRunning,
                        isExpanded = uiState.isScopeExpanded,
                        onToggleExpand = onToggleScopeExpand
                    )
                }

                // CRANKING MODES Header
                item {
                    Text(
                        text = "CRANKING MODES",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3 Preset Cranking Modes + Custom Mode (2x2 Grid)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrankingModeCard(
                                mode = CrankingModePreset.MODE_1,
                                subtitle = "300 RPM • 250 bar",
                                isSelected = uiState.selectedCrankingMode == CrankingModePreset.MODE_1,
                                onClick = { onSelectCrankingMode(CrankingModePreset.MODE_1) },
                                modifier = Modifier.weight(1f)
                            )
                            CrankingModeCard(
                                mode = CrankingModePreset.MODE_2,
                                subtitle = "700 RPM • 350 bar",
                                isSelected = uiState.selectedCrankingMode == CrankingModePreset.MODE_2,
                                onClick = { onSelectCrankingMode(CrankingModePreset.MODE_2) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrankingModeCard(
                                mode = CrankingModePreset.MODE_3,
                                subtitle = "1200 RPM • 600 bar",
                                isSelected = uiState.selectedCrankingMode == CrankingModePreset.MODE_3,
                                onClick = { onSelectCrankingMode(CrankingModePreset.MODE_3) },
                                modifier = Modifier.weight(1f)
                            )
                            CrankingModeCard(
                                mode = CrankingModePreset.CUSTOM,
                                subtitle = "Custom Control",
                                isSelected = uiState.selectedCrankingMode == CrankingModePreset.CUSTOM,
                                onClick = { onSelectCrankingMode(CrankingModePreset.CUSTOM) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Automated Bench Test Sweep Sequences
                item {
                    AutoBenchSequenceSection(
                        activeSequence = uiState.activeBenchSequence,
                        sequenceProgress = uiState.sequenceProgress,
                        sequenceStatusLabel = uiState.sequenceStatusLabel,
                        onStartOrStopSequence = onStartOrStopSequence,
                        onCancelSequence = onCancelSequence
                    )
                }

                // Engine RPM Slider (0 - 4500 RPM)
                item {
                    ParameterSliderCard(
                        title = "Engine RPM",
                        rangeLabel = "(${EcuLabViewModel.RPM_MIN} - ${EcuLabViewModel.RPM_MAX} RPM)",
                        value = uiState.rpm,
                        unit = "RPM",
                        minRange = EcuLabViewModel.RPM_MIN,
                        maxRange = EcuLabViewModel.RPM_MAX,
                        step = 25,
                        icon = Icons.Default.Speed,
                        iconColor = Color(0xFFFF6E40),
                        trackColor = CyanGlow,
                        testTagPrefix = "param_rpm",
                        onSlide = { onRpmChange(it, false) },
                        onSlideFinished = { onRpmChange(uiState.rpm, true) },
                        onStep = { onRpmChange(it, true) }
                    )
                }

                // Rail Pressure (FRP) Slider (0 - 1800 bar + 0.50V - 4.50V)
                item {
                    ParameterSliderCard(
                        title = "Rail Pressure (FRP)",
                        rangeLabel = "(${EcuLabViewModel.RAIL_MIN} - ${EcuLabViewModel.RAIL_MAX} bar • 0.50V - 4.50V)",
                        value = uiState.railPressure,
                        unit = "bar",
                        extraReadoutBadge = frpVoltageText,
                        minRange = EcuLabViewModel.RAIL_MIN,
                        maxRange = EcuLabViewModel.RAIL_MAX,
                        step = 10,
                        icon = Icons.Default.Tune,
                        iconColor = GoldAccent,
                        trackColor = Color(0xFFFF8C24),
                        testTagPrefix = "param_rail",
                        onSlide = { onRailChange(it, false) },
                        onSlideFinished = { onRailChange(uiState.railPressure, true) },
                        onStep = { onRailChange(it, true) }
                    )
                }

                // Cam Sync Switch (CAM:1 / CAM:0) + Cam Polarity Segmented Toggle (CAMINV:0 / CAMINV:1)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .brushedMetalPanel(cornerRadius = 14.dp, borderColor = BorderSubtle)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = "Cam Sync",
                                    tint = if (uiState.camSyncEnabled) SignalGreen else TextMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Camshaft Sync Signal",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (uiState.camSyncEnabled) "Enabled with Crank (CAM:1)" else "Crank Only (CAM:0)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.camSyncEnabled) SignalGreen else TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.camSyncEnabled,
                                onCheckedChange = onCamSyncToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextWhite,
                                    checkedTrackColor = SignalGreen
                                ),
                                modifier = Modifier.testTag("cam_sync_switch")
                            )
                        }

                        // Compact Segmented Toggle: Cam Polarity: NORMAL | INVERTED
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RecessedWell)
                                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cam Polarity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (uiState.camPolarityInverted) "Inverted (CAMINV:1)" else "Normal (CAMINV:0)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.camPolarityInverted) WarningAmber else CyanGlow
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(DeepObsidian)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(9.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val isNormal = !uiState.camPolarityInverted
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isNormal) ElectricBlue.copy(alpha = 0.30f) else Color.Transparent)
                                        .border(
                                            width = if (isNormal) 1.2.dp else 0.dp,
                                            color = if (isNormal) CyanGlow else Color.Transparent,
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable { onCamPolarityChange(false) }
                                        .padding(horizontal = 12.dp)
                                        .testTag("cam_polarity_normal"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "NORMAL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isNormal) CyanGlow else TextMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val isInverted = uiState.camPolarityInverted
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isInverted) WarningAmber.copy(alpha = 0.24f) else Color.Transparent)
                                        .border(
                                            width = if (isInverted) 1.2.dp else 0.dp,
                                            color = if (isInverted) WarningAmber else Color.Transparent,
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable { onCamPolarityChange(true) }
                                        .padding(horizontal = 12.dp)
                                        .testTag("cam_polarity_inverted"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "INVERTED",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isInverted) WarningAmber else TextMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // PICK SENSORS Header
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PICK SENSORS",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanGlow,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.ecuPickedSensors.size} Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Multi-Sensor Picker & Sliders (Unrestricted)
                items(StimulableSensor.entries, key = { it.id }) { sensor ->
                    val isPicked = sensor in uiState.ecuPickedSensors
                    val currentVal = sensorValueFromState(uiState, sensor)
                    SensorPickAndTuneCard(
                        sensor = sensor,
                        currentValue = currentVal,
                        isTicked = isPicked,
                        testTagPrefix = "ecu_sensor_${sensor.id}",
                        onToggleTick = { onToggleSensorPick(sensor) },
                        onValueChange = { v, immediate -> onSensorValueChange(sensor, v, immediate) }
                    )
                }

                // OBD-II Fault Injection Strip + Expandable DTC Matrix
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    ObdFaultRunStrip(
                        activeFaults = uiState.activeObdFaults,
                        onOpenFaultSheet = onOpenObdFaultSheet,
                        onGenerateRandomFault = onGenerateRandomObdFault,
                        onClearAllFaults = onClearAllObdFaults
                    )
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(RecessedWell)
                                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { showInlineDtcMatrix = !showInlineDtcMatrix }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("toggle_inline_dtc_matrix"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showInlineDtcMatrix) "HIDE INLINE DTC MATRIX" else "EXPAND INLINE DTC MATRIX",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (showInlineDtcMatrix) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle DTC Matrix",
                                tint = CyanGlow
                            )
                        }

                        AnimatedVisibility(visible = showInlineDtcMatrix) {
                            ObdFaultSetupSection(
                                activeFaults = uiState.activeObdFaults,
                                eventLog = uiState.obdFaultEventLog,
                                onToggleFault = onToggleObdFault,
                                onGenerateRandomFault = onGenerateRandomObdFault,
                                onClearAllFaults = onClearAllObdFaults
                            )
                        }
                    }
                }
            }

            // Docked Bottom Bar: RESET (0) + START / STOP
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(CardDarkSurface, DeepObsidian)))
                    .border(1.dp, BorderSubtle)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResetZeroButton(
                        onClick = onResetAllToZero,
                        modifier = Modifier.weight(0.36f)
                    )

                    GlossyActionButton(
                        text = if (isRunning) "STOP" else "START",
                        icon = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        topColor = if (isRunning) GlossRedTop else GlossGreenTop,
                        bottomColor = if (isRunning) GlossRedBottom else GlossGreenBottom,
                        borderColor = if (isRunning) StopRed else SignalGreen,
                        testTag = "ecu_start_stop_button",
                        modifier = Modifier.weight(0.64f),
                        height = 52.dp,
                        onClick = onToggleStartStop
                    )
                }
            }
        }
    }

    if (uiState.showSaveDialog) {
        SavePresetDialog(
            defaultName = "${uiState.selectedVehicle.brand} ${uiState.selectedVehicle.modelName} (${uiState.rpm} RPM)",
            accentColor = ElectricBlue,
            onConfirm = onSavePresetConfirm,
            onDismiss = onDismissSaveDialog
        )
    }
}

/**
 * SENSOR STIMULATION Screen:
 * - Strictly Sensor Simulation ONLY (NO Crank and NO Cam signals)
 * - Uses active hardware channels:
 *   Rail Pressure FRP (0 - 1800 bar / 0.50V - 4.50V)
 *   Accelerator Pedal APP (0 - 100% / APP1 0.75-4.20V, APP2 0.38-2.10V)
 *   Coolant Temp ECT (-10 - 120 °C)
 *   Vehicle Speed VSS (0 - 160 km/h)
 */
@Composable
fun SensorStimulationScreen(
    uiState: EcuControlUiState,
    btState: BtConnectionState,
    lastArduinoAck: String?,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onToggleTickSensor: (StimulableSensor) -> Unit,
    onSensorValueChange: (StimulableSensor, Int, Boolean) -> Unit,
    onToggleStartStop: () -> Unit,
    onResetAllToZero: () -> Unit,
    onOpenPinout: () -> Unit = {}
) {
    val tickedSensors = uiState.sensorStimulationTicked
    val isRunning = uiState.isSensorStimulationRunning

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("sensor_stimulation_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "SENSOR STIMULATION",
                btState = btState,
                isDemoMode = uiState.isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "sensor_stim_back_button",
                trailingContent = {
                    IconButton(
                        onClick = onOpenPinout,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RecessedWell)
                            .border(1.dp, BorderSubtle, CircleShape)
                            .testTag("sensor_stim_pinout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeveloperBoard,
                            contentDescription = "Arduino Hardware Pinout",
                            tint = GoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            // Info Banner: No Crank / No Cam + Active Count + RX Ack
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .brushedMetalPanel(
                        cornerRadius = 12.dp,
                        borderColor = SignalGreen.copy(alpha = 0.65f)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SENSOR ONLY MODE",
                            style = MaterialTheme.typography.labelLarge,
                            color = SignalGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "No Crank & No Cam signals • Tick sensors to stimulate",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.isDemoMode && btState !is BtConnectionState.Connected) {
                            DemoModeStatusPill()
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(RecessedWell)
                                .border(1.dp, CyanGlow.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("sensor_tick_counter")
                        ) {
                            Text(
                                text = "Ticked: ${tickedSensors.size} Active",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanGlow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (!lastArduinoAck.isNullOrBlank()) {
                    Text(
                        text = "RX: $lastArduinoAck",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealReadout,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SensorVoltageTraceCard(
                        tickedSensors = tickedSensors,
                        railPressure = uiState.railPressure,
                        accelerator = uiState.accelerator,
                        ectTemp = uiState.ectTemp,
                        vehicleSpeed = uiState.vehicleSpeed,
                        isRunning = isRunning
                    )
                }

                items(StimulableSensor.entries, key = { it.id }) { sensor ->
                    val isTicked = sensor in tickedSensors
                    val currentVal = sensorValueFromState(uiState, sensor)
                    SensorPickAndTuneCard(
                        sensor = sensor,
                        currentValue = currentVal,
                        isTicked = isTicked,
                        testTagPrefix = "sensor_only_${sensor.id}",
                        onToggleTick = { onToggleTickSensor(sensor) },
                        onValueChange = { v, immediate -> onSensorValueChange(sensor, v, immediate) }
                    )
                }
            }

            // Bottom Footer: RESET (0) + Start / Stop (NO "via Bluetooth")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(CardDarkSurface, DeepObsidian)))
                    .border(1.dp, BorderSubtle)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResetZeroButton(
                        onClick = onResetAllToZero,
                        modifier = Modifier.weight(0.36f)
                    )

                    GlossyActionButton(
                        text = if (isRunning) "STOP" else "START",
                        icon = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        topColor = if (isRunning) GlossRedTop else GlossGreenTop,
                        bottomColor = if (isRunning) GlossRedBottom else GlossGreenBottom,
                        borderColor = if (isRunning) StopRed else SignalGreen,
                        testTag = "sensor_start_stop_button",
                        modifier = Modifier.weight(0.64f),
                        height = 52.dp,
                        onClick = onToggleStartStop
                    )
                }
            }
        }
    }
}

@Composable
private fun CrankingModeCard(
    mode: CrankingModePreset,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .brushedMetalPanel(
                cornerRadius = 12.dp,
                borderColor = if (isSelected) CyanGlow else BorderSubtle,
                borderWidth = if (isSelected) 1.6.dp else 1.dp,
                elevated = isSelected
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("cranking_mode_${mode.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isSelected) CyanGlow else TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) GoldAccent else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "${mode.title} Selected",
                    tint = SignalGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AutoBenchSequenceSection(
    activeSequence: BenchSequenceType?,
    sequenceProgress: Float,
    sequenceStatusLabel: String,
    onStartOrStopSequence: (BenchSequenceType) -> Unit,
    onCancelSequence: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = if (activeSequence != null) SignalGreen.copy(alpha = 0.75f) else BorderSubtle
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("auto_bench_sequences_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoMode,
                    contentDescription = "Auto Bench Sequences",
                    tint = if (activeSequence != null) SignalGreen else GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AUTO BENCH SEQUENCES",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (activeSequence != null) {
                Text(
                    text = "RUNNING",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(BenchSequenceType.entries, key = { it.id }) { sequence ->
                val isActive = activeSequence == sequence
                Column(
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isActive) SignalGreenBg else RecessedWell)
                        .border(
                            width = if (isActive) 1.4.dp else 1.dp,
                            color = if (isActive) SignalGreen else BorderSubtle,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onStartOrStopSequence(sequence) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("bench_sequence_${sequence.id}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sequence.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isActive) SignalGreen else TextWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isActive) "Stop ${sequence.title}" else "Run ${sequence.title}",
                            tint = if (isActive) StopRed else CyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = sequence.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(visible = activeSequence != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeepObsidian)
                    .border(1.dp, SignalGreen.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sequenceStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TealReadout,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StopRed.copy(alpha = 0.16f))
                            .border(1.dp, StopRed.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .clickable { onCancelSequence() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("cancel_bench_sequence_button")
                    ) {
                        Text(
                            text = "STOP SWEEP",
                            style = MaterialTheme.typography.labelSmall,
                            color = StopRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { sequenceProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SignalGreen,
                    trackColor = RecessedWell
                )
            }
        }
    }
}

@Composable
private fun SensorPickAndTuneCard(
    sensor: StimulableSensor,
    currentValue: Int,
    isTicked: Boolean,
    testTagPrefix: String,
    onToggleTick: () -> Unit,
    onValueChange: (Int, Boolean) -> Unit
) {
    val isOverheat = sensor == StimulableSensor.COOLANT_TEMP && currentValue >= 105
    val accentColor = when {
        isOverheat -> StopRed
        sensor == StimulableSensor.RAIL_PRESSURE -> GoldAccent
        sensor == StimulableSensor.ACCELERATOR -> Color(0xFFFF8C24)
        sensor == StimulableSensor.COOLANT_TEMP -> SignalGreen
        else -> ElectricBlue
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = if (isTicked) accentColor.copy(alpha = 0.85f) else BorderSubtle,
                borderWidth = if (isTicked) 1.5.dp else 1.dp,
                elevated = isTicked
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("${testTagPrefix}_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onToggleTick() }
            ) {
                SensorLogoBadge(
                    sensor = sensor,
                    accentColor = accentColor,
                    sizeDp = 44.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isOverheat) "${sensor.title} (OVERHEAT)" else sensor.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isOverheat) StopRed else TextWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOverheat) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Overheat Alert",
                                tint = StopRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (sensor == StimulableSensor.RAIL_PRESSURE) {
                            "${sensor.shortLabel} • ${sensor.minValue}-${sensor.maxValue} ${sensor.unit} (0.50-4.50V)"
                        } else {
                            "${sensor.shortLabel} • Range ${sensor.minValue} to ${sensor.maxValue} ${sensor.unit}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Digital Value Pill (+ FRP Voltage when Rail Pressure)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF062738))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "$currentValue ${sensor.unit}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealReadout,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("${testTagPrefix}_value")
                    )
                    if (sensor == StimulableSensor.RAIL_PRESSURE) {
                        Text(
                            text = StimulableSensor.frpVoltageString(currentValue),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.testTag("${testTagPrefix}_voltage")
                        )
                    }
                }

                // 48dp Tick Selection Button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isTicked) SignalGreenBg else RecessedWell)
                        .border(
                            width = 1.5.dp,
                            color = if (isTicked) SignalGreen else BorderSubtle,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onToggleTick() }
                        .testTag("${testTagPrefix}_tick_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = if (isTicked) "Untick ${sensor.title}" else "Tick ${sensor.title}",
                        tint = if (isTicked) SignalGreen else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Expanded Interactive Slider & Steppers when ticked
        if (isTicked) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepperButton(
                    label = "−",
                    contentDescription = "Decrease ${sensor.title}",
                    testTag = "${testTagPrefix}_dec",
                    onClick = { onValueChange(currentValue - sensor.step, true) }
                )

                Slider(
                    value = currentValue.toFloat().coerceIn(sensor.minValue.toFloat(), sensor.maxValue.toFloat()),
                    onValueChange = { onValueChange(it.roundToInt(), false) },
                    onValueChangeFinished = { onValueChange(currentValue, true) },
                    valueRange = sensor.minValue.toFloat()..sensor.maxValue.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = TextWhite,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = RecessedWell
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_slider")
                )

                StepperButton(
                    label = "+",
                    contentDescription = "Increase ${sensor.title}",
                    testTag = "${testTagPrefix}_inc",
                    onClick = { onValueChange(currentValue + sensor.step, true) }
                )
            }
        }

        // Dual-track live voltage readouts under Accelerator Pedal slider
        if (sensor == StimulableSensor.ACCELERATOR) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RecessedWell)
                        .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "APP1 (D11): ${StimulableSensor.app1VoltageString(currentValue)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("${testTagPrefix}_app1_voltage")
                    )
                    Text(
                        text = "Range: 0.75V – 4.20V",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RecessedWell)
                        .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "APP2 (D10): ${StimulableSensor.app2VoltageString(currentValue)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("${testTagPrefix}_app2_voltage")
                    )
                    Text(
                        text = "Range: 0.38V – 2.10V",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ParameterSliderCard(
    title: String,
    rangeLabel: String,
    value: Int,
    unit: String,
    minRange: Int,
    maxRange: Int,
    step: Int,
    icon: ImageVector,
    iconColor: Color,
    trackColor: Color,
    testTagPrefix: String,
    extraReadoutBadge: String? = null,
    onSlide: (Int) -> Unit,
    onSlideFinished: () -> Unit,
    onStep: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(cornerRadius = 14.dp, borderColor = BorderSubtle)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("${testTagPrefix}_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(RecessedWell)
                        .border(1.2.dp, iconColor.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!extraReadoutBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessedWell)
                            .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = extraReadoutBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("${testTagPrefix}_voltage")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF062738))
                        .border(1.dp, CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$value $unit",
                        style = MaterialTheme.typography.titleMedium,
                        color = TealReadout,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("${testTagPrefix}_value")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepperButton(
                label = "−",
                contentDescription = "Decrease $title by $step",
                testTag = "${testTagPrefix}_dec",
                onClick = { onStep(value - step) }
            )

            Slider(
                value = value.toFloat().coerceIn(minRange.toFloat(), maxRange.toFloat()),
                onValueChange = { onSlide(it.roundToInt()) },
                onValueChangeFinished = onSlideFinished,
                valueRange = minRange.toFloat()..maxRange.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = TextWhite,
                    activeTrackColor = trackColor,
                    inactiveTrackColor = RecessedWell
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_slider")
            )

            StepperButton(
                label = "+",
                contentDescription = "Increase $title by $step",
                testTag = "${testTagPrefix}_inc",
                onClick = { onStep(value + step) }
            )
        }
    }
}

@Composable
private fun RunMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RecessedWell)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ResetZeroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(RecessedWell)
            .border(1.2.dp, StopRed.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("footer_reset_all_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = "Reset All Values to 0",
                tint = StopRed,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "RESET (0)",
                style = MaterialTheme.typography.labelLarge,
                color = StopRed,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(ButtonDarkSurface, BrushedMetalBottom)))
            .border(1.dp, MetalHighlightEdge.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            .clickable(onClickLabel = contentDescription) { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = TitaniumSilver,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SavePresetDialog(
    defaultName: String,
    accentColor: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var presetName by remember { mutableStateOf(defaultName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevatedSurface,
        titleContentColor = TextWhite,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Save ECU Test Preset",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Save current RPM, Rail Pressure, Accelerator Pedal, ECT, Speed, and Cam configuration.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(presetName) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("confirm_save_preset_button")
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary)
            }
        }
    )
}

private fun sensorValueFromState(uiState: EcuControlUiState, sensor: StimulableSensor): Int {
    return when (sensor) {
        StimulableSensor.RAIL_PRESSURE -> uiState.railPressure
        StimulableSensor.ACCELERATOR -> uiState.accelerator
        StimulableSensor.COOLANT_TEMP -> uiState.ectTemp
        StimulableSensor.VEHICLE_SPEED -> uiState.vehicleSpeed
    }
}
