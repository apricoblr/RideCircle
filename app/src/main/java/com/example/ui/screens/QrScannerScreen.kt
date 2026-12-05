package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.hardware.CameraQrScannerView
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class QrCatalogFilter(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    ALL("All QR Codes", Icons.Default.QrCode2),
    RIDERS("Riders", Icons.Default.Person),
    GROUPS("Groups & Clubs", Icons.Default.Groups),
    VEHICLES("Vehicles", Icons.Default.TwoWheeler),
    PASSES("Rides & Events", Icons.Default.ConfirmationNumber)
}

@Composable
fun QrScannerScreen(
    initialPayload: String?,
    state: RideCircleUiState,
    resolveQr: (String) -> QrScanResult?,
    onBack: () -> Unit,
    onFollowRider: (String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onOpenGroupDetail: (String) -> Unit,
    onOpenVehicleDetail: (String) -> Unit,
    onOpenRideDetail: (String) -> Unit,
    onOpenEventDetail: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputPayload by remember(initialPayload) { mutableStateOf(initialPayload.orEmpty()) }
    var activeScannedPayload by remember(initialPayload) { mutableStateOf(initialPayload?.takeIf { it.isNotBlank() }) }
    var catalogFilter by remember { mutableStateOf(QrCatalogFilter.ALL) }

    val decodedResult = remember(activeScannedPayload, state.riders, state.groups, state.vehicles, state.rides, state.events) {
        activeScannedPayload?.let { resolveQr(it) }
    }

    val laserTransition = rememberInfiniteTransition(label = "qr_laser")
    val laserProgress by laserTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        RideCircleTopBar(
            title = "Scan RideCircle QR",
            subtitle = "Users, Clubs, Vehicles & Passes",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Viewfinder + Paste / Manual Code Box
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CameraQrScannerView(
                            onQrCodeDetected = { raw ->
                                inputPayload = raw
                                activeScannedPayload = raw
                            }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            AsphaltBlack,
                                            ElevatedCard,
                                            AsphaltBlack
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Reticle corners & animated laser line
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pad = 20.dp.toPx()
                                val cornerLen = 24.dp.toPx()
                                val stroke = 3.dp.toPx()
                                val w = size.width
                                val h = size.height
                                // Top-left
                                drawLine(RideOrange, Offset(pad, pad), Offset(pad + cornerLen, pad), stroke)
                                drawLine(RideOrange, Offset(pad, pad), Offset(pad, pad + cornerLen), stroke)
                                // Top-right
                                drawLine(RideOrange, Offset(w - pad, pad), Offset(w - pad - cornerLen, pad), stroke)
                                drawLine(RideOrange, Offset(w - pad, pad), Offset(w - pad, pad + cornerLen), stroke)
                                // Bottom-left
                                drawLine(RideOrange, Offset(pad, h - pad), Offset(pad + cornerLen, h - pad), stroke)
                                drawLine(RideOrange, Offset(pad, h - pad), Offset(pad, h - pad - cornerLen), stroke)
                                // Bottom-right
                                drawLine(RideOrange, Offset(w - pad, h - pad), Offset(w - pad - cornerLen, h - pad), stroke)
                                drawLine(RideOrange, Offset(w - pad, h - pad), Offset(w - pad, h - pad - cornerLen), stroke)

                                // Animated scan beam
                                val y = pad + (h - 2 * pad) * laserProgress
                                drawLine(
                                    color = RideOrangeBright.copy(alpha = 0.85f),
                                    start = Offset(pad + 8.dp.toPx(), y),
                                    end = Offset(w - pad - 8.dp.toPx(), y),
                                    strokeWidth = 2.5.dp.toPx()
                                )
                            }

                            if (activeScannedPayload != null && decodedResult != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                ) {
                                    QrCodeMatrix(seedText = decodedResult.rawPayload, size = 102.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusPill("QR Verified", StatusGreenDim, StatusGreen, Icons.Default.CheckCircle)
                                        Text(
                                            text = when (decodedResult) {
                                                is QrScanResult.RiderQr -> decodedResult.rider.name
                                                is QrScanResult.GroupQr -> decodedResult.group.name
                                                is QrScanResult.VehicleQr -> decodedResult.vehicle.name
                                                is QrScanResult.RideQr -> decodedResult.ride.title
                                                is QrScanResult.EventQr -> decodedResult.event.title
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = decodedResult.rawPayload,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RideOrangeBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.QrCodeScanner,
                                        contentDescription = null,
                                        tint = RideOrange,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        "Align QR or Tap Any QR Badge Below",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        "Supports ridecircle://rider/..., /group/..., /vehicle/...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inputPayload,
                                onValueChange = { inputPayload = it },
                                placeholder = { Text("Paste QR link, ID, or reg no...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("qr_payload_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            IconButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isNotEmpty()) {
                                        inputPayload = clip
                                        activeScannedPayload = clip
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedCardHigh)
                                    .testTag("qr_paste_btn")
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste QR", tint = TextPrimary)
                            }
                            Button(
                                onClick = { activeScannedPayload = inputPayload.trim() },
                                enabled = inputPayload.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier.height(48.dp).testTag("qr_decode_btn")
                            ) {
                                Text("Scan", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Decoded Entity Details Card
            if (activeScannedPayload != null) {
                item {
                    AnimatedVisibility(visible = true) {
                        if (decodedResult == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StatusRedDim,
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = StatusRed)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Unrecognized QR Code", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "\"$activeScannedPayload\" did not match a Rider, Club, or Vehicle.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            DecodedQrDetailsCard(
                                result = decodedResult,
                                state = state,
                                onFollowRider = onFollowRider,
                                onJoinGroup = onJoinGroup,
                                onOpenRiderProfile = onOpenRiderProfile,
                                onOpenGroupDetail = onOpenGroupDetail,
                                onOpenVehicleDetail = onOpenVehicleDetail,
                                onOpenRideDetail = onOpenRideDetail,
                                onOpenEventDetail = onOpenEventDetail
                            )
                        }
                    }
                }
            }

            // Scannable QR Directory
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Tap a QR Code to Scan & Inspect",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QrCatalogFilter.entries) { filter ->
                            FilterChip(
                                selected = catalogFilter == filter,
                                onClick = { catalogFilter = filter },
                                leadingIcon = { Icon(filter.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(filter.label) },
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
            }

            if (catalogFilter == QrCatalogFilter.ALL || catalogFilter == QrCatalogFilter.RIDERS) {
                item {
                    SectionHeaderWithIcon(Icons.Default.Person, "Riders (${state.riders.size})")
                }
                items(state.riders, key = { "qr_r_${it.id}" }) { rider ->
                    val payload = "ridecircle://rider/${rider.id}"
                    QrCatalogRowCard(
                        title = rider.name,
                        subtitle = "${rider.city} • ${rider.riderStyle}",
                        meta = rider.vehicleSummary,
                        payload = payload,
                        isActive = activeScannedPayload == payload,
                        onScan = {
                            inputPayload = payload
                            activeScannedPayload = payload
                        }
                    )
                }
            }

            if (catalogFilter == QrCatalogFilter.ALL || catalogFilter == QrCatalogFilter.GROUPS) {
                item {
                    SectionHeaderWithIcon(Icons.Default.Groups, "Groups & Clubs (${state.groups.size})")
                }
                items(state.groups, key = { "qr_g_${it.id}" }) { group ->
                    val payload = "ridecircle://group/${group.id}"
                    QrCatalogRowCard(
                        title = group.name,
                        subtitle = "${group.city} • ${group.type.label} • ${group.privacy.label}",
                        meta = "${group.memberCount} members",
                        payload = payload,
                        isActive = activeScannedPayload == payload,
                        onScan = {
                            inputPayload = payload
                            activeScannedPayload = payload
                        }
                    )
                }
            }

            if (catalogFilter == QrCatalogFilter.ALL || catalogFilter == QrCatalogFilter.VEHICLES) {
                item {
                    SectionHeaderWithIcon(Icons.Default.TwoWheeler, "Garage Vehicles (${state.vehicles.size})")
                }
                items(state.vehicles, key = { "qr_v_${it.id}" }) { vehicle ->
                    val payload = "ridecircle://vehicle/${vehicle.id}"
                    val owner = state.riderById(vehicle.ownerId)
                    QrCatalogRowCard(
                        title = vehicle.name,
                        subtitle = "${vehicle.year} ${vehicle.make} ${vehicle.model} • ${vehicle.registrationNo}",
                        meta = "Owner: ${owner?.name ?: "Rider"} • ${vehicle.odometerKm} km",
                        payload = payload,
                        isActive = activeScannedPayload == payload,
                        onScan = {
                            inputPayload = payload
                            activeScannedPayload = payload
                        }
                    )
                }
            }

            if (catalogFilter == QrCatalogFilter.ALL || catalogFilter == QrCatalogFilter.PASSES) {
                item {
                    SectionHeaderWithIcon(Icons.Default.Route, "Ride Passes (${state.rides.size})")
                }
                items(state.rides, key = { "qr_rd_${it.id}" }) { ride ->
                    val payload = "ridecircle://ride/${ride.id}"
                    QrCatalogRowCard(
                        title = ride.title,
                        subtitle = "${ride.dateLabel} • ${ride.distanceKm} km",
                        meta = ride.meetingPoint,
                        payload = payload,
                        isActive = activeScannedPayload == payload,
                        onScan = {
                            inputPayload = payload
                            activeScannedPayload = payload
                        }
                    )
                }
                item {
                    SectionHeaderWithIcon(Icons.Default.EmojiEvents, "Event Passes (${state.events.size})")
                }
                items(state.events, key = { "qr_ev_${it.id}" }) { ev ->
                    val payload = "ridecircle://event/${ev.id}"
                    QrCatalogRowCard(
                        title = ev.title,
                        subtitle = "${ev.venue}, ${ev.city} • ${ev.dateLabel}",
                        meta = "${ev.type.label} • ${ev.attendeeIds.size} attending",
                        payload = payload,
                        isActive = activeScannedPayload == payload,
                        onScan = {
                            inputPayload = payload
                            activeScannedPayload = payload
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QrCatalogRowCard(
    title: String,
    subtitle: String,
    meta: String,
    payload: String,
    isActive: Boolean,
    onScan: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onScan)
            .testTag("qr_item_${payload.substringAfterLast('/')}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) RideOrangeDim else ElevatedCard,
        border = BorderStroke(1.dp, if (isActive) RideOrange else SubtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QrCodeMatrix(seedText = payload, size = 64.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, style = MaterialTheme.typography.labelSmall, color = RideOrangeBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = CircleShape,
                color = if (isActive) RideOrange else ElevatedCardHigh,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.QrCodeScanner,
                        contentDescription = "Scan $title QR",
                        tint = if (isActive) Color.White else RideOrangeBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DecodedQrDetailsCard(
    result: QrScanResult,
    state: RideCircleUiState,
    onFollowRider: (String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onOpenRiderProfile: (String) -> Unit,
    onOpenGroupDetail: (String) -> Unit,
    onOpenVehicleDetail: (String) -> Unit,
    onOpenRideDetail: (String) -> Unit,
    onOpenEventDetail: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.5.dp, RideOrange),
        modifier = Modifier.fillMaxWidth().testTag("decoded_qr_details_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (result) {
                is QrScanResult.RiderQr -> {
                    val r = result.rider
                    val vehicles = state.vehicles.filter { it.ownerId == r.id }
                    val groups = state.groups.filter { r.id in it.memberIds }
                    StatusPill("USER / RIDER QR", RideOrangeDim, RideOrangeBright, Icons.Default.Person)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(r.avatarInitials, r.avatarUrl, size = 56.dp, highlightRing = true)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${r.city} • ${r.riderStyle}", style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                            Text(r.vehicleSummary, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Text(r.bio, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QrStatChip("${r.totalKm} km", "Distance", Modifier.weight(1f))
                        QrStatChip("${r.ridesCount}", "Rides", Modifier.weight(1f))
                        QrStatChip("${r.statesCovered}", "States", Modifier.weight(1f))
                        QrStatChip("${groups.size}", "Clubs", Modifier.weight(1f))
                    }
                    if (!r.privateGarage && vehicles.isNotEmpty()) {
                        Text("Garage (${vehicles.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        vehicles.take(2).forEach { v ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CharcoalSurface,
                                modifier = Modifier.fillMaxWidth().clickable { onOpenVehicleDetail(v.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${v.name} (${v.registrationNo})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("${v.odometerKm} km", style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (r.id != state.currentUserId) {
                            OutlinedButton(
                                onClick = { onFollowRider(r.id) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (r.isFollowed) "Following" else "Follow")
                            }
                        }
                        Button(
                            onClick = { onOpenRiderProfile(r.id) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open Profile", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is QrScanResult.GroupQr -> {
                    val g = result.group
                    val isMember = state.currentUserId in g.memberIds
                    StatusPill("GROUP / CLUB QR", RideOrangeDim, RideOrangeBright, Icons.Default.Groups)
                    RidePhoto(g.coverImage, g.name, Modifier.fillMaxWidth().height(130.dp), RoundedCornerShape(14.dp))
                    Text(g.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("${g.city} • ${g.type.label} • ${g.privacy.label} • ${g.memberCount} members", style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                    Text(g.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (g.rules.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(12.dp), color = CharcoalSurface) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Club Rules", style = MaterialTheme.typography.labelLarge, color = RideOrangeBright)
                                g.rules.take(3).forEachIndexed { idx, rule ->
                                    Text("${idx + 1}. $rule", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onJoinGroup(g.id) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                when {
                                    isMember -> "Joined"
                                    g.privacy == GroupPrivacy.PRIVATE && g.isRequestedByMe -> "Requested"
                                    g.privacy == GroupPrivacy.PRIVATE -> "Request"
                                    else -> "Join Club"
                                }
                            )
                        }
                        Button(
                            onClick = { onOpenGroupDetail(g.id) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open Club", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is QrScanResult.VehicleQr -> {
                    val v = result.vehicle
                    val owner = result.owner
                    StatusPill("VEHICLE QR", RideOrangeDim, RideOrangeBright, Icons.Default.TwoWheeler)
                    RidePhoto(v.photos.firstOrNull().orEmpty(), v.name, Modifier.fillMaxWidth().height(145.dp), RoundedCornerShape(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${v.year} ${v.make} ${v.model} • ${v.type.label}", style = MaterialTheme.typography.bodySmall, color = RideOrangeBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(v.registrationNo, CharcoalSurface, TextPrimary)
                    }
                    Text(v.specs, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QrStatChip("${v.odometerKm} km", "Odometer", Modifier.weight(1f))
                        QrStatChip(v.nextServiceDueDate, "Next Service", Modifier.weight(1f))
                        QrStatChip(v.insuranceExpiry, "Insurance", Modifier.weight(1f))
                    }
                    if (v.mods.isNotEmpty()) {
                        Text("Mods: ${v.mods.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (owner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CharcoalSurface,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenRiderProfile(owner.id) }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(owner.avatarInitials, owner.avatarUrl, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Owner: ${owner.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(owner.city, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                    Button(
                        onClick = { onOpenVehicleDetail(v.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open Vehicle Garage Details", fontWeight = FontWeight.Bold)
                    }
                }

                is QrScanResult.RideQr -> {
                    val ride = result.ride
                    StatusPill("RIDE PASS QR", RideOrangeDim, RideOrangeBright, Icons.Default.Route)
                    Text(ride.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("${ride.route} • ${ride.distanceKm} km", style = MaterialTheme.typography.bodyMedium, color = RideOrangeBright)
                    Text("${ride.dateLabel} at ${ride.timeLabel} • Meet: ${ride.meetingPoint}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Button(
                        onClick = { onOpenRideDetail(ride.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Open Ride Details", fontWeight = FontWeight.Bold) }
                }

                is QrScanResult.EventQr -> {
                    val ev = result.event
                    StatusPill("EVENT PASS QR", RideOrangeDim, RideOrangeBright, Icons.Default.EmojiEvents)
                    Text(ev.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("${ev.venue}, ${ev.city} • ${ev.dateLabel}", style = MaterialTheme.typography.bodyMedium, color = RideOrangeBright)
                    Text(ev.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Button(
                        onClick = { onOpenEventDetail(ev.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Open Event Details", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun QrStatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
