package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.bluetooth.BtConnectionState
import com.example.data.StimulableSensor
import com.example.data.VehicleModel
import com.example.data.VehicleVisualType
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.StopRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TitaniumSilver
import com.example.ui.theme.WarningAmber

/**
 * Returns uploaded real vehicle photo drawable IDs for supported vehicle profiles,
 * or null when the card should render a crisp custom vector silhouette thumbnail.
 */
fun vehiclePreviewDrawableOrNull(vehicle: VehicleModel): Int? {
    return when (vehicle.id) {
        // Tata LCV & HCV
        "tata_ace_gold" -> R.drawable.vehicle_tata_ace_gold
        "tata_intra_v30_v50" -> R.drawable.vehicle_tata_intra
        "tata_yodha" -> R.drawable.vehicle_tata_yodha
        "tata_407_gold",
        "bharatbenz_bs6_truck" -> R.drawable.vehicle_tata_407_709
        "tata_aria_safari_dicor" -> R.drawable.vehicle_tata_aria

        // Mahindra LCV & SUV
        "mahindra_bolero_pickup" -> R.drawable.vehicle_mahindra_pickup
        "mahindra_genio_17c55" -> R.drawable.vehicle_mahindra_genio
        "mahindra_supro",
        "mahindra_supro_bs6" -> R.drawable.vehicle_mahindra_supro
        "mahindra_jeeto",
        "mahindra_jeeto_3cy" -> R.drawable.vehicle_mahindra_jeeto
        "mahindra_maxximo" -> R.drawable.vehicle_mahindra_maxximo
        "mahindra_old_scorpio_thar" -> R.drawable.vehicle_mahindra_thar
        "mahindra_scorpio_mhawk",
        "mahindra_scorpio_edc16c39" -> R.drawable.vehicle_mahindra_scorpio
        "mahindra_bolero_camper",
        "mahindra_xuv_bs6_md1" -> R.drawable.vehicle_mahindra_bolero_suv
        "mahindra_kuv100_pc" -> R.drawable.vehicle_mahindra_kuv100

        // Ashok Leyland & Force
        "ashok_leyland_dost" -> R.drawable.vehicle_ashok_dost
        "force_traveller" -> R.drawable.vehicle_force_traveller

        // Maruti Suzuki
        "maruti_eeco" -> R.drawable.vehicle_maruti_eeco
        "maruti_alto_3cy" -> R.drawable.vehicle_maruti_alto
        "maruti_wagonr_4cy",
        "maruti_wagonr_pc" -> R.drawable.vehicle_maruti_wagonr
        "maruti_swift_4cy" -> R.drawable.vehicle_maruti_swift
        "maruti_omni_5" -> R.drawable.vehicle_maruti_omni

        // Hyundai
        "hyundai_i20_petrol",
        "hyundai_i20_delphi_3_7",
        "hyundai_i20_p3_crank" -> R.drawable.vehicle_hyundai_i20
        "hyundai_verna_fluidic",
        "hyundai_verna_840",
        "hyundai_verna_410",
        "hyundai_santro_kefico" -> R.drawable.vehicle_hyundai_verna_santro

        else -> null
    }
}

fun vehiclePreviewDrawable(vehicle: VehicleModel): Int {
    return vehiclePreviewDrawableOrNull(vehicle) ?: when (vehicle.visualType) {
        VehicleVisualType.CAR_HATCH,
        VehicleVisualType.CAR_SEDAN -> R.drawable.img_car_front_glow_1794742208220
        VehicleVisualType.MINI_TRUCK -> R.drawable.img_lcv_minitruck_ace_1794745518081
        VehicleVisualType.PICKUP -> R.drawable.img_lcv_pickup_bolero_1794745518078
        VehicleVisualType.VAN -> R.drawable.img_lcv_force_traveller_1794749348476
        VehicleVisualType.SUV -> R.drawable.img_vehicle_suv_bench_1794742208615
        VehicleVisualType.COMMERCIAL_TRUCK -> R.drawable.img_vehicle_truck_bench_1794742209701
        VehicleVisualType.ECU_CHIP,
        VehicleVisualType.TRIGGER_WHEEL,
        VehicleVisualType.METER_CLUSTER -> R.drawable.img_ecu_hardware_box_1794742207159
    }
}

/**
 * Studio cutout images on light/white backgrounds should be displayed with ContentScale.Fit
 * on a white/light studio frame so vehicle bumpers and cargo beds are never cropped.
 */
fun isLightStudioVehicleDrawable(vehicle: VehicleModel): Boolean {
    return vehicle.id in setOf(
        "tata_ace_gold",
        "tata_intra_v30_v50",
        "tata_yodha",
        "tata_407_gold",
        "bharatbenz_bs6_truck",
        "tata_aria_safari_dicor",
        "mahindra_genio_17c55",
        "mahindra_jeeto",
        "mahindra_jeeto_3cy",
        "mahindra_maxximo",
        "mahindra_old_scorpio_thar",
        "mahindra_scorpio_mhawk",
        "mahindra_scorpio_edc16c39",
        "mahindra_bolero_camper",
        "mahindra_xuv_bs6_md1",
        "mahindra_kuv100_pc",
        "force_traveller",
        "maruti_eeco",
        "maruti_alto_3cy",
        "maruti_wagonr_4cy",
        "maruti_wagonr_pc",
        "maruti_swift_4cy",
        "maruti_omni_5",
        "hyundai_i20_petrol",
        "hyundai_i20_delphi_3_7",
        "hyundai_i20_p3_crank",
        "hyundai_verna_fluidic",
        "hyundai_verna_840",
        "hyundai_verna_410",
        "hyundai_santro_kefico"
    )
}

/**
 * AK ECU STIMULATOR app emblem uploaded by user.
 */
@Composable
fun HighFiAppLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .border(1.2.dp, CyanGlow.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_ak_ecu_stimulator_logo),
            contentDescription = "AK ECU STIMULATOR Logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Compact header lockup with high-fi logo + AK ECU STIMULATOR title.
 */
@Composable
fun AkSignalLabTitleRow(
    modifier: Modifier = Modifier,
    logoSize: Dp = 36.dp,
    fontSize: TextUnit = 17.sp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        HighFiAppLogoBadge(size = logoSize)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "AK ECU STIMULATOR",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = fontSize,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = TextWhite,
            maxLines = 1
        )
    }
}

/**
 * Small Bluetooth status icon shown in top bars ("SHOW BLUTOOTH CONNECTED AS SMALL ICON").
 */
@Composable
fun SmallBluetoothStatusIcon(
    btState: BtConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = btState is BtConnectionState.Connected
    val isBusy = btState is BtConnectionState.Connecting ||
        btState is BtConnectionState.Pairing ||
        btState is BtConnectionState.Scanning

    val iconTint = when {
        isConnected -> SignalGreen
        isBusy -> CyanGlow
        else -> StopRed
    }
    val borderCol = when {
        isConnected -> SignalGreen.copy(alpha = 0.75f)
        isBusy -> CyanGlow.copy(alpha = 0.75f)
        else -> BorderSubtle
    }

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(RecessedWell)
            .border(1.2.dp, borderCol, CircleShape)
            .clickable { onClick() }
            .testTag("small_bt_status_icon"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
            contentDescription = if (isConnected) "Bluetooth Connected" else "Bluetooth Disconnected",
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(iconTint)
        )
    }
}

/**
 * Compact amber status badge displayed in headers whenever Demo / Offline Mode is active.
 */
@Composable
fun DemoModeStatusPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val pillModifier = modifier
        .clip(RoundedCornerShape(8.dp))
        .background(RecessedWell)
        .border(1.dp, WarningAmber.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        .padding(horizontal = 8.dp, vertical = 5.dp)
        .testTag("demo_mode_status_badge")

    Row(
        modifier = pillModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Science,
            contentDescription = "Demo Mode Active",
            tint = WarningAmber,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "DEMO MODE",
            style = MaterialTheme.typography.labelSmall,
            color = WarningAmber,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

/**
 * Filled official-style automotive brand emblems for ALL LCV, CAR, HCV, and BUS brands.
 */
@Composable
fun VehicleBrandBadge(
    brand: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 36.dp
) {
    val upper = brand.uppercase()

    // Use real uploaded official brand images when provided
    val uploadedLogoRes = when {
        upper.contains("ASHOK") -> R.drawable.brand_logo_ashok_leyland
        upper.contains("MAHINDRA") -> R.drawable.brand_logo_mahindra
        upper.contains("BHARATBENZ") || upper.contains("BENZ") -> R.drawable.brand_logo_bharatbenz
        upper.contains("MARUTI") -> R.drawable.brand_logo_maruti_suzuki
        else -> null
    }

    if (uploadedLogoRes != null) {
        val isBharatBenz = upper.contains("BHARATBENZ") || upper.contains("BENZ")
        val isMaruti = upper.contains("MARUTI")
        Box(
            modifier = modifier
                .size(sizeDp)
                .clip(if (isBharatBenz) CircleShape else RoundedCornerShape(8.dp))
                .background(if (isBharatBenz) Color.Transparent else Color.White)
                .padding(if (isBharatBenz || isMaruti) 0.dp else 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = uploadedLogoRes),
                contentDescription = "$brand Logo",
                modifier = Modifier.fillMaxSize(),
                contentScale = if (isMaruti) ContentScale.Crop else ContentScale.Fit
            )
        }
        return
    }

    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when {
            upper.contains("TATA") -> {
                // Tata Motors Official Filled Tata Blue Oval + White Parallel Ribbon 'T'
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFF2872E8), Color(0xFF1A3A9C))),
                    topLeft = Offset(w * 0.04f, h * 0.16f),
                    size = Size(w * 0.92f, h * 0.68f)
                )
                drawOval(
                    color = TitaniumSilver.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.04f, h * 0.16f),
                    size = Size(w * 0.92f, h * 0.68f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                val leftRibbon = Path().apply {
                    moveTo(w * 0.16f, h * 0.36f)
                    quadraticTo(w * 0.42f, h * 0.25f, w * 0.44f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.78f)
                }
                val rightRibbon = Path().apply {
                    moveTo(w * 0.84f, h * 0.36f)
                    quadraticTo(w * 0.58f, h * 0.25f, w * 0.56f, h * 0.50f)
                    lineTo(w * 0.56f, h * 0.78f)
                }
                drawPath(
                    path = leftRibbon,
                    color = TextWhite,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = rightRibbon,
                    color = TextWhite,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("MAHINDRA") -> {
                // Mahindra Official Twin-Peaks M Emblem (Crimson & Chrome on Dark Shield)
                drawRoundRect(
                    color = Color(0xFF141824),
                    topLeft = Offset(w * 0.04f, h * 0.12f),
                    size = Size(w * 0.92f, h * 0.76f),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
                val peaks = Path().apply {
                    moveTo(w * 0.10f, h * 0.76f)
                    lineTo(w * 0.26f, h * 0.24f)
                    lineTo(cx, h * 0.54f)
                    lineTo(w * 0.74f, h * 0.24f)
                    lineTo(w * 0.90f, h * 0.76f)
                    lineTo(w * 0.74f, h * 0.76f)
                    lineTo(w * 0.66f, h * 0.46f)
                    lineTo(cx, h * 0.72f)
                    lineTo(w * 0.34f, h * 0.46f)
                    lineTo(w * 0.26f, h * 0.76f)
                    close()
                }
                drawPath(
                    path = peaks,
                    brush = Brush.verticalGradient(listOf(Color(0xFFE31837), Color(0xFF9C0B20)))
                )
                drawPath(
                    path = peaks,
                    color = TitaniumSilver,
                    style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            upper.contains("ASHOK") -> {
                // Ashok Leyland Official Filled Spanish Blue (#016FB6) Seal + White Spinning Wheel & 'L'
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF0284D8), Color(0xFF015A99))),
                    topLeft = Offset(w * 0.06f, h * 0.06f),
                    size = Size(w * 0.88f, h * 0.88f),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
                drawCircle(
                    color = TextWhite,
                    radius = w * 0.31f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Inner turbine spokes + central 'L'
                drawLine(
                    color = TextWhite.copy(alpha = 0.75f),
                    start = Offset(w * 0.24f, cy),
                    end = Offset(w * 0.76f, cy),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = TextWhite.copy(alpha = 0.75f),
                    start = Offset(cx, h * 0.24f),
                    end = Offset(cx, h * 0.76f),
                    strokeWidth = 1.2.dp.toPx()
                )
                val lMark = Path().apply {
                    moveTo(cx - w * 0.07f, h * 0.28f)
                    lineTo(cx - w * 0.07f, h * 0.64f)
                    lineTo(w * 0.68f, h * 0.64f)
                }
                drawPath(
                    path = lMark,
                    color = TextWhite,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("FORCE") -> {
                // Force Motors Official Filled Blue Circle (#176FC1) + White Italicized Forward 'F'
                drawCircle(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1A84E8), Color(0xFF0D55A8))),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = TitaniumSilver.copy(alpha = 0.7f),
                    radius = w * 0.44f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val fPath = Path().apply {
                    moveTo(w * 0.42f, h * 0.27f)
                    lineTo(w * 0.30f, h * 0.75f)
                    moveTo(w * 0.42f, h * 0.27f)
                    lineTo(w * 0.75f, h * 0.27f)
                    moveTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.64f, h * 0.50f)
                }
                drawPath(
                    path = fPath,
                    color = TextWhite,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("BHARATBENZ") || upper.contains("BENZ") -> {
                // BharatBenz Chrome Circular Metallic Shield + Daimler 3-Pointed Star
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF283246), Color(0xFF0A0F1B))),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = TitaniumSilver,
                    radius = w * 0.43f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                // Sculpted 3-Pointed Star
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(cx, cy),
                    end = Offset(cx, h * 0.11f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(cx, cy),
                    end = Offset(w * 0.17f, h * 0.75f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(cx, cy),
                    end = Offset(w * 0.83f, h * 0.75f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = TextWhite,
                    radius = w * 0.08f,
                    center = Offset(cx, cy)
                )
            }

            upper.contains("MARUTI") -> {
                // Maruti Suzuki Stylized 'S' in Suzuki Red & Blue
                drawRoundRect(
                    color = TextWhite,
                    topLeft = Offset(w * 0.06f, h * 0.08f),
                    size = Size(w * 0.88f, h * 0.84f),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
                val topS = Path().apply {
                    moveTo(w * 0.68f, h * 0.22f)
                    lineTo(w * 0.30f, h * 0.40f)
                    lineTo(w * 0.54f, h * 0.50f)
                }
                val botS = Path().apply {
                    moveTo(w * 0.46f, h * 0.50f)
                    lineTo(w * 0.70f, h * 0.60f)
                    lineTo(w * 0.32f, h * 0.78f)
                }
                drawPath(
                    path = topS,
                    color = Color(0xFFE41B23),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = botS,
                    color = Color(0xFF005BAA),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("HYUNDAI") -> {
                drawOval(
                    color = Color(0xFF003B7E),
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f)
                )
                drawOval(
                    color = TitaniumSilver,
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.38f, h * 0.30f),
                    end = Offset(w * 0.27f, h * 0.70f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.73f, h * 0.30f),
                    end = Offset(w * 0.62f, h * 0.70f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.33f, h * 0.53f),
                    end = Offset(w * 0.67f, h * 0.47f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            upper.contains("HONDA") -> {
                val trap = Path().apply {
                    moveTo(w * 0.14f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.16f)
                    lineTo(w * 0.78f, h * 0.84f)
                    lineTo(w * 0.22f, h * 0.84f)
                    close()
                }
                drawPath(path = trap, color = Color(0xFFCC0000))
                drawPath(
                    path = trap,
                    color = TitaniumSilver,
                    style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.30f, h * 0.27f),
                    end = Offset(w * 0.34f, h * 0.73f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.70f, h * 0.27f),
                    end = Offset(w * 0.66f, h * 0.73f),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.33f, h * 0.54f),
                    end = Offset(w * 0.67f, h * 0.54f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            upper.contains("TOYOTA") -> {
                drawOval(
                    color = Color(0xFFEB0A1E),
                    topLeft = Offset(w * 0.06f, h * 0.16f),
                    size = Size(w * 0.88f, h * 0.68f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawOval(
                    color = TitaniumSilver,
                    topLeft = Offset(w * 0.38f, h * 0.20f),
                    size = Size(w * 0.24f, h * 0.60f),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawOval(
                    color = TitaniumSilver,
                    topLeft = Offset(w * 0.20f, h * 0.22f),
                    size = Size(w * 0.60f, h * 0.24f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            upper.contains("KIA") -> {
                drawRoundRect(
                    color = Color(0xFF141824),
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
                val kiaPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.70f)
                    lineTo(w * 0.14f, h * 0.30f)
                    moveTo(w * 0.14f, h * 0.52f)
                    lineTo(w * 0.34f, h * 0.30f)
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.42f, h * 0.70f)
                    lineTo(w * 0.50f, h * 0.30f)
                    lineTo(w * 0.58f, h * 0.70f)
                    lineTo(w * 0.72f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.70f)
                }
                drawPath(
                    path = kiaPath,
                    color = TitaniumSilver,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("EICHER") -> {
                drawOval(
                    color = Color(0xFFE31E24),
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f)
                )
                listOf(0.38f, 0.50f, 0.62f).forEach { yFrac ->
                    drawLine(
                        color = TextWhite,
                        start = Offset(w * 0.24f, h * yFrac),
                        end = Offset(w * 0.76f, h * yFrac),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            upper.contains("VOLVO") -> {
                drawCircle(
                    color = Color(0xFF003057),
                    radius = w * 0.35f,
                    center = Offset(cx * 0.94f, cy * 1.06f)
                )
                drawCircle(
                    color = TitaniumSilver,
                    radius = w * 0.35f,
                    center = Offset(cx * 0.94f, cy * 1.06f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.18f, cy * 1.06f),
                    end = Offset(w * 0.76f, cy * 1.06f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(w * 0.66f, h * 0.36f),
                    end = Offset(w * 0.86f, h * 0.16f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(w * 0.70f, h * 0.16f),
                    end = Offset(w * 0.86f, h * 0.16f),
                    strokeWidth = 2.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = TitaniumSilver,
                    start = Offset(w * 0.86f, h * 0.16f),
                    end = Offset(w * 0.86f, h * 0.32f),
                    strokeWidth = 2.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            upper.contains("RENAULT") -> {
                // Renault Diamond Lozenge in Brushed Gold & Dark Gunmetal
                val diamond = Path().apply {
                    moveTo(cx, h * 0.10f)
                    lineTo(w * 0.82f, cy)
                    lineTo(cx, h * 0.90f)
                    lineTo(w * 0.18f, cy)
                    close()
                }
                val innerDiamond = Path().apply {
                    moveTo(cx, h * 0.28f)
                    lineTo(w * 0.65f, cy)
                    lineTo(cx, h * 0.72f)
                    lineTo(w * 0.35f, cy)
                    close()
                }
                drawPath(
                    path = diamond,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFFA000)))
                )
                drawPath(path = innerDiamond, color = Color(0xFF0A1224))
            }

            upper.contains("FORD") -> {
                // Ford Iconic Blue Oval
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1565C0), Color(0xFF002F6C))),
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f)
                )
                drawOval(
                    color = TitaniumSilver,
                    topLeft = Offset(w * 0.04f, h * 0.18f),
                    size = Size(w * 0.92f, h * 0.64f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                val fWave = Path().apply {
                    moveTo(w * 0.30f, h * 0.38f)
                    lineTo(w * 0.66f, h * 0.38f)
                    moveTo(w * 0.38f, h * 0.38f)
                    lineTo(w * 0.32f, h * 0.66f)
                    moveTo(w * 0.35f, h * 0.52f)
                    lineTo(w * 0.58f, h * 0.52f)
                }
                drawPath(
                    path = fWave,
                    color = TextWhite,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            upper.contains("CUMMINS") -> {
                // Cummins Crimson Shield + Bold White C
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFE53935), Color(0xFFB71C1C))),
                    topLeft = Offset(w * 0.06f, h * 0.08f),
                    size = Size(w * 0.88f, h * 0.84f),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
                drawArc(
                    color = TextWhite,
                    startAngle = 45f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            upper.contains("NISSAN") -> {
                // Nissan Chrome Ring + Horizontal Nameplate Bar
                drawCircle(
                    color = Color(0xFF0E1524),
                    radius = w * 0.43f,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = TitaniumSilver,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = TitaniumSilver,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = Color(0xFF1A2438),
                    topLeft = Offset(w * 0.08f, h * 0.38f),
                    size = Size(w * 0.84f, h * 0.24f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawLine(
                    color = TextWhite,
                    start = Offset(w * 0.14f, cy),
                    end = Offset(w * 0.86f, cy),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            upper.contains("SKODA") -> {
                // Skoda Emerald Winged-Arrow Emblem
                drawCircle(
                    color = Color(0xFF0E1626),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF4BA82E),
                    radius = w * 0.40f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2.dp.toPx())
                )
                val arrow = Path().apply {
                    moveTo(w * 0.24f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.76f, h * 0.44f)
                    lineTo(w * 0.56f, h * 0.50f)
                    lineTo(w * 0.70f, h * 0.68f)
                    close()
                }
                drawPath(path = arrow, color = Color(0xFF4BA82E))
            }

            upper.contains("DELPHI") -> {
                // Delphi Precision ECU Chip Badge
                drawRoundRect(
                    color = Color(0xFF0A1628),
                    topLeft = Offset(w * 0.08f, h * 0.08f),
                    size = Size(w * 0.84f, h * 0.84f),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
                drawRoundRect(
                    color = CyanGlow,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(color = Color(0xFFE53935), radius = w * 0.12f, center = Offset(cx, cy))
            }

            upper.contains("BOSCH") -> {
                // Bosch Silver Armature Circle in Crimson/Gunmetal Housing
                drawCircle(
                    color = Color(0xFF141824),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFFE53935),
                    radius = w * 0.42f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = TitaniumSilver,
                    radius = w * 0.28f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2.dp.toPx())
                )
                drawRect(
                    color = TitaniumSilver,
                    topLeft = Offset(w * 0.36f, h * 0.28f),
                    size = Size(w * 0.28f, h * 0.44f)
                )
            }

            upper.contains("TEST") -> {
                // Cluster & EPS Square-Wave Gauge Badge
                drawCircle(
                    color = Color(0xFF0D1729),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = Color(0xFFFFB300),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawLine(
                    color = SignalGreen,
                    start = Offset(cx, cy),
                    end = Offset(w * 0.72f, h * 0.30f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            upper.contains("GENERIC") -> {
                // Generic Toothed Reluctor Ring with Missing Tooth Gap
                drawCircle(
                    color = Color(0xFF0A1426),
                    radius = w * 0.44f,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = CyanGlow,
                    startAngle = 25f,
                    sweepAngle = 310f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawCircle(
                    color = TitaniumSilver,
                    radius = w * 0.14f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            else -> {
                // Default Precision ECU/Vehicle Badge
                drawCircle(
                    color = Color(0xFF0E1B33),
                    radius = w * 0.43f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = CyanGlow,
                    radius = w * 0.43f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = TitaniumSilver,
                    radius = w * 0.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

/**
 * Custom graphic logo drawn for EVERY sensor in Sensor Stimulation & ECU Sensor Picker.
 */
@Composable
fun SensorLogoBadge(
    sensor: StimulableSensor,
    accentColor: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 42.dp
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(10.dp))
            .background(RecessedWell)
            .border(1.2.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            when (sensor) {
                StimulableSensor.RAIL_PRESSURE -> {
                    // Common Rail fuel tube with 3 vertical injector drop ports
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.1f, h * 0.35f),
                        end = Offset(w * 0.9f, h * 0.35f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    listOf(0.25f, 0.5f, 0.75f).forEach { xFrac ->
                        drawLine(
                            color = TitaniumSilver,
                            start = Offset(w * xFrac, h * 0.35f),
                            end = Offset(w * xFrac, h * 0.80f),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = WarningAmber,
                        radius = w * 0.12f,
                        center = Offset(w * 0.85f, h * 0.35f)
                    )
                }

                StimulableSensor.ACCELERATOR -> {
                    // Accelerator pedal lever + foot pad + travel sweep arc
                    drawArc(
                        color = accentColor.copy(alpha = 0.75f),
                        startAngle = 210f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(w * 0.12f, h * 0.12f),
                        size = Size(w * 0.72f, h * 0.72f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = TitaniumSilver,
                        start = Offset(w * 0.24f, h * 0.82f),
                        end = Offset(w * 0.60f, h * 0.42f),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.48f, h * 0.24f),
                        end = Offset(w * 0.78f, h * 0.58f),
                        strokeWidth = 4.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = TitaniumSilver,
                        radius = w * 0.09f,
                        center = Offset(w * 0.24f, h * 0.82f)
                    )
                }

                StimulableSensor.COOLANT_TEMP -> {
                    // Brass probe thermometer + coolant wave lines
                    drawCircle(
                        color = accentColor,
                        radius = w * 0.17f,
                        center = Offset(cx, h * 0.72f)
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(cx, h * 0.18f),
                        end = Offset(cx, h * 0.68f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = TitaniumSilver,
                        start = Offset(cx + w * 0.16f, h * 0.30f),
                        end = Offset(w * 0.86f, h * 0.30f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = TitaniumSilver,
                        start = Offset(cx + w * 0.16f, h * 0.48f),
                        end = Offset(w * 0.82f, h * 0.48f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                StimulableSensor.VEHICLE_SPEED -> {
                    // Speedometer dial + needle
                    drawArc(
                        color = accentColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = Offset(w * 0.1f, h * 0.1f),
                        size = Size(w * 0.8f, h * 0.8f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = StopRed,
                        start = Offset(cx, cy),
                        end = Offset(w * 0.76f, h * 0.28f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = TitaniumSilver,
                        radius = w * 0.08f,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * Glossy 3D gradient automotive pill button.
 */
@Composable
fun GlossyActionButton(
    text: String,
    icon: ImageVector?,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color = Color.White.copy(alpha = 0.25f),
    testTag: String = "",
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor))
            )
            .border(1.dp, borderColor, shape)
            .clickable { onClick() }
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = TextWhite,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = TextWhite,
                maxLines = 1
            )
        }
    }
}

/**
 * Ascending 4-bar signal strength meter.
 */
@Composable
fun AscendingSignalBars(
    fraction: Float,
    activeColor: Color = SignalGreen,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    maxHeight: Dp = 28.dp
) {
    val safeFrac = fraction.coerceIn(0f, 1f)
    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..barCount) {
            val threshold = i.toFloat() / (barCount + 0.35f)
            val isLit = safeFrac >= threshold || (safeFrac > 0.02f && i == 1)
            val heightRatio = 0.32f + (0.68f * (i.toFloat() / barCount))
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight(heightRatio)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isLit) activeColor else TextMuted.copy(alpha = 0.25f)
                    )
            )
        }
    }
}
