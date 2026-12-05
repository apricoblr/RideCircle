package com.example.store

import android.content.Context
import com.example.data.ExtendedMockData
import com.example.data.MockData
import com.example.firebase.MediaStorageManager
import com.example.hardware.ReminderScheduler

/**
 * Central manager responsible for purging all in-memory mock/sample data and locally cached
 * data (SharedPreferences snapshots, local media cache, temp cache) once the Super Admin
 * publishes verified catalog data to Firestore from Admin Vault, or when demo data is disabled.
 */
object LocalDataPurgeManager {
    private const val PREFS_NAME = "ridecircle_local_data_prefs"
    private const val KEY_MOCK_DATA_PURGED = "mock_data_purged"

    val mockRiderIds: Set<String> by lazy {
        MockData.riders.map { it.id }.toSet() - MockData.CURRENT_USER_ID
    }
    val mockPostIds: Set<String> by lazy { MockData.feedPosts.map { it.id }.toSet() }
    val mockGroupIds: Set<String> by lazy { MockData.groups.map { it.id }.toSet() }
    val mockRideIds: Set<String> by lazy { MockData.rides.map { it.id }.toSet() }
    val mockEventIds: Set<String> by lazy { MockData.events.map { it.id }.toSet() }
    val mockTravIds: Set<String> by lazy { MockData.travelogues.map { it.id }.toSet() }
    val mockListingIds: Set<String> by lazy { MockData.marketplaceListings.map { it.id }.toSet() }
    val mockGarageIds: Set<String> by lazy { MockData.garages.map { it.id }.toSet() }
    val mockMerchIds: Set<String> by lazy { MockData.clubMerch.map { it.id }.toSet() }
    val mockVehicleIds: Set<String> by lazy { MockData.vehicles.map { it.id }.toSet() }
    val mockGearIds: Set<String> by lazy { MockData.gearItems.map { it.id }.toSet() }
    val mockDocIds: Set<String> by lazy { ExtendedMockData.initialDocuments.map { it.id }.toSet() }
    val mockBicycleLogIds: Set<String> by lazy { ExtendedMockData.initialBicycleCareLogs.map { it.id }.toSet() }
    val mockBookingIds: Set<String> by lazy { ExtendedMockData.initialBookings.map { it.id }.toSet() }
    val mockOrderIds: Set<String> by lazy { ExtendedMockData.initialOrders.map { it.id }.toSet() }
    val mockDmThreadIds: Set<String> by lazy { ExtendedMockData.initialDirectMessages.map { it.id }.toSet() }
    val mockGroupChatMsgIds: Set<String> by lazy {
        MockData.initialGroupChats.values.flatten().map { it.id }.toSet()
    }
    val mockRideChatMsgIds: Set<String> by lazy {
        MockData.initialRideChats.values.flatten().map { it.id }.toSet()
    }
    val mockPollIds: Set<String> by lazy { ExtendedMockData.initialGroupPolls.map { it.id }.toSet() }
    val mockInquiryIds: Set<String> by lazy { MockData.partnerInquiries.map { it.id }.toSet() }
    val mockNotificationIds: Set<String> by lazy { MockData.notifications.map { it.id }.toSet() }
    val mockIceContactIds: Set<String> = setOf("ice1", "ice2")
    val mockSavedStoreIds: Set<String> by lazy { setOf("gar1", "gar2") + mockGarageIds }

    fun isLocalMockDataPurged(context: Context?): Boolean {
        val ctx = context?.applicationContext ?: return false
        return runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_MOCK_DATA_PURGED, false)
        }.getOrDefault(false)
    }

    fun setLocalMockDataPurged(context: Context?, purged: Boolean) {
        val ctx = context?.applicationContext ?: return
        runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MOCK_DATA_PURGED, purged)
                .apply()
        }
    }

    data class PreservedCloudIds(
        val groupIds: Set<String> = emptySet(),
        val rideIds: Set<String> = emptySet(),
        val eventIds: Set<String> = emptySet(),
        val postIds: Set<String> = emptySet(),
        val travelogueIds: Set<String> = emptySet(),
        val listingIds: Set<String> = emptySet(),
        val partnerIds: Set<String> = emptySet(),
        val merchIds: Set<String> = emptySet()
    )

    /**
     * Strips every mock/sample dataset from [RideCircleUiState] while preserving:
     * - the signed-in user's own profile in `riders`
     * - all real Firestore-synced collections (including any approved/published partners from
     *   RideCircle Admin even if their doc ID overlaps an old mock ID)
     */
    fun stripAllMockData(
        state: RideCircleUiState,
        preserveIds: PreservedCloudIds = PreservedCloudIds()
    ): RideCircleUiState {
        val cleanedGroupChats = buildMap {
            state.groupChats.forEach { (groupId, msgs) ->
                if (groupId in preserveIds.groupIds || groupId !in mockGroupIds) {
                    val realMsgs = msgs.filterNot { it.id in mockGroupChatMsgIds }
                    if (realMsgs.isNotEmpty()) put(groupId, realMsgs)
                }
            }
        }
        val cleanedRideChats = buildMap {
            state.rideChats.forEach { (rideId, msgs) ->
                if (rideId in preserveIds.rideIds || rideId !in mockRideIds) {
                    val realMsgs = msgs.filterNot { it.id in mockRideChatMsgIds }
                    if (realMsgs.isNotEmpty()) put(rideId, realMsgs)
                }
            }
        }
        val cleanedBadges = state.badges.map { badge ->
            if (badge.id in MockData.badges.map { it.id }) {
                badge.copy(isUnlocked = false, progress = 0, unlockedDate = null)
            } else {
                badge
            }
        }
        val cleanedIceContacts = state.iceProfile.contacts.filterNot { it.id in mockIceContactIds }

        val stripped = state.copy(
            settings = state.settings.copy(showDemoData = false),
            riders = state.riders.filter { it.id == state.currentUserId || it.id !in mockRiderIds },
            groups = state.groups.filter { it.id in preserveIds.groupIds || it.id !in mockGroupIds },
            rides = state.rides.filter { it.id in preserveIds.rideIds || it.id !in mockRideIds },
            events = state.events.filter { it.id in preserveIds.eventIds || it.id !in mockEventIds },
            posts = state.posts.filter { it.id in preserveIds.postIds || it.id !in mockPostIds },
            travelogues = state.travelogues.filter { it.id in preserveIds.travelogueIds || it.id !in mockTravIds },
            vehicles = state.vehicles.filterNot { it.id in mockVehicleIds },
            gear = state.gear.filterNot { it.id in mockGearIds },
            listings = state.listings.filter { it.id in preserveIds.listingIds || it.id !in mockListingIds },
            garages = state.garages.filter { it.id in preserveIds.partnerIds || it.id !in mockGarageIds },
            badges = cleanedBadges,
            leaderboard = state.leaderboard.filter { it.riderId == state.currentUserId || it.riderId !in mockRiderIds },
            notifications = state.notifications.filterNot { it.id in mockNotificationIds },
            groupChats = cleanedGroupChats,
            rideChats = cleanedRideChats,
            clubMerch = state.clubMerch.filter { it.id in preserveIds.merchIds || it.id !in mockMerchIds },
            partnerInquiries = state.partnerInquiries.filterNot { it.id in mockInquiryIds },
            vehicleDocuments = state.vehicleDocuments.filterNot { it.id in mockDocIds },
            bicycleCareLogs = state.bicycleCareLogs.filterNot { it.id in mockBicycleLogIds },
            serviceBookings = state.serviceBookings.filterNot { it.id in mockBookingIds },
            storeOrders = state.storeOrders.filterNot { it.id in mockOrderIds },
            directMessageThreads = state.directMessageThreads.filterNot { it.id in mockDmThreadIds },
            groupPolls = state.groupPolls.filterNot { it.id in mockPollIds },
            savedStoreIds = state.savedStoreIds - (mockSavedStoreIds - preserveIds.partnerIds),
            iceProfile = state.iceProfile.copy(contacts = cleanedIceContacts),
            selectedHomeGroupId = state.selectedHomeGroupId?.takeUnless { it in mockGroupIds && it !in preserveIds.groupIds },
            selectedRidesGroupId = state.selectedRidesGroupId?.takeUnless { it in mockGroupIds && it !in preserveIds.groupIds },
            activeLiveRideId = state.activeLiveRideId?.takeUnless { it in mockRideIds && it !in preserveIds.rideIds },
            cartItems = state.cartItems.filterNot { it.storeId in mockGarageIds && it.storeId !in preserveIds.partnerIds }
        )
        return RiderStatsCalculator.applyToCurrentUser(stripped)
    }

    /**
     * Clears locally persisted reminder snapshots, locally cached media files, and temp cache
     * directories, and persists the purged flag so mock/local sample data never reloads on restart.
     */
    fun clearLocalStoredCaches(context: Context?) {
        val ctx = context?.applicationContext ?: return
        setLocalMockDataPurged(ctx, true)
        runCatching {
            ReminderScheduler.syncRemindersAndSchedule(
                context = ctx,
                reminders = emptyList(),
                enabled = false
            )
        }
        runCatching {
            MediaStorageManager.clearLocalMediaCache(ctx)
        }
        runCatching {
            ctx.cacheDir?.listFiles()?.forEach { child ->
                child.deleteRecursively()
            }
        }
    }
}
