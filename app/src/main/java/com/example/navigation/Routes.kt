package com.example.navigation

import android.net.Uri

object Routes {
    const val ONBOARDING = "onboarding"

    // Bottom Navigation Tabs
    const val HOME = "home"
    const val RIDES = "rides"
    const val GROUPS = "groups"
    const val STORE = "store"
    const val GARAGE = "garage"
    const val PROFILE = "profile"

    // Explore & Discovery
    const val EXPLORE = "explore"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"

    // Posts & Travelogues
    const val CREATE_POST = "create_post"
    const val TRAVELOGUE_READER = "travelogue_reader/{travelogueId}"
    const val TRAVELOGUE_EDITOR = "travelogue_editor?rideId={rideId}"

    // Rides
    const val RIDE_DETAIL = "ride_detail/{rideId}"
    const val CREATE_RIDE = "create_ride"
    const val RIDE_SUMMARY = "ride_summary/{rideId}"
    const val LIVE_RIDE = "live_ride/{rideId}"
    const val RIDE_ALBUM = "ride_album/{rideId}"

    // Groups
    const val GROUP_DETAIL = "group_detail/{groupId}"
    const val GROUP_FORM = "group_form?groupId={groupId}"
    const val CLUB_MERCH = "club_merch"

    // Garage & Gear
    const val VEHICLE_DETAIL = "vehicle_detail/{vehicleId}"
    const val VEHICLE_POST_DETAIL = "vehicle_post_detail/{postId}"
    const val VEHICLE_FORM = "vehicle_form?vehicleId={vehicleId}"
    const val ACCESSORIES = "accessories"
    const val ACCESSORY_DETAIL = "accessory_detail/{vehicleId}/{accessoryId}"
    const val ACCESSORY_POST_DETAIL = "accessory_post_detail/{postId}"
    const val ACCESSORY_FORM = "accessory_form/{vehicleId}?accessoryId={accessoryId}"
    const val GEAR = "gear"
    const val GEAR_DETAIL = "gear_detail/{gearId}"
    const val GEAR_POST_DETAIL = "gear_post_detail/{postId}"
    const val GEAR_FORM = "gear_form?gearId={gearId}"

    // Profile & Settings
    const val RIDER_PROFILE = "rider_profile/{riderId}"
    const val EDIT_PROFILE = "edit_profile"
    const val SETTINGS = "settings"
    const val ADMIN_API_VAULT = "admin_api_vault"

    // Events
    const val EVENTS = "events"
    const val EVENT_DETAIL = "event_detail/{eventId}"
    const val EVENT_CHECKIN = "event_checkin/{eventId}"
    const val CREATE_EVENT = "create_event"

    // Marketplace
    const val MARKETPLACE = "marketplace"
    const val LISTING_DETAIL = "listing_detail/{listingId}"
    const val CREATE_LISTING = "create_listing"

    // Garages & Partner Storefronts Directory
    const val GARAGES_DIRECTORY = "garages_directory"
    const val GARAGE_PROFILE = "garage_profile/{garageId}"
    const val ADD_GARAGE = "add_garage"
    const val BUSINESS_HUB = "business_hub"
    const val PARTNER_MANAGE = "partner_manage/{partnerId}"
    const val PARTNER_FORM = "partner_form?partnerId={partnerId}"

    // Achievements & Leaderboard
    const val ACHIEVEMENTS = "achievements"
    const val LEADERBOARD = "leaderboard"

    // QR Scanner
    const val QR_SCANNER = "qr_scanner?payload={payload}"

    // v2.0.0 Feature Hubs
    const val AI_STUDIO = "ai_studio?tab={tab}&vehicleId={vehicleId}"
    const val SAFETY_ICE = "safety_ice"
    const val GARAGE_ANALYTICS = "garage_analytics"
    const val MY_BOOKINGS_CART = "my_bookings_cart?tab={tab}"
    const val DIRECT_MESSAGES = "direct_messages"
    const val DM_THREAD = "dm_thread/{riderId}"
    const val SAVED_HUB = "saved_hub"

    fun rideDetail(rideId: String) = "ride_detail/$rideId"
    fun rideSummary(rideId: String) = "ride_summary/$rideId"
    fun liveRide(rideId: String) = "live_ride/$rideId"
    fun rideAlbum(rideId: String) = "ride_album/$rideId"
    fun groupDetail(groupId: String) = "group_detail/$groupId"
    fun groupForm(groupId: String? = null) = if (groupId != null) "group_form?groupId=$groupId" else "group_form"
    fun vehicleDetail(vehicleId: String) = "vehicle_detail/$vehicleId"
    fun vehiclePostDetail(postId: String) = "vehicle_post_detail/$postId"
    fun vehicleForm(vehicleId: String? = null) = if (vehicleId != null) "vehicle_form?vehicleId=$vehicleId" else "vehicle_form"
    fun accessoryDetail(vehicleId: String, accessoryId: String) = "accessory_detail/$vehicleId/$accessoryId"
    fun accessoryPostDetail(postId: String) = "accessory_post_detail/$postId"
    fun accessoryForm(vehicleId: String, accessoryId: String? = null) =
        if (accessoryId != null) "accessory_form/$vehicleId?accessoryId=$accessoryId" else "accessory_form/$vehicleId"
    fun addAccessory(vehicleId: String) = accessoryForm(vehicleId)
    fun gearDetail(gearId: String) = "gear_detail/$gearId"
    fun gearPostDetail(postId: String) = "gear_post_detail/$postId"
    fun gearForm(gearId: String? = null) = if (gearId != null) "gear_form?gearId=$gearId" else "gear_form"
    fun travelogueReader(travelogueId: String) = "travelogue_reader/$travelogueId"
    fun travelogueEditor(rideId: String? = null) = if (rideId != null) "travelogue_editor?rideId=$rideId" else "travelogue_editor"
    fun riderProfile(riderId: String) = "rider_profile/$riderId"
    fun eventDetail(eventId: String) = "event_detail/$eventId"
    fun eventCheckIn(eventId: String) = "event_checkin/$eventId"
    fun listingDetail(listingId: String) = "listing_detail/$listingId"
    fun garageProfile(garageId: String) = "garage_profile/$garageId"
    fun partnerManage(partnerId: String) = "partner_manage/$partnerId"
    fun partnerForm(partnerId: String? = null) =
        if (partnerId != null) "partner_form?partnerId=$partnerId" else "partner_form"
    fun qrScanner(payload: String? = null) =
        if (payload.isNullOrBlank()) "qr_scanner" else "qr_scanner?payload=${Uri.encode(payload)}"
    fun aiStudio(tab: Int = 0, vehicleId: String? = null): String {
        val base = "ai_studio?tab=$tab"
        return if (!vehicleId.isNullOrBlank()) "$base&vehicleId=$vehicleId" else base
    }
    fun myBookingsCart(tab: Int = 0) = "my_bookings_cart?tab=$tab"
    fun dmThread(riderId: String) = "dm_thread/$riderId"
}
