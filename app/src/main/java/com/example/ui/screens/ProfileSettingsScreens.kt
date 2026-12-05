package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.*
import com.example.hardware.NativeIntents
import com.example.hardware.RideNotificationHelper
import com.example.store.CloudSyncStatus
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.AppLocalization
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    rider: Rider,
    state: RideCircleUiState,
    isCurrentUser: Boolean,
    onBack: (() -> Unit)?,
    onFollowToggle: () -> Unit,
    onMessageRider: (String) -> Unit = {},
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVehicle: (String) -> Unit,
    onOpenAddVehicle: () -> Unit = {},
    onOpenGear: () -> Unit,
    onOpenAddGear: () -> Unit = {},
    onEditGear: (String) -> Unit = {},
    onDeleteGear: (String) -> Unit = {},
    onOpenGearDetail: (String) -> Unit = {},
    onOpenAccessories: () -> Unit = {},
    onOpenGroup: (String) -> Unit,
    onOpenTravelogue: (String) -> Unit,
    onOpenAchievements: () -> Unit,
    onReportAndBlock: (reason: String, block: Boolean) -> Unit,
    onCopyQr: (String) -> Unit,
    onPreviewQr: (String) -> Unit,
    onOpenBusinessHub: () -> Unit = {},
    onOpenSafetyIce: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenBookingsCart: () -> Unit = {},
    onOpenSavedHub: () -> Unit = {},
    onOpenDirectMessages: () -> Unit = {},
    onOpenAiStudio: () -> Unit = {},
    onSaveSocialLinks: (Map<String, String>) -> Unit = {},
    onSaveBio: (String) -> Unit = {},
    onUploadAvatar: (Uri, (String) -> Unit) -> Unit = { uri, cb -> cb(uri.toString()) },
    onUpdateAvatar: (String) -> Unit = {},
    onOpenPost: (FeedPost) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Posts" to Icons.Default.DynamicFeed,
        "Travelogues" to Icons.Default.AutoStories,
        "Garage" to Icons.Default.TwoWheeler,
        "Gear" to Icons.Default.Shield,
        "Groups" to Icons.Default.Groups,
        "Achievements" to Icons.Default.EmojiEvents
    )
    var showReportDialog by remember { mutableStateOf(false) }
    var showRiderQrDialog by remember { mutableStateOf(false) }
    var showSocialLinksDialog by remember { mutableStateOf(false) }
    var showEditBioDialog by remember { mutableStateOf(false) }
    var qrVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var gearToDelete by remember { mutableStateOf<GearItem?>(null) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingAvatar = true
            onUploadAvatar(uri) { savedUrl ->
                onUpdateAvatar(savedUrl)
                isUploadingAvatar = false
            }
        }
    }

    val riderPosts = remember(state.posts, state.riders, state.settings.privateGarage, rider.id) {
        state.posts.filter { it.userId == rider.id && state.isPostVisibleInFeed(it) }
    }
    val riderTravelogues = remember(state.travelogues, rider.id, isCurrentUser) {
        state.travelogues.filter { it.userId == rider.id && (isCurrentUser || !it.isDraft) }
    }
    val riderVehicles = remember(state.vehicles, rider.id) { state.vehicles.filter { it.ownerId == rider.id } }
    val riderGear = remember(state.gear, rider.id) { state.gear.filter { it.ownerId == rider.id } }
    val riderGroups = remember(state.groups, rider.id) { state.groups.filter { rider.id in it.memberIds } }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (isCurrentUser) localizedString(R.string.profile_title) else rider.name,
            subtitle = "${rider.city} • ${rider.riderStyle}",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showRiderQrDialog = true },
                    modifier = Modifier.testTag("profile_qr_btn")
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = "Rider QR Pass", tint = RideOrangeBright)
                }
                if (isCurrentUser) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_btn")) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextPrimary)
                    }
                } else {
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Default.Flag, contentDescription = "Report or Block", tint = StatusRed)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (isCurrentUser) navBarBottomPadding(80.dp) else navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Header
            item {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AvatarBadge(
                                initials = rider.avatarInitials,
                                avatarUrl = rider.avatarUrl,
                                size = 72.dp,
                                highlightRing = true,
                                onClick = if (isCurrentUser && !isUploadingAvatar) {
                                    { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                } else null
                            )
                            if (isCurrentUser) {
                                Surface(
                                    onClick = {
                                        if (!isUploadingAvatar) {
                                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    },
                                    shape = CircleShape,
                                    color = RideOrange,
                                    border = BorderStroke(2.dp, AsphaltBlack),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("profile_change_avatar_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isUploadingAvatar) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.PhotoCamera,
                                                contentDescription = "Change profile photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rider.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            val vehicleSubtitle = rider.vehicleSummary.ifBlank {
                                if (isCurrentUser) "No vehicle added yet" else "RideCircle Rider"
                            }
                            IconTextRow(
                                Icons.Default.TwoWheeler,
                                vehicleSubtitle,
                                iconTint = if (rider.vehicleSummary.isBlank()) TextMuted else RideOrangeBright,
                                textColor = if (rider.vehicleSummary.isBlank()) TextMuted else RideOrangeBright
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("${rider.followersCount} Followers", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                Text("${rider.followingCount} Following", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                        }
                    }

                    if (isCurrentUser) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "About Me",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = { showEditBioDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("edit_bio_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit bio",
                                        tint = RideOrangeBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (rider.bio.isBlank()) "Add Bio" else "Edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RideOrangeBright
                                    )
                                }
                            }
                            Surface(
                                onClick = { showEditBioDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_bio_card")
                            ) {
                                Text(
                                    text = rider.bio.ifBlank { "Tap to add a short bio about your riding style, bikes & favourite trails..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (rider.bio.isBlank()) TextMuted else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    } else if (rider.bio.isNotBlank()) {
                        Text(rider.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }

                    if (isCurrentUser) {
                        SocialLinksButtonRow(
                            socialLinks = rider.socialLinks,
                            title = "Social Profiles",
                            onEditClick = { showSocialLinksDialog = true },
                            emptyActionLabel = "Connect Social Profiles"
                        )
                    } else if (rider.showSocialLinks && rider.socialLinks.isNotEmpty()) {
                        SocialLinksButtonRow(
                            socialLinks = rider.socialLinks,
                            title = "Social Profiles"
                        )
                    }

                    // Stats row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ProfileStat(rider.totalKm, label = "Total km", modifier = Modifier.weight(1f))
                            ProfileStat(rider.ridesCount, label = "Rides", modifier = Modifier.weight(1f))
                            ProfileStat(rider.statesCovered, label = "States", modifier = Modifier.weight(1f))
                            ProfileStat(rider.currentStreakWeeks, suffix = "w", label = "Streak", modifier = Modifier.weight(1f))
                        }
                    }

                    if (isCurrentUser) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onEditProfile,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("edit_profile_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = ElevatedCardHigh, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = onOpenAchievements,
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.MilitaryTech, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Achievements", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        val ownedCount = state.businessesOwnedBy(rider.id).size
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScaleClickable(onClick = onOpenBusinessHub)
                                .testTag("profile_business_hub_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(RideOrangeDim),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = RideOrange, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Manage My Business Hub", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        if (ownedCount > 0) "$ownedCount Storefront${if (ownedCount > 1) "s" else ""} • Products, Services & Reviews"
                                        else "Register your Gear Store, Showroom or Mechanic",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RideOrange)
                            }
                        }

                        // v2.0 Rider Tools Grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ProfileQuickToolChip("ICE Safety", Icons.Default.HealthAndSafety, StatusRed, onOpenSafetyIce, Modifier.weight(1f).testTag("profile_ice_btn"))
                                ProfileQuickToolChip("Cost Analytics", Icons.Default.Analytics, RideAmber, onOpenAnalytics, Modifier.weight(1f).testTag("profile_analytics_btn"))
                                ProfileQuickToolChip("AI Co-Pilot", Icons.Default.AutoAwesome, RideOrangeBright, onOpenAiStudio, Modifier.weight(1f).testTag("profile_ai_btn"))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ProfileQuickToolChip("Bookings & Cart", Icons.Default.ShoppingCart, StatusGreen, onOpenBookingsCart, Modifier.weight(1f).testTag("profile_cart_btn"))
                                ProfileQuickToolChip("Saved Hub", Icons.Default.Bookmark, RideAmber, onOpenSavedHub, Modifier.weight(1f).testTag("profile_saved_btn"))
                                ProfileQuickToolChip("Messages (${state.unreadDmCount})", Icons.Default.Forum, StatusBlue, onOpenDirectMessages, Modifier.weight(1f).testTag("profile_dm_btn"))
                            }
                        }
                    } else {
                        val followBg by animateColorAsState(
                            targetValue = if (rider.isFollowed) ElevatedCardHigh else RideOrange,
                            animationSpec = tween(220),
                            label = "follow_btn_bg"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onFollowToggle,
                                modifier = Modifier.weight(1.2f).height(48.dp).testTag("follow_rider_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = followBg),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                AnimatedContent(
                                    targetState = rider.isFollowed,
                                    transitionSpec = RideMotion.innerTabContentTransform(),
                                    label = "follow_btn_label"
                                ) { followed ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(if (followed) Icons.Default.PersonRemove else Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (followed) "Following" else "Follow", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { onMessageRider(rider.id) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("message_rider_btn"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RideOrange)
                            ) {
                                Icon(Icons.Default.Forum, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Message", color = RideOrangeBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 6 Tabs
            item {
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
            }

            when (selectedTab) {
                0 -> { // Posts
                    if (riderPosts.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateView(Icons.Default.DynamicFeed, "No posts yet", "Road updates shared by ${rider.name} appear here.")
                            }
                        }
                    } else {
                        items(riderPosts, key = { it.id }) { p ->
                            val isClickablePost = isGearFeedPost(p) || p.linkedRoute != null || p.travelogueId != null
                            val pillLabel = when {
                                p.travelogueId != null -> "Read Travelogue"
                                else -> effectiveFeedPostLinkedLabel(p)
                            }
                            Surface(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .then(
                                        if (isClickablePost) {
                                            Modifier.pressScaleClickable { onOpenPost(p) }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${p.location} • ${p.createdAt}", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                    Text(p.caption, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    RidePhoto(p.imageUrl, p.caption, Modifier.fillMaxWidth().height(160.dp))
                                    if (!pillLabel.isNullOrBlank()) {
                                        StatusPill(
                                            text = pillLabel,
                                            containerColor = RideOrangeDim,
                                            contentColor = RideOrangeBright,
                                            icon = if (isGearFeedPost(p)) Icons.Default.Shield else Icons.Default.OpenInNew
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> { // Travelogues
                    if (riderTravelogues.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateView(Icons.Default.AutoStories, "No travelogues yet", "Published multi-day road stories appear here.")
                            }
                        }
                    } else {
                        items(riderTravelogues, key = { it.id }) { t ->
                            Surface(
                                modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp).pressScaleClickable { onOpenTravelogue(t.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RidePhoto(t.coverImage, t.title, Modifier.size(64.dp), RoundedCornerShape(10.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (t.isDraft) StatusPill("DRAFT", RideAmberDim, RideAmber)
                                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("${t.days.size} Days • ${t.totalKm} km", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> { // Garage
                    if (!isCurrentUser && rider.privateGarage) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateView(Icons.Default.Lock, "Private Garage", "${rider.name} keeps their garage private.")
                            }
                        }
                    } else {
                        if (isCurrentUser) {
                            item {
                                GarageVaultShortcutCards(
                                    gearCount = riderGear.size,
                                    accessories = riderVehicles.flatMap { it.effectiveAccessories },
                                    upgradedMachinesCount = riderVehicles.count { it.effectiveAccessories.isNotEmpty() },
                                    onOpenGear = onOpenGear,
                                    onOpenAccessories = onOpenAccessories,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeaderWithIcon(
                                        Icons.Default.TwoWheeler,
                                        "Vehicles (${riderVehicles.size})",
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = onOpenAddVehicle,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("profile_add_vehicle_btn"),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = RideOrangeDim,
                                            contentColor = RideOrangeBright
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Vehicle", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        } else if (riderVehicles.isNotEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionHeaderWithIcon(Icons.Default.TwoWheeler, "Vehicles (${riderVehicles.size})")
                                }
                            }
                        }
                        if (riderVehicles.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    if (isCurrentUser) {
                                        EmptyStateView(
                                            icon = Icons.Default.TwoWheeler,
                                            title = "No vehicles yet",
                                            subtitle = "Add your motorcycle or bicycle with showroom details, service logs, and accessories.",
                                            actionLabel = "Add Vehicle",
                                            onAction = onOpenAddVehicle
                                        )
                                    } else {
                                        Surface(shape = RoundedCornerShape(14.dp), color = ElevatedCard) {
                                            Text(
                                                "Machines: ${rider.vehicleSummary}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(riderVehicles, key = { it.id }) { v ->
                                GarageVehicleCard(
                                    vehicle = v,
                                    onClick = { onOpenVehicle(v.id) },
                                    onOpenQr = { qrVehicle = v },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp)
                                        .testTag("profile_vehicle_${v.id}")
                                )
                            }
                        }
                    }
                }
                3 -> { // Gear
                    if (isCurrentUser) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeaderWithIcon(
                                    Icons.Default.Shield,
                                    "Gear (${riderGear.size})",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_gear_count_header")
                                )
                                Spacer(Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = onOpenAddGear,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("profile_add_gear_btn"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = RideOrangeDim,
                                        contentColor = RideOrangeBright
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Gear", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else if (riderGear.isNotEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                SectionHeaderWithIcon(Icons.Default.Shield, "Gear (${riderGear.size})")
                            }
                        }
                    }

                    if (riderGear.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                if (isCurrentUser) {
                                    EmptyStateView(
                                        icon = Icons.Default.Shield,
                                        title = "No riding gear yet",
                                        subtitle = "Track helmets, jackets, gloves, boots, intercoms, and safety expiry dates.",
                                        actionLabel = "Add Gear",
                                        onAction = onOpenAddGear
                                    )
                                } else {
                                    EmptyStateView(
                                        Icons.Default.Shield,
                                        "No public gear list",
                                        "Riding gear vault is only shown for your profile."
                                    )
                                }
                            }
                        }
                    } else {
                        items(riderGear, key = { it.id }) { g ->
                            val itemSpec = state.gearTaxonomy.specForId(g.effectiveCategoryId)
                            val itemCatIcon = gearCategoryIconForKey(itemSpec.iconKey, g.category)
                            Surface(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .pressScaleClickable { onOpenGearDetail(g.id) }
                                    .testTag("profile_gear_${g.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(
                                            url = g.galleryPhotos.firstOrNull().orEmpty(),
                                            contentDescription = g.name,
                                            modifier = Modifier.size(56.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                StatusPill(g.effectiveCategoryLabel, RideOrangeDim, RideOrangeBright, itemCatIcon)
                                                if (g.galleryPhotos.size > 1) {
                                                    StatusPill("${g.galleryPhotos.size} photos", ElevatedCardHigh, TextSecondary, Icons.Default.PhotoLibrary)
                                                }
                                            }
                                            Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${g.brand} • ${g.size} • ${g.condition}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Default.ChevronRight, contentDescription = "View Gear Details", tint = TextMuted)
                                    }
                                    if (isCurrentUser) {
                                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.65f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = { onEditGear(g.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("profile_gear_edit_${g.id}"),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = RideOrangeDim,
                                                    contentColor = RideOrangeBright
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit ${g.name}", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Edit", fontWeight = FontWeight.SemiBold)
                                            }
                                            OutlinedButton(
                                                onClick = { gearToDelete = g },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("profile_gear_delete_${g.id}"),
                                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = StatusRedDim.copy(alpha = 0.25f),
                                                    contentColor = StatusRed
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${g.name}", modifier = Modifier.size(16.dp))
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
                4 -> { // Groups
                    items(riderGroups, key = { it.id }) { g ->
                        Surface(
                            modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp).pressScaleClickable { onOpenGroup(g.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RidePhoto(g.coverImage, g.name, Modifier.size(48.dp), RoundedCornerShape(10.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${g.city} • ${g.memberCount} members", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
                else -> { // Achievements
                    items(state.badges.filter { it.isUnlocked }, key = { it.id }) { b ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(onClick = onOpenAchievements),
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RideAmber, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(b.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRiderQrDialog) {
        val socialSummary = if (rider.showSocialLinks && rider.socialLinks.isNotEmpty()) {
            val labels = SocialPlatform.entries.mapNotNull { p ->
                val url = rider.socialLinks[p.key] ?: return@mapNotNull null
                SocialLinkUtils.displayLabel(p, url)
            }.take(3).joinToString(" • ")
            if (labels.isNotBlank()) "\nSocials: $labels" else ""
        } else ""
        EntityQrDialog(
            title = rider.name,
            subtitle = "${rider.city} • ${rider.riderStyle} • ${rider.vehicleSummary}$socialSummary",
            badgeLabel = "RIDER PASS QR",
            qrPayload = "ridecircle://rider/${rider.id}",
            onCopyCode = onCopyQr,
            onScanPreview = onPreviewQr,
            onDismiss = { showRiderQrDialog = false }
        )
    }

    if (showSocialLinksDialog && isCurrentUser) {
        SocialLinksEditorDialog(
            platforms = SocialPlatform.riderPlatforms,
            initialLinks = rider.socialLinks,
            title = "Connect Social Profiles",
            onDismiss = { showSocialLinksDialog = false },
            onSave = { updated ->
                onSaveSocialLinks(updated)
                showSocialLinksDialog = false
            }
        )
    }

    if (showEditBioDialog && isCurrentUser) {
        var draftBio by remember(rider.bio) { mutableStateOf(rider.bio) }
        AlertDialog(
            onDismissRequest = { showEditBioDialog = false },
            containerColor = CharcoalSurface,
            title = {
                Text("Edit Rider Bio", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftBio,
                        onValueChange = { if (it.length <= 500) draftBio = it },
                        label = { Text("About You") },
                        placeholder = { Text("Share your riding style, bikes & favourite trails...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${draftBio.length} / 500", color = TextMuted)
                                if (draftBio.isNotBlank()) {
                                    Text(
                                        text = "Clear",
                                        color = RideOrangeBright,
                                        modifier = Modifier
                                            .clickable { draftBio = "" }
                                            .padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_bio_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBio(draftBio)
                        showEditBioDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    modifier = Modifier.testTag("save_bio_dialog_btn")
                ) {
                    Text("Save Bio", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBioDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    qrVehicle?.let { v ->
        EntityQrDialog(
            title = v.name,
            subtitle = "${v.year} ${v.make} ${v.model} • ${v.registrationNo}",
            badgeLabel = "VEHICLE GARAGE QR",
            qrPayload = "ridecircle://vehicle/${v.id}",
            onCopyCode = onCopyQr,
            onScanPreview = onPreviewQr,
            onDismiss = { qrVehicle = null }
        )
    }

    gearToDelete?.let { targetGear ->
        AlertDialog(
            onDismissRequest = { gearToDelete = null },
            containerColor = CharcoalSurface,
            title = { Text("Delete ${targetGear.name}?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes ${targetGear.brand} ${targetGear.name} from your Riding Gear Vault and Firestore.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGear(targetGear.id)
                        gearToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("profile_gear_delete_confirm_btn")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { gearToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Spam or Unsafe Riding") }
        var blockToo by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Report ${rider.name}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spam or Unsafe Riding", "Harassment", "Fake Listing").forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { reason = r },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = reason == r, onClick = { reason = r })
                            Text(r, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = blockToo, onCheckedChange = { blockToo = it })
                        Text("Also block this rider", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportAndBlock(reason, blockToo)
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileStat(
    value: Int,
    label: String,
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedCounterText(
            targetValue = value,
            suffix = suffix,
            style = MaterialTheme.typography.titleMedium,
            color = RideOrangeBright,
            fontWeight = FontWeight.Bold
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProfileQuickToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 52.dp).pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun EditProfileScreen(
    rider: Rider,
    onBack: () -> Unit,
    onSave: (
        name: String, city: String, bio: String, bloodGroup: String,
        emergencyContact: String, hideLiveLocation: Boolean, privateGarage: Boolean,
        socialLinks: Map<String, String>, showSocialLinks: Boolean
    ) -> Unit,
    onUploadAvatar: (Uri, (String) -> Unit) -> Unit = { uri, cb -> cb(uri.toString()) },
    onUpdateAvatar: (String) -> Unit = {}
) {
    var name by remember { mutableStateOf(rider.name) }
    var city by remember { mutableStateOf(rider.city) }
    var bio by remember { mutableStateOf(rider.bio) }
    var bloodGroup by remember { mutableStateOf(rider.bloodGroup) }
    var emergencyContact by remember { mutableStateOf(rider.emergencyContact) }
    var hideLiveLocation by remember { mutableStateOf(rider.hideLiveLocation) }
    var publicGarageVisibility by remember { mutableStateOf(!rider.privateGarage) }
    var socialLinks by remember { mutableStateOf(rider.socialLinks) }
    var showSocialLinks by remember { mutableStateOf(rider.showSocialLinks) }
    var avatarUrl by remember(rider.avatarUrl) { mutableStateOf(rider.avatarUrl) }
    var isUploadingAvatar by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingAvatar = true
            onUploadAvatar(uri) { savedUrl ->
                avatarUrl = savedUrl
                onUpdateAvatar(savedUrl)
                isUploadingAvatar = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(localizedString(R.string.edit_profile_title), onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AvatarBadge(rider.avatarInitials, avatarUrl, size = 64.dp, highlightRing = true)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Profile Photo", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isUploadingAvatar,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp).testTag("edit_profile_change_avatar_btn")
                            ) {
                                if (isUploadingAvatar) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = RideOrange, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Updating...")
                                } else {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Change Photo")
                                }
                            }
                        }
                    }
                }
            }
            item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = RideOrangeBright) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp)) }
            item {
                GooglePlacesAutocompleteField(
                    value = city,
                    onValueChange = { city = it },
                    label = "Home City",
                    placeholder = "Search city via Google Places...",
                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                    testTag = "edit_profile_city_input",
                    onPlaceSelected = { details ->
                        city = details.city.ifBlank { details.name }
                    }
                )
            }
            item {
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 500) bio = it },
                    label = { Text("Rider Bio") },
                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                    supportingText = { Text("${bio.length} / 500", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio_input"),
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood Group") }, leadingIcon = { Icon(Icons.Default.Bloodtype, contentDescription = null, tint = StatusRed) }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = { Text("Emergency Contact") }, leadingIcon = { Icon(Icons.Default.ContactEmergency, contentDescription = null, tint = RideOrangeBright) }, modifier = Modifier.weight(2f), singleLine = true, shape = RoundedCornerShape(14.dp))
                }
            }
            item {
                SocialLinksEditorSection(
                    platforms = SocialPlatform.riderPlatforms,
                    links = socialLinks,
                    onLinksChanged = { socialLinks = it },
                    title = "Connected Social Profiles",
                    subtitle = "Add Instagram, Strava, YouTube, WhatsApp, X, Facebook or Website"
                )
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Security, "Privacy Controls", RideOrangeBright)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOff, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Hide Live Location", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text("Pause GPS dot sharing during group rides", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(checked = hideLiveLocation, onCheckedChange = { hideLiveLocation = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (publicGarageVisibility) Icons.Default.Public else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (publicGarageVisibility) RideOrangeBright else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(localizedString(R.string.settings_private_garage), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text(
                                        text = if (publicGarageVisibility) {
                                            "Garage, Accessory & Gear posts are visible in feeds"
                                        } else {
                                            "Hidden — Garage, Accessory & Gear posts are hidden from everyone"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = publicGarageVisibility,
                                onCheckedChange = { publicGarageVisibility = it },
                                modifier = Modifier.testTag("edit_profile_public_garage_switch")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Show Social Links Publicly", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text("Display connect buttons on your profile & marketplace listings", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(checked = showSocialLinks, onCheckedChange = { showSocialLinks = it })
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        onSave(name, city, bio, bloodGroup, emergencyContact, hideLiveLocation, !publicGarageVisibility, socialLinks, showSocialLinks)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_profile_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(localizedString(R.string.save_profile_btn), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onUnblockUser: (String) -> Unit,
    onShowToast: (String) -> Unit,
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSaveSocialLinks: (Map<String, String>) -> Unit = {},
    onToggleDemoData: (Boolean) -> Unit = {},
    onScheduleRemindersNow: (Boolean) -> Unit = {},
    onExportMyDataJson: () -> String = { "{}" },
    onDeleteAccount: () -> Unit = {},
    onOpenAdminApiVault: () -> Unit = {}
) {
    val s = state.settings
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showSocialLinksDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = localizedString(R.string.settings_title),
            subtitle = localizedString(R.string.settings_subtitle),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val (syncLabel, syncBg, syncFg, syncIcon) = when (state.cloudSyncStatus) {
                    CloudSyncStatus.SYNCED -> Quadruple(
                        localizedString(R.string.account_sync_status_synced),
                        StatusGreen.copy(alpha = 0.16f),
                        StatusGreen,
                        Icons.Default.CloudDone
                    )
                    CloudSyncStatus.SYNCING -> Quadruple(
                        localizedString(R.string.account_sync_status_syncing),
                        RideAmberDim,
                        RideAmber,
                        Icons.Default.CloudSync
                    )
                    CloudSyncStatus.ERROR, CloudSyncStatus.LOCAL_ONLY -> Quadruple(
                        localizedString(R.string.account_sync_status_offline),
                        StatusRed.copy(alpha = 0.16f),
                        StatusRed,
                        Icons.Default.CloudOff
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(
                                Icons.Default.ManageAccounts,
                                localizedString(R.string.account_section_title),
                                RideOrangeBright,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(syncLabel, syncBg, syncFg, syncIcon)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AvatarBadge(state.currentUser.avatarInitials, state.currentUser.avatarUrl, size = 48.dp, highlightRing = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(state.currentUser.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    state.authEmail?.takeIf { it.isNotBlank() } ?: localizedString(R.string.account_signed_in_as),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    localizedString(R.string.account_backed_up_photos, state.backedUpMediaCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RideOrangeBright
                                )
                            }
                        }
                        if (!state.cloudSyncError.isNullOrBlank()) {
                            Text(
                                text = state.cloudSyncError,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusRed
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sync_now_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(localizedString(R.string.account_sync_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sign_out_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null, tint = StatusRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(localizedString(R.string.action_sign_out), color = StatusRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (state.isSuperAdmin) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, StatusBlue.copy(alpha = 0.5f))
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
                                    Icons.Default.AdminPanelSettings,
                                    "RideCircle Admin — API Keys & Usage",
                                    StatusBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill("Super Admin", StatusBlueDim, StatusBlue, Icons.Default.Key)
                            }
                            Text(
                                "Manage all API keys centrally in Firestore (/apiKeys), toggle kill-switches & quotas, and track real-time call volume & estimated costs across Rider & Admin apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "${state.adminApiKeys.size} keys stored",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RideOrangeBright,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("•", color = TextMuted)
                                Text(
                                    "${state.adminApiUsageLogs.size} tracked calls",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = onOpenAdminApiVault,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_admin_api_vault_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusBlue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open API Keys Vault & Usage Tracker", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Palette, localizedString(R.string.settings_appearance_title), RideOrangeBright)
                        Text(localizedString(R.string.settings_appearance_desc), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        RideCircleThemePreset.entries.forEach { preset ->
                            val palette = paletteFor(preset)
                            val isSelected = s.themePreset == preset
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateSettings { it.copy(themePreset = preset) }
                                        onShowToast("Theme: ${preset.displayName}")
                                    }
                                    .testTag("theme_option_${preset.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) RideOrangeDim else ElevatedCardHigh,
                                border = BorderStroke(1.dp, if (isSelected) RideOrange else SubtleBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Palette preview swatches
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(palette.asphaltBlack)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(palette.rideOrange)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(palette.rideAmber)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                preset.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            StatusPill(
                                                if (preset.isDark) "Dark" else "Light",
                                                containerColor = if (isSelected) RideOrange else ElevatedCard,
                                                contentColor = if (isSelected) Color.White else TextSecondary,
                                                icon = if (preset.isDark) Icons.Default.DarkMode else Icons.Default.LightMode
                                            )
                                        }
                                        Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    if (isSelected) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Active Theme", tint = RideOrange)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val context = LocalContext.current
                val notifLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        val nextRem = state.reminderBanners.firstOrNull()?.title ?: "Upcoming garage maintenance & ride schedule"
                        RideNotificationHelper.postNotification(
                            context = context,
                            notificationId = 2026,
                            channelId = RideNotificationHelper.CHANNEL_REMINDERS,
                            title = "RideCircle Garage & Ride Reminder",
                            body = nextRem
                        )
                        onShowToast("System reminder notification sent!")
                    } else {
                        onShowToast("Notification permission denied")
                    }
                }
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionHeaderWithIcon(Icons.Default.NotificationsActive, localizedString(R.string.settings_notifications_title), RideOrangeBright)
                        SettingSwitchRow(Icons.Default.Route, localizedString(R.string.settings_notif_rides), s.pushRides) { v -> onUpdateSettings { it.copy(pushRides = v) } }
                        SettingSwitchRow(Icons.Default.Chat, localizedString(R.string.settings_notif_chat), s.pushGroupChat) { v -> onUpdateSettings { it.copy(pushGroupChat = v) } }
                        SettingSwitchRow(Icons.Default.WarningAmber, localizedString(R.string.settings_notif_reminders), s.pushReminders) { v -> onUpdateSettings { it.copy(pushReminders = v) } }
                        SettingSwitchRow(Icons.Default.Storefront, localizedString(R.string.settings_notif_marketplace), s.pushMarketplace) { v -> onUpdateSettings { it.copy(pushMarketplace = v) } }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                if (RideNotificationHelper.hasNotificationPermission(context)) {
                                    onScheduleRemindersNow(true)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onScheduleRemindersNow(true)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_test_notif_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync & Test Expiry Reminders (${state.reminderBanners.size})")
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Security, localizedString(R.string.settings_privacy_title), RideOrangeBright)
                        SettingSwitchRow(Icons.Default.LocationOff, localizedString(R.string.settings_hide_live_location), s.hideLiveLocation) { v -> onUpdateSettings { it.copy(hideLiveLocation = v) } }
                        SettingSwitchRow(
                            icon = if (!s.privateGarage) Icons.Default.Public else Icons.Default.Lock,
                            title = localizedString(R.string.settings_private_garage),
                            checked = !s.privateGarage,
                            subtitle = if (!s.privateGarage) {
                                "Garage, Accessory & Gear posts are visible to everyone"
                            } else {
                                "OFF — Garage, Accessory & Gear posts are hidden from everyone"
                            },
                            testTag = "settings_public_garage_switch"
                        ) { isPublic -> onUpdateSettings { it.copy(privateGarage = !isPublic) } }
                        SettingSwitchRow(Icons.Default.Share, "Show Social Links on Public Profile", s.showSocialLinks) { v -> onUpdateSettings { it.copy(showSocialLinks = v) } }
                        SettingSwitchRow(Icons.Default.AutoAwesome, "Show Community Sample Data", s.showDemoData) { v -> onToggleDemoData(v) }
                        OutlinedButton(
                            onClick = { showSocialLinksDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_manage_socials_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddLink, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val linkedCount = state.currentUser.socialLinks.size
                            Text(if (linkedCount > 0) "Manage Connected Social Profiles ($linkedCount)" else "Connect Social Profiles")
                        }
                    }
                }
            }

            item {
                val appContext = LocalContext.current
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Translate, localizedString(R.string.settings_language_title), RideOrangeBright)
                        Text(localizedString(R.string.settings_language_desc), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        AppLocalization.supportedLanguages.forEach { langOption ->
                            val isSelected = s.language.equals(langOption.settingsName, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        AppLocalization.saveLanguage(appContext, langOption.settingsName)
                                        onUpdateSettings { it.copy(language = langOption.settingsName) }
                                        onShowToast("Language: ${langOption.nativeLabel}")
                                    }
                                    .testTag("language_option_${langOption.localeTag}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        AppLocalization.saveLanguage(appContext, langOption.settingsName)
                                        onUpdateSettings { it.copy(language = langOption.settingsName) }
                                        onShowToast("Language: ${langOption.nativeLabel}")
                                    }
                                )
                                Text(langOption.nativeLabel, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Block, localizedString(R.string.settings_blocked_title, s.blockedUserIds.size), StatusRed)
                        if (s.blockedUserIds.isEmpty()) {
                            Text(localizedString(R.string.settings_no_blocked), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            s.blockedUserIds.forEach { bid ->
                                val r = state.riderById(bid)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(r?.name ?: bid, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(onClick = { onUnblockUser(bid) }) { Text(localizedString(R.string.settings_unblock), color = RideOrangeBright, maxLines = 1) }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val appContext = LocalContext.current
                val appVersionLabel = remember(appContext) {
                    runCatching {
                        val pkgInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
                        val vName = pkgInfo.versionName ?: BuildConfig.VERSION_NAME
                        val vCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
                        "v$vName (Build $vCode)"
                    }.getOrElse {
                        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                    }
                }
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Info, localizedString(R.string.settings_app_info_title), RideOrangeBright)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(localizedString(R.string.settings_version), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                appVersionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(localizedString(R.string.settings_build_type), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.width(12.dp))
                            Text(BuildConfig.BUILD_TYPE.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(localizedString(R.string.settings_app_id), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                BuildConfig.APPLICATION_ID,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                val context = LocalContext.current
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Policy, "Privacy, Legal & Data Control", RideOrangeBright)
                        OutlinedButton(
                            onClick = { showPrivacyPolicyDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_privacy_policy_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Privacy Policy & Terms of Service")
                        }
                        OutlinedButton(
                            onClick = {
                                val json = onExportMyDataJson()
                                NativeIntents.shareTextExport(
                                    context = context,
                                    title = "RideCircle Data Export (${state.currentUser.name})",
                                    jsonContent = json
                                )
                                onShowToast("Prepared JSON export of your profile, garage & gear")
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_export_data_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export My Data (JSON)")
                        }
                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))
                        OutlinedButton(
                            onClick = { showDeleteAccountDialog = true },
                            enabled = !state.isDeletingAccount,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_delete_account_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.7f))
                        ) {
                            if (state.isDeletingAccount) {
                                CircularProgressIndicator(color = StatusRed, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Deleting Account...", color = StatusRed)
                            } else {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Delete Account & Cloud Data", color = StatusRed)
                            }
                        }
                    }
                }
            }

            item {
                SupportDeveloperCard(onShowMessage = onShowToast)
            }
        }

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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("settings_bottom_version"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RideCircle",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    val appContext = LocalContext.current
                    val footerVersionLabel = remember(appContext) {
                        runCatching {
                            val pkgInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
                            val vName = pkgInfo.versionName ?: BuildConfig.VERSION_NAME
                            val vCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
                            "v$vName (Build $vCode)"
                        }.getOrElse {
                            "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                        }
                    }
                    Text(
                        text = footerVersionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = RideOrangeBright,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = CharcoalSurface,
            title = { Text(localizedString(R.string.account_sign_out_confirm_title), color = TextPrimary) },
            text = { Text(localizedString(R.string.account_sign_out_confirm_body), color = TextSecondary, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text(localizedString(R.string.action_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(localizedString(R.string.action_cancel))
                }
            }
        )
    }

    if (showSocialLinksDialog) {
        SocialLinksEditorDialog(
            platforms = SocialPlatform.riderPlatforms,
            initialLinks = state.currentUser.socialLinks,
            title = "Connected Social Profiles",
            onDismiss = { showSocialLinksDialog = false },
            onSave = { updated ->
                onSaveSocialLinks(updated)
                showSocialLinksDialog = false
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Privacy Policy & Terms", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "1. Authentication & Cloud Sync\nRideCircle uses Google Sign-In and Firebase Firestore to store your profile, garage, riding gear, documents, and community posts securely under your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "2. Location & Live Pack Rides\nGPS location is only accessed when you start Live Ride tracking or request nearby weather/cities. You can pause live pack sharing anytime via 'Hide Live Location'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "3. Photos & Storage\nRideCircle uses Android's zero-permission Photo Picker. We never scan your device gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "4. Payments & External Links\nUPI payments open your installed UPI app directly (upi://pay). RideCircle does not store card numbers, PINs, or bank credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "5. Data Export & Permanent Deletion\nYou can export your personal data as JSON or permanently delete your account and cloud records directly from Settings at any time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyPolicyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Close") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Delete Account Permanently?", color = StatusRed, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes your RideCircle profile, public rider card, vehicles, gear vault, documents, bookings, orders, and cloud backups. This action cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = { confirmText = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("delete_account_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    enabled = confirmText.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("delete_account_confirm_btn")
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    testTag: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
