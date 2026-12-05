package com.example.network

import com.example.data.GaragePlace
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class PlaceSearchBias {
    ANY,
    SERVICE_CENTER,
    SHOWROOM_OR_STORE,
    CITY_OR_AREA,
    ADDRESS_OR_LANDMARK
}

enum class PlaceSource(val badgeLabel: String) {
    GOOGLE_PLACES("Google Places"),
    OPENSTREETMAP("Maps Search"),
    LOCAL_DIRECTORY("RideCircle")
}

data class PlacePrediction(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
    val source: PlaceSource,
    val fallbackDetails: PlaceDetails? = null
)

data class PlaceDetails(
    val placeId: String = "",
    val name: String = "",
    val formattedAddress: String = "",
    val city: String = "",
    val state: String = "",
    val phoneNumber: String = "",
    val websiteUrl: String = "",
    val googleMapsUri: String = "",
    val openingHoursSummary: String = "",
    val types: List<String> = emptyList(),
    val inferredServiceType: String = "Authorized Service",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val source: PlaceSource = PlaceSource.GOOGLE_PLACES
)

/**
 * Live Google Places API (New) v1 client backed by the centrally managed RideCircle Admin
 * API Keys Vault ([ApiKeyVaultManager]).
 *
 * - Zero API keys are baked into the APK; keys are fetched at runtime from Firestore `/apiKeys`.
 * - Enforces Admin kill-switch and daily quota limits automatically.
 * - Reports every autocomplete, Place Details, fallback, and quota-blocked call to `/apiUsageLogs`.
 * - Falls back seamlessly to live OpenStreetMap Nominatim + local RideCircle directory matching.
 */
object GooglePlacesService {

    private const val AUTOCOMPLETE_URL = "https://places.googleapis.com/v1/places:autocomplete"
    private const val PLACE_DETAILS_BASE_URL = "https://places.googleapis.com/v1/places/"
    private const val NOMINATIM_SEARCH_URL = "https://nominatim.openstreetmap.org/search"
    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 8000

    fun configuredApiKey(): String =
        ApiKeyVaultManager.resolveActiveKey(ApiKeyVaultManager.KEY_GOOGLE_PLACES)

    fun isGooglePlacesConfigured(): Boolean = configuredApiKey().isNotEmpty()

    suspend fun autocomplete(
        query: String,
        bias: PlaceSearchBias = PlaceSearchBias.ANY,
        localGarages: List<GaragePlace> = emptyList()
    ): List<PlacePrediction> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val localMatches = matchLocalGarages(trimmed, localGarages)

        val apiKey = configuredApiKey()
        val remoteResults = when {
            apiKey.isNotEmpty() -> {
                val googleList = runCatching { fetchGoogleAutocomplete(trimmed, bias, apiKey) }.getOrNull()
                if (!googleList.isNullOrEmpty()) {
                    googleList
                } else {
                    runCatching { fetchNominatimAutocomplete(trimmed, bias, isFallback = true) }
                        .getOrDefault(emptyList())
                }
            }
            ApiKeyVaultManager.isQuotaBlocked(ApiKeyVaultManager.KEY_GOOGLE_PLACES) -> {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                    provider = "GOOGLE_PLACES",
                    endpoint = "places:autocomplete",
                    status = "QUOTA_BLOCKED",
                    httpStatus = 429,
                    latencyMs = 0,
                    estimatedCostMicros = 0
                )
                runCatching { fetchNominatimAutocomplete(trimmed, bias, isFallback = true) }
                    .getOrDefault(emptyList())
            }
            else -> {
                runCatching { fetchNominatimAutocomplete(trimmed, bias, isFallback = true) }
                    .getOrDefault(emptyList())
            }
        }

        // Deduplicate by normalized primary text while preserving remote Google Places priority
        val combined = LinkedHashMap<String, PlacePrediction>()
        remoteResults.forEach { pred ->
            val key = "${pred.primaryText.lowercase()}|${pred.secondaryText.lowercase()}"
            combined.putIfAbsent(key, pred)
        }
        localMatches.forEach { pred ->
            val key = "${pred.primaryText.lowercase()}|${pred.secondaryText.lowercase()}"
            combined.putIfAbsent(key, pred)
        }
        combined.values.take(7).toList()
    }

    suspend fun fetchPlaceDetails(prediction: PlacePrediction): PlaceDetails = withContext(Dispatchers.IO) {
        prediction.fallbackDetails?.let { return@withContext it }

        val apiKey = configuredApiKey()
        if (prediction.source == PlaceSource.GOOGLE_PLACES && apiKey.isNotEmpty() && prediction.placeId.isNotBlank()) {
            runCatching {
                fetchGooglePlaceDetails(prediction.placeId, apiKey, prediction)
            }.getOrNull()?.let { return@withContext it }
        } else if (prediction.source == PlaceSource.GOOGLE_PLACES && ApiKeyVaultManager.isQuotaBlocked(ApiKeyVaultManager.KEY_GOOGLE_PLACES)) {
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:details",
                status = "QUOTA_BLOCKED",
                httpStatus = 429,
                latencyMs = 0,
                estimatedCostMicros = 0
            )
        }

        // Fallback construct from prediction text
        val fallbackCity = extractCityFromAddress(prediction.secondaryText)
        PlaceDetails(
            placeId = prediction.placeId,
            name = prediction.primaryText,
            formattedAddress = prediction.secondaryText.ifBlank { prediction.primaryText },
            city = fallbackCity,
            googleMapsUri = buildGoogleMapsSearchUrl("${prediction.primaryText} ${prediction.secondaryText}".trim()),
            inferredServiceType = inferServiceType(prediction.primaryText, emptyList()),
            source = prediction.source
        )
    }

    private fun matchLocalGarages(query: String, garages: List<GaragePlace>): List<PlacePrediction> {
        if (garages.isEmpty()) return emptyList()
        val q = query.lowercase()
        return garages
            .filter { g ->
                g.name.lowercase().contains(q) ||
                    g.city.lowercase().contains(q) ||
                    g.address.lowercase().contains(q) ||
                    g.services.any { it.lowercase().contains(q) } ||
                    g.brands.any { it.lowercase().contains(q) }
            }
            .take(3)
            .map { g ->
                PlacePrediction(
                    placeId = "local_${g.id}",
                    primaryText = g.name,
                    secondaryText = listOf(g.address, g.city).filter { it.isNotBlank() }.joinToString(", "),
                    source = PlaceSource.LOCAL_DIRECTORY,
                    fallbackDetails = PlaceDetails(
                        placeId = "local_${g.id}",
                        name = g.name,
                        formattedAddress = g.address,
                        city = g.city,
                        phoneNumber = g.phone,
                        openingHoursSummary = g.hours,
                        googleMapsUri = g.socialLinks["maps"]?.takeIf { it.isNotBlank() }
                            ?: buildGoogleMapsSearchUrl("${g.name}, ${g.address}, ${g.city}"),
                        inferredServiceType = inferServiceType(g.name, g.services + g.type.label),
                        source = PlaceSource.LOCAL_DIRECTORY
                    )
                )
            }
    }

    private fun fetchGoogleAutocomplete(
        query: String,
        bias: PlaceSearchBias,
        apiKey: String
    ): List<PlacePrediction> {
        val startedAt = System.currentTimeMillis()
        val url = URL(AUTOCOMPLETE_URL)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Goog-Api-Key", apiKey)
            setRequestProperty(
                "X-Goog-FieldMask",
                "suggestions.placePrediction.placeId," +
                    "suggestions.placePrediction.text.text," +
                    "suggestions.placePrediction.structuredFormat.mainText.text," +
                    "suggestions.placePrediction.structuredFormat.secondaryText.text"
            )
        }

        val body = JSONObject().apply {
            put("input", query)
            put("languageCode", "en")
            when (bias) {
                PlaceSearchBias.CITY_OR_AREA -> {
                    put("includedPrimaryTypes", JSONArray(listOf("(regions)")))
                }
                else -> Unit
            }
        }

        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
            val code = conn.responseCode
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            if (code !in 200..299) {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                    provider = "GOOGLE_PLACES",
                    endpoint = "places:autocomplete",
                    status = "ERROR",
                    httpStatus = code,
                    latencyMs = latency,
                    estimatedCostMicros = 0
                )
                return emptyList()
            }
            val response = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:autocomplete",
                status = "SUCCESS",
                httpStatus = code,
                latencyMs = latency,
                estimatedCostMicros = ApiKeyVaultManager.COST_PLACES_AUTOCOMPLETE_MICROS
            )
            parseGoogleAutocompleteJson(response)
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:autocomplete",
                status = "ERROR",
                httpStatus = 0,
                latencyMs = latency,
                estimatedCostMicros = 0
            )
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchGooglePlaceDetails(
        placeId: String,
        apiKey: String,
        prediction: PlacePrediction
    ): PlaceDetails? {
        val startedAt = System.currentTimeMillis()
        val encodedId = URLEncoder.encode(placeId, "UTF-8")
        val url = URL("$PLACE_DETAILS_BASE_URL$encodedId")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("X-Goog-Api-Key", apiKey)
            setRequestProperty(
                "X-Goog-FieldMask",
                "id,displayName,formattedAddress,addressComponents,nationalPhoneNumber," +
                    "internationalPhoneNumber,websiteUri,googleMapsUri," +
                    "regularOpeningHours.weekdayDescriptions,types,location"
            )
        }

        return try {
            val code = conn.responseCode
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            if (code !in 200..299) {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                    provider = "GOOGLE_PLACES",
                    endpoint = "places:details",
                    status = "ERROR",
                    httpStatus = code,
                    latencyMs = latency,
                    estimatedCostMicros = 0
                )
                return null
            }
            val response = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:details",
                status = "SUCCESS",
                httpStatus = code,
                latencyMs = latency,
                estimatedCostMicros = ApiKeyVaultManager.COST_PLACES_DETAILS_MICROS
            )
            parseGooglePlaceDetailsJson(response, prediction)
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:details",
                status = "ERROR",
                httpStatus = 0,
                latencyMs = latency,
                estimatedCostMicros = 0
            )
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchNominatimAutocomplete(
        query: String,
        bias: PlaceSearchBias,
        isFallback: Boolean
    ): List<PlacePrediction> {
        val startedAt = System.currentTimeMillis()
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val featureParam = when (bias) {
            PlaceSearchBias.CITY_OR_AREA -> "&featuretype=city"
            else -> ""
        }
        val url = URL(
            "$NOMINATIM_SEARCH_URL?format=json&addressdetails=1&extratags=1&namedetails=1&limit=6$featureParam&q=$encodedQuery"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "RideCircleAndroid/2.4.2 (rider-community-app)")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "en")
        }

        return try {
            val code = conn.responseCode
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            if (code !in 200..299) {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_OPENSTREETMAP,
                    provider = "OPENSTREETMAP",
                    endpoint = "nominatim:search",
                    status = "ERROR",
                    httpStatus = code,
                    latencyMs = latency,
                    estimatedCostMicros = 0
                )
                return emptyList()
            }
            val response = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_OPENSTREETMAP,
                provider = "OPENSTREETMAP",
                endpoint = "nominatim:search",
                status = if (isFallback) "FALLBACK" else "SUCCESS",
                httpStatus = code,
                latencyMs = latency,
                estimatedCostMicros = 0
            )
            parseNominatimJson(response)
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startedAt).toInt()
            ApiKeyVaultManager.recordUsage(
                keyId = ApiKeyVaultManager.KEY_OPENSTREETMAP,
                provider = "OPENSTREETMAP",
                endpoint = "nominatim:search",
                status = "ERROR",
                httpStatus = 0,
                latencyMs = latency,
                estimatedCostMicros = 0
            )
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseGoogleAutocompleteJson(json: String): List<PlacePrediction> {
        val root = JSONObject(json)
        val suggestions = root.optJSONArray("suggestions") ?: return emptyList()
        val results = mutableListOf<PlacePrediction>()
        for (i in 0 until suggestions.length()) {
            val item = suggestions.optJSONObject(i) ?: continue
            val pred = item.optJSONObject("placePrediction") ?: continue
            val placeId = pred.optString("placeId", "").trim()
            val fullText = pred.optJSONObject("text")?.optString("text", "")?.trim().orEmpty()
            val structured = pred.optJSONObject("structuredFormat")
            val mainText = structured?.optJSONObject("mainText")?.optString("text", "")?.trim()
                ?.ifBlank { fullText.substringBefore(",").trim() }
                ?: fullText.substringBefore(",").trim()
            val secondaryText = structured?.optJSONObject("secondaryText")?.optString("text", "")?.trim()
                ?.ifBlank { fullText.substringAfter(",", "").trim() }
                ?: fullText.substringAfter(",", "").trim()

            if (mainText.isNotBlank()) {
                results += PlacePrediction(
                    placeId = placeId,
                    primaryText = mainText,
                    secondaryText = secondaryText,
                    source = PlaceSource.GOOGLE_PLACES
                )
            }
        }
        return results
    }

    internal fun parseGooglePlaceDetailsJson(
        json: String,
        fallbackPrediction: PlacePrediction? = null
    ): PlaceDetails {
        val root = JSONObject(json)
        val id = root.optString("id", fallbackPrediction?.placeId.orEmpty())
        val name = root.optJSONObject("displayName")?.optString("text", "")?.trim()
            ?.ifBlank { fallbackPrediction?.primaryText.orEmpty() }
            ?: fallbackPrediction?.primaryText.orEmpty()
        val formattedAddress = root.optString("formattedAddress", "")
            .ifBlank { fallbackPrediction?.secondaryText.orEmpty() }

        val components = root.optJSONArray("addressComponents")
        val (city, state) = extractCityAndState(components, formattedAddress)

        val phone = root.optString("nationalPhoneNumber", "")
            .ifBlank { root.optString("internationalPhoneNumber", "") }
            .trim()
        val website = root.optString("websiteUri", "").trim()
        val mapsUri = root.optString("googleMapsUri", "")
            .ifBlank { buildGoogleMapsSearchUrl("$name $formattedAddress".trim()) }

        val hoursArray = root.optJSONObject("regularOpeningHours")?.optJSONArray("weekdayDescriptions")
        val hoursSummary = if (hoursArray != null && hoursArray.length() > 0) {
            hoursArray.optString(0, "").trim()
        } else ""

        val typesArray = root.optJSONArray("types")
        val types = buildList {
            if (typesArray != null) {
                for (i in 0 until typesArray.length()) {
                    val t = typesArray.optString(i, "")
                    if (t.isNotBlank()) add(t)
                }
            }
        }

        val locationObj = root.optJSONObject("location")
        val lat = locationObj?.optDouble("latitude")?.takeIf { !it.isNaN() }
        val lng = locationObj?.optDouble("longitude")?.takeIf { !it.isNaN() }

        return PlaceDetails(
            placeId = id,
            name = name,
            formattedAddress = formattedAddress,
            city = city,
            state = state,
            phoneNumber = phone,
            websiteUrl = website,
            googleMapsUri = mapsUri,
            openingHoursSummary = hoursSummary,
            types = types,
            inferredServiceType = inferServiceType(name, types),
            latitude = lat,
            longitude = lng,
            source = PlaceSource.GOOGLE_PLACES
        )
    }

    internal fun parseNominatimJson(json: String): List<PlacePrediction> {
        val array = JSONArray(json)
        val results = mutableListOf<PlacePrediction>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val placeId = obj.optString("place_id", "osm_$i")
            val displayName = obj.optString("display_name", "").trim()
            val explicitName = obj.optString("name", "").trim()
            val primary = explicitName.ifBlank { displayName.substringBefore(",").trim() }
            if (primary.isBlank()) continue

            val secondary = displayName.removePrefix(primary).trimStart(',', ' ').trim()
            val addr = obj.optJSONObject("address")
            val extra = obj.optJSONObject("extratags")

            val city = listOf(
                addr?.optString("city", ""),
                addr?.optString("town", ""),
                addr?.optString("village", ""),
                addr?.optString("state_district", ""),
                addr?.optString("suburb", "")
            ).firstOrNull { !it.isNullOrBlank() }?.trim()
                ?: extractCityFromAddress(displayName)

            val state = addr?.optString("state", "")?.trim().orEmpty()
            val phone = listOf(
                extra?.optString("phone", ""),
                extra?.optString("contact:phone", ""),
                extra?.optString("contact:mobile", "")
            ).firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

            val website = listOf(
                extra?.optString("website", ""),
                extra?.optString("contact:website", "")
            ).firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

            val hours = extra?.optString("opening_hours", "")?.trim().orEmpty()
            val lat = obj.optString("lat", "").toDoubleOrNull()
            val lon = obj.optString("lon", "").toDoubleOrNull()
            val typeTag = obj.optString("type", "")
            val classTag = obj.optString("class", "")
            val types = listOf(typeTag, classTag).filter { it.isNotBlank() }

            val mapsUri = if (lat != null && lon != null) {
                "https://www.google.com/maps/search/?api=1&query=$lat,$lon"
            } else {
                buildGoogleMapsSearchUrl(displayName)
            }

            val details = PlaceDetails(
                placeId = "osm_$placeId",
                name = primary,
                formattedAddress = displayName,
                city = city,
                state = state,
                phoneNumber = phone,
                websiteUrl = website,
                googleMapsUri = mapsUri,
                openingHoursSummary = hours,
                types = types,
                inferredServiceType = inferServiceType(primary, types),
                latitude = lat,
                longitude = lon,
                source = PlaceSource.OPENSTREETMAP
            )

            results += PlacePrediction(
                placeId = "osm_$placeId",
                primaryText = primary,
                secondaryText = secondary,
                source = PlaceSource.OPENSTREETMAP,
                fallbackDetails = details
            )
        }
        return results
    }

    private fun extractCityAndState(components: JSONArray?, fallbackAddress: String): Pair<String, String> {
        var locality = ""
        var adminLevel2 = ""
        var sublocality = ""
        var state = ""

        if (components != null) {
            for (i in 0 until components.length()) {
                val comp = components.optJSONObject(i) ?: continue
                val longText = comp.optString("longText", "").trim()
                val typesArr = comp.optJSONArray("types") ?: continue
                val types = (0 until typesArr.length()).map { typesArr.optString(it) }
                when {
                    "locality" in types -> locality = longText
                    "administrative_area_level_2" in types && adminLevel2.isBlank() -> adminLevel2 = longText
                    "sublocality_level_1" in types && sublocality.isBlank() -> sublocality = longText
                    "administrative_area_level_1" in types && state.isBlank() -> state = longText
                }
            }
        }
        val city = locality.ifBlank { adminLevel2 }.ifBlank { sublocality }.ifBlank { extractCityFromAddress(fallbackAddress) }
        return city to state
    }

    fun extractCityFromAddress(address: String): String {
        val parts = address.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0]

        var hadStateWithPostal = false
        val meaningful = parts.filterNot { segment ->
            val isCountry = segment.equals("India", ignoreCase = true) ||
                segment.equals("United States", ignoreCase = true) ||
                segment.equals("USA", ignoreCase = true)
            val isPostalOnly = segment.matches(Regex("^\\d{5,6}$"))
            val isStateAndPostal = segment.matches(Regex("^[A-Za-z\\s]+\\s\\d{5,6}$"))
            if (isStateAndPostal) hadStateWithPostal = true
            isCountry || isPostalOnly || isStateAndPostal
        }
        return when {
            meaningful.isEmpty() -> parts.first()
            hadStateWithPostal -> meaningful.last()
            meaningful.size >= 2 -> meaningful[meaningful.size - 2]
            else -> meaningful.first()
        }
    }

    fun inferServiceType(placeName: String, types: List<String> = emptyList()): String {
        val combined = (placeName + " " + types.joinToString(" ")).lowercase()
        return when {
            combined.contains("tyre") || combined.contains("tire") || combined.contains("wheel") || combined.contains("battery") ->
                "Tyre / Battery"
            combined.contains("detail") || combined.contains("wash") || combined.contains("spa") || combined.contains("ceramic") || combined.contains("ppf") ->
                "Detailing / Mods"
            combined.contains("authorized") || combined.contains("authorised") || combined.contains("dealer") ||
                combined.contains("showroom") || combined.contains("service center") || combined.contains("service centre") ||
                combined.contains("car_dealer") || combined.contains("motors") ->
                "Authorized Service"
            combined.contains("garage") || combined.contains("workshop") || combined.contains("mechanic") ||
                combined.contains("auto") || combined.contains("car_repair") || combined.contains("custom") ->
                "Independent Garage"
            else -> "Authorized Service"
        }
    }

    fun buildGoogleMapsSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }
}
