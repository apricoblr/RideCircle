package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import com.example.R
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@Composable
fun GroupsScreen(
    state: RideCircleUiState,
    onOpenGroupDetail: (String) -> Unit,
    onJoinOrRequestGroup: (String) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onCopyQr: (String) -> Unit,
    onPreviewQr: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<GroupType?>(null) }
    var selectedCity by remember { mutableStateOf("All") }
    var qrGroup by remember { mutableStateOf<Group?>(null) }
    val cities = remember(state.groups) { listOf("All") + state.groups.map { it.city }.distinct() }

    val discoverGroups = remember(state.groups, search, selectedType, selectedCity, state.currentUser.city) {
        val q = search.trim().lowercase()
        val userCity = state.currentUser.city.takeIf { it.isNotBlank() }
        val filtered = state.groups.filter { g ->
            val matchQ = q.isEmpty() || g.name.lowercase().contains(q) || g.city.lowercase().contains(q) || g.type.label.lowercase().contains(q)
            val matchType = q.isNotEmpty() || selectedType == null || g.type == selectedType
            // When the rider searches by circle name, show all matching circles irrespective of city filter.
            val matchCity = q.isNotEmpty() || selectedCity == "All" || com.example.hardware.CityGeoCatalog.isSameCity(g.city, selectedCity)
            matchQ && matchType && matchCity
        }
        if (q.isEmpty() && selectedCity == "All" && userCity != null) {
            filtered.sortedWith(
                compareBy<Group>(
                    { !com.example.hardware.CityGeoCatalog.isSameCity(it.city, userCity) },
                    { com.example.hardware.CityGeoCatalog.distanceKmToGroupCity(it.city, userCity) ?: Double.MAX_VALUE },
                    { -it.memberCount }
                )
            )
        } else {
            filtered
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = localizedString(R.string.groups_title),
            subtitle = "Joined ${state.myGroups.size} communities",
            actions = {
                TextButton(onClick = onOpenCreateGroup, modifier = Modifier.testTag("create_group_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("New Group", color = RideOrange)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = navBarBottomPadding(80.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // My Groups switcher with unread badges
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    SectionHeaderWithIcon(
                        icon = Icons.Default.Groups,
                        title = "My Groups",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.myGroups, key = { it.id }) { g ->
                            Surface(
                                modifier = Modifier
                                    .animateItem()
                                    .width(190.dp)
                                    .pressScaleClickable { onOpenGroupDetail(g.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, if (g.unreadCount > 0) RideOrange else SubtleBorder)
                            ) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                                        RidePhoto(g.coverImage, g.name, Modifier.fillMaxSize(), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                        if (g.unreadCount > 0) {
                                            Surface(
                                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                                color = RideOrange,
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    "${g.unreadCount} new",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                                        IconTextRow(g.type.icon, "${g.city} • ${g.memberCount} riders", iconTint = RideOrangeBright)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Discover Groups search + filters
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderWithIcon(Icons.Default.Explore, "Discover Groups")
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search groups or cities...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedType == null,
                                onClick = { selectedType = null },
                                leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("All Types") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                        items(GroupType.entries) { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = if (selectedType == t) null else t },
                                leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(t.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cities) { c ->
                            FilterChip(
                                selected = selectedCity == c,
                                onClick = { selectedCity = c },
                                leadingIcon = {
                                    Icon(
                                        if (c == "All") Icons.Default.Public else Icons.Default.LocationCity,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text(c) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack)
                            )
                        }
                    }
                }
            }

            if (discoverGroups.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.Groups,
                            title = "No matching groups",
                            subtitle = "Clear filters or start a new circle in your city.",
                            actionLabel = "Create Group",
                            onAction = onOpenCreateGroup
                        )
                    }
                }
            } else {
                items(discoverGroups, key = { it.id }) { g ->
                    val isMember = state.currentUserId in g.memberIds
                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .pressScaleClickable { onOpenGroupDetail(g.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RidePhoto(g.coverImage, g.name, Modifier.size(64.dp), RoundedCornerShape(12.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            g.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(g.privacy.icon, contentDescription = g.privacy.label, tint = if (g.privacy == GroupPrivacy.PRIVATE) RideAmber else TextMuted, modifier = Modifier.size(14.dp))
                                    }
                                    IconTextRow(g.type.icon, "${g.city} • ${g.type.label} • ${g.memberCount} members", iconTint = RideOrangeBright)
                                    val clubMerchList = state.merchByGroup(g.id)
                                    if (clubMerchList.isNotEmpty()) {
                                        val freeCount = clubMerchList.count { it.availability != MerchAvailability.FOR_SALE }
                                        IconTextRow(
                                            Icons.Default.ShoppingBag,
                                            "${clubMerchList.size} merch items" + if (freeCount > 0) " • $freeCount giveaway/freebie" else "",
                                            iconTint = StatusGreen,
                                            textColor = StatusGreen
                                        )
                                    }
                                    Text(g.description, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = { qrGroup = g },
                                    modifier = Modifier.size(48.dp).testTag("group_qr_btn_${g.id}")
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = "Group QR", tint = RideOrangeBright)
                                }
                            }
                            val btnText = when {
                                isMember -> "Joined"
                                g.privacy == GroupPrivacy.PRIVATE && g.isRequestedByMe -> "Requested"
                                g.privacy == GroupPrivacy.PRIVATE -> "Request"
                                else -> "Join"
                            }
                            val joinBg by animateColorAsState(
                                targetValue = if (isMember) ElevatedCardHigh else RideOrange,
                                animationSpec = tween(220),
                                label = "join_bg_${g.id}"
                            )
                            val joinFg by animateColorAsState(
                                targetValue = if (isMember) StatusGreen else Color.White,
                                animationSpec = tween(200),
                                label = "join_fg_${g.id}"
                            )
                            Button(
                                onClick = { onJoinOrRequestGroup(g.id) },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = joinBg,
                                    contentColor = joinFg
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                AnimatedContent(
                                    targetState = btnText,
                                    transitionSpec = RideMotion.innerTabContentTransform(),
                                    label = "join_label_${g.id}"
                                ) { labelText ->
                                    Text(labelText, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    qrGroup?.let { group ->
        EntityQrDialog(
            title = group.name,
            subtitle = "${group.city} • ${group.type.label} • ${group.memberCount} members",
            badgeLabel = "CLUB / GROUP QR",
            qrPayload = "ridecircle://group/${group.id}",
            onCopyCode = onCopyQr,
            onScanPreview = onPreviewQr,
            onDismiss = { qrGroup = null }
        )
    }
}

@Composable
fun GroupDetailScreen(
    group: Group,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onClearUnread: () -> Unit,
    onJoinOrLeave: () -> Unit,
    onApproveRequest: (String, Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onEditGroup: () -> Unit,
    onOpenRide: (String) -> Unit,
    onOpenRider: (String) -> Unit,
    onShareInvite: () -> Unit,
    onPreviewQr: (String) -> Unit,
    onBuyOrClaimMerch: (merchId: String, size: String, qty: Int, fulfillment: String, paymentRef: String) -> Unit = { _, _, _, _, _ -> },
    onCreateMerch: (
        name: String, category: MerchCategory, availability: MerchAvailability,
        priceInr: Int, sizesText: String, stockLeft: Int, description: String, eligibilityNote: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onCreatePoll: (question: String, options: List<String>) -> Unit = { _, _ -> },
    onVotePoll: (pollId: String, optionId: String) -> Unit = { _, _ -> },
    onAssignRole: (memberId: String, role: GroupRole) -> Unit = { _, _ -> }
) {
    LaunchedEffect(group.id) { onClearUnread() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Feed" to Icons.Default.DynamicFeed,
        "Rides" to Icons.Default.Route,
        "Merch" to Icons.Default.ShoppingBag,
        "Members" to Icons.Default.Group,
        "Chat" to Icons.Default.Chat,
        "About" to Icons.Default.Info
    )
    var showInviteDialog by remember { mutableStateOf(false) }
    var showDropMerchDialog by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var roleTargetRider by remember { mutableStateOf<Rider?>(null) }
    var checkoutMerch by remember { mutableStateOf<ClubMerchItem?>(null) }
    var merchCategoryFilter by remember { mutableStateOf<MerchCategory?>(null) }
    var merchOnlyFree by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }

    val isMember = state.currentUserId in group.memberIds
    val isAdmin = state.currentUserId in group.adminIds
    val groupPosts = remember(state.posts, state.riders, state.settings.privateGarage, group.id) {
        state.posts.filter { it.groupId == group.id && state.isPostVisibleInFeed(it) }
    }
    val groupRides = remember(state.rides, group.id) { state.rides.filter { it.groupId == group.id } }
    val groupMerch = remember(state.clubMerch, group.id, merchCategoryFilter, merchOnlyFree) {
        state.clubMerch.filter { m ->
            m.groupId == group.id &&
                (merchCategoryFilter == null || m.category == merchCategoryFilter) &&
                (!merchOnlyFree || m.availability != MerchAvailability.FOR_SALE)
        }
    }
    val groupOrders = remember(state.merchOrders, group.id) { state.merchOrders.filter { it.groupId == group.id } }
    val chatMessages = state.groupChats[group.id].orEmpty()

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = group.name,
            subtitle = "${group.city} • ${group.memberCount} members • ${group.privacy.label}",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showInviteDialog = true }) {
                    Icon(Icons.Default.QrCode2, contentDescription = "Invite QR", tint = RideOrangeBright)
                }
                if (isAdmin) {
                    IconButton(onClick = onEditGroup) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Group", tint = TextPrimary)
                    }
                }
            }
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = RideOrange,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, (label, tabIcon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(tabIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary)
                            Text(
                                label,
                                color = if (selectedTab == idx) RideOrange else TextSecondary,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> { // Feed + Polls
                    item {
                        RidePhoto(group.coverImage, group.name, Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(16.dp))
                    }
                    if (group.socialLinks.isNotEmpty()) {
                        item {
                            SocialLinksButtonRow(
                                socialLinks = group.socialLinks,
                                title = "Club Socials & Community",
                                compact = true
                            )
                        }
                    }
                    val groupPolls = state.pollsForGroup(group.id)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(Icons.Default.Poll, "Club Polls (${groupPolls.size})", RideOrangeBright)
                            if (isMember) {
                                TextButton(onClick = { showCreatePollDialog = true }, modifier = Modifier.testTag("group_new_poll_btn")) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("New Poll", color = RideOrange)
                                }
                            }
                        }
                    }
                    items(groupPolls, key = { it.id }) { poll ->
                        val totalVotes = poll.options.sumOf { it.voterIds.size }.coerceAtLeast(1)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(poll.question, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${poll.options.sumOf { it.voterIds.size }} votes • ${poll.closesLabel}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                poll.options.forEach { opt ->
                                    val voted = state.currentUserId in opt.voterIds
                                    val frac = opt.voterIds.size.toFloat() / totalVotes.toFloat()
                                    val pct = (frac * 100).toInt()
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().clickable { onVotePoll(poll.id, opt.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (voted) RideOrangeDim else CharcoalSurface,
                                        border = BorderStroke(1.dp, if (voted) RideOrange else SubtleBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(opt.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                                Spacer(Modifier.width(8.dp))
                                                Text("$pct% (${opt.voterIds.size})", style = MaterialTheme.typography.labelSmall, color = if (voted) RideOrangeBright else TextSecondary)
                                            }
                                            AnimatedProgressBar(
                                                targetProgress = frac,
                                                color = if (voted) RideOrange else StatusBlue,
                                                trackColor = ElevatedCardHigh,
                                                height = 5.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (groupPosts.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.DynamicFeed, "No group posts yet", "Share an update from your next ride!")
                        }
                    } else {
                        items(groupPosts, key = { it.id }) { p ->
                            val author = state.riderById(p.userId)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AvatarBadge(author?.avatarInitials ?: "R", author?.avatarUrl, size = 34.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(author?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(p.createdAt, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    Text(p.caption, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    RidePhoto(p.imageUrl, p.caption, Modifier.fillMaxWidth().height(160.dp))
                                }
                            }
                        }
                    }
                }
                1 -> { // Rides
                    if (groupRides.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.Route, "No rides scheduled", "Check back soon or plan a run for ${group.name}.")
                        }
                    } else {
                        items(groupRides, key = { it.id }) { r ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenRide(r.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${r.dateLabel} • ${r.distanceKm} km", style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(r.status.label)
                                }
                            }
                        }
                    }
                }
                2 -> { // Merch & Giveaways
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCardHigh,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${group.name} Franchise", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "Official tees, hats, keychains, giveaways & member freebies",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isAdmin) {
                                    TextButton(onClick = { showDropMerchDialog = true }, modifier = Modifier.testTag("add_club_merch_btn")) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Drop", color = RideOrange)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = merchCategoryFilter == null && !merchOnlyFree,
                                    onClick = { merchCategoryFilter = null; merchOnlyFree = false },
                                    label = { Text("All") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                                )
                            }
                            item {
                                FilterChip(
                                    selected = merchOnlyFree,
                                    onClick = { merchOnlyFree = !merchOnlyFree },
                                    leadingIcon = { Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Freebies & Giveaways") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StatusGreen, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                                )
                            }
                            items(MerchCategory.entries) { cat ->
                                FilterChip(
                                    selected = merchCategoryFilter == cat,
                                    onClick = { merchCategoryFilter = if (merchCategoryFilter == cat) null else cat },
                                    leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                                )
                            }
                        }
                    }
                    if (groupMerch.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.ShoppingBag,
                                title = "No merch in this filter",
                                subtitle = "Clear filters or drop new club hats, tees, keychains, or freebies."
                            )
                        }
                    } else {
                        items(groupMerch, key = { it.id }) { m ->
                            ClubMerchCard(
                                item = m,
                                onActionClick = { checkoutMerch = m }
                            )
                        }
                    }
                    if (groupOrders.isNotEmpty()) {
                        item {
                            SectionHeaderWithIcon(Icons.Default.ReceiptLong, "Your Orders & Claims (${groupOrders.size})", StatusGreen)
                        }
                        items(groupOrders, key = { it.id }) { ord ->
                            MerchOrderRowCard(order = ord, clubName = group.name)
                        }
                    }
                }
                3 -> { // Members & Join Requests
                    if (isAdmin && group.pendingRequestRiderIds.isNotEmpty()) {
                        item {
                            Text("Pending Join Requests (${group.pendingRequestRiderIds.size})", style = MaterialTheme.typography.titleSmall, color = RideAmber)
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                group.pendingRequestRiderIds.forEach { reqId ->
                                    val r = state.riderById(reqId)
                                    if (r != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ElevatedCardHigh,
                                            border = BorderStroke(1.dp, RideAmber.copy(alpha = 0.4f))
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                AvatarBadge(r.avatarInitials, r.avatarUrl, size = 38.dp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(r.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                    Text(r.vehicleSummary, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                                IconButton(onClick = { onApproveRequest(r.id, true) }) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = "Approve", tint = StatusGreen)
                                                }
                                                IconButton(onClick = { onApproveRequest(r.id, false) }) {
                                                    Icon(Icons.Default.Cancel, contentDescription = "Decline", tint = StatusRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Members (${group.memberIds.size} shown of ${group.memberCount})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    items(group.memberIds) { mid ->
                        val r = state.riderById(mid)
                        if (r != null) {
                            val role = when (mid) {
                                in group.adminIds -> GroupRole.ADMIN
                                in group.roadCaptainIds -> GroupRole.ROAD_CAPTAIN
                                in group.sweeperIds -> GroupRole.SWEEPER
                                else -> GroupRole.MEMBER
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenRider(r.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(r.avatarInitials, r.avatarUrl, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(r.vehicleSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        modifier = if (isAdmin && r.id != state.currentUserId) {
                                            Modifier.clickable { roleTargetRider = r }
                                        } else Modifier,
                                        color = Color.Transparent
                                    ) {
                                        StatusPill(
                                            if (isAdmin && r.id != state.currentUserId) "${role.label} ▾" else role.label,
                                            containerColor = if (role == GroupRole.MEMBER) ElevatedCardHigh else RideOrangeDim,
                                            contentColor = if (role == GroupRole.MEMBER) TextSecondary else RideOrangeBright,
                                            icon = role.icon
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> { // Group Chat
                    items(chatMessages, key = { it.id }) { msg ->
                        val sender = state.riderById(msg.senderId)
                        val isMe = msg.senderId == state.currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (isMe) RideOrangeDim else ElevatedCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (isMe) RideOrange.copy(alpha = 0.4f) else SubtleBorder),
                                modifier = Modifier.widthIn(max = 290.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "${sender?.name ?: "Member"} • ${msg.timestamp}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMe) RideOrangeBright else TextMuted
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                placeholder = { Text("Send message to ${group.name}...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    }
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(RideOrange).testTag("group_chat_send_btn")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                            }
                        }
                    }
                }
                else -> { // About
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderWithIcon(group.type.icon, "About ${group.name}", RideOrangeBright)
                                Text(group.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                if (group.socialLinks.isNotEmpty()) {
                                    HorizontalDivider(color = SubtleBorder)
                                    SocialLinksButtonRow(
                                        socialLinks = group.socialLinks,
                                        title = "Club Socials & Community"
                                    )
                                }
                                HorizontalDivider(color = SubtleBorder)
                                SectionHeaderWithIcon(Icons.Default.Gavel, "Club Rules", RideOrangeBright)
                                group.rules.forEachIndexed { i, rule ->
                                    IconTextRow(Icons.Default.CheckCircleOutline, "${i + 1}. $rule", iconTint = StatusGreen, textColor = TextPrimary)
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onJoinOrLeave,
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isMember) ElevatedCardHigh else RideOrange),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(if (isMember) Icons.Default.ExitToApp else Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isMember) "Leave Group" else if (group.privacy == GroupPrivacy.PRIVATE) "Request to Join" else "Join Group")
                            }
                            OutlinedButton(
                                onClick = { showInviteDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Invite QR")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInviteDialog) {
        EntityQrDialog(
            title = group.name,
            subtitle = "${group.city} • ${group.type.label} • ${group.privacy.label}",
            badgeLabel = "CLUB INVITE QR",
            qrPayload = "ridecircle://group/${group.id}",
            onCopyCode = { onShareInvite() },
            onScanPreview = onPreviewQr,
            onDismiss = { showInviteDialog = false }
        )
    }

    checkoutMerch?.let { item ->
        MerchCheckoutDialog(
            item = item,
            clubName = group.name,
            userCity = state.currentUser.city,
            onDismiss = { checkoutMerch = null },
            onConfirm = { size, qty, fulfillment, paymentRef ->
                onBuyOrClaimMerch(item.id, size, qty, fulfillment, paymentRef)
                checkoutMerch = null
            }
        )
    }

    if (showDropMerchDialog) {
        DropClubMerchDialog(
            clubName = group.name,
            onDismiss = { showDropMerchDialog = false },
            onSubmit = { name, cat, av, price, sizes, stock, desc, note ->
                onCreateMerch(name, cat, av, price, sizes, stock, desc, note)
                showDropMerchDialog = false
            }
        )
    }

    if (showCreatePollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePollDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Create Club Poll", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question *") }, singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1 *") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2 *") }, singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
                        if (question.isNotBlank() && opts.size >= 2) {
                            onCreatePoll(question.trim(), opts)
                            showCreatePollDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Post Poll") }
            },
            dismissButton = { TextButton(onClick = { showCreatePollDialog = false }) { Text("Cancel") } }
        )
    }

    roleTargetRider?.let { member ->
        AlertDialog(
            onDismissRequest = { roleTargetRider = null },
            containerColor = CharcoalSurface,
            title = { Text("Assign Role: ${member.name}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupRole.entries.forEach { role ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onAssignRole(member.id, role)
                                roleTargetRider = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(role.icon, contentDescription = null, tint = RideOrangeBright)
                                Text(role.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { roleTargetRider = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupFormScreen(
    editingGroup: Group?,
    onBack: () -> Unit,
    onSave: (
        name: String,
        city: String,
        type: GroupType,
        privacy: GroupPrivacy,
        description: String,
        rulesText: String,
        socialLinks: Map<String, String>
    ) -> Unit
) {
    var name by remember { mutableStateOf(editingGroup?.name ?: "") }
    var city by remember { mutableStateOf(editingGroup?.city ?: "Bengaluru") }
    var type by remember { mutableStateOf(editingGroup?.type ?: GroupType.BIKE) }
    var privacy by remember { mutableStateOf(editingGroup?.privacy ?: GroupPrivacy.PUBLIC) }
    var description by remember { mutableStateOf(editingGroup?.description ?: "") }
    var rulesText by remember { mutableStateOf(editingGroup?.rules?.joinToString("\n") ?: "Full protective gear mandatory.\nRide in staggered formation.") }
    var socialLinks by remember { mutableStateOf(editingGroup?.socialLinks.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (editingGroup == null) "Create Group" else "Edit Group",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Group Name *") },
                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, tint = RideOrangeBright) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = city,
                    onValueChange = { city = it },
                    label = "City / Hub",
                    placeholder = "Search city or riding hub via Google Places...",
                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                    testTag = "group_city_input",
                    onPlaceSelected = { details ->
                        city = details.city.ifBlank { details.name }
                    }
                )
            }
            item {
                SectionHeaderWithIcon(Icons.Default.Category, "Type", TextPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GroupType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item {
                SectionHeaderWithIcon(Icons.Default.PrivacyTip, "Privacy", TextPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GroupPrivacy.entries.forEach { p ->
                        FilterChip(
                            selected = privacy == p,
                            onClick = { privacy = p },
                            leadingIcon = { Icon(p.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { rulesText = it },
                    label = { Text("Club Rules (one per line)") },
                    leadingIcon = { Icon(Icons.Default.Gavel, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                SocialLinksEditorSection(
                    platforms = SocialPlatform.groupPlatforms,
                    links = socialLinks,
                    onLinksChanged = { socialLinks = it },
                    title = "Club Social Profiles & Community Links",
                    subtitle = "Connect Instagram, WhatsApp Community, Strava Club, YouTube, Telegram or Website"
                )
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }
            item {
                Button(
                    onClick = {
                        if (name.trim().length < 3) {
                            errorMsg = "Group name must be at least 3 characters."
                        } else {
                            onSave(name, city, type, privacy, description, rulesText, socialLinks)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (editingGroup == null) "Create Circle" else "Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
