package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.ListingPrefill
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MarketplaceScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenCreateListing: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ListingCategory?>(null) }
    var viewMode by remember { mutableIntStateOf(0) } // 0: Browse, 1: Saved, 2: My Active, 3: Sold, 4: Drafts
    var cityFilter by remember { mutableStateOf("All") }
    var minYearText by remember { mutableStateOf("") }
    var maxPriceText by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }

    val cities = remember(state.listings) { listOf("All") + state.listings.map { it.city }.distinct() }

    val filtered = remember(
        state.listings, search, selectedCategory, viewMode, cityFilter, minYearText, maxPriceText, state.currentUserId
    ) {
        val q = search.trim().lowercase()
        val minY = minYearText.toIntOrNull() ?: 0
        val maxP = maxPriceText.toIntOrNull() ?: Int.MAX_VALUE
        state.listings.filter { l ->
            val modeOk = when (viewMode) {
                0 -> l.status == ListingStatus.ACTIVE
                1 -> l.isSaved
                2 -> l.sellerId == state.currentUserId && l.status == ListingStatus.ACTIVE
                3 -> l.sellerId == state.currentUserId && l.status == ListingStatus.SOLD
                else -> l.sellerId == state.currentUserId && l.status == ListingStatus.DRAFT
            }
            val catOk = selectedCategory == null || l.category == selectedCategory
            val qOk = q.isEmpty() || l.title.lowercase().contains(q) || l.city.lowercase().contains(q) || l.specs.lowercase().contains(q)
            val cityOk = cityFilter == "All" || l.city == cityFilter
            val yearOk = l.year >= minY
            val priceOk = l.priceInr <= maxP
            modeOk && catOk && qOk && cityOk && yearOk && priceOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Marketplace",
            subtitle = "Verified enthusiast machines, gear & spares",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(Icons.Default.Tune, contentDescription = "Filters", tint = if (showFilters) RideOrange else TextPrimary)
                }
                TextButton(onClick = onOpenCreateListing, modifier = Modifier.testTag("create_listing_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Sell", color = RideOrange)
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search bikes, Thars, helmets, spares...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                    )
                }
                items(ListingCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val modes = listOf(
                    "Browse" to Icons.Default.Explore,
                    "Saved" to Icons.Default.Bookmark,
                    "My Active" to Icons.Default.Inventory,
                    "Sold" to Icons.Default.Sell,
                    "Drafts" to Icons.Default.EditNote
                )
                items(modes.indices.toList()) { idx ->
                    FilterChip(
                        selected = viewMode == idx,
                        onClick = { viewMode = idx },
                        leadingIcon = { Icon(modes[idx].second, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(modes[idx].first) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack, containerColor = ElevatedCard)
                    )
                }
            }

            AnimatedVisibility(
                visible = showFilters,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(cities) { c ->
                                FilterChip(selected = cityFilter == c, onClick = { cityFilter = c }, label = { Text(c) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = minYearText, onValueChange = { minYearText = it.filter(Char::isDigit) }, label = { Text("Min Year") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = maxPriceText, onValueChange = { maxPriceText = it.filter(Char::isDigit) }, label = { Text("Max Price (INR)") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateView(Icons.Default.Storefront, "No listings match", "Adjust your filters or list an item from your Garage.", "Create Listing", onOpenCreateListing)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { l ->
                    Surface(
                        modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenListing(l.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                                RidePhoto(l.photos.firstOrNull().orEmpty(), l.title, Modifier.fillMaxSize(), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                Row(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(l.category.label, AsphaltBlack.copy(alpha = 0.8f), RideOrangeBright, icon = l.category.icon)
                                    if (l.isNegotiable) StatusPill("Negotiable", AsphaltBlack.copy(alpha = 0.8f), StatusGreen, icon = Icons.Default.Handshake)
                                }
                                SpringToggleIconButton(
                                    checked = l.isSaved,
                                    onClick = { onToggleSave(l.id) },
                                    checkedIcon = Icons.Default.Bookmark,
                                    uncheckedIcon = Icons.Outlined.BookmarkBorder,
                                    checkedTint = RideAmber,
                                    uncheckedTint = Color.White,
                                    contentDescription = "Save Listing",
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(AsphaltBlack.copy(alpha = 0.7f))
                                )
                            }
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatInrFull(l.priceInr),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = RideOrangeBright,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    IconTextRow(
                                        Icons.Default.LocationOn,
                                        "${l.year} • ${l.city}",
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(l.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                IconTextRow(Icons.Default.Verified, l.condition, iconTint = StatusGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ListingDetailScreen(
    listing: MarketplaceListing,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onSendMessage: (String, Int?) -> Unit,
    onUpdateStatus: (ListingStatus) -> Unit,
    onEditListing: (title: String, priceInr: Int, description: String) -> Unit = { _, _, _ -> },
    onDeleteListing: () -> Unit = {},
    onOpenSeller: (String) -> Unit
) {
    val seller = state.riderById(listing.sellerId)
    val isOwner = listing.sellerId == state.currentUserId
    var chatText by remember { mutableStateOf("") }
    var offerText by remember { mutableStateOf("") }
    var zoomedPhotoUrl by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = listing.category.label,
            subtitle = listing.city,
            onBack = onBack,
            actions = {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (listing.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (listing.isSaved) RideAmber else TextPrimary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listing.photos) { photo ->
                        Box(modifier = Modifier.clickable { zoomedPhotoUrl = photo }) {
                            RidePhoto(photo, listing.title, Modifier.width(300.dp).height(190.dp), RoundedCornerShape(16.dp))
                            Surface(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                                shape = CircleShape,
                                color = AsphaltBlack.copy(alpha = 0.72f)
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom Photo", tint = Color.White, modifier = Modifier.padding(6.dp).size(16.dp))
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatInrFull(listing.priceInr), style = MaterialTheme.typography.headlineSmall, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                            StatusPill(
                                listing.status.label,
                                if (listing.status == ListingStatus.ACTIVE) StatusGreenDim else RideAmberDim,
                                if (listing.status == ListingStatus.ACTIVE) StatusGreen else RideAmber,
                                icon = listing.status.icon
                            )
                        }
                        Text(listing.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        IconTextRow(Icons.Default.LocationOn, "${listing.year} • ${listing.condition} • ${listing.city}")
                        HorizontalDivider(color = SubtleBorder)
                        IconTextRow(Icons.Default.Tune, listing.specs, iconTint = RideAmber, textColor = RideAmber)
                        Text(listing.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            if (seller != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenSeller(seller.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(seller.avatarInitials, seller.avatarUrl, size = 42.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Seller: ${seller.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Icon(Icons.Default.Verified, contentDescription = "Verified Rider", tint = StatusGreen, modifier = Modifier.size(16.dp))
                                    }
                                    Text("${seller.city} • ★ ${listing.sellerRating} Verified Rider", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                            if (seller.showSocialLinks && seller.socialLinks.isNotEmpty()) {
                                HorizontalDivider(color = SubtleBorder)
                                SocialLinksButtonRow(
                                    socialLinks = seller.socialLinks,
                                    title = "Seller Social Profiles",
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }

            if (isOwner) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateStatus(if (listing.status == ListingStatus.SOLD) ListingStatus.ACTIVE else ListingStatus.SOLD) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                        ) {
                            Text(if (listing.status == ListingStatus.SOLD) "Relist as Active" else "Mark as Sold")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Listing")
                            }
                            OutlinedButton(
                                onClick = {
                                    onDeleteListing()
                                    onBack()
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = StatusRed)
                            }
                        }
                    }
                }
            } else {
                // Offer & Seller Chat
                item {
                    Text("Make Offer & Seller Chat", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listing.chatMessages.forEach { m ->
                                val isMe = m.senderId == state.currentUserId
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start) {
                                    Surface(
                                        color = if (isMe) RideOrangeDim else ElevatedCardHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.widthIn(max = 270.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            if (m.offerAmountInr != null) {
                                                StatusPill(
                                                    if (m.isCounterOffer) "Counter: ${formatInrFull(m.offerAmountInr)}" else "Offer: ${formatInrFull(m.offerAmountInr)}",
                                                    RideAmberDim,
                                                    RideAmber
                                                )
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            Text(m.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                            if (listing.isNegotiable) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = offerText,
                                        onValueChange = { offerText = it.filter(Char::isDigit) },
                                        label = { Text("Offer Amount (INR)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            val amt = offerText.toIntOrNull()
                                            if (amt != null && amt > 0) {
                                                onSendMessage("Hi! Would you consider ${formatInrFull(amt)}?", amt)
                                                offerText = ""
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                                    ) { Text("Send Offer", maxLines = 1) }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatText,
                                    onValueChange = { chatText = it },
                                    placeholder = { Text("Ask seller a question...") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (chatText.isNotBlank()) {
                                            onSendMessage(chatText, null)
                                            chatText = ""
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(RideOrange)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedPhotoUrl?.let { photo ->
        AlertDialog(
            onDismissRequest = { zoomedPhotoUrl = null },
            containerColor = AsphaltBlack,
            title = { Text(listing.title, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                RidePhoto(photo, listing.title, Modifier.fillMaxWidth().height(320.dp), RoundedCornerShape(14.dp))
            },
            confirmButton = {
                TextButton(onClick = { zoomedPhotoUrl = null }) { Text("Close", color = RideOrangeBright) }
            }
        )
    }

    if (showEditDialog) {
        var newTitle by remember(listing.id) { mutableStateOf(listing.title) }
        var newPrice by remember(listing.id) { mutableStateOf(listing.priceInr.toString()) }
        var newDesc by remember(listing.id) { mutableStateOf(listing.description) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Edit Listing", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = newPrice, onValueChange = { newPrice = it.filter(Char::isDigit) }, label = { Text("Price (INR)") }, singleLine = true)
                    OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("Description") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = newPrice.toIntOrNull() ?: listing.priceInr
                        if (newTitle.isNotBlank() && p > 0) {
                            onEditListing(newTitle.trim(), p, newDesc.trim())
                            showEditDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CreateListingScreen(
    prefill: ListingPrefill?,
    onBack: () -> Unit,
    onCreate: (
        vehicleId: String?, title: String, category: ListingCategory, priceInr: Int,
        year: Int, city: String, condition: String, specs: String,
        description: String, isNegotiable: Boolean, isDraft: Boolean
    ) -> Unit
) {
    var title by remember(prefill) { mutableStateOf(prefill?.title ?: "") }
    var category by remember(prefill) { mutableStateOf(prefill?.category ?: ListingCategory.BIKES) }
    var priceText by remember { mutableStateOf("") }
    var yearText by remember(prefill) { mutableStateOf((prefill?.year ?: 2024).toString()) }
    var city by remember { mutableStateOf("Bengaluru") }
    var condition by remember { mutableStateOf("Excellent") }
    var specs by remember(prefill) { mutableStateOf(prefill?.specs ?: "") }
    var description by remember(prefill) { mutableStateOf(prefill?.description ?: "") }
    var isNegotiable by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Create Listing",
            subtitle = if (prefill != null) "Pre-filled from your Garage" else "Sell motorcycles, bicycles, gear or spares",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ListingCategory.entries) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            leadingIcon = { Icon(c.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(c.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item { OutlinedTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = { Text("Title *") }, leadingIcon = { Icon(Icons.Default.Title, contentDescription = null, tint = RideOrangeBright) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit); errorMsg = null }, label = { Text("Price (INR) *") }, leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) }, modifier = Modifier.weight(1.4f), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = yearText, onValueChange = { yearText = it.filter(Char::isDigit) }, label = { Text("Year") }, leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                }
            }
            item {
                GooglePlacesAutocompleteField(
                    value = city,
                    onValueChange = { city = it },
                    label = "City / Pickup Location",
                    placeholder = "Search city or area via Google Places...",
                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                    testTag = "listing_city_input",
                    onPlaceSelected = { details ->
                        city = details.city.ifBlank { details.name }
                    }
                )
            }
            item {
                OutlinedTextField(
                    value = condition,
                    onValueChange = { condition = it },
                    label = { Text("Condition") },
                    leadingIcon = { Icon(Icons.Default.Verified, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item { OutlinedTextField(value = specs, onValueChange = { specs = it }, label = { Text("Specs / Highlights") }, leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) }
            item { OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(14.dp)) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconTextRow(Icons.Default.Handshake, "Price Negotiable", iconTint = RideOrangeBright, textColor = TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = isNegotiable, onCheckedChange = { isNegotiable = it })
                }
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }
        }
        Surface(color = CharcoalSurface) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (title.isBlank()) {
                            errorMsg = "Enter a title first."
                        } else {
                            onCreate(
                                prefill?.vehicleId, title, category,
                                priceText.toIntOrNull() ?: 5000,
                                yearText.toIntOrNull() ?: 2024,
                                city, condition, specs, description, isNegotiable, true
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Draft") }
                Button(
                    onClick = {
                        val price = priceText.toIntOrNull() ?: 0
                        if (title.isBlank() || price <= 0) {
                            errorMsg = "Please enter a title and valid INR price."
                        } else {
                            onCreate(
                                prefill?.vehicleId, title, category, price,
                                yearText.toIntOrNull() ?: 2024,
                                city, condition, specs, description, isNegotiable, false
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("publish_listing_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Publish Listing", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
