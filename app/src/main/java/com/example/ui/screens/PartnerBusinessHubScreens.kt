package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.network.PlaceSearchBias
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessHubScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onRegisterBusiness: () -> Unit,
    onEditBusiness: (String) -> Unit,
    onManageCatalog: (String) -> Unit,
    onOpenStorefront: (String) -> Unit,
    onClaimBusiness: (String) -> Unit,
    onUpdateInquiryStatus: (String, String) -> Unit,
    onUpdatePartnerBookingStatus: (bookingId: String, status: String) -> Unit = { _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val ownedBusinesses = remember(state.garages, state.currentUserId) {
        state.businessesOwnedBy(state.currentUserId)
    }
    val claimableBusinesses = remember(state.garages) {
        state.garages.filter { it.ownerUserId == null }
    }
    val ownedIds = remember(ownedBusinesses) { ownedBusinesses.map { it.id }.toSet() }
    val incomingLeads = remember(state.partnerInquiries, ownedIds) {
        state.partnerInquiries.filter { it.partnerId in ownedIds }
    }
    val mySentInquiries = remember(state.partnerInquiries, state.currentUserId) {
        state.partnerInquiries.filter { it.riderId == state.currentUserId }
    }

    val totalItems = ownedBusinesses.sumOf { it.products.size + it.showroomUnits.size + it.serviceMenu.size }
    val unrepliedCount = ownedBusinesses.sumOf { b -> b.reviews.count { it.ownerReply == null } }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "My Business Hub",
            subtitle = "Stores, Showrooms & Service Workshops",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = onRegisterBusiness,
                    modifier = Modifier.testTag("register_business_btn")
                ) {
                    Icon(Icons.Default.AddBusiness, contentDescription = null, tint = RideOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Register", color = RideOrange, fontWeight = FontWeight.Bold)
                }
            }
        )

        val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBottomPad),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HubKpiStat("${ownedBusinesses.size}", "Businesses", Modifier.weight(1f))
                        HubKpiStat("$totalItems", "Catalog", Modifier.weight(1f))
                        HubKpiStat("${state.incomingPartnerBookings.size}", "Orders", Modifier.weight(1f))
                        HubKpiStat("${incomingLeads.size}", "Leads", Modifier.weight(1f))
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        "My Storefronts (${ownedBusinesses.size})",
                        "Orders & Bookings (${state.incomingPartnerBookings.size})",
                        "Claim Shop (${claimableBusinesses.size})",
                        "Inquiries (${incomingLeads.size + mySentInquiries.size})"
                    )
                    items(tabs.indices.toList()) { idx ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(tabs[idx]) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("business_hub_tab_$idx")
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (ownedBusinesses.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Storefront,
                                title = "No registered businesses yet",
                                subtitle = "Open a Gear/Mods Store, Vehicle Showroom, or Mechanic Workshop in under a minute.",
                                actionLabel = "Register Business",
                                onAction = onRegisterBusiness
                            )
                        }
                    } else {
                        items(ownedBusinesses, key = { it.id }) { b ->
                            val unreplied = b.reviews.count { it.ownerReply == null }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStorefront(b.id) },
                                shape = RoundedCornerShape(18.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(b.photoUrl, b.name, Modifier.size(64.dp), RoundedCornerShape(12.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(b.effectiveRoles) { role ->
                                                    StatusPill(role.label, RideOrangeDim, RideOrangeBright, icon = role.icon)
                                                }
                                            }
                                            Text(b.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                "${b.city} • ★ ${b.rating} (${b.reviewCount} reviews)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPill("${b.products.size} Products", ElevatedCardHigh, TextPrimary)
                                        StatusPill("${b.showroomUnits.size} Vehicles", ElevatedCardHigh, TextPrimary)
                                        StatusPill("${b.serviceMenu.size} Services", ElevatedCardHigh, TextPrimary)
                                        if (unreplied > 0) {
                                            StatusPill("$unreplied Unreplied", RideAmberDim, RideAmber)
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onManageCatalog(b.id) },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("manage_catalog_btn_${b.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Manage Catalog", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditBusiness(b.id) },
                                            modifier = Modifier.height(48.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Business", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (state.incomingPartnerBookings.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.ReceiptLong,
                                title = "No incoming bookings or orders yet",
                                subtitle = "Real-time service slot bookings, test-ride requests, and paid store orders from riders appear here automatically."
                            )
                        }
                    } else {
                        items(state.incomingPartnerBookings, key = { "pbook_${it.id}" }) { bk ->
                            val statusColor = when (bk.status.uppercase()) {
                                "CONFIRMED" -> StatusGreen
                                "COMPLETED" -> RideOrangeBright
                                "CANCELLED" -> StatusRed
                                else -> RideAmber
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = if (bk.kind == "STORE_ORDER") "Store Order" else "Service / Test Ride",
                                            containerColor = RideOrangeDim,
                                            contentColor = RideOrangeBright,
                                            icon = if (bk.kind == "STORE_ORDER") Icons.Default.ShoppingBag else Icons.Default.Build
                                        )
                                        StatusPill(
                                            text = bk.status,
                                            containerColor = statusColor.copy(alpha = 0.16f),
                                            contentColor = statusColor
                                        )
                                    }
                                    Text(
                                        "${bk.customerName} → ${bk.partnerName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        bk.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    if (bk.dateLabel.isNotBlank() || bk.slotLabel.isNotBlank()) {
                                        IconTextRow(
                                            Icons.Default.CalendarToday,
                                            listOf(bk.dateLabel, bk.slotLabel).filter { it.isNotBlank() }.joinToString(" • ")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (bk.totalInr > 0) {
                                            Text(
                                                formatInrFull(bk.totalInr),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StatusGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (bk.paymentRef.isNotBlank()) {
                                            Text(
                                                "UPI Ref: ${bk.paymentRef}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    if (bk.notes.isNotBlank()) {
                                        Text(bk.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    if (bk.status.uppercase() !in setOf("COMPLETED", "CANCELLED")) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (bk.status.uppercase() != "CONFIRMED") {
                                                Button(
                                                    onClick = { onUpdatePartnerBookingStatus(bk.id, "CONFIRMED") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("partner_booking_confirm_${bk.id}"),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text("Confirm", maxLines = 1)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onUpdatePartnerBookingStatus(bk.id, "COMPLETED") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("partner_booking_complete_${bk.id}"),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text("Complete", maxLines = 1)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onUpdatePartnerBookingStatus(bk.id, "CANCELLED") },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("partner_booking_cancel_${bk.id}"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Cancel", color = StatusRed, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (claimableBusinesses.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.VerifiedUser,
                                title = "All listed shops are claimed",
                                subtitle = "Need to list a new Store, Showroom or Garage?",
                                actionLabel = "Register New Business",
                                onAction = onRegisterBusiness
                            )
                        }
                    } else {
                        items(claimableBusinesses, key = { it.id }) { b ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RidePhoto(b.photoUrl, b.name, Modifier.size(58.dp), RoundedCornerShape(10.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(b.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${b.type.label} • ${b.city}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${b.products.size} products • ${b.showroomUnits.size} vehicles • ${b.serviceMenu.size} services",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onClaimBusiness(b.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        modifier = Modifier.height(48.dp).testTag("claim_business_btn_${b.id}")
                                    ) {
                                        Text("Claim", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (incomingLeads.isNotEmpty()) {
                        item {
                            Text("Customer Leads for Your Businesses", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                        }
                        items(incomingLeads, key = { "lead_${it.id}" }) { inq ->
                            val customer = state.riderById(inq.riderId)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${customer?.name ?: "Rider"} → ${inq.partnerName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(inq.status, if (inq.status == "Confirmed") StatusGreenDim else RideAmberDim, if (inq.status == "Confirmed") StatusGreen else RideAmber)
                                    }
                                    Text("${inq.inquiryType} • Preferred: ${inq.preferredDate} • ${inq.createdAt}", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                    if (inq.selectedItems.isNotEmpty()) {
                                        Text("Items: ${inq.selectedItems.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                    if (inq.notes.isNotBlank()) {
                                        Text(inq.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    if (inq.status != "Completed") {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (inq.status == "Pending") {
                                                TextButton(
                                                    onClick = { onUpdateInquiryStatus(inq.id, "Responded") },
                                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                                ) {
                                                    Text("Mark Responded", color = RideOrangeBright, maxLines = 1)
                                                }
                                            }
                                            if (inq.status != "Confirmed") {
                                                Button(
                                                    onClick = { onUpdateInquiryStatus(inq.id, "Confirmed") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Confirm Slot", maxLines = 1)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onUpdateInquiryStatus(inq.id, "Completed") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Mark Completed", maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (mySentInquiries.isNotEmpty()) {
                        item {
                            Text("Quotes & Test Rides You Requested", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        items(mySentInquiries, key = { "sent_${it.id}" }) { inq ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(inq.partnerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(inq.status, StatusGreenDim, StatusGreen)
                                    }
                                    Text("${inq.inquiryType} • ${inq.preferredDate}", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                    if (inq.selectedItems.isNotEmpty()) {
                                        Text(inq.selectedItems.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (incomingLeads.isEmpty() && mySentInquiries.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.MarkEmailUnread,
                                title = "No inquiries yet",
                                subtitle = "Customer service estimates, test-ride bookings, and parts quotes appear here."
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PartnerFormScreen(
    editingPartner: GaragePlace?,
    onBack: () -> Unit,
    onSave: (
        editingId: String?,
        name: String,
        roles: List<PartnerRole>,
        primaryType: GarageType,
        tagline: String,
        city: String,
        address: String,
        phone: String,
        websiteUrl: String,
        hours: String,
        brandsText: String,
        servicesText: String,
        isOnlineStore: Boolean,
        testRidesAvailable: Boolean,
        financeAvailable: Boolean,
        photoUrl: String?,
        state: String,
        socialLinks: Map<String, String>
    ) -> Unit
) {
    var selectedRoles by remember(editingPartner) {
        mutableStateOf(editingPartner?.effectiveRoles ?: listOf(PartnerRole.STORE))
    }
    var primaryType by remember(editingPartner) {
        mutableStateOf(editingPartner?.type ?: GarageType.GEAR_STORE)
    }
    var name by remember(editingPartner) { mutableStateOf(editingPartner?.name ?: "") }
    var tagline by remember(editingPartner) { mutableStateOf(editingPartner?.tagline ?: "") }
    var city by remember(editingPartner) { mutableStateOf(editingPartner?.city ?: "Bengaluru") }
    var stateName by remember(editingPartner) {
        mutableStateOf(editingPartner?.effectiveState?.takeIf { it.isNotBlank() } ?: "Karnataka")
    }
    var address by remember(editingPartner) { mutableStateOf(editingPartner?.address ?: "") }
    var phone by remember(editingPartner) { mutableStateOf(editingPartner?.phone ?: "+91 ") }
    var websiteUrl by remember(editingPartner) { mutableStateOf(editingPartner?.websiteUrl ?: "") }
    var hours by remember(editingPartner) { mutableStateOf(editingPartner?.hours ?: "10:00 AM – 8:00 PM") }
    var brandsText by remember(editingPartner) {
        mutableStateOf(editingPartner?.brands?.joinToString(", ") ?: "")
    }
    var servicesText by remember(editingPartner) {
        mutableStateOf(editingPartner?.services?.joinToString(", ") ?: "")
    }
    var isOnlineStore by remember(editingPartner) { mutableStateOf(editingPartner?.isOnlineStore ?: true) }
    var testRides by remember(editingPartner) { mutableStateOf(editingPartner?.testRidesAvailable ?: false) }
    var finance by remember(editingPartner) { mutableStateOf(editingPartner?.financeAvailable ?: false) }
    var photoUrl by remember(editingPartner) { mutableStateOf(editingPartner?.photoUrl ?: "") }
    var socialLinks by remember(editingPartner) { mutableStateOf(editingPartner?.socialLinks.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (editingPartner == null) "Register Business" else "Edit Business",
            subtitle = "Storefront, Showroom or Workshop",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 20.dp + navBottomPad),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("1. Business Role(s) & Identity *", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PartnerRole.entries) { role ->
                        val active = role in selectedRoles
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedRoles = if (active && selectedRoles.size > 1) {
                                    selectedRoles - role
                                } else if (!active) {
                                    selectedRoles + role
                                } else selectedRoles
                                if (role == PartnerRole.SHOWROOM) primaryType = GarageType.SHOWROOM
                                if (role == PartnerRole.STORE && selectedRoles.size == 1) primaryType = GarageType.GEAR_STORE
                            },
                            leadingIcon = { Icon(role.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(role.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("partner_role_chip_${role.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                Text("Directory Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GarageType.entries) { t ->
                        FilterChip(
                            selected = primaryType == t,
                            onClick = { primaryType = t },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                }
            }

            item {
                GooglePlacesAutocompleteField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = "Business / Store / Showroom Name *",
                    placeholder = "Start typing business name (Google Places)...",
                    bias = PlaceSearchBias.SHOWROOM_OR_STORE,
                    testTag = "partner_name_input",
                    helperHint = "Selecting a Google Place auto-fills city, state, phone, address, website & Maps link",
                    onPlaceSelected = { details ->
                        if (details.name.isNotBlank()) name = details.name
                        if (details.city.isNotBlank()) city = details.city
                        if (details.state.isNotBlank()) stateName = details.state
                        if (details.phoneNumber.isNotBlank()) phone = details.phoneNumber
                        if (details.formattedAddress.isNotBlank()) address = details.formattedAddress
                        if (details.websiteUrl.isNotBlank()) websiteUrl = details.websiteUrl
                        if (details.openingHoursSummary.isNotBlank()) hours = details.openingHoursSummary
                        if (details.googleMapsUri.isNotBlank()) {
                            socialLinks = socialLinks + ("maps" to details.googleMapsUri)
                        }
                        errorMsg = null
                    }
                )
            }
            item {
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Tagline (e.g., Authorized Helmets & Fitment Bay)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Text("2. Location, Contact & Website", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
            }
            item {
                val quickCities = listOf(
                    "Bengaluru" to "Karnataka",
                    "Pune" to "Maharashtra",
                    "Mumbai" to "Maharashtra",
                    "Delhi NCR" to "Delhi NCR",
                    "Chennai" to "Tamil Nadu",
                    "Hyderabad" to "Telangana"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickCities) { (c, st) ->
                        FilterChip(
                            selected = city.equals(c, ignoreCase = true),
                            onClick = { city = c; stateName = st },
                            label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City *") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = stateName,
                        onValueChange = { stateName = it },
                        label = { Text("State *") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = "Street Address / Landmark *",
                    placeholder = "Search street / landmark via Google Places...",
                    bias = PlaceSearchBias.ADDRESS_OR_LANDMARK,
                    singleLine = false,
                    testTag = "partner_address_input",
                    onPlaceSelected = { details ->
                        val addr = details.formattedAddress.ifBlank { details.name }
                        if (addr.isNotBlank()) address = addr
                        if (details.city.isNotBlank()) city = details.city
                        if (details.state.isNotBlank()) stateName = details.state
                        if (details.googleMapsUri.isNotBlank()) {
                            socialLinks = socialLinks + ("maps" to details.googleMapsUri)
                        }
                        errorMsg = null
                    }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = websiteUrl,
                        onValueChange = { websiteUrl = it },
                        label = { Text("Website / E-Store URL") },
                        placeholder = { Text("https://...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it },
                        label = { Text("Hours") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            item {
                Text("3. Authorized Brands & Capabilities", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
            }
            item {
                val brandsHint = when {
                    PartnerRole.SHOWROOM in selectedRoles -> "e.g., Royal Enfield, Triumph, Mahindra"
                    PartnerRole.MECHANIC in selectedRoles -> "e.g., Motul, KTM, BMW, Zana"
                    else -> "e.g., AGV, Rynox, Viaterra, Maddog"
                }
                OutlinedTextField(
                    value = brandsText,
                    onValueChange = { brandsText = it },
                    label = { Text("Authorized Vehicle / Gear Brands") },
                    placeholder = { Text(brandsHint) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                val servicesHint = when {
                    PartnerRole.SHOWROOM in selectedRoles -> "e.g., Test Rides, Finance & Exchange, RTO Delivery"
                    PartnerRole.MECHANIC in selectedRoles -> "e.g., Periodic Service, Fork Rebuild, ECU Scan"
                    else -> "e.g., Helmet Sizing, Intercom Fitment, Online Dispatch"
                }
                OutlinedTextField(
                    value = servicesText,
                    onValueChange = { servicesText = it },
                    label = { Text("Top Specialties / Services") },
                    placeholder = { Text(servicesHint) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Online Ordering / Shipping", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(12.dp))
                            Switch(checked = isOnlineStore, onCheckedChange = { isOnlineStore = it })
                        }
                        if (PartnerRole.SHOWROOM in selectedRoles) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Test Rides Available", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(12.dp))
                                Switch(checked = testRides, onCheckedChange = { testRides = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Finance & Exchange Desk", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(12.dp))
                                Switch(checked = finance, onCheckedChange = { finance = it })
                            }
                        }
                    }
                }
            }

            item {
                SocialLinksEditorSection(
                    platforms = SocialPlatform.partnerPlatforms,
                    links = socialLinks,
                    onLinksChanged = { socialLinks = it },
                    title = "4. Social Profiles & Connect Buttons",
                    subtitle = "Connect Instagram, WhatsApp Business, YouTube, Facebook, Google Maps & Online Portal"
                )
            }

            item {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = RideOrangeBright)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUrl.isBlank()) "Upload Cover Photo" else "Change Cover Photo")
                }
            }

            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }

            item {
                Button(
                    onClick = {
                        if (name.isBlank() || address.isBlank()) {
                            errorMsg = "Please enter Business Name and Street Address."
                        } else {
                            onSave(
                                editingPartner?.id,
                                name,
                                selectedRoles,
                                primaryType,
                                tagline,
                                city,
                                address,
                                phone,
                                websiteUrl,
                                hours,
                                brandsText,
                                servicesText,
                                isOnlineStore,
                                testRides,
                                finance,
                                photoUrl.ifBlank { null },
                                stateName,
                                socialLinks
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_partner_business_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (editingPartner == null) "Publish Storefront" else "Save Business Details", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerManageCatalogScreen(
    partner: GaragePlace,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onEditPartner: () -> Unit,
    onOpenPublicStorefront: () -> Unit,
    onSaveProduct: (
        editingProductId: String?,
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
    ) -> Unit,
    onUpdateProductStock: (String, StockStatus) -> Unit,
    onRemoveProduct: (String) -> Unit,
    onSaveShowroomUnit: (
        editingUnitId: String?,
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
    ) -> Unit,
    onToggleUnitAvailability: (String) -> Unit,
    onRemoveShowroomUnit: (String) -> Unit,
    onSaveService: (
        editingServiceId: String?,
        category: ServicePackageCategory,
        title: String,
        description: String,
        priceFromInr: Int,
        priceToInr: Int,
        estimatedDuration: String,
        warrantyNote: String,
        supportedTypes: List<VehicleType>
    ) -> Unit,
    onRemoveService: (String) -> Unit,
    onReplyToReview: (reviewId: String, replyText: String) -> Unit
) {
    val initialTab = remember(partner.id) {
        val roles = partner.effectiveRoles
        when {
            PartnerRole.SHOWROOM in roles && PartnerRole.STORE !in roles -> 1
            (PartnerRole.MECHANIC in roles || PartnerRole.TOWING in roles) &&
                PartnerRole.STORE !in roles && PartnerRole.SHOWROOM !in roles -> 2
            else -> 0
        }
    }
    var selectedTab by remember(partner.id) { mutableIntStateOf(initialTab) }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var editingProduct by remember { mutableStateOf<PartnerProductItem?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingUnit by remember { mutableStateOf<ShowroomVehicleUnit?>(null) }
    var showUnitDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<PartnerServiceItem?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var replyingToReview by remember { mutableStateOf<GarageReview?>(null) }
    var confirmDeleteProduct by remember { mutableStateOf<PartnerProductItem?>(null) }
    var confirmDeleteUnit by remember { mutableStateOf<ShowroomVehicleUnit?>(null) }
    var confirmDeleteService by remember { mutableStateOf<PartnerServiceItem?>(null) }

    val tabs = listOf(
        "Products (${partner.products.size})",
        "Fleet (${partner.showroomUnits.size})",
        "Services (${partner.serviceMenu.size})",
        "Reviews (${partner.reviews.size})"
    )
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = partner.name,
            subtitle = "Owner Catalog & Reviews Studio",
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenPublicStorefront) {
                    Icon(Icons.Default.Visibility, contentDescription = "View Public Storefront", tint = RideOrangeBright)
                }
                IconButton(onClick = onEditPartner) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Info", tint = TextPrimary)
                }
            }
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = RideOrange,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            label,
                            color = if (selectedTab == idx) RideOrange else TextSecondary,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBottomPad),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (partner.products.isEmpty() && partner.showroomUnits.isEmpty() && partner.serviceMenu.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.TipsAndUpdates, contentDescription = null, tint = StatusGreen)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Storefront is live!", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Add your first category products, showroom vehicles, or service rate cards below so riders can discover and rate you.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
            when (selectedTab) {
                0 -> { // Products by Category
                    item {
                        Button(
                            onClick = { editingProduct = null; showProductDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_partner_product_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Product to Category Shelf", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (partner.productCategories.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryFilter == "All",
                                        onClick = { selectedCategoryFilter = "All" },
                                        label = { Text("All (${partner.products.size})") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                    )
                                }
                                items(partner.productCategories) { cat ->
                                    val count = partner.products.count { it.categoryName == cat }
                                    FilterChip(
                                        selected = selectedCategoryFilter == cat,
                                        onClick = { selectedCategoryFilter = cat },
                                        label = { Text("$cat ($count)") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                    )
                                }
                            }
                        }
                    }
                    val visibleProducts = partner.products.filter {
                        selectedCategoryFilter == "All" || it.categoryName == selectedCategoryFilter
                    }
                    if (visibleProducts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Inventory2,
                                title = "No products listed yet",
                                subtitle = "Add Helmets, Jackets, Crash Guards, Tyres, or Oils grouped by category."
                            )
                        }
                    } else {
                        items(visibleProducts, key = { it.id }) { prod ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(prod.galleryPhotos.firstOrNull().orEmpty(), prod.displayTitle, Modifier.size(56.dp), RoundedCornerShape(10.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${prod.domain.label} • ${prod.categoryName}", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                            Text(prod.displayTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(formatInrFull(prod.priceInr), style = MaterialTheme.typography.bodySmall, color = StatusGreen, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(onClick = { editingProduct = prod; showProductDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Product", tint = TextPrimary)
                                        }
                                        IconButton(onClick = { confirmDeleteProduct = prod }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Product", tint = StatusRed)
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(StockStatus.entries) { st ->
                                            FilterChip(
                                                selected = prod.stockStatus == st,
                                                onClick = { onUpdateProductStock(prod.id, st) },
                                                label = { Text(st.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = if (st == StockStatus.OUT_OF_STOCK) StatusRed else StatusGreen,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> { // Showroom Fleet
                    item {
                        Button(
                            onClick = { editingUnit = null; showUnitDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_showroom_unit_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add New or Pre-Owned Vehicle", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (partner.showroomUnits.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.TwoWheeler,
                                title = "No showroom vehicles yet",
                                subtitle = "List Brand New display models or Certified Pre-Owned inventory."
                            )
                        }
                    } else {
                        items(partner.showroomUnits, key = { it.id }) { unit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(unit.galleryPhotos.firstOrNull().orEmpty(), unit.displayName, Modifier.size(62.dp), RoundedCornerShape(10.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                StatusPill(if (unit.isUsed) "Pre-Owned" else "Brand New", if (unit.isUsed) RideAmberDim else StatusGreenDim, if (unit.isUsed) RideAmber else StatusGreen)
                                                StatusPill(unit.availabilityLabel, ElevatedCardHigh, TextPrimary)
                                            }
                                            Text("${unit.year} ${unit.displayName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(formatInrFull(unit.priceInr), style = MaterialTheme.typography.bodySmall, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onToggleUnitAvailability(unit.id) }) {
                                            Icon(Icons.Default.SwapHoriz, contentDescription = "Toggle Sold/Available", tint = RideAmber, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Toggle Status", color = RideAmber, maxLines = 1)
                                        }
                                        IconButton(onClick = { editingUnit = unit; showUnitDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Unit", tint = TextPrimary)
                                        }
                                        IconButton(onClick = { confirmDeleteUnit = unit }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Unit", tint = StatusRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> { // Services Menu
                    item {
                        Button(
                            onClick = { editingService = null; showServiceDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_partner_service_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Categorized Service Package", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (partner.serviceMenu.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Build,
                                title = "No service rate cards yet",
                                subtitle = "Add Periodic Service, Suspension, Fitment, or Detailing packages."
                            )
                        }
                    } else {
                        items(partner.serviceMenu, key = { it.id }) { svc ->
                            val priceLabel = if (svc.priceToInr > svc.priceFromInr) {
                                "${formatInrFull(svc.priceFromInr)} – ${formatInrFull(svc.priceToInr)}"
                            } else {
                                "From ${formatInrFull(svc.priceFromInr)}"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        StatusPill(svc.category.label, RideOrangeDim, RideOrangeBright, icon = svc.category.icon)
                                        Text(svc.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("$priceLabel • ${svc.estimatedDuration}", style = MaterialTheme.typography.bodySmall, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                                    }
                                    IconButton(onClick = { editingService = svc; showServiceDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Service", tint = TextPrimary)
                                    }
                                    IconButton(onClick = { confirmDeleteService = svc }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Service", tint = StatusRed)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> { // Reviews Reply Inbox
                    if (partner.reviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.RateReview,
                                title = "No customer reviews yet",
                                subtitle = "Customer ratings and verified service feedback will appear here."
                            )
                        }
                    } else {
                        items(partner.reviews, key = { it.id }) { rev ->
                            val author = state.riderById(rev.userId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(author?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                        Text("★ ${rev.rating}/5 • ${rev.date}", style = MaterialTheme.typography.labelMedium, color = RideAmber, maxLines = 1)
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (rev.ownerReply != null) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = ElevatedCardHigh) {
                                            Text(
                                                "Your Reply (${rev.ownerReply.repliedAt}): ${rev.ownerReply.text}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusGreen,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        TextButton(
                                            onClick = { replyingToReview = rev },
                                            modifier = Modifier.testTag("reply_review_btn_${rev.id}")
                                        ) {
                                            Icon(Icons.Default.Reply, contentDescription = null, modifier = Modifier.size(16.dp), tint = RideOrange)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reply as Owner", color = RideOrange)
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

    if (showProductDialog) {
        PartnerProductEditorDialog(
            editingProduct = editingProduct,
            onDismiss = { showProductDialog = false },
            onSave = { domain, cat, sub, brand, pName, price, mrp, stock, types, makes, specs, online, inStore, photo ->
                onSaveProduct(editingProduct?.id, domain, cat, sub, brand, pName, price, mrp, stock, types, makes, specs, online, inStore, photo)
                showProductDialog = false
            }
        )
    }

    if (showUnitDialog) {
        ShowroomUnitEditorDialog(
            editingUnit = editingUnit,
            onDismiss = { showUnitDialog = false },
            onSave = { vType, make, model, variant, year, used, price, odo, owners, testRide, avail, specs, hl, photo ->
                onSaveShowroomUnit(editingUnit?.id, vType, make, model, variant, year, used, price, odo, owners, testRide, avail, specs, hl, photo)
                showUnitDialog = false
            }
        )
    }

    if (showServiceDialog) {
        PartnerServiceEditorDialog(
            editingService = editingService,
            onDismiss = { showServiceDialog = false },
            onSave = { cat, title, desc, fromP, toP, dur, warr, types ->
                onSaveService(editingService?.id, cat, title, desc, fromP, toP, dur, warr, types)
                showServiceDialog = false
            }
        )
    }

    replyingToReview?.let { targetRev ->
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyingToReview = null },
            containerColor = CharcoalSurface,
            title = { Text("Reply to Customer Review", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Official Owner Response") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("owner_reply_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReplyToReview(targetRev.id, replyText)
                            replyingToReview = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    modifier = Modifier.testTag("submit_owner_reply_btn")
                ) { Text("Post Reply") }
            },
            dismissButton = { TextButton(onClick = { replyingToReview = null }) { Text("Cancel") } }
        )
    }

    confirmDeleteProduct?.let { prod ->
        AlertDialog(
            onDismissRequest = { confirmDeleteProduct = null },
            containerColor = CharcoalSurface,
            title = { Text("Remove Product?", color = TextPrimary) },
            text = { Text("Remove \"${prod.displayTitle}\" from your store catalog?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveProduct(prod.id)
                        confirmDeleteProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteProduct = null }) { Text("Keep") } }
        )
    }

    confirmDeleteUnit?.let { unit ->
        AlertDialog(
            onDismissRequest = { confirmDeleteUnit = null },
            containerColor = CharcoalSurface,
            title = { Text("Remove Vehicle?", color = TextPrimary) },
            text = { Text("Remove \"${unit.year} ${unit.displayName}\" from your showroom fleet?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveShowroomUnit(unit.id)
                        confirmDeleteUnit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteUnit = null }) { Text("Keep") } }
        )
    }

    confirmDeleteService?.let { svc ->
        AlertDialog(
            onDismissRequest = { confirmDeleteService = null },
            containerColor = CharcoalSurface,
            title = { Text("Remove Service Package?", color = TextPrimary) },
            text = { Text("Remove \"${svc.title}\" from your service rate card?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveService(svc.id)
                        confirmDeleteService = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteService = null }) { Text("Keep") } }
        )
    }
}

@Composable
private fun HubKpiStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = RideOrangeBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
