package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.bluetooth.BtConnectionState
import com.example.data.VehicleCatalog
import com.example.data.VehicleModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanGlow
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

/**
 * Clean Home Page:
 * - Top Header: High-fi AK ECU STIMULATOR logo + Small Bluetooth Connected Icon + Settings icon
 * - Bluetooth Link Health & Quick PING Strip
 * - Option 1: "ECU STIMULATION" card with ECU hardware image
 * - Option 2: "SENSOR STIMULATION" card with automotive Sensor array image
 * - Quick-Launch Pinned & Recent Vehicles strip for 1-tap bench launch
 */
@Composable
fun HomeScreen(
    btState: BtConnectionState,
    isDemoMode: Boolean = false,
    packetsSent: Int = 0,
    packetsReceived: Int = 0,
    lastArduinoAck: String? = null,
    favoriteVehicleIds: List<String> = emptyList(),
    recentVehicleIds: List<String> = emptyList(),
    onTryAutoConnectBt: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onSendQuickPing: () -> Unit = {},
    onOpenDemoMode: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSelectEcuStimulation: () -> Unit,
    onSelectSensorStimulation: () -> Unit,
    onQuickSelectVehicle: (VehicleModel) -> Unit = {}
) {
    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
    } else {
        arrayOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onTryAutoConnectBt()
    }

    LaunchedEffect(Unit) {
        onTryAutoConnectBt()
    }

    val quickLaunchEntries = remember(favoriteVehicleIds, recentVehicleIds) {
        val favSet = favoriteVehicleIds.toSet()
        val combinedIds = (favoriteVehicleIds + recentVehicleIds).distinct().take(6)
        if (combinedIds.isNotEmpty()) {
            combinedIds.map { id ->
                VehicleCatalog.findById(id) to (id in favSet)
            }
        } else {
            listOf(
                VehicleCatalog.findById("tata_ace_gold") to false,
                VehicleCatalog.findById("mahindra_scorpio_mhawk") to false,
                VehicleCatalog.findById("maruti_swift_4cy") to false
            )
        }
    }
    val hasPinnedOrRecent = favoriteVehicleIds.isNotEmpty() || recentVehicleIds.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("home_dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: High-Fi Logo + AK ECU STIMULATOR + Small Bluetooth Icon + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AkSignalLabTitleRow(
                    logoSize = 38.dp,
                    fontSize = 17.sp,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDemoMode && btState !is BtConnectionState.Connected) {
                        DemoModeStatusPill(onClick = onOpenDemoMode)
                    }

                    SmallBluetoothStatusIcon(
                        btState = btState,
                        onClick = {
                            btPermLauncher.launch(permissionsToRequest)
                            onOpenBluetoothSheet()
                        }
                    )

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RecessedWell)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Compact Bluetooth Link Health & Quick PING Strip
            HomeBluetoothHealthStrip(
                btState = btState,
                isDemoMode = isDemoMode,
                packetsSent = packetsSent,
                packetsReceived = packetsReceived,
                lastArduinoAck = lastArduinoAck,
                onOpenBluetoothSheet = {
                    btPermLauncher.launch(permissionsToRequest)
                    onOpenBluetoothSheet()
                },
                onOpenDemoMode = onOpenDemoMode,
                onSendQuickPing = onSendQuickPing
            )

            // Option 1: ECU STIMULATION (with ECU Image)
            HomeStimulationOptionCard(
                title = "ECU STIMULATION",
                subtitle = "Car • LCV • Truck • Bus • Trigger Wheels & Control Deck",
                badgeText = "CRANK + CAM + SENSORS",
                imageResId = R.drawable.img_ecu_hardware_box_1794742207159,
                accentColor = CyanGlow,
                testTag = "home_ecu_stimulation_card",
                onClick = onSelectEcuStimulation
            )

            // Option 2: SENSOR STIMULATION (with Sensor Image)
            HomeStimulationOptionCard(
                title = "SENSOR STIMULATION",
                subtitle = "Rail Pressure (FRP) • Accelerator Pedal • Coolant Temp • Speed",
                badgeText = "MULTI-SENSOR OUTPUT (NO CRANK/CAM)",
                imageResId = R.drawable.img_sensor_stimulation_card_1794745516868,
                accentColor = SignalGreen,
                testTag = "home_sensor_stimulation_card",
                onClick = onSelectSensorStimulation
            )

            // Quick-Launch Pinned / Recent Vehicles Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_quick_launch_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasPinnedOrRecent) "PINNED & RECENT BENCH" else "QUICK BENCH PROFILES",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (favoriteVehicleIds.isNotEmpty()) "${favoriteVehicleIds.size} Pinned" else "1-Tap Launch",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (favoriteVehicleIds.isNotEmpty()) GoldAccent else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(quickLaunchEntries, key = { it.first.id }) { (vehicle, isPinned) ->
                        HomeQuickVehicleCard(
                            vehicle = vehicle,
                            isPinned = isPinned,
                            onClick = { onQuickSelectVehicle(vehicle) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBluetoothHealthStrip(
    btState: BtConnectionState,
    isDemoMode: Boolean,
    packetsSent: Int,
    packetsReceived: Int,
    lastArduinoAck: String?,
    onOpenBluetoothSheet: () -> Unit,
    onOpenDemoMode: () -> Unit,
    onSendQuickPing: () -> Unit
) {
    val isConnected = btState is BtConnectionState.Connected
    val isDemoActive = isDemoMode && !isConnected
    val isBusy = btState is BtConnectionState.Connecting ||
        btState is BtConnectionState.Pairing ||
        btState is BtConnectionState.Scanning

    val accentColor = when {
        isConnected -> SignalGreen
        isDemoActive -> WarningAmber
        isBusy -> WarningAmber
        else -> StopRed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 12.dp,
                borderColor = when {
                    isConnected -> SignalGreen.copy(alpha = 0.65f)
                    isDemoActive -> WarningAmber.copy(alpha = 0.75f)
                    else -> BorderSubtle
                },
                elevated = false
            )
            .clickable {
                if (isDemoActive) onOpenDemoMode() else onOpenBluetoothSheet()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("home_bt_health_strip"),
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
                    .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.BluetoothDisabled,
                    contentDescription = "Bluetooth Health",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        btState is BtConnectionState.Connected -> btState.deviceName
                        btState is BtConnectionState.Connecting -> "Connecting to ${btState.deviceName}..."
                        btState is BtConnectionState.Pairing -> "Pairing ${btState.deviceName}..."
                        btState is BtConnectionState.Scanning -> "Scanning Bluetooth..."
                        isDemoActive -> "DEMO / OFFLINE MODE"
                        btState is BtConnectionState.Error -> "Not Connected"
                        else -> "Bluetooth Standby"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isConnected && !lastArduinoAck.isNullOrBlank() ->
                            "TX $packetsSent • RX $packetsReceived • $lastArduinoAck"
                        isConnected ->
                            "TX $packetsSent • RX $packetsReceived • Link Ready"
                        isDemoActive && !lastArduinoAck.isNullOrBlank() ->
                            "Sim TX $packetsSent • RX $packetsReceived • $lastArduinoAck"
                        isDemoActive ->
                            "Offline Simulation Active • No hardware needed"
                        else -> "Tap to pair AK ECU Stimulator Bluetooth"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isConnected -> SignalGreen
                        isDemoActive -> WarningAmber
                        else -> TextSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (isConnected || isDemoActive) {
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isConnected) SignalGreenBg else RecessedWell)
                    .border(
                        1.dp,
                        (if (isConnected) SignalGreen else WarningAmber).copy(alpha = 0.75f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSendQuickPing() }
                    .padding(horizontal = 12.dp)
                    .testTag("home_bt_ping_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NetworkPing,
                    contentDescription = "Send Ping",
                    tint = if (isConnected) SignalGreen else WarningAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isDemoActive) "SIM PING" else "PING",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConnected) SignalGreen else WarningAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RecessedWell)
                    .border(1.dp, CyanGlow.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .clickable { onOpenBluetoothSheet() }
                    .padding(horizontal = 12.dp)
                    .testTag("home_bt_pair_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CONNECT",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanGlow,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomeQuickVehicleCard(
    vehicle: VehicleModel,
    isPinned: Boolean,
    onClick: () -> Unit
) {
    val photoRes = vehiclePreviewDrawableOrNull(vehicle)
    val isLightStudio = photoRes != null && isLightStudioVehicleDrawable(vehicle)

    Column(
        modifier = Modifier
            .width(164.dp)
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = if (isPinned) GoldAccent.copy(alpha = 0.7f) else BorderSubtle,
                elevated = true
            )
            .clickable { onClick() }
            .padding(8.dp)
            .testTag("home_quick_vehicle_${vehicle.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLightStudio) Color.White else Color(0xFF061024))
                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
        ) {
            if (photoRes != null) {
                Image(
                    painter = painterResource(id = photoRes),
                    contentDescription = vehicle.modelName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isLightStudio) 3.dp else 0.dp),
                    contentScale = if (isLightStudio) ContentScale.Fit else ContentScale.Crop
                )
            } else {
                VehicleVectorSilhouette(
                    vehicle = vehicle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(RecessedWell.copy(alpha = 0.92f))
                    .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "VEH:${vehicle.arduinoVehId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealReadout,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }

            if (isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(RecessedWell.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Pinned Vehicle",
                        tint = GoldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = vehicle.brand,
                style = MaterialTheme.typography.labelSmall,
                color = CyanGlow,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = vehicle.modelName,
                style = MaterialTheme.typography.labelLarge,
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = vehicle.crankPattern,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeStimulationOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    imageResId: Int,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 16.dp,
                borderColor = accentColor.copy(alpha = 0.7f),
                borderWidth = 1.3.dp,
                elevated = true
            )
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
            ) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF061024).copy(alpha = 0.88f)
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(RecessedWell.copy(alpha = 0.88f))
                        .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
