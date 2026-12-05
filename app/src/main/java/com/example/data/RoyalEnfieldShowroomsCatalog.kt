package com.example.data

/**
 * Verified catalog of 37 authorized Royal Enfield showrooms across Bengaluru (22)
 * and Hyderabad (15) with complete dealership contact info, full street addresses,
 * operating hours, genuine GMA accessories, service menus, and the complete 2026
 * Royal Enfield India motorcycle lineup (350cc, 450cc, and 650cc platforms).
 *
 * Firestore-only source: NEVER merged into local MockData or sample state.
 * Published exclusively to Firestore `/partners` by the verified Super Admin and
 * streamed live to all riders via `observeApprovedPartners()`.
 */
object RoyalEnfieldShowroomsCatalog {

    private const val RE_DEALER_LOCATOR_URL = "https://www.royalenfield.com/in/en/locate-us/dealers/"

    private val officialSocialLinks: Map<String, String> = mapOf(
        "instagram" to "https://instagram.com/royalenfield",
        "youtube" to "https://youtube.com/@royalenfield",
        "facebook" to "https://facebook.com/RoyalEnfield",
        "website" to RE_DEALER_LOCATOR_URL
    )

    private fun buildShowroomFleet(
        prefix: String,
        cityLabel: String,
        includeReownUsed: Boolean
    ): List<ShowroomVehicleUnit> = buildList {
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_hunter350",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Hunter 350",
                variant = "Metro Rebel (Dual-Channel ABS)",
                year = 2026,
                isUsed = false,
                priceInr = 169656,
                testRideAvailable = true,
                availabilityLabel = "In Stock • Ready for Delivery",
                specsSummary = "349cc J-Series Air-Oil Cooled • 20.2 bhp • 181 kg • Tripper Nav Ready",
                highlights = "Ex-showroom $cityLabel ₹1.50L–₹1.72L • Nimble urban roadster with 17-inch alloys",
                photos = listOf("rc://veh_hunter", "rc://veh_classic")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_bullet350",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Bullet 350",
                variant = "Standard Black Gold (Dual ABS)",
                year = 2026,
                isUsed = false,
                priceInr = 215801,
                testRideAvailable = true,
                availabilityLabel = "In Stock • Immediate Delivery",
                specsSummary = "349cc J-Platform • 20.2 bhp / 27 Nm • Hand-painted Pinstripes • USB Port",
                highlights = "Ex-showroom $cityLabel ₹1.74L–₹2.16L • Iconic single-bench thumper heritage",
                photos = listOf("rc://veh_classic", "rc://veh_bullet")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_classic350",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Classic 350",
                variant = "Emerald Chrome / Stealth Black",
                year = 2026,
                isUsed = false,
                priceInr = 225000,
                testRideAvailable = true,
                availabilityLabel = "In Stock • Test Ride Ready",
                specsSummary = "349cc J-Series • LED Headlamp & Pilot Lamps • Adjustable Levers • Gear Indicator",
                highlights = "Ex-showroom $cityLabel ₹1.93L–₹2.30L • Most popular mid-size cruiser in India",
                photos = listOf("rc://veh_classic", "rc://veh_bullet")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_meteor350",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Meteor 350",
                variant = "Aurora / Supernova Highway Cruiser",
                year = 2026,
                isUsed = false,
                priceInr = 229900,
                testRideAvailable = true,
                availabilityLabel = "In Stock • 3-Day Delivery",
                specsSummary = "349cc J-Series • Forward-Set Footpegs • Factory Touring Screen & Backrest",
                highlights = "Ex-showroom $cityLabel ₹2.06L–₹2.30L • Built-in Tripper Turn-by-Turn Pod",
                photos = listOf("rc://veh_meteor", "rc://veh_classic")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_guerrilla450",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Guerrilla 450",
                variant = "Flash Brava Blue (TFT Dash)",
                year = 2026,
                isUsed = false,
                priceInr = 254000,
                testRideAvailable = true,
                availabilityLabel = "Test Ride Ready • 5-Day Delivery",
                specsSummary = "452cc Sherpa Liquid-Cooled • 40 bhp / 40 Nm • 6-Speed Slipper Clutch • Ride Modes",
                highlights = "Ex-showroom $cityLabel ₹2.39L–₹2.54L • Google Maps Tripper Dash TFT",
                photos = listOf("rc://veh_guerrilla", "rc://veh_him1")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_himalayan450",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Himalayan 450",
                variant = "Hanle Black / Kamet White (Tubeless Spoke)",
                year = 2026,
                isUsed = false,
                priceInr = 309000,
                testRideAvailable = true,
                availabilityLabel = "In Stock • Immediate Delivery",
                specsSummary = "452cc Sherpa Liquid-Cooled • 40 bhp • Showa USD 200mm Travel • Switchable Rear ABS",
                highlights = "Ex-showroom $cityLabel ₹2.85L–₹3.09L • Full Google Maps Tripper Dash navigation",
                photos = listOf("rc://veh_him1", "rc://veh_him2")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_int650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Interceptor 650",
                variant = "Barcelona Blue / Black Ray (Alloy Tubeless)",
                year = 2026,
                isUsed = false,
                priceInr = 331000,
                testRideAvailable = true,
                availabilityLabel = "Test Ride Ready • 7-Day Delivery",
                specsSummary = "648cc Parallel Twin • 47 bhp / 52.3 Nm • 6-Speed Slipper Clutch • LED Headlamp",
                highlights = "Ex-showroom $cityLabel ₹3.03L–₹3.31L • Classic British twin roadster",
                photos = listOf("rc://veh_int650_1", "rc://veh_scrambler")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_gt650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Continental GT 650",
                variant = "Mr Clean Chrome / Apex Grey",
                year = 2026,
                isUsed = false,
                priceInr = 345000,
                testRideAvailable = true,
                availabilityLabel = "Test Ride Ready • 10-Day Delivery",
                specsSummary = "648cc Parallel Twin • 47 bhp • Clip-On Bars • Rear-Set Footpegs • Dual ABS",
                highlights = "Ex-showroom $cityLabel ₹3.19L–₹3.45L • Factory Café Racer",
                photos = listOf("rc://veh_gt650", "rc://veh_int650_1")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_classic650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Classic 650",
                variant = "Teal / Black Chrome Twin",
                year = 2026,
                isUsed = false,
                priceInr = 350000,
                testRideAvailable = true,
                availabilityLabel = "Booking Open • Test Ride Ready",
                specsSummary = "648cc Parallel Twin • 47 bhp / 52.3 Nm • Showa Forks • Dual Peashooter Exhausts",
                highlights = "Ex-showroom $cityLabel ₹3.37L–₹3.50L • Flagship twin-cylinder Classic heritage",
                photos = listOf("rc://veh_classic", "rc://veh_int650_1")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_bear650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Bear 650",
                variant = "Two Four Nine Scrambler",
                year = 2026,
                isUsed = false,
                priceInr = 359000,
                testRideAvailable = true,
                availabilityLabel = "Test Ride Ready • 7-Day Delivery",
                specsSummary = "648cc Parallel Twin • 47 bhp / 56.5 Nm • Showa Big Piston USD • 2-into-1 Exhaust",
                highlights = "Ex-showroom $cityLabel ₹3.39L–₹3.59L • 184mm ground clearance scrambler",
                photos = listOf("rc://veh_scrambler", "rc://veh_int650_1")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_shotgun650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Shotgun 650",
                variant = "Stencil White / Plasma Blue",
                year = 2026,
                isUsed = false,
                priceInr = 373000,
                testRideAvailable = true,
                availabilityLabel = "In Stock • 7-Day Delivery",
                specsSummary = "648cc Parallel Twin • Modular Solo/Pillion Seat • Showa SFF-BP USD Forks",
                highlights = "Ex-showroom $cityLabel ₹3.59L–₹3.73L • Factory custom bobber stance",
                photos = listOf("rc://veh_int650_1", "rc://veh_scrambler")
            )
        )
        add(
            ShowroomVehicleUnit(
                id = "${prefix}_supermeteor650",
                vehicleType = VehicleType.BIKE,
                make = "Royal Enfield",
                model = "Super Meteor 650",
                variant = "Celestial Red / Astral Black Tourer",
                year = 2026,
                isUsed = false,
                priceInr = 394000,
                testRideAvailable = true,
                availabilityLabel = "In Stock • Test Ride Ready",
                specsSummary = "648cc Parallel Twin • 47 bhp • 43mm Showa USD • Touring Windscreen & Pillion Backrest",
                highlights = "Ex-showroom $cityLabel ₹3.64L–₹3.94L • Flagship highway cruiser",
                photos = listOf("rc://veh_meteor", "rc://veh_int650_1")
            )
        )
        if (includeReownUsed) {
            add(
                ShowroomVehicleUnit(
                    id = "${prefix}_reown_int650",
                    vehicleType = VehicleType.BIKE,
                    make = "Royal Enfield",
                    model = "Interceptor 650",
                    variant = "Canyon Red (REOWN Certified)",
                    year = 2023,
                    isUsed = true,
                    priceInr = 268000,
                    odometerKm = 8400,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "REOWN Certified Pre-Owned",
                    specsSummary = "1st Owner • Full Authorized Service History • 120-Point REOWN Check",
                    highlights = "Includes 1-year Royal Enfield REOWN warranty & 2 free services",
                    photos = listOf("rc://veh_int650_1")
                )
            )
        }
    }

    private fun buildGmaProducts(prefix: String): List<PartnerProductItem> = listOf(
        PartnerProductItem(
            id = "${prefix}_gma_jacket",
            domain = ProductDomain.RIDING_GEAR,
            categoryName = GearCategory.JACKET.label,
            subCategory = "OEM Mesh Riding Jacket",
            brand = "Royal Enfield",
            productName = "Streetwind V3 Riding Jacket",
            priceInr = 5950,
            mrpInr = 6250,
            stockStatus = StockStatus.IN_STOCK,
            compatibleVehicleTypes = listOf(VehicleType.BIKE),
            specsSummary = "Ergo-Pro Tech CE Level 2 shoulder & elbow armor, high-abrasion Cordura panels",
            photos = listOf("rc://gear_jacket_mesh")
        ),
        PartnerProductItem(
            id = "${prefix}_gma_sump",
            domain = ProductDomain.VEHICLE_ACCESSORY,
            categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
            subCategory = "GMA Bash Plates",
            brand = "Royal Enfield GMA",
            productName = "Rally Protection Aluminum Sump Guard",
            priceInr = 4950,
            mrpInr = 4950,
            stockStatus = StockStatus.IN_STOCK,
            compatibleVehicleTypes = listOf(VehicleType.BIKE),
            compatibleMakes = listOf("Royal Enfield"),
            specsSummary = "Heavy-duty pressed alloy skid plate with rubber damping mounts (3-year warranty)",
            photos = listOf("rc://acc_bash_plate")
        ),
        PartnerProductItem(
            id = "${prefix}_gma_seat",
            domain = ProductDomain.VEHICLE_ACCESSORY,
            categoryName = AccessoryCategory.ERGONOMICS_CONTROLS.label,
            subCategory = "Touring Seats",
            brand = "Royal Enfield GMA",
            productName = "Low Ride / Adventure Touring Seat",
            priceInr = 4450,
            mrpInr = 4650,
            stockStatus = StockStatus.IN_STOCK,
            compatibleVehicleTypes = listOf(VehicleType.BIKE),
            compatibleMakes = listOf("Royal Enfield"),
            specsSummary = "3D net-mesh dual-density touring foam engineered for 500+ km saddle days",
            photos = listOf("rc://acc_seat")
        ),
        PartnerProductItem(
            id = "${prefix}_gma_panniers",
            domain = ProductDomain.VEHICLE_ACCESSORY,
            categoryName = AccessoryCategory.LUGGAGE_RACKS.label,
            subCategory = "Aluminum Panniers",
            brand = "Royal Enfield GMA",
            productName = "Adventure Aluminum Pannier Set (26L Pair)",
            priceInr = 29950,
            mrpInr = 31500,
            stockStatus = StockStatus.IN_STOCK,
            compatibleVehicleTypes = listOf(VehicleType.BIKE),
            compatibleMakes = listOf("Royal Enfield"),
            specsSummary = "Thick-walled 1.5mm anodized aluminum, lockable stainless latches, waterproof seal",
            photos = listOf("rc://acc_pannier")
        )
    )

    private fun buildServiceMenu(prefix: String): List<PartnerServiceItem> = listOf(
        PartnerServiceItem(
            id = "${prefix}_svc_periodic",
            category = ServicePackageCategory.PERIODIC,
            title = "Authorized RE 5,000 / 10,000 km Periodic Service",
            description = "Official digital service log update, Liquid Gun engine oil, oil filter, chain slack & OBD firmware scan.",
            priceFromInr = 1850,
            priceToInr = 3950,
            estimatedDuration = "3 hrs",
            warrantyNote = "OEM factory warranty retained",
            supportedTypes = listOf(VehicleType.BIKE)
        ),
        PartnerServiceItem(
            id = "${prefix}_svc_twin650",
            category = ServicePackageCategory.PERIODIC,
            title = "650 Twin & Himalayan 450 Major Service",
            description = "Full synthetic oil service, valve clearance check, brake fluid bleed, coolant/injector check.",
            priceFromInr = 4200,
            priceToInr = 6800,
            estimatedDuration = "4 hrs",
            warrantyNote = "Certified 650/450 Master Tech bay",
            supportedTypes = listOf(VehicleType.BIKE)
        ),
        PartnerServiceItem(
            id = "${prefix}_svc_gma",
            category = ServicePackageCategory.ACCESSORY_FITMENT,
            title = "Genuine GMA Accessory Factory Fitment",
            description = "Torque-spec installation of Rally Engine Guards, Sump Guards, Pannier Rails & Touring Mirrors.",
            priceFromInr = 600,
            priceToInr = 1500,
            estimatedDuration = "1.5 hrs",
            supportedTypes = listOf(VehicleType.BIKE)
        )
    )

    private fun createShowroom(
        id: String,
        name: String,
        city: String,
        state: String,
        address: String,
        phone: String,
        tagline: String,
        hours: String = "9:30 AM – 8:00 PM",
        rating: Float = 4.6f,
        reviewCount: Int = 18,
        distanceKm: Float = 4.5f,
        hasServiceBay: Boolean = true,
        hasReownExchange: Boolean = true,
        websiteUrl: String = RE_DEALER_LOCATOR_URL,
        extraReviews: List<GarageReview> = emptyList()
    ): GaragePlace {
        val roles = buildList {
            add(PartnerRole.SHOWROOM)
            if (hasServiceBay) add(PartnerRole.MECHANIC)
            add(PartnerRole.STORE)
        }
        val services = buildList {
            add("New Motorcycle Sales")
            add("Test Rides (350 / 450 / 650cc)")
            if (hasServiceBay) add("Authorized RE Service Bay")
            add("Genuine GMA Accessories & Apparel")
            if (hasReownExchange) add("REOWN Exchange & Finance")
        }
        return GaragePlace(
            id = id,
            name = name,
            type = GarageType.SHOWROOM,
            city = city,
            state = state,
            address = address,
            phone = phone,
            brands = listOf("Royal Enfield"),
            services = services,
            hours = hours,
            isOpenNow = true,
            rating = rating,
            reviewCount = extraReviews.size,
            distanceKm = distanceKm,
            photoUrl = "rc://gar_showroom_company_store",
            reviews = extraReviews,
            roles = roles,
            tagline = tagline,
            websiteUrl = websiteUrl,
            isOnlineStore = true,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            products = buildGmaProducts(id),
            showroomUnits = buildShowroomFleet(id, city, includeReownUsed = hasReownExchange),
            serviceMenu = if (hasServiceBay) buildServiceMenu(id) else emptyList(),
            socialLinks = officialSocialLinks
        )
    }

    // =========================================================================
    // BENGALURU (KARNATAKA) — 22 VERIFIED AUTHORIZED ROYAL ENFIELD SHOWROOMS
    // =========================================================================
    val bengaluruShowrooms: List<GaragePlace> = listOf(
        createShowroom(
            id = "re_blr_teknik_indiranagar",
            name = "Teknik Motors — Royal Enfield Indiranagar",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 772, 100 Feet Road, HAL 2nd Stage, Doopanahalli, Indiranagar, Bengaluru, Karnataka 560038",
            phone = "+91 88793 47996",
            tagline = "Authorized Royal Enfield Flagship Showroom, Service Bay & Apparel Studio — 100ft Rd Indiranagar",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 0,
            distanceKm = 3.2f
        ),
        createShowroom(
            id = "re_blr_company_jayanagar",
            name = "Royal Enfield Company Store — Jayanagar",
            city = "Bengaluru",
            state = "Karnataka",
            address = "Door No. 2067/1, 2068/2, East End, 39th Main Road, 9th Block, Jayanagar, Bengaluru, Karnataka 560069",
            phone = "+91 96199 73165",
            tagline = "Official Royal Enfield Company-Owned Flagship Store, Full 650/450/350 Test Fleet & Gear Lounge",
            hours = "10:00 AM – 8:00 PM",
            rating = 4.8f,
            reviewCount = 528,
            distanceKm = 4.8f
        ),
        createShowroom(
            id = "re_blr_brand_btm",
            name = "Royal Enfield Brand Store — BTM Layout",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 26, 25th Cross, BTM 2nd Stage, 29th Main Road, Opposite Madiwala Lake, Bengaluru, Karnataka 560076",
            phone = "+91 88793 21835",
            tagline = "Authorized Brand Store Opposite Madiwala Lake • Full Motorcycle Display, Apparel & Test Rides",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 319,
            distanceKm = 6.1f
        ),
        createShowroom(
            id = "re_blr_mantri_malleswaram",
            name = "Royal Enfield Company Store — Mantri Square Mall",
            city = "Bengaluru",
            state = "Karnataka",
            address = "UG-75, Upper Ground Floor, Mantri Square Mall, Sampige Road, Malleswaram, Bengaluru, Karnataka 560003",
            phone = "+91 80 4123 7701",
            tagline = "Official Royal Enfield Mall Experience Studio • Motorcycles, Make-It-Yours Configurator & Riding Gear",
            hours = "10:30 AM – 9:30 PM",
            rating = 4.7f,
            reviewCount = 264,
            distanceKm = 7.4f,
            hasServiceBay = false,
            hasReownExchange = false
        ),
        createShowroom(
            id = "re_blr_teknik_hsr",
            name = "Teknik Motors — Royal Enfield HSR Layout",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 132/41/1, Iblur Village, Sarjapur Main Road / 14th Main Sector 3, HSR Layout, Bengaluru, Karnataka 560102",
            phone = "+91 88793 46718",
            tagline = "Authorized Royal Enfield HSR & Sarjapur Hub • Full Sales, Express Service Bay & GMA Counter",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 386,
            distanceKm = 5.4f
        ),
        createShowroom(
            id = "re_blr_teknik_peenya",
            name = "Teknik Motors — Royal Enfield Peenya / Dasarahalli",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 131/1, Limra Building, 2nd Main Road, Near Dasarahalli Metro Station, T. Dasarahalli, Bengaluru, Karnataka 560057",
            phone = "+91 88793 47996",
            tagline = "Authorized Royal Enfield Tumkur Road & Peenya Showroom + Authorized Service Workshop",
            hours = "9:30 AM – 7:30 PM",
            rating = 4.5f,
            reviewCount = 194,
            distanceKm = 13.6f
        ),
        createShowroom(
            id = "re_blr_teknik_hoskote",
            name = "Teknik Motors — Royal Enfield Hoskote",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 336/2, Shiva Garden, Old Madras Road (NH-75), Hoskote, Bengaluru, Karnataka 562114",
            phone = "+91 73045 55195",
            tagline = "Authorized East Bengaluru / NH-75 Highway Royal Enfield Sales & Periodic Service Centre",
            hours = "9:30 AM – 7:30 PM",
            rating = 4.5f,
            reviewCount = 142,
            distanceKm = 21.8f
        ),
        createShowroom(
            id = "re_blr_cvs_sadashivanagar",
            name = "CVS Motors — Royal Enfield Sadashivanagar",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 209/1, Upper Palace Orchards, Bellary Road, Opposite Palace Grounds Gate No. 9, Sadashivanagar, Bengaluru, Karnataka 560080",
            phone = "+91 88793 20402",
            tagline = "Flagship Central-North Royal Enfield Dealership Opposite Palace Grounds • Sales, 650 Twins & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 475,
            distanceKm = 6.9f
        ),
        createShowroom(
            id = "re_blr_cvs_kalyannagar",
            name = "CVS Motors — Royal Enfield Kalyan Nagar",
            city = "Bengaluru",
            state = "Karnataka",
            address = "Shop No. 812, 1st Block, 5th A Cross Road, HRBR Layout, Kalyan Nagar, Bengaluru, Karnataka 560043",
            phone = "+91 88793 20402",
            tagline = "Authorized Royal Enfield HRBR Layout & North-East Bengaluru Showroom & Apparel Store",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 289,
            distanceKm = 8.4f
        ),
        createShowroom(
            id = "re_blr_acclaim_yelahanka",
            name = "Acclaim Motors — Royal Enfield Yelahanka",
            city = "Bengaluru",
            state = "Karnataka",
            address = "G-1, Pyramid North Square, No. 520/432, Bellary Road, Nehru Nagar, Yelahanka, Bengaluru, Karnataka 560064",
            phone = "+91 96199 73101",
            tagline = "Authorized Airport Road / Yelahanka Royal Enfield Flagship • Full 350/450/650 Test Rides & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 312,
            distanceKm = 15.2f
        ),
        createShowroom(
            id = "re_blr_hsr_rajajinagar",
            name = "HSR Enterprises — Royal Enfield Rajajinagar",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 1830/1831, D Block, 4th Cross, Dr. Rajkumar Road, Rajajinagar, Bengaluru, Karnataka 560010",
            phone = "+91 88798 85153",
            tagline = "Legacy Authorized Royal Enfield Rajajinagar Dealership • Sales, REOWN Pre-Owned & Full Workshop",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 468,
            distanceKm = 8.9f,
            websiteUrl = "https://hsrenterprises.co.in"
        ),
        createShowroom(
            id = "re_blr_hsr_lalbagh",
            name = "HSR Enterprises — Royal Enfield Lalbagh Road",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 42, Lalbagh Main Road, Near Passport Seva Kendra, Sudhama Nagar, Bengaluru, Karnataka 560027",
            phone = "+91 88793 29561",
            tagline = "Central Bengaluru Authorized Royal Enfield Showroom, Genuine Spares & Express Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 341,
            distanceKm = 4.9f,
            websiteUrl = "https://hsrenterprises.co.in"
        ),
        createShowroom(
            id = "re_blr_jagadamba_whitefield",
            name = "Jagadamba Automobiles — Royal Enfield Whitefield",
            city = "Bengaluru",
            state = "Karnataka",
            address = "Sy No. 88, EIOZ Industrial Area, No. 11, ITPL Main Road, Next to Cloudnine Hospital, Sadarmangala, Whitefield, Bengaluru, Karnataka 560066",
            phone = "+91 88799 45595",
            tagline = "Authorized Whitefield ITPL Corridor Royal Enfield Showroom • Complete Lineup, GMA Gear & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 394,
            distanceKm = 14.4f
        ),
        createShowroom(
            id = "re_blr_koramangala_motors",
            name = "Koramangala Motors — Royal Enfield Koramangala",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 5, Hosur Main Road, Krishnanagar Industrial Area, Near Nexus Mall Koramangala, Bengaluru, Karnataka 560030",
            phone = "+91 88793 39351",
            tagline = "Authorized Koramangala Flagship Showroom Near Nexus Mall • 350/450/650 Test Rides & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 358,
            distanceKm = 3.9f
        ),
        createShowroom(
            id = "re_blr_ecity_motors",
            name = "Electronic City Motors — Royal Enfield Singasandra",
            city = "Bengaluru",
            state = "Karnataka",
            address = "#93/2, Hosur Main Road, Next to Kudlu Gate Signal, Singasandra, Electronic City, Bengaluru, Karnataka 560068",
            phone = "+91 96195 82287",
            tagline = "Authorized Electronic City & Hosur Road Royal Enfield Dealership • Sales, Finance & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 296,
            distanceKm = 10.7f
        ),
        createShowroom(
            id = "re_blr_avahan_hennur",
            name = "Avahan Motors — Royal Enfield Hennur Main Road",
            city = "Bengaluru",
            state = "Karnataka",
            address = "Ground Floor, 33/3/1, Hennur Main Road, Near Prestige Exclusive, Kalyan Nagar, Bengaluru, Karnataka 560077",
            phone = "+91 88793 47996",
            tagline = "Authorized Hennur / Kothanur Royal Enfield Showroom & Dedicated Kothanur Service Hub",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 228,
            distanceKm = 10.1f
        ),
        createShowroom(
            id = "re_blr_armour_kengeri",
            name = "Armour Motors — Royal Enfield Kengeri",
            city = "Bengaluru",
            state = "Karnataka",
            address = "Ground Floor, Nos. 7, 8, 15 & 16, Unity Arcade, Upanagara, Kengeri Satellite Town, Bengaluru, Karnataka 560060",
            phone = "+91 88798 85153",
            tagline = "Authorized Mysore Road & Kengeri Royal Enfield Showroom + Authorized Service Workshop",
            hours = "9:30 AM – 7:30 PM",
            rating = 4.5f,
            reviewCount = 187,
            distanceKm = 16.4f
        ),
        createShowroom(
            id = "re_blr_kwality_banashankari",
            name = "Kwality Mobikes — Royal Enfield Banashankari",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 3796, 19th Main, 13th Cross, 2nd Stage, Banashankari, Bengaluru, Karnataka 560070",
            phone = "+91 88799 34069",
            tagline = "Authorized South Bengaluru Royal Enfield Showroom • Complete Lineup, REOWN Exchange & GMA Store",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 376,
            distanceKm = 7.6f
        ),
        createShowroom(
            id = "re_blr_kwality_bannerghatta",
            name = "Kwality Mobikes — Royal Enfield Bannerghatta Road",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 98, 98/1, Unit-6, Ashoka Industries Compound, Bannerghatta Main Road, Kalena Agrahara, Bengaluru, Karnataka 560076",
            phone = "+91 88799 34819",
            tagline = "Authorized Bannerghatta Main Road Royal Enfield Showroom, Test Ride Fleet & Authorized Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 274,
            distanceKm = 9.8f
        ),
        createShowroom(
            id = "re_blr_kwality_kanakapura",
            name = "Kwality Mobikes — Royal Enfield Kanakapura Road",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 25/5B/1E, Kanakapura Main Road, Yelachenahalli, Bengaluru, Karnataka 560078",
            phone = "+91 88792 80654",
            tagline = "Authorized Kanakapura Road / JP Nagar Royal Enfield Showroom, Finance Desk & Service Centre",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 249,
            distanceKm = 9.4f
        ),
        createShowroom(
            id = "re_blr_kwality_hebbal",
            name = "Kwality Mobikes — Royal Enfield Hebbal ORR",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 155, Bhadrappa Layout, Outer Ring Road, Hebbal, Bengaluru, Karnataka 560094",
            phone = "+91 88791 89403",
            tagline = "Authorized Hebbal Outer Ring Road Royal Enfield Showroom • Quick Test Rides & Service Bay",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 218,
            distanceKm = 11.3f
        ),
        createShowroom(
            id = "re_blr_ridecraft_marathahalli",
            name = "Ridecraft Ventures — Royal Enfield Marathahalli",
            city = "Bengaluru",
            state = "Karnataka",
            address = "No. 18, Krishna Summit, Outer Ring Road, Aswath Nagar, Marathahalli, Bengaluru, Karnataka 560037",
            phone = "+91 88798 83006",
            tagline = "Authorized Marathahalli ORR Royal Enfield Showroom • Himalayan 450, 650 Twins & Full Apparel Studio",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 307,
            distanceKm = 9.2f
        )
    )

    // =========================================================================
    // HYDERABAD (TELANGANA) — 15 VERIFIED AUTHORIZED ROYAL ENFIELD SHOWROOMS
    // =========================================================================
    val hyderabadShowrooms: List<GaragePlace> = listOf(
        createShowroom(
            id = "re_hyd_vvc_banjarahills",
            name = "VVC Automobiles — Royal Enfield Banjara Hills",
            city = "Hyderabad",
            state = "Telangana",
            address = "House No. 8/2/2, 68/C, Road No. 3, Opposite TV9, Banjara Hills, Hyderabad, Telangana 500034",
            phone = "+91 88790 30795",
            tagline = "Flagship Authorized Royal Enfield Banjara Hills Showroom • Full 650/450/350 Lineup & Apparel Lounge",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 462,
            distanceKm = 4.1f,
            websiteUrl = "https://vvcroyalenfield.com"
        ),
        createShowroom(
            id = "re_hyd_vvc_jubileehills",
            name = "VVC Automobiles — Royal Enfield Jubilee Hills / Shaikpet",
            city = "Hyderabad",
            state = "Telangana",
            address = "13-6-431/D/82/4, Moghal Nagar, Near Pillar No. 88, Shaikpet / Jubilee Hills, Hyderabad, Telangana 500028",
            phone = "+91 75674 56456",
            tagline = "Authorized Jubilee Hills & Shaikpet Royal Enfield Showroom • Test Rides, GMA Accessories & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 318,
            distanceKm = 6.2f,
            websiteUrl = "https://vvcroyalenfield.com"
        ),
        createShowroom(
            id = "re_hyd_vvc_attapur",
            name = "VVC Automobiles — Royal Enfield Attapur / Mehdipatnam",
            city = "Hyderabad",
            state = "Telangana",
            address = "13/6/431/D/82/2, Pillar No. 88, Moghal Ka Nala Lane, Zafferguda, Attapur / Mehdipatnam, Hyderabad, Telangana 500028",
            phone = "+91 88798 89598",
            tagline = "Authorized PVNR Expressway / Attapur Royal Enfield Dealership • Sales, REOWN Exchange & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 274,
            distanceKm = 7.4f,
            websiteUrl = "https://vvcroyalenfield.com"
        ),
        createShowroom(
            id = "re_hyd_bolt_madhapur",
            name = "Bolt Motorcycles — Royal Enfield Madhapur",
            city = "Hyderabad",
            state = "Telangana",
            address = "Plot No. 30, Survey No. 64, 1-99/64/30, Rohini Layout Road, Madhapur, Hyderabad, Telangana 500081",
            phone = "+91 88790 70403",
            tagline = "Authorized HITEC City / Madhapur Royal Enfield Experience Store • 650 Twins, Himalayan 450 & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 415,
            distanceKm = 8.9f
        ),
        createShowroom(
            id = "re_hyd_bolt_gachibowli",
            name = "Bolt Motorcycles — Royal Enfield Gachibowli",
            city = "Hyderabad",
            state = "Telangana",
            address = "Shop No. 5, Ground Floor, Cyber Edifice, Plot No. C1 to C3, Gachibowli, Hyderabad, Telangana 500032",
            phone = "+91 88791 25836",
            tagline = "Authorized Financial District & Gachibowli Royal Enfield Showroom • Full Test Ride Fleet & Gear",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.7f,
            reviewCount = 342,
            distanceKm = 11.2f
        ),
        createShowroom(
            id = "re_hyd_kayjee_secunderabad",
            name = "Kay Jee Engineers — Royal Enfield Secunderabad (Ranigunj)",
            city = "Hyderabad",
            state = "Telangana",
            address = "Door No. 2-2-140/96, Minister Road / M.G. Road, Opposite Kiran TVS, Ranigunj, Secunderabad, Hyderabad, Telangana 500003",
            phone = "+91 98851 17444",
            tagline = "Heritage Authorized Secunderabad Royal Enfield Dealership • Sales, Genuine Spares & Workshop",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 388,
            distanceKm = 6.8f
        ),
        createShowroom(
            id = "re_hyd_sv_tadbund",
            name = "SV Automotives — Royal Enfield Tadbund, Secunderabad",
            city = "Hyderabad",
            state = "Telangana",
            address = "Ground Floor, SCB No. 6-R4-65, Plot No. 11, Survey No. 180, Tadbund, Secunderabad, Hyderabad, Telangana 500009",
            phone = "+91 40 6453 3839",
            tagline = "Authorized Bowenpally / Tadbund Royal Enfield Showroom • Full 350/450/650 Sales & Authorized Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 231,
            distanceKm = 8.7f
        ),
        createShowroom(
            id = "re_hyd_headway_kukatpally",
            name = "Headway Motors — Royal Enfield Kukatpally",
            city = "Hyderabad",
            state = "Telangana",
            address = "No. 12-6-2/119, Vivek Nagar, Near Kukatpally Bus Stop, Kukatpally, Hyderabad, Telangana 500072",
            phone = "+91 88798 89361",
            tagline = "Authorized Kukatpally NH-65 Royal Enfield Flagship • Complete Lineup, Finance Desk & Service Bay",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 354,
            distanceKm = 12.1f
        ),
        createShowroom(
            id = "re_hyd_headway_miyapur",
            name = "Headway Motors — Royal Enfield Miyapur / Madinaguda",
            city = "Hyderabad",
            state = "Telangana",
            address = "Plot No. 8 & 9, Survey No. 225, Mythri Nagar, Opposite Madinaguda Bus Stop, Miyapur, Hyderabad, Telangana 500049",
            phone = "+91 82910 10232",
            tagline = "Authorized Miyapur & Chandanagar Royal Enfield Showroom • Test Rides, GMA Gear & Periodic Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 264,
            distanceKm = 16.5f
        ),
        createShowroom(
            id = "re_hyd_svr_kondapur",
            name = "SVR Motors — Royal Enfield Kondapur / Hafeezpet",
            city = "Hyderabad",
            state = "Telangana",
            address = "Plot No. 4/1226/A, Gachibowli–Miyapur Road, New Hafeezpet, Kondapur, Hyderabad, Telangana 500084",
            phone = "+91 96193 36372",
            tagline = "Authorized Kondapur & Hafeezpet Royal Enfield Dealership • Himalayan 450, 650 Twins & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 298,
            distanceKm = 13.4f
        ),
        createShowroom(
            id = "re_hyd_svr_kompally",
            name = "SVR Motors & Engineering — Royal Enfield Kompally",
            city = "Hyderabad",
            state = "Telangana",
            address = "Door No. 02-058/1/NR, Anshu Classy Complex, Ground Floor, Next to RTA Office, Pet-Basheerabad, Kompally, Hyderabad, Telangana 500067",
            phone = "+91 88798 90766",
            tagline = "Authorized Medchal Highway / Kompally Royal Enfield Showroom • Sales, REOWN & Service Bay",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 246,
            distanceKm = 15.8f
        ),
        createShowroom(
            id = "re_hyd_taurus_lbnagar",
            name = "Taurus Motors — Royal Enfield LB Nagar / Vanasthalipuram",
            city = "Hyderabad",
            state = "Telangana",
            address = "Plot No. 63–68, PSRJ Complex, Abhyudaya Nagar, Vanasthalipuram, Near LB Nagar, Hyderabad, Telangana 500070",
            phone = "+91 96190 49762",
            tagline = "Authorized LB Nagar & Vijayawada Highway Royal Enfield Showroom • Full Fleet & Authorized Workshop",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 311,
            distanceKm = 14.3f
        ),
        createShowroom(
            id = "re_hyd_rkroyal_uppal",
            name = "RK Royal Engineers — Royal Enfield Uppal",
            city = "Hyderabad",
            state = "Telangana",
            address = "No. 2/1/8/133 NR, Nagole Road, Saraswathi Nagar Colony, Beside Bharat Petrol Bunk, Uppal, Hyderabad, Telangana 500039",
            phone = "+91 88790 19169",
            tagline = "Authorized Uppal & Nagole Inner Ring Road Royal Enfield Showroom • Sales, GMA Accessories & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 279,
            distanceKm = 12.6f
        ),
        createShowroom(
            id = "re_hyd_jayasree_himayatnagar",
            name = "Jayasree Automotives — Royal Enfield Himayatnagar",
            city = "Hyderabad",
            state = "Telangana",
            address = "Madhuri Mansion, No. 3-6-260/001, Old MLA Quarters Road, Near Telugu Academy, Himayatnagar, Hyderabad, Telangana 500029",
            phone = "+91 88790 18782",
            tagline = "Central Hyderabad Authorized Royal Enfield Dealership • Full Lineup, Test Rides & Service Centre",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.6f,
            reviewCount = 334,
            distanceKm = 3.5f
        ),
        createShowroom(
            id = "re_hyd_orange_ecil",
            name = "Orange International — Royal Enfield ECIL",
            city = "Hyderabad",
            state = "Telangana",
            address = "ECIL Main Road, Kapra, Near ECIL Cross Roads, Hyderabad, Telangana 500062",
            phone = "+91 88790 29065",
            tagline = "Authorized ECIL, AS Rao Nagar & Kapra Royal Enfield Showroom • Sales, Finance & Service",
            hours = "9:30 AM – 8:00 PM",
            rating = 4.5f,
            reviewCount = 216,
            distanceKm = 14.9f
        )
    )

    val allShowrooms: List<GaragePlace> = bengaluruShowrooms + hyderabadShowrooms

    val verifiedIds: Set<String> = allShowrooms.map { it.id }.toSet()
}
