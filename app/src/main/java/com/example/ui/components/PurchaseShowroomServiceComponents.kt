package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.GaragePlace
import com.example.data.Vehicle
import com.example.network.PlaceSearchBias
import com.example.ui.theme.*

data class StorePresetOption(
    val name: String,
    val website: String,
    val isOnline: Boolean
)

object StorePresets {
    val gearPresets = listOf(
        StorePresetOption("Rynox Gear Store", "https://www.rynoxgear.com", isOnline = true),
        StorePresetOption("Viaterra Gear", "https://www.viaterragear.com", isOnline = true),
        StorePresetOption("Orion Motors Koramangala", "https://www.orionmotorsindia.com", isOnline = false),
        StorePresetOption("Bikenbiker Indiranagar", "https://www.bikenbiker.com", isOnline = false),
        StorePresetOption("RevZilla", "https://www.revzilla.com", isOnline = true),
        StorePresetOption("Amazon India", "https://www.amazon.in", isOnline = true)
    )

    val accessoryPresets = listOf(
        StorePresetOption("Zana Motorcycles", "https://www.zanamotorcycles.com", isOnline = true),
        StorePresetOption("Maddog India", "https://www.maddog.co.in", isOnline = true),
        StorePresetOption("BigBadBikes", "https://www.bigbadbikes.com", isOnline = true),
        StorePresetOption("Bikenbiker BLR", "https://www.bikenbiker.com", isOnline = false),
        StorePresetOption("Madhus Tyre Hub", "https://www.madhusindia.com", isOnline = false),
        StorePresetOption("BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnline = false)
    )
}

fun normalizeWebsiteUrl(raw: String): String {
    return com.example.data.SocialLinkUtils.normalizeUrl(com.example.data.SocialPlatform.WEBSITE, raw) ?: ""
}

fun openWebsiteSafely(context: Context, rawUrl: String, onFallbackMessage: ((String) -> Unit)? = null) {
    val normalized = normalizeWebsiteUrl(rawUrl)
    if (normalized.isBlank()) {
        onFallbackMessage?.invoke("Invalid or unsupported link")
        return
    }
    val opened = com.example.hardware.NativeIntents.openExternalUrl(context, normalized)
    if (!opened) {
        onFallbackMessage?.invoke("Could not open link: $normalized")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurchaseSourceFormSection(
    title: String = "Where Purchased (Store / Website)",
    isOnline: Boolean,
    storeName: String,
    storeWebsite: String,
    presets: List<StorePresetOption>,
    testTagPrefix: String,
    onOnlineChange: (Boolean) -> Unit,
    onStoreNameChange: (String) -> Unit,
    onStoreWebsiteChange: (String) -> Unit,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
        color = if (compact) ElevatedCardHigh else ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            SectionHeaderWithIcon(
                icon = if (isOnline) Icons.Default.Language else Icons.Default.Storefront,
                title = title,
                tint = RideOrangeBright
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !isOnline,
                    onClick = { onOnlineChange(false) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (!isOnline) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text("Physical Store") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = if (compact) ElevatedCard else ElevatedCardHigh
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_channel_store")
                )
                FilterChip(
                    selected = isOnline,
                    onClick = { onOnlineChange(true) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isOnline) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text("Online / Website") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = if (compact) ElevatedCard else ElevatedCardHigh
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_channel_online")
                )
            }

            if (presets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        val active = storeName.equals(preset.name, ignoreCase = true)
                        SuggestionChip(
                            onClick = {
                                onStoreNameChange(preset.name)
                                onStoreWebsiteChange(preset.website)
                                onOnlineChange(preset.isOnline)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (preset.isOnline) Icons.Default.Language else Icons.Default.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = RideOrangeBright
                                )
                            },
                            label = { Text(preset.name, maxLines = 1) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (active) RideOrangeDim else if (compact) ElevatedCard else ElevatedCardHigh,
                                labelColor = if (active) RideOrangeBright else TextPrimary
                            )
                        )
                    }
                }
            }

            if (isOnline) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = onStoreNameChange,
                    label = { Text("Online Store / Marketplace Name") },
                    placeholder = { Text("e.g., RevZilla, Amazon, Rynox Online") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = RideOrangeBright
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_store_name_input")
                )
            } else {
                GooglePlacesAutocompleteField(
                    value = storeName,
                    onValueChange = onStoreNameChange,
                    label = "Shop / Dealer Store Name",
                    placeholder = "Search physical store via Google Places...",
                    bias = PlaceSearchBias.SHOWROOM_OR_STORE,
                    testTag = "${testTagPrefix}_store_name_input",
                    onPlaceSelected = { details ->
                        if (details.name.isNotBlank()) onStoreNameChange(details.name)
                        if (details.websiteUrl.isNotBlank()) onStoreWebsiteChange(details.websiteUrl)
                    }
                )
            }

            OutlinedTextField(
                value = storeWebsite,
                onValueChange = onStoreWebsiteChange,
                label = { Text("Store Website URL (optional)") },
                placeholder = { Text("https://www.example.com") },
                leadingIcon = {
                    Icon(Icons.Default.Link, contentDescription = null, tint = RideOrangeBright)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_store_website_input")
            )
        }
    }
}

@Composable
fun PurchaseSourceDetailCard(
    storeName: String,
    storeWebsite: String,
    isOnlinePurchase: Boolean,
    modifier: Modifier = Modifier
) {
    if (storeName.isBlank() && storeWebsite.isBlank()) return
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderWithIcon(
                    icon = if (isOnlinePurchase) Icons.Default.Language else Icons.Default.Storefront,
                    title = "Purchase Store & Website",
                    tint = RideOrangeBright,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = if (isOnlinePurchase) "Online" else "In-Store",
                    containerColor = if (isOnlinePurchase) StatusBlueDim else RideOrangeDim,
                    contentColor = if (isOnlinePurchase) StatusBlue else RideOrangeBright,
                    icon = if (isOnlinePurchase) Icons.Default.Language else Icons.Default.Storefront
                )
            }
            if (storeName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Text(storeName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
            if (storeWebsite.isNotBlank()) {
                val cleanUrl = normalizeWebsiteUrl(storeWebsite)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openWebsiteSafely(context, cleanUrl) }
                        .testTag("open_store_website_btn"),
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                        Text(
                            text = cleanUrl,
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                            color = RideOrangeBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

data class ShowroomPresetOption(
    val name: String,
    val city: String,
    val phone: String,
    val address: String
)

object ShowroomPresets {
    fun forMake(make: String): List<ShowroomPresetOption> = when {
        make.contains("Royal Enfield", ignoreCase = true) -> listOf(
            ShowroomPresetOption("Teknik Motors Royal Enfield", "Bengaluru", "+91 80 4123 7890", "100 Feet Road, Indiranagar"),
            ShowroomPresetOption("Company Store RE BTM", "Bengaluru", "+91 80 4099 1122", "Outer Ring Road, BTM Layout"),
            ShowroomPresetOption("Sonia Motors RE", "Mumbai", "+91 22 2640 8899", "Linking Road, Bandra West")
        )
        make.contains("KTM", ignoreCase = true) -> listOf(
            ShowroomPresetOption("KTM Indiranagar Flagship", "Bengaluru", "+91 80 4155 2200", "12th Main, HAL 2nd Stage"),
            ShowroomPresetOption("KTM Mekhri Circle", "Bengaluru", "+91 80 4114 9000", "Bellary Road, Sadashivanagar")
        )
        make.contains("Triumph", ignoreCase = true) -> listOf(
            ShowroomPresetOption("Keerthi Triumph", "Bengaluru", "+91 80 4903 7777", "Residency Road, Shanthala Nagar"),
            ShowroomPresetOption("Shaman Triumph", "Mumbai", "+91 22 4922 5500", "Worli Sea Face")
        )
        make.contains("BMW", ignoreCase = true) -> listOf(
            ShowroomPresetOption("Tusker BMW Motorrad", "Bengaluru", "+91 80 4177 8800", "Lavelle Road, Shanthala Nagar")
        )
        make.contains("Trek", ignoreCase = true) -> listOf(
            ShowroomPresetOption("BumsOnTheSaddle Trek Studio", "Bengaluru", "+91 80 4123 6600", "Jayanagar 4th Block"),
            ShowroomPresetOption("ProPel Cycling Lounge", "Pune", "+91 20 2566 4411", "Prabhat Road, Deccan Gymkhana")
        )
        make.contains("Specialized", ignoreCase = true) || make.contains("Giant", ignoreCase = true) || make.contains("Cannondale", ignoreCase = true) -> listOf(
            ShowroomPresetOption("Track & Trail Pro Cycling", "Bengaluru", "+91 80 4151 9900", "Indiranagar 100 Feet Road"),
            ShowroomPresetOption("Mastermind Bicycle Studio", "Mumbai", "+91 22 2600 8811", "Bandra West")
        )
        else -> listOf(
            ShowroomPresetOption("Apex Moto & Cycle Studio", "Bengaluru", "+91 80 4100 9900", "Residency Road"),
            ShowroomPresetOption("Metro Certified Pre-Owned", "Bengaluru", "+91 98450 44332", "Koramangala 4th Block")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShowroomAndOwnershipFormCard(
    makeHint: String,
    isUsedVehicle: Boolean,
    onUsedChange: (Boolean) -> Unit,
    showroomName: String,
    onShowroomNameChange: (String) -> Unit,
    showroomCity: String,
    onShowroomCityChange: (String) -> Unit,
    showroomPhone: String,
    onShowroomPhoneChange: (String) -> Unit,
    showroomAddress: String,
    onShowroomAddressChange: (String) -> Unit,
    purchaseDate: String,
    onPurchaseDateChange: (String) -> Unit,
    purchasePriceText: String,
    onPurchasePriceChange: (String) -> Unit,
    previousOwnersText: String,
    onPreviousOwnersChange: (String) -> Unit,
    previousOwnerName: String,
    onPreviousOwnerNameChange: (String) -> Unit,
    purchaseOdometerText: String,
    onPurchaseOdometerChange: (String) -> Unit,
    acquisitionNotes: String,
    onAcquisitionNotesChange: (String) -> Unit
) {
    val suggestions = remember(makeHint) { ShowroomPresets.forMake(makeHint) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderWithIcon(
                icon = Icons.Default.Store,
                title = "Showroom & Ownership Details",
                tint = RideOrangeBright
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !isUsedVehicle,
                    onClick = { onUsedChange(false) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.NewReleases,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (!isUsedVehicle) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text("Brand New (Showroom)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedCardHigh
                    ),
                    modifier = Modifier.testTag("vehicle_condition_new_chip")
                )
                FilterChip(
                    selected = isUsedVehicle,
                    onClick = {
                        onUsedChange(true)
                        if (previousOwnersText.isBlank()) onPreviousOwnersChange("1")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isUsedVehicle) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text("Used / Pre-Owned") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        containerColor = ElevatedCardHigh
                    ),
                    modifier = Modifier.testTag("vehicle_condition_used_chip")
                )
            }

            if (suggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(suggestions) { preset ->
                        val active = showroomName.equals(preset.name, ignoreCase = true)
                        SuggestionChip(
                            onClick = {
                                onShowroomNameChange(preset.name)
                                onShowroomCityChange(preset.city)
                                onShowroomPhoneChange(preset.phone)
                                onShowroomAddressChange(preset.address)
                            },
                            icon = {
                                Icon(
                                    Icons.Default.Store,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = RideOrangeBright
                                )
                            },
                            label = { Text(preset.name, maxLines = 1) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (active) RideOrangeDim else ElevatedCardHigh,
                                labelColor = if (active) RideOrangeBright else TextPrimary
                            )
                        )
                    }
                }
            }

            GooglePlacesAutocompleteField(
                value = showroomName,
                onValueChange = onShowroomNameChange,
                label = if (isUsedVehicle) "Original Showroom / Dealership Name" else "Showroom / Dealership Name",
                placeholder = "Start typing showroom name (Google Places)...",
                bias = PlaceSearchBias.SHOWROOM_OR_STORE,
                testTag = "vehicle_showroom_name_input",
                helperHint = "Select a suggestion to auto-fill city, phone & address",
                onPlaceSelected = { details ->
                    if (details.name.isNotBlank()) onShowroomNameChange(details.name)
                    if (details.city.isNotBlank()) onShowroomCityChange(details.city)
                    if (details.phoneNumber.isNotBlank()) onShowroomPhoneChange(details.phoneNumber)
                    if (details.formattedAddress.isNotBlank()) onShowroomAddressChange(details.formattedAddress)
                }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = showroomCity,
                    onValueChange = onShowroomCityChange,
                    label = { Text("Showroom City") },
                    leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("vehicle_showroom_city_input")
                )
                OutlinedTextField(
                    value = showroomPhone,
                    onValueChange = onShowroomPhoneChange,
                    label = { Text("Showroom Phone") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.1f).testTag("vehicle_showroom_phone_input")
                )
            }

            GooglePlacesAutocompleteField(
                value = showroomAddress,
                onValueChange = onShowroomAddressChange,
                label = "Showroom Street Address",
                placeholder = "Search street / locality via Google Places...",
                bias = PlaceSearchBias.ADDRESS_OR_LANDMARK,
                testTag = "vehicle_showroom_address_input",
                onPlaceSelected = { details ->
                    val addr = details.formattedAddress.ifBlank { details.name }
                    if (addr.isNotBlank()) onShowroomAddressChange(addr)
                    if (details.city.isNotBlank() && showroomCity.isBlank()) onShowroomCityChange(details.city)
                }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = purchaseDate,
                    onValueChange = onPurchaseDateChange,
                    label = { Text("Purchase Date") },
                    placeholder = { Text("YYYY-MM-DD") },
                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("vehicle_purchase_date_input")
                )
                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { onPurchasePriceChange(it.filter(Char::isDigit)) },
                    label = { Text("Purchase Price (₹)") },
                    leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("vehicle_purchase_price_input")
                )
            }

            AnimatedVisibility(visible = isUsedVehicle) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, RideAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderWithIcon(
                            icon = Icons.Default.History,
                            title = "Used / Pre-Owned Vehicle History",
                            tint = RideAmber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = previousOwnersText,
                                onValueChange = { onPreviousOwnersChange(it.filter(Char::isDigit)) },
                                label = { Text("Prev. Owners") },
                                leadingIcon = { Icon(Icons.Default.People, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f).testTag("vehicle_prev_owners_input")
                            )
                            OutlinedTextField(
                                value = purchaseOdometerText,
                                onValueChange = { onPurchaseOdometerChange(it.filter(Char::isDigit)) },
                                label = { Text("Odo When Bought") },
                                leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.1f).testTag("vehicle_purchase_odo_input")
                            )
                        }
                        OutlinedTextField(
                            value = previousOwnerName,
                            onValueChange = onPreviousOwnerNameChange,
                            label = { Text("Previous Owner / Pre-Owned Dealer") },
                            placeholder = { Text("e.g., Rohan Verma / Superbike Mart") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("vehicle_prev_owner_name_input")
                        )
                        OutlinedTextField(
                            value = acquisitionNotes,
                            onValueChange = onAcquisitionNotesChange,
                            label = { Text("Pre-Owned Condition & History Notes") },
                            placeholder = { Text("e.g., Full service record verified, clean RC transfer") },
                            leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("vehicle_acq_notes_input")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShowroomAndOwnershipDetailCard(
    vehicle: Vehicle,
    isOwner: Boolean,
    onEditVehicle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasShowroomData = vehicle.showroomName.isNotBlank() ||
        vehicle.showroomCity.isNotBlank() ||
        vehicle.showroomAddress.isNotBlank() ||
        vehicle.showroomPhone.isNotBlank() ||
        vehicle.purchaseDate.isNotBlank() ||
        vehicle.purchasePriceInr > 0 ||
        vehicle.isUsedVehicle

    if (!hasShowroomData && !isOwner) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderWithIcon(
                    icon = Icons.Default.Store,
                    title = "Showroom & Ownership",
                    tint = RideOrangeBright,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = if (vehicle.isUsedVehicle) "Pre-Owned" else "First Owner",
                        containerColor = if (vehicle.isUsedVehicle) RideAmberDim else StatusGreenDim,
                        contentColor = if (vehicle.isUsedVehicle) RideAmber else StatusGreen,
                        icon = if (vehicle.isUsedVehicle) Icons.Default.History else Icons.Default.Verified
                    )
                    if (isOwner) {
                        TextButton(
                            onClick = onEditVehicle,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("vehicle_detail_edit_showroom_btn")
                        ) {
                            Text(
                                text = if (vehicle.isUsedVehicle) "Update" else "Edit",
                                color = RideOrangeBright,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!hasShowroomData) {
                Text(
                    text = "No showroom or purchase history added yet. Tap Edit to record dealer details or mark as Used / Pre-Owned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                if (vehicle.showroomName.isNotBlank()) {
                    val locSuffix = if (vehicle.showroomCity.isNotBlank()) " (${vehicle.showroomCity})" else ""
                    IconTextRow(Icons.Default.Store, "${vehicle.showroomName}$locSuffix", RideOrangeBright, TextPrimary)
                }
                if (vehicle.showroomAddress.isNotBlank()) {
                    IconTextRow(Icons.Default.Place, vehicle.showroomAddress, TextSecondary, TextSecondary)
                }
                if (vehicle.showroomPhone.isNotBlank()) {
                    IconTextRow(Icons.Default.Phone, vehicle.showroomPhone, TextSecondary, TextPrimary)
                }
                if (vehicle.purchaseDate.isNotBlank() || vehicle.purchasePriceInr > 0) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (vehicle.purchaseDate.isNotBlank()) {
                            IconTextRow(Icons.Default.CalendarToday, "Bought ${vehicle.purchaseDate}", TextMuted, TextSecondary)
                        }
                        if (vehicle.purchasePriceInr > 0) {
                            StatusPill(
                                text = formatInrFull(vehicle.purchasePriceInr),
                                containerColor = ElevatedCardHigh,
                                contentColor = TextPrimary,
                                icon = Icons.Default.LocalOffer
                            )
                        }
                    }
                }

                if (vehicle.isUsedVehicle) {
                    HorizontalDivider(color = SubtleBorder)
                    SectionHeaderWithIcon(Icons.Default.History, "Pre-Owned History", RideAmber)
                    val ownersStr = if (vehicle.previousOwnersCount > 0) {
                        "${vehicle.previousOwnersCount} previous owner(s)"
                    } else "Pre-owned"
                    val sellerSuffix = if (vehicle.previousOwnerName.isNotBlank()) " • From ${vehicle.previousOwnerName}" else ""
                    IconTextRow(Icons.Default.People, "$ownersStr$sellerSuffix", RideAmber, TextPrimary)
                    if (vehicle.purchaseOdometerKm > 0) {
                        IconTextRow(Icons.Default.Speed, "Odometer at purchase: ${vehicle.purchaseOdometerKm} km", TextSecondary, TextPrimary)
                    }
                    if (vehicle.acquisitionNotes.isNotBlank()) {
                        IconTextRow(Icons.Default.Notes, vehicle.acquisitionNotes, TextMuted, TextSecondary)
                    }
                }
            }
        }
    }
}

private fun resolveDocumentDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
            } else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Service Bill"
}

private fun mapInferredServiceTypeToChip(inferred: String): String = when {
    inferred.contains("Tyre", ignoreCase = true) || inferred.contains("Detailing", ignoreCase = true) -> "Tyre & Detailing"
    inferred.contains("Independent", ignoreCase = true) -> "Independent Specialist"
    inferred.contains("Custom", ignoreCase = true) -> "Custom & Overland"
    else -> "Authorized Service"
}

@Composable
fun AddServiceRecordDialog(
    currentOdometerKm: Int,
    garages: List<GaragePlace>,
    onUploadBillPhoto: (Uri, (String) -> Unit) -> Unit = { uri, cb -> cb(uri.toString()) },
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        workshop: String,
        odo: Int,
        costInr: Int,
        notes: String,
        city: String,
        phone: String,
        address: String,
        serviceType: String,
        contactPersonName: String,
        contactPersonPhone: String,
        serviceBillUri: String,
        serviceBillLabel: String
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var workshop by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var serviceType by remember { mutableStateOf("Authorized Service") }
    var contactPersonName by remember { mutableStateOf("") }
    var contactPersonPhone by remember { mutableStateOf("") }
    var serviceBillUri by remember { mutableStateOf("") }
    var serviceBillLabel by remember { mutableStateOf("") }
    var isUploadingBill by remember { mutableStateOf(false) }
    var odo by remember { mutableStateOf((currentOdometerKm + 50).toString()) }
    var cost by remember { mutableStateOf("3200") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val serviceTypes = listOf("Authorized Service", "Independent Specialist", "Custom & Overland", "Tyre & Detailing")

    val billPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingBill = true
            val fileName = resolveDocumentDisplayName(context, uri)
            onUploadBillPhoto(uri) { uploadedUrl ->
                serviceBillUri = uploadedUrl
                serviceBillLabel = fileName.ifBlank { "Service Bill Photo" }
                isUploadingBill = false
            }
        }
    }

    val billDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val fileName = resolveDocumentDisplayName(context, uri)
            if (mimeType.startsWith("image/")) {
                isUploadingBill = true
                onUploadBillPhoto(uri) { uploadedUrl ->
                    serviceBillUri = uploadedUrl
                    serviceBillLabel = fileName.ifBlank { "Service Bill Image" }
                    isUploadingBill = false
                }
            } else {
                serviceBillUri = uri.toString()
                serviceBillLabel = fileName.ifBlank { "Service_Bill.pdf" }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.BuildCircle, contentDescription = null, tint = RideOrangeBright)
                Text("Add Service & Centre Record", color = TextPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Work Done / Service Title *") },
                    placeholder = { Text("e.g., 10,000 km Periodic Service") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("service_title_input")
                )

                GooglePlacesAutocompleteField(
                    value = workshop,
                    onValueChange = { workshop = it; errorMsg = null },
                    label = "Service Centre / Workshop Name *",
                    placeholder = "Start typing workshop name (Google Places)...",
                    bias = PlaceSearchBias.SERVICE_CENTER,
                    localGarages = garages,
                    testTag = "service_center_name_input",
                    helperHint = "Selecting a Google Place auto-fills city, phone, address & type",
                    onPlaceSelected = { details ->
                        if (details.name.isNotBlank()) workshop = details.name
                        if (details.city.isNotBlank()) city = details.city
                        if (details.phoneNumber.isNotBlank()) phone = details.phoneNumber
                        if (details.formattedAddress.isNotBlank()) address = details.formattedAddress
                        serviceType = mapInferredServiceTypeToChip(details.inferredServiceType)
                        errorMsg = null
                    }
                )

                if (garages.isNotEmpty()) {
                    Text("Quick-fill Saved Workshops", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(garages, key = { it.id }) { g ->
                            val picked = workshop.equals(g.name, ignoreCase = true)
                            SuggestionChip(
                                onClick = {
                                    workshop = g.name
                                    city = g.city
                                    phone = g.phone
                                    address = g.address
                                    serviceType = g.type.label
                                },
                                icon = {
                                    Icon(Icons.Default.HomeRepairService, contentDescription = null, modifier = Modifier.size(14.dp), tint = RideOrangeBright)
                                },
                                label = { Text(g.name, maxLines = 1) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (picked) RideOrangeDim else ElevatedCardHigh,
                                    labelColor = if (picked) RideOrangeBright else TextPrimary
                                )
                            )
                        }
                    }
                }

                Text("Service Centre Type", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(serviceTypes) { sType ->
                        val active = serviceType == sType
                        FilterChip(
                            selected = active,
                            onClick = { serviceType = sType },
                            label = { Text(sType, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCardHigh
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f).testTag("service_center_city_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Centre Phone") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f).testTag("service_center_phone_input")
                    )
                }

                GooglePlacesAutocompleteField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Service Centre Address",
                    placeholder = "Search street / area via Google Places...",
                    bias = PlaceSearchBias.ADDRESS_OR_LANDMARK,
                    testTag = "service_center_address_input",
                    onPlaceSelected = { details ->
                        val addr = details.formattedAddress.ifBlank { details.name }
                        if (addr.isNotBlank()) address = addr
                        if (details.city.isNotBlank() && city.isBlank()) city = details.city
                    }
                )

                // Attended By — Service Advisor / Mechanic contact details
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderWithIcon(
                            icon = Icons.Default.Engineering,
                            title = "Attended By (Advisor / Mechanic)",
                            tint = RideOrangeBright
                        )
                        OutlinedTextField(
                            value = contactPersonName,
                            onValueChange = { contactPersonName = it },
                            label = { Text("Contact Person Name") },
                            placeholder = { Text("e.g., Suresh Kumar (Service Advisor)") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("service_contact_name_input")
                        )
                        OutlinedTextField(
                            value = contactPersonPhone,
                            onValueChange = { contactPersonPhone = it },
                            label = { Text("Contact Person Phone") },
                            placeholder = { Text("e.g., +91 98450 12345") },
                            leadingIcon = { Icon(Icons.Default.Call, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("service_contact_phone_input")
                        )
                    }
                }

                // Service Bill / Invoice Upload
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderWithIcon(
                            icon = Icons.Default.ReceiptLong,
                            title = "Service Bill / Invoice",
                            tint = RideOrangeBright
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    billPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isUploadingBill,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("service_bill_upload_photo_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bill Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    billDocumentPicker.launch(arrayOf("application/pdf", "image/*"))
                                },
                                enabled = !isUploadingBill,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("service_bill_upload_file_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF / File", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (isUploadingBill) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Attaching service bill...", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        } else if (serviceBillUri.isNotBlank()) {
                            val isPdf = serviceBillLabel.endsWith(".pdf", ignoreCase = true) ||
                                serviceBillUri.contains("pdf", ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElevatedCardHigh,
                                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("service_bill_attached_preview")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!isPdf) {
                                        AsyncImage(
                                            model = serviceBillUri,
                                            contentDescription = "Attached service bill preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.PictureAsPdf,
                                            contentDescription = "Attached PDF bill",
                                            tint = RideOrangeBright,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = serviceBillLabel.ifBlank { "Service Bill Attached" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isPdf) "PDF Document attached" else "Bill photo ready to save",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusGreen
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            serviceBillUri = ""
                                            serviceBillLabel = ""
                                        }
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove bill", tint = StatusRed)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = odo,
                        onValueChange = { odo = it.filter(Char::isDigit) },
                        label = { Text("Odometer (km)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("service_odo_input")
                    )
                    OutlinedTextField(
                        value = cost,
                        onValueChange = { cost = it.filter(Char::isDigit) },
                        label = { Text("Cost (INR)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("service_cost_input")
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Parts Replaced & Invoice Notes") },
                    modifier = Modifier.fillMaxWidth().testTag("service_notes_input")
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.labelSmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Please enter the work done."
                    } else if (workshop.isBlank()) {
                        errorMsg = "Please enter the service centre or workshop name."
                    } else {
                        onSave(
                            title,
                            workshop,
                            odo.toIntOrNull() ?: currentOdometerKm,
                            cost.toIntOrNull() ?: 0,
                            notes,
                            city,
                            phone,
                            address,
                            serviceType,
                            contactPersonName,
                            contactPersonPhone,
                            serviceBillUri,
                            serviceBillLabel
                        )
                    }
                },
                enabled = !isUploadingBill,
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("save_service_record_btn")
            ) {
                Text("Save Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


