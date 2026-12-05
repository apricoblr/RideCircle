package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.*
import com.example.firebase.MediaStorageManager
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun navBarBottomPadding(extra: Dp = 16.dp): Dp =
    extra + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

fun formatInrFull(amount: Int): String {
    if (amount == 0) return "Free"
    val s = amount.toString()
    if (s.length <= 3) return "₹$s"
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    val sb = StringBuilder()
    var count = 0
    for (i in rest.length - 1 downTo 0) {
        sb.append(rest[i])
        count++
        if (count % 2 == 0 && i != 0) sb.append(',')
    }
    return "₹${sb.reverse()},$last3"
}

@Composable
fun RideCircleTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = CharcoalSurface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                } else {
                    Spacer(Modifier.width(6.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
            HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
        }
    }
}

@Composable
fun RidePhoto(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val isLocal = url.isBlank() || DummyMediaResolver.isLocalDummyUri(url)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(ElevatedCardHigh)
    ) {
        val compactThumb = maxWidth < 110.dp || maxHeight < 110.dp
        if (isLocal) {
            val spec = remember(url, contentDescription) {
                DummyMediaResolver.resolvePhoto(url, contentDescription)
            }
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = spec.zoom
                        scaleY = spec.zoom
                        translationX = spec.panX * size.width
                        translationY = spec.panY * size.height
                    }
            )
            if (spec.tintAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(spec.tintOverlay.copy(alpha = spec.tintAlpha))
                )
            }
            if (spec.badgeIcon != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(if (compactThumb) 4.dp else 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compactThumb) 5.dp else 8.dp,
                            vertical = if (compactThumb) 3.dp else 4.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = spec.badgeIcon,
                            contentDescription = null,
                            tint = RideOrangeBright,
                            modifier = Modifier.size(if (compactThumb) 12.dp else 14.dp)
                        )
                        if (!compactThumb && !spec.badgeLabel.isNullOrBlank()) {
                            Text(
                                text = spec.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            val context = LocalContext.current
            val mediaCacheVersion by MediaStorageManager.mediaCacheVersion.collectAsStateWithLifecycle()
            val resolvedModel: Any = remember(url, mediaCacheVersion) {
                if (MediaStorageManager.isManagedMediaUri(url)) {
                    MediaStorageManager.resolveLocalFile(context, url) ?: url
                } else {
                    url
                }
            }
            val imageRequest = remember(resolvedModel, mediaCacheVersion) {
                ImageRequest.Builder(context)
                    .data(resolvedModel)
                    .crossfade(250)
                    .build()
            }
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ElevatedCardHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Landscape,
                            contentDescription = null,
                            tint = TextMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                },
                error = {
                    val fallback = remember(url, contentDescription) {
                        DummyMediaResolver.resolvePhoto(url, contentDescription)
                    }
                    Image(
                        painter = painterResource(id = fallback.drawableRes),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }
    }
}

@Composable
fun AvatarBadge(
    initials: String,
    avatarUrl: String? = null,
    size: Dp = 42.dp,
    highlightRing: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val avatarSpec = remember(avatarUrl, initials) {
        DummyMediaResolver.resolveAvatar(avatarUrl, initials)
    }
    val mod = Modifier
        .size(size)
        .clip(CircleShape)
        .then(
            if (highlightRing) Modifier.border(2.dp, RideOrange, CircleShape)
            else Modifier.border(1.dp, SubtleBorder, CircleShape)
        )
        .background(
            brush = if (avatarSpec != null) {
                Brush.linearGradient(listOf(avatarSpec.bgStart, avatarSpec.bgEnd))
            } else {
                Brush.linearGradient(listOf(RideOrangeDim, CharcoalSurface))
            }
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    val textSize = (size.value * 0.34f).coerceIn(11f, 28f).sp

    Box(modifier = mod, contentAlignment = Alignment.Center) {
        if (avatarSpec != null) {
            Icon(
                imageVector = avatarSpec.icon,
                contentDescription = null,
                tint = avatarSpec.accent.copy(alpha = 0.24f),
                modifier = Modifier
                    .size(size * 0.68f)
                    .align(Alignment.BottomEnd)
                    .offset(x = size * 0.10f, y = size * 0.10f)
            )
            Text(
                text = initials,
                fontSize = textSize,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        } else if (!avatarUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = avatarUrl,
                contentDescription = "Avatar $initials",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Text(
                        text = initials,
                        fontSize = textSize,
                        color = RideOrangeBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        } else {
            Text(
                text = initials,
                fontSize = textSize,
                color = RideOrangeBright,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = RideOrangeDim,
    contentColor: Color = RideOrangeBright,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ReminderBanner(
    item: ReminderBannerItem,
    onClick: () -> Unit
) {
    val isUrgent = item.severity == "URGENT"
    val bg = if (isUrgent) StatusRedDim else RideAmberDim
    val accent = if (isUrgent) StatusRed else RideAmber
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUrgent) Icons.Default.WarningAmber else Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "View",
                tint = accent
            )
        }
    }
}

@Composable
fun <T> FilterChipRow(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items) { item ->
            val selected = item == selectedItem
            FilterChip(
                selected = selected,
                onClick = { onSelect(item) },
                label = {
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RideOrange,
                    selectedLabelColor = Color.White,
                    containerColor = ElevatedCard,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = SubtleBorder,
                    selectedBorderColor = RideOrange
                ),
                shape = RoundedCornerShape(50)
            )
        }
    }
}

@Composable
fun StaticRouteMap(
    waypoints: List<Waypoint>,
    routeTitle: String,
    modifier: Modifier = Modifier,
    liveDots: List<LiveRiderDot> = emptyList(),
    riders: List<Rider> = emptyList(),
    showFallingBehindAlert: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Box(modifier = Modifier.height(210.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridStep = 28.dp.toPx()

                // Subtle map grid
                var x = 0f
                while (x < w) {
                    drawLine(
                        color = Color(0xFF1A2230),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                    x += gridStep
                }
                var y = 0f
                while (y < h) {
                    drawLine(
                        color = Color(0xFF1A2230),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    y += gridStep
                }

                // Topographic contour curves
                drawCircle(
                    color = Color(0xFF1E293B).copy(alpha = 0.45f),
                    radius = h * 0.65f,
                    center = Offset(w * 0.2f, h * 0.85f),
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = Color(0xFF1E293B).copy(alpha = 0.45f),
                    radius = h * 0.55f,
                    center = Offset(w * 0.85f, h * 0.15f),
                    style = Stroke(width = 1.5f)
                )

                // Route curve points
                val p0 = Offset(w * 0.10f, h * 0.72f)
                val p1 = Offset(w * 0.36f, h * 0.28f)
                val p2 = Offset(w * 0.64f, h * 0.68f)
                val p3 = Offset(w * 0.90f, h * 0.28f)

                val routePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    cubicTo(
                        w * 0.24f, h * 0.72f,
                        w * 0.24f, h * 0.28f,
                        p1.x, p1.y
                    )
                    cubicTo(
                        w * 0.50f, h * 0.28f,
                        w * 0.50f, h * 0.68f,
                        p2.x, p2.y
                    )
                    cubicTo(
                        w * 0.76f, h * 0.68f,
                        w * 0.78f, h * 0.28f,
                        p3.x, p3.y
                    )
                }

                // Glow under route
                drawPath(
                    path = routePath,
                    color = RideOrange.copy(alpha = 0.22f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
                // Main route line
                drawPath(
                    path = routePath,
                    brush = Brush.horizontalGradient(listOf(RideAmber, RideOrange, RideOrangeBright)),
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 8f), 0f)
                    )
                )

                fun pointOnRoute(t: Float): Offset {
                    val clamped = t.coerceIn(0f, 1f)
                    return when {
                        clamped < 0.33f -> {
                            val lt = clamped / 0.33f
                            Offset(
                                p0.x + (p1.x - p0.x) * lt,
                                p0.y + (p1.y - p0.y) * lt
                            )
                        }
                        clamped < 0.66f -> {
                            val lt = (clamped - 0.33f) / 0.33f
                            Offset(
                                p1.x + (p2.x - p1.x) * lt,
                                p1.y + (p2.y - p1.y) * lt
                            )
                        }
                        else -> {
                            val lt = (clamped - 0.66f) / 0.34f
                            Offset(
                                p2.x + (p3.x - p2.x) * lt,
                                p2.y + (p3.y - p2.y) * lt
                            )
                        }
                    }
                }

                // Waypoint pins
                val wpList = waypoints.ifEmpty {
                    listOf(
                        Waypoint("d1", "Start", WaypointType.CHECKPOINT, 0, "Start"),
                        Waypoint("d2", "Finish", WaypointType.REST, 100, "End")
                    )
                }
                wpList.forEachIndexed { idx, wp ->
                    val frac = if (wpList.size == 1) 0.5f else idx.toFloat() / (wpList.size - 1)
                    val pt = pointOnRoute(frac)
                    val pinColor = when (wp.type) {
                        WaypointType.FUEL -> RideAmber
                        WaypointType.FOOD -> StatusGreen
                        WaypointType.REST -> StatusBlue
                        WaypointType.CHECKPOINT -> RideOrange
                    }
                    drawCircle(color = AsphaltBlack, radius = 9.dp.toPx(), center = pt)
                    drawCircle(color = pinColor, radius = 6.dp.toPx(), center = pt)
                }

                // Live rider dots
                liveDots.forEach { dot ->
                    val base = pointOnRoute(dot.progressFraction)
                    val pos = Offset(base.x, base.y + dot.lateralOffset * h * 0.4f)
                    val isLagging = dot.isFallingBehind || (showFallingBehindAlert && dot.userId == "u11")
                    val dotColor = if (isLagging) StatusRed else Color(0xFF38BDF8)
                    drawCircle(
                        color = dotColor.copy(alpha = 0.28f),
                        radius = (8.dp.toPx()) * pulse,
                        center = pos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = pos
                    )
                    drawCircle(
                        color = dotColor,
                        radius = 4.dp.toPx(),
                        center = pos
                    )
                }
            }

            // Route label & Live overlay row (prevents top-left/top-right collision)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    color = AsphaltBlack.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.5.dp, SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            tint = RideOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = routeTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (liveDots.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = StatusGreenDim,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "LIVE • ${liveDots.size} RIDERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusGreen,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Legend at bottom
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(AsphaltBlack.copy(alpha = 0.82f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(RideOrange, "Check")
                LegendDot(RideAmber, "Fuel")
                LegendDot(StatusGreen, "Food")
                LegendDot(StatusBlue, "Rest")
                if (liveDots.isNotEmpty()) {
                    LegendDot(StatusRed, "Lagging")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
fun MileageLineChart(
    fuelLogs: List<FuelLogEntry>,
    modifier: Modifier = Modifier
) {
    if (fuelLogs.isEmpty()) {
        EmptyStateView(
            icon = Icons.Default.LocalGasStation,
            title = "No fuel logs yet",
            subtitle = "Log your first tank fill-up to plot km/L efficiency."
        )
        return
    }
    val values = fuelLogs.map { it.mileageKmpl }
    val minVal = (values.minOrNull() ?: 10f) * 0.85f
    val maxVal = (values.maxOrNull() ?: 35f) * 1.1f
    val range = (maxVal - minVal).coerceAtLeast(1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ElevatedCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mileage Trend (km/L)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                val avg = values.average()
                StatusPill(
                    text = "Avg ${String.format("%.1f", avg)} km/L",
                    containerColor = RideOrangeDim,
                    contentColor = RideOrangeBright
                )
            }
            var chartStarted by remember(fuelLogs.size) { mutableStateOf(false) }
            LaunchedEffect(fuelLogs.size) { chartStarted = true }
            val drawProgress by animateFloatAsState(
                targetValue = if (chartStarted) 1f else 0f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                label = "mileage_chart_reveal"
            )
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val w = size.width
                val h = size.height
                val padX = 16.dp.toPx()
                val padY = 14.dp.toPx()
                val usableW = w - padX * 2
                val usableH = h - padY * 2

                // Horizontal grid
                for (i in 0..3) {
                    val gy = padY + (usableH / 3f) * i
                    drawLine(
                        color = SubtleBorder.copy(alpha = 0.6f),
                        start = Offset(padX, gy),
                        end = Offset(w - padX, gy),
                        strokeWidth = 1f
                    )
                }

                val pts = values.mapIndexed { idx, v ->
                    val px = if (values.size == 1) w / 2f else padX + usableW * (idx.toFloat() / (values.size - 1))
                    val py = padY + usableH * (1f - ((v - minVal) / range))
                    Offset(px, py)
                }

                val revealRight = padX + usableW * drawProgress + 8.dp.toPx()
                if (pts.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val curr = pts[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, h - padY)
                        lineTo(pts.first().x, h - padY)
                        close()
                    }
                    clipRect(right = revealRight) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(RideOrange.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = RideOrange,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                pts.forEachIndexed { idx, pt ->
                    val threshold = if (pts.size <= 1) 0f else idx.toFloat() / (pts.size - 1)
                    val dotScale = ((drawProgress - threshold * 0.85f) / 0.15f).coerceIn(0f, 1f)
                    if (dotScale > 0.01f) {
                        drawCircle(color = CharcoalSurface, radius = 6.dp.toPx() * dotScale, center = pt)
                        drawCircle(color = RideAmber, radius = 4.dp.toPx() * dotScale, center = pt)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fuelLogs.takeLast(5).forEach { log ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${log.mileageKmpl}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = log.date.takeLast(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(ElevatedCardHigh.copy(alpha = alpha)))
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.width(140.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(ElevatedCardHigh.copy(alpha = alpha)))
                    Box(modifier = Modifier.width(90.dp).height(10.dp).clip(RoundedCornerShape(6.dp)).background(ElevatedCardHigh.copy(alpha = alpha)))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)).background(ElevatedCardHigh.copy(alpha = alpha)))
            Box(modifier = Modifier.fillMaxWidth(0.8f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(ElevatedCardHigh.copy(alpha = alpha)))
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(RideOrangeDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = RideOrange, modifier = Modifier.size(28.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun QrCodeMatrix(
    seedText: String,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(2.dp, RideOrange)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val grid = 15
            val cell = this.size.width / grid
            val hash = abs(seedText.hashCode())

            fun drawFinder(startRow: Int, startCol: Int) {
                drawRect(
                    color = AsphaltBlack,
                    topLeft = Offset(startCol * cell, startRow * cell),
                    size = Size(cell * 4, cell * 4)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset((startCol + 0.7f) * cell, (startRow + 0.7f) * cell),
                    size = Size(cell * 2.6f, cell * 2.6f)
                )
                drawRect(
                    color = RideOrange,
                    topLeft = Offset((startCol + 1.3f) * cell, (startRow + 1.3f) * cell),
                    size = Size(cell * 1.4f, cell * 1.4f)
                )
            }

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inFinder = (r < 5 && c < 5) || (r < 5 && c >= grid - 5) || (r >= grid - 5 && c < 5)
                    if (!inFinder) {
                        val bit = ((hash xor (r * 31 + c * 17)) % 7) in listOf(0, 2, 3, 5)
                        if (bit) {
                            drawRoundRect(
                                color = AsphaltBlack,
                                topLeft = Offset(c * cell + 1f, r * cell + 1f),
                                size = Size(cell - 2f, cell - 2f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }
            drawFinder(0, 0)
            drawFinder(0, grid - 4)
            drawFinder(grid - 4, 0)
        }
    }
}

@Composable
fun EntityQrDialog(
    title: String,
    subtitle: String,
    badgeLabel: String,
    qrPayload: String,
    onCopyCode: (String) -> Unit,
    onScanPreview: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(badgeLabel, RideOrangeDim, RideOrangeBright, Icons.Default.QrCode2)
                Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QrCodeMatrix(seedText = qrPayload, size = 188.dp)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = qrPayload,
                        style = MaterialTheme.typography.labelMedium,
                        color = RideOrangeBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(qrPayload))
                        onCopyCode(qrPayload)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_copy_payload_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy QR Code Link")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onScanPreview(qrPayload)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("qr_scan_preview_btn")
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan & View")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

val GroupType.icon: ImageVector
    get() = when (this) {
        GroupType.BIKE -> Icons.Default.TwoWheeler
        GroupType.BICYCLE -> Icons.Default.PedalBike
        GroupType.MIXED -> Icons.Default.Commute
    }

val GroupPrivacy.icon: ImageVector
    get() = when (this) {
        GroupPrivacy.PUBLIC -> Icons.Default.Public
        GroupPrivacy.PRIVATE -> Icons.Default.Lock
    }

val GroupRole.icon: ImageVector
    get() = when (this) {
        GroupRole.ADMIN -> Icons.Default.AdminPanelSettings
        GroupRole.ROAD_CAPTAIN -> Icons.Default.Explore
        GroupRole.SWEEPER -> Icons.Default.Shield
        GroupRole.MEMBER -> Icons.Default.Person
    }

val RsvpStatus.icon: ImageVector
    get() = when (this) {
        RsvpStatus.GOING -> Icons.Default.CheckCircle
        RsvpStatus.MAYBE -> Icons.Default.HelpOutline
        RsvpStatus.NO -> Icons.Default.Cancel
    }

val RideDifficulty.icon: ImageVector
    get() = when (this) {
        RideDifficulty.EASY -> Icons.Default.Terrain
        RideDifficulty.MODERATE -> Icons.Default.Route
        RideDifficulty.CHALLENGING -> Icons.Default.Landscape
        RideDifficulty.EXTREME -> Icons.Default.WarningAmber
    }

val WaypointType.icon: ImageVector
    get() = when (this) {
        WaypointType.FUEL -> Icons.Default.LocalGasStation
        WaypointType.FOOD -> Icons.Default.Restaurant
        WaypointType.REST -> Icons.Default.Hotel
        WaypointType.CHECKPOINT -> Icons.Default.Flag
    }

val EventType.icon: ImageVector
    get() = when (this) {
        EventType.MEET -> Icons.Default.LocalCafe
        EventType.RALLY -> Icons.Default.Terrain
        EventType.TRACK_DAY -> Icons.Default.SportsScore
        EventType.SHOW -> Icons.Default.EmojiEvents
    }

val VehicleType.icon: ImageVector
    get() = when (this) {
        VehicleType.BIKE -> Icons.Default.TwoWheeler
        VehicleType.BICYCLE -> Icons.Default.PedalBike
    }

val GearCategory.icon: ImageVector
    get() = when (this) {
        GearCategory.HELMET -> Icons.Default.SportsMotorsports
        GearCategory.JACKET -> Icons.Default.Checkroom
        GearCategory.GLOVES -> Icons.Default.BackHand
        GearCategory.BOOTS -> Icons.Default.Hiking
        GearCategory.LUGGAGE -> Icons.Default.Luggage
        GearCategory.INTERCOM -> Icons.Default.HeadsetMic
        GearCategory.CAMERA -> Icons.Default.PhotoCamera
    }

fun gearCategoryIconForKey(iconKey: String, fallback: GearCategory = GearCategory.HELMET): ImageVector =
    when (iconKey.trim().uppercase()) {
        "HELMET" -> Icons.Default.SportsMotorsports
        "JACKET", "CLOTHING" -> Icons.Default.Checkroom
        "GLOVES" -> Icons.Default.BackHand
        "BOOTS" -> Icons.Default.Hiking
        "LUGGAGE" -> Icons.Default.Luggage
        "INTERCOM" -> Icons.Default.HeadsetMic
        "CAMERA" -> Icons.Default.PhotoCamera
        "SHIELD", "PROTECTION", "ARMOUR", "KNEE_GUARDS" -> Icons.Default.Shield
        "PANTS", "RIDING_PANTS" -> Icons.Default.AccessibilityNew
        "RAIN", "WEATHER" -> Icons.Default.Umbrella
        "BAG", "BACKPACK", "HYDRATION" -> Icons.Default.Backpack
        "TECH", "GPS" -> Icons.Default.Devices
        "STAR", "CUSTOM" -> Icons.Default.AutoAwesome
        else -> runCatching { GearCategory.valueOf(iconKey.trim().uppercase()).icon }.getOrElse { fallback.icon }
    }

val ListingCategory.icon: ImageVector
    get() = when (this) {
        ListingCategory.BIKES -> Icons.Default.TwoWheeler
        ListingCategory.BICYCLES -> Icons.Default.PedalBike
        ListingCategory.GEAR -> Icons.Default.Shield
        ListingCategory.SPARES -> Icons.Default.Build
    }

val ListingStatus.icon: ImageVector
    get() = when (this) {
        ListingStatus.ACTIVE -> Icons.Default.LocalOffer
        ListingStatus.SOLD -> Icons.Default.Sell
        ListingStatus.DRAFT -> Icons.Default.EditNote
    }

val GarageType.icon: ImageVector
    get() = when (this) {
        GarageType.SERVICE_CENTER -> Icons.Default.Build
        GarageType.GEAR_STORE -> Icons.Default.ShoppingBag
        GarageType.SHOWROOM -> Icons.Default.Storefront
        GarageType.CUSTOM_SHOP -> Icons.Default.AutoFixHigh
        GarageType.TYRE -> Icons.Default.TireRepair
        GarageType.DETAILING -> Icons.Default.AutoAwesome
        GarageType.TOWING -> Icons.Default.LocalShipping
    }

val PartnerRole.icon: ImageVector
    get() = when (this) {
        PartnerRole.STORE -> Icons.Default.ShoppingBag
        PartnerRole.SHOWROOM -> Icons.Default.Storefront
        PartnerRole.MECHANIC -> Icons.Default.HomeRepairService
        PartnerRole.TOWING -> Icons.Default.LocalShipping
    }

val ProductDomain.icon: ImageVector
    get() = when (this) {
        ProductDomain.RIDING_GEAR -> Icons.Default.Shield
        ProductDomain.VEHICLE_ACCESSORY -> Icons.Default.Extension
        ProductDomain.FLUIDS_CARE -> Icons.Default.OilBarrel
    }

val ServicePackageCategory.icon: ImageVector
    get() = when (this) {
        ServicePackageCategory.PERIODIC -> Icons.Default.BuildCircle
        ServicePackageCategory.ENGINE_CLUTCH -> Icons.Default.Settings
        ServicePackageCategory.SUSPENSION_BRAKES -> Icons.Default.Tune
        ServicePackageCategory.ACCESSORY_FITMENT -> Icons.Default.ElectricalServices
        ServicePackageCategory.TYRE_ALIGNMENT -> Icons.Default.TireRepair
        ServicePackageCategory.DETAILING_PPF -> Icons.Default.AutoAwesome
        ServicePackageCategory.RECOVERY -> Icons.Default.LocalShipping
    }

val RatingDimension.icon: ImageVector
    get() = when (this) {
        RatingDimension.QUALITY_WORKMANSHIP -> Icons.Default.Verified
        RatingDimension.PRICING_TRANSPARENCY -> Icons.Default.CurrencyRupee
        RatingDimension.TIMELINESS_SUPPORT -> Icons.Default.Schedule
    }

val LeaderboardScope.icon: ImageVector
    get() = when (this) {
        LeaderboardScope.GLOBAL -> Icons.Default.Public
        LeaderboardScope.CITY -> Icons.Default.LocationCity
        LeaderboardScope.GROUP -> Icons.Default.Groups
    }

val LeaderboardTimeframe.icon: ImageVector
    get() = when (this) {
        LeaderboardTimeframe.WEEK -> Icons.Default.DateRange
        LeaderboardTimeframe.MONTH -> Icons.Default.CalendarMonth
        LeaderboardTimeframe.ALL_TIME -> Icons.Default.AllInclusive
    }

val NotificationType.icon: ImageVector
    get() = when (this) {
        NotificationType.RIDE -> Icons.Default.Route
        NotificationType.GROUP -> Icons.Default.Groups
        NotificationType.COMMENT -> Icons.Default.ChatBubble
        NotificationType.REMINDER -> Icons.Default.WarningAmber
        NotificationType.MARKETPLACE -> Icons.Default.Storefront
        NotificationType.EVENT -> Icons.Default.EmojiEvents
    }

val MerchCategory.icon: ImageVector
    get() = when (this) {
        MerchCategory.TSHIRT -> Icons.Default.Checkroom
        MerchCategory.CAP -> Icons.Default.SportsMotorsports
        MerchCategory.KEYCHAIN -> Icons.Default.VpnKey
        MerchCategory.PATCH -> Icons.Default.AutoAwesome
        MerchCategory.JERSEY -> Icons.Default.DryCleaning
        MerchCategory.ACCESSORY -> Icons.Default.Backpack
    }

val MerchAvailability.icon: ImageVector
    get() = when (this) {
        MerchAvailability.FOR_SALE -> Icons.Default.ShoppingBag
        MerchAvailability.GIVEAWAY -> Icons.Default.CardGiftcard
        MerchAvailability.FREEBIE -> Icons.Default.Redeem
    }

val AccessoryCategory.icon: ImageVector
    get() = when (this) {
        AccessoryCategory.PROTECTION_ARMOR -> Icons.Default.Shield
        AccessoryCategory.LIGHTING_ELECTRICAL -> Icons.Default.Lightbulb
        AccessoryCategory.EXHAUST_PERFORMANCE -> Icons.Default.Speed
        AccessoryCategory.SUSPENSION_CHASSIS -> Icons.Default.Tune
        AccessoryCategory.TYRES_WHEELS -> Icons.Default.TireRepair
        AccessoryCategory.LUGGAGE_RACKS -> Icons.Default.Luggage
        AccessoryCategory.ERGONOMICS_CONTROLS -> Icons.Default.PanTool
        AccessoryCategory.BRAKING_DRIVETRAIN -> Icons.Default.DiscFull
        AccessoryCategory.NAVIGATION_MOUNT -> Icons.Default.Navigation
        AccessoryCategory.RECOVERY_OFFROAD -> Icons.Default.Terrain
        AccessoryCategory.STYLING_DETAILING -> Icons.Default.AutoAwesome
    }

fun accessoryCategoryIconForKey(
    iconKey: String,
    fallback: AccessoryCategory = AccessoryCategory.PROTECTION_ARMOR
): ImageVector = when (iconKey.trim().uppercase()) {
    "PROTECTION_ARMOR", "SHIELD", "PROTECTION" -> Icons.Default.Shield
    "LIGHTING_ELECTRICAL", "LIGHTING", "LIGHTS" -> Icons.Default.Lightbulb
    "EXHAUST_PERFORMANCE", "EXHAUST", "PERFORMANCE" -> Icons.Default.Speed
    "SUSPENSION_CHASSIS", "SUSPENSION", "CHASSIS" -> Icons.Default.Tune
    "TYRES_WHEELS", "TYRES", "WHEELS" -> Icons.Default.TireRepair
    "LUGGAGE_RACKS", "LUGGAGE", "RACKS" -> Icons.Default.Luggage
    "ERGONOMICS_CONTROLS", "ERGONOMICS", "CONTROLS" -> Icons.Default.PanTool
    "BRAKING_DRIVETRAIN", "BRAKES", "DRIVETRAIN" -> Icons.Default.DiscFull
    "NAVIGATION_MOUNT", "NAVIGATION", "GPS", "TECH" -> Icons.Default.Navigation
    "RECOVERY_OFFROAD", "TOOLS", "OFFROAD", "RECOVERY" -> Icons.Default.Terrain
    "STYLING_DETAILING", "STYLING", "DETAILING" -> Icons.Default.AutoAwesome
    "AUDIO", "COMMS", "SPEAKER" -> Icons.Default.HeadsetMic
    "CUSTOM", "MOD", "EXTENSION" -> Icons.Default.Extension
    else -> runCatching { AccessoryCategory.valueOf(iconKey.trim().uppercase()).icon }.getOrElse { fallback.icon }
}

@Composable
fun SectionHeaderWithIcon(
    icon: ImageVector,
    title: String,
    tint: Color = RideOrangeBright,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IconTextRow(
    icon: ImageVector,
    text: String,
    iconTint: Color = TextSecondary,
    textColor: Color = TextSecondary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

fun RatingDimension.roleLabel(roles: List<PartnerRole>): String = when (this) {
    RatingDimension.QUALITY_WORKMANSHIP -> when {
        PartnerRole.MECHANIC in roles -> "Workmanship Quality"
        PartnerRole.SHOWROOM in roles -> "Delivery & Inspection"
        PartnerRole.STORE in roles -> "Product Authenticity"
        else -> label
    }
    RatingDimension.PRICING_TRANSPARENCY -> when {
        PartnerRole.SHOWROOM in roles -> "Quote Transparency"
        PartnerRole.STORE in roles -> "Pricing & Stock"
        else -> "Fair Pricing"
    }
    RatingDimension.TIMELINESS_SUPPORT -> when {
        PartnerRole.TOWING in roles -> "Response ETA & Care"
        PartnerRole.SHOWROOM in roles -> "Test Ride & Desk Support"
        PartnerRole.STORE in roles -> "Sizing & Dispatch"
        else -> "On-Time Delivery"
    }
}



