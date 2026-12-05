package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Returns true if this [FeedPost] represents an Accessory/Mod post.
 */
fun isAccessoryFeedPost(post: FeedPost): Boolean {
    val route = post.linkedRoute?.trim().orEmpty()
    if (route.startsWith("accessory_detail/", ignoreCase = true) ||
        route.startsWith("accessory_post_detail/", ignoreCase = true)
    ) {
        return true
    }
    return post.caption.contains("accessory on ", ignoreCase = true)
}

/**
 * Returns true if this [FeedPost] represents a Garage/Vehicle post.
 */
fun isVehicleFeedPost(post: FeedPost): Boolean {
    val route = post.linkedRoute?.trim().orEmpty()
    if (route.startsWith("vehicle_detail/", ignoreCase = true) ||
        route.startsWith("vehicle_post_detail/", ignoreCase = true)
    ) {
        return true
    }
    return post.caption.contains("to my Garage!", ignoreCase = true)
}

data class AccessoryPostResolvedDetails(
    val matchedVehicle: Vehicle?,
    val matchedAccessory: VehicleAccessory?,
    val catalogProduct: AccessoryProductOption?,
    val title: String,
    val brand: String,
    val productName: String,
    val categoryLabel: String,
    val categoryId: String,
    val subCategory: String,
    val vehicleName: String,
    val storeName: String,
    val storeWebsite: String,
    val isOnlinePurchase: Boolean,
    val installedDate: String,
    val priceInr: Int,
    val officialMrpInr: Int,
    val specsHint: String,
    val notes: String,
    val photos: List<String>
)

data class VehiclePostResolvedDetails(
    val matchedVehicle: Vehicle?,
    val title: String,
    val nickname: String,
    val make: String,
    val model: String,
    val year: Int?,
    val vehicleType: VehicleType,
    val isPreOwned: Boolean,
    val showroomName: String,
    val specs: String,
    val odometerKm: Int?,
    val mods: List<String>,
    val photos: List<String>
)

private val accessoryCaptionRegex = Regex(
    """^Installed new\s+(.+?)\s+accessory on\s+(.+?):\s+(.+?)(?:\s+\(([^)]+)\))?\.(.*)$""",
    RegexOption.IGNORE_CASE
)

private val accessorySourcedRegex = Regex(
    """Sourced from\s+([^.•]+?)(?:\.|\s*•|$)""",
    RegexOption.IGNORE_CASE
)

private val vehicleCaptionRegex = Regex(
    """^Added a\s+(pre-owned|new)\s+(\d{4})\s+(.+?)\s+\(([^)]+)\)\s+to my Garage!(.*)$""",
    RegexOption.IGNORE_CASE
)

private val vehicleFromShowroomRegex = Regex(
    """From\s+([^•]+?)(?:\s*•|$)""",
    RegexOption.IGNORE_CASE
)

/**
 * Reconstructs rich accessory details for any rider's Accessory/Mod post,
 * combining local garage data when available with caption parsing and the
 * synced master [AccessoryTaxonomyCatalog].
 */
fun resolveAccessoryPostDetails(
    post: FeedPost,
    state: RideCircleUiState
): AccessoryPostResolvedDetails {
    val route = post.linkedRoute?.trim().orEmpty()
    var matchedVehicle: Vehicle? = null
    var matchedAccessory: VehicleAccessory? = null

    if (route.startsWith("accessory_detail/", ignoreCase = true)) {
        val parts = route.removePrefix("accessory_detail/").split("/")
        val vid = parts.getOrNull(0).orEmpty()
        val aid = parts.getOrNull(1).orEmpty()
        if (vid.isNotBlank() && aid.isNotBlank()) {
            matchedVehicle = state.vehicleById(vid)
            matchedAccessory = state.accessoryById(vid, aid)
        }
    }

    val taxonomy = state.accessoryTaxonomy
    val caption = post.caption.trim()
    val match = accessoryCaptionRegex.find(caption)
    val parsedCategoryLabel = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val parsedVehicleName = match?.groupValues?.getOrNull(2)?.trim().orEmpty()
    val parsedDisplayTitle = match?.groupValues?.getOrNull(3)?.trim().orEmpty()
    val parsedSubCategory = match?.groupValues?.getOrNull(4)?.trim().orEmpty()
    val trailing = match?.groupValues?.getOrNull(5)?.trim().orEmpty()

    val parsedStoreName = accessorySourcedRegex.find(trailing)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val parsedNotes = trailing.substringAfter("•", "").trim()

    val fallbackLabelTitle = post.linkedLabel
        ?.substringAfter("•", "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        .orEmpty()

    val rawDisplayTitle = matchedAccessory?.displayTitle?.takeIf { it.isNotBlank() }
        ?: parsedDisplayTitle.ifBlank { fallbackLabelTitle }.ifBlank { "Accessory / Mod" }

    // Resolve category spec from taxonomy
    val categorySpec = when {
        matchedAccessory != null -> taxonomy.specForId(matchedAccessory.effectiveCategoryId)
        parsedCategoryLabel.isNotBlank() -> taxonomy.categories.firstOrNull {
            it.label.equals(parsedCategoryLabel, ignoreCase = true) ||
                it.id.equals(parsedCategoryLabel, ignoreCase = true)
        } ?: taxonomy.categories.firstOrNull {
            parsedCategoryLabel.contains(it.label, ignoreCase = true) ||
                it.label.contains(parsedCategoryLabel, ignoreCase = true)
        }
        else -> null
    }

    // Match brand & product from taxonomy when local accessory isn't loaded
    val knownBrands = buildList {
        categorySpec?.subCategories?.forEach { sub ->
            addAll(sub.brands)
            addAll(sub.productsByBrand.keys)
        }
        taxonomy.categories.forEach { cat ->
            cat.subCategories.forEach { sub ->
                addAll(sub.brands)
                addAll(sub.productsByBrand.keys)
            }
        }
    }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sortedByDescending { it.length }

    var resolvedBrand = matchedAccessory?.brand?.trim().orEmpty()
    var resolvedProductName = matchedAccessory?.productName?.trim().orEmpty()
    if (resolvedBrand.isBlank()) {
        val matchedBrand = knownBrands.firstOrNull { b ->
            b.isNotBlank() && (
                rawDisplayTitle.equals(b, ignoreCase = true) ||
                    rawDisplayTitle.startsWith("$b ", ignoreCase = true)
                )
        }
        if (matchedBrand != null) {
            resolvedBrand = matchedBrand
            resolvedProductName = rawDisplayTitle.drop(matchedBrand.length).trim().ifBlank { rawDisplayTitle }
        } else {
            val tokens = rawDisplayTitle.split(" ").filter { it.isNotBlank() }
            if (tokens.size >= 2) {
                resolvedBrand = tokens.first()
                resolvedProductName = tokens.drop(1).joinToString(" ")
            } else {
                resolvedProductName = rawDisplayTitle
            }
        }
    }

    val resolvedCategoryId = matchedAccessory?.effectiveCategoryId
        ?: categorySpec?.id
        ?: ""
    val resolvedCategoryLabel = matchedAccessory?.effectiveCategoryLabel
        ?: categorySpec?.label
        ?: parsedCategoryLabel.ifBlank { "Accessory / Mod" }
    val resolvedSubCategory = matchedAccessory?.subCategory?.takeIf { it.isNotBlank() }
        ?: parsedSubCategory

    val catalogMatch = taxonomy.categories.asSequence()
        .flatMap { cat ->
            cat.subCategories.asSequence().flatMap { sub ->
                sub.productsByBrand.values.asSequence().flatten().map { product ->
                    sub.name to product
                }
            }
        }
        .firstOrNull { (_, p) ->
            val full = "${p.brand} ${p.name}".trim()
            full.equals(rawDisplayTitle, ignoreCase = true) ||
                (resolvedBrand.isNotBlank() &&
                    p.brand.equals(resolvedBrand, ignoreCase = true) &&
                    (p.name.equals(resolvedProductName, ignoreCase = true) ||
                        rawDisplayTitle.contains(p.name, ignoreCase = true))) ||
                (resolvedProductName.length >= 4 && p.name.equals(resolvedProductName, ignoreCase = true))
        }
    val catalogProduct = catalogMatch?.second

    val resolvedPhotos = buildList {
        matchedAccessory?.galleryPhotos?.forEach { if (it.isNotBlank()) add(it) }
        if (post.imageUrl.isNotBlank()) add(post.imageUrl)
    }.distinct()

    return AccessoryPostResolvedDetails(
        matchedVehicle = matchedVehicle,
        matchedAccessory = matchedAccessory,
        catalogProduct = catalogProduct,
        title = rawDisplayTitle,
        brand = resolvedBrand.ifBlank { catalogProduct?.brand.orEmpty() },
        productName = resolvedProductName.ifBlank { catalogProduct?.name.orEmpty() },
        categoryLabel = resolvedCategoryLabel,
        categoryId = resolvedCategoryId,
        subCategory = resolvedSubCategory.ifBlank { catalogMatch?.first.orEmpty() },
        vehicleName = matchedVehicle?.name?.takeIf { it.isNotBlank() } ?: parsedVehicleName,
        storeName = matchedAccessory?.storeName?.takeIf { it.isNotBlank() } ?: parsedStoreName,
        storeWebsite = matchedAccessory?.storeWebsite.orEmpty(),
        isOnlinePurchase = matchedAccessory?.isOnlinePurchase ?: false,
        installedDate = matchedAccessory?.installedDate.orEmpty(),
        priceInr = matchedAccessory?.priceInr ?: 0,
        officialMrpInr = catalogProduct?.priceInr ?: 0,
        specsHint = catalogProduct?.specsHint.orEmpty(),
        notes = matchedAccessory?.notes?.takeIf { it.isNotBlank() } ?: parsedNotes,
        photos = resolvedPhotos
    )
}

/**
 * Reconstructs rich vehicle details for any rider's Garage/Vehicle post,
 * combining local vehicle data when available with caption parsing.
 */
fun resolveVehiclePostDetails(
    post: FeedPost,
    state: RideCircleUiState
): VehiclePostResolvedDetails {
    val route = post.linkedRoute?.trim().orEmpty()
    val matchedVehicle = if (route.startsWith("vehicle_detail/", ignoreCase = true)) {
        val vid = route.removePrefix("vehicle_detail/").trim()
        if (vid.isNotBlank()) state.vehicleById(vid) else null
    } else {
        null
    }

    val caption = post.caption.trim()
    val match = vehicleCaptionRegex.find(caption)
    val parsedCondition = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val parsedYear = match?.groupValues?.getOrNull(2)?.toIntOrNull()
    val parsedMakeModel = match?.groupValues?.getOrNull(3)?.trim().orEmpty()
    val parsedNickname = match?.groupValues?.getOrNull(4)?.trim().orEmpty()
    val trailing = match?.groupValues?.getOrNull(5)?.trim().orEmpty()

    val parsedShowroom = vehicleFromShowroomRegex.find(trailing)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val parsedSpecs = trailing.substringAfter("•", "").trim()

    val knownMultiWordMakes = listOf(
        "Royal Enfield", "Harley-Davidson", "Harley Davidson", "Moto Morini",
        "CFMoto", "TVS Motor", "Hero MotoCorp", "Bajaj Auto", "Ather Energy",
        "Ola Electric", "Ultraviolette", "Zero Motorcycles", "Indian Motorcycle",
        "MV Agusta", "Moto Guzzi", "Land Rover", "Aston Martin", "Alfa Romeo",
        "Mercedes-Benz", "Maruti Suzuki"
    )
    var parsedMake = ""
    var parsedModel = ""
    if (parsedMakeModel.isNotBlank()) {
        val multi = knownMultiWordMakes.firstOrNull { parsedMakeModel.startsWith("$it ", ignoreCase = true) }
        if (multi != null) {
            parsedMake = multi
            parsedModel = parsedMakeModel.drop(multi.length).trim()
        } else {
            val parts = parsedMakeModel.split(" ").filter { it.isNotBlank() }
            parsedMake = parts.firstOrNull().orEmpty()
            parsedModel = parts.drop(1).joinToString(" ")
        }
    }

    val inferredType = when {
        matchedVehicle != null -> matchedVehicle.type
        post.imageUrl.contains("bicycle", ignoreCase = true) ||
            caption.contains("bicycle", ignoreCase = true) ||
            caption.contains("gravel", ignoreCase = true) ||
            caption.contains("mtb", ignoreCase = true) -> VehicleType.BICYCLE
        else -> VehicleType.BIKE
    }

    val fallbackLabelTitle = post.linkedLabel
        ?.substringAfter("•", "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        .orEmpty()

    val resolvedMake = matchedVehicle?.make?.takeIf { it.isNotBlank() } ?: parsedMake
    val resolvedModel = matchedVehicle?.model?.takeIf { it.isNotBlank() } ?: parsedModel
    val resolvedNickname = matchedVehicle?.name?.takeIf { it.isNotBlank() }
        ?: parsedNickname.ifBlank { fallbackLabelTitle }
    val resolvedTitle = resolvedNickname.ifBlank {
        listOf(resolvedMake, resolvedModel).filter { it.isNotBlank() }.joinToString(" ")
    }.ifBlank { "Garage Vehicle" }

    val resolvedPhotos = buildList {
        matchedVehicle?.photos?.forEach { if (it.isNotBlank()) add(it) }
        if (post.imageUrl.isNotBlank()) add(post.imageUrl)
    }.distinct()

    return VehiclePostResolvedDetails(
        matchedVehicle = matchedVehicle,
        title = resolvedTitle,
        nickname = resolvedNickname,
        make = resolvedMake,
        model = resolvedModel,
        year = matchedVehicle?.year ?: parsedYear,
        vehicleType = inferredType,
        isPreOwned = matchedVehicle?.isUsedVehicle ?: parsedCondition.equals("pre-owned", ignoreCase = true),
        showroomName = matchedVehicle?.showroomName?.takeIf { it.isNotBlank() } ?: parsedShowroom,
        specs = matchedVehicle?.specs?.takeIf { it.isNotBlank() } ?: parsedSpecs,
        odometerKm = matchedVehicle?.odometerKm?.takeIf { it > 0 },
        mods = matchedVehicle?.mods.orEmpty(),
        photos = resolvedPhotos
    )
}

@Composable
fun AccessoryPostDetailScreen(
    post: FeedPost,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onShare: () -> Unit,
    onEditAccessory: (vehicleId: String, accessoryId: String) -> Unit = { _, _ -> },
    onDeleteAccessory: (vehicleId: String, accessoryId: String) -> Unit = { _, _ -> }
) {
    val author = remember(state.riders, post.userId) { state.riderById(post.userId) }
    val isOwner = post.userId == state.currentUserId
    val details = remember(post, state.vehicles, state.accessoryTaxonomy) {
        resolveAccessoryPostDetails(post, state)
    }
    val matchedVehicle = details.matchedVehicle
    val matchedAccessory = details.matchedAccessory

    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var commentInput by remember(post.id) { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val subtitle = remember(details.brand, details.categoryLabel, details.vehicleName) {
        listOf(details.brand, details.categoryLabel, details.vehicleName)
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" • ")
            .ifBlank { "Accessory / Mod Post" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .imePadding()
    ) {
        RideCircleTopBar(
            title = details.title,
            subtitle = subtitle,
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("accessory_post_detail_share_btn")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share Accessory Post", tint = TextPrimary)
                }
                if (isOwner && matchedVehicle != null && matchedAccessory != null) {
                    IconButton(
                        onClick = { onEditAccessory(matchedVehicle.id, matchedAccessory.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("accessory_post_detail_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Accessory", tint = RideOrange)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("accessory_post_detail_delete_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Accessory", tint = StatusRed)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("accessory_post_detail_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = navBarBottomPadding(20.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Photo Gallery / Hero Photo
            item {
                ShowcasePostGallery(
                    photos = details.photos,
                    title = details.title,
                    testTagPrefix = "accessory_post_detail",
                    onPreviewPhoto = { previewPhotoUrl = it }
                )
            }

            // 2. Author & Caption Card
            item {
                ShowcasePostAuthorCard(
                    post = post,
                    author = author,
                    badgeLabel = details.categoryLabel,
                    badgeIcon = Icons.Default.Build,
                    onOpenRiderProfile = onOpenRiderProfile,
                    testTag = "accessory_post_detail_author_row"
                )
            }

            // 3. Accessory Specifications Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderWithIcon(Icons.Default.Build, "Accessory & Mod Details", RideOrangeBright)
                        HorizontalDivider(color = SubtleBorder)

                        if (details.brand.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Verified, "Brand", details.brand)
                        }
                        if (details.productName.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Inventory2, "Product / Model", details.productName)
                        }
                        if (details.categoryLabel.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Category, "Category", details.categoryLabel)
                        }
                        if (details.subCategory.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Tune, "Type", details.subCategory)
                        }
                        if (details.vehicleName.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.TwoWheeler, "Installed On", details.vehicleName)
                        }
                        if (details.priceInr > 0) {
                            ShowcaseSpecRow(Icons.Default.CurrencyRupee, "Cost Paid", "₹${details.priceInr}")
                        }
                        if (details.installedDate.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.CalendarMonth, "Installed Date", details.installedDate)
                        }
                        if (details.storeName.isNotBlank()) {
                            ShowcaseSpecRow(
                                icon = if (details.isOnlinePurchase) Icons.Default.Language else Icons.Default.Storefront,
                                label = "Sourced From",
                                value = details.storeName
                            )
                        }
                        if (details.notes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Rider Notes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RideOrangeBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = details.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Master Catalog Reference Card (if matched in synced Accessory Taxonomy)
            if (details.officialMrpInr > 0 || details.specsHint.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeaderWithIcon(Icons.Default.AutoAwesome, "Catalog Reference", RideOrangeBright)
                            if (details.officialMrpInr > 0) {
                                ShowcaseSpecRow(
                                    Icons.Default.LocalOffer,
                                    "Typical Market Price",
                                    "~₹${details.officialMrpInr}"
                                )
                            }
                            if (details.specsHint.isNotBlank()) {
                                Text(
                                    text = details.specsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 5. Social Engagement + Comments Card
            item {
                ShowcasePostSocialCard(
                    post = post,
                    state = state,
                    commentInput = commentInput,
                    onCommentInputChange = { commentInput = it },
                    onToggleLike = onToggleLike,
                    onToggleSave = onToggleSave,
                    onShare = onShare,
                    onAddComment = {
                        val trimmed = commentInput.trim()
                        if (trimmed.isNotBlank()) {
                            onAddComment(trimmed)
                            commentInput = ""
                        }
                    },
                    onDeleteComment = onDeleteComment,
                    onOpenRiderProfile = onOpenRiderProfile,
                    testTagPrefix = "accessory_post_detail"
                )
            }
        }
    }

    if (previewPhotoUrl != null) {
        ShowcasePhotoPreviewDialog(
            imageUrl = previewPhotoUrl!!,
            title = details.title,
            onDismiss = { previewPhotoUrl = null }
        )
    }

    if (showDeleteConfirm && matchedVehicle != null && matchedAccessory != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ElevatedCard,
            title = { Text("Remove Accessory?", color = TextPrimary) },
            text = {
                Text(
                    "Remove ${matchedAccessory.displayTitle} from ${matchedVehicle.name}?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccessory(matchedVehicle.id, matchedAccessory.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun VehiclePostDetailScreen(
    post: FeedPost,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onShare: () -> Unit
) {
    val author = remember(state.riders, post.userId) { state.riderById(post.userId) }
    val details = remember(post, state.vehicles) {
        resolveVehiclePostDetails(post, state)
    }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var commentInput by remember(post.id) { mutableStateOf("") }

    val subtitle = remember(details.year, details.make, details.model) {
        listOfNotNull(
            details.year?.toString(),
            listOf(details.make, details.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null }
        ).joinToString(" • ").ifBlank { "Garage Showcase" }
    }

    val vehicleIcon = when (details.vehicleType) {
        VehicleType.BIKE -> Icons.Default.TwoWheeler
        VehicleType.BICYCLE -> Icons.Default.PedalBike
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .imePadding()
    ) {
        RideCircleTopBar(
            title = details.title,
            subtitle = subtitle,
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vehicle_post_detail_share_btn")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share Vehicle Post", tint = TextPrimary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("vehicle_post_detail_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = navBarBottomPadding(20.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Photo Gallery / Hero Photo
            item {
                ShowcasePostGallery(
                    photos = details.photos,
                    title = details.title,
                    testTagPrefix = "vehicle_post_detail",
                    onPreviewPhoto = { previewPhotoUrl = it }
                )
            }

            // 2. Author & Caption Card
            item {
                ShowcasePostAuthorCard(
                    post = post,
                    author = author,
                    badgeLabel = if (details.isPreOwned) "Pre-Owned Garage" else "Garage Showcase",
                    badgeIcon = vehicleIcon,
                    onOpenRiderProfile = onOpenRiderProfile,
                    testTag = "vehicle_post_detail_author_row"
                )
            }

            // 3. Vehicle Overview Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderWithIcon(vehicleIcon, "Vehicle Overview", RideOrangeBright)
                        HorizontalDivider(color = SubtleBorder)

                        if (details.make.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Verified, "Make", details.make)
                        }
                        if (details.model.isNotBlank()) {
                            ShowcaseSpecRow(vehicleIcon, "Model", details.model)
                        }
                        if (details.year != null) {
                            ShowcaseSpecRow(Icons.Default.CalendarMonth, "Year", details.year.toString())
                        }
                        if (details.nickname.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Badge, "Nickname", details.nickname)
                        }
                        ShowcaseSpecRow(
                            Icons.Default.WorkspacePremium,
                            "Ownership",
                            if (details.isPreOwned) "Pre-Owned" else "Brand New"
                        )
                        if (details.showroomName.isNotBlank()) {
                            ShowcaseSpecRow(Icons.Default.Storefront, "Showroom / Dealer", details.showroomName)
                        }
                        if (details.odometerKm != null) {
                            ShowcaseSpecRow(Icons.Default.Speed, "Odometer", "${details.odometerKm} km")
                        }
                        if (details.specs.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Key Specs & Highlights",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RideOrangeBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = details.specs,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Social Engagement + Comments Card
            item {
                ShowcasePostSocialCard(
                    post = post,
                    state = state,
                    commentInput = commentInput,
                    onCommentInputChange = { commentInput = it },
                    onToggleLike = onToggleLike,
                    onToggleSave = onToggleSave,
                    onShare = onShare,
                    onAddComment = {
                        val trimmed = commentInput.trim()
                        if (trimmed.isNotBlank()) {
                            onAddComment(trimmed)
                            commentInput = ""
                        }
                    },
                    onDeleteComment = onDeleteComment,
                    onOpenRiderProfile = onOpenRiderProfile,
                    testTagPrefix = "vehicle_post_detail"
                )
            }
        }
    }

    if (previewPhotoUrl != null) {
        ShowcasePhotoPreviewDialog(
            imageUrl = previewPhotoUrl!!,
            title = details.title,
            onDismiss = { previewPhotoUrl = null }
        )
    }
}

@Composable
private fun ShowcasePhotoPreviewDialog(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text(title, color = TextPrimary) },
        text = {
            RidePhoto(
                url = imageUrl,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp),
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = RideOrangeBright)
            }
        }
    )
}

@Composable
private fun ShowcasePostGallery(
    photos: List<String>,
    title: String,
    testTagPrefix: String,
    onPreviewPhoto: (String) -> Unit
) {
    if (photos.isEmpty()) {
        RidePhoto(
            url = "",
            contentDescription = title,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            shape = RoundedCornerShape(18.dp)
        )
    } else if (photos.size == 1) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onPreviewPhoto(photos.first()) }
                .testTag("${testTagPrefix}_hero_photo")
        ) {
            RidePhoto(
                url = photos.first(),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                shape = RoundedCornerShape(18.dp)
            )
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("1 / 1", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(photos) { index, uri ->
                Box(
                    modifier = Modifier
                        .width(280.dp)
                        .height(210.dp)
                        .clickable { onPreviewPhoto(uri) }
                        .testTag("${testTagPrefix}_photo_$index")
                ) {
                    RidePhoto(
                        url = uri,
                        contentDescription = "$title photo ${index + 1}",
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(18.dp)
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${index + 1} / ${photos.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowcasePostAuthorCard(
    post: FeedPost,
    author: Rider?,
    badgeLabel: String,
    badgeIcon: ImageVector,
    onOpenRiderProfile: (String) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = author != null) {
                        author?.let { onOpenRiderProfile(it.id) }
                    }
                    .padding(vertical = 2.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(
                    initials = author?.avatarInitials ?: "RC",
                    avatarUrl = author?.avatarUrl,
                    size = 42.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = author?.name ?: "RideCircle Rider",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(post.location, post.createdAt)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (author != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Rider Profile",
                        tint = TextMuted
                    )
                }
            }

            Surface(
                color = RideOrange.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(badgeIcon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(14.dp))
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = RideOrangeBright,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = post.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun ShowcaseSpecRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShowcasePostSocialCard(
    post: FeedPost,
    state: RideCircleUiState,
    commentInput: String,
    onCommentInputChange: (String) -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onAddComment: () -> Unit,
    onDeleteComment: (String) -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("${testTagPrefix}_like_btn")
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like Post",
                            tint = if (post.isLiked) StatusRed else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        AnimatedContent(
                            targetState = post.likesCount,
                            transitionSpec = {
                                (fadeIn(tween(150)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
                            },
                            label = "likes_count"
                        ) { count ->
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (post.isLiked) TextPrimary else TextSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${post.comments.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("${testTagPrefix}_inline_share_btn")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = TextSecondary)
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("${testTagPrefix}_save_btn")
                ) {
                    Icon(
                        imageVector = if (post.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (post.isSaved) "Remove Bookmark" else "Bookmark Post",
                        tint = if (post.isSaved) RideOrange else TextSecondary
                    )
                }
            }

            HorizontalDivider(color = SubtleBorder)

            Text(
                text = "Comments (${post.comments.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            if (post.comments.isEmpty()) {
                Text(
                    text = "No comments yet. Ask about fitment, performance, or riding experience!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                post.comments.forEach { comment ->
                    val commenter = state.riderById(comment.userId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalSurface)
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier.clickable(enabled = commenter != null) {
                                commenter?.let { onOpenRiderProfile(it.id) }
                            }
                        ) {
                            AvatarBadge(
                                initials = commenter?.avatarInitials ?: "RC",
                                avatarUrl = commenter?.avatarUrl,
                                size = 30.dp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = commenter?.name ?: "Rider",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = comment.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = comment.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (comment.userId == state.currentUserId || post.userId == state.currentUserId) {
                            IconButton(
                                onClick = { onDeleteComment(comment.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Comment",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentInput,
                    onValueChange = onCommentInputChange,
                    placeholder = { Text("Add a comment...", color = TextMuted) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_comment_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
                FilledIconButton(
                    onClick = onAddComment,
                    enabled = commentInput.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = RideOrange),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_send_comment_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Comment", tint = Color.White)
                }
            }
        }
    }
}
