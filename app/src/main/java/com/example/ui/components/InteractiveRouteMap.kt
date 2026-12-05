package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.hardware.NativeIntents
import com.example.network.GeoPoint
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

data class MapPin(
    val id: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val color: Color = Color(0xFFFF6D00),
    val isCurrentUser: Boolean = false,
    val isAlert: Boolean = false
)

/**
 * Interactive OpenStreetMap slippy-tile Compose map with pan/zoom gestures,
 * route polylines, GPS breadcrumb trail, live pack rider pins, and one-tap Google Maps handoff.
 * Requires zero API keys and degrades cleanly offline.
 */
@Composable
fun InteractiveRouteMap(
    center: GeoPoint,
    routePoints: List<GeoPoint> = emptyList(),
    liveTrackPoints: List<GeoPoint> = emptyList(),
    pins: List<MapPin> = emptyList(),
    initialZoom: Int = 11,
    navigationQuery: String = center.label,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(260.dp)
) {
    val context = LocalContext.current
    var zoom by remember(center.latitude, center.longitude) { mutableIntStateOf(initialZoom.coerceIn(5, 16)) }
    var centerLat by remember(center.latitude, center.longitude) { mutableDoubleStateOf(center.latitude) }
    var centerLng by remember(center.latitude, center.longitude) { mutableDoubleStateOf(center.longitude) }
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFE7EFE8))
            .onSizeChanged { boxSize = it }
            .pointerInput(zoom) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    if (boxSize.width > 0 && boxSize.height > 0) {
                        val n = 2.0.pow(zoom.toDouble())
                        val centerWorldX = lonToTileX(centerLng, n)
                        val centerWorldY = latToTileY(centerLat, n)
                        val tilePx = 256.0
                        val nextX = (centerWorldX - pan.x / tilePx).coerceIn(0.0, n - 0.001)
                        val nextY = (centerWorldY - pan.y / tilePx).coerceIn(0.0, n - 0.001)
                        centerLng = tileXToLon(nextX, n)
                        centerLat = tileYToLat(nextY, n)
                        if (gestureZoom > 1.25f && zoom < 16) zoom += 1
                        else if (gestureZoom < 0.8f && zoom > 5) zoom -= 1
                    }
                }
            }
            .testTag("interactive_route_map")
    ) {
        val n = 2.0.pow(zoom.toDouble())
        val centerTileX = lonToTileX(centerLng, n)
        val centerTileY = latToTileY(centerLat, n)
        val baseTileX = floor(centerTileX).toInt()
        val baseTileY = floor(centerTileY).toInt()

        // 3x3 slippy tile grid centered around current viewport
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tileSizeDp = 256.dp
            val fracX = (centerTileX - baseTileX).toFloat()
            val fracY = (centerTileY - baseTileY).toFloat()
            val maxTiles = n.toInt().coerceAtLeast(1)

            for (dy in -1..1) {
                for (dx in -1..1) {
                    val tx = ((baseTileX + dx) % maxTiles + maxTiles) % maxTiles
                    val ty = (baseTileY + dy).coerceIn(0, maxTiles - 1)
                    val tileUrl = "https://tile.openstreetmap.org/$zoom/$tx/$ty.png"
                    val offsetX = (maxWidth / 2) + tileSizeDp * (dx - fracX)
                    val offsetY = (maxHeight / 2) + tileSizeDp * (dy - fracY)

                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(tileUrl)
                            .addHeader("User-Agent", "RideCircleAndroid/2.4.0 (Android; OSM Tiles)")
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .offset(x = offsetX, y = offsetY)
                            .size(tileSizeDp)
                    )
                }
            }
        }

        // Vector polyline & live rider pins overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tilePx = 256.dp.toPx()
            fun project(lat: Double, lng: Double): Offset {
                val px = size.width / 2f + ((lonToTileX(lng, n) - centerTileX) * tilePx).toFloat()
                val py = size.height / 2f + ((latToTileY(lat, n) - centerTileY) * tilePx).toFloat()
                return Offset(px, py)
            }

            // Planned route polyline
            if (routePoints.size >= 2) {
                val path = Path()
                routePoints.forEachIndexed { idx, pt ->
                    val o = project(pt.latitude, pt.longitude)
                    if (idx == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                routePoints.forEachIndexed { idx, pt ->
                    val o = project(pt.latitude, pt.longitude)
                    val dotColor = when (idx) {
                        0 -> Color(0xFF16A34A)
                        routePoints.lastIndex -> Color(0xFFDC2626)
                        else -> primaryColor
                    }
                    drawCircle(Color.White, radius = 9f, center = o)
                    drawCircle(dotColor, radius = 6f, center = o)
                }
            }

            // Live GPS recorded breadcrumb trail
            if (liveTrackPoints.size >= 2) {
                val livePath = Path()
                liveTrackPoints.forEachIndexed { idx, pt ->
                    val o = project(pt.latitude, pt.longitude)
                    if (idx == 0) livePath.moveTo(o.x, o.y) else livePath.lineTo(o.x, o.y)
                }
                drawPath(
                    path = livePath,
                    color = Color(0xFF2563EB),
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Rider / garage pins
            pins.forEach { pin ->
                val o = project(pin.latitude, pin.longitude)
                val pinColor = when {
                    pin.isAlert -> Color(0xFFDC2626)
                    pin.isCurrentUser -> Color(0xFF2563EB)
                    else -> pin.color
                }
                if (pin.isCurrentUser || pin.isAlert) {
                    drawCircle(pinColor.copy(alpha = 0.25f), radius = 22f, center = o)
                }
                drawCircle(Color.White, radius = 12f, center = o)
                drawCircle(pinColor, radius = 8.5f, center = o)
            }
        }

        // Top-left attribution + live badge
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "OSM Live Map • z$zoom",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Top-right Zoom & Recenter controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmallMapControlButton(
                icon = Icons.Default.Add,
                contentDescription = "Zoom in",
                testTag = "map_zoom_in"
            ) { if (zoom < 16) zoom += 1 }
            SmallMapControlButton(
                icon = Icons.Default.Remove,
                contentDescription = "Zoom out",
                testTag = "map_zoom_out"
            ) { if (zoom > 5) zoom -= 1 }
            SmallMapControlButton(
                icon = Icons.Default.MyLocation,
                contentDescription = "Recenter map",
                testTag = "map_recenter"
            ) {
                centerLat = center.latitude
                centerLng = center.longitude
                zoom = initialZoom.coerceIn(5, 16)
            }
        }

        // Bottom-right Open in Google Maps handoff
        FilledTonalButton(
            onClick = {
                NativeIntents.openMapsDirections(
                    context = context,
                    query = navigationQuery,
                    lat = center.latitude,
                    lng = center.longitude
                )
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .testTag("map_open_google_maps")
        ) {
            Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Navigate", style = MaterialTheme.typography.labelMedium)
        }

        // Bottom-left pin legend if live pins exist
        if (pins.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "${pins.size} live ${if (pins.size == 1) "pin" else "pins"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SmallMapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
        modifier = Modifier
            .size(36.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}

private fun lonToTileX(lon: Double, n: Double): Double = (lon + 180.0) / 360.0 * n

private fun latToTileY(lat: Double, n: Double): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n
}

private fun tileXToLon(x: Double, n: Double): Double = x / n * 360.0 - 180.0

private fun tileYToLat(y: Double, n: Double): Double {
    val a = PI * (1.0 - 2.0 * y / n)
    return Math.toDegrees(atan(sinh(a)))
}
