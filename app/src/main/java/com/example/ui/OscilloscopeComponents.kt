package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CrankWheelSpec
import com.example.data.StimulableSensor
import com.example.data.VehicleModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepObsidian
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
import kotlin.math.roundToInt

/**
 * Collapsible dual-channel oscilloscope card visualizing D2 Crankshaft trigger teeth
 * (including missing-tooth sync gap), D3 Camshaft phase & polarity (NORMAL vs INVERTED),
 * and live FRP / APP1 / APP2 analog output voltages.
 */
@Composable
fun LiveSignalScopeCard(
    vehicle: VehicleModel,
    rpm: Int,
    railPressure: Int,
    accelerator: Int,
    camSyncEnabled: Boolean,
    camPolarityInverted: Boolean,
    isRunning: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val wheelSpec = remember(vehicle.crankPattern, camSyncEnabled) {
        CrankWheelSpec.fromPattern(vehicle.crankPattern, camSyncEnabled)
    }

    var phaseOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isRunning, rpm) {
        if (isRunning && rpm > 0) {
            var lastTimeNanos = withFrameNanos { it }
            while (true) {
                val frameNanos = withFrameNanos { it }
                val dtSeconds = ((frameNanos - lastTimeNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNanos = frameNanos
                // Visual scroll speed scales cleanly with RPM while remaining readable at 4500 RPM
                val cyclesPerSec = (0.35f + (rpm / 4500f) * 1.85f)
                phaseOffset = (phaseOffset + dtSeconds * cyclesPerSec) % 1f
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = if (isRunning) CyanGlow.copy(alpha = 0.75f) else BorderSubtle,
                borderWidth = if (isRunning) 1.3.dp else 1.dp
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("live_signal_scope_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable { onToggleExpand() }
                .testTag("toggle_signal_scope"),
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
                        .border(1.dp, CyanGlow.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = "Live Signal Scope",
                        tint = if (isRunning) SignalGreen else CyanGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE SIGNAL SCOPE",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${wheelSpec.totalTeeth}-${wheelSpec.missingTeeth} Crank • ${
                            if (!camSyncEnabled) "Cam OFF"
                            else if (camPolarityInverted) "${wheelSpec.camPulsesPerCycle}-Cam INVERTED"
                            else "${wheelSpec.camPulsesPerCycle}-Cam NORMAL"
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isRunning) SignalGreenBg else RecessedWell)
                        .border(
                            1.dp,
                            if (isRunning) SignalGreen.copy(alpha = 0.7f) else BorderSubtle,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isRunning) "LIVE" else "PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRunning) SignalGreen else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse Scope" else "Expand Scope",
                    tint = CyanGlow
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepObsidian)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .testTag("live_signal_oscilloscope_canvas")
                    ) {
                        val w = size.width
                        val h = size.height

                        // Oscilloscope Graticule Grid
                        val gridColor = CyanGlow.copy(alpha = 0.12f)
                        val cols = 8
                        val rows = 4
                        for (c in 1 until cols) {
                            val x = w * (c.toFloat() / cols)
                            drawLine(
                                color = gridColor,
                                start = Offset(x, 0f),
                                end = Offset(x, h),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        for (r in 1 until rows) {
                            val y = h * (r.toFloat() / rows)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Channel divider
                        val dividerY = h * 0.54f
                        drawLine(
                            color = BorderSubtle.copy(alpha = 0.85f),
                            start = Offset(0f, dividerY),
                            end = Offset(w, dividerY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )

                        // CH1: Crankshaft D2 square wave (1.35 crank revolutions visible to showcase sync gap)
                        val crankHighY = h * 0.12f
                        val crankLowY = h * 0.44f
                        val crankPath = Path()
                        if (rpm <= 0) {
                            crankPath.moveTo(0f, crankLowY)
                            crankPath.lineTo(w, crankLowY)
                        } else {
                            val steps = 220
                            val visibleCycles = 1.35f
                            var prevHigh = false
                            for (i in 0..steps) {
                                val xFrac = i.toFloat() / steps
                                val x = xFrac * w
                                val cyclePos = (xFrac * visibleCycles + phaseOffset) % 1f
                                val toothFloat = cyclePos * wheelSpec.totalTeeth
                                val toothIndex = toothFloat.toInt()
                                val inGap = toothIndex >= wheelSpec.activeTeeth
                                val high = !inGap && (toothFloat - toothIndex) < 0.5f
                                val y = if (high) crankHighY else crankLowY
                                if (i == 0) {
                                    crankPath.moveTo(x, y)
                                } else {
                                    if (high != prevHigh) {
                                        crankPath.lineTo(x, if (prevHigh) crankHighY else crankLowY)
                                    }
                                    crankPath.lineTo(x, y)
                                }
                                prevHigh = high
                            }
                        }
                        drawPath(
                            path = crankPath,
                            color = if (isRunning && rpm > 0) CyanGlow else CyanGlow.copy(alpha = 0.65f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
                        )

                        // CH2: Camshaft Sync D3 waveform (Normal vs Inverted polarity)
                        val camHighY = h * 0.64f
                        val camLowY = h * 0.90f
                        val camColor = when {
                            !camSyncEnabled -> TextMuted.copy(alpha = 0.55f)
                            camPolarityInverted -> WarningAmber
                            else -> SignalGreen
                        }
                        val camPath = Path()
                        if (!camSyncEnabled || rpm <= 0) {
                            val idleY = if (camSyncEnabled && camPolarityInverted) camHighY else camLowY
                            camPath.moveTo(0f, idleY)
                            camPath.lineTo(w, idleY)
                        } else {
                            val steps = 220
                            val visibleCycles = 1.35f
                            val camPulses = wheelSpec.camPulsesPerCycle.coerceAtLeast(1)
                            var prevCamLevel = false
                            for (i in 0..steps) {
                                val xFrac = i.toFloat() / steps
                                val x = xFrac * w
                                val cyclePos = (xFrac * visibleCycles + phaseOffset) % 1f
                                val subPos = (cyclePos * camPulses) % 1f
                                val baseHigh = subPos in 0.14f..0.42f
                                val effectiveHigh = if (camPolarityInverted) !baseHigh else baseHigh
                                val y = if (effectiveHigh) camHighY else camLowY
                                if (i == 0) {
                                    camPath.moveTo(x, y)
                                } else {
                                    if (effectiveHigh != prevCamLevel) {
                                        camPath.lineTo(x, if (prevCamLevel) camHighY else camLowY)
                                    }
                                    camPath.lineTo(x, y)
                                }
                                prevCamLevel = effectiveHigh
                            }
                        }
                        drawPath(
                            path = camPath,
                            color = if (isRunning || !camSyncEnabled) camColor else camColor.copy(alpha = 0.7f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Square,
                                join = StrokeJoin.Miter,
                                pathEffect = if (!camSyncEnabled) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                            )
                        )
                    }
                }

                // Channel & Voltage Legend Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScopeChannelBadge(
                        label = "D2 CKP",
                        value = "$rpm RPM",
                        accent = CyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                    ScopeChannelBadge(
                        label = "D3 CMP",
                        value = when {
                            !camSyncEnabled -> "OFF"
                            camPolarityInverted -> "INVERT"
                            else -> "NORM"
                        },
                        accent = when {
                            !camSyncEnabled -> TextMuted
                            camPolarityInverted -> WarningAmber
                            else -> SignalGreen
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                    ScopeChannelBadge(
                        label = "D5 FRP",
                        value = StimulableSensor.frpVoltageString(railPressure),
                        accent = GoldAccent,
                        modifier = Modifier.weight(0.95f)
                    )
                    ScopeChannelBadge(
                        label = "D11/D10",
                        value = "${StimulableSensor.app1VoltageString(accelerator)} / ${StimulableSensor.app2VoltageString(accelerator)}",
                        accent = TealReadout,
                        modifier = Modifier.weight(1.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScopeChannelBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(RecessedWell)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 9.sp,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compact analog PWM -> RC voltage telemetry visualizer for Sensor Stimulation mode.
 */
@Composable
fun SensorVoltageTraceCard(
    tickedSensors: Set<StimulableSensor>,
    railPressure: Int,
    accelerator: Int,
    ectTemp: Int,
    vehicleSpeed: Int,
    isRunning: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 12.dp,
                borderColor = if (isRunning) SignalGreen.copy(alpha = 0.7f) else BorderSubtle
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("sensor_voltage_trace_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ANALOG OUTPUT LEVELS (0–5V)",
                style = MaterialTheme.typography.labelLarge,
                color = CyanGlow,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isRunning) "ACTIVE TX" else "STANDBY",
                style = MaterialTheme.typography.labelSmall,
                color = if (isRunning) SignalGreen else TextSecondary,
                fontWeight = FontWeight.Bold
            )
        }

        val channels = listOf(
            Triple("D5 FRP", StimulableSensor.frpVoltage(railPressure) / 5f, StimulableSensor.frpVoltageString(railPressure) to (StimulableSensor.RAIL_PRESSURE in tickedSensors)),
            Triple("D11 APP1", StimulableSensor.app1Voltage(accelerator) / 5f, StimulableSensor.app1VoltageString(accelerator) to (StimulableSensor.ACCELERATOR in tickedSensors)),
            Triple("D10 APP2", StimulableSensor.app2Voltage(accelerator) / 5f, StimulableSensor.app2VoltageString(accelerator) to (StimulableSensor.ACCELERATOR in tickedSensors)),
            Triple("D6 ECT", ((ectTemp - (-10)) / 130f).coerceIn(0f, 1f), "${ectTemp}°C" to (StimulableSensor.COOLANT_TEMP in tickedSensors)),
            Triple("D9 VSS", (vehicleSpeed / 160f).coerceIn(0f, 1f), "${vehicleSpeed} km/h" to (StimulableSensor.VEHICLE_SPEED in tickedSensors))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            channels.forEach { (pinLabel, normLevel, valueAndEnabled) ->
                val (valueStr, enabled) = valueAndEnabled
                val barColor = if (enabled) SignalGreen else TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DeepObsidian)
                        .border(
                            1.dp,
                            if (enabled) barColor.copy(alpha = 0.55f) else BorderSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = pinLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        drawRect(color = RecessedWell)
                        val fillHeight = (h * normLevel.coerceIn(0.04f, 1f))
                        drawRect(
                            color = if (enabled) barColor else TextMuted.copy(alpha = 0.35f),
                            topLeft = Offset(0f, h - fillHeight),
                            size = androidx.compose.ui.geometry.Size(w, fillHeight)
                        )
                    }
                    Text(
                        text = if (enabled) valueStr else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) TealReadout else TextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(normLevel * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontSize = 8.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
