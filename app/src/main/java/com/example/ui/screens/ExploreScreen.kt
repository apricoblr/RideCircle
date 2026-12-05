package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.store.RideCircleUiState
import com.example.ui.components.RideCircleTopBar
import com.example.ui.components.RidePhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInrFull
import com.example.ui.components.navBarBottomPadding
import com.example.ui.theme.*

@Composable
fun ExploreScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenGarages: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenTravelogue: (String) -> Unit,
    onOpenClubMerch: () -> Unit = {},
    onOpenBusinessHub: () -> Unit = {},
    onOpenAiStudio: () -> Unit = {},
    onOpenSafetyIce: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenBookingsCart: () -> Unit = {},
    onOpenDirectMessages: () -> Unit = {},
    onOpenSavedHub: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        RideCircleTopBar(
            title = "Explore RideCircle",
            subtitle = "Events, classifieds, trusted workshops & rankings",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExploreTile(
                        title = "Events",
                        subtitle = "${state.events.size} Meets & Rallies",
                        icon = Icons.Default.EmojiEvents,
                        accent = RideOrange,
                        onClick = onOpenEvents,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_events_tile")
                    )
                    ExploreTile(
                        title = "Marketplace",
                        subtitle = "${state.listings.count { it.status.name == "ACTIVE" }} Active Listings",
                        icon = Icons.Default.Storefront,
                        accent = StatusGreen,
                        onClick = onOpenMarketplace,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_marketplace_tile")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExploreTile(
                        title = "Stores & Garages",
                        subtitle = "${state.garages.size} Shops, Showrooms & SOS",
                        icon = Icons.Default.Storefront,
                        accent = StatusBlue,
                        onClick = onOpenGarages,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_garages_tile")
                    )
                    ExploreTile(
                        title = "Leaderboard",
                        subtitle = "Top Riders & Badges",
                        icon = Icons.Default.Leaderboard,
                        accent = RideAmber,
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_leaderboard_tile")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExploreTile(
                        title = "AI Co-Pilot",
                        subtitle = "Route Planner & Advisor",
                        icon = Icons.Default.AutoAwesome,
                        accent = RideOrangeBright,
                        onClick = onOpenAiStudio,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_ai_tile")
                    )
                    ExploreTile(
                        title = "ICE Safety & SOS",
                        subtitle = "Medical Card & Crash Guard",
                        icon = Icons.Default.HealthAndSafety,
                        accent = StatusRed,
                        onClick = onOpenSafetyIce,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_ice_tile")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExploreTile(
                        title = "Cost Analytics",
                        subtitle = "Spend, Mileage & Health",
                        icon = Icons.Default.Analytics,
                        accent = RideAmber,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_analytics_tile")
                    )
                    ExploreTile(
                        title = "Bookings & Cart",
                        subtitle = "${state.cartItemCount} Cart • ${state.serviceBookings.size} Slots",
                        icon = Icons.Default.ShoppingCart,
                        accent = StatusGreen,
                        onClick = onOpenBookingsCart,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_bookings_tile")
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExploreTile(
                        title = "Direct Messages",
                        subtitle = "${state.directMessageThreads.size} Threads • ${state.unreadDmCount} Unread",
                        icon = Icons.Default.Forum,
                        accent = StatusBlue,
                        onClick = onOpenDirectMessages,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_dm_tile")
                    )
                    ExploreTile(
                        title = "Saved Hub",
                        subtitle = "Posts, Listings & Stores",
                        icon = Icons.Default.Bookmark,
                        accent = RideOrange,
                        onClick = onOpenSavedHub,
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("explore_saved_tile")
                    )
                }
            }

            // Achievements quick banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAchievements),
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(RideOrangeDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = RideOrange, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Achievements & Badges", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            val unlocked = state.badges.count { it.isUnlocked }
                            Text(
                                "$unlocked of ${state.badges.size} unlocked • ${state.currentUser.currentStreakWeeks}-week streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RideOrange)
                    }
                }
            }

            // Club Franchise Merch & Giveaways Banner
            item {
                val freebiesCount = state.clubMerch.count { it.availability != com.example.data.MerchAvailability.FOR_SALE }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenClubMerch)
                        .testTag("explore_club_merch_tile"),
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(StatusGreenDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Club Merch, Freebies & Giveaways", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "${state.clubMerch.size} club hats, tees & keychains • $freebiesCount freebies/giveaways",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = StatusGreen)
                    }
                }
            }

            // Partner Business Hub Banner
            item {
                val ownedCount = state.businessesOwnedBy(state.currentUserId).size
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBusinessHub)
                        .testTag("explore_business_hub_tile"),
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, StatusBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(StatusBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Partner Business Hub", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                if (ownedCount > 0) "Managing $ownedCount business • Add category products, fleet & services"
                                else "Store owner, showroom or mechanic? Open your storefront",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = StatusBlue)
                    }
                }
            }

            // Featured Travelogues
            item {
                Text("Featured Travelogues", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.travelogues.filter { !it.isDraft }.take(3).forEach { t ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTravelogue(t.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RidePhoto(
                                    url = t.coverImage,
                                    contentDescription = t.title,
                                    modifier = Modifier.size(72.dp),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 2)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${t.days.size} Days • ${t.totalKm} km",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RideOrangeBright
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Highlighted Marketplace Drop
            item {
                val topListing = state.listings.firstOrNull()
                if (topListing != null) {
                    Text("Hot in Marketplace", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMarketplace),
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RidePhoto(
                                url = topListing.photos.firstOrNull().orEmpty(),
                                contentDescription = topListing.title,
                                modifier = Modifier.size(72.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(topListing.category.label, RideOrangeDim, RideOrangeBright)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    topListing.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${formatInrFull(topListing.priceInr)} • ${topListing.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(12.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
