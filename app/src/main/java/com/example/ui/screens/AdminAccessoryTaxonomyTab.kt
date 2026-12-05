package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.firebase.AdminBackendContract
import com.example.ui.components.SectionHeaderWithIcon
import com.example.ui.components.StatusPill
import com.example.ui.components.accessoryCategoryIconForKey
import com.example.ui.components.formatInrFull
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAccessoryTaxonomyTab(
    taxonomy: AccessoryTaxonomyCatalog,
    isSyncedFromCloud: Boolean,
    isSaving: Boolean,
    onPublishAllToFirestore: () -> Unit,
    onUpsertCategory: (AccessoryCategorySpec, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpsertSubCategory: (categoryId: String, subCategoryName: String, vehicleTypes: Set<VehicleType>) -> Unit,
    onRemoveSubCategory: (categoryId: String, subCategoryName: String) -> Unit,
    onAddBrand: (categoryId: String, subCategoryName: String, brandName: String) -> Unit,
    onRemoveBrand: (categoryId: String, subCategoryName: String, brandName: String) -> Unit,
    onUpsertProduct: (categoryId: String, subCategoryName: String, product: AccessoryProductOption) -> Unit,
    onRemoveProduct: (categoryId: String, subCategoryName: String, brand: String, productName: String) -> Unit,
    onAddPhotoPreset: (categoryId: String, label: String, uri: String) -> Unit,
    onRemovePhotoPreset: (categoryId: String, uriOrLabel: String) -> Unit,
    onAddStorePreset: (AccessoryStorePreset) -> Unit,
    onRemoveStorePreset: (String) -> Unit
) {
    val allCategories = remember(taxonomy) { taxonomy.allCategoriesSorted }
    var selectedCategoryId by remember(allCategories) {
        mutableStateOf(allCategories.firstOrNull()?.id ?: AccessoryCategory.PROTECTION_ARMOR.name)
    }
    val selectedSpec = remember(taxonomy, selectedCategoryId) {
        allCategories.firstOrNull { it.id == selectedCategoryId }
            ?: allCategories.firstOrNull()
            ?: AccessoryCatalog.allDefaultSpecs.first()
    }

    var selectedSubName by remember(selectedSpec.id, selectedSpec.subCategories) {
        mutableStateOf(selectedSpec.subCategories.firstOrNull()?.name.orEmpty())
    }
    LaunchedEffect(selectedSpec.id, selectedSpec.subCategories) {
        if (selectedSpec.subCategories.none { it.name.equals(selectedSubName, ignoreCase = true) }) {
            selectedSubName = selectedSpec.subCategories.firstOrNull()?.name.orEmpty()
        }
    }
    val selectedSub = remember(selectedSpec, selectedSubName) {
        selectedSpec.subCategories.firstOrNull { it.name.equals(selectedSubName, ignoreCase = true) }
            ?: selectedSpec.subCategories.firstOrNull()
    }

    val subBrands = remember(selectedSub) {
        if (selectedSub == null) emptyList()
        else (selectedSub.brands + selectedSub.productsByBrand.keys).distinctBy { it.lowercase() }
    }
    var selectedBrand by remember(selectedSpec.id, selectedSub?.name, subBrands) {
        mutableStateOf(subBrands.firstOrNull().orEmpty())
    }
    LaunchedEffect(selectedSpec.id, selectedSub?.name, subBrands) {
        if (subBrands.none { it.equals(selectedBrand, ignoreCase = true) }) {
            selectedBrand = subBrands.firstOrNull().orEmpty()
        }
    }

    var editingCategory by remember { mutableStateOf<Pair<AccessoryCategorySpec, Boolean>?>(null) }
    var editingProduct by remember { mutableStateOf<AccessoryProductOption?>(null) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddStoreDialog by remember { mutableStateOf(false) }

    // Inline quick-add inputs
    var newSubInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newSubSupportsBike by remember(selectedSpec.id) { mutableStateOf(true) }
    var newSubSupportsBicycle by remember(selectedSpec.id) { mutableStateOf(true) }
    var newBrandInput by remember(selectedSpec.id, selectedSub?.name) { mutableStateOf("") }
    var newPhotoLabelInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newPhotoUriInput by remember(selectedSpec.id) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Firestore Status & 1-Tap Publish Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderWithIcon(
                            Icons.Default.Extension,
                            "Mods & Accessories Taxonomy",
                            RideOrangeBright,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = if (isSyncedFromCloud) "Firestore v${taxonomy.version}" else "Ready to Publish",
                            containerColor = if (isSyncedFromCloud) StatusGreenDim else RideAmberDim,
                            contentColor = if (isSyncedFromCloud) StatusGreen else RideAmber,
                            icon = if (isSyncedFromCloud) Icons.Default.CloudDone else Icons.Default.CloudUpload
                        )
                    }
                    Text(
                        "Same shared taxonomy consumed by the Rider Add Mod panel and RideCircle Admin. Every category, subcategory, brand, product with MRP & specs, photo preset, and store preset syncs live to Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "Path: /${AdminBackendContract.COL_CATALOGS}/${AdminBackendContract.DOC_ACCESSORY_TAXONOMY}  •  ${allCategories.size} categories  •  ${taxonomy.totalSubCategoriesCount} subcategories  •  ${taxonomy.totalBrandsCount} brands  •  ${taxonomy.totalProductsCount} products",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Button(
                        onClick = onPublishAllToFirestore,
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_accessory_taxonomy_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isSaving) "Saving Mods Taxonomy to Firestore..." else "Sync / Publish All Mod Options to Firestore",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Category Selector Grid + Add New Category
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderWithIcon(
                            Icons.Default.GridView,
                            "Mod Categories (${allCategories.size})",
                            TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                editingCategory = AccessoryCategorySpec(
                                    category = AccessoryCategory.PROTECTION_ARMOR,
                                    id = "",
                                    label = "",
                                    iconKey = "CUSTOM",
                                    bannerTitle = "",
                                    bannerSubtitle = "Track custom mods, fitment specs, MRP, and purchase store.",
                                    vehicleTypes = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
                                    subCategories = emptyList(),
                                    sortOrder = allCategories.size
                                ) to true
                            },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("admin_add_accessory_category_btn"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RideOrangeDim,
                                contentColor = RideOrangeBright
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allCategories.forEach { spec ->
                            val isSelected = spec.id == selectedSpec.id
                            val catIcon = accessoryCategoryIconForKey(spec.iconKey, spec.category)
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedCategoryId = spec.id }
                                    .testTag("admin_acc_cat_${spec.id.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isSelected -> RideOrangeDim
                                    !spec.isActive -> ElevatedCardHigh.copy(alpha = 0.5f)
                                    else -> ElevatedCardHigh
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> RideOrange
                                        !spec.isActive -> StatusRed.copy(alpha = 0.4f)
                                        else -> SubtleBorder
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) RideOrange else CharcoalSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = spec.label,
                                            tint = if (isSelected) Color.White else RideOrangeBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = if (spec.isActive) spec.label else "${spec.label} (Off)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) RideOrangeBright else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))

                    // Selected category header + Edit / Disable actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSpec.bannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedSpec.bannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val compatLabel = buildList {
                                if (VehicleType.BIKE in selectedSpec.vehicleTypes) add("Motorcycle")
                                if (VehicleType.BICYCLE in selectedSpec.vehicleTypes) add("Bicycle")
                            }.joinToString(" • ").ifBlank { "All" }
                            Text(
                                text = "Compatibility: $compatLabel  •  ${selectedSpec.subCategories.size} subcategories",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { editingCategory = selectedSpec to false },
                                modifier = Modifier.testTag("admin_edit_acc_category_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit category", tint = RideOrangeBright)
                            }
                            if (selectedSpec.isBuiltIn && !selectedSpec.isActive) {
                                IconButton(
                                    onClick = { onUpsertCategory(selectedSpec.copy(isActive = true), false) },
                                    modifier = Modifier.testTag("admin_enable_acc_category_btn")
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = "Re-enable category", tint = StatusGreen)
                                }
                            } else {
                                IconButton(
                                    onClick = { onDeleteCategory(selectedSpec.id) },
                                    modifier = Modifier.testTag("admin_delete_acc_category_btn")
                                ) {
                                    Icon(
                                        if (selectedSpec.isBuiltIn) Icons.Default.VisibilityOff else Icons.Default.Delete,
                                        contentDescription = if (selectedSpec.isBuiltIn) "Disable category" else "Delete category",
                                        tint = StatusRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Subcategories Management (matches step 2 in user Add Mod panel)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderWithIcon(
                        Icons.Default.SubdirectoryArrowRight,
                        "Subcategories — ${selectedSpec.label} (${selectedSpec.subCategories.size})",
                        RideOrangeBright
                    )
                    if (selectedSpec.subCategories.isEmpty()) {
                        Text(
                            "No subcategories yet. Add one below to attach brands & products.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedSpec.subCategories.forEach { sub ->
                                val isSelected = sub.name.equals(selectedSub?.name, ignoreCase = true)
                                val typeTag = when {
                                    VehicleType.BIKE in sub.vehicleTypes && VehicleType.BICYCLE in sub.vehicleTypes -> "All"
                                    VehicleType.BIKE in sub.vehicleTypes -> "Moto"
                                    else -> "Cycle"
                                }
                                InputChip(
                                    selected = isSelected,
                                    onClick = { selectedSubName = sub.name },
                                    label = {
                                        Text(
                                            "${sub.name} ($typeTag)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove ${sub.name}",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveSubCategory(selectedSpec.id, sub.name) }
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = RideOrange,
                                        selectedLabelColor = Color.White,
                                        selectedTrailingIconColor = Color.White,
                                        containerColor = ElevatedCardHigh,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("admin_acc_sub_${sub.name.lowercase().take(24)}")
                                )
                            }
                        }
                    }

                    // Add subcategory input + vehicle type compatibility toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = newSubSupportsBike,
                            onClick = { newSubSupportsBike = !newSubSupportsBike },
                            label = { Text("Motorcycle") },
                            leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrangeDim,
                                selectedLabelColor = RideOrangeBright,
                                containerColor = ElevatedCardHigh
                            )
                        )
                        FilterChip(
                            selected = newSubSupportsBicycle,
                            onClick = { newSubSupportsBicycle = !newSubSupportsBicycle },
                            label = { Text("Bicycle") },
                            leadingIcon = { Icon(Icons.Default.PedalBike, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrangeDim,
                                selectedLabelColor = RideOrangeBright,
                                containerColor = ElevatedCardHigh
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubInput,
                            onValueChange = { newSubInput = it },
                            label = { Text("Add Subcategory") },
                            placeholder = { Text("e.g. Radiator Guards / Aero Bars") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_acc_add_sub_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                val types = buildSet {
                                    if (newSubSupportsBike) add(VehicleType.BIKE)
                                    if (newSubSupportsBicycle) add(VehicleType.BICYCLE)
                                }.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }
                                onUpsertSubCategory(selectedSpec.id, newSubInput, types)
                                selectedSubName = newSubInput.trim()
                                newSubInput = ""
                            },
                            enabled = newSubInput.isNotBlank() && !isSaving,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_acc_add_sub_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add subcategory")
                        }
                    }
                }
            }
        }

        // 4. Brands Management (matches step 3 in user Add Mod panel)
        if (selectedSub != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderWithIcon(
                            Icons.Default.Verified,
                            "Brands — ${selectedSub.name} (${subBrands.size})",
                            RideOrangeBright
                        )
                        if (subBrands.isEmpty()) {
                            Text(
                                "No brands in '${selectedSub.name}' yet. Add a brand below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subBrands.forEach { brand ->
                                    val isSelected = brand.equals(selectedBrand, ignoreCase = true)
                                    val prodCount = selectedSub.productsByBrand.entries
                                        .firstOrNull { it.key.equals(brand, ignoreCase = true) }
                                        ?.value?.size ?: 0
                                    InputChip(
                                        selected = isSelected,
                                        onClick = { selectedBrand = brand },
                                        label = { Text("$brand ($prodCount)") },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove $brand",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { onRemoveBrand(selectedSpec.id, selectedSub.name, brand) }
                                            )
                                        },
                                        colors = InputChipDefaults.inputChipColors(
                                            selectedContainerColor = RideOrange,
                                            selectedLabelColor = Color.White,
                                            selectedTrailingIconColor = Color.White,
                                            containerColor = ElevatedCardHigh,
                                            labelColor = TextPrimary
                                        ),
                                        modifier = Modifier.testTag("admin_acc_brand_${brand.lowercase().take(20)}")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newBrandInput,
                                onValueChange = { newBrandInput = it },
                                label = { Text("Add Brand to ${selectedSub.name}") },
                                placeholder = { Text("e.g. Zana / SW-Motech / Shimano") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_acc_add_brand_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    val added = newBrandInput.trim()
                                    onAddBrand(selectedSpec.id, selectedSub.name, added)
                                    selectedBrand = added
                                    newBrandInput = ""
                                },
                                enabled = newBrandInput.isNotBlank() && !isSaving,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_acc_add_brand_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add brand")
                            }
                        }
                    }
                }
            }

            // 5. Products / Mods per Brand (matches step 4 in user Add Mod panel)
            item {
                val brandProducts = remember(selectedSub, selectedBrand) {
                    if (selectedBrand.isBlank()) emptyList()
                    else selectedSub.productsByBrand.entries
                        .firstOrNull { it.key.equals(selectedBrand, ignoreCase = true) }
                        ?.value.orEmpty()
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(
                                Icons.Default.Inventory2,
                                "Products — ${selectedBrand.ifBlank { "Select Brand" }} (${brandProducts.size})",
                                RideOrangeBright,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    editingProduct = null
                                    showAddProductDialog = true
                                },
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("admin_add_acc_product_btn"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RideOrangeDim,
                                    contentColor = RideOrangeBright
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Product", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (brandProducts.isEmpty()) {
                            Text(
                                "No products listed under '${selectedBrand.ifBlank { "this brand" }}'. Tap + Add Product to add model name, MRP & specs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                brandProducts.forEach { prod ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ElevatedCardHigh,
                                        border = BorderStroke(1.dp, SubtleBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = prod.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                val meta = buildList {
                                                    if (prod.priceInr > 0) add(formatInrFull(prod.priceInr))
                                                    if (prod.specsHint.isNotBlank()) add(prod.specsHint)
                                                }.joinToString("  •  ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingProduct = prod
                                                    showAddProductDialog = true
                                                }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit ${prod.name}", tint = RideOrangeBright)
                                            }
                                            IconButton(
                                                onClick = {
                                                    onRemoveProduct(selectedSpec.id, selectedSub.name, prod.brand, prod.name)
                                                }
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${prod.name}", tint = StatusRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Photo Presets for Selected Category
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeaderWithIcon(
                        Icons.Default.PhotoLibrary,
                        "Photo Presets — ${selectedSpec.label} (${selectedSpec.photoPresets.size})",
                        TextPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedSpec.photoPresets.forEach { preset ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = { Text(preset.label) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove ${preset.label}",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onRemovePhotoPreset(selectedSpec.id, preset.uri) }
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = ElevatedCardHigh,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPhotoLabelInput,
                            onValueChange = { newPhotoLabelInput = it },
                            label = { Text("Photo Label") },
                            placeholder = { Text("e.g. CNC Bash Plate") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = newPhotoUriInput,
                            onValueChange = { newPhotoUriInput = it },
                            label = { Text("URI (optional)") },
                            placeholder = { Text("rc://acc_...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                onAddPhotoPreset(selectedSpec.id, newPhotoLabelInput, newPhotoUriInput)
                                newPhotoLabelInput = ""
                                newPhotoUriInput = ""
                            },
                            enabled = newPhotoLabelInput.isNotBlank() && !isSaving,
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add photo preset")
                        }
                    }
                }
            }
        }

        // 7. Mod & Accessory Purchase Store Presets
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderWithIcon(
                            Icons.Default.Storefront,
                            "Mod Store Presets (${taxonomy.storePresets.size})",
                            TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { showAddStoreDialog = true },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("admin_add_acc_store_preset_btn"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RideOrangeDim,
                                contentColor = RideOrangeBright
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Store", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        taxonomy.storePresets.forEach { preset ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                leadingIcon = {
                                    Icon(
                                        if (preset.isOnline) Icons.Default.Language else Icons.Default.Store,
                                        contentDescription = null,
                                        tint = RideOrangeBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(preset.name) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove ${preset.name}",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onRemoveStorePreset(preset.name) }
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = ElevatedCardHigh,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Add / Edit Mod Category Dialog
    editingCategory?.let { (initialSpec, isNew) ->
        AccessoryCategoryEditorDialog(
            initialSpec = initialSpec,
            isNew = isNew,
            onDismiss = { editingCategory = null },
            onSave = { updated ->
                onUpsertCategory(updated, isNew)
                selectedCategoryId = AccessoryCatalog.normalizeCategoryId(updated.id.ifBlank { updated.label })
                editingCategory = null
            }
        )
    }

    // Add / Edit Mod Product Dialog
    if (showAddProductDialog && selectedSub != null) {
        AccessoryProductEditorDialog(
            subCategoryName = selectedSub.name,
            defaultBrand = editingProduct?.brand ?: selectedBrand.ifBlank { subBrands.firstOrNull().orEmpty() },
            existingBrands = subBrands,
            defaultVehicleTypes = selectedSub.vehicleTypes,
            initialProduct = editingProduct,
            onDismiss = {
                showAddProductDialog = false
                editingProduct = null
            },
            onSave = { prod ->
                onUpsertProduct(selectedSpec.id, selectedSub.name, prod)
                selectedBrand = prod.brand
                showAddProductDialog = false
                editingProduct = null
            }
        )
    }

    // Add Store Preset Dialog
    if (showAddStoreDialog) {
        AccessoryStorePresetEditorDialog(
            onDismiss = { showAddStoreDialog = false },
            onSave = { preset ->
                onAddStorePreset(preset)
                showAddStoreDialog = false
            }
        )
    }
}

@Composable
private fun AccessoryCategoryEditorDialog(
    initialSpec: AccessoryCategorySpec,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AccessoryCategorySpec) -> Unit
) {
    var label by remember { mutableStateOf(initialSpec.label) }
    var bannerTitle by remember { mutableStateOf(initialSpec.bannerTitle) }
    var bannerSubtitle by remember { mutableStateOf(initialSpec.bannerSubtitle) }
    var iconKey by remember { mutableStateOf(initialSpec.iconKey) }
    var supportsBike by remember { mutableStateOf(VehicleType.BIKE in initialSpec.vehicleTypes) }
    var supportsBicycle by remember { mutableStateOf(VehicleType.BICYCLE in initialSpec.vehicleTypes) }
    var firstSubName by remember { mutableStateOf(initialSpec.subCategories.firstOrNull()?.name.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (isNew) "Add Mod / Accessory Category" else "Edit ${initialSpec.label}",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; errorMsg = null },
                    label = { Text("Category Name *") },
                    placeholder = { Text("e.g. Audio & Telemetry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_cat_name_input")
                )
                OutlinedTextField(
                    value = bannerTitle,
                    onValueChange = { bannerTitle = it },
                    label = { Text("Banner Title") },
                    placeholder = { Text("e.g. Audio, Dashcams & Telemetry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bannerSubtitle,
                    onValueChange = { bannerSubtitle = it },
                    label = { Text("Banner Subtitle") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isNew) {
                    OutlinedTextField(
                        value = firstSubName,
                        onValueChange = { firstSubName = it },
                        label = { Text("Initial Subcategory (optional)") },
                        placeholder = { Text("e.g. TPMS & Smart Dashcams") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Compatible Vehicle Types", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = supportsBike,
                        onClick = { supportsBike = !supportsBike },
                        label = { Text("Motorcycle") },
                        leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = supportsBicycle,
                        onClick = { supportsBicycle = !supportsBicycle },
                        label = { Text("Bicycle") },
                        leadingIcon = { Icon(Icons.Default.PedalBike, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                Text("Category Icon", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AccessoryCatalog.availableIconKeys) { (key, title) ->
                        val selected = iconKey.equals(key, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(
                                    accessoryCategoryIconForKey(key),
                                    contentDescription = title,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(title, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = ElevatedCardHigh
                            )
                        )
                    }
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = StatusRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim()
                    if (cleanLabel.isEmpty()) {
                        errorMsg = "Category name is required"
                        return@Button
                    }
                    val types = buildSet {
                        if (supportsBike) add(VehicleType.BIKE)
                        if (supportsBicycle) add(VehicleType.BICYCLE)
                    }.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }
                    val subs = if (isNew && firstSubName.isNotBlank()) {
                        listOf(
                            AccessorySubCategorySpec(
                                name = firstSubName.trim(),
                                vehicleTypes = types,
                                brands = emptyList(),
                                productsByBrand = emptyMap()
                            )
                        )
                    } else initialSpec.subCategories
                    onSave(
                        initialSpec.copy(
                            id = if (isNew) AccessoryCatalog.normalizeCategoryId(cleanLabel) else initialSpec.id,
                            label = cleanLabel,
                            iconKey = iconKey,
                            bannerTitle = bannerTitle.trim().ifBlank { "$cleanLabel Upgrades" },
                            bannerSubtitle = bannerSubtitle.trim().ifBlank { initialSpec.bannerSubtitle },
                            vehicleTypes = types,
                            subCategories = subs,
                            isActive = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_save_acc_category_btn")
            ) {
                Text(if (isNew) "Add & Sync" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun AccessoryProductEditorDialog(
    subCategoryName: String,
    defaultBrand: String,
    existingBrands: List<String>,
    defaultVehicleTypes: Set<VehicleType>,
    initialProduct: AccessoryProductOption?,
    onDismiss: () -> Unit,
    onSave: (AccessoryProductOption) -> Unit
) {
    var brand by remember { mutableStateOf(initialProduct?.brand ?: defaultBrand) }
    var name by remember { mutableStateOf(initialProduct?.name.orEmpty()) }
    var priceText by remember { mutableStateOf(initialProduct?.priceInr?.takeIf { it > 0 }?.toString().orEmpty()) }
    var specsHint by remember { mutableStateOf(initialProduct?.specsHint.orEmpty()) }
    var supportsBike by remember { mutableStateOf(VehicleType.BIKE in (initialProduct?.vehicleTypes ?: defaultVehicleTypes)) }
    var supportsBicycle by remember { mutableStateOf(VehicleType.BICYCLE in (initialProduct?.vehicleTypes ?: defaultVehicleTypes)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (initialProduct == null) "Add Mod Product" else "Edit Mod Product",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Subcategory: $subCategoryName", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                if (existingBrands.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(existingBrands) { b ->
                            FilterChip(
                                selected = brand.equals(b, ignoreCase = true),
                                onClick = { brand = b },
                                label = { Text(b) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it; errorMsg = null },
                    label = { Text("Brand Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_prod_brand_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Product / Mod Model Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_prod_name_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Typical MRP (INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_prod_price_input")
                )
                OutlinedTextField(
                    value = specsHint,
                    onValueChange = { specsHint = it },
                    label = { Text("Specs / Fitment Highlights") },
                    placeholder = { Text("e.g. 5mm CNC aluminium, bolt-on fitment") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_prod_specs_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = supportsBike,
                        onClick = { supportsBike = !supportsBike },
                        label = { Text("Motorcycle") }
                    )
                    FilterChip(
                        selected = supportsBicycle,
                        onClick = { supportsBicycle = !supportsBicycle },
                        label = { Text("Bicycle") }
                    )
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = StatusRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (brand.isBlank() || name.isBlank()) {
                        errorMsg = "Brand and product name are required"
                        return@Button
                    }
                    val types = buildSet {
                        if (supportsBike) add(VehicleType.BIKE)
                        if (supportsBicycle) add(VehicleType.BICYCLE)
                    }.ifEmpty { defaultVehicleTypes }
                    onSave(
                        AccessoryProductOption(
                            brand = brand.trim(),
                            name = name.trim(),
                            priceInr = priceText.toIntOrNull() ?: 0,
                            vehicleTypes = types,
                            specsHint = specsHint.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_save_acc_product_btn")
            ) {
                Text("Save to Firestore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun AccessoryStorePresetEditorDialog(
    onDismiss: () -> Unit,
    onSave: (AccessoryStorePreset) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Add Mod / Accessory Store Preset", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Store / Website Name *") },
                    placeholder = { Text("e.g. Carbon Racing India") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_acc_store_name_input")
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://www.carbonracing.in") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isOnline,
                        onClick = { isOnline = true },
                        label = { Text("Online Store") }
                    )
                    FilterChip(
                        selected = !isOnline,
                        onClick = { isOnline = false },
                        label = { Text("Physical Store") }
                    )
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = StatusRed) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Store name is required"
                        return@Button
                    }
                    onSave(AccessoryStorePreset(name = name.trim(), website = website.trim(), isOnline = isOnline))
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_save_acc_store_btn")
            ) {
                Text("Add Store")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
