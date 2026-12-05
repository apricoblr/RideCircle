package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class DetectedUserLocation(
    val city: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)

/**
 * Pure-Kotlin Indian city geo-reference catalog used to rank riding circles
 * in the rider's exact city first, followed by geographically nearest cities.
 */
object CityGeoCatalog {

    private val aliasMap: Map<String, String> = mapOf(
        "bangalore" to "Bengaluru",
        "bangalore urban" to "Bengaluru",
        "bangalore rural" to "Bengaluru",
        "bengaluru urban" to "Bengaluru",
        "bengaluru rural" to "Bengaluru",
        "bombay" to "Mumbai",
        "mumbai suburban" to "Mumbai",
        "greater mumbai" to "Mumbai",
        "madras" to "Chennai",
        "calcutta" to "Kolkata",
        "gurgaon" to "Gurugram",
        "cochin" to "Kochi",
        "ernakulam" to "Kochi",
        "mysore" to "Mysuru",
        "trivandrum" to "Thiruvananthapuram",
        "poona" to "Pune",
        "pimpri-chinchwad" to "Pune",
        "mangalore" to "Mangaluru",
        "delhi" to "New Delhi",
        "secunderabad" to "Hyderabad",
        "panjim" to "Goa",
        "panaji" to "Goa",
        "margao" to "Goa"
    )

    private val cityCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "Bengaluru" to (12.9716 to 77.5946),
        "Mysuru" to (12.2958 to 76.6394),
        "Mangaluru" to (12.9141 to 74.8560),
        "Hubballi" to (15.3647 to 75.1240),
        "Chennai" to (13.0827 to 80.2707),
        "Coimbatore" to (11.0168 to 76.9558),
        "Madurai" to (9.9252 to 78.1198),
        "Hyderabad" to (17.3850 to 78.4867),
        "Visakhapatnam" to (17.6868 to 83.2185),
        "Vijayawada" to (16.5062 to 80.6480),
        "Kochi" to (9.9312 to 76.2673),
        "Thiruvananthapuram" to (8.5241 to 76.9366),
        "Kozhikode" to (11.2588 to 75.7804),
        "Goa" to (15.4909 to 73.8278),
        "Pune" to (18.5204 to 73.8567),
        "Mumbai" to (19.0760 to 72.8777),
        "Thane" to (19.2183 to 72.9781),
        "Navi Mumbai" to (19.0330 to 73.0297),
        "Nashik" to (19.9975 to 73.7898),
        "Nagpur" to (21.1458 to 79.0882),
        "Ahmedabad" to (23.0225 to 72.5714),
        "Surat" to (21.1702 to 72.8311),
        "Vadodara" to (22.3072 to 73.1812),
        "Rajkot" to (22.3039 to 70.8022),
        "Jaipur" to (26.9124 to 75.7873),
        "Udaipur" to (24.5854 to 73.7125),
        "Jodhpur" to (26.2389 to 73.0243),
        "New Delhi" to (28.6139 to 77.2090),
        "Gurugram" to (28.4595 to 77.0266),
        "Noida" to (28.5355 to 77.3910),
        "Faridabad" to (28.4089 to 77.3178),
        "Chandigarh" to (30.7333 to 76.7794),
        "Ludhiana" to (30.9010 to 75.8573),
        "Amritsar" to (31.6340 to 74.8723),
        "Dehradun" to (30.3165 to 78.0322),
        "Shimla" to (31.1048 to 77.1734),
        "Kolkata" to (22.5726 to 88.3639),
        "Bhubaneswar" to (20.2961 to 85.8245),
        "Patna" to (25.5941 to 85.1376),
        "Lucknow" to (26.8467 to 80.9462),
        "Indore" to (22.7196 to 75.8577),
        "Bhopal" to (23.2599 to 77.4126),
        "Guwahati" to (26.1445 to 91.7362),
        "Ranchi" to (23.3441 to 85.3096),
        "Raipur" to (21.2514 to 81.6296),
        "Srinagar" to (34.0837 to 74.7973),
        "Leh" to (34.1526 to 77.5771)
    )

    fun normalizeCity(raw: String): String {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return ""
        val lower = cleaned.lowercase(Locale.ROOT)
        aliasMap[lower]?.let { return it }
        cityCoordinates.keys.firstOrNull { it.equals(cleaned, ignoreCase = true) }?.let { return it }
        return cleaned
    }

    fun isSameCity(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return normalizeCity(a).equals(normalizeCity(b), ignoreCase = true)
    }

    fun coordinatesFor(city: String?): Pair<Double, Double>? {
        if (city.isNullOrBlank()) return null
        val normalized = normalizeCity(city)
        return cityCoordinates.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) }?.value
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun distanceKmToGroupCity(
        groupCity: String,
        userCity: String?,
        userLat: Double? = null,
        userLon: Double? = null
    ): Double? {
        if (isSameCity(groupCity, userCity)) return 0.0
        val origin = if (userLat != null && userLon != null) {
            userLat to userLon
        } else {
            coordinatesFor(userCity)
        } ?: return null
        val target = coordinatesFor(groupCity) ?: return null
        return haversineKm(origin.first, origin.second, target.first, target.second)
    }

    fun nearestKnownCity(lat: Double, lon: Double, maxDistanceKm: Double = 300.0): String? {
        val best = cityCoordinates.entries
            .minByOrNull { (_, coords) -> haversineKm(lat, lon, coords.first, coords.second) }
            ?: return null
        val dist = haversineKm(lat, lon, best.value.first, best.value.second)
        return if (dist <= maxDistanceKm) best.key else null
    }
}

object CityLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    suspend fun detectUserCity(context: Context): DetectedUserLocation? {
        if (!hasLocationPermission(context)) return null
        val location = fetchCurrentOrLastLocation(context) ?: return null
        val geocodedCity = reverseGeocodeCity(context, location.latitude, location.longitude)
        val resolvedCity = geocodedCity
            ?.takeIf { it.isNotBlank() }
            ?.let { CityGeoCatalog.normalizeCity(it) }
            ?: CityGeoCatalog.nearestKnownCity(location.latitude, location.longitude)
            ?: return null
        return DetectedUserLocation(
            city = resolvedCity,
            latitude = location.latitude,
            longitude = location.longitude
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentOrLastLocation(context: Context): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val current = withTimeoutOrNull(5_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }
        if (current != null) return current

        return withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }
    }

    private suspend fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        return withTimeoutOrNull(4_000L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<String?> { cont ->
                    runCatching {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                val city = extractCityFromAddress(addresses.firstOrNull())
                                if (cont.isActive) cont.resume(city)
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
                        extractCityFromAddress(addresses?.firstOrNull())
                    }.getOrNull()
                }
            }
        }
    }

    private fun extractCityFromAddress(address: Address?): String? {
        if (address == null) return null
        return address.locality?.takeIf { it.isNotBlank() }
            ?: address.subAdminArea?.takeIf { it.isNotBlank() }
            ?: address.adminArea?.takeIf { it.isNotBlank() }
    }
}
