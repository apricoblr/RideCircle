package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerProductEditorDialog(
    editingProduct: PartnerProductItem?,
    onDismiss: () -> Unit,
    onSave: (
        domain: ProductDomain,
        categoryName: String,
        subCategory: String,
        brand: String,
        productName: String,
        priceInr: Int,
        mrpInr: Int,
        stockStatus: StockStatus,
        compatibleVehicleTypes: List<VehicleType>,
        compatibleMakesText: String,
        specsSummary: String,
        isOnlineAvailable: Boolean,
        isInStoreAvailable: Boolean,
        photoUrl: String?
    ) -> Unit
) {
    var domain by remember(editingProduct) { mutableStateOf(editingProduct?.domain ?: ProductDomain.RIDING_GEAR) }
    val categoryOptions = remember(domain) {
        when (domain) {
            ProductDomain.RIDING_GEAR -> GearCategory.entries.map { it.label }
            ProductDomain.VEHICLE_ACCESSORY -> AccessoryCategory.entries.map { it.label }
            ProductDomain.FLUIDS_CARE -> listOf(
                "Engine Oils & Spares",
                "Chain & Drive Care",
                "Brake Pads & Filters",
                "Wash, Polish & PPF Care"
            )
        }
    }
    var categoryName by remember(editingProduct, domain) {
        mutableStateOf(
            editingProduct?.takeIf { it.domain == domain }?.categoryName ?: categoryOptions.first()
        )
    }
    var subCategory by remember(editingProduct) { mutableStateOf(editingProduct?.subCategory ?: "") }
    var brand by remember(editingProduct) { mutableStateOf(editingProduct?.brand ?: "") }
    var productName by remember(editingProduct) { mutableStateOf(editingProduct?.productName ?: "") }
    var priceText by remember(editingProduct) { mutableStateOf(editingProduct?.priceInr?.toString() ?: "") }
    var mrpText by remember(editingProduct) { mutableStateOf(editingProduct?.mrpInr?.takeIf { it > 0 }?.toString() ?: "") }
    var stockStatus by remember(editingProduct) { mutableStateOf(editingProduct?.stockStatus ?: StockStatus.IN_STOCK) }
    var supportsBike by remember(editingProduct) {
        mutableStateOf(editingProduct?.compatibleVehicleTypes?.contains(VehicleType.BIKE) ?: true)
    }
    var supportsBicycle by remember(editingProduct) {
        mutableStateOf(editingProduct?.compatibleVehicleTypes?.contains(VehicleType.BICYCLE) ?: false)
    }
    var makesText by remember(editingProduct) {
        mutableStateOf(editingProduct?.compatibleMakes?.joinToString(", ") ?: "")
    }
    var specs by remember(editingProduct) { mutableStateOf(editingProduct?.specsSummary ?: "") }
    var isOnline by remember(editingProduct) { mutableStateOf(editingProduct?.isOnlineAvailable ?: true) }
    var isInStore by remember(editingProduct) { mutableStateOf(editingProduct?.isInStoreAvailable ?: true) }
    var photoUrl by remember(editingProduct) { mutableStateOf(editingProduct?.photos?.firstOrNull().orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                if (editingProduct == null) "Add Category Product" else "Edit Product",
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Product Department", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProductDomain.entries) { d ->
                        FilterChip(
                            selected = domain == d,
                            onClick = { domain = d },
                            leadingIcon = { Icon(d.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(d.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                }

                Text("Category Shelf", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categoryOptions) { cat ->
                        FilterChip(
                            selected = categoryName == cat,
                            onClick = { categoryName = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (e.g., AGV, Rynox, Shimano, Trek)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it; errorMsg = null },
                    label = { Text("Product Name *") },
                    modifier = Modifier.fillMaxWidth().testTag("partner_product_name_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = subCategory,
                    onValueChange = { subCategory = it },
                    label = { Text("Sub-Category (e.g., Full-Face ECE 22.06)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                        label = { Text("Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("partner_product_price_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = mrpText,
                        onValueChange = { mrpText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Text("Stock Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StockStatus.entries) { st ->
                        FilterChip(
                            selected = stockStatus == st,
                            onClick = { stockStatus = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = supportsBike,
                        onClick = { supportsBike = !supportsBike },
                        leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bikes") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                    FilterChip(
                        selected = supportsBicycle,
                        onClick = { supportsBicycle = !supportsBicycle },
                        leadingIcon = { Icon(Icons.Default.PedalBike, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bicycles") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                }

                OutlinedTextField(
                    value = makesText,
                    onValueChange = { makesText = it },
                    label = { Text("Compatible Makes (comma separated)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text("Key Specs / Sizes / Fitment Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Available Online & Store Pickup", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = isOnline,
                            onClick = { isOnline = !isOnline },
                            label = { Text("Online") }
                        )
                        FilterChip(
                            selected = isInStore,
                            onClick = { isInStore = !isInStore },
                            label = { Text("In-Store") }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RideOrangeBright)
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUrl.isBlank()) "Pick Product Photo" else "Change Product Photo")
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull()
                    if (productName.isBlank() || price == null || price <= 0) {
                        errorMsg = "Enter a valid product name and price."
                    } else {
                        val types = buildList {
                            if (supportsBike) add(VehicleType.BIKE)
                            if (supportsBicycle) add(VehicleType.BICYCLE)
                        }.ifEmpty { listOf(VehicleType.BIKE) }
                        onSave(
                            domain,
                            categoryName,
                            subCategory.ifBlank { categoryName },
                            brand,
                            productName,
                            price,
                            mrpText.toIntOrNull() ?: price,
                            stockStatus,
                            types,
                            makesText,
                            specs,
                            isOnline,
                            isInStore,
                            photoUrl.ifBlank { null }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("save_partner_product_btn")
            ) {
                Text(if (editingProduct == null) "Add Product" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShowroomUnitEditorDialog(
    editingUnit: ShowroomVehicleUnit?,
    onDismiss: () -> Unit,
    onSave: (
        vehicleType: VehicleType,
        make: String,
        model: String,
        variant: String,
        year: Int,
        isUsed: Boolean,
        priceInr: Int,
        odometerKm: Int,
        previousOwnersCount: Int,
        testRideAvailable: Boolean,
        availabilityLabel: String,
        specsSummary: String,
        highlights: String,
        photoUrl: String?
    ) -> Unit
) {
    var vehicleType by remember(editingUnit) { mutableStateOf(editingUnit?.vehicleType ?: VehicleType.BIKE) }
    var make by remember(editingUnit) { mutableStateOf(editingUnit?.make ?: "") }
    var model by remember(editingUnit) { mutableStateOf(editingUnit?.model ?: "") }
    var variant by remember(editingUnit) { mutableStateOf(editingUnit?.variant ?: "") }
    var yearText by remember(editingUnit) { mutableStateOf((editingUnit?.year ?: 2026).toString()) }
    var isUsed by remember(editingUnit) { mutableStateOf(editingUnit?.isUsed ?: false) }
    var priceText by remember(editingUnit) { mutableStateOf(editingUnit?.priceInr?.toString() ?: "") }
    var odoText by remember(editingUnit) { mutableStateOf(editingUnit?.odometerKm?.takeIf { it > 0 }?.toString() ?: "") }
    var ownersText by remember(editingUnit) { mutableStateOf((editingUnit?.previousOwnersCount?.takeIf { it > 0 } ?: 1).toString()) }
    var testRide by remember(editingUnit) { mutableStateOf(editingUnit?.testRideAvailable ?: true) }
    var availability by remember(editingUnit) {
        mutableStateOf(editingUnit?.availabilityLabel ?: "In Stock • Ready for Delivery")
    }
    var specs by remember(editingUnit) { mutableStateOf(editingUnit?.specsSummary ?: "") }
    var highlights by remember(editingUnit) { mutableStateOf(editingUnit?.highlights ?: "") }
    var photoUrl by remember(editingUnit) { mutableStateOf(editingUnit?.photos?.firstOrNull().orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text(if (editingUnit == null) "Add Showroom Vehicle" else "Edit Showroom Vehicle", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleType.entries.forEach { t ->
                        FilterChip(
                            selected = vehicleType == t,
                            onClick = { vehicleType = t },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isUsed,
                        onClick = {
                            isUsed = false
                            if (availability.contains("Used", true)) availability = "In Stock • Immediate Delivery"
                        },
                        label = { Text("Brand New") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StatusGreen, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = isUsed,
                        onClick = {
                            isUsed = true
                            if (!availability.contains("Certified", true)) availability = "Certified Pre-Owned"
                        },
                        label = { Text("Used / Pre-Owned") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = make,
                        onValueChange = { make = it; errorMsg = null },
                        label = { Text("Make *") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(96.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it; errorMsg = null },
                    label = { Text("Model *") },
                    modifier = Modifier.fillMaxWidth().testTag("showroom_model_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = variant,
                    onValueChange = { variant = it },
                    label = { Text("Variant / Color Trim") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text(if (isUsed) "Asking Price (₹) *" else "On-Road / Ex-Showroom (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                if (isUsed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = odoText,
                            onValueChange = { odoText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Odometer (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = ownersText,
                            onValueChange = { ownersText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Prev. Owners") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = availability,
                    onValueChange = { availability = it },
                    label = { Text("Availability Label") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text("Engine / Spec Highlights") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = highlights,
                    onValueChange = { highlights = it },
                    label = { Text("Finance / Warranty / Delivery Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Test Ride / Inspection Available", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = testRide, onCheckedChange = { testRide = it })
                }

                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RideOrangeBright)
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUrl.isBlank()) "Pick Vehicle Photo" else "Change Vehicle Photo")
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull()
                    if (make.isBlank() || model.isBlank() || price == null || price <= 0) {
                        errorMsg = "Enter Make, Model, and a valid Price."
                    } else {
                        onSave(
                            vehicleType,
                            make,
                            model,
                            variant,
                            yearText.toIntOrNull() ?: 2026,
                            isUsed,
                            price,
                            odoText.toIntOrNull() ?: 0,
                            ownersText.toIntOrNull() ?: 1,
                            testRide,
                            availability,
                            specs,
                            highlights,
                            photoUrl.ifBlank { null }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("save_showroom_unit_btn")
            ) {
                Text(if (editingUnit == null) "Add Vehicle" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerServiceEditorDialog(
    editingService: PartnerServiceItem?,
    onDismiss: () -> Unit,
    onSave: (
        category: ServicePackageCategory,
        title: String,
        description: String,
        priceFromInr: Int,
        priceToInr: Int,
        estimatedDuration: String,
        warrantyNote: String,
        supportedTypes: List<VehicleType>
    ) -> Unit
) {
    var category by remember(editingService) {
        mutableStateOf(editingService?.category ?: ServicePackageCategory.PERIODIC)
    }
    var title by remember(editingService) { mutableStateOf(editingService?.title ?: "") }
    var description by remember(editingService) { mutableStateOf(editingService?.description ?: "") }
    var priceFromText by remember(editingService) { mutableStateOf(editingService?.priceFromInr?.toString() ?: "") }
    var priceToText by remember(editingService) { mutableStateOf(editingService?.priceToInr?.takeIf { it > 0 }?.toString() ?: "") }
    var duration by remember(editingService) { mutableStateOf(editingService?.estimatedDuration ?: "2–3 hrs") }
    var warranty by remember(editingService) { mutableStateOf(editingService?.warrantyNote ?: "") }
    var supportsBike by remember(editingService) {
        mutableStateOf(editingService?.supportedTypes?.contains(VehicleType.BIKE) ?: true)
    }
    var supportsBicycle by remember(editingService) {
        mutableStateOf(editingService?.supportedTypes?.contains(VehicleType.BICYCLE) ?: false)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text(if (editingService == null) "Add Service Package" else "Edit Service Package", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Service Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ServicePackageCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Service Title *") },
                    modifier = Modifier.fillMaxWidth().testTag("partner_service_title_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Included Checks / Oils / Labor Scope") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceFromText,
                        onValueChange = { priceFromText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                        label = { Text("From (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = priceToText,
                        onValueChange = { priceToText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("To (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Turnaround") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = warranty,
                        onValueChange = { warranty = it },
                        label = { Text("Warranty Note") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = supportsBike,
                        onClick = { supportsBike = !supportsBike },
                        leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bikes") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                    FilterChip(
                        selected = supportsBicycle,
                        onClick = { supportsBicycle = !supportsBicycle },
                        leadingIcon = { Icon(Icons.Default.PedalBike, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bicycles") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fromPrice = priceFromText.toIntOrNull()
                    if (title.isBlank() || fromPrice == null || fromPrice <= 0) {
                        errorMsg = "Enter service title and base price."
                    } else {
                        val types = buildList {
                            if (supportsBike) add(VehicleType.BIKE)
                            if (supportsBicycle) add(VehicleType.BICYCLE)
                        }.ifEmpty { listOf(VehicleType.BIKE) }
                        onSave(
                            category,
                            title,
                            description,
                            fromPrice,
                            priceToText.toIntOrNull() ?: fromPrice,
                            duration,
                            warranty,
                            types
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("save_partner_service_btn")
            ) {
                Text(if (editingService == null) "Add Service" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerReviewComposerDialog(
    partner: GaragePlace,
    existingReview: GarageReview?,
    isVerifiedCustomer: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        overallRating: Int,
        subRatings: Map<RatingDimension, Int>,
        purchasedOrServicedTag: String,
        comment: String,
        photos: List<String>
    ) -> Unit
) {
    var overall by remember(existingReview) { mutableIntStateOf(existingReview?.rating ?: 5) }
    var subQuality by remember(existingReview) {
        mutableIntStateOf(existingReview?.subRatings?.get(RatingDimension.QUALITY_WORKMANSHIP) ?: 5)
    }
    var subPricing by remember(existingReview) {
        mutableIntStateOf(existingReview?.subRatings?.get(RatingDimension.PRICING_TRANSPARENCY) ?: 5)
    }
    var subSupport by remember(existingReview) {
        mutableIntStateOf(existingReview?.subRatings?.get(RatingDimension.TIMELINESS_SUPPORT) ?: 5)
    }
    val suggestedTags = remember(partner) {
        (partner.serviceMenu.map { it.title } +
            partner.products.map { it.displayTitle } +
            partner.showroomUnits.map { it.displayName } +
            partner.services).distinct().take(6)
    }
    var tag by remember(existingReview) { mutableStateOf(existingReview?.purchasedOrServicedTag ?: "") }
    var comment by remember(existingReview) { mutableStateOf(existingReview?.comment ?: "") }
    var photos by remember(existingReview) { mutableStateOf(existingReview?.photos ?: emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val roles = partner.effectiveRoles
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photos = (photos + uri.toString()).distinct().take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (existingReview != null) "Update Your Review" else "Rate ${partner.name}",
                    color = TextPrimary
                )
                if (isVerifiedCustomer) {
                    StatusPill(
                        text = "Verified Garage / Gear Customer",
                        containerColor = StatusGreenDim,
                        contentColor = StatusGreen,
                        icon = Icons.Default.Verified
                    )
                }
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
                Text("Overall Rating", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { overall = star },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= overall) RideAmber else TextMuted,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                RatingDimensionRow(
                    label = RatingDimension.QUALITY_WORKMANSHIP.roleLabel(roles),
                    score = subQuality,
                    onScore = { subQuality = it }
                )
                RatingDimensionRow(
                    label = RatingDimension.PRICING_TRANSPARENCY.roleLabel(roles),
                    score = subPricing,
                    onScore = { subPricing = it }
                )
                RatingDimensionRow(
                    label = RatingDimension.TIMELINESS_SUPPORT.roleLabel(roles),
                    score = subSupport,
                    onScore = { subSupport = it }
                )

                if (suggestedTags.isNotEmpty()) {
                    Text("What did you buy or service?", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestedTags) { option ->
                            FilterChip(
                                selected = tag == option,
                                onClick = { tag = if (tag == option) "" else option },
                                label = { Text(option, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RideOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Item / Vehicle / Service Tag (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it; errorMsg = null },
                    label = { Text("Share details of your experience *") },
                    modifier = Modifier.fillMaxWidth().testTag("partner_review_comment_input"),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Photo", maxLines = 1)
                    }
                    FilterChip(
                        selected = "rc://rev_service_proof" in photos,
                        onClick = {
                            val sample = "rc://rev_service_proof"
                            photos = if (sample in photos) photos - sample else photos + sample
                        },
                        label = { Text("Attach Work Photo", maxLines = 1) }
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (comment.isBlank()) {
                        errorMsg = "Please write a short comment."
                    } else {
                        onSubmit(
                            overall,
                            mapOf(
                                RatingDimension.QUALITY_WORKMANSHIP to subQuality,
                                RatingDimension.PRICING_TRANSPARENCY to subPricing,
                                RatingDimension.TIMELINESS_SUPPORT to subSupport
                            ),
                            tag,
                            comment,
                            photos
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("submit_partner_review_btn")
            ) {
                Text(if (existingReview != null) "Update Review" else "Submit Rating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RatingDimensionRow(
    label: String,
    score: Int,
    onScore: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (1..5).forEach { v ->
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "$label $v",
                    tint = if (v <= score) RideAmber else TextMuted,
                    modifier = Modifier
                        .size(34.dp)
                        .clickable { onScore(v) }
                        .padding(4.dp)
                )
            }
        }
    }
}

@Composable
fun PartnerInquiryDialog(
    partner: GaragePlace,
    userVehicles: List<Vehicle>,
    preselectedType: String,
    preselectedItems: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (vehicleId: String?, inquiryType: String, selectedItems: List<String>, preferredDate: String, notes: String) -> Unit
) {
    val typeChoices = remember(partner) {
        buildList {
            if (PartnerRole.MECHANIC in partner.effectiveRoles || PartnerRole.TOWING in partner.effectiveRoles) add("Service Estimate")
            if (PartnerRole.SHOWROOM in partner.effectiveRoles) add("Test Ride Request")
            add("Parts / Gear Quote")
        }
    }
    var inquiryType by remember(preselectedType) {
        mutableStateOf(if (preselectedType.isNotBlank()) preselectedType else typeChoices.first())
    }
    var selectedVehicleId by remember(userVehicles) { mutableStateOf(userVehicles.firstOrNull()?.id) }
    var preferredDate by remember { mutableStateOf("This Weekend") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Request Quote / Slot", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("To: ${partner.name}", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(typeChoices) { tp ->
                        FilterChip(
                            selected = inquiryType == tp,
                            onClick = { inquiryType = tp },
                            label = { Text(tp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
                if (userVehicles.isNotEmpty()) {
                    Text("For Garage Vehicle (optional)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedVehicleId == null,
                                onClick = { selectedVehicleId = null },
                                label = { Text("Any / General") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                        items(userVehicles) { v ->
                            FilterChip(
                                selected = selectedVehicleId == v.id,
                                onClick = { selectedVehicleId = v.id },
                                label = { Text(v.name) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }
                if (preselectedItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Selected Items (${preselectedItems.size})", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                            preselectedItems.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
                val dateOptions = listOf("Today", "Tomorrow", "This Weekend", "Next Week")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dateOptions) { opt ->
                        FilterChip(
                            selected = preferredDate == opt,
                            onClick = { preferredDate = opt },
                            label = { Text(opt) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
                OutlinedTextField(
                    value = preferredDate,
                    onValueChange = { preferredDate = it },
                    label = { Text("Preferred Date / Window") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Details, Sizes or Questions") },
                    modifier = Modifier.fillMaxWidth().testTag("partner_inquiry_notes_input"),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        selectedVehicleId,
                        inquiryType,
                        preselectedItems,
                        preferredDate,
                        notes.ifBlank { "Requesting details for ${preselectedItems.firstOrNull() ?: partner.name}" }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("submit_partner_inquiry_btn")
            ) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
