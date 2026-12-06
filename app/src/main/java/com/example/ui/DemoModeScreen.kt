package com.example.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BtConnectionState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenBg
import com.example.ui.theme.StopRed
import com.example.ui.theme.TealReadout
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.brushedMetalPanel
import com.example.ui.theme.carbonFiberBackground
import com.example.viewmodel.EcuControlUiState

/**
 * Dedicated Demo / Offline Mode workspace placed next to Settings in bottom navigation.
 * Lets testers without HC-05/HC-06 hardware toggle offline simulation, launch vehicle/sensor screens,
 * send simulated PING frames, and inspect live simulated serial TX/RX telemetry.
 */
@Composable
fun DemoModeScreen(
    uiState: EcuControlUiState,
    btState: BtConnectionState,
    txLog: List<String>,
    packetsSent: Int,
    packetsReceived: Int,
    lastArduinoAck: String?,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onOpenVehicleList: () -> Unit,
    onOpenControlDeck: () -> Unit,
    onOpenSensorStimulation: () -> Unit,
    onSendTestPing: () -> Unit,
    onClearLogs: () -> Unit
) {
    val isBtConnected = btState is BtConnectionState.Connected
    val isDemoActive = uiState.isDemoMode && !isBtConnected

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("demo_mode_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "DEMO / OFFLINE",
                btState = btState,
                isDemoMode = uiState.isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "demo_back_button"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Master Demo / Offline Toggle Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .brushedMetalPanel(
                                cornerRadius = 16.dp,
                                borderColor = when {
                                    isDemoActive -> WarningAmber
                                    isBtConnected -> SignalGreen
                                    else -> BorderSubtle
                                },
                                borderWidth = if (isDemoActive || isBtConnected) 1.4.dp else 1.dp,
                                elevated = true
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(RecessedWell)
                                        .border(
                                            1.2.dp,
                                            if (isDemoActive) WarningAmber else BorderSubtle,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isBtConnected) Icons.Default.BluetoothConnected else Icons.Default.Science,
                                        contentDescription = "Demo Offline Mode",
                                        tint = if (isBtConnected) SignalGreen else if (isDemoActive) WarningAmber else CyanGlow,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Demo / Offline Mode",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when {
                                            btState is BtConnectionState.Connected -> "Live Bluetooth active (${btState.deviceName})"
                                            uiState.isDemoMode -> "ON • Hardware prompt bypassed for testing"
                                            else -> "OFF • Requires HC-05/HC-06 Bluetooth box"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            isBtConnected -> SignalGreen
                                            uiState.isDemoMode -> WarningAmber
                                            else -> TextSecondary
                                        }
                                    )
                                }
                            }

                            Switch(
                                checked = uiState.isDemoMode,
                                onCheckedChange = onToggleDemoMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextWhite,
                                    checkedTrackColor = WarningAmber
                                ),
                                modifier = Modifier.testTag("demo_mode_master_switch")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RecessedWell)
                                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Testers without physical stimulator hardware can switch Demo Mode ON to browse all 55 vehicles, move RPM / APP1 / APP2 sliders, run START / STOP cranking, launch Auto Sweeps, and view simulated serial commands. Demo Mode automatically turns OFF as soon as real Bluetooth connects.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Quick Offline Test Launchers
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .brushedMetalPanel(
                                cornerRadius = 14.dp,
                                borderColor = BorderSubtle,
                                elevated = true
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "QUICK BENCH TEST SHORTCUTS",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanGlow,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DemoShortcutTile(
                                label = "Vehicles (55)",
                                icon = Icons.Default.DirectionsCar,
                                accentColor = CyanGlow,
                                testTag = "demo_open_vehicles_button",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenVehicleList
                            )
                            DemoShortcutTile(
                                label = "Control Deck",
                                icon = Icons.Default.Memory,
                                accentColor = WarningAmber,
                                testTag = "demo_open_ecu_deck_button",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenControlDeck
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DemoShortcutTile(
                                label = "Sensors Only",
                                icon = Icons.Default.Sensors,
                                accentColor = SignalGreen,
                                testTag = "demo_open_sensors_button",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenSensorStimulation
                            )
                            DemoShortcutTile(
                                label = if (isDemoActive) "Sim PING" else "Send PING",
                                icon = Icons.Default.NetworkPing,
                                accentColor = GoldAccent,
                                testTag = "demo_ping_button",
                                modifier = Modifier.weight(1f),
                                onClick = onSendTestPing
                            )
                        }
                    }
                }

                // Live Serial Command Monitor Card
                item {
                    SerialMonitorCard(
                        txLog = txLog,
                        packetsSent = packetsSent,
                        packetsReceived = packetsReceived,
                        lastAck = lastArduinoAck,
                        isDemoActive = isDemoActive,
                        isBtConnected = isBtConnected,
                        onSendPing = onSendTestPing,
                        onClearLogs = onClearLogs
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoShortcutTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(RecessedWell)
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared Serial Command Monitor Card used in both DemoModeScreen and DeviceScreen.
 * Displays live TX / DEMO TX / RX commands, packet counters, and quick PING / Clear controls.
 */
@Composable
fun SerialMonitorCard(
    txLog: List<String>,
    packetsSent: Int,
    packetsReceived: Int,
    lastAck: String?,
    isDemoActive: Boolean,
    isBtConnected: Boolean,
    onSendPing: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = when {
                    isBtConnected -> SignalGreen.copy(alpha = 0.6f)
                    isDemoActive -> WarningAmber.copy(alpha = 0.7f)
                    else -> BorderSubtle
                },
                elevated = true
            )
            .padding(14.dp)
            .testTag("serial_monitor_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = "Serial Monitor",
                    tint = if (isDemoActive) WarningAmber else CyanGlow,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isDemoActive) "SIMULATED SERIAL MONITOR" else "BLUETOOTH SERIAL MONITOR",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDemoActive) WarningAmber else CyanGlow,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "TX: $packetsSent • RX: $packetsReceived" +
                            if (!lastAck.isNullOrBlank()) " • $lastAck" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBtConnected) SignalGreen else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onSendPing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDemoActive) WarningAmber else ElectricBlue
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("serial_monitor_ping_button")
                ) {
                    Text(
                        text = "PING",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDemoActive) Color.Black else TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onClearLogs,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("serial_monitor_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Clear Monitor Log",
                        tint = StopRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(RecessedWell)
                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            if (txLog.isEmpty()) {
                Text(
                    text = if (isDemoActive) {
                        "No simulated frames yet. Select a vehicle, tap START, or move sliders to inspect TX commands."
                    } else {
                        "No serial traffic yet. Connect hardware or enable Demo Mode to monitor commands."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    txLog.take(15).forEach { line ->
                        val lineColor = when {
                            line.contains("DEMO RX") || line.contains("RX <-") -> SignalGreen
                            line.contains("DEMO TX") -> WarningAmber
                            line.contains("DEMO MODE") -> GoldAccent
                            else -> TealReadout
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = lineColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
