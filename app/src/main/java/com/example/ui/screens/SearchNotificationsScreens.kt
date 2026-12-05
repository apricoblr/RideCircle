package com.example.ui.screens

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NotificationType
import com.example.hardware.NativeIntents
import com.example.network.GooglePlacesService
import com.example.network.PlacePrediction
import com.example.network.PlaceSearchBias
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenRider: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenRide: (String) -> Unit,
    onOpenGarage: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("All") }
    var livePlaceResults by remember { mutableStateOf<List<PlacePrediction>>(emptyList()) }
    var isLoadingPlaces by remember { mutableStateOf(false) }
    val scopes = listOf("All", "Riders", "Groups", "Rides", "Places")
    val q = query.trim().lowercase()

    LaunchedEffect(query, scope) {
        val trimmed = query.trim()
        if ((scope == "All" || scope == "Places") && trimmed.length >= 2) {
            delay(350)
            isLoadingPlaces = true
            livePlaceResults = GooglePlacesService.autocomplete(
                query = trimmed,
                bias = PlaceSearchBias.ANY
            )
            isLoadingPlaces = false
        } else {
            livePlaceResults = emptyList()
            isLoadingPlaces = false
        }
    }

    val matchedRiders = remember(q, state.riders) {
        state.riders.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.city.lowercase().contains(q) || it.vehicleSummary.lowercase().contains(q)
        }
    }
    val matchedGroups = remember(q, state.groups) {
        state.groups.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.city.lowercase().contains(q)
        }
    }
    val matchedRides = remember(q, state.rides) {
        state.rides.filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.route.lowercase().contains(q)
        }
    }
    val matchedPlaces = remember(q, state.garages) {
        state.garages.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.city.lowercase().contains(q) || it.address.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(title = "Search RideCircle", onBack = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search riders, groups, rides, cities...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(scopes) { sc ->
                    val scIcon = when (sc) {
                        "Riders" -> Icons.Default.Person
                        "Groups" -> Icons.Default.Groups
                        "Rides" -> Icons.Default.Route
                        "Places" -> Icons.Default.Build
                        else -> Icons.Default.Apps
                    }
                    FilterChip(
                        selected = scope == sc,
                        onClick = { scope = sc },
                        leadingIcon = { Icon(scIcon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(sc) },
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (scope == "All" || scope == "Riders") {
                if (matchedRiders.isNotEmpty()) {
                    item { SectionHeaderWithIcon(Icons.Default.Person, "Riders") }
                    items(matchedRiders.take(if (scope == "All") 4 else 20), key = { "r_${it.id}" }) { r ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenRider(r.id) },
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(r.avatarInitials, r.avatarUrl, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${r.city} • ${r.vehicleSummary}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
            if (scope == "All" || scope == "Groups") {
                if (matchedGroups.isNotEmpty()) {
                    item { SectionHeaderWithIcon(Icons.Default.Groups, "Groups") }
                    items(matchedGroups.take(if (scope == "All") 4 else 20), key = { "g_${it.id}" }) { g ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenGroup(g.id) },
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RidePhoto(g.coverImage, g.name, Modifier.size(46.dp), RoundedCornerShape(10.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    IconTextRow(g.type.icon, "${g.city} • ${g.memberCount} members", iconTint = RideOrangeBright)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
            if (scope == "All" || scope == "Rides") {
                if (matchedRides.isNotEmpty()) {
                    item { SectionHeaderWithIcon(Icons.Default.Route, "Rides") }
                    items(matchedRides.take(if (scope == "All") 4 else 20), key = { "rd_${it.id}" }) { rd ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenRide(rd.id) },
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Route, contentDescription = null, tint = RideOrange, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rd.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${rd.dateLabel} • ${rd.distanceKm} km", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
            if (scope == "All" || scope == "Places") {
                if (matchedPlaces.isNotEmpty()) {
                    item { SectionHeaderWithIcon(Icons.Default.Build, "Places & Garages") }
                    items(matchedPlaces.take(if (scope == "All") 4 else 20), key = { "pl_${it.id}" }) { g ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenGarage(g.id) },
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${g.city} • ${g.type.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
                if (isLoadingPlaces) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = RideOrangeBright)
                            Text("Searching Google Places...", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                } else if (livePlaceResults.isNotEmpty()) {
                    item {
                        SectionHeaderWithIcon(
                            Icons.Default.LocationOn,
                            if (GooglePlacesService.isGooglePlacesConfigured()) "Google Places Locations" else "Live Map Locations",
                            RideOrangeBright
                        )
                    }
                    items(livePlaceResults, key = { "gp_${it.placeId}_${it.primaryText}" }) { pred ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                coroutineScope.launch {
                                    val details = GooglePlacesService.fetchPlaceDetails(pred)
                                    NativeIntents.openMapsDirections(
                                        context,
                                        details.formattedAddress.ifBlank { details.name },
                                        details.latitude,
                                        details.longitude
                                    )
                                }
                            },
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.35f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Place, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pred.primaryText, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (pred.secondaryText.isNotBlank()) {
                                        Text(pred.secondaryText, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.Directions, contentDescription = "Open in Maps", tint = RideOrangeBright)
                            }
                        }
                    }
                }
            }
            if (matchedRiders.isEmpty() && matchedGroups.isEmpty() && matchedRides.isEmpty() && matchedPlaces.isEmpty() && livePlaceResults.isEmpty() && !isLoadingPlaces) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.SearchOff,
                        title = "No matches found",
                        subtitle = "Try searching for Bengaluru, Trek, Spiti, or any workshop or address."
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onNavigateTarget: (NotificationType, String?) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Notifications",
            subtitle = "${state.unreadNotificationsCount} unread",
            onBack = onBack,
            actions = {
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all read", color = RideOrangeBright, maxLines = 1)
                }
            }
        )
        if (state.notifications.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateView(
                    icon = Icons.Default.NotificationsNone,
                    title = "All caught up",
                    subtitle = "Updates on rides, group requests, and maintenance reminders appear here."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.notifications, key = { it.id }) { n ->
                    val icon = when (n.type) {
                        NotificationType.RIDE -> Icons.Default.Route
                        NotificationType.GROUP -> Icons.Default.Groups
                        NotificationType.COMMENT -> Icons.Default.ChatBubble
                        NotificationType.REMINDER -> Icons.Default.WarningAmber
                        NotificationType.MARKETPLACE -> Icons.Default.Storefront
                        NotificationType.EVENT -> Icons.Default.EmojiEvents
                    }
                    val accent = when (n.type) {
                        NotificationType.REMINDER -> RideAmber
                        NotificationType.RIDE -> RideOrange
                        else -> StatusBlue
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onMarkRead(n.id)
                                onNavigateTarget(n.type, n.targetId)
                            },
                        color = if (n.isRead) ElevatedCard else ElevatedCardHigh,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (n.isRead) SubtleBorder else RideOrange.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        n.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!n.isRead) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RideOrange))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text(n.timestamp, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
