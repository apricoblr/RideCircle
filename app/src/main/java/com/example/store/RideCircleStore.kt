package com.example.store

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.firebase.AdminAnnouncement
import com.example.firebase.AdminBackendContract
import com.example.firebase.ApiKeyConfig
import com.example.firebase.ApiUsageLog
import com.example.firebase.CloudChatRecord
import com.example.firebase.RideCircleCloudRepository
import com.example.hardware.DateUtils
import com.example.hardware.ReminderScheduler
import com.example.network.ApiKeyVaultManager
import com.example.ui.i18n.AppLocalization
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class ListingPrefill(
    val vehicleId: String? = null,
    val title: String = "",
    val category: ListingCategory = ListingCategory.BIKES,
    val year: Int = 2024,
    val specs: String = "",
    val description: String = "",
    val photoUrl: String = "rc://listing/new_listing"
)

data class RideCircleUiState(
    val hasCompletedOnboarding: Boolean = false,
    val isLoadingFeed: Boolean = false,
    val currentUserId: String = MockData.CURRENT_USER_ID,
    val riders: List<Rider> = MockData.riders,
    val groups: List<Group> = MockData.groups,
    val rides: List<Ride> = MockData.rides,
    val events: List<RideEvent> = MockData.events,
    val posts: List<FeedPost> = MockData.feedPosts,
    val travelogues: List<Travelogue> = MockData.travelogues,
    val vehicles: List<Vehicle> = MockData.vehicles,
    val gear: List<GearItem> = MockData.gearItems,
    val listings: List<MarketplaceListing> = MockData.marketplaceListings,
    val garages: List<GaragePlace> = MockData.garages,
    val badges: List<Badge> = MockData.badges,
    val leaderboard: List<LeaderboardEntry> = MockData.leaderboard,
    val notifications: List<AppNotification> = MockData.notifications,
    val groupChats: Map<String, List<ChatMessage>> = MockData.initialGroupChats,
    val rideChats: Map<String, List<ChatMessage>> = MockData.initialRideChats,
    val settings: AppSettings = AppSettings(),
    val selectedHomeGroupId: String? = null,
    val selectedRidesGroupId: String? = null,
    val activeLiveRideId: String? = null,
    val liveSosTriggered: Boolean = false,
    val liveFallingBehindDemo: Boolean = false,
    val listingPrefill: ListingPrefill? = null,
    val clubMerch: List<ClubMerchItem> = MockData.clubMerch,
    val merchOrders: List<MerchOrder> = emptyList(),
    val partnerInquiries: List<PartnerInquiry> = MockData.partnerInquiries,
    val vehicleDocuments: List<VehicleDocument> = ExtendedMockData.initialDocuments,
    val bicycleCareLogs: List<BicycleCareLog> = ExtendedMockData.initialBicycleCareLogs,
    val iceProfile: IceProfile = IceProfile(),
    val serviceBookings: List<ServiceBooking> = ExtendedMockData.initialBookings,
    val cartItems: List<CartItem> = emptyList(),
    val storeOrders: List<StoreOrder> = ExtendedMockData.initialOrders,
    val directMessageThreads: List<DirectMessageThread> = ExtendedMockData.initialDirectMessages,
    val groupPolls: List<GroupPoll> = ExtendedMockData.initialGroupPolls,
    val savedStoreIds: Set<String> = setOf("gar1", "gar2"),
    val authEmail: String = "",
    val isCloudAuthenticated: Boolean = false,
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.LOCAL_ONLY,
    val cloudSyncError: String? = null,
    val backedUpMediaCount: Int = 0,
    val activeAnnouncements: List<AdminAnnouncement> = emptyList(),
    val dismissedAnnouncementIds: Set<String> = emptySet(),
    val accountStatus: String = AdminBackendContract.ACCOUNT_ACTIVE,
    val moderationNote: String = "",
    val livePackLocations: List<LivePackMemberLocation> = emptyList(),
    val incomingPartnerBookings: List<SharedPartnerBooking> = emptyList(),
    val mySharedPartnerBookings: List<SharedPartnerBooking> = emptyList(),
    val isSuperAdmin: Boolean = false,
    val adminApiKeys: List<ApiKeyConfig> = emptyList(),
    val adminApiUsageLogs: List<ApiUsageLog> = emptyList(),
    val isDeletingAccount: Boolean = false,
    val partnersSyncError: String? = null,
    val syncedCloudPartnersCount: Int = 0,
    val isRefreshingPartners: Boolean = false,
    val gearTaxonomy: GearTaxonomyCatalog = GearCatalog.defaultTaxonomy(),
    val isGearTaxonomySynced: Boolean = false,
    val isSavingGearTaxonomy: Boolean = false,
    val accessoryTaxonomy: AccessoryTaxonomyCatalog = AccessoryCatalog.defaultTaxonomy(),
    val isAccessoryTaxonomySynced: Boolean = false,
    val isSavingAccessoryTaxonomy: Boolean = false
) {
    val currentUser: Rider
        get() = riders.firstOrNull { it.id == currentUserId } ?: riders.first()

    val myGroups: List<Group>
        get() = groups.filter { currentUserId in it.memberIds }

    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }

    val cartItemCount: Int
        get() = cartItems.sumOf { it.quantity }

    val cartTotalInr: Int
        get() = cartItems.sumOf { it.priceInr * it.quantity }

    val unreadDmCount: Int
        get() = directMessageThreads.sumOf { it.unreadCount }

    /**
     * Returns true when Public Garage Visibility is ON for [userId].
     * Defaults to true (`privateGarage == false`) for all riders.
     */
    fun isPublicGarageVisibleFor(userId: String): Boolean {
        return if (userId == currentUserId) {
            !settings.privateGarage
        } else {
            riderById(userId)?.privateGarage != true
        }
    }

    /**
     * Returns false for Garage (Vehicle), Accessory/Mod, and Gear posts whenever
     * the post author has turned Public Garage Visibility OFF — hiding those posts
     * from everyone (including the author) until turned back ON.
     */
    fun isPostVisibleInFeed(post: FeedPost): Boolean {
        if (!com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePost(post)) {
            return true
        }
        return isPublicGarageVisibleFor(post.userId)
    }

    fun documentsForVehicle(vehicleId: String): List<VehicleDocument> =
        vehicleDocuments.filter { it.vehicleId == vehicleId }

    fun bicycleLogsForVehicle(vehicleId: String): List<BicycleCareLog> =
        bicycleCareLogs.filter { it.vehicleId == vehicleId }

    fun pollsForGroup(groupId: String): List<GroupPoll> =
        groupPolls.filter { it.groupId == groupId }

    val reminderBanners: List<ReminderBannerItem>
        get() {
            val list = mutableListOf<ReminderBannerItem>()
            vehicles.filter { it.ownerId == currentUserId }.forEach { v ->
                val svcDays = DateUtils.daysUntil(v.nextServiceDueDate)
                if (svcDays <= 30) {
                    list += ReminderBannerItem(
                        id = "rem_svc_${v.id}",
                        title = "Service Due: ${v.name}",
                        subtitle = "Due on ${v.nextServiceDueDate} (${(v.nextServiceKm - v.odometerKm).coerceAtLeast(0)} km left)",
                        severity = if (svcDays <= 14) "URGENT" else "SOON",
                        targetTab = "garage"
                    )
                }
                val insDays = DateUtils.daysUntil(v.insuranceExpiry)
                if (insDays <= 30) {
                    list += ReminderBannerItem(
                        id = "rem_ins_${v.id}",
                        title = "Insurance Expiring: ${v.name}",
                        subtitle = "Policy expires on ${v.insuranceExpiry} ($insDays days left)",
                        severity = if (insDays <= 15) "URGENT" else "SOON",
                        targetTab = "garage"
                    )
                }
                val pucDays = DateUtils.daysUntil(v.pucExpiry)
                if (pucDays <= 30) {
                    list += ReminderBannerItem(
                        id = "rem_puc_${v.id}",
                        title = "PUC Renewal Soon: ${v.name}",
                        subtitle = "Valid until ${v.pucExpiry}",
                        severity = "SOON",
                        targetTab = "garage"
                    )
                }
            }
            gear.filter { it.ownerId == currentUserId && it.expiryDate != null }.forEach { g ->
                val expDays = DateUtils.daysUntil(g.expiryDate!!)
                if (expDays <= 45) {
                    list += ReminderBannerItem(
                        id = "rem_gear_${g.id}",
                        title = "Helmet Lifecycle Reminder: ${g.name}",
                        subtitle = "5-year EPS replacement due ${g.expiryDate}",
                        severity = if (expDays <= 30) "URGENT" else "SOON",
                        targetTab = "gear"
                    )
                }
            }
            return list
        }

    fun riderById(id: String): Rider? = riders.find { it.id == id }
    fun groupById(id: String): Group? = groups.find { it.id == id }
    fun rideById(id: String): Ride? = rides.find { it.id == id }
    fun eventById(id: String): RideEvent? = events.find { it.id == id }
    fun travelogueById(id: String): Travelogue? = travelogues.find { it.id == id }
    fun vehicleById(id: String): Vehicle? = vehicles.find { it.id == id }
    fun accessoryById(vehicleId: String, accessoryId: String): VehicleAccessory? =
        vehicleById(vehicleId)?.effectiveAccessories?.find { it.id == accessoryId }
    fun gearById(id: String): GearItem? = gear.find { it.id == id }
    fun listingById(id: String): MarketplaceListing? = listings.find { it.id == id }
    fun garageById(id: String): GaragePlace? = garages.find { it.id == id }
    fun merchByGroup(groupId: String): List<ClubMerchItem> = clubMerch.filter { it.groupId == groupId }

    fun businessesOwnedBy(userId: String = currentUserId): List<GaragePlace> =
        garages.filter { it.ownerUserId == userId }

    fun isVerifiedCustomerOf(userId: String, partner: GaragePlace): Boolean {
        val partnerNorm = partner.name.trim().lowercase()
        val websiteNorm = partner.websiteUrl.trim().lowercase()
        fun matchesName(candidate: String): Boolean {
            val c = candidate.trim().lowercase()
            if (c.isEmpty()) return false
            return c == partnerNorm ||
                (c.length >= 6 && partnerNorm.contains(c)) ||
                (partnerNorm.length >= 6 && c.contains(partnerNorm))
        }
        val userVehicles = vehicles.filter { it.ownerId == userId }
        val matchedVehicle = userVehicles.any { v ->
            matchesName(v.showroomName) ||
                v.serviceLogs.any { matchesName(it.workshop) } ||
                v.effectiveAccessories.any {
                    matchesName(it.storeName) ||
                        (websiteNorm.isNotEmpty() && it.storeWebsite.trim().lowercase() == websiteNorm)
                }
        }
        if (matchedVehicle) return true
        val matchedGear = gear.any { g ->
            g.ownerId == userId && (
                matchesName(g.storeName) ||
                    (websiteNorm.isNotEmpty() && g.storeWebsite.trim().lowercase() == websiteNorm)
                )
        }
        return matchedGear
    }
}

class RideCircleStore(
    private val appContext: Context? = null,
    private val cloudRepo: RideCircleCloudRepository? = null,
    private val authUid: String? = null,
    private val authDisplayName: String? = null,
    private val authEmail: String? = null,
    private val authPhotoUrl: String? = null
) : ViewModel() {
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _uiState = MutableStateFlow(RideCircleUiState())
    val uiState: StateFlow<RideCircleUiState> = _uiState.asStateFlow()

    private val cloudSync: CloudSyncCoordinator? =
        if (appContext != null && cloudRepo != null && !authUid.isNullOrBlank()) {
            CloudSyncCoordinator(
                appContext = appContext,
                repo = cloudRepo,
                uid = authUid,
                authDisplayName = authDisplayName,
                authEmail = authEmail,
                authPhotoUrl = authPhotoUrl,
                uiState = _uiState,
                parentScope = viewModelScope,
                onToast = ::showToast
            )
        } else null

    init {
        if (cloudSync != null) {
            _uiState.value = cloudSync.createInitialStateForSignedInUser()
            cloudSync.startListeners()
        }
    }

    fun syncNow() {
        cloudSync?.syncAllToCloud() ?: showToast("Cloud sync requires Google Sign-In")
    }

    suspend fun prepareForSignOut() {
        cloudSync?.stopListeners()
    }

    fun resetOnboardingForReplay() {
        _uiState.update { it.copy(hasCompletedOnboarding = false) }
        cloudSync?.persistProfile()
    }

    fun dismissAnnouncement(announcementId: String) {
        _uiState.update { it.copy(dismissedAnnouncementIds = it.dismissedAnnouncementIds + announcementId) }
    }

    fun uploadUserPhoto(
        sourceUri: Uri,
        entityType: String,
        entityId: String = "",
        onUploaded: (String) -> Unit
    ) {
        val sync = cloudSync
        if (sync != null) {
            sync.uploadAndBackupPhoto(sourceUri, entityType, entityId, onUploaded)
        } else {
            onUploaded(sourceUri.toString())
        }
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().take(6)}"

    fun triggerBriefFeedSkeleton() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFeed = true) }
            delay(280)
            _uiState.update { it.copy(isLoadingFeed = false) }
        }
    }

    fun resolveQrPayload(raw: String): QrScanResult? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val state = _uiState.value
        val normalized = trimmed
            .removePrefix("ridecircle://")
            .removePrefix("https://ridecircle.in/")
            .removePrefix("http://ridecircle.in/")
            .trim('/')

        val parts = normalized.split("/").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            val type = parts[0].lowercase()
            val id = parts[1]
            when (type) {
                "rider", "user", "profile" -> {
                    state.riderById(id)?.let { return QrScanResult.RiderQr(it, trimmed) }
                }
                "group", "club", "join" -> {
                    state.groupById(id)?.let { return QrScanResult.GroupQr(it, trimmed) }
                }
                "vehicle", "garage" -> {
                    state.vehicleById(id)?.let { v ->
                        return QrScanResult.VehicleQr(v, state.riderById(v.ownerId), trimmed)
                    }
                }
                "ride" -> {
                    state.rideById(id)?.let { return QrScanResult.RideQr(it, trimmed) }
                }
                "event" -> {
                    state.eventById(id)?.let { return QrScanResult.EventQr(it, trimmed) }
                }
            }
        }

        // Fallback: match bare ID or registration/name
        val token = parts.lastOrNull() ?: trimmed
        state.riderById(token)?.let { return QrScanResult.RiderQr(it, "ridecircle://rider/${it.id}") }
        state.groupById(token)?.let { return QrScanResult.GroupQr(it, "ridecircle://group/${it.id}") }
        state.vehicleById(token)?.let {
            return QrScanResult.VehicleQr(it, state.riderById(it.ownerId), "ridecircle://vehicle/${it.id}")
        }
        state.rideById(token)?.let { return QrScanResult.RideQr(it, "ridecircle://ride/${it.id}") }
        state.eventById(token)?.let { return QrScanResult.EventQr(it, "ridecircle://event/${it.id}") }

        val q = trimmed.lowercase()
        state.vehicles.find { it.registrationNo.lowercase() == q || it.name.lowercase() == q }?.let {
            return QrScanResult.VehicleQr(it, state.riderById(it.ownerId), "ridecircle://vehicle/${it.id}")
        }
        state.groups.find { it.name.lowercase() == q }?.let {
            return QrScanResult.GroupQr(it, "ridecircle://group/${it.id}")
        }
        state.riders.find { it.name.lowercase() == q }?.let {
            return QrScanResult.RiderQr(it, "ridecircle://rider/${it.id}")
        }
        return null
    }

    // ---- Onboarding ----
    fun completeOnboarding(
        selectedStyle: String,
        selectedGroupIds: Set<String>,
        detectedCity: String? = null
    ) {
        val cleanCity = detectedCity?.trim()?.takeIf { it.isNotBlank() }
        _uiState.update { state ->
            val updatedRiders = state.riders.map {
                if (it.id == state.currentUserId) {
                    it.copy(
                        riderStyle = if (selectedStyle.isNotBlank()) selectedStyle else it.riderStyle,
                        city = cleanCity ?: it.city
                    )
                } else it
            }
            val updatedGroups = state.groups.map { g ->
                if (g.id in selectedGroupIds && state.currentUserId !in g.memberIds) {
                    g.copy(
                        memberIds = g.memberIds + state.currentUserId,
                        memberCount = g.memberCount + 1
                    )
                } else g
            }
            state.copy(
                hasCompletedOnboarding = true,
                riders = updatedRiders,
                groups = updatedGroups
            )
        }
        cloudSync?.persistProfile()
        showToast("Welcome to RideCircle, ${_uiState.value.currentUser.name}!")
    }

    // ---- Home & Feed ----
    fun selectHomeGroupFilter(groupId: String?) {
        _uiState.update { it.copy(selectedHomeGroupId = groupId) }
        triggerBriefFeedSkeleton()
    }

    fun toggleLikePost(postId: String) {
        _uiState.update { state ->
            state.copy(posts = state.posts.map { p ->
                if (p.id == postId) {
                    val nowLiked = !p.isLiked
                    p.copy(
                        isLiked = nowLiked,
                        likesCount = (p.likesCount + if (nowLiked) 1 else -1).coerceAtLeast(0)
                    )
                } else p
            })
        }
        _uiState.value.posts.find { it.id == postId }?.let { post ->
            if (post.userId == _uiState.value.currentUserId) cloudSync?.persistPost(post)
            cloudSync?.syncSharedPostInteraction(post)
        }
        cloudSync?.persistProfile()
    }

    fun toggleSavePost(postId: String) {
        var saved = false
        _uiState.update { state ->
            state.copy(posts = state.posts.map { p ->
                if (p.id == postId) {
                    saved = !p.isSaved
                    p.copy(isSaved = saved)
                } else p
            })
        }
        cloudSync?.persistProfile()
        showToast(if (saved) "Saved to bookmarks" else "Removed from bookmarks")
    }

    fun addCommentToPost(postId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val comment = PostComment(newId("pc"), state.currentUserId, clean, "Just now")
            state.copy(posts = state.posts.map { p ->
                if (p.id == postId) p.copy(comments = p.comments + comment) else p
            })
        }
        _uiState.value.posts.find { it.id == postId }?.let { post ->
            if (post.userId == _uiState.value.currentUserId) cloudSync?.persistPost(post)
            cloudSync?.syncSharedPostInteraction(post)
        }
        showToast("Comment posted")
    }

    fun createPost(caption: String, location: String, groupId: String?, imageSeed: String) {
        val resolvedImage = when {
            imageSeed.startsWith("rcmedia://") ||
                imageSeed.startsWith("rc://") ||
                imageSeed.startsWith("content://") ||
                imageSeed.startsWith("file://") ||
                imageSeed.startsWith("http") -> imageSeed
            else -> "rc://post/${imageSeed.ifBlank { "post_dawn_twisties" }}"
        }
        val post = FeedPost(
            id = newId("p"),
            userId = _uiState.value.currentUserId,
            groupId = groupId,
            caption = caption.trim(),
            location = location.trim().ifEmpty { _uiState.value.currentUser.city },
            imageUrl = resolvedImage,
            createdAt = "Just now",
            likesCount = 1,
            isLiked = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        _uiState.update { it.copy(posts = listOf(post) + it.posts) }
        cloudSync?.persistPost(post)
        cloudSync?.submitSharedPost(post)
        showToast("Post published to feed!")
    }

    // ---- Notifications ----
    fun markNotificationRead(notifId: String) {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map {
                if (it.id == notifId) it.copy(isRead = true) else it
            })
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
        }
        showToast("All notifications marked as read")
    }

    // ---- Rides ----
    fun selectRidesGroupFilter(groupId: String?) {
        _uiState.update { it.copy(selectedRidesGroupId = groupId) }
    }

    fun updateRsvp(rideId: String, status: RsvpStatus) {
        val uid = _uiState.value.currentUserId
        _uiState.update { state ->
            state.copy(rides = state.rides.map { r ->
                if (r.id != rideId) r else {
                    val existing = r.participants.find { it.userId == uid }
                    val newParticipants = if (existing != null) {
                        r.participants.map { if (it.userId == uid) it.copy(rsvp = status) else it }
                    } else {
                        r.participants + RideParticipant(uid, status)
                    }
                    val deltaSpots = when {
                        existing?.rsvp != RsvpStatus.GOING && status == RsvpStatus.GOING -> -1
                        existing?.rsvp == RsvpStatus.GOING && status != RsvpStatus.GOING -> 1
                        else -> 0
                    }
                    r.copy(
                        participants = newParticipants,
                        spotsLeft = (r.spotsLeft + deltaSpots).coerceAtLeast(0)
                    )
                }
            }).let { RiderStatsCalculator.applyToCurrentUser(it) }
        }
        _uiState.value.rideById(rideId)?.let {
            cloudSync?.persistRide(it)
            cloudSync?.syncSharedRideRsvp(it)
        }
        cloudSync?.persistProfile()
        showToast("RSVP updated: ${status.label}")
    }

    fun toggleRideChecklist(rideId: String, itemId: String) {
        _uiState.update { state ->
            state.copy(rides = state.rides.map { r ->
                if (r.id == rideId) {
                    r.copy(checklist = r.checklist.map {
                        if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it
                    })
                } else r
            })
        }
        _uiState.value.rideById(rideId)?.let { cloudSync?.persistRide(it) }
    }

    fun sendRideChat(rideId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msg = ChatMessage(newId("rc"), _uiState.value.currentUserId, clean, "Just now")
        _uiState.update { state ->
            val current = state.rideChats[rideId].orEmpty()
            state.copy(rideChats = state.rideChats + (rideId to (current + msg)))
        }
        val msgs = _uiState.value.rideChats[rideId].orEmpty()
        cloudSync?.persistChat(CloudChatRecord("ride_$rideId", "ride", rideId, 0, msgs))
        val rideTitle = _uiState.value.rideById(rideId)?.title ?: "Ride Chat"
        cloudSync?.sendSharedRideMessage(rideId, rideTitle, msgs)
    }

    fun createRide(
        title: String,
        route: String,
        dateLabel: String,
        timeLabel: String,
        meetingPoint: String,
        distanceKm: Int,
        groupId: String,
        difficulty: RideDifficulty,
        ridingStyle: String,
        costEstimateInr: Int,
        waypoints: List<Waypoint>,
        spotsLeft: Int
    ) {
        val uid = _uiState.value.currentUserId
        val ride = Ride(
            id = newId("r"),
            groupId = groupId,
            organiserId = uid,
            title = title.trim(),
            route = route.trim(),
            dateLabel = dateLabel.trim(),
            timeLabel = timeLabel.trim(),
            meetingPoint = meetingPoint.trim(),
            distanceKm = distanceKm,
            difficulty = difficulty,
            ridingStyle = ridingStyle.trim(),
            costEstimateInr = costEstimateInr,
            waypoints = waypoints,
            participants = listOf(RideParticipant(uid, RsvpStatus.GOING)),
            checklist = listOf(
                ChecklistItem(newId("chk"), "Full tank before meeting point", false),
                ChecklistItem(newId("chk"), "Full riding gear & valid documents", false)
            ),
            spotsLeft = spotsLeft,
            status = RideStatus.UPCOMING,
            durationLabel = "${(distanceKm / 45).coerceAtLeast(2)}h 30m",
            coverImage = "rc://ride/${title.trim().lowercase()}_${ridingStyle.trim().lowercase()}"
        )
        val autoPost = FeedPost(
            id = newId("p"),
            userId = uid,
            groupId = groupId,
            caption = "Planned a new ride: ${ride.title} (${ride.route} • ${ride.distanceKm} km on ${ride.dateLabel}).",
            location = ride.meetingPoint,
            imageUrl = ride.coverImage,
            createdAt = "Just now",
            likesCount = 1,
            isLiked = true,
            linkedRoute = "ride_detail/${ride.id}",
            linkedLabel = "Open Ride • ${ride.distanceKm} km"
        )
        _uiState.update {
            RiderStatsCalculator.applyToCurrentUser(
                it.copy(
                    rides = listOf(ride) + it.rides,
                    posts = listOf(autoPost) + it.posts
                )
            )
        }
        cloudSync?.persistRide(ride)
        cloudSync?.persistPost(autoPost)
        cloudSync?.submitSharedRide(ride)
        cloudSync?.submitSharedPost(autoPost)
        cloudSync?.persistProfile()
        showToast("Ride created, added to My Rides & posted to feed!")
    }

    fun addPhotoToRideAlbum(rideId: String, seed: String) {
        val url = if (seed.startsWith("rc://") || seed.startsWith("rcmedia://") || seed.startsWith("content://") || seed.startsWith("file://")) seed else "rc://album/$seed"
        _uiState.update { state ->
            state.copy(rides = state.rides.map {
                if (it.id == rideId) it.copy(albumPhotos = listOf(url) + it.albumPhotos) else it
            })
        }
        _uiState.value.rideById(rideId)?.let { cloudSync?.persistRide(it) }
        showToast("Photo added to ride album")
    }

    fun triggerLiveSos() {
        _uiState.update { it.copy(liveSosTriggered = true) }
        showToast("SOS alert dispatched to Road Captain & emergency contact!")
    }

    fun clearLiveSos() {
        _uiState.update { it.copy(liveSosTriggered = false) }
    }

    fun toggleFallingBehindDemo() {
        val next = !_uiState.value.liveFallingBehindDemo
        _uiState.update { it.copy(liveFallingBehindDemo = next) }
        if (next) showToast("Alert: Pranav (Sweeper) is 1.8 km behind pack")
    }

    fun startLiveRideSession(rideId: String) {
        _uiState.update { it.copy(activeLiveRideId = rideId) }
        cloudSync?.startLiveRidePackObserver(rideId)
    }

    fun stopLiveRideSession(rideId: String) {
        _uiState.update { it.copy(activeLiveRideId = null) }
        cloudSync?.clearLiveRideLocation(rideId)
        cloudSync?.stopLiveRidePackObserver()
    }

    fun broadcastLiveGpsPoint(
        rideId: String,
        lat: Double,
        lng: Double,
        speedKmh: Int,
        status: String = "RIDING"
    ) {
        val state = _uiState.value
        if (state.settings.hideLiveLocation) return
        val loc = LivePackMemberLocation(
            userId = state.currentUserId,
            rideId = rideId,
            riderName = state.currentUser.name,
            avatarInitials = state.currentUser.avatarInitials,
            latitude = lat,
            longitude = lng,
            speedKmh = speedKmh.coerceIn(0, 350),
            status = status
        )
        _uiState.update { s ->
            val others = s.livePackLocations.filterNot { it.userId == loc.userId }
            s.copy(livePackLocations = listOf(loc) + others)
        }
        cloudSync?.broadcastLiveRideLocation(loc)
    }

    // ---- Groups ----
    fun joinOrRequestGroup(groupId: String) {
        val uid = _uiState.value.currentUserId
        var toastMsg = ""
        _uiState.update { state ->
            state.copy(groups = state.groups.map { g ->
                if (g.id != groupId) g else {
                    if (uid in g.memberIds) {
                        toastMsg = "Left ${g.name}"
                        g.copy(
                            memberIds = g.memberIds - uid,
                            memberCount = (g.memberCount - 1).coerceAtLeast(0)
                        )
                    } else if (g.privacy == GroupPrivacy.PUBLIC) {
                        toastMsg = "Joined ${g.name}!"
                        g.copy(
                            memberIds = g.memberIds + uid,
                            memberCount = g.memberCount + 1,
                            isRequestedByMe = false
                        )
                    } else {
                        val req = !g.isRequestedByMe
                        toastMsg = if (req) "Join request sent to ${g.name} admins" else "Request cancelled"
                        g.copy(isRequestedByMe = req)
                    }
                }
            })
        }
        _uiState.value.groupById(groupId)?.let { cloudSync?.syncSharedGroupMembership(it) }
        cloudSync?.persistProfile()
        showToast(toastMsg)
    }

    fun approveJoinRequest(groupId: String, riderId: String, approve: Boolean) {
        _uiState.update { state ->
            state.copy(groups = state.groups.map { g ->
                if (g.id != groupId) g else {
                    g.copy(
                        pendingRequestRiderIds = g.pendingRequestRiderIds - riderId,
                        memberIds = if (approve && riderId !in g.memberIds) g.memberIds + riderId else g.memberIds,
                        memberCount = if (approve) g.memberCount + 1 else g.memberCount
                    )
                }
            })
        }
        showToast(if (approve) "Member approved!" else "Request declined")
    }

    fun sendGroupChat(groupId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msg = ChatMessage(newId("gc"), _uiState.value.currentUserId, clean, "Just now")
        _uiState.update { state ->
            val current = state.groupChats[groupId].orEmpty()
            val updatedGroups = state.groups.map {
                if (it.id == groupId) it.copy(unreadCount = 0) else it
            }
            state.copy(
                groupChats = state.groupChats + (groupId to (current + msg)),
                groups = updatedGroups
            )
        }
        val msgs = _uiState.value.groupChats[groupId].orEmpty()
        cloudSync?.persistChat(CloudChatRecord("group_$groupId", "group", groupId, 0, msgs))
        val groupName = _uiState.value.groupById(groupId)?.name ?: "Group Chat"
        cloudSync?.sendSharedGroupMessage(groupId, groupName, msgs)
    }

    fun clearGroupUnread(groupId: String) {
        _uiState.update { state ->
            state.copy(groups = state.groups.map {
                if (it.id == groupId) it.copy(unreadCount = 0) else it
            })
        }
    }

    fun saveGroup(
        editingGroupId: String?,
        name: String,
        city: String,
        type: GroupType,
        privacy: GroupPrivacy,
        description: String,
        rulesText: String,
        socialLinks: Map<String, String> = emptyMap()
    ) {
        val rules = rulesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("Ride safe and wear full protective gear.") }
        val cleanSocials = SocialLinkUtils.sanitizeLinksMap(socialLinks)
        val uid = _uiState.value.currentUserId
        if (editingGroupId == null) {
            val newGroup = Group(
                id = newId("g"),
                name = name.trim(),
                type = type,
                privacy = privacy,
                city = city.trim(),
                memberCount = 1,
                coverImage = "rc://group/${type.name.lowercase()}_${name.trim().lowercase()}",
                description = description.trim(),
                rules = rules,
                adminIds = listOf(uid),
                memberIds = listOf(uid),
                socialLinks = cleanSocials
            )
            val autoPost = FeedPost(
                id = newId("p"),
                userId = uid,
                groupId = newGroup.id,
                caption = "Started a new ${newGroup.type.label} club: ${newGroup.name} in ${newGroup.city}! ${newGroup.description}".trim(),
                location = newGroup.city,
                imageUrl = newGroup.coverImage,
                createdAt = "Just now",
                likesCount = 1,
                isLiked = true,
                linkedRoute = "group_detail/${newGroup.id}",
                linkedLabel = "View Club • ${newGroup.name}"
            )
            _uiState.update {
                it.copy(
                    groups = listOf(newGroup) + it.groups,
                    posts = listOf(autoPost) + it.posts
                )
            }
            cloudSync?.submitSharedGroup(newGroup)
            cloudSync?.submitSharedPost(autoPost)
            showToast("Group '${newGroup.name}' created & submitted for community directory!")
        } else {
            _uiState.update { state ->
                state.copy(groups = state.groups.map { g ->
                    if (g.id == editingGroupId) {
                        g.copy(
                            name = name.trim(),
                            city = city.trim(),
                            type = type,
                            privacy = privacy,
                            description = description.trim(),
                            rules = rules,
                            socialLinks = cleanSocials
                        )
                    } else g
                })
            }
            showToast("Group updated!")
        }
    }

    fun buyOrClaimMerch(
        merchId: String,
        selectedSize: String,
        quantity: Int,
        fulfillmentNote: String,
        paymentRef: String = ""
    ) {
        val stateSnapshot = _uiState.value
        val item = stateSnapshot.clubMerch.find { it.id == merchId } ?: return
        val isFree = item.availability != MerchAvailability.FOR_SALE
        val qty = if (isFree) 1 else quantity.coerceIn(1, item.stockLeft.coerceAtLeast(1))
        if (item.stockLeft <= 0) {
            showToast("Sorry, ${item.name} is out of stock.")
            return
        }
        if (isFree && item.claimedByMe) {
            showToast("You already claimed ${item.name}!")
            return
        }
        val total = if (isFree) 0 else item.priceInr * qty
        val group = stateSnapshot.groupById(item.groupId)
        val clubName = group?.name ?: "RideCircle Club"
        val resolvedNote = buildString {
            append(fulfillmentNote.trim().ifEmpty { "Pickup at next club ride" })
            if (paymentRef.isNotBlank()) append(" • UPI Ref: ${paymentRef.trim()}")
        }
        val order = MerchOrder(
            id = newId("mo"),
            merchId = item.id,
            groupId = item.groupId,
            itemName = item.name,
            category = item.category,
            availability = item.availability,
            selectedSize = selectedSize,
            quantity = qty,
            totalInr = total,
            fulfillmentNote = resolvedNote,
            timestamp = "Just now"
        )
        val actionCaption = when (item.availability) {
            MerchAvailability.FREEBIE -> "Claimed a freebie from $clubName: ${item.name} ($selectedSize)!"
            MerchAvailability.GIVEAWAY -> "Entered & claimed the $clubName giveaway: ${item.name}!"
            MerchAvailability.FOR_SALE -> "Picked up official $clubName merch: ${qty}x ${item.name} ($selectedSize) • ${formatInrShort(total).let { "₹$it" }}!"
        }
        val autoPost = FeedPost(
            id = newId("p"),
            userId = stateSnapshot.currentUserId,
            groupId = item.groupId,
            caption = actionCaption,
            location = group?.city ?: stateSnapshot.currentUser.city,
            imageUrl = item.photoUrl,
            createdAt = "Just now",
            likesCount = 1,
            isLiked = true,
            linkedRoute = "group_detail/${item.groupId}",
            linkedLabel = "View $clubName Merch"
        )
        _uiState.update { state ->
            state.copy(
                clubMerch = state.clubMerch.map { m ->
                    if (m.id != merchId) m
                    else m.copy(
                        stockLeft = (m.stockLeft - qty).coerceAtLeast(0),
                        claimedByMe = if (isFree) true else m.claimedByMe,
                        myOrderCount = m.myOrderCount + qty
                    )
                },
                merchOrders = listOf(order) + state.merchOrders,
                posts = listOf(autoPost) + state.posts
            )
        }
        cloudSync?.persistPost(autoPost)
        cloudSync?.submitSharedPost(autoPost)
        val toastText = when (item.availability) {
            MerchAvailability.FREEBIE -> "Freebie claimed: ${item.name}! Posted to feed."
            MerchAvailability.GIVEAWAY -> "Giveaway entry confirmed for ${item.name}!"
            MerchAvailability.FOR_SALE -> {
                val refSuffix = if (paymentRef.isNotBlank()) " • UPI ${paymentRef.trim()}" else ""
                "Order placed (${qty}x ${item.name}) • ₹${formatInrShort(total)}$refSuffix"
            }
        }
        showToast(toastText)
    }

    fun createClubMerch(
        groupId: String,
        name: String,
        category: MerchCategory,
        availability: MerchAvailability,
        priceInr: Int,
        sizesText: String,
        stockLeft: Int,
        description: String,
        eligibilityNote: String
    ) {
        val group = _uiState.value.groupById(groupId)
        val cleanSizes = sizesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty {
                when (category) {
                    MerchCategory.TSHIRT, MerchCategory.JERSEY -> listOf("S", "M", "L", "XL")
                    else -> listOf("Free Size")
                }
            }
        val effectivePrice = if (availability == MerchAvailability.FOR_SALE) priceInr.coerceAtLeast(99) else 0
        val photoSeed = when (category) {
            MerchCategory.TSHIRT -> "rc://merch_tshirt_${groupId}_${name.trim().lowercase()}"
            MerchCategory.JERSEY -> "rc://merch_jersey_${groupId}_${name.trim().lowercase()}"
            MerchCategory.CAP -> "rc://merch_cap_${groupId}_${name.trim().lowercase()}"
            MerchCategory.KEYCHAIN -> "rc://merch_keychain_${groupId}_${name.trim().lowercase()}"
            MerchCategory.PATCH -> "rc://merch_patch_${groupId}_${name.trim().lowercase()}"
            MerchCategory.ACCESSORY -> "rc://merch_accessory_${groupId}_${name.trim().lowercase()}"
        }
        val newItem = ClubMerchItem(
            id = newId("cm"),
            groupId = groupId,
            name = name.trim(),
            category = category,
            availability = availability,
            priceInr = effectivePrice,
            sizes = cleanSizes,
            stockLeft = stockLeft.coerceAtLeast(1),
            description = description.trim().ifEmpty { "Official franchise drop from ${group?.name ?: "Club"}." },
            eligibilityNote = eligibilityNote.trim().ifEmpty {
                when (availability) {
                    MerchAvailability.FREEBIE -> "Freebie for club members"
                    MerchAvailability.GIVEAWAY -> "Limited club ride giveaway"
                    MerchAvailability.FOR_SALE -> "Official Club Franchise"
                }
            },
            photoUrl = photoSeed
        )
        val labelTag = when (availability) {
            MerchAvailability.FREEBIE -> "FREEBIE"
            MerchAvailability.GIVEAWAY -> "GIVEAWAY"
            MerchAvailability.FOR_SALE -> "₹${formatInrShort(effectivePrice)}"
        }
        val autoPost = FeedPost(
            id = newId("p"),
            userId = _uiState.value.currentUserId,
            groupId = groupId,
            caption = "New ${group?.name ?: "Club"} merch drop ($labelTag): ${newItem.name} — ${newItem.eligibilityNote}",
            location = group?.city ?: _uiState.value.currentUser.city,
            imageUrl = newItem.photoUrl,
            createdAt = "Just now",
            likesCount = 1,
            isLiked = true,
            linkedRoute = "group_detail/$groupId",
            linkedLabel = "Grab in Club Merch"
        )
        _uiState.update { state ->
            state.copy(
                clubMerch = listOf(newItem) + state.clubMerch,
                posts = listOf(autoPost) + state.posts
            )
        }
        cloudSync?.submitSharedClubMerch(newItem)
        cloudSync?.submitSharedPost(autoPost)
        showToast("${newItem.name} dropped in ${group?.name ?: "club"} store!")
    }

    // ---- Garage & Gear ----
    fun saveVehicle(
        editingId: String?,
        name: String,
        make: String,
        model: String,
        year: Int,
        type: VehicleType,
        regNo: String,
        odometerKm: Int,
        specs: String,
        modsText: String,
        serviceDueDate: String,
        nextServiceKm: Int,
        insuranceExpiry: String,
        pucExpiry: String,
        accessories: List<VehicleAccessory> = emptyList(),
        isUsedVehicle: Boolean = false,
        showroomName: String = "",
        showroomCity: String = "",
        showroomPhone: String = "",
        showroomAddress: String = "",
        purchaseDate: String = "",
        purchasePriceInr: Int = 0,
        previousOwnersCount: Int = 0,
        previousOwnerName: String = "",
        purchaseOdometerKm: Int = 0,
        acquisitionNotes: String = "",
        photos: List<String> = emptyList()
    ) {
        val textMods = modsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val resolvedAccessories = if (accessories.isNotEmpty()) {
            accessories
        } else {
            textMods.mapIndexed { idx, mod ->
                VehicleAccessory(
                    id = newId("acc_$idx"),
                    category = AccessoryCategory.PROTECTION_ARMOR,
                    subCategory = "Custom Accessory",
                    brand = "",
                    productName = mod,
                    installedDate = DateUtils.todayIso()
                )
            }
        }
        val mods = resolvedAccessories.map { it.displayTitle }.ifEmpty { textMods }
        val cleanShowroomName = showroomName.trim()
        val cleanShowroomCity = showroomCity.trim()
        val cleanShowroomPhone = showroomPhone.trim()
        val cleanShowroomAddress = showroomAddress.trim()
        val cleanPurchaseDate = purchaseDate.trim()
        val cleanPrice = purchasePriceInr.coerceAtLeast(0)
        val resolvedOwnersCount = if (isUsedVehicle) previousOwnersCount.coerceAtLeast(1) else 0
        val cleanPrevOwnerName = if (isUsedVehicle) previousOwnerName.trim() else ""
        val resolvedPurchaseOdo = if (isUsedVehicle) purchaseOdometerKm.coerceAtLeast(0) else 0
        val cleanAcqNotes = if (isUsedVehicle) acquisitionNotes.trim() else ""

        if (editingId == null) {
            val v = Vehicle(
                id = newId("v"),
                ownerId = _uiState.value.currentUserId,
                name = name.trim(),
                make = make.trim(),
                model = model.trim(),
                year = year,
                type = type,
                registrationNo = regNo.trim().uppercase(),
                specs = specs.trim(),
                mods = mods,
                odometerKm = odometerKm,
                nextServiceDueDate = serviceDueDate,
                nextServiceKm = nextServiceKm,
                insuranceExpiry = insuranceExpiry,
                pucExpiry = pucExpiry,
                photos = photos.filter { it.isNotBlank() }.distinct().ifEmpty {
                    listOf("rc://veh/${type.name.lowercase()}_${make.trim().lowercase()}_${model.trim().lowercase()}")
                },
                serviceLogs = emptyList(),
                fuelLogs = emptyList(),
                accessories = resolvedAccessories,
                isUsedVehicle = isUsedVehicle,
                showroomName = cleanShowroomName,
                showroomCity = cleanShowroomCity,
                showroomPhone = cleanShowroomPhone,
                showroomAddress = cleanShowroomAddress,
                purchaseDate = cleanPurchaseDate,
                purchasePriceInr = cleanPrice,
                previousOwnersCount = resolvedOwnersCount,
                previousOwnerName = cleanPrevOwnerName,
                purchaseOdometerKm = resolvedPurchaseOdo,
                acquisitionNotes = cleanAcqNotes
            )
            val autoPost = FeedPost(
                id = newId("p"),
                userId = _uiState.value.currentUserId,
                groupId = null,
                caption = buildString {
                    val conditionLabel = if (v.isUsedVehicle) "pre-owned" else "new"
                    append("Added a $conditionLabel ${v.year} ${v.make} ${v.model} (${v.name}) to my Garage!")
                    if (v.showroomName.isNotBlank()) append(" From ${v.showroomName}")
                    if (v.specs.isNotBlank()) append(" • ${v.specs}")
                },
                location = _uiState.value.currentUser.city,
                imageUrl = v.photos.firstOrNull() ?: "rc://veh/${type.name.lowercase()}_${make.trim().lowercase()}",
                createdAt = "Just now",
                likesCount = 1,
                isLiked = true,
                linkedRoute = "vehicle_detail/${v.id}",
                linkedLabel = "View in Garage • ${v.name}",
                updatedAtMillis = System.currentTimeMillis()
            )
            _uiState.update {
                RiderStatsCalculator.applyToCurrentUser(
                    it.copy(
                        vehicles = listOf(v) + it.vehicles,
                        posts = listOf(autoPost) + it.posts
                    )
                )
            }
            cloudSync?.persistVehicle(v)
            cloudSync?.persistPost(autoPost)
            cloudSync?.submitSharedPost(autoPost)
            cloudSync?.persistProfile()
            showToast(
                if (_uiState.value.settings.privateGarage) "Vehicle added to your Garage (hidden from posts while Public Garage Visibility is OFF)"
                else "Vehicle added to Garage & posted to feed!"
            )
        } else {
            val cleanPhotos = photos.filter { it.isNotBlank() }.distinct()
            _uiState.update { state ->
                RiderStatsCalculator.applyToCurrentUser(
                    state.copy(vehicles = state.vehicles.map { v ->
                        if (v.id == editingId) {
                            v.copy(
                                name = name.trim(),
                                make = make.trim(),
                                model = model.trim(),
                                year = year,
                                type = type,
                                registrationNo = regNo.trim().uppercase(),
                                odometerKm = odometerKm,
                                specs = specs.trim(),
                                mods = mods,
                                nextServiceDueDate = serviceDueDate,
                                nextServiceKm = nextServiceKm,
                                insuranceExpiry = insuranceExpiry,
                                pucExpiry = pucExpiry,
                                photos = cleanPhotos.ifEmpty { v.photos },
                                accessories = resolvedAccessories,
                                isUsedVehicle = isUsedVehicle,
                                showroomName = cleanShowroomName,
                                showroomCity = cleanShowroomCity,
                                showroomPhone = cleanShowroomPhone,
                                showroomAddress = cleanShowroomAddress,
                                purchaseDate = cleanPurchaseDate,
                                purchasePriceInr = cleanPrice,
                                previousOwnersCount = resolvedOwnersCount,
                                previousOwnerName = cleanPrevOwnerName,
                                purchaseOdometerKm = resolvedPurchaseOdo,
                                acquisitionNotes = cleanAcqNotes
                            )
                        } else v
                    })
                )
            }
            _uiState.value.vehicleById(editingId)?.let { cloudSync?.persistVehicle(it) }
            cloudSync?.persistProfile()
            showToast("Vehicle updated!")
        }
        cloudSync?.syncBackgroundReminders()
    }

    fun addVehicleAccessory(
        vehicleId: String,
        category: AccessoryCategory,
        subCategory: String,
        brand: String,
        productName: String,
        notes: String = "",
        priceInr: Int = 0,
        installedDate: String = DateUtils.todayIso(),
        postToFeed: Boolean = true,
        photos: List<String> = emptyList(),
        storeName: String = "",
        storeWebsite: String = "",
        isOnlinePurchase: Boolean = false,
        categoryId: String = category.name,
        categoryLabel: String = ""
    ) {
        saveVehicleAccessory(
            vehicleId = vehicleId,
            editingAccessoryId = null,
            category = category,
            subCategory = subCategory,
            brand = brand,
            productName = productName,
            notes = notes,
            priceInr = priceInr,
            installedDate = installedDate,
            photos = photos,
            postToFeed = postToFeed,
            storeName = storeName,
            storeWebsite = storeWebsite,
            isOnlinePurchase = isOnlinePurchase,
            categoryId = categoryId,
            categoryLabel = categoryLabel
        )
    }

    fun saveVehicleAccessory(
        vehicleId: String,
        editingAccessoryId: String?,
        category: AccessoryCategory,
        subCategory: String,
        brand: String,
        productName: String,
        notes: String = "",
        priceInr: Int = 0,
        installedDate: String = DateUtils.todayIso(),
        photos: List<String> = emptyList(),
        postToFeed: Boolean = true,
        storeName: String = "",
        storeWebsite: String = "",
        isOnlinePurchase: Boolean = false,
        categoryId: String = category.name,
        categoryLabel: String = ""
    ) {
        val vehicle = _uiState.value.vehicleById(vehicleId) ?: return
        val resolvedCatId = categoryId.trim().ifBlank { category.name }
        val resolvedCatLabel = categoryLabel.trim().ifBlank {
            _uiState.value.accessoryTaxonomy.specForId(resolvedCatId).label.ifBlank { category.label }
        }
        val taxonomyPhotoPresets = _uiState.value.accessoryTaxonomy.photoPresetsFor(resolvedCatId)
        val resolvedPhotos = photos.filter { it.isNotBlank() }.distinct().ifEmpty {
            listOfNotNull(
                taxonomyPhotoPresets.firstOrNull()?.uri
                    ?: AccessoryCatalog.photoPresetsFor(category).firstOrNull()?.uri
            )
        }
        val cleanStoreName = storeName.trim()
        val cleanStoreWebsite = storeWebsite.trim()
        if (editingAccessoryId == null) {
            val newAcc = VehicleAccessory(
                id = newId("acc"),
                category = category,
                subCategory = subCategory.trim(),
                brand = brand.trim(),
                productName = productName.trim(),
                notes = notes.trim(),
                installedDate = installedDate.trim().ifEmpty { DateUtils.todayIso() },
                priceInr = priceInr.coerceAtLeast(0),
                photos = resolvedPhotos,
                storeName = cleanStoreName,
                storeWebsite = cleanStoreWebsite,
                isOnlinePurchase = isOnlinePurchase,
                categoryId = resolvedCatId,
                categoryLabel = resolvedCatLabel
            )
            var createdAutoPost: FeedPost? = null
            _uiState.update { state ->
                val updatedVehicles = state.vehicles.map { v ->
                    if (v.id != vehicleId) v else {
                        val base = v.effectiveAccessories
                        val nextList = listOf(newAcc) + base
                        v.copy(
                            accessories = nextList,
                            mods = nextList.map { it.displayTitle }
                        )
                    }
                }
                val updatedPosts = if (postToFeed) {
                    val autoPost = FeedPost(
                        id = newId("p"),
                        userId = state.currentUserId,
                        groupId = null,
                        caption = buildString {
                            append("Installed new ${newAcc.effectiveCategoryLabel} accessory on ${vehicle.name}: ${newAcc.displayTitle} (${newAcc.subCategory}).")
                            if (newAcc.storeName.isNotBlank()) append(" Sourced from ${newAcc.storeName}.")
                            if (newAcc.notes.isNotBlank()) append(" • ${newAcc.notes}")
                        },
                        location = state.currentUser.city,
                        imageUrl = newAcc.galleryPhotos.firstOrNull()
                            ?: vehicle.photos.firstOrNull()
                            ?: "rc://veh/${vehicle.type.name.lowercase()}_${vehicle.model.lowercase()}",
                        createdAt = "Just now",
                        likesCount = 1,
                        isLiked = true,
                        linkedRoute = "accessory_detail/${vehicle.id}/${newAcc.id}",
                        linkedLabel = "View Accessory • ${newAcc.displayTitle}",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    createdAutoPost = autoPost
                    listOf(autoPost) + state.posts
                } else state.posts
                state.copy(vehicles = updatedVehicles, posts = updatedPosts)
            }
            _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
            createdAutoPost?.let { post ->
                cloudSync?.persistPost(post)
                cloudSync?.submitSharedPost(post)
            }
            showToast(
                when {
                    postToFeed && _uiState.value.settings.privateGarage ->
                        "Accessory '${newAcc.displayTitle}' added (hidden from posts while Public Garage Visibility is OFF)"
                    postToFeed -> "Accessory '${newAcc.displayTitle}' added & posted!"
                    else -> "Accessory '${newAcc.displayTitle}' added to ${vehicle.name}!"
                }
            )
        } else {
            val updatedAcc = VehicleAccessory(
                id = editingAccessoryId,
                category = category,
                subCategory = subCategory.trim(),
                brand = brand.trim(),
                productName = productName.trim(),
                notes = notes.trim(),
                installedDate = installedDate.trim().ifEmpty { DateUtils.todayIso() },
                priceInr = priceInr.coerceAtLeast(0),
                photos = resolvedPhotos,
                storeName = cleanStoreName,
                storeWebsite = cleanStoreWebsite,
                isOnlinePurchase = isOnlinePurchase,
                categoryId = resolvedCatId,
                categoryLabel = resolvedCatLabel
            )
            _uiState.update { state ->
                state.copy(vehicles = state.vehicles.map { v ->
                    if (v.id != vehicleId) v else {
                        val base = v.effectiveAccessories
                        val replaced = base.map { existing ->
                            if (existing.id == editingAccessoryId) updatedAcc else existing
                        }
                        v.copy(
                            accessories = replaced,
                            mods = replaced.map { it.displayTitle }
                        )
                    }
                })
            }
            _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
            showToast("Accessory '${updatedAcc.displayTitle}' updated!")
        }
    }

    fun removeVehicleAccessory(vehicleId: String, accessoryId: String) {
        _uiState.update { state ->
            state.copy(vehicles = state.vehicles.map { v ->
                if (v.id != vehicleId) v else {
                    val nextList = v.effectiveAccessories.filterNot { it.id == accessoryId }
                    v.copy(
                        accessories = nextList,
                        mods = nextList.map { it.displayTitle }
                    )
                }
            })
        }
        _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
        showToast("Accessory removed")
    }

    fun addServiceLog(
        vehicleId: String,
        title: String,
        workshop: String,
        odo: Int,
        costInr: Int,
        notes: String,
        serviceCenterCity: String = "",
        serviceCenterPhone: String = "",
        serviceCenterAddress: String = "",
        serviceType: String = "Authorized Service",
        contactPersonName: String = "",
        contactPersonPhone: String = "",
        serviceBillUri: String = "",
        serviceBillLabel: String = ""
    ) {
        val entry = ServiceLogEntry(
            id = newId("sl"),
            vehicleId = vehicleId,
            date = DateUtils.todayIso(),
            odometerKm = odo,
            title = title.trim(),
            workshop = workshop.trim(),
            costInr = costInr,
            notes = notes.trim(),
            serviceCenterCity = serviceCenterCity.trim(),
            serviceCenterPhone = serviceCenterPhone.trim(),
            serviceCenterAddress = serviceCenterAddress.trim(),
            serviceType = serviceType.trim().ifEmpty { "Authorized Service" },
            contactPersonName = contactPersonName.trim(),
            contactPersonPhone = contactPersonPhone.trim(),
            serviceBillUri = serviceBillUri.trim(),
            serviceBillLabel = serviceBillLabel.trim()
        )
        _uiState.update { state ->
            state.copy(vehicles = state.vehicles.map { v ->
                if (v.id == vehicleId) {
                    v.copy(
                        odometerKm = maxOf(v.odometerKm, odo),
                        serviceLogs = listOf(entry) + v.serviceLogs
                    )
                } else v
            })
        }
        _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
        showToast("Service record & centre details saved")
    }

    fun addFuelLog(vehicleId: String, odometerKm: Int, litres: Float, costInr: Int) {
        _uiState.update { state ->
            state.copy(vehicles = state.vehicles.map { v ->
                if (v.id != vehicleId) v else {
                    val lastOdo = v.fuelLogs.lastOrNull()?.odometerKm ?: (odometerKm - 250)
                    val dist = (odometerKm - lastOdo).coerceAtLeast(40)
                    val kmpl = ((dist / litres.coerceAtLeast(1f)) * 10f).toInt() / 10f
                    val entry = FuelLogEntry(newId("fl"), vehicleId, DateUtils.todayIso(), odometerKm, litres, costInr, kmpl)
                    v.copy(
                        odometerKm = maxOf(v.odometerKm, odometerKm),
                        fuelLogs = v.fuelLogs + entry
                    )
                }
            })
        }
        _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
        showToast("Fuel fill-up logged!")
    }

    fun prefillListingFromVehicle(vehicle: Vehicle) {
        _uiState.update {
            it.copy(
                listingPrefill = ListingPrefill(
                    vehicleId = vehicle.id,
                    title = "${vehicle.year} ${vehicle.make} ${vehicle.model}",
                    category = if (vehicle.type == VehicleType.BIKE) ListingCategory.BIKES else ListingCategory.BICYCLES,
                    year = vehicle.year,
                    specs = vehicle.specs,
                    description = "Odometer: ${vehicle.odometerKm} km. Reg: ${vehicle.registrationNo}. Mods: ${vehicle.mods.joinToString(", ")}.",
                    photoUrl = vehicle.photos.firstOrNull() ?: "rc://veh/${vehicle.type.name.lowercase()}_${vehicle.model.lowercase()}"
                )
            )
        }
    }

    fun clearListingPrefill() {
        _uiState.update { it.copy(listingPrefill = null) }
    }

    fun saveGearItem(
        editingId: String?,
        category: GearCategory,
        name: String,
        brand: String,
        size: String,
        purchaseDate: String,
        expiryDate: String?,
        condition: String,
        specsSummary: String = "",
        photos: List<String> = emptyList(),
        storeName: String = "",
        storeWebsite: String = "",
        isOnlinePurchase: Boolean = false,
        categoryId: String = category.name,
        categoryLabel: String = ""
    ) {
        val cleanSpecs = specsSummary.trim()
        val cleanPhotos = photos.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val cleanStoreName = storeName.trim()
        val cleanStoreWebsite = storeWebsite.trim()
        val resolvedCatId = categoryId.trim().ifBlank { category.name }
        val resolvedCatLabel = categoryLabel.trim().ifBlank {
            _uiState.value.gearTaxonomy.specForId(resolvedCatId).label.ifBlank { category.label }
        }
        val taxonomyPresets = _uiState.value.gearTaxonomy.photoPresetsFor(resolvedCatId)
        if (editingId == null) {
            val resolvedPhotos = cleanPhotos.ifEmpty {
                listOf(
                    taxonomyPresets.firstOrNull()?.uri
                        ?: GearCatalog.photoPresetsFor(category).firstOrNull()?.uri
                        ?: "rc://gear/${resolvedCatId.lowercase()}_${name.trim().lowercase()}"
                )
            }
            val item = GearItem(
                id = newId("gr"),
                ownerId = _uiState.value.currentUserId,
                category = category,
                name = name.trim(),
                brand = brand.trim(),
                size = size.trim(),
                purchaseDate = purchaseDate.trim(),
                expiryDate = expiryDate?.trim()?.takeIf { it.isNotEmpty() },
                condition = condition.trim(),
                photoUrl = resolvedPhotos.first(),
                specsSummary = cleanSpecs,
                photos = resolvedPhotos,
                storeName = cleanStoreName,
                storeWebsite = cleanStoreWebsite,
                isOnlinePurchase = isOnlinePurchase,
                categoryId = resolvedCatId,
                categoryLabel = resolvedCatLabel
            )
            val autoPostId = newId("p")
            val gearDisplayTitle = listOf(item.brand, item.name)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { item.effectiveCategoryLabel }
            val autoPost = FeedPost(
                id = autoPostId,
                userId = _uiState.value.currentUserId,
                groupId = null,
                caption = buildString {
                    append("Added new ${item.effectiveCategoryLabel.lowercase()} to my Gear Vault: ${item.brand} ${item.name} (${item.size}, ${item.condition}).")
                    if (item.storeName.isNotBlank()) append(" Bought from ${item.storeName}.")
                    if (cleanSpecs.isNotBlank()) append(" • $cleanSpecs")
                },
                location = _uiState.value.currentUser.city,
                imageUrl = item.photoUrl,
                createdAt = "Just now",
                likesCount = 1,
                isLiked = true,
                linkedRoute = "gear_post_detail/$autoPostId",
                linkedLabel = "View Gear • $gearDisplayTitle".take(120),
                updatedAtMillis = System.currentTimeMillis()
            )
            _uiState.update {
                it.copy(
                    gear = listOf(item) + it.gear,
                    posts = listOf(autoPost) + it.posts
                )
            }
            cloudSync?.persistGear(item)
            cloudSync?.persistPost(autoPost)
            cloudSync?.submitSharedPost(autoPost)
            showToast(
                if (_uiState.value.settings.privateGarage) "Gear added to your Vault (hidden from posts while Public Garage Visibility is OFF)"
                else "Gear added & posted to feed!"
            )
        } else {
            _uiState.update { state ->
                state.copy(gear = state.gear.map { g ->
                    if (g.id == editingId) {
                        val resolvedPhotos = cleanPhotos.ifEmpty {
                            g.galleryPhotos.ifEmpty {
                                listOf(
                                    taxonomyPresets.firstOrNull()?.uri
                                        ?: GearCatalog.photoPresetsFor(category).firstOrNull()?.uri
                                        ?: "rc://gear/${resolvedCatId.lowercase()}_${name.trim().lowercase()}"
                                )
                            }
                        }
                        g.copy(
                            category = category,
                            name = name.trim(),
                            brand = brand.trim(),
                            size = size.trim(),
                            purchaseDate = purchaseDate.trim(),
                            expiryDate = expiryDate?.trim()?.takeIf { it.isNotEmpty() },
                            condition = condition.trim(),
                            photoUrl = resolvedPhotos.first(),
                            specsSummary = cleanSpecs,
                            photos = resolvedPhotos,
                            storeName = cleanStoreName,
                            storeWebsite = cleanStoreWebsite,
                            isOnlinePurchase = isOnlinePurchase,
                            categoryId = resolvedCatId,
                            categoryLabel = resolvedCatLabel
                        )
                    } else g
                })
            }
            _uiState.value.gearById(editingId)?.let { cloudSync?.persistGear(it) }
            showToast("Gear item updated!")
        }
        cloudSync?.syncBackgroundReminders()
    }

    fun removeGearItem(gearId: String) {
        val removedName = _uiState.value.gearById(gearId)?.name ?: "Gear item"
        _uiState.update { state ->
            state.copy(gear = state.gear.filterNot { it.id == gearId })
        }
        cloudSync?.deleteGear(gearId)
        showToast("Removed '$removedName' from Gear Vault")
    }

    // ---- Travelogues ----
    fun toggleLikeTravelogue(id: String) {
        _uiState.update { state ->
            state.copy(travelogues = state.travelogues.map { t ->
                if (t.id == id) {
                    val liked = !t.isLiked
                    t.copy(isLiked = liked, likesCount = (t.likesCount + if (liked) 1 else -1).coerceAtLeast(0))
                } else t
            })
        }
    }

    fun toggleSaveTravelogue(id: String) {
        var saved = false
        _uiState.update { state ->
            state.copy(travelogues = state.travelogues.map { t ->
                if (t.id == id) {
                    saved = !t.isSaved
                    t.copy(isSaved = saved)
                } else t
            })
        }
        showToast(if (saved) "Travelogue bookmarked" else "Removed from bookmarks")
    }

    fun addCommentToTravelogue(travelogueId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val c = PostComment(newId("tc"), _uiState.value.currentUserId, clean, "Just now")
        _uiState.update { state ->
            state.copy(travelogues = state.travelogues.map {
                if (it.id == travelogueId) it.copy(comments = it.comments + c) else it
            })
        }
        showToast("Comment added")
    }

    fun saveTravelogue(
        rideId: String?,
        title: String,
        routeSummary: String,
        totalKm: Int,
        days: List<TravelogueDay>,
        isDraft: Boolean
    ) {
        val uid = _uiState.value.currentUserId
        val trav = Travelogue(
            id = newId("t"),
            userId = uid,
            rideId = rideId,
            title = title.trim(),
            coverImage = days.firstOrNull()?.photoUrl ?: "rc://trav/${title.trim().lowercase()}",
            routeSummary = routeSummary.trim(),
            totalKm = totalKm,
            days = days,
            likesCount = if (isDraft) 0 else 1,
            isLiked = !isDraft,
            isDraft = isDraft,
            createdAt = "Just now"
        )
        _uiState.update { state ->
            val newPosts = if (!isDraft) {
                val linkedPost = FeedPost(
                    id = newId("p"),
                    userId = uid,
                    groupId = null,
                    caption = "Just published a new travelogue: ${trav.title} (${trav.totalKm} km)",
                    location = trav.routeSummary.substringAfterLast("->").trim(),
                    imageUrl = trav.coverImage,
                    createdAt = "Just now",
                    likesCount = 1,
                    isLiked = true,
                    travelogueId = trav.id
                )
                listOf(linkedPost) + state.posts
            } else state.posts
            RiderStatsCalculator.applyToCurrentUser(
                state.copy(travelogues = listOf(trav) + state.travelogues, posts = newPosts)
            )
        }
        cloudSync?.persistTravelogue(trav)
        if (!isDraft) {
            cloudSync?.submitSharedTravelogue(trav)
            _uiState.value.posts.firstOrNull()?.let {
                cloudSync?.persistPost(it)
                cloudSync?.submitSharedPost(it)
            }
            cloudSync?.persistProfile()
        }
        showToast(if (isDraft) "Travelogue saved as draft" else "Travelogue published!")
    }

    // ---- Events ----
    fun registerForEvent(
        eventId: String,
        vehicleId: String?,
        pillionCount: Int,
        paymentRef: String = ""
    ) {
        val uid = _uiState.value.currentUserId
        _uiState.update { state ->
            state.copy(events = state.events.map { e ->
                if (e.id != eventId) e else {
                    val attendees = if (uid in e.attendeeIds) e.attendeeIds else e.attendeeIds + uid
                    e.copy(
                        attendeeIds = attendees,
                        myRegisteredVehicleId = vehicleId,
                        myPillionCount = pillionCount
                    )
                }
            })
        }
        _uiState.value.eventById(eventId)?.let { cloudSync?.syncSharedEventRsvp(it) }
        val refSuffix = if (paymentRef.isNotBlank()) " (UPI Ref: ${paymentRef.trim()})" else ""
        showToast("Event registration confirmed!$refSuffix")
    }

    fun toggleEventAttendeeCheckIn(eventId: String, attendeeId: String) {
        _uiState.update { state ->
            state.copy(events = state.events.map { e ->
                if (e.id != eventId) e else {
                    val checked = if (attendeeId in e.checkedInAttendeeIds) {
                        e.checkedInAttendeeIds - attendeeId
                    } else {
                        e.checkedInAttendeeIds + attendeeId
                    }
                    e.copy(checkedInAttendeeIds = checked)
                }
            })
        }
    }

    fun createEvent(
        title: String,
        type: EventType,
        venue: String,
        city: String,
        dateLabel: String,
        feeInr: Int,
        capacity: Int,
        description: String,
        socialLinks: Map<String, String> = emptyMap(),
        timeLabel: String = "07:00 AM",
        photos: List<String> = emptyList()
    ) {
        val uid = _uiState.value.currentUserId
        val isSuperAdmin = _uiState.value.isSuperAdmin
        val now = System.currentTimeMillis()
        val cleanSocials = SocialLinkUtils.sanitizeLinksMap(socialLinks)
        val cleanTime = timeLabel.trim().ifBlank { "07:00 AM" }
        val cleanPhotos = photos.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        val fallbackCover = "rc://event/${type.name.lowercase()}_${title.trim().lowercase()}"
        val primaryCover = cleanPhotos.firstOrNull() ?: fallbackCover
        val ev = RideEvent(
            id = newId("e"),
            title = title.trim(),
            type = type,
            venue = venue.trim(),
            city = city.trim(),
            dateLabel = dateLabel.trim(),
            feeInr = feeInr,
            capacity = capacity,
            attendeeIds = listOf(uid),
            organiserId = uid,
            coverImage = primaryCover,
            description = description.trim(),
            schedule = listOf(
                EventScheduleItem(cleanTime, "Gates Open & Check-in"),
                EventScheduleItem(cleanTime, "Main Event Session")
            ),
            socialLinks = cleanSocials,
            photos = if (cleanPhotos.isNotEmpty()) cleanPhotos else listOf(primaryCover),
            updatedAtMillis = now
        )
        val autoPost = com.example.firebase.SharedCommunityMappers.buildFeedPostForEvent(ev).copy(
            createdAt = "Just now",
            isLiked = true,
            updatedAtMillis = now
        )
        _uiState.update { state ->
            state.copy(
                events = listOf(ev) + state.events,
                posts = listOf(autoPost) + state.posts
            )
        }
        cloudSync?.submitSharedEvent(ev)
        cloudSync?.persistPost(autoPost)
        cloudSync?.submitSharedPost(
            post = autoPost,
            initialStatusOverride = if (isSuperAdmin) {
                AdminBackendContract.STATUS_APPROVED
            } else {
                AdminBackendContract.STATUS_PENDING
            }
        )
        showToast(
            if (isSuperAdmin) "Event published & posted to feed!"
            else "Event submitted for approval! It will appear in Posts once approved."
        )
    }

    // ---- Marketplace ----
    fun toggleSaveListing(listingId: String) {
        var saved = false
        _uiState.update { state ->
            state.copy(listings = state.listings.map { l ->
                if (l.id == listingId) {
                    saved = !l.isSaved
                    l.copy(isSaved = saved)
                } else l
            })
        }
        showToast(if (saved) "Listing saved" else "Listing unsaved")
    }

    fun sendMarketplaceMessage(listingId: String, text: String, offerInr: Int? = null) {
        val uid = _uiState.value.currentUserId
        val msg = ChatMessage(
            id = newId("cm"),
            senderId = uid,
            text = text.trim(),
            timestamp = "Just now",
            offerAmountInr = offerInr
        )
        _uiState.update { state ->
            state.copy(listings = state.listings.map { l ->
                if (l.id != listingId) l else {
                    val replyList = if (offerInr != null && l.sellerId != uid) {
                        val counter = (offerInr + l.priceInr) / 2
                        listOf(
                            msg,
                            ChatMessage(
                                id = newId("cm"),
                                senderId = l.sellerId,
                                text = "Thanks for the offer! Meet in the middle at ₹${formatInrShort(counter)}?",
                                timestamp = "Just now",
                                offerAmountInr = counter,
                                isCounterOffer = true
                            )
                        )
                    } else listOf(msg)
                    l.copy(chatMessages = l.chatMessages + replyList)
                }
            })
        }
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        _uiState.update { state ->
            state.copy(listings = state.listings.map {
                if (it.id == listingId) it.copy(status = status) else it
            })
        }
        showToast("Listing marked as ${status.label}")
    }

    fun createListing(
        vehicleId: String?,
        title: String,
        category: ListingCategory,
        priceInr: Int,
        year: Int,
        city: String,
        condition: String,
        specs: String,
        description: String,
        isNegotiable: Boolean,
        isDraft: Boolean
    ) {
        val item = MarketplaceListing(
            id = newId("m"),
            sellerId = _uiState.value.currentUserId,
            vehicleId = vehicleId,
            title = title.trim(),
            category = category,
            priceInr = priceInr,
            year = year,
            city = city.trim(),
            condition = condition.trim(),
            specs = specs.trim(),
            description = description.trim(),
            photos = listOf("rc://mkt/${category.name.lowercase()}_${title.trim().lowercase()}"),
            isNegotiable = isNegotiable,
            status = if (isDraft) ListingStatus.DRAFT else ListingStatus.ACTIVE
        )
        _uiState.update { state ->
            val updatedPosts = if (!isDraft) {
                val priceTag = if (item.priceInr == 0) "Free" else "₹${formatInrShort(item.priceInr)}"
                val autoPost = FeedPost(
                    id = newId("p"),
                    userId = state.currentUserId,
                    groupId = null,
                    caption = "Listed ${item.title} on the Marketplace for $priceTag${if (item.isNegotiable) " (Negotiable)" else ""}.",
                    location = item.city,
                    imageUrl = item.photos.firstOrNull() ?: "rc://mkt/${category.name.lowercase()}_${title.trim().lowercase()}",
                    createdAt = "Just now",
                    likesCount = 1,
                    isLiked = true,
                    linkedRoute = "listing_detail/${item.id}",
                    linkedLabel = "View Listing • $priceTag"
                )
                listOf(autoPost) + state.posts
            } else state.posts
            state.copy(listings = listOf(item) + state.listings, posts = updatedPosts, listingPrefill = null)
        }
        if (!isDraft) {
            cloudSync?.submitSharedListing(item)
            _uiState.value.posts.firstOrNull()?.let { cloudSync?.submitSharedPost(it) }
        }
        showToast(if (isDraft) "Saved listing draft" else "Listing published & submitted for community review!")
    }

    // ---- Partner Storefronts, Showrooms & Garages Directory ----
    private fun recalculatePartnerRatings(reviews: List<GarageReview>): Pair<Float, Int> {
        if (reviews.isEmpty()) return 0.0f to 0
        val avg = reviews.map { it.rating }.average().toFloat()
        val rounded = ((avg * 10f).toInt() / 10f)
        return rounded to reviews.size
    }

    fun addGarageReview(garageId: String, rating: Int, comment: String) {
        submitPartnerReview(
            partnerId = garageId,
            overallRating = rating,
            subRatings = mapOf(
                RatingDimension.QUALITY_WORKMANSHIP to rating,
                RatingDimension.PRICING_TRANSPARENCY to rating,
                RatingDimension.TIMELINESS_SUPPORT to rating
            ),
            purchasedOrServicedTag = "",
            comment = comment,
            photos = emptyList()
        )
    }

    fun submitPartnerReview(
        partnerId: String,
        overallRating: Int,
        subRatings: Map<RatingDimension, Int>,
        purchasedOrServicedTag: String,
        comment: String,
        photos: List<String>
    ) {
        val cleanComment = comment.trim()
        if (cleanComment.isEmpty()) return
        val clampedRating = overallRating.coerceIn(1, 5)
        val clampedSub = subRatings.mapValues { (_, v) -> v.coerceIn(1, 5) }
        val cleanTag = purchasedOrServicedTag.trim()
        val cleanPhotos = photos.filter { it.isNotBlank() }.distinct()
        var wasUpdate = false

        _uiState.update { state ->
            val target = state.garageById(partnerId) ?: return@update state
            val isVerified = state.isVerifiedCustomerOf(state.currentUserId, target)
            val existing = target.reviews.find { it.userId == state.currentUserId }
            wasUpdate = existing != null
            val updatedReview = GarageReview(
                id = existing?.id ?: newId("grv"),
                userId = state.currentUserId,
                rating = clampedRating,
                comment = cleanComment,
                date = "Just now",
                subRatings = clampedSub,
                purchasedOrServicedTag = cleanTag,
                photos = cleanPhotos,
                isVerifiedCustomer = isVerified || (existing?.isVerifiedCustomer == true),
                helpfulVoterIds = existing?.helpfulVoterIds ?: emptyList(),
                ownerReply = existing?.ownerReply
            )
            val newReviews = listOf(updatedReview) + target.reviews.filterNot { it.userId == state.currentUserId }
            val (avg, count) = recalculatePartnerRatings(newReviews)
            state.copy(
                garages = state.garages.map { g ->
                    if (g.id != partnerId) g else g.copy(
                        reviews = newReviews,
                        rating = avg,
                        reviewCount = count
                    )
                }
            )
        }
        _uiState.value.garageById(partnerId)?.reviews
            ?.firstOrNull { it.userId == _uiState.value.currentUserId }
            ?.let { cloudSync?.persistReview(partnerId, it) }
        showToast(if (wasUpdate) "Review updated!" else "Verified rating submitted!")
    }

    fun toggleHelpfulPartnerReview(partnerId: String, reviewId: String) {
        val uid = _uiState.value.currentUserId
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else {
                    g.copy(reviews = g.reviews.map { rev ->
                        if (rev.id != reviewId) rev else {
                            val nextVotes = if (uid in rev.helpfulVoterIds) {
                                rev.helpfulVoterIds - uid
                            } else {
                                rev.helpfulVoterIds + uid
                            }
                            rev.copy(helpfulVoterIds = nextVotes)
                        }
                    })
                }
            })
        }
    }

    fun replyToPartnerReview(partnerId: String, reviewId: String, replyText: String) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val partner = state.garageById(partnerId) ?: return@update state
            if (partner.ownerUserId != state.currentUserId) return@update state
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else {
                    g.copy(reviews = g.reviews.map { rev ->
                        if (rev.id != reviewId) rev else rev.copy(
                            ownerReply = OwnerReply(text = clean, repliedAt = "Just now")
                        )
                    })
                }
            })
        }
        showToast("Owner reply posted!")
    }

    fun claimPartnerBusiness(partnerId: String) {
        val uid = _uiState.value.currentUserId
        var claimedName = ""
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id == partnerId && g.ownerUserId == null) {
                    claimedName = g.name
                    g.copy(ownerUserId = uid, isVerifiedPartner = true)
                } else g
            })
        }
        if (claimedName.isNotEmpty()) {
            showToast("You now manage $claimedName!")
        }
    }

    fun savePartnerBusiness(
        editingId: String?,
        name: String,
        roles: List<PartnerRole>,
        primaryType: GarageType,
        tagline: String,
        city: String,
        address: String,
        phone: String,
        websiteUrl: String,
        hours: String,
        brandsText: String,
        servicesText: String,
        isOnlineStore: Boolean,
        testRidesAvailable: Boolean,
        financeAvailable: Boolean,
        photoUrl: String?,
        state: String = "",
        socialLinks: Map<String, String> = emptyMap()
    ): String {
        val cleanName = name.trim()
        val effectiveRoles = roles.ifEmpty { listOf(PartnerRole.MECHANIC) }
        val resolvedType = when {
            PartnerRole.SHOWROOM in effectiveRoles && primaryType == GarageType.SERVICE_CENTER -> GarageType.SHOWROOM
            PartnerRole.STORE in effectiveRoles && effectiveRoles.size == 1 -> GarageType.GEAR_STORE
            PartnerRole.TOWING in effectiveRoles && effectiveRoles.size == 1 -> GarageType.TOWING
            else -> primaryType
        }
        val cleanBrands = brandsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("All Brands") }
        val cleanServices = servicesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
            listOf(effectiveRoles.first().label)
        }
        val cleanHours = hours.trim().ifEmpty { "9:30 AM – 7:30 PM" }
        val cleanWeb = SocialLinkUtils.normalizeUrl(SocialPlatform.WEBSITE, websiteUrl) ?: ""
        val cleanSocials = SocialLinkUtils.mergeWithWebsite(socialLinks, cleanWeb)

        val currentUid = _uiState.value.currentUserId
        val targetId = editingId ?: newId("ga")
        val existing = _uiState.value.garageById(targetId)
        val defaultPhoto = when {
            !photoUrl.isNullOrBlank() -> photoUrl
            existing != null -> existing.photoUrl
            PartnerRole.SHOWROOM in effectiveRoles -> "rc://gar_showroom_${cleanName.lowercase().replace(" ", "_")}"
            PartnerRole.STORE in effectiveRoles -> "rc://gar_store_${cleanName.lowercase().replace(" ", "_")}"
            else -> "rc://gar_${resolvedType.name.lowercase()}_${cleanName.lowercase().replace(" ", "_")}"
        }

        val saved = GaragePlace(
            id = targetId,
            name = cleanName,
            type = resolvedType,
            city = city.trim(),
            address = address.trim(),
            phone = phone.trim(),
            brands = cleanBrands,
            services = cleanServices,
            hours = cleanHours,
            isOpenNow = existing?.isOpenNow ?: true,
            rating = existing?.rating ?: 0.0f,
            reviewCount = existing?.reviewCount ?: 0,
            distanceKm = existing?.distanceKm ?: 2.8f,
            photoUrl = defaultPhoto,
            reviews = existing?.reviews ?: emptyList(),
            ownerUserId = existing?.ownerUserId ?: currentUid,
            roles = effectiveRoles,
            tagline = tagline.trim(),
            websiteUrl = cleanWeb,
            isOnlineStore = isOnlineStore,
            isVerifiedPartner = existing?.isVerifiedPartner ?: true,
            testRidesAvailable = testRidesAvailable,
            financeAvailable = financeAvailable,
            products = existing?.products ?: emptyList(),
            showroomUnits = existing?.showroomUnits ?: emptyList(),
            serviceMenu = existing?.serviceMenu ?: emptyList(),
            state = state.trim().ifEmpty { existing?.state ?: "" },
            socialLinks = cleanSocials
        )

        var createdAutoPost: FeedPost? = null
        _uiState.update { state ->
            val updatedGarages = if (existing != null) {
                state.garages.map { if (it.id == targetId) saved else it }
            } else {
                listOf(saved) + state.garages
            }
            val updatedPosts = if (existing == null) {
                val roleLabel = effectiveRoles.joinToString(" • ") { it.label }
                val autoPost = FeedPost(
                    id = newId("p"),
                    userId = state.currentUserId,
                    groupId = null,
                    caption = "Opened ${saved.name} ($roleLabel) in ${saved.city} on RideCircle Partners!",
                    location = "${saved.address}, ${saved.city}",
                    imageUrl = saved.photoUrl,
                    createdAt = "Just now",
                    likesCount = 1,
                    isLiked = true,
                    linkedRoute = "garage_profile/${saved.id}",
                    linkedLabel = "Visit Storefront"
                )
                createdAutoPost = autoPost
                listOf(autoPost) + state.posts
            } else state.posts
            state.copy(garages = updatedGarages, posts = updatedPosts)
        }
        if (existing == null) {
            cloudSync?.submitSharedPartner(saved)
            createdAutoPost?.let { post ->
                cloudSync?.persistPost(post)
                cloudSync?.submitSharedPost(post)
            }
        } else {
            cloudSync?.updateOwnedPartner(saved)
        }
        showToast(if (existing != null) "Business details updated & synced!" else "Business storefront published & submitted for verification!")
        return targetId
    }

    fun addGarage(
        name: String,
        type: GarageType,
        city: String,
        address: String,
        phone: String,
        brandsText: String,
        servicesText: String,
        hours: String,
        socialLinks: Map<String, String> = emptyMap()
    ) {
        val role = when (type) {
            GarageType.GEAR_STORE -> PartnerRole.STORE
            GarageType.SHOWROOM -> PartnerRole.SHOWROOM
            GarageType.TOWING -> PartnerRole.TOWING
            else -> PartnerRole.MECHANIC
        }
        savePartnerBusiness(
            editingId = null,
            name = name,
            roles = listOf(role),
            primaryType = type,
            tagline = "",
            city = city,
            address = address,
            phone = phone,
            websiteUrl = socialLinks[SocialPlatform.WEBSITE.key] ?: "",
            hours = hours,
            brandsText = brandsText,
            servicesText = servicesText,
            isOnlineStore = type == GarageType.GEAR_STORE,
            testRidesAvailable = type == GarageType.SHOWROOM,
            financeAvailable = false,
            photoUrl = null,
            socialLinks = socialLinks
        )
    }

    // ---- Partner Catalog CRUD (Products, Showroom Fleet, Services) ----
    fun savePartnerProduct(
        partnerId: String,
        editingProductId: String?,
        domain: ProductDomain,
        categoryName: String,
        subCategory: String,
        brand: String,
        productName: String,
        priceInr: Int,
        mrpInr: Int,
        stockStatus: StockStatus,
        compatibleVehicleTypes: List<VehicleType>,
        compatibleMakesText: String,
        specsSummary: String,
        isOnlineAvailable: Boolean,
        isInStoreAvailable: Boolean,
        photoUrl: String?
    ) {
        val cleanName = productName.trim()
        if (cleanName.isEmpty()) return
        val itemId = editingProductId ?: newId("pp")
        val makesList = compatibleMakesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val resolvedPhotos = if (!photoUrl.isNullOrBlank()) {
            listOf(photoUrl)
        } else {
            listOf("rc://prod_${domain.name.lowercase()}_${categoryName.lowercase().replace(" ", "_")}")
        }
        val item = PartnerProductItem(
            id = itemId,
            domain = domain,
            categoryName = categoryName.trim().ifEmpty { domain.label },
            subCategory = subCategory.trim().ifEmpty { categoryName.trim() },
            brand = brand.trim(),
            productName = cleanName,
            priceInr = priceInr.coerceAtLeast(0),
            mrpInr = mrpInr.coerceAtLeast(priceInr.coerceAtLeast(0)),
            stockStatus = stockStatus,
            compatibleVehicleTypes = compatibleVehicleTypes.ifEmpty { listOf(VehicleType.BIKE, VehicleType.BICYCLE) },
            compatibleMakes = makesList,
            specsSummary = specsSummary.trim(),
            isOnlineAvailable = isOnlineAvailable,
            isInStoreAvailable = isInStoreAvailable,
            photos = resolvedPhotos
        )
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else {
                    val exists = g.products.any { it.id == itemId }
                    val updatedProducts = if (exists) {
                        g.products.map { if (it.id == itemId) item else it }
                    } else {
                        listOf(item) + g.products
                    }
                    val nextRoles = if (PartnerRole.STORE !in g.effectiveRoles) g.effectiveRoles + PartnerRole.STORE else g.effectiveRoles
                    g.copy(products = updatedProducts, roles = nextRoles)
                }
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast(if (editingProductId != null) "Product updated!" else "Product added to catalog!")
    }

    fun updatePartnerProductStock(partnerId: String, productId: String, nextStatus: StockStatus) {
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else g.copy(
                    products = g.products.map { p -> if (p.id == productId) p.copy(stockStatus = nextStatus) else p }
                )
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast("Stock status: ${nextStatus.label}")
    }

    fun removePartnerProduct(partnerId: String, productId: String) {
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else g.copy(products = g.products.filterNot { it.id == productId })
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast("Product removed from catalog")
    }

    fun saveShowroomUnit(
        partnerId: String,
        editingUnitId: String?,
        vehicleType: VehicleType,
        make: String,
        model: String,
        variant: String,
        year: Int,
        isUsed: Boolean,
        priceInr: Int,
        odometerKm: Int,
        previousOwnersCount: Int,
        testRideAvailable: Boolean,
        availabilityLabel: String,
        specsSummary: String,
        highlights: String,
        photoUrl: String?
    ) {
        val cleanModel = model.trim()
        if (cleanModel.isEmpty()) return
        val unitId = editingUnitId ?: newId("su")
        val unit = ShowroomVehicleUnit(
            id = unitId,
            vehicleType = vehicleType,
            make = make.trim(),
            model = cleanModel,
            variant = variant.trim(),
            year = year,
            isUsed = isUsed,
            priceInr = priceInr.coerceAtLeast(0),
            odometerKm = if (isUsed) odometerKm.coerceAtLeast(0) else 0,
            previousOwnersCount = if (isUsed) previousOwnersCount.coerceAtLeast(1) else 0,
            testRideAvailable = testRideAvailable,
            availabilityLabel = availabilityLabel.trim().ifEmpty { if (isUsed) "Certified Pre-Owned" else "In Stock" },
            specsSummary = specsSummary.trim(),
            highlights = highlights.trim(),
            photos = if (!photoUrl.isNullOrBlank()) listOf(photoUrl) else listOf("rc://veh/${vehicleType.name.lowercase()}_${make.lowercase()}_${cleanModel.lowercase()}")
        )
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else {
                    val exists = g.showroomUnits.any { it.id == unitId }
                    val updatedUnits = if (exists) {
                        g.showroomUnits.map { if (it.id == unitId) unit else it }
                    } else {
                        listOf(unit) + g.showroomUnits
                    }
                    val nextRoles = if (PartnerRole.SHOWROOM !in g.effectiveRoles) g.effectiveRoles + PartnerRole.SHOWROOM else g.effectiveRoles
                    g.copy(showroomUnits = updatedUnits, roles = nextRoles)
                }
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast(if (editingUnitId != null) "Showroom vehicle updated!" else "Vehicle added to showroom!")
    }

    fun toggleShowroomUnitAvailability(partnerId: String, unitId: String) {
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else g.copy(
                    showroomUnits = g.showroomUnits.map { u ->
                        if (u.id != unitId) u else {
                            val nextLabel = if (u.availabilityLabel.equals("Sold", ignoreCase = true)) {
                                if (u.isUsed) "Certified Pre-Owned" else "In Stock"
                            } else "Sold"
                            u.copy(availabilityLabel = nextLabel, testRideAvailable = nextLabel != "Sold")
                        }
                    }
                )
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast("Vehicle availability updated")
    }

    fun removeShowroomUnit(partnerId: String, unitId: String) {
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else g.copy(showroomUnits = g.showroomUnits.filterNot { it.id == unitId })
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast("Vehicle removed from showroom")
    }

    fun savePartnerService(
        partnerId: String,
        editingServiceId: String?,
        category: ServicePackageCategory,
        title: String,
        description: String,
        priceFromInr: Int,
        priceToInr: Int,
        estimatedDuration: String,
        warrantyNote: String,
        supportedTypes: List<VehicleType>
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val svcId = editingServiceId ?: newId("ps")
        val item = PartnerServiceItem(
            id = svcId,
            category = category,
            title = cleanTitle,
            description = description.trim(),
            priceFromInr = priceFromInr.coerceAtLeast(0),
            priceToInr = priceToInr.coerceAtLeast(priceFromInr.coerceAtLeast(0)),
            estimatedDuration = estimatedDuration.trim().ifEmpty { "2 hrs" },
            warrantyNote = warrantyNote.trim(),
            supportedTypes = supportedTypes.ifEmpty { listOf(VehicleType.BIKE) }
        )
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else {
                    val exists = g.serviceMenu.any { it.id == svcId }
                    val updatedMenu = if (exists) {
                        g.serviceMenu.map { if (it.id == svcId) item else it }
                    } else {
                        listOf(item) + g.serviceMenu
                    }
                    val nextRoles = if (PartnerRole.MECHANIC !in g.effectiveRoles && PartnerRole.TOWING !in g.effectiveRoles) {
                        g.effectiveRoles + PartnerRole.MECHANIC
                    } else g.effectiveRoles
                    val updatedSummaryServices = (updatedMenu.map { it.title } + g.services).distinct().take(6)
                    g.copy(serviceMenu = updatedMenu, services = updatedSummaryServices, roles = nextRoles)
                }
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast(if (editingServiceId != null) "Service updated!" else "Service added to menu!")
    }

    fun removePartnerService(partnerId: String, serviceId: String) {
        _uiState.update { state ->
            state.copy(garages = state.garages.map { g ->
                if (g.id != partnerId) g else g.copy(serviceMenu = g.serviceMenu.filterNot { it.id == serviceId })
            })
        }
        _uiState.value.garageById(partnerId)?.let { cloudSync?.updateOwnedPartner(it) }
        showToast("Service removed from menu")
    }

    // ---- Partner Quote / Test-Ride / Service Inquiries ----
    fun submitPartnerInquiry(
        partnerId: String,
        vehicleId: String?,
        inquiryType: String,
        selectedItems: List<String>,
        preferredDate: String,
        notes: String
    ) {
        val partner = _uiState.value.garageById(partnerId) ?: return
        val cleanNotes = notes.trim()
        if (selectedItems.isEmpty() && cleanNotes.isEmpty()) return
        val inquiry = PartnerInquiry(
            id = newId("inq"),
            partnerId = partner.id,
            partnerName = partner.name,
            riderId = _uiState.value.currentUserId,
            vehicleId = vehicleId,
            inquiryType = inquiryType.trim().ifEmpty { "General Quote" },
            selectedItems = selectedItems,
            preferredDate = preferredDate.trim().ifEmpty { "Flexible" },
            notes = cleanNotes,
            status = "Sent",
            createdAt = "Just now"
        )
        _uiState.update { state ->
            state.copy(partnerInquiries = listOf(inquiry) + state.partnerInquiries)
        }
        showToast("$inquiryType sent to ${partner.name}!")
    }

    fun updateInquiryStatus(inquiryId: String, nextStatus: String) {
        _uiState.update { state ->
            state.copy(
                partnerInquiries = state.partnerInquiries.map { inq ->
                    if (inq.id == inquiryId) inq.copy(status = nextStatus) else inq
                }
            )
        }
        showToast("Inquiry marked $nextStatus")
    }

    // ---- Profile & Settings ----
    fun toggleFollowRider(riderId: String) {
        if (riderId == _uiState.value.currentUserId) return
        var nowFollowed = false
        _uiState.update { state ->
            RiderStatsCalculator.applyToCurrentUser(
                state.copy(riders = state.riders.map { r ->
                    if (r.id == riderId) {
                        nowFollowed = !r.isFollowed
                        r.copy(
                            isFollowed = nowFollowed,
                            followersCount = (r.followersCount + if (nowFollowed) 1 else -1).coerceAtLeast(0)
                        )
                    } else r
                })
            )
        }
        cloudSync?.persistProfile()
        showToast(if (nowFollowed) "Following rider" else "Unfollowed rider")
    }

    fun updateProfile(
        name: String,
        city: String,
        bio: String,
        bloodGroup: String,
        emergencyContact: String,
        hideLiveLocation: Boolean,
        privateGarage: Boolean,
        socialLinks: Map<String, String>? = null,
        showSocialLinks: Boolean? = null
    ) {
        val wasPrivateGarage = _uiState.value.settings.privateGarage
        val sanitizedSocials = socialLinks?.let { SocialLinkUtils.sanitizeLinksMap(it) }
        _uiState.update { state ->
            val effectiveShowSocial = showSocialLinks ?: state.settings.showSocialLinks
            state.copy(
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) {
                        r.copy(
                            name = name.trim(),
                            city = city.trim(),
                            bio = bio.trim().take(500),
                            bloodGroup = bloodGroup.trim(),
                            emergencyContact = emergencyContact.trim(),
                            hideLiveLocation = hideLiveLocation,
                            privateGarage = privateGarage,
                            socialLinks = sanitizedSocials ?: r.socialLinks,
                            showSocialLinks = effectiveShowSocial
                        )
                    } else r
                },
                settings = state.settings.copy(
                    hideLiveLocation = hideLiveLocation,
                    privateGarage = privateGarage,
                    showSocialLinks = effectiveShowSocial
                )
            )
        }
        cloudSync?.persistProfile()
        if (wasPrivateGarage != privateGarage) {
            cloudSync?.syncOwnShowcasePostsVisibility(isPublic = !privateGarage)
        }
        showToast("Profile updated!")
    }

    fun updateMyBio(bio: String) {
        val cleanBio = bio.trim().take(500)
        _uiState.update { state ->
            state.copy(
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) r.copy(bio = cleanBio) else r
                }
            )
        }
        cloudSync?.persistProfile()
        showToast(if (cleanBio.isNotEmpty()) "Bio updated!" else "Bio cleared")
    }

    fun updateMySocialLinks(socialLinks: Map<String, String>) {
        val sanitized = SocialLinkUtils.sanitizeLinksMap(socialLinks)
        _uiState.update { state ->
            state.copy(
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) r.copy(socialLinks = sanitized) else r
                }
            )
        }
        cloudSync?.persistProfile()
        val count = sanitized.size
        showToast(if (count > 0) "Saved $count social profile${if (count == 1) "" else "s"}!" else "Social links cleared")
    }

    fun updateMyAvatar(photoUrl: String) {
        val clean = photoUrl.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) r.copy(avatarUrl = clean) else r
                }
            )
        }
        cloudSync?.persistProfile()
        showToast("Profile photo updated!")
    }

    fun setShowDemoData(enabled: Boolean) {
        LocalDataPurgeManager.setLocalMockDataPurged(appContext, !enabled)
        val preserved = cloudSync?.currentPreservedCloudIds() ?: LocalDataPurgeManager.PreservedCloudIds()
        _uiState.update { state ->
            if (!enabled) {
                LocalDataPurgeManager.stripAllMockData(state, preserved)
            } else {
                val curRiderIds = state.riders.map { it.id }.toSet()
                val curPostIds = state.posts.map { it.id }.toSet()
                val curGroupIds = state.groups.map { it.id }.toSet()
                val curRideIds = state.rides.map { it.id }.toSet()
                val curEventIds = state.events.map { it.id }.toSet()
                val curTravIds = state.travelogues.map { it.id }.toSet()
                val curListingIds = state.listings.map { it.id }.toSet()
                val curGarageIds = state.garages.map { it.id }.toSet()
                val curMerchIds = state.clubMerch.map { it.id }.toSet()
                state.copy(
                    settings = state.settings.copy(showDemoData = true),
                    riders = state.riders + MockData.riders.filter { it.id != MockData.CURRENT_USER_ID && it.id !in curRiderIds },
                    posts = state.posts + MockData.feedPosts.filterNot { it.id in curPostIds },
                    groups = state.groups + MockData.groups.filterNot { it.id in curGroupIds },
                    rides = state.rides + MockData.rides.filterNot { it.id in curRideIds },
                    events = state.events + MockData.events.filterNot { it.id in curEventIds },
                    travelogues = state.travelogues + MockData.travelogues.filterNot { it.id in curTravIds },
                    listings = state.listings + MockData.marketplaceListings.filterNot { it.id in curListingIds },
                    garages = state.garages + MockData.garages.filterNot { it.id in curGarageIds },
                    clubMerch = state.clubMerch + MockData.clubMerch.filterNot { it.id in curMerchIds }
                )
            }
        }
        cloudSync?.persistProfile()
        showToast(if (enabled) "Community sample data enabled" else "Showing only real & your personal data")
    }

    /**
     * Permanently removes all mock/sample data from in-memory state and clears locally stored
     * device caches (SharedPreferences snapshots, local media cache, temp cache), keeping only
     * the signed-in user's profile and real Firestore-synced cloud records.
     */
    fun purgeAllMockAndLocalData(
        persistToCloud: Boolean = true,
        showFeedbackToast: Boolean = true
    ) {
        LocalDataPurgeManager.clearLocalStoredCaches(appContext)
        val preserved = cloudSync?.currentPreservedCloudIds() ?: LocalDataPurgeManager.PreservedCloudIds()
        _uiState.update { state ->
            LocalDataPurgeManager.stripAllMockData(state, preserved)
        }
        if (persistToCloud) {
            cloudSync?.persistProfile()
        }
        if (showFeedbackToast) {
            showToast("All mock and locally stored sample data removed!")
        }
    }

    fun refreshApprovedPartnersFromCloud() {
        cloudSync?.refreshApprovedPartnersNow()
            ?: showToast("Sign in with Google to sync approved stores from Firestore.")
    }

    fun scheduleBackgroundRemindersNow(sendTestNow: Boolean = false) {
        val ctx = appContext
        val state = _uiState.value
        if (ctx != null) {
            ReminderScheduler.syncRemindersAndSchedule(
                context = ctx,
                reminders = state.reminderBanners,
                enabled = state.settings.pushReminders
            )
            if (sendTestNow) {
                val sent = ReminderScheduler.triggerImmediateCheck(ctx)
                showToast(
                    if (sent > 0) "Sent $sent expiry reminder notification(s) & scheduled daily checks!"
                    else "Daily reminder check scheduled (no urgent expiries within 30 days)"
                )
            } else {
                showToast("Background expiry reminders scheduled (${state.reminderBanners.size} tracked)")
            }
        } else {
            showToast("Reminder schedule updated (${state.reminderBanners.size} tracked)")
        }
    }

    fun exportMyDataJson(): String {
        val state = _uiState.value
        val me = state.currentUser
        val root = JSONObject().apply {
            put("app", "RideCircle")
            put("exportedAt", DateUtils.todayIso())
            put("profile", JSONObject().apply {
                put("uid", state.currentUserId)
                put("name", me.name)
                put("email", state.authEmail)
                put("city", me.city)
                put("bio", me.bio)
                put("riderStyle", me.riderStyle)
                put("bloodGroup", state.iceProfile.bloodGroup)
                put("socialLinks", JSONObject(me.socialLinks))
            })
            put("vehicles", JSONArray().apply {
                state.vehicles.filter { it.ownerId == state.currentUserId }.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("name", v.name)
                        put("make", v.make)
                        put("model", v.model)
                        put("year", v.year)
                        put("registrationNo", v.registrationNo)
                        put("odometerKm", v.odometerKm)
                        put("insuranceExpiry", v.insuranceExpiry)
                        put("pucExpiry", v.pucExpiry)
                        put("serviceLogsCount", v.serviceLogs.size)
                        put("fuelLogsCount", v.fuelLogs.size)
                    })
                }
            })
            put("gear", JSONArray().apply {
                state.gear.filter { it.ownerId == state.currentUserId }.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("category", g.category.name)
                        put("brand", g.brand)
                        put("name", g.name)
                        put("size", g.size)
                        put("purchaseDate", g.purchaseDate)
                        put("expiryDate", g.expiryDate ?: "")
                    })
                }
            })
            put("documents", JSONArray().apply {
                state.vehicleDocuments.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("type", d.type.name)
                        put("referenceNo", d.referenceNo)
                        put("expiryDate", d.expiryDate)
                    })
                }
            })
            put("serviceBookingsCount", state.serviceBookings.size)
            put("storeOrdersCount", state.storeOrders.size)
            put("postsCount", state.posts.count { it.userId == state.currentUserId })
        }
        return root.toString(2)
    }

    fun deleteMyAccount(onDone: (Result<Unit>) -> Unit) {
        val sync = cloudSync
        if (sync == null) {
            onDone(Result.success(Unit))
            return
        }
        _uiState.update { it.copy(isDeletingAccount = true) }
        viewModelScope.launch {
            val res = sync.deleteAccountAndCloudData()
            _uiState.update { it.copy(isDeletingAccount = false) }
            res.onSuccess {
                showToast("Account and cloud data deleted")
            }.onFailure { err ->
                showToast("Account deletion failed: ${err.localizedMessage ?: "Please re-sign in and try again"}")
            }
            onDone(res)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val wasPrivateGarage = _uiState.value.settings.privateGarage
        _uiState.update { state ->
            val updatedSettings = transform(state.settings)
            state.copy(
                settings = updatedSettings,
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) {
                        r.copy(
                            hideLiveLocation = updatedSettings.hideLiveLocation,
                            privateGarage = updatedSettings.privateGarage,
                            showSocialLinks = updatedSettings.showSocialLinks
                        )
                    } else r
                }
            )
        }
        val nowPrivateGarage = _uiState.value.settings.privateGarage
        appContext?.let { AppLocalization.saveLanguage(it, _uiState.value.settings.language) }
        cloudSync?.persistProfile()
        if (wasPrivateGarage != nowPrivateGarage) {
            cloudSync?.syncOwnShowcasePostsVisibility(isPublic = !nowPrivateGarage)
            showToast(
                if (nowPrivateGarage) "Public Garage Visibility OFF — Garage, Accessory & Gear posts hidden from all feeds"
                else "Public Garage Visibility ON — Garage, Accessory & Gear posts are visible again"
            )
        }
        cloudSync?.syncBackgroundReminders()
    }

    fun reportAndBlockUser(riderId: String, reason: String, blockUser: Boolean) {
        _uiState.update { state ->
            val updatedBlocked = if (blockUser && riderId !in state.settings.blockedUserIds) {
                state.settings.blockedUserIds + riderId
            } else state.settings.blockedUserIds
            state.copy(settings = state.settings.copy(blockedUserIds = updatedBlocked))
        }
        cloudSync?.persistProfile()
        cloudSync?.submitModerationReport(
            targetType = "USER",
            targetId = riderId,
            reason = reason,
            details = if (blockUser) "Submitted via RideCircle report & block flow" else "Submitted via RideCircle report flow"
        )
        val msg = if (blockUser) "User blocked & report submitted ($reason)" else "Report submitted ($reason)"
        showToast(msg)
    }

    fun unblockUser(riderId: String) {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(blockedUserIds = state.settings.blockedUserIds - riderId))
        }
        cloudSync?.persistProfile()
        showToast("User unblocked")
    }

    // ---- v2.0.0: Digital Document Vault & Bicycle Maintenance ----
    fun addVehicleDocument(
        vehicleId: String,
        type: DocumentType,
        title: String,
        referenceNo: String,
        expiryDate: String,
        attachmentUri: String,
        notes: String
    ) {
        val doc = VehicleDocument(
            id = newId("doc"),
            vehicleId = vehicleId,
            type = type,
            title = title.trim().ifEmpty { type.label },
            referenceNo = referenceNo.trim(),
            expiryDate = expiryDate.trim(),
            attachmentUri = attachmentUri.trim(),
            notes = notes.trim()
        )
        _uiState.update { it.copy(vehicleDocuments = listOf(doc) + it.vehicleDocuments) }
        cloudSync?.persistDocument(doc)
        showToast("${doc.title} added to Document Vault")
    }

    fun removeVehicleDocument(documentId: String) {
        _uiState.update { it.copy(vehicleDocuments = it.vehicleDocuments.filterNot { d -> d.id == documentId }) }
        cloudSync?.deleteDocument(documentId)
        showToast("Document removed")
    }

    fun addBicycleCareLog(
        vehicleId: String,
        component: BicycleComponent,
        odometerKm: Int,
        nextDueKm: Int,
        frontPsi: Int,
        rearPsi: Int,
        elevationGainM: Int,
        avgCadenceRpm: Int,
        notes: String
    ) {
        val log = BicycleCareLog(
            id = newId("bcl"),
            vehicleId = vehicleId,
            component = component,
            odometerKm = odometerKm,
            nextDueKm = nextDueKm.coerceAtLeast(odometerKm + 200),
            frontPsi = frontPsi.coerceIn(15, 130),
            rearPsi = rearPsi.coerceIn(15, 130),
            elevationGainM = elevationGainM.coerceAtLeast(0),
            avgCadenceRpm = avgCadenceRpm.coerceAtLeast(0),
            date = DateUtils.todayIso(),
            notes = notes.trim()
        )
        _uiState.update { state ->
            state.copy(
                bicycleCareLogs = listOf(log) + state.bicycleCareLogs,
                vehicles = state.vehicles.map { v ->
                    if (v.id == vehicleId) v.copy(odometerKm = maxOf(v.odometerKm, odometerKm)) else v
                }
            )
        }
        cloudSync?.persistBicycleLog(log)
        _uiState.value.vehicleById(vehicleId)?.let { cloudSync?.persistVehicle(it) }
        showToast("${component.label} logged!")
    }

    // ---- v2.0.0: Safety & ICE Card ----
    fun updateIceProfile(
        bloodGroup: String,
        allergies: String,
        medicalNotes: String,
        crashDetectionEnabled: Boolean
    ) {
        _uiState.update { state ->
            state.copy(
                iceProfile = state.iceProfile.copy(
                    bloodGroup = bloodGroup.trim().ifEmpty { "O+" },
                    allergies = allergies.trim().ifEmpty { "None known" },
                    medicalNotes = medicalNotes.trim(),
                    crashDetectionEnabled = crashDetectionEnabled
                ),
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId) r.copy(bloodGroup = bloodGroup.trim().ifEmpty { r.bloodGroup }) else r
                }
            )
        }
        cloudSync?.persistProfile()
        showToast("ICE Safety Profile saved")
    }

    fun addIceContact(name: String, relation: String, phone: String, isPrimary: Boolean) {
        if (name.isBlank() || phone.isBlank()) return
        val contact = IceContact(
            id = newId("ice"),
            name = name.trim(),
            relation = relation.trim().ifEmpty { "Emergency Contact" },
            phone = phone.trim(),
            isPrimary = isPrimary
        )
        _uiState.update { state ->
            val updated = if (isPrimary) {
                state.iceProfile.contacts.map { it.copy(isPrimary = false) } + contact
            } else {
                state.iceProfile.contacts + contact
            }
            state.copy(
                iceProfile = state.iceProfile.copy(contacts = updated),
                riders = state.riders.map { r ->
                    if (r.id == state.currentUserId && isPrimary) r.copy(emergencyContact = contact.phone) else r
                }
            )
        }
        cloudSync?.persistProfile()
        showToast("Emergency contact added")
    }

    fun removeIceContact(contactId: String) {
        _uiState.update { state ->
            state.copy(
                iceProfile = state.iceProfile.copy(
                    contacts = state.iceProfile.contacts.filterNot { it.id == contactId }
                )
            )
        }
        cloudSync?.persistProfile()
        showToast("Emergency contact removed")
    }

    // ---- v2.0.0: Store Service/Test-Ride Bookings & Multi-Item Cart ----
    fun createServiceBooking(
        garageId: String,
        bookingType: BookingType,
        vehicleId: String?,
        vehicleName: String,
        packageOrModel: String,
        dateLabel: String,
        timeSlot: String,
        estimatedInr: Int,
        notes: String
    ) {
        val garage = _uiState.value.garageById(garageId) ?: return
        val booking = ServiceBooking(
            id = newId("bk"),
            garageId = garage.id,
            garageName = garage.name,
            city = garage.city,
            bookingType = bookingType,
            vehicleId = vehicleId,
            vehicleName = vehicleName.ifBlank { "My Machine" },
            packageOrModel = packageOrModel.ifBlank { bookingType.label },
            dateLabel = dateLabel.ifBlank { DateUtils.todayIso() },
            timeSlot = timeSlot.ifBlank { "10:00 AM" },
            estimatedInr = estimatedInr.coerceAtLeast(0),
            notes = notes.trim(),
            status = BookingStatus.REQUESTED,
            createdAt = "Just now"
        )
        val me = _uiState.value.currentUser
        val sharedBooking = SharedPartnerBooking(
            id = "pb_${booking.id}",
            partnerId = garage.id,
            partnerName = garage.name,
            partnerOwnerUid = garage.ownerUserId ?: "",
            customerUid = _uiState.value.currentUserId,
            customerName = me.name,
            kind = "SERVICE_BOOKING",
            title = "${booking.bookingType.label}: ${booking.packageOrModel} (${booking.vehicleName})",
            dateLabel = booking.dateLabel,
            slotLabel = booking.timeSlot,
            totalInr = booking.estimatedInr,
            paymentRef = "",
            status = "REQUESTED",
            notes = booking.notes
        )
        _uiState.update { state ->
            val updatedIncoming = if (garage.ownerUserId == state.currentUserId) {
                listOf(sharedBooking) + state.incomingPartnerBookings
            } else state.incomingPartnerBookings
            state.copy(
                serviceBookings = listOf(booking) + state.serviceBookings,
                incomingPartnerBookings = updatedIncoming
            )
        }
        cloudSync?.persistBooking(booking)
        cloudSync?.submitSharedPartnerBooking(sharedBooking)
        showToast("${bookingType.label} booked at ${garage.name}!")
    }

    fun updateIncomingPartnerBookingStatus(bookingId: String, status: String) {
        _uiState.update { state ->
            state.copy(
                incomingPartnerBookings = state.incomingPartnerBookings.map { bk ->
                    if (bk.id == bookingId) bk.copy(status = status) else bk
                },
                mySharedPartnerBookings = state.mySharedPartnerBookings.map { bk ->
                    if (bk.id == bookingId) bk.copy(status = status) else bk
                }
            )
        }
        cloudSync?.updateSharedPartnerBookingStatus(bookingId, status)
        showToast("Partner booking marked $status")
    }

    fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        _uiState.update { state ->
            state.copy(
                serviceBookings = state.serviceBookings.map { bk ->
                    if (bk.id == bookingId) bk.copy(status = status) else bk
                }
            )
        }
        _uiState.value.serviceBookings.find { it.id == bookingId }?.let { cloudSync?.persistBooking(it) }
        showToast("Booking marked ${status.label}")
    }

    fun addToCart(
        storeId: String,
        storeName: String,
        itemTitle: String,
        variant: String,
        priceInr: Int,
        photoUrl: String = "",
        isClubMerch: Boolean = false
    ) {
        _uiState.update { state ->
            val existing = state.cartItems.find {
                it.storeId == storeId && it.itemTitle == itemTitle && it.variant == variant
            }
            val updated = if (existing != null) {
                state.cartItems.map { item ->
                    if (item.id == existing.id) item.copy(quantity = item.quantity + 1) else item
                }
            } else {
                listOf(
                    CartItem(
                        id = newId("ci"),
                        storeId = storeId,
                        storeName = storeName,
                        itemTitle = itemTitle,
                        variant = variant.ifBlank { "Standard" },
                        priceInr = priceInr.coerceAtLeast(0),
                        quantity = 1,
                        photoUrl = photoUrl,
                        isClubMerch = isClubMerch
                    )
                ) + state.cartItems
            }
            state.copy(cartItems = updated)
        }
        showToast("Added $itemTitle to Cart")
    }

    fun updateCartQuantity(cartItemId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.cartItems.mapNotNull { item ->
                if (item.id != cartItemId) item
                else {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty)
                }
            }
            state.copy(cartItems = updated)
        }
    }

    fun checkoutCart(deliveryCity: String, paymentRef: String = "") {
        val currentCart = _uiState.value.cartItems
        if (currentCart.isEmpty()) return
        val resolvedCity = deliveryCity.trim().ifEmpty { _uiState.value.currentUser.city }
        val order = StoreOrder(
            id = newId("ord"),
            items = currentCart,
            totalInr = currentCart.sumOf { it.priceInr * it.quantity },
            deliveryCity = resolvedCity,
            status = OrderStatus.PLACED,
            placedAt = "Just now"
        )
        val me = _uiState.value.currentUser
        val uid = _uiState.value.currentUserId
        val perStoreBookings = currentCart.groupBy { it.storeId }.map { (storeId, items) ->
            val store = _uiState.value.garageById(storeId)
            SharedPartnerBooking(
                id = "pb_${order.id}_${storeId.take(6)}",
                partnerId = storeId,
                partnerName = items.first().storeName,
                partnerOwnerUid = store?.ownerUserId ?: "",
                customerUid = uid,
                customerName = me.name,
                kind = "STORE_ORDER",
                title = items.joinToString(", ") { "${it.quantity}x ${it.itemTitle}" },
                dateLabel = DateUtils.todayIso(),
                slotLabel = "Delivery: $resolvedCity",
                totalInr = items.sumOf { it.priceInr * it.quantity },
                paymentRef = paymentRef.trim(),
                status = "REQUESTED",
                notes = if (paymentRef.isNotBlank()) "UPI Ref: ${paymentRef.trim()}" else "Pay on delivery / store confirmation"
            )
        }
        _uiState.update { state ->
            val ownIncoming = perStoreBookings.filter { it.partnerOwnerUid == uid }
            state.copy(
                cartItems = emptyList(),
                storeOrders = listOf(order) + state.storeOrders,
                incomingPartnerBookings = ownIncoming + state.incomingPartnerBookings
            )
        }
        cloudSync?.persistOrder(order)
        perStoreBookings.forEach { cloudSync?.submitSharedPartnerBooking(it) }
        val refTag = if (paymentRef.isNotBlank()) " • UPI ${paymentRef.trim()}" else ""
        showToast("Order #${order.id.takeLast(4).uppercase()} placed!$refTag")
    }

    fun toggleSaveStore(garageId: String) {
        var nowSaved = false
        _uiState.update { state ->
            nowSaved = garageId !in state.savedStoreIds
            val next = if (nowSaved) state.savedStoreIds + garageId else state.savedStoreIds - garageId
            state.copy(savedStoreIds = next)
        }
        cloudSync?.persistProfile()
        showToast(if (nowSaved) "Store bookmarked to Saved" else "Removed from Saved stores")
    }

    // ---- v2.0.0: Post, Comment & Marketplace Listing Management ----
    fun editPostCaption(postId: String, newCaption: String) {
        if (newCaption.isBlank()) return
        _uiState.update { state ->
            state.copy(posts = state.posts.map { p ->
                if (p.id == postId) p.copy(caption = newCaption.trim()) else p
            })
        }
        _uiState.value.posts.find { it.id == postId }?.let { post ->
            cloudSync?.persistPost(post)
            cloudSync?.updateSharedPostCaption(post)
        }
        showToast("Post updated")
    }

    fun deletePost(postId: String) {
        _uiState.update { state ->
            state.copy(posts = state.posts.filterNot { it.id == postId })
        }
        cloudSync?.deletePost(postId)
        showToast("Post deleted")
    }

    fun deleteComment(postId: String, commentId: String) {
        _uiState.update { state ->
            state.copy(posts = state.posts.map { p ->
                if (p.id == postId) p.copy(comments = p.comments.filterNot { it.id == commentId }) else p
            })
        }
        _uiState.value.posts.find { it.id == postId }?.let { post ->
            if (post.userId == _uiState.value.currentUserId) cloudSync?.persistPost(post)
            cloudSync?.syncSharedPostInteraction(post)
        }
        showToast("Comment deleted")
    }

    fun editMarketplaceListing(
        listingId: String,
        title: String,
        priceInr: Int,
        condition: String,
        description: String
    ) {
        if (title.isBlank() || priceInr <= 0) return
        _uiState.update { state ->
            state.copy(listings = state.listings.map { l ->
                if (l.id == listingId) {
                    l.copy(
                        title = title.trim(),
                        priceInr = priceInr,
                        condition = condition.trim().ifEmpty { l.condition },
                        description = description.trim()
                    )
                } else l
            })
        }
        showToast("Listing updated!")
    }

    fun deleteMarketplaceListing(listingId: String) {
        _uiState.update { state ->
            state.copy(listings = state.listings.filterNot { it.id == listingId })
        }
        showToast("Listing deleted")
    }

    // ---- v2.0.0: Direct Messaging & Group Polls / Roles ----
    fun sendDirectMessage(participantId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msg = ChatMessage(
            id = newId("dmm"),
            senderId = _uiState.value.currentUserId,
            text = clean,
            timestamp = "Just now"
        )
        _uiState.update { state ->
            val exists = state.directMessageThreads.any { it.participantId == participantId }
            val updatedThreads = if (exists) {
                state.directMessageThreads.map { t ->
                    if (t.participantId == participantId) {
                        t.copy(messages = t.messages + msg, unreadCount = 0)
                    } else t
                }
            } else {
                listOf(
                    DirectMessageThread(
                        id = "dm_$participantId",
                        participantId = participantId,
                        messages = listOf(msg),
                        unreadCount = 0
                    )
                ) + state.directMessageThreads
            }
            state.copy(directMessageThreads = updatedThreads)
        }
        _uiState.value.directMessageThreads.find { it.participantId == participantId }?.let { thread ->
            cloudSync?.persistChat(CloudChatRecord(thread.id, "dm", participantId, 0, thread.messages))
            val peerName = _uiState.value.riderById(participantId)?.name ?: "Rider"
            cloudSync?.sendSharedDm(participantId, peerName, thread.messages)
        }
    }

    fun markDmThreadRead(participantId: String) {
        _uiState.update { state ->
            state.copy(
                directMessageThreads = state.directMessageThreads.map { t ->
                    if (t.participantId == participantId) t.copy(unreadCount = 0) else t
                }
            )
        }
    }

    fun createGroupPoll(groupId: String, question: String, optionLabels: List<String>) {
        val cleanQ = question.trim()
        val cleanOpts = optionLabels.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanQ.isEmpty() || cleanOpts.size < 2) return
        val poll = GroupPoll(
            id = newId("poll"),
            groupId = groupId,
            question = cleanQ,
            options = cleanOpts.mapIndexed { idx, label ->
                PollOption(id = newId("po$idx"), label = label, voterIds = emptyList())
            },
            createdByRiderId = _uiState.value.currentUserId,
            closesLabel = "Open for voting"
        )
        _uiState.update { it.copy(groupPolls = listOf(poll) + it.groupPolls) }
        showToast("Group poll posted!")
    }

    fun voteInGroupPoll(pollId: String, optionId: String) {
        val uid = _uiState.value.currentUserId
        _uiState.update { state ->
            state.copy(
                groupPolls = state.groupPolls.map { poll ->
                    if (poll.id != pollId) poll else {
                        poll.copy(
                            options = poll.options.map { opt ->
                                val withoutMe = opt.voterIds - uid
                                if (opt.id == optionId) opt.copy(voterIds = withoutMe + uid)
                                else opt.copy(voterIds = withoutMe)
                            }
                        )
                    }
                }
            )
        }
        showToast("Vote recorded!")
    }

    fun assignGroupRole(groupId: String, riderId: String, role: GroupRole) {
        _uiState.update { state ->
            state.copy(
                groups = state.groups.map { g ->
                    if (g.id != groupId) g else {
                        val nextCaptains = (g.roadCaptainIds - riderId) + if (role == GroupRole.ROAD_CAPTAIN) listOf(riderId) else emptyList()
                        val nextSweepers = (g.sweeperIds - riderId) + if (role == GroupRole.SWEEPER) listOf(riderId) else emptyList()
                        val nextAdmins = if (role == GroupRole.ADMIN && riderId !in g.adminIds) g.adminIds + riderId else g.adminIds
                        g.copy(
                            adminIds = nextAdmins,
                            roadCaptainIds = nextCaptains,
                            sweeperIds = nextSweepers
                        )
                    }
                }
            )
        }
        showToast("Updated role to ${role.label}")
    }

    fun saveAdminApiKey(config: ApiKeyConfig, isNew: Boolean) {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can manage API keys.")
            return
        }
        val cleanId = AdminBackendContract.sanitizeDocId(
            config.id.ifBlank { config.serviceName.lowercase(Locale.US) },
            "key"
        )
        val cleanConfig = config.copy(
            id = cleanId,
            serviceName = config.serviceName.trim(),
            apiKey = config.apiKey.trim(),
            notes = config.notes.trim(),
            dailyQuotaLimit = config.dailyQuotaLimit.coerceAtLeast(0),
            monthlyQuotaLimit = config.monthlyQuotaLimit.coerceAtLeast(0),
            updatedBy = _uiState.value.authEmail.ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            updatedAtMs = System.currentTimeMillis()
        )
        if (cleanConfig.serviceName.isBlank()) {
            showToast("Service name is required.")
            return
        }
        _uiState.update { state ->
            val updated = listOf(cleanConfig) + state.adminApiKeys.filterNot { it.id == cleanId }
            ApiKeyVaultManager.updateSyncedClientKeys(
                updated.filter { it.enabled && it.scope == "CLIENT_APP" }
            )
            state.copy(adminApiKeys = updated.sortedBy { it.serviceName.lowercase(Locale.US) })
        }
        val sync = cloudSync
        if (sync == null) {
            showToast("Saved '${cleanConfig.serviceName}' locally (sign in for cloud sync).")
            return
        }
        sync.saveAdminApiKey(cleanConfig, isNew) { res ->
            res.onSuccess {
                showToast(if (isNew) "API key '${cleanConfig.serviceName}' added to Admin Vault" else "Updated '${cleanConfig.serviceName}'")
            }.onFailure { err ->
                showToast("Failed to save API key: ${err.localizedMessage ?: "Permission denied"}")
            }
        }
    }

    fun deleteAdminApiKey(keyId: String, serviceName: String) {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can delete API keys.")
            return
        }
        _uiState.update { state ->
            val updated = state.adminApiKeys.filterNot { it.id == keyId }
            ApiKeyVaultManager.updateSyncedClientKeys(
                updated.filter { it.enabled && it.scope == "CLIENT_APP" }
            )
            state.copy(adminApiKeys = updated)
        }
        cloudSync?.deleteAdminApiKey(keyId, serviceName) { res ->
            res.onSuccess {
                showToast("Removed '$serviceName' from Admin Vault")
            }.onFailure { err ->
                showToast("Failed to delete key: ${err.localizedMessage ?: "Permission denied"}")
            }
        }
    }

    fun pruneAdminUsageLogs(logIds: List<String>) {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can prune usage logs.")
            return
        }
        if (logIds.isEmpty()) {
            showToast("No usage logs to prune.")
            return
        }
        val idSet = logIds.take(100).toSet()
        _uiState.update { state ->
            state.copy(adminApiUsageLogs = state.adminApiUsageLogs.filterNot { it.id in idSet })
        }
        cloudSync?.pruneAdminUsageLogs(idSet.toList()) { res ->
            res.onSuccess {
                showToast("Pruned ${idSet.size} usage log records")
            }.onFailure { err ->
                showToast("Failed to prune logs: ${err.localizedMessage ?: "Permission denied"}")
            }
        }
    }

    fun publishVerifiedShowroomsToCloud() {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can publish verified showrooms & stores.")
            return
        }
        val sync = cloudSync
        if (sync == null) {
            showToast("Sign in with Super Admin Google account to sync verified stores.")
            return
        }
        val verifiedPartners = (RoyalEnfieldShowroomsCatalog.allShowrooms + RynoxStoresCatalog.bengaluruStores)
            .distinctBy { it.id }
        showToast("Publishing ${verifiedPartners.size} verified RE showrooms & Rynox Bengaluru stores to Firestore...")
        sync.publishVerifiedPartners(
            partners = verifiedPartners,
            auditTargetId = "verified_re_and_rynox_${verifiedPartners.size}",
            auditSummary = "Published ${RoyalEnfieldShowroomsCatalog.allShowrooms.size} Royal Enfield showrooms & ${RynoxStoresCatalog.bengaluruStores.size} Bengaluru Rynox Exclusive Stores to /partners"
        ) { res ->
            res.onSuccess { count ->
                purgeAllMockAndLocalData(persistToCloud = true, showFeedbackToast = false)
                showToast("Published $count verified RE showrooms & Rynox Bengaluru stores to Firestore & cleared all mock/local data!")
            }.onFailure { err ->
                showToast("Publish failed: ${err.localizedMessage ?: "Check connection & Super Admin auth"}")
            }
        }
    }

    fun publishVerifiedRynoxStoresToCloud() {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can publish verified Rynox stores.")
            return
        }
        val sync = cloudSync
        if (sync == null) {
            showToast("Sign in with Super Admin Google account to publish Rynox stores.")
            return
        }
        val rynoxStores = RynoxStoresCatalog.bengaluruStores
        showToast("Publishing ${rynoxStores.size} verified Bengaluru Rynox Exclusive Stores to Firestore...")
        sync.publishVerifiedPartners(
            partners = rynoxStores,
            auditTargetId = "rynox_blr_exclusive_stores_${rynoxStores.size}",
            auditSummary = "Published ${rynoxStores.size} verified Bengaluru Rynox Exclusive Stores (HSR, Jayanagar, HRBR, Rajajinagar) with full 68-product catalog to /partners"
        ) { res ->
            res.onSuccess { count ->
                showToast("Published $count verified Bengaluru Rynox Exclusive Stores to Firestore (zero duplicates)!")
            }.onFailure { err ->
                showToast("Rynox store publish failed: ${err.localizedMessage ?: "Check connection & Super Admin auth"}")
            }
        }
    }

    // ---- Admin Master Riding Gear Taxonomy (/catalogs/gear_taxonomy) ----
    private fun persistUpdatedGearTaxonomy(
        updated: GearTaxonomyCatalog,
        auditSummary: String,
        successToast: String
    ) {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can manage the Riding Gear taxonomy.")
            return
        }
        val stamped = updated.copy(
            updatedBy = _uiState.value.authEmail.ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(gearTaxonomy = stamped, isSavingGearTaxonomy = true) }
        val sync = cloudSync
        if (sync == null) {
            _uiState.update { it.copy(isSavingGearTaxonomy = false) }
            showToast("$successToast (local — sign in for Firestore sync)")
            return
        }
        sync.saveAdminGearTaxonomy(stamped, auditSummary) { res ->
            res.onSuccess {
                _uiState.update { it.copy(isSavingGearTaxonomy = false, isGearTaxonomySynced = true) }
                showToast(successToast)
            }.onFailure { err ->
                _uiState.update { it.copy(isSavingGearTaxonomy = false) }
                showToast("Failed to save gear taxonomy: ${err.localizedMessage ?: "Permission denied"}")
            }
        }
    }

    fun publishGearTaxonomyToCloud() {
        val current = _uiState.value.gearTaxonomy
        val merged = current.mergeWithDefaults(GearCatalog.defaultTaxonomy())
        persistUpdatedGearTaxonomy(
            updated = merged,
            auditSummary = "Published complete Riding Gear Taxonomy (${merged.categories.size} categories, ${merged.totalBrandsCount} brands, ${merged.totalProductDetailsCount} products, ${merged.storePresets.size} stores) to Firestore",
            successToast = "Published ${merged.categories.size} categories, ${merged.totalBrandsCount} brands & ${merged.totalProductDetailsCount} products to Firestore!"
        )
    }

    fun upsertAdminGearProductDetail(
        categoryId: String,
        detail: GearProductDetail,
        previousModel: String? = null
    ) {
        if (detail.brand.isBlank() || detail.model.isBlank()) {
            showToast("Brand and product model name are required.")
            return
        }
        val catLabel = _uiState.value.gearTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.gearTaxonomy.withProductDetailUpserted(categoryId, detail, previousModel)
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "${if (previousModel != null) "Updated" else "Saved"} product '${detail.brand} ${detail.model}' under $catLabel",
            successToast = "${if (previousModel != null) "Updated" else "Saved"} ${detail.brand} ${detail.model} in Firestore!"
        )
    }

    fun upsertAdminGearCategory(spec: GearCategoryFormSpec, isNew: Boolean) {
        val cleanLabel = spec.label.trim()
        if (cleanLabel.isBlank()) {
            showToast("Category name is required.")
            return
        }
        val updated = _uiState.value.gearTaxonomy.withCategoryUpserted(spec)
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "${if (isNew) "Added" else "Updated"} gear category '$cleanLabel'",
            successToast = if (isNew) "Added '$cleanLabel' category to Firestore!" else "Updated '$cleanLabel' category in Firestore!"
        )
    }

    fun deleteAdminGearCategory(categoryId: String) {
        val target = _uiState.value.gearTaxonomy.specForId(categoryId)
        val updated = _uiState.value.gearTaxonomy.withCategoryRemoved(categoryId)
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "${if (target.isBuiltIn) "Disabled" else "Removed"} gear category '${target.label}' ($categoryId)",
            successToast = if (target.isBuiltIn) "Disabled '${target.label}' category" else "Removed '${target.label}' category"
        )
    }

    fun addAdminGearOption(
        categoryId: String,
        field: GearTaxonomyField,
        value: String,
        brandForModel: String = "",
        photoPresetUri: String = ""
    ) {
        val clean = value.trim()
        if (clean.isBlank()) {
            showToast("Enter a ${field.label.lowercase()} value first.")
            return
        }
        val catLabel = _uiState.value.gearTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.gearTaxonomy.withOptionAdded(
            categoryId = categoryId,
            field = field,
            rawValue = clean,
            brandForModel = brandForModel,
            photoPresetUri = photoPresetUri
        )
        val detail = if (field == GearTaxonomyField.MODEL && brandForModel.isNotBlank()) {
            "$brandForModel $clean"
        } else clean
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "Added ${field.label} '$detail' under $catLabel",
            successToast = "Added '$detail' to $catLabel ${field.label}s!"
        )
    }

    fun removeAdminGearOption(
        categoryId: String,
        field: GearTaxonomyField,
        value: String,
        brandForModel: String = ""
    ) {
        val catLabel = _uiState.value.gearTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.gearTaxonomy.withOptionRemoved(
            categoryId = categoryId,
            field = field,
            value = value,
            brandForModel = brandForModel
        )
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "Removed ${field.label} '$value' from $catLabel",
            successToast = "Removed '$value' from $catLabel"
        )
    }

    fun addAdminGearStorePreset(preset: GearStorePreset) {
        val cleanName = preset.name.trim()
        if (cleanName.isBlank()) {
            showToast("Store name is required.")
            return
        }
        val updated = _uiState.value.gearTaxonomy.withStorePresetAdded(preset)
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "Added gear purchase store preset '$cleanName'",
            successToast = "Added store preset '$cleanName' to Firestore!"
        )
    }

    fun removeAdminGearStorePreset(storeName: String) {
        val updated = _uiState.value.gearTaxonomy.withStorePresetRemoved(storeName)
        persistUpdatedGearTaxonomy(
            updated = updated,
            auditSummary = "Removed gear purchase store preset '$storeName'",
            successToast = "Removed store preset '$storeName'"
        )
    }

    // ---- Admin Master Mods & Accessories Taxonomy (/catalogs/accessory_taxonomy) ----
    private fun persistUpdatedAccessoryTaxonomy(
        updated: AccessoryTaxonomyCatalog,
        auditSummary: String,
        successToast: String
    ) {
        if (!_uiState.value.isSuperAdmin) {
            showToast("Only the verified Super Admin can manage the Mods & Accessories taxonomy.")
            return
        }
        val stamped = updated.copy(
            updatedBy = _uiState.value.authEmail.ifBlank { AdminBackendContract.SUPER_ADMIN_EMAIL },
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(accessoryTaxonomy = stamped, isSavingAccessoryTaxonomy = true) }
        val sync = cloudSync
        if (sync == null) {
            _uiState.update { it.copy(isSavingAccessoryTaxonomy = false) }
            showToast("$successToast (local — sign in for Firestore sync)")
            return
        }
        sync.saveAdminAccessoryTaxonomy(stamped, auditSummary) { res ->
            res.onSuccess {
                _uiState.update { it.copy(isSavingAccessoryTaxonomy = false, isAccessoryTaxonomySynced = true) }
                showToast(successToast)
            }.onFailure { err ->
                _uiState.update { it.copy(isSavingAccessoryTaxonomy = false) }
                showToast("Failed to save mods taxonomy: ${err.localizedMessage ?: "Permission denied"}")
            }
        }
    }

    fun publishAccessoryTaxonomyToCloud() {
        val current = _uiState.value.accessoryTaxonomy
        val merged = current.mergeWithDefaults(AccessoryCatalog.defaultTaxonomy())
        persistUpdatedAccessoryTaxonomy(
            updated = merged,
            auditSummary = "Published complete Mods & Accessories Taxonomy (${merged.categories.size} categories, ${merged.totalSubCategoriesCount} subcategories, ${merged.totalBrandsCount} brands, ${merged.totalProductsCount} products, ${merged.storePresets.size} stores) to Firestore",
            successToast = "Published ${merged.categories.size} mod categories, ${merged.totalBrandsCount} brands & ${merged.totalProductsCount} products to Firestore!"
        )
    }

    fun upsertAdminAccessoryCategory(spec: AccessoryCategorySpec, isNew: Boolean) {
        val cleanLabel = spec.label.trim()
        if (cleanLabel.isBlank()) {
            showToast("Category name is required.")
            return
        }
        val updated = _uiState.value.accessoryTaxonomy.withCategoryUpserted(spec)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "${if (isNew) "Added" else "Updated"} mod category '$cleanLabel'",
            successToast = if (isNew) "Added '$cleanLabel' mod category to Firestore!" else "Updated '$cleanLabel' mod category in Firestore!"
        )
    }

    fun deleteAdminAccessoryCategory(categoryId: String) {
        val target = _uiState.value.accessoryTaxonomy.specForId(categoryId)
        val updated = _uiState.value.accessoryTaxonomy.withCategoryRemoved(categoryId)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "${if (target.isBuiltIn) "Disabled" else "Removed"} mod category '${target.label}' ($categoryId)",
            successToast = if (target.isBuiltIn) "Disabled '${target.label}' category" else "Removed '${target.label}' category"
        )
    }

    fun upsertAdminAccessorySubCategory(
        categoryId: String,
        subCategoryName: String,
        vehicleTypes: Set<VehicleType>
    ) {
        val clean = subCategoryName.trim()
        if (clean.isBlank()) {
            showToast("Subcategory name is required.")
            return
        }
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withSubCategoryUpserted(categoryId, clean, vehicleTypes)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Saved subcategory '$clean' under $catLabel",
            successToast = "Saved subcategory '$clean' to Firestore!"
        )
    }

    fun removeAdminAccessorySubCategory(categoryId: String, subCategoryName: String) {
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withSubCategoryRemoved(categoryId, subCategoryName)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Removed subcategory '$subCategoryName' from $catLabel",
            successToast = "Removed subcategory '$subCategoryName'"
        )
    }

    fun addAdminAccessoryBrand(categoryId: String, subCategoryName: String, brandName: String) {
        val clean = brandName.trim()
        if (clean.isBlank()) {
            showToast("Brand name is required.")
            return
        }
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withBrandAdded(categoryId, subCategoryName, clean)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Added mod brand '$clean' under $catLabel / $subCategoryName",
            successToast = "Added brand '$clean' to Firestore!"
        )
    }

    fun removeAdminAccessoryBrand(categoryId: String, subCategoryName: String, brandName: String) {
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withBrandRemoved(categoryId, subCategoryName, brandName)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Removed mod brand '$brandName' from $catLabel / $subCategoryName",
            successToast = "Removed brand '$brandName'"
        )
    }

    fun upsertAdminAccessoryProduct(
        categoryId: String,
        subCategoryName: String,
        product: AccessoryProductOption
    ) {
        if (product.brand.isBlank() || product.name.isBlank()) {
            showToast("Brand and product name are required.")
            return
        }
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withProductUpserted(categoryId, subCategoryName, product)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Saved mod product '${product.brand} ${product.name}' under $catLabel / $subCategoryName",
            successToast = "Saved ${product.brand} ${product.name} to Firestore!"
        )
    }

    fun removeAdminAccessoryProduct(
        categoryId: String,
        subCategoryName: String,
        brand: String,
        productName: String
    ) {
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withProductRemoved(categoryId, subCategoryName, brand, productName)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Removed mod product '$brand $productName' from $catLabel / $subCategoryName",
            successToast = "Removed '$productName'"
        )
    }

    fun addAdminAccessoryPhotoPreset(categoryId: String, label: String, uri: String = "") {
        val clean = label.trim()
        if (clean.isBlank()) {
            showToast("Photo preset label is required.")
            return
        }
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withPhotoPresetAdded(categoryId, clean, uri)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Added photo preset '$clean' to $catLabel",
            successToast = "Added photo preset '$clean'!"
        )
    }

    fun removeAdminAccessoryPhotoPreset(categoryId: String, uriOrLabel: String) {
        val catLabel = _uiState.value.accessoryTaxonomy.specForId(categoryId).label
        val updated = _uiState.value.accessoryTaxonomy.withPhotoPresetRemoved(categoryId, uriOrLabel)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Removed photo preset from $catLabel",
            successToast = "Removed photo preset"
        )
    }

    fun addAdminAccessoryStorePreset(preset: AccessoryStorePreset) {
        val cleanName = preset.name.trim()
        if (cleanName.isBlank()) {
            showToast("Store name is required.")
            return
        }
        val updated = _uiState.value.accessoryTaxonomy.withStorePresetAdded(preset)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Added mod store preset '$cleanName'",
            successToast = "Added mod store preset '$cleanName' to Firestore!"
        )
    }

    fun removeAdminAccessoryStorePreset(storeName: String) {
        val updated = _uiState.value.accessoryTaxonomy.withStorePresetRemoved(storeName)
        persistUpdatedAccessoryTaxonomy(
            updated = updated,
            auditSummary = "Removed mod store preset '$storeName'",
            successToast = "Removed store preset '$storeName'"
        )
    }
}

fun formatInrShort(amount: Int): String {
    return when {
        amount >= 100000 -> {
            val lakhs = amount / 100000.0
            String.format(Locale.US, "%.2f L", lakhs)
        }
        amount >= 1000 -> {
            val s = amount.toString()
            if (s.length > 3) s.dropLast(3) + "," + s.takeLast(3) else s
        }
        else -> amount.toString()
    }
}
