package com.example.ui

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.VehicleCategoryType
import com.example.data.VehicleModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RecessedWell
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TitaniumSilver
import com.example.ui.theme.brushedMetalPanel
import com.example.ui.theme.carbonFiberBackground

/**
 * Unified Vehicle Library Screen inside ECU STIMULATION:
 * - Search bar across models, brands, and ECU patterns
 * - Top Vehicle Category Tabs: ALL, LCV, CAR & SUV, HCV & TRUCK, ECU & TRIGGER, METER & EPS
 * - Secondary Brand Filter row dynamically scoped to the active Category tab
 * - Vehicle Cards with custom Brand Logo badge + uploaded photo or crisp Vector Silhouette thumbnail
 * - Tapping any card sends VEH:<id>\n + CAM:<0|1>\n and opens the ECU Control Deck
 */
@Composable
fun CategoryVehiclesScreen(
    category: VehicleCategoryType,
    selectedBrandFilter: String,
    searchQuery: String,
    selectedVehicle: VehicleModel,
    btState: BtConnectionState,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onSelectCategory: (VehicleCategoryType) -> Unit,
    onSelectBrandFilter: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectVehicle: (VehicleModel) -> Unit
) {
    val categoryBrands = remember(category) {
        listOf("ALL") + VehicleCatalog.brandsForCategory(category)
    }

    val filteredVehicles = remember(category, selectedBrandFilter, searchQuery) {
        val base = VehicleCatalog.vehiclesForCategoryAndBrand(category, selectedBrandFilter)
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            base
        } else {
            base.filter {
                it.modelName.contains(q, ignoreCase = true) ||
                    it.brand.contains(q, ignoreCase = true) ||
                    it.ecuSystem.contains(q, ignoreCase = true) ||
                    it.displayCategoryLabel.contains(q, ignoreCase = true) ||
                    it.category.contains(q, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("category_vehicles_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "VEHICLE LIBRARY",
                btState = btState,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "category_vehicles_back_button"
            )

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search model, brand or ECU system...",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Vehicles",
                        tint = CyanGlow
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanGlow,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedContainerColor = RecessedWell,
                    unfocusedContainerColor = RecessedWell
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("vehicle_search_input")
            )

            // Top Vehicle Categories Row (ALL, LCV, CAR & SUV, HCV & TRUCK, ECU & TRIGGER, METER & EPS)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("vehicle_category_tabs_row")
            ) {
                items(VehicleCategoryType.entries) { tabCategory ->
                    val isSelected = tabCategory == category
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) ElectricBlue.copy(alpha = 0.28f) else RecessedWell)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) CyanGlow else BorderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectCategory(tabCategory) }
                            .padding(horizontal = 14.dp)
                            .testTag("category_tab_${tabCategory.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabCategory.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) CyanGlow else TextWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Secondary Brand Filter Row (ALL + Brands in active category)
            if (categoryBrands.size > 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("vehicle_brand_filters_row")
                ) {
                    items(categoryBrands) { brand ->
                        val isSelected = selectedBrandFilter.equals(brand, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) CyanGlow.copy(alpha = 0.18f) else RecessedWell)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) CyanGlow else BorderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectBrandFilter(brand) }
                                .padding(horizontal = 12.dp)
                                .testTag("brand_chip_${brand.lowercase().replace(" ", "_").replace("/", "_")}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (brand != "ALL") {
                                VehicleBrandBadge(brand = brand, sizeDp = 22.dp)
                            }
                            Text(
                                text = brand,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) CyanGlow else TitaniumSilver,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (filteredVehicles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching profiles found in ${category.title}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("category_vehicle_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredVehicles, key = { it.id }) { vehicle ->
                        val isSelected = vehicle.id == selectedVehicle.id
                        VehicleProfileCard(
                            vehicle = vehicle,
                            isSelected = isSelected,
                            onClick = { onSelectVehicle(vehicle) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleProfileCard(
    vehicle: VehicleModel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 16.dp,
                borderColor = if (isSelected) CyanGlow else BorderSubtle,
                borderWidth = if (isSelected) 1.6.dp else 1.dp,
                elevated = true
            )
            .clickable { onClick() }
            .testTag("vehicle_card_${vehicle.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val photoRes = vehiclePreviewDrawableOrNull(vehicle)
            val isLightStudio = photoRes != null && isLightStudioVehicleDrawable(vehicle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .background(if (isLightStudio) Color.White else Color(0xFF061024))
            ) {
                if (photoRes != null) {
                    Image(
                        painter = painterResource(id = photoRes),
                        contentDescription = "${vehicle.brand} ${vehicle.modelName}",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isLightStudio) 8.dp else 0.dp),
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
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    if (isLightStudio) Color(0xFF061024).copy(alpha = 0.25f) else Color(0xFF061024).copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // Brand Logo Emblem Badge in top-left corner
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RecessedWell.copy(alpha = 0.88f))
                        .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleBrandBadge(brand = vehicle.brand, sizeDp = 22.dp)
                    Text(
                        text = vehicle.brand,
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumSilver,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected Vehicle",
                        tint = SignalGreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(26.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vehicle.modelName,
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${vehicle.displayCategoryLabel} • ${vehicle.ecuSystem}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ElectricBlue.copy(alpha = 0.22f))
                        .border(1.dp, CyanGlow.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "SELECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Shared compact sub-screen top bar with Back Arrow, Screen Title, and Small Bluetooth Icon.
 */
@Composable
fun SubScreenTopBar(
    title: String,
    btState: BtConnectionState,
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    backTestTag: String = "subscreen_back_button",
    trailingContent: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            trailingContent()
            SmallBluetoothStatusIcon(
                btState = btState,
                onClick = onOpenBluetoothSheet
            )
        }
    }
}
