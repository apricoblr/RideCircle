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
import com.example.navigation.Routes
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Returns true if this [FeedPost] represents a Riding Gear post — including both
 * new `gear_post_detail/{postId}` posts and legacy `linkedRoute == "gear"` posts
 * already stored in Firestore.
 */
fun isGearFeedPost(post: FeedPost): Boolean {
    val route = post.linkedRoute?.trim().orEmpty()
    if (route.equals(Routes.GEAR, ignoreCase = true)) return true
    if (route.startsWith("gear_detail/", ignoreCase = true)) return true
    if (route.startsWith("gear_post_detail/", ignoreCase = true)) return true
    return post.caption.contains("to my Gear Vault:", ignoreCase = true)
}

/**
 * Display badge text shown on feed cards for Gear posts, replacing legacy
 * `"Open Gear Vault"` copy with `"View Gear Details"`.
 */
fun effectiveFeedPostLinkedLabel(post: FeedPost): String? {
    val raw = post.linkedLabel?.trim().takeIf { !it.isNullOrEmpty() }
    if (!isGearFeedPost(post)) return raw
    if (raw == null || raw.equals("Open Gear Vault", ignoreCase = true)) {
        return "View Gear Details"
    }
    return raw
}

data class GearPostResolvedDetails(
    val matchedGear: GearItem?,
    val catalogProduct: GearProductDetail?,
    val title: String,
    val brand: String,
    val model: String,
    val category: GearCategory,
    val categoryId: String,
    val categoryLabel: String,
    val size: String,
    val condition: String,
    val purchaseDate: String,
    val expiryDate: String?,
    val storeName: String,
    val storeWebsite: String,
    val isOnlinePurchase: Boolean,
    val specsTokens: List<String>,
    val officialMrpInr: Int,
    val catalogHighlights: String,
    val catalogFeatureTags: List<String>,
    val photos: List<String>
)

private data class ParsedGearCaption(
    val categoryLabel: String = "",
    val brandModelText: String = "",
    val size: String = "",
    val condition: String = "",
    val storeName: String = "",
    val specsTokens: List<String> = emptyList()
)

object GearPostDetailsResolver {

    private val categoryRegex = Regex(
        pattern = """added\s+new\s+(.+?)\s+to\s+my\s+gear\s+vault\s*:""",
        option = RegexOption.IGNORE_CASE
    )
    private val boughtFromRegex = Regex(
        pattern = """bought\s+from\s+([^.•]+?)(?:\.|$)""",
        option = RegexOption.IGNORE_CASE
    )

    fun resolve(
        post: FeedPost,
        gearList: List<GearItem>,
        gearTaxonomy: GearTaxonomyCatalog = GearCatalog.defaultTaxonomy()
    ): GearPostResolvedDetails {
        val parsed = parseCaption(post.caption)
        val matchedGear = findMatchingGearItem(post, parsed, gearList)

        val matchedSpec = resolveCategorySpec(
            matchedGear = matchedGear,
            parsedCategoryLabel = parsed.categoryLabel,
            gearTaxonomy = gearTaxonomy
        )

        val resolvedCategory = matchedGear?.category ?: matchedSpec.category
        val resolvedCategoryId = matchedGear?.effectiveCategoryId ?: matchedSpec.id
        val resolvedCategoryLabel = matchedGear?.effectiveCategoryLabel
            ?: parsed.categoryLabel.takeIf { it.isNotBlank() }?.let { raw ->
                gearTaxonomy.categories.firstOrNull {
                    it.label.equals(raw, ignoreCase = true) || it.id.equals(raw, ignoreCase = true)
                }?.label ?: raw.replaceFirstChar { ch -> ch.uppercase() }
            }
            ?: matchedSpec.label

        val (resolvedBrand, resolvedModel) = if (matchedGear != null) {
            matchedGear.brand.trim() to matchedGear.name.trim()
        } else {
            splitBrandAndModel(parsed.brandModelText, matchedSpec, gearTaxonomy)
        }

        val catalogProduct = findCatalogProduct(
            brand = resolvedBrand,
            model = resolvedModel,
            fullTitle = parsed.brandModelText,
            preferredSpec = matchedSpec,
            gearTaxonomy = gearTaxonomy
        )

        val finalBrand = resolvedBrand.ifBlank { catalogProduct?.brand.orEmpty() }
        val finalModel = resolvedModel.ifBlank {
            catalogProduct?.model ?: parsed.brandModelText.ifBlank {
                post.linkedLabel?.removePrefix("View Gear •")?.trim().orEmpty().ifBlank { "Riding Gear" }
            }
        }
        val finalTitle = when {
            finalBrand.isNotBlank() && finalModel.isNotBlank() &&
                !finalModel.startsWith(finalBrand, ignoreCase = true) -> "$finalBrand $finalModel"
            finalModel.isNotBlank() -> finalModel
            else -> finalBrand.ifBlank { "Riding Gear" }
        }

        val mergedSpecs = buildList {
            matchedGear?.specsSummary
                ?.split("•")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.let { addAll(it) }
            addAll(parsed.specsTokens)
            catalogProduct?.spec1?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
            catalogProduct?.spec2?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        }.distinctBy { it.lowercase() }

        val resolvedPhotos = buildList {
            matchedGear?.galleryPhotos?.filter { it.isNotBlank() }?.let { addAll(it) }
            if (post.imageUrl.isNotBlank() && none { it == post.imageUrl }) {
                add(post.imageUrl)
            }
        }

        return GearPostResolvedDetails(
            matchedGear = matchedGear,
            catalogProduct = catalogProduct,
            title = finalTitle,
            brand = finalBrand,
            model = finalModel,
            category = resolvedCategory,
            categoryId = resolvedCategoryId,
            categoryLabel = resolvedCategoryLabel,
            size = matchedGear?.size?.trim().orEmpty().ifBlank { parsed.size },
            condition = matchedGear?.condition?.trim().orEmpty().ifBlank { parsed.condition },
            purchaseDate = matchedGear?.purchaseDate?.trim().orEmpty(),
            expiryDate = matchedGear?.expiryDate?.trim()?.takeIf { it.isNotEmpty() },
            storeName = matchedGear?.storeName?.trim().orEmpty().ifBlank { parsed.storeName },
            storeWebsite = matchedGear?.storeWebsite?.trim().orEmpty(),
            isOnlinePurchase = matchedGear?.isOnlinePurchase ?: false,
            specsTokens = mergedSpecs,
            officialMrpInr = catalogProduct?.priceInr ?: 0,
            catalogHighlights = catalogProduct?.highlights?.trim().orEmpty(),
            catalogFeatureTags = catalogProduct?.featureTags.orEmpty(),
            photos = resolvedPhotos
        )
    }

    private fun parseCaption(caption: String): ParsedGearCaption {
        val clean = caption.trim()
        if (clean.isEmpty()) return ParsedGearCaption()

        val catMatch = categoryRegex.find(clean)
        val categoryLabel = catMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val afterColon = if (catMatch != null) {
            clean.substring(catMatch.range.last + 1).trim()
        } else {
            val idx = clean.indexOf("to my Gear Vault:", ignoreCase = true)
            if (idx >= 0) clean.substring(idx + "to my Gear Vault:".length).trim() else clean
        }

        // Split technical specs after " • "
        val bulletParts = afterColon.split("•").map { it.trim() }.filter { it.isNotEmpty() }
        val mainSegment = bulletParts.firstOrNull().orEmpty()
        val specsTokens = if (bulletParts.size > 1) bulletParts.drop(1) else emptyList()

        // Extract optional "Bought from <Store>."
        val storeMatch = boughtFromRegex.find(mainSegment)
        val storeName = storeMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val coreSegment = (if (storeMatch != null) {
            mainSegment.substring(0, storeMatch.range.first)
        } else {
            mainSegment
        }).trim().removeSuffix(".")

        // Extract "<Brand Model> (<Size>, <Condition>)" safely even when condition has nested parentheses
        val openIdx = coreSegment.indexOf('(')
        val closeIdx = coreSegment.lastIndexOf(')')
        return if (openIdx > 0 && closeIdx > openIdx) {
            val brandModelText = coreSegment.substring(0, openIdx).trim()
            val inside = coreSegment.substring(openIdx + 1, closeIdx).trim()
            val commaIdx = inside.indexOf(',')
            val size = if (commaIdx >= 0) inside.substring(0, commaIdx).trim() else inside
            val condition = if (commaIdx >= 0) inside.substring(commaIdx + 1).trim() else ""
            ParsedGearCaption(
                categoryLabel = categoryLabel,
                brandModelText = brandModelText,
                size = size,
                condition = condition,
                storeName = storeName,
                specsTokens = specsTokens
            )
        } else {
            ParsedGearCaption(
                categoryLabel = categoryLabel,
                brandModelText = coreSegment,
                storeName = storeName,
                specsTokens = specsTokens
            )
        }
    }

    private fun findMatchingGearItem(
        post: FeedPost,
        parsed: ParsedGearCaption,
        gearList: List<GearItem>
    ): GearItem? {
        val route = post.linkedRoute?.trim().orEmpty()
        if (route.startsWith("gear_detail/", ignoreCase = true)) {
            val gid = route.removePrefix("gear_detail/").trim()
            gearList.firstOrNull { it.id == gid }?.let { return it }
        }

        val ownerGear = gearList.filter { it.ownerId == post.userId }
        if (ownerGear.isEmpty()) return null

        val needle = parsed.brandModelText.lowercase()
        if (needle.isNotEmpty()) {
            // Exact brand + model match (preferring same photo if multiple)
            val exactMatches = ownerGear.filter { g ->
                val full = "${g.brand} ${g.name}".trim().lowercase()
                val nameOnly = g.name.trim().lowercase()
                needle == full ||
                    needle == nameOnly ||
                    (g.name.isNotBlank() && needle.contains(nameOnly) &&
                        (g.brand.isBlank() || needle.contains(g.brand.trim().lowercase())))
            }
            if (exactMatches.isNotEmpty()) {
                return exactMatches.firstOrNull { g ->
                    post.imageUrl.isNotBlank() &&
                        (g.photoUrl == post.imageUrl || post.imageUrl in g.galleryPhotos)
                } ?: exactMatches.first()
            }
        }

        // Fallback: match by caption text containing both brand and model
        val captionLower = post.caption.lowercase()
        ownerGear.firstOrNull { g ->
            g.name.isNotBlank() &&
                captionLower.contains(g.name.trim().lowercase()) &&
                (g.brand.isBlank() || captionLower.contains(g.brand.trim().lowercase()))
        }?.let { return it }

        // Last fallback: exact photo URL match for the same owner
        if (post.imageUrl.isNotBlank()) {
            return ownerGear.firstOrNull { g ->
                g.photoUrl == post.imageUrl || post.imageUrl in g.galleryPhotos
            }
        }
        return null
    }

    private fun resolveCategorySpec(
        matchedGear: GearItem?,
        parsedCategoryLabel: String,
        gearTaxonomy: GearTaxonomyCatalog
    ): GearCategoryFormSpec {
        if (matchedGear != null) {
            return gearTaxonomy.specForId(matchedGear.effectiveCategoryId)
        }
        if (parsedCategoryLabel.isNotBlank()) {
            gearTaxonomy.categories.firstOrNull {
                it.label.equals(parsedCategoryLabel, ignoreCase = true) ||
                    it.id.equals(parsedCategoryLabel, ignoreCase = true)
            }?.let { return it }
            GearCategory.entries.firstOrNull {
                it.label.equals(parsedCategoryLabel, ignoreCase = true) ||
                    it.name.equals(parsedCategoryLabel, ignoreCase = true)
            }?.let { return gearTaxonomy.specFor(it) }
        }
        return gearTaxonomy.activeCategories.first()
    }

    private fun splitBrandAndModel(
        brandModelText: String,
        preferredSpec: GearCategoryFormSpec,
        gearTaxonomy: GearTaxonomyCatalog
    ): Pair<String, String> {
        val clean = brandModelText.trim()
        if (clean.isEmpty()) return "" to ""

        val knownBrands = (preferredSpec.brands + gearTaxonomy.categories.flatMap { it.brands })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedByDescending { it.length }

        for (brand in knownBrands) {
            if (clean.equals(brand, ignoreCase = true)) return brand to ""
            if (clean.startsWith("$brand ", ignoreCase = true)) {
                val model = clean.substring(brand.length).trim()
                return brand to model
            }
        }

        // Check catalog product details directly
        val allProducts = preferredSpec.productDetails + gearTaxonomy.categories.flatMap { it.productDetails }
        allProducts.firstOrNull { p ->
            clean.equals("${p.brand} ${p.model}".trim(), ignoreCase = true) ||
                clean.equals(p.model.trim(), ignoreCase = true)
        }?.let { return it.brand to it.model }

        val firstSpace = clean.indexOf(' ')
        return if (firstSpace > 0) {
            clean.substring(0, firstSpace).trim() to clean.substring(firstSpace + 1).trim()
        } else {
            "" to clean
        }
    }

    private fun findCatalogProduct(
        brand: String,
        model: String,
        fullTitle: String,
        preferredSpec: GearCategoryFormSpec,
        gearTaxonomy: GearTaxonomyCatalog
    ): GearProductDetail? {
        preferredSpec.productDetailFor(brand, model)?.let { return it }

        val allSpecs = listOf(preferredSpec) + gearTaxonomy.categories.filter { it.id != preferredSpec.id }
        for (spec in allSpecs) {
            spec.productDetailFor(brand, model)?.let { return it }
        }

        val cleanModel = model.trim().lowercase()
        val cleanBrand = brand.trim().lowercase()
        val cleanFull = fullTitle.trim().lowercase()
        if (cleanModel.isEmpty() && cleanFull.isEmpty()) return null

        for (spec in allSpecs) {
            spec.productDetails.firstOrNull { p ->
                val pBrand = p.brand.trim().lowercase()
                val pModel = p.model.trim().lowercase()
                val pFull = "$pBrand $pModel".trim()
                (cleanFull.isNotEmpty() && (cleanFull == pFull || cleanFull.contains(pModel) && (cleanBrand.isEmpty() || pBrand == cleanBrand))) ||
                    (cleanModel.isNotEmpty() && (pModel == cleanModel || cleanModel.contains(pModel) || pModel.contains(cleanModel)) &&
                        (cleanBrand.isEmpty() || pBrand == cleanBrand))
            }?.let { return it }
        }
        return null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearPostDetailScreen(
    post: FeedPost,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onShare: () -> Unit,
    onEditGear: (String) -> Unit,
    onDeleteGear: (String) -> Unit
) {
    val author = remember(post.userId, state.riders) { state.riderById(post.userId) }
    val details = remember(post, state.gear, state.gearTaxonomy) {
        GearPostDetailsResolver.resolve(post, state.gear, state.gearTaxonomy)
    }
    val formSpec = remember(details.categoryId, state.gearTaxonomy) {
        state.gearTaxonomy.specForId(details.categoryId)
    }
    val isOwner = post.userId == state.currentUserId
    val matchedGear = details.matchedGear

    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var commentInput by remember(post.id) { mutableStateOf("") }

    val subtitle = remember(details.brand, details.categoryLabel) {
        listOf(details.brand, details.categoryLabel)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { "Riding Gear Post" }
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
                        .testTag("gear_post_detail_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share Gear Post",
                        tint = TextPrimary
                    )
                }
                if (isOwner && matchedGear != null) {
                    IconButton(
                        onClick = { onEditGear(matchedGear.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gear_post_detail_top_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Gear", tint = RideOrange)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gear_post_detail_top_delete_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Gear", tint = StatusRed)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("gear_post_detail_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (isOwner && matchedGear != null) 16.dp else navBarBottomPadding(16.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Photo Gallery / Hero Photo
            item {
                val gallery = details.photos
                if (gallery.isEmpty()) {
                    RidePhoto(
                        url = "",
                        contentDescription = details.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else if (gallery.size == 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewPhotoUrl = gallery.first() }
                            .testTag("gear_post_detail_hero_photo")
                    ) {
                        RidePhoto(
                            url = gallery.first(),
                            contentDescription = details.title,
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
                                Icon(
                                    Icons.Default.ZoomIn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("1 / 1", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(gallery) { index, uri ->
                            Box(
                                modifier = Modifier
                                    .width(280.dp)
                                    .height(210.dp)
                                    .clickable { previewPhotoUrl = uri }
                                    .testTag("gear_post_detail_photo_$index")
                            ) {
                                RidePhoto(
                                    url = uri,
                                    contentDescription = "${details.title} photo ${index + 1}",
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
                                        text = "${index + 1} / ${gallery.size}",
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

            // 2. Author & Post Caption Card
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
                                .testTag("gear_post_detail_author_row"),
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
                                    contentDescription = "View Rider Profile",
                                    tint = TextMuted
                                )
                            }
                        }

                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // 3. Gear Identity & Status Badges Card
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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(details.categoryLabel, RideOrangeDim, RideOrangeBright, details.category.icon)
                            if (details.condition.isNotBlank()) {
                                StatusPill(details.condition, StatusGreenDim, StatusGreen, Icons.Default.Verified)
                            }
                            if (details.size.isNotBlank()) {
                                StatusPill(details.size, CharcoalSurface, TextPrimary, Icons.Default.Straighten)
                            }
                            if (details.officialMrpInr > 0) {
                                StatusPill(
                                    text = "MRP ${formatInrFull(details.officialMrpInr)}",
                                    containerColor = RideAmberDim,
                                    contentColor = RideAmber,
                                    icon = Icons.Default.Sell
                                )
                            }
                        }
                        Text(
                            text = details.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (details.brand.isNotBlank()) {
                            IconTextRow(Icons.Default.Store, "Brand: ${details.brand}", RideOrangeBright, TextPrimary)
                        }
                    }
                }
            }

            // 4. Safety / Expiry Banner (when available)
            if (!details.expiryDate.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RideAmberDim,
                        border = BorderStroke(1.dp, RideAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (details.category == GearCategory.HELMET) {
                                    Icons.Default.HealthAndSafety
                                } else {
                                    Icons.Default.EventBusy
                                },
                                contentDescription = null,
                                tint = RideAmber,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (details.category == GearCategory.HELMET) {
                                        "Helmet EPS Safety Lifecycle"
                                    } else {
                                        "Warranty / Care Expiry"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tracked replacement / expiry date: ${details.expiryDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 5. Complete Gear Specifications Card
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeaderWithIcon(
                            icon = details.category.icon,
                            title = "Complete ${details.categoryLabel} Details",
                            tint = RideOrangeBright
                        )
                        if (details.brand.isNotBlank()) {
                            GearPostDetailRow(Icons.Default.Verified, "Brand", details.brand)
                        }
                        if (details.model.isNotBlank()) {
                            GearPostDetailRow(Icons.Default.Inventory2, "Model", details.model)
                        }
                        GearPostDetailRow(Icons.Default.Category, "Category", details.categoryLabel)
                        if (details.size.isNotBlank()) {
                            GearPostDetailRow(Icons.Default.Straighten, formSpec.sizeLabel, details.size)
                        }
                        if (details.condition.isNotBlank()) {
                            GearPostDetailRow(Icons.Default.Grade, "Condition", details.condition)
                        }
                        if (details.purchaseDate.isNotBlank()) {
                            GearPostDetailRow(Icons.Default.CalendarToday, "Purchased On", details.purchaseDate)
                        }
                        if (!details.expiryDate.isNullOrBlank()) {
                            GearPostDetailRow(
                                icon = Icons.Default.EventBusy,
                                label = formSpec.expiryLabel?.substringBefore(" (") ?: "Expiry Date",
                                value = details.expiryDate
                            )
                        }
                        if (details.officialMrpInr > 0) {
                            GearPostDetailRow(
                                icon = Icons.Default.CurrencyRupee,
                                label = "Catalog MRP",
                                value = formatInrFull(details.officialMrpInr)
                            )
                        }
                    }
                }
            }

            // 6. Technical Specs & Official Catalog Highlights Card
            if (
                details.specsTokens.isNotEmpty() ||
                details.catalogHighlights.isNotBlank() ||
                details.catalogFeatureTags.isNotEmpty()
            ) {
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
                            SectionHeaderWithIcon(Icons.Default.Tune, "Technical Specs & Highlights", RideOrangeBright)
                            details.specsTokens.forEach { token ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = RideOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(token, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                            if (details.catalogHighlights.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.dp, SubtleBorder.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = details.catalogHighlights,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            if (details.catalogFeatureTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    details.catalogFeatureTags.forEach { tag ->
                                        StatusPill(tag, RideOrangeDim, RideOrangeBright)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Purchase Source Card
            if (details.storeName.isNotBlank() || details.storeWebsite.isNotBlank()) {
                item {
                    PurchaseSourceDetailCard(
                        storeName = details.storeName,
                        storeWebsite = details.storeWebsite,
                        isOnlinePurchase = details.isOnlinePurchase
                    )
                }
            }

            // 8. Community Engagement & Inline Comments Card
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SpringToggleIconButton(
                                    checked = post.isLiked,
                                    onClick = onToggleLike,
                                    checkedIcon = Icons.Default.Favorite,
                                    uncheckedIcon = Icons.Outlined.FavoriteBorder,
                                    checkedTint = RideOrange,
                                    uncheckedTint = TextSecondary,
                                    contentDescription = "Like gear post",
                                    modifier = Modifier.testTag("gear_post_detail_like_btn")
                                )
                                AnimatedContent(
                                    targetState = post.likesCount,
                                    transitionSpec = {
                                        val dir = if (targetState > initialState) 1 else -1
                                        (slideInVertically(tween(180)) { dir * it / 2 } + fadeIn(tween(180))) togetherWith
                                            (slideOutVertically(tween(150)) { -dir * it / 2 } + fadeOut(tween(150)))
                                    },
                                    label = "gearPostLikesCounter"
                                ) { count ->
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (post.isLiked) RideOrangeBright else TextSecondary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${post.comments.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onShare,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("gear_post_detail_inline_share_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Share gear post",
                                        tint = TextSecondary
                                    )
                                }
                                SpringToggleIconButton(
                                    checked = post.isSaved,
                                    onClick = onToggleSave,
                                    checkedIcon = Icons.Default.Bookmark,
                                    uncheckedIcon = Icons.Outlined.BookmarkBorder,
                                    checkedTint = RideAmber,
                                    uncheckedTint = TextSecondary,
                                    contentDescription = "Save gear post",
                                    modifier = Modifier.testTag("gear_post_detail_save_btn")
                                )
                            }
                        }

                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                        SectionHeaderWithIcon(
                            icon = Icons.Default.Forum,
                            title = "Comments (${post.comments.size})",
                            tint = RideOrangeBright
                        )

                        if (post.comments.isEmpty()) {
                            Text(
                                text = "No comments yet. Ask about fit, protection, or real-world performance!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            Column(
                                modifier = Modifier.animateContentSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                post.comments.forEach { comment ->
                                    val cUser = state.riderById(comment.userId)
                                    Row(verticalAlignment = Alignment.Top) {
                                        AvatarBadge(
                                            initials = cUser?.avatarInitials ?: "RC",
                                            avatarUrl = cUser?.avatarUrl,
                                            size = 32.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CharcoalSurface)
                                                .padding(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = cUser?.name ?: "Rider",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable(enabled = cUser != null) {
                                                            cUser?.let { onOpenRiderProfile(it.id) }
                                                        },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = comment.timestamp,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMuted
                                                )
                                                if (comment.userId == state.currentUserId) {
                                                    IconButton(
                                                        onClick = { onDeleteComment(comment.id) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.DeleteOutline,
                                                            contentDescription = "Delete comment",
                                                            tint = StatusRed,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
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
                                onValueChange = { commentInput = it },
                                placeholder = { Text("Ask about this gear or drop a note...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gear_post_detail_comment_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            FilledIconButton(
                                onClick = {
                                    val clean = commentInput.trim()
                                    if (clean.isNotEmpty()) {
                                        onAddComment(clean)
                                        commentInput = ""
                                    }
                                },
                                enabled = commentInput.isNotBlank(),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = RideOrange,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("gear_post_detail_send_comment_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Post comment"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Owner Sticky Edit/Delete Footer
        if (isOwner && matchedGear != null) {
            Surface(
                color = CharcoalSurface,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("gear_post_detail_delete_btn"),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusRed)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = StatusRed, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onEditGear(matchedGear.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("gear_post_detail_edit_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Gear & Photos", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (previewPhotoUrl != null) {
        AlertDialog(
            onDismissRequest = { previewPhotoUrl = null },
            containerColor = CharcoalSurface,
            title = { Text(details.title, color = TextPrimary) },
            text = {
                RidePhoto(
                    url = previewPhotoUrl.orEmpty(),
                    contentDescription = details.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoUrl = null }) {
                    Text("Close", color = RideOrangeBright)
                }
            }
        )
    }

    if (showDeleteConfirm && matchedGear != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CharcoalSurface,
            title = { Text("Delete Gear Item?", color = TextPrimary) },
            text = {
                Text(
                    "Remove '${matchedGear.name}' from your Riding Gear Vault?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGear(matchedGear.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("gear_post_detail_confirm_delete_btn")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GearPostDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
