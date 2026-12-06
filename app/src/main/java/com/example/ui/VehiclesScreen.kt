package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.TealReadout
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TitaniumSilver
import com.example.ui.theme.brushedMetalPanel
import com.example.ui.theme.carbonFiberBackground

/**
 * Step 1 of ECU Vehicle Selection:
 * - Clean 2-column Vehicle Category Grid with profile counts and distinct automotive visuals
 * - Global search bar that immediately shows matching compact vehicle rows across all 55 profiles
 */
@Composable
fun VehicleCategoriesScreen(
    selectedVehicle: VehicleModel,
    searchQuery: String,
    btState: BtConnectionState,
    isDemoMode: Boolean = false,
    favoriteVehicleIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onSelectCategory: (VehicleCategoryType) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectVehicle: (VehicleModel) -> Unit,
    onToggleFavorite: (VehicleModel) -> Unit = {}
) {
    val trimmedQuery = searchQuery.trim()
    val globalSearchResults = remember(trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            VehicleCatalog.searchVehicles(
                category = VehicleCategoryType.ALL,
                brand = "ALL",
                query = trimmedQuery
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .carbonFiberBackground()
            .testTag("vehicle_categories_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            SubScreenTopBar(
                title = "VEHICLE CATEGORIES",
                btState = btState,
                isDemoMode = isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "vehicle_categories_back_button"
            )

            VehicleSearchBar(
                query = searchQuery,
                placeholder = "Search model, brand, VEH ID or tooth wheel...",
                testTag = "vehicle_categories_search_input",
                onQueryChange = onSearchQueryChange
            )

            if (trimmedQuery.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${globalSearchResults.size} matching profile(s) across all categories",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (globalSearchResults.isEmpty()) {
                    EmptyVehicleSearchState(
                        message = "No vehicle or ECU profile matches \"$trimmedQuery\".",
                        onClear = { onSearchQueryChange("") }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("global_vehicle_search_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(globalSearchResults, key = { it.id }) { vehicle ->
                            VehicleProfileRowCard(
                                vehicle = vehicle,
                                isSelected = vehicle.id == selectedVehicle.id,
                                isFavorite = vehicle.id in favoriteVehicleIds,
                                onToggleFavorite = { onToggleFavorite(vehicle) },
                                onClick = { onSelectVehicle(vehicle) }
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SELECT A CATEGORY",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanGlow,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessedWell)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${VehicleCatalog.allVehicles.size} Profiles • ${VehicleCategoryType.entries.size} Groups",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealReadout,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("vehicle_category_grid"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(VehicleCategoryType.entries, key = { it.name }) { category ->
                        val profileCount = remember(category) { VehicleCatalog.countForCategory(category) }
                        val brandCount = remember(category) { VehicleCatalog.brandsForCategory(category).size }
                        VehicleCategoryGridCard(
                            category = category,
                            profileCount = profileCount,
                            brandCount = brandCount,
                            onClick = { onSelectCategory(category) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleCategoryGridCard(
    category: VehicleCategoryType,
    profileCount: Int,
    brandCount: Int,
    onClick: () -> Unit
) {
    val accentColor = categoryAccentColor(category)
    val icon = categoryIcon(category)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .brushedMetalPanel(
                cornerRadius = 16.dp,
                borderColor = accentColor.copy(alpha = 0.65f),
                borderWidth = 1.3.dp,
                elevated = true
            )
            .clickable { onClick() }
            .testTag("category_card_${category.name.lowercase()}")
    ) {
        // Top Visual Header with Profile Count Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .background(Color(0xFF061024))
        ) {
            when (category) {
                VehicleCategoryType.ALL -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_ecu_hardware_box_1794742207159),
                        contentDescription = category.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                VehicleCategoryType.LCV -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_lcv_pickup_bolero_1794745518078),
                        contentDescription = category.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                VehicleCategoryType.CAR_SUV -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_car_front_glow_1794742208220),
                        contentDescription = category.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                VehicleCategoryType.HCV_TRUCK -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_vehicle_truck_bench_1794742209701),
                        contentDescription = category.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                VehicleCategoryType.ECU_TRIGGER -> {
                    VehicleVectorSilhouette(
                        vehicle = remember { VehicleCatalog.findById("generic_60_2") },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                VehicleCategoryType.METER_EPS -> {
                    VehicleVectorSilhouette(
                        vehicle = remember { VehicleCatalog.findById("generic_meter_test") },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF061024).copy(alpha = 0.20f),
                                Color(0xFF061024).copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RecessedWell.copy(alpha = 0.90f))
                    .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RecessedWell.copy(alpha = 0.92f))
                    .border(1.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("category_count_${category.name.lowercase()}")
            ) {
                Text(
                    text = "$profileCount Profiles",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (brandCount == 1) "1 Brand" else "$brandCount Brands",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "OPEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open ${category.title}",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Step 2 of ECU Vehicle Selection:
 * - Selected Category header with profile count and back arrow to Category Grid
 * - In-category search bar & Brand Filter pills
 * - Compact horizontal vehicle rows with side thumbnail, Brand badge, VEH ID badge, and Crank/Cam pattern
 */
@Composable
fun CategoryVehiclesScreen(
    category: VehicleCategoryType,
    selectedBrandFilter: String,
    searchQuery: String,
    selectedVehicle: VehicleModel,
    btState: BtConnectionState,
    isDemoMode: Boolean = false,
    favoriteVehicleIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onSelectBrandFilter: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectVehicle: (VehicleModel) -> Unit,
    onToggleFavorite: (VehicleModel) -> Unit = {}
) {
    val hasCategoryFavorites = remember(category, favoriteVehicleIds) {
        VehicleCatalog.vehiclesForCategory(category).any { it.id in favoriteVehicleIds }
    }

    val categoryBrands = remember(category, hasCategoryFavorites) {
        buildList {
            add("ALL")
            if (hasCategoryFavorites) add("PINNED")
            addAll(VehicleCatalog.brandsForCategory(category))
        }
    }

    val totalCategoryCount = remember(category) {
        VehicleCatalog.countForCategory(category)
    }

    val filteredVehicles = remember(category, selectedBrandFilter, searchQuery, favoriteVehicleIds) {
        if (selectedBrandFilter.equals("PINNED", ignoreCase = true)) {
            VehicleCatalog.searchVehicles(category, "ALL", searchQuery)
                .filter { it.id in favoriteVehicleIds }
        } else {
            VehicleCatalog.searchVehicles(category, selectedBrandFilter, searchQuery)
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
                title = category.title,
                btState = btState,
                isDemoMode = isDemoMode,
                onBack = onBack,
                onOpenBluetoothSheet = onOpenBluetoothSheet,
                backTestTag = "category_vehicles_back_button",
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessedWell)
                            .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${filteredVehicles.size}/$totalCategoryCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealReadout,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )

            VehicleSearchBar(
                query = searchQuery,
                placeholder = "Search in ${category.title} (model, VEH ID, tooth wheel)...",
                testTag = "vehicle_search_input",
                onQueryChange = onSearchQueryChange
            )

            // Brand Filter Pills inside the selected category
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
                            if (brand == "PINNED") {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Pinned",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (brand != "ALL") {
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${filteredVehicles.size} Profiles",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredVehicles.isEmpty()) {
                EmptyVehicleSearchState(
                    message = "No matching profiles found in ${category.title}.",
                    onClear = {
                        onSearchQueryChange("")
                        onSelectBrandFilter("ALL")
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("category_vehicle_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredVehicles, key = { it.id }) { vehicle ->
                        val isSelected = vehicle.id == selectedVehicle.id
                        VehicleProfileRowCard(
                            vehicle = vehicle,
                            isSelected = isSelected,
                            isFavorite = vehicle.id in favoriteVehicleIds,
                            onToggleFavorite = { onToggleFavorite(vehicle) },
                            onClick = { onSelectVehicle(vehicle) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleProfileRowCard(
    vehicle: VehicleModel,
    isSelected: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val photoRes = vehiclePreviewDrawableOrNull(vehicle)
    val isLightStudio = photoRes != null && isLightStudioVehicleDrawable(vehicle)
    val ecuSummary = remember(vehicle.id) {
        val stripped = vehicle.ecuSystem
            .replace("(${vehicle.crankPattern})", "")
            .trim()
        if (stripped.isEmpty() || stripped.equals(vehicle.crankPattern, ignoreCase = true)) {
            vehicle.displayCategoryLabel
        } else {
            "${vehicle.displayCategoryLabel} • $stripped"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 84.dp)
            .brushedMetalPanel(
                cornerRadius = 14.dp,
                borderColor = if (isSelected) CyanGlow else BorderSubtle,
                borderWidth = if (isSelected) 1.6.dp else 1.dp,
                elevated = true
            )
            .clickable { onClick() }
            .padding(10.dp)
            .testTag("vehicle_card_${vehicle.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Side Thumbnail (uploaded photo or crisp vector silhouette)
        Box(
            modifier = Modifier
                .width(94.dp)
                .height(70.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isLightStudio) Color.White else Color(0xFF061024))
                .border(
                    width = 1.dp,
                    color = if (isSelected) CyanGlow else BorderSubtle,
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            if (photoRes != null) {
                Image(
                    painter = painterResource(id = photoRes),
                    contentDescription = "${vehicle.brand} ${vehicle.modelName}",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isLightStudio) 4.dp else 0.dp),
                    contentScale = if (isLightStudio) ContentScale.Fit else ContentScale.Crop
                )
            } else {
                VehicleVectorSilhouette(
                    vehicle = vehicle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected Vehicle",
                    tint = SignalGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                )
            }
        }

        // Center Scannable Details: Brand + VEH ID, Model Name, Crank/Cam Pattern + ECU
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleBrandBadge(brand = vehicle.brand, sizeDp = 18.dp)
                Text(
                    text = vehicle.brand,
                    style = MaterialTheme.typography.labelMedium,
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
                        .border(1.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("vehicle_veh_badge_${vehicle.id}")
                ) {
                    Text(
                        text = "VEH:${vehicle.arduinoVehId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealReadout,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Text(
                text = vehicle.modelName,
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ElectricBlue.copy(alpha = 0.22f))
                        .border(1.dp, CyanGlow.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("vehicle_pattern_${vehicle.id}")
                ) {
                    Text(
                        text = vehicle.crankPattern,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }

                Text(
                    text = ecuSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }

        // Pin Favorite Star + Right Arrow
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("vehicle_favorite_toggle_${vehicle.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Unpin ${vehicle.modelName}" else "Pin ${vehicle.modelName}",
                    tint = if (isFavorite) GoldAccent else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Select ${vehicle.modelName}",
                tint = if (isSelected) SignalGreen else CyanGlow,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun VehicleSearchBar(
    query: String,
    placeholder: String,
    testTag: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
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
            .testTag(testTag)
    )
}

@Composable
private fun EmptyVehicleSearchState(
    message: String,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onClear,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("vehicle_clear_filters_button")
        ) {
            Text("CLEAR FILTERS", fontWeight = FontWeight.Bold)
        }
    }
}

private fun categoryAccentColor(category: VehicleCategoryType): Color {
    return when (category) {
        VehicleCategoryType.ALL -> CyanGlow
        VehicleCategoryType.LCV -> SignalGreen
        VehicleCategoryType.CAR_SUV -> ElectricBlue
        VehicleCategoryType.HCV_TRUCK -> GoldAccent
        VehicleCategoryType.ECU_TRIGGER -> CyanGlow
        VehicleCategoryType.METER_EPS -> GoldAccent
    }
}

private fun categoryIcon(category: VehicleCategoryType): ImageVector {
    return when (category) {
        VehicleCategoryType.ALL -> Icons.Default.GridView
        VehicleCategoryType.LCV -> Icons.Default.LocalShipping
        VehicleCategoryType.CAR_SUV -> Icons.Default.DirectionsCar
        VehicleCategoryType.HCV_TRUCK -> Icons.Default.LocalShipping
        VehicleCategoryType.ECU_TRIGGER -> Icons.Default.SettingsInputComponent
        VehicleCategoryType.METER_EPS -> Icons.Default.Speed
    }
}

/**
 * Shared compact sub-screen top bar with Back Arrow, Screen Title, and Small Bluetooth Icon.
 */
@Composable
fun SubScreenTopBar(
    title: String,
    btState: BtConnectionState,
    isDemoMode: Boolean = false,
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
            if (isDemoMode && btState !is BtConnectionState.Connected) {
                DemoModeStatusPill()
            }
            trailingContent()
            SmallBluetoothStatusIcon(
                btState = btState,
                onClick = onOpenBluetoothSheet
            )
        }
    }
}
