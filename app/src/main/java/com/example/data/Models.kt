package com.example.data

import com.example.ui.theme.RideCircleThemePreset

enum class GroupType(val label: String) {
    BIKE("Motorcycle"),
    BICYCLE("Bicycle"),
    MIXED("Mixed")
}

enum class GroupPrivacy(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private")
}

enum class GroupRole(val label: String) {
    ADMIN("Admin"),
    ROAD_CAPTAIN("Road Captain"),
    SWEEPER("Sweeper"),
    MEMBER("Member")
}

enum class RsvpStatus(val label: String) {
    GOING("Going"),
    MAYBE("Maybe"),
    NO("Can't Go")
}

enum class RideDifficulty(val label: String) {
    EASY("Easy"),
    MODERATE("Moderate"),
    CHALLENGING("Challenging"),
    EXTREME("Extreme")
}

enum class RideStatus(val label: String) {
    UPCOMING("Upcoming"),
    PAST("Past")
}

enum class WaypointType(val label: String) {
    FUEL("Fuel"),
    FOOD("Food"),
    REST("Rest"),
    CHECKPOINT("Checkpoint")
}

enum class EventType(val label: String) {
    MEET("Meet"),
    RALLY("Rally"),
    TRACK_DAY("Track Day"),
    SHOW("Show")
}

enum class VehicleType(val label: String) {
    BIKE("Motorcycle"),
    BICYCLE("Bicycle")
}

enum class GearCategory(val label: String) {
    HELMET("Helmet"),
    JACKET("Jacket"),
    GLOVES("Gloves"),
    BOOTS("Boots"),
    LUGGAGE("Luggage"),
    INTERCOM("Intercom"),
    CAMERA("Camera")
}

enum class ListingCategory(val label: String) {
    BIKES("Motorcycles"),
    BICYCLES("Bicycles"),
    GEAR("Gear"),
    SPARES("Spares")
}

enum class ListingStatus(val label: String) {
    ACTIVE("Active"),
    SOLD("Sold"),
    DRAFT("Draft")
}

enum class GarageType(val label: String) {
    SERVICE_CENTER("Service Centre"),
    GEAR_STORE("Gear & Mod Store"),
    SHOWROOM("Vehicle Showroom"),
    CUSTOM_SHOP("Custom Shop"),
    TYRE("Tyre & Alignment"),
    DETAILING("Detailing & PPF"),
    TOWING("24x7 Towing")
}

enum class PartnerRole(val label: String) {
    STORE("Gear & Mod Store"),
    SHOWROOM("Showroom"),
    MECHANIC("Service Mechanic"),
    TOWING("Breakdown Rescue")
}

enum class ProductDomain(val label: String) {
    RIDING_GEAR("Riding Gear"),
    VEHICLE_ACCESSORY("Mods & Accessories"),
    FLUIDS_CARE("Oils, Lubes & Spares")
}

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    PRE_ORDER("Pre-Order"),
    OUT_OF_STOCK("Out of Stock")
}

enum class ServicePackageCategory(val label: String) {
    PERIODIC("Periodic Service"),
    ENGINE_CLUTCH("Engine, Drivetrain & Overhaul"),
    SUSPENSION_BRAKES("Suspension, Fork & Brakes"),
    ACCESSORY_FITMENT("Mod & Electrical Fitment"),
    TYRE_ALIGNMENT("Tyres, Tubeless & Truing"),
    DETAILING_PPF("PPF, Ceramic & Detailing"),
    RECOVERY("Breakdown & Sag Rescue")
}

enum class RatingDimension(val label: String) {
    QUALITY_WORKMANSHIP("Quality & Authenticity"),
    PRICING_TRANSPARENCY("Fair Pricing & Transparency"),
    TIMELINESS_SUPPORT("Support & On-Time Delivery")
}

enum class LeaderboardScope(val label: String) {
    GLOBAL("Global"),
    CITY("City"),
    GROUP("Group")
}

enum class LeaderboardTimeframe(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    ALL_TIME("All Time")
}

enum class NotificationType {
    RIDE, GROUP, COMMENT, REMINDER, MARKETPLACE, EVENT
}

enum class MerchCategory(val label: String) {
    TSHIRT("T-Shirts"),
    CAP("Hats & Caps"),
    KEYCHAIN("Keychains"),
    PATCH("Patches & Decals"),
    JERSEY("Riding Jerseys"),
    ACCESSORY("Accessories")
}

enum class MerchAvailability(val label: String) {
    FOR_SALE("Buy"),
    GIVEAWAY("Giveaway"),
    FREEBIE("Freebie")
}

enum class AccessoryCategory(
    val label: String,
    val supportsBike: Boolean,
    val supportsBicycle: Boolean
) {
    PROTECTION_ARMOR("Protection & Armor", supportsBike = true, supportsBicycle = true),
    LIGHTING_ELECTRICAL("Lighting & Electrical", supportsBike = true, supportsBicycle = true),
    EXHAUST_PERFORMANCE("Exhaust & Performance", supportsBike = true, supportsBicycle = false),
    SUSPENSION_CHASSIS("Suspension & Chassis", supportsBike = true, supportsBicycle = true),
    TYRES_WHEELS("Tyres & Wheels", supportsBike = true, supportsBicycle = true),
    LUGGAGE_RACKS("Luggage, Panniers & Bikepacking", supportsBike = true, supportsBicycle = true),
    ERGONOMICS_CONTROLS("Ergonomics, Bars & Saddles", supportsBike = true, supportsBicycle = true),
    BRAKING_DRIVETRAIN("Braking & Drivetrain", supportsBike = true, supportsBicycle = true),
    NAVIGATION_MOUNT("Navigation, Computers & Cockpit", supportsBike = true, supportsBicycle = true),
    RECOVERY_OFFROAD("Tools, Trail & Bikepacking Kit", supportsBike = true, supportsBicycle = true),
    STYLING_DETAILING("Styling & Frame Protection", supportsBike = true, supportsBicycle = true)
}

data class VehicleAccessory(
    val id: String,
    val category: AccessoryCategory,
    val subCategory: String,
    val brand: String,
    val productName: String,
    val notes: String = "",
    val installedDate: String = "2026-11-16",
    val priceInr: Int = 0,
    val photos: List<String> = emptyList(),
    val storeName: String = "",
    val storeWebsite: String = "",
    val isOnlinePurchase: Boolean = false,
    val categoryId: String = category.name,
    val categoryLabel: String = category.label
) {
    val effectiveCategoryId: String
        get() = categoryId.ifBlank { category.name }

    val effectiveCategoryLabel: String
        get() = categoryLabel.ifBlank { category.label }

    val displayTitle: String
        get() = if (brand.isNotBlank() && !productName.startsWith(brand, ignoreCase = true)) {
            "$brand $productName"
        } else {
            productName
        }

    val galleryPhotos: List<String>
        get() = photos.ifEmpty { listOf("rc://acc_${effectiveCategoryId.lowercase()}") }
}

data class Rider(
    val id: String,
    val name: String,
    val city: String,
    val avatarInitials: String,
    val avatarUrl: String,
    val bio: String,
    val vehicleSummary: String,
    val riderStyle: String,
    val followersCount: Int,
    val followingCount: Int,
    val isFollowed: Boolean = false,
    val bloodGroup: String = "O+",
    val emergencyContact: String = "+91 98450 11223",
    val totalKm: Int = 0,
    val ridesCount: Int = 0,
    val ridesLed: Int = 0,
    val statesCovered: Int = 1,
    val longestRideKm: Int = 0,
    val currentStreakWeeks: Int = 0,
    val hideLiveLocation: Boolean = false,
    val privateGarage: Boolean = false,
    val socialLinks: Map<String, String> = emptyMap(),
    val showSocialLinks: Boolean = true
)

data class Group(
    val id: String,
    val name: String,
    val type: GroupType,
    val privacy: GroupPrivacy,
    val city: String,
    val memberCount: Int,
    val coverImage: String,
    val description: String,
    val rules: List<String>,
    val adminIds: List<String>,
    val roadCaptainIds: List<String> = emptyList(),
    val sweeperIds: List<String> = emptyList(),
    val memberIds: List<String> = emptyList(),
    val pendingRequestRiderIds: List<String> = emptyList(),
    val unreadCount: Int = 0,
    val isRequestedByMe: Boolean = false,
    val socialLinks: Map<String, String> = emptyMap()
)

data class Waypoint(
    val id: String,
    val name: String,
    val type: WaypointType,
    val distanceKm: Int,
    val etaLabel: String
)

data class ChecklistItem(
    val id: String,
    val label: String,
    val isChecked: Boolean = false
)

data class RideParticipant(
    val userId: String,
    val rsvp: RsvpStatus
)

data class LiveRiderDot(
    val userId: String,
    val progressFraction: Float, // 0f..1f along route
    val lateralOffset: Float,
    val speedKmph: Int,
    val isFallingBehind: Boolean = false
)

data class Ride(
    val id: String,
    val groupId: String,
    val organiserId: String,
    val title: String,
    val route: String,
    val dateLabel: String,
    val timeLabel: String,
    val meetingPoint: String,
    val distanceKm: Int,
    val difficulty: RideDifficulty,
    val ridingStyle: String,
    val costEstimateInr: Int,
    val waypoints: List<Waypoint>,
    val participants: List<RideParticipant>,
    val checklist: List<ChecklistItem>,
    val spotsLeft: Int,
    val status: RideStatus,
    val durationLabel: String = "4h 30m",
    val coverImage: String = "",
    val albumPhotos: List<String> = emptyList(),
    val liveRiderDots: List<LiveRiderDot> = emptyList()
)

data class EventScheduleItem(
    val time: String,
    val title: String
)

data class RideEvent(
    val id: String,
    val title: String,
    val type: EventType,
    val venue: String,
    val city: String,
    val dateLabel: String,
    val feeInr: Int,
    val capacity: Int,
    val attendeeIds: List<String>,
    val checkedInAttendeeIds: List<String> = emptyList(),
    val organiserId: String,
    val coverImage: String,
    val description: String,
    val schedule: List<EventScheduleItem>,
    val myRegisteredVehicleId: String? = null,
    val myPillionCount: Int = 0,
    val socialLinks: Map<String, String> = emptyMap(),
    val photos: List<String> = emptyList(),
    val updatedAtMillis: Long = 0L
) {
    val galleryPhotos: List<String>
        get() = (photos + listOf(coverImage)).filter { it.isNotBlank() }.distinct()
}

data class PostComment(
    val id: String,
    val userId: String,
    val text: String,
    val timestamp: String
)

data class FeedPost(
    val id: String,
    val userId: String,
    val groupId: String?,
    val caption: String,
    val location: String,
    val imageUrl: String,
    val createdAt: String,
    val likesCount: Int,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val comments: List<PostComment> = emptyList(),
    val travelogueId: String? = null,
    val linkedRoute: String? = null,
    val linkedLabel: String? = null,
    val updatedAtMillis: Long = 0L
)

data class TravelogueDay(
    val dayNumber: Int,
    val title: String,
    val routeSegment: String,
    val story: String,
    val photoUrl: String
)

data class Travelogue(
    val id: String,
    val userId: String,
    val rideId: String?,
    val title: String,
    val coverImage: String,
    val routeSummary: String,
    val totalKm: Int,
    val days: List<TravelogueDay>,
    val likesCount: Int,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val comments: List<PostComment> = emptyList(),
    val isDraft: Boolean = false,
    val createdAt: String = "2 days ago"
)

data class ServiceLogEntry(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometerKm: Int,
    val title: String,
    val workshop: String,
    val costInr: Int,
    val notes: String,
    val serviceCenterCity: String = "",
    val serviceCenterPhone: String = "",
    val serviceCenterAddress: String = "",
    val serviceType: String = "Authorized Service",
    val contactPersonName: String = "",
    val contactPersonPhone: String = "",
    val serviceBillUri: String = "",
    val serviceBillLabel: String = ""
)

data class FuelLogEntry(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometerKm: Int,
    val litres: Float,
    val costInr: Int,
    val mileageKmpl: Float
)

data class Vehicle(
    val id: String,
    val ownerId: String,
    val name: String,
    val make: String,
    val model: String,
    val year: Int,
    val type: VehicleType,
    val registrationNo: String,
    val specs: String,
    val mods: List<String>,
    val odometerKm: Int,
    val nextServiceDueDate: String, // YYYY-MM-DD
    val nextServiceKm: Int,
    val insuranceExpiry: String,    // YYYY-MM-DD
    val pucExpiry: String,          // YYYY-MM-DD
    val photos: List<String>,
    val serviceLogs: List<ServiceLogEntry>,
    val fuelLogs: List<FuelLogEntry>,
    val accessories: List<VehicleAccessory> = emptyList(),
    val isUsedVehicle: Boolean = false,
    val showroomName: String = "",
    val showroomCity: String = "",
    val showroomPhone: String = "",
    val showroomAddress: String = "",
    val purchaseDate: String = "",
    val purchasePriceInr: Int = 0,
    val previousOwnersCount: Int = 0,
    val previousOwnerName: String = "",
    val purchaseOdometerKm: Int = 0,
    val acquisitionNotes: String = ""
) {
    val effectiveAccessories: List<VehicleAccessory>
        get() = accessories.ifEmpty {
            mods.mapIndexed { index, mod ->
                VehicleAccessory(
                    id = "${id}_mod_$index",
                    category = AccessoryCategory.PROTECTION_ARMOR,
                    subCategory = "Installed Mod",
                    brand = "",
                    productName = mod
                )
            }
        }
}

data class GearItem(
    val id: String,
    val ownerId: String,
    val category: GearCategory,
    val name: String,
    val brand: String,
    val size: String,
    val purchaseDate: String, // YYYY-MM-DD
    val expiryDate: String? = null, // YYYY-MM-DD (primarily for helmets)
    val condition: String,
    val photoUrl: String,
    val specsSummary: String = "",
    val photos: List<String> = emptyList(),
    val storeName: String = "",
    val storeWebsite: String = "",
    val isOnlinePurchase: Boolean = false,
    val categoryId: String = category.name,
    val categoryLabel: String = ""
) {
    val galleryPhotos: List<String>
        get() = photos.ifEmpty { listOfNotNull(photoUrl.takeIf { it.isNotBlank() }) }

    val effectiveCategoryId: String
        get() = categoryId.ifBlank { category.name }

    val effectiveCategoryLabel: String
        get() = categoryLabel.ifBlank { category.label }
}

data class ChatMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val timestamp: String,
    val offerAmountInr: Int? = null,
    val isCounterOffer: Boolean = false
)

data class MarketplaceListing(
    val id: String,
    val sellerId: String,
    val vehicleId: String? = null,
    val title: String,
    val category: ListingCategory,
    val priceInr: Int,
    val year: Int,
    val city: String,
    val condition: String,
    val specs: String,
    val description: String,
    val photos: List<String>,
    val isNegotiable: Boolean,
    val status: ListingStatus = ListingStatus.ACTIVE,
    val isSaved: Boolean = false,
    val sellerRating: Float = 4.8f,
    val chatMessages: List<ChatMessage> = emptyList()
)

data class OwnerReply(
    val text: String,
    val repliedAt: String
)

data class GarageReview(
    val id: String,
    val userId: String,
    val rating: Int,
    val comment: String,
    val date: String,
    val subRatings: Map<RatingDimension, Int> = emptyMap(),
    val purchasedOrServicedTag: String = "",
    val photos: List<String> = emptyList(),
    val isVerifiedCustomer: Boolean = false,
    val helpfulVoterIds: List<String> = emptyList(),
    val ownerReply: OwnerReply? = null
)

data class PartnerProductItem(
    val id: String,
    val domain: ProductDomain,
    val categoryName: String,
    val subCategory: String,
    val brand: String,
    val productName: String,
    val priceInr: Int,
    val mrpInr: Int = 0,
    val stockStatus: StockStatus = StockStatus.IN_STOCK,
    val compatibleVehicleTypes: List<VehicleType> = listOf(VehicleType.BIKE, VehicleType.BICYCLE),
    val compatibleMakes: List<String> = emptyList(),
    val specsSummary: String = "",
    val isOnlineAvailable: Boolean = true,
    val isInStoreAvailable: Boolean = true,
    val photos: List<String> = emptyList()
) {
    val displayTitle: String
        get() = if (brand.isNotBlank() && !productName.startsWith(brand, ignoreCase = true)) {
            "$brand $productName"
        } else {
            productName
        }

    val galleryPhotos: List<String>
        get() = photos.ifEmpty { listOf("rc://prod_${domain.name.lowercase()}_${categoryName.lowercase().replace(" ", "_")}") }
}

data class ShowroomVehicleUnit(
    val id: String,
    val vehicleType: VehicleType,
    val make: String,
    val model: String,
    val variant: String,
    val year: Int,
    val isUsed: Boolean = false,
    val priceInr: Int,
    val odometerKm: Int = 0,
    val previousOwnersCount: Int = 0,
    val testRideAvailable: Boolean = true,
    val availabilityLabel: String = "Available",
    val specsSummary: String = "",
    val highlights: String = "",
    val photos: List<String> = emptyList()
) {
    val displayName: String
        get() = listOf(make, model, variant).filter { it.isNotBlank() }.joinToString(" ")

    val galleryPhotos: List<String>
        get() = photos.ifEmpty { listOf("rc://veh/${vehicleType.name.lowercase()}_${make.lowercase()}_${model.lowercase()}") }
}

data class PartnerServiceItem(
    val id: String,
    val category: ServicePackageCategory,
    val title: String,
    val description: String = "",
    val priceFromInr: Int,
    val priceToInr: Int = 0,
    val estimatedDuration: String = "2 hrs",
    val warrantyNote: String = "",
    val supportedTypes: List<VehicleType> = listOf(VehicleType.BIKE)
)

data class PartnerInquiry(
    val id: String,
    val partnerId: String,
    val partnerName: String,
    val riderId: String,
    val vehicleId: String? = null,
    val inquiryType: String,
    val selectedItems: List<String> = emptyList(),
    val preferredDate: String = "",
    val notes: String = "",
    val status: String = "Sent",
    val createdAt: String = "Just now"
)

data class GaragePlace(
    val id: String,
    val name: String,
    val type: GarageType,
    val city: String,
    val address: String,
    val phone: String,
    val brands: List<String>,
    val services: List<String>,
    val hours: String,
    val isOpenNow: Boolean,
    val rating: Float,
    val reviewCount: Int,
    val distanceKm: Float,
    val photoUrl: String,
    val reviews: List<GarageReview>,
    val ownerUserId: String? = null,
    val roles: List<PartnerRole> = emptyList(),
    val tagline: String = "",
    val websiteUrl: String = "",
    val isOnlineStore: Boolean = false,
    val isVerifiedPartner: Boolean = true,
    val testRidesAvailable: Boolean = false,
    val financeAvailable: Boolean = false,
    val products: List<PartnerProductItem> = emptyList(),
    val showroomUnits: List<ShowroomVehicleUnit> = emptyList(),
    val serviceMenu: List<PartnerServiceItem> = emptyList(),
    val state: String = "",
    val socialLinks: Map<String, String> = emptyMap()
) {
    val effectiveState: String
        get() = state.trim().ifEmpty {
            when (city.trim().lowercase()) {
                "bengaluru", "bangalore", "mysuru", "mysore", "mangaluru", "hubballi" -> "Karnataka"
                "pune", "mumbai", "nagpur", "nashik", "thane" -> "Maharashtra"
                "chennai", "coimbatore", "madurai" -> "Tamil Nadu"
                "hyderabad", "warangal" -> "Telangana"
                "chandigarh" -> "Chandigarh"
                "delhi", "new delhi", "gurugram", "noida", "delhi ncr" -> "Delhi NCR"
                "kochi", "thiruvananthapuram", "kozhikode" -> "Kerala"
                "jaipur", "udaipur", "jodhpur" -> "Rajasthan"
                "ahmedabad", "surat", "vadodara" -> "Gujarat"
                "kolkata" -> "West Bengal"
                "goa", "panaji" -> "Goa"
                else -> ""
            }
        }

    val effectiveRoles: List<PartnerRole>
        get() = if (roles.isNotEmpty()) {
            roles
        } else {
            buildList {
                when (type) {
                    GarageType.GEAR_STORE -> add(PartnerRole.STORE)
                    GarageType.SHOWROOM -> add(PartnerRole.SHOWROOM)
                    GarageType.TOWING -> add(PartnerRole.TOWING)
                    else -> add(PartnerRole.MECHANIC)
                }
                if (products.isNotEmpty() && PartnerRole.STORE !in this) add(PartnerRole.STORE)
                if (showroomUnits.isNotEmpty() && PartnerRole.SHOWROOM !in this) add(PartnerRole.SHOWROOM)
                if (serviceMenu.isNotEmpty() && PartnerRole.MECHANIC !in this && PartnerRole.TOWING !in this) {
                    add(PartnerRole.MECHANIC)
                }
            }
        }

    val productCategories: List<String>
        get() = products.map { it.categoryName }.distinct()

    val allCategories: List<String>
        get() = buildList {
            products.forEach { if (it.categoryName.isNotBlank()) add(it.categoryName) }
            serviceMenu.forEach { add(it.category.label) }
            if (showroomUnits.any { !it.isUsed }) add("New Vehicles")
            if (showroomUnits.any { it.isUsed }) add("Pre-Owned Vehicles")
            add(type.label)
        }.distinct()

    fun subCategoriesFor(category: String?): List<String> {
        val cat = category?.trim().takeIf { !it.isNullOrBlank() && !it.equals("All", ignoreCase = true) }
        return if (cat == null) {
            buildList {
                products.forEach { if (it.subCategory.isNotBlank()) add(it.subCategory) }
                showroomUnits.forEach { add(it.vehicleType.label) }
                serviceMenu.forEach { if (it.title.isNotBlank()) add(it.title) }
                services.forEach { if (it.isNotBlank()) add(it) }
            }.distinct()
        } else {
            buildList {
                products.filter { it.categoryName.equals(cat, ignoreCase = true) }
                    .forEach { if (it.subCategory.isNotBlank()) add(it.subCategory) }
                if (cat.equals("New Vehicles", ignoreCase = true)) {
                    showroomUnits.filter { !it.isUsed }.forEach { add(it.vehicleType.label) }
                }
                if (cat.equals("Pre-Owned Vehicles", ignoreCase = true)) {
                    showroomUnits.filter { it.isUsed }.forEach { add(it.vehicleType.label) }
                }
                serviceMenu.filter { it.category.label.equals(cat, ignoreCase = true) }
                    .forEach { if (it.title.isNotBlank()) add(it.title) }
                if (type.label.equals(cat, ignoreCase = true)) {
                    services.forEach { if (it.isNotBlank()) add(it) }
                }
            }.distinct()
        }
    }

    fun matchesCategoryAndSubCategory(category: String?, subCategory: String?): Boolean {
        val catOk = category.isNullOrBlank() || category.equals("All", ignoreCase = true) ||
            allCategories.any { it.equals(category, ignoreCase = true) }
        val subOk = subCategory.isNullOrBlank() || subCategory.equals("All", ignoreCase = true) ||
            subCategoriesFor(category).any { it.equals(subCategory, ignoreCase = true) }
        return catOk && subOk
    }

    val verifiedReviewsCount: Int
        get() = reviews.count { it.isVerifiedCustomer }

    val subRatingAverages: Map<RatingDimension, Float>
        get() {
            val result = mutableMapOf<RatingDimension, Float>()
            RatingDimension.entries.forEach { dim ->
                val vals = reviews.mapNotNull { it.subRatings[dim] }
                if (vals.isNotEmpty()) {
                    val avg = vals.average().toFloat()
                    result[dim] = ((avg * 10f).toInt() / 10f)
                }
            }
            return result
        }
}

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val iconKey: String,
    val isUnlocked: Boolean,
    val progress: Int,
    val target: Int,
    val unlockedDate: String? = null
)

data class LeaderboardEntry(
    val riderId: String,
    val distanceKm: Int,
    val ridesCount: Int,
    val statesCovered: Int,
    val weekMultiplier: Float,
    val monthMultiplier: Float
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timestamp: String,
    val type: NotificationType,
    val isRead: Boolean = false,
    val targetId: String? = null
)

data class AppSettings(
    val pushRides: Boolean = true,
    val pushGroupChat: Boolean = true,
    val pushReminders: Boolean = true,
    val pushMarketplace: Boolean = false,
    val hideLiveLocation: Boolean = false,
    val privateGarage: Boolean = false,
    val showSocialLinks: Boolean = true,
    val showDemoData: Boolean = true,
    val language: String = "English (India)",
    val blockedUserIds: List<String> = emptyList(),
    val themePreset: RideCircleThemePreset = RideCircleThemePreset.DAYLIGHT_TRAIL
)

data class LivePackMemberLocation(
    val userId: String,
    val rideId: String,
    val riderName: String,
    val avatarInitials: String = "RC",
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Int = 0,
    val status: String = "RIDING"
)

data class SharedPartnerBooking(
    val id: String,
    val kind: String, // "SERVICE_BOOKING" or "STORE_ORDER"
    val customerUid: String,
    val customerName: String,
    val partnerId: String,
    val partnerName: String,
    val partnerOwnerUid: String = "",
    val title: String = "",
    val dateLabel: String = "",
    val slotLabel: String = "",
    val totalInr: Int = 0,
    val paymentRef: String = "",
    val status: String = "Pending",
    val notes: String = ""
)

data class ReminderBannerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: String, // "URGENT" or "SOON"
    val targetTab: String
)

sealed class QrScanResult(val rawPayload: String) {
    data class RiderQr(val rider: Rider, val payload: String) : QrScanResult(payload)
    data class GroupQr(val group: Group, val payload: String) : QrScanResult(payload)
    data class VehicleQr(val vehicle: Vehicle, val owner: Rider?, val payload: String) : QrScanResult(payload)
    data class RideQr(val ride: Ride, val payload: String) : QrScanResult(payload)
    data class EventQr(val event: RideEvent, val payload: String) : QrScanResult(payload)
}

data class ClubMerchItem(
    val id: String,
    val groupId: String,
    val name: String,
    val category: MerchCategory,
    val availability: MerchAvailability,
    val priceInr: Int,
    val sizes: List<String>,
    val stockLeft: Int,
    val description: String,
    val eligibilityNote: String,
    val photoUrl: String,
    val claimedByMe: Boolean = false,
    val myOrderCount: Int = 0
)

data class MerchOrder(
    val id: String,
    val merchId: String,
    val groupId: String,
    val itemName: String,
    val category: MerchCategory,
    val availability: MerchAvailability,
    val selectedSize: String,
    val quantity: Int,
    val totalInr: Int,
    val fulfillmentNote: String,
    val timestamp: String
)

