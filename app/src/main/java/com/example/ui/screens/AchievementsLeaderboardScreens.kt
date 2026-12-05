package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AchievementsScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onShareBadge: (Badge) -> Unit
) {
    val me = state.currentUser
    var selectedBadge by remember { mutableStateOf<Badge?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Achievements",
            subtitle = "${state.badges.count { it.isUnlocked }} of ${state.badges.size} badges unlocked",
            onBack = onBack,
            actions = {
                TextButton(onClick = onOpenLeaderboard) {
                    Text("Leaderboard", color = RideOrangeBright)
                }
            }
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // My Stats Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderWithIcon(Icons.Default.Insights, "${me.name}'s Motoring Stats", RideOrangeBright)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStat(me.totalKm, suffix = " km", label = "Distance", modifier = Modifier.weight(1f))
                        MiniStat(me.ridesCount, label = "Rides", modifier = Modifier.weight(1f))
                        MiniStat(me.ridesLed, label = "Rides Led", modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStat(me.statesCovered, label = "States", modifier = Modifier.weight(1f))
                        MiniStat(me.longestRideKm, suffix = " km", label = "Longest", modifier = Modifier.weight(1f))
                        MiniStat(me.currentStreakWeeks, suffix = " wks", label = "Streak", modifier = Modifier.weight(1f))
                    }
                }
            }

            // 12 Badges Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = navBarBottomPadding()),
                modifier = Modifier.weight(1f)
            ) {
                items(state.badges, key = { it.id }) { badge ->
                    val pct = (badge.progress.toFloat() / badge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                    var badgeEntered by remember(badge.id) { mutableStateOf(false) }
                    LaunchedEffect(badge.id) { badgeEntered = true }
                    val iconPopScale by animateFloatAsState(
                        targetValue = if (badgeEntered) 1f else 0.72f,
                        animationSpec = spring(
                            dampingRatio = if (badge.isUnlocked) Spring.DampingRatioMediumBouncy else Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "badge_icon_pop_${badge.id}"
                    )
                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .height(166.dp)
                            .pressScaleClickable { selectedBadge = badge },
                        shape = RoundedCornerShape(16.dp),
                        color = if (badge.isUnlocked) ElevatedCard else CharcoalSurface,
                        border = BorderStroke(1.dp, if (badge.isUnlocked) RideOrange.copy(alpha = 0.5f) else SubtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .graphicsLayer {
                                            scaleX = iconPopScale
                                            scaleY = iconPopScale
                                        }
                                        .clip(CircleShape)
                                        .background(if (badge.isUnlocked) RideOrangeDim else ElevatedCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (badge.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                        contentDescription = badge.title,
                                        tint = if (badge.isUnlocked) RideAmber else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                StatusPill(
                                    if (badge.isUnlocked) "Unlocked" else "${(pct * 100).toInt()}%",
                                    if (badge.isUnlocked) StatusGreenDim else ElevatedCardHigh,
                                    if (badge.isUnlocked) StatusGreen else TextSecondary
                                )
                            }
                            Text(
                                badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (badge.isUnlocked) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                badge.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.weight(1f))
                            AnimatedProgressBar(
                                targetProgress = pct,
                                color = if (badge.isUnlocked) StatusGreen else RideOrange,
                                trackColor = ElevatedCardHigh,
                                height = 6.dp
                            )
                        }
                    }
                }
            }
        }
    }

    selectedBadge?.let { b ->
        AlertDialog(
            onDismissRequest = { selectedBadge = null },
            containerColor = CharcoalSurface,
            title = { Text(b.title, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Share Card Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(RideOrangeDim, ElevatedCardHigh)))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("RIDECIRCLE ACHIEVEMENT", RideOrange, Color.White)
                            Text(b.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(b.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                if (b.isUnlocked) "Earned by ${me.name} on ${b.unlockedDate}" else "Progress: ${b.progress} / ${b.target}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RideAmber
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onShareBadge(b)
                        selectedBadge = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Share Card") }
            },
            dismissButton = {
                TextButton(onClick = { selectedBadge = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun MiniStat(
    value: Int,
    label: String,
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        AnimatedCounterText(
            targetValue = value,
            suffix = suffix,
            style = MaterialTheme.typography.titleMedium,
            color = RideOrangeBright,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LeaderboardScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenRider: (String) -> Unit
) {
    var scope by remember { mutableStateOf(LeaderboardScope.GLOBAL) }
    var timeframe by remember { mutableStateOf(LeaderboardTimeframe.ALL_TIME) }
    var metric by remember { mutableIntStateOf(0) } // 0: Distance, 1: Rides, 2: States
    var selectedGroupId by remember { mutableStateOf(state.myGroups.firstOrNull()?.id ?: "g1") }

    val ranked = remember(state.leaderboard, scope, timeframe, metric, selectedGroupId) {
        val allowedIds = when (scope) {
            LeaderboardScope.GLOBAL -> state.riders.map { it.id }.toSet()
            LeaderboardScope.CITY -> state.riders.filter { it.city == state.currentUser.city }.map { it.id }.toSet()
            LeaderboardScope.GROUP -> state.groupById(selectedGroupId)?.memberIds?.toSet() ?: emptySet()
        }

        state.leaderboard
            .filter { it.riderId in allowedIds }
            .map { entry ->
                val mult = when (timeframe) {
                    LeaderboardTimeframe.WEEK -> entry.weekMultiplier
                    LeaderboardTimeframe.MONTH -> entry.monthMultiplier
                    LeaderboardTimeframe.ALL_TIME -> 1f
                }
                val km = (entry.distanceKm * mult).toInt().coerceAtLeast(40)
                val rides = (entry.ridesCount * mult).toInt().coerceAtLeast(1)
                val states = if (timeframe == LeaderboardTimeframe.ALL_TIME) entry.statesCovered else (entry.statesCovered / 2).coerceAtLeast(1)
                Triple(entry.riderId, Triple(km, rides, states), entry)
            }
            .sortedByDescending {
                when (metric) {
                    0 -> it.second.first
                    1 -> it.second.second
                    else -> it.second.third
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Leaderboard",
            subtitle = "${scope.label} • ${timeframe.label}",
            onBack = onBack
        )

        TabRow(selectedTabIndex = scope.ordinal, containerColor = CharcoalSurface, contentColor = RideOrange) {
            LeaderboardScope.entries.forEach { s ->
                Tab(
                    selected = scope == s,
                    onClick = { scope = s },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(s.icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (scope == s) RideOrange else TextSecondary)
                            Text(s.label, color = if (scope == s) RideOrange else TextSecondary)
                        }
                    }
                )
            }
        }

        Column(modifier = Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LeaderboardTimeframe.entries) { tf ->
                    FilterChip(
                        selected = timeframe == tf,
                        onClick = { timeframe = tf },
                        leadingIcon = { Icon(tf.icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(tf.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                    )
                }
            }
            val metricItems = listOf(
                "Distance" to Icons.Default.Speed,
                "Rides" to Icons.Default.Route,
                "States" to Icons.Default.Public
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(metricItems.indices.toList()) { idx ->
                    val (label, mIcon) = metricItems[idx]
                    FilterChip(
                        selected = metric == idx,
                        onClick = { metric = idx },
                        leadingIcon = { Icon(mIcon, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideAmber, selectedLabelColor = AsphaltBlack, containerColor = ElevatedCard)
                    )
                }
            }
            if (scope == LeaderboardScope.GROUP && state.myGroups.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.myGroups, key = { it.id }) { g ->
                        FilterChip(
                            selected = selectedGroupId == g.id,
                            onClick = { selectedGroupId = g.id },
                            label = { Text(g.name, maxLines = 1) }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(ranked, key = { _, item -> item.first }) { idx, (riderId, stats, _) ->
                val rider = state.riderById(riderId)
                val isMe = riderId == state.currentUserId
                val valueText = when (metric) {
                    0 -> "${stats.first} km"
                    1 -> "${stats.second} rides"
                    else -> "${stats.third} states"
                }
                Surface(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .pressScaleClickable { onOpenRider(riderId) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMe) RideOrangeDim.copy(alpha = 0.7f) else ElevatedCard,
                    border = BorderStroke(1.dp, if (isMe) RideOrange else SubtleBorder)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when (idx) {
                                        0 -> RideAmber
                                        1 -> Color(0xFFCBD5E1)
                                        2 -> Color(0xFFD97706)
                                        else -> ElevatedCardHigh
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "#${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (idx <= 2) AsphaltBlack else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        AvatarBadge(rider?.avatarInitials ?: "R", rider?.avatarUrl, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isMe) "${rider?.name} (You)" else rider?.name ?: "Rider",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                rider?.city ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(valueText, style = MaterialTheme.typography.titleSmall, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
