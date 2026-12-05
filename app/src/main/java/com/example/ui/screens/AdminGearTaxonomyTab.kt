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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.*
import com.example.firebase.AdminBackendContract
import com.example.ui.components.SectionHeaderWithIcon
import com.example.ui.components.StatusPill
import com.example.ui.components.gearCategoryIconForKey
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminGearTaxonomyTab(
    taxonomy: GearTaxonomyCatalog,
    isSyncedFromCloud: Boolean,
    isSaving: Boolean,
    onPublishAllToFirestore: () -> Unit,
    onUpsertCategory: (GearCategoryFormSpec, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddOption: (categoryId: String, field: GearTaxonomyField, value: String, brandForModel: String, photoPresetUri: String) -> Unit,
    onRemoveOption: (categoryId: String, field: GearTaxonomyField, value: String, brandForModel: String) -> Unit,
    onAddStorePreset: (GearStorePreset) -> Unit,
    onRemoveStorePreset: (String) -> Unit,
    onUpsertProductDetail: (categoryId: String, detail: GearProductDetail, previousModel: String?) -> Unit = { _, _, _ -> }
) {
    val allCategories = remember(taxonomy) { taxonomy.allCategoriesSorted }
    var selectedCategoryId by remember(allCategories) {
        mutableStateOf(allCategories.firstOrNull()?.id ?: GearCategory.HELMET.name)
    }
    val selectedSpec = remember(taxonomy, selectedCategoryId) {
        allCategories.firstOrNull { it.id == selectedCategoryId }
            ?: allCategories.firstOrNull()
            ?: GearCatalog.specFor(GearCategory.HELMET)
    }

    var selectedModelBrand by remember(selectedSpec.id, selectedSpec.brands) {
        mutableStateOf(selectedSpec.brands.firstOrNull().orEmpty())
    }
    LaunchedEffect(selectedSpec.id, selectedSpec.brands) {
        if (selectedModelBrand !in selectedSpec.brands) {
            selectedModelBrand = selectedSpec.brands.firstOrNull().orEmpty()
        }
    }

    var editingCategory by remember { mutableStateOf<Pair<GearCategoryFormSpec, Boolean>?>(null) }
    var categoryToDelete by remember { mutableStateOf<GearCategoryFormSpec?>(null) }
    var showAddStoreDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Pair<GearProductDetail, String?>?>(null) }
    var productToDelete by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Inline quick-add inputs
    var newBrandInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newModelInput by remember(selectedSpec.id, selectedModelBrand) { mutableStateOf("") }
    var newSpec1Input by remember(selectedSpec.id) { mutableStateOf("") }
    var newSpec2Input by remember(selectedSpec.id) { mutableStateOf("") }
    var newSizeInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newFeatureInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newConditionInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newPhotoLabelInput by remember(selectedSpec.id) { mutableStateOf("") }
    var newPhotoUriInput by remember(selectedSpec.id) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Firestore Master Taxonomy Status & Publish Banner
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
                            Icons.Default.Category,
                            "Gear Master Taxonomy",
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
                        "Same shared taxonomy consumed by the Rider Add Gear panel and RideCircle Admin. Every category, brand, model, spec, size, condition, feature tag, and store preset syncs live to Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "Path: /${AdminBackendContract.COL_CATALOGS}/${AdminBackendContract.DOC_GEAR_TAXONOMY}  •  ${allCategories.size} categories  •  ${taxonomy.totalBrandsCount} brands  •  ${taxonomy.totalModelsCount} products (${taxonomy.totalProductDetailsCount} w/ specs)",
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
                            .testTag("admin_publish_gear_taxonomy_btn"),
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
                            if (isSaving) "Saving Taxonomy to Firestore..." else "Sync / Publish All Gear Options to Firestore",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Category Selector Grid + Add New Category (mirrors User Add Gear Panel)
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
                            "Gear Categories (${allCategories.size})",
                            TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                editingCategory = GearCategoryFormSpec(
                                    category = GearCategory.HELMET,
                                    id = "",
                                    label = "",
                                    iconKey = "SHIELD",
                                    bannerTitle = "",
                                    bannerSubtitle = "Log specs, sizing, condition, and purchase details.",
                                    nameLabel = "",
                                    namePlaceholder = "",
                                    brands = listOf("Rynox", "Viaterra", "Alpinestars"),
                                    sizeLabel = "Size",
                                    sizeOptions = listOf("S", "M", "L", "XL", "XXL"),
                                    spec1Label = "Protection / Grade",
                                    spec1Options = listOf("CE Level 2", "CE Level 1", "Standard"),
                                    spec2Label = "Build / Weather",
                                    spec2Options = listOf("All-Season", "Mesh Airflow", "Waterproof"),
                                    featureTags = listOf("Waterproof", "Reflective Panels", "CE Armour"),
                                    conditions = listOf("Brand New", "Like New", "Good"),
                                    expiryLabel = null,
                                    sortOrder = allCategories.size
                                ) to true
                            },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("admin_add_gear_category_btn"),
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
                            val catIcon = gearCategoryIconForKey(spec.iconKey, spec.category)
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedCategoryId = spec.id }
                                    .testTag("admin_gear_cat_${spec.id.lowercase()}"),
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
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) RideOrange else ElevatedCard),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = spec.label,
                                            tint = if (isSelected) Color.White else RideOrangeBright,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = if (spec.isActive) "${spec.label} (${spec.brands.size})" else "${spec.label} (Off)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) RideOrangeBright else if (spec.isActive) TextPrimary else TextMuted,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Selected category header + Edit & Delete buttons
                    HorizontalDivider(color = SubtleBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            selectedSpec.bannerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            selectedSpec.bannerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { editingCategory = selectedSpec to false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_edit_gear_category_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RideOrangeDim,
                                    contentColor = RideOrangeBright
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit category", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { categoryToDelete = selectedSpec },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_delete_gear_category_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StatusRedDim.copy(alpha = 0.25f),
                                    contentColor = StatusRed
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete category", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (selectedSpec.isBuiltIn) "Disable" else "Delete",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Brands Section (matches Add Gear Brand dropdown)
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Verified,
                title = "${selectedSpec.label} Brands (${selectedSpec.brands.size})",
                placeholder = "Add brand (e.g. Arai, Klim, Komine)",
                inputValue = newBrandInput,
                onInputChange = { newBrandInput = it },
                options = selectedSpec.brands,
                testTagPrefix = "admin_gear_brand",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.BRAND, newBrandInput, "", "")
                    newBrandInput = ""
                },
                onRemove = { brand ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.BRAND, brand, "")
                }
            )
        }

        // 4. Products & Details by Brand (auto-populates Add Gear quick-picks & specs)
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
                            Icons.Default.AutoAwesome,
                            "Products & Details by Brand",
                            RideOrangeBright,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedModelBrand.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    editingProduct = GearProductDetail(
                                        brand = selectedModelBrand,
                                        model = "",
                                        spec1 = selectedSpec.spec1Options.firstOrNull().orEmpty(),
                                        spec2 = selectedSpec.spec2Options.firstOrNull().orEmpty(),
                                        priceInr = 0,
                                        highlights = ""
                                    ) to null
                                },
                                modifier = Modifier.height(40.dp).testTag("admin_add_gear_product_detail_btn"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RideOrangeDim,
                                    contentColor = RideOrangeBright
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Product", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (selectedSpec.brands.isEmpty()) {
                        Text(
                            "Add at least one brand above to attach products and details.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(selectedSpec.brands) { brand ->
                                val isChosen = brand == selectedModelBrand
                                val count = taxonomy.modelSuggestionsFor(selectedSpec.id, brand).size
                                FilterChip(
                                    selected = isChosen,
                                    onClick = { selectedModelBrand = brand },
                                    label = { Text(if (count > 0) "$brand ($count)" else brand) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RideOrange,
                                        selectedLabelColor = Color.White,
                                        containerColor = ElevatedCardHigh,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }

                        val currentModels = taxonomy.modelSuggestionsFor(selectedSpec.id, selectedModelBrand)
                        InlineOptionAddRow(
                            value = newModelInput,
                            onValueChange = { newModelInput = it },
                            placeholder = "Quick-add model name for $selectedModelBrand",
                            testTagPrefix = "admin_gear_model",
                            onAdd = {
                                onAddOption(selectedSpec.id, GearTaxonomyField.MODEL, newModelInput, selectedModelBrand, "")
                                newModelInput = ""
                            }
                        )
                        if (currentModels.isEmpty()) {
                            Text(
                                "No products yet for $selectedModelBrand. Tap Add Product above to add specs & MRP.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentModels.forEach { model ->
                                    val detail = selectedSpec.productDetailFor(selectedModelBrand, model)
                                    val modelSlug = model.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(32)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ElevatedCardHigh,
                                        border = BorderStroke(1.dp, SubtleBorder),
                                        modifier = Modifier.testTag("admin_gear_product_card_$modelSlug")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = model,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (detail != null && detail.priceInr > 0) {
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = "₹%,d".format(detail.priceInr),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = StatusGreen,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                if (detail != null) {
                                                    val specsLine = listOf(detail.spec1, detail.spec2)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" • ")
                                                    if (specsLine.isNotBlank()) {
                                                        Text(
                                                            text = specsLine,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = RideOrangeBright
                                                        )
                                                    }
                                                    if (detail.highlights.isNotBlank()) {
                                                        Text(
                                                            text = detail.highlights,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        val initial = detail ?: GearProductDetail(
                                                            brand = selectedModelBrand,
                                                            model = model,
                                                            spec1 = selectedSpec.spec1Options.firstOrNull().orEmpty(),
                                                            spec2 = selectedSpec.spec2Options.firstOrNull().orEmpty(),
                                                            priceInr = 0,
                                                            highlights = ""
                                                        )
                                                        editingProduct = initial to model
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("admin_gear_product_edit_$modelSlug"),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = RideOrangeDim,
                                                        contentColor = RideOrangeBright
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit $model", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Edit", fontWeight = FontWeight.SemiBold)
                                                }
                                                OutlinedButton(
                                                    onClick = { productToDelete = selectedModelBrand to model },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("admin_gear_product_delete_$modelSlug"),
                                                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = StatusRedDim.copy(alpha = 0.25f),
                                                        contentColor = StatusRed
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                                ) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete $model", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Delete", fontWeight = FontWeight.SemiBold)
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
        }

        // 5. Primary Spec Dropdown Options
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Security,
                title = "${selectedSpec.spec1Label} (${selectedSpec.spec1Options.size})",
                placeholder = "Add ${selectedSpec.spec1Label.lowercase()} option",
                inputValue = newSpec1Input,
                onInputChange = { newSpec1Input = it },
                options = selectedSpec.spec1Options,
                testTagPrefix = "admin_gear_spec1",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.SPEC1, newSpec1Input, "", "")
                    newSpec1Input = ""
                },
                onRemove = { opt ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.SPEC1, opt, "")
                }
            )
        }

        // 6. Secondary Spec Dropdown Options
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Tune,
                title = "${selectedSpec.spec2Label} (${selectedSpec.spec2Options.size})",
                placeholder = "Add ${selectedSpec.spec2Label.lowercase()} option",
                inputValue = newSpec2Input,
                onInputChange = { newSpec2Input = it },
                options = selectedSpec.spec2Options,
                testTagPrefix = "admin_gear_spec2",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.SPEC2, newSpec2Input, "", "")
                    newSpec2Input = ""
                },
                onRemove = { opt ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.SPEC2, opt, "")
                }
            )
        }

        // 7. Size / Capacity Options
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Straighten,
                title = "${selectedSpec.sizeLabel} (${selectedSpec.sizeOptions.size})",
                placeholder = "Add ${selectedSpec.sizeLabel.lowercase()} option",
                inputValue = newSizeInput,
                onInputChange = { newSizeInput = it },
                options = selectedSpec.sizeOptions,
                testTagPrefix = "admin_gear_size",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.SIZE, newSizeInput, "", "")
                    newSizeInput = ""
                },
                onRemove = { opt ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.SIZE, opt, "")
                }
            )
        }

        // 8. Feature Tags
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Checklist,
                title = "Feature Tags (${selectedSpec.featureTags.size})",
                placeholder = "Add feature tag (e.g. D3O Back Pad)",
                inputValue = newFeatureInput,
                onInputChange = { newFeatureInput = it },
                options = selectedSpec.featureTags,
                testTagPrefix = "admin_gear_feature",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.FEATURE_TAG, newFeatureInput, "", "")
                    newFeatureInput = ""
                },
                onRemove = { tag ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.FEATURE_TAG, tag, "")
                }
            )
        }

        // 9. Condition Options
        item {
            TaxonomyOptionListCard(
                icon = Icons.Default.Grade,
                title = "Condition Options (${selectedSpec.conditions.size})",
                placeholder = "Add condition (e.g. Freshly Serviced)",
                inputValue = newConditionInput,
                onInputChange = { newConditionInput = it },
                options = selectedSpec.conditions,
                testTagPrefix = "admin_gear_condition",
                onAdd = {
                    onAddOption(selectedSpec.id, GearTaxonomyField.CONDITION, newConditionInput, "", "")
                    newConditionInput = ""
                },
                onRemove = { cond ->
                    onRemoveOption(selectedSpec.id, GearTaxonomyField.CONDITION, cond, "")
                }
            )
        }

        // 10. Photo Presets for Category
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeaderWithIcon(
                        Icons.Default.PhotoLibrary,
                        "Photo Presets (${selectedSpec.dummyPhotoPresets.size})",
                        TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPhotoLabelInput,
                            onValueChange = { newPhotoLabelInput = it },
                            placeholder = { Text("Preset Label") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = newPhotoUriInput,
                            onValueChange = { newPhotoUriInput = it },
                            placeholder = { Text("URL / rc://") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        FilledIconButton(
                            onClick = {
                                if (newPhotoLabelInput.isNotBlank()) {
                                    onAddOption(selectedSpec.id, GearTaxonomyField.PHOTO_PRESET, newPhotoLabelInput, "", newPhotoUriInput)
                                    newPhotoLabelInput = ""
                                    newPhotoUriInput = ""
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("admin_gear_photo_add_btn"),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = RideOrange)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add photo preset", tint = Color.White)
                        }
                    }
                    RemovableOptionChips(
                        items = selectedSpec.dummyPhotoPresets.map { it.label },
                        onRemove = { label ->
                            onRemoveOption(selectedSpec.id, GearTaxonomyField.PHOTO_PRESET, label, "")
                        }
                    )
                }
            }
        }

        // 11. Shared Purchase Store Presets (Where Purchased section in Add Gear)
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
                            "Purchase Store Presets (${taxonomy.storePresets.size})",
                            StatusBlue,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { showAddStoreDialog = true },
                            modifier = Modifier.height(40.dp).testTag("admin_add_gear_store_preset_btn"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = StatusBlueDim,
                                contentColor = StatusBlue
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Store", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    taxonomy.storePresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCardHigh,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${preset.name} • ${if (preset.isOnline) "Online" else "In-Store"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (preset.website.isNotBlank()) {
                                        Text(
                                            preset.website,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveStorePreset(preset.name) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove ${preset.name}", tint = StatusRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Add / Edit Category Modal
    editingCategory?.let { (initialSpec, isNew) ->
        GearCategoryEditorDialog(
            initialSpec = initialSpec,
            isNew = isNew,
            onDismiss = { editingCategory = null },
            onSave = { updated ->
                onUpsertCategory(updated, isNew)
                selectedCategoryId = GearCatalog.normalizeCategoryId(updated.id.ifBlank { updated.label })
                editingCategory = null
            },
            onDelete = if (!isNew) {
                {
                    onDeleteCategory(initialSpec.id)
                    editingCategory = null
                }
            } else null
        )
    }

    // Add Purchase Store Preset Modal
    if (showAddStoreDialog) {
        AddStorePresetDialog(
            onDismiss = { showAddStoreDialog = false },
            onSave = { preset ->
                onAddStorePreset(preset)
                showAddStoreDialog = false
            }
        )
    }

    // Add / Edit Product + Details Modal
    editingProduct?.let { (initialDetail, previousModel) ->
        AddGearProductDetailDialog(
            categoryLabel = selectedSpec.label,
            brand = initialDetail.brand.ifBlank { selectedModelBrand },
            spec1Label = selectedSpec.spec1Label,
            spec2Label = selectedSpec.spec2Label,
            initialDetail = initialDetail,
            isEditing = previousModel != null,
            onDismiss = { editingProduct = null },
            onSave = { updatedDetail ->
                onUpsertProductDetail(selectedSpec.id, updatedDetail, previousModel)
                editingProduct = null
            }
        )
    }

    // Delete Gear Product Confirmation Modal
    productToDelete?.let { (brandName, modelName) ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            containerColor = ElevatedCard,
            title = { Text("Delete $brandName $modelName?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes $brandName $modelName from ${selectedSpec.label} in the master gear catalog and syncs the removal to Firestore.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveOption(selectedSpec.id, GearTaxonomyField.MODEL, modelName, brandName)
                        productToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("admin_gear_product_delete_confirm_btn")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Delete / Disable Gear Category Confirmation Modal
    categoryToDelete?.let { targetCat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            containerColor = ElevatedCard,
            title = {
                Text(
                    if (targetCat.isBuiltIn) "Disable ${targetCat.label}?" else "Delete ${targetCat.label}?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (targetCat.isBuiltIn) {
                        "This hides ${targetCat.label} from riders in the Add Gear panel. You can re-enable it anytime via Edit Category."
                    } else {
                        "This permanently removes the custom ${targetCat.label} category from the master gear taxonomy in Firestore."
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(targetCat.id)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("admin_gear_category_delete_confirm_btn")
                ) {
                    Text(if (targetCat.isBuiltIn) "Disable" else "Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaxonomyOptionListCard(
    icon: ImageVector,
    title: String,
    placeholder: String,
    inputValue: String,
    onInputChange: (String) -> Unit,
    options: List<String>,
    testTagPrefix: String,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderWithIcon(icon, title, TextPrimary)
            InlineOptionAddRow(
                value = inputValue,
                onValueChange = onInputChange,
                placeholder = placeholder,
                testTagPrefix = testTagPrefix,
                onAdd = onAdd
            )
            if (options.isEmpty()) {
                Text("No options added yet.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            } else {
                RemovableOptionChips(items = options, onRemove = onRemove)
            }
        }
    }
}

@Composable
private fun InlineOptionAddRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTagPrefix: String,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        FilledIconButton(
            onClick = onAdd,
            enabled = value.isNotBlank(),
            modifier = Modifier
                .size(48.dp)
                .testTag("${testTagPrefix}_add_btn"),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = RideOrange,
                disabledContainerColor = ElevatedCardHigh
            )
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add option", tint = Color.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemovableOptionChips(
    items: List<String>,
    onRemove: (String) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            InputChip(
                selected = false,
                onClick = { onRemove(item) },
                label = { Text(item, style = MaterialTheme.typography.labelMedium, color = TextPrimary) },
                trailingIcon = {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove $item",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                },
                colors = InputChipDefaults.inputChipColors(
                    containerColor = ElevatedCardHigh,
                    labelColor = TextPrimary
                ),
                border = InputChipDefaults.inputChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = SubtleBorder
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GearCategoryEditorDialog(
    initialSpec: GearCategoryFormSpec,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (GearCategoryFormSpec) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var label by remember { mutableStateOf(initialSpec.label) }
    var iconKey by remember { mutableStateOf(initialSpec.iconKey) }
    var bannerTitle by remember { mutableStateOf(initialSpec.bannerTitle) }
    var bannerSubtitle by remember { mutableStateOf(initialSpec.bannerSubtitle) }
    var nameLabel by remember { mutableStateOf(initialSpec.nameLabel) }
    var namePlaceholder by remember { mutableStateOf(initialSpec.namePlaceholder) }
    var sizeLabel by remember { mutableStateOf(initialSpec.sizeLabel) }
    var spec1Label by remember { mutableStateOf(initialSpec.spec1Label) }
    var spec2Label by remember { mutableStateOf(initialSpec.spec2Label) }
    var expiryLabel by remember { mutableStateOf(initialSpec.expiryLabel.orEmpty()) }
    var isActive by remember { mutableStateOf(initialSpec.isActive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (isNew) "Add Gear Category" else "Edit ${initialSpec.label} Category",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Category Name * (e.g. Riding Pants)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_cat_label_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                Text("Category Icon", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GearCatalog.availableIconKeys.forEach { (key, title) ->
                        val selected = iconKey.equals(key, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(
                                    gearCategoryIconForKey(key),
                                    contentDescription = title,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(title, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = ElevatedCardHigh
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = bannerTitle,
                    onValueChange = { bannerTitle = it },
                    label = { Text("Form Banner Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = bannerSubtitle,
                    onValueChange = { bannerSubtitle = it },
                    label = { Text("Form Banner Subtitle") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = nameLabel,
                    onValueChange = { nameLabel = it },
                    label = { Text("Model Field Label (e.g. Pants Model *)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = namePlaceholder,
                    onValueChange = { namePlaceholder = it },
                    label = { Text("Model Placeholder") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = spec1Label,
                    onValueChange = { spec1Label = it },
                    label = { Text("Primary Spec Dropdown Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = spec2Label,
                    onValueChange = { spec2Label = it },
                    label = { Text("Secondary Spec Dropdown Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = sizeLabel,
                    onValueChange = { sizeLabel = it },
                    label = { Text("Size / Capacity Dropdown Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = expiryLabel,
                    onValueChange = { expiryLabel = it },
                    label = { Text("Expiry Date Label (leave blank if none)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible to Riders in Add Gear", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = StatusGreen)
                    )
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (initialSpec.isBuiltIn) "Disable Category" else "Delete Category",
                            color = StatusRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim()
                    if (cleanLabel.isNotBlank()) {
                        val nextId = if (isNew) GearCatalog.normalizeCategoryId(cleanLabel) else initialSpec.id
                        onSave(
                            initialSpec.copy(
                                id = nextId,
                                label = cleanLabel,
                                iconKey = iconKey,
                                bannerTitle = bannerTitle.trim().ifBlank { "$cleanLabel Profile" },
                                bannerSubtitle = bannerSubtitle.trim().ifBlank { "Track specs, fit, condition, and purchase source." },
                                nameLabel = nameLabel.trim().ifBlank { "$cleanLabel Model *" },
                                namePlaceholder = namePlaceholder.trim().ifBlank { "Enter ${cleanLabel.lowercase()} model" },
                                sizeLabel = sizeLabel.trim().ifBlank { "Size" },
                                spec1Label = spec1Label.trim().ifBlank { "Primary Spec" },
                                spec2Label = spec2Label.trim().ifBlank { "Secondary Spec" },
                                expiryLabel = expiryLabel.trim().takeIf { it.isNotEmpty() },
                                isActive = isActive
                            )
                        )
                    }
                },
                enabled = label.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_cat_save_btn")
            ) {
                Text(if (isNew) "Add to Firestore" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AddStorePresetDialog(
    onDismiss: () -> Unit,
    onSave: (GearStorePreset) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Add Gear Store Preset", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Store Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_store_preset_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Website URL (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Online Store", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Switch(checked = isOnline, onCheckedChange = { isOnline = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(GearStorePreset(name.trim(), website.trim(), isOnline))
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_store_preset_save_btn")
            ) {
                Text("Save Preset")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AddGearProductDetailDialog(
    categoryLabel: String,
    brand: String,
    spec1Label: String,
    spec2Label: String,
    initialDetail: GearProductDetail,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onSave: (GearProductDetail) -> Unit
) {
    var model by remember(initialDetail) { mutableStateOf(initialDetail.model) }
    var spec1 by remember(initialDetail) { mutableStateOf(initialDetail.spec1) }
    var spec2 by remember(initialDetail) { mutableStateOf(initialDetail.spec2) }
    var priceText by remember(initialDetail) {
        mutableStateOf(if (initialDetail.priceInr > 0) initialDetail.priceInr.toString() else "")
    }
    var highlights by remember(initialDetail) { mutableStateOf(initialDetail.highlights) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (isEditing) "Edit $brand Product ($categoryLabel)" else "Add $brand Product ($categoryLabel)",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Product / Model Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_product_model_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = spec1,
                    onValueChange = { spec1 = it },
                    label = { Text(spec1Label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = spec2,
                    onValueChange = { spec2 = it },
                    label = { Text(spec2Label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Typical India MRP (₹, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = highlights,
                    onValueChange = { highlights = it },
                    label = { Text("Key Specs & Material Details") },
                    placeholder = { Text("Shell/armour material, waterproofing, key highlights") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (model.isNotBlank()) {
                        onSave(
                            GearProductDetail(
                                brand = brand,
                                model = model.trim(),
                                spec1 = spec1.trim(),
                                spec2 = spec2.trim(),
                                priceInr = priceText.toIntOrNull() ?: 0,
                                highlights = highlights.trim()
                            )
                        )
                    }
                },
                enabled = model.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_product_save_btn")
            ) {
                Text("Save to Firestore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
