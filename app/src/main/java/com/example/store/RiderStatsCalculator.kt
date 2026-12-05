package com.example.store

import com.example.data.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ComputedRiderStats(
    val totalKm: Int,
    val ridesCount: Int,
    val ridesLed: Int,
    val statesCovered: Int,
    val longestRideKm: Int,
    val currentStreakWeeks: Int,
    val followingCount: Int,
    val vehicleSummary: String
)

/**
 * Computes genuine rider statistics (Total km, Rides, States covered, Weekly streak,
 * Longest ride, Rides led, Following count, and Garage vehicle summary) exclusively
 * from the rider's real rides, published travelogues, vehicles, and follows — never
 * from hardcoded mock rider ("Arjun Menon") values.
 */
object RiderStatsCalculator {

    private val stateKeywords: List<Pair<String, List<String>>> = listOf(
        "Karnataka" to listOf(
            "karnataka", "bengaluru", "bangalore", "mysuru", "mysore", "mangaluru", "mangalore",
            "coorg", "kodagu", "madikeri", "sakleshpur", "chikmagalur", "chikkamagaluru",
            "nandi", "devanahalli", "hampi", "gokarna", "udupi", "hubballi", "hubli",
            "dharwad", "belagavi", "belgaum", "shivamogga", "shimoga", "agumbe", "bisle",
            "kukke", "hassan", "bandipur", "kabini", "br hills", "kanakapura", "ramanagara"
        ),
        "Tamil Nadu" to listOf(
            "tamil nadu", "tamilnadu", "chennai", "coimbatore", "madurai", "ooty", "udhagamandalam",
            "kodaikanal", "yercaud", "yelagiri", "mahabalipuram", "ecr", "rameswaram",
            "kanyakumari", "valparai", "pollachi", "kotagiri", "coonoor", "salem", "hosur",
            "trichy", "tiruchirappalli", "vellore", "nilgiris", "kolli hills", "kari speedway"
        ),
        "Kerala" to listOf(
            "kerala", "kochi", "cochin", "munnar", "wayanad", "thiruvananthapuram", "trivandrum",
            "kozhikode", "calicut", "alleppey", "alappuzha", "thekkady", "varkala", "thrissur",
            "athirappilly", "vagamon", "kannur", "idukki", "palakkad", "fort kochi"
        ),
        "Maharashtra" to listOf(
            "maharashtra", "mumbai", "pune", "lonavala", "khandala", "mahabaleshwar", "panchgani",
            "lavasa", "tamhini", "mulshi", "nashik", "nagpur", "thane", "alibaug", "konkan",
            "ratnagiri", "malvan", "tarkarli", "kolhapur", "satara", "aurangabad", "sambhajinagar",
            "bhandardara", "igatpuri", "malshej", "amboli", "matheran", "karjat", "alibag"
        ),
        "Goa" to listOf("goa", "panaji", "panjim", "margao", "mapusa", "vagator", "anjuna", "palolem", "canacona", "dudhsagar"),
        "Andhra Pradesh" to listOf(
            "andhra pradesh", "andhra", "visakhapatnam", "vizag", "araku", "vijayawada",
            "tirupati", "horsley", "lepakshi", "gandikota", "anantapur", "nellore", "kurnool"
        ),
        "Telangana" to listOf("telangana", "hyderabad", "secunderabad", "warangal", "ananthagiri", "vikarabad", "nagarjuna sagar", "srisailam"),
        "Ladakh" to listOf("ladakh", "leh", "khardung", "pangong", "nubra", "hanle", "umling", "zanskar", "kargil", "tso moriri", "tanglang"),
        "Himachal Pradesh" to listOf(
            "himachal", "shimla", "manali", "spiti", "kaza", "keylong", "jispa", "sarchu",
            "rohtang", "atal tunnel", "kasol", "dharamshala", "mcleodganj", "bir billing",
            "dalhousie", "kinnaur", "kalpa", "chitkul", "narkanda", "tirthan", "baralacha"
        ),
        "Uttarakhand" to listOf(
            "uttarakhand", "dehradun", "rishikesh", "mussoorie", "nainital", "almora", "ranikhet",
            "mukteshwar", "auli", "joshimath", "chamoli", "chopta", "lansdowne", "corbett",
            "munsiyari", "pithoragarh", "haridwar", "tehri", "chakrata", "kedarnath", "badrinath"
        ),
        "Rajasthan" to listOf(
            "rajasthan", "jaipur", "udaipur", "jodhpur", "jaisalmer", "pushkar", "ajmer",
            "mount abu", "bikaner", "chittorgarh", "ranthambore", "kumbhalgarh", "alwar", "kota"
        ),
        "Gujarat" to listOf("gujarat", "ahmedabad", "surat", "vadodara", "rajkot", "kutch", "rann", "bhuj", "gir", "dwarka", "somnath", "saputara", "diu"),
        "Delhi NCR" to listOf("delhi", "new delhi", "gurugram", "gurgaon", "noida", "faridabad", "ghaziabad"),
        "Punjab" to listOf("punjab", "amritsar", "ludhiana", "jalandhar", "patiala", "pathankot", "mohali"),
        "Haryana" to listOf("haryana", "panipat", "ambala", "karnal", "kurukshetra", "morni", "panchkula"),
        "Chandigarh" to listOf("chandigarh"),
        "Jammu & Kashmir" to listOf("jammu", "kashmir", "srinagar", "gulmarg", "pahalgam", "sonamarg", "patnitop", "sinthan"),
        "Uttar Pradesh" to listOf("uttar pradesh", "lucknow", "agra", "varanasi", "kanpur", "prayagraj", "allahabad", "mathura", "vrindavan", "meerut"),
        "Madhya Pradesh" to listOf("madhya pradesh", "bhopal", "indore", "gwalior", "jabalpur", "pachmarhi", "khajuraho", "ujjain", "kanha", "bandhavgarh"),
        "West Bengal" to listOf("west bengal", "kolkata", "darjeeling", "kalimpong", "siliguri", "kurseong", "digha", "mandarmani", "sunderbans"),
        "Sikkim" to listOf("sikkim", "gangtok", "lachung", "lachen", "gurudongmar", "nathula", "pelling", "zulu", "zuluk"),
        "Assam" to listOf("assam", "guwahati", "kaziranga", "tezpur", "dibrugarh", "jorhat", "majuli", "silchar"),
        "Meghalaya" to listOf("meghalaya", "shillong", "cherrapunji", "sohra", "dawki", "mawlynnong"),
        "Arunachal Pradesh" to listOf("arunachal", "tawang", "bomdila", "ziro", "dirang", "bumla", "itanagar", "sela pass"),
        "Nagaland" to listOf("nagaland", "kohima", "dimapur", "dzukou"),
        "Manipur" to listOf("manipur", "imphal", "loktak"),
        "Mizoram" to listOf("mizoram", "aizawl"),
        "Tripura" to listOf("tripura", "agartala"),
        "Odisha" to listOf("odisha", "orissa", "bhubaneswar", "puri", "konark", "chilika", "cuttack", "daringbadi"),
        "Chhattisgarh" to listOf("chhattisgarh", "raipur", "bilaspur", "jagdalpur", "chitrakote"),
        "Jharkhand" to listOf("jharkhand", "ranchi", "jamshedpur", "netarhat", "dhanbad"),
        "Bihar" to listOf("bihar", "patna", "bodh gaya", "rajgir", "nalanda"),
        "Puducherry" to listOf("puducherry", "pondicherry", "auroville", "pondy")
    )

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormats = listOf(
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US),
        SimpleDateFormat("dd MMM yyyy", Locale.US),
        SimpleDateFormat("MMM dd, yyyy", Locale.US),
        SimpleDateFormat("dd/MM/yyyy", Locale.US)
    )

    fun detectStates(text: String): Set<String> {
        val norm = text.trim().lowercase()
        if (norm.isEmpty()) return emptySet()
        val found = linkedSetOf<String>()
        for ((stateName, keywords) in stateKeywords) {
            if (keywords.any { kw -> containsWordOrPhrase(norm, kw) }) {
                found.add(stateName)
            }
        }
        return found
    }

    private fun containsWordOrPhrase(haystack: String, needle: String): Boolean {
        val idx = haystack.indexOf(needle)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !haystack[idx - 1].isLetterOrDigit()
        val endIdx = idx + needle.length
        val afterOk = endIdx == haystack.length || !haystack[endIdx].isLetterOrDigit()
        return beforeOk && afterOk
    }

    fun computeForUser(
        state: RideCircleUiState,
        userId: String = state.currentUserId,
        excludeMockData: Boolean = state.isCloudAuthenticated || !state.settings.showDemoData
    ): ComputedRiderStats {
        val userRides = state.rides.filter { r ->
            (!excludeMockData || r.id !in LocalDataPurgeManager.mockRideIds) &&
                (r.organiserId == userId || r.participants.any { it.userId == userId && it.rsvp == RsvpStatus.GOING })
        }
        val userTravelogues = state.travelogues.filter { t ->
            (!excludeMockData || t.id !in LocalDataPurgeManager.mockTravIds) &&
                t.userId == userId &&
                !t.isDraft
        }

        val travByRideId = userTravelogues
            .filter { !it.rideId.isNullOrBlank() }
            .associateBy { it.rideId!! }
        val countedRideIds = userRides.map { it.id }.toSet()
        val standaloneTravelogues = userTravelogues.filter { it.rideId.isNullOrBlank() || it.rideId !in countedRideIds }

        val rideDistances = userRides.map { r ->
            val linkedTravKm = travByRideId[r.id]?.totalKm ?: 0
            maxOf(r.distanceKm, linkedTravKm).coerceAtLeast(0)
        } + standaloneTravelogues.map { it.totalKm.coerceAtLeast(0) }

        val ridesCount = userRides.size + standaloneTravelogues.size
        val ridesLed = userRides.count { it.organiserId == userId }
        val totalKm = rideDistances.sum()
        val longestRideKm = rideDistances.maxOrNull() ?: 0

        val detectedStates = linkedSetOf<String>()
        userRides.forEach { r ->
            detectedStates += detectStates(r.title)
            detectedStates += detectStates(r.route)
            detectedStates += detectStates(r.meetingPoint)
            r.waypoints.forEach { wp -> detectedStates += detectStates(wp.name) }
        }
        userTravelogues.forEach { t ->
            detectedStates += detectStates(t.title)
            detectedStates += detectStates(t.routeSummary)
            t.days.forEach { day ->
                detectedStates += detectStates(day.routeSegment)
                detectedStates += detectStates(day.title)
            }
        }
        val statesCovered = when {
            detectedStates.isNotEmpty() -> detectedStates.size
            ridesCount > 0 -> {
                val riderCity = state.riderById(userId)?.city.orEmpty()
                detectStates(riderCity).size.coerceAtLeast(1)
            }
            else -> 0
        }

        val currentStreakWeeks = computeStreakWeeks(userRides, userTravelogues)

        val followingCount = state.riders.count { r ->
            r.id != userId &&
                r.isFollowed &&
                (!excludeMockData || r.id !in LocalDataPurgeManager.mockRiderIds)
        }

        val vehicleSummary = state.vehicles
            .filter { v -> v.ownerId == userId && (!excludeMockData || v.id !in LocalDataPurgeManager.mockVehicleIds) }
            .take(2)
            .joinToString(" • ") { v -> "${v.make} ${v.model}".trim().ifBlank { v.name } }

        return ComputedRiderStats(
            totalKm = totalKm,
            ridesCount = ridesCount,
            ridesLed = ridesLed,
            statesCovered = statesCovered,
            longestRideKm = longestRideKm,
            currentStreakWeeks = currentStreakWeeks,
            followingCount = followingCount,
            vehicleSummary = vehicleSummary
        )
    }

    private fun computeStreakWeeks(
        userRides: List<Ride>,
        userTravelogues: List<Travelogue>
    ): Int {
        if (userRides.isEmpty() && userTravelogues.isEmpty()) return 0

        val weekIndices = sortedSetOf<Int>()
        userRides.forEach { r ->
            parseDateToWeekIndex(r.dateLabel)?.let { weekIndices.add(it) }
        }
        userTravelogues.forEach { t ->
            parseRelativeOrDateToWeekIndex(t.createdAt)?.let { weekIndices.add(it) }
        }
        if (weekIndices.isEmpty()) return 1

        // Compute longest consecutive trailing weekly run ending at the most recent activity week
        val sortedDesc = weekIndices.sortedDescending()
        var streak = 1
        for (i in 1 until sortedDesc.size) {
            if (sortedDesc[i - 1] - sortedDesc[i] == 1) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    private fun parseDateToWeekIndex(raw: String): Int? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val parsedDate = runCatching { isoDateFormat.parse(clean) }.getOrNull()
            ?: displayDateFormats.firstNotNullOfOrNull { fmt -> runCatching { fmt.parse(clean) }.getOrNull() }
            ?: return null
        val millisPerWeek = 7L * 24L * 60L * 60L * 1000L
        return (parsedDate.time / millisPerWeek).toInt()
    }

    private fun parseRelativeOrDateToWeekIndex(raw: String): Int? {
        val clean = raw.trim().lowercase()
        if (clean.isEmpty()) return null
        val nowWeek = (System.currentTimeMillis() / (7L * 24L * 60L * 60L * 1000L)).toInt()
        return when {
            clean == "just now" || clean.contains("today") || clean.endsWith("m ago") || clean.endsWith("h ago") -> nowWeek
            clean.contains("day") -> {
                val days = Regex("""(\d+)""").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                nowWeek - (days / 7)
            }
            clean.contains("week") || clean.endsWith("w ago") -> {
                val weeks = Regex("""(\d+)""").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                nowWeek - weeks
            }
            else -> parseDateToWeekIndex(raw)
        }
    }

    /**
     * Applies genuine computed stats and scrubs any legacy Arjun Menon mock bio/social/contact
     * fields on the current user whenever signed into Firebase OR when demo data is disabled.
     */
    fun applyToCurrentUser(state: RideCircleUiState): RideCircleUiState {
        if (!state.isCloudAuthenticated && state.settings.showDemoData) return state
        val uid = state.currentUserId
        val stats = computeForUser(state, uid, excludeMockData = true)

        val updatedRiders = state.riders.map { r ->
            if (r.id != uid) r else {
                val cleanBio = if (MockData.isLegacyMockBio(r.bio)) "" else r.bio
                val cleanEmergency = if (MockData.isLegacyMockEmergencyContact(r.emergencyContact)) "" else r.emergencyContact
                val cleanSocials = MockData.stripLegacyMockSocialLinks(r.socialLinks)
                val cleanFollowers = if (r.followersCount == MockData.DEFAULT_MOCK_USER_FOLLOWERS) 0 else r.followersCount
                r.copy(
                    bio = cleanBio,
                    emergencyContact = cleanEmergency,
                    socialLinks = cleanSocials,
                    vehicleSummary = stats.vehicleSummary,
                    followersCount = cleanFollowers,
                    followingCount = stats.followingCount,
                    totalKm = stats.totalKm,
                    ridesCount = stats.ridesCount,
                    ridesLed = stats.ridesLed,
                    statesCovered = stats.statesCovered,
                    longestRideKm = stats.longestRideKm,
                    currentStreakWeeks = stats.currentStreakWeeks
                )
            }
        }

        val updatedLeaderboard = buildList {
            val others = state.leaderboard.filterNot { it.riderId == uid }
            addAll(others)
            if (stats.totalKm > 0 || stats.ridesCount > 0) {
                add(
                    LeaderboardEntry(
                        riderId = uid,
                        distanceKm = stats.totalKm,
                        ridesCount = stats.ridesCount,
                        statesCovered = stats.statesCovered,
                        weekMultiplier = 1f,
                        monthMultiplier = 1f
                    )
                )
            }
        }.sortedByDescending { it.distanceKm }

        return state.copy(
            riders = updatedRiders,
            leaderboard = updatedLeaderboard
        )
    }
}
