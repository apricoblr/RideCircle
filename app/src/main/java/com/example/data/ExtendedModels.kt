package com.example.data

enum class DocumentType(val label: String) {
    RC("Registration (RC)"),
    INSURANCE("Insurance Policy"),
    PUC("PUC Certificate"),
    LICENSE("Driving License"),
    SERVICE_BILL("Service Invoice"),
    WARRANTY("Warranty / Receipt")
}

data class VehicleDocument(
    val id: String,
    val vehicleId: String,
    val type: DocumentType,
    val title: String,
    val referenceNo: String,
    val expiryDate: String = "",
    val attachmentUri: String = "",
    val notes: String = ""
)

enum class BicycleComponent(val label: String, val defaultIntervalKm: Int) {
    CHAIN("Chain Wear & Wax/Lube", 1500),
    TYRE_SEALANT("Tubeless Sealant & PSI", 1200),
    BRAKE_PADS("Disc Brake Pads & Bleed", 2000),
    FORK_SHOCK("Fork / Suspension Service", 2500),
    DRIVETRAIN("Derailleur & Cassette Tune", 1000),
    WHEEL_TRUING("Wheel Truing & Spoke Tension", 3000)
}

data class BicycleCareLog(
    val id: String,
    val vehicleId: String,
    val component: BicycleComponent,
    val odometerKm: Int,
    val nextDueKm: Int,
    val frontPsi: Int = 45,
    val rearPsi: Int = 50,
    val elevationGainM: Int = 0,
    val avgCadenceRpm: Int = 0,
    val date: String = "2026-11-21",
    val notes: String = ""
)

data class IceContact(
    val id: String,
    val name: String,
    val relation: String,
    val phone: String,
    val isPrimary: Boolean = false
)

data class IceProfile(
    val bloodGroup: String = "O+",
    val allergies: String = "None known",
    val medicalNotes: String = "Wear full-face helmet; check emergency card before moving.",
    val crashDetectionEnabled: Boolean = true,
    val contacts: List<IceContact> = listOf(
        IceContact("ice1", "Priya Menon", "Spouse / Emergency", "+91 98450 11223", isPrimary = true),
        IceContact("ice2", "Vikram Rao", "Ride Captain", "+91 98801 44556", isPrimary = false)
    )
)

enum class BookingType(val label: String) {
    SERVICE("Service Appointment"),
    TEST_RIDE("Test Ride")
}

enum class BookingStatus(val label: String) {
    REQUESTED("Requested"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

data class ServiceBooking(
    val id: String,
    val garageId: String,
    val garageName: String,
    val city: String,
    val bookingType: BookingType,
    val vehicleId: String?,
    val vehicleName: String,
    val packageOrModel: String,
    val dateLabel: String,
    val timeSlot: String,
    val estimatedInr: Int,
    val notes: String = "",
    val status: BookingStatus = BookingStatus.REQUESTED,
    val createdAt: String = "Just now"
)

data class CartItem(
    val id: String,
    val storeId: String,
    val storeName: String,
    val itemTitle: String,
    val variant: String = "Standard",
    val priceInr: Int,
    val quantity: Int = 1,
    val photoUrl: String = "",
    val isClubMerch: Boolean = false
)

enum class OrderStatus(val label: String) {
    PLACED("Placed"),
    PACKED("Packed & Verified"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered")
}

data class StoreOrder(
    val id: String,
    val items: List<CartItem>,
    val totalInr: Int,
    val deliveryCity: String,
    val status: OrderStatus = OrderStatus.PLACED,
    val placedAt: String = "Just now"
)

data class DirectMessageThread(
    val id: String,
    val participantId: String,
    val messages: List<ChatMessage>,
    val unreadCount: Int = 0
)

data class PollOption(
    val id: String,
    val label: String,
    val voterIds: List<String> = emptyList()
)

data class GroupPoll(
    val id: String,
    val groupId: String,
    val question: String,
    val options: List<PollOption>,
    val createdByRiderId: String,
    val closesLabel: String = "Closes Fri 8:00 PM"
)

data class RouteWeatherAdvisory(
    val condition: String,
    val tempRangeC: String,
    val windKmh: String,
    val visibilityNote: String,
    val advisoryBanner: String,
    val isCaution: Boolean
)

object ExtendedMockData {
    val initialDocuments: List<VehicleDocument> = listOf(
        VehicleDocument(
            id = "doc1",
            vehicleId = "v1",
            type = DocumentType.RC,
            title = "Smart Card RC",
            referenceNo = "KA-01-MX-4520",
            expiryDate = "2039-03-15",
            notes = "RTO Bengaluru Central — Digital DigiLocker verified"
        ),
        VehicleDocument(
            id = "doc2",
            vehicleId = "v1",
            type = DocumentType.INSURANCE,
            title = "Comprehensive Zero-Dep Policy",
            referenceNo = "ACKO-2W-994812",
            expiryDate = "2026-12-08",
            notes = "Includes RSA towing + engine protection"
        ),
        VehicleDocument(
            id = "doc3",
            vehicleId = "v1",
            type = DocumentType.PUC,
            title = "BS6 Emission PUC",
            referenceNo = "KA-PUC-77821",
            expiryDate = "2026-12-12",
            notes = "Valid across Karnataka & NH corridors"
        ),
        VehicleDocument(
            id = "doc4",
            vehicleId = "v3",
            type = DocumentType.WARRANTY,
            title = "Carbon Frame Lifetime Warranty",
            referenceNo = "TREK-IND-88241",
            expiryDate = "Lifetime",
            notes = "Registered with BumsOnTheSaddle Bengaluru"
        )
    )

    val initialBicycleCareLogs: List<BicycleCareLog> = listOf(
        BicycleCareLog(
            id = "bcl1",
            vehicleId = "v3",
            component = BicycleComponent.CHAIN,
            odometerKm = 1820,
            nextDueKm = 3000,
            frontPsi = 38,
            rearPsi = 42,
            elevationGainM = 940,
            avgCadenceRpm = 84,
            date = "2026-11-12",
            notes = "Hot-melt paraffin wax refresh, 0.25% wear checked with Park Tool CC-4"
        ),
        BicycleCareLog(
            id = "bcl2",
            vehicleId = "v3",
            component = BicycleComponent.TYRE_SEALANT,
            odometerKm = 1650,
            nextDueKm = 2850,
            frontPsi = 38,
            rearPsi = 42,
            elevationGainM = 620,
            avgCadenceRpm = 81,
            date = "2026-10-28",
            notes = "Topped up 60ml Stan's NoTubes tubeless sealant front & rear"
        ),
        BicycleCareLog(
            id = "bcl3",
            vehicleId = "v3",
            component = BicycleComponent.BRAKE_PADS,
            odometerKm = 1400,
            nextDueKm = 3400,
            frontPsi = 40,
            rearPsi = 44,
            elevationGainM = 1120,
            avgCadenceRpm = 86,
            date = "2026-10-05",
            notes = "Shimano L05A resin finned pads installed + hydraulic bleed"
        )
    )

    val initialBookings: List<ServiceBooking> = listOf(
        ServiceBooking(
            id = "bk1",
            garageId = "gar1",
            garageName = "Apex Moto & Cycle Works",
            city = "Bengaluru",
            bookingType = BookingType.SERVICE,
            vehicleId = "v1",
            vehicleName = "Himalayan 450 Kamet",
            packageOrModel = "10,000 km Major Service + Chain Kit Check",
            dateLabel = "Sat, 28 Nov 2026",
            timeSlot = "09:30 AM",
            estimatedInr = 3850,
            notes = "Check auxiliary light relay and front brake lever play.",
            status = BookingStatus.CONFIRMED,
            createdAt = "Yesterday"
        )
    )

    val initialOrders: List<StoreOrder> = listOf(
        StoreOrder(
            id = "ord1",
            items = listOf(
                CartItem(
                    id = "ci_hist_1",
                    storeId = "gar2",
                    storeName = "RiderX Gear & Mods",
                    itemTitle = "Motul C2 Chain Lube + Brush Combo",
                    variant = "400ml Twin Pack",
                    priceInr = 1290,
                    quantity = 1
                )
            ),
            totalInr = 1290,
            deliveryCity = "Bengaluru",
            status = OrderStatus.DISPATCHED,
            placedAt = "2 days ago"
        )
    )

    val initialDirectMessages: List<DirectMessageThread> = listOf(
        DirectMessageThread(
            id = "dm_r2",
            participantId = "r2",
            unreadCount = 1,
            messages = listOf(
                ChatMessage("dm_m1", "r2", "Hey! Are you bringing the Himalayan or the gravel cycle for Sunday's Nandi climb?", "Yesterday, 7:15 PM"),
                ChatMessage("dm_m2", MockData.CURRENT_USER_ID, "Bringing the Himalayan for the highway sweep! Let's regroup at Devanahalli toll.", "Yesterday, 7:22 PM"),
                ChatMessage("dm_m3", "r2", "Awesome, I'll carry the spare tyre inflator and intercom charger.", "Today, 8:40 AM")
            )
        ),
        DirectMessageThread(
            id = "dm_r3",
            participantId = "r3",
            unreadCount = 0,
            messages = listOf(
                ChatMessage("dm_m4", "r3", "Just saw your Coorg travelogue — those mist photos at Mandalpatti are unreal!", "2 days ago"),
                ChatMessage("dm_m5", MockData.CURRENT_USER_ID, "Thanks! Exported the GPX too if your club wants to ride it next weekend.", "2 days ago")
            )
        )
    )

    val initialGroupPolls: List<GroupPoll> = listOf(
        GroupPoll(
            id = "poll1",
            groupId = "g1",
            question = "Next Sunday Dawn Breakfast Ride — Pick the Route!",
            options = listOf(
                PollOption("po1", "Nandi Hills -> Gudibande Loop (165 km)", listOf("r2", "r3", "r4")),
                PollOption("po2", "DD Hills & Tumkur Twisties (190 km)", listOf("r5", "r6")),
                PollOption("po3", "Kanakapura -> Mekedatu Backroads (210 km)", listOf("r7"))
            ),
            createdByRiderId = "r2",
            closesLabel = "Closes Fri 9:00 PM"
        ),
        GroupPoll(
            id = "poll2",
            groupId = "g2",
            question = "Saturday Peloton & Gravel Tempo Roll-Out Time?",
            options = listOf(
                PollOption("po4", "05:15 AM — Beat traffic & climb cool", listOf("r2", "r8")),
                PollOption("po5", "06:00 AM — Easier sunrise start", listOf("r3"))
            ),
            createdByRiderId = "r1",
            closesLabel = "Closes Fri 7:00 PM"
        )
    )

    fun weatherAdvisoryForRoute(route: String, difficulty: RideDifficulty): RouteWeatherAdvisory {
        val lower = route.lowercase()
        return when {
            lower.contains("hills") || lower.contains("ghat") || lower.contains("coorg") || lower.contains("leh") || lower.contains("ladakh") -> {
                RouteWeatherAdvisory(
                    condition = "Early Morning Mist & Cool Ghats",
                    tempRangeC = "14°C – 24°C",
                    windKmh = "16 km/h crosswind",
                    visibilityNote = "Patchy ridge fog before 7:30 AM — keep aux/DRL lights on.",
                    advisoryBanner = "Pack thermal/wind liner & anti-fog visor insert.",
                    isCaution = true
                )
            }
            lower.contains("coastal") || lower.contains("goa") || lower.contains("konkan") || lower.contains("munnar") -> {
                RouteWeatherAdvisory(
                    condition = "Humid with Passing Coastal Showers",
                    tempRangeC = "24°C – 32°C",
                    windKmh = "20 km/h breeze",
                    visibilityNote = "Wet tarmac sections possible near ghat hairpins.",
                    advisoryBanner = "Carry waterproof rain shell & hydrate every 45 mins.",
                    isCaution = true
                )
            }
            else -> {
                RouteWeatherAdvisory(
                    condition = "Clear Dawn Highway Conditions",
                    tempRangeC = "19°C – 29°C",
                    windKmh = "10 km/h light",
                    visibilityNote = "High visibility • Dry tarmac across main corridor.",
                    advisoryBanner = if (difficulty == RideDifficulty.CHALLENGING || difficulty == RideDifficulty.EXTREME) {
                        "High-exertion route: carry extra electrolytes & puncture kit."
                    } else {
                        "Ideal conditions for group formation & scenic cruising."
                    },
                    isCaution = false
                )
            }
        }
    }
}
