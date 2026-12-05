package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun EventsScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenEventDetail: (String) -> Unit,
    onOpenCreateEvent: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Upcoming, 1: Nearby, 2: My RSVPs, 3: Past
    var selectedType by remember { mutableStateOf<EventType?>(null) }
    val tabs = listOf(
        "Upcoming" to Icons.Default.EventAvailable,
        "Nearby" to Icons.Default.NearMe,
        "My RSVPs" to Icons.Default.HowToReg,
        "Past" to Icons.Default.History
    )

    val filtered = remember(state.events, selectedTab, selectedType, state.currentUserId, state.currentUser.city) {
        state.events.filter { ev ->
            val isPast = ev.dateLabel.contains("Oct")
            val tabOk = when (selectedTab) {
                0 -> !isPast
                1 -> ev.city.equals(state.currentUser.city, ignoreCase = true)
                2 -> state.currentUserId in ev.attendeeIds
                else -> isPast
            }
            val typeOk = selectedType == null || ev.type == selectedType
            tabOk && typeOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Events & Rallies",
            subtitle = "Meets, track days & shows",
            onBack = onBack,
            actions = {
                TextButton(onClick = onOpenCreateEvent, modifier = Modifier.testTag("create_event_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Host", color = RideOrange)
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = CharcoalSurface, contentColor = RideOrange, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, (label, tabIcon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(tabIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary)
                            Text(label, color = if (selectedTab == idx) RideOrange else TextSecondary, maxLines = 1)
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
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
            items(EventType.entries) { t ->
                FilterChip(
                    selected = selectedType == t,
                    onClick = { selectedType = if (selectedType == t) null else t },
                    leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(t.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateView(Icons.Default.EmojiEvents, "No events found", "Host a weekend park-up or clear your filters.", "Create Event", onOpenCreateEvent)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { ev ->
                    val registered = state.currentUserId in ev.attendeeIds
                    Surface(
                        modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenEventDetail(ev.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(135.dp)) {
                                RidePhoto(ev.coverImage, ev.title, Modifier.fillMaxSize(), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                Row(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(ev.type.label, AsphaltBlack.copy(alpha = 0.8f), RideOrangeBright, icon = ev.type.icon)
                                    if (registered) StatusPill("Registered", StatusGreenDim, StatusGreen, icon = Icons.Default.Verified)
                                }
                            }
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                IconTextRow(Icons.Default.LocationOn, "${ev.dateLabel} • ${ev.venue}, ${ev.city}")
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    IconTextRow(
                                        Icons.Default.Group,
                                        "${ev.attendeeIds.size}/${ev.capacity} going",
                                        iconTint = RideOrangeBright,
                                        textColor = RideOrangeBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    IconTextRow(Icons.Default.Payments, formatInrFull(ev.feeInr), iconTint = StatusGreen, textColor = StatusGreen)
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
fun EventDetailScreen(
    event: RideEvent,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onRegister: (vehicleId: String?, pillionCount: Int, paymentRef: String) -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenRider: (String) -> Unit
) {
    val isRegistered = state.currentUserId in event.attendeeIds
    val isOrganiser = state.currentUserId == event.organiserId
    val myVehicles = remember(state.vehicles, state.currentUserId) { state.vehicles.filter { it.ownerId == state.currentUserId } }
    var showRegDialog by remember { mutableStateOf(false) }
    var pendingPaidReg by remember { mutableStateOf<Pair<String?, Int>?>(null) }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    val eventGallery = remember(event.coverImage, event.photos) { event.galleryPhotos }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = event.title,
            subtitle = "${event.city} • ${event.dateLabel}",
            onBack = onBack,
            actions = {
                if (isOrganiser) {
                    TextButton(onClick = onOpenCheckIn, modifier = Modifier.testTag("event_qr_checkin_btn")) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = RideOrange)
                        Spacer(Modifier.width(4.dp))
                        Text("Check-in", color = RideOrange)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (eventGallery.size <= 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewPhotoUrl = eventGallery.firstOrNull() ?: event.coverImage }
                    ) {
                        RidePhoto(
                            eventGallery.firstOrNull() ?: event.coverImage,
                            event.title,
                            Modifier.fillMaxWidth().height(200.dp),
                            RoundedCornerShape(18.dp)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(eventGallery) { idx, uri ->
                            Box(
                                modifier = Modifier
                                    .width(280.dp)
                                    .height(200.dp)
                                    .clickable { previewPhotoUrl = uri }
                            ) {
                                RidePhoto(
                                    uri,
                                    "${event.title} photo ${idx + 1}",
                                    Modifier.fillMaxSize(),
                                    RoundedCornerShape(18.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1} / ${eventGallery.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(event.type.label, RideOrangeDim, RideOrangeBright, icon = event.type.icon)
                            StatusPill(formatInrFull(event.feeInr), StatusGreenDim, StatusGreen, icon = Icons.Default.Payments)
                        }
                        Text(event.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        HorizontalDivider(color = SubtleBorder)
                        IconTextRow(Icons.Default.LocationOn, "Venue: ${event.venue}, ${event.city}")
                        IconTextRow(Icons.Default.Group, "Capacity: ${event.attendeeIds.size} / ${event.capacity} registered", iconTint = RideOrangeBright, textColor = RideOrangeBright)
                        if (event.socialLinks.isNotEmpty()) {
                            HorizontalDivider(color = SubtleBorder)
                            SocialLinksButtonRow(
                                socialLinks = event.socialLinks,
                                title = "Event Page & Updates"
                            )
                        }
                    }
                }
            }
            item {
                SectionHeaderWithIcon(Icons.Default.Schedule, "Schedule", TextPrimary)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    event.schedule.forEach { s ->
                        Surface(shape = RoundedCornerShape(12.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                IconTextRow(Icons.Default.AccessTime, s.time, iconTint = RideOrangeBright, textColor = RideOrangeBright)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    s.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            item {
                SectionHeaderWithIcon(Icons.Default.People, "Attendees (${event.attendeeIds.size})", TextPrimary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(event.attendeeIds) { uid ->
                        val r = state.riderById(uid)
                        Surface(
                            modifier = Modifier.clickable { r?.let { onOpenRider(it.id) } },
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                AvatarBadge(r?.avatarInitials ?: "R", r?.avatarUrl, size = 38.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(r?.name?.substringBefore(" ") ?: "Rider", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val regBg by animateColorAsState(
                        targetValue = if (isRegistered) StatusGreen else RideOrange,
                        animationSpec = tween(220),
                        label = "event_reg_bg"
                    )
                    Button(
                        onClick = { showRegDialog = true },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("event_register_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = regBg),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isRegistered) "Registered (Update)" else "Register Now", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (isOrganiser) {
                        OutlinedButton(
                            onClick = onOpenCheckIn,
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("QR Check-in", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showRegDialog) {
        var selectedVehicleId by remember { mutableStateOf(event.myRegisteredVehicleId ?: myVehicles.firstOrNull()?.id) }
        var pillionCount by remember { mutableIntStateOf(event.myPillionCount) }
        AlertDialog(
            onDismissRequest = { showRegDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Event Registration", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pick Vehicle from Garage", style = MaterialTheme.typography.labelLarge, color = RideOrangeBright)
                    myVehicles.forEach { v ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { selectedVehicleId = v.id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedVehicleId == v.id, onClick = { selectedVehicleId = v.id })
                            Text(v.name, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pillion / Co-driver", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (pillionCount > 0) pillionCount-- }) {
                                Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease")
                            }
                            Text("$pillionCount", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { if (pillionCount < 3) pillionCount++ }) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase")
                            }
                        }
                    }
                    Surface(color = ElevatedCard, shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (event.feeInr > 0) "UPI Ticket Total" else "Entry Fee", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(formatInrFull(event.feeInr), style = MaterialTheme.typography.titleSmall, color = StatusGreen)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRegDialog = false
                        if (event.feeInr > 0) {
                            pendingPaidReg = selectedVehicleId to pillionCount
                        } else {
                            onRegister(selectedVehicleId, pillionCount, "")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text(if (event.feeInr == 0) "Confirm RSVP" else "Proceed to UPI Pay") }
            },
            dismissButton = { TextButton(onClick = { showRegDialog = false }) { Text("Cancel") } }
        )
    }

    pendingPaidReg?.let { (vehId, pillions) ->
        UpiPaymentDialog(
            title = "Event Ticket — ${event.title}",
            subtitle = "${event.dateLabel} • ${event.venue}, ${event.city}",
            payeeName = event.title,
            amountInr = event.feeInr,
            onDismiss = { pendingPaidReg = null },
            onPaymentConfirmed = { ref ->
                onRegister(vehId, pillions, ref)
                pendingPaidReg = null
            }
        )
    }

    if (previewPhotoUrl != null) {
        AlertDialog(
            onDismissRequest = { previewPhotoUrl = null },
            containerColor = CharcoalSurface,
            title = { Text(event.title, color = TextPrimary) },
            text = {
                RidePhoto(
                    url = previewPhotoUrl.orEmpty(),
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxWidth().height(270.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoUrl = null }) {
                    Text("Close", color = RideOrangeBright)
                }
            }
        )
    }
}

@Composable
fun EventCheckInScreen(
    event: RideEvent,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onToggleCheckIn: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Organiser QR Check-In",
            subtitle = "${event.checkedInAttendeeIds.size}/${event.attendeeIds.size} checked in",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    QrCodeMatrix(seedText = "ridecircle://event/${event.id}")
                    Spacer(Modifier.height(8.dp))
                    Text("Scan Gate Pass or Tap Attendees Below", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            items(event.attendeeIds) { uid ->
                val r = state.riderById(uid)
                val checked = uid in event.checkedInAttendeeIds
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleCheckIn(uid) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (checked) StatusGreenDim else ElevatedCard,
                    border = BorderStroke(1.dp, if (checked) StatusGreen else SubtleBorder)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(r?.avatarInitials ?: "R", r?.avatarUrl, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(r?.vehicleSummary ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Checkbox(checked = checked, onCheckedChange = { onToggleCheckIn(uid) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventScreen(
    onBack: () -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) },
    onCreate: (
        title: String,
        type: EventType,
        venue: String,
        city: String,
        dateLabel: String,
        feeInr: Int,
        capacity: Int,
        description: String,
        socialLinks: Map<String, String>,
        timeLabel: String,
        photos: List<String>
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(EventType.MEET) }
    var venue by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var dateLabel by remember { mutableStateOf("Sun, 20 Dec 2026") }
    var timeLabel by remember { mutableStateOf("07:00 AM") }
    var feeText by remember { mutableStateOf("299") }
    var capacityText by remember { mutableStateOf("100") }
    var description by remember { mutableStateOf("") }
    var socialLinks by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var uploadingCount by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Interactive Date & Time Picker state
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var useTimeKeyboardInput by remember { mutableStateOf(false) }
    val initialDateMillis = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }.timeInMillis
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
    val timePickerState = rememberTimePickerState(initialHour = 7, initialMinute = 0, is24Hour = false)

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (6 - photos.size).coerceAtLeast(0)
            val toUpload = uris.take(remainingSlots)
            if (toUpload.isNotEmpty()) {
                uploadingCount += toUpload.size
                toUpload.forEach { uri ->
                    onUploadPhoto(uri, "event", "") { savedUrl ->
                        if (savedUrl.isNotBlank()) {
                            photos = (photos + savedUrl).distinct().take(6)
                        }
                        uploadingCount = (uploadingCount - 1).coerceAtLeast(0)
                    }
                }
            }
        }
    }

    val previewCoverUrl = photos.firstOrNull()
        ?: "rc://event/${type.name.lowercase()}_${title.trim().lowercase().ifBlank { "event" }}"

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar("Host an Event", subtitle = "Add photos, schedule & venue", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Event Cover & Gallery Photos Section
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(Icons.Default.PhotoLibrary, "Event Photos & Cover", RideOrangeBright)
                            Text(
                                text = "${photos.size} / 6",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (photos.isNotEmpty()) RideOrangeBright else TextMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                            RidePhoto(
                                url = previewCoverUrl,
                                contentDescription = "Event cover preview",
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                            ) {
                                Text(
                                    text = if (photos.isNotEmpty()) "Cover Photo" else "Default Theme Cover",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = uploadingCount == 0 && photos.size < 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("event_add_photo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.7f))
                        ) {
                            if (uploadingCount > 0) {
                                CircularProgressIndicator(
                                    color = RideOrange,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Uploading $uploadingCount photo(s)...", color = RideOrangeBright)
                            } else {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (photos.isEmpty()) "Add Event Images from Gallery"
                                    else if (photos.size >= 6) "Maximum 6 Images Added"
                                    else "Add More Images (${6 - photos.size} left)",
                                    color = RideOrangeBright,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (photos.isNotEmpty()) {
                            Text(
                                text = "Tap any photo to set it as the event cover.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(photos) { idx, photoUrl ->
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (idx > 0) {
                                                    photos = listOf(photoUrl) + photos.filterIndexed { i, _ -> i != idx }
                                                }
                                            }
                                            .testTag("event_photo_thumb_$idx")
                                    ) {
                                        RidePhoto(
                                            url = photoUrl,
                                            contentDescription = "Event image ${idx + 1}",
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        if (idx == 0) {
                                            Surface(
                                                color = RideOrange,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                                            ) {
                                                Text(
                                                    text = "Cover",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { photos = photos.filterIndexed { i, _ -> i != idx } },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(28.dp)
                                                .padding(2.dp)
                                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                                                .testTag("event_photo_remove_$idx")
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove image",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EventType.entries) { t ->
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
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Event Title *") },
                    leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RideOrangeBright) },
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = "Venue *",
                    placeholder = "Search event venue via Google Places...",
                    bias = com.example.network.PlaceSearchBias.ADDRESS_OR_LANDMARK,
                    testTag = "event_venue_input",
                    helperHint = "Selecting a Google Place auto-fills city & Google Maps link",
                    onPlaceSelected = { details ->
                        venue = details.name.ifBlank { details.formattedAddress }
                        if (details.city.isNotBlank()) city = details.city
                        if (details.googleMapsUri.isNotBlank()) {
                            socialLinks = socialLinks + ("maps" to details.googleMapsUri)
                        }
                    }
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = city,
                    onValueChange = { city = it },
                    label = "City",
                    placeholder = "Search city via Google Places...",
                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                    onPlaceSelected = { details ->
                        city = details.city.ifBlank { details.name }
                    }
                )
            }
            // Interactive Date & Time Selection Row (Clicking Calendar icon displays Date & Time selection)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateLabel,
                            onValueChange = { dateLabel = it },
                            label = { Text("Event Date", maxLines = 1) },
                            leadingIcon = {
                                IconButton(
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("event_calendar_icon_btn")
                                ) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = "Select Event Date and Time",
                                        tint = RideOrangeBright
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("event_date_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = timeLabel,
                            onValueChange = { timeLabel = it },
                            label = { Text("Start Time", maxLines = 1) },
                            leadingIcon = {
                                IconButton(
                                    onClick = { showTimePicker = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("event_time_icon_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = "Select Event Start Time",
                                        tint = RideOrangeBright
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("event_time_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    Text(
                        text = "Tap the calendar icon to pick both event date & start time.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = feeText, onValueChange = { feeText = it.filter(Char::isDigit) }, label = { Text("Entry Fee (INR)", maxLines = 1) }, leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null) }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter(Char::isDigit) }, label = { Text("Capacity", maxLines = 1) }, leadingIcon = { Icon(Icons.Default.Group, contentDescription = null) }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                }
            }
            item { OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(14.dp)) }
            item {
                SocialLinksEditorSection(
                    platforms = SocialPlatform.eventPlatforms,
                    links = socialLinks,
                    onLinksChanged = { socialLinks = it },
                    title = "Event Socials & Official Links",
                    subtitle = "Add Instagram, WhatsApp updates, Website, YouTube, or Venue Maps link"
                )
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }
            item {
                Button(
                    onClick = {
                        if (title.isBlank() || venue.isBlank()) {
                            errorMsg = "Please enter an event title and venue."
                        } else if (uploadingCount > 0) {
                            errorMsg = "Please wait for event photos to finish uploading."
                        } else {
                            onCreate(
                                title,
                                type,
                                venue,
                                city,
                                dateLabel,
                                feeText.toIntOrNull() ?: 0,
                                capacityText.toIntOrNull() ?: 100,
                                description,
                                socialLinks,
                                timeLabel,
                                photos
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("event_publish_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Publish Event", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dateLabel = fmt.format(Date(millis))
                        }
                        showDatePicker = false
                        showTimePicker = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    modifier = Modifier.testTag("event_date_confirm_btn")
                ) {
                    Text("Next: Pick Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = "Select Event Date",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp)
                    )
                }
            )
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = CharcoalSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Select Event Time", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(dateLabel, color = RideOrangeBright, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = { useTimeKeyboardInput = !useTimeKeyboardInput },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (useTimeKeyboardInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                            contentDescription = if (useTimeKeyboardInput) "Switch to clock dial" else "Switch to keyboard time input",
                            tint = RideOrangeBright
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (useTimeKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                        }
                        timeLabel = SimpleDateFormat("hh:mm a", Locale.US).format(cal.time)
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    modifier = Modifier.testTag("event_time_confirm_btn")
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
