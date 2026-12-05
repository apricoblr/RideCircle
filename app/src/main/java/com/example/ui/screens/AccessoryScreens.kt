package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AccessoryFormScreen(
    vehicle: Vehicle,
    editingAccessory: VehicleAccessory? = null,
    taxonomy: AccessoryTaxonomyCatalog = AccessoryCatalog.defaultTaxonomy(),
    onBack: () -> Unit,
    onSave: (
        category: AccessoryCategory,
        subCategory: String,
        brand: String,
        productName: String,
        notes: String,
        priceInr: Int,
        installedDate: String,
        photos: List<String>,
        postToFeed: Boolean,
        storeName: String,
        storeWebsite: String,
        isOnlinePurchase: Boolean,
        categoryId: String,
        categoryLabel: String
    ) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) }
) {
    val isEditing = editingAccessory != null
    var filterByVehicleType by remember {
        mutableStateOf(
            if (editingAccessory == null) true
            else taxonomy.categoriesFor(vehicle.type).any {
                it.id.equals(editingAccessory.effectiveCategoryId, ignoreCase = true)
            }
        )
    }
    val activeTypeFilter = if (filterByVehicleType) vehicle.type else null
    val availableCategories = remember(taxonomy, activeTypeFilter) {
        taxonomy.categoriesFor(activeTypeFilter)
    }

    var selectedCategoryId by remember {
        mutableStateOf(
            editingAccessory?.effectiveCategoryId
                ?: availableCategories.firstOrNull()?.id
                ?: AccessoryCategory.PROTECTION_ARMOR.name
        )
    }
    val categorySpec = remember(taxonomy, selectedCategoryId) {
        taxonomy.specForId(selectedCategoryId)
    }
    val categoryIcon = remember(categorySpec) {
        accessoryCategoryIconForKey(categorySpec.iconKey, categorySpec.category)
    }
    val subCategories = remember(taxonomy, selectedCategoryId, activeTypeFilter) {
        taxonomy.subCategoriesFor(selectedCategoryId, activeTypeFilter)
    }
    var selectedSubCategory by remember {
        mutableStateOf(
            editingAccessory?.subCategory?.takeIf { sub -> subCategories.any { it.name.equals(sub, ignoreCase = true) } }
                ?: editingAccessory?.subCategory?.takeIf { it.isNotBlank() }
                ?: subCategories.firstOrNull()?.name.orEmpty()
        )
    }

    val brands = remember(taxonomy, selectedCategoryId, selectedSubCategory, activeTypeFilter) {
        taxonomy.brandsFor(selectedCategoryId, selectedSubCategory, activeTypeFilter)
    }
    val initialBrandIsCustom = remember(editingAccessory, taxonomy) {
        editingAccessory != null &&
            (editingAccessory.brand.isBlank() ||
                taxonomy.brandsFor(
                    editingAccessory.effectiveCategoryId,
                    editingAccessory.subCategory,
                    null
                ).none { it.equals(editingAccessory.brand, ignoreCase = true) })
    }
    var selectedBrand by remember {
        mutableStateOf(
            when {
                editingAccessory == null -> brands.firstOrNull() ?: "Other / Custom Brand"
                initialBrandIsCustom -> "Other / Custom Brand"
                else -> editingAccessory.brand
            }
        )
    }
    var customBrand by remember {
        mutableStateOf(if (initialBrandIsCustom) editingAccessory?.brand.orEmpty() else "")
    }

    val effectiveBrand = if (selectedBrand == "Other / Custom Brand") customBrand.trim() else selectedBrand
    val products = remember(taxonomy, selectedCategoryId, selectedSubCategory, selectedBrand, activeTypeFilter) {
        if (selectedBrand == "Other / Custom Brand") emptyList()
        else taxonomy.productsFor(selectedCategoryId, selectedSubCategory, selectedBrand, activeTypeFilter)
    }
    val initialProductIsCustom = remember(editingAccessory, taxonomy) {
        editingAccessory != null &&
            (initialBrandIsCustom ||
                taxonomy.productsFor(
                    editingAccessory.effectiveCategoryId,
                    editingAccessory.subCategory,
                    editingAccessory.brand,
                    null
                ).none { it.name.equals(editingAccessory.productName, ignoreCase = true) })
    }
    var selectedProductName by remember {
        mutableStateOf(
            when {
                editingAccessory == null -> products.firstOrNull()?.name ?: "Other / Custom Product"
                initialProductIsCustom -> "Other / Custom Product"
                else -> editingAccessory.productName
            }
        )
    }
    var customProductName by remember {
        mutableStateOf(if (initialProductIsCustom) editingAccessory?.productName.orEmpty() else "")
    }

    val selectedProductSpec = remember(products, selectedProductName) {
        products.find { it.name.equals(selectedProductName, ignoreCase = true) }
    }

    var priceText by remember {
        mutableStateOf(
            editingAccessory?.priceInr?.takeIf { it > 0 }?.toString()
                ?: selectedProductSpec?.priceInr?.takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var installedDate by remember {
        mutableStateOf(editingAccessory?.installedDate?.takeIf { it.isNotBlank() } ?: com.example.hardware.DateUtils.todayIso())
    }
    var notes by remember { mutableStateOf(editingAccessory?.notes.orEmpty()) }
    var storeName by remember { mutableStateOf(editingAccessory?.storeName.orEmpty()) }
    var storeWebsite by remember { mutableStateOf(editingAccessory?.storeWebsite.orEmpty()) }
    var isOnlinePurchase by remember { mutableStateOf(editingAccessory?.isOnlinePurchase ?: false) }
    var postToFeed by remember { mutableStateOf(!isEditing) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var photos by remember {
        mutableStateOf(
            editingAccessory?.galleryPhotos?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(taxonomy.photoPresetsFor(selectedCategoryId).firstOrNull()?.uri)
        )
    }
    var hasUserEditedPhotos by remember { mutableStateOf(isEditing) }

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            hasUserEditedPhotos = true
            uris.forEach { uri ->
                onUploadPhoto(uri, "accessory", editingAccessory?.id ?: vehicle.id) { savedUrl ->
                    photos = (photos + savedUrl).distinct()
                }
            }
        }
    }

    fun applyProductDefaults(prod: AccessoryProductOption?) {
        if (prod != null && prod.priceInr > 0) {
            priceText = prod.priceInr.toString()
        }
    }

    fun selectCategory(nextSpec: AccessoryCategorySpec) {
        if (selectedCategoryId.equals(nextSpec.id, ignoreCase = true)) return
        selectedCategoryId = nextSpec.id
        val nextSubs = taxonomy.subCategoriesFor(nextSpec.id, activeTypeFilter)
        val nextSub = nextSubs.firstOrNull()?.name.orEmpty()
        selectedSubCategory = nextSub
        val nextBrands = taxonomy.brandsFor(nextSpec.id, nextSub, activeTypeFilter)
        val nextBrand = nextBrands.firstOrNull() ?: "Other / Custom Brand"
        selectedBrand = nextBrand
        customBrand = ""
        val nextProducts = if (nextBrand == "Other / Custom Brand") emptyList()
        else taxonomy.productsFor(nextSpec.id, nextSub, nextBrand, activeTypeFilter)
        val firstProd = nextProducts.firstOrNull()
        selectedProductName = firstProd?.name ?: "Other / Custom Product"
        customProductName = ""
        applyProductDefaults(firstProd)
        if (!hasUserEditedPhotos) {
            photos = listOfNotNull(taxonomy.photoPresetsFor(nextSpec.id).firstOrNull()?.uri)
        }
        errorMsg = null
    }

    fun selectSubCategory(nextSub: String) {
        selectedSubCategory = nextSub
        val nextBrands = taxonomy.brandsFor(selectedCategoryId, nextSub, activeTypeFilter)
        val nextBrand = nextBrands.firstOrNull() ?: "Other / Custom Brand"
        selectedBrand = nextBrand
        customBrand = ""
        val nextProducts = if (nextBrand == "Other / Custom Brand") emptyList()
        else taxonomy.productsFor(selectedCategoryId, nextSub, nextBrand, activeTypeFilter)
        val firstProd = nextProducts.firstOrNull()
        selectedProductName = firstProd?.name ?: "Other / Custom Product"
        customProductName = ""
        applyProductDefaults(firstProd)
        errorMsg = null
    }

    fun selectBrand(nextBrand: String) {
        selectedBrand = nextBrand
        if (nextBrand != "Other / Custom Brand") customBrand = ""
        val nextProducts = if (nextBrand == "Other / Custom Brand") emptyList()
        else taxonomy.productsFor(selectedCategoryId, selectedSubCategory, nextBrand, activeTypeFilter)
        val firstProd = nextProducts.firstOrNull()
        selectedProductName = firstProd?.name ?: "Other / Custom Product"
        if (selectedProductName != "Other / Custom Product") customProductName = ""
        applyProductDefaults(firstProd)
        errorMsg = null
    }

    val dummyPresets = remember(taxonomy, selectedCategoryId) { taxonomy.photoPresetsFor(selectedCategoryId) }
    val storePresetOptions = remember(taxonomy.storePresets) {
        taxonomy.storePresets.map { StorePresetOption(it.name, it.website, it.isOnline) }
            .ifEmpty { StorePresets.accessoryPresets }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (isEditing) "Edit Accessory" else "Add Accessory",
            subtitle = "${vehicle.name} • ${vehicle.year} ${vehicle.make} ${vehicle.model}",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Vehicle Compatibility Toggle
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterByVehicleType,
                        onClick = { filterByVehicleType = true },
                        leadingIcon = {
                            Icon(
                                vehicle.type.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (filterByVehicleType) Color.White else RideOrangeBright
                            )
                        },
                        label = { Text("For ${vehicle.type.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("acc_filter_vehicle_type")
                    )
                    FilterChip(
                        selected = !filterByVehicleType,
                        onClick = { filterByVehicleType = false },
                        leadingIcon = {
                            Icon(
                                Icons.Default.GridView,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (!filterByVehicleType) Color.White else RideOrangeBright
                            )
                        },
                        label = { Text("All Categories") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard
                        ),
                        modifier = Modifier.testTag("acc_filter_all_types")
                    )
                }
            }

            // 1. Accessory Category Selection Grid
            item {
                SectionHeaderWithIcon(Icons.Default.Category, "1. Accessory Category", TextPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.forEach { catSpec ->
                        val isSelected = selectedCategoryId.equals(catSpec.id, ignoreCase = true)
                        val iconVec = accessoryCategoryIconForKey(catSpec.iconKey, catSpec.category)
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectCategory(catSpec) }
                                .testTag("acc_cat_${catSpec.id.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) RideOrangeDim else ElevatedCard,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) RideOrange else SubtleBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) RideOrange else ElevatedCardHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = catSpec.label,
                                        tint = if (isSelected) Color.White else RideOrangeBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = catSpec.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) RideOrangeBright else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Category Context Banner
            item {
                AnimatedContent(targetState = categorySpec, label = "accessory_category_banner") { spec ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RideOrangeDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = accessoryCategoryIconForKey(spec.iconKey, spec.category),
                                    contentDescription = null,
                                    tint = RideOrangeBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.bannerTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(spec.bannerSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // 1.5 Accessory Photos (Device Gallery Picker + Dummy Mock Pics)
            item {
                AccessoryPhotosSection(
                    categoryLabel = categorySpec.label,
                    photos = photos,
                    dummyPresets = dummyPresets,
                    onPromoteCover = { idx ->
                        val uri = photos[idx]
                        photos = listOf(uri) + photos.filterIndexed { i, _ -> i != idx }
                        hasUserEditedPhotos = true
                    },
                    onRemovePhoto = { idx ->
                        photos = photos.filterIndexed { i, _ -> i != idx }
                        hasUserEditedPhotos = true
                    },
                    onLaunchPicker = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onTogglePreset = { presetUri ->
                        val isAdded = presetUri in photos
                        photos = if (isAdded && photos.size > 1) {
                            photos - presetUri
                        } else {
                            (photos + presetUri).distinct()
                        }
                        hasUserEditedPhotos = true
                    }
                )
            }

            // 2. Subcategory Dropdown
            item {
                AccessoryDropdownField(
                    label = "2. Subcategory (${categorySpec.label}) *",
                    value = selectedSubCategory,
                    options = subCategories.map { it.name },
                    leadingIcon = categoryIcon,
                    itemIcon = Icons.Default.SubdirectoryArrowRight,
                    testTag = "acc_subcategory_dropdown",
                    onSelect = ::selectSubCategory
                )
            }

            // 3. Brand Dropdown
            item {
                AccessoryDropdownField(
                    label = "3. Brand ($selectedSubCategory) *",
                    value = selectedBrand,
                    options = brands + "Other / Custom Brand",
                    leadingIcon = Icons.Default.Verified,
                    itemIcon = Icons.Default.Storefront,
                    testTag = "acc_brand_dropdown",
                    onSelect = ::selectBrand
                )
            }

            if (selectedBrand == "Other / Custom Brand") {
                item {
                    OutlinedTextField(
                        value = customBrand,
                        onValueChange = { customBrand = it; errorMsg = null },
                        label = { Text("Custom Brand Name *") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = RideOrangeBright) },
                        modifier = Modifier.fillMaxWidth().testTag("acc_custom_brand_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // 4. Product Dropdown
            if (selectedBrand != "Other / Custom Brand") {
                item {
                    val productLabels = products.map { it.name } + "Other / Custom Product"
                    AccessoryProductDropdown(
                        label = "4. Product (${effectiveBrand.ifBlank { selectedBrand }}) *",
                        selectedName = selectedProductName,
                        products = products,
                        leadingIcon = Icons.Default.Inventory2,
                        testTag = "acc_product_dropdown",
                        onSelectName = { picked ->
                            selectedProductName = picked
                            if (picked != "Other / Custom Product") customProductName = ""
                            applyProductDefaults(products.find { it.name == picked })
                            errorMsg = null
                        },
                        allOptionLabels = productLabels
                    )
                }
            }

            if (selectedProductName == "Other / Custom Product" || selectedBrand == "Other / Custom Brand") {
                item {
                    OutlinedTextField(
                        value = customProductName,
                        onValueChange = { customProductName = it; errorMsg = null },
                        label = { Text("Custom Product / Part Name *") },
                        placeholder = { Text("e.g., Custom CNC Skid Plate or Touring Screen") },
                        leadingIcon = { Icon(Icons.Default.Build, contentDescription = null, tint = RideOrangeBright) },
                        modifier = Modifier.fillMaxWidth().testTag("acc_custom_product_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            } else if (selectedProductSpec != null && selectedProductSpec.specsHint.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Catalog Specs", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                Text(selectedProductSpec.specsHint, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (selectedProductSpec.priceInr > 0) {
                                StatusPill(formatInrFull(selectedProductSpec.priceInr), RideOrangeDim, RideOrangeBright)
                            }
                        }
                    }
                }
            }

            // 5. Price, Install Date & Notes
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        label = { Text("Price (INR)") },
                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                        modifier = Modifier.weight(1f).testTag("acc_price_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = installedDate,
                        onValueChange = { installedDate = it },
                        label = { Text("Installed Date") },
                        leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                        modifier = Modifier.weight(1.1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Fitment Notes / Workshop (optional)") },
                    placeholder = { Text("e.g., Installed at MotoTorque BLR, torque checked") },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().testTag("acc_notes_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                PurchaseSourceFormSection(
                    title = "Where Purchased (Store / Website)",
                    isOnline = isOnlinePurchase,
                    storeName = storeName,
                    storeWebsite = storeWebsite,
                    presets = storePresetOptions,
                    testTagPrefix = "acc",
                    onOnlineChange = { isOnlinePurchase = it },
                    onStoreNameChange = { storeName = it },
                    onStoreWebsiteChange = { storeWebsite = it }
                )
            }

            if (!isEditing) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { postToFeed = !postToFeed },
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = postToFeed,
                                onCheckedChange = { postToFeed = it },
                                colors = CheckboxDefaults.colors(checkedColor = RideOrange)
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Post upgrade to Home Feed", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Share this accessory mod with your clubs and followers", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                item {
                    IconTextRow(Icons.Default.ErrorOutline, errorMsg!!, StatusRed, StatusRed)
                }
            }
        }

        // Bottom CTA
        Surface(color = CharcoalSurface, tonalElevation = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val finalBrand = if (selectedBrand == "Other / Custom Brand") customBrand.trim() else selectedBrand
                    val finalProduct = if (selectedBrand == "Other / Custom Brand" || selectedProductName == "Other / Custom Product") {
                        customProductName.trim()
                    } else {
                        selectedProductName
                    }
                    Button(
                        onClick = {
                            if (finalBrand.isBlank() || finalProduct.isBlank()) {
                                errorMsg = "Please enter both Brand and Product Name."
                            } else {
                                onSave(
                                    categorySpec.category,
                                    selectedSubCategory,
                                    finalBrand,
                                    finalProduct,
                                    notes,
                                    priceText.toIntOrNull() ?: 0,
                                    installedDate,
                                    photos,
                                    postToFeed,
                                    storeName,
                                    storeWebsite,
                                    isOnlinePurchase,
                                    categorySpec.id,
                                    categorySpec.label
                                )
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_accessory_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(if (isEditing) Icons.Default.Save else Icons.Default.AddCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEditing) "Save Accessory Changes" else "Add Accessory to ${vehicle.name}",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessoryPhotosSection(
    categoryLabel: String,
    photos: List<String>,
    dummyPresets: List<AccessoryPhotoPreset>,
    onPromoteCover: (Int) -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onLaunchPicker: () -> Unit,
    onTogglePreset: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderWithIcon(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Accessory Photos (${photos.size})",
                    tint = RideOrangeBright,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tap photo to set Cover",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            if (photos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(photos) { idx, uri ->
                        Box(
                            modifier = Modifier
                                .size(width = 124.dp, height = 96.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { if (idx > 0) onPromoteCover(idx) }
                                .testTag("acc_selected_photo_$idx")
                        ) {
                            RidePhoto(
                                url = uri,
                                contentDescription = "Selected accessory photo ${idx + 1}",
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            if (idx == 0) {
                                Surface(
                                    color = RideOrange,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                ) {
                                    Text(
                                        text = "Cover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (photos.size > 1) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.68f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(26.dp)
                                        .clickable { onRemovePhoto(idx) }
                                        .testTag("acc_remove_photo_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onLaunchPicker,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("acc_add_gallery_photo_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.7f))
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright)
                Spacer(Modifier.width(8.dp))
                Text("Add Photo from Gallery", color = RideOrangeBright, fontWeight = FontWeight.SemiBold)
            }

            if (dummyPresets.isNotEmpty()) {
                Text(
                    text = "Or add Dummy $categoryLabel Pics",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dummyPresets, key = { it.uri }) { preset ->
                        val isAdded = preset.uri in photos
                        Surface(
                            modifier = Modifier
                                .width(134.dp)
                                .clickable { onTogglePreset(preset.uri) }
                                .testTag("acc_dummy_pic_${preset.uri.removePrefix("rc://")}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAdded) RideOrangeDim else ElevatedCardHigh,
                            border = BorderStroke(1.dp, if (isAdded) RideOrange else SubtleBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                                    RidePhoto(
                                        url = preset.uri,
                                        contentDescription = preset.label,
                                        modifier = Modifier.fillMaxSize(),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    Surface(
                                        color = if (isAdded) RideOrange else Color.Black.copy(alpha = 0.6f),
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdded) RideOrangeBright else TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InlineAccessoryPickerDialog(
    vehicleType: VehicleType,
    taxonomy: AccessoryTaxonomyCatalog = AccessoryCatalog.defaultTaxonomy(),
    onDismiss: () -> Unit,
    onPick: (VehicleAccessory) -> Unit
) {
    val categories = remember(taxonomy, vehicleType) { taxonomy.categoriesFor(vehicleType) }
    var selectedCategoryId by remember(categories) {
        mutableStateOf(categories.firstOrNull()?.id ?: AccessoryCategory.PROTECTION_ARMOR.name)
    }
    val categorySpec = remember(taxonomy, selectedCategoryId) { taxonomy.specForId(selectedCategoryId) }
    val categoryIcon = remember(categorySpec) { accessoryCategoryIconForKey(categorySpec.iconKey, categorySpec.category) }
    val subCategories = remember(taxonomy, selectedCategoryId, vehicleType) {
        taxonomy.subCategoriesFor(selectedCategoryId, vehicleType)
    }
    var selectedSub by remember(selectedCategoryId, vehicleType) {
        mutableStateOf(subCategories.firstOrNull()?.name.orEmpty())
    }
    val brands = remember(taxonomy, selectedCategoryId, selectedSub, vehicleType) {
        taxonomy.brandsFor(selectedCategoryId, selectedSub, vehicleType)
    }
    var selectedBrand by remember(selectedCategoryId, selectedSub, vehicleType) {
        mutableStateOf(brands.firstOrNull() ?: "Other / Custom Brand")
    }
    var customBrand by remember { mutableStateOf("") }
    val products = remember(taxonomy, selectedCategoryId, selectedSub, selectedBrand, vehicleType) {
        if (selectedBrand == "Other / Custom Brand") emptyList()
        else taxonomy.productsFor(selectedCategoryId, selectedSub, selectedBrand, vehicleType)
    }
    var selectedProductName by remember(selectedCategoryId, selectedSub, selectedBrand, vehicleType) {
        mutableStateOf(products.firstOrNull()?.name ?: "Other / Custom Product")
    }
    var customProduct by remember { mutableStateOf("") }
    val productSpec = remember(products, selectedProductName) {
        products.find { it.name.equals(selectedProductName, ignoreCase = true) }
    }
    var priceText by remember(productSpec) {
        mutableStateOf(productSpec?.priceInr?.takeIf { it > 0 }?.toString() ?: "")
    }
    var photos by remember(selectedCategoryId) {
        mutableStateOf(listOfNotNull(taxonomy.photoPresetsFor(selectedCategoryId).firstOrNull()?.uri))
    }
    val storePresetOptions = remember(taxonomy.storePresets) {
        taxonomy.storePresets.map { StorePresetOption(it.name, it.website, it.isOnline) }
            .ifEmpty { StorePresets.accessoryPresets }
    }
    var storeName by remember { mutableStateOf("") }
    var storeWebsite by remember { mutableStateOf("") }
    var isOnlinePurchase by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val picked = uris.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                uri.toString()
            }
            photos = (photos + picked).distinct()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(categoryIcon, contentDescription = null, tint = RideOrangeBright)
                Text("Pick ${vehicleType.label} Accessory", color = TextPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccessoryDropdownField(
                    label = "Category",
                    value = categorySpec.label,
                    options = categories.map { it.label },
                    leadingIcon = categoryIcon,
                    itemIcon = Icons.Default.Category,
                    testTag = "inline_acc_category_dropdown",
                    onSelect = { label ->
                        val pickedSpec = categories.find { it.label == label } ?: return@AccessoryDropdownField
                        selectedCategoryId = pickedSpec.id
                        val subs = taxonomy.subCategoriesFor(pickedSpec.id, vehicleType)
                        selectedSub = subs.firstOrNull()?.name.orEmpty()
                        val bList = taxonomy.brandsFor(pickedSpec.id, selectedSub, vehicleType)
                        selectedBrand = bList.firstOrNull() ?: "Other / Custom Brand"
                        customBrand = ""
                        val pList = if (selectedBrand == "Other / Custom Brand") emptyList()
                        else taxonomy.productsFor(pickedSpec.id, selectedSub, selectedBrand, vehicleType)
                        selectedProductName = pList.firstOrNull()?.name ?: "Other / Custom Product"
                        customProduct = ""
                        errorMsg = null
                    }
                )
                AccessoryDropdownField(
                    label = "Subcategory",
                    value = selectedSub,
                    options = subCategories.map { it.name },
                    leadingIcon = Icons.Default.SubdirectoryArrowRight,
                    itemIcon = Icons.Default.SubdirectoryArrowRight,
                    testTag = "inline_acc_subcategory_dropdown",
                    onSelect = { sub ->
                        selectedSub = sub
                        val bList = taxonomy.brandsFor(selectedCategoryId, sub, vehicleType)
                        selectedBrand = bList.firstOrNull() ?: "Other / Custom Brand"
                        customBrand = ""
                        val pList = if (selectedBrand == "Other / Custom Brand") emptyList()
                        else taxonomy.productsFor(selectedCategoryId, sub, selectedBrand, vehicleType)
                        selectedProductName = pList.firstOrNull()?.name ?: "Other / Custom Product"
                        customProduct = ""
                        errorMsg = null
                    }
                )
                AccessoryDropdownField(
                    label = "Brand",
                    value = selectedBrand,
                    options = brands + "Other / Custom Brand",
                    leadingIcon = Icons.Default.Verified,
                    itemIcon = Icons.Default.Storefront,
                    testTag = "inline_acc_brand_dropdown",
                    onSelect = { br ->
                        selectedBrand = br
                        if (br != "Other / Custom Brand") customBrand = ""
                        val pList = if (br == "Other / Custom Brand") emptyList()
                        else taxonomy.productsFor(selectedCategoryId, selectedSub, br, vehicleType)
                        selectedProductName = pList.firstOrNull()?.name ?: "Other / Custom Product"
                        customProduct = ""
                        errorMsg = null
                    }
                )
                if (selectedBrand == "Other / Custom Brand") {
                    OutlinedTextField(
                        value = customBrand,
                        onValueChange = { customBrand = it; errorMsg = null },
                        label = { Text("Custom Brand *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AccessoryProductDropdown(
                        label = "Product",
                        selectedName = selectedProductName,
                        products = products,
                        leadingIcon = Icons.Default.Inventory2,
                        testTag = "inline_acc_product_dropdown",
                        onSelectName = { p ->
                            selectedProductName = p
                            if (p != "Other / Custom Product") customProduct = ""
                            errorMsg = null
                        },
                        allOptionLabels = products.map { it.name } + "Other / Custom Product"
                    )
                }
                if (selectedBrand == "Other / Custom Brand" || selectedProductName == "Other / Custom Product") {
                    OutlinedTextField(
                        value = customProduct,
                        onValueChange = { customProduct = it; errorMsg = null },
                        label = { Text("Product Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Price (INR)") },
                    leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PurchaseSourceFormSection(
                    title = "Store / Online Website",
                    isOnline = isOnlinePurchase,
                    storeName = storeName,
                    storeWebsite = storeWebsite,
                    presets = storePresetOptions,
                    testTagPrefix = "inline_acc",
                    onOnlineChange = { isOnlinePurchase = it },
                    onStoreNameChange = { storeName = it },
                    onStoreWebsiteChange = { storeWebsite = it },
                    compact = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Photos (${photos.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery", color = RideOrangeBright, maxLines = 1)
                    }
                }
                val presets = remember(taxonomy, selectedCategoryId) { taxonomy.photoPresetsFor(selectedCategoryId) }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets, key = { it.uri }) { preset ->
                        val isAdded = preset.uri in photos
                        FilterChip(
                            selected = isAdded,
                            onClick = {
                                photos = if (isAdded && photos.size > 1) photos - preset.uri else (photos + preset.uri).distinct()
                            },
                            label = { Text(preset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCardHigh
                            )
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelSmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalBrand = if (selectedBrand == "Other / Custom Brand") customBrand.trim() else selectedBrand
                    val finalProduct = if (selectedBrand == "Other / Custom Brand" || selectedProductName == "Other / Custom Product") {
                        customProduct.trim()
                    } else selectedProductName
                    if (finalBrand.isBlank() || finalProduct.isBlank()) {
                        errorMsg = "Enter Brand & Product Name"
                    } else {
                        onPick(
                            VehicleAccessory(
                                id = "acc_${System.currentTimeMillis()}_${finalProduct.hashCode()}",
                                category = categorySpec.category,
                                subCategory = selectedSub,
                                brand = finalBrand,
                                productName = finalProduct,
                                notes = productSpec?.specsHint.orEmpty(),
                                installedDate = com.example.hardware.DateUtils.todayIso(),
                                priceInr = priceText.toIntOrNull() ?: 0,
                                photos = photos,
                                storeName = storeName.trim(),
                                storeWebsite = storeWebsite.trim(),
                                isOnlinePurchase = isOnlinePurchase,
                                categoryId = categorySpec.id,
                                categoryLabel = categorySpec.label
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessoryDropdownField(
    label: String,
    value: String,
    options: List<String>,
    leadingIcon: ImageVector,
    itemIcon: ImageVector,
    testTag: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = RideOrangeBright) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CharcoalSurface)
        ) {
            options.forEach { opt ->
                val isSelected = opt == value
                DropdownMenuItem(
                    text = {
                        Text(
                            text = opt,
                            color = if (isSelected) RideOrangeBright else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = itemIcon,
                            contentDescription = null,
                            tint = if (isSelected) RideOrange else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessoryProductDropdown(
    label: String,
    selectedName: String,
    products: List<AccessoryProductOption>,
    leadingIcon: ImageVector,
    testTag: String,
    allOptionLabels: List<String>,
    onSelectName: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = RideOrangeBright) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CharcoalSurface)
        ) {
            allOptionLabels.forEach { optName ->
                val spec = products.find { it.name == optName }
                val isSelected = optName == selectedName
                val isCustom = optName == "Other / Custom Product"
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = optName,
                                color = when {
                                    isCustom -> RideAmber
                                    isSelected -> RideOrangeBright
                                    else -> TextPrimary
                                },
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (spec != null) {
                                val priceHint = if (spec.priceInr > 0) "${formatInrFull(spec.priceInr)} • " else ""
                                Text(
                                    text = "$priceHint${spec.specsHint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isCustom) Icons.Default.Edit else Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = if (isCustom) RideAmber else if (isSelected) RideOrange else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onSelectName(optName)
                        expanded = false
                    }
                )
            }
        }
    }
}
