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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ClubMerchHubScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onBuyOrClaimMerch: (merchId: String, size: String, qty: Int, fulfillment: String, paymentRef: String) -> Unit
) {
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var selectedAvailability by remember { mutableStateOf<MerchAvailability?>(null) }
    var selectedCategory by remember { mutableStateOf<MerchCategory?>(null) }
    var checkoutItem by remember { mutableStateOf<ClubMerchItem?>(null) }

    val filtered = remember(state.clubMerch, selectedGroupId, selectedAvailability, selectedCategory) {
        state.clubMerch.filter { m ->
            (selectedGroupId == null || m.groupId == selectedGroupId) &&
                (selectedAvailability == null || m.availability == selectedAvailability) &&
                (selectedCategory == null || m.category == selectedCategory)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Club Franchise & Merch",
            subtitle = "Hats, tees, keychains, giveaways & freebies",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Strip
            item {
                val freeCount = state.clubMerch.count { it.availability != MerchAvailability.FOR_SALE }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCardHigh,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MerchStatCol("${state.clubMerch.size}", "Club Drops", Icons.Default.ShoppingBag, RideOrangeBright, Modifier.weight(1f))
                        MerchStatCol("$freeCount", "Freebies & Giveaways", Icons.Default.CardGiftcard, StatusGreen, Modifier.weight(1f))
                        MerchStatCol("${state.merchOrders.size}", "My Orders", Icons.Default.LocalShipping, RideAmber, Modifier.weight(1f))
                    }
                }
            }

            // Club filter
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGroupId == null,
                            onClick = { selectedGroupId = null },
                            leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("All Clubs") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                        )
                    }
                    items(state.groups, key = { it.id }) { g ->
                        FilterChip(
                            selected = selectedGroupId == g.id,
                            onClick = { selectedGroupId = if (selectedGroupId == g.id) null else g.id },
                            leadingIcon = { Icon(g.type.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(g.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                        )
                    }
                }
            }

            // Availability filter (Buy / Giveaway / Freebie)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedAvailability == null,
                            onClick = { selectedAvailability = null },
                            leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("All Drops") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack, containerColor = ElevatedCard)
                        )
                    }
                    items(MerchAvailability.entries) { av ->
                        FilterChip(
                            selected = selectedAvailability == av,
                            onClick = { selectedAvailability = if (selectedAvailability == av) null else av },
                            leadingIcon = { Icon(av.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(av.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack, containerColor = ElevatedCard)
                        )
                    }
                }
            }

            // Category filter (T-Shirts, Hats & Caps, Keychains, Patches, etc.)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All Categories") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                        )
                    }
                    items(MerchCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                        )
                    }
                }
            }

            if (state.merchOrders.isNotEmpty()) {
                item {
                    SectionHeaderWithIcon(Icons.Default.ReceiptLong, "My Recent Orders & Claims (${state.merchOrders.size})", StatusGreen)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.merchOrders.take(4).forEach { ord ->
                            val club = state.groupById(ord.groupId)
                            MerchOrderRowCard(order = ord, clubName = club?.name ?: "Club")
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.ShoppingBag,
                        title = "No matching club merch",
                        subtitle = "Clear filters to browse hats, tees, keychains, and giveaways."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val club = state.groupById(item.groupId)
                    ClubMerchCard(
                        item = item,
                        clubName = club?.name,
                        onOpenClub = { club?.let { onOpenGroup(it.id) } },
                        onActionClick = { checkoutItem = item }
                    )
                }
            }
        }
    }

    checkoutItem?.let { item ->
        val club = state.groupById(item.groupId)
        MerchCheckoutDialog(
            item = item,
            clubName = club?.name ?: "Club",
            userCity = state.currentUser.city,
            onDismiss = { checkoutItem = null },
            onConfirm = { size, qty, note, paymentRef ->
                onBuyOrClaimMerch(item.id, size, qty, note, paymentRef)
                checkoutItem = null
            }
        )
    }
}

@Composable
private fun MerchStatCol(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClubMerchCard(
    item: ClubMerchItem,
    clubName: String? = null,
    onOpenClub: (() -> Unit)? = null,
    onActionClick: () -> Unit
) {
    val isFree = item.availability != MerchAvailability.FOR_SALE
    val badgeBg = when (item.availability) {
        MerchAvailability.FOR_SALE -> RideOrangeDim
        MerchAvailability.GIVEAWAY -> RideAmberDim
        MerchAvailability.FREEBIE -> StatusGreenDim
    }
    val badgeFg = when (item.availability) {
        MerchAvailability.FOR_SALE -> RideOrangeBright
        MerchAvailability.GIVEAWAY -> RideAmber
        MerchAvailability.FREEBIE -> StatusGreen
    }
    val priceOrTag = when (item.availability) {
        MerchAvailability.FOR_SALE -> formatInrFull(item.priceInr)
        MerchAvailability.GIVEAWAY -> "GIVEAWAY • ₹0"
        MerchAvailability.FREEBIE -> "FREEBIE • ₹0"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(
            1.dp,
            if (item.claimedByMe) StatusGreen.copy(alpha = 0.45f) else SubtleBorder
        )
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                RidePhoto(
                    url = item.photoUrl,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = item.category.label,
                            containerColor = AsphaltBlack.copy(alpha = 0.85f),
                            contentColor = RideOrangeBright,
                            icon = item.category.icon
                        )
                        StatusPill(
                            text = priceOrTag,
                            containerColor = badgeBg,
                            contentColor = badgeFg,
                            icon = item.availability.icon
                        )
                    }
                    if (item.myOrderCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill(
                            text = if (isFree) "Claimed" else "Ordered (${item.myOrderCount})",
                            containerColor = StatusGreenDim,
                            contentColor = StatusGreen,
                            icon = Icons.Default.CheckCircle
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!clubName.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .then(if (onOpenClub != null) Modifier.clickable(onClick = onOpenClub) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(14.dp))
                        Text(clubName, style = MaterialTheme.typography.labelMedium, color = RideOrangeBright, fontWeight = FontWeight.SemiBold)
                    }
                }

                Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                IconTextRow(
                    icon = if (isFree) Icons.Default.CardGiftcard else Icons.Default.Verified,
                    text = item.eligibilityNote,
                    iconTint = badgeFg,
                    textColor = badgeFg
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (item.stockLeft > 0) "${item.stockLeft} left • ${item.sizes.joinToString("/")}" else "Out of stock",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.stockLeft > 0) TextMuted else StatusRed,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val disabled = item.stockLeft <= 0 || (isFree && item.claimedByMe)
                    val btnLabel = when {
                        item.stockLeft <= 0 -> "Sold Out"
                        isFree && item.claimedByMe -> "Claimed"
                        item.availability == MerchAvailability.FREEBIE -> "Claim Freebie"
                        item.availability == MerchAvailability.GIVEAWAY -> "Enter Giveaway"
                        else -> "Buy ${formatInrFull(item.priceInr)}"
                    }
                    Button(
                        onClick = onActionClick,
                        enabled = !disabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                disabled -> ElevatedCardHigh
                                isFree -> StatusGreen
                                else -> RideOrange
                            },
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 46.dp).testTag("merch_action_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (disabled && item.claimedByMe) Icons.Default.CheckCircle else item.availability.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(btnLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun MerchOrderRowCard(order: MerchOrder, clubName: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(StatusGreenDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(order.category.icon, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${order.quantity}x ${order.itemName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$clubName • ${order.selectedSize} • ${order.fulfillmentNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = if (order.totalInr == 0) order.availability.label else formatInrFull(order.totalInr),
                containerColor = if (order.totalInr == 0) StatusGreenDim else RideOrangeDim,
                contentColor = if (order.totalInr == 0) StatusGreen else RideOrangeBright
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MerchCheckoutDialog(
    item: ClubMerchItem,
    clubName: String,
    userCity: String,
    onDismiss: () -> Unit,
    onConfirm: (selectedSize: String, quantity: Int, fulfillmentNote: String, paymentRef: String) -> Unit
) {
    val isFree = item.availability != MerchAvailability.FOR_SALE
    var selectedSize by remember(item) { mutableStateOf(item.sizes.firstOrNull() ?: "Free Size") }
    var quantity by remember(item) { mutableIntStateOf(1) }
    var pickupAtRide by remember { mutableStateOf(true) }
    var showUpiDialog by remember { mutableStateOf(false) }

    val fulfillment = if (pickupAtRide) "Pickup at Next $clubName Meet" else "Courier Delivery • $userCity"
    val totalInr = if (isFree) 0 else item.priceInr * quantity

    if (showUpiDialog && totalInr > 0) {
        UpiPaymentDialog(
            title = "Pay for ${item.name}",
            subtitle = "$clubName • ${quantity}x $selectedSize ($fulfillment)",
            payeeName = clubName,
            amountInr = totalInr,
            onDismiss = { showUpiDialog = false },
            onPaymentConfirmed = { ref ->
                showUpiDialog = false
                onConfirm(selectedSize, quantity, fulfillment, ref)
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    text = "$clubName • ${item.availability.label}",
                    containerColor = if (isFree) StatusGreenDim else RideOrangeDim,
                    contentColor = if (isFree) StatusGreen else RideOrangeBright,
                    icon = item.availability.icon
                )
                Text(item.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                // Size / Variant selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Select Option / Size", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(item.sizes) { sz ->
                            FilterChip(
                                selected = selectedSize == sz,
                                onClick = { selectedSize = sz },
                                label = { Text(sz) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RideOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Quantity stepper for paid items
                if (!isFree) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quantity", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(ElevatedCard)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextPrimary)
                            }
                            Text("$quantity", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { if (quantity < item.stockLeft && quantity < 5) quantity++ },
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(ElevatedCard)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextPrimary)
                            }
                        }
                    }
                }

                // Pickup vs Courier
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Collection Method", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = pickupAtRide,
                            onClick = { pickupAtRide = true },
                            leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Ride Pickup", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                        FilterChip(
                            selected = !pickupAtRide,
                            onClick = { pickupAtRide = false },
                            leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Courier ($userCity)", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isFree) "Club Member Total" else "Total Payable",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            if (totalInr == 0) "FREE (₹0)" else formatInrFull(totalInr),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (totalInr == 0) StatusGreen else RideOrangeBright,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isFree && totalInr > 0) {
                        showUpiDialog = true
                    } else {
                        onConfirm(selectedSize, quantity, fulfillment, "")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (isFree) StatusGreen else RideOrange),
                modifier = Modifier.testTag("merch_confirm_btn")
            ) {
                Icon(item.availability.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    when (item.availability) {
                        MerchAvailability.FOR_SALE -> "Pay via UPI"
                        MerchAvailability.FREEBIE -> "Claim Freebie"
                        MerchAvailability.GIVEAWAY -> "Confirm Entry"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DropClubMerchDialog(
    clubName: String,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: MerchCategory,
        availability: MerchAvailability,
        priceInr: Int,
        sizesText: String,
        stockLeft: Int,
        description: String,
        eligibilityNote: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MerchCategory.TSHIRT) }
    var availability by remember { mutableStateOf(MerchAvailability.FOR_SALE) }
    var priceText by remember { mutableStateOf("699") }
    var sizesText by remember { mutableStateOf("S, M, L, XL") }
    var stockText by remember { mutableStateOf("15") }
    var description by remember { mutableStateOf("") }
    var eligibilityNote by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column {
                Text("Add Merch / Giveaway", color = TextPrimary)
                Text(clubName, style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MerchCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                sizesText = when (cat) {
                                    MerchCategory.TSHIRT, MerchCategory.JERSEY -> "S, M, L, XL"
                                    MerchCategory.CAP -> "Free Size"
                                    MerchCategory.KEYCHAIN -> "One Size"
                                    MerchCategory.PATCH -> "Pack of 2"
                                    MerchCategory.ACCESSORY -> "Standard"
                                }
                            },
                            leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(cat.label) }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MerchAvailability.entries.forEach { av ->
                        FilterChip(
                            selected = availability == av,
                            onClick = { availability = av },
                            leadingIcon = { Icon(av.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(av.label, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g. Anniversary Club Cap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (availability == MerchAvailability.FOR_SALE) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter(Char::isDigit) },
                            label = { Text("Price (INR)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter(Char::isDigit) },
                        label = { Text("Stock") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = sizesText,
                    onValueChange = { sizesText = it },
                    label = { Text("Sizes / Options (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eligibilityNote,
                    onValueChange = { eligibilityNote = it },
                    label = { Text("Tagline / Freebie Rule") },
                    placeholder = {
                        Text(
                            if (availability == MerchAvailability.FOR_SALE) "Official club franchise"
                            else "Freebie for Sunday riders"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 3) {
                        errorMsg = "Enter an item name (min 3 chars)."
                    } else {
                        onSubmit(
                            name,
                            category,
                            availability,
                            priceText.toIntOrNull() ?: 499,
                            sizesText,
                            stockText.toIntOrNull() ?: 10,
                            description,
                            eligibilityNote
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
            ) { Text("Drop Item") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
