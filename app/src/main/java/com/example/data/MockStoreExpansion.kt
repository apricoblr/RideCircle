package com.example.data

/**
 * Additional nationwide stores, showrooms, service centres, custom/tyre workshops,
 * breakdown rescue operators, and related customer inquiries.
 */
object MockStoreExpansion {

    val extraGarages: List<GaragePlace> = listOf(
        // 1. Delhi NCR — Riding Gear & Performance Store + Fitment Bay
        GaragePlace(
            id = "ga_store_highnote_del",
            name = "HighNote Performance Delhi",
            type = GarageType.GEAR_STORE,
            city = "New Delhi",
            state = "Delhi NCR",
            address = "16B Arya Samaj Rd, Karol Bagh, New Delhi",
            phone = "+91 11 4560 8822",
            brands = listOf("Shoei", "Sena", "Akrapovic", "Alpinestars", "Motul"),
            services = listOf("Slip-On Exhaust Fitment", "Intercom Audio Fitting", "Helmet Padding Custom"),
            hours = "10:30 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 4.2f,
            photoUrl = "rc://gar_store_orion",
            ownerUserId = "u8",
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "Authorized Shoei, Sena Mesh & Titanium Exhaust Superstore in NCR",
            websiteUrl = "https://www.highnoteperformance.com",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_hn_1",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.HELMET.label,
                    subCategory = "ADV Peak",
                    brand = "Shoei",
                    productName = "Hornet X2 Matte Black ECE",
                    priceInr = 56900,
                    mrpInr = 59900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "AIM+ multi-composite shell, V-460 aerodynamic peak, Pinlock EVO",
                    photos = listOf("rc://gear_helmet_adv", "rc://gear_helmet_carbon")
                ),
                PartnerProductItem(
                    id = "pp_hn_2",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.INTERCOM.label,
                    subCategory = "Dynamic Mesh Intercom",
                    brand = "Sena",
                    productName = "50S Harman Kardon Single Kit",
                    priceInr = 32499,
                    mrpInr = 34999,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "SOUND BY Harman Kardon speakers, Mesh 2.0, Wi-Fi auto-update cable",
                    photos = listOf("rc://gear_intercom_mesh")
                ),
                PartnerProductItem(
                    id = "pp_hn_3",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.EXHAUST_PERFORMANCE.label,
                    subCategory = "Slip-On Exhausts",
                    brand = "Akrapovic",
                    productName = "Titanium Slip-On Line (BMW R1250GS)",
                    priceInr = 78000,
                    mrpInr = 82500,
                    stockStatus = StockStatus.LOW_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("BMW Motorrad", "Ducati", "Triumph"),
                    specsSummary = "EC/ECE road-legal carbon end-cap, -1.8 kg weight saving",
                    photos = listOf("rc://acc_exhaust_ti")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_hn_1",
                    category = ServicePackageCategory.ACCESSORY_FITMENT,
                    title = "Slip-On Exhaust & Servo Heal Install",
                    description = "Torque-spec exhaust mount, gasket replacement & clean lambda routing.",
                    priceFromInr = 1500,
                    priceToInr = 3000,
                    estimatedDuration = "1.5 hrs",
                    warrantyNote = "Leak-free clamp guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_hn_1",
                    userId = "u8",
                    rating = 5,
                    comment = "Picked up Sena 50S and got Harman speakers routed inside my Bonneville helmet cleanly.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Sena 50S Harman Kardon",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u4", "u14")
                ),
                GarageReview(
                    id = "grv_hn_2",
                    userId = "u19",
                    rating = 4,
                    comment = "Genuine Shoei stock with clear manufacturing date labels and fast Delhi NCR shipping.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "Shoei Hornet X2 Matte",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 2. Delhi NCR — Mods & Luggage Superstore (Gurugram)
        GaragePlace(
            id = "ga_store_bigbadbikes_ggn",
            name = "BigBadBikes Gurugram",
            type = GarageType.GEAR_STORE,
            city = "Gurugram",
            state = "Delhi NCR",
            address = "SCO 42, Sector 29 Leisure Valley, Gurugram",
            phone = "+91 124 410 7788",
            brands = listOf("SW-Motech", "Denali", "Evotech Performance", "Givi", "Brembo"),
            services = listOf("CANsmart Aux Wiring", "Crash Guard Install", "Pannier Fitting"),
            hours = "10:00 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 12.5f,
            photoUrl = "rc://gar_store_bikenbiker",
            ownerUserId = "u22",
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "Touring Armor, Denali Lighting & European Luggage Hub for NCR",
            websiteUrl = "https://www.bigbadbikes.com",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_bbb_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LIGHTING_ELECTRICAL.label,
                    subCategory = "Auxiliary Pods & Fog Lamps",
                    brand = "Denali Electronics",
                    productName = "D7 TriOptic LED Light Pods + CANsmart",
                    priceInr = 54500,
                    mrpInr = 57900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("BMW Motorrad", "Triumph", "Ducati", "Kawasaki"),
                    specsSummary = "15,330 lumens pair, plug-and-play CANbus dimming & horn flash",
                    photos = listOf("rc://acc_aux_pods")
                ),
                PartnerProductItem(
                    id = "pp_bbb_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
                    subCategory = "Frame Sliders & Engine Covers",
                    brand = "Evotech Performance",
                    productName = "Crash Bobbins & Tail Tidy Kit",
                    priceInr = 12400,
                    mrpInr = 13200,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Triumph", "Ducati", "KTM", "Kawasaki"),
                    specsSummary = "CNC-machined aircraft aluminium brackets, high-density nylon bobbins",
                    photos = listOf("rc://acc_crash_bars")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_bbb_1",
                    category = ServicePackageCategory.ACCESSORY_FITMENT,
                    title = "Denali CANsmart & Fog Pod Fitment",
                    description = "Zero-wire-cut CANbus controller install with waterproof connectors.",
                    priceFromInr = 1800,
                    priceToInr = 3200,
                    estimatedDuration = "2 hrs",
                    warrantyNote = "Warranty-safe OEM harness integration",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_bbb_1",
                    userId = "u4",
                    rating = 5,
                    comment = "Ordered Denali D7s for my R1250GS—cleanest CANsmart wiring job in North India.",
                    date = "6d ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Denali D7 TriOptic + CANsmart",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u1", "u8")
                ),
                GarageReview(
                    id = "grv_bbb_2",
                    userId = "u31",
                    rating = 5,
                    comment = "Evotech frame sliders bolted on smoothly with proper threadlocker.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Evotech Crash Bobbins",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 3. Delhi NCR — Motorrad & Pro Bicycle Showroom + Service Studio (Gurugram)
        GaragePlace(
            id = "ga_showroom_bird_ggn",
            name = "Gurugram Motorrad & Velo Lounge",
            type = GarageType.SHOWROOM,
            city = "Gurugram",
            state = "Delhi NCR",
            address = "Golf Course Extension Rd, Sector 58, Gurugram",
            phone = "+91 124 412 1969",
            brands = listOf("BMW Motorrad", "Specialized", "Trek"),
            services = listOf("New & Certified Pre-Owned", "Authorized Annual Service", "3D Precision Bike Fit"),
            hours = "9:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 2,
            distanceKm = 15.0f,
            photoUrl = "rc://gar_bicycle_studio",
            ownerUserId = null,
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC),
            tagline = "Authorized BMW Motorrad & Pro Road/Gravel Bicycle Showroom + Diagnostic Studio",
            websiteUrl = "https://www.specialized.com",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_bird_1",
                    vehicleType = VehicleType.BIKE,
                    make = "BMW Motorrad",
                    model = "R 1300 GS Trophy",
                    variant = "Adaptive Height + Radar",
                    year = 2026,
                    isUsed = false,
                    priceInr = 2285000,
                    testRideAvailable = true,
                    availabilityLabel = "Test Ride Ready • 14-Day Delivery",
                    specsSummary = "1300cc ShiftCam Boxer • 145 bhp • Matrix LED • Dynamic Suspension",
                    highlights = "Includes 3-year unlimited-km BMW warranty + RSA",
                    photos = listOf("rc://veh_r1250gs")
                ),
                ShowroomVehicleUnit(
                    id = "su_bird_2",
                    vehicleType = VehicleType.BICYCLE,
                    make = "Specialized",
                    model = "Tarmac SL8 Expert",
                    variant = "Satin Carbon / Gloss White Di2",
                    year = 2025,
                    isUsed = true,
                    priceInr = 485000,
                    odometerKm = 620,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "Pro-Studio Certified Pre-Owned",
                    specsSummary = "FACT 10r Carbon • SRAM Rival eTap AXS • Roval C38 Carbon Wheelset",
                    highlights = "Includes fresh chain wax, 3D Retül fit & frame warranty inspection",
                    photos = listOf("rc://veh_bicycle_tarmac")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_bird_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "BMW Motorrad 10,000 km Annual Service",
                    description = "BMW Advantec Pro oil, final drive gear lube, valve check & ISTA fault scan.",
                    priceFromInr = 12500,
                    priceToInr = 21000,
                    estimatedDuration = "1 Day",
                    warrantyNote = "Official BMW digital service log",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_bird_2",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "3D Precision Bike Fit & Di2 Cockpit Tune",
                    description = "Cleat laser alignment, saddle pressure mapping, hydraulic bleed & shifting calibration.",
                    priceFromInr = 4500,
                    priceToInr = 7500,
                    estimatedDuration = "3 hrs",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_bird_1",
                    userId = "u8",
                    rating = 5,
                    comment = "Picked up my certified Specialized Tarmac SL8 with spotless 3D bike fit and waxed chain.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Specialized Tarmac SL8 Expert",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_bird_2",
                    userId = "u44",
                    rating = 4,
                    comment = "Smooth R1300GS test ride briefing along Golf Course Extension Road.",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "BMW R 1300 GS Test Ride",
                    isVerifiedCustomer = false
                )
            )
        ),

        // 4. Kerala — Tyre & Alignment Service + Store (Kochi)
        GaragePlace(
            id = "ga_tyre_cochin",
            name = "Cochin Tyre & Moto Hub",
            type = GarageType.TYRE,
            city = "Kochi",
            state = "Kerala",
            address = "NH66 Bypass, Palarivattom, Kochi",
            phone = "+91 484 233 9900",
            brands = listOf("Michelin", "Pirelli", "Metzeler", "Continental", "Schwalbe"),
            services = listOf("Monsoon Dual-Sport Tyres", "Bicycle Tubeless Setup", "Wheel Truing", "Dynamic Balancing"),
            hours = "9:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 6.4f,
            photoUrl = "rc://gar_madhus",
            ownerUserId = "u7",
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "Kerala's Premier Superbike, ADV & Bicycle Monsoon Rubber Specialist",
            websiteUrl = "https://www.cochintyres.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_coc_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.TYRES_WHEELS.label,
                    subCategory = "Dual-Sport 80/20 Tyres",
                    brand = "Michelin",
                    productName = "Anakee Adventure 110/80 R19 + 160/60 R17 Pair",
                    priceInr = 28500,
                    mrpInr = 31000,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Honda", "Triumph", "BMW Motorrad", "Suzuki"),
                    specsSummary = "2CT+ wet silica shoulder compound tuned for monsoon ghats",
                    photos = listOf("rc://acc_at_tyres")
                ),
                PartnerProductItem(
                    id = "pp_coc_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.TYRES_WHEELS.label,
                    subCategory = "ADV Rally Tyres",
                    brand = "Pirelli",
                    productName = "Scorpion Rally STR Set",
                    priceInr = 26400,
                    mrpInr = 28500,
                    stockStatus = StockStatus.LOW_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield", "Ducati", "Triumph"),
                    specsSummary = "Knobby block traction on slush with high-speed highway stability",
                    photos = listOf("rc://acc_at_tyres")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_coc_1",
                    category = ServicePackageCategory.TYRE_ALIGNMENT,
                    title = "Touchless ADV Tyre Mount + Tubeless Conversion",
                    description = "Rim-protector bead mounting, dynamic balance & TPMS valve calibration.",
                    priceFromInr = 950,
                    priceToInr = 1800,
                    estimatedDuration = "1 hr",
                    warrantyNote = "Zero rim scratch guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_coc_1",
                    userId = "u7",
                    rating = 5,
                    comment = "Mounted Michelin Anakee Adventures on my CB500X before Munnar rains—phenomenal grip.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Michelin Anakee Adventure Pair",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u1", "u9")
                ),
                GarageReview(
                    id = "grv_coc_2",
                    userId = "u25",
                    rating = 5,
                    comment = "Balanced spoked Himalayan wheels cleanly in 35 minutes without booking delay.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Touchless ADV Tyre Mount",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 5. Kerala — Honda BigWing Showroom & Service (Kochi)
        GaragePlace(
            id = "ga_showroom_bigwing_kochi",
            name = "Honda BigWing Kochi",
            type = GarageType.SHOWROOM,
            city = "Kochi",
            state = "Kerala",
            address = "NH Bypass, Edappally, Kochi",
            phone = "+91 484 280 0500",
            brands = listOf("Honda"),
            services = listOf("BigBike Sales", "Certified Pre-Owned", "Authorized BigWing Service"),
            hours = "9:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 8.1f,
            photoUrl = "rc://gar_showroom_company_store",
            ownerUserId = null,
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Official Honda BigWing Showroom, Pre-Owned & Twin-Cylinder Service",
            websiteUrl = "https://www.hondabigwing.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_bw_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Honda",
                    model = "XL750 Transalp",
                    variant = "Ross White Tricolor",
                    year = 2026,
                    isUsed = false,
                    priceInr = 1215000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Test Ride Ready",
                    specsSummary = "755cc Unicam Parallel Twin • 90.5 bhp • 21-in Front Spoke • 5 Ride Modes",
                    highlights = "Quickshifter & Rally Pack discounts available this month",
                    photos = listOf("rc://veh_cb500x")
                ),
                ShowroomVehicleUnit(
                    id = "su_bw_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Honda",
                    model = "CB500X Adventure",
                    variant = "Grand Prix Red (Certified Used)",
                    year = 2023,
                    isUsed = true,
                    priceInr = 545000,
                    odometerKm = 7800,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "BigWing Certified Used",
                    specsSummary = "Single Owner • Givi Tall Screen + Skid Plate Installed",
                    highlights = "Full Edappally service stamps + 1-year powertrain warranty",
                    photos = listOf("rc://veh_cb500x")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_bw_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.ERGONOMICS_CONTROLS.label,
                    subCategory = "Touring Windscreens",
                    brand = "Givi",
                    productName = "Tall Airflow Windscreen (CB500X / NX500)",
                    priceInr = 12900,
                    mrpInr = 13900,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Honda"),
                    specsSummary = "+14 cm wind protection with zero helmet buffeting",
                    photos = listOf("rc://acc_windscreen")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_bw_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "BigWing 6,000 / 12,000 km Twin Service",
                    description = "Pro Honda 10W-30 full synthetic oil, HDS diagnostic check & brake service.",
                    priceFromInr = 3400,
                    priceToInr = 6800,
                    estimatedDuration = "3 hrs",
                    warrantyNote = "Official Honda BigWing digital record",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_bw_1",
                    userId = "u7",
                    rating = 5,
                    comment = "Zero wait for CB500X periodic service and honest inspection of brake pads.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "CB500X Certified Used + Service",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_bw_2",
                    userId = "u36",
                    rating = 5,
                    comment = "Test rode the XL750 Transalp around Edappally—super helpful sales crew.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "XL750 Transalp Test Ride",
                    isVerifiedCustomer = false
                )
            )
        ),

        // 6. Kerala — Monsoon Bicycle Touring, Bikepacking & Wheel Lab (Kochi)
        GaragePlace(
            id = "ga_custom_malabar_kochi",
            name = "Malabar Cycle Touring & Bikepacking Lab",
            type = GarageType.CUSTOM_SHOP,
            city = "Kochi",
            state = "Kerala",
            address = "Kundannoor Junction, Maradu, Kochi",
            phone = "+91 484 401 7744",
            brands = listOf("Trek", "Giant", "Ortlieb", "Shimano"),
            services = listOf("Bikepacking Rigging", "Wheel Truing & Hub Seal", "Monsoon Ceramic Bearing Swap", "Tubeless Sealant"),
            hours = "9:30 AM – 7:00 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 1,
            distanceKm = 9.8f,
            photoUrl = "rc://gar_bicycle_studio",
            ownerUserId = "u39",
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Waterproof Ortlieb Panniers, Wheel Builds & Monsoon Bicycle Protection",
            websiteUrl = "https://www.malabarcycles.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_mal_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.LUGGAGE_RACKS.label,
                    subCategory = "Bikepacking Frame Bags, Panniers & Racks",
                    brand = "Ortlieb",
                    productName = "Back-Roller Classic Waterproof Panniers (40L Pair)",
                    priceInr = 18900,
                    mrpInr = 20500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BICYCLE),
                    compatibleMakes = listOf("Trek", "Giant", "Polygon / Marin", "Cannondale"),
                    specsSummary = "IP64 RF-welded tarpaulin with QL2.1 quick-lock rack hooks",
                    photos = listOf("rc://acc_bikepacking")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_mal_1",
                    category = ServicePackageCategory.ENGINE_CLUTCH,
                    title = "Monsoon Drivetrain & Bottom Bracket Bearing Overhaul",
                    description = "Ultrasonic cassette/chain degrease, marine-grease headset & BB overhaul, and Shimano hydraulic bleed.",
                    priceFromInr = 2400,
                    priceToInr = 3900,
                    estimatedDuration = "4 hrs",
                    warrantyNote = "30-day monsoon bearing seal warranty",
                    supportedTypes = listOf(VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_mal_1",
                    userId = "u7",
                    rating = 5,
                    comment = "Rigged my Giant Revolt with Ortlieb packs and monsoon-greased the hubs before Munnar climb.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "Monsoon Drivetrain Overhaul",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 7. Rajasthan — Rally Moto, Gravel Cycling & Desert Trail Works (Jaipur)
        GaragePlace(
            id = "ga_svc_rajputana_jpr",
            name = "Rajputana Desert Gravel & Rally Works",
            type = GarageType.SERVICE_CENTER,
            city = "Jaipur",
            state = "Rajasthan",
            address = "DCM Ajmer Rd, Vaishali Nagar, Jaipur",
            phone = "+91 141 402 8899",
            brands = listOf("Hero", "Royal Enfield", "Trek", "Maxxis"),
            services = listOf("Rally Suspension Tuning", "MTB & Gravel Tubeless Prep", "Skid Plate Fabrication", "Trail Sag Support"),
            hours = "9:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 5.4f,
            photoUrl = "rc://gar_bicycle_studio",
            ownerUserId = "u12",
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE, PartnerRole.TOWING),
            tagline = "Sambhar & Aravalli Trail Prep, MTB Suspension & Rally Sag-Wagon Support",
            websiteUrl = "https://www.rajputanarally.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_raj_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.TYRES_WHEELS.label,
                    subCategory = "Road, Gravel & MTB Tubeless Tyres",
                    brand = "Maxxis",
                    productName = "Minion DHF + DHR II 29er Trail Tubeless Pair",
                    priceInr = 12400,
                    mrpInr = 13800,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BICYCLE),
                    compatibleMakes = listOf("Trek", "Giant", "Polygon / Marin", "Specialized"),
                    specsSummary = "3C MaxxTerra EXO+ casing built for rocky Aravalli singletrack & desert trails",
                    photos = listOf("rc://acc_bicycle_tyres")
                ),
                PartnerProductItem(
                    id = "pp_raj_2",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
                    subCategory = "Rally Bash Plates",
                    brand = "Rajputana Works",
                    productName = "XPulse 200 4V Rally 5mm Aluminum Skid Plate",
                    priceInr = 4450,
                    mrpInr = 4950,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Hero"),
                    specsSummary = "Laser-cut 5052 alloy with water-pump & exhaust header coverage",
                    photos = listOf("rc://acc_bash_plate")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_raj_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "XPulse Rally Kit & Desert Air Filter Prep",
                    description = "Twin-air oiled foam filter swap, long-travel suspension check & spoke tensioning.",
                    priceFromInr = 2200,
                    priceToInr = 3900,
                    estimatedDuration = "3 hrs",
                    warrantyNote = "Dust-seal intake guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_raj_2",
                    category = ServicePackageCategory.RECOVERY,
                    title = "Sambhar / Aravalli Moto & Cycling Sag Rescue",
                    description = "Trailhead support rig with Thule bike racks, compressor & flatbed assist around Jaipur.",
                    priceFromInr = 1800,
                    priceToInr = 5500,
                    estimatedDuration = "45 min ETA",
                    supportedTypes = listOf(VehicleType.BIKE, VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_raj_1",
                    userId = "u12",
                    rating = 5,
                    comment = "Dialed in Fox fork pressure on my Giant Trance & prepped our XPulses for Sambhar.",
                    date = "5d ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "XPulse Rally & Trail Prep",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u1", "u5"),
                    ownerReply = OwnerReply("See you at next month's Sambhar campout Harsh!", "3d ago")
                ),
                GarageReview(
                    id = "grv_raj_2",
                    userId = "u52",
                    rating = 5,
                    comment = "Picked up Maxxis 29er EXO+ tyres and got tubeless valves seated cleanly before our trail run.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Maxxis 29er Trail Pair",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 8. Rajasthan — Triumph & Classic Showroom (Jaipur)
        GaragePlace(
            id = "ga_showroom_jaipur_triumph",
            name = "Jaipur Triumph & Classic Showroom",
            type = GarageType.SHOWROOM,
            city = "Jaipur",
            state = "Rajasthan",
            address = "Tonk Rd, Sitabari Industrial Area, Jaipur",
            phone = "+91 141 272 4400",
            brands = listOf("Triumph"),
            services = listOf("New Modern Classics", "Certified Used", "Test Rides", "Finance Desk"),
            hours = "10:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.6f,
            reviewCount = 1,
            distanceKm = 7.2f,
            photoUrl = "rc://gar_showroom_keerthi",
            ownerUserId = null,
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.STORE),
            tagline = "Modern Classics, Scrambler 400 X & Approved Pre-Owned Showfloor",
            websiteUrl = "https://www.triumphmotorcycles.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_jpr_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Triumph",
                    model = "Bonneville T120 Black",
                    variant = "Jet Black / Matt Graphite",
                    year = 2026,
                    isUsed = false,
                    priceInr = 1365000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Ready to Register",
                    specsSummary = "1200cc High-Torque Twin • Brembo Brakes • Cruise Control • Heated Grips",
                    highlights = "Zero-down EMI finance & complimentary touring screen offer",
                    photos = listOf("rc://veh_int650_1")
                ),
                ShowroomVehicleUnit(
                    id = "su_jpr_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Triumph",
                    model = "Scrambler 400 X",
                    variant = "Phantom Black (Approved Used)",
                    year = 2024,
                    isUsed = true,
                    priceInr = 248000,
                    odometerKm = 4100,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "Approved Used • 1-Yr Warranty",
                    specsSummary = "1st Owner • Lower Engine Bars + Headlight Grille Fitted",
                    highlights = "Complete service dossier & Rajasthan RTO transfer included",
                    photos = listOf("rc://veh_scrambler")
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_jpr_tr_1",
                    userId = "u55",
                    rating = 5,
                    comment = "Clean showroom floor and quick Tonk Road test ride on the Scrambler 400 X.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Scrambler 400 X Test Ride",
                    isVerifiedCustomer = false
                )
            )
        ),

        // 9. Gujarat — Riding Gear, Helmets & Fluids Store (Ahmedabad)
        GaragePlace(
            id = "ga_store_sabarmati_amd",
            name = "Sabarmati Moto Gear & Spares",
            type = GarageType.GEAR_STORE,
            city = "Ahmedabad",
            state = "Gujarat",
            address = "SG Highway, Prahlad Nagar, Ahmedabad",
            phone = "+91 79 4008 6655",
            brands = listOf("Rynox", "Viaterra", "AGV", "Motul", "Cardo"),
            services = listOf("Gear Sizing Studio", "Helmets & Visors", "Synthetic Oils & Chain Kits"),
            hours = "10:30 AM – 8:30 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 4.9f,
            photoUrl = "rc://gar_store_orion",
            ownerUserId = "u61",
            roles = listOf(PartnerRole.STORE),
            tagline = "Gujarat's Full-Size Touring Gear, ECE Helmets & Motul Oil Counter",
            websiteUrl = "https://www.sabarmatigear.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_amd_1",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.JACKET.label,
                    subCategory = "All-Season Touring",
                    brand = "Rynox",
                    productName = "Stealth Evo V3 Touring Jacket",
                    priceInr = 12450,
                    mrpInr = 13250,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Full CE Level 2 Knox armor, storm waterproof shell & hydration pocket",
                    photos = listOf("rc://gear_jacket_touring", "rc://gear_jacket_mesh")
                ),
                PartnerProductItem(
                    id = "pp_amd_2",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.LUGGAGE.label,
                    subCategory = "Magnetic Tank Bag",
                    brand = "Viaterra",
                    productName = "Oxus 13L Magnetic Tank Bag",
                    priceInr = 3599,
                    mrpInr = 3899,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Rare-earth neodymium magnets, YKK zippers & hi-vis rain cover",
                    photos = listOf("rc://gear_luggage_tankbag")
                ),
                PartnerProductItem(
                    id = "pp_amd_3",
                    domain = ProductDomain.FLUIDS_CARE,
                    categoryName = "Engine Oils & Spares",
                    subCategory = "Full Synthetic Oil",
                    brand = "Motul",
                    productName = "300V Factory Line 10W-40 (1L)",
                    priceInr = 1450,
                    mrpInr = 1580,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Kawasaki", "KTM", "Triumph", "Ducati"),
                    specsSummary = "Ester Core race-grade oil for extreme thermal stability",
                    photos = listOf("rc://prod_fluids_care")
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_amd_1",
                    userId = "u61",
                    rating = 5,
                    comment = "Always stocks XL & XXL Rynox jackets plus genuine Motul 300V batches.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Rynox Stealth Evo V3 + Motul 300V",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_amd_2",
                    userId = "u70",
                    rating = 5,
                    comment = "Picked up Viaterra Oxus tank bag right before our Rann of Kutch ride.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "Viaterra Oxus 13L Tank Bag",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 10. Gujarat — Superbike & ProCycle Service Centre + Sag Rescue (Ahmedabad)
        GaragePlace(
            id = "ga_svc_gujarat_moto",
            name = "Gujarat BigBike & ProCycle Workshop",
            type = GarageType.SERVICE_CENTER,
            city = "Ahmedabad",
            state = "Gujarat",
            address = "Sindhu Bhavan Rd, Bodakdev, Ahmedabad",
            phone = "+91 79 2685 9011",
            brands = listOf("Kawasaki", "Suzuki", "Royal Enfield", "Trek"),
            services = listOf("Superbike Periodic", "Coolant & Brake Flush", "Rann Highway Flatbed & Bike Rack"),
            hours = "9:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 1,
            distanceKm = 6.1f,
            photoUrl = "rc://gar_highlander",
            ownerUserId = null,
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.TOWING),
            tagline = "Precision Multi-Cylinder Servicing & Rann Highway Moto/Cycle Flatbed Rescue",
            websiteUrl = "https://www.gujaratbigbike.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_gj_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "Inline-4 / Twin Full Periodic + Coolant Flush",
                    description = "Motul 7100 oil, OEM filter, Engine Ice coolant swap & throttle sync.",
                    priceFromInr = 4900,
                    priceToInr = 8500,
                    estimatedDuration = "4 hrs",
                    warrantyNote = "30-day diagnostic cover",
                    supportedTypes = listOf(VehicleType.BIKE)
                ),
                PartnerServiceItem(
                    id = "ps_gj_2",
                    category = ServicePackageCategory.RECOVERY,
                    title = "Kutch & SG Highway Moto + Bicycle Sag Rescue",
                    description = "Hydraulic ramp flatbed recovery with wheel chock for superbikes and padded roof racks for road bikes.",
                    priceFromInr = 2200,
                    priceToInr = 5800,
                    estimatedDuration = "45 min ETA",
                    supportedTypes = listOf(VehicleType.BIKE, VehicleType.BICYCLE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_gj_1",
                    userId = "u64",
                    rating = 5,
                    comment = "Fast Engine Ice coolant flush on my Versys 650 before summer touring.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Inline-4 / Twin Periodic Service",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 11. West Bengal — Gear Store & Touring Mechanic (Kolkata)
        GaragePlace(
            id = "ga_store_bengal_kol",
            name = "Bengal Moto Lounge & Gear Store",
            type = GarageType.GEAR_STORE,
            city = "Kolkata",
            state = "West Bengal",
            address = "Sector V, Salt Lake, Kolkata",
            phone = "+91 33 4005 7711",
            brands = listOf("AGV", "Rynox", "Forma", "Viaterra", "Cardo"),
            services = listOf("Northeast Expedition Kits", "Intercom Pairing", "Luggage Fitment"),
            hours = "10:30 AM – 8:00 PM",
            isOpenNow = false,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 8.4f,
            photoUrl = "rc://gar_store_orion",
            ownerUserId = "u75",
            roles = listOf(PartnerRole.STORE, PartnerRole.MECHANIC),
            tagline = "East India's Expedition Gear Vault & Northeast Route Prep Bay",
            websiteUrl = "https://www.bengalmotolounge.in",
            isOnlineStore = true,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_kol_1",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.BOOTS.label,
                    subCategory = "Tall ADV / Touring Boots",
                    brand = "Forma",
                    productName = "Terra Evo Waterproof ADV Boots",
                    priceInr = 28900,
                    mrpInr = 30500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Steel shank sole, ankle FCS torsion flex & Drytex waterproof lining",
                    photos = listOf("rc://gear_boots_adv")
                ),
                PartnerProductItem(
                    id = "pp_kol_2",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.LUGGAGE.label,
                    subCategory = "Waterproof Tailbags",
                    brand = "Viaterra",
                    productName = "DryBag 55L Expedition Roll-Top",
                    priceInr = 4699,
                    mrpInr = 4999,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "100% RF-welded PVC tarpaulin, built for Sikkim & Meghalaya rain",
                    photos = listOf("rc://gear_luggage_panniers")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_kol_1",
                    category = ServicePackageCategory.ACCESSORY_FITMENT,
                    title = "Sikkim / Arunachal Tour Pre-Check & Rack Install",
                    description = "Luggage rail torque, auxiliary USB charger wiring & chain tension calibration.",
                    priceFromInr = 1200,
                    priceToInr = 2500,
                    estimatedDuration = "2 hrs",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_kol_1",
                    userId = "u75",
                    rating = 5,
                    comment = "DryBag 55L kept all layers bone dry through Cherrapunji downpours!",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Viaterra DryBag 55L",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_kol_2",
                    userId = "u82",
                    rating = 5,
                    comment = "Friendly staff helped size Forma Terra boots accurately.",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Forma Terra Evo Boots",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 12. Goa — Showroom + Gear Store (Panaji)
        GaragePlace(
            id = "ga_showroom_goa_konkan",
            name = "Konkan Coast Showroom & Moto Studio",
            type = GarageType.SHOWROOM,
            city = "Panaji",
            state = "Goa",
            address = "CHOGM Rd, Porvorim, Panaji, Goa",
            phone = "+91 832 241 5522",
            brands = listOf("Royal Enfield", "Triumph", "Ducati", "Rynox"),
            services = listOf("Pre-Owned Coastal Tourers", "New Scramblers", "Helmets & Mesh Gear"),
            hours = "10:00 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 3.8f,
            photoUrl = "rc://gar_showroom_autocraft",
            ownerUserId = "u89",
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.STORE),
            tagline = "Goa Coastal Scramblers, Inspected Pre-Owned Tourers & Mesh Gear",
            websiteUrl = "https://www.konkanmotostudio.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_goa_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Royal Enfield",
                    model = "Guerrilla 450",
                    variant = "Brava Blue (Flash)",
                    year = 2026,
                    isUsed = false,
                    priceInr = 298000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Same-Day Test Ride",
                    specsSummary = "452cc Sherpa • 40 bhp • 17-in Road Tyres • Tripper TFT Dash",
                    highlights = "Coastal test-ride loop toward Chorla & Dona Paula",
                    photos = listOf("rc://veh_him1")
                ),
                ShowroomVehicleUnit(
                    id = "su_goa_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Ducati",
                    model = "Scrambler Desert Sled",
                    variant = "Sparkling Blue (Certified Used)",
                    year = 2023,
                    isUsed = true,
                    priceInr = 945000,
                    odometerKm = 6100,
                    previousOwnersCount = 1,
                    testRideAvailable = true,
                    availabilityLabel = "45-Point Inspected Used",
                    specsSummary = "803cc L-Twin • Kayaba 200mm Suspension • Termignoni Exhaust",
                    highlights = "Zero coastal rust, garage-kept with Ducati Mumbai history",
                    photos = listOf("rc://veh_scrambler")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_goa_1",
                    domain = ProductDomain.RIDING_GEAR,
                    categoryName = GearCategory.JACKET.label,
                    subCategory = "Coastal Mesh Jacket",
                    brand = "Rynox",
                    productName = "Air GT 4 Lightweight Mesh Jacket",
                    priceInr = 6950,
                    mrpInr = 7450,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    specsSummary = "Humid-coast ventilation panels with CE Level 2 impact protection",
                    photos = listOf("rc://gear_jacket_mesh")
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_goa_1",
                    userId = "u10",
                    rating = 5,
                    comment = "Picked up a lightweight Rynox mesh jacket during our Konkan ride—life saver in Goa heat!",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Rynox Air GT 4 Jacket",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_goa_2",
                    userId = "u89",
                    rating = 5,
                    comment = "Transparent inspection sheets on all their pre-owned scramblers.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Ducati Desert Sled Inspection",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 13. Maharashtra — KTM Flagship Showroom & Service Centre (Pune)
        GaragePlace(
            id = "ga_showroom_ktm_pune",
            name = "KTM & Husqvarna Pro Experience",
            type = GarageType.SHOWROOM,
            city = "Pune",
            state = "Maharashtra",
            address = "Mumbai-Pune Old Hwy, Wakdewadi, Pune",
            phone = "+91 20 6722 3900",
            brands = listOf("KTM", "Husqvarna"),
            services = listOf("New KTM & Svartpilen Sales", "Pro-XP Test Rides", "WP Suspension Service"),
            hours = "9:30 AM – 8:00 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 2,
            distanceKm = 9.2f,
            photoUrl = "rc://gar_pune",
            ownerUserId = null,
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Authorized KTM Pro-XP Showroom, Powerparts & WP Suspension Bay",
            websiteUrl = "https://www.ktm.com/en-in.html",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_ktm_1",
                    vehicleType = VehicleType.BIKE,
                    make = "KTM",
                    model = "390 Adventure R",
                    variant = "21-inch Spoke Rally",
                    year = 2026,
                    isUsed = false,
                    priceInr = 418000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Test Ride Ready",
                    specsSummary = "399cc LC4c • 46 PS • 230mm WP Apex Travel • Cruise Control",
                    highlights = "Includes Pro-XP weekend trail training voucher",
                    photos = listOf("rc://veh_rc390")
                ),
                ShowroomVehicleUnit(
                    id = "su_ktm_2",
                    vehicleType = VehicleType.BIKE,
                    make = "KTM",
                    model = "RC 390 GP Edition",
                    variant = "Factory Racing Orange",
                    year = 2025,
                    isUsed = false,
                    priceInr = 374000,
                    testRideAvailable = true,
                    availabilityLabel = "Ready Delivery",
                    specsSummary = "373cc Single • Quickshifter+ • Cornering MTC • Supermoto ABS",
                    highlights = "Zero processing fee on quick finance",
                    photos = listOf("rc://veh_rc390")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_ktm_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.ERGONOMICS_CONTROLS.label,
                    subCategory = "Rearsets & Levers",
                    brand = "KTM Powerparts",
                    productName = "Factory CNC Adjustable Rearset Kit",
                    priceInr = 29500,
                    mrpInr = 31500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("KTM"),
                    specsSummary = "6061-T6 billet CNC with reverse GP shift compatibility",
                    photos = listOf("rc://acc_rearsets")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_ktm_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "WP Apex Fork Rebuild & Valve Check",
                    description = "WP factory fork oil, SKF dust seals & shim clearance audit for 390/250 models.",
                    priceFromInr = 3500,
                    priceToInr = 6200,
                    estimatedDuration = "4 hrs",
                    warrantyNote = "OEM Powerparts seal guarantee",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_ktm_1",
                    userId = "u3",
                    rating = 5,
                    comment = "Picked up Powerparts CNC rearsets and got my RC 390 prepped cleanly for track sessions.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "KTM Powerparts CNC Rearsets",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_ktm_2",
                    userId = "u41",
                    rating = 4,
                    comment = "Loved the 390 Adventure R test ride loop with zero dealership rush.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "390 Adventure R Test Ride",
                    isVerifiedCustomer = false
                )
            )
        ),

        // 14. Maharashtra — Ducati Flagship Showroom & Service Centre (Mumbai)
        GaragePlace(
            id = "ga_showroom_ducati_bom",
            name = "Ducati Infinity Motors Santacruz",
            type = GarageType.SHOWROOM,
            city = "Mumbai",
            state = "Maharashtra",
            address = "Linking Rd, Santacruz West, Mumbai",
            phone = "+91 22 6128 0803",
            brands = listOf("Ducati", "Termignoni", "Rizoma"),
            services = listOf("Ducati New Sales", "Ducati Approved Used", "Desmo Valve Service", "Termignoni Fitment"),
            hours = "10:00 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 29.0f,
            photoUrl = "rc://gar_mumbai",
            ownerUserId = "u10",
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Official Ducati Mumbai Showroom, Termignoni Counter & Desmo Lab",
            websiteUrl = "https://www.ducati.com/in/en/home",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_duc_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Ducati",
                    model = "Multistrada V4 S",
                    variant = "Ducati Red Radar",
                    year = 2026,
                    isUsed = false,
                    priceInr = 2890000,
                    testRideAvailable = true,
                    availabilityLabel = "Demo Test Ride Ready",
                    specsSummary = "1158cc V4 Granturismo • 170 hp • Skyhook Suspension • Blind Spot Radar",
                    highlights = "4-year Ducati Ever Red warranty option",
                    photos = listOf("rc://veh_tiger900")
                ),
                ShowroomVehicleUnit(
                    id = "su_duc_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Ducati",
                    model = "Scrambler Icon Next-Gen",
                    variant = "62 Yellow",
                    year = 2026,
                    isUsed = false,
                    priceInr = 1145000,
                    testRideAvailable = true,
                    availabilityLabel = "In Stock • Ready Delivery",
                    specsSummary = "803cc L-Twin Desmo • Ride-by-Wire • Quickshifter Ready",
                    highlights = "Includes complimentary Termignoni remap voucher",
                    photos = listOf("rc://veh_scrambler")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_duc_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.EXHAUST_PERFORMANCE.label,
                    subCategory = "Slip-On Exhausts",
                    brand = "Termignoni",
                    productName = "Titanium Racing Slip-On + Up-Map (Scrambler 800)",
                    priceInr = 74000,
                    mrpInr = 78500,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Ducati"),
                    specsSummary = "Factory ECU fuel map key included, titanium sleeve",
                    photos = listOf("rc://acc_exhaust_ti")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_duc_1",
                    category = ServicePackageCategory.ENGINE_CLUTCH,
                    title = "Ducati Desmo Service & Belt Replacement",
                    description = "Timing belt swap, desmodromic valve clearance check & DDS diagnostic log.",
                    priceFromInr = 24000,
                    priceToInr = 42000,
                    estimatedDuration = "2 Days",
                    warrantyNote = "Global Ducati Service stamp",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_duc_1",
                    userId = "u10",
                    rating = 5,
                    comment = "Took delivery of my Scrambler Icon Next-Gen with Termignoni slip-on mapped on day one.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Scrambler Icon + Termignoni",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u3", "u8")
                ),
                GarageReview(
                    id = "grv_duc_2",
                    userId = "u47",
                    rating = 5,
                    comment = "Desmo belt service completed on schedule with clear itemized video inspection.",
                    date = "3w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Ducati Desmo Service",
                    isVerifiedCustomer = true
                )
            )
        ),

        // 15. Tamil Nadu — Kawasaki Showroom & Track Service (Chennai)
        GaragePlace(
            id = "ga_showroom_kawasaki_maa",
            name = "Kawasaki Chennai & Track Pitstop",
            type = GarageType.SHOWROOM,
            city = "Chennai",
            state = "Tamil Nadu",
            address = "Anna Salai, Guindy, Chennai",
            phone = "+91 44 4312 0400",
            brands = listOf("Kawasaki", "GBRacing", "HEL Performance"),
            services = listOf("New Kawasaki Sales", "MMRT Track Scrutineering Prep", "Inline-4 Service"),
            hours = "9:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.8f,
            reviewCount = 2,
            distanceKm = 21.0f,
            photoUrl = "rc://gar_chennai",
            ownerUserId = "u6",
            roles = listOf(PartnerRole.SHOWROOM, PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Authorized Kawasaki Showroom + MMRT Track Scrutineering & Inline-4 Lab",
            websiteUrl = "https://www.kawasaki-india.com",
            isOnlineStore = false,
            isVerifiedPartner = true,
            testRidesAvailable = true,
            financeAvailable = true,
            showroomUnits = listOf(
                ShowroomVehicleUnit(
                    id = "su_kaw_1",
                    vehicleType = VehicleType.BIKE,
                    make = "Kawasaki",
                    model = "Ninja ZX-4RR",
                    variant = "Lime Green KRT Edition",
                    year = 2026,
                    isUsed = false,
                    priceInr = 975000,
                    testRideAvailable = false,
                    availabilityLabel = "In Stock • Track Demo Paddock",
                    specsSummary = "399cc Inline-4 • 77 bhp @ 14,500 rpm • Showa BFRC-lite Shock",
                    highlights = "Complimentary MMRT track-day orientation slot",
                    photos = listOf("rc://veh_zx4r")
                ),
                ShowroomVehicleUnit(
                    id = "su_kaw_2",
                    vehicleType = VehicleType.BIKE,
                    make = "Kawasaki",
                    model = "Versys 650",
                    variant = "Metallic Matte Graphenesteel",
                    year = 2026,
                    isUsed = false,
                    priceInr = 845000,
                    testRideAvailable = true,
                    availabilityLabel = "Test Ride Ready",
                    specsSummary = "649cc Parallel Twin • 21L Fuel Tank • KTRC Traction Control",
                    highlights = "Tourer luggage pack upgrade available",
                    photos = listOf("rc://veh_tiger900")
                )
            ),
            products = listOf(
                PartnerProductItem(
                    id = "pp_kaw_1",
                    domain = ProductDomain.VEHICLE_ACCESSORY,
                    categoryName = AccessoryCategory.PROTECTION_ARMOR.label,
                    subCategory = "Engine Case Covers",
                    brand = "GBRacing",
                    productName = "FIM Secondary Engine Cover Set (ZX-4RR / ZX-6R)",
                    priceInr = 19600,
                    mrpInr = 21000,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Kawasaki"),
                    specsSummary = "60% long-glass-fibered nylon, bolt-on FMSCI/FIM track compliant",
                    photos = listOf("rc://acc_crash_bars")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_kaw_1",
                    category = ServicePackageCategory.SUSPENSION_BRAKES,
                    title = "MMRT Track-Day Scrutineering & Brake Bleed",
                    description = "Distilled water coolant swap, safety wire lock, Motul RBF 660 bleed & tech check.",
                    priceFromInr = 3200,
                    priceToInr = 5400,
                    estimatedDuration = "3 hrs",
                    warrantyNote = "Circuit scrutineering ready",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_kaw_1",
                    userId = "u6",
                    rating = 5,
                    comment = "Delivered my ZX-4RR with GBRacing covers pre-fitted before my first MMRT outing.",
                    date = "1w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Ninja ZX-4RR + GBRacing Covers",
                    isVerifiedCustomer = true,
                    helpfulVoterIds = listOf("u3", "u9")
                ),
                GarageReview(
                    id = "grv_kaw_2",
                    userId = "u78",
                    rating = 4,
                    comment = "Very responsive Versys 650 test ride and clear breakdown of EMI terms.",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 4,
                        RatingDimension.TIMELINESS_SUPPORT to 4
                    ),
                    purchasedOrServicedTag = "Versys 650 Test Ride",
                    isVerifiedCustomer = false
                )
            )
        ),

        // 16. Karnataka — Heritage Workshop & Touring Store (Mysuru)
        GaragePlace(
            id = "ga_svc_mysuru_heritage",
            name = "Mysuru Heritage Motors & Pitstop",
            type = GarageType.SERVICE_CENTER,
            city = "Mysuru",
            state = "Karnataka",
            address = "Kalidasa Rd, Vijayanagar 1st Stage, Mysuru",
            phone = "+91 821 251 4433",
            brands = listOf("Royal Enfield", "Honda", "Yezdi", "Motul"),
            services = listOf("Highway Pitstop Check", "Classic Carb Tuning", "Chain & Sprocket Swap", "Tyre Plugging"),
            hours = "8:30 AM – 7:30 PM",
            isOpenNow = true,
            rating = 4.9f,
            reviewCount = 2,
            distanceKm = 138.0f,
            photoUrl = "rc://gar_highlander",
            ownerUserId = "u95",
            roles = listOf(PartnerRole.MECHANIC, PartnerRole.STORE),
            tagline = "Gateway to Coorg, Bandipur & Ooty • Touring Pitstop & Classic Workshop",
            websiteUrl = "https://www.mysuruheritage.in",
            isOnlineStore = false,
            isVerifiedPartner = true,
            products = listOf(
                PartnerProductItem(
                    id = "pp_mys_1",
                    domain = ProductDomain.FLUIDS_CARE,
                    categoryName = "Chain & Drive Care",
                    subCategory = "Lubricants & Cleaners",
                    brand = "Motul",
                    productName = "Touring Highway Chain Lube + Travel Brush",
                    priceInr = 650,
                    mrpInr = 720,
                    stockStatus = StockStatus.IN_STOCK,
                    compatibleVehicleTypes = listOf(VehicleType.BIKE),
                    compatibleMakes = listOf("Royal Enfield", "Honda", "Triumph", "KTM"),
                    specsSummary = "Pocket 150ml off-road/highway paste + travel applicator brush",
                    photos = listOf("rc://prod_fluids_care")
                )
            ),
            serviceMenu = listOf(
                PartnerServiceItem(
                    id = "ps_mys_1",
                    category = ServicePackageCategory.PERIODIC,
                    title = "Express Ooty / Coorg Pitstop Inspection",
                    description = "Chain tension & lube, brake pad check, tyre PSI & emergency bolt torque in 30 min.",
                    priceFromInr = 450,
                    priceToInr = 850,
                    estimatedDuration = "30 mins",
                    warrantyNote = "Priority stop for touring riders",
                    supportedTypes = listOf(VehicleType.BIKE)
                )
            ),
            reviews = listOf(
                GarageReview(
                    id = "grv_mys_1",
                    userId = "u1",
                    rating = 5,
                    comment = "Stopped at 8:45 AM en route to Coorg for a chain tension fix—back on the road in 20 mins!",
                    date = "2w ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Express Ooty / Coorg Pitstop",
                    isVerifiedCustomer = true
                ),
                GarageReview(
                    id = "grv_mys_2",
                    userId = "u95",
                    rating = 5,
                    comment = "Dialed in my Interceptor 650 twin throttle bodies smoothly.",
                    date = "1m ago",
                    subRatings = mapOf(
                        RatingDimension.QUALITY_WORKMANSHIP to 5,
                        RatingDimension.PRICING_TRANSPARENCY to 5,
                        RatingDimension.TIMELINESS_SUPPORT to 5
                    ),
                    purchasedOrServicedTag = "Classic Carb & Throttle Tuning",
                    isVerifiedCustomer = true
                )
            )
        )
    )

    val extraPartnerInquiries: List<PartnerInquiry> = listOf(
        PartnerInquiry(
            id = "inq_4",
            partnerId = "ga_store_highnote_del",
            partnerName = "HighNote Performance Delhi",
            riderId = "u8",
            vehicleId = "v10",
            inquiryType = "Parts Quote",
            selectedItems = listOf("Sena 50S Harman Kardon Single Kit"),
            preferredDate = "Fri, 20 Nov 2026",
            notes = "Need speaker pocket installation on Shoei GT-Air 3.",
            status = "Confirmed",
            createdAt = "5h ago"
        ),
        PartnerInquiry(
            id = "inq_5",
            partnerId = "ga_tyre_cochin",
            partnerName = "Cochin Tyre & Moto Hub",
            riderId = "u7",
            vehicleId = "v9",
            inquiryType = "Service Estimate",
            selectedItems = listOf("Touchless ADV Tyre Mount + Tubeless Conversion", "Michelin Anakee Adventure 110/80 R19 + 160/60 R17 Pair"),
            preferredDate = "Sat, 21 Nov 2026",
            notes = "Dropping in at 9:15 AM before Munnar monsoon loop.",
            status = "Sent",
            createdAt = "2h ago"
        ),
        PartnerInquiry(
            id = "inq_6",
            partnerId = "ga_showroom_ducati_bom",
            partnerName = "Ducati Infinity Motors Santacruz",
            riderId = "u10",
            vehicleId = "v11",
            inquiryType = "Test Ride Request",
            selectedItems = listOf("Ducati Multistrada V4 S (Ducati Red Radar)"),
            preferredDate = "Sun, 22 Nov 2026",
            notes = "Interested in upgrading from Scrambler Icon for longer highway tours.",
            status = "Responded",
            createdAt = "1d ago"
        ),
        PartnerInquiry(
            id = "inq_7",
            partnerId = "ga_svc_rajputana_jpr",
            partnerName = "Rajputana Desert Gravel & Rally Works",
            riderId = "u12",
            inquiryType = "Service Estimate",
            selectedItems = listOf("XPulse Rally Kit & Desert Air Filter Prep", "XPulse 200 4V Rally 5mm Aluminum Skid Plate"),
            preferredDate = "Thu, 26 Nov 2026",
            notes = "Prepping 3 bikes ahead of Sambhar campout.",
            status = "Confirmed",
            createdAt = "6h ago"
        ),
        PartnerInquiry(
            id = "inq_8",
            partnerId = "ga_showroom_ktm_pune",
            partnerName = "KTM & Husqvarna Pro Experience",
            riderId = "u3",
            vehicleId = "v5",
            inquiryType = "Test Ride Request",
            selectedItems = listOf("KTM 390 Adventure R (21-inch Spoke Rally)"),
            preferredDate = "Sat, 28 Nov 2026",
            notes = "Comparing 390 Adventure R trail ergonomics.",
            status = "Sent",
            createdAt = "30m ago"
        )
    )
}
