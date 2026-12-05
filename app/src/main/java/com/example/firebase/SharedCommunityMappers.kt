package com.example.firebase

import com.example.data.*
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

/**
 * Shared Firebase/Firestore contract consumed by both the RideCircle Rider App
 * and the separate RideCircle Admin App (Option 2).
 */
object AdminBackendContract {
    const val FIREBASE_PROJECT_ID = "gen-lang-client-0008274098"
    const val SUPER_ADMIN_EMAIL = "aprico.blr@gmail.com"

    // Shared top-level Firestore collections
    const val COL_ADMINS = "admins"
    const val COL_USERS = "users"
    const val COL_GROUPS = "groups"
    const val COL_RIDES = "rides"
    const val COL_EVENTS = "events"
    const val COL_POSTS = "posts"
    const val COL_TRAVELOGUES = "travelogues"
    const val COL_LISTINGS = "listings"
    const val COL_PARTNERS = "partners"
    const val COL_CLUB_MERCH = "clubMerch"
    const val COL_CATALOGS = "catalogs"
    const val COL_REPORTS = "reports"
    const val COL_ANNOUNCEMENTS = "announcements"
    const val COL_AUDIT_LOGS = "adminAuditLogs"
    const val COL_PUBLIC_PROFILES = "publicProfiles"
    const val COL_CHAT_ROOMS = "chatRooms"
    const val COL_LIVE_RIDE_LOCATIONS = "liveRideLocations"
    const val COL_PARTNER_BOOKINGS = "partnerBookings"
    const val COL_API_KEYS = "apiKeys"
    const val COL_API_USAGE_LOGS = "apiUsageLogs"

    // Shared master catalog document IDs & types (/catalogs/{catalogId})
    const val DOC_GEAR_TAXONOMY = "gear_taxonomy"
    const val CATALOG_TYPE_GEAR = "GEAR"
    const val DOC_ACCESSORY_TAXONOMY = "accessory_taxonomy"
    const val CATALOG_TYPE_ACCESSORY = "ACCESSORY"

    // Moderation lifecycle statuses
    const val STATUS_APPROVED = "APPROVED"
    const val STATUS_PUBLISHED = "PUBLISHED"
    const val STATUS_PENDING = "PENDING"
    const val STATUS_HIDDEN = "HIDDEN"
    const val STATUS_REJECTED = "REJECTED"
    const val STATUS_SUSPENDED = "SUSPENDED"

    // Account moderation statuses on /users/{userId}
    const val ACCOUNT_ACTIVE = "ACTIVE"
    const val ACCOUNT_WARNED = "WARNED"
    const val ACCOUNT_SUSPENDED = "SUSPENDED"
    const val ACCOUNT_BANNED = "BANNED"

    // Report statuses
    const val REPORT_OPEN = "OPEN"
    const val REPORT_IN_REVIEW = "IN_REVIEW"
    const val REPORT_RESOLVED = "RESOLVED"
    const val REPORT_DISMISSED = "DISMISSED"

    // Admin roles
    const val ROLE_SUPER_ADMIN = "SUPER_ADMIN"
    const val ROLE_MODERATOR = "MODERATOR"
    const val ROLE_CATALOG_MANAGER = "CATALOG_MANAGER"

    fun isSuperAdminEmail(email: String?): Boolean =
        email?.trim()?.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) == true

    fun sanitizeDocId(rawId: String, fallbackPrefix: String = "doc"): String {
        val cleaned = rawId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "${fallbackPrefix}_${System.currentTimeMillis()}" }
    }
}

data class AdminAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val targetCity: String = "",
    val severity: String = "INFO", // INFO, ADVISORY, ALERT
    val isActive: Boolean = true
)

data class SharedChatRoomData(
    val id: String,
    val roomType: String, // DM, GROUP, RIDE, LISTING
    val title: String,
    val targetId: String,
    val participantIds: List<String>,
    val messages: List<ChatMessage>,
    val lastMessageText: String = "",
    val lastSenderId: String = ""
)

data class ApiKeyConfig(
    val id: String = "",
    val serviceName: String = "",
    val provider: String = "GOOGLE_PLACES", // GOOGLE_PLACES, GOOGLE_MAPS, GEMINI_AI_LOGIC, WEATHER, MAPS_ROUTING, CUSTOM
    val scope: String = "CLIENT_APP",       // CLIENT_APP, ADMIN_ONLY
    val apiKey: String = "",
    val enabled: Boolean = true,
    val dailyQuotaLimit: Int = 0,           // 0 = unlimited
    val monthlyQuotaLimit: Int = 0,         // 0 = unlimited
    val notes: String = "",
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
)

data class ApiUsageLog(
    val id: String = "",
    val keyId: String = "",
    val provider: String = "GOOGLE_PLACES", // GOOGLE_PLACES, OPENSTREETMAP, GOOGLE_MAPS, GEMINI_AI_LOGIC, WEATHER, MAPS_ROUTING, CUSTOM
    val endpoint: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val dateKey: String = "",               // YYYY-MM-DD
    val monthKey: String = "",              // YYYY-MM
    val status: String = "SUCCESS",         // SUCCESS, ERROR, FALLBACK, QUOTA_BLOCKED
    val httpStatus: Int = 200,
    val latencyMs: Int = 0,
    val estimatedCostMicros: Int = 0,       // USD micros ($0.000001)
    val appVersion: String = "",
    val createdAtMs: Long = 0L
)

object SharedCommunityMappers {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun DocumentSnapshot.str(key: String, default: String = ""): String =
        (get(key, est) as? String) ?: default

    private fun DocumentSnapshot.intVal(key: String, default: Int = 0): Int =
        (get(key, est) as? Number)?.toInt() ?: default

    private fun DocumentSnapshot.floatVal(key: String, default: Float = 0f): Float =
        (get(key, est) as? Number)?.toFloat() ?: default

    private fun DocumentSnapshot.boolVal(key: String, default: Boolean = false): Boolean =
        (get(key, est) as? Boolean) ?: default

    private fun DocumentSnapshot.strList(key: String): List<String> {
        val raw = get(key, est)
        return when (raw) {
            is List<*> -> raw.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            is String -> raw.split(",", "|", ";").map { it.trim() }.filter { it.isNotEmpty() }
            else -> emptyList()
        }
    }

    private fun DocumentSnapshot.socialLinksMap(): Map<String, String> {
        val raw = (get("socialLinks", est) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val ks = k as? String ?: return@mapNotNull null
            val vs = v as? String ?: return@mapNotNull null
            ks to vs
        }?.toMap().orEmpty()
        return SocialLinkUtils.sanitizeLinksMap(raw)
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.mapList(key: String): List<Map<String, Any?>> =
        (get(key, est) as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

    private fun Map<String, Any?>.mStr(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.mInt(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.mBool(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    // ---- Announcements ----
    fun docToAnnouncement(doc: DocumentSnapshot): AdminAnnouncement? {
        if (!doc.exists()) return null
        val title = doc.str("title")
        val body = doc.str("body")
        if (title.isBlank() || body.isBlank()) return null
        return AdminAnnouncement(
            id = doc.str("id", doc.id),
            title = title,
            body = body,
            targetCity = doc.str("targetCity"),
            severity = doc.str("severity", "INFO"),
            isActive = doc.boolVal("isActive", true)
        )
    }

    // ---- Shared Groups ----
    fun sharedGroupToMap(
        uid: String,
        group: Group,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(group.id, "grp")
        return mapOf(
            "id" to docId,
            "createdBy" to uid,
            "name" to group.name.trim().take(140).ifBlank { "Riding Circle" },
            "type" to group.type.name,
            "privacy" to group.privacy.name,
            "city" to group.city.trim().take(80).ifBlank { "Bengaluru" },
            "memberCount" to group.memberCount.coerceAtLeast(1),
            "coverImage" to group.coverImage.take(600),
            "description" to group.description.take(1200),
            "rules" to group.rules.take(30),
            "adminIds" to group.adminIds.ifEmpty { listOf(uid) }.take(50),
            "roadCaptainIds" to group.roadCaptainIds.take(50),
            "sweeperIds" to group.sweeperIds.take(50),
            "memberIds" to group.memberIds.ifEmpty { listOf(uid) }.take(500),
            "pendingRequestRiderIds" to group.pendingRequestRiderIds.take(200),
            "isFeatured" to false,
            "socialLinks" to SocialLinkUtils.sanitizeLinksMap(group.socialLinks),
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedGroup(doc: DocumentSnapshot): Group? {
        if (!doc.exists()) return null
        val name = doc.str("name")
        if (name.isBlank()) return null
        val type = runCatching { GroupType.valueOf(doc.str("type", "BIKE")) }.getOrDefault(GroupType.BIKE)
        val privacy = runCatching { GroupPrivacy.valueOf(doc.str("privacy", "PUBLIC")) }.getOrDefault(GroupPrivacy.PUBLIC)
        return Group(
            id = doc.str("id", doc.id),
            name = name,
            type = type,
            privacy = privacy,
            city = doc.str("city", "Bengaluru"),
            memberCount = doc.intVal("memberCount", 1).coerceAtLeast(1),
            coverImage = doc.str("coverImage", "rc://group/${type.name.lowercase()}_${name.lowercase()}"),
            description = doc.str("description"),
            rules = doc.strList("rules").ifEmpty { listOf("Ride safe and wear full protective gear.") },
            adminIds = doc.strList("adminIds"),
            roadCaptainIds = doc.strList("roadCaptainIds"),
            sweeperIds = doc.strList("sweeperIds"),
            memberIds = doc.strList("memberIds"),
            pendingRequestRiderIds = doc.strList("pendingRequestRiderIds"),
            socialLinks = doc.socialLinksMap()
        )
    }

    // ---- Shared Rides ----
    fun sharedRideToMap(
        uid: String,
        ride: Ride,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(ride.id, "ride")
        return mapOf(
            "id" to docId,
            "createdBy" to uid,
            "groupId" to ride.groupId.take(80),
            "organiserId" to ride.organiserId.ifBlank { uid }.take(128),
            "title" to ride.title.trim().take(180).ifBlank { "Community Ride" },
            "route" to ride.route.take(240),
            "dateLabel" to ride.dateLabel.take(60),
            "timeLabel" to ride.timeLabel.take(40),
            "meetingPoint" to ride.meetingPoint.take(160),
            "distanceKm" to ride.distanceKm.coerceAtLeast(0),
            "difficulty" to ride.difficulty.name,
            "ridingStyle" to ride.ridingStyle.take(80),
            "costEstimateInr" to ride.costEstimateInr.coerceAtLeast(0),
            "spotsLeft" to ride.spotsLeft.coerceAtLeast(0),
            "status" to ride.status.name,
            "durationLabel" to ride.durationLabel.take(40),
            "coverImage" to ride.coverImage.take(600),
            "waypoints" to ride.waypoints.take(40).map { w ->
                mapOf(
                    "id" to w.id,
                    "name" to w.name,
                    "type" to w.type.name,
                    "distanceKm" to w.distanceKm,
                    "etaLabel" to w.etaLabel
                )
            },
            "participants" to ride.participants.take(300).map { p ->
                mapOf("userId" to p.userId, "rsvp" to p.rsvp.name)
            },
            "checklist" to ride.checklist.take(40).map { c ->
                mapOf("id" to c.id, "label" to c.label, "isChecked" to c.isChecked)
            },
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedRide(doc: DocumentSnapshot): Ride? {
        if (!doc.exists()) return null
        val title = doc.str("title")
        if (title.isBlank()) return null
        val diff = runCatching { RideDifficulty.valueOf(doc.str("difficulty", "MODERATE")) }.getOrDefault(RideDifficulty.MODERATE)
        val status = runCatching { RideStatus.valueOf(doc.str("status", "UPCOMING")) }.getOrDefault(RideStatus.UPCOMING)
        val parts = doc.mapList("participants").mapNotNull { m ->
            val pUid = m.mStr("userId")
            if (pUid.isBlank()) null
            else RideParticipant(
                userId = pUid,
                rsvp = runCatching { RsvpStatus.valueOf(m.mStr("rsvp", "GOING")) }.getOrDefault(RsvpStatus.GOING)
            )
        }
        return Ride(
            id = doc.str("id", doc.id),
            groupId = doc.str("groupId", "g1"),
            organiserId = doc.str("organiserId", doc.str("createdBy")),
            title = title,
            route = doc.str("route"),
            dateLabel = doc.str("dateLabel"),
            timeLabel = doc.str("timeLabel"),
            meetingPoint = doc.str("meetingPoint"),
            distanceKm = doc.intVal("distanceKm"),
            difficulty = diff,
            ridingStyle = doc.str("ridingStyle"),
            costEstimateInr = doc.intVal("costEstimateInr"),
            waypoints = doc.mapList("waypoints").map { m ->
                Waypoint(
                    id = m.mStr("id", "wp"),
                    name = m.mStr("name"),
                    type = runCatching { WaypointType.valueOf(m.mStr("type", "CHECKPOINT")) }.getOrDefault(WaypointType.CHECKPOINT),
                    distanceKm = m.mInt("distanceKm"),
                    etaLabel = m.mStr("etaLabel")
                )
            },
            participants = parts,
            checklist = doc.mapList("checklist").map { m ->
                ChecklistItem(m.mStr("id", "chk"), m.mStr("label"), m.mBool("isChecked"))
            },
            spotsLeft = doc.intVal("spotsLeft", 10),
            status = status,
            durationLabel = doc.str("durationLabel", "3h 30m"),
            coverImage = doc.str("coverImage")
        )
    }

    // ---- Shared Events ----
    fun sharedEventToMap(
        uid: String,
        event: RideEvent,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(event.id, "evt")
        val cleanPhotos = event.galleryPhotos.take(10).map { it.take(600) }
        val primaryCover = (cleanPhotos.firstOrNull() ?: event.coverImage).take(600)
        return mapOf(
            "id" to docId,
            "createdBy" to uid,
            "organiserId" to event.organiserId.ifBlank { uid }.take(128),
            "title" to event.title.trim().take(180).ifBlank { "Community Event" },
            "type" to event.type.name,
            "dateLabel" to event.dateLabel.take(60),
            "timeLabel" to (event.schedule.firstOrNull()?.time ?: "07:00 AM").take(40),
            "city" to event.city.trim().take(80).ifBlank { "Bengaluru" },
            "venue" to event.venue.take(200),
            "entryFeeInr" to event.feeInr.coerceAtLeast(0),
            "capacity" to event.capacity.coerceAtLeast(1),
            "description" to event.description.take(1500),
            "coverImage" to primaryCover,
            "photos" to cleanPhotos,
            "highlights" to event.schedule.take(30).map { "${it.time}: ${it.title}" },
            "attendeeIds" to event.attendeeIds.take(500),
            "socialLinks" to SocialLinkUtils.sanitizeLinksMap(event.socialLinks),
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedEvent(doc: DocumentSnapshot): RideEvent? {
        if (!doc.exists()) return null
        val title = doc.str("title")
        if (title.isBlank()) return null
        val type = runCatching { EventType.valueOf(doc.str("type", "MEET")) }.getOrDefault(EventType.MEET)
        val highlights = doc.strList("highlights")
        val schedule = if (highlights.isEmpty()) {
            listOf(EventScheduleItem(doc.str("timeLabel", "07:00 AM"), "Main Session"))
        } else {
            highlights.map { line ->
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) EventScheduleItem(parts[0].trim(), parts[1].trim())
                else EventScheduleItem(doc.str("timeLabel", "08:00 AM"), line)
            }
        }
        val photos = doc.strList("photos").filter { it.isNotBlank() }
        val fallbackCover = "rc://event/${type.name.lowercase()}_${title.lowercase()}"
        val coverImage = doc.str("coverImage", photos.firstOrNull() ?: fallbackCover)
            .ifBlank { photos.firstOrNull() ?: fallbackCover }
        val updatedAtMillis = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return RideEvent(
            id = doc.str("id", doc.id),
            title = title,
            type = type,
            venue = doc.str("venue"),
            city = doc.str("city", "Bengaluru"),
            dateLabel = doc.str("dateLabel"),
            feeInr = doc.intVal("entryFeeInr"),
            capacity = doc.intVal("capacity", 50).coerceAtLeast(1),
            attendeeIds = doc.strList("attendeeIds"),
            organiserId = doc.str("organiserId", doc.str("createdBy")),
            coverImage = coverImage,
            description = doc.str("description"),
            schedule = schedule,
            socialLinks = doc.socialLinksMap(),
            photos = if (photos.isNotEmpty()) photos else listOf(coverImage),
            updatedAtMillis = updatedAtMillis
        )
    }

    // ---- Shared Feed Posts ----
    const val AUTO_APPROVED_MODERATOR = "auto_approved"
    const val AUTO_APPROVED_SHOWCASE_NOTE = "Auto-approved Gear/Accessory/Vehicle post"
    const val AUTO_APPROVED_EVENT_POST_NOTE = "Auto-published after event approval"
    const val PRIVATE_GARAGE_HIDDEN_NOTE = "Hidden by rider (Public Garage Visibility OFF)"

    fun eventPostDocId(eventId: String): String =
        "post_event_${AdminBackendContract.sanitizeDocId(eventId, "evt")}"

    fun isEventPostRoute(linkedRoute: String?): Boolean =
        linkedRoute?.trim()?.startsWith("event_detail/", ignoreCase = true) == true

    fun buildFeedPostForEvent(event: RideEvent): FeedPost {
        val timeStr = event.schedule.firstOrNull()?.time?.trim().orEmpty()
        val whenText = listOf(event.dateLabel.trim(), timeStr)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        val locationText = listOf(event.venue.trim(), event.city.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { event.city.ifBlank { "Bengaluru" } }
        val whenSuffix = if (whenText.isNotBlank()) " ($whenText)" else ""
        val primaryImage = event.galleryPhotos.firstOrNull() ?: event.coverImage
        return FeedPost(
            id = eventPostDocId(event.id),
            userId = event.organiserId.ifBlank { "community" },
            groupId = null,
            caption = "Hosting a ${event.type.label} event: ${event.title} at $locationText$whenSuffix.",
            location = locationText,
            imageUrl = primaryImage,
            createdAt = whenText.ifBlank { "Community Event" },
            likesCount = 1,
            linkedRoute = "event_detail/${event.id}",
            linkedLabel = "View Event • ${event.title}",
            updatedAtMillis = event.updatedAtMillis
        )
    }

    fun isAutoApprovedShowcasePostRoute(linkedRoute: String?, caption: String = ""): Boolean {
        val route = linkedRoute?.trim().orEmpty()
        if (route.equals("gear", ignoreCase = true) ||
            route.startsWith("gear_post_detail/", ignoreCase = true) ||
            route.startsWith("gear_detail/", ignoreCase = true) ||
            route.startsWith("accessory_detail/", ignoreCase = true) ||
            route.startsWith("accessory_post_detail/", ignoreCase = true) ||
            route.startsWith("vehicle_detail/", ignoreCase = true) ||
            route.startsWith("vehicle_post_detail/", ignoreCase = true)
        ) {
            return true
        }
        return caption.contains("to my Gear Vault:", ignoreCase = true) ||
            caption.contains("accessory on ", ignoreCase = true) ||
            caption.contains("to my Garage!", ignoreCase = true)
    }

    fun isAutoApprovedShowcasePost(post: FeedPost): Boolean =
        isAutoApprovedShowcasePostRoute(post.linkedRoute, post.caption)

    fun sharedPostToMap(
        uid: String,
        post: FeedPost,
        updatedAtOverride: com.google.firebase.Timestamp? = null,
        initialStatusOverride: String? = null
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(post.id, "post")
        val isShowcase = isAutoApprovedShowcasePost(post)
        val resolvedStatus = initialStatusOverride ?: AdminBackendContract.STATUS_APPROVED
        val safeTimestamp: Any = if (updatedAtOverride != null &&
            updatedAtOverride.seconds <= com.google.firebase.Timestamp.now().seconds
        ) {
            updatedAtOverride
        } else {
            FieldValue.serverTimestamp()
        }
        return buildMap {
            put("id", docId)
            put("userId", uid)
            put("groupId", (post.groupId ?: "").take(80))
            put("caption", post.caption.trim().take(2000).ifBlank { "Ride update" })
            put("location", post.location.take(140))
            put("imageUrl", post.imageUrl.take(600).ifBlank { "rc://post/post_dawn_twisties" })
            put("createdAtLabel", post.createdAt.take(60))
            put("likesCount", post.likesCount.coerceAtLeast(0))
            put("comments", post.comments.take(150).map { c ->
                mapOf("id" to c.id, "userId" to c.userId, "text" to c.text, "timestamp" to c.timestamp)
            })
            put("travelogueId", (post.travelogueId ?: "").take(80))
            put("linkedRoute", (post.linkedRoute ?: "").take(160))
            put("linkedLabel", (post.linkedLabel ?: "").take(160))
            put("isPinned", false)
            put("moderationStatus", resolvedStatus)
            if (isShowcase) {
                put("moderatedBy", AUTO_APPROVED_MODERATOR)
                put(
                    "moderationNote",
                    if (resolvedStatus == AdminBackendContract.STATUS_HIDDEN) PRIVATE_GARAGE_HIDDEN_NOTE
                    else AUTO_APPROVED_SHOWCASE_NOTE
                )
            }
            put("updatedAt", safeTimestamp)
        }
    }

    fun docToSharedPost(doc: DocumentSnapshot): FeedPost? {
        if (!doc.exists()) return null
        val caption = doc.str("caption")
        if (caption.isBlank()) return null
        val updatedAtMillis = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return FeedPost(
            id = doc.str("id", doc.id),
            userId = doc.str("userId"),
            groupId = doc.str("groupId").ifBlank { null },
            caption = caption,
            location = doc.str("location"),
            imageUrl = doc.str("imageUrl", "rc://post/post_dawn_twisties"),
            createdAt = doc.str("createdAtLabel", "Community"),
            likesCount = doc.intVal("likesCount", 1),
            comments = doc.mapList("comments").map { m ->
                PostComment(
                    id = m.mStr("id", "pc"),
                    userId = m.mStr("userId"),
                    text = m.mStr("text"),
                    timestamp = m.mStr("timestamp", "Just now")
                )
            },
            travelogueId = doc.str("travelogueId").ifBlank { null },
            linkedRoute = doc.str("linkedRoute").ifBlank { null },
            linkedLabel = doc.str("linkedLabel").ifBlank { null },
            updatedAtMillis = updatedAtMillis
        )
    }

    // ---- Shared Travelogues ----
    fun sharedTravelogueToMap(
        uid: String,
        trav: Travelogue,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(trav.id, "trav")
        return mapOf(
            "id" to docId,
            "userId" to uid,
            "rideId" to (trav.rideId ?: "").take(80),
            "title" to trav.title.trim().take(200).ifBlank { "Ride Travelogue" },
            "coverImage" to trav.coverImage.take(600),
            "routeSummary" to trav.routeSummary.take(300),
            "totalKm" to trav.totalKm.coerceAtLeast(0),
            "days" to trav.days.take(40).ifEmpty {
                listOf(TravelogueDay(1, "Day 1", trav.routeSummary, trav.title, trav.coverImage))
            }.map { d ->
                mapOf(
                    "dayNumber" to d.dayNumber,
                    "title" to d.title,
                    "routeSegment" to d.routeSegment,
                    "story" to d.story,
                    "photoUrl" to d.photoUrl
                )
            },
            "likesCount" to trav.likesCount.coerceAtLeast(0),
            "isDraft" to trav.isDraft,
            "isFeatured" to false,
            "createdAtLabel" to trav.createdAt.take(60),
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedTravelogue(doc: DocumentSnapshot): Travelogue? {
        if (!doc.exists()) return null
        val title = doc.str("title")
        if (title.isBlank()) return null
        val days = doc.mapList("days").map { m ->
            TravelogueDay(
                dayNumber = m.mInt("dayNumber", 1),
                title = m.mStr("title"),
                routeSegment = m.mStr("routeSegment"),
                story = m.mStr("story"),
                photoUrl = m.mStr("photoUrl", "rc://post/post_mountain_pass")
            )
        }
        return Travelogue(
            id = doc.str("id", doc.id),
            userId = doc.str("userId"),
            rideId = doc.str("rideId").ifBlank { null },
            title = title,
            coverImage = doc.str("coverImage", "rc://post/post_mountain_pass"),
            routeSummary = doc.str("routeSummary"),
            totalKm = doc.intVal("totalKm"),
            days = days,
            likesCount = doc.intVal("likesCount", 1),
            isDraft = doc.boolVal("isDraft"),
            createdAt = doc.str("createdAtLabel", "Community")
        )
    }

    // ---- Shared Marketplace Listings ----
    fun sharedListingToMap(
        uid: String,
        listing: MarketplaceListing,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(listing.id, "lst")
        val ruleStatus = if (listing.status == ListingStatus.SOLD) "SOLD" else "AVAILABLE"
        return mapOf(
            "id" to docId,
            "sellerId" to uid,
            "title" to listing.title.trim().take(180).ifBlank { "Marketplace Item" },
            "category" to listing.category.name,
            "priceInr" to listing.priceInr.coerceAtLeast(0),
            "negotiable" to listing.isNegotiable,
            "city" to listing.city.trim().take(80).ifBlank { "Bengaluru" },
            "condition" to listing.condition.take(60),
            "description" to listing.description.take(1500),
            "photos" to listing.photos.take(15),
            "status" to ruleStatus,
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedListing(doc: DocumentSnapshot): MarketplaceListing? {
        if (!doc.exists()) return null
        val title = doc.str("title")
        if (title.isBlank()) return null
        val cat = runCatching { ListingCategory.valueOf(doc.str("category", "GEAR")) }.getOrDefault(ListingCategory.GEAR)
        val status = if (doc.str("status") == "SOLD") ListingStatus.SOLD else ListingStatus.ACTIVE
        return MarketplaceListing(
            id = doc.str("id", doc.id),
            sellerId = doc.str("sellerId"),
            title = title,
            category = cat,
            priceInr = doc.intVal("priceInr"),
            year = 2024,
            city = doc.str("city", "Bengaluru"),
            condition = doc.str("condition", "Good"),
            specs = "",
            description = doc.str("description"),
            photos = doc.strList("photos").ifEmpty { listOf("rc://mkt/${cat.name.lowercase()}_${title.lowercase()}") },
            isNegotiable = doc.boolVal("negotiable", true),
            status = status
        )
    }

    // ---- Shared Partners / Garages / Showrooms ----
    fun sharedPartnerToMap(
        uid: String,
        partner: GaragePlace,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(partner.id, "prt")
        return mapOf(
            "id" to docId,
            "createdBy" to uid,
            "ownerUserId" to (partner.ownerUserId ?: if (isSuperAdmin && (docId.startsWith("re_") || docId.startsWith("rynox_"))) "" else uid).take(128),
            "name" to partner.name.trim().take(160).ifBlank { "Partner Store" },
            "type" to partner.type.name,
            "roles" to partner.effectiveRoles.take(10).map { it.name },
            "tagline" to partner.tagline.take(200),
            "state" to partner.effectiveState.take(80),
            "city" to partner.city.trim().take(80).ifBlank { "Bengaluru" },
            "address" to partner.address.take(300),
            "phone" to partner.phone.take(40),
            "websiteUrl" to partner.websiteUrl.take(250),
            "brands" to partner.brands.take(60),
            "services" to partner.services.take(60),
            "hours" to partner.hours.take(100),
            "isOpenNow" to partner.isOpenNow,
            "isOnlineStore" to partner.isOnlineStore,
            "testRidesAvailable" to partner.testRidesAvailable,
            "financeAvailable" to partner.financeAvailable,
            "isVerifiedPartner" to isSuperAdmin,
            "rating" to partner.rating.toDouble().coerceIn(0.0, 5.0),
            "reviewCount" to partner.reviewCount.coerceAtLeast(0),
            "distanceKm" to partner.distanceKm.toDouble().coerceAtLeast(0.0),
            "photoUrl" to partner.photoUrl.take(600),
            "products" to partnerProductsToMaps(partner.products),
            "showroomUnits" to showroomUnitsToMaps(partner.showroomUnits),
            "serviceMenu" to partnerServicesToMaps(partner.serviceMenu),
            "socialLinks" to SocialLinkUtils.mergeWithWebsite(partner.socialLinks, partner.websiteUrl),
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun ownedPartnerUpdateMap(partner: GaragePlace): Map<String, Any> = mapOf(
        "name" to partner.name.trim().take(160).ifBlank { "Partner Store" },
        "tagline" to partner.tagline.take(200),
        "state" to partner.effectiveState.take(80),
        "city" to partner.city.trim().take(80).ifBlank { "Bengaluru" },
        "address" to partner.address.take(300),
        "phone" to partner.phone.take(40),
        "websiteUrl" to partner.websiteUrl.take(250),
        "brands" to partner.brands.take(60),
        "services" to partner.services.take(60),
        "hours" to partner.hours.take(100),
        "isOpenNow" to partner.isOpenNow,
        "isOnlineStore" to partner.isOnlineStore,
        "testRidesAvailable" to partner.testRidesAvailable,
        "financeAvailable" to partner.financeAvailable,
        "photoUrl" to partner.photoUrl.take(600),
        "products" to partnerProductsToMaps(partner.products),
        "showroomUnits" to showroomUnitsToMaps(partner.showroomUnits),
        "serviceMenu" to partnerServicesToMaps(partner.serviceMenu),
        "socialLinks" to SocialLinkUtils.mergeWithWebsite(partner.socialLinks, partner.websiteUrl),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun partnerProductsToMaps(items: List<PartnerProductItem>): List<Map<String, Any>> =
        items.take(120).map { p ->
            mapOf(
                "id" to p.id,
                "domain" to p.domain.name,
                "categoryName" to p.categoryName,
                "subCategory" to p.subCategory,
                "brand" to p.brand,
                "productName" to p.productName,
                "priceInr" to p.priceInr,
                "mrpInr" to p.mrpInr,
                "stockStatus" to p.stockStatus.name,
                "specsSummary" to p.specsSummary,
                "isOnlineAvailable" to p.isOnlineAvailable,
                "isInStoreAvailable" to p.isInStoreAvailable,
                "compatibleVehicleTypes" to p.compatibleVehicleTypes.map { it.name },
                "compatibleMakes" to p.compatibleMakes.take(20),
                "photos" to p.photos.take(5)
            )
        }

    private fun showroomUnitsToMaps(units: List<ShowroomVehicleUnit>): List<Map<String, Any>> =
        units.take(80).map { u ->
            mapOf(
                "id" to u.id,
                "vehicleType" to u.vehicleType.name,
                "make" to u.make,
                "model" to u.model,
                "variant" to u.variant,
                "year" to u.year,
                "isUsed" to u.isUsed,
                "priceInr" to u.priceInr,
                "odometerKm" to u.odometerKm,
                "previousOwnersCount" to u.previousOwnersCount,
                "testRideAvailable" to u.testRideAvailable,
                "availabilityLabel" to u.availabilityLabel,
                "specsSummary" to u.specsSummary,
                "highlights" to u.highlights,
                "photos" to u.photos.take(5)
            )
        }

    private fun partnerServicesToMaps(services: List<PartnerServiceItem>): List<Map<String, Any>> =
        services.take(80).map { s ->
            mapOf(
                "id" to s.id,
                "category" to s.category.name,
                "title" to s.title,
                "description" to s.description,
                "priceFromInr" to s.priceFromInr,
                "priceToInr" to s.priceToInr,
                "estimatedDuration" to s.estimatedDuration,
                "warrantyNote" to s.warrantyNote
            )
        }

    fun parseGarageType(raw: String): GarageType {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return GarageType.SERVICE_CENTER
        runCatching { return GarageType.valueOf(cleaned.uppercase().replace(' ', '_').replace('-', '_')) }
        val lower = cleaned.lowercase()
        return when {
            "showroom" in lower || "dealer" in lower -> GarageType.SHOWROOM
            "towing" in lower || "breakdown" in lower || "rsa" in lower || "rescue" in lower -> GarageType.TOWING
            "tyre" in lower || "tire" in lower || "alignment" in lower -> GarageType.TYRE
            "detail" in lower || "ppf" in lower || "ceramic" in lower -> GarageType.DETAILING
            "workshop" in lower || "service" in lower || "mechanic" in lower || "garage" in lower -> GarageType.SERVICE_CENTER
            "store" in lower || "gear" in lower || "accessor" in lower -> GarageType.GEAR_STORE
            "custom" in lower || "mod" in lower || "shop" in lower -> GarageType.CUSTOM_SHOP
            else -> GarageType.SERVICE_CENTER
        }
    }

    fun parsePartnerRoles(rawRoles: List<String>): List<PartnerRole> =
        rawRoles.mapNotNull { raw ->
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) return@mapNotNull null
            runCatching { return@mapNotNull PartnerRole.valueOf(cleaned.uppercase().replace(' ', '_')) }
            val lower = cleaned.lowercase()
            when {
                "showroom" in lower || "dealer" in lower -> PartnerRole.SHOWROOM
                "tow" in lower || "breakdown" in lower || "rescue" in lower || "rsa" in lower -> PartnerRole.TOWING
                "workshop" in lower || "service" in lower || "mechanic" in lower || "garage" in lower -> PartnerRole.MECHANIC
                "store" in lower || "shop" in lower || "gear" in lower || "accessor" in lower -> PartnerRole.STORE
                else -> null
            }
        }.distinct()

    fun isPartnerApprovedOrPublished(doc: DocumentSnapshot): Boolean {
        if (!doc.exists()) return false
        val modStatus = doc.str("moderationStatus").trim().uppercase()
        val status = doc.str("status").trim().uppercase()
        if (modStatus in setOf("REJECTED", "SUSPENDED", "PENDING", "ARCHIVED", "DELETED") ||
            status in setOf("REJECTED", "SUSPENDED", "PENDING", "ARCHIVED", "DELETED")
        ) {
            return false
        }
        val approvedSet = setOf("APPROVED", "PUBLISHED", "ACTIVE", "LIVE")
        return modStatus in approvedSet ||
            status in approvedSet ||
            doc.boolVal("isPublished", false) ||
            doc.boolVal("approved", false)
    }

    fun docToSharedPartner(doc: DocumentSnapshot): GaragePlace? {
        if (!doc.exists()) return null
        val name = doc.str("name")
            .ifBlank { doc.str("storeName") }
            .ifBlank { doc.str("businessName") }
            .ifBlank { doc.str("shopName") }
            .ifBlank { doc.str("title") }
            .ifBlank { doc.str("displayName") }
            .trim()
        if (name.isBlank()) return null
        val rawType = doc.str("type")
            .ifBlank { doc.str("category") }
            .ifBlank { doc.str("partnerType") }
        val type = parseGarageType(rawType)
        val roles = parsePartnerRoles(doc.strList("roles"))
        val products = runCatching {
            doc.mapList("products").map { m ->
                PartnerProductItem(
                    id = m.mStr("id", "pp"),
                    domain = runCatching { ProductDomain.valueOf(m.mStr("domain", "RIDING_GEAR")) }.getOrDefault(ProductDomain.RIDING_GEAR),
                    categoryName = m.mStr("categoryName", "Gear"),
                    subCategory = m.mStr("subCategory", "General"),
                    brand = m.mStr("brand"),
                    productName = m.mStr("productName", "Item"),
                    priceInr = m.mInt("priceInr"),
                    mrpInr = m.mInt("mrpInr"),
                    stockStatus = runCatching { StockStatus.valueOf(m.mStr("stockStatus", "IN_STOCK")) }.getOrDefault(StockStatus.IN_STOCK),
                    specsSummary = m.mStr("specsSummary"),
                    isOnlineAvailable = m.mBool("isOnlineAvailable", true),
                    isInStoreAvailable = m.mBool("isInStoreAvailable", true),
                    compatibleVehicleTypes = (m["compatibleVehicleTypes"] as? List<*>)
                        ?.mapNotNull { runCatching { VehicleType.valueOf(it.toString().uppercase()) }.getOrNull() }
                        ?.ifEmpty { listOf(VehicleType.BIKE) }
                        ?: listOf(VehicleType.BIKE),
                    compatibleMakes = (m["compatibleMakes"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
                    photos = (m["photos"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                )
            }
        }.getOrDefault(emptyList())
        val showroomUnits = runCatching {
            doc.mapList("showroomUnits").map { m ->
                ShowroomVehicleUnit(
                    id = m.mStr("id", "su"),
                    vehicleType = runCatching { VehicleType.valueOf(m.mStr("vehicleType", "BIKE").uppercase()) }.getOrDefault(VehicleType.BIKE),
                    make = m.mStr("make"),
                    model = m.mStr("model"),
                    variant = m.mStr("variant"),
                    year = m.mInt("year", 2025),
                    isUsed = m.mBool("isUsed"),
                    priceInr = m.mInt("priceInr"),
                    odometerKm = m.mInt("odometerKm"),
                    previousOwnersCount = m.mInt("previousOwnersCount"),
                    testRideAvailable = m.mBool("testRideAvailable", true),
                    availabilityLabel = m.mStr("availabilityLabel", "In Stock"),
                    specsSummary = m.mStr("specsSummary"),
                    highlights = m.mStr("highlights"),
                    photos = (m["photos"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                )
            }
        }.getOrDefault(emptyList())
        val serviceMenu = runCatching {
            doc.mapList("serviceMenu").map { m ->
                PartnerServiceItem(
                    id = m.mStr("id", "ps"),
                    category = runCatching { ServicePackageCategory.valueOf(m.mStr("category", "PERIODIC").uppercase()) }.getOrDefault(ServicePackageCategory.PERIODIC),
                    title = m.mStr("title", "Service Package"),
                    description = m.mStr("description"),
                    priceFromInr = m.mInt("priceFromInr"),
                    priceToInr = m.mInt("priceToInr"),
                    estimatedDuration = m.mStr("estimatedDuration", "2 hrs"),
                    warrantyNote = m.mStr("warrantyNote")
                )
            }
        }.getOrDefault(emptyList())
        val phone = doc.str("phone")
            .ifBlank { doc.str("contactPhone") }
            .ifBlank { doc.str("mobile") }
        val address = doc.str("address")
            .ifBlank { doc.str("fullAddress") }
            .ifBlank { doc.str("location") }
        val websiteUrl = doc.str("websiteUrl")
            .ifBlank { doc.str("website") }
        val photoUrl = doc.str("photoUrl")
            .ifBlank { doc.str("imageUrl") }
            .ifBlank { doc.str("coverImage") }
            .ifBlank { "rc://gar_${type.name.lowercase()}_${name.lowercase().replace(" ", "_")}" }

        return GaragePlace(
            id = doc.str("id").ifBlank { doc.id },
            name = name,
            type = type,
            city = doc.str("city", "Bengaluru").ifBlank { "Bengaluru" },
            address = address,
            phone = phone,
            brands = doc.strList("brands").ifEmpty { listOf("All Brands") },
            services = doc.strList("services").ifEmpty { listOf(type.label) },
            hours = doc.str("hours", "9:30 AM – 7:30 PM").ifBlank { "9:30 AM – 7:30 PM" },
            isOpenNow = doc.boolVal("isOpenNow", true),
            rating = doc.floatVal("rating", 4.5f),
            reviewCount = doc.intVal("reviewCount"),
            distanceKm = doc.floatVal("distanceKm", 3.0f),
            photoUrl = photoUrl,
            reviews = emptyList(),
            ownerUserId = doc.str("ownerUserId").ifBlank { null },
            roles = roles,
            tagline = doc.str("tagline"),
            websiteUrl = websiteUrl,
            isOnlineStore = doc.boolVal("isOnlineStore"),
            isVerifiedPartner = doc.boolVal("isVerifiedPartner", true),
            testRidesAvailable = doc.boolVal("testRidesAvailable"),
            financeAvailable = doc.boolVal("financeAvailable"),
            products = products,
            showroomUnits = showroomUnits,
            serviceMenu = serviceMenu,
            state = doc.str("state"),
            socialLinks = runCatching { doc.socialLinksMap() }.getOrDefault(emptyMap())
        )
    }

    // ---- Shared Club Merch ----
    fun sharedClubMerchToMap(
        uid: String,
        merch: ClubMerchItem,
        isSuperAdmin: Boolean
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(merch.id, "merch")
        val groupId = AdminBackendContract.sanitizeDocId(merch.groupId, "grp")
        return mapOf(
            "id" to docId,
            "groupId" to groupId,
            "createdBy" to uid,
            "name" to merch.name.trim().take(140).ifBlank { "Club Merch" },
            "category" to merch.category.name,
            "availability" to merch.availability.name,
            "priceInr" to merch.priceInr.coerceAtLeast(0),
            "sizes" to merch.sizes.take(20),
            "stockLeft" to merch.stockLeft.coerceAtLeast(0),
            "photoUrl" to merch.photoUrl.take(600),
            "description" to merch.description.take(600),
            "eligibilityNote" to merch.eligibilityNote.take(200),
            "moderationStatus" to if (isSuperAdmin) AdminBackendContract.STATUS_APPROVED else AdminBackendContract.STATUS_PENDING,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToSharedClubMerch(doc: DocumentSnapshot): ClubMerchItem? {
        if (!doc.exists()) return null
        val name = doc.str("name")
        if (name.isBlank()) return null
        val cat = runCatching { MerchCategory.valueOf(doc.str("category", "TSHIRT")) }.getOrDefault(MerchCategory.TSHIRT)
        val avail = runCatching { MerchAvailability.valueOf(doc.str("availability", "FOR_SALE")) }.getOrDefault(MerchAvailability.FOR_SALE)
        return ClubMerchItem(
            id = doc.str("id", doc.id),
            groupId = doc.str("groupId"),
            name = name,
            category = cat,
            availability = avail,
            priceInr = doc.intVal("priceInr"),
            sizes = doc.strList("sizes").ifEmpty { listOf("Free Size") },
            stockLeft = doc.intVal("stockLeft", 1),
            description = doc.str("description"),
            eligibilityNote = doc.str("eligibilityNote"),
            photoUrl = doc.str("photoUrl")
        )
    }

    // ---- Moderation Reports ----
    fun moderationReportToMap(
        reportId: String,
        reporterId: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(reportId, "rep")
        val normalizedType = targetType.uppercase().takeIf {
            it in setOf("USER", "POST", "GROUP", "RIDE", "EVENT", "LISTING", "PARTNER", "REVIEW", "TRAVELOGUE")
        } ?: "USER"
        return mapOf(
            "id" to docId,
            "reporterId" to reporterId,
            "targetType" to normalizedType,
            "targetId" to targetId.trim().take(128).ifBlank { "unknown" },
            "reason" to reason.trim().take(200).ifBlank { "Policy violation" },
            "details" to details.trim().take(1200),
            "status" to AdminBackendContract.REPORT_OPEN,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    // ---- Public Rider Profiles ----
    fun publicProfileToMap(uid: String, rider: Rider): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to rider.name.trim().take(120).ifBlank { "RideCircle Rider" },
        "city" to rider.city.trim().take(80).ifBlank { "Bengaluru" },
        "avatarInitials" to rider.avatarInitials.trim().take(6).ifBlank { "RC" },
        "photoUrl" to rider.avatarUrl.take(600),
        "bio" to rider.bio.trim().take(500),
        "vehicleSummary" to rider.vehicleSummary.trim().take(160),
        "riderStyle" to rider.riderStyle.trim().take(80),
        "socialLinks" to if (rider.showSocialLinks) SocialLinkUtils.sanitizeLinksMap(rider.socialLinks) else emptyMap<String, String>(),
        "showSocialLinks" to rider.showSocialLinks,
        "privateGarage" to rider.privateGarage,
        "totalKm" to rider.totalKm.coerceAtLeast(0),
        "ridesCount" to rider.ridesCount.coerceAtLeast(0),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToPublicProfile(doc: DocumentSnapshot): Rider? {
        if (!doc.exists()) return null
        val uid = doc.str("userId", doc.id)
        val name = doc.str("displayName")
        if (uid.isBlank() || name.isBlank()) return null
        val initials = doc.str("avatarInitials").ifBlank {
            name.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "RC" }
        }
        val rawBio = doc.str("bio")
        val cleanBio = if (MockData.isLegacyMockBio(rawBio)) "" else rawBio
        return Rider(
            id = uid,
            name = name,
            city = doc.str("city", "Bengaluru"),
            avatarInitials = initials,
            avatarUrl = doc.str("photoUrl"),
            bio = cleanBio,
            vehicleSummary = doc.str("vehicleSummary"),
            riderStyle = doc.str("riderStyle", "Touring"),
            followersCount = 0,
            followingCount = 0,
            isFollowed = false,
            privateGarage = doc.boolVal("privateGarage", false),
            totalKm = doc.intVal("totalKm"),
            ridesCount = doc.intVal("ridesCount"),
            socialLinks = MockData.stripLegacyMockSocialLinks(doc.socialLinksMap()),
            showSocialLinks = doc.boolVal("showSocialLinks", true)
        )
    }

    // ---- Shared Multi-User Chat Rooms ----
    fun chatRoomToMap(room: SharedChatRoomData): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(room.id, "chat")
        val trimmedMsgs = room.messages.takeLast(200)
        return mapOf(
            "id" to docId,
            "roomType" to room.roomType,
            "title" to room.title.trim().take(160),
            "targetId" to room.targetId.trim().take(128).ifBlank { docId },
            "participantIds" to room.participantIds.distinct().take(200),
            "messages" to trimmedMsgs.map { m ->
                buildMap<String, Any> {
                    put("id", m.id)
                    put("senderId", m.senderId)
                    put("text", m.text.take(800))
                    put("timestamp", m.timestamp)
                    m.offerAmountInr?.let { put("offerAmountInr", it) }
                    if (m.isCounterOffer) put("isCounterOffer", true)
                }
            },
            "lastMessageText" to (trimmedMsgs.lastOrNull()?.text ?: room.lastMessageText).take(500),
            "lastSenderId" to (trimmedMsgs.lastOrNull()?.senderId ?: room.lastSenderId).take(128),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToChatRoom(doc: DocumentSnapshot): SharedChatRoomData? {
        if (!doc.exists()) return null
        val id = doc.str("id", doc.id)
        val roomType = doc.str("roomType", "GROUP")
        val messages = doc.mapList("messages").map { m ->
            ChatMessage(
                id = m.mStr("id", "msg"),
                senderId = m.mStr("senderId"),
                text = m.mStr("text"),
                timestamp = m.mStr("timestamp", "Just now"),
                offerAmountInr = (m["offerAmountInr"] as? Number)?.toInt(),
                isCounterOffer = m.mBool("isCounterOffer")
            )
        }
        return SharedChatRoomData(
            id = id,
            roomType = roomType,
            title = doc.str("title"),
            targetId = doc.str("targetId", id),
            participantIds = doc.strList("participantIds"),
            messages = messages,
            lastMessageText = doc.str("lastMessageText"),
            lastSenderId = doc.str("lastSenderId")
        )
    }

    // ---- Live Ride Pack GPS ----
    fun liveLocationToMap(loc: LivePackMemberLocation): Map<String, Any> = mapOf(
        "userId" to loc.userId,
        "rideId" to AdminBackendContract.sanitizeDocId(loc.rideId, "ride"),
        "riderName" to loc.riderName.trim().take(120).ifBlank { "Rider" },
        "avatarInitials" to loc.avatarInitials.trim().take(6).ifBlank { "RC" },
        "latitude" to loc.latitude.coerceIn(-90.0, 90.0),
        "longitude" to loc.longitude.coerceIn(-180.0, 180.0),
        "speedKmh" to loc.speedKmh.coerceIn(0, 350),
        "status" to loc.status.takeIf { it in setOf("RIDING", "STOPPED", "FALLING_BEHIND", "SOS") }.orEmpty().ifBlank { "RIDING" },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToLiveLocation(doc: DocumentSnapshot): LivePackMemberLocation? {
        if (!doc.exists()) return null
        val lat = (doc.get("latitude", est) as? Number)?.toDouble() ?: return null
        val lng = (doc.get("longitude", est) as? Number)?.toDouble() ?: return null
        return LivePackMemberLocation(
            userId = doc.str("userId", doc.id),
            rideId = doc.str("rideId"),
            riderName = doc.str("riderName", "Rider"),
            avatarInitials = doc.str("avatarInitials", "RC"),
            latitude = lat,
            longitude = lng,
            speedKmh = doc.intVal("speedKmh"),
            status = doc.str("status", "RIDING")
        )
    }

    // ---- Shared Partner Bookings & Orders ----
    fun partnerBookingToMap(booking: SharedPartnerBooking): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(booking.id, "pb")
        return mapOf(
            "id" to docId,
            "kind" to if (booking.kind == "STORE_ORDER") "STORE_ORDER" else "SERVICE_BOOKING",
            "customerUid" to booking.customerUid.take(128),
            "customerName" to booking.customerName.trim().take(120).ifBlank { "Rider" },
            "partnerId" to booking.partnerId.take(128),
            "partnerName" to booking.partnerName.trim().take(160).ifBlank { "Partner Store" },
            "partnerOwnerUid" to booking.partnerOwnerUid.take(128),
            "title" to booking.title.trim().take(200),
            "dateLabel" to booking.dateLabel.trim().take(60),
            "slotLabel" to booking.slotLabel.trim().take(60),
            "totalInr" to booking.totalInr.coerceAtLeast(0),
            "paymentRef" to booking.paymentRef.trim().take(120),
            "status" to booking.status.takeIf {
                it in setOf("Pending", "Confirmed", "In Progress", "Rescheduled", "Completed", "Cancelled", "Processing", "Dispatched", "Delivered")
            }.orEmpty().ifBlank { "Pending" },
            "notes" to booking.notes.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToPartnerBooking(doc: DocumentSnapshot): SharedPartnerBooking? {
        if (!doc.exists()) return null
        val id = doc.str("id", doc.id)
        val partnerName = doc.str("partnerName")
        if (partnerName.isBlank()) return null
        return SharedPartnerBooking(
            id = id,
            kind = doc.str("kind", "SERVICE_BOOKING"),
            customerUid = doc.str("customerUid"),
            customerName = doc.str("customerName", "Rider"),
            partnerId = doc.str("partnerId"),
            partnerName = partnerName,
            partnerOwnerUid = doc.str("partnerOwnerUid"),
            title = doc.str("title"),
            dateLabel = doc.str("dateLabel"),
            slotLabel = doc.str("slotLabel"),
            totalInr = doc.intVal("totalInr"),
            paymentRef = doc.str("paymentRef"),
            status = doc.str("status", "Pending"),
            notes = doc.str("notes")
        )
    }

    // ---- Centralized Admin API Keys Vault (/apiKeys) ----
    private val validKeyProviders = setOf(
        "GOOGLE_PLACES", "GOOGLE_MAPS", "GEMINI_AI_LOGIC", "WEATHER", "MAPS_ROUTING", "CUSTOM"
    )
    private val validUsageProviders = validKeyProviders + "OPENSTREETMAP"
    private val validUsageStatuses = setOf("SUCCESS", "ERROR", "FALLBACK", "QUOTA_BLOCKED")

    fun apiKeyConfigToMap(config: ApiKeyConfig, updatedBy: String): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(config.id, "key")
        val provider = config.provider.uppercase().takeIf { it in validKeyProviders } ?: "CUSTOM"
        val scope = if (config.scope.equals("ADMIN_ONLY", ignoreCase = true)) "ADMIN_ONLY" else "CLIENT_APP"
        return mapOf(
            "id" to docId,
            "serviceName" to config.serviceName.trim().take(120).ifBlank { docId },
            "provider" to provider,
            "scope" to scope,
            "apiKey" to config.apiKey.trim().take(512),
            "enabled" to config.enabled,
            "dailyQuotaLimit" to config.dailyQuotaLimit.coerceAtLeast(0),
            "monthlyQuotaLimit" to config.monthlyQuotaLimit.coerceAtLeast(0),
            "notes" to config.notes.trim().take(500),
            "updatedBy" to updatedBy.trim().take(160).ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToApiKeyConfig(doc: DocumentSnapshot): ApiKeyConfig? {
        if (!doc.exists()) return null
        val id = doc.str("id", doc.id)
        val serviceName = doc.str("serviceName")
        if (id.isBlank() || serviceName.isBlank()) return null
        val updatedTs = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return ApiKeyConfig(
            id = id,
            serviceName = serviceName,
            provider = doc.str("provider", "CUSTOM"),
            scope = doc.str("scope", "CLIENT_APP"),
            apiKey = doc.str("apiKey"),
            enabled = doc.boolVal("enabled", true),
            dailyQuotaLimit = doc.intVal("dailyQuotaLimit"),
            monthlyQuotaLimit = doc.intVal("monthlyQuotaLimit"),
            notes = doc.str("notes"),
            updatedBy = doc.str("updatedBy"),
            updatedAtMs = updatedTs
        )
    }

    // ---- Append-Only API Usage Telemetry (/apiUsageLogs) ----
    fun apiUsageLogToMap(log: ApiUsageLog, uid: String, email: String): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(log.id, "usage")
        val provider = log.provider.uppercase().takeIf { it in validUsageProviders } ?: "CUSTOM"
        val status = log.status.uppercase().takeIf { it in validUsageStatuses } ?: "SUCCESS"
        return mapOf(
            "id" to docId,
            "keyId" to log.keyId.trim().take(128).ifBlank { "unknown" },
            "provider" to provider,
            "endpoint" to log.endpoint.trim().take(120).ifBlank { "unknown" },
            "userId" to uid.take(128),
            "userEmail" to email.trim().take(160),
            "dateKey" to log.dateKey.take(10),
            "monthKey" to log.monthKey.take(7),
            "status" to status,
            "httpStatus" to log.httpStatus.coerceIn(0, 999),
            "latencyMs" to log.latencyMs.coerceIn(0, 120000),
            "estimatedCostMicros" to log.estimatedCostMicros.coerceIn(0, 100000000),
            "appVersion" to log.appVersion.trim().take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToApiUsageLog(doc: DocumentSnapshot): ApiUsageLog? {
        if (!doc.exists()) return null
        val id = doc.str("id", doc.id)
        val keyId = doc.str("keyId")
        val endpoint = doc.str("endpoint")
        if (id.isBlank() || keyId.isBlank() || endpoint.isBlank()) return null
        val createdTs = doc.getTimestamp("createdAt", est)?.toDate()?.time ?: 0L
        return ApiUsageLog(
            id = id,
            keyId = keyId,
            provider = doc.str("provider", "CUSTOM"),
            endpoint = endpoint,
            userId = doc.str("userId"),
            userEmail = doc.str("userEmail"),
            dateKey = doc.str("dateKey"),
            monthKey = doc.str("monthKey"),
            status = doc.str("status", "SUCCESS"),
            httpStatus = doc.intVal("httpStatus"),
            latencyMs = doc.intVal("latencyMs"),
            estimatedCostMicros = doc.intVal("estimatedCostMicros"),
            appVersion = doc.str("appVersion"),
            createdAtMs = createdTs
        )
    }

    // ---- Shared Riding Gear Master Taxonomy (/catalogs/gear_taxonomy) ----
    private fun Any?.toStringList(): List<String> = when (this) {
        is List<*> -> this.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
        is String -> this.split(",", "|", ";").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        else -> emptyList()
    }

    fun gearCategorySpecToMap(spec: GearCategoryFormSpec): Map<String, Any> {
        val cleanId = GearCatalog.normalizeCategoryId(spec.id.ifBlank { spec.label })
        val modelsMap: Map<String, List<String>> = spec.modelSuggestionsByBrand
            .entries
            .filter { it.key.isNotBlank() && it.value.isNotEmpty() }
            .associate { (brand, models) ->
                brand.trim().take(80) to models.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(60)
            }
        val photoMaps: List<Map<String, String>> = spec.dummyPhotoPresets.take(12).map { p ->
            mapOf(
                "label" to p.label.trim().take(80),
                "uri" to p.uri.trim().take(400)
            )
        }
        val productMaps: List<Map<String, Any>> = spec.productDetails.take(150).map { prod ->
            mapOf(
                "brand" to prod.brand.trim().take(80),
                "model" to prod.model.trim().take(100),
                "spec1" to prod.spec1.trim().take(100),
                "spec2" to prod.spec2.trim().take(100),
                "priceInr" to prod.priceInr.coerceAtLeast(0),
                "highlights" to prod.highlights.trim().take(240),
                "featureTags" to prod.featureTags.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(12)
            )
        }
        return mapOf(
            "id" to cleanId,
            "category" to spec.category.name,
            "label" to spec.label.trim().take(60).ifBlank { cleanId },
            "iconKey" to spec.iconKey.trim().uppercase().take(30).ifBlank { spec.category.name },
            "sortOrder" to spec.sortOrder.coerceAtLeast(0),
            "isActive" to spec.isActive,
            "bannerTitle" to spec.bannerTitle.trim().take(120),
            "bannerSubtitle" to spec.bannerSubtitle.trim().take(240),
            "nameLabel" to spec.nameLabel.trim().take(80),
            "namePlaceholder" to spec.namePlaceholder.trim().take(140),
            "brands" to spec.brands.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(150),
            "sizeLabel" to spec.sizeLabel.trim().take(80),
            "sizeOptions" to spec.sizeOptions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(60),
            "spec1Label" to spec.spec1Label.trim().take(80),
            "spec1Options" to spec.spec1Options.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(60),
            "spec2Label" to spec.spec2Label.trim().take(80),
            "spec2Options" to spec.spec2Options.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(60),
            "featureTags" to spec.featureTags.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(60),
            "conditions" to spec.conditions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(40),
            "expiryLabel" to (spec.expiryLabel?.trim()?.take(100) ?: ""),
            "modelSuggestionsByBrand" to modelsMap,
            "productDetails" to productMaps,
            "dummyPhotoPresets" to photoMaps
        )
    }

    fun gearTaxonomyToCatalogMap(taxonomy: GearTaxonomyCatalog, updatedBy: String): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(
            taxonomy.id.ifBlank { AdminBackendContract.DOC_GEAR_TAXONOMY },
            "gear_taxonomy"
        )
        val entries = taxonomy.allCategoriesSorted.take(200).map(::gearCategorySpecToMap)
        val storePresets = taxonomy.storePresets.take(100).map { s ->
            mapOf(
                "name" to s.name.trim().take(100),
                "website" to s.website.trim().take(250),
                "isOnline" to s.isOnline
            )
        }
        return mapOf(
            "id" to docId,
            "catalogType" to AdminBackendContract.CATALOG_TYPE_GEAR,
            "title" to taxonomy.title.trim().take(140).ifBlank { "Riding Gear Master Taxonomy" },
            "entries" to entries,
            "storePresets" to storePresets,
            "metadata" to mapOf(
                "schemaVersion" to 2,
                "catalogRevision" to taxonomy.catalogRevision.coerceAtLeast(1),
                "categoryCount" to entries.size,
                "brandCount" to taxonomy.totalBrandsCount,
                "modelCount" to taxonomy.totalModelsCount,
                "productDetailCount" to taxonomy.totalProductDetailsCount
            ),
            "version" to taxonomy.version.coerceAtLeast(1),
            "isActive" to true,
            "updatedBy" to updatedBy.trim().take(160).ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToGearCategorySpec(raw: Map<String, Any?>, fallbackIndex: Int): GearCategoryFormSpec? {
        val rawId = raw.mStr("id").ifBlank { raw.mStr("categoryId").ifBlank { raw.mStr("category") } }
        val rawLabel = raw.mStr("label").ifBlank { raw.mStr("name").ifBlank { raw.mStr("title") } }
        val id = GearCatalog.normalizeCategoryId(rawId.ifBlank { rawLabel })
        if (id.isBlank()) return null

        val matchedDefault = GearCatalog.allDefaultSpecs.firstOrNull {
            it.id.equals(id, ignoreCase = true) || it.label.equals(rawLabel, ignoreCase = true)
        }
        val matchedBuiltIn = GearCategory.entries.firstOrNull {
            it.name.equals(id, ignoreCase = true) ||
                it.name.equals(raw.mStr("category"), ignoreCase = true) ||
                it.label.equals(rawLabel, ignoreCase = true)
        }
        val builtInSpec = matchedDefault ?: matchedBuiltIn?.let { GearCatalog.specFor(it) }
        val label = rawLabel.ifBlank { builtInSpec?.label ?: id.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() } }
        val iconKey = raw.mStr("iconKey").ifBlank { builtInSpec?.iconKey ?: (matchedBuiltIn?.name ?: "SHIELD") }

        val brands = raw["brands"].toStringList().ifEmpty { builtInSpec?.brands.orEmpty() }
        val sizeOptions = raw["sizeOptions"].toStringList().ifEmpty { builtInSpec?.sizeOptions ?: listOf("S", "M", "L", "XL") }
        val spec1Options = raw["spec1Options"].toStringList().ifEmpty { builtInSpec?.spec1Options ?: listOf("Standard") }
        val spec2Options = raw["spec2Options"].toStringList().ifEmpty { builtInSpec?.spec2Options ?: listOf("All-Season") }
        val featureTags = raw["featureTags"].toStringList().ifEmpty { builtInSpec?.featureTags.orEmpty() }
        val conditions = raw["conditions"].toStringList().ifEmpty { builtInSpec?.conditions ?: listOf("Brand New", "Like New", "Good") }

        val rawProductDetails = (raw["productDetails"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            val pBrand = m.mStr("brand").trim()
            val pModel = m.mStr("model").ifBlank { m.mStr("name") }.trim()
            if (pBrand.isBlank() || pModel.isBlank()) return@mapNotNull null
            GearProductDetail(
                brand = pBrand,
                model = pModel,
                spec1 = m.mStr("spec1").trim(),
                spec2 = m.mStr("spec2").trim(),
                priceInr = m.mInt("priceInr", 0).coerceAtLeast(0),
                highlights = m.mStr("highlights").ifBlank { m.mStr("details") }.trim(),
                featureTags = m["featureTags"].toStringList()
            )
        }.orEmpty().ifEmpty { builtInSpec?.productDetails.orEmpty() }

        val rawModels = (raw["modelSuggestionsByBrand"] as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val brand = k?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val models = v.toStringList()
            if (models.isEmpty()) null else brand to models
        }?.toMap().orEmpty().ifEmpty {
            if (rawProductDetails.isNotEmpty()) GearBrandProductCatalog.modelsMapFrom(rawProductDetails)
            else builtInSpec?.modelSuggestionsByBrand.orEmpty()
        }

        val rawPhotos = (raw["dummyPhotoPresets"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            val pLabel = m.mStr("label")
            val pUri = m.mStr("uri")
            if (pLabel.isBlank() || pUri.isBlank()) null else GearPhotoPreset(pLabel, pUri)
        }.orEmpty().ifEmpty { builtInSpec?.dummyPhotoPresets.orEmpty() }

        val expiryRaw = raw.mStr("expiryLabel").trim()
        val resolvedExpiry = when {
            "expiryLabel" in raw -> expiryRaw.takeIf { it.isNotEmpty() }
            else -> builtInSpec?.expiryLabel
        }

        return GearCategoryFormSpec(
            category = matchedBuiltIn ?: builtInSpec?.category ?: GearCategory.HELMET,
            bannerTitle = raw.mStr("bannerTitle").ifBlank { builtInSpec?.bannerTitle ?: "$label Profile" },
            bannerSubtitle = raw.mStr("bannerSubtitle").ifBlank { builtInSpec?.bannerSubtitle ?: "Log specs, sizing, condition, and purchase details." },
            nameLabel = raw.mStr("nameLabel").ifBlank { builtInSpec?.nameLabel ?: "$label Model *" },
            namePlaceholder = raw.mStr("namePlaceholder").ifBlank { builtInSpec?.namePlaceholder ?: "Enter ${label.lowercase()} model" },
            brands = brands,
            sizeLabel = raw.mStr("sizeLabel").ifBlank { builtInSpec?.sizeLabel ?: "Size" },
            sizeOptions = sizeOptions,
            spec1Label = raw.mStr("spec1Label").ifBlank { builtInSpec?.spec1Label ?: "Primary Spec" },
            spec1Options = spec1Options,
            spec2Label = raw.mStr("spec2Label").ifBlank { builtInSpec?.spec2Label ?: "Secondary Spec" },
            spec2Options = spec2Options,
            featureTags = featureTags,
            conditions = conditions,
            expiryLabel = resolvedExpiry,
            modelSuggestionsByBrand = rawModels,
            dummyPhotoPresets = rawPhotos,
            id = id,
            label = label,
            iconKey = iconKey,
            sortOrder = if ("sortOrder" in raw) raw.mInt("sortOrder", fallbackIndex) else (builtInSpec?.sortOrder ?: fallbackIndex),
            isActive = if ("isActive" in raw) raw.mBool("isActive", true) else true,
            productDetails = rawProductDetails
        )
    }

    fun docsToGearTaxonomy(docs: List<DocumentSnapshot>): GearTaxonomyCatalog? {
        val gearDocs = docs.filter { doc ->
            doc.exists() &&
                doc.str("catalogType").equals(AdminBackendContract.CATALOG_TYPE_GEAR, ignoreCase = true) &&
                doc.boolVal("isActive", true)
        }
        if (gearDocs.isEmpty()) return null

        val ordered = gearDocs.sortedByDescending { it.id == AdminBackendContract.DOC_GEAR_TAXONOMY }
        val primary = ordered.first()
        val mergedById = LinkedHashMap<String, GearCategoryFormSpec>()
        val mergedStores = LinkedHashMap<String, GearStorePreset>()

        ordered.forEach { doc ->
            doc.mapList("entries").forEachIndexed { idx, entryMap ->
                val spec = runCatching { mapToGearCategorySpec(entryMap, mergedById.size + idx) }.getOrNull()
                if (spec != null) {
                    val existing = mergedById[spec.id]
                    mergedById[spec.id] = if (existing == null) spec else existing.copy(
                        brands = (existing.brands + spec.brands).distinctBy { it.lowercase() },
                        sizeOptions = (existing.sizeOptions + spec.sizeOptions).distinctBy { it.lowercase() },
                        spec1Options = (existing.spec1Options + spec.spec1Options).distinctBy { it.lowercase() },
                        spec2Options = (existing.spec2Options + spec.spec2Options).distinctBy { it.lowercase() },
                        featureTags = (existing.featureTags + spec.featureTags).distinctBy { it.lowercase() },
                        conditions = (existing.conditions + spec.conditions).distinctBy { it.lowercase() },
                        modelSuggestionsByBrand = mergeModelMaps(existing.modelSuggestionsByBrand, spec.modelSuggestionsByBrand),
                        productDetails = mergeProductDetails(existing.productDetails, spec.productDetails)
                    )
                }
            }
            doc.mapList("storePresets").forEach { sm ->
                val sName = sm.mStr("name").trim()
                if (sName.isNotEmpty() && sName.lowercase() !in mergedStores) {
                    mergedStores[sName.lowercase()] = GearStorePreset(
                        name = sName,
                        website = sm.mStr("website").ifBlank { sm.mStr("websiteUrl") }.trim(),
                        isOnline = sm.mBool("isOnline", true)
                    )
                }
            }
        }

        if (mergedById.isEmpty()) return null

        if (primary.id != AdminBackendContract.DOC_GEAR_TAXONOMY) {
            GearCatalog.allDefaultSpecs.forEach { def ->
                if (def.id !in mergedById) {
                    mergedById[def.id] = def
                }
            }
        }

        val metaMap = primary.get("metadata", est) as? Map<*, *>
        val cloudRevision = (metaMap?.get("catalogRevision") as? Number)?.toInt() ?: 1
        val resolvedStores = if (mergedStores.isNotEmpty()) mergedStores.values.toList() else GearCatalog.defaultStorePresets
        val updatedTs = primary.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return GearTaxonomyCatalog(
            id = primary.str("id", primary.id).ifBlank { AdminBackendContract.DOC_GEAR_TAXONOMY },
            title = primary.str("title", "Riding Gear Master Taxonomy"),
            version = primary.intVal("version", 1).coerceAtLeast(1),
            catalogRevision = cloudRevision,
            categories = mergedById.values.sortedBy { it.sortOrder },
            storePresets = resolvedStores,
            isSyncedFromCloud = true,
            updatedBy = primary.str("updatedBy"),
            updatedAtMs = updatedTs
        )
    }

    private fun mergeProductDetails(
        first: List<GearProductDetail>,
        second: List<GearProductDetail>
    ): List<GearProductDetail> {
        val out = LinkedHashMap<String, GearProductDetail>()
        first.forEach { d -> out["${d.brand.lowercase()}::${d.model.lowercase()}"] = d }
        second.forEach { d ->
            val key = "${d.brand.lowercase()}::${d.model.lowercase()}"
            if (key !in out) out[key] = d
        }
        return out.values.toList()
    }

    private fun mergeModelMaps(
        first: Map<String, List<String>>,
        second: Map<String, List<String>>
    ): Map<String, List<String>> {
        val out = LinkedHashMap<String, List<String>>()
        first.forEach { (k, v) -> out[k] = v }
        second.forEach { (k, v) ->
            val key = out.keys.firstOrNull { it.equals(k, ignoreCase = true) } ?: k
            out[key] = (out[key].orEmpty() + v).distinctBy { it.lowercase() }
        }
        return out
    }

    // ---- Shared Mods & Accessories Master Taxonomy (/catalogs/accessory_taxonomy) ----
    private fun parseVehicleTypes(raw: Any?): Set<VehicleType> {
        val list = raw.toStringList()
        val parsed = list.mapNotNull { runCatching { VehicleType.valueOf(it.uppercase()) }.getOrNull() }.toSet()
        return parsed.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }
    }

    fun accessoryCategorySpecToMap(spec: AccessoryCategorySpec): Map<String, Any> {
        val cleanId = AccessoryCatalog.normalizeCategoryId(spec.id.ifBlank { spec.label })
        val subMaps: List<Map<String, Any>> = spec.subCategories.take(60).map { sub ->
            val cleanBrands = (sub.brands + sub.productsByBrand.keys)
                .map { it.trim().take(80) }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(100)
            val productsMap: Map<String, List<Map<String, Any>>> = sub.productsByBrand
                .entries
                .filter { it.key.isNotBlank() && it.value.isNotEmpty() }
                .associate { (brand, prods) ->
                    val bKey = cleanBrands.firstOrNull { it.equals(brand.trim(), ignoreCase = true) } ?: brand.trim().take(80)
                    bKey to prods
                        .filter { it.name.isNotBlank() }
                        .distinctBy { it.name.trim().lowercase() }
                        .take(60)
                        .map { p ->
                        mapOf(
                            "brand" to bKey,
                            "name" to p.name.trim().take(120),
                            "priceInr" to p.priceInr.coerceAtLeast(0),
                            "vehicleTypes" to p.vehicleTypes.ifEmpty { sub.vehicleTypes }.map { it.name },
                            "specsHint" to p.specsHint.trim().take(240)
                        )
                    }
                }
            mapOf(
                "name" to sub.name.trim().take(120),
                "vehicleTypes" to sub.vehicleTypes.ifEmpty { spec.vehicleTypes }.map { it.name },
                "brands" to cleanBrands,
                "productsByBrand" to productsMap
            )
        }
        val photoMaps: List<Map<String, String>> = spec.photoPresets.take(16).map { p ->
            mapOf(
                "label" to p.label.trim().take(80),
                "uri" to p.uri.trim().take(400)
            )
        }
        return mapOf(
            "id" to cleanId,
            "category" to spec.category.name,
            "label" to spec.label.trim().take(80).ifBlank { cleanId },
            "iconKey" to spec.iconKey.trim().uppercase().take(40).ifBlank { spec.category.name },
            "sortOrder" to spec.sortOrder.coerceAtLeast(0),
            "isActive" to spec.isActive,
            "bannerTitle" to spec.bannerTitle.trim().take(140),
            "bannerSubtitle" to spec.bannerSubtitle.trim().take(240),
            "vehicleTypes" to spec.vehicleTypes.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }.map { it.name },
            "subCategories" to subMaps,
            "photoPresets" to photoMaps
        )
    }

    fun accessoryTaxonomyToCatalogMap(taxonomy: AccessoryTaxonomyCatalog, updatedBy: String): Map<String, Any> {
        val docId = AdminBackendContract.sanitizeDocId(
            taxonomy.id.ifBlank { AdminBackendContract.DOC_ACCESSORY_TAXONOMY },
            "accessory_taxonomy"
        )
        val entries = taxonomy.allCategoriesSorted.take(200).map(::accessoryCategorySpecToMap)
        val storePresets = taxonomy.storePresets.take(100).map { s ->
            mapOf(
                "name" to s.name.trim().take(100),
                "website" to s.website.trim().take(250),
                "isOnline" to s.isOnline
            )
        }
        return mapOf(
            "id" to docId,
            "catalogType" to AdminBackendContract.CATALOG_TYPE_ACCESSORY,
            "title" to taxonomy.title.trim().take(140).ifBlank { "Mods & Accessories Master Taxonomy" },
            "entries" to entries,
            "storePresets" to storePresets,
            "metadata" to mapOf(
                "schemaVersion" to 1,
                "catalogRevision" to taxonomy.catalogRevision.coerceAtLeast(1),
                "categoryCount" to entries.size,
                "subCategoryCount" to taxonomy.totalSubCategoriesCount,
                "brandCount" to taxonomy.totalBrandsCount,
                "productCount" to taxonomy.totalProductsCount
            ),
            "version" to taxonomy.version.coerceAtLeast(1),
            "isActive" to true,
            "updatedBy" to updatedBy.trim().take(160).ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToAccessoryCategorySpec(raw: Map<String, Any?>, fallbackIndex: Int): AccessoryCategorySpec? {
        val rawId = raw.mStr("id").ifBlank { raw.mStr("categoryId").ifBlank { raw.mStr("category") } }
        val rawLabel = raw.mStr("label").ifBlank { raw.mStr("name").ifBlank { raw.mStr("title") } }
        val id = AccessoryCatalog.normalizeCategoryId(rawId.ifBlank { rawLabel })
        if (id.isBlank()) return null

        val matchedDefault = AccessoryCatalog.allDefaultSpecs.firstOrNull {
            it.id.equals(id, ignoreCase = true) || it.label.equals(rawLabel, ignoreCase = true)
        }
        val matchedBuiltIn = AccessoryCategory.entries.firstOrNull {
            it.name.equals(id, ignoreCase = true) ||
                it.name.equals(raw.mStr("category"), ignoreCase = true) ||
                it.label.equals(rawLabel, ignoreCase = true)
        }
        val builtInSpec = matchedDefault ?: matchedBuiltIn?.let { cat ->
            AccessoryCatalog.allDefaultSpecs.firstOrNull { it.category == cat }
        }
        val label = rawLabel.ifBlank {
            builtInSpec?.label ?: id.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        }
        val iconKey = raw.mStr("iconKey").ifBlank { builtInSpec?.iconKey ?: (matchedBuiltIn?.name ?: "CUSTOM") }
        val catVehicleTypes = if ("vehicleTypes" in raw) {
            parseVehicleTypes(raw["vehicleTypes"])
        } else {
            builtInSpec?.vehicleTypes ?: setOf(VehicleType.BIKE, VehicleType.BICYCLE)
        }

        val parsedSubs = (raw["subCategories"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            val subName = m.mStr("name").ifBlank { m.mStr("label") }.trim()
            if (subName.isEmpty()) return@mapNotNull null
            val subTypes = if ("vehicleTypes" in m) parseVehicleTypes(m["vehicleTypes"]) else catVehicleTypes
            val rawBrands = m["brands"].toStringList()
            val rawProductsByBrand = (m["productsByBrand"] as? Map<*, *>)?.entries?.mapNotNull { (bk, pv) ->
                val bName = bk?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val prodList = (pv as? List<*>)?.mapNotNull { pItem ->
                    val pm = pItem as? Map<String, Any?> ?: return@mapNotNull null
                    val pName = pm.mStr("name").ifBlank { pm.mStr("model") }.trim()
                    if (pName.isEmpty()) return@mapNotNull null
                    AccessoryProductOption(
                        brand = pm.mStr("brand").ifBlank { bName }.trim(),
                        name = pName,
                        priceInr = pm.mInt("priceInr", 0).coerceAtLeast(0),
                        vehicleTypes = if ("vehicleTypes" in pm) parseVehicleTypes(pm["vehicleTypes"]) else subTypes,
                        specsHint = pm.mStr("specsHint").ifBlank { pm.mStr("highlights") }.trim()
                    )
                }.orEmpty().distinctBy { it.name.lowercase() }
                if (prodList.isEmpty()) null else bName to prodList
            }?.toMap().orEmpty()
            val finalBrands = (rawBrands + rawProductsByBrand.keys).distinctBy { it.lowercase() }
            AccessorySubCategorySpec(
                name = subName,
                vehicleTypes = subTypes,
                brands = finalBrands,
                productsByBrand = rawProductsByBrand
            )
        }.orEmpty().ifEmpty { builtInSpec?.subCategories.orEmpty() }

        val parsedPhotos = (raw["photoPresets"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            val pLabel = m.mStr("label").trim()
            val pUri = m.mStr("uri").trim()
            if (pLabel.isEmpty() || pUri.isEmpty()) null else AccessoryPhotoPreset(pLabel, pUri)
        }.orEmpty().ifEmpty { builtInSpec?.photoPresets.orEmpty() }

        return AccessoryCategorySpec(
            category = matchedBuiltIn ?: builtInSpec?.category ?: AccessoryCategory.PROTECTION_ARMOR,
            bannerTitle = raw.mStr("bannerTitle").ifBlank { builtInSpec?.bannerTitle ?: "$label Upgrades" },
            bannerSubtitle = raw.mStr("bannerSubtitle").ifBlank {
                builtInSpec?.bannerSubtitle ?: "Track custom mods, fitment specs, MRP, and purchase store."
            },
            subCategories = parsedSubs,
            id = id,
            label = label,
            iconKey = iconKey,
            vehicleTypes = catVehicleTypes,
            photoPresets = parsedPhotos,
            sortOrder = if ("sortOrder" in raw) raw.mInt("sortOrder", fallbackIndex) else (builtInSpec?.sortOrder ?: fallbackIndex),
            isActive = if ("isActive" in raw) raw.mBool("isActive", true) else true
        )
    }

    fun docsToAccessoryTaxonomy(docs: List<DocumentSnapshot>): AccessoryTaxonomyCatalog? {
        val accDocs = docs.filter { doc ->
            doc.exists() &&
                doc.str("catalogType").equals(AdminBackendContract.CATALOG_TYPE_ACCESSORY, ignoreCase = true) &&
                doc.boolVal("isActive", true)
        }
        if (accDocs.isEmpty()) return null

        val ordered = accDocs.sortedByDescending { it.id == AdminBackendContract.DOC_ACCESSORY_TAXONOMY }
        val primary = ordered.first()
        val mergedById = LinkedHashMap<String, AccessoryCategorySpec>()
        val mergedStores = LinkedHashMap<String, AccessoryStorePreset>()

        ordered.forEach { doc ->
            doc.mapList("entries").forEachIndexed { idx, entryMap ->
                val spec = runCatching { mapToAccessoryCategorySpec(entryMap, mergedById.size + idx) }.getOrNull()
                if (spec != null) {
                    val existing = mergedById[spec.id]
                    mergedById[spec.id] = if (existing == null) spec else {
                        val subMap = LinkedHashMap<String, AccessorySubCategorySpec>()
                        existing.subCategories.forEach { s -> subMap[s.name.lowercase()] = s }
                        spec.subCategories.forEach { s ->
                            val k = s.name.lowercase()
                            val prev = subMap[k]
                            if (prev == null) {
                                subMap[k] = s
                            } else {
                                val nextBrands = (prev.brands + s.brands).distinctBy { it.lowercase() }
                                val nextProds = LinkedHashMap<String, List<AccessoryProductOption>>()
                                prev.productsByBrand.forEach { (b, list) -> nextProds[b] = list }
                                s.productsByBrand.forEach { (b, list) ->
                                    val key = nextProds.keys.firstOrNull { it.equals(b, ignoreCase = true) } ?: b
                                    nextProds[key] = (nextProds[key].orEmpty() + list).distinctBy { it.name.lowercase() }
                                }
                                subMap[k] = prev.copy(
                                    vehicleTypes = prev.vehicleTypes + s.vehicleTypes,
                                    brands = nextBrands,
                                    productsByBrand = nextProds
                                )
                            }
                        }
                        existing.copy(
                            vehicleTypes = existing.vehicleTypes + spec.vehicleTypes,
                            subCategories = subMap.values.toList(),
                            photoPresets = (existing.photoPresets + spec.photoPresets).distinctBy { it.uri }
                        )
                    }
                }
            }
            doc.mapList("storePresets").forEach { sm ->
                val sName = sm.mStr("name").trim()
                if (sName.isNotEmpty() && sName.lowercase() !in mergedStores) {
                    mergedStores[sName.lowercase()] = AccessoryStorePreset(
                        name = sName,
                        website = sm.mStr("website").ifBlank { sm.mStr("websiteUrl") }.trim(),
                        isOnline = sm.mBool("isOnline", true)
                    )
                }
            }
        }

        if (mergedById.isEmpty()) return null

        if (primary.id != AdminBackendContract.DOC_ACCESSORY_TAXONOMY) {
            AccessoryCatalog.allDefaultSpecs.forEach { def ->
                if (def.id !in mergedById) {
                    mergedById[def.id] = def
                }
            }
        }

        val metaMap = primary.get("metadata", est) as? Map<*, *>
        val cloudRevision = (metaMap?.get("catalogRevision") as? Number)?.toInt() ?: 1
        val resolvedStores = if (mergedStores.isNotEmpty()) mergedStores.values.toList() else AccessoryCatalog.defaultStorePresets
        val updatedTs = primary.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return AccessoryTaxonomyCatalog(
            id = primary.str("id", primary.id).ifBlank { AdminBackendContract.DOC_ACCESSORY_TAXONOMY },
            title = primary.str("title", "Mods & Accessories Master Taxonomy"),
            version = primary.intVal("version", 1).coerceAtLeast(1),
            catalogRevision = cloudRevision,
            categories = mergedById.values.sortedBy { it.sortOrder },
            storePresets = resolvedStores,
            isSyncedFromCloud = true,
            updatedBy = primary.str("updatedBy"),
            updatedAtMs = updatedTs
        )
    }
}


