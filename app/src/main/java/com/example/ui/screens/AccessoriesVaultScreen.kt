package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

data class VehicleAccessoryEntry(
    val vehicle: Vehicle,
    val accessory: VehicleAccessory
)

@Composable
fun AccessoriesVaultScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenAccessoryDetail: (vehicleId: String, accessoryId: String) -> Unit,
    onAddAccessoryForVehicle: (vehicleId: String) -> Unit,
    onEditAccessory: (vehicleId: String, accessoryId: String) -> Unit,
    onOpenAddVehicle: () -> Unit
) {
    val myVehicles = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }
    }
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var showVehiclePickerDialog by remember { mutableStateOf(false) }

    val activeCategories = remember(state.accessoryTaxonomy) {
        state.accessoryTaxonomy.activeCategories
    }

    val allEntries = remember(myVehicles) {
        myVehicles.flatMap { vehicle ->
            vehicle.effectiveAccessories.map { acc -> VehicleAccessoryEntry(vehicle, acc) }
        }
    }

    val filteredEntries = remember(allEntries, selectedVehicleId, selectedCategoryId) {
        allEntries.filter { entry ->
            (selectedVehicleId == null || entry.vehicle.id == selectedVehicleId) &&
                (selectedCategoryId == null || entry.accessory.effectiveCategoryId.equals(selectedCategoryId, ignoreCase = true))
        }
    }

    val totalSpend = remember(filteredEntries) {
        filteredEntries.sumOf { it.accessory.priceInr }
    }
    val distinctCategories = remember(filteredEntries) {
        filteredEntries.map { it.accessory.effectiveCategoryId }.distinct().size
    }

    val handleAddAccessory = {
        val targetId = selectedVehicleId
        when {
            myVehicles.isEmpty() -> onOpenAddVehicle()
            targetId != null -> onAddAccessoryForVehicle(targetId)
            myVehicles.size == 1 -> onAddAccessoryForVehicle(myVehicles.first().id)
            else -> showVehiclePickerDialog = true
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Accessories & Mods",
            subtitle = "${allEntries.size} mods across ${myVehicles.size} machines",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = handleAddAccessory,
                    modifier = Modifier.testTag("accessories_vault_add_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text(if (myVehicles.isEmpty()) "Add Vehicle" else "Add Mod", color = RideOrange)
                }
            }
        )

        if (myVehicles.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isSelected = selectedVehicleId == null
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedVehicleId = null },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Garage,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) Color.White else RideOrangeBright
                            )
                        },
                        label = { Text("All Machines (${allEntries.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("accessories_vehicle_chip_all")
                    )
                }
                items(myVehicles, key = { it.id }) { vehicle ->
                    val isSelected = selectedVehicleId == vehicle.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedVehicleId = if (isSelected) null else vehicle.id },
                        leadingIcon = {
                            Icon(
                                vehicle.type.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) Color.White else RideOrangeBright
                            )
                        },
                        label = { Text("${vehicle.name} (${vehicle.effectiveAccessories.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("accessories_vehicle_chip_${vehicle.id}")
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val isSelected = selectedCategoryId == null
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategoryId = null },
                    leadingIcon = {
                        Icon(
                            Icons.Default.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSelected) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedCard
                    ),
                    modifier = Modifier.testTag("accessories_cat_chip_all")
                )
            }
            items(activeCategories, key = { it.id }) { catSpec ->
                val isSelected = selectedCategoryId.equals(catSpec.id, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategoryId = if (isSelected) null else catSpec.id },
                    leadingIcon = {
                        Icon(
                            accessoryCategoryIconForKey(catSpec.iconKey, catSpec.category),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSelected) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text(catSpec.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedCard
                    ),
                    modifier = Modifier.testTag("accessories_cat_chip_${catSpec.id}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navBarBottomPadding(80.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredEntries.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VaultStatColumn(
                                icon = Icons.Default.Extension,
                                label = "Mods",
                                value = "${filteredEntries.size}",
                                modifier = Modifier.weight(1f)
                            )
                            VaultStatColumn(
                                icon = Icons.Default.LocalOffer,
                                label = "Build Value",
                                value = if (totalSpend > 0) formatInrFull(totalSpend) else "₹0",
                                modifier = Modifier.weight(1f)
                            )
                            VaultStatColumn(
                                icon = Icons.Default.Category,
                                label = "Categories",
                                value = "$distinctCategories",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (myVehicles.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.TwoWheeler,
                        title = "Add a machine first",
                        subtitle = "Add your motorcycle or bicycle in My Garage to attach accessories, mods, and build photos.",
                        actionLabel = "Add Vehicle",
                        onAction = onOpenAddVehicle
                    )
                }
            } else if (filteredEntries.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Extension,
                        title = "No accessories in this filter",
                        subtitle = "Track exhausts, crash guards, aux lights, luggage, suspension, and custom builds.",
                        actionLabel = "Add Accessory",
                        onAction = handleAddAccessory
                    )
                }
            } else {
                items(
                    items = filteredEntries,
                    key = { "${it.vehicle.id}_${it.accessory.id}" }
                ) { entry ->
                    VehicleAccessoryCard(
                        accessory = entry.accessory,
                        canRemove = false,
                        vehicleLabel = entry.vehicle.name,
                        onClick = { onOpenAccessoryDetail(entry.vehicle.id, entry.accessory.id) },
                        onEdit = { onEditAccessory(entry.vehicle.id, entry.accessory.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showVehiclePickerDialog) {
        AlertDialog(
            onDismissRequest = { showVehiclePickerDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Select Machine", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose which vehicle you want to add an accessory or mod to:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    myVehicles.forEach { vehicle ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showVehiclePickerDialog = false
                                    onAddAccessoryForVehicle(vehicle.id)
                                }
                                .testTag("pick_vehicle_for_acc_${vehicle.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    vehicle.type.icon,
                                    contentDescription = null,
                                    tint = RideOrangeBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = vehicle.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${vehicle.year} ${vehicle.make} ${vehicle.model} • ${vehicle.effectiveAccessories.size} mods",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = RideOrange
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVehiclePickerDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun VaultStatColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
