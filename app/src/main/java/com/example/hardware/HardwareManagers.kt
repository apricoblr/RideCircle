package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.Ride
import com.example.data.Waypoint
import com.example.data.WaypointType
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsTrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val speedKmh: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ImportedGpxRoute(
    val title: String,
    val distanceKm: Int,
    val points: List<GpsTrackPoint>,
    val waypoints: List<Waypoint>
)

object RideNotificationHelper {
    const val CHANNEL_REMINDERS = "ride_reminders"
    const val CHANNEL_SAFETY = "ride_safety"
    const val CHANNEL_LIVE = "ride_live_tracking"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Service, Insurance & Ride Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Vehicle maintenance, document expiry, helmet safety, and ride roll-out alerts" },
                NotificationChannel(
                    CHANNEL_SAFETY,
                    "SOS & Rider Safety Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Crash detection countdowns and emergency SOS dispatch updates" },
                NotificationChannel(
                    CHANNEL_LIVE,
                    "Live Ride GPS Tracking",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Ongoing notification while recording a live GPS ride" }
            )
            channels.forEach { nm.createNotificationChannel(it) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun postNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(
                if (channelId == CHANNEL_SAFETY) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
            true
        }.getOrDefault(false)
    }
}

class LiveRideTrackingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val rideTitle = intent?.getStringExtra(EXTRA_RIDE_TITLE) ?: "Active Ride"
        RideNotificationHelper.ensureChannels(this)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, RideNotificationHelper.CHANNEL_LIVE)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("RideCircle Live GPS Active")
            .setContentText("Tracking telemetry & safety for $rideTitle")
            .setOngoing(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(901, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(901, notification)
            }
        }
        return START_STICKY
    }

    companion object {
        const val ACTION_START = "com.example.hardware.START_LIVE_RIDE"
        const val ACTION_STOP = "com.example.hardware.STOP_LIVE_RIDE"
        const val EXTRA_RIDE_TITLE = "extra_ride_title"

        fun start(context: Context, rideTitle: String) {
            val intent = Intent(context, LiveRideTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RIDE_TITLE, rideTitle)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, LiveRideTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}

object LiveGpsTracker {
    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun locationUpdates(context: Context, intervalMs: Long = 2500L): Flow<GpsTrackPoint> = callbackFlow {
        if (!hasLocationPermission(context)) {
            close()
            return@callbackFlow
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(1500L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc: Location = result.lastLocation ?: return
                trySend(
                    GpsTrackPoint(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        altitudeMeters = loc.altitude,
                        speedKmh = (loc.speed * 3.6f).coerceAtLeast(0f),
                        timestampMs = loc.time
                    )
                )
            }
        }

        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                trySend(
                    GpsTrackPoint(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        altitudeMeters = loc.altitude,
                        speedKmh = (loc.speed * 3.6f).coerceAtLeast(0f),
                        timestampMs = loc.time
                    )
                )
            }
        }

        runCatching {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }

        awaitClose {
            runCatching { client.removeLocationUpdates(callback) }
        }
    }

    fun haversineKm(a: GpsTrackPoint, b: GpsTrackPoint): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(h), sqrt(1 - h))
        return earthRadiusKm * c
    }
}

object CrashDetector {
    /**
     * Emits peak G-force values whenever the hardware accelerometer detects an impact spike above [thresholdG].
     */
    fun impactSpikes(context: Context, thresholdG: Float = 3.2f): Flow<Float> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accel == null) {
            close()
            return@callbackFlow
        }

        var lastTriggerMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt(gx * gx + gy * gy + gz * gz)
                val now = System.currentTimeMillis()
                if (gForce >= thresholdG && now - lastTriggerMs > 8_000L) {
                    lastTriggerMs = now
                    trySend(gForce)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}

object GpxCodec {
    fun buildGpxXml(
        title: String,
        routeSummary: String,
        waypoints: List<Waypoint>,
        trackPoints: List<GpsTrackPoint>
    ): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val safeTitle = escapeXml(title)
        val safeDesc = escapeXml(routeSummary)
        val points = if (trackPoints.isNotEmpty()) {
            trackPoints
        } else {
            // Generate clean waypoint-anchored track coordinates around Bengaluru/India default when exported pre-ride
            waypoints.mapIndexed { idx, _ ->
                GpsTrackPoint(
                    latitude = 12.9716 + idx * 0.085,
                    longitude = 77.5946 + idx * 0.062,
                    altitudeMeters = 890.0 + idx * 45.0,
                    timestampMs = System.currentTimeMillis() + idx * 900_000L
                )
            }.ifEmpty {
                listOf(GpsTrackPoint(12.9716, 77.5946, 920.0))
            }
        }

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<gpx version="1.1" creator="RideCircle Android" xmlns="http://www.topografix.com/GPX/1/1">""")
            appendLine("  <metadata>")
            appendLine("    <name>$safeTitle</name>")
            appendLine("    <desc>$safeDesc</desc>")
            appendLine("  </metadata>")
            waypoints.forEachIndexed { idx, wp ->
                val anchor = points[idx.coerceAtMost(points.lastIndex)]
                appendLine("""  <wpt lat="${anchor.latitude}" lon="${anchor.longitude}">""")
                appendLine("    <name>${escapeXml(wp.name)}</name>")
                appendLine("    <type>${wp.type.name}</type>")
                appendLine("  </wpt>")
            }
            appendLine("  <trk>")
            appendLine("    <name>$safeTitle</name>")
            appendLine("    <trkseg>")
            points.forEach { pt ->
                appendLine("""      <trkpt lat="${pt.latitude}" lon="${pt.longitude}">""")
                appendLine("        <ele>${String.format(Locale.US, "%.1f", pt.altitudeMeters)}</ele>")
                appendLine("        <time>${iso.format(Date(pt.timestampMs))}</time>")
                appendLine("      </trkpt>")
            }
            appendLine("    </trkseg>")
            appendLine("  </trk>")
            appendLine("</gpx>")
        }
    }

    fun parseGpxXml(xml: String): ImportedGpxRoute {
        val nameMatch = Regex("<name>(.*?)</name>", RegexOption.DOT_MATCHES_ALL).find(xml)
        val title = nameMatch?.groupValues?.getOrNull(1)?.trim()?.ifBlank { "Imported GPX Route" } ?: "Imported GPX Route"

        val trkptRegex = Regex("""<trkpt[^>]*lat="([^"]+)"[^>]*lon="([^"]+)"""")
        val points = trkptRegex.findAll(xml).mapNotNull { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lon = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null) GpsTrackPoint(lat, lon) else null
        }.toList()

        val wptRegex = Regex("""<wpt[^>]*lat="([^"]+)"[^>]*lon="([^"]+)"[^>]*>(.*?)</wpt>""", RegexOption.DOT_MATCHES_ALL)
        val waypoints = wptRegex.findAll(xml).mapIndexed { idx, m ->
            val body = m.groupValues[3]
            val wpName = Regex("<name>(.*?)</name>").find(body)?.groupValues?.getOrNull(1)?.trim() ?: "GPX Stop ${idx + 1}"
            val wpTypeStr = Regex("<type>(.*?)</type>").find(body)?.groupValues?.getOrNull(1)?.trim()?.uppercase()
            val wpType = runCatching { WaypointType.valueOf(wpTypeStr ?: "") }.getOrDefault(WaypointType.CHECKPOINT)
            Waypoint(
                id = "gpx_wp_${idx + 1}",
                name = wpName,
                type = wpType,
                distanceKm = (idx + 1) * 20,
                etaLabel = "GPX"
            )
        }.toList()

        var totalKm = 0.0
        for (i in 1 until points.size) {
            totalKm += LiveGpsTracker.haversineKm(points[i - 1], points[i])
        }
        return ImportedGpxRoute(
            title = title,
            distanceKm = totalKm.toInt().coerceAtLeast(if (points.isNotEmpty()) 5 else 0),
            points = points,
            waypoints = waypoints
        )
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")
}

object NativeIntents {
    fun shareText(context: Context, subject: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share via RideCircle"))
        }
    }

    fun openMapsDirections(context: Context, query: String, lat: Double? = null, lng: Double? = null) {
        val uri = if (lat != null && lng != null) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(query)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }.onFailure {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
        }
    }

    fun dialPhone(context: Context, phoneNumber: String) {
        val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
        runCatching { context.startActivity(intent) }
    }

    fun composeSosSms(context: Context, phoneNumber: String, message: String) {
        val cleaned = phoneNumber.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).apply {
            putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            shareText(context, "RideCircle Emergency SOS", message)
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase()
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun buildRideShareBody(ride: Ride): String = buildString {
        appendLine("🏍️ Join my RideCircle ride: ${ride.title}")
        appendLine("Route: ${ride.route}")
        appendLine("When: ${ride.dateLabel} at ${ride.timeLabel}")
        appendLine("Meetup: ${ride.meetingPoint}")
        appendLine("Distance: ${ride.distanceKm} km • ${ride.difficulty.label}")
        append("Open in RideCircle: ridecircle://ride/${ride.id}")
    }

    /**
     * Launches any installed Indian UPI app (GPay, PhonePe, Paytm, BHIM, CRED, etc.) via upi://pay.
     * Returns true if an activity handled the intent, or false if no UPI app is installed.
     */
    fun launchUpiPayment(
        context: Context,
        payeeVpa: String,
        payeeName: String,
        amountInr: Int,
        note: String,
        txnRef: String
    ): Boolean {
        val upiUrl = UpiUriBuilder.buildUpiUri(
            payeeVpa = payeeVpa,
            payeeName = payeeName,
            amountInr = amountInr,
            note = note,
            txnRef = txnRef
        ) ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUrl))
        val pm = context.packageManager
        val canHandle = intent.resolveActivity(pm) != null
        if (!canHandle) return false
        return runCatching {
            context.startActivity(Intent.createChooser(intent, "Pay ₹$amountInr via UPI"))
            true
        }.getOrDefault(false)
    }

    fun shareTextExport(context: Context, title: String, jsonContent: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, jsonContent)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, title))
        }.onFailure {
            shareText(context, title, jsonContent)
        }
    }
}

object DateUtils {
    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun daysUntil(targetIso: String, todayIso: String = todayIso()): Int {
        if (targetIso.isBlank() || targetIso.equals("Lifetime", ignoreCase = true)) return 999
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = sdf.parse(todayIso)?.time ?: System.currentTimeMillis()
            val target = sdf.parse(targetIso.trim())?.time ?: return 999
            ((target - today) / (1000L * 60L * 60L * 24L)).toInt()
        } catch (_: Exception) {
            999
        }
    }
}

object UpiUriBuilder {
    private val vpaRegex = Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9]{2,32}$")

    fun isValidVpa(vpa: String): Boolean = vpaRegex.matches(vpa.trim())

    fun buildUpiUri(
        payeeVpa: String,
        payeeName: String,
        amountInr: Int,
        note: String,
        txnRef: String
    ): String? {
        val cleanVpa = payeeVpa.trim()
        if (!isValidVpa(cleanVpa) || amountInr <= 0) return null
        val cleanName = payeeName.trim().take(60).ifBlank { "RideCircle Partner" }
        val cleanNote = note.trim().take(80).ifBlank { "RideCircle Payment" }
        val cleanRef = txnRef.trim().replace(Regex("[^a-zA-Z0-9\\-]"), "").take(35).ifBlank { "RC${System.currentTimeMillis()}" }
        val amountStr = String.format(Locale.US, "%d.00", amountInr)
        return "upi://pay" +
            "?pa=${encodeQuery(cleanVpa)}" +
            "&pn=${encodeQuery(cleanName)}" +
            "&tr=${encodeQuery(cleanRef)}" +
            "&tn=${encodeQuery(cleanNote)}" +
            "&am=$amountStr" +
            "&cu=INR"
    }

    private fun encodeQuery(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}

