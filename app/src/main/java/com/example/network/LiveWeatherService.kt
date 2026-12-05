package com.example.network

import com.example.data.ExtendedMockData
import com.example.data.RideDifficulty
import com.example.data.RouteWeatherAdvisory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val label: String
)

data class LiveWeatherSnapshot(
    val locationLabel: String,
    val currentTempC: Double,
    val feelsLikeC: Double,
    val minTempC: Double,
    val maxTempC: Double,
    val windKmh: Double,
    val humidityPct: Int,
    val rainChancePct: Int,
    val weatherCode: Int,
    val isLiveApi: Boolean,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

object IndianRouteCoordinates {
    private val knownPlaces = listOf(
        "nandi" to GeoPoint(13.3702, 77.6835, "Nandi Hills"),
        "coorg" to GeoPoint(12.4244, 75.7382, "Madikeri / Coorg"),
        "chikmagalur" to GeoPoint(13.3161, 75.7720, "Chikmagalur"),
        "mysuru" to GeoPoint(12.2958, 76.6394, "Mysuru"),
        "mysore" to GeoPoint(12.2958, 76.6394, "Mysuru"),
        "bengaluru" to GeoPoint(12.9716, 77.5946, "Bengaluru"),
        "bangalore" to GeoPoint(12.9716, 77.5946, "Bengaluru"),
        "lonavala" to GeoPoint(18.7557, 73.4091, "Lonavala"),
        "lavasa" to GeoPoint(18.4088, 73.5062, "Lavasa"),
        "pune" to GeoPoint(18.5204, 73.8567, "Pune"),
        "mumbai" to GeoPoint(19.0760, 72.8777, "Mumbai"),
        "goa" to GeoPoint(15.2993, 74.1240, "Goa"),
        "konkan" to GeoPoint(16.9902, 73.3120, "Konkan Coast"),
        "munnar" to GeoPoint(10.0889, 77.0595, "Munnar"),
        "kochi" to GeoPoint(9.9312, 76.2673, "Kochi"),
        "ooty" to GeoPoint(11.4102, 76.6950, "Ooty"),
        "coimbatore" to GeoPoint(11.0168, 76.9558, "Coimbatore"),
        "chennai" to GeoPoint(13.0827, 80.2707, "Chennai"),
        "ecr" to GeoPoint(12.6208, 80.1945, "Mahabalipuram ECR"),
        "hyderabad" to GeoPoint(17.3850, 78.4867, "Hyderabad"),
        "ananthagiri" to GeoPoint(17.3106, 77.8622, "Ananthagiri Hills"),
        "leh" to GeoPoint(34.1526, 77.5771, "Leh / Ladakh"),
        "ladakh" to GeoPoint(34.1526, 77.5771, "Leh / Ladakh"),
        "manali" to GeoPoint(32.2432, 77.1892, "Manali"),
        "spiti" to GeoPoint(32.2461, 78.0349, "Spiti Valley"),
        "chandigarh" to GeoPoint(30.7333, 76.7794, "Chandigarh"),
        "delhi" to GeoPoint(28.6139, 77.2090, "Delhi NCR"),
        "jaipur" to GeoPoint(26.9124, 75.7873, "Jaipur"),
        "udaipur" to GeoPoint(24.5854, 73.7125, "Udaipur"),
        "kolkata" to GeoPoint(22.5726, 88.3639, "Kolkata"),
        "ahmedabad" to GeoPoint(23.0225, 72.5714, "Ahmedabad"),
        "kanakapura" to GeoPoint(12.5462, 77.4199, "Kanakapura"),
        "dd hills" to GeoPoint(13.3746, 77.2131, "Devarayanadurga Hills"),
        "shiradi" to GeoPoint(12.8256, 75.5612, "Shiradi Ghat"),
        "sakleshpur" to GeoPoint(12.9442, 75.7866, "Sakleshpur")
    )

    fun resolveForRouteOrCity(route: String, fallbackCity: String = "Bengaluru"): GeoPoint {
        val hay = "$route $fallbackCity".lowercase(Locale.US)
        knownPlaces.firstOrNull { (key, _) -> hay.contains(key) }?.let { return it.second }
        return GeoPoint(12.9716, 77.5946, fallbackCity.ifBlank { "Bengaluru" })
    }

    /**
     * Generates a clean multi-point coordinate path for a ride route so the interactive map
     * can render a realistic polyline even before live GPS track recording begins.
     */
    fun routePolylinePoints(route: String, meetingPoint: String, waypointCount: Int): List<GeoPoint> {
        val lower = "$route $meetingPoint".lowercase(Locale.US)
        val matched = knownPlaces
            .filter { (key, _) -> lower.contains(key) }
            .map { it.second }
            .distinctBy { it.label }

        if (matched.size >= 2) {
            return interpolatePath(matched.first(), matched.last(), (waypointCount + 2).coerceIn(3, 8))
        }
        val anchor = matched.firstOrNull() ?: GeoPoint(12.9716, 77.5946, "Start")
        val end = GeoPoint(anchor.latitude + 0.14, anchor.longitude + 0.11, "Turnaround")
        return interpolatePath(anchor, end, (waypointCount + 2).coerceIn(3, 7))
    }

    private fun interpolatePath(start: GeoPoint, end: GeoPoint, steps: Int): List<GeoPoint> {
        if (steps <= 2) return listOf(start, end)
        return (0 until steps).map { idx ->
            val t = idx.toDouble() / (steps - 1)
            val curve = kotlin.math.sin(t * Math.PI) * 0.025
            GeoPoint(
                latitude = start.latitude + (end.latitude - start.latitude) * t + curve,
                longitude = start.longitude + (end.longitude - start.longitude) * t - curve * 0.6,
                label = when (idx) {
                    0 -> start.label
                    steps - 1 -> end.label
                    else -> "Checkpoint $idx"
                }
            )
        }
    }
}

/**
 * Real Open-Meteo live weather & road advisory service (HTTPS, zero API key required).
 * Caches responses per rounded lat/lon for 15 minutes and falls back cleanly when offline.
 */
object LiveWeatherService {
    private const val CACHE_TTL_MS = 15 * 60 * 1000L
    private val cache = mutableMapOf<String, LiveWeatherSnapshot>()

    suspend fun fetchRouteAdvisory(
        route: String,
        city: String,
        difficulty: RideDifficulty
    ): Pair<RouteWeatherAdvisory, Boolean> {
        val point = IndianRouteCoordinates.resolveForRouteOrCity(route, city)
        val snapshot = fetchLiveWeather(point)
        return if (snapshot != null) {
            toRouteAdvisory(snapshot, difficulty) to true
        } else {
            ExtendedMockData.weatherAdvisoryForRoute(route, difficulty) to false
        }
    }

    suspend fun fetchLiveWeather(point: GeoPoint): LiveWeatherSnapshot? {
        val cacheKey = String.format(Locale.US, "%.2f,%.2f", point.latitude, point.longitude)
        val now = System.currentTimeMillis()
        synchronized(cache) {
            cache[cacheKey]?.takeIf { now - it.fetchedAtMs < CACHE_TTL_MS }?.let { return it }
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&daily=precipitation_probability_max,temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto",
                    point.latitude,
                    point.longitude
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "RideCircleAndroid/2.4.0")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    parseOpenMeteoJson(body, point.label)?.also { snap ->
                        synchronized(cache) { cache[cacheKey] = snap }
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }

    fun parseOpenMeteoJson(jsonText: String, locationLabel: String): LiveWeatherSnapshot? {
        return runCatching {
            val root = JSONObject(jsonText)
            val current = root.getJSONObject("current")
            val daily = root.optJSONObject("daily")

            val temp = current.getDouble("temperature_2m")
            val feels = current.optDouble("apparent_temperature", temp)
            val humidity = current.optInt("relative_humidity_2m", 60)
            val wind = current.optDouble("wind_speed_10m", 8.0)
            val code = current.optInt("weather_code", 0)

            val rainChance = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, 0) ?: 0
            val maxTemp = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, temp + 4.0) ?: (temp + 4.0)
            val minTemp = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, temp - 4.0) ?: (temp - 4.0)

            LiveWeatherSnapshot(
                locationLabel = locationLabel,
                currentTempC = temp,
                feelsLikeC = feels,
                minTempC = minTemp,
                maxTempC = maxTemp,
                windKmh = wind,
                humidityPct = humidity,
                rainChancePct = rainChance.coerceIn(0, 100),
                weatherCode = code,
                isLiveApi = true
            )
        }.getOrNull()
    }

    fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog / Mist"
        51, 53, 55 -> "Light Drizzle"
        61, 63, 65 -> "Rain Showers"
        71, 73, 75 -> "Snowfall"
        80, 81, 82 -> "Heavy Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable Conditions"
    }

    fun toRouteAdvisory(snapshot: LiveWeatherSnapshot, difficulty: RideDifficulty): RouteWeatherAdvisory {
        val desc = describeWmoCode(snapshot.weatherCode)
        val isWet = snapshot.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99) || snapshot.rainChancePct >= 45
        val isFog = snapshot.weatherCode in listOf(45, 48)
        val isWindy = snapshot.windKmh >= 24.0
        val isHot = snapshot.maxTempC >= 35.0
        val isCaution = isWet || isFog || isWindy || isHot

        val tempStr = "${snapshot.currentTempC.roundToInt()}°C now (${snapshot.minTempC.roundToInt()}°–${snapshot.maxTempC.roundToInt()}°C)"
        val windStr = "${snapshot.windKmh.roundToInt()} km/h wind • ${snapshot.rainChancePct}% rain"
        val visibilityNote = when {
            isFog -> "Reduced visibility in ${snapshot.locationLabel} mist — keep DRLs/aux lights on."
            isWet -> "Wet tarmac & reduced braking grip near ${snapshot.locationLabel} (${snapshot.rainChancePct}% rain chance)."
            isWindy -> "Strong crosswinds (${snapshot.windKmh.roundToInt()} km/h) expected along exposed stretches."
            else -> "Live Open-Meteo telemetry for ${snapshot.locationLabel} • Humidity ${snapshot.humidityPct}%."
        }
        val banner = when {
            snapshot.weatherCode >= 95 -> "Thunderstorm alert: delay departure or shelter off open ridges."
            isWet -> "Pack waterproof rain shell, Pinlock/anti-fog visor & maintain extra braking distance."
            isFog -> "Low-visibility fog advisory: stagger pack formation & use high-vis vests."
            isHot -> "High afternoon heat: hydrate every 45 mins & pack electrolytes."
            difficulty == RideDifficulty.CHALLENGING || difficulty == RideDifficulty.EXTREME ->
                "Good riding weather, but high-exertion terrain: carry puncture kit & hydration."
            else -> "Great live riding weather around ${snapshot.locationLabel} — enjoy the sweep!"
        }
        return RouteWeatherAdvisory(
            condition = "$desc • ${snapshot.locationLabel}",
            tempRangeC = tempStr,
            windKmh = windStr,
            visibilityNote = visibilityNote,
            advisoryBanner = banner,
            isCaution = isCaution
        )
    }
}
