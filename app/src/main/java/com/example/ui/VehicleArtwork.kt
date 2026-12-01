package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.VehicleModel
import com.example.data.VehicleVisualType
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TitaniumSilver
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-contrast dark-mode automotive & ECU hardware vector illustrations for vehicle cards
 * that do not use an uploaded real-vehicle photo.
 */
@Composable
fun VehicleVectorSilhouette(
    vehicle: VehicleModel,
    modifier: Modifier = Modifier
) {
    val accent = when (vehicle.visualType) {
        VehicleVisualType.PICKUP,
        VehicleVisualType.MINI_TRUCK -> SignalGreen
        VehicleVisualType.COMMERCIAL_TRUCK -> GoldAccent
        VehicleVisualType.SUV,
        VehicleVisualType.CAR_HATCH,
        VehicleVisualType.CAR_SEDAN,
        VehicleVisualType.VAN -> CyanGlow
        VehicleVisualType.ECU_CHIP -> CyanGlow
        VehicleVisualType.TRIGGER_WHEEL -> SignalGreen
        VehicleVisualType.METER_CLUSTER -> GoldAccent
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1426), Color(0xFF050A14))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle blueprint grid horizon & glow
            for (i in 1..4) {
                val y = h * (0.20f * i)
                drawLine(
                    color = accent.copy(alpha = 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawLine(
                color = accent.copy(alpha = 0.35f),
                start = Offset(w * 0.10f, h * 0.80f),
                end = Offset(w * 0.90f, h * 0.80f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            when (vehicle.visualType) {
                VehicleVisualType.PICKUP -> drawPickupSilhouette(w, h, accent)
                VehicleVisualType.MINI_TRUCK -> drawMiniTruckSilhouette(w, h, accent)
                VehicleVisualType.COMMERCIAL_TRUCK -> drawHeavyTruckSilhouette(w, h, accent)
                VehicleVisualType.SUV -> drawSuvSilhouette(w, h, accent)
                VehicleVisualType.CAR_HATCH -> drawHatchbackSilhouette(w, h, accent)
                VehicleVisualType.CAR_SEDAN -> drawSedanSilhouette(w, h, accent)
                VehicleVisualType.VAN -> drawVanSilhouette(w, h, accent)
                VehicleVisualType.ECU_CHIP -> drawEcuCircuitBoard(w, h, accent)
                VehicleVisualType.TRIGGER_WHEEL -> drawTriggerWheelArtwork(w, h, accent)
                VehicleVisualType.METER_CLUSTER -> drawMeterClusterArtwork(w, h, accent)
            }
        }
    }
}

private fun DrawScope.drawWheel(cx: Float, cy: Float, r: Float, accent: Color) {
    drawCircle(color = Color(0xFF0D1420), radius = r, center = Offset(cx, cy))
    drawCircle(
        color = TitaniumSilver,
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4.dp.toPx())
    )
    drawCircle(
        color = accent,
        radius = r * 0.45f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6.dp.toPx())
    )
    drawCircle(color = TitaniumSilver, radius = r * 0.16f, center = Offset(cx, cy))
}

private fun DrawScope.drawPickupSilhouette(w: Float, h: Float, accent: Color) {
    val body = Path().apply {
        moveTo(w * 0.18f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.46f)
        lineTo(w * 0.42f, h * 0.46f)
        lineTo(w * 0.45f, h * 0.28f)
        lineTo(w * 0.66f, h * 0.28f)
        lineTo(w * 0.74f, h * 0.45f)
        lineTo(w * 0.84f, h * 0.48f)
        lineTo(w * 0.84f, h * 0.68f)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(Color(0xFF283A58), Color(0xFF131D30))))
    drawPath(body, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    val cabWin = Path().apply {
        moveTo(w * 0.47f, h * 0.45f)
        lineTo(w * 0.49f, h * 0.32f)
        lineTo(w * 0.63f, h * 0.32f)
        lineTo(w * 0.69f, h * 0.45f)
        close()
    }
    drawPath(cabWin, accent.copy(alpha = 0.24f))
    drawWheel(w * 0.31f, h * 0.69f, h * 0.11f, accent)
    drawWheel(w * 0.72f, h * 0.69f, h * 0.11f, accent)
}

private fun DrawScope.drawMiniTruckSilhouette(w: Float, h: Float, accent: Color) {
    // Cargo deck
    drawRoundRect(
        color = Color(0xFF1D2B42),
        topLeft = Offset(w * 0.16f, h * 0.44f),
        size = Size(w * 0.40f, h * 0.24f),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.16f, h * 0.44f),
        size = Size(w * 0.40f, h * 0.24f),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(2.dp.toPx())
    )
    // Cab
    val cab = Path().apply {
        moveTo(w * 0.58f, h * 0.68f)
        lineTo(w * 0.58f, h * 0.28f)
        lineTo(w * 0.73f, h * 0.28f)
        lineTo(w * 0.82f, h * 0.48f)
        lineTo(w * 0.82f, h * 0.68f)
        close()
    }
    drawPath(cab, Brush.verticalGradient(listOf(Color(0xFF2B3E5E), Color(0xFF152033))))
    drawPath(cab, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    drawWheel(w * 0.30f, h * 0.70f, h * 0.105f, accent)
    drawWheel(w * 0.71f, h * 0.70f, h * 0.105f, accent)
}

private fun DrawScope.drawHeavyTruckSilhouette(w: Float, h: Float, accent: Color) {
    // High-roof container / trailer box
    drawRoundRect(
        color = Color(0xFF1A263C),
        topLeft = Offset(w * 0.14f, h * 0.24f),
        size = Size(w * 0.44f, h * 0.42f),
        cornerRadius = CornerRadius(5.dp.toPx())
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.85f),
        topLeft = Offset(w * 0.14f, h * 0.24f),
        size = Size(w * 0.44f, h * 0.42f),
        cornerRadius = CornerRadius(5.dp.toPx()),
        style = Stroke(2.dp.toPx())
    )
    // Heavy tractor cab
    val cab = Path().apply {
        moveTo(w * 0.60f, h * 0.68f)
        lineTo(w * 0.60f, h * 0.25f)
        lineTo(w * 0.77f, h * 0.25f)
        lineTo(w * 0.84f, h * 0.46f)
        lineTo(w * 0.84f, h * 0.68f)
        close()
    }
    drawPath(cab, Brush.verticalGradient(listOf(Color(0xFF334768), Color(0xFF18243A))))
    drawPath(cab, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    drawWheel(w * 0.24f, h * 0.70f, h * 0.10f, accent)
    drawWheel(w * 0.43f, h * 0.70f, h * 0.10f, accent)
    drawWheel(w * 0.74f, h * 0.70f, h * 0.105f, accent)
}

private fun DrawScope.drawSuvSilhouette(w: Float, h: Float, accent: Color) {
    // Rear-mounted spare wheel for rugged Scorpio/Thar SUV look
    drawRoundRect(
        color = Color(0xFF152033),
        topLeft = Offset(w * 0.16f, h * 0.36f),
        size = Size(w * 0.05f, h * 0.22f),
        cornerRadius = CornerRadius(3.dp.toPx())
    )
    val suv = Path().apply {
        moveTo(w * 0.21f, h * 0.68f)
        lineTo(w * 0.21f, h * 0.30f)
        lineTo(w * 0.58f, h * 0.28f)
        lineTo(w * 0.68f, h * 0.44f)
        lineTo(w * 0.83f, h * 0.46f)
        lineTo(w * 0.84f, h * 0.68f)
        close()
    }
    drawPath(suv, Brush.verticalGradient(listOf(Color(0xFF283D5E), Color(0xFF121C2E))))
    drawPath(suv, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    val windowStrip = Path().apply {
        moveTo(w * 0.25f, h * 0.44f)
        lineTo(w * 0.25f, h * 0.33f)
        lineTo(w * 0.56f, h * 0.32f)
        lineTo(w * 0.64f, h * 0.44f)
        close()
    }
    drawPath(windowStrip, accent.copy(alpha = 0.22f))
    drawWheel(w * 0.32f, h * 0.69f, h * 0.115f, accent)
    drawWheel(w * 0.71f, h * 0.69f, h * 0.115f, accent)
}

private fun DrawScope.drawHatchbackSilhouette(w: Float, h: Float, accent: Color) {
    val hatch = Path().apply {
        moveTo(w * 0.20f, h * 0.68f)
        lineTo(w * 0.22f, h * 0.44f)
        lineTo(w * 0.32f, h * 0.31f)
        lineTo(w * 0.58f, h * 0.31f)
        lineTo(w * 0.70f, h * 0.46f)
        lineTo(w * 0.82f, h * 0.50f)
        lineTo(w * 0.82f, h * 0.68f)
        close()
    }
    drawPath(hatch, Brush.verticalGradient(listOf(Color(0xFF2A3E60), Color(0xFF131D30))))
    drawPath(hatch, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    val glass = Path().apply {
        moveTo(w * 0.28f, h * 0.46f)
        lineTo(w * 0.34f, h * 0.35f)
        lineTo(w * 0.56f, h * 0.35f)
        lineTo(w * 0.65f, h * 0.46f)
        close()
    }
    drawPath(glass, accent.copy(alpha = 0.24f))
    drawWheel(w * 0.33f, h * 0.69f, h * 0.105f, accent)
    drawWheel(w * 0.69f, h * 0.69f, h * 0.105f, accent)
}

private fun DrawScope.drawSedanSilhouette(w: Float, h: Float, accent: Color) {
    val sedan = Path().apply {
        moveTo(w * 0.16f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.48f)
        lineTo(w * 0.31f, h * 0.45f)
        lineTo(w * 0.40f, h * 0.31f)
        lineTo(w * 0.61f, h * 0.31f)
        lineTo(w * 0.71f, h * 0.46f)
        lineTo(w * 0.85f, h * 0.50f)
        lineTo(w * 0.85f, h * 0.68f)
        close()
    }
    drawPath(sedan, Brush.verticalGradient(listOf(Color(0xFF2B4163), Color(0xFF141E30))))
    drawPath(sedan, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    val glass = Path().apply {
        moveTo(w * 0.34f, h * 0.45f)
        lineTo(w * 0.41f, h * 0.34f)
        lineTo(w * 0.59f, h * 0.34f)
        lineTo(w * 0.67f, h * 0.45f)
        close()
    }
    drawPath(glass, accent.copy(alpha = 0.24f))
    drawWheel(w * 0.30f, h * 0.69f, h * 0.105f, accent)
    drawWheel(w * 0.71f, h * 0.69f, h * 0.105f, accent)
}

private fun DrawScope.drawVanSilhouette(w: Float, h: Float, accent: Color) {
    val van = Path().apply {
        moveTo(w * 0.18f, h * 0.68f)
        lineTo(w * 0.18f, h * 0.32f)
        lineTo(w * 0.66f, h * 0.30f)
        lineTo(w * 0.78f, h * 0.46f)
        lineTo(w * 0.83f, h * 0.52f)
        lineTo(w * 0.83f, h * 0.68f)
        close()
    }
    drawPath(van, Brush.verticalGradient(listOf(Color(0xFF2A3E5E), Color(0xFF121C2E))))
    drawPath(van, accent, style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))
    drawRoundRect(
        color = accent.copy(alpha = 0.22f),
        topLeft = Offset(w * 0.23f, h * 0.36f),
        size = Size(w * 0.46f, h * 0.12f),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawWheel(w * 0.31f, h * 0.69f, h * 0.105f, accent)
    drawWheel(w * 0.71f, h * 0.69f, h * 0.105f, accent)
}

private fun DrawScope.drawEcuCircuitBoard(w: Float, h: Float, accent: Color) {
    val boardLeft = w * 0.24f
    val boardTop = h * 0.18f
    val boardW = w * 0.52f
    val boardH = h * 0.60f

    drawRoundRect(
        color = Color(0xFF0E1B2E),
        topLeft = Offset(boardLeft, boardTop),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(10.dp.toPx())
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(boardLeft, boardTop),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(10.dp.toPx()),
        style = Stroke(2.dp.toPx())
    )

    // Gold edge connector pins
    for (i in 0..7) {
        val x = boardLeft + boardW * (0.14f + i * 0.10f)
        drawLine(GoldAccent, Offset(x, boardTop - 8.dp.toPx()), Offset(x, boardTop), 2.2.dp.toPx(), StrokeCap.Round)
        drawLine(GoldAccent, Offset(x, boardTop + boardH), Offset(x, boardTop + boardH + 8.dp.toPx()), 2.2.dp.toPx(), StrokeCap.Round)
    }

    // Central MCU IC die
    drawRoundRect(
        color = Color(0xFF1B2B44),
        topLeft = Offset(w * 0.40f, h * 0.34f),
        size = Size(w * 0.20f, h * 0.28f),
        cornerRadius = CornerRadius(5.dp.toPx())
    )
    drawRoundRect(
        color = TitaniumSilver,
        topLeft = Offset(w * 0.40f, h * 0.34f),
        size = Size(w * 0.20f, h * 0.28f),
        cornerRadius = CornerRadius(5.dp.toPx()),
        style = Stroke(1.8.dp.toPx())
    )
}

private fun DrawScope.drawTriggerWheelArtwork(w: Float, h: Float, accent: Color) {
    val cx = w * 0.50f
    val cy = h * 0.48f
    val rOuter = h * 0.33f
    val rInner = h * 0.23f

    // Toothed reluctor wheel with missing-tooth gap at top
    val toothCount = 24
    for (i in 0 until toothCount) {
        if (i == 18 || i == 19) continue
        val angleRad = (i * (360f / toothCount)) * (PI / 180.0)
        val x1 = cx + (rInner * cos(angleRad)).toFloat()
        val y1 = cy + (rInner * sin(angleRad)).toFloat()
        val x2 = cx + (rOuter * cos(angleRad)).toFloat()
        val y2 = cy + (rOuter * sin(angleRad)).toFloat()
        drawLine(accent, Offset(x1, y1), Offset(x2, y2), 3.dp.toPx(), StrokeCap.Butt)
    }

    drawCircle(
        color = Color(0xFF101C30),
        radius = rInner,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = TitaniumSilver,
        radius = rInner,
        center = Offset(cx, cy),
        style = Stroke(2.dp.toPx())
    )
    drawCircle(
        color = GoldAccent,
        radius = rInner * 0.34f,
        center = Offset(cx, cy),
        style = Stroke(2.dp.toPx())
    )
}

private fun DrawScope.drawMeterClusterArtwork(w: Float, h: Float, accent: Color) {
    val rGauge = h * 0.27f
    val leftCx = w * 0.37f
    val rightCx = w * 0.63f
    val cy = h * 0.48f

    listOf(Pair(leftCx, CyanGlow), Pair(rightCx, accent)).forEachIndexed { idx, (gx, col) ->
        drawCircle(color = Color(0xFF0C1526), radius = rGauge, center = Offset(gx, cy))
        drawCircle(color = TitaniumSilver, radius = rGauge, center = Offset(gx, cy), style = Stroke(2.dp.toPx()))
        drawArc(
            color = col,
            startAngle = 140f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(gx - rGauge * 0.72f, cy - rGauge * 0.72f),
            size = Size(rGauge * 1.44f, rGauge * 1.44f),
            style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round)
        )
        val needleEnd = if (idx == 0) Offset(gx + rGauge * 0.55f, cy - rGauge * 0.40f) else Offset(gx + rGauge * 0.60f, cy - rGauge * 0.20f)
        drawLine(SignalGreen, Offset(gx, cy), needleEnd, 2.6.dp.toPx(), StrokeCap.Round)
        drawCircle(TextWhiteColor, radius = 3.5.dp.toPx(), center = Offset(gx, cy))
    }
}

private val TextWhiteColor = Color(0xFFF3F6FC)
