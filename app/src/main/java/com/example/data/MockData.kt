package com.example.data

object MockData {
    const val CURRENT_USER_ID = "u1"
    const val TODAY_ISO = "2026-11-13"

    const val DEFAULT_MOCK_USER_BIO =
        "Western Ghats dawn chaser & weekend trail hunter. Riding a Himalayan 450 and shredding gravel on a Trek Checkpoint across South India."
    const val DEFAULT_MOCK_USER_EMERGENCY_CONTACT = "+91 98450 11223 (Priya)"
    const val DEFAULT_MOCK_USER_FOLLOWERS = 418
    val DEFAULT_MOCK_USER_SOCIAL_URLS: Set<String> = setOf(
        "https://instagram.com/arjun.rides.blr",
        "https://www.strava.com/athletes/arjunmenon",
        "https://youtube.com/@arjunmotovlogs"
    )

    fun isLegacyMockBio(bio: String): Boolean {
        val clean = bio.trim()
        return clean.equals(DEFAULT_MOCK_USER_BIO, ignoreCase = true)
    }

    fun isLegacyMockEmergencyContact(contact: String): Boolean {
        val clean = contact.trim()
        return clean.equals(DEFAULT_MOCK_USER_EMERGENCY_CONTACT, ignoreCase = true)
    }

    fun stripLegacyMockSocialLinks(links: Map<String, String>): Map<String, String> =
        links.filterValues { url ->
            url.trim().lowercase() !in DEFAULT_MOCK_USER_SOCIAL_URLS
        }

    val riders: List<Rider> = listOf(
        Rider(
            id = "u1",
            name = "Arjun Menon",
            city = "Bengaluru",
            avatarInitials = "AM",
            avatarUrl = "rc://rider_arjun",
            bio = DEFAULT_MOCK_USER_BIO,
            vehicleSummary = "RE Himalayan 450 • Trek Checkpoint SL 6",
            riderStyle = "ADV & Gravel",
            followersCount = DEFAULT_MOCK_USER_FOLLOWERS,
            followingCount = 192,
            bloodGroup = "O+",
            emergencyContact = DEFAULT_MOCK_USER_EMERGENCY_CONTACT,
            totalKm = 18420,
            ridesCount = 46,
            ridesLed = 11,
            statesCovered = 9,
            longestRideKm = 1840,
            currentStreakWeeks = 6,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/arjun.rides.blr",
                "strava" to "https://www.strava.com/athletes/arjunmenon",
                "youtube" to "https://youtube.com/@arjunmotovlogs"
            )
        ),
        Rider(
            id = "u2",
            name = "Vikram Rathore",
            city = "Bengaluru",
            avatarInitials = "VR",
            avatarUrl = "rc://rider_vikram",
            bio = "Road captain for Bangalore Bullets. Caffeine, twisties, and classic thumpers.",
            vehicleSummary = "RE Interceptor 650 • Triumph Tiger 900",
            riderStyle = "Touring",
            followersCount = 690,
            followingCount = 240,
            isFollowed = true,
            totalKm = 24800,
            ridesCount = 64,
            ridesLed = 28,
            statesCovered = 14,
            longestRideKm = 2450,
            currentStreakWeeks = 9,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/vikram.thumper",
                "whatsapp" to "https://wa.me/919845022334",
                "youtube" to "https://youtube.com/@vikramrides"
            )
        ),
        Rider(
            id = "u3",
            name = "Meera Deshmukh",
            city = "Pune",
            avatarInitials = "MD",
            avatarUrl = "rc://rider_meera",
            bio = "Track day junkie & weekend canyon carver. Mulshi before 7 AM is therapy.",
            vehicleSummary = "KTM RC 390 • Specialized Allez Sprint",
            riderStyle = "Track & Sport",
            followersCount = 812,
            followingCount = 310,
            isFollowed = true,
            totalKm = 16200,
            ridesCount = 52,
            ridesLed = 15,
            statesCovered = 7,
            longestRideKm = 1280,
            currentStreakWeeks = 5,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/meera.apex",
                "strava" to "https://www.strava.com/athletes/meeradeshmukh",
                "x" to "https://x.com/meeradeshmukh"
            )
        ),
        Rider(
            id = "u4",
            name = "Kabir Gill",
            city = "Chandigarh",
            avatarInitials = "KG",
            avatarUrl = "rc://rider_kabir",
            bio = "High-altitude pass collector. Spiti, Zanskar, and everything above 14,000 ft.",
            vehicleSummary = "BMW R 1250 GS • Canyon Grizl CF SL 6",
            riderStyle = "Expedition",
            followersCount = 1120,
            followingCount = 185,
            isFollowed = true,
            totalKm = 34100,
            ridesCount = 78,
            ridesLed = 31,
            statesCovered = 19,
            longestRideKm = 3200,
            currentStreakWeeks = 12,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/kabir.highpasses",
                "youtube" to "https://youtube.com/@kabirspiti",
                "strava" to "https://www.strava.com/athletes/kabirgill"
            )
        ),
        Rider(
            id = "u5",
            name = "Rohan Shetty",
            city = "Bengaluru",
            avatarInitials = "RS",
            avatarUrl = "rc://rider_rohan",
            bio = "Singletrack, gravel climbs, and trail sweeps. Deccan Gravel & MTB Collective trail marshal.",
            vehicleSummary = "Trek Fuel EX 8 XT • Giant Revolt Advanced 2",
            riderStyle = "MTB & Gravel",
            followersCount = 530,
            followingCount = 210,
            isFollowed = false,
            totalKm = 14900,
            ridesCount = 39,
            ridesLed = 18,
            statesCovered = 6,
            longestRideKm = 980,
            currentStreakWeeks = 4
        ),
        Rider(
            id = "u6",
            name = "Ananya Iyer",
            city = "Chennai",
            avatarInitials = "AI",
            avatarUrl = "rc://rider_ananya",
            bio = "ECR sunrise runs and Kari track days. Smooth lines over loud pipes.",
            vehicleSummary = "Kawasaki Ninja ZX-4R",
            riderStyle = "Sport",
            followersCount = 475,
            followingCount = 164,
            isFollowed = true,
            totalKm = 12450,
            ridesCount = 33,
            ridesLed = 7,
            statesCovered = 5,
            longestRideKm = 860,
            currentStreakWeeks = 3
        ),
        Rider(
            id = "u7",
            name = "Siddharth Nair",
            city = "Kochi",
            avatarInitials = "SN",
            avatarUrl = "rc://rider_sid",
            bio = "Monsoon rider from Kerala. Munnar hairpins and coastal backroads.",
            vehicleSummary = "Honda CB500X • Polygon Tambora G7",
            riderStyle = "Touring",
            followersCount = 360,
            followingCount = 190,
            totalKm = 19300,
            ridesCount = 49,
            ridesLed = 12,
            statesCovered = 8,
            longestRideKm = 1650,
            currentStreakWeeks = 7
        ),
        Rider(
            id = "u8",
            name = "Devika Kapoor",
            city = "Delhi",
            avatarInitials = "DK",
            avatarUrl = "rc://rider_devika",
            bio = "Motorsport & cycling photographer and vintage steel frame enthusiast. Always carrying two lenses in my bar bag.",
            vehicleSummary = "Triumph Bonneville T120 • Specialized Tarmac SL8",
            riderStyle = "Cruiser & Road",
            followersCount = 920,
            followingCount = 278,
            totalKm = 15800,
            ridesCount = 41,
            ridesLed = 9,
            statesCovered = 11,
            longestRideKm = 1420,
            currentStreakWeeks = 4
        ),
        Rider(
            id = "u9",
            name = "Karthik Reddy",
            city = "Hyderabad",
            avatarInitials = "KR",
            avatarUrl = "rc://rider_karthik",
            bio = "Deccan highway mile-muncher & DIY wrencher.",
            vehicleSummary = "Suzuki V-Strom 650 XT",
            riderStyle = "ADV Touring",
            followersCount = 290,
            followingCount = 145,
            totalKm = 21600,
            ridesCount = 54,
            ridesLed = 14,
            statesCovered = 10,
            longestRideKm = 2100,
            currentStreakWeeks = 8
        ),
        Rider(
            id = "u10",
            name = "Zoya Merchant",
            city = "Mumbai",
            avatarInitials = "ZM",
            avatarUrl = "rc://rider_zoya",
            bio = "Konkan coast runs, Sunday coffee meets, and vintage Vespas.",
            vehicleSummary = "Ducati Scrambler Icon • Bianchi Oltre Comp",
            riderStyle = "Cafe & Peloton",
            followersCount = 640,
            followingCount = 295,
            totalKm = 11300,
            ridesCount = 29,
            ridesLed = 6,
            statesCovered = 5,
            longestRideKm = 790,
            currentStreakWeeks = 2
        ),
        Rider(
            id = "u11",
            name = "Pranav Joshi",
            city = "Bengaluru",
            avatarInitials = "PJ",
            avatarUrl = "rc://rider_pranav",
            bio = "Sweeper on every long ride. First-aid certified and always carrying a tyre inflator.",
            vehicleSummary = "KTM 390 Adventure",
            riderStyle = "ADV",
            followersCount = 315,
            followingCount = 220,
            totalKm = 17500,
            ridesCount = 57,
            ridesLed = 8,
            statesCovered = 9,
            longestRideKm = 1560,
            currentStreakWeeks = 10
        ),
        Rider(
            id = "u12",
            name = "Harshvardhan Singh",
            city = "Jaipur",
            avatarInitials = "HS",
            avatarUrl = "rc://rider_harsh",
            bio = "Desert rallies, Sambhar salt flat sprints, and gravel endurance builds.",
            vehicleSummary = "Canyon Grail CF SL 7 • Hero XPulse 200 4V",
            riderStyle = "Gravel & Rally",
            followersCount = 580,
            followingCount = 198,
            totalKm = 22900,
            ridesCount = 47,
            ridesLed = 19,
            statesCovered = 12,
            longestRideKm = 1920,
            currentStreakWeeks = 6
        )
    ) + MockCommunityExpansion.extraRiders

    val groups: List<Group> = listOf(
        Group(
            id = "g1",
            name = "Bangalore Bullets",
            type = GroupType.BIKE,
            privacy = GroupPrivacy.PUBLIC,
            city = "Bengaluru",
            memberCount = 428,
            coverImage = "rc://group_bullets",
            description = "Bengaluru's longest-running Sunday morning motorcycle brotherhood. From Nandi breakfasts to multi-state Western Ghats tours.",
            rules = listOf(
                "Full riding gear (DOT/ECE helmet, jacket, gloves, boots) is mandatory.",
                "Maintain staggered formation and never overtake the Road Captain.",
                "Zero tolerance for alcohol or rash riding during group runs."
            ),
            adminIds = listOf("u1", "u2"),
            roadCaptainIds = listOf("u2", "u11"),
            sweeperIds = listOf("u11"),
            memberIds = listOf("u1", "u2", "u5", "u9", "u11"),
            pendingRequestRiderIds = listOf("u6", "u10"),
            unreadCount = 3,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/bangalorebullets.club",
                "whatsapp" to "https://wa.me/919845099881",
                "youtube" to "https://youtube.com/@bangalorebullets"
            )
        ),
        Group(
            id = "g2",
            name = "Deccan Gravel & MTB Collective",
            type = GroupType.BICYCLE,
            privacy = GroupPrivacy.PRIVATE,
            city = "Bengaluru",
            memberCount = 264,
            coverImage = "rc://group_gravel_mtb",
            description = "Gravel trail seekers, bikepackers, and MTB singletrack riders across Sakleshpur, Coorg, and Chikmagalur estates.",
            rules = listOf(
                "Helmet, hydration & spare tube / tubeless plug kit mandatory.",
                "Leave no trace on forest and estate trails.",
                "Always wait for the rider behind you at every fork."
            ),
            adminIds = listOf("u5", "u1"),
            roadCaptainIds = listOf("u5"),
            sweeperIds = listOf("u12"),
            memberIds = listOf("u1", "u5", "u7", "u12"),
            pendingRequestRiderIds = listOf("u4"),
            unreadCount = 5,
            socialLinks = mapOf(
                "strava" to "https://www.strava.com/clubs/deccangravel",
                "instagram" to "https://instagram.com/deccangravelmtb",
                "telegram" to "https://t.me/deccangravel"
            )
        ),
        Group(
            id = "g3",
            name = "Sunday Sprinters",
            type = GroupType.MIXED,
            privacy = GroupPrivacy.PUBLIC,
            city = "Pune",
            memberCount = 612,
            coverImage = "rc://group_sprinters",
            description = "Early-bird road cyclists & superbikes hitting Lavasa, Tamhini, and Lonavala for crisp sunrise runs and filter coffee.",
            rules = listOf(
                "Roll-out sharp at 6:00 AM from Chandni Chowk.",
                "Keep exhaust noise respectful near villages.",
                "Share live location pin in group chat before departure."
            ),
            adminIds = listOf("u3", "u10"),
            roadCaptainIds = listOf("u3"),
            sweeperIds = listOf("u10"),
            memberIds = listOf("u3", "u8", "u10"),
            unreadCount = 0,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/sundaysprinterspune",
                "strava" to "https://www.strava.com/clubs/sundaysprinters"
            )
        ),
        Group(
            id = "g4",
            name = "Himalayan Riders India",
            type = GroupType.BIKE,
            privacy = GroupPrivacy.PUBLIC,
            city = "Chandigarh",
            memberCount = 1140,
            coverImage = "rc://group_himalayan",
            description = "Pan-India ADV collective for Himalayan 411/450, XPulse, and GS riders planning Ladakh, Spiti, and Northeast expeditions.",
            rules = listOf(
                "Carry basic puncture kit, spare clutch cable, and medical kit.",
                "Acclimatize responsibly on rides above 11,000 ft.",
                "Help fellow riders regardless of badge or displacement."
            ),
            adminIds = listOf("u4"),
            roadCaptainIds = listOf("u4", "u1"),
            sweeperIds = listOf("u11"),
            memberIds = listOf("u1", "u4", "u7", "u9", "u11"),
            unreadCount = 2
        ),
        Group(
            id = "g5",
            name = "Konkan Peloton & Roadies",
            type = GroupType.BICYCLE,
            privacy = GroupPrivacy.PUBLIC,
            city = "Mumbai",
            memberCount = 518,
            coverImage = "rc://group_peloton",
            description = "Road cyclists, endurance riders, and folding tourers cruising Worli Sea Face, Coastal Konkan, and Mahabaleshwar climbs.",
            rules = listOf(
                "Front & rear lights mandatory on pre-dawn rollouts.",
                "Call out potholes and hold steady double-paceline gaps.",
                "Respect sweeper regroups at ferry jetties and climbs."
            ),
            adminIds = listOf("u10", "u8"),
            roadCaptainIds = listOf("u10"),
            sweeperIds = listOf("u3"),
            memberIds = listOf("u3", "u8", "u10"),
            unreadCount = 0
        ),
        Group(
            id = "g6",
            name = "Track Day Club",
            type = GroupType.MIXED,
            privacy = GroupPrivacy.PRIVATE,
            city = "Chennai",
            memberCount = 189,
            coverImage = "rc://group_track",
            description = "Closed-circuit enthusiasts running MMRT Chennai & Kari Motor Speedway Coimbatore. Telemetry, braking drills, and lap timers.",
            rules = listOf(
                "FMSCI one-event or annual license required for open sessions.",
                "Full leather suit / Snell-rated helmet mandatory on tarmac.",
                "Attend the 7:30 AM pit-lane safety briefing."
            ),
            adminIds = listOf("u6", "u3"),
            roadCaptainIds = listOf("u6"),
            sweeperIds = listOf("u9"),
            memberIds = listOf("u3", "u6", "u9"),
            unreadCount = 0
        )
    )

    val rides: List<Ride> = listOf(
        Ride(
            id = "r1",
            groupId = "g1",
            organiserId = "u2",
            title = "Nandi Sunrise & Lepakshi Breakfast Run",
            route = "Hebbal -> Devanahalli -> Nandi Base -> Lepakshi -> Hebbal",
            dateLabel = "Sun, 15 Nov 2026",
            timeLabel = "05:45 AM",
            meetingPoint = "Esteem Mall Service Road, Hebbal",
            distanceKm = 215,
            difficulty = RideDifficulty.EASY,
            ridingStyle = "Cruising (80-95 km/h)",
            costEstimateInr = 750,
            waypoints = listOf(
                Waypoint("w1", "Esteem Mall Flag-Off", WaypointType.CHECKPOINT, 0, "05:45 AM"),
                Waypoint("w2", "IOCL Highway Fuel Stop", WaypointType.FUEL, 42, "06:30 AM"),
                Waypoint("w3", "Nandi Foothills Viewpoint", WaypointType.REST, 64, "07:05 AM"),
                Waypoint("w4", "APTDC Haritha Lepakshi Breakfast", WaypointType.FOOD, 125, "08:30 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u2", RsvpStatus.GOING),
                RideParticipant("u11", RsvpStatus.GOING),
                RideParticipant("u9", RsvpStatus.MAYBE),
                RideParticipant("u5", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c1", "Full tank fuel before Esteem Mall", true),
                ChecklistItem("c2", "ECE/DOT helmet & armoured jacket", true),
                ChecklistItem("c3", "Carry ₹500 cash for highway toll/tea", false),
                ChecklistItem("c4", "Check tyre pressure (32/36 PSI)", false)
            ),
            spotsLeft = 7,
            status = RideStatus.UPCOMING,
            durationLabel = "5h 30m",
            coverImage = "rc://ride_nandi",
            liveRiderDots = listOf(
                LiveRiderDot("u2", 0.72f, 0.0f, 78),
                LiveRiderDot("u1", 0.64f, -0.04f, 76),
                LiveRiderDot("u5", 0.58f, 0.05f, 74),
                LiveRiderDot("u11", 0.38f, -0.02f, 54, isFallingBehind = true)
            )
        ),
        Ride(
            id = "r2",
            groupId = "g2",
            organiserId = "u5",
            title = "Sakleshpur Coffee Estate Gravel & MTB Century",
            route = "Sakleshpur -> Bisle Ghat -> Kukke Spur -> Sakleshpur",
            dateLabel = "Sat, 21 Nov 2026",
            timeLabel = "05:30 AM",
            meetingPoint = "Sakleshpur Trailhead Coffee Barn",
            distanceKm = 95,
            difficulty = RideDifficulty.CHALLENGING,
            ridingStyle = "Gravel & MTB Singletrack",
            costEstimateInr = 1200,
            waypoints = listOf(
                Waypoint("w5", "Sakleshpur Peloton Rollout", WaypointType.CHECKPOINT, 0, "05:30 AM"),
                Waypoint("w6", "Kukke Spur Hydration & Chai", WaypointType.FOOD, 28, "07:05 AM"),
                Waypoint("w7", "Bisle Estate Creek Crossing", WaypointType.REST, 54, "08:45 AM"),
                Waypoint("w8", "Manjarabad Loop Finish", WaypointType.REST, 95, "11:15 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u5", RsvpStatus.GOING),
                RideParticipant("u12", RsvpStatus.GOING),
                RideParticipant("u7", RsvpStatus.MAYBE)
            ),
            checklist = listOf(
                ChecklistItem("c5", "Verify 30–34 PSI tubeless pressure & sealant", true),
                ChecklistItem("c6", "Pack mini pump & Dynaplug kit", false),
                ChecklistItem("c7", "Front light & Garmin Varia tail radar charged", true)
            ),
            spotsLeft = 4,
            status = RideStatus.UPCOMING,
            durationLabel = "5h 45m",
            coverImage = "rc://ride_bicycle_sakleshpur",
            liveRiderDots = listOf(
                LiveRiderDot("u5", 0.55f, 0.0f, 24),
                LiveRiderDot("u1", 0.48f, 0.03f, 22),
                LiveRiderDot("u12", 0.28f, -0.03f, 16, isFallingBehind = true)
            )
        ),
        Ride(
            id = "r3",
            groupId = "g4",
            organiserId = "u4",
            title = "Spiti Winter Pre-Closure Expedition",
            route = "Chandigarh -> Narkanda -> Chitkul -> Kaza -> Manali",
            dateLabel = "Thu, 26 Nov 2026",
            timeLabel = "06:00 AM",
            meetingPoint = "Timber Trail Resort Gate, Parwanoo",
            distanceKm = 1380,
            difficulty = RideDifficulty.EXTREME,
            ridingStyle = "High-Altitude ADV",
            costEstimateInr = 16500,
            waypoints = listOf(
                Waypoint("w9", "Parwanoo Flag-Off", WaypointType.CHECKPOINT, 0, "Day 1"),
                Waypoint("w10", "Narkanda Pine Ridge", WaypointType.REST, 175, "Day 1"),
                Waypoint("w11", "Powari Last Reliable Fuel", WaypointType.FUEL, 330, "Day 2"),
                Waypoint("w12", "Kaza Base Camp", WaypointType.FOOD, 540, "Day 3")
            ),
            participants = listOf(
                RideParticipant("u4", RsvpStatus.GOING),
                RideParticipant("u1", RsvpStatus.MAYBE),
                RideParticipant("u11", RsvpStatus.GOING),
                RideParticipant("u7", RsvpStatus.NO)
            ),
            checklist = listOf(
                ChecklistItem("c8", "Thermal base layers & heated grips test", false),
                ChecklistItem("c9", "5L auxiliary jerrycan strapped", false),
                ChecklistItem("c10", "Inner Line Permit printouts", false)
            ),
            spotsLeft = 3,
            status = RideStatus.UPCOMING,
            durationLabel = "6 Days",
            coverImage = "rc://ride_spiti"
        ),
        Ride(
            id = "r4",
            groupId = "g3",
            organiserId = "u3",
            title = "Tamhini Ghat Misty Dawn Loop",
            route = "Chandni Chowk -> Mulshi -> Tamhini -> Pali -> Lonavala",
            dateLabel = "Sun, 22 Nov 2026",
            timeLabel = "06:00 AM",
            meetingPoint = "Bavdhan Shell Pump, Pune",
            distanceKm = 240,
            difficulty = RideDifficulty.MODERATE,
            ridingStyle = "Spirited Cornering",
            costEstimateInr = 1100,
            waypoints = listOf(
                Waypoint("w13", "Shell Bavdhan Briefing", WaypointType.FUEL, 0, "06:00 AM"),
                Waypoint("w14", "Mulshi Dam Overlook", WaypointType.REST, 46, "07:00 AM"),
                Waypoint("w15", "Orchard Cafe Tamhini", WaypointType.FOOD, 92, "08:15 AM")
            ),
            participants = listOf(
                RideParticipant("u3", RsvpStatus.GOING),
                RideParticipant("u10", RsvpStatus.GOING),
                RideParticipant("u8", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c11", "Clear visor for early morning mist", true),
                ChecklistItem("c12", "Check brake pad wear", false)
            ),
            spotsLeft = 11,
            status = RideStatus.UPCOMING,
            durationLabel = "5h 00m",
            coverImage = "rc://ride_tamhini"
        ),
        Ride(
            id = "r5",
            groupId = "g1",
            organiserId = "u1",
            title = "BR Hills & Shivanasamudra Waterfall Loop",
            route = "Kanakapura Rd -> Malavalli -> Shivanasamudra -> BR Hills -> Maddur",
            dateLabel = "Sun, 29 Nov 2026",
            timeLabel = "05:30 AM",
            meetingPoint = "Silk Institute Metro Station, Kanakapura Rd",
            distanceKm = 340,
            difficulty = RideDifficulty.MODERATE,
            ridingStyle = "Twisty Forest Tarmac",
            costEstimateInr = 1250,
            waypoints = listOf(
                Waypoint("w16", "Silk Institute Metro Meet", WaypointType.CHECKPOINT, 0, "05:30 AM"),
                Waypoint("w17", "Malavalli BPCL Fuel", WaypointType.FUEL, 98, "07:10 AM"),
                Waypoint("w18", "Maddur Tiffany's Breakfast", WaypointType.FOOD, 140, "08:20 AM"),
                Waypoint("w19", "K. Gudi Tiger Reserve Gate", WaypointType.REST, 205, "10:15 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u2", RsvpStatus.GOING),
                RideParticipant("u11", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c13", "No honking inside BR Hills wildlife zone", true),
                ChecklistItem("c14", "Hydration bladder filled", true)
            ),
            spotsLeft = 9,
            status = RideStatus.UPCOMING,
            durationLabel = "8h 15m",
            coverImage = "rc://ride_brhills"
        ),
        Ride(
            id = "r6",
            groupId = "g5",
            organiserId = "u10",
            title = "Mandwa Ferry to Alibaug Coastal Peloton",
            route = "Colaba -> Mandwa Jetty -> Alibaug -> Kashid",
            dateLabel = "Sun, 22 Nov 2026",
            timeLabel = "06:15 AM",
            meetingPoint = "Gateway of India Ferry Terminal",
            distanceKm = 110,
            difficulty = RideDifficulty.EASY,
            ridingStyle = "Coastal Peloton",
            costEstimateInr = 950,
            waypoints = listOf(
                Waypoint("w20", "Gateway Ferry Rollout", WaypointType.CHECKPOINT, 4, "06:15 AM"),
                Waypoint("w21", "Boardwalk Cafe Mandwa", WaypointType.FOOD, 32, "08:00 AM")
            ),
            participants = listOf(
                RideParticipant("u10", RsvpStatus.GOING),
                RideParticipant("u8", RsvpStatus.GOING),
                RideParticipant("u3", RsvpStatus.MAYBE)
            ),
            checklist = listOf(
                ChecklistItem("c15", "Ferry ticket & hydration bottles packed", true)
            ),
            spotsLeft = 6,
            status = RideStatus.UPCOMING,
            durationLabel = "4h 30m",
            coverImage = "rc://ride_bicycle_alibaug"
        ),
        Ride(
            id = "r7",
            groupId = "g6",
            organiserId = "u6",
            title = "Kari Motor Speedway Open Pit Practice",
            route = "Coimbatore Bypass -> Chettipalayam -> Kari Circuit",
            dateLabel = "Sat, 05 Dec 2026",
            timeLabel = "07:00 AM",
            meetingPoint = "Kari Speedway Paddock Gate 2",
            distanceKm = 120,
            difficulty = RideDifficulty.CHALLENGING,
            ridingStyle = "Circuit Pace",
            costEstimateInr = 4500,
            waypoints = listOf(
                Waypoint("w22", "Scrutineering Bay", WaypointType.CHECKPOINT, 0, "07:15 AM"),
                Waypoint("w23", "Pit Lane Fuel Station", WaypointType.FUEL, 60, "11:00 AM")
            ),
            participants = listOf(
                RideParticipant("u6", RsvpStatus.GOING),
                RideParticipant("u3", RsvpStatus.GOING),
                RideParticipant("u9", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c16", "Tape headlights & remove mirrors", false),
                ChecklistItem("c17", "FMSCI license card", true)
            ),
            spotsLeft = 5,
            status = RideStatus.UPCOMING,
            durationLabel = "7h 00m",
            coverImage = "rc://ride_kari"
        ),
        Ride(
            id = "r8",
            groupId = "g1",
            organiserId = "u2",
            title = "Chikmagalur Mullayanagiri Mist Ride",
            route = "Bengaluru -> Hassan -> Chikmagalur -> Mullayanagiri -> Belur",
            dateLabel = "Sun, 25 Oct 2026",
            timeLabel = "05:00 AM",
            meetingPoint = "Goraguntepalya Junction",
            distanceKm = 540,
            difficulty = RideDifficulty.MODERATE,
            ridingStyle = "Mountain Touring",
            costEstimateInr = 2200,
            waypoints = listOf(
                Waypoint("w24", "Swathi Delicacy Kunigal", WaypointType.FOOD, 75, "06:30 AM"),
                Waypoint("w25", "Chikmagalur Base Fuel", WaypointType.FUEL, 245, "09:45 AM"),
                Waypoint("w26", "Seethalayangiri Temple View", WaypointType.REST, 265, "10:45 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u2", RsvpStatus.GOING),
                RideParticipant("u11", RsvpStatus.GOING),
                RideParticipant("u5", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c18", "Rain liner packed", true),
                ChecklistItem("c19", "Chain lubed", true)
            ),
            spotsLeft = 0,
            status = RideStatus.PAST,
            durationLabel = "12h 20m",
            coverImage = "rc://ride_chikmagalur",
            albumPhotos = listOf(
                "rc://alb_ckm1",
                "rc://alb_ckm2",
                "rc://alb_ckm3",
                "rc://alb_ckm4",
                "rc://alb_ckm5",
                "rc://alb_ckm6"
            )
        ),
        Ride(
            id = "r9",
            groupId = "g2",
            organiserId = "u5",
            title = "Coorg Mandalpatti MTB Ridge Climb",
            route = "Kushalnagar -> Madikeri -> Mandalpatti -> Abbey Ridge",
            dateLabel = "Sun, 11 Oct 2026",
            timeLabel = "05:30 AM",
            meetingPoint = "Kushalnagar Cycle Hub",
            distanceKm = 68,
            difficulty = RideDifficulty.CHALLENGING,
            ridingStyle = "MTB Singletrack & Climb",
            costEstimateInr = 1400,
            waypoints = listOf(
                Waypoint("w27", "Kushalnagar Coffee Stop", WaypointType.FOOD, 22, "06:45 AM"),
                Waypoint("w28", "Madikeri Trailhead Tool Check", WaypointType.REST, 48, "09:15 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u5", RsvpStatus.GOING),
                RideParticipant("u12", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c20", "Tubeless plugs & extra derailleur hanger", true)
            ),
            spotsLeft = 0,
            status = RideStatus.PAST,
            durationLabel = "5h 10m",
            coverImage = "rc://ride_bicycle_coorg",
            albumPhotos = listOf(
                "rc://alb_coorg1",
                "rc://alb_coorg2",
                "rc://alb_coorg3",
                "rc://alb_coorg4"
            )
        ),
        Ride(
            id = "r10",
            groupId = "g4",
            organiserId = "u1",
            title = "Kolli Hills 70 Hairpins Endurance Run",
            route = "Bengaluru -> Krishnagiri -> Salem -> Kolli Hills -> Namakkal",
            dateLabel = "Sat, 26 Sep 2026",
            timeLabel = "04:45 AM",
            meetingPoint = "Electronic City Toll Plaza",
            distanceKm = 590,
            difficulty = RideDifficulty.CHALLENGING,
            ridingStyle = "70-Hairpin Ascent",
            costEstimateInr = 2400,
            waypoints = listOf(
                Waypoint("w29", "Krishnagiri A2B Breakfast", WaypointType.FOOD, 90, "06:15 AM"),
                Waypoint("w30", "Rasipuram Fuel", WaypointType.FUEL, 235, "09:00 AM")
            ),
            participants = listOf(
                RideParticipant("u1", RsvpStatus.GOING),
                RideParticipant("u11", RsvpStatus.GOING),
                RideParticipant("u6", RsvpStatus.GOING)
            ),
            checklist = listOf(
                ChecklistItem("c21", "Hydration pack + electrolyte sachets", true)
            ),
            spotsLeft = 0,
            status = RideStatus.PAST,
            durationLabel = "12h 45m",
            coverImage = "rc://ride_kolli",
            albumPhotos = listOf(
                "rc://alb_kolli1",
                "rc://alb_kolli2",
                "rc://alb_kolli3"
            )
        )
    )

    val events: List<RideEvent> = listOf(
        RideEvent(
            id = "e1",
            title = "India Bike Week Preview Ride & Expo",
            type = EventType.MEET,
            venue = "Jayamahal Palace Grounds",
            city = "Bengaluru",
            dateLabel = "Sat, 28 Nov 2026",
            feeInr = 499,
            capacity = 300,
            attendeeIds = listOf("u1", "u2", "u5", "u11", "u9"),
            checkedInAttendeeIds = listOf("u2"),
            organiserId = "u1",
            coverImage = "rc://event_ibw",
            description = "Custom motorcycle showcase, adventure riding clinic, flat-track demo, and live indie rock under the stars in Bengaluru.",
            schedule = listOf(
                EventScheduleItem("07:00 AM", "Flag-off Breakfast Parade"),
                EventScheduleItem("10:30 AM", "ADV Slow-Race & Cone Clinic"),
                EventScheduleItem("03:00 PM", "Custom Build Concours Judging"),
                EventScheduleItem("06:30 PM", "Fireside Himalayan Stories")
            ),
            myRegisteredVehicleId = "v1",
            myPillionCount = 0,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/indiabikeweek",
                "youtube" to "https://youtube.com/@indiabikeweek",
                "website" to "https://indiabikeweek.in",
                "whatsapp" to "https://wa.me/918041128890"
            )
        ),
        RideEvent(
            id = "e2",
            title = "Deccan Gravel & MTB Trail Challenge",
            type = EventType.RALLY,
            venue = "Kanakapura Dirt Arena",
            city = "Bengaluru",
            dateLabel = "Sun, 06 Dec 2026",
            feeInr = 1499,
            capacity = 80,
            attendeeIds = listOf("u5", "u12", "u7"),
            organiserId = "u5",
            coverImage = "rc://event_bicycle_trail",
            description = "Timed XC climbing stages, flowy berm corners, and team bikepacking relay stages on Kanakapura red clay trails.",
            schedule = listOf(
                EventScheduleItem("06:30 AM", "Bike Scrutineering & Pressure Check"),
                EventScheduleItem("08:30 AM", "XC Climb & Technical Stage 1"),
                EventScheduleItem("01:30 PM", "Gravel Enduro Team Relay")
            ),
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/deccangravelmtb",
                "strava" to "https://www.strava.com/clubs/deccangravel",
                "maps" to "https://maps.google.com/?q=Kanakapura+Bengaluru"
            )
        ),
        RideEvent(
            id = "e3",
            title = "Kari Speedway Winter Track Day",
            type = EventType.TRACK_DAY,
            venue = "Kari Motor Speedway",
            city = "Coimbatore",
            dateLabel = "Sat, 12 Dec 2026",
            feeInr = 4500,
            capacity = 60,
            attendeeIds = listOf("u6", "u3", "u9"),
            organiserId = "u6",
            coverImage = "rc://event_track",
            description = "Four 20-minute open sessions with transponder lap timing and cornering coaches from Chennai.",
            schedule = listOf(
                EventScheduleItem("07:30 AM", "Rider Briefing & Bike Tech"),
                EventScheduleItem("09:00 AM", "Novice & Intermediate Sessions"),
                EventScheduleItem("04:00 PM", "Superpole Timed Shootout")
            )
        ),
        RideEvent(
            id = "e4",
            title = "Vintage & Classic Wheels Showcase",
            type = EventType.SHOW,
            venue = "UB City Amphitheatre",
            city = "Bengaluru",
            dateLabel = "Sun, 13 Dec 2026",
            feeInr = 0,
            capacity = 200,
            attendeeIds = listOf("u1", "u2", "u8", "u10"),
            organiserId = "u8",
            coverImage = "rc://event_vintage",
            description = "Air-cooled classics, two-stroke legends, and vintage lugged steel road bicycles with cold-brew coffee.",
            schedule = listOf(
                EventScheduleItem("08:00 AM", "Paddock Display Roll-In"),
                EventScheduleItem("11:00 AM", "Best Original Patina Award")
            )
        ),
        RideEvent(
            id = "e5",
            title = "Western Ghats Monsoon Dirt Rally",
            type = EventType.RALLY,
            venue = "Panshet Dirt Track",
            city = "Pune",
            dateLabel = "Sat, 19 Dec 2026",
            feeInr = 1500,
            capacity = 100,
            attendeeIds = listOf("u3", "u10", "u4"),
            organiserId = "u3",
            coverImage = "rc://event_dirt",
            description = "Grassroots rally sprint for scramblers, ADVs, and endurance gravel bicycles.",
            schedule = listOf(
                EventScheduleItem("07:00 AM", "Recce Lap"),
                EventScheduleItem("10:00 AM", "Special Stage 1 & 2")
            )
        ),
        RideEvent(
            id = "e6",
            title = "Coffee & Cranksets Sunday Meet",
            type = EventType.MEET,
            venue = "Third Wave Roasters, Indiranagar",
            city = "Bengaluru",
            dateLabel = "Sun, 15 Nov 2026",
            feeInr = 0,
            capacity = 120,
            attendeeIds = listOf("u2", "u11", "u5"),
            organiserId = "u2",
            coverImage = "rc://event_coffee",
            description = "Casual morning park-up for motorcycles and bicycles in Bengaluru. Zero revs, good vibes.",
            schedule = listOf(
                EventScheduleItem("07:00 AM", "Park-up & Brew"),
                EventScheduleItem("09:00 AM", "Route Planning for Dec")
            )
        ),
        RideEvent(
            id = "e7",
            title = "Sambhar Salt Flat Bikepacking Camp",
            type = EventType.MEET,
            venue = "Sambhar Lake Rim",
            city = "Jaipur",
            dateLabel = "Sat, 26 Dec 2026",
            feeInr = 2500,
            capacity = 90,
            attendeeIds = listOf("u12", "u4", "u8"),
            organiserId = "u12",
            coverImage = "rc://event_sambhar",
            description = "Overnight bikepacking & moto tent campout by the salt flats with bonfire acoustic session.",
            schedule = listOf(
                EventScheduleItem("03:00 PM", "Convoy Arrival & Camp Setup"),
                EventScheduleItem("05:30 PM", "Sunset Salt Flat Ride")
            )
        ),
        RideEvent(
            id = "e8",
            title = "MMRT Autumn Moto Clinic",
            type = EventType.TRACK_DAY,
            venue = "Madras International Circuit",
            city = "Chennai",
            dateLabel = "Sun, 18 Oct 2026",
            feeInr = 3800,
            capacity = 50,
            attendeeIds = listOf("u1", "u6", "u3", "u9"),
            checkedInAttendeeIds = listOf("u1", "u6", "u3"),
            organiserId = "u6",
            coverImage = "rc://event_mmrt",
            description = "Completed track clinic focused on trail braking and body positioning.",
            schedule = listOf(
                EventScheduleItem("08:00 AM", "Track Walk"),
                EventScheduleItem("10:00 AM", "Braking Zone Drills")
            ),
            myRegisteredVehicleId = "v3"
        )
    )

    val travelogues: List<Travelogue> = listOf(
        Travelogue(
            id = "t1",
            userId = "u1",
            rideId = "r8",
            title = "Above the Cloud Line: Mullayanagiri & Kemmangundi",
            coverImage = "rc://trav_ckm",
            routeSummary = "Bengaluru -> Hassan -> Chikmagalur -> Kemmangundi -> Bengaluru",
            totalKm = 540,
            days = listOf(
                TravelogueDay(
                    dayNumber = 1,
                    title = "Fog on NH75 & First Coffee Estates",
                    routeSegment = "Bengaluru to Chikmagalur (245 km)",
                    story = "Rolled out at 4:45 AM with Bangalore Bullets. The stretch past Kunigal had a crisp 16°C chill. By the time we climbed toward Mullayanagiri, visibility dropped to 15 metres and the Himalayan 450 soaked up every broken patch effortlessly.",
                    photoUrl = "rc://trav_ckm_d1"
                ),
                TravelogueDay(
                    dayNumber = 2,
                    title = "Z-Point Trails & Belur Stonework",
                    routeSegment = "Kemmangundi -> Belur -> Bengaluru (295 km)",
                    story = "Started early for the Baba Budangiri ridge. Stopped at a tiny estate shack for pepper-spiced black coffee before riding back through Belur's golden twilight.",
                    photoUrl = "rc://trav_ckm_d2"
                )
            ),
            likesCount = 142,
            isLiked = true,
            comments = listOf(
                PostComment("pc1", "u2", "That mist on Mullayanagiri was surreal!", "1d ago"),
                PostComment("pc2", "u4", "How did the Sherpa 450 handle the steep hairpins two-up?", "20h ago")
            ),
            createdAt = "3 days ago"
        ),
        Travelogue(
            id = "t2",
            userId = "u4",
            rideId = "r3",
            title = "Chasing Autumn Gold Across Pin Valley & Kaza",
            coverImage = "rc://trav_spiti",
            routeSummary = "Chandigarh -> Kalpa -> Nako -> Tabo -> Kaza",
            totalKm = 1380,
            days = listOf(
                TravelogueDay(
                    dayNumber = 1,
                    title = "Hindustan-Tibet Highway Cutouts",
                    routeSegment = "Chandigarh -> Narkanda -> Kalpa (290 km)",
                    story = "Passed the iconic rock overhangs near Tranda Dhank just as sunset painted Kinnaur Kailash copper.",
                    photoUrl = "rc://trav_spiti_d1"
                ),
                TravelogueDay(
                    dayNumber = 2,
                    title = "Malling Nallah & Enter Spiti",
                    routeSegment = "Kalpa -> Nako -> Kaza (210 km)",
                    story = "Sub-zero wind chill at Nako Lake. Heated gloves saved the day on the descent to Sumdo.",
                    photoUrl = "rc://trav_spiti_d2"
                )
            ),
            likesCount = 289,
            comments = listOf(
                PostComment("pc3", "u1", "Adding Pin Valley to my 2027 bucket list!", "2d ago")
            ),
            createdAt = "5 days ago"
        ),
        Travelogue(
            id = "t3",
            userId = "u10",
            rideId = null,
            title = "Konkan Ferry Hopping: Alibaug to Ganpatipule",
            coverImage = "rc://trav_konkan",
            routeSummary = "Mumbai -> Revdanda -> Harihareshwar -> Dapoli -> Ganpatipule",
            totalKm = 710,
            days = listOf(
                TravelogueDay(
                    dayNumber = 1,
                    title = "Roll-On Ferries & Laterite Cliffs",
                    routeSegment = "Mumbai -> Dapoli (230 km)",
                    story = "Three jetty crossings in a single morning! Red coastal roads hugging the Arabian Sea.",
                    photoUrl = "rc://trav_konkan_d1"
                ),
                TravelogueDay(
                    dayNumber = 2,
                    title = "Aare Ware Sunset Strip",
                    routeSegment = "Dapoli -> Ganpatipule (140 km)",
                    story = "Twin beaches separated by a dramatic cliff curve—easily one of India's prettiest coastal rides.",
                    photoUrl = "rc://trav_konkan_d2"
                )
            ),
            likesCount = 198,
            isSaved = true,
            createdAt = "1 week ago"
        ),
        Travelogue(
            id = "t4",
            userId = "u7",
            rideId = "r9",
            title = "Munnar Gap Road & Silent Valley Mist",
            coverImage = "rc://trav_munnar",
            routeSummary = "Kochi -> Adimali -> Munnar -> Gap Road -> Vattavada",
            totalKm = 420,
            days = listOf(
                TravelogueDay(
                    dayNumber = 1,
                    title = "Tea Gardens & Gravel Climbs",
                    routeSegment = "Kochi -> Vattavada (175 km)",
                    story = "Smooth newly laid Gap Road tarmac followed by rocky trail climbs toward Vattavada.",
                    photoUrl = "rc://trav_munnar_d1"
                )
            ),
            likesCount = 114,
            createdAt = "2 weeks ago"
        )
    )

    val feedPosts: List<FeedPost> = listOf(
        FeedPost(
            id = "p0_veh",
            userId = "u2",
            groupId = "g1",
            caption = "Added a new 2024 Triumph Tiger 900 Rally Pro to my Garage! • 888cc T-Plane Triple • Showa Long-Travel • Heated Grips",
            location = "Bengaluru",
            imageUrl = "rc://veh_tiger900",
            createdAt = "25m ago",
            likesCount = 47,
            isLiked = false,
            linkedRoute = "vehicle_detail/v4",
            linkedLabel = "View in Garage • Tiger 900 Rally"
        ),
        FeedPost(
            id = "p0_gear",
            userId = "u1",
            groupId = null,
            caption = "Added new intercom to my Gear Vault: Sena 50S Mesh Intercom (Size Universal, Mint (Harman Kardon)).",
            location = "Bengaluru",
            imageUrl = "rc://gear_sena",
            createdAt = "40m ago",
            likesCount = 29,
            isLiked = true,
            linkedRoute = "gear_post_detail/p0_gear",
            linkedLabel = "View Gear • Sena 50S Mesh Intercom"
        ),
        FeedPost(
            id = "p0_ride",
            userId = "u5",
            groupId = "g2",
            caption = "Planned a new ride: Sakleshpur Coffee Estate Gravel & MTB Century (Sakleshpur -> Bisle Ghat -> Kukke Spur • 95 km on Sat, 21 Nov 2026).",
            location = "Sakleshpur Trailhead Coffee Barn",
            imageUrl = "rc://ride_bicycle_sakleshpur",
            createdAt = "50m ago",
            likesCount = 58,
            linkedRoute = "ride_detail/r2",
            linkedLabel = "Open Ride • 95 km"
        ),
        FeedPost(
            id = "p1",
            userId = "u2",
            groupId = "g1",
            caption = "Zero traffic on the Devanahalli stretch at 5:40 AM. 14 motorcycles lined up for coffee at Lepakshi!",
            location = "Nandi Foothills, Karnataka",
            imageUrl = "rc://post_nandi",
            createdAt = "1h ago",
            likesCount = 64,
            isLiked = true,
            comments = listOf(
                PostComment("c101", "u1", "See you at Esteem Mall this Sunday at 5:45 sharp!", "45m ago"),
                PostComment("c102", "u11", "Packing the tyre inflator just in case.", "20m ago")
            )
        ),
        FeedPost(
            id = "p0_evt",
            userId = "u6",
            groupId = "g6",
            caption = "Created a new Track Day event: Kari Speedway Winter Track Day at Kari Motor Speedway, Coimbatore (Sat, 12 Dec 2026).",
            location = "Kari Motor Speedway, Coimbatore",
            imageUrl = "rc://event_track",
            createdAt = "2h ago",
            likesCount = 81,
            linkedRoute = "event_detail/e3",
            linkedLabel = "View Event • Kari Speedway"
        ),
        FeedPost(
            id = "p0_mkt",
            userId = "u4",
            groupId = null,
            caption = "Listed 2022 KTM 390 Adventure Spoke Wheel on the Marketplace for ₹2.65 L (Negotiable).",
            location = "Chandigarh",
            imageUrl = "rc://mkt_ktm390",
            createdAt = "3h ago",
            likesCount = 44,
            linkedRoute = "listing_detail/m4",
            linkedLabel = "View Listing • ₹2.65 L"
        ),
        FeedPost(
            id = "p2",
            userId = "u1",
            groupId = "g1",
            caption = "Published my full 2-day photo journal from our Chikmagalur Mullayanagiri ride. Check out the fog shots!",
            location = "Mullayanagiri Peak, Chikmagalur",
            imageUrl = "rc://trav_ckm",
            createdAt = "4h ago",
            likesCount = 92,
            isSaved = true,
            travelogueId = "t1"
        ),
        FeedPost(
            id = "p3",
            userId = "u5",
            groupId = "g2",
            caption = "Recce done for next Saturday's Sakleshpur gravel trail. One washed-out creek crossing needs walk-a-bike spots. Pack Dynaplugs!",
            location = "Bisle Ghat, Hassan",
            imageUrl = "rc://post_bicycle_trail",
            createdAt = "6h ago",
            likesCount = 78,
            comments = listOf(
                PostComment("c103", "u1", "Checkpoint SL 6 is freshly waxed and tubeless sealant is topped up!", "3h ago")
            )
        ),
        FeedPost(
            id = "p4",
            userId = "u3",
            groupId = "g3",
            caption = "New personal best on Tamhini downhill—smooth trail-braking makes the RC390 feel planted even on damp patches.",
            location = "Tamhini Ghat, Pune",
            imageUrl = "rc://post_tamhini",
            createdAt = "9h ago",
            likesCount = 115,
            isLiked = true
        ),
        FeedPost(
            id = "p5",
            userId = "u4",
            groupId = "g4",
            caption = "First snowfall dustings reported at Kunzum La. All Spiti riders please pack waterproof overshoes & spare clutch cables.",
            location = "Kaza, Himachal Pradesh",
            imageUrl = "rc://post_spiti",
            createdAt = "12h ago",
            likesCount = 154,
            travelogueId = "t2"
        ),
        FeedPost(
            id = "p6",
            userId = "u6",
            groupId = "g6",
            caption = "Dropped 1.8 seconds off my MMRT lap time today after adjusting rear rebound damping by 2 clicks.",
            location = "Madras International Circuit",
            imageUrl = "rc://post_track",
            createdAt = "1d ago",
            likesCount = 131
        ),
        FeedPost(
            id = "p7",
            userId = "u10",
            groupId = "g5",
            caption = "Morning ferry across Mandwa harbour feels like gliding on glass. Konkan travelogue is live!",
            location = "Mandwa Jetty, Mumbai",
            imageUrl = "rc://post_bicycle_road",
            createdAt = "1d ago",
            likesCount = 87,
            travelogueId = "t3"
        ),
        FeedPost(
            id = "p8",
            userId = "u8",
            groupId = "g5",
            caption = "Rolling shot session before the sun climbed above the Sahyadris. Classic chrome & British racing green.",
            location = "Lonavala Expressway",
            imageUrl = "rc://post_classic",
            createdAt = "2d ago",
            likesCount = 109
        ),
        FeedPost(
            id = "p9",
            userId = "u9",
            groupId = "g4",
            caption = "Fitted new auxiliary fog lamps + Barkbusters on the V-Strom 650 before the winter tour.",
            location = "Jubilee Hills, Hyderabad",
            imageUrl = "rc://post_vstrom",
            createdAt = "3d ago",
            likesCount = 52
        ),
        FeedPost(
            id = "p10",
            userId = "u12",
            groupId = "g2",
            caption = "Golden hour across Sambhar salt flats. Zero ruts, endless horizon.",
            location = "Sambhar Lake, Rajasthan",
            imageUrl = "rc://post_sambhar",
            createdAt = "4d ago",
            likesCount = 140
        )
    ) + MockCommunityExpansion.extraFeedPosts

    val vehicles: List<Vehicle> = listOf(
        Vehicle(
            id = "v1",
            ownerId = "u1",
            name = "Sherpa (Himalayan 450)",
            make = "Royal Enfield",
            model = "Himalayan 450 Kamet White",
            year = 2024,
            type = VehicleType.BIKE,
            registrationNo = "KA-03-KN-4501",
            specs = "452cc Sherpa Liquid-Cooled • 40 bhp • 40 Nm • 6-Speed Slipper Clutch • Showa USD Forks",
            mods = listOf(
                "Zana Crash Guard + Bash Plate",
                "Maddog ScoutX Aux Lights",
                "Barkbusters Handguards",
                "Viaterra Tail Rack"
            ),
            odometerKm = 14820,
            nextServiceDueDate = "2026-11-24", // Within 14 days -> Triggers Service Due banner!
            nextServiceKm = 15000,
            insuranceExpiry = "2027-04-18",
            pucExpiry = "2026-12-05",
            photos = listOf(
                "rc://veh_him1",
                "rc://veh_him2",
                "rc://veh_him3"
            ),
            serviceLogs = listOf(
                ServiceLogEntry("sl1", "v1", "2026-07-12", 10100, "10,000 km Major Service", "RE Flagship HSR", 5450, "Motul 7100 10W50, air filter, brake pads", "Bengaluru", "+91 80 4920 1188", "27th Main Rd, HSR Layout Sector 1", "Authorized Showroom"),
                ServiceLogEntry("sl2", "v1", "2026-03-19", 5080, "5,000 km Periodic Check", "Highlander Moto Works", 2680, "Oil change, chain & sprocket tension", "Bengaluru", "+91 80 4112 8890", "100 Feet Rd, Indiranagar", "Independent Workshop"),
                ServiceLogEntry("sl3", "v1", "2025-11-04", 540, "First Break-in Service", "RE Company Store Indiranagar", 1850, "First oil & filter replacement", "Bengaluru", "+91 80 4123 7701", "100 Feet Rd, HAL 2nd Stage", "Authorized Showroom")
            ),
            fuelLogs = listOf(
                FuelLogEntry("fl1", "v1", "2026-09-20", 13200, 12.4f, 1275, 29.8f),
                FuelLogEntry("fl2", "v1", "2026-10-02", 13585, 13.1f, 1345, 29.4f),
                FuelLogEntry("fl3", "v1", "2026-10-15", 13990, 12.9f, 1325, 31.4f),
                FuelLogEntry("fl4", "v1", "2026-10-27", 14410, 13.0f, 1335, 32.3f),
                FuelLogEntry("fl5", "v1", "2026-11-09", 14820, 13.3f, 1368, 30.8f)
            ),
            accessories = listOf(
                VehicleAccessory("acc_v1_1", AccessoryCategory.PROTECTION_ARMOR, "Crash Guards & Engine Bars", "Zana", "Crash Guard with Delrin Sliders", "Mounted with 4mm bash plate", "2025-10-15", 6899, listOf("rc://acc_crash_bars", "rc://acc_bash_plate"), "Zana Motorcycles", "https://www.zanamotorcycles.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v1_2", AccessoryCategory.LIGHTING_ELECTRICAL, "Auxiliary Pods & Fog Lamps", "Maddog", "ScoutX Aux Lights (4800 Lumens)", "With Pro relay harness", "2025-12-04", 5750, listOf("rc://acc_aux_pods", "rc://acc_wiring_horn"), "Maddog India", "https://www.maddog.co.in", isOnlinePurchase = true),
                VehicleAccessory("acc_v1_3", AccessoryCategory.PROTECTION_ARMOR, "Handguards & Lever Guards", "Barkbusters", "VPS Two-Point Handguards", "Black/Orange alloy bar", "2026-01-10", 11200, listOf("rc://acc_handguards", "rc://acc_crash_bars"), "Bikenbiker Indiranagar", "https://www.bikenbiker.com", isOnlinePurchase = false),
                VehicleAccessory("acc_v1_4", AccessoryCategory.LUGGAGE_RACKS, "Tail Racks & Top Plates", "Viaterra", "Modular Tail Rack + Mounting Plate", "Claw 48L strap ready", "2026-02-02", 4999, listOf("rc://acc_tail_rack", "rc://acc_panniers"), "Viaterra Gear", "https://www.viaterragear.com", isOnlinePurchase = true)
            ),
            isUsedVehicle = false,
            showroomName = "Royal Enfield Company Store",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4123 7701",
            showroomAddress = "100 Feet Rd, HAL 2nd Stage, Indiranagar",
            purchaseDate = "2025-10-02",
            purchasePriceInr = 348000
        ),
        Vehicle(
            id = "v2",
            ownerId = "u1",
            name = "Checkpoint Gravel (Trek SL 6)",
            make = "Trek",
            model = "Checkpoint SL 6 AXS",
            year = 2024,
            type = VehicleType.BICYCLE,
            registrationNo = "TRK-CP6-7744",
            specs = "500 Series OCLV Carbon • SRAM Rival eTap AXS • IsoSpeed Decoupler • Carbon Seatpost",
            mods = listOf(
                "Maxxis Rambler EXO/TR 700x45c Tubeless",
                "Ortlieb Seat-Pack 16.5L Saddlebag",
                "Brooks B17 Carved Saddle",
                "Garmin Edge 840 Solar Computer"
            ),
            odometerKm = 3450,
            nextServiceDueDate = "2027-02-15",
            nextServiceKm = 4500,
            insuranceExpiry = "2026-11-28", // Within 15 days -> Triggers Coverage Expiry banner!
            pucExpiry = "",
            photos = listOf(
                "rc://veh_bicycle_gravel1",
                "rc://veh_bicycle_gravel2"
            ),
            serviceLogs = listOf(
                ServiceLogEntry("sl4", "v2", "2026-08-08", 2400, "2,500 km Gravel Overhaul", "BumsOnTheSaddle Cycle Studio", 4200, "Bottom bracket grease, Silca chain hot-wax & derailleur hanger alignment", "Bengaluru", "+91 80 4127 7788", "Infantry Rd, Shivajinagar", "Cycle Pro Studio"),
                ServiceLogEntry("sl5", "v2", "2026-01-22", 1200, "Tubeless Sealant & Brake Bleed", "BumsOnTheSaddle Cycle Studio", 2800, "Stan's sealant top-up, SRAM DOT bleed & wheel truing", "Bengaluru", "+91 80 4127 7788", "Infantry Rd, Shivajinagar", "Cycle Pro Studio")
            ),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v2_1", AccessoryCategory.TYRES_WHEELS, "Road, Gravel & MTB Tubeless Tyres", "Maxxis", "Rambler EXO/TR 700x45c Gravel Pair", "Mounted tubeless with Stan's sealant", "2024-06-12", 11200, listOf("rc://acc_bicycle_tyres", "rc://acc_carbon_wheels"), "BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnlinePurchase = false),
                VehicleAccessory("acc_v2_2", AccessoryCategory.LUGGAGE_RACKS, "Bikepacking Frame Bags, Panniers & Racks", "Ortlieb", "Seat-Pack 16.5L Waterproof Saddlebag", "Sakleshpur overnighter rig", "2024-09-10", 16500, listOf("rc://acc_bikepacking"), "BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v2_3", AccessoryCategory.ERGONOMICS_CONTROLS, "Bicycle Saddles, Drop Bars & Pedals", "Brooks England", "B17 Carved / Cambium C17 Saddle", "All-weather vulcanized rubber", "2025-03-19", 14500, listOf("rc://acc_comfort_seat"), "BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnlinePurchase = false),
                VehicleAccessory("acc_v2_4", AccessoryCategory.NAVIGATION_MOUNT, "GPS Cycling Computers & Power Meters", "Garmin", "Edge 840 Solar GPS Computer", "ClimbPro + Varia radar paired", "2025-07-08", 54990, listOf("rc://acc_cyclocomp", "rc://acc_phone_mount"), "Amazon India", "https://www.amazon.in", isOnlinePurchase = true)
            ),
            isUsedVehicle = false,
            showroomName = "BumsOnTheSaddle Cycle Studio",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4127 7788",
            showroomAddress = "Infantry Rd, Shivajinagar, Bengaluru",
            purchaseDate = "2024-04-18",
            purchasePriceInr = 365000
        ),
        Vehicle(
            id = "v3",
            ownerId = "u1",
            name = "Striple (Street Triple 765 R)",
            make = "Triumph",
            model = "Street Triple 765 R",
            year = 2022,
            type = VehicleType.BIKE,
            registrationNo = "KA-05-MN-0765",
            specs = "765cc Inline-3 • 118 bhp • 80 Nm • Brembo M4.32 • Quickshifter",
            mods = listOf(
                "Evotech Frame Sliders & Tail Tidy",
                "Pirelli Diablo Rosso IV Tyres",
                "Tank Grips by TechSpec"
            ),
            odometerKm = 9420,
            nextServiceDueDate = "2027-01-12",
            nextServiceKm = 12000,
            insuranceExpiry = "2027-06-20",
            pucExpiry = "2027-01-25",
            photos = listOf(
                "rc://veh_striple1"
            ),
            serviceLogs = listOf(
                ServiceLogEntry("sl6", "v3", "2026-05-14", 7100, "Annual Triumph Service", "Keerthi Triumph BLR", 12800, "Synthetic oil, coolant flush, throttle body sync", "Bengaluru", "+91 80 4092 0765", "Residency Rd, Ashok Nagar", "Authorized Showroom")
            ),
            fuelLogs = listOf(
                FuelLogEntry("fl10", "v3", "2026-10-05", 8900, 12.1f, 1245, 18.2f),
                FuelLogEntry("fl11", "v3", "2026-10-19", 9160, 13.8f, 1420, 18.8f),
                FuelLogEntry("fl12", "v3", "2026-11-04", 9420, 13.4f, 1380, 19.4f)
            ),
            accessories = listOf(
                VehicleAccessory("acc_v3_1", AccessoryCategory.PROTECTION_ARMOR, "Frame Sliders, Radiator & Engine Covers", "Evotech Performance", "Crash Bobbins & Frame Sliders", "With Evotech Tail Tidy", "2024-02-11", 11800, listOf("rc://acc_crash_bars", "rc://acc_tail_tidy"), "BigBadBikes", "https://www.bigbadbikes.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v3_2", AccessoryCategory.TYRES_WHEELS, "Sport, Track & Touring Tyres", "Pirelli", "Diablo Rosso IV Pair", "120/70 & 180/55 ZR17", "2026-04-02", 34500, listOf("rc://acc_track_tyres"), "Madhus Tyre & Alignment Hub", "https://www.madhusindia.com", isOnlinePurchase = false),
                VehicleAccessory("acc_v3_3", AccessoryCategory.ERGONOMICS_CONTROLS, "Touring Windscreens & Comfort Seats", "TechSpec", "SnakeSkin Tank Grip Kit", "Center pad + side grips", "2024-08-21", 4950, listOf("rc://acc_comfort_seat", "rc://acc_rearsets"), "RevZilla", "https://www.revzilla.com", isOnlinePurchase = true)
            ),
            isUsedVehicle = true,
            showroomName = "Keerthi Triumph Approved Used",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4092 0765",
            showroomAddress = "Residency Rd, Ashok Nagar, Bengaluru",
            purchaseDate = "2024-01-19",
            purchasePriceInr = 785000,
            previousOwnersCount = 1,
            previousOwnerName = "Rohan Kulkarni",
            purchaseOdometerKm = 3900,
            acquisitionNotes = "Purchased with valid extended warranty & fresh 4k service completed at Keerthi Triumph."
        ),
        Vehicle(
            id = "v4",
            ownerId = "u2",
            name = "Tiger 900 Rally Pro",
            make = "Triumph",
            model = "Tiger 900 Rally Pro",
            year = 2024,
            type = VehicleType.BIKE,
            registrationNo = "KA-03-TR-0900",
            specs = "888cc T-Plane Triple • 106 bhp • Showa Long-Travel • 6 Ride Modes",
            mods = listOf("Triumph Expedition Panniers", "SW-Motech Upper Crash Bars", "Baja Designs Squadron Lights"),
            odometerKm = 18600,
            nextServiceDueDate = "2027-02-10",
            nextServiceKm = 20000,
            insuranceExpiry = "2027-05-19",
            pucExpiry = "2027-03-01",
            photos = listOf("rc://veh_tiger900"),
            serviceLogs = listOf(
                ServiceLogEntry("sl7", "v4", "2026-06-11", 15050, "15,000 km Annual Service", "Keerthi Triumph BLR", 16200, "Valve inspection, coolant top-up, chain lube", "Bengaluru", "+91 80 4092 0765", "Residency Rd, Ashok Nagar", "Authorized Showroom")
            ),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v4_1", AccessoryCategory.LUGGAGE_RACKS, "Pannier Racks & Hard Cases", "Triumph OEM", "Expedition Aluminium Panniers (Pair)", "Key-matched hard boxes", "2024-05-10", 96000, listOf("rc://acc_panniers", "rc://acc_tail_rack"), "Keerthi Triumph BLR", "https://www.triumphmotorcycles.in", isOnlinePurchase = false),
                VehicleAccessory("acc_v4_2", AccessoryCategory.PROTECTION_ARMOR, "Crash Guards & Engine Bars", "SW-Motech", "Upper Crash Bars", "Matte black", "2024-06-14", 21500, listOf("rc://acc_crash_bars"), "BigBadBikes", "https://www.bigbadbikes.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v4_3", AccessoryCategory.LIGHTING_ELECTRICAL, "Auxiliary Pods & Fog Lamps", "Baja Designs", "Squadron Pro LED Pair", "Amber rock guards", "2025-01-20", 44900, listOf("rc://acc_aux_pods", "rc://acc_led_headlight"), "Motoverse Outfitters", "https://www.motoverse.in", isOnlinePurchase = true)
            ),
            isUsedVehicle = false,
            showroomName = "Keerthi Triumph Bengaluru",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4092 0765",
            showroomAddress = "Residency Rd, Ashok Nagar, Bengaluru",
            purchaseDate = "2024-05-04",
            purchasePriceInr = 1695000
        ),
        Vehicle(
            id = "v5",
            ownerId = "u3",
            name = "Apex RC 390",
            make = "KTM",
            model = "RC 390 GP Edition",
            year = 2024,
            type = VehicleType.BIKE,
            registrationNo = "MH-12-RC-0390",
            specs = "373cc Single • 43 bhp • WP Apex Adjustable • Cornering ABS",
            mods = listOf("Powerparts Rearsets", "Domino Grips", "Pirelli Supercorsa SC2"),
            odometerKm = 6840,
            nextServiceDueDate = "2027-01-20",
            nextServiceKm = 7500,
            insuranceExpiry = "2027-07-04",
            pucExpiry = "2027-02-18",
            photos = listOf("rc://veh_rc390"),
            serviceLogs = listOf(
                ServiceLogEntry("sl8", "v5", "2026-08-29", 5400, "Pre-Track Suspension & Brake Bleed", "Sahyadri Moto Garage", 4800, "Motul RBF 600 brake fluid & WP sag dial-in", "Pune", "+91 20 6677 1122", "Bavdhan Khurd, Pune", "Independent Workshop")
            ),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v5_1", AccessoryCategory.ERGONOMICS_CONTROLS, "Rearsets, Levers & Bar-End Mirrors", "KTM Powerparts", "Factory CNC Rearsets", "GP reverse shift setup", "2025-02-12", 29500, listOf("rc://acc_rearsets"), "KTM Pro Experience Pune", "https://www.ktm.com/en-in.html", isOnlinePurchase = false),
                VehicleAccessory("acc_v5_2", AccessoryCategory.ERGONOMICS_CONTROLS, "Handlebar Risers & Grips", "Domino", "XM2 Superbike Race Grips", "Track medium compound", "2025-02-15", 1950, listOf("rc://acc_windscreen"), "BikeNMore Online", "https://www.bikenmore.in", isOnlinePurchase = true),
                VehicleAccessory("acc_v5_3", AccessoryCategory.TYRES_WHEELS, "Sport, Track & Touring Tyres", "Pirelli", "Diablo Supercorsa SC2 Set", "MMRT track spec", "2026-08-05", 44000, listOf("rc://acc_track_tyres"), "Sahyadri Moto Garage", "https://www.sahyadrimoto.in", isOnlinePurchase = false)
            ),
            isUsedVehicle = false,
            showroomName = "KTM Wakdewadi Flagship",
            showroomCity = "Pune",
            showroomPhone = "+91 20 6722 3900",
            showroomAddress = "Mumbai-Pune Old Hwy, Wakdewadi",
            purchaseDate = "2024-09-14",
            purchasePriceInr = 356000
        ),
        Vehicle(
            id = "v6",
            ownerId = "u4",
            name = "Spiti Mule (R 1250 GS)",
            make = "BMW Motorrad",
            model = "R 1250 GS Adventure",
            year = 2023,
            type = VehicleType.BIKE,
            registrationNo = "CH-01-GS-1250",
            specs = "1254cc ShiftCam Boxer • 136 bhp • Dynamic ESA • 30L Tank",
            mods = listOf("Touratech Zega Evo Cases", "Denali D7 Aux Pods", "Akrapovic Slip-On"),
            odometerKm = 31200,
            nextServiceDueDate = "2027-03-05",
            nextServiceKm = 35000,
            insuranceExpiry = "2027-08-12",
            pucExpiry = "2027-04-20",
            photos = listOf("rc://veh_r1250gs"),
            serviceLogs = listOf(
                ServiceLogEntry("sl9", "v6", "2026-09-10", 29500, "30k Spiti Pre-Expedition Check", "Himalayan Expeditions Wrench", 14500, "Shaft drive spline grease, alternator belt & BMW diagnostics", "Chandigarh", "+91 172 508 7799", "Industrial Area Phase II", "Independent Workshop")
            ),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v6_1", AccessoryCategory.LUGGAGE_RACKS, "Pannier Racks & Hard Cases", "Touratech", "Zega Evo Aluminium Pannier System", "38L + 45L expedition cases", "2023-11-10", 118000, listOf("rc://acc_panniers"), "Touratech India", "https://www.touratech.co.in", isOnlinePurchase = true),
                VehicleAccessory("acc_v6_2", AccessoryCategory.LIGHTING_ELECTRICAL, "Auxiliary Pods & Fog Lamps", "Denali Electronics", "D7 TriOptic LED Light Pods", "CANsmart wired", "2024-03-05", 54500, listOf("rc://acc_aux_pods", "rc://acc_wiring_horn"), "BigBadBikes", "https://www.bigbadbikes.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v6_3", AccessoryCategory.EXHAUST_PERFORMANCE, "Slip-On & Full Exhaust Systems", "Akrapovic", "Titanium Slip-On Line (EC/ECE)", "Street legal baffle", "2024-09-12", 78000, listOf("rc://acc_exhaust_ti"), "BMW Krishna Automobiles", "https://www.bmw-motorrad.in", isOnlinePurchase = false)
            ),
            isUsedVehicle = false,
            showroomName = "BMW Motorrad Krishna Automobiles",
            showroomCity = "Chandigarh",
            showroomPhone = "+91 172 504 1250",
            showroomAddress = "Plot 125, Industrial Area Phase I",
            purchaseDate = "2023-10-08",
            purchasePriceInr = 2380000
        ),
        Vehicle(
            id = "v7",
            ownerId = "u5",
            name = "Trail Shredder (Fuel EX 8)",
            make = "Trek",
            model = "Fuel EX 8 XT",
            year = 2024,
            type = VehicleType.BICYCLE,
            registrationNo = "TRK-FEX8-4404",
            specs = "Alpha Platinum Alloy • Fox Rhythm 36 150mm • Shimano XT 12-Speed • Dropper",
            mods = listOf("Maxxis Minion DHF + DHR II 29er", "Fox Transfer Factory Dropper", "Crankbrothers Stamp 7 Pedals"),
            odometerKm = 2180,
            nextServiceDueDate = "2027-01-30",
            nextServiceKm = 3000,
            insuranceExpiry = "2027-06-11",
            pucExpiry = "",
            photos = listOf("rc://veh_bicycle_mtb"),
            serviceLogs = listOf(
                ServiceLogEntry("sl10", "v7", "2026-09-22", 1800, "50-Hour Fork & Pivot Bearing Service", "BumsOnTheSaddle Cycle Studio", 5400, "Fox 20wt Gold lower-leg bath, pivot re-torque & tubeless refresh", "Bengaluru", "+91 80 4127 7788", "Infantry Rd, Shivajinagar", "Cycle Pro Studio")
            ),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v7_1", AccessoryCategory.TYRES_WHEELS, "Road, Gravel & MTB Tubeless Tyres", "Maxxis", "Minion DHF + DHR II 29er Trail Pair", "3C MaxxTerra tubeless", "2024-08-19", 12400, listOf("rc://acc_bicycle_tyres"), "Madhus Tyre & Alignment Hub", "https://www.madhusindia.com", isOnlinePurchase = false),
                VehicleAccessory("acc_v7_2", AccessoryCategory.SUSPENSION_CHASSIS, "MTB Suspension Forks & Dropper Posts", "Fox Racing Shox", "Transfer Factory Dropper Post", "Kashima 150mm internal", "2024-10-03", 34500, listOf("rc://acc_mtb_fork"), "BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v7_3", AccessoryCategory.ERGONOMICS_CONTROLS, "Bicycle Saddles, Drop Bars & Pedals", "Crankbrothers", "Stamp 7 Alloy MTB Flat Pedals", "Concave forged grip pins", "2025-01-16", 13900, listOf("rc://acc_rearsets"), "BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnlinePurchase = false)
            ),
            isUsedVehicle = false,
            showroomName = "BumsOnTheSaddle Cycle Studio",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4127 7788",
            showroomAddress = "Infantry Rd, Shivajinagar, Bengaluru",
            purchaseDate = "2024-06-21",
            purchasePriceInr = 345000
        ),
        Vehicle(
            id = "v8",
            ownerId = "u6",
            name = "Kari Screamer (ZX-4R)",
            make = "Kawasaki",
            model = "Ninja ZX-4RR",
            year = 2024,
            type = VehicleType.BIKE,
            registrationNo = "TN-07-ZX-0400",
            specs = "399cc Inline-4 • 77 bhp @ 14,500 rpm • Bi-Directional Quickshifter",
            mods = listOf("GBRacing Engine Covers", "Puig R-Racer Screen", "Steel Braided Brake Lines"),
            odometerKm = 5280,
            nextServiceDueDate = "2027-02-01",
            nextServiceKm = 6000,
            insuranceExpiry = "2027-09-14",
            pucExpiry = "2027-04-02",
            photos = listOf("rc://veh_zx4r"),
            serviceLogs = emptyList(),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v8_1", AccessoryCategory.PROTECTION_ARMOR, "Frame Sliders, Radiator & Engine Covers", "GBRacing", "FIM Secondary Engine Cover Set", "Kari scrutineering compliant", "2025-04-02", 19600, listOf("rc://acc_crash_bars"), "MotoGear Track Store", "https://www.motogeartrack.in", isOnlinePurchase = true),
                VehicleAccessory("acc_v8_2", AccessoryCategory.ERGONOMICS_CONTROLS, "Touring Windscreens & Comfort Seats", "Puig", "R-Racer Track Bubble Visor", "Dark smoke", "2025-04-10", 9200, listOf("rc://acc_windscreen"), "BigBadBikes", "https://www.bigbadbikes.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v8_3", AccessoryCategory.BRAKING_DRIVETRAIN, "Brake Calipers, Pads & Braided Lines", "HEL Performance", "Stainless Steel Braided Brake Lines", "Front direct-route", "2025-07-18", 8500, listOf("rc://acc_braided_lines", "rc://acc_brake_caliper"), "Bajaj & KTM Pro Pitstop", "https://www.helperformance.in", isOnlinePurchase = false)
            ),
            isUsedVehicle = false,
            showroomName = "Kawasaki Chennai",
            showroomCity = "Chennai",
            showroomPhone = "+91 44 4312 0400",
            showroomAddress = "Anna Salai, Guindy, Chennai",
            purchaseDate = "2025-03-10",
            purchasePriceInr = 942000
        ),
        Vehicle(
            id = "v9",
            ownerId = "u7",
            name = "Monsoon Tourer (CB500X)",
            make = "Honda",
            model = "CB500X Adventure",
            year = 2023,
            type = VehicleType.BIKE,
            registrationNo = "KL-07-CB-0500",
            specs = "471cc Parallel Twin • 47 bhp • Showa SFF-BP Forks • 19-in Front Wheel",
            mods = listOf("Hepco & Becker Skid Plate", "Givi Tall Touring Screen", "Michelin Anakee Adventure"),
            odometerKm = 21900,
            nextServiceDueDate = "2027-01-18",
            nextServiceKm = 24000,
            insuranceExpiry = "2027-05-29",
            pucExpiry = "2027-02-28",
            photos = listOf("rc://veh_cb500x"),
            serviceLogs = emptyList(),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v9_1", AccessoryCategory.PROTECTION_ARMOR, "Bash Plates & Underbody Skid Plates", "Hepco & Becker", "Aluminium Engine Skid Plate", "Munnar gravel tested", "2024-02-01", 18900, listOf("rc://acc_bash_plate"), "HighNote Performance", "https://www.highnoteperformance.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v9_2", AccessoryCategory.ERGONOMICS_CONTROLS, "Touring Windscreens & Comfort Seats", "Givi", "Tall Touring Airflow Windscreen", "+14cm wind relief", "2024-02-15", 12900, listOf("rc://acc_windscreen"), "RevZilla", "https://www.revzilla.com", isOnlinePurchase = true),
                VehicleAccessory("acc_v9_3", AccessoryCategory.TYRES_WHEELS, "All-Terrain & Mud-Terrain Tyres", "Michelin", "Anakee Adventure 80/20 Pair", "Wet monsoon grip", "2026-06-10", 28500, listOf("rc://acc_at_tyres"), "Cochin Tyre & Moto Hub", "https://www.cochintyres.in", isOnlinePurchase = false)
            ),
            isUsedVehicle = true,
            showroomName = "Honda BigWing Kochi",
            showroomCity = "Kochi",
            showroomPhone = "+91 484 280 0500",
            showroomAddress = "NH Bypass, Edappally, Kochi",
            purchaseDate = "2024-01-25",
            purchasePriceInr = 535000,
            previousOwnersCount = 1,
            previousOwnerName = "Arjun Menon",
            purchaseOdometerKm = 6200,
            acquisitionNotes = "Mint 1st-owner tourer with BigWing service stampings."
        ),
        Vehicle(
            id = "v10",
            ownerId = "u8",
            name = "Satin Tarmac (SL8 Expert)",
            make = "Specialized",
            model = "Tarmac SL8 Expert",
            year = 2024,
            type = VehicleType.BICYCLE,
            registrationNo = "SPC-SL8-1969",
            specs = "FACT 10r Carbon Race • SRAM Rival eTap AXS • Roval C38 Carbon Wheels",
            mods = listOf("Zipp 303 Firecrest Carbon Wheelset", "Garmin Varia RTL515 Radar", "Supacaz Super Sticky Kush Bar Tape"),
            odometerKm = 4620,
            nextServiceDueDate = "2027-02-22",
            nextServiceKm = 6000,
            insuranceExpiry = "2027-07-17",
            pucExpiry = "",
            photos = listOf("rc://veh_bicycle_road"),
            serviceLogs = emptyList(),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v10_1", AccessoryCategory.TYRES_WHEELS, "Carbon Wheelsets, Hubs & Sealant", "Zipp", "303 Firecrest Carbon Tubeless Wheelset", "25mm internal hookless", "2024-05-03", 168000, listOf("rc://acc_carbon_wheels"), "Gurugram Motorrad & Velo Lounge", "https://www.gurugrammotorrad.in", isOnlinePurchase = false),
                VehicleAccessory("acc_v10_2", AccessoryCategory.LIGHTING_ELECTRICAL, "Bicycle Headlights & Rearview Radars", "Garmin", "Varia RTL515 Rearview Radar", "ANT+/BLE peloton tail radar", "2024-09-22", 19990, listOf("rc://acc_led_headlight"), "Amazon India", "https://www.amazon.in", isOnlinePurchase = true),
                VehicleAccessory("acc_v10_3", AccessoryCategory.STYLING_DETAILING, "Bar Tape, Bottle Cages & Ceramic Bike Care", "Supacaz", "Super Sticky Kush Star Fade Bar Tape", "HydroActiv PU cushion", "2024-11-11", 3600, listOf("rc://acc_bar_tape"), "Gurugram Motorrad & Velo Lounge", "https://www.gurugrammotorrad.in", isOnlinePurchase = false)
            ),
            isUsedVehicle = true,
            showroomName = "Gurugram Motorrad & Velo Lounge",
            showroomCity = "Gurugram",
            showroomPhone = "+91 124 412 1969",
            showroomAddress = "Golf Course Extension Rd, Sector 58",
            purchaseDate = "2024-10-14",
            purchasePriceInr = 495000,
            previousOwnersCount = 1,
            previousOwnerName = "Karanvir Singh",
            purchaseOdometerKm = 1100,
            acquisitionNotes = "Inspected FACT 10r carbon frame with zero crash history & fresh waxed drivetrain."
        ),
        Vehicle(
            id = "v11",
            ownerId = "u10",
            name = "Konkan Scrambler Icon",
            make = "Ducati",
            model = "Scrambler Icon Next-Gen",
            year = 2024,
            type = VehicleType.BIKE,
            registrationNo = "MH-01-DS-0803",
            specs = "803cc L-Twin Desmodromic • 73 bhp • Ride-by-Wire • Termignoni",
            mods = listOf("Termignoni Titanium Slip-On", "Ducati Sumped Bash Plate", "Bar-End Mirrors"),
            odometerKm = 7100,
            nextServiceDueDate = "2027-03-12",
            nextServiceKm = 12000,
            insuranceExpiry = "2027-06-25",
            pucExpiry = "2027-04-08",
            photos = listOf("rc://veh_scrambler"),
            serviceLogs = emptyList(),
            fuelLogs = emptyList(),
            accessories = listOf(
                VehicleAccessory("acc_v11_1", AccessoryCategory.EXHAUST_PERFORMANCE, "Slip-On & Full Exhaust Systems", "Termignoni", "Titanium Racing Slip-On", "With up-map key", "2025-01-12", 74000, listOf("rc://acc_exhaust_ti"), "Ducati Infinity Mumbai", "https://www.ducati.com/in/en/home", isOnlinePurchase = false),
                VehicleAccessory("acc_v11_2", AccessoryCategory.PROTECTION_ARMOR, "Bash Plates & Underbody Skid Plates", "Ducati OEM", "Sumped Aluminium Bash Plate", "Factory satin silver", "2025-01-12", 16200, listOf("rc://acc_bash_plate"), "Ducati Infinity Mumbai", "https://www.ducati.com/in/en/home", isOnlinePurchase = false),
                VehicleAccessory("acc_v11_3", AccessoryCategory.ERGONOMICS_CONTROLS, "Rearsets, Levers & Bar-End Mirrors", "Rizoma", "Spy-R / Reverse Retro Bar-End Mirrors", "Black CNC alloy", "2025-03-04", 18500, listOf("rc://acc_rearsets"), "Rizoma Online Store", "https://www.rizoma.com", isOnlinePurchase = true)
            ),
            isUsedVehicle = false,
            showroomName = "Ducati Infinity Motors",
            showroomCity = "Mumbai",
            showroomPhone = "+91 22 6128 0803",
            showroomAddress = "Linking Rd, Santacruz West, Mumbai",
            purchaseDate = "2025-01-05",
            purchasePriceInr = 1095000
        )
    )

    val gearItems: List<GearItem> = listOf(
        GearItem(
            id = "gr1",
            ownerId = "u1",
            category = GearCategory.HELMET,
            name = "AGV K6 Minimalist Matte",
            brand = "AGV",
            size = "M (57-58 cm)",
            purchaseDate = "2021-12-10",
            expiryDate = "2026-12-10", // 5-year helmet replacement due within 30 days -> Triggers Helmet Expiry banner!
            condition = "Good",
            photoUrl = "rc://gear_helmet_carbon",
            specsSummary = "ECE 22.05 • Full-Face Street • Pinlock 70/120, Double D-Ring",
            photos = listOf("rc://gear_helmet_carbon", "rc://gear_helmet_adv", "rc://gear_helmet_track"),
            storeName = "Orion Motors Koramangala",
            storeWebsite = "https://www.orionmotorsindia.com",
            isOnlinePurchase = false
        ),
        GearItem(
            id = "gr2",
            ownerId = "u1",
            category = GearCategory.JACKET,
            name = "Tornado Pro 4 Mesh ADV Jacket",
            brand = "Rynox",
            size = "L (42)",
            purchaseDate = "2024-04-15",
            condition = "Brand New",
            photoUrl = "rc://gear_jacket_mesh",
            specsSummary = "CE Level 2 (Shoulder/Elbow/Back) • High-Airflow Mesh • Rain Liner, Thermal Liner",
            photos = listOf("rc://gear_jacket_mesh", "rc://gear_jacket_touring"),
            storeName = "Rynox Gear Store",
            storeWebsite = "https://www.rynoxgear.com",
            isOnlinePurchase = true
        ),
        GearItem(
            id = "gr3",
            ownerId = "u1",
            category = GearCategory.GLOVES,
            name = "Holeshot Pro Full Gauntlet",
            brand = "Viaterra",
            size = "L",
            purchaseDate = "2024-09-02",
            condition = "Like New",
            photoUrl = "rc://gear_gloves_gauntlet",
            specsSummary = "Full Gauntlet Track • Carbon Knuckle + Knox Scaphoid Slider • Touchscreen Index Tip",
            photos = listOf("rc://gear_gloves_gauntlet", "rc://gear_gloves_mesh"),
            storeName = "Viaterra Gear",
            storeWebsite = "https://www.viaterragear.com",
            isOnlinePurchase = true
        ),
        GearItem(
            id = "gr4",
            ownerId = "u1",
            category = GearCategory.BOOTS,
            name = "Adventure Dry Tour Boots",
            brand = "Forma",
            size = "EU 43 (UK 9)",
            purchaseDate = "2023-11-20",
            condition = "Broken-In & Waterproof",
            photoUrl = "rc://gear_boots_adv",
            specsSummary = "Tall ADV / Touring • 3-Buckle + Velcro • Gore-Tex / Drytex Waterproof",
            photos = listOf("rc://gear_boots_adv", "rc://gear_boots_urban"),
            storeName = "Bikenbiker Indiranagar",
            storeWebsite = "https://www.bikenbiker.com",
            isOnlinePurchase = false
        ),
        GearItem(
            id = "gr5",
            ownerId = "u1",
            category = GearCategory.LUGGAGE,
            name = "Claw Mini 48L Tailbag",
            brand = "Viaterra",
            size = "48L Tailbag",
            purchaseDate = "2024-01-11",
            condition = "Good (All Buckles Intact)",
            photoUrl = "rc://gear_luggage_tailbag",
            specsSummary = "Tailbag / Rackless • Quick-Release Straps • 100% Waterproof Dryliner",
            photos = listOf("rc://gear_luggage_tailbag", "rc://gear_luggage_panniers"),
            storeName = "Viaterra Gear",
            storeWebsite = "https://www.viaterragear.com",
            isOnlinePurchase = true
        ),
        GearItem(
            id = "gr6",
            ownerId = "u1",
            category = GearCategory.INTERCOM,
            name = "50S Mesh Intercom",
            brand = "Sena",
            size = "Harman Kardon HD + Clamp",
            purchaseDate = "2025-02-18",
            condition = "Mint Battery",
            photoUrl = "rc://gear_intercom_mesh",
            specsSummary = "Mesh 2.0 + Bluetooth 5 • Open Mesh • 2+ km • Firmware Updated",
            photos = listOf("rc://gear_intercom_mesh", "rc://gear_intercom_speakers"),
            storeName = "HighNote Performance",
            storeWebsite = "https://www.highnoteperformance.com",
            isOnlinePurchase = true
        ),
        GearItem(
            id = "gr7",
            ownerId = "u1",
            category = GearCategory.CAMERA,
            name = "Hero 12 Black Chin Mount Kit",
            brand = "GoPro",
            size = "256GB + 3 Enduro",
            purchaseDate = "2024-08-05",
            condition = "Mint",
            photoUrl = "rc://gear_camera_chin",
            specsSummary = "5.3K 60fps • HyperSmooth • Helmet Chin Mount • External Helmet Mic",
            photos = listOf("rc://gear_camera_chin", "rc://gear_camera_360"),
            storeName = "Amazon India",
            storeWebsite = "https://www.amazon.in",
            isOnlinePurchase = true
        ),
        GearItem(
            id = "gr8",
            ownerId = "u1",
            category = GearCategory.LUGGAGE,
            name = "Oxus Magnetic Tank Bag",
            brand = "Viaterra",
            size = "13L Tank Bag",
            purchaseDate = "2025-06-01",
            condition = "Brand New",
            photoUrl = "rc://gear_luggage_tankbag",
            specsSummary = "Magnetic / Strap Tank Bag • Magnetic Tank Mount • Rain Cover Included",
            photos = listOf("rc://gear_luggage_tankbag", "rc://gear_luggage_tailbag"),
            storeName = "Bikenbiker Indiranagar",
            storeWebsite = "https://www.bikenbiker.com",
            isOnlinePurchase = false
        )
    )

    val marketplaceListings: List<MarketplaceListing> = listOf(
        MarketplaceListing(
            id = "m1",
            sellerId = "u2",
            title = "2023 Royal Enfield Interceptor 650 Chrome",
            category = ListingCategory.BIKES,
            priceInr = 285000,
            year = 2023,
            city = "Bengaluru",
            condition = "Mint • 8,400 km",
            specs = "648cc Parallel Twin • Alloy Wheels • AEW Exhaust + Stock",
            description = "Single owner, KA-03 registered, zero drops, full RE service history. Comes with touring seat and backrest.",
            photos = listOf(
                "rc://mkt_int650_1",
                "rc://mkt_int650_2"
            ),
            isNegotiable = true,
            sellerRating = 4.9f,
            chatMessages = listOf(
                ChatMessage("cm1", "u1", "Hi Vikram, is the stock exhaust included in ₹2.85L?", "2h ago"),
                ChatMessage("cm2", "u2", "Yes Arjun, both AEW and stock pipes included!", "1h ago")
            )
        ),
        MarketplaceListing(
            id = "m2",
            sellerId = "u5",
            title = "2024 Trek Checkpoint SL 5 Gravel Bike",
            category = ListingCategory.BICYCLES,
            priceInr = 215000,
            year = 2024,
            city = "Bengaluru",
            condition = "Excellent • 1,850 km",
            specs = "500 OCLV Carbon • Shimano GRX 2x11 • Tubeless 40c",
            description = "Clean gravel rig with full service records at BumsOnTheSaddle. Never crashed, mechanicals 10/10.",
            photos = listOf(
                "rc://mkt_bicycle_trek",
                "rc://veh_bicycle_gravel1"
            ),
            isNegotiable = true,
            sellerRating = 4.8f
        ),
        MarketplaceListing(
            id = "m3",
            sellerId = "u3",
            title = "Alpinestars GP Pro R3 Gloves (Size L)",
            category = ListingCategory.GEAR,
            priceInr = 14500,
            year = 2025,
            city = "Pune",
            condition = "Used Twice • Like New",
            specs = "Kangaroo leather palm • DFS knuckle sliders • Size L",
            description = "Bought for MMRT track day, slightly tight on my thumb. No scuffs at all.",
            photos = listOf("rc://mkt_gloves"),
            isNegotiable = false,
            sellerRating = 4.9f
        ),
        MarketplaceListing(
            id = "m4",
            sellerId = "u4",
            title = "2022 KTM 390 Adventure Spoke Wheel",
            category = ListingCategory.BIKES,
            priceInr = 265000,
            year = 2022,
            city = "Chandigarh",
            condition = "Very Good • 16,500 km",
            specs = "373cc • Quickshifter+ • Rally Footpegs • Handlebar Risers",
            description = "One Ladakh trip completed without a hiccup. Fresh Metzeler Tourance tyres.",
            photos = listOf("rc://mkt_ktm390"),
            isNegotiable = true,
            sellerRating = 5.0f
        ),
        MarketplaceListing(
            id = "m5",
            sellerId = "u9",
            title = "Brembo RCS19 Radial Brake Master Cylinder",
            category = ListingCategory.SPARES,
            priceInr = 22000,
            year = 2024,
            city = "Hyderabad",
            condition = "Open Box • Unused",
            specs = "19x18/20 adjustable ratio • Folding lever • Genuine Italy",
            description = "Ordered for my Street Triple but upgraded bike instead. Comes with reservoir bracket.",
            photos = listOf("rc://mkt_brembo"),
            isNegotiable = false,
            sellerRating = 4.7f
        ),
        MarketplaceListing(
            id = "m6",
            sellerId = "u10",
            title = "2023 Specialized Allez Sprint Road Bike",
            category = ListingCategory.BICYCLES,
            priceInr = 185000,
            year = 2023,
            city = "Mumbai",
            condition = "Clean • 2,900 km",
            specs = "D'Aluisio Smartweld Alloy • Shimano 105 12-Speed • Hydraulic Disc",
            description = "Enthusiast-owned aero alloy road bike. Zero crashes, fresh GP 5000 S TR tyres & Supacaz tape.",
            photos = listOf("rc://mkt_bicycle_road"),
            isNegotiable = true,
            sellerRating = 4.8f
        ),
        MarketplaceListing(
            id = "m7",
            sellerId = "u6",
            title = "Shoei RF-1400 Helmet + Photochromic Visor",
            category = ListingCategory.GEAR,
            priceInr = 41000,
            year = 2025,
            city = "Chennai",
            condition = "Mint • 4 Months Old",
            specs = "Snell M2020R • Size M • Transitions Visor included",
            description = "Manufactured Nov 2025. Always worn with balaclava. Box and Pinlock included.",
            photos = listOf("rc://mkt_shoei"),
            isNegotiable = true,
            sellerRating = 4.9f
        ),
        MarketplaceListing(
            id = "m8",
            sellerId = "u11",
            title = "Givi Trekker Outback 42L Aluminium Top Box",
            category = ListingCategory.SPARES,
            priceInr = 24500,
            year = 2024,
            city = "Bengaluru",
            condition = "Good • Minor Trail Stickers",
            specs = "Monokey • Fits Himalayan/Tiger/GS • 2 Keys",
            description = "Waterproof aluminium monokey top case with inner liner mat.",
            photos = listOf("rc://mkt_topbox"),
            isNegotiable = true,
            sellerRating = 4.8f
        ),
        MarketplaceListing(
            id = "m9",
            sellerId = "u1",
            title = "Viaterra Leh Saddlebags (60L Pair)",
            category = ListingCategory.GEAR,
            priceInr = 3800,
            year = 2024,
            city = "Bengaluru",
            condition = "Good • Clean Zippers",
            specs = "60L Combined • 100% Waterproof Rain Liners",
            description = "Used on two weekend rides before switching to Claw Mini tailbag.",
            photos = listOf("rc://mkt_saddle"),
            isNegotiable = true,
            status = ListingStatus.ACTIVE,
            sellerRating = 4.9f
        ),
        MarketplaceListing(
            id = "m10",
            sellerId = "u1",
            title = "Stock Exhaust Can — RE Himalayan 450",
            category = ListingCategory.SPARES,
            priceInr = 5500,
            year = 2024,
            city = "Bengaluru",
            condition = "Take-Off • 500 km",
            specs = "OEM Stainless Exhaust + Heat Shield",
            description = "Removed at 500 km service, zero scratches.",
            photos = listOf("rc://mkt_exhaust"),
            isNegotiable = false,
            status = ListingStatus.SOLD,
            sellerRating = 4.9f
        )
    )

    val garages: List<GaragePlace> = listOf(
        GaragePlace(
            id = "ga1",
            name = "Highlander Moto Works",
            type = GarageType.SERVICE_CENTER,
            city = "Bengaluru",
            state = "Karnataka",
            address = "100 Feet Rd, Indiranagar, Bengaluru",
            phone = "+91 80 4112 8890",
            brands = listOf("Royal Enfield", "Triumph", "BMW", "KTM"),
            services = listOf("Periodic Service", "Fork Seal Rebuild", "ECU Diagnostics", "Aux Light Fitment"),
            hours = "9:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 3,
            distanceKm = 3.4f,
            photoUrl = "rc://gar_highlander",
            ownerUserId = "u1",
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Precision ADV & Superbike Workshop + Expedition Mods Counter",
            websiteUrl = "https://www.highlandermotoworks.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/highlandermotoworks",
                "whatsapp" to "https://wa.me/918041128890",
                "youtube" to "https://youtube.com/@highlandermotoworks",
                "maps" to "https://maps.google.com/?q=Highlander+Moto+Works+Indiranagar+Bengaluru",
                "website" to "https://www.highlandermotoworks.in"
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_ga1_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
                    subCategory = "Crash Guards & Engine Bars",
                    brand = "Zana",
                    productName = "Himalayan 450 Crash Guard + Delrin Sliders",
                    priceInr = 6899,
                    mrpInr = 7499,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield"),
                    specsSummary = "Powder-coated seamless steel tube, frame-mounted brace",
                    photos = listOf("rc://acc_crash_bars", "rc://acc_bash_plate")
                ),
                PartnerProductItem(
                    id = "pp_ga1_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LIGHTING_ELECTRICAL.label,
                    subCategory = "Auxiliary Pods & Fog Lamps",
                    brand = "Maddog",
                    productName = "ScoutX 4800L LED Aux Light Kit",
                    priceInr = 5750,
                    mrpInr = 6200,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE, VehicleType.BICYCLE),
                    compatibleMakes = listOf("Royal Enfield", "Triumph", "KTM", "BMW Motorrad"),
                    specsSummary = "4800 Lumens pair, IP68 waterproof, Pro relay harness compatible",
                    photos = listOf("rc://acc_aux_pods", "rc://acc_wiring_horn")
                ),
                PartnerProductItem(
                    id = "pp_ga1_3",
                    domain = ProductDomain.FLUIDS_CARE,
                    categoryName = "Engine Oils & Spares",
                    subCategory = "Full Synthetic Oil",
                    brand = "Motul",
                    productName = "7100 4T 10W-50 Ester Synthetic (1L)",
                    priceInr = 1099,
                    mrpInr = 1220,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield", "KTM", "Triumph", "BMW Motorrad"),
                    specsSummary = "API SP, JASO MA2, ideal for high-revving 400cc+ singles & twins",
                    photos = listOf("rc://prod_fluids_care")
                ),
                PartnerProductItem(
                    id = "pp_ga1_4",
                    domain = ProductDomain.FLUIDS_CARE,
                    categoryName = "Chain & Drive Care",
                    subCategory = "Lubricants & Cleaners",
                    brand = "Motul",
                    productName = "C2+ Chain Lube Road & Off-Road Twin Pack",
                    priceInr = 1150,
                    mrpInr = 1320,
                    stockStatus = StockStatus.LOW_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield", "Triumph", "KTM", "Kawasaki"),
                    specsSummary = "400ml C1 Chain Clean + 400ml C2 Chain Lube + Grunge Brush",
                    photos = listOf("rc://prod_fluids_care")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga1_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "ADV & Twin Periodic Oil + 32-Point Check",
                    description = "Motul 7100 ester oil swap, OEM oil filter, chain slack calibration, brake pad thickness audit & torque check.",
                    priceFromInr = 2800,
                    priceToInr = 4500,
                    estimatedDuration = "2–3 hrs",
                    warrantyNote = "30-day workmanship warranty",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_ga1_2",
                    category = ServicePackageCategory.ENGINE_CLUTCH,
                    title = "Valve Clearance & Shim Calibration",
                    description = "Cold-engine valve lash measurement, OEM shim swap, throttle body sync & OBD scan.",
                    priceFromInr = 3200,
                    priceToInr = 5800,
                    estimatedDuration = "1 Day",
                    warrantyNote = "5,000 km seal & clearance guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_ga1_3",
                    category = ServicePackageCategory.ACCESSORY_FITMENT,
                    title = "Aux Light Relay Harness & Crash Bar Fitment",
                    description = "Clean ignition-switched fuse block wiring, heat-shrink joints & loctited frame-bar installation.",
                    priceFromInr = 1200,
                    priceToInr = 2400,
                    estimatedDuration = "2 hrs",
                    warrantyNote = "Lifetime wiring splice guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_ga1_4",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "USD Fork Oil, Seal & Sag Setup",
                    description = "SKF low-friction fork seals, Maxima racing fork oil & rider-weight preload tuning.",
                    priceFromInr = 3600,
                    priceToInr = 5200,
                    estimatedDuration = "4 hrs",
                    warrantyNote = "6-month seal leak cover",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv1",
                    userId = "u2",
                    rating = 5,
                    comment = "Did my Tiger 900 pre-ride fork seal refresh and wiring loom cleanup cleanly. Zero rattles and itemized invoice.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "USD Fork Oil, Seal & Sag Setup",
                    photos = listOf("rc://rev_service_fork"),
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u3", "u4"),
                    ownerReply = OwnerReply("Thanks Vikram! Glad the Tiger felt planted through Coorg.", "5d ago")
                ),
                GarageReview(
                    id = "grv1b",
                    userId = "u11",
                    rating = 5,
                    comment = "Picked up Maddog ScoutX pods + got them wired on ignition trigger in 90 minutes flat.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Aux Light Relay Harness & Crash Bar Fitment",
                    photos = listOf("rc://rev_fitment_aux"),
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u2"),
                    ownerReply = OwnerReply("Always happy to keep night rides bright & battery-safe!", "1w ago")
                ),
                GarageReview(
                    id = "grv2",
                    userId = "u6",
                    rating = 5,
                    comment = "Stocked genuine Motul 7100 and cleaned throttle bodies right before our MMRT run.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "ADV & Twin Periodic Oil + 32-Point Check",
                    isVerifiedCustomer = false,
                    helpfulVoterIds = listOf("u1")
                )
            )
        ),
        GaragePlace(
            id = "ga_store_orion",
            name = "Orion Motors Koramangala",
            type = GarageType.GEAR_STORE,
            city = "Bengaluru",
            state = "Karnataka",
            address = "80 Feet Rd, Koramangala 4th Block, Bengaluru",
            phone = "+91 80 4118 7766",
            brands = listOf("AGV", "Shoei", "Rynox", "Viaterra", "Cardo", "Insta360", "Forma"),
            services = listOf("Helmet Sizing & Fitment", "Intercom Installation", "Crash Replacement Support"),
            hours = "10:00 AM – 8:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 4.5f,
            photoUrl = "rc://gar_store_orion",
            ownerUserId = "u2",
            roles = listOf(PartnerRole.STORE),
            tagline = "Authorized ECE 22.06 Helmet Vault, Touring Jackets & Comm Tech Store",
            websiteUrl = "https://www.orionmotorsindia.com",
            isOnlineStore = true,
            isVerifiedPartner = true,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/orionmotorsindia",
                "whatsapp" to "https://wa.me/918041187766",
                "facebook" to "https://facebook.com/orionmotorsindia",
                "website" to "https://www.orionmotorsindia.com"
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_orion_1",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.HELMET.label,
                    subCategory = "Full-Face Carbon / Street",
                    brand = "AGV",
                    productName = "K6 S ECE 22.06 Carbon-Aramid",
                    priceInr = 46900,
                    mrpInr = 49900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "1,255g lightweight shell, Pinlock 120 MaxVision included, Double-D ring",
                    photos = listOf("rc://gear_helmet_carbon", "rc://gear_helmet_track")
                ),
                PartnerProductItem(
                    id = "pp_orion_2",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.JACKET.label,
                    subCategory = "Touring / Mesh All-Season",
                    brand = "Rynox",
                    productName = "Tornado Pro 4 Level-2 Mesh Jacket",
                    priceInr = 8950,
                    mrpInr = 9450,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Knox Microlock CE Level 2 shoulder, elbow, back & chest armor + rain liner",
                    photos = listOf("rc://gear_jacket_mesh", "rc://gear_jacket_touring")
                ),
                PartnerProductItem(
                    id = "pp_orion_3",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.GLOVES.label,
                    subCategory = "Full Gauntlet Track",
                    brand = "Viaterra",
                    productName = "Grid Mk3 Full Gauntlet Gloves",
                    priceInr = 5699,
                    mrpInr = 5999,
                    stockStatus = StockStatus.LOW_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Goatskin palm, KNOX SPS scaphoid sliders, SuperFabric pinkie bridge",
                    photos = listOf("rc://gear_gloves_gauntlet", "rc://gear_gloves_adv")
                ),
                PartnerProductItem(
                    id = "pp_orion_4",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.INTERCOM.label,
                    subCategory = "Dynamic Mesh Intercom",
                    brand = "Cardo",
                    productName = "Packtalk Edge JBL Single Pack",
                    priceInr = 33999,
                    mrpInr = 35999,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Air Mount magnetic cradle, 40mm JBL speakers, DMC Gen 2 up to 15 riders",
                    photos = listOf("rc://gear_intercom_mesh", "rc://gear_intercom_speakers")
                ),
                PartnerProductItem(
                    id = "pp_orion_5",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.CAMERA.label,
                    subCategory = "360° Motorcycle Bundle",
                    brand = "Insta360",
                    productName = "X4 Moto Action Kit (8K 360°)",
                    priceInr = 54990,
                    mrpInr = 58990,
                    stockStatus = StockStatus.PRE_ORDER,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE, VehicleType.BICYCLE),
                    specsSummary = "8K 30fps 360°, invisible selfie stick clamp + heavy-duty handlebar mount",
                    photos = listOf("rc://gear_camera_360", "rc://gear_camera_bar")
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_orion_1",
                    userId = "u1",
                    rating = 5,
                    comment = "Measured my crown size accurately and swapped cheek pads for my AGV K6 so zero hot spots on 500km rides.",
                    date = "4d ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "AGV K6 Minimalist Matte (Helmet)",
                    photos = listOf("rc://gear_helmet_carbon"),
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u2", "u11"),
                    ownerReply = OwnerReply("Appreciate it Arjun! Safe miles in the K6.", "2d ago")
                ),
                GarageReview(
                    id = "grv_orion_2",
                    userId = "u9",
                    rating = 5,
                    comment = "Installed Cardo Packtalk speakers flush inside helmet pockets before shipping out the same evening.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "Cardo Packtalk Edge JBL",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga_store_bikenbiker",
            name = "Bikenbiker Indiranagar",
            type = GarageType.GEAR_STORE,
            city = "Bengaluru",
            state = "Karnataka",
            address = "12th Main Rd, HAL 2nd Stage, Indiranagar",
            phone = "+91 80 4099 2211",
            brands = listOf("Barkbusters", "SW-Motech", "Forma", "Givi", "Denali", "Brembo"),
            services = listOf("Luggage Rack Fitment", "Boot Try-On", "Aux Wiring Setup"),
            hours = "10:30 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 1,
            distanceKm = 3.1f,
            photoUrl = "rc://gar_store_bikenbiker",
            ownerUserId = null, // Claimable storefront!
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "Hard Adventure Protection, European Boots & Expedition Luggage",
            websiteUrl = "https://www.bikenbiker.com",
            isOnlineStore = true,
            isVerifiedPartner = true,
            socialLinks = mapOf(
                "instagram" to "https://instagram.com/bikenbiker",
                "youtube" to "https://youtube.com/@bikenbikerindia",
                "whatsapp" to "https://wa.me/918040992211",
                "website" to "https://www.bikenbiker.com"
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_bnb_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
                    subCategory = "Handguards & Lever Guards",
                    brand = "Barkbusters",
                    productName = "VPS Two-Point Handguard Kit",
                    priceInr = 11200,
                    mrpInr = 11800,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield", "Triumph", "BMW Motorrad", "Honda"),
                    specsSummary = "Heat-treated aluminium backbone with replaceable VPS impact shells",
                    photos = listOf("rc://acc_handguards")
                ),
                PartnerProductItem(
                    id = "pp_bnb_2",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.BOOTS.label,
                    subCategory = "Tall ADV / Touring Boots",
                    brand = "Forma",
                    productName = "Adventure Dry Waterproof Boots",
                    priceInr = 26900,
                    mrpInr = 28500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Full-grain oiled leather, Drytex waterproof membrane, CE ankle TPU cups",
                    photos = listOf("rc://gear_boots_adv", "rc://gear_boots_urban")
                ),
                PartnerProductItem(
                    id = "pp_bnb_3",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LUGGAGE_RACKS.label,
                    subCategory = "Pannier Racks & Top Boxes",
                    brand = "SW-Motech",
                    productName = "TRAX ADV Aluminium Top Case 38L",
                    priceInr = 39500,
                    mrpInr = 42000,
                    stockStatus = StockStatus.LOW_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Triumph", "BMW Motorrad", "Royal Enfield"),
                    specsSummary = "1.5mm robot-welded aluminium, dustproof & waterproof lid seal",
                    photos = listOf("rc://acc_panniers", "rc://acc_tail_rack")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_bnb_1",
                    category = ServicePackageCategory.ACCESSORY_FITMENT,
                    title = "Barkbusters & Luggage Rack Installation",
                    description = "Bar-end thread prep, throttle free-play check & rack torque alignment.",
                    priceFromInr = 850,
                    priceToInr = 1600,
                    estimatedDuration = "1.5 hrs",
                    warrantyNote = "Re-torque free within 500 km",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_bnb_1",
                    userId = "u1",
                    rating = 5,
                    comment = "Tried EU 42 vs 43 Forma Adventure boots with touring socks before buying, plus got Barkbusters fitted.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Forma Adventure Dry Boots + Barkbusters",
                    photos = listOf("rc://acc_handguards"),
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga_showroom_triumph",
            name = "Keerthi Triumph BLR",
            type = GarageType.SHOWROOM,
            city = "Bengaluru",
            state = "Karnataka",
            address = "Residency Rd, Ashok Nagar, Bengaluru",
            phone = "+91 80 4092 0765",
            brands = listOf("Triumph"),
            services = listOf("New Triumph Sales", "Approved Pre-Owned", "Authorized ECU & Annual Service"),
            hours = "9:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 5.0f,
            photoUrl = "rc://gar_showroom_keerthi",
            ownerUserId = null, // Claimable storefront!
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Authorized Triumph Showroom, Approved Used & Master Technician Service Bay",
            websiteUrl = "https://www.triumphmotorcycles.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_tr_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Triumph",
                    model = "Scrambler 400 X",
                    variant = "Matt Khaki Green / Fusion White",
                    year = 2026,
                    isUsed = false,
                    priceInr = 329000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Ready to Register",
                    specsSummary = "398cc TR-Series • 40 PS • 19-in Front Wheel • Switchable Traction Control",
                    highlights = "Complimentary Lower Engine Bars & Sump Plate offer this month",
                    photos = listOf("rc://veh_scrambler")
                ),
                ShowroomVehicleUnit(
                    id = "su_tr_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Triumph",
                    model = "Tiger 900 Rally Pro",
                    variant = "Ash Grey / Intense Orange",
                    year = 2026,
                    isUsed = false,
                    priceInr = 1795000,
                    testRideAvailable = true,
                    availabilityLabel = "Demo Test Ride Ready",
                    specsSummary = "888cc T-Plane Triple • 108 PS • Showa Long-Travel • Heated Grips & Seats",
                    highlights = "Triumph Finance flexible balloon EMI plans available",
                    photos = listOf("rc://veh_tiger900")
                ),
                ShowroomVehicleUnit(
                    id = "su_tr_3",
                    vehicleType = VehicleType.BIKE,
                    make = "Triumph",
                    model = "Speed 400",
                    variant = "Carnival Red (Approved Used)",
                    year = 2024,
                    isUsed = true,
                    priceInr = 224000,
                    odometerKm = 3900,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "Triumph Approved Used",
                    specsSummary = "Single Owner • Bar-End Mirrors • Fresh 1st-Year Service Done",
                    highlights = "Includes 12-month Approved Used Powertrain Warranty",
                    photos = listOf("rc://veh_striple1")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_tr_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LUGGAGE_RACKS.label,
                    subCategory = "OEM Pannier Kits",
                    brand = "Triumph OEM",
                    productName = "Expedition Aluminium Pannier Pair",
                    priceInr = 96000,
                    mrpInr = 99500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Triumph"),
                    specsSummary = "Single ignition key barrel compatibility, 37L capacity per side",
                    photos = listOf("rc://acc_panniers")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_tr_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "Triumph Annual / 16,000 km Inspection",
                    description = "Castrol Power1 Racing 10W50, throttle body balance, official Triumph diagnostic health report.",
                    priceFromInr = 8500,
                    priceToInr = 16500,
                    estimatedDuration = "4–5 hrs",
                    warrantyNote = "Global Triumph service stamp",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_tr_1",
                    userId = "u1",
                    rating = 5,
                    comment = "Picked up my Approved Used Street Triple 765 R here—every service log verified and annual inspection always spotless.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Street Triple 765 R (Approved Used + Service)",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u2")
                ),
                GarageReview(
                    id = "grv_tr_2",
                    userId = "u2",
                    rating = 5,
                    comment = "Delivered my Tiger 900 Rally Pro with Expedition Panniers pre-keyed to ignition.",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Tiger 900 Rally Pro + Panniers",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga2",
            name = "BumsOnTheSaddle Cycle Studio",
            type = GarageType.CUSTOM_SHOP,
            city = "Bengaluru",
            state = "Karnataka",
            address = "Infantry Rd, Shivajinagar, Bengaluru",
            phone = "+91 80 4127 7788",
            brands = listOf("Trek", "Specialized", "Shimano", "Garmin", "Fox"),
            services = listOf("3D Retül Bike Fit", "Suspension Fork Service", "Wheel Truing", "Hot-Wax Drivetrain"),
            hours = "9:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 1,
            distanceKm = 6.8f,
            photoUrl = "rc://gar_bums",
            ownerUserId = "u5",
            roles = listOf(PartnerRole.STORE, PartnerRole.SHOWROOM, PartnerRole.MECHANIC),
            tagline = "Pro Road, Gravel & MTB Cycle Studio, Retül Fit Lab & Precision Workshop",
            websiteUrl = "https://www.bumsonthesaddle.com",
            isOnlineStore = true,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_bot_1",
                    vehicleType = VehicleType.BICYCLE,
                    make = "Trek",
                    model = "Checkpoint SL 6 AXS",
                    variant = "500 OCLV Carbon • Matte Pennyflake",
                    year = 2026,
                    isUsed = false,
                    priceInr = 365000,
                    testRideAvailable = true,
                    availabilityLabel = "Test Ride Ready • Size 52/54/56",
                    specsSummary = "SRAM Rival eTap AXS 1x12 • IsoSpeed Decoupler • Bontrager Paradigm Comp",
                    highlights = "Includes complimentary 3D bike fit & tubeless sealant setup",
                    photos = listOf("rc://veh_bicycle_gravel1")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_t4_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.SUSPENSION_CHASSIS.label,
                    subCategory = "MTB Suspension Forks & Dropper Posts",
                    brand = "Fox Racing Shox",
                    productName = "Transfer Factory Dropper Post (150mm)",
                    priceInr = 34500,
                    mrpInr = 36900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BICYCLE),
                    compatibleMakes = listOf("Trek", "Specialized", "Giant"),
                    specsSummary = "Kashima coated 150mm internal cable dropper with Fox 1x lever",
                    photos = listOf("rc://acc_mtb_fork")
                ),
                PartnerProductItem(
                    id = "pp_t4_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LUGGAGE_RACKS.label,
                    subCategory = "Bikepacking Frame Bags, Panniers & Racks",
                    brand = "Ortlieb",
                    productName = "Seat-Pack 16.5L Waterproof Saddlebag",
                    priceInr = 16500,
                    mrpInr = 17900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BICYCLE),
                    compatibleMakes = listOf("Trek", "Canyon", "Giant", "Polygon / Marin"),
                    specsSummary = "IP64 welded nylon, air-release valve, anti-sway dropper strap",
                    photos = listOf("rc://acc_bikepacking")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_t4_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "Fox / RockShox 50-Hr Fork Service & Brake Bleed",
                    description = "Lower-leg bath oil swap, SKF wiper seal clean & Shimano/SRAM hydraulic bleed.",
                    priceFromInr = 2800,
                    priceToInr = 4900,
                    estimatedDuration = "1 Day",
                    warrantyNote = "30-day seal & bleed warranty",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                ),
                PartnerServiceItem(
                    id = "ps_t4_2",
                    category = ServicePackageCategory.ENGINE_CLUTCH,
                    title = "Retül 3D Pro Bike Fit + Hot-Wax Drivetrain",
                    description = "Cleat alignment, saddle pressure mapping & ultrasonic Silca hot-wax dip.",
                    priceFromInr = 5500,
                    priceToInr = 9500,
                    estimatedDuration = "3 hrs",
                    warrantyNote = "Free 30-day micro-adjustment follow-up",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv3",
                    userId = "u1",
                    rating = 5,
                    comment = "Retül fit and Silca drivetrain hot-wax on my Checkpoint SL 6 right before Sakleshpur trail—zero knee hot spots.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Retül 3D Pro Bike Fit + Hot-Wax Drivetrain",
                    photos = listOf("rc://acc_mtb_fork"),
                    isVerifiedCustomer = true,
                    ownerReply = OwnerReply("Checkpoint looked rapid on Bisle Ghat!", "1w ago")
                )
            )
        ),
        GaragePlace(
            id = "ga3",
            name = "Madhus Tyre & Wheel Hub",
            type = GarageType.TYRE,
            city = "Bengaluru",
            state = "Karnataka",
            address = "Langford Road, Shanthi Nagar",
            phone = "+91 80 2222 7788",
            brands = listOf("Continental", "Maxxis", "Pirelli", "Metzeler", "Michelin"),
            services = listOf("Road-Force Moto Balancing", "Bicycle Carbon Wheel Truing", "Tubeless Setup", "Precision Puncture Repair"),
            hours = "9:00 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 1,
            distanceKm = 5.1f,
            photoUrl = "rc://gar_madhus",
            ownerUserId = null, // Claimable!
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "Superbike Tyres, Carbon Bicycle Wheel Truing & Gravel/MTB Tubeless Bay",
            websiteUrl = "https://www.madhusindia.com",
            isOnlineStore = false,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_mad_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.TYRES_WHEELS.label,
                    subCategory = "Road, Gravel & MTB Tubeless Tyres",
                    brand = "Maxxis",
                    productName = "Rambler EXO/TR 700x45c Gravel Pair",
                    priceInr = 11200,
                    mrpInr = 12400,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BICYCLE),
                    compatibleMakes = listOf("Trek", "Giant", "Canyon", "Specialized"),
                    specsSummary = "120 TPI dual-compound fast gravel rubber with EXO sidewall guard",
                    photos = listOf("rc://acc_bicycle_tyres")
                ),
                PartnerProductItem(
                    id = "pp_mad_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.TYRES_WHEELS.label,
                    subCategory = "Moto ADV, Sport & Touring Tyres",
                    brand = "Pirelli",
                    productName = "Diablo Rosso IV (120/70 + 180/55 ZR17 Set)",
                    priceInr = 34500,
                    mrpInr = 36800,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Triumph", "Kawasaki", "Ducati", "KTM"),
                    specsSummary = "Bi-compound silica rear for razor-sharp lean grip in dry & wet",
                    photos = listOf("rc://acc_track_tyres")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_mad_1",
                    category = ServicePackageCategory.TYRE_ALIGNMENT,
                    title = "Bicycle Carbon Wheel Truing & Tubeless Conversion",
                    description = "Tensio spoke balancing, rim tape wrap, Stan's sealant fill & bead seating.",
                    priceFromInr = 1100,
                    priceToInr = 2200,
                    estimatedDuration = "1 hr",
                    warrantyNote = "30-day true & airtight seal guarantee",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                ),
                PartnerServiceItem(
                    id = "ps_mad_2",
                    category = ServicePackageCategory.TYRE_ALIGNMENT,
                    title = "Touchless Superbike Tyre Mount & Dynamic Balance",
                    description = "Nylon-head rim protection + stick-on counterweight dynamic balancing.",
                    priceFromInr = 900,
                    priceToInr = 1500,
                    estimatedDuration = "45 mins",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv4",
                    userId = "u1",
                    rating = 5,
                    comment = "No rim scratches mounting Diablo Rosso IVs on the Striple and flawless Maxxis tubeless setup on my Trek Checkpoint!",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Maxxis Rambler + Diablo Rosso IV Mounting",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga_showroom_autocraft",
            name = "AutoCraft Pre-Owned Bikes & Cycles",
            type = GarageType.SHOWROOM,
            city = "Mumbai",
            state = "Maharashtra",
            address = "Linking Rd, Bandra West, Mumbai",
            phone = "+91 22 4018 9090",
            brands = listOf("BMW Motorrad", "Ducati", "Canyon", "Specialized"),
            services = listOf("Certified Pre-Owned Superbikes", "Inspected Carbon Road & Gravel Bikes", "XPEL PPF"),
            hours = "10:30 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.6f,
            reviewCount = 1,
            distanceKm = 38.0f,
            photoUrl = "rc://gar_showroom_autocraft",
            ownerUserId = "u10",
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC),
            tagline = "Inspected Pre-Owned ADVs, Carbon Road & Gravel Bicycles & Concierge Audit",
            websiteUrl = "https://www.autocraftmumbai.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_ac_1",
                    vehicleType = VehicleType.BIKE,
                    make = "BMW Motorrad",
                    model = "F 850 GS Rallye",
                    variant = "Pro ESA + Quickshifter",
                    year = 2022,
                    isUsed = true,
                    priceInr = 1045000,
                    odometerKm = 12600,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "60-Point Inspected",
                    specsSummary = "BMW Bavaria Service History • Touratech Skid Plate • Fresh Scorpion Rally STR",
                    highlights = "Zero accident/flood history certificate + RTO transfer desk",
                    photos = listOf("rc://veh_r1250gs")
                ),
                ShowroomVehicleUnit(
                    id = "su_ac_2",
                    vehicleType = VehicleType.BICYCLE,
                    make = "Canyon",
                    model = "Grizl CF SL 6 AXS",
                    variant = "Oregano Matte • Size M",
                    year = 2024,
                    isUsed = true,
                    priceInr = 245000,
                    odometerKm = 1400,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "Certified Used • 50mm Gravel",
                    specsSummary = "Ultrasonic Carbon Frame Audit • SRAM Apex XPLR AXS • Fresh Tubeless",
                    highlights = "7-day return & drivetrain warranty option",
                    photos = listOf("rc://veh_bicycle_gravel1")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ac_1",
                    category = ServicePackageCategory.ENGINE_CLUTCH,
                    title = "60-Point Pre-Purchase Inspection (Moto / Carbon Bicycle)",
                    description = "Compression & OBD scan for motorcycles, ultrasonic carbon check & groupset wear audit for bicycles.",
                    priceFromInr = 1800,
                    priceToInr = 4500,
                    estimatedDuration = "2 hrs",
                    warrantyNote = "Signed 8-page inspection dossier",
                    supportedTypes = listOf(VehicleType.BIKE, VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_ac_1",
                    userId = "u8",
                    rating = 5,
                    comment = "Got a pre-purchase ultrasonic carbon & OBD inspection before picking up my Tarmac—worth every rupee.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "60-Point Pre-Purchase Inspection",
                    isVerifiedCustomer = false,
                    ownerReply = OwnerReply("Thanks Devika! Always inspect the frame & logs before signing.", "2w ago")
                )
            )
        ),
        GaragePlace(
            id = "ga4",
            name = "Obsidian Ceramic & PPF Studio",
            type = GarageType.DETAILING,
            city = "Bengaluru",
            state = "Karnataka",
            address = "HSR Layout Sector 2",
            phone = "+91 99002 33445",
            brands = listOf("XPEL", "RideWrap", "Gtechniq", "All Motorcycles & Bicycles"),
            services = listOf("Self-Healing PPF", "RideWrap Carbon Frame Wrap", "9H Ceramic Coating", "Mud Decontamination Wash"),
            hours = "10:00 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 1,
            distanceKm = 7.9f,
            photoUrl = "rc://gar_detail",
            ownerUserId = "u11",
            roles = listOf(PartnerRole.MECHANIC),
            tagline = "Dust-Free Climate Bay for XPEL Tank PPF, RideWrap Frame Shields & Mud Restoration",
            websiteUrl = "https://www.obsidiandetail.in",
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga4_1",
                    category = ServicePackageCategory.DETAILING_PPF,
                    title = "Motorcycle Full Tank & Fairing Self-Healing PPF",
                    description = "Precision plotter-cut 8.5 mil TPU film with 5-year yellowing warranty.",
                    priceFromInr = 8500,
                    priceToInr = 18500,
                    estimatedDuration = "1 Day",
                    warrantyNote = "5-Year XPEL Film Warranty",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_ga4_2",
                    category = ServicePackageCategory.DETAILING_PPF,
                    title = "RideWrap Bicycle Frame PPF & Mud Decontamination",
                    description = "Full frame stone-chip wrap, Muc-Off drivetrain spa & ceramic sealant.",
                    priceFromInr = 2200,
                    priceToInr = 6800,
                    estimatedDuration = "4 hrs",
                    supportedTypes = listOf(VehicleType.BICYCLE, VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv5",
                    userId = "u3",
                    rating = 5,
                    comment = "Saved my KTM tank graphics from stone chips on track days.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Motorcycle Full Tank & Fairing PPF",
                    isVerifiedCustomer = false
                )
            )
        ),
        GaragePlace(
            id = "ga5",
            name = "Highway Shield 24x7 Flatbed & Sag Rescue",
            type = GarageType.TOWING,
            city = "Bengaluru",
            state = "Karnataka",
            address = "NICE Road & NH44 Dispatch",
            phone = "+91 1800 202 9911",
            brands = listOf("All Motorcycles", "Road & Gravel Bicycles", "Touring MTBs"),
            services = listOf("Zero-Degree Bike Flatbed", "Cycling Peloton Sag Van", "Emergency Tube & Fuel Drop", "Jump Start"),
            hours = "Open 24 Hours",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 1,
            distanceKm = 2.1f,
            photoUrl = "rc://gar_tow",
            roles = listOf(PartnerRole.TOWING, PartnerRole.MECHANIC),
            tagline = "Wheel-Chocked Hydraulic Flatbeds & 24x7 Moto + Cycling Sag Rescue",
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga5_1",
                    category = ServicePackageCategory.RECOVERY,
                    title = "Zero-Degree Motorcycle Flatbed Recovery (up to 40 km)",
                    description = "Hydraulic ramp loading with front wheel chock & soft Canyon Dancer straps.",
                    priceFromInr = 2400,
                    priceToInr = 4500,
                    estimatedDuration = "35–50 min ETA",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_ga5_2",
                    category = ServicePackageCategory.RECOVERY,
                    title = "Cycling Peloton Sag Van & Breakdown Pick-Up",
                    description = "Thule roof/hitch carbon-safe racks, spare Presta tubes, CO2 & chilled hydration.",
                    priceFromInr = 1500,
                    priceToInr = 3800,
                    estimatedDuration = "35 min ETA",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv6",
                    userId = "u9",
                    rating = 5,
                    comment = "Reached Krishnagiri toll in 35 minutes with wheel chocks.",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Zero-Degree Motorcycle Flatbed Recovery",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga6",
            name = "Sahyadri Moto Garage",
            type = GarageType.SERVICE_CENTER,
            city = "Pune",
            state = "Maharashtra",
            address = "Bavdhan Khurd, Pune",
            phone = "+91 20 6677 1122",
            brands = listOf("KTM", "Kawasaki", "Ducati", "Honda"),
            services = listOf("Track Prep", "Suspension Setup", "Brake Bleed", "Dyno Tune"),
            hours = "9:30 AM – 7:00 PM",
            isOpenNow = false,
            rating = 4.8f,
            reviewCount = 1,
            distanceKm = 18.0f,
            photoUrl = "rc://gar_pune",
            ownerUserId = "u3",
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Western Ghats Track Prep, WP Suspension Dial-In & Pirelli Stockist",
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga6_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "Pre-Track Brake Bleed & Sag Setup",
                    description = "Motul RBF 600 high-temp bleed, pad glaze check & static/rider sag dial-in.",
                    priceFromInr = 2900,
                    priceToInr = 4800,
                    estimatedDuration = "3 hrs",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv7",
                    userId = "u6",
                    rating = 5,
                    comment = "Go-to guys before every MMRT weekend.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Pre-Track Brake Bleed & Sag Setup",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga7",
            name = "Bajaj & KTM Pro Pitstop",
            type = GarageType.SERVICE_CENTER,
            city = "Chennai",
            state = "Tamil Nadu",
            address = "OMR Perungudi, Chennai",
            phone = "+91 44 2496 5511",
            brands = listOf("KTM", "Kawasaki", "Triumph"),
            services = listOf("Coolant Flush", "Quickshifter Calibration", "Steel Braided Line Install"),
            hours = "9:00 AM – 6:30 PM",
            isOpenNow = true,
            rating = 4.6f,
            reviewCount = 1,
            distanceKm = 25.0f,
            photoUrl = "rc://gar_chennai",
            roles = listOf(PartnerRole.MECHANIC),
            tagline = "OMR Sportbike Quickshifter Calibration, Coolant & Braking Specialist",
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga7_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "HEL Braided Brake Line Retrofit + ABS Purge",
                    description = "Stainless direct-route line swap with digital ABS modulator bleed.",
                    priceFromInr = 2500,
                    priceToInr = 4200,
                    estimatedDuration = "2.5 hrs",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_ga7_1",
                    userId = "u6",
                    rating = 5,
                    comment = "Fitted HEL lines cleanly on my ZX-4RR with rock-solid lever feel.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "HEL Braided Brake Line Retrofit",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga8",
            name = "Konkan Custom Cafe & Scramblers",
            type = GarageType.CUSTOM_SHOP,
            city = "Mumbai",
            state = "Maharashtra",
            address = "Lower Parel West, Mumbai",
            phone = "+91 22 4901 3344",
            brands = listOf("Royal Enfield", "Ducati", "Triumph"),
            services = listOf("Custom Subframes", "Leather Saddles", "Exhaust Fabrication"),
            hours = "10:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 0,
            distanceKm = 40.0f,
            photoUrl = "rc://gar_mumbai",
            reviews = emptyList(),
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Bespoke Scrambler Fabrications, Tuck-Roll Saddles & Brushed Alloy Tanks"
        ),
        GaragePlace(
            id = "ga9",
            name = "Himalayan Expeditions Wrench",
            type = GarageType.SERVICE_CENTER,
            city = "Chandigarh",
            state = "Chandigarh",
            address = "Industrial Area Phase II, Chandigarh",
            phone = "+91 172 508 7799",
            brands = listOf("Royal Enfield", "BMW Motorrad", "Hero"),
            services = listOf("Ladakh Pre-Ride Overhaul", "Luggage Rack Welding", "Auxiliary Electricals"),
            hours = "8:30 AM – 7:00 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 1,
            distanceKm = 90.0f,
            photoUrl = "rc://gar_chd",
            ownerUserId = "u4",
            roles = listOf(PartnerRole.MECHANIC),
            tagline = "Gateway to Spiti & Ladakh • Expedition Prep & Shaft-Drive Diagnostics",
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ga9_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "High-Altitude Pre-Expedition Overhaul",
                    description = "Alternator output check, wheel bearings, shaft/chain service, cold-weather coolant.",
                    priceFromInr = 4500,
                    priceToInr = 9500,
                    estimatedDuration = "1 Day",
                    warrantyNote = "Priority emergency helpline for Spiti/Leh",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv8",
                    userId = "u4",
                    rating = 5,
                    comment = "Saved our Spiti convoy with an emergency stator replacement.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "High-Altitude Pre-Expedition Overhaul",
                    isVerifiedCustomer = true
                )
            )
        ),
        GaragePlace(
            id = "ga10",
            name = "Deccan Rescue & Flatbed 24x7",
            type = GarageType.TOWING,
            city = "Hyderabad",
            state = "Telangana",
            address = "Gachibowli ORR Exit 1",
            phone = "+91 91000 88224",
            brands = listOf("All Vehicles"),
            services = listOf("24x7 Highway Recovery", "Battery Boost", "Flatbed Carrier"),
            hours = "Open 24 Hours",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 0,
            distanceKm = 55.0f,
            photoUrl = "rc://gar_hyd",
            reviews = emptyList(),
            roles = listOf(PartnerRole.TOWING),
            tagline = "Hyderabad ORR & Telangana Highway Rapid Flatbed Response"
        )
    ) + MockStoreExpansion.extraGarages

    val badges: List<Badge> = listOf(
        Badge("b1", "Dawn Chaser", "Complete 10 rides starting before 6:00 AM", "Riding", "wb_sunny", true, 10, 10, "14 Aug 2026"),
        Badge("b2", "10K Mile Muncher", "Log 10,000+ community kilometres", "Distance", "speed", true, 18420, 10000, "02 Sep 2026"),
        Badge("b3", "Road Captain", "Organise or lead 10+ group rides", "Leadership", "flag", true, 11, 10, "18 Oct 2026"),
        Badge("b4", "Western Ghats Explorer", "Ride 5 mountain passes across Karnataka & Kerala", "Exploration", "terrain", true, 5, 5, "25 Oct 2026"),
        Badge("b5", "Trail & MTB Master", "Finish 5 rated gravel & MTB trail days", "Off-Road", "pedal_bike", true, 6, 5, "11 Oct 2026"),
        Badge("b6", "Storyteller", "Publish 1+ full day-wise travelogue", "Community", "auto_stories", true, 1, 1, "28 Oct 2026"),
        Badge("b7", "25K Iron Butt", "Reach 25,000 total tracked kilometres", "Distance", "military_tech", false, 18420, 25000),
        Badge("b8", "Pan-India Nomad", "Ride or cycle across 15 Indian states", "Exploration", "public", false, 9, 15),
        Badge("b9", "Track Rat", "Complete 5 circuit track-day events", "Track", "sports_score", false, 1, 5),
        Badge("b10", "Wrench Wizard", "Log 10 preventive maintenance entries", "Garage", "build", false, 6, 10),
        Badge("b11", "10-Week Streak", "Ride or cycle with a group 10 weekends in a row", "Consistency", "local_fire_department", false, 6, 10),
        Badge("b12", "Zero-Drop Sweeper", "Serve as ride sweeper on 10 convoy runs", "Leadership", "shield", false, 4, 10)
    )

    val leaderboard: List<LeaderboardEntry> = riders.map { r ->
        LeaderboardEntry(
            riderId = r.id,
            distanceKm = r.totalKm,
            ridesCount = r.ridesCount,
            statesCovered = r.statesCovered,
            weekMultiplier = when (r.id) {
                "u1" -> 0.032f
                "u2" -> 0.025f
                "u4" -> 0.018f
                "u3" -> 0.041f
                else -> 0.022f
            },
            monthMultiplier = when (r.id) {
                "u1" -> 0.14f
                "u2" -> 0.11f
                "u4" -> 0.16f
                else -> 0.10f
            }
        )
    }

    val notifications: List<AppNotification> = listOf(
        AppNotification("n1", "Nandi Sunrise Ride in 2 days", "Vikram Rathore pinned the 5:45 AM Esteem Mall meeting point & checklist.", "15m ago", NotificationType.RIDE, false, "r1"),
        AppNotification("n2", "Service Due: Himalayan 450", "15,000 km major service is due on 24 Nov (180 km left).", "1h ago", NotificationType.REMINDER, false, "v1"),
        AppNotification("n3", "2 New Join Requests", "Ananya Iyer and Zoya Merchant requested to join Bangalore Bullets.", "2h ago", NotificationType.GROUP, false, "g1"),
        AppNotification("n4", "Helmet Replacement Reminder", "Your AGV K6 hits its 5-year safety lifecycle on 10 Dec 2026.", "5h ago", NotificationType.REMINDER, false, "gear"),
        AppNotification("n5", "New comment on your travelogue", "Kabir Gill: \"How did the Sherpa 450 handle the steep hairpins two-up?\"", "1d ago", NotificationType.COMMENT, true, "t1"),
        AppNotification("n6", "Offer update on Interceptor 650", "Vikram Rathore replied in Marketplace chat.", "1d ago", NotificationType.MARKETPLACE, true, "m1")
    )

    val initialGroupChats: Map<String, List<ChatMessage>> = mapOf(
        "g1" to listOf(
            ChatMessage("gc1", "u2", "Morning folks! Nandi + Lepakshi route is locked for Sunday 5:45 AM.", "08:15 AM"),
            ChatMessage("gc2", "u11", "I'll sweep at the back with my tyre repair kit & Sena Mesh.", "08:22 AM"),
            ChatMessage("gc3", "u1", "Awesome, counting on that Lepakshi rava dosa!", "08:40 AM")
        ),
        "g2" to listOf(
            ChatMessage("gc4", "u5", "Sakleshpur trail has wet laterite gravel after the recent rains. Run 32 PSI tubeless at Bisle gate.", "Yesterday"),
            ChatMessage("gc5", "u12", "Packing two Dynaplug kits and chain quick-links.", "Yesterday"),
            ChatMessage("gc6", "u1", "Freshly hot-waxed my Checkpoint drivetrain tonight.", "09:10 AM")
        ),
        "g4" to listOf(
            ChatMessage("gc7", "u4", "BRO cleared black ice near Losar. Spiti convoy stays on schedule!", "Yesterday"),
            ChatMessage("gc8", "u9", "Which thermal gloves are you guys running?", "10:05 AM")
        ),
        "g3" to listOf(
            ChatMessage("gc9", "u3", "Bavdhan Shell at 6:00 AM sharp this Sunday!", "2d ago")
        ),
        "g5" to listOf(
            ChatMessage("gc10", "u10", "Mandwa Boardwalk reserved 12 bike racks and tables for our peloton.", "1d ago")
        ),
        "g6" to listOf(
            ChatMessage("gc11", "u6", "Transponders will be issued at 7:30 AM sharp at Pit Lane.", "3d ago")
        )
    )

    val initialRideChats: Map<String, List<ChatMessage>> = mapOf(
        "r1" to listOf(
            ChatMessage("rc1", "u2", "Please fuel up before Esteem Mall so we roll out at 5:45 on the dot.", "07:30 AM"),
            ChatMessage("rc2", "u1", "Done! Will reach by 5:35 AM.", "08:10 AM")
        ),
        "r2" to listOf(
            ChatMessage("rc3", "u5", "Turn on Garmin Varia peloton mode and pack hydration tablets.", "Yesterday")
        )
    )

    val clubMerch: List<ClubMerchItem> = listOf(
        // Bangalore Bullets (g1)
        ClubMerchItem(
            id = "cm_bb_tee",
            groupId = "g1",
            name = "Bullets Brotherhood 240 GSM Tee",
            category = MerchCategory.TSHIRT,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 799,
            sizes = listOf("S", "M", "L", "XL", "XXL"),
            stockLeft = 18,
            description = "Heavyweight bio-washed cotton riding tee with reflective Bangalore Bullets crest on the back.",
            eligibilityNote = "Official Club Franchise • Ships or pickup at Sunday ride",
            photoUrl = "rc://merch_tshirt_bb"
        ),
        ClubMerchItem(
            id = "cm_bb_cap",
            groupId = "g1",
            name = "Dawn Chaser Snapback Hat",
            category = MerchCategory.CAP,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 549,
            sizes = listOf("Free Size"),
            stockLeft = 12,
            description = "Breathable structured twill cap with 3D embroidered piston wing emblem for helmet-hair stops.",
            eligibilityNote = "Adjustable snapback • UV sweatband",
            photoUrl = "rc://merch_cap_bb"
        ),
        ClubMerchItem(
            id = "cm_bb_key",
            groupId = "g1",
            name = "Brass Piston Club Keychain",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("One Size"),
            stockLeft = 24,
            description = "Solid antique-brass key tag engraved with Bangalore Bullets Est. 2016 and anti-scratch leather fob.",
            eligibilityNote = "Club Member Freebie • 1 per rider",
            photoUrl = "rc://merch_keychain_bb"
        ),
        ClubMerchItem(
            id = "cm_bb_patch",
            groupId = "g1",
            name = "BB Heritage Patch & Tank Decal Pack",
            category = MerchCategory.PATCH,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizes = listOf("Pack of 2"),
            stockLeft = 15,
            description = "Iron-on chenille jacket patch + 3M weatherproof helmet & tank decal set.",
            eligibilityNote = "Nandi Sunrise Ride Giveaway • Enter to claim",
            photoUrl = "rc://merch_patch_bb"
        ),

        // Deccan Gravel & MTB Collective (g2)
        ClubMerchItem(
            id = "cm_tt_jersey",
            groupId = "g2",
            name = "Gravel & MTB Long-Sleeve Trail Jersey",
            category = MerchCategory.JERSEY,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 1199,
            sizes = listOf("M", "L", "XL", "XXL"),
            stockLeft = 10,
            description = "Quick-dry mud-resistant MTB & gravel jersey with high-vis sleeve accents for Sakleshpur & Coorg trails.",
            eligibilityNote = "Official Trail Cycling Kit • Moisture-wicking mesh",
            photoUrl = "rc://merch_jersey_tt"
        ),
        ClubMerchItem(
            id = "cm_tt_hat",
            groupId = "g2",
            name = "Bisle Mist Gravel Cycling Cap",
            category = MerchCategory.CAP,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 649,
            sizes = listOf("Free Size"),
            stockLeft = 9,
            description = "Olive & blaze-orange under-helmet cycling casquette built for sun and drizzle on estate trails.",
            eligibilityNote = "Official Club Merch",
            photoUrl = "rc://merch_cap_tt"
        ),
        ClubMerchItem(
            id = "cm_tt_key",
            groupId = "g2",
            name = "CNC Derailleur Hanger Keychain",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizes = listOf("One Size"),
            stockLeft = 14,
            description = "CNC-machined anodized UDH miniature keyring in Deccan Gravel burnt orange.",
            eligibilityNote = "Trail Crew Giveaway • Limited batch",
            photoUrl = "rc://merch_keychain_tt"
        ),
        ClubMerchItem(
            id = "cm_tt_badge",
            groupId = "g2",
            name = "Deccan Gravel Woven Frame Patch",
            category = MerchCategory.PATCH,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("Standard"),
            stockLeft = 20,
            description = "Velcro-backed woven club crest patch for handlebar rolls or bikepacking frame bags.",
            eligibilityNote = "Freebie for verified Deccan Gravel members",
            photoUrl = "rc://merch_patch_tt"
        ),

        // Sunday Sprinters (g3)
        ClubMerchItem(
            id = "cm_ss_tee",
            groupId = "g3",
            name = "6AM Coffee Run Crewneck Tee",
            category = MerchCategory.TSHIRT,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 749,
            sizes = listOf("S", "M", "L", "XL"),
            stockLeft = 22,
            description = "Combed cotton tee featuring Lavasa hairpin elevation contours on the chest.",
            eligibilityNote = "Official Club Franchise",
            photoUrl = "rc://merch_tshirt_ss"
        ),
        ClubMerchItem(
            id = "cm_ss_cap",
            groupId = "g3",
            name = "Lavasa Hairpins Curved-Brim Cap",
            category = MerchCategory.CAP,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizes = listOf("Free Size"),
            stockLeft = 8,
            description = "Lightweight charcoal running-style cap with reflective Sunday Sprinters piping.",
            eligibilityNote = "Sunday Meetup Lucky Draw Giveaway",
            photoUrl = "rc://merch_cap_ss"
        ),
        ClubMerchItem(
            id = "cm_ss_key",
            groupId = "g3",
            name = "Carbon Weave Split Key Tag",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 299,
            sizes = listOf("One Size"),
            stockLeft = 30,
            description = "Flexible woven strap keychain that will never scratch triple-clamps or dash trims.",
            eligibilityNote = "Scratch-free fabric loop",
            photoUrl = "rc://merch_keychain_ss"
        ),
        ClubMerchItem(
            id = "cm_ss_patch",
            groupId = "g3",
            name = "Reflective Helmet Visor Strip",
            category = MerchCategory.PATCH,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("Set of 2"),
            stockLeft = 35,
            description = "High-visibility 3M dawn-ride safety strip with Sunday Sprinters script.",
            eligibilityNote = "Freebie on first Sunday ride check-in",
            photoUrl = "rc://merch_patch_ss"
        ),

        // Himalayan Riders India (g4)
        ClubMerchItem(
            id = "cm_hr_tee",
            groupId = "g4",
            name = "14,000 Ft Summit Expedition Tee",
            category = MerchCategory.TSHIRT,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 899,
            sizes = listOf("S", "M", "L", "XL", "XXL"),
            stockLeft = 16,
            description = "Spiti, Umling La & Zanskar pass coordinates printed on ultra-soft brushed cotton.",
            eligibilityNote = "Official Pan-India Franchise",
            photoUrl = "rc://merch_tshirt_hr"
        ),
        ClubMerchItem(
            id = "cm_hr_cap",
            groupId = "g4",
            name = "Khardung La Thermal Fleece Cap",
            category = MerchCategory.CAP,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 599,
            sizes = listOf("Free Size"),
            stockLeft = 11,
            description = "Wind-blocking fleece helmet liner & camp beanie embroidered with Himalayan Riders patch.",
            eligibilityNote = "Sub-zero pass ready",
            photoUrl = "rc://merch_cap_hr"
        ),
        ClubMerchItem(
            id = "cm_hr_key",
            groupId = "g4",
            name = "Spiti Altitude Woven Key Tag",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("One Size"),
            stockLeft = 25,
            description = "Double-sided embroidered flight tag reading 'ALTITUDE MATTERS' & club crest.",
            eligibilityNote = "Freebie for Himalayan Riders members",
            photoUrl = "rc://merch_keychain_hr"
        ),
        ClubMerchItem(
            id = "cm_hr_flask",
            groupId = "g4",
            name = "Insulated Pass Steel Sipper (750ml)",
            category = MerchCategory.ACCESSORY,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizes = listOf("750 ml"),
            stockLeft = 6,
            description = "Double-wall vacuum flask laser-etched with Himalayan Riders India badge.",
            eligibilityNote = "Spiti Pre-Closure Expedition Giveaway",
            photoUrl = "rc://merch_accessory_hr"
        ),

        // Konkan Peloton & Roadies (g5)
        ClubMerchItem(
            id = "cm_ww_jersey",
            groupId = "g5",
            name = "Konkan Peloton Aero Zip Jersey",
            category = MerchCategory.JERSEY,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 1299,
            sizes = listOf("S", "M", "L", "XL"),
            stockLeft = 14,
            description = "Breathable Italian mesh road cycling jersey with 3 rear pockets and Konkan Peloton stripes.",
            eligibilityNote = "Official Peloton Club Merch",
            photoUrl = "rc://merch_jersey_ww"
        ),
        ClubMerchItem(
            id = "cm_ww_hat",
            groupId = "g5",
            name = "Konkan Coast Cotton Cycling Casquette",
            category = MerchCategory.CAP,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 699,
            sizes = listOf("Free Size"),
            stockLeft = 10,
            description = "Classic lightweight cotton road cycling cap with flip-up peak and Konkan Peloton stripes.",
            eligibilityNote = "Official Club Hat",
            photoUrl = "rc://merch_cap_ww"
        ),
        ClubMerchItem(
            id = "cm_ww_key",
            groupId = "g5",
            name = "Chainring 50T Enamel Keychain",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("One Size"),
            stockLeft = 19,
            description = "Enamel die-cast crank-chainring keychain exclusive to Konkan Peloton cycling members.",
            eligibilityNote = "Member Freebie • Claim once",
            photoUrl = "rc://merch_keychain_ww"
        ),

        // Track Day Club (g6)
        ClubMerchItem(
            id = "cm_td_jersey",
            groupId = "g6",
            name = "MMRT Pit-Lane Dry-Fit Jersey",
            category = MerchCategory.JERSEY,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 1299,
            sizes = listOf("S", "M", "L", "XL"),
            stockLeft = 8,
            description = "Breathable under-suit & paddock jersey with Track Day Club sector map print.",
            eligibilityNote = "Paddock & Under-Leather Spec",
            photoUrl = "rc://merch_jersey_td"
        ),
        ClubMerchItem(
            id = "cm_td_cap",
            groupId = "g6",
            name = "Apex Telemetry Paddock Snapback",
            category = MerchCategory.CAP,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizes = listOf("Free Size"),
            stockLeft = 7,
            description = "Flat-brim paddock cap with embroidered lap-timer emblem.",
            eligibilityNote = "MMRT Open Session Giveaway",
            photoUrl = "rc://merch_cap_td"
        ),
        ClubMerchItem(
            id = "cm_td_key",
            groupId = "g6",
            name = "Remove Before Track Key Tag",
            category = MerchCategory.KEYCHAIN,
            availability = MerchAvailability.FOR_SALE,
            priceInr = 249,
            sizes = listOf("One Size"),
            stockLeft = 40,
            description = "Crimson woven pit-lane key tag with stainless split ring.",
            eligibilityNote = "Club Franchise Accessory",
            photoUrl = "rc://merch_keychain_td"
        ),
        ClubMerchItem(
            id = "cm_td_pack",
            groupId = "g6",
            name = "Tech Scrutineering Decal & Keyring Pack",
            category = MerchCategory.PATCH,
            availability = MerchAvailability.FREEBIE,
            priceInr = 0,
            sizes = listOf("Pack of 3"),
            stockLeft = 22,
            description = "Track-day fairing numbers, tow arrow decals, and club lanyard tag.",
            eligibilityNote = "Freebie for registered Track Day riders",
            photoUrl = "rc://merch_patch_td"
        )
    )

    val partnerInquiries: List<PartnerInquiry> = listOf(
        PartnerInquiry(
            id = "inq_1",
            partnerId = "ga1",
            partnerName = "Highlander Moto Works",
            riderId = "u2",
            vehicleId = "v4",
            inquiryType = "Service Estimate",
            selectedItems = listOf("USD Fork Oil, Seal & Sag Setup", "Maddog ScoutX 4800L LED Aux Light Kit"),
            preferredDate = "Sat, 21 Nov 2026",
            notes = "Dropping off Tiger 900 at 9:30 AM before next weekend ride.",
            status = "Confirmed",
            createdAt = "3h ago"
        ),
        PartnerInquiry(
            id = "inq_2",
            partnerId = "ga1",
            partnerName = "Highlander Moto Works",
            riderId = "u11",
            inquiryType = "Parts Quote",
            selectedItems = listOf("Motul 7100 4T 10W-50 Ester Synthetic (1L)", "C2+ Chain Lube Road & Off-Road Twin Pack"),
            preferredDate = "Tomorrow",
            notes = "Can you hold 3L Motul 7100 for evening pickup?",
            status = "Sent",
            createdAt = "45m ago"
        ),
        PartnerInquiry(
            id = "inq_3",
            partnerId = "ga_showroom_triumph",
            partnerName = "Keerthi Triumph BLR",
            riderId = "u1",
            vehicleId = "v1",
            inquiryType = "Test Ride Request",
            selectedItems = listOf("Triumph Tiger 900 Rally Pro"),
            preferredDate = "Sun, 22 Nov 2026",
            notes = "Would love an afternoon 30-min highway loop test ride.",
            status = "Responded",
            createdAt = "1d ago"
        )
    ) + MockStoreExpansion.extraPartnerInquiries
}


