package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@Composable
fun TravelogueReaderScreen(
    travelogue: Travelogue,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onAddComment: (String) -> Unit,
    onOpenRider: (String) -> Unit
) {
    val author = state.riderById(travelogue.userId)
    var commentText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Travelogue",
            subtitle = "${travelogue.days.size} Days • ${travelogue.totalKm} km",
            onBack = onBack,
            actions = {
                IconButton(onClick = onToggleLike) {
                    Icon(
                        if (travelogue.isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (travelogue.isLiked) RideOrange else TextPrimary
                    )
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (travelogue.isSaved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (travelogue.isSaved) RideAmber else TextPrimary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    RidePhoto(travelogue.coverImage, travelogue.title, Modifier.fillMaxSize(), RoundedCornerShape(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Color.Transparent, AsphaltBlack.copy(alpha = 0.85f))))
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        if (travelogue.isDraft) StatusPill("DRAFT", RideAmberDim, RideAmber)
                        Text(travelogue.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(travelogue.routeSummary, style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                    }
                }
            }

            if (author != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenRider(author.id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(author.avatarInitials, author.avatarUrl, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(author.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${author.city} • Published ${travelogue.createdAt}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill("${travelogue.likesCount} likes", RideOrangeDim, RideOrangeBright)
                    }
                }
            }

            items(travelogue.days, key = { it.dayNumber }) { day ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("DAY ${day.dayNumber}", RideOrange, Color.White)
                            Text(
                                day.routeSegment,
                                style = MaterialTheme.typography.labelMedium,
                                color = RideOrangeBright,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(day.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        RidePhoto(day.photoUrl, day.title, Modifier.fillMaxWidth().height(180.dp), RoundedCornerShape(12.dp))
                        Text(day.story, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            item {
                SectionHeaderWithIcon(Icons.Default.Forum, "Comments (${travelogue.comments.size})", RideOrangeBright)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    travelogue.comments.forEach { c ->
                        val cu = state.riderById(c.userId)
                        Surface(shape = RoundedCornerShape(12.dp), color = ElevatedCard) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text("${cu?.name ?: "Rider"} • ${c.timestamp}", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                Spacer(Modifier.height(2.dp))
                                Text(c.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Add a comment on this journey...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(commentText)
                                commentText = ""
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(RideOrange)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Post Comment", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun TravelogueEditorScreen(
    prefillRide: Ride?,
    onBack: () -> Unit,
    onSave: (
        rideId: String?,
        title: String,
        routeSummary: String,
        totalKm: Int,
        days: List<TravelogueDay>,
        isDraft: Boolean
    ) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) }
) {
    var title by remember { mutableStateOf(prefillRide?.title?.let { "$it — Ride Log" } ?: "") }
    var routeSummary by remember { mutableStateOf(prefillRide?.route ?: "Bengaluru -> Coorg -> Bengaluru") }
    var totalKmText by remember { mutableStateOf((prefillRide?.distanceKm ?: 480).toString()) }
    var dayBlocks by remember {
        mutableStateOf(
            listOf(
                TravelogueDay(
                    dayNumber = 1,
                    title = "Early Morning Flag-off",
                    routeSegment = prefillRide?.route ?: "Leg 1",
                    story = "",
                    photoUrl = "rc://post/post_mountain_pass"
                )
            )
        )
    }
    var activeUploadDayNumber by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dayPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetDay = activeUploadDayNumber
            onUploadPhoto(uri, "travelogue", prefillRide?.id ?: "day_$targetDay") { savedUrl ->
                dayBlocks = dayBlocks.map { block ->
                    if (block.dayNumber == targetDay) block.copy(photoUrl = savedUrl) else block
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Write Travelogue",
            subtitle = "Day-wise story & photo blocks",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Travelogue Title *") },
                    leadingIcon = { Icon(Icons.Default.AutoStories, contentDescription = null, tint = RideOrangeBright) },
                    placeholder = { Text("e.g. Misty Monsoon Climb to Chikmagalur") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = routeSummary,
                    onValueChange = { routeSummary = it },
                    label = "Route / Destination",
                    placeholder = "Search route destination via Google Places...",
                    bias = com.example.network.PlaceSearchBias.ANY,
                    testTag = "travelogue_route_input",
                    onPlaceSelected = { details ->
                        val placeLabel = details.name.ifBlank { details.formattedAddress }
                        routeSummary = if (routeSummary.contains("→")) {
                            routeSummary.substringBeforeLast("→").trim() + " → $placeLabel"
                        } else {
                            placeLabel
                        }
                    }
                )
            }
            item {
                OutlinedTextField(
                    value = totalKmText,
                    onValueChange = { totalKmText = it.filter(Char::isDigit) },
                    label = { Text("Total Distance (Km)") },
                    leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            items(dayBlocks, key = { it.dayNumber }) { block ->
                val idx = dayBlocks.indexOfFirst { it.dayNumber == block.dayNumber }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("Day ${block.dayNumber}", RideOrangeDim, RideOrangeBright)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        activeUploadDayNumber = block.dayNumber
                                        dayPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("travelogue_upload_photo_day_${block.dayNumber}")
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Upload", color = RideOrangeBright)
                                }
                                TextButton(onClick = {
                                    val presets = listOf(
                                        "rc://post/post_mountain_pass",
                                        "rc://post/post_dawn_twisties",
                                        "rc://post/post_mud_trail",
                                        "rc://post/post_track_apex",
                                        "rc://post/post_garage_wrench",
                                        "rc://post/post_coffee_pit"
                                    )
                                    val currentIdx = presets.indexOf(block.photoUrl)
                                    val nextPhoto = presets[(currentIdx + 1) % presets.size]
                                    dayBlocks = dayBlocks.toMutableList().apply {
                                        this[idx] = block.copy(photoUrl = nextPhoto)
                                    }
                                }) {
                                    Text("Swap", color = TextSecondary)
                                }
                            }
                        }
                        RidePhoto(block.photoUrl, "Day ${block.dayNumber} photo", Modifier.fillMaxWidth().height(130.dp))
                        OutlinedTextField(
                            value = block.title,
                            onValueChange = { v ->
                                dayBlocks = dayBlocks.toMutableList().apply { this[idx] = block.copy(title = v) }
                            },
                            label = { Text("Day Heading") },
                            leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = block.routeSegment,
                            onValueChange = { v ->
                                dayBlocks = dayBlocks.toMutableList().apply { this[idx] = block.copy(routeSegment = v) }
                            },
                            label = { Text("Route Segment") },
                            leadingIcon = { Icon(Icons.Default.AltRoute, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = block.story,
                            onValueChange = { v ->
                                errorMsg = null
                                dayBlocks = dayBlocks.toMutableList().apply { this[idx] = block.copy(story = v) }
                            },
                            label = { Text("Story & Highlights *") },
                            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val nextDay = dayBlocks.size + 1
                        dayBlocks = dayBlocks + TravelogueDay(
                            dayNumber = nextDay,
                            title = "Day $nextDay Exploration",
                            routeSegment = "Return Leg",
                            story = "",
                            photoUrl = listOf(
                                "rc://post/post_dawn_twisties",
                                "rc://post/post_mountain_pass",
                                "rc://post/post_mud_trail",
                                "rc://post/post_coffee_pit"
                            )[nextDay % 4]
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Day Block")
                }
            }

            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }
        }

        Surface(color = CharcoalSurface) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            errorMsg = "Please enter a title before saving."
                        } else {
                            onSave(
                                prefillRide?.id,
                                title,
                                routeSummary,
                                totalKmText.toIntOrNull() ?: 100,
                                dayBlocks,
                                true
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(localizedString(R.string.action_save_draft)) }

                Button(
                    onClick = {
                        if (title.trim().length < 3 || dayBlocks.first().story.trim().length < 5) {
                            errorMsg = "Enter a title and at least a short story for Day 1."
                        } else {
                            onSave(
                                prefillRide?.id,
                                title,
                                routeSummary,
                                totalKmText.toIntOrNull() ?: 100,
                                dayBlocks,
                                false
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("publish_travelogue_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(localizedString(R.string.action_publish), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
