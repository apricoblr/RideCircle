package com.example.firebase

import com.example.data.*
import com.example.hardware.DateUtils
import com.example.ui.theme.RideCircleThemePreset
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

data class CloudUserProfile(
    val userId: String,
    val displayName: String,
    val email: String = "",
    val photoUrl: String = "",
    val city: String = "Bengaluru",
    val bio: String = "",
    val riderStyle: String = "ADV Touring",
    val bloodGroup: String = "O+",
    val emergencyContact: String = "",
    val allergies: String = "None known",
    val medicalNotes: String = "",
    val crashDetectionEnabled: Boolean = true,
    val iceContacts: List<IceContact> = emptyList(),
    val hideLiveLocation: Boolean = false,
    val privateGarage: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val language: String = "English (India)",
    val themePresetId: String = RideCircleThemePreset.DAYLIGHT_TRAIL.id,
    val pushRides: Boolean = true,
    val pushGroupChat: Boolean = true,
    val pushReminders: Boolean = true,
    val pushMarketplace: Boolean = false,
    val blockedUserIds: List<String> = emptyList(),
    val followedRiderIds: List<String> = emptyList(),
    val joinedGroupIds: List<String> = emptyList(),
    val savedStoreIds: List<String> = emptyList(),
    val savedPostIds: List<String> = emptyList(),
    val savedListingIds: List<String> = emptyList(),
    val likedPostIds: List<String> = emptyList(),
    val socialLinks: Map<String, String> = emptyMap(),
    val showSocialLinks: Boolean = true,
    val showDemoData: Boolean = true,
    val accountStatus: String = AdminBackendContract.ACCOUNT_ACTIVE,
    val moderationNote: String = "",
    val hasBioField: Boolean = false,
    val hasSocialLinksField: Boolean = false
)

data class CloudReviewRecord(
    val id: String,
    val garageId: String,
    val review: GarageReview
)

data class CloudChatRecord(
    val id: String,
    val channelType: String, // "dm", "group", "ride"
    val targetId: String,
    val unreadCount: Int,
    val messages: List<ChatMessage>
)

data class CloudMediaRecord(
    val id: String,
    val entityType: String,
    val entityId: String,
    val mimeType: String,
    val dataUrl: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Int
)

object FirestoreMappers {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun DocumentSnapshot.str(key: String, default: String = ""): String =
        (get(key, est) as? String) ?: default

    private fun DocumentSnapshot.intVal(key: String, default: Int = 0): Int =
        (get(key, est) as? Number)?.toInt() ?: default

    private fun DocumentSnapshot.boolVal(key: String, default: Boolean = false): Boolean =
        (get(key, est) as? Boolean) ?: default

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.strList(key: String): List<String> =
        (get(key, est) as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.mapList(key: String): List<Map<String, Any?>> =
        (get(key, est) as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

    private fun Map<String, Any?>.mStr(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.mInt(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.mFloat(key: String, default: Float = 0f): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<String, Any?>.mBool(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<String, Any?>.mStrList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    // ---- Profile & Settings ----
    fun profileToMap(profile: CloudUserProfile): Map<String, Any> = mapOf(
        "userId" to profile.userId,
        "displayName" to profile.displayName.take(120).ifBlank { "Rider" },
        "email" to profile.email.take(160),
        "photoUrl" to profile.photoUrl.take(600),
        "city" to profile.city.take(80),
        "bio" to profile.bio.take(500),
        "riderStyle" to profile.riderStyle.take(80),
        "bloodGroup" to profile.bloodGroup.take(20),
        "emergencyContact" to profile.emergencyContact.take(50),
        "allergies" to profile.allergies.take(250),
        "medicalNotes" to profile.medicalNotes.take(500),
        "crashDetectionEnabled" to profile.crashDetectionEnabled,
        "iceContacts" to profile.iceContacts.take(15).map { c ->
            mapOf(
                "id" to c.id,
                "name" to c.name,
                "relation" to c.relation,
                "phone" to c.phone,
                "isPrimary" to c.isPrimary
            )
        },
        "hideLiveLocation" to profile.hideLiveLocation,
        "privateGarage" to profile.privateGarage,
        "hasCompletedOnboarding" to profile.hasCompletedOnboarding,
        "language" to profile.language.take(40).ifBlank { "English (India)" },
        "themePresetId" to profile.themePresetId.take(40).ifBlank { RideCircleThemePreset.DAYLIGHT_TRAIL.id },
        "pushRides" to profile.pushRides,
        "pushGroupChat" to profile.pushGroupChat,
        "pushReminders" to profile.pushReminders,
        "pushMarketplace" to profile.pushMarketplace,
        "blockedUserIds" to profile.blockedUserIds.take(200),
        "followedRiderIds" to profile.followedRiderIds.take(300),
        "joinedGroupIds" to profile.joinedGroupIds.take(200),
        "savedStoreIds" to profile.savedStoreIds.take(200),
        "savedPostIds" to profile.savedPostIds.take(300),
        "savedListingIds" to profile.savedListingIds.take(200),
        "likedPostIds" to profile.likedPostIds.take(500),
        "socialLinks" to SocialLinkUtils.sanitizeLinksMap(profile.socialLinks),
        "showSocialLinks" to profile.showSocialLinks,
        "showDemoData" to profile.showDemoData,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToProfile(doc: DocumentSnapshot): CloudUserProfile? {
        if (!doc.exists()) return null
        val uid = doc.str("userId", doc.id)
        return CloudUserProfile(
            userId = uid,
            displayName = doc.str("displayName", "Rider"),
            email = doc.str("email"),
            photoUrl = doc.str("photoUrl"),
            city = doc.str("city", "Bengaluru"),
            bio = doc.str("bio"),
            riderStyle = doc.str("riderStyle", "ADV Touring"),
            bloodGroup = doc.str("bloodGroup", "O+"),
            emergencyContact = doc.str("emergencyContact"),
            allergies = doc.str("allergies", "None known"),
            medicalNotes = doc.str("medicalNotes"),
            crashDetectionEnabled = doc.boolVal("crashDetectionEnabled", true),
            iceContacts = doc.mapList("iceContacts").map { m ->
                IceContact(
                    id = m.mStr("id", "ice"),
                    name = m.mStr("name"),
                    relation = m.mStr("relation", "Emergency"),
                    phone = m.mStr("phone"),
                    isPrimary = m.mBool("isPrimary")
                )
            },
            hideLiveLocation = doc.boolVal("hideLiveLocation"),
            privateGarage = doc.boolVal("privateGarage"),
            hasCompletedOnboarding = doc.boolVal("hasCompletedOnboarding"),
            language = doc.str("language", "English (India)"),
            themePresetId = doc.str("themePresetId", RideCircleThemePreset.DAYLIGHT_TRAIL.id),
            pushRides = doc.boolVal("pushRides", true),
            pushGroupChat = doc.boolVal("pushGroupChat", true),
            pushReminders = doc.boolVal("pushReminders", true),
            pushMarketplace = doc.boolVal("pushMarketplace", false),
            blockedUserIds = doc.strList("blockedUserIds"),
            followedRiderIds = doc.strList("followedRiderIds"),
            joinedGroupIds = doc.strList("joinedGroupIds"),
            savedStoreIds = doc.strList("savedStoreIds"),
            savedPostIds = doc.strList("savedPostIds"),
            savedListingIds = doc.strList("savedListingIds"),
            likedPostIds = doc.strList("likedPostIds"),
            socialLinks = (doc.get("socialLinks", est) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
                val ks = k as? String ?: return@mapNotNull null
                val vs = v as? String ?: return@mapNotNull null
                ks to vs
            }?.toMap()?.let(SocialLinkUtils::sanitizeLinksMap).orEmpty(),
            showSocialLinks = doc.boolVal("showSocialLinks", true),
            showDemoData = doc.boolVal("showDemoData", true),
            accountStatus = doc.str("accountStatus", AdminBackendContract.ACCOUNT_ACTIVE),
            moderationNote = doc.str("moderationNote"),
            hasBioField = doc.contains("bio"),
            hasSocialLinksField = doc.contains("socialLinks")
        )
    }

    // ---- Vehicles ----
    fun vehicleToMap(uid: String, v: Vehicle): Map<String, Any> = mapOf(
        "id" to v.id.take(80),
        "userId" to uid,
        "name" to v.name.take(120).ifBlank { "${v.make} ${v.model}".trim().ifBlank { "My Ride" } },
        "make" to v.make.take(80).ifBlank { "Custom" },
        "model" to v.model.take(100).ifBlank { "Standard" },
        "year" to v.year.coerceIn(1950, 2100),
        "type" to v.type.name,
        "registrationNo" to v.registrationNo.take(40),
        "specs" to v.specs.take(400),
        "odometerKm" to v.odometerKm.coerceAtLeast(0),
        "nextServiceDueDate" to v.nextServiceDueDate.take(30),
        "nextServiceKm" to v.nextServiceKm.coerceAtLeast(0),
        "insuranceExpiry" to v.insuranceExpiry.take(30),
        "pucExpiry" to v.pucExpiry.take(30),
        "photos" to v.photos.take(20),
        "mods" to v.mods.take(60),
        "accessories" to v.accessories.take(60).map { a ->
            mapOf(
                "id" to a.id,
                "category" to a.category.name,
                "categoryId" to a.effectiveCategoryId,
                "categoryLabel" to a.effectiveCategoryLabel,
                "subCategory" to a.subCategory,
                "brand" to a.brand,
                "productName" to a.productName,
                "notes" to a.notes,
                "installedDate" to a.installedDate,
                "priceInr" to a.priceInr,
                "photos" to a.photos.take(10),
                "storeName" to a.storeName,
                "storeWebsite" to a.storeWebsite,
                "isOnlinePurchase" to a.isOnlinePurchase
            )
        },
        "serviceLogs" to v.serviceLogs.take(100).map { s ->
            mapOf(
                "id" to s.id,
                "vehicleId" to s.vehicleId,
                "date" to s.date,
                "odometerKm" to s.odometerKm,
                "title" to s.title,
                "workshop" to s.workshop,
                "costInr" to s.costInr,
                "notes" to s.notes,
                "serviceCenterCity" to s.serviceCenterCity,
                "serviceCenterPhone" to s.serviceCenterPhone,
                "serviceCenterAddress" to s.serviceCenterAddress,
                "serviceType" to s.serviceType,
                "contactPersonName" to s.contactPersonName,
                "contactPersonPhone" to s.contactPersonPhone,
                "serviceBillUri" to s.serviceBillUri,
                "serviceBillLabel" to s.serviceBillLabel
            )
        },
        "fuelLogs" to v.fuelLogs.take(200).map { f ->
            mapOf(
                "id" to f.id,
                "vehicleId" to f.vehicleId,
                "date" to f.date,
                "odometerKm" to f.odometerKm,
                "litres" to f.litres.toDouble(),
                "costInr" to f.costInr,
                "mileageKmpl" to f.mileageKmpl.toDouble()
            )
        },
        "isUsedVehicle" to v.isUsedVehicle,
        "showroomName" to v.showroomName.take(120),
        "showroomCity" to v.showroomCity.take(80),
        "showroomPhone" to v.showroomPhone.take(40),
        "showroomAddress" to v.showroomAddress.take(300),
        "purchaseDate" to v.purchaseDate.take(30),
        "purchasePriceInr" to v.purchasePriceInr.coerceAtLeast(0),
        "previousOwnersCount" to v.previousOwnersCount.coerceAtLeast(0),
        "previousOwnerName" to v.previousOwnerName.take(100),
        "purchaseOdometerKm" to v.purchaseOdometerKm.coerceAtLeast(0),
        "acquisitionNotes" to v.acquisitionNotes.take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToVehicle(doc: DocumentSnapshot): Vehicle? {
        if (!doc.exists()) return null
        val id = doc.str("id", doc.id)
        val ownerId = doc.str("userId")
        val type = runCatching { VehicleType.valueOf(doc.str("type", "BIKE")) }.getOrDefault(VehicleType.BIKE)
        val accessories = doc.mapList("accessories").map { m ->
            val cat = runCatching { AccessoryCategory.valueOf(m.mStr("category")) }
                .getOrDefault(AccessoryCategory.PROTECTION_ARMOR)
            val catId = m.mStr("categoryId").ifBlank { cat.name }
            val catLabel = m.mStr("categoryLabel").ifBlank { cat.label }
            VehicleAccessory(
                id = m.mStr("id", "acc"),
                category = cat,
                subCategory = m.mStr("subCategory"),
                brand = m.mStr("brand"),
                productName = m.mStr("productName"),
                notes = m.mStr("notes"),
                installedDate = m.mStr("installedDate", DateUtils.todayIso()),
                priceInr = m.mInt("priceInr"),
                photos = m.mStrList("photos"),
                storeName = m.mStr("storeName"),
                storeWebsite = m.mStr("storeWebsite"),
                isOnlinePurchase = m.mBool("isOnlinePurchase"),
                categoryId = catId,
                categoryLabel = catLabel
            )
        }
        val serviceLogs = doc.mapList("serviceLogs").map { m ->
            ServiceLogEntry(
                id = m.mStr("id", "sl"),
                vehicleId = m.mStr("vehicleId", id),
                date = m.mStr("date", DateUtils.todayIso()),
                odometerKm = m.mInt("odometerKm"),
                title = m.mStr("title"),
                workshop = m.mStr("workshop"),
                costInr = m.mInt("costInr"),
                notes = m.mStr("notes"),
                serviceCenterCity = m.mStr("serviceCenterCity"),
                serviceCenterPhone = m.mStr("serviceCenterPhone"),
                serviceCenterAddress = m.mStr("serviceCenterAddress"),
                serviceType = m.mStr("serviceType", "Authorized Service"),
                contactPersonName = m.mStr("contactPersonName"),
                contactPersonPhone = m.mStr("contactPersonPhone"),
                serviceBillUri = m.mStr("serviceBillUri"),
                serviceBillLabel = m.mStr("serviceBillLabel")
            )
        }
        val fuelLogs = doc.mapList("fuelLogs").map { m ->
            FuelLogEntry(
                id = m.mStr("id", "fl"),
                vehicleId = m.mStr("vehicleId", id),
                date = m.mStr("date", DateUtils.todayIso()),
                odometerKm = m.mInt("odometerKm"),
                litres = m.mFloat("litres"),
                costInr = m.mInt("costInr"),
                mileageKmpl = m.mFloat("mileageKmpl")
            )
        }
        return Vehicle(
            id = id,
            ownerId = ownerId,
            name = doc.str("name"),
            make = doc.str("make"),
            model = doc.str("model"),
            year = doc.intVal("year", 2024),
            type = type,
            registrationNo = doc.str("registrationNo"),
            specs = doc.str("specs"),
            mods = doc.strList("mods"),
            odometerKm = doc.intVal("odometerKm"),
            nextServiceDueDate = doc.str("nextServiceDueDate"),
            nextServiceKm = doc.intVal("nextServiceKm"),
            insuranceExpiry = doc.str("insuranceExpiry"),
            pucExpiry = doc.str("pucExpiry"),
            photos = doc.strList("photos"),
            serviceLogs = serviceLogs,
            fuelLogs = fuelLogs,
            accessories = accessories,
            isUsedVehicle = doc.boolVal("isUsedVehicle"),
            showroomName = doc.str("showroomName"),
            showroomCity = doc.str("showroomCity"),
            showroomPhone = doc.str("showroomPhone"),
            showroomAddress = doc.str("showroomAddress"),
            purchaseDate = doc.str("purchaseDate"),
            purchasePriceInr = doc.intVal("purchasePriceInr"),
            previousOwnersCount = doc.intVal("previousOwnersCount"),
            previousOwnerName = doc.str("previousOwnerName"),
            purchaseOdometerKm = doc.intVal("purchaseOdometerKm"),
            acquisitionNotes = doc.str("acquisitionNotes")
        )
    }

    // ---- Gear ----
    fun gearToMap(uid: String, g: GearItem): Map<String, Any> = mapOf(
        "id" to g.id.take(80),
        "userId" to uid,
        "category" to g.effectiveCategoryId.take(60),
        "categoryId" to g.effectiveCategoryId.take(60),
        "categoryLabel" to g.effectiveCategoryLabel.take(60),
        "name" to g.name.take(140).ifBlank { g.effectiveCategoryLabel },
        "brand" to g.brand.take(80),
        "size" to g.size.take(40),
        "purchaseDate" to g.purchaseDate.take(30),
        "expiryDate" to (g.expiryDate ?: "").take(30),
        "condition" to g.condition.take(60),
        "photoUrl" to g.photoUrl.take(500),
        "specsSummary" to g.specsSummary.take(400),
        "photos" to g.photos.take(15),
        "storeName" to g.storeName.take(120),
        "storeWebsite" to g.storeWebsite.take(250),
        "isOnlinePurchase" to g.isOnlinePurchase,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToGear(doc: DocumentSnapshot): GearItem? {
        if (!doc.exists()) return null
        val rawCategory = doc.str("categoryId").ifBlank { doc.str("category", "HELMET") }
        val cat = runCatching { GearCategory.valueOf(rawCategory.trim().uppercase()) }.getOrDefault(GearCategory.HELMET)
        val rawLabel = doc.str("categoryLabel").ifBlank {
            if (GearCategory.entries.any { it.name.equals(rawCategory, ignoreCase = true) }) cat.label
            else rawCategory.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        }
        return GearItem(
            id = doc.str("id", doc.id),
            ownerId = doc.str("userId"),
            category = cat,
            name = doc.str("name"),
            brand = doc.str("brand"),
            size = doc.str("size"),
            purchaseDate = doc.str("purchaseDate"),
            expiryDate = doc.str("expiryDate").ifBlank { null },
            condition = doc.str("condition", "Good"),
            photoUrl = doc.str("photoUrl"),
            specsSummary = doc.str("specsSummary"),
            photos = doc.strList("photos"),
            storeName = doc.str("storeName"),
            storeWebsite = doc.str("storeWebsite"),
            isOnlinePurchase = doc.boolVal("isOnlinePurchase"),
            categoryId = rawCategory.ifBlank { cat.name },
            categoryLabel = rawLabel
        )
    }

    // ---- Documents ----
    fun documentToMap(uid: String, d: VehicleDocument): Map<String, Any> = mapOf(
        "id" to d.id.take(80),
        "userId" to uid,
        "vehicleId" to d.vehicleId.take(80),
        "type" to d.type.name,
        "title" to d.title.take(140).ifBlank { d.type.label },
        "referenceNo" to d.referenceNo.take(80),
        "expiryDate" to d.expiryDate.take(40),
        "attachmentUri" to d.attachmentUri.take(500),
        "notes" to d.notes.take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToVehicleDocument(doc: DocumentSnapshot): VehicleDocument? {
        if (!doc.exists()) return null
        val type = runCatching { DocumentType.valueOf(doc.str("type", "RC")) }.getOrDefault(DocumentType.RC)
        return VehicleDocument(
            id = doc.str("id", doc.id),
            vehicleId = doc.str("vehicleId"),
            type = type,
            title = doc.str("title"),
            referenceNo = doc.str("referenceNo"),
            expiryDate = doc.str("expiryDate"),
            attachmentUri = doc.str("attachmentUri"),
            notes = doc.str("notes")
        )
    }

    // ---- Bicycle Care Logs ----
    fun bicycleLogToMap(uid: String, l: BicycleCareLog): Map<String, Any> = mapOf(
        "id" to l.id.take(80),
        "userId" to uid,
        "vehicleId" to l.vehicleId.take(80),
        "component" to l.component.name,
        "odometerKm" to l.odometerKm.coerceAtLeast(0),
        "nextDueKm" to l.nextDueKm.coerceAtLeast(0),
        "frontPsi" to l.frontPsi.coerceIn(0, 200),
        "rearPsi" to l.rearPsi.coerceIn(0, 200),
        "elevationGainM" to l.elevationGainM.coerceAtLeast(0),
        "avgCadenceRpm" to l.avgCadenceRpm.coerceAtLeast(0),
        "date" to l.date.take(30),
        "notes" to l.notes.take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToBicycleLog(doc: DocumentSnapshot): BicycleCareLog? {
        if (!doc.exists()) return null
        val comp = runCatching { BicycleComponent.valueOf(doc.str("component", "CHAIN")) }.getOrDefault(BicycleComponent.CHAIN)
        return BicycleCareLog(
            id = doc.str("id", doc.id),
            vehicleId = doc.str("vehicleId"),
            component = comp,
            odometerKm = doc.intVal("odometerKm"),
            nextDueKm = doc.intVal("nextDueKm"),
            frontPsi = doc.intVal("frontPsi", 45),
            rearPsi = doc.intVal("rearPsi", 50),
            elevationGainM = doc.intVal("elevationGainM"),
            avgCadenceRpm = doc.intVal("avgCadenceRpm"),
            date = doc.str("date", DateUtils.todayIso()),
            notes = doc.str("notes")
        )
    }

    // ---- Posts ----
    fun postToMap(uid: String, p: FeedPost): Map<String, Any> = mapOf(
        "id" to p.id.take(80),
        "userId" to uid,
        "groupId" to (p.groupId ?: "").take(80),
        "caption" to p.caption.take(2000).ifBlank { "Ride update" },
        "location" to p.location.take(140),
        "imageUrl" to p.imageUrl.take(500).ifBlank { "rc://post/post_dawn_twisties" },
        "createdAtLabel" to p.createdAt.take(60),
        "likesCount" to p.likesCount.coerceAtLeast(0),
        "isLiked" to p.isLiked,
        "isSaved" to p.isSaved,
        "comments" to p.comments.take(100).map { c ->
            mapOf("id" to c.id, "userId" to c.userId, "text" to c.text, "timestamp" to c.timestamp)
        },
        "travelogueId" to (p.travelogueId ?: "").take(80),
        "linkedRoute" to (p.linkedRoute ?: "").take(160),
        "linkedLabel" to (p.linkedLabel ?: "").take(160),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToPost(doc: DocumentSnapshot): FeedPost? {
        if (!doc.exists()) return null
        val updatedAtMillis = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: 0L
        return FeedPost(
            id = doc.str("id", doc.id),
            userId = doc.str("userId"),
            groupId = doc.str("groupId").ifBlank { null },
            caption = doc.str("caption"),
            location = doc.str("location"),
            imageUrl = doc.str("imageUrl", "rc://post/post_dawn_twisties"),
            createdAt = doc.str("createdAtLabel", "Synced"),
            likesCount = doc.intVal("likesCount", 1),
            isLiked = doc.boolVal("isLiked"),
            isSaved = doc.boolVal("isSaved"),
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

    // ---- Travelogues ----
    fun travelogueToMap(uid: String, t: Travelogue): Map<String, Any> = mapOf(
        "id" to t.id.take(80),
        "userId" to uid,
        "rideId" to (t.rideId ?: "").take(80),
        "title" to t.title.take(200).ifBlank { "Untitled Travelogue" },
        "coverImage" to t.coverImage.take(500),
        "routeSummary" to t.routeSummary.take(300),
        "totalKm" to t.totalKm.coerceAtLeast(0),
        "days" to t.days.take(40).ifEmpty {
            listOf(TravelogueDay(1, "Day 1", t.routeSummary, t.title, t.coverImage))
        }.map { d ->
            mapOf(
                "dayNumber" to d.dayNumber,
                "title" to d.title,
                "routeSegment" to d.routeSegment,
                "story" to d.story,
                "photoUrl" to d.photoUrl
            )
        },
        "likesCount" to t.likesCount.coerceAtLeast(0),
        "isLiked" to t.isLiked,
        "isSaved" to t.isSaved,
        "isDraft" to t.isDraft,
        "createdAtLabel" to t.createdAt.take(60),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToTravelogue(doc: DocumentSnapshot): Travelogue? {
        if (!doc.exists()) return null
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
            title = doc.str("title"),
            coverImage = doc.str("coverImage", "rc://post/post_mountain_pass"),
            routeSummary = doc.str("routeSummary"),
            totalKm = doc.intVal("totalKm"),
            days = days,
            likesCount = doc.intVal("likesCount", 1),
            isLiked = doc.boolVal("isLiked"),
            isSaved = doc.boolVal("isSaved"),
            isDraft = doc.boolVal("isDraft"),
            createdAt = doc.str("createdAtLabel", "Synced")
        )
    }

    // ---- Rides ----
    fun rideToMap(uid: String, r: Ride): Map<String, Any> {
        val myRsvp = r.participants.find { it.userId == uid }?.rsvp?.name ?: ""
        return mapOf(
            "id" to r.id.take(80),
            "userId" to uid,
            "groupId" to r.groupId.take(80),
            "organiserId" to r.organiserId.take(80),
            "title" to r.title.take(180).ifBlank { "Group Ride" },
            "route" to r.route.take(240),
            "dateLabel" to r.dateLabel.take(60),
            "timeLabel" to r.timeLabel.take(40),
            "meetingPoint" to r.meetingPoint.take(160),
            "distanceKm" to r.distanceKm.coerceAtLeast(0),
            "difficulty" to r.difficulty.name,
            "ridingStyle" to r.ridingStyle.take(80),
            "costEstimateInr" to r.costEstimateInr.coerceAtLeast(0),
            "spotsLeft" to r.spotsLeft.coerceAtLeast(0),
            "status" to r.status.name,
            "durationLabel" to r.durationLabel.take(40),
            "coverImage" to r.coverImage.take(500),
            "albumPhotos" to r.albumPhotos.take(50),
            "waypoints" to r.waypoints.take(40).map { w ->
                mapOf(
                    "id" to w.id,
                    "name" to w.name,
                    "type" to w.type.name,
                    "distanceKm" to w.distanceKm,
                    "etaLabel" to w.etaLabel
                )
            },
            "checklist" to r.checklist.take(40).map { c ->
                mapOf("id" to c.id, "label" to c.label, "isChecked" to c.isChecked)
            },
            "myRsvp" to myRsvp,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToRide(doc: DocumentSnapshot): Ride? {
        if (!doc.exists()) return null
        val uid = doc.str("userId")
        val diff = runCatching { RideDifficulty.valueOf(doc.str("difficulty", "MODERATE")) }.getOrDefault(RideDifficulty.MODERATE)
        val status = runCatching { RideStatus.valueOf(doc.str("status", "UPCOMING")) }.getOrDefault(RideStatus.UPCOMING)
        val myRsvp = runCatching { RsvpStatus.valueOf(doc.str("myRsvp")) }.getOrNull()
        val participants = if (myRsvp != null && uid.isNotBlank()) listOf(RideParticipant(uid, myRsvp)) else emptyList()
        return Ride(
            id = doc.str("id", doc.id),
            groupId = doc.str("groupId", "g1"),
            organiserId = doc.str("organiserId", uid),
            title = doc.str("title"),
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
            participants = participants,
            checklist = doc.mapList("checklist").map { m ->
                ChecklistItem(m.mStr("id", "chk"), m.mStr("label"), m.mBool("isChecked"))
            },
            spotsLeft = doc.intVal("spotsLeft", 10),
            status = status,
            durationLabel = doc.str("durationLabel", "3h 30m"),
            coverImage = doc.str("coverImage"),
            albumPhotos = doc.strList("albumPhotos")
        )
    }

    // ---- Reviews ----
    fun reviewToMap(uid: String, garageId: String, rev: GarageReview): Map<String, Any> = mapOf(
        "id" to rev.id.take(80),
        "userId" to uid,
        "garageId" to garageId.take(80),
        "rating" to rev.rating.coerceIn(1, 5),
        "comment" to rev.comment.take(1500).ifBlank { "Rated ${rev.rating}/5" },
        "date" to rev.date.take(40),
        "purchasedOrServicedTag" to rev.purchasedOrServicedTag.take(120),
        "photos" to rev.photos.take(10),
        "isVerifiedCustomer" to rev.isVerifiedCustomer,
        "subRatings" to rev.subRatings.mapKeys { it.key.name },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    @Suppress("UNCHECKED_CAST")
    fun docToReview(doc: DocumentSnapshot): CloudReviewRecord? {
        if (!doc.exists()) return null
        val subMap = (doc.get("subRatings", est) as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
            val dim = runCatching { RatingDimension.valueOf(k.toString()) }.getOrNull() ?: return@mapNotNull null
            val score = (v as? Number)?.toInt() ?: return@mapNotNull null
            dim to score
        }?.toMap().orEmpty()
        return CloudReviewRecord(
            id = doc.str("id", doc.id),
            garageId = doc.str("garageId"),
            review = GarageReview(
                id = doc.str("id", doc.id),
                userId = doc.str("userId"),
                rating = doc.intVal("rating", 5),
                comment = doc.str("comment"),
                date = doc.str("date", DateUtils.todayIso()),
                subRatings = subMap,
                purchasedOrServicedTag = doc.str("purchasedOrServicedTag"),
                photos = doc.strList("photos"),
                isVerifiedCustomer = doc.boolVal("isVerifiedCustomer")
            )
        )
    }

    // ---- Chats ----
    fun chatToMap(uid: String, chat: CloudChatRecord): Map<String, Any> = mapOf(
        "id" to chat.id.take(100),
        "userId" to uid,
        "channelType" to chat.channelType,
        "targetId" to chat.targetId.take(100),
        "unreadCount" to chat.unreadCount.coerceAtLeast(0),
        "messages" to chat.messages.takeLast(300).map { m ->
            mapOf(
                "id" to m.id,
                "senderId" to m.senderId,
                "text" to m.text,
                "timestamp" to m.timestamp
            )
        },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToChat(doc: DocumentSnapshot): CloudChatRecord? {
        if (!doc.exists()) return null
        val messages = doc.mapList("messages").map { m ->
            ChatMessage(
                id = m.mStr("id", "cm"),
                senderId = m.mStr("senderId"),
                text = m.mStr("text"),
                timestamp = m.mStr("timestamp", "Just now")
            )
        }
        return CloudChatRecord(
            id = doc.str("id", doc.id),
            channelType = doc.str("channelType", "dm"),
            targetId = doc.str("targetId"),
            unreadCount = doc.intVal("unreadCount"),
            messages = messages
        )
    }

    // ---- Bookings & Orders ----
    fun bookingToMap(uid: String, b: ServiceBooking): Map<String, Any> = mapOf(
        "id" to b.id.take(80),
        "userId" to uid,
        "recordType" to "booking",
        "garageId" to b.garageId.take(80),
        "garageName" to b.garageName.take(140),
        "city" to b.city.take(80),
        "bookingType" to b.bookingType.name,
        "vehicleId" to (b.vehicleId ?: "").take(80),
        "vehicleName" to b.vehicleName.take(140),
        "packageOrModel" to b.packageOrModel.take(200),
        "dateLabel" to b.dateLabel.take(60),
        "timeSlot" to b.timeSlot.take(40),
        "estimatedInr" to b.estimatedInr.coerceAtLeast(0),
        "notes" to b.notes.take(500),
        "status" to b.status.name,
        "createdAtLabel" to b.createdAt.take(60),
        "items" to emptyList<Map<String, Any>>(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun orderToMap(uid: String, o: StoreOrder): Map<String, Any> = mapOf(
        "id" to o.id.take(80),
        "userId" to uid,
        "recordType" to "order",
        "garageId" to "",
        "garageName" to (o.items.firstOrNull()?.storeName ?: "RideCircle Store").take(140),
        "city" to o.deliveryCity.take(80),
        "bookingType" to "ORDER",
        "vehicleId" to "",
        "vehicleName" to "",
        "packageOrModel" to "",
        "dateLabel" to o.placedAt.take(60),
        "timeSlot" to "",
        "estimatedInr" to o.totalInr.coerceAtLeast(0),
        "notes" to "",
        "status" to o.status.name,
        "createdAtLabel" to o.placedAt.take(60),
        "items" to o.items.take(50).map { i ->
            mapOf(
                "id" to i.id,
                "storeId" to i.storeId,
                "storeName" to i.storeName,
                "itemTitle" to i.itemTitle,
                "variant" to i.variant,
                "priceInr" to i.priceInr,
                "quantity" to i.quantity,
                "photoUrl" to i.photoUrl,
                "isClubMerch" to i.isClubMerch
            )
        },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun docToBookingOrOrder(doc: DocumentSnapshot): Pair<ServiceBooking?, StoreOrder?> {
        if (!doc.exists()) return null to null
        val recType = doc.str("recordType", "booking")
        return if (recType == "order") {
            val items = doc.mapList("items").map { m ->
                CartItem(
                    id = m.mStr("id", "ci"),
                    storeId = m.mStr("storeId"),
                    storeName = m.mStr("storeName"),
                    itemTitle = m.mStr("itemTitle"),
                    variant = m.mStr("variant", "Standard"),
                    priceInr = m.mInt("priceInr"),
                    quantity = m.mInt("quantity", 1),
                    photoUrl = m.mStr("photoUrl"),
                    isClubMerch = m.mBool("isClubMerch")
                )
            }
            val st = runCatching { OrderStatus.valueOf(doc.str("status", "PLACED")) }.getOrDefault(OrderStatus.PLACED)
            null to StoreOrder(
                id = doc.str("id", doc.id),
                items = items,
                totalInr = doc.intVal("estimatedInr"),
                deliveryCity = doc.str("city"),
                status = st,
                placedAt = doc.str("createdAtLabel", "Synced")
            )
        } else {
            val bType = runCatching { BookingType.valueOf(doc.str("bookingType", "SERVICE")) }.getOrDefault(BookingType.SERVICE)
            val bStatus = runCatching { BookingStatus.valueOf(doc.str("status", "REQUESTED")) }.getOrDefault(BookingStatus.REQUESTED)
            ServiceBooking(
                id = doc.str("id", doc.id),
                garageId = doc.str("garageId"),
                garageName = doc.str("garageName"),
                city = doc.str("city"),
                bookingType = bType,
                vehicleId = doc.str("vehicleId").ifBlank { null },
                vehicleName = doc.str("vehicleName"),
                packageOrModel = doc.str("packageOrModel"),
                dateLabel = doc.str("dateLabel"),
                timeSlot = doc.str("timeSlot"),
                estimatedInr = doc.intVal("estimatedInr"),
                notes = doc.str("notes"),
                status = bStatus,
                createdAt = doc.str("createdAtLabel", "Synced")
            ) to null
        }
    }

    // ---- Media Backup ----
    fun mediaToMap(uid: String, entityType: String, entityId: String, prepared: PreparedMediaUpload): Map<String, Any> = mapOf(
        "id" to prepared.mediaId.take(80),
        "userId" to uid,
        "entityType" to entityType.take(30),
        "entityId" to entityId.take(80),
        "mimeType" to prepared.mimeType,
        "dataUrl" to prepared.dataUrl,
        "width" to prepared.width.coerceIn(1, 4096),
        "height" to prepared.height.coerceIn(1, 4096),
        "sizeBytes" to prepared.sizeBytes.coerceIn(1, 300000),
        "createdAt" to FieldValue.serverTimestamp()
    )

    fun docToMedia(doc: DocumentSnapshot): CloudMediaRecord? {
        if (!doc.exists()) return null
        return CloudMediaRecord(
            id = doc.str("id", doc.id),
            entityType = doc.str("entityType", "post"),
            entityId = doc.str("entityId"),
            mimeType = doc.str("mimeType", "image/jpeg"),
            dataUrl = doc.str("dataUrl"),
            width = doc.intVal("width", 1),
            height = doc.intVal("height", 1),
            sizeBytes = doc.intVal("sizeBytes", 1)
        )
    }
}
