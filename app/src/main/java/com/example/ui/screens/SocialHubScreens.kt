package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.FeedPost
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DirectMessagesInboxScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenThread: (riderId: String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val threads = remember(state.directMessageThreads, search, state.riders) {
        val q = search.trim().lowercase()
        state.directMessageThreads.filter { t ->
            val rider = state.riderById(t.participantId)
            q.isEmpty() || (rider?.name?.lowercase()?.contains(q) == true) ||
                t.messages.any { it.text.lowercase().contains(q) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Direct Messages",
            subtitle = "${state.directMessageThreads.size} rider conversations",
            onBack = onBack
        )

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search riders or messages...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        if (threads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateView(
                    icon = Icons.Default.ChatBubbleOutline,
                    title = "No direct messages yet",
                    subtitle = "Tap Message on any rider's profile to start a 1-to-1 conversation."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navBarBottomPadding(24.dp)),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(threads, key = { it.id }) { thread ->
                    val rider = state.riderById(thread.participantId)
                    val lastMsg = thread.messages.lastOrNull()
                    Surface(
                        modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenThread(thread.participantId) },
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, if (thread.unreadCount > 0) RideOrange.copy(alpha = 0.5f) else SubtleBorder)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(rider?.avatarInitials ?: "R", rider?.avatarUrl, size = 46.dp, highlightRing = thread.unreadCount > 0)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(rider?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text(lastMsg?.timestamp ?: "", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text(
                                    lastMsg?.text ?: "Start chatting",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (thread.unreadCount > 0) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (thread.unreadCount > 0) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.size(22.dp).clip(CircleShape).background(RideOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${thread.unreadCount}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DirectMessageThreadScreen(
    participantId: String,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onMarkRead: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val rider = state.riderById(participantId)
    val thread = state.directMessageThreads.find { it.participantId == participantId }
    val messages = thread?.messages.orEmpty()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(participantId) { onMarkRead() }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = rider?.name ?: "Rider Chat",
            subtitle = rider?.vehicleSummary ?: "1-to-1 Direct Message",
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenProfile) {
                    Icon(Icons.Default.Person, contentDescription = "View Profile", tint = RideOrangeBright)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.MarkChatRead,
                        title = "Start chatting with ${rider?.name ?: "this rider"}",
                        subtitle = "Coordinate rides, share routes, or ask about their machine setup."
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMe = msg.senderId == state.currentUserId
                    Row(
                        modifier = Modifier.animateItem().fillMaxWidth(),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMe) RideOrangeDim else ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isMe) RideOrange.copy(alpha = 0.45f) else SubtleBorder),
                            modifier = Modifier.widthIn(max = 285.dp)
                        ) {
                            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(msg.timestamp, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }

        Surface(color = CharcoalSurface) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message ${rider?.name?.substringBefore(" ") ?: "rider"}...") },
                    modifier = Modifier.weight(1f).testTag("dm_input_field"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(input)
                            input = ""
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(RideOrange).testTag("dm_send_btn")
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun SavedBookmarksHubScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenStore: (String) -> Unit,
    onUnsavePost: (String) -> Unit,
    onUnsaveListing: (String) -> Unit,
    onUnsaveStore: (String) -> Unit,
    onOpenPost: (FeedPost) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val savedPosts = remember(state.posts, state.riders, state.settings.privateGarage) {
        state.posts.filter { it.isSaved && state.isPostVisibleInFeed(it) }
    }
    val savedListings = remember(state.listings) { state.listings.filter { it.isSaved } }
    val savedStores = remember(state.garages, state.savedStoreIds) { state.garages.filter { it.id in state.savedStoreIds } }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Saved & Bookmarks",
            subtitle = "${savedPosts.size} posts • ${savedListings.size} listings • ${savedStores.size} stores",
            onBack = onBack
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = CharcoalSurface, contentColor = RideOrange) {
            listOf(
                "Posts (${savedPosts.size})" to Icons.Default.DynamicFeed,
                "Listings (${savedListings.size})" to Icons.Default.Storefront,
                "Stores (${savedStores.size})" to Icons.Default.HomeRepairService
            ).forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary) },
                    text = { Text(label, color = if (selectedTab == idx) RideOrange else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = RideMotion.innerTabContentTransform(),
            modifier = Modifier.weight(1f),
            label = "saved_hub_tabs"
        ) { tab ->
            when (tab) {
                0 -> {
                    if (savedPosts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(Icons.Default.BookmarkBorder, "No saved posts", "Tap the bookmark icon on any feed post to save it here.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(savedPosts, key = { it.id }) { p ->
                                val author = state.riderById(p.userId)
                                val isClickablePost = isGearFeedPost(p) || p.linkedRoute != null || p.travelogueId != null
                                val pillLabel = when {
                                    p.travelogueId != null -> "Read Travelogue"
                                    else -> effectiveFeedPostLinkedLabel(p)
                                }
                                Surface(
                                    modifier = Modifier
                                        .animateItem()
                                        .fillMaxWidth()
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
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${author?.name ?: "Rider"} • ${p.location}", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                                            IconButton(onClick = { onUnsavePost(p.id) }) {
                                                Icon(Icons.Default.Bookmark, contentDescription = "Remove Bookmark", tint = RideAmber)
                                            }
                                        }
                                        RidePhoto(p.imageUrl, p.caption, Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(12.dp))
                                        Text(p.caption, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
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
                }
                1 -> {
                    if (savedListings.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(Icons.Default.Storefront, "No saved listings", "Bookmark motorcycles, bicycles, gear, or spares on Marketplace.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(savedListings, key = { it.id }) { l ->
                                Surface(
                                    modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenListing(l.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(l.photos.firstOrNull().orEmpty(), l.title, Modifier.size(64.dp), RoundedCornerShape(10.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(l.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${formatInrFull(l.priceInr)} • ${l.city}", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                        }
                                        IconButton(onClick = { onUnsaveListing(l.id) }) {
                                            Icon(Icons.Default.Bookmark, contentDescription = "Unsave Listing", tint = RideAmber)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (savedStores.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(Icons.Default.HomeRepairService, "No bookmarked stores", "Save trusted Stores, Showrooms & Service Centres for quick access.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(savedStores, key = { it.id }) { g ->
                                Surface(
                                    modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenStore(g.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text("${g.type.label} • ${g.city} • ★ ${g.rating}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        IconButton(onClick = { onUnsaveStore(g.id) }) {
                                            Icon(Icons.Default.Bookmark, contentDescription = "Unsave Store", tint = RideAmber)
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
}
