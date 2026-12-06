package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BtConnectionState
import com.example.data.ArduinoPinAssignment
import com.example.data.ArduinoPinCategory
import com.example.data.HardwarePinoutCatalog
import com.example.data.StimulableSensor
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ButtonDarkSurface
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TealReadout
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.brushedMetalPanel
import com.example.ui.theme.carbonFiberBackground
import com.example.viewmodel.EcuControlUiState

/**
 * In-app Arduino Uno (ATmega328P) Hardware Pinout Guide:
 * - Crank D2 (PD2) & Cam D3 (PD3) PORTD trigger outputs
 * - Pin D11 (PB3) Acceleration Pedal PWM 0-255 -> RC 0-5V analog filter with live bench preview
 * - Sensor outputs D5 FRP, D6 ECT, D9 VSS, D10 MAP/MAF
 * - HC-05 Bluetooth UART wiring (D0/D1, 9600 baud)
 */
@Composable
fun HardwarePinoutScreen(
    uiState: EcuControlUiState,
    btState: BtConnectionState,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ArduinoPinCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPins = remember(selectedCategory, searchQuery) {
        HardwarePinoutCatalog.filterPins(selectedCategory, searchQuery)
    }
    val liveApp1Voltage = HardwarePinoutCatalog.app1VoltageString(uiState.accelerator)
    val liveApp2Voltage = HardwarePinoutCatalog.app2VoltageString(uiState.accelerator)
    val liveFrpVoltage = StimulableSensor.frpVoltageString(uiState.railPressure)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("hardware_pinout_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "HARDWARE PINOUT",
                btState = btState,
                isDemoMode = uiState.isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "pinout_back_button"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ArduinoUnoHeaderCard(
                        acceleratorPercent = uiState.accelerator,
                        app1Voltage = liveApp1Voltage,
                        app2Voltage = liveApp2Voltage,
                        railBar = uiState.railPressure,
                        frpVoltage = liveFrpVoltage
                    )
                }

                item {
                    RcFilterAdvisoryCard()
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search pin or signal (e.g. D11, Crank, FRP)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search pinout",
                                    tint = CyanGlow
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RecessedWell,
                                unfocusedContainerColor = RecessedWell,
                                focusedBorderColor = CyanGlow,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                cursorColor = CyanGlow
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pinout_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArduinoPinCategory.entries.forEach { category ->
                                val selected = selectedCategory == category
                                val borderColor = if (selected) CyanGlow else BorderSubtle
                                val bgColor = if (selected) ElectricBlue.copy(alpha = 0.25f) else ButtonDarkSurface
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                        .clickable { selectedCategory = category }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("pinout_filter_${category.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) CyanGlow else TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredPins.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .brushedMetalPanel(cornerRadius = 14.dp, borderColor = BorderSubtle)
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cable,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching Arduino pins found",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try clearing the filter or searching for D2, D3, D11, D5, D6, D9, or D10.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    selectedCategory = ArduinoPinCategory.ALL
                                    searchQuery = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("pinout_clear_filters_button")
                            ) {
                                Text("SHOW ALL PINS", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(filteredPins, key = { it.pin }) { assignment ->
                        PinAssignmentCard(
                            assignment = assignment,
                            liveAccelPercent = uiState.accelerator,
                            liveApp1Voltage = liveApp1Voltage,
                            liveApp2Voltage = liveApp2Voltage,
                            liveRailBar = uiState.railPressure,
                            liveFrpVoltage = liveFrpVoltage
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ArduinoUnoHeaderCard(
    acceleratorPercent: Int,
    app1Voltage: String,
    app2Voltage: String,
    railBar: Int,
    frpVoltage: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(cornerRadius = 14.dp, borderColor = CyanGlow.copy(alpha = 0.7f), elevated = true)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RecessedWell)
                    .border(1.dp, CyanGlow.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeveloperBoard,
                    contentDescription = "Arduino Uno Bench Board",
                    tint = CyanGlow,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ARDUINO UNO (ATmega328P) BENCH PINOUT",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Crank D2 & Cam D3 (PORTD) • APP1 D11 / APP2 D10 • Sensors D5–D9",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RecessedWell)
                    .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("pinout_live_d11_preview")
            ) {
                Text(
                    text = "ACCEL PEDAL ($acceleratorPercent% LIVE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "APP1 D11: $app1Voltage • APP2 D10: $app2Voltage",
                    style = MaterialTheme.typography.labelMedium,
                    color = TealReadout,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RecessedWell)
                    .border(1.dp, CyanGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "D5 FRP (LIVE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanGlow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$railBar bar • $frpVoltage",
                    style = MaterialTheme.typography.labelMedium,
                    color = TealReadout,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RcFilterAdvisoryCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(cornerRadius = 12.dp, borderColor = GoldAccent.copy(alpha = 0.55f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ElectricBolt,
                contentDescription = "RC Analog Filter",
                tint = GoldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "RC LOW-PASS FILTER (1kΩ + 10µF: D11, D10, D5, D6)",
                style = MaterialTheme.typography.labelLarge,
                color = GoldAccent,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "PWM Pin ──[ 1 kOhm ]──┬──▶ Analog Voltage to ECU\n                      [ 10 uF ] ──▶ Common GND",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            ),
            color = TextWhite
        )
        Text(
            text = "Smooths Timer2/Timer0 PWM outputs into steady analog voltages for APP1 (D11: 0.75–4.20V), APP2 (D10: 0.38–2.10V), FRP (D5), and ECT (D6).",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun PinAssignmentCard(
    assignment: ArduinoPinAssignment,
    liveAccelPercent: Int,
    liveApp1Voltage: String,
    liveApp2Voltage: String,
    liveRailBar: Int,
    liveFrpVoltage: String
) {
    val accentColor = when (assignment.category) {
        ArduinoPinCategory.CRANK_CAM -> CyanGlow
        ArduinoPinCategory.ANALOG_PWM -> if (assignment.requiresRcFilter) GoldAccent else TealReadout
        ArduinoPinCategory.SERIAL -> SignalGreen
        ArduinoPinCategory.ALL -> CyanGlow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = accentColor.copy(alpha = 0.6f),
                elevated = true
            )
            .padding(14.dp)
            .testTag("pinout_card_${assignment.pin.replace(" ", "").replace("/", "_")}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RecessedWell)
                    .border(1.5.dp, accentColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = assignment.pin,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = assignment.signalName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = assignment.portRegister,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = assignment.shortTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PinMetaBadge(
                label = "SIGNAL",
                value = assignment.signalFormat,
                valueColor = TextWhite,
                modifier = Modifier.weight(1f)
            )
            PinMetaBadge(
                label = "SERIAL CMD",
                value = assignment.serialCommand,
                valueColor = TealReadout,
                modifier = Modifier.weight(1f)
            )
        }

        if (assignment.pin == "D11") {
            Text(
                text = "Live APP1 (D11): $liveAccelPercent% -> ~$liveApp1Voltage (0.75V – 4.20V)",
                style = MaterialTheme.typography.labelMedium,
                color = GoldAccent,
                fontWeight = FontWeight.Bold
            )
        } else if (assignment.pin == "D10") {
            Text(
                text = "Live APP2 (D10): $liveAccelPercent% -> ~$liveApp2Voltage (0.38V – 2.10V)",
                style = MaterialTheme.typography.labelMedium,
                color = CyanGlow,
                fontWeight = FontWeight.Bold
            )
        } else if (assignment.pin == "D5") {
            Text(
                text = "Live Output: $liveRailBar bar FRP -> ~$liveFrpVoltage DC (after RC filter)",
                style = MaterialTheme.typography.labelMedium,
                color = CyanGlow,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = assignment.wiringNote,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun PinMetaBadge(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RecessedWell)
            .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}
