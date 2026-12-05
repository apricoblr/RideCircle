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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.firebase.AdminAnnouncement
import com.example.firebase.AdminBackendContract
import com.example.hardware.NativeIntents
import com.example.navigation.Routes
import com.example.store.CloudSyncStatus
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    state: RideCircleUiState,
    onSelectGroupFilter: (String?) -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onEditPostCaption: (String, String) -> Unit = { _, _ -> },
    onDeletePost: (String) -> Unit = {},
    onDeleteComment: (String, String) -> Unit = { _, _ -> },
    onSharePost: (FeedPost) -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onOpenTravelogue: (String) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenDirectMessages: () -> Unit = {},
    onOpenAiStudio: () -> Unit = {},
    onOpenSavedHub: () -> Unit = {},
    onOpenSafetyIce: () -> Unit = {},
    onOpenReminderTarget: (String) -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenLinkedRoute: (String) -> Unit,
    onDismissAnnouncement: (String) -> Unit = {},
    onRetrySync: () -> Unit = {}
) {
    val context = LocalContext.current
    var activeCommentPost by remember { mutableStateOf<FeedPost?>(null) }
    var editingPost by remember { mutableStateOf<FeedPost?>(null) }
    val filteredPosts = remember(
        state.posts,
        state.riders,
        state.selectedHomeGroupId,
        state.settings.blockedUserIds,
        state.settings.privateGarage
    ) {
        state.posts.filter { p ->
            p.userId !in state.settings.blockedUserIds &&
                state.isPostVisibleInFeed(p) &&
                (state.selectedHomeGroupId == null || p.groupId == state.selectedHomeGroupId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        // Custom Header
        Surface(color = CharcoalSurface) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(RideOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.TwoWheeler,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RideCircle",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${localizedString(R.string.home_subtitle)} • ${state.currentUser.city}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onOpenQrScanner,
                        modifier = Modifier.testTag("home_qr_scanner_btn")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = RideOrangeBright)
                    }
                    IconButton(
                        onClick = onOpenDirectMessages,
                        modifier = Modifier.testTag("home_dm_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadDmCount > 0) {
                                    Badge(containerColor = RideOrange) {
                                        Text("${state.unreadDmCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = "Direct Messages", tint = TextPrimary)
                        }
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_btn")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationsCount > 0) {
                                    Badge(containerColor = RideOrange) {
                                        Text("${state.unreadNotificationsCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                        }
                    }
                }
                HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
            }
        }

        val visibleAnnouncements = remember(
            state.activeAnnouncements,
            state.dismissedAnnouncementIds,
            state.currentUser.city
        ) {
            val riderCity = state.currentUser.city.trim()
            state.activeAnnouncements.filter { ann ->
                ann.isActive &&
                    ann.id !in state.dismissedAnnouncementIds &&
                    (ann.targetCity.isBlank() ||
                        ann.targetCity.equals("All", ignoreCase = true) ||
                        ann.targetCity.equals(riderCity, ignoreCase = true))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Offline / Cloud Sync Retry Banner
            if (state.cloudSyncStatus == CloudSyncStatus.ERROR) {
                item(key = "cloud_sync_error_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("home_sync_error_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = RideAmberDim,
                        border = BorderStroke(1.dp, RideAmber.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CloudOff, contentDescription = "Offline sync", tint = RideAmber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Offline / Cloud Sync Paused",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.cloudSyncError ?: "Changes are saved locally and will sync when reconnected.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = onRetrySync,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(40.dp).testTag("home_retry_sync_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Admin Account Moderation Notice (only shown if Warned / Suspended / Banned)
            if (state.accountStatus != AdminBackendContract.ACCOUNT_ACTIVE) {
                item(key = "account_moderation_notice") {
                    val errorColor = MaterialTheme.colorScheme.error
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("account_moderation_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = errorColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.GppMaybe,
                                contentDescription = "Account notice",
                                tint = errorColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Account Status: ${state.accountStatus}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (state.moderationNote.isNotBlank()) {
                                    Text(
                                        text = state.moderationNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Admin Broadcast Announcements
            if (visibleAnnouncements.isNotEmpty()) {
                items(visibleAnnouncements, key = { "ann_${it.id}" }) { ann ->
                    val accent = when (ann.severity.uppercase()) {
                        "ALERT" -> MaterialTheme.colorScheme.error
                        "ADVISORY" -> RideOrangeBright
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("admin_announcement_${ann.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (ann.severity.equals("ALERT", true)) Icons.Default.Campaign else Icons.Default.NotificationsActive,
                                contentDescription = "RideCircle announcement",
                                tint = accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ann.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = ann.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDismissAnnouncement(ann.id) },
                                modifier = Modifier.testTag("dismiss_announcement_${ann.id}")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss announcement",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Reminder Banners based on dates in mock data
            if (state.reminderBanners.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.reminderBanners.take(2).forEach { rem ->
                            ReminderBanner(
                                item = rem,
                                onClick = { onOpenReminderTarget(rem.targetTab) }
                            )
                        }
                    }
                }
            }

            // Group filter chips row
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val allSelected = state.selectedHomeGroupId == null
                        FilterChip(
                            selected = allSelected,
                            onClick = { onSelectGroupFilter(null) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Apps,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (allSelected) Color.White else RideOrangeBright
                                )
                            },
                            label = { Text("All Circles") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    items(state.groups, key = { it.id }) { g ->
                        val selected = state.selectedHomeGroupId == g.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGroupFilter(if (selected) null else g.id) },
                            leadingIcon = {
                                Icon(
                                    g.type.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selected) Color.White else RideOrangeBright
                                )
                            },
                            label = { Text(g.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            // Quick Explore & Feature Strip
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        QuickStripPill(
                            title = "Explore Hub",
                            subtitle = "Events • Market",
                            icon = Icons.Default.Explore,
                            accent = RideOrange,
                            onClick = onOpenExplore,
                            modifier = Modifier.testTag("home_explore_btn")
                        )
                    }
                    item {
                        QuickStripPill(
                            title = "AI Co-Pilot",
                            subtitle = "Routes & Tech",
                            icon = Icons.Default.AutoAwesome,
                            accent = RideOrangeBright,
                            onClick = onOpenAiStudio,
                            modifier = Modifier.testTag("home_ai_studio_btn")
                        )
                    }
                    item {
                        QuickStripPill(
                            title = "ICE Safety",
                            subtitle = "SOS & Crash",
                            icon = Icons.Default.HealthAndSafety,
                            accent = StatusRed,
                            onClick = onOpenSafetyIce,
                            modifier = Modifier.testTag("home_safety_ice_btn")
                        )
                    }
                    item {
                        QuickStripPill(
                            title = "Saved Hub",
                            subtitle = "Bookmarks",
                            icon = Icons.Default.Bookmark,
                            accent = RideAmber,
                            onClick = onOpenSavedHub,
                            modifier = Modifier.testTag("home_saved_hub_btn")
                        )
                    }
                }
            }

            if (state.isLoadingFeed) {
                items(3) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SkeletonCard()
                    }
                }
            } else if (filteredPosts.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateView(
                            icon = Icons.Default.DynamicFeed,
                            title = "No posts in this circle yet",
                            subtitle = "Be the first rider to share a road update or photo.",
                            actionLabel = "Create Post",
                            onAction = onOpenCreatePost
                        )
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    val author = state.riderById(post.userId)
                    val group = post.groupId?.let { state.groupById(it) }
                    val linkedTravelogue = post.travelogueId?.let { state.travelogueById(it) }

                    FeedPostCard(
                        post = post,
                        author = author,
                        group = group,
                        linkedTravelogue = linkedTravelogue,
                        isOwnPost = post.userId == state.currentUserId,
                        onAuthorClick = { author?.let { onOpenRiderProfile(it.id) } },
                        onLike = { onToggleLike(post.id) },
                        onComment = { activeCommentPost = post },
                        onSave = { onToggleSave(post.id) },
                        onShare = {
                            NativeIntents.shareText(
                                context,
                                "RideCircle Post — ${post.location}",
                                "${author?.name ?: "Rider"} at ${post.location}:\n${post.caption}\n\nShared via RideCircle"
                            )
                            onSharePost(post)
                        },
                        onEditCaption = { editingPost = post },
                        onDeletePost = { onDeletePost(post.id) },
                        onOpenTravelogue = { linkedTravelogue?.let { onOpenTravelogue(it.id) } },
                        onOpenLinkedRoute = {
                            when {
                                isGearFeedPost(post) -> onOpenLinkedRoute(Routes.gearPostDetail(post.id))
                                !post.linkedRoute.isNullOrBlank() -> onOpenLinkedRoute(post.linkedRoute)
                                isAccessoryFeedPost(post) -> onOpenLinkedRoute(Routes.accessoryPostDetail(post.id))
                                isVehicleFeedPost(post) -> onOpenLinkedRoute(Routes.vehiclePostDetail(post.id))
                            }
                        },
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    // Comments Bottom Sheet
    val currentPostForSheet = activeCommentPost?.let { p -> state.posts.find { it.id == p.id } ?: p }
    if (currentPostForSheet != null) {
        var commentInput by remember(currentPostForSheet.id) { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { activeCommentPost = null },
            containerColor = CharcoalSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Forum, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(20.dp))
                    Text(
                        "Comments (${currentPostForSheet.comments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (currentPostForSheet.comments.isEmpty()) {
                    Text(
                        "No comments yet. Drop the first note!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        currentPostForSheet.comments.forEach { c ->
                            val cUser = state.riderById(c.userId)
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
                                        .background(ElevatedCard)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            cUser?.name ?: "Rider",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(c.timestamp, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        if (c.userId == state.currentUserId) {
                                            IconButton(
                                                onClick = { onDeleteComment(currentPostForSheet.id, c.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete comment", tint = StatusRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(c.text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("Add a comment...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentInput.isNotBlank()) {
                                onAddComment(currentPostForSheet.id, commentInput)
                                commentInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RideOrange)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }

    editingPost?.let { ep ->
        var newCaption by remember(ep.id) { mutableStateOf(ep.caption) }
        AlertDialog(
            onDismissRequest = { editingPost = null },
            containerColor = CharcoalSurface,
            title = { Text("Edit Post Caption", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newCaption,
                    onValueChange = { newCaption = it },
                    label = { Text("Caption") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCaption.isNotBlank()) {
                            onEditPostCaption(ep.id, newCaption)
                            editingPost = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingPost = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuickStripPill(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.pressScaleClickable(onClick = onClick),
        color = ElevatedCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun FeedPostCard(
    post: FeedPost,
    author: Rider?,
    group: Group?,
    linkedTravelogue: Travelogue?,
    isOwnPost: Boolean = false,
    onAuthorClick: () -> Unit,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onEditCaption: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onOpenTravelogue: () -> Unit,
    onOpenLinkedRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AvatarBadge(
                    initials = author?.avatarInitials ?: "RC",
                    avatarUrl = author?.avatarUrl,
                    size = 42.dp,
                    highlightRing = linkedTravelogue != null,
                    onClick = onAuthorClick
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick)
                ) {
                    Text(
                        text = author?.name ?: "Rider",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${post.location} • ${post.createdAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (group != null) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = group.name,
                        containerColor = RideOrangeDim,
                        contentColor = RideOrangeBright,
                        icon = group.type.icon,
                        modifier = Modifier.widthIn(max = 132.dp)
                    )
                }
                if (isOwnPost) {
                    IconButton(onClick = onEditCaption, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Post", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDeletePost, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Post", tint = StatusRed, modifier = Modifier.size(18.dp))
                    }
                }
            }

            var captionExpanded by remember(post.id) { mutableStateOf(false) }
            var heartBurstTrigger by remember(post.id) { mutableIntStateOf(0) }
            val isGearPost = remember(post.id, post.linkedRoute, post.caption) { isGearFeedPost(post) }
            val isAccessoryPost = remember(post.id, post.linkedRoute, post.caption) { isAccessoryFeedPost(post) }
            val isVehiclePost = remember(post.id, post.linkedRoute, post.caption) { isVehicleFeedPost(post) }
            val isShowcasePost = isGearPost || isAccessoryPost || isVehiclePost
            val resolvedLinkedLabel = remember(post.id, post.linkedRoute, post.linkedLabel, post.caption) {
                effectiveFeedPostLinkedLabel(post) ?: when {
                    isAccessoryPost -> "View Accessory Details"
                    isVehiclePost -> "View Vehicle Details"
                    else -> null
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = post.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = if (captionExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .clickable {
                        if (isShowcasePost) onOpenLinkedRoute() else captionExpanded = !captionExpanded
                    }
            )
            Spacer(Modifier.height(10.dp))

            val hasLink = linkedTravelogue != null || isShowcasePost || (post.linkedRoute != null && resolvedLinkedLabel != null)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .pointerInput(post.id, post.isLiked, hasLink, isShowcasePost) {
                        detectTapGestures(
                            onDoubleTap = {
                                heartBurstTrigger++
                                if (!post.isLiked) onLike()
                            },
                            onTap = {
                                if (hasLink) {
                                    if (linkedTravelogue != null) onOpenTravelogue()
                                    else if (isShowcasePost || post.linkedRoute != null) onOpenLinkedRoute()
                                }
                            }
                        )
                    }
            ) {
                RidePhoto(
                    url = post.imageUrl,
                    contentDescription = post.caption,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(14.dp)
                )
                HeartBurstOverlay(
                    burstTrigger = heartBurstTrigger,
                    modifier = Modifier.fillMaxSize()
                )
                if (linkedTravelogue != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        color = AsphaltBlack.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, tint = RideOrange, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Read Travelogue • ${linkedTravelogue.days.size} Days • ${linkedTravelogue.totalKm} km",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if ((isShowcasePost || post.linkedRoute != null) && resolvedLinkedLabel != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clickable { onOpenLinkedRoute() }
                            .testTag("feed_post_link_badge_${post.id}"),
                        color = AsphaltBlack.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isGearPost -> Icons.Default.Shield
                                    isAccessoryPost -> Icons.Default.Build
                                    isVehiclePost -> Icons.Default.TwoWheeler
                                    post.linkedRoute?.startsWith("event_detail/", ignoreCase = true) == true -> Icons.Default.EmojiEvents
                                    else -> Icons.Default.OpenInNew
                                },
                                contentDescription = null,
                                tint = RideOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = resolvedLinkedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SpringToggleIconButton(
                        checked = post.isLiked,
                        onClick = onLike,
                        checkedIcon = Icons.Default.Favorite,
                        uncheckedIcon = Icons.Outlined.FavoriteBorder,
                        checkedTint = RideOrange,
                        uncheckedTint = TextSecondary,
                        contentDescription = "Like"
                    )
                    AnimatedContent(
                        targetState = post.likesCount,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInVertically { it / 2 } + fadeIn(tween(160))) togetherWith
                                    (slideOutVertically { -it / 2 } + fadeOut(tween(120)))
                            } else {
                                (slideInVertically { -it / 2 } + fadeIn(tween(160))) togetherWith
                                    (slideOutVertically { it / 2 } + fadeOut(tween(120)))
                            }
                        },
                        label = "like_count_anim"
                    ) { count ->
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (post.isLiked) RideOrangeBright else TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onComment, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = TextSecondary
                        )
                    }
                    Text("${post.comments.size}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Row {
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = TextSecondary)
                    }
                    SpringToggleIconButton(
                        checked = post.isSaved,
                        onClick = onSave,
                        checkedIcon = Icons.Default.Bookmark,
                        uncheckedIcon = Icons.Outlined.BookmarkBorder,
                        checkedTint = RideAmber,
                        uncheckedTint = TextSecondary,
                        contentDescription = "Save"
                    )
                }
            }
        }
    }
}

@Composable
fun CreatePostScreen(
    groups: List<Group>,
    onBack: () -> Unit,
    onSubmit: (caption: String, location: String, groupId: String?, imageSeed: String) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) }
) {
    val photoPresets = listOf(
        "Dawn Twisties" to "post_dawn_twisties",
        "Gravel & MTB Loop" to "post_bicycle_trail",
        "Track Apex" to "post_track_apex",
        "Coffee Pitstop" to "post_coffee_pit",
        "Mountain Pass" to "post_mountain_pass",
        "Garage Wrench" to "post_garage_wrench",
        "Riding Gear" to "post_gear_helmet"
    )
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Nandi Hills, Bengaluru") }
    var selectedGroupId by remember { mutableStateOf<String?>(groups.firstOrNull()?.id) }
    var selectedSeed by remember { mutableStateOf(photoPresets.first().second) }
    var uploadedPhotoUrl by remember { mutableStateOf<String?>(null) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingPhoto = true
            onUploadPhoto(uri, "post", "") { savedUrl ->
                uploadedPhotoUrl = savedUrl
                isUploadingPhoto = false
            }
        }
    }

    val previewUrl = uploadedPhotoUrl ?: "rc://post/$selectedSeed"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        RideCircleTopBar(
            title = localizedString(R.string.create_new_post),
            subtitle = localizedString(R.string.create_new_post_sub),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeaderWithIcon(Icons.Default.PhotoCamera, "Choose Photo Preview", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = previewUrl,
                    transitionSpec = RideMotion.innerTabContentTransform(),
                    label = "create_post_photo_preview"
                ) { url ->
                    RidePhoto(
                        url = url,
                        contentDescription = "Selected post photo",
                        modifier = Modifier.fillMaxWidth().height(190.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isUploadingPhoto,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("post_upload_gallery_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.6f))
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            color = RideOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(localizedString(R.string.photo_uploading), color = RideOrangeBright)
                    } else {
                        Icon(
                            if (uploadedPhotoUrl != null) Icons.Default.CloudDone else Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = RideOrangeBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (uploadedPhotoUrl != null) localizedString(R.string.photo_backed_up)
                            else localizedString(R.string.upload_photo_gallery),
                            color = RideOrangeBright,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(photoPresets) { (label, seed) ->
                        val sel = uploadedPhotoUrl == null && selectedSeed == seed
                        FilterChip(
                            selected = sel,
                            onClick = {
                                uploadedPhotoUrl = null
                                selectedSeed = seed
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (sel) Color.White else RideOrangeBright
                                )
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCard
                            )
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it; validationError = null },
                    label = { Text("Caption *") },
                    placeholder = { Text("How were the roads today?") },
                    leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
                if (validationError != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                }
            }
            item {
                GooglePlacesAutocompleteField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Location",
                    placeholder = "Tag ride spot or city via Google Places...",
                    bias = com.example.network.PlaceSearchBias.ADDRESS_OR_LANDMARK,
                    testTag = "post_location_input",
                    onPlaceSelected = { details ->
                        location = listOf(details.name, details.city)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(", ")
                            .ifBlank { details.formattedAddress }
                    }
                )
            }
            item {
                SectionHeaderWithIcon(Icons.Default.Public, "Post Visibility", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGroupId == null,
                            onClick = { selectedGroupId = null },
                            leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Public Feed") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                    items(groups) { g ->
                        FilterChip(
                            selected = selectedGroupId == g.id,
                            onClick = { selectedGroupId = g.id },
                            leadingIcon = { Icon(g.type.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(g.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        if (caption.trim().length < 4) {
                            validationError = "Please enter at least 4 characters for your caption."
                        } else {
                            onSubmit(caption, location, selectedGroupId, uploadedPhotoUrl ?: selectedSeed)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_post_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(localizedString(R.string.action_publish), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
