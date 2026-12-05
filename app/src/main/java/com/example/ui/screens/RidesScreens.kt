package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.hardware.*
import com.example.network.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*
import java.util.Locale
import kotlin.math.abs

@Composable
fun RidesScreen(
    state: RideCircleUiState,
    onSelectGroupFilter: (String?) -> Unit,
    onOpenRideDetail: (String) -> Unit,
    onOpenCreateRide: () -> Unit,
    onOpenAiPlanner: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Upcoming, 1: My Rides, 2: Past
    val tabs = listOf(
        "Upcoming" to Icons.Default.Schedule,
        "My Rides" to Icons.Default.BookmarkAdded,
        "Past" to Icons.Default.History
    )

    val filtered = remember(state.rides, selectedTab, state.selectedRidesGroupId, state.currentUserId) {
        state.rides.filter { r ->
            val groupMatch = state.selectedRidesGroupId == null || r.groupId == state.selectedRidesGroupId
            val tabMatch = when (selectedTab) {
                0 -> r.status == RideStatus.UPCOMING
                1 -> r.organiserId == state.currentUserId || r.participants.any { it.userId == state.currentUserId && it.rsvp != RsvpStatus.NO }
                else -> r.status == RideStatus.PAST
            }
            groupMatch && tabMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = localizedString(R.string.rides_title),
            subtitle = localizedString(R.string.rides_subtitle),
            actions = {
                IconButton(onClick = onOpenAiPlanner, modifier = Modifier.testTag("rides_ai_planner_btn")) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI Route Planner", tint = RideOrangeBright)
                }
                TextButton(onClick = onOpenCreateRide, modifier = Modifier.testTag("rides_create_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Plan Ride", color = RideOrange)
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = RideOrange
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

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedRidesGroupId == null,
                    onClick = { onSelectGroupFilter(null) },
                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("All Groups") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
            items(state.groups, key = { it.id }) { g ->
                val sel = state.selectedRidesGroupId == g.id
                FilterChip(
                    selected = sel,
                    onClick = { onSelectGroupFilter(if (sel) null else g.id) },
                    leadingIcon = { Icon(g.type.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(g.name) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateView(
                    icon = Icons.Default.Route,
                    title = "No rides match this filter",
                    subtitle = "Try another group filter or create a new Sunday run.",
                    actionLabel = "Create Ride",
                    onAction = onOpenCreateRide
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = navBarBottomPadding(80.dp)),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { ride ->
                    val group = state.groupById(ride.groupId)
                    val myRsvp = ride.participants.find { it.userId == state.currentUserId }?.rsvp
                    RideCard(
                        ride = ride,
                        groupName = group?.name ?: "RideCircle",
                        groupType = group?.type ?: GroupType.MIXED,
                        myRsvp = myRsvp,
                        onClick = { onOpenRideDetail(ride.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RideCard(
    ride: Ride,
    groupName: String,
    groupType: GroupType,
    myRsvp: RsvpStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goingCount = ride.participants.count { it.rsvp == RsvpStatus.GOING }
    Surface(
        modifier = modifier.fillMaxWidth().pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                RidePhoto(
                    url = ride.coverImage.ifBlank { "rc://ride/${ride.title.lowercase()}" },
                    contentDescription = ride.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopStart).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(groupName, AsphaltBlack.copy(alpha = 0.8f), RideOrangeBright, icon = groupType.icon)
                        StatusPill(ride.difficulty.label, AsphaltBlack.copy(alpha = 0.8f), RideAmber, icon = ride.difficulty.icon)
                    }
                    if (myRsvp != null) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill(
                            text = myRsvp.label,
                            containerColor = if (myRsvp == RsvpStatus.GOING) StatusGreenDim else RideAmberDim,
                            contentColor = if (myRsvp == RsvpStatus.GOING) StatusGreen else RideAmber,
                            icon = myRsvp.icon
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(ride.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconTextRow(Icons.Default.Route, ride.route)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTextRow(
                        Icons.Default.Event,
                        "${ride.dateLabel} • ${ride.timeLabel}",
                        iconTint = RideOrangeBright,
                        textColor = RideOrangeBright,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconTextRow(Icons.Default.Speed, "${ride.distanceKm} km", iconTint = RideAmber, textColor = TextPrimary)
                }
                HorizontalDivider(color = SubtleBorder.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTextRow(
                        Icons.Default.Group,
                        "$goingCount going • ${if (ride.status == RideStatus.UPCOMING) "${ride.spotsLeft} spots left" else "Completed"}",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconTextRow(Icons.Default.CurrencyRupee, "Est. ${formatInrFull(ride.costEstimateInr)}")
                }
            }
        }
    }
}

@Composable
fun RideDetailScreen(
    ride: Ride,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onUpdateRsvp: (RsvpStatus) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onSendChat: (String) -> Unit,
    onOpenLiveRide: () -> Unit,
    onOpenRideSummary: () -> Unit,
    onOpenRideAlbum: () -> Unit,
    onOpenRider: (String) -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val organiser = state.riderById(ride.organiserId)
    val group = state.groupById(ride.groupId)
    val myRsvp = ride.participants.find { it.userId == state.currentUserId }?.rsvp
    val chatMessages = state.rideChats[ride.id].orEmpty()
    var chatInput by remember { mutableStateOf("") }
    var weatherAdvisory by remember(ride.route, ride.difficulty) {
        mutableStateOf(ExtendedMockData.weatherAdvisoryForRoute(ride.route, ride.difficulty))
    }
    var isLiveWeather by remember(ride.id, ride.route) { mutableStateOf(false) }

    LaunchedEffect(ride.id, ride.route) {
        val (advisory, live) = LiveWeatherService.fetchRouteAdvisory(
            route = ride.route,
            city = state.currentUser.city,
            difficulty = ride.difficulty
        )
        weatherAdvisory = advisory
        isLiveWeather = live
    }

    val gpxExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val xml = GpxCodec.buildGpxXml(ride.title, ride.route, ride.waypoints, emptyList())
                context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                onShowToast("Exported GPX track for ${ride.title}")
            }.onFailure {
                onShowToast("Could not write GPX file")
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            RideNotificationHelper.postNotification(
                context = context,
                notificationId = ride.id.hashCode(),
                channelId = RideNotificationHelper.CHANNEL_REMINDERS,
                title = "Ride Reminder: ${ride.title}",
                body = "${ride.dateLabel} at ${ride.timeLabel} • Meet: ${ride.meetingPoint} (${ride.distanceKm} km)"
            )
            onShowToast("Ride reminder notification posted!")
        } else {
            onShowToast("Enable Notifications to receive ride roll-out alerts")
        }
    }

    val goingCount = ride.participants.count { it.rsvp == RsvpStatus.GOING }
    val maybeCount = ride.participants.count { it.rsvp == RsvpStatus.MAYBE }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = ride.title,
            subtitle = "${group?.name ?: "Circle"} • ${ride.dateLabel}",
            onBack = onBack,
            actions = {
                IconButton(onClick = {
                    NativeIntents.shareText(context, "RideCircle: ${ride.title}", NativeIntents.buildRideShareBody(ride))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share Ride", tint = TextPrimary)
                }
                if (ride.status == RideStatus.UPCOMING) {
                    TextButton(onClick = onOpenLiveRide, modifier = Modifier.testTag("open_live_ride_btn")) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Live", color = StatusGreen)
                    }
                } else {
                    TextButton(onClick = onOpenRideSummary) {
                        Text("Summary", color = RideOrangeBright)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive OpenStreetMap Route Map
            item {
                val routeCenter = remember(ride.route, state.currentUser.city) {
                    IndianRouteCoordinates.resolveForRouteOrCity(ride.route, state.currentUser.city)
                }
                val routePoints = remember(ride.route, ride.meetingPoint, ride.waypoints) {
                    IndianRouteCoordinates.routePolylinePoints(ride.route, ride.meetingPoint, ride.waypoints.size)
                }
                InteractiveRouteMap(
                    center = routeCenter,
                    routePoints = routePoints,
                    navigationQuery = "${ride.meetingPoint}, ${ride.route}"
                )
            }

            // Route Weather & Road Advisory Banner
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (weatherAdvisory.isCaution) RideAmberDim else ElevatedCard,
                    border = BorderStroke(1.dp, if (weatherAdvisory.isCaution) RideAmber.copy(alpha = 0.6f) else StatusBlue.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (weatherAdvisory.isCaution) Icons.Default.Thunderstorm else Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = if (weatherAdvisory.isCaution) RideAmber else StatusBlue
                                )
                                Text(weatherAdvisory.condition, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            }
                            StatusPill(
                                text = if (isLiveWeather) "Live Open-Meteo" else "Estimated",
                                containerColor = if (isLiveWeather) StatusGreenDim else ElevatedCardHigh,
                                contentColor = if (isLiveWeather) StatusGreen else TextSecondary
                            )
                        }
                        Text("${weatherAdvisory.tempRangeC} • ${weatherAdvisory.windKmh}", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                        Text(weatherAdvisory.visibilityNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("Tip: ${weatherAdvisory.advisoryBanner}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
            }

            // Maps Navigation, GPX Export & System Reminder Strip
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { NativeIntents.openMapsDirections(context, "${ride.meetingPoint}, ${ride.route}") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ride_maps_directions_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Navigate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { gpxExportLauncher.launch("${ride.title.lowercase().replace(" ", "_")}.gpx") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ride_export_gpx_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GPX", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            if (RideNotificationHelper.hasNotificationPermission(context)) {
                                RideNotificationHelper.postNotification(
                                    context = context,
                                    notificationId = ride.id.hashCode(),
                                    channelId = RideNotificationHelper.CHANNEL_REMINDERS,
                                    title = "Ride Reminder: ${ride.title}",
                                    body = "${ride.dateLabel} at ${ride.timeLabel} • Meet: ${ride.meetingPoint}"
                                )
                                onShowToast("Reminder notification posted!")
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ride_remind_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remind", maxLines = 1)
                    }
                }
            }

            // Key Specs Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatCol("Distance", "${ride.distanceKm} km", Modifier.weight(1f))
                            StatCol("Difficulty", ride.difficulty.label, Modifier.weight(1f))
                            StatCol("Est. Cost", formatInrFull(ride.costEstimateInr), Modifier.weight(1f))
                            StatCol("Spots Left", "${ride.spotsLeft}", Modifier.weight(1f))
                        }
                        HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = RideOrange, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Meet: ${ride.meetingPoint} at ${ride.timeLabel}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, contentDescription = null, tint = RideAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Style: ${ride.ridingStyle} • Duration: ${ride.durationLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            // RSVP Buttons (Upcoming) or Summary/Album Actions (Past)
            item {
                if (ride.status == RideStatus.UPCOMING) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Your RSVP", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text("$goingCount Going • $maybeCount Maybe", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright, maxLines = 1)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RsvpStatus.entries.forEach { st ->
                                    val selected = myRsvp == st
                                    val targetBtnColor = when {
                                        selected && st == RsvpStatus.GOING -> StatusGreen
                                        selected && st == RsvpStatus.MAYBE -> RideAmber
                                        selected && st == RsvpStatus.NO -> StatusRed
                                        else -> ElevatedCardHigh
                                    }
                                    val btnColor by animateColorAsState(
                                        targetValue = targetBtnColor,
                                        animationSpec = tween(220),
                                        label = "rsvp_btn_bg_${st.name}"
                                    )
                                    val contentColor by animateColorAsState(
                                        targetValue = if (selected) Color.White else TextSecondary,
                                        animationSpec = tween(200),
                                        label = "rsvp_btn_fg_${st.name}"
                                    )
                                    Button(
                                        onClick = { onUpdateRsvp(st) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("rsvp_${st.name}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = btnColor,
                                            contentColor = contentColor
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(st.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(st.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onOpenLiveRide,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Sensors, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Live Ride Tracker", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenRideAlbum,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Album (${ride.albumPhotos.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenRideSummary,
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Ride Summary", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenRideAlbum,
                            modifier = Modifier.weight(1f).height(48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Photo Album (${ride.albumPhotos.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Organiser
            if (organiser != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenRider(organiser.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(organiser.avatarInitials, organiser.avatarUrl, size = 44.dp, highlightRing = true)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Organised by ${organiser.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${organiser.city} • ${organiser.ridesLed} rides led", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill("Road Captain", RideOrangeDim, RideOrangeBright)
                        }
                    }
                }
            }

            // Waypoints
            item {
                SectionHeaderWithIcon(Icons.Default.PinDrop, "Waypoints (${ride.waypoints.size})", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ride.waypoints.forEach { wp ->
                        val wpIcon = wp.type.icon
                        val wpColor = when (wp.type) {
                            WaypointType.FUEL -> RideAmber
                            WaypointType.FOOD -> StatusGreen
                            WaypointType.REST -> StatusBlue
                            WaypointType.CHECKPOINT -> RideOrange
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(wpIcon, contentDescription = null, tint = wpColor, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wp.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${wp.type.label} • ${wp.distanceKm} km mark", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Text(wp.etaLabel, style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                            }
                        }
                    }
                }
            }

            // Checklist
            item {
                SectionHeaderWithIcon(Icons.Default.Checklist, "Pre-Ride Checklist", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        ride.checklist.forEach { chk ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleChecklist(chk.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = chk.isChecked,
                                    onCheckedChange = { onToggleChecklist(chk.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = RideOrange)
                                )
                                Text(
                                    text = chk.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (chk.isChecked) TextMuted else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Participants
            item {
                SectionHeaderWithIcon(Icons.Default.Group, "Participants (${ride.participants.size})", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ride.participants) { p ->
                        val rider = state.riderById(p.userId)
                        Surface(
                            modifier = Modifier.clickable { rider?.let { onOpenRider(it.id) } },
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AvatarBadge(rider?.avatarInitials ?: "R", rider?.avatarUrl, size = 40.dp)
                                Text(rider?.name?.substringBefore(" ") ?: "Rider", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                StatusPill(
                                    p.rsvp.label,
                                    containerColor = if (p.rsvp == RsvpStatus.GOING) StatusGreenDim else ElevatedCardHigh,
                                    contentColor = if (p.rsvp == RsvpStatus.GOING) StatusGreen else TextSecondary,
                                    icon = p.rsvp.icon
                                )
                            }
                        }
                    }
                }
            }

            // Ride Chat
            item {
                SectionHeaderWithIcon(Icons.Default.Forum, "Ride Chat", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (chatMessages.isEmpty()) {
                            Text("Coordinate meetups, pace, and fuel stops here.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            chatMessages.forEach { msg ->
                                val sender = state.riderById(msg.senderId)
                                val isMe = msg.senderId == state.currentUserId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (isMe) RideOrangeDim else ElevatedCardHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.widthIn(max = 270.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                "${sender?.name?.substringBefore(" ") ?: "Rider"} • ${msg.timestamp}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMe) RideOrangeBright else TextMuted
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(msg.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                placeholder = { Text("Message ride group...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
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

@Composable
private fun StatCol(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CreateRideScreen(
    groups: List<Group>,
    onBack: () -> Unit,
    onCreate: (
        title: String,
        route: String,
        dateLabel: String,
        timeLabel: String,
        meetingPoint: String,
        distanceKm: Int,
        groupId: String,
        difficulty: RideDifficulty,
        ridingStyle: String,
        costEstimateInr: Int,
        waypoints: List<Waypoint>,
        spotsLeft: Int
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0..4
    var title by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("Sun, 29 Nov 2026") }
    var timeLabel by remember { mutableStateOf("05:45 AM") }
    var meetingPoint by remember { mutableStateOf("Esteem Mall Service Rd, Hebbal") }
    var route by remember { mutableStateOf("Bengaluru -> Nandi Hills -> Chikballapur") }
    var distanceText by remember { mutableStateOf("185") }
    var waypoints by remember {
        mutableStateOf(
            listOf(
                Waypoint("nw1", "Hebbal Flag-Off", WaypointType.CHECKPOINT, 0, "05:45 AM"),
                Waypoint("nw2", "IOCL Devanahalli Fuel", WaypointType.FUEL, 38, "06:25 AM"),
                Waypoint("nw3", "Nandi Foothills Breakfast", WaypointType.FOOD, 65, "07:45 AM")
            )
        )
    }
    var newWpName by remember { mutableStateOf("") }
    var newWpType by remember { mutableStateOf(WaypointType.REST) }
    var selectedGroupId by remember { mutableStateOf(groups.firstOrNull()?.id ?: "g1") }
    var spotsText by remember { mutableStateOf("12") }
    var difficulty by remember { mutableStateOf(RideDifficulty.MODERATE) }
    var ridingStyle by remember { mutableStateOf("Cruising (80-95 km/h)") }
    var costText by remember { mutableStateOf("900") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var importedGpxNote by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val gpxImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val xml = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = GpxCodec.parseGpxXml(xml)
                if (title.isBlank()) title = parsed.title
                route = "${parsed.title} (GPX • ${parsed.points.size} pts)"
                if (parsed.distanceKm > 0) distanceText = parsed.distanceKm.toString()
                if (parsed.waypoints.isNotEmpty()) waypoints = parsed.waypoints
                importedGpxNote = "Imported GPX: ${parsed.title} (${parsed.points.size} track points, ${parsed.waypoints.size} stops)"
            }.onFailure {
                errorMsg = "Could not parse selected GPX file."
            }
        }
    }

    val stepTitles = listOf("Basics", "Route & Waypoints", "Group & Spots", "Difficulty & Cost", "Review")

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Plan a Ride (${step + 1}/5)",
            subtitle = stepTitles[step],
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { gpxImportLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.testTag("import_gpx_btn")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GPX", color = RideOrangeBright)
                }
            }
        )

        AnimatedProgressBar(
            targetProgress = (step + 1) / 5f,
            color = RideOrange,
            trackColor = ElevatedCard,
            height = 4.dp
        )

        AnimatedContent(
            targetState = step,
            transitionSpec = RideMotion.innerTabContentTransform(),
            modifier = Modifier.weight(1f),
            label = "create_ride_step"
        ) { activeStep ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeStep) {
                0 -> {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; errorMsg = null },
                            label = { Text("Ride Title *") },
                            leadingIcon = { Icon(Icons.Default.Title, contentDescription = null, tint = RideOrangeBright) },
                            placeholder = { Text("e.g. Skandagiri Sunrise Ride") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = dateLabel,
                            onValueChange = { dateLabel = it },
                            label = { Text("Date") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = timeLabel,
                            onValueChange = { timeLabel = it },
                            label = { Text("Roll-out Time") },
                            leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        GooglePlacesAutocompleteField(
                            value = meetingPoint,
                            onValueChange = { meetingPoint = it },
                            label = "Meeting Point",
                            placeholder = "Search meetup landmark via Google Places...",
                            bias = com.example.network.PlaceSearchBias.ADDRESS_OR_LANDMARK,
                            testTag = "ride_meeting_point_input",
                            onPlaceSelected = { details ->
                                val labelText = listOf(details.name, details.city)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(", ")
                                meetingPoint = labelText.ifBlank { details.formattedAddress }
                            }
                        )
                    }
                }
                1 -> {
                    if (importedGpxNote != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusGreenDim,
                                border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.5f))
                            ) {
                                Text(importedGpxNote!!, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    item {
                        GooglePlacesAutocompleteField(
                            value = route,
                            onValueChange = { route = it; errorMsg = null },
                            label = "Route Summary / Destination *",
                            placeholder = "Search destination or highway stop via Google Places...",
                            bias = com.example.network.PlaceSearchBias.ANY,
                            singleLine = false,
                            testTag = "ride_route_input",
                            onPlaceSelected = { details ->
                                val placeLabel = details.name.ifBlank { details.formattedAddress }
                                route = if (route.contains("→")) {
                                    route.substringBeforeLast("→").trim() + " → $placeLabel"
                                } else {
                                    placeLabel
                                }
                                errorMsg = null
                            }
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = distanceText,
                            onValueChange = { distanceText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Total Distance (km)") },
                            leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        SectionHeaderWithIcon(Icons.Default.PinDrop, "Waypoints", TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        waypoints.forEach { wp ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                color = ElevatedCard,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconTextRow(wp.type.icon, "${wp.type.label}: ${wp.name}", iconTint = RideOrangeBright, textColor = TextPrimary)
                                    IconButton(onClick = { waypoints = waypoints.filterNot { it.id == wp.id } }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newWpName,
                                onValueChange = { newWpName = it },
                                label = { Text("Add Waypoint") },
                                leadingIcon = { Icon(Icons.Default.AddLocationAlt, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = {
                                    if (newWpName.isNotBlank()) {
                                        waypoints = waypoints + Waypoint(
                                            id = "nwp_${waypoints.size + 1}",
                                            name = newWpName.trim(),
                                            type = newWpType,
                                            distanceKm = (distanceText.toIntOrNull() ?: 150) / 2,
                                            etaLabel = "Midway"
                                        )
                                        newWpName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                            ) { Text("Add") }
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(WaypointType.entries) { wt ->
                                FilterChip(
                                    selected = newWpType == wt,
                                    onClick = { newWpType = wt },
                                    leadingIcon = { Icon(wt.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text(wt.label) }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        SectionHeaderWithIcon(Icons.Default.Groups, "Select Group", TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        groups.forEach { g ->
                            val sel = selectedGroupId == g.id
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { selectedGroupId = g.id },
                                color = if (sel) RideOrangeDim else ElevatedCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (sel) RideOrange else SubtleBorder)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(g.type.icon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("${g.name} (${g.privacy.label})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                    if (sel) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RideOrange)
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = spotsText,
                            onValueChange = { spotsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Max Rider Spots") },
                            leadingIcon = { Icon(Icons.Default.Group, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                3 -> {
                    item {
                        SectionHeaderWithIcon(Icons.Default.Terrain, "Difficulty Level", TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RideDifficulty.entries) { d ->
                                FilterChip(
                                    selected = difficulty == d,
                                    onClick = { difficulty = d },
                                    leadingIcon = { Icon(d.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(d.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = ridingStyle,
                            onValueChange = { ridingStyle = it },
                            label = { Text("Pace / Riding Style") },
                            leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = costText,
                            onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Estimated Fuel + Food Cost (INR)") },
                            leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                else -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(title.ifBlank { "Untitled Ride" }, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(route, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                HorizontalDivider(color = SubtleBorder)
                                Text("Date: $dateLabel at $timeLabel", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text("Meeting Point: $meetingPoint", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text("Distance: ${distanceText.ifBlank { "150" }} km • ${difficulty.label}", style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                                Text("Waypoints: ${waypoints.size} • Spots: ${spotsText.ifBlank { "10" }} • Est: ₹${costText.ifBlank { "800" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

                if (errorMsg != null) {
                    item {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed)
                    }
                }
            }
        }

        Surface(color = CharcoalSurface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step--; errorMsg = null },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Back") }
                }
                Button(
                    onClick = {
                        if (step == 0 && title.trim().length < 3) {
                            errorMsg = "Please enter a ride title (min 3 characters)."
                        } else if (step == 1 && route.trim().isEmpty()) {
                            errorMsg = "Please enter a route summary."
                        } else if (step < 4) {
                            step++
                            errorMsg = null
                        } else {
                            onCreate(
                                title,
                                route,
                                dateLabel,
                                timeLabel,
                                meetingPoint,
                                distanceText.toIntOrNull() ?: 150,
                                selectedGroupId,
                                difficulty,
                                ridingStyle,
                                costText.toIntOrNull() ?: 800,
                                waypoints,
                                spotsText.toIntOrNull() ?: 10
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(2f).height(50.dp).testTag("create_ride_next_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (step < 4) "Continue" else "Publish Ride", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RideSummaryScreen(
    ride: Ride,
    onBack: () -> Unit,
    onWriteTravelogue: () -> Unit,
    onOpenAlbum: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(title = "Ride Summary", subtitle = ride.title, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StaticRouteMap(waypoints = ride.waypoints, routeTitle = ride.route)
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Distance", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedCounterText(targetValue = ride.distanceKm, suffix = " km", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        StatCol("Moving Time", ride.durationLabel, Modifier.weight(1f))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Riders", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedCounterText(targetValue = ride.participants.count { it.rsvp == RsvpStatus.GOING }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Photos", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AnimatedCounterText(targetValue = ride.albumPhotos.size, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = onWriteTravelogue,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("write_travelogue_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.AutoStories, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Write Travelogue from this Ride", fontWeight = FontWeight.Bold)
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ride Photos", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    TextButton(onClick = onOpenAlbum) { Text("Open Album", color = RideOrangeBright) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ride.albumPhotos) { photo ->
                        RidePhoto(photo, "Ride memory", Modifier.size(130.dp), RoundedCornerShape(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LiveRideScreen(
    ride: Ride,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onTriggerSos: () -> Unit,
    onClearSos: () -> Unit,
    onToggleFallingBehind: () -> Unit,
    onOpenSafetyIce: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    onStartLiveSession: () -> Unit = {},
    onStopLiveSession: () -> Unit = {},
    onBroadcastLiveGps: (lat: Double, lng: Double, speedKmh: Int, status: String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    var isRecordingGps by remember { mutableStateOf(false) }
    var hasLocationPerm by remember { mutableStateOf(LiveGpsTracker.hasLocationPermission(context)) }
    val recordedPoints = remember { mutableStateListOf<GpsTrackPoint>() }
    var recordedDistanceKm by remember { mutableDoubleStateOf(0.0) }
    var currentSpeedKmh by remember { mutableFloatStateOf(0f) }
    var currentAltitudeM by remember { mutableDoubleStateOf(0.0) }
    var showCrashCountdown by remember { mutableStateOf(false) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        hasLocationPerm = granted
        if (granted) {
            isRecordingGps = true
            LiveRideTrackingService.start(context, ride.title)
            onShowToast("Live GPS recording started")
        } else {
            onShowToast("Location permission is needed for live GPS telemetry")
        }
    }

    val exportTrackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val xml = GpxCodec.buildGpxXml("${ride.title} Live Track", ride.route, ride.waypoints, recordedPoints.toList())
                context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                onShowToast("Saved recorded GPX (${recordedPoints.size} GPS points)")
            }.onFailure {
                onShowToast("Could not export recorded GPX")
            }
        }
    }

    // Observe shared live pack locations from Firestore while screen is active
    LaunchedEffect(ride.id) {
        onStartLiveSession()
    }

    // Collect real FusedLocationProvider updates while recording
    LaunchedEffect(isRecordingGps, hasLocationPerm) {
        if (isRecordingGps && hasLocationPerm) {
            LiveGpsTracker.locationUpdates(context).collect { pt ->
                recordedPoints.lastOrNull()?.let { prev ->
                    recordedDistanceKm += LiveGpsTracker.haversineKm(prev, pt)
                }
                recordedPoints.add(pt)
                currentSpeedKmh = pt.speedKmh
                currentAltitudeM = pt.altitudeMeters
                onBroadcastLiveGps(
                    pt.latitude,
                    pt.longitude,
                    pt.speedKmh.toInt(),
                    if (state.liveSosTriggered) "SOS" else "RIDING"
                )
            }
        }
    }

    // Collect real accelerometer crash spikes when ICE crash detection is enabled
    LaunchedEffect(isRecordingGps, state.iceProfile.crashDetectionEnabled) {
        if (isRecordingGps && state.iceProfile.crashDetectionEnabled) {
            CrashDetector.impactSpikes(context).collect {
                showCrashCountdown = true
            }
        }
    }

    DisposableEffect(ride.id) {
        onDispose {
            LiveRideTrackingService.stop(context)
            onStopLiveSession()
        }
    }

    val primaryIceContact = state.iceProfile.contacts.firstOrNull { it.isPrimary } ?: state.iceProfile.contacts.firstOrNull()
    val latestPoint = recordedPoints.lastOrNull()
    val liveSosBody = remember(state.currentUser, state.iceProfile, ride, latestPoint) {
        val locText = latestPoint?.let {
            "GPS: https://maps.google.com/?q=${String.format(Locale.US, "%.5f,%.5f", it.latitude, it.longitude)}"
        } ?: "Route: ${ride.route}"
        "EMERGENCY SOS from ${state.currentUser.name} on '${ride.title}'. $locText. Blood: ${state.iceProfile.bloodGroup}. Allergies: ${state.iceProfile.allergies}."
    }

    val dots = remember(ride.liveRiderDots, state.liveFallingBehindDemo) {
        ride.liveRiderDots.ifEmpty {
            listOf(
                LiveRiderDot("u2", 0.72f, 0f, 78),
                LiveRiderDot("u1", 0.64f, -0.04f, 75),
                LiveRiderDot("u11", if (state.liveFallingBehindDemo) 0.25f else 0.56f, 0.03f, if (state.liveFallingBehindDemo) 42 else 71, isFallingBehind = state.liveFallingBehindDemo)
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Live Pack & GPS Tracker",
            subtitle = ride.title,
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenSafetyIce, modifier = Modifier.testTag("live_ice_card_btn")) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = "ICE Safety Card", tint = StatusRed)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AnimatedVisibility(visible = state.liveSosTriggered) {
                    Surface(
                        color = StatusRedDim,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusRed)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sos, contentDescription = null, tint = StatusRed)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SOS ACTIVE", style = MaterialTheme.typography.titleSmall, color = StatusRed)
                                    Text("Ready to alert ${primaryIceContact?.name ?: state.currentUser.emergencyContact}.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                TextButton(onClick = onClearSos) { Text("Cancel", color = Color.White) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { NativeIntents.composeSosSms(context, primaryIceContact?.phone ?: state.currentUser.emergencyContact, liveSosBody) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                                ) { Text("Send SOS SMS") }
                                OutlinedButton(
                                    onClick = { NativeIntents.dialPhone(context, primaryIceContact?.phone ?: "112") },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text("Call ICE", color = Color.White) }
                            }
                        }
                    }
                }
            }

            // Real Device GPS Telemetry & Crash Guard Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, if (isRecordingGps) StatusGreen else SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeaderWithIcon(Icons.Default.GpsFixed, if (isRecordingGps) "GPS Recording Live" else "Device GPS Telemetry", if (isRecordingGps) StatusGreen else RideOrangeBright)
                            StatusPill(
                                if (state.iceProfile.crashDetectionEnabled) "Crash Guard ON" else "Crash Guard OFF",
                                if (state.iceProfile.crashDetectionEnabled) StatusGreenDim else ElevatedCardHigh,
                                if (state.iceProfile.crashDetectionEnabled) StatusGreen else TextMuted
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCol("Speed", "${currentSpeedKmh.toInt()} km/h", Modifier.weight(1f))
                            StatCol("GPS Dist", String.format(Locale.US, "%.2f km", recordedDistanceKm), Modifier.weight(1f))
                            StatCol("Altitude", "${currentAltitudeM.toInt()} m", Modifier.weight(1f))
                            StatCol("Points", "${recordedPoints.size}", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (isRecordingGps) {
                                        isRecordingGps = false
                                        LiveRideTrackingService.stop(context)
                                        onShowToast("GPS recording paused (${recordedPoints.size} pts)")
                                    } else if (hasLocationPerm) {
                                        isRecordingGps = true
                                        LiveRideTrackingService.start(context, ride.title)
                                        onShowToast("Live GPS & Foreground Service active")
                                    } else {
                                        locationPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("live_gps_toggle_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isRecordingGps) StatusRed else StatusGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(if (isRecordingGps) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isRecordingGps) "Stop GPS" else "Start Live GPS", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { exportTrackLauncher.launch("${ride.title.lowercase().replace(" ", "_")}_live.gpx") },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export GPX")
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(visible = state.liveFallingBehindDemo) {
                    Surface(
                        color = RideAmberDim,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RideAmber)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = RideAmber)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Pack Alert: Pranav Joshi (Sweeper) has fallen 1.8 km behind the main convoy!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                val plannedPoints = remember(ride.route, ride.meetingPoint, ride.waypoints) {
                    IndianRouteCoordinates.routePolylinePoints(ride.route, ride.meetingPoint, ride.waypoints.size)
                }
                val liveTrackPoints = recordedPoints.map { GeoPoint(it.latitude, it.longitude, "") }
                val livePins = state.livePackLocations.map { loc ->
                    MapPin(
                        id = loc.userId,
                        label = loc.riderName,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        isCurrentUser = loc.userId == state.currentUserId,
                        isAlert = loc.status == "SOS"
                    )
                }
                val mapCenter = latestPoint?.let { GeoPoint(it.latitude, it.longitude, ride.title) }
                    ?: plannedPoints.firstOrNull()
                    ?: IndianRouteCoordinates.resolveForRouteOrCity(ride.route, state.currentUser.city)
                InteractiveRouteMap(
                    center = mapCenter,
                    routePoints = plannedPoints,
                    liveTrackPoints = liveTrackPoints,
                    pins = livePins,
                    initialZoom = 13,
                    navigationQuery = "${ride.meetingPoint}, ${ride.route}"
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onTriggerSos()
                            NativeIntents.composeSosSms(context, primaryIceContact?.phone ?: state.currentUser.emergencyContact, liveSosBody)
                        },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("live_sos_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Sos, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Trigger SOS", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onToggleFallingBehind,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("live_lag_demo_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        border = BorderStroke(1.dp, RideAmber)
                    ) {
                        Text(
                            if (state.liveFallingBehindDemo) "Clear Lag Demo" else "Falling Behind Demo",
                            color = RideAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                val livePack = state.livePackLocations
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pack Positions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (livePack.isNotEmpty()) {
                        StatusPill(
                            text = "${livePack.size} Live GPS",
                            containerColor = StatusGreenDim,
                            contentColor = StatusGreen
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    livePack.forEach { loc ->
                        val isSos = loc.status == "SOS"
                        val isMe = loc.userId == state.currentUserId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, if (isSos) StatusRed else if (isMe) RideOrange else StatusGreen.copy(alpha = 0.45f))
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(loc.riderName.take(2).uppercase(), null, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isMe) "${loc.riderName} (You)" else loc.riderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        "${loc.speedKmh} km/h • ${String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(
                                    if (isSos) "SOS" else "Live GPS",
                                    containerColor = if (isSos) StatusRedDim else StatusGreenDim,
                                    contentColor = if (isSos) StatusRed else StatusGreen
                                )
                            }
                        }
                    }
                    dots.forEach { d ->
                        val r = state.riderById(d.userId)
                        val lagging = d.isFallingBehind || (state.liveFallingBehindDemo && d.userId == "u11")
                        val animKm by animateIntAsState(
                            targetValue = (d.progressFraction * ride.distanceKm).toInt(),
                            animationSpec = tween(420),
                            label = "live_km_${d.userId}"
                        )
                        val animSpeed by animateIntAsState(
                            targetValue = d.speedKmph,
                            animationSpec = tween(420),
                            label = "live_speed_${d.userId}"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (lagging) StatusRed.copy(alpha = 0.6f) else SubtleBorder,
                            animationSpec = tween(250),
                            label = "live_border_${d.userId}"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(r?.avatarInitials ?: "R", r?.avatarUrl, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "$animKm km covered • $animSpeed km/h",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(
                                    if (lagging) "Lagging" else "In Pack",
                                    containerColor = if (lagging) StatusRedDim else StatusGreenDim,
                                    contentColor = if (lagging) StatusRed else StatusGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCrashCountdown) {
        CrashCountdownDialog(
            onCancel = { showCrashCountdown = false },
            onDispatchSos = {
                showCrashCountdown = false
                onTriggerSos()
                NativeIntents.composeSosSms(context, primaryIceContact?.phone ?: state.currentUser.emergencyContact, liveSosBody)
            }
        )
    }
}

@Composable
fun RideAlbumScreen(
    ride: Ride,
    onBack: () -> Unit,
    onAddPhoto: (String) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) }
) {
    val albumPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadPhoto(uri, "album", ride.id) { savedUrl ->
                onAddPhoto(savedUrl)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Ride Album",
            subtitle = "${ride.title} • ${ride.albumPhotos.size} photos",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = {
                        albumPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("album_upload_btn")
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Upload", color = RideOrange)
                }
            }
        )
        if (ride.albumPhotos.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateView(
                    icon = Icons.Default.PhotoLibrary,
                    title = "No shared photos yet",
                    subtitle = "Tap Upload to pick & back up your first shot from this ride.",
                    actionLabel = localizedString(R.string.upload_photo_gallery),
                    onAction = {
                        albumPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ride.albumPhotos) { url ->
                    RidePhoto(
                        url = url,
                        contentDescription = "Ride photo",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }
    }
}
