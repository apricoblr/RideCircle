package com.example.store

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.*
import com.example.firebase.*
import com.example.hardware.ReminderScheduler
import com.example.network.ApiKeyVaultManager
import com.example.ui.i18n.AppLocalization
import com.example.ui.theme.RideCircleThemePreset
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CloudSyncStatus {
    LOCAL_ONLY,
    SYNCING,
    SYNCED,
    ERROR
}

class RideCircleStoreFactory(
    private val context: Context,
    private val firebaseUser: FirebaseUser
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appCtx = context.applicationContext
        val repo = RideCircleCloudRepository(appCtx)
        return RideCircleStore(
            appContext = appCtx,
            cloudRepo = repo,
            authUid = firebaseUser.uid,
            authDisplayName = firebaseUser.displayName,
            authEmail = firebaseUser.email,
            authPhotoUrl = firebaseUser.photoUrl?.toString()
        ) as T
    }
}

class CloudSyncCoordinator(
    private val appContext: Context,
    private val repo: RideCircleCloudRepository,
    private val uid: String,
    private val authDisplayName: String?,
    private val authEmail: String?,
    private val authPhotoUrl: String?,
    private val uiState: MutableStateFlow<RideCircleUiState>,
    private val parentScope: CoroutineScope,
    private val onToast: (String) -> Unit
) {
    private var syncJob: Job? = null
    private var livePackJob: Job? = null
    private val sharedRepo: SharedCommunityRepository = SharedCommunityRepository(appContext)
    private var syncedSharedGroupIds: Set<String> = emptySet()
    private var syncedSharedRideIds: Set<String> = emptySet()
    private var syncedSharedEventIds: Set<String> = emptySet()
    private var syncedApprovedEvents: List<RideEvent> = emptyList()
    private val ensuredApprovedEventPostIds = mutableSetOf<String>()
    private var syncedSharedPostIds: Set<String> = emptySet()
    private var syncedSharedTravelogueIds: Set<String> = emptySet()
    private var syncedSharedListingIds: Set<String> = emptySet()
    private var syncedSharedPartnerIds: Set<String> = emptySet()
    private var syncedSharedMerchIds: Set<String> = emptySet()
    private val backfilledSharedPostIds = mutableSetOf<String>()
    private var myPrivatePostsCache: List<FeedPost> = emptyList()
    private var hasSharedPostsSnapshot: Boolean = false
    private var hasCleanedLegacyMockProfile: Boolean = false

    private fun backfillMissingOwnPostsToSharedFeed(scope: CoroutineScope) {
        if (!hasSharedPostsSnapshot || myPrivatePostsCache.isEmpty()) return
        val isPrivateGarage = uiState.value.settings.privateGarage
        val isSuperAdmin = uiState.value.isSuperAdmin
        val missing = myPrivatePostsCache.filter { post ->
            val sanitizedId = AdminBackendContract.sanitizeDocId(post.id, "post")
            val isUnapprovedEventPost = SharedCommunityMappers.isEventPostRoute(post.linkedRoute) && !isSuperAdmin && run {
                val eventId = post.linkedRoute?.removePrefix("event_detail/")?.trim().orEmpty()
                eventId.isNotBlank() && eventId !in syncedSharedEventIds
            }
            post.userId == uid &&
                post.id !in LocalDataPurgeManager.mockPostIds &&
                !(isPrivateGarage && SharedCommunityMappers.isAutoApprovedShowcasePost(post)) &&
                !isUnapprovedEventPost &&
                post.id !in syncedSharedPostIds &&
                sanitizedId !in syncedSharedPostIds &&
                sanitizedId !in backfilledSharedPostIds
        }
        if (missing.isEmpty()) return
        missing.forEach { post ->
            val sanitizedId = AdminBackendContract.sanitizeDocId(post.id, "post")
            backfilledSharedPostIds.add(sanitizedId)
            scope.launch(Dispatchers.IO) {
                sharedRepo.submitPostToSharedFeedIfMissing(post).onFailure {
                    backfilledSharedPostIds.remove(sanitizedId)
                }
            }
        }
    }

    fun currentPreservedCloudIds(): LocalDataPurgeManager.PreservedCloudIds =
        LocalDataPurgeManager.PreservedCloudIds(
            groupIds = syncedSharedGroupIds,
            rideIds = syncedSharedRideIds,
            eventIds = syncedSharedEventIds,
            postIds = syncedSharedPostIds,
            travelogueIds = syncedSharedTravelogueIds,
            listingIds = syncedSharedListingIds,
            partnerIds = syncedSharedPartnerIds,
            merchIds = syncedSharedMerchIds
        )

    fun createInitialStateForSignedInUser(): RideCircleUiState {
        val base = RideCircleUiState()
        val oldId = MockData.CURRENT_USER_ID
        val resolvedName = authDisplayName?.trim()?.takeIf { it.isNotBlank() } ?: "RideCircle Rider"
        val initials = resolvedName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "RC" }
        val savedLanguage = AppLocalization.loadSavedLanguage(appContext)

        fun mapUid(id: String): String = if (id == oldId) uid else id

        val mappedRiders = base.riders.map { r ->
            if (r.id == oldId) {
                Rider(
                    id = uid,
                    name = resolvedName,
                    city = "Bengaluru",
                    avatarInitials = initials,
                    avatarUrl = authPhotoUrl?.takeIf { it.isNotBlank() }.orEmpty(),
                    bio = "",
                    vehicleSummary = "",
                    riderStyle = "Touring",
                    followersCount = 0,
                    followingCount = 0,
                    isFollowed = false,
                    bloodGroup = "",
                    emergencyContact = "",
                    totalKm = 0,
                    ridesCount = 0,
                    ridesLed = 0,
                    statesCovered = 0,
                    longestRideKm = 0,
                    currentStreakWeeks = 0,
                    hideLiveLocation = false,
                    privateGarage = false,
                    socialLinks = emptyMap(),
                    showSocialLinks = true
                )
            } else r
        }
        val mappedVehicles = base.vehicles.map { v -> v.copy(ownerId = mapUid(v.ownerId)) }
        val mappedGear = base.gear.map { g -> g.copy(ownerId = mapUid(g.ownerId)) }
        val mappedGroups = base.groups.map { g ->
            g.copy(
                adminIds = g.adminIds.map(::mapUid),
                roadCaptainIds = g.roadCaptainIds.map(::mapUid),
                sweeperIds = g.sweeperIds.map(::mapUid),
                memberIds = g.memberIds.map(::mapUid),
                pendingRequestRiderIds = g.pendingRequestRiderIds.map(::mapUid)
            )
        }
        val mappedRides = base.rides.map { r ->
            r.copy(
                organiserId = mapUid(r.organiserId),
                participants = r.participants.map { p -> p.copy(userId = mapUid(p.userId)) },
                liveRiderDots = r.liveRiderDots.map { d -> d.copy(userId = mapUid(d.userId)) }
            )
        }
        val mappedPosts = base.posts.map { p ->
            p.copy(
                userId = mapUid(p.userId),
                comments = p.comments.map { c -> c.copy(userId = mapUid(c.userId)) }
            )
        }
        val mappedTravelogues = base.travelogues.map { t ->
            t.copy(
                userId = mapUid(t.userId),
                comments = t.comments.map { c -> c.copy(userId = mapUid(c.userId)) }
            )
        }
        val mappedEvents = base.events.map { e ->
            e.copy(
                organiserId = mapUid(e.organiserId),
                attendeeIds = e.attendeeIds.map(::mapUid),
                checkedInAttendeeIds = e.checkedInAttendeeIds.map(::mapUid)
            )
        }
        val mappedListings = base.listings.map { l ->
            l.copy(
                sellerId = mapUid(l.sellerId),
                chatMessages = l.chatMessages.map { m -> m.copy(senderId = mapUid(m.senderId)) }
            )
        }
        val mappedGarages = base.garages.map { g ->
            g.copy(
                ownerUserId = g.ownerUserId?.let(::mapUid),
                reviews = g.reviews.map { rev ->
                    rev.copy(
                        userId = mapUid(rev.userId),
                        helpfulVoterIds = rev.helpfulVoterIds.map(::mapUid)
                    )
                }
            )
        }
        val mappedDms = base.directMessageThreads.map { t ->
            t.copy(messages = t.messages.map { m -> m.copy(senderId = mapUid(m.senderId)) })
        }
        val mappedGroupChats = base.groupChats.mapValues { (_, msgs) ->
            msgs.map { m -> m.copy(senderId = mapUid(m.senderId)) }
        }
        val mappedRideChats = base.rideChats.mapValues { (_, msgs) ->
            msgs.map { m -> m.copy(senderId = mapUid(m.senderId)) }
        }
        val mappedPolls = base.groupPolls.map { p ->
            p.copy(
                createdByRiderId = mapUid(p.createdByRiderId),
                options = p.options.map { o -> o.copy(voterIds = o.voterIds.map(::mapUid)) }
            )
        }
        val mappedLeaderboard = base.leaderboard.filterNot { it.riderId == oldId }

        val initialState = base.copy(
            hasCompletedOnboarding = true,
            currentUserId = uid,
            authEmail = authEmail.orEmpty(),
            isSuperAdmin = AdminBackendContract.isSuperAdminEmail(authEmail),
            isCloudAuthenticated = true,
            cloudSyncStatus = CloudSyncStatus.SYNCING,
            riders = mappedRiders,
            vehicles = mappedVehicles,
            gear = mappedGear,
            groups = mappedGroups,
            rides = mappedRides,
            posts = mappedPosts,
            travelogues = mappedTravelogues,
            events = mappedEvents,
            listings = mappedListings,
            garages = mappedGarages,
            directMessageThreads = mappedDms,
            groupChats = mappedGroupChats,
            rideChats = mappedRideChats,
            groupPolls = mappedPolls,
            leaderboard = mappedLeaderboard,
            settings = base.settings.copy(language = savedLanguage)
        )
        val resolved = if (LocalDataPurgeManager.isLocalMockDataPurged(appContext)) {
            LocalDataPurgeManager.stripAllMockData(initialState)
        } else {
            initialState
        }
        return RiderStatsCalculator.applyToCurrentUser(resolved)
    }

    fun startListeners() {
        syncJob?.cancel()
        val supervisor = SupervisorJob(parentScope.coroutineContext[Job])
        syncJob = supervisor
        val scope = CoroutineScope(parentScope.coroutineContext + supervisor)

        // 1. Profile & Settings
        scope.launch {
            repo.observeProfile(uid)
                .catch { e -> handleStreamError("profile", e) }
                .collect { profile ->
                    if (profile == null) {
                        persistProfile()
                    } else {
                        applyCloudProfile(profile)
                    }
                    markSynced()
                }
        }

        // 2. Vehicles (including mods, accessories, service & fuel logs)
        scope.launch {
            repo.observeVehicles(uid)
                .catch { e -> handleStreamError("vehicles", e) }
                .collect { cloudVehicles ->
                    if (cloudVehicles.isNotEmpty()) {
                        uiState.update { state ->
                            val filteredCloud = if (state.settings.showDemoData) cloudVehicles
                            else cloudVehicles.filterNot { it.id in LocalDataPurgeManager.mockVehicleIds }
                            val cloudIds = filteredCloud.map { it.id }.toSet()
                            val others = state.vehicles.filterNot { it.id in cloudIds }
                            RiderStatsCalculator.applyToCurrentUser(
                                state.copy(vehicles = filteredCloud + others)
                            )
                        }
                    }
                    markSynced()
                }
        }

        // 3. Riding Gear
        scope.launch {
            repo.observeGear(uid)
                .catch { e -> handleStreamError("gear", e) }
                .collect { cloudGear ->
                    if (cloudGear.isNotEmpty()) {
                        uiState.update { state ->
                            val filteredCloud = if (state.settings.showDemoData) cloudGear
                            else cloudGear.filterNot { it.id in LocalDataPurgeManager.mockGearIds }
                            val ids = filteredCloud.map { it.id }.toSet()
                            val others = state.gear.filterNot { it.id in ids }
                            state.copy(gear = filteredCloud + others)
                        }
                    }
                    markSynced()
                }
        }

        // 4. Digital Documents
        scope.launch {
            repo.observeDocuments(uid)
                .catch { e -> handleStreamError("documents", e) }
                .collect { docs ->
                    if (docs.isNotEmpty()) {
                        uiState.update { state ->
                            val filteredDocs = if (state.settings.showDemoData) docs
                            else docs.filterNot { it.id in LocalDataPurgeManager.mockDocIds }
                            val ids = filteredDocs.map { it.id }.toSet()
                            state.copy(vehicleDocuments = filteredDocs + state.vehicleDocuments.filterNot { it.id in ids })
                        }
                    }
                }
        }

        // 5. Bicycle Care Logs
        scope.launch {
            repo.observeBicycleLogs(uid)
                .catch { e -> handleStreamError("bicycleLogs", e) }
                .collect { logs ->
                    if (logs.isNotEmpty()) {
                        uiState.update { state ->
                            val filteredLogs = if (state.settings.showDemoData) logs
                            else logs.filterNot { it.id in LocalDataPurgeManager.mockBicycleLogIds }
                            val ids = filteredLogs.map { it.id }.toSet()
                            state.copy(bicycleCareLogs = filteredLogs + state.bicycleCareLogs.filterNot { it.id in ids })
                        }
                    }
                }
        }

        // 6. Posts
        scope.launch {
            repo.observePosts(uid)
                .catch { e -> handleStreamError("posts", e) }
                .collect { cloudPosts ->
                    myPrivatePostsCache = cloudPosts
                    if (cloudPosts.isNotEmpty()) {
                        uiState.update { state ->
                            val filtered = if (state.settings.showDemoData) cloudPosts
                            else cloudPosts.filterNot { it.id in LocalDataPurgeManager.mockPostIds }
                            state.copy(
                                posts = mergeAndSortFeedPosts(
                                    existing = state.posts,
                                    incoming = filtered,
                                    preserveSharedSocialCounts = true
                                )
                            )
                        }
                    }
                    backfillMissingOwnPostsToSharedFeed(scope)
                }
        }

        // 7. Travelogues
        scope.launch {
            repo.observeTravelogues(uid)
                .catch { e -> handleStreamError("travelogues", e) }
                .collect { cloudTravs ->
                    if (cloudTravs.isNotEmpty()) {
                        uiState.update { state ->
                            val filtered = if (state.settings.showDemoData) cloudTravs
                            else cloudTravs.filterNot { it.id in LocalDataPurgeManager.mockTravIds }
                            val ids = filtered.map { it.id }.toSet()
                            RiderStatsCalculator.applyToCurrentUser(
                                state.copy(travelogues = filtered + state.travelogues.filterNot { it.id in ids })
                            )
                        }
                    }
                }
        }

        // 8. Rides & RSVPs
        scope.launch {
            repo.observeRides(uid)
                .catch { e -> handleStreamError("rides", e) }
                .collect { cloudRides ->
                    if (cloudRides.isNotEmpty()) {
                        uiState.update { state ->
                            val filtered = if (state.settings.showDemoData) cloudRides
                            else cloudRides.filterNot { it.id in LocalDataPurgeManager.mockRideIds }
                            val cloudById = filtered.associateBy { it.id }
                            val mergedExisting = state.rides.map { existing ->
                                val cloud = cloudById[existing.id] ?: return@map existing
                                val myPart = cloud.participants.firstOrNull { it.userId == uid }
                                val mergedParts = if (myPart != null) {
                                    existing.participants.filterNot { it.userId == uid } + myPart
                                } else existing.participants
                                existing.copy(
                                    participants = mergedParts,
                                    checklist = cloud.checklist.ifEmpty { existing.checklist },
                                    albumPhotos = (cloud.albumPhotos + existing.albumPhotos).distinct(),
                                    spotsLeft = cloud.spotsLeft
                                )
                            }
                            val existingIds = state.rides.map { it.id }.toSet()
                            val brandNew = filtered.filterNot { it.id in existingIds }
                            RiderStatsCalculator.applyToCurrentUser(
                                state.copy(rides = brandNew + mergedExisting)
                            )
                        }
                    }
                }
        }

        // 9. Store/Garage Reviews
        scope.launch {
            repo.observeReviews(uid)
                .catch { e -> handleStreamError("reviews", e) }
                .collect { cloudReviews ->
                    if (cloudReviews.isNotEmpty()) {
                        uiState.update { state ->
                            val byGarage = cloudReviews.groupBy { it.garageId }
                            state.copy(
                                garages = state.garages.map { g ->
                                    val recs = byGarage[g.id] ?: return@map g
                                    val newRevs = recs.map { it.review }
                                    val revIds = newRevs.map { it.id }.toSet()
                                    val combined = newRevs + g.reviews.filterNot { it.id in revIds || it.userId == uid }
                                    val avg = if (combined.isEmpty()) g.rating
                                    else ((combined.map { it.rating }.average().toFloat() * 10f).toInt() / 10f)
                                    g.copy(reviews = combined, rating = avg, reviewCount = combined.size)
                                }
                            )
                        }
                    }
                }
        }

        // 10. Chats (DM, Group, Ride)
        scope.launch {
            repo.observeChats(uid)
                .catch { e -> handleStreamError("chats", e) }
                .collect { cloudChats ->
                    if (cloudChats.isNotEmpty()) {
                        uiState.update { state ->
                            var nextDms = state.directMessageThreads
                            val nextGroupChats = state.groupChats.toMutableMap()
                            val nextRideChats = state.rideChats.toMutableMap()
                            cloudChats.forEach { ch ->
                                when (ch.channelType) {
                                    "dm" -> {
                                        if (state.settings.showDemoData || ch.id !in LocalDataPurgeManager.mockDmThreadIds) {
                                            val thread = DirectMessageThread(
                                                id = ch.id,
                                                participantId = ch.targetId,
                                                messages = ch.messages,
                                                unreadCount = ch.unreadCount
                                            )
                                            nextDms = listOf(thread) + nextDms.filterNot { it.participantId == ch.targetId }
                                        }
                                    }
                                    "group" -> if (state.settings.showDemoData || ch.targetId !in LocalDataPurgeManager.mockGroupIds) {
                                        nextGroupChats[ch.targetId] = ch.messages
                                    }
                                    "ride" -> if (state.settings.showDemoData || ch.targetId !in LocalDataPurgeManager.mockRideIds) {
                                        nextRideChats[ch.targetId] = ch.messages
                                    }
                                }
                            }
                            state.copy(
                                directMessageThreads = nextDms,
                                groupChats = nextGroupChats,
                                rideChats = nextRideChats
                            )
                        }
                    }
                }
        }

        // 11. Bookings & Orders
        scope.launch {
            repo.observeBookingsAndOrders(uid)
                .catch { e -> handleStreamError("bookings", e) }
                .collect { pairs ->
                    val cloudBookings = pairs.mapNotNull { it.first }
                    val cloudOrders = pairs.mapNotNull { it.second }
                    if (cloudBookings.isNotEmpty() || cloudOrders.isNotEmpty()) {
                        uiState.update { state ->
                            val filteredBookings = if (state.settings.showDemoData) cloudBookings
                            else cloudBookings.filterNot { it.id in LocalDataPurgeManager.mockBookingIds }
                            val filteredOrders = if (state.settings.showDemoData) cloudOrders
                            else cloudOrders.filterNot { it.id in LocalDataPurgeManager.mockOrderIds }
                            val bIds = filteredBookings.map { it.id }.toSet()
                            val oIds = filteredOrders.map { it.id }.toSet()
                            state.copy(
                                serviceBookings = filteredBookings + state.serviceBookings.filterNot { it.id in bIds },
                                storeOrders = filteredOrders + state.storeOrders.filterNot { it.id in oIds }
                            )
                        }
                    }
                }
        }

        // 12. Media Backups (restore missing local files for cross-device sync)
        scope.launch(Dispatchers.IO) {
            repo.observeMedia(uid)
                .catch { e -> handleStreamError("media", e) }
                .collect { mediaList ->
                    mediaList.forEach { item ->
                        MediaStorageManager.restoreFromCloudBackup(appContext, item.id, item.dataUrl)
                    }
                    uiState.update { it.copy(backedUpMediaCount = mediaList.size) }
                }
        }

        // 13. Shared Admin Broadcast Announcements (Real-time from /announcements)
        scope.launch {
            sharedRepo.observeActiveAnnouncements()
                .catch { e -> handleSharedStreamError("announcements", e) }
                .collect { announcements ->
                    uiState.update { it.copy(activeAnnouncements = announcements) }
                }
        }

        // 14. Shared Approved Community Collections (Real-time sync with Separate Admin App)
        scope.launch {
            sharedRepo.observeApprovedGroups()
                .catch { e -> handleSharedStreamError("shared_groups", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedGroupIds - newIds
                    syncedSharedGroupIds = newIds
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.groups.filterNot { it.id in newIds || it.id in removedIds }
                            state.copy(groups = approved + keep)
                        }
                    }
                }
        }

        scope.launch {
            sharedRepo.observeApprovedRides()
                .catch { e -> handleSharedStreamError("shared_rides", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedRideIds - newIds
                    syncedSharedRideIds = newIds
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.rides.filterNot { it.id in newIds || it.id in removedIds }
                            RiderStatsCalculator.applyToCurrentUser(
                                state.copy(rides = approved + keep)
                            )
                        }
                    }
                }
        }

        scope.launch {
            sharedRepo.observeApprovedEvents()
                .catch { e -> handleSharedStreamError("shared_events", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedEventIds - newIds
                    syncedSharedEventIds = newIds
                    syncedApprovedEvents = approved
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.events.filterNot { it.id in newIds || it.id in removedIds }
                            state.copy(
                                events = approved + keep,
                                posts = reconcileApprovedEventPosts(
                                    posts = state.posts,
                                    approvedEvents = approved,
                                    removedEventIds = removedIds
                                )
                            )
                        }
                    }
                    // Ensure approved events owned by this rider (or all if Super Admin) also have an APPROVED doc in /posts
                    val isAdmin = uiState.value.isSuperAdmin
                    approved.forEach { ev ->
                        if ((ev.organiserId == uid || isAdmin) && ev.id !in ensuredApprovedEventPostIds) {
                            ensuredApprovedEventPostIds.add(ev.id)
                            scope.launch(Dispatchers.IO) {
                                sharedRepo.ensureApprovedEventPostInSharedFeed(ev).onFailure {
                                    ensuredApprovedEventPostIds.remove(ev.id)
                                }
                            }
                        }
                    }
                }
        }

        scope.launch {
            sharedRepo.observeApprovedPosts()
                .catch { e -> handleSharedStreamError("shared_posts", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedPostIds - newIds
                    syncedSharedPostIds = newIds
                    hasSharedPostsSnapshot = true
                    if (approved.isNotEmpty() || removedIds.isNotEmpty() || syncedApprovedEvents.isNotEmpty()) {
                        uiState.update { state ->
                            val mergedPosts = mergeAndSortFeedPosts(
                                existing = state.posts,
                                incoming = approved,
                                removedIds = removedIds,
                                preserveExistingEngagement = true
                            )
                            state.copy(
                                posts = reconcileApprovedEventPosts(
                                    posts = mergedPosts,
                                    approvedEvents = syncedApprovedEvents
                                )
                            )
                        }
                    }
                    backfillMissingOwnPostsToSharedFeed(scope)
                }
        }

        scope.launch {
            sharedRepo.observeApprovedTravelogues()
                .catch { e -> handleSharedStreamError("shared_travelogues", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedTravelogueIds - newIds
                    syncedSharedTravelogueIds = newIds
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.travelogues.filterNot { it.id in newIds || it.id in removedIds }
                            RiderStatsCalculator.applyToCurrentUser(
                                state.copy(travelogues = approved + keep)
                            )
                        }
                    }
                }
        }

        scope.launch {
            sharedRepo.observeApprovedListings()
                .catch { e -> handleSharedStreamError("shared_listings", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedListingIds - newIds
                    syncedSharedListingIds = newIds
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.listings.filterNot { it.id in newIds || it.id in removedIds }
                            state.copy(listings = approved + keep)
                        }
                    }
                }
        }

        scope.launch {
            var attempt = 0
            while (attempt < 4) {
                var failedErr: Throwable? = null
                sharedRepo.observeApprovedPartners()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        failedErr = e
                        handleSharedStreamError("shared_partners", e)
                        uiState.update {
                            it.copy(
                                partnersSyncError = e.localizedMessage
                                    ?: "Unable to sync approved stores from Firestore (/partners)"
                            )
                        }
                    }
                    .collect { approved ->
                        attempt = 0
                        val dedupedApproved = approved.distinctBy { it.id }
                            .distinctBy { "${it.name.trim().lowercase()}::${it.city.trim().lowercase()}" }
                        val newIds = dedupedApproved.map { it.id }.toSet()
                        val newNameCityKeys = dedupedApproved.map {
                            "${it.name.trim().lowercase()}::${it.city.trim().lowercase()}"
                        }.toSet()
                        val removedIds = syncedSharedPartnerIds - newIds
                        syncedSharedPartnerIds = newIds
                        uiState.update { state ->
                            val keep = state.garages.filterNot { g ->
                                g.id in newIds ||
                                    g.id in removedIds ||
                                    "${g.name.trim().lowercase()}::${g.city.trim().lowercase()}" in newNameCityKeys
                            }
                            state.copy(
                                garages = dedupedApproved + keep,
                                syncedCloudPartnersCount = dedupedApproved.size,
                                partnersSyncError = null
                            )
                        }
                    }
                if (failedErr == null) break
                attempt++
                kotlinx.coroutines.delay(2500L * attempt)
            }
        }

        scope.launch {
            sharedRepo.observeApprovedClubMerch()
                .catch { e -> handleSharedStreamError("shared_clubMerch", e) }
                .collect { approved ->
                    val newIds = approved.map { it.id }.toSet()
                    val removedIds = syncedSharedMerchIds - newIds
                    syncedSharedMerchIds = newIds
                    if (approved.isNotEmpty() || removedIds.isNotEmpty()) {
                        uiState.update { state ->
                            val keep = state.clubMerch.filterNot { it.id in newIds || it.id in removedIds }
                            state.copy(clubMerch = approved + keep)
                        }
                    }
                }
        }

        // 15. Shared Public Rider Profiles (Real multi-user rider discovery)
        scope.launch {
            sharedRepo.observePublicProfiles()
                .catch { e -> handleSharedStreamError("public_profiles", e) }
                .collect { publicRiders ->
                    val others = publicRiders.filter { it.id != uid }
                    if (others.isNotEmpty()) {
                        uiState.update { state ->
                            val existingById = state.riders.associateBy { it.id }
                            val mergedPublic = others.map { pr ->
                                val prev = existingById[pr.id]
                                pr.copy(
                                    isFollowed = prev?.isFollowed ?: pr.isFollowed,
                                    followersCount = maxOf(pr.followersCount, prev?.followersCount ?: 0)
                                )
                            }
                            val publicIds = mergedPublic.map { it.id }.toSet()
                            val keep = state.riders.filterNot { it.id in publicIds }
                            state.copy(riders = keep + mergedPublic)
                        }
                    }
                }
        }

        // 16. Shared Multi-User Direct Messages (/chatRooms where participantIds contains uid)
        scope.launch {
            sharedRepo.observeMyDmRooms(uid)
                .catch { e -> handleSharedStreamError("shared_dm_rooms", e) }
                .collect { rooms ->
                    val dmRooms = rooms.filter { it.roomType == "DM" }
                    if (dmRooms.isNotEmpty()) {
                        uiState.update { state ->
                            var threads = state.directMessageThreads
                            dmRooms.forEach { room ->
                                val peerId = room.participantIds.firstOrNull { it != uid } ?: room.targetId
                                if (peerId.isNotBlank() && peerId != uid) {
                                    val existing = threads.find { it.participantId == peerId }
                                    val mergedMsgs = ((existing?.messages.orEmpty()) + room.messages)
                                        .distinctBy { it.id }
                                    val updatedThread = DirectMessageThread(
                                        id = room.id,
                                        participantId = peerId,
                                        messages = mergedMsgs,
                                        unreadCount = existing?.unreadCount ?: 0
                                    )
                                    threads = listOf(updatedThread) + threads.filterNot { it.participantId == peerId }
                                }
                            }
                            state.copy(directMessageThreads = threads)
                        }
                    }
                }
        }

        // 17. Shared Multi-User Group Chats
        scope.launch {
            sharedRepo.observeCommunityChatRooms("GROUP")
                .catch { e -> handleSharedStreamError("shared_group_chats", e) }
                .collect { rooms ->
                    if (rooms.isNotEmpty()) {
                        uiState.update { state ->
                            val nextMap = state.groupChats.toMutableMap()
                            rooms.forEach { room ->
                                val key = room.targetId.ifBlank { room.id.removePrefix("group_") }
                                val merged = (nextMap[key].orEmpty() + room.messages).distinctBy { it.id }
                                nextMap[key] = merged
                            }
                            state.copy(groupChats = nextMap)
                        }
                    }
                }
        }

        // 18. Shared Multi-User Ride Chats
        scope.launch {
            sharedRepo.observeCommunityChatRooms("RIDE")
                .catch { e -> handleSharedStreamError("shared_ride_chats", e) }
                .collect { rooms ->
                    if (rooms.isNotEmpty()) {
                        uiState.update { state ->
                            val nextMap = state.rideChats.toMutableMap()
                            rooms.forEach { room ->
                                val key = room.targetId.ifBlank { room.id.removePrefix("ride_") }
                                val merged = (nextMap[key].orEmpty() + room.messages).distinctBy { it.id }
                                nextMap[key] = merged
                            }
                            state.copy(rideChats = nextMap)
                        }
                    }
                }
        }

        // 19. Shared Partner Bookings & Orders (Owner Inbox)
        scope.launch {
            sharedRepo.observeIncomingPartnerBookings(uid)
                .catch { e -> handleSharedStreamError("incoming_partner_bookings", e) }
                .collect { incoming ->
                    uiState.update { it.copy(incomingPartnerBookings = incoming) }
                }
        }

        // 20. Shared Partner Bookings & Orders (Customer Status Updates)
        scope.launch {
            sharedRepo.observeCustomerPartnerBookings(uid)
                .catch { e -> handleSharedStreamError("customer_partner_bookings", e) }
                .collect { mine ->
                    uiState.update { it.copy(mySharedPartnerBookings = mine) }
                }
        }

        // 21. Centralized API Keys Vault & Usage Telemetry Reporter (/apiKeys & /apiUsageLogs)
        val isSuperAdmin = AdminBackendContract.isSuperAdminEmail(authEmail)
        uiState.update { it.copy(isSuperAdmin = isSuperAdmin) }
        ApiKeyVaultManager.registerUsageReporter { log ->
            scope.launch(Dispatchers.IO) {
                sharedRepo.recordApiUsageLog(log)
            }
        }
        scope.launch {
            sharedRepo.observeActiveClientApiKeys()
                .catch { e -> handleSharedStreamError("active_client_api_keys", e) }
                .collect { activeClientKeys ->
                    ApiKeyVaultManager.updateSyncedClientKeys(activeClientKeys)
                }
        }

        // 22. Super Admin API Keys Vault & Usage Analytics Streams
        if (isSuperAdmin) {
            scope.launch {
                sharedRepo.observeAllApiKeysForAdmin()
                    .catch { e -> handleSharedStreamError("admin_api_keys", e) }
                    .collect { allKeys ->
                        uiState.update { it.copy(adminApiKeys = allKeys) }
                        ApiKeyVaultManager.updateSyncedClientKeys(
                            allKeys.filter { it.enabled && it.scope == "CLIENT_APP" }
                        )
                    }
            }
            scope.launch {
                sharedRepo.observeAllApiUsageLogsForAdmin(300L)
                    .catch { e -> handleSharedStreamError("admin_api_usage_logs", e) }
                    .collect { logs ->
                        uiState.update { it.copy(adminApiUsageLogs = logs) }
                    }
            }
            // Auto-seed all Add Gear & Add Mod panel options into Firestore /catalogs
            // and verified Bengaluru Rynox Exclusive Stores into /partners if missing (zero duplicates)
            scope.launch(Dispatchers.IO) {
                sharedRepo.seedGearTaxonomyIfMissing(GearCatalog.defaultTaxonomy())
                sharedRepo.seedAccessoryTaxonomyIfMissing(AccessoryCatalog.defaultTaxonomy())
                sharedRepo.seedVerifiedPartnersIfMissing(
                    partners = RynoxStoresCatalog.bengaluruStores,
                    auditTag = "rynox_blr_exclusive_stores"
                )
                sharedRepo.backfillAllUsersPostsToSharedFeedIfAdmin()
                sharedRepo.approvePendingShowcasePostsIfAdmin()
                sharedRepo.syncApprovedEventsToSharedPostsIfAdmin()
            }
        }

        // 23. Shared Riding Gear Master Taxonomy (/catalogs/gear_taxonomy — live for all riders & Admin)
        scope.launch {
            sharedRepo.observeActiveGearTaxonomy()
                .catch { e -> handleSharedStreamError("gear_taxonomy", e) }
                .collect { cloudTaxonomy ->
                    if (cloudTaxonomy != null) {
                        uiState.update {
                            it.copy(
                                gearTaxonomy = cloudTaxonomy,
                                isGearTaxonomySynced = true
                            )
                        }
                    }
                }
        }

        // 24. Shared Mods & Accessories Master Taxonomy (/catalogs/accessory_taxonomy — live for all riders & Admin)
        scope.launch {
            sharedRepo.observeActiveAccessoryTaxonomy()
                .catch { e -> handleSharedStreamError("accessory_taxonomy", e) }
                .collect { cloudTaxonomy ->
                    if (cloudTaxonomy != null) {
                        uiState.update {
                            it.copy(
                                accessoryTaxonomy = cloudTaxonomy,
                                isAccessoryTaxonomySynced = true
                            )
                        }
                    }
                }
        }
    }

    fun startLiveRidePackObserver(rideId: String) {
        livePackJob?.cancel()
        livePackJob = parentScope.launch {
            sharedRepo.observeLiveRidePack(rideId)
                .catch { e -> handleSharedStreamError("live_pack_$rideId", e) }
                .collect { members ->
                    uiState.update { it.copy(livePackLocations = members) }
                }
        }
    }

    fun stopLiveRidePackObserver() {
        livePackJob?.cancel()
        livePackJob = null
        uiState.update { it.copy(livePackLocations = emptyList()) }
    }

    suspend fun stopListeners() {
        ApiKeyVaultManager.clearSession()
        livePackJob?.cancelAndJoin()
        livePackJob = null
        syncJob?.cancelAndJoin()
        syncJob = null
        backfilledSharedPostIds.clear()
        ensuredApprovedEventPostIds.clear()
        syncedApprovedEvents = emptyList()
        myPrivatePostsCache = emptyList()
        hasSharedPostsSnapshot = false
        hasCleanedLegacyMockProfile = false
    }

    private fun handleStreamError(streamName: String, err: Throwable) {
        if (err is CancellationException) return
        Log.e(TAG, "Cloud sync stream '$streamName' error: ${err.message}", err)
        uiState.update {
            it.copy(
                cloudSyncStatus = CloudSyncStatus.ERROR,
                cloudSyncError = err.localizedMessage ?: "Cloud sync interrupted"
            )
        }
    }

    private fun handleSharedStreamError(streamName: String, err: Throwable) {
        if (err is CancellationException) return
        Log.w(TAG, "Shared community stream '$streamName' warning: ${err.message}", err)
    }

    private fun markSynced() {
        uiState.update {
            if (it.cloudSyncStatus == CloudSyncStatus.SYNCED) it
            else it.copy(cloudSyncStatus = CloudSyncStatus.SYNCED, cloudSyncError = null)
        }
    }

    private fun applyCloudProfile(profile: CloudUserProfile) {
        AppLocalization.saveLanguage(appContext, profile.language)
        val preset = RideCircleThemePreset.entries.firstOrNull { it.id == profile.themePresetId }
            ?: RideCircleThemePreset.DAYLIGHT_TRAIL
        val initials = profile.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "RC" }

        val rawBio = if (profile.hasBioField) profile.bio else ""
        val sanitizedBio = if (MockData.isLegacyMockBio(rawBio)) "" else rawBio
        val rawSocials = if (profile.hasSocialLinksField) profile.socialLinks else emptyMap()
        val sanitizedSocials = MockData.stripLegacyMockSocialLinks(rawSocials)
        val sanitizedEmergency = if (MockData.isLegacyMockEmergencyContact(profile.emergencyContact)) "" else profile.emergencyContact
        val hadLegacyMockProfileFields =
            MockData.isLegacyMockBio(rawBio) ||
                sanitizedSocials.size != rawSocials.size ||
                MockData.isLegacyMockEmergencyContact(profile.emergencyContact)

        uiState.update { state ->
            val updatedRiders = state.riders.map { r ->
                when {
                    r.id == uid -> r.copy(
                        name = profile.displayName.ifBlank { r.name },
                        avatarInitials = initials,
                        avatarUrl = profile.photoUrl.ifBlank { r.avatarUrl },
                        city = profile.city.ifBlank { r.city },
                        bio = sanitizedBio,
                        riderStyle = profile.riderStyle.ifBlank { r.riderStyle },
                        bloodGroup = profile.bloodGroup.ifBlank { r.bloodGroup },
                        emergencyContact = sanitizedEmergency,
                        hideLiveLocation = profile.hideLiveLocation,
                        privateGarage = profile.privateGarage,
                        socialLinks = sanitizedSocials,
                        showSocialLinks = profile.showSocialLinks
                    )
                    r.id in profile.followedRiderIds -> r.copy(isFollowed = true)
                    else -> r
                }
            }
            val updatedGroups = if (profile.joinedGroupIds.isEmpty()) state.groups else {
                state.groups.map { g ->
                    if (g.id in profile.joinedGroupIds && uid !in g.memberIds) {
                        g.copy(memberIds = g.memberIds + uid)
                    } else g
                }
            }
            val savedPostSet = profile.savedPostIds.toSet()
            val likedPostSet = profile.likedPostIds.toSet()
            val savedListingSet = profile.savedListingIds.toSet()
            val mergedState = state.copy(
                hasCompletedOnboarding = profile.hasCompletedOnboarding || state.hasCompletedOnboarding,
                riders = updatedRiders,
                groups = updatedGroups,
                posts = state.posts.map { p ->
                    p.copy(
                        isSaved = p.isSaved || p.id in savedPostSet,
                        isLiked = p.isLiked || p.id in likedPostSet
                    )
                },
                listings = state.listings.map { l ->
                    l.copy(isSaved = l.isSaved || l.id in savedListingSet)
                },
                savedStoreIds = if (profile.savedStoreIds.isNotEmpty()) profile.savedStoreIds.toSet() else state.savedStoreIds,
                iceProfile = state.iceProfile.copy(
                    bloodGroup = profile.bloodGroup.ifBlank { state.iceProfile.bloodGroup },
                    allergies = profile.allergies.ifBlank { state.iceProfile.allergies },
                    medicalNotes = profile.medicalNotes.ifBlank { state.iceProfile.medicalNotes },
                    crashDetectionEnabled = profile.crashDetectionEnabled,
                    contacts = profile.iceContacts.ifEmpty { state.iceProfile.contacts }
                ),
                settings = state.settings.copy(
                    language = profile.language,
                    themePreset = preset,
                    pushRides = profile.pushRides,
                    pushGroupChat = profile.pushGroupChat,
                    pushReminders = profile.pushReminders,
                    pushMarketplace = profile.pushMarketplace,
                    hideLiveLocation = profile.hideLiveLocation,
                    privateGarage = profile.privateGarage,
                    showSocialLinks = profile.showSocialLinks,
                    showDemoData = profile.showDemoData,
                    blockedUserIds = profile.blockedUserIds
                ),
                accountStatus = profile.accountStatus,
                moderationNote = profile.moderationNote
            )
            val cleanedState = if (!profile.showDemoData) {
                LocalDataPurgeManager.setLocalMockDataPurged(appContext, true)
                LocalDataPurgeManager.stripAllMockData(mergedState, currentPreservedCloudIds())
            } else {
                mergedState
            }
            RiderStatsCalculator.applyToCurrentUser(cleanedState)
        }
        if (hadLegacyMockProfileFields && !hasCleanedLegacyMockProfile) {
            hasCleanedLegacyMockProfile = true
            persistProfile()
        }
        syncBackgroundReminders()
    }

    fun persistProfile() {
        val state = uiState.value
        val me = state.currentUser
        AppLocalization.saveLanguage(appContext, state.settings.language)
        val profile = CloudUserProfile(
            userId = uid,
            displayName = me.name,
            email = state.authEmail,
            photoUrl = me.avatarUrl,
            city = me.city,
            bio = me.bio,
            riderStyle = me.riderStyle,
            bloodGroup = state.iceProfile.bloodGroup.ifBlank { me.bloodGroup },
            emergencyContact = me.emergencyContact,
            allergies = state.iceProfile.allergies,
            medicalNotes = state.iceProfile.medicalNotes,
            crashDetectionEnabled = state.iceProfile.crashDetectionEnabled,
            iceContacts = state.iceProfile.contacts,
            hideLiveLocation = state.settings.hideLiveLocation,
            privateGarage = state.settings.privateGarage,
            hasCompletedOnboarding = state.hasCompletedOnboarding,
            language = state.settings.language,
            themePresetId = state.settings.themePreset.id,
            pushRides = state.settings.pushRides,
            pushGroupChat = state.settings.pushGroupChat,
            pushReminders = state.settings.pushReminders,
            pushMarketplace = state.settings.pushMarketplace,
            blockedUserIds = state.settings.blockedUserIds,
            followedRiderIds = state.riders.filter { it.isFollowed }.map { it.id },
            joinedGroupIds = state.groups.filter { uid in it.memberIds }.map { it.id },
            savedStoreIds = state.savedStoreIds.toList(),
            savedPostIds = state.posts.filter { it.isSaved }.map { it.id },
            savedListingIds = state.listings.filter { it.isSaved }.map { it.id },
            likedPostIds = state.posts.filter { it.isLiked }.map { it.id },
            socialLinks = SocialLinkUtils.sanitizeLinksMap(me.socialLinks),
            showSocialLinks = state.settings.showSocialLinks,
            showDemoData = state.settings.showDemoData
        )
        launchWrite { repo.saveProfile(profile) }
        val realStats = RiderStatsCalculator.computeForUser(state, uid, excludeMockData = true)
        launchSharedWrite {
            sharedRepo.publishPublicProfile(
                me.copy(
                    bio = if (MockData.isLegacyMockBio(me.bio)) "" else me.bio,
                    vehicleSummary = realStats.vehicleSummary,
                    totalKm = realStats.totalKm,
                    ridesCount = realStats.ridesCount,
                    privateGarage = state.settings.privateGarage,
                    showSocialLinks = state.settings.showSocialLinks
                )
            )
        }
        syncBackgroundReminders()
    }

    fun syncBackgroundReminders() {
        val state = uiState.value
        ReminderScheduler.syncRemindersAndSchedule(
            context = appContext,
            reminders = state.reminderBanners,
            enabled = state.settings.pushReminders
        )
    }

    fun persistVehicle(vehicle: Vehicle) = launchWrite { repo.saveVehicle(vehicle) }
    fun persistGear(item: GearItem) = launchWrite { repo.saveGear(item) }
    fun deleteGear(gearId: String) = launchWrite { repo.deleteGear(gearId) }
    fun persistDocument(docItem: VehicleDocument) = launchWrite { repo.saveDocument(docItem) }
    fun deleteDocument(docId: String) = launchWrite { repo.deleteDocument(docId) }
    fun persistBicycleLog(log: BicycleCareLog) = launchWrite { repo.saveBicycleLog(log) }
    fun persistPost(post: FeedPost) = launchWrite { repo.savePost(post) }
    fun deletePost(postId: String) {
        val sanitizedId = AdminBackendContract.sanitizeDocId(postId, "post")
        backfilledSharedPostIds.add(sanitizedId)
        myPrivatePostsCache = myPrivatePostsCache.filterNot { it.id == postId }
        launchWrite { repo.deletePost(postId) }
        launchSharedWrite { sharedRepo.deleteSharedPost(postId) }
    }
    fun persistTravelogue(travelogue: Travelogue) = launchWrite { repo.saveTravelogue(travelogue) }
    fun persistRide(ride: Ride) = launchWrite { repo.saveRide(ride) }
    fun persistReview(garageId: String, review: GarageReview) = launchWrite { repo.saveReview(garageId, review) }
    fun persistChat(chat: CloudChatRecord) = launchWrite { repo.saveChat(chat) }
    fun persistBooking(booking: ServiceBooking) = launchWrite { repo.saveBooking(booking) }
    fun persistOrder(order: StoreOrder) = launchWrite { repo.saveOrder(order) }

    // Shared Community & Moderation Queue Submissions
    fun submitSharedGroup(group: Group) = launchSharedWrite { sharedRepo.submitGroupForModeration(group) }
    fun submitSharedRide(ride: Ride) = launchSharedWrite { sharedRepo.submitRideForModeration(ride) }
    fun submitSharedEvent(event: RideEvent) = launchSharedWrite { sharedRepo.submitEventForModeration(event) }
    fun submitSharedPost(post: FeedPost, initialStatusOverride: String? = null) {
        val hideShowcase = uiState.value.settings.privateGarage &&
            SharedCommunityMappers.isAutoApprovedShowcasePost(post)
        launchSharedWrite {
            sharedRepo.submitPostToSharedFeed(
                post = post,
                hideShowcasePost = hideShowcase,
                initialStatusOverride = initialStatusOverride
            )
        }
    }
    fun syncOwnShowcasePostsVisibility(isPublic: Boolean) {
        val ownPosts = (myPrivatePostsCache + uiState.value.posts.filter { it.userId == uid })
            .distinctBy { it.id }
        parentScope.launch(Dispatchers.IO) {
            sharedRepo.syncOwnShowcasePostsVisibility(
                isPublic = isPublic,
                ownPrivatePosts = ownPosts
            ).onFailure { err ->
                handleSharedStreamError("showcase_visibility", err)
            }
        }
    }
    fun updateSharedPostCaption(post: FeedPost) = launchSharedWrite { sharedRepo.updateSharedPostCaption(post) }
    fun submitSharedTravelogue(travelogue: Travelogue) = launchSharedWrite { sharedRepo.submitTravelogueForModeration(travelogue) }
    fun submitSharedListing(listing: MarketplaceListing) = launchSharedWrite { sharedRepo.submitListingForModeration(listing) }
    fun submitSharedPartner(partner: GaragePlace) = launchSharedWrite { sharedRepo.submitPartnerForModeration(partner) }
    fun submitSharedClubMerch(merch: ClubMerchItem) = launchSharedWrite { sharedRepo.submitClubMerchForModeration(merch) }
    fun submitModerationReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ) = launchSharedWrite {
        sharedRepo.submitModerationReport(targetType, targetId, reason, details)
    }

    // ---- Real-Time Multi-User Chats, Pack GPS, Partner Sync & Interactions ----
    fun sendSharedDm(participantId: String, participantName: String, messages: List<ChatMessage>) {
        val sortedPair = listOf(uid, participantId).sorted()
        val roomId = "dm_${sortedPair[0].take(16)}_${sortedPair[1].take(16)}"
        val room = SharedChatRoomData(
            id = roomId,
            roomType = "DM",
            targetId = participantId,
            title = participantName.ifBlank { "Direct Message" },
            participantIds = sortedPair.distinct(),
            messages = messages.takeLast(120)
        )
        launchSharedWrite { sharedRepo.saveSharedChatRoom(room) }
    }

    fun sendSharedGroupMessage(groupId: String, groupName: String, messages: List<ChatMessage>) {
        val room = SharedChatRoomData(
            id = "group_$groupId",
            roomType = "GROUP",
            targetId = groupId,
            title = groupName.ifBlank { "Group Chat" },
            participantIds = listOf(uid),
            messages = messages.takeLast(120)
        )
        launchSharedWrite { sharedRepo.saveSharedChatRoom(room) }
    }

    fun sendSharedRideMessage(rideId: String, rideTitle: String, messages: List<ChatMessage>) {
        val room = SharedChatRoomData(
            id = "ride_$rideId",
            roomType = "RIDE",
            targetId = rideId,
            title = rideTitle.ifBlank { "Ride Chat" },
            participantIds = listOf(uid),
            messages = messages.takeLast(120)
        )
        launchSharedWrite { sharedRepo.saveSharedChatRoom(room) }
    }

    fun broadcastLiveRideLocation(loc: LivePackMemberLocation) = launchSharedWrite {
        sharedRepo.broadcastLiveRideLocation(loc)
    }

    fun clearLiveRideLocation(rideId: String) = launchSharedWrite {
        sharedRepo.clearLiveRideLocation(rideId)
    }

    fun updateOwnedPartner(partner: GaragePlace) = launchSharedWrite {
        sharedRepo.updateOwnedPartner(partner)
    }

    fun submitSharedPartnerBooking(booking: SharedPartnerBooking) = launchSharedWrite {
        sharedRepo.createSharedPartnerBooking(booking)
    }

    fun updateSharedPartnerBookingStatus(bookingId: String, status: String) = launchSharedWrite {
        sharedRepo.updateSharedPartnerBookingStatus(bookingId, status)
    }

    fun syncSharedPostInteraction(post: FeedPost) = launchSharedWrite {
        sharedRepo.syncSharedPostInteraction(post)
    }

    fun syncSharedRideRsvp(ride: Ride) = launchSharedWrite {
        sharedRepo.syncSharedRideRsvp(ride)
    }

    fun syncSharedEventRsvp(event: RideEvent) = launchSharedWrite {
        sharedRepo.syncSharedEventRsvp(event)
    }

    fun syncSharedGroupMembership(group: Group) = launchSharedWrite {
        sharedRepo.syncSharedGroupMembership(group)
    }

    fun saveAdminApiKey(
        config: ApiKeyConfig,
        isNew: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) {
        parentScope.launch {
            val res = sharedRepo.saveApiKeyConfig(config, isNew)
            onResult(res)
        }
    }

    fun deleteAdminApiKey(
        keyId: String,
        serviceName: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        parentScope.launch {
            val res = sharedRepo.deleteApiKeyConfig(keyId, serviceName)
            onResult(res)
        }
    }

    fun pruneAdminUsageLogs(
        logIds: List<String>,
        onResult: (Result<Unit>) -> Unit
    ) {
        parentScope.launch {
            val res = sharedRepo.clearUsageLogsForAdmin(logIds)
            onResult(res)
        }
    }

    fun publishVerifiedPartners(
        partners: List<GaragePlace>,
        auditTargetId: String = "verified_partners_${partners.size}",
        auditSummary: String = "Published ${partners.size} verified partners to /partners",
        onResult: (Result<Int>) -> Unit
    ) {
        parentScope.launch {
            val res = kotlinx.coroutines.withContext(Dispatchers.IO) {
                sharedRepo.publishVerifiedPartnersBatch(
                    partners = partners,
                    auditTargetId = auditTargetId,
                    auditSummary = auditSummary
                )
            }
            onResult(res)
        }
    }

    fun saveAdminGearTaxonomy(
        taxonomy: GearTaxonomyCatalog,
        auditSummary: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        parentScope.launch {
            val res = kotlinx.coroutines.withContext(Dispatchers.IO) {
                sharedRepo.saveGearTaxonomy(taxonomy, auditSummary)
            }
            onResult(res)
        }
    }

    fun saveAdminAccessoryTaxonomy(
        taxonomy: AccessoryTaxonomyCatalog,
        auditSummary: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        parentScope.launch {
            val res = kotlinx.coroutines.withContext(Dispatchers.IO) {
                sharedRepo.saveAccessoryTaxonomy(taxonomy, auditSummary)
            }
            onResult(res)
        }
    }

    fun refreshApprovedPartnersNow() {
        uiState.update { it.copy(isRefreshingPartners = true, partnersSyncError = null) }
        parentScope.launch {
            val res = kotlinx.coroutines.withContext(Dispatchers.IO) {
                sharedRepo.fetchApprovedPartnersOnce()
            }
            res.onSuccess { approved ->
                val newIds = approved.map { it.id }.toSet()
                val removedIds = syncedSharedPartnerIds - newIds
                syncedSharedPartnerIds = newIds
                uiState.update { state ->
                    val keep = state.garages.filterNot { it.id in newIds || it.id in removedIds }
                    state.copy(
                        garages = approved + keep,
                        syncedCloudPartnersCount = approved.size,
                        isRefreshingPartners = false,
                        partnersSyncError = null
                    )
                }
                onToast(
                    if (approved.isEmpty()) "Synced Firestore /partners: 0 approved stores found"
                    else "Synced ${approved.size} approved store${if (approved.size == 1) "" else "s"} from Firestore!"
                )
            }.onFailure { err ->
                uiState.update {
                    it.copy(
                        isRefreshingPartners = false,
                        partnersSyncError = err.localizedMessage ?: "Failed to sync stores from Firestore"
                    )
                }
                onToast("Store sync failed: ${err.localizedMessage ?: "Check connection"}")
            }
        }
    }

    suspend fun deleteAccountAndCloudData(): Result<Unit> {
        stopListeners()
        return repo.deleteAllUserDataAndAccount()
    }

    private fun launchSharedWrite(block: suspend () -> Result<Unit>) {
        parentScope.launch {
            block().onFailure { err ->
                Log.w(TAG, "Shared community write failed: ${err.message}", err)
            }
        }
    }

    fun uploadAndBackupPhoto(
        sourceUri: Uri,
        entityType: String,
        entityId: String,
        onCompleted: (String) -> Unit
    ) {
        parentScope.launch {
            val preparedRes = MediaStorageManager.prepareAndSavePhoto(appContext, sourceUri)
            preparedRes.onSuccess { prepared ->
                // Return durable local URI immediately so UI shows the photo with zero lag
                onCompleted(prepared.mediaUri)
                // Upload compressed backup to Firestore for cross-device restore
                val cloudRes = repo.saveMediaBackup(entityType, entityId, prepared)
                cloudRes.onSuccess {
                    markSynced()
                    onToast("Photo saved & backed up to cloud!")
                }.onFailure { err ->
                    Log.e(TAG, "Cloud photo backup failed: ${err.message}", err)
                    onToast("Photo saved on device (cloud backup pending)")
                }
            }.onFailure { err ->
                onToast("Could not load photo: ${err.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun syncAllToCloud() {
        val state = uiState.value
        uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING, cloudSyncError = null) }
        parentScope.launch {
            persistProfile()
            state.vehicles.filter { it.ownerId == uid }.forEach { repo.saveVehicle(it) }
            state.gear.filter { it.ownerId == uid }.forEach { repo.saveGear(it) }
            state.vehicleDocuments.forEach { repo.saveDocument(it) }
            state.bicycleCareLogs.forEach { repo.saveBicycleLog(it) }
            state.posts.filter { it.userId == uid }.forEach { post ->
                repo.savePost(post)
                val skipHiddenShowcase = state.settings.privateGarage &&
                    SharedCommunityMappers.isAutoApprovedShowcasePost(post)
                if (post.id !in LocalDataPurgeManager.mockPostIds && !skipHiddenShowcase) {
                    sharedRepo.submitPostToSharedFeedIfMissing(post)
                }
            }
            state.travelogues.filter { it.userId == uid }.forEach { repo.saveTravelogue(it) }
            state.serviceBookings.forEach { repo.saveBooking(it) }
            state.storeOrders.forEach { repo.saveOrder(it) }
            markSynced()
            onToast("All garage, gear, posts & settings synced to cloud!")
        }
    }

    private fun launchWrite(block: suspend () -> Result<Unit>) {
        parentScope.launch {
            uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING) }
            block().onSuccess {
                markSynced()
            }.onFailure { err ->
                Log.e(TAG, "Firestore write failed: ${err.message}", err)
                uiState.update {
                    it.copy(
                        cloudSyncStatus = CloudSyncStatus.ERROR,
                        cloudSyncError = err.localizedMessage ?: "Sync error"
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "CloudSyncCoordinator"

        /**
         * Merges incoming feed posts into existing feed state without losing user engagement
         * (`isLiked` / `isSaved`) or community interaction counts, and sorts strictly newest-first
         * across all riders so older personal posts never bury newer posts from other riders.
         */
        fun mergeAndSortFeedPosts(
            existing: List<FeedPost>,
            incoming: List<FeedPost>,
            removedIds: Set<String> = emptySet(),
            preserveExistingEngagement: Boolean = false,
            preserveSharedSocialCounts: Boolean = false
        ): List<FeedPost> {
            val existingById = existing.associateBy { it.id }
            val merged = LinkedHashMap<String, FeedPost>()

            for (post in incoming) {
                if (post.id in removedIds) continue
                val prev = existingById[post.id]
                val combined = if (prev != null) {
                    val mergedComments = if (preserveSharedSocialCounts) {
                        (prev.comments + post.comments).distinctBy { it.id }
                    } else {
                        post.comments
                    }
                    post.copy(
                        isLiked = if (preserveExistingEngagement) (prev.isLiked || post.isLiked) else post.isLiked,
                        isSaved = if (preserveExistingEngagement) (prev.isSaved || post.isSaved) else post.isSaved,
                        likesCount = if (preserveSharedSocialCounts) maxOf(prev.likesCount, post.likesCount) else post.likesCount,
                        comments = mergedComments,
                        updatedAtMillis = maxOf(prev.updatedAtMillis, post.updatedAtMillis)
                    )
                } else {
                    post
                }
                merged[combined.id] = combined
            }

            for (post in existing) {
                if (post.id in removedIds || post.id in merged) continue
                merged[post.id] = post
            }

            return merged.values.sortedWith(
                compareByDescending<FeedPost> { it.updatedAtMillis > 0L }
                    .thenByDescending { it.updatedAtMillis }
            )
        }

        /**
         * Ensures every approved/published [RideEvent] has a visible post in the feed
         * without creating duplicates when a real `/posts` document already links to the event.
         */
        fun reconcileApprovedEventPosts(
            posts: List<FeedPost>,
            approvedEvents: List<RideEvent>,
            removedEventIds: Set<String> = emptySet()
        ): List<FeedPost> {
            val removedSynthesizedIds = removedEventIds
                .map { SharedCommunityMappers.eventPostDocId(it) }
                .toSet()
            val working = posts
                .filterNot { it.id in removedSynthesizedIds }
                .toMutableList()

            val additions = mutableListOf<FeedPost>()
            for (event in approvedEvents) {
                val targetRoute = "event_detail/${event.id}"
                val canonicalId = SharedCommunityMappers.eventPostDocId(event.id)
                val existingIdx = working.indexOfFirst { p ->
                    p.linkedRoute.equals(targetRoute, ignoreCase = true) ||
                        p.id.equals(canonicalId, ignoreCase = true)
                }
                val bestEventPhoto = event.galleryPhotos.firstOrNull().orEmpty()
                if (existingIdx >= 0) {
                    val existing = working[existingIdx]
                    val shouldRefreshImage = bestEventPhoto.isNotBlank() &&
                        !bestEventPhoto.startsWith("rc://") &&
                        (existing.imageUrl.isBlank() || existing.imageUrl.startsWith("rc://"))
                    if (shouldRefreshImage || existing.updatedAtMillis < event.updatedAtMillis) {
                        working[existingIdx] = existing.copy(
                            imageUrl = if (shouldRefreshImage) bestEventPhoto else existing.imageUrl,
                            updatedAtMillis = maxOf(existing.updatedAtMillis, event.updatedAtMillis)
                        )
                    }
                } else {
                    additions += SharedCommunityMappers.buildFeedPostForEvent(event)
                }
            }

            return if (additions.isEmpty() && removedSynthesizedIds.isEmpty()) {
                working.sortedWith(
                    compareByDescending<FeedPost> { it.updatedAtMillis > 0L }
                        .thenByDescending { it.updatedAtMillis }
                )
            } else {
                mergeAndSortFeedPosts(
                    existing = working,
                    incoming = additions,
                    preserveExistingEngagement = true
                )
            }
        }
    }
}
