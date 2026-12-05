package com.example.data

/**
 * Authoritative Riding Gear Brand & Product Catalog across 10 riding gear taxonomy categories.
 * Every product carries structured primary/secondary specs, typical India MRP (INR), highlights,
 * and recommended feature tags — persisted to Firestore `/catalogs/gear_taxonomy` and shared
 * identically by RideCircle and RideCircle Admin.
 */
object GearBrandProductCatalog {

    const val CATALOG_REVISION = 3

    /**
     * Superseded legacy model aliases from earlier catalog revisions (Rev 1–2) that are pruned
     * automatically during Firestore taxonomy upgrades so no duplicate brand/model entries remain.
     */
    val legacySupersededModelsByCategory: Map<String, Map<String, Set<String>>> = mapOf(
        "JACKET" to mapOf(
            "rynox" to setOf("tornado pro 4", "stealth evo 3", "air gt 4", "storm evo 3", "cypher gt")
        ),
        "RIDING_PANTS" to mapOf(
            "rynox" to setOf("stealth evo 3 pants", "adventurer pants", "downtown pro jeans")
        ),
        "GLOVES" to mapOf(
            "rynox" to setOf("air gt gloves", "helium gt 2", "advento pro", "dry ice waterproof")
        ),
        "LUGGAGE" to mapOf(
            "rynox" to setOf(
                "expedition trail bag 2 (50l)",
                "navigator tank bag 15l",
                "optimus 3 tank bag 21l",
                "nomad saddlebags 64l"
            )
        ),
        "RAIN_BASE_LAYER" to mapOf(
            "rynox" to setOf(
                "h2go pro 3 rain jacket & pant",
                "vapour pro base layer top",
                "vapour pro base layer pant",
                "thermal pro winter liner",
                "vapour balaclava"
            )
        )
    )

    private fun p(
        brand: String,
        model: String,
        spec1: String,
        spec2: String,
        priceInr: Int,
        highlights: String,
        tags: List<String> = emptyList()
    ) = GearProductDetail(
        brand = brand,
        model = model,
        spec1 = spec1,
        spec2 = spec2,
        priceInr = priceInr,
        highlights = highlights,
        featureTags = tags
    )

    // 1. HELMETS (17 Top Brands, 51 Products)
    val helmetProducts: List<GearProductDetail> = listOf(
        p("AGV", "K6 S", "ECE 22.06", "Full-Face Street", 54999, "Carbon-aramid shell, 1255g ultralight, 190° visor, Pinlock 120, Double D-Ring", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads", "Intercom Ready")),
        p("AGV", "K1 S", "ECE 22.06", "Full-Face Street", 24999, "High-resistance thermoplastic shell, aero spoiler, 5 front vents, Double D-Ring", listOf("Pinlock 70/120", "Double D-Ring", "Intercom Ready")),
        p("AGV", "AX9 Adventure", "ECE 22.05", "ADV / Dual-Sport Peak", 48999, "Carbon-aramid-fiberglass shell, 4-way peak/visor configs, wide goggles port", listOf("Pinlock 70/120", "Double D-Ring", "Intercom Ready")),
        p("AGV", "Pista GP RR", "FIM Racing", "Track Carbon", 139999, "100% 3K carbon shell, 5mm optic class-1 visor, hydration tube, titanium D-ring", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Shoei", "NXR2 / RF-1400", "Snell M2020R", "Full-Face Street", 62999, "AIM+ 6-ply composite matrix, CWR-F2 silent visor, EQRS cheek pads", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads", "Intercom Ready")),
        p("Shoei", "GT-Air 3", "ECE 22.06", "Full-Face Street", 74999, "AIM shell, QSV-2 drop-down sun visor, SRL-3 integrated comms port, ratchet strap", listOf("Pinlock 70/120", "Internal Sun Visor", "Emergency Cheek Pads", "Intercom Ready")),
        p("Shoei", "Hornet X2", "Snell M2020R", "ADV / Dual-Sport Peak", 68999, "AIM+ ADV shell, V-460 aero peak, CNS-2 Pinlock shield, low buffeting at highway speed", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Shoei", "X-Fifteen", "FIM Racing", "Track Carbon", 92999, "Aero MotoGP shell, cheek pad cooling channels, dual-lock race shield", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Arai", "Tour-X5", "ECE 22.06", "ADV / Dual-Sport Peak", 84999, "PB-CLC2 hand-laid shell, VAS-A quick-change visor/peak, facial contour system", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads", "Intercom Ready")),
        p("Arai", "RX-7V Evo", "FIM Racing", "Track Carbon", 89999, "PB-SNC2 super fiber shell, VAS-V shield system, 3-position chin spoiler", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Arai", "Quantic", "ECE 22.06", "Full-Face Street", 69999, "e-Complex laminate shell, 3D logo front duct, rear exhaust spoiler, 5mm peel-away pads", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads", "Intercom Ready")),
        p("HJC", "RPHA 12", "ECE 22.06", "Full-Face Street", 49999, "PIM Evo carbon-aramid shell, HJ-42 curved visor, ultralight sport-touring fit", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("HJC", "RPHA 71", "ECE 22.06", "Full-Face Street", 52999, "PIM Evo shell, 3-step internal sun visor, Smart HJC 21B/50B intercom ready", listOf("Pinlock 70/120", "Internal Sun Visor", "Emergency Cheek Pads", "Intercom Ready")),
        p("HJC", "i71", "ECE 22.06", "Full-Face Street", 22999, "Advanced polycarbonate shell, HJ-38 Pinlock visor, extended sun shield", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("HJC", "C10", "ECE 22.06", "Full-Face Street", 11999, "Lightweight polycarbonate, ACS channeling ventilation, wide 10mm expanded view", listOf("Pinlock 70/120", "Intercom Ready")),
        p("LS2", "Explorer Carbon", "ECE 22.06", "ADV / Dual-Sport Peak", 38999, "Wide-weave 6K carbon ADV shell, drop-down sun visor, Pinlock Max Vision, 1380g", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Emergency Cheek Pads")),
        p("LS2", "FF800 Storm II", "ECE 22.06", "Full-Face Street", 11500, "KPA kinetic polymer alloy shell, internal sun visor, Pinlock 70 included", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("LS2", "Pioneer Evo", "ECE 22.05", "ADV / Dual-Sport Peak", 10500, "KPA dual-sport shell, twin shield system, removable peak, emergency release", listOf("Internal Sun Visor", "Emergency Cheek Pads", "Intercom Ready")),
        p("LS2", "FF805 Thunder Carbon", "FIM Racing", "Track Carbon", 52999, "100% carbon race shell, tear-off ready race visor, magnetic cheek pads, 1280g", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("MT Helmets", "Thunder 4 SV", "ECE 22.06", "Full-Face Street", 12950, "HIRP shell, MT-QVSS quick-swap visor, internal sun visor, micrometric metal buckle", listOf("Pinlock 70/120", "Internal Sun Visor", "Emergency Cheek Pads", "Intercom Ready")),
        p("MT Helmets", "Revenge 2 S", "ECE 22.06", "Full-Face Street", 10950, "SHARP 5-star aero HIRP shell, race spoiler, optical polycarbonate visor", listOf("Pinlock 70/120", "Intercom Ready")),
        p("MT Helmets", "Hummer B", "ECE 22.05", "Full-Face Street", 5650, "Budget ECE+DOT full-face, multi-density EPS, removable washable liner", listOf("Intercom Ready")),
        p("MT Helmets", "Targo S", "ECE 22.06", "Full-Face Street", 7450, "Updated ECE 22.06 HIRP shell, FogOff/Pinlock ready visor, UCS speaker pockets", listOf("Pinlock 70/120", "Intercom Ready")),
        p("SMK", "Titan Carbon", "ECE 22.06", "Full-Face Street", 18500, "Carbon composite shell, internal sun visor, Pinlock 70, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Emergency Cheek Pads")),
        p("SMK", "Typhoon", "ECE 22.06", "Full-Face Street", 5450, "EIRT thermoplastic shell, dual visor, Pinlock 70 ready, wind protector", listOf("Pinlock 70/120", "Internal Sun Visor")),
        p("SMK", "Allterra", "ECE 22.06", "MX Dirt", 7850, "Off-road MX shell, adjustable peak, wide goggle opening, washable moisture-wicking liner", listOf("Double D-Ring")),
        p("SMK", "Stellar", "ECE 22.06", "Full-Face Street", 4350, "Value ECE 22.06+ISI street helmet, extra-wide visor, chin & top vents", listOf("Pinlock 70/120")),
        p("Axor", "Apex Venomous", "ECE 22.06", "Full-Face Street", 4994, "ECE 22.06 + DOT + ISI, internal sun visor, Pinlock 30 included, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Intercom Ready")),
        p("Axor", "X-Cross Dual Sport", "ECE 22.06", "ADV / Dual-Sport Peak", 6994, "ADV peak + full visor + sun visor, Double D-Ring, wide touring airflow", listOf("Internal Sun Visor", "Double D-Ring", "Intercom Ready")),
        p("Axor", "Street DC", "ECE 22.06", "Full-Face Street", 5994, "Sport-touring ABS shell, rear aero spoiler, Pinlock ready, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring")),
        p("Scorpion", "EXO-R1 Evo Carbon Air", "ECE 22.06", "Track Carbon", 47999, "Ultra TCT Carbon shell, AirFit inflatable cheek pads, Pinlock MaxVision", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Scorpion", "EXO-1400 Evo II Air", "ECE 22.06", "Full-Face Street", 34999, "TCT composite shell, AirFit pump cheek pads, SpeedView sun visor", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Emergency Cheek Pads")),
        p("Scorpion", "ADX-2", "ECE 22.06", "Modular Flip-Up", 26999, "P/J dual-homologated ADV flip-up, removable peak, internal sun visor", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("Bell", "Race Star Flex DLX", "Snell M2020R", "Track Carbon", 74999, "3K carbon shell, 3-layer Flex impact liner, ProTint photochromic visor", listOf("Double D-Ring", "Emergency Cheek Pads")),
        p("Bell", "MX-9 Adventure MIPS", "ECE 22.06", "ADV / Dual-Sport Peak", 24999, "MIPS rotational impact protection, NutraFog II visor, removable Flying Bridge peak", listOf("Double D-Ring")),
        p("Bell", "Qualifier DLX MIPS", "ECE 22.05", "Full-Face Street", 22999, "MIPS liner, Transitions photochromic shield, integrated speaker pockets", listOf("Double D-Ring", "Intercom Ready")),
        p("Airoh", "Commander 2", "ECE 22.06", "ADV / Dual-Sport Peak", 42999, "Composite carbon ADV shell, ASN sliding net, Pinlock 120 XLT, 3 configurations", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Emergency Cheek Pads")),
        p("Airoh", "Aviator 3", "ECE 22.06", "MX Dirt", 59999, "HPC Carbon MX shell, AMS2 Plus rotational protection, magnetic cheek pads, 1330g", listOf("Double D-Ring", "Emergency Cheek Pads")),
        p("KYT", "TT-Course", "ECE 22.05", "Full-Face Street", 7950, "ADT-Advanced wind-tunnel shell, MotoGP aero lines, glasses-friendly liner", listOf("Pinlock 70/120", "Intercom Ready")),
        p("KYT", "R2R Pro", "ECE 22.06", "Full-Face Street", 14500, "Sport-touring shell, internal sun visor, Pinlock 70 included, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Intercom Ready")),
        p("KYT", "NZ-Race Carbon", "FIM Racing", "Track Carbon", 36999, "Tri-fiber/Carbon composite MotoGP shell, 1350g, wide Class-1 optic visor", listOf("Pinlock 70/120", "Double D-Ring", "Emergency Cheek Pads")),
        p("Korda", "Tourance", "ECE 22.06", "ADV / Dual-Sport Peak", 6999, "Indian touring ADV helmet, internal sun visor, Pinlock ready, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Intercom Ready")),
        p("Korda", "Shockwave", "ECE 22.06", "Full-Face Street", 4950, "ECE 22.06 + ISI full-face, multi-port vents, acoustic neck roll", listOf("Pinlock 70/120", "Intercom Ready")),
        p("Schuberth", "C5", "ECE 22.06", "Modular Flip-Up", 69999, "Ultra-quiet 85 dB P/J modular, fiberglass-carbon shell, pre-wired SC2 mesh", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("Schuberth", "E2", "ECE 22.06", "ADV / Dual-Sport Peak", 76999, "Modular ADV flip-up with 3-position memory peak, DFP fiberglass shell, SC2 ready", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("Shark", "Spartan RS Carbon", "ECE 22.06", "Full-Face Street", 44999, "Multiaxial carbon shell, VZ300 Class-1 visor, internal sun visor, Double D-Ring", listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Intercom Ready")),
        p("Shark", "D-Skwal 3", "ECE 22.06", "Full-Face Street", 24999, "CFD aero shell, tool-free quick visor release, Pinlock 70 included, sun visor", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready")),
        p("Royal Enfield", "Escapade", "ECE 22.06", "ADV / Dual-Sport Peak", 7950, "Dual-sport peak helmet for Himalayan touring, internal sun visor, ISI + ECE", listOf("Internal Sun Visor", "Double D-Ring")),
        p("Royal Enfield", "NH44 Street", "DOT + ISI", "Full-Face Street", 4950, "Classic retro-modern shell, polycarbonate visor, washable anti-microbial liner", listOf("Intercom Ready")),
        p("BMW Motorrad", "GS Carbon Evo", "ECE 22.05", "ADV / Dual-Sport Peak", 64999, "100% carbon ADV shell with MIPS rotational safety, double-glazed anti-fog visor", listOf("Pinlock 70/120", "Double D-Ring", "Intercom Ready")),
        p("BMW Motorrad", "System 7 Carbon Evo", "ECE 22.06", "Modular Flip-Up", 78999, "Full carbon flip-up with MIPS, removable chin bar converts to jet helmet", listOf("Pinlock 70/120", "Internal Sun Visor", "Intercom Ready"))
    )

    // 2. RIDING JACKETS (16 Top Brands, 49 Products)
    val jacketProducts: List<GearProductDetail> = listOf(
        p("Rynox", "Stealth Evo 4 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 18900, "Flagship 4-season expedition touring jacket, top-tier CE Level 2 armour, SuperFabric/Cordura shell & modular rain/thermal liners", listOf("Rain Liner", "Thermal Liner", "Chest Protector", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Rynox", "Apex Evo Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 15750, "CE Class AA sport-touring ergonomic cut for high-speed highway riding, premium abrasion resistance & full CE L2 armour", listOf("Chest Protector", "Hi-Vis Reflectors")),
        p("Rynox", "Outlander Pro Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 13950, "CE Class AA rugged multi-terrain ADV touring shell, extensive expedition storage & modular weather layering", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Rynox", "Stealth Air Pro Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 13500, "Hot-weather touring mesh evolution of the Stealth series with full CE Level 2 impact protection & ergonomic fit", listOf("Chest Protector", "Hi-Vis Reflectors")),
        p("Rynox", "Tornado Pro 4 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 11950, "CE Class A all-around touring mesh + Cordura jacket with CE L2 armour & modular rain/thermal liner support", listOf("Rain Liner", "Thermal Liner", "Chest Protector", "Hi-Vis Reflectors")),
        p("Rynox", "Storm Evo 3 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "3-Layer Waterproof", 10750, "All-season touring shell with detachable waterproof & thermal liners and CE Level 2 impact armour", listOf("Rain Liner", "Thermal Liner", "Chest Protector", "Hi-Vis Reflectors")),
        p("Rynox", "Air GT 4 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 8950, "CE Class A high-ventilation summer touring mesh jacket (men's & women's fits) with Cordura impact zones", listOf("Hi-Vis Reflectors")),
        p("Rynox", "Helium GT 3 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5950, "Maximum-airflow lightweight summer riding jacket retaining core CE impact protection", listOf("Hi-Vis Reflectors")),
        p("Rynox", "Cypher GT 2 Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5450, "Lightweight daily city commuter & short-weekend mesh jacket with clean casual off-bike styling", listOf("Hi-Vis Reflectors")),
        p("Rynox", "Urban X Jacket", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 4950, "Stealthy, non-bulky urban commuter mesh jacket optimized for heavy city traffic and daily utility", listOf("Hi-Vis Reflectors")),
        p("Viaterra", "Miller Mesh", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 11999, "SAS-TEC CE Level 2 (S/E/B/Chest), 3D spacer mesh, Cordura 500D impact zones", listOf("Chest Protector", "Hi-Vis Reflectors")),
        p("Viaterra", "Spencer Urban", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 8999, "Minimalist city commuter cut, SAS-TEC CE L2 armour, heavy-duty YKK zippers", listOf("Hi-Vis Reflectors")),
        p("Viaterra", "Kruger Touring", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 16999, "Long-distance ADV touring jacket, SAS-TEC L2 full suite, modular rain & thermal layers", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Alpinestars", "T-GP Plus R v4 Airflow", "CE Level 1 + Back Foam", "High-Airflow Mesh", 24999, "450D poly-fabric + mesh panels, Nucleon Flex Plus armour, Tech-Air 5 compatible", listOf("Hi-Vis Reflectors")),
        p("Alpinestars", "Andes v3 Drystar", "CE Level 1 + Back Foam", "3-Layer Waterproof", 29999, "100% waterproof Drystar membrane, Direct Ventilation System, removable thermal liner", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("Alpinestars", "Bogota Pro Drystar", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 46999, "4-season ADV jacket, Liner-to-Drop Drystar system, Nucleon Flex Pro L2, Tech-Air ready", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Alpinestars", "GP Plus R v4 Leather", "CE Level 2 (Shoulder/Elbow/Back)", "Perforated Leather", 59999, "1.3mm race bovine leather, DFS external sliders, Nucleon Flex Plus, Tech-Air ready", listOf("Chest Protector")),
        p("Dainese", "Air Frame 3 Tex", "CE Level 1 + Back Foam", "High-Airflow Mesh", 27999, "QuickDry mesh fabric, removable windproof liner, Composite CE protectors", listOf("Rain Liner", "Hi-Vis Reflectors")),
        p("Dainese", "Hydraflux 2 Air D-Dry", "CE Level 1 + Back Foam", "All-Season Touring", 32999, "Omega mesh + removable waterproof D-Dry membrane, G1/G2 back protector pocket", listOf("Rain Liner", "Hi-Vis Reflectors")),
        p("Dainese", "Springbok 3L Absoluteshell", "CE Level 2 (Shoulder/Elbow/Back)", "3-Layer Waterproof", 64999, "3-layer ADV touring jacket, Pro-Armor Level 2, suede inserts, thermal + waterproof layers", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket")),
        p("Rev'It", "Eclipse 2", "CE Level 1 + Back Foam", "High-Airflow Mesh", 18999, "Full 600D polyester mesh airflow, Seesmart CE Level 1 armour, lightweight summer cut", listOf("Hi-Vis Reflectors")),
        p("Rev'It", "Airwave 4", "CE Level 1 + Back Foam", "High-Airflow Mesh", 25999, "CE Class AA PWR|Shell mesh, Seesmart L1 + Seesoft L2 back/chest ready", listOf("Chest Protector", "Hi-Vis Reflectors")),
        p("Rev'It", "Sand 4 H2O", "CE Level 2 (Shoulder/Elbow/Back)", "3-Layer Waterproof", 49999, "Iconic 3-layer ADV jacket, Seeflex CE L2, Hydratex 3L waterproof + thermal liner", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Klim", "Induction Pro", "D3O Level 2 Full", "High-Airflow Mesh", 52999, "Karbonite Mesh + 750D Cordura, full D3O CE Level 2 armour, CE Class AA hot-weather", listOf("Hi-Vis Reflectors")),
        p("Klim", "Baja S4", "D3O Level 2 Full", "High-Airflow Mesh", 58999, "Schoeller-Dynatec mesh ADV jacket, D3O L2, hydration pocket, Karbonite micromesh", listOf("Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Klim", "Badlands Pro", "D3O Level 2 Full", "3-Layer Waterproof", 118999, "3-layer Gore-Tex Pro laminate, SuperFabric ceramic slides, D3O Aero Pro L2 full suite", listOf("Rain Liner", "Chest Protector", "Hydration Bladder Pocket", "Hi-Vis Reflectors")),
        p("Royal Enfield", "Nirvik v2", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 16950, "500D Cordura + mesh, D3O CE L2 shoulder/elbow, winter & 10000mm rain liners", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("Royal Enfield", "Explorer v4", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 9950, "600D poly + mesh, Knox Flexiform/CE L2, detachable thermal & rain layer", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("Royal Enfield", "Windfarer v2", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 6950, "Summer street mesh jacket, CE L2 armour, clean classic silhouette", listOf("Hi-Vis Reflectors")),
        p("Solace", "Thrift v3", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5450, "600D Cordura + mesh, Powertector CE Level 2 S/E/B, entry touring value", listOf("Hi-Vis Reflectors")),
        p("Solace", "Rival Urban v3", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 7950, "SAS-TEC/Powertector CE L2, rain + thermal liners included, chest armour", listOf("Rain Liner", "Thermal Liner", "Chest Protector", "Hi-Vis Reflectors")),
        p("Solace", "Sabre Pro", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 12950, "ADV touring cut, Cordura 1000D reinforcements, CE L2 full + hydration pocket", listOf("Rain Liner", "Thermal Liner", "Hydration Bladder Pocket")),
        p("DSG", "Race Pro v2", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 7499, "Sport-cut mesh + 600D shell, CE L2 shoulder/elbow/back, external shoulder sliders", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("DSG", "Evo Pro Touring", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 9499, "All-season touring jacket with rain & winter liners, CE L2 armour", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("Scala", "Marvel v2", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5999, "CE Level 2 armour, high-flow mesh + thermal/rain liner option, reflective piping", listOf("Rain Liner", "Hi-Vis Reflectors")),
        p("Scala", "Trekker Touring", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 8499, "Long ADV touring silhouette, Cordura panels, CE L2 shoulder/elbow/back", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("BBG", "Xplorer v3", "CE Level 2 (Shoulder/Elbow/Back)", "All-Season Touring", 8950, "Biking Brotherhood touring jacket, CE L2 armour, waterproof + thermal liners", listOf("Rain Liner", "Thermal Liner", "Hi-Vis Reflectors")),
        p("BBG", "Mesh Street", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5650, "Budget summer mesh jacket with CE Level 2 protectors & rain liner", listOf("Rain Liner", "Hi-Vis Reflectors")),
        p("Cramster", "Breezer 4S", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 6450, "4-season mesh jacket with Knox/CE L2 armour, rain & thermal liners", listOf("Rain Liner", "Thermal Liner")),
        p("Cramster", "Eclipse Mesh", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 4950, "Lightweight city & weekend mesh jacket with CE L2 S/E/B", listOf("Hi-Vis Reflectors")),
        p("Knox", "Urbane Pro Mk3", "Knox Urbane AA/AAA", "High-Airflow Mesh", 28999, "CE Class AA armoured mesh shirt, Micro-Lock Compact L2, worn standalone or under shells", listOf("Chest Protector")),
        p("Knox", "Honister", "Knox Urbane AA/AAA", "High-Airflow Mesh", 39999, "CE Class AAA abrasion rating in a breathable mesh armoured shirt, Micro-Lock L2", listOf("Chest Protector")),
        p("Icon", "Contra 2", "D3O Level 2 Full", "High-Airflow Mesh", 24999, "Iron Weave mesh + textile, D3O impact protectors, removable insulated vest", listOf("Thermal Liner")),
        p("Icon", "Mesh AF", "D3O Level 2 Full", "High-Airflow Mesh", 19999, "Aggressive street fit, full Iron Weave mesh, D3O shoulder/elbow/back", listOf("Hi-Vis Reflectors")),
        p("Komine", "JK-146 Protect Half Mesh", "CE Level 1 + Back Foam", "High-Airflow Mesh", 13999, "Japanese fit half-mesh jacket, CE L1 armour + hard chest guard included", listOf("Chest Protector", "Hi-Vis Reflectors")),
        p("Komine", "JK-1143 Protect Mesh Parka", "CE Level 1 + Back Foam", "High-Airflow Mesh", 14999, "Casual hooded summer mesh parka with CE protectors & chest guard", listOf("Chest Protector")),
        p("Triumph", "Triple Mesh Jacket", "D3O Level 2 Full", "High-Airflow Mesh", 22999, "Official Triumph mesh touring jacket, D3O armour, air-mesh + Cordura panels", listOf("Hi-Vis Reflectors")),
        p("Triumph", "Malvern Leather", "D3O Level 2 Full", "Perforated Leather", 44999, "Classic waxed cowhide cafe-racer jacket with D3O shoulder/elbow/back", listOf("Thermal Liner")),
        p("Royal Enfield", "Streetwind v3", "CE Level 2 (Shoulder/Elbow/Back)", "High-Airflow Mesh", 5500, "90% ventilated mesh summer jacket with Ergo Pro Tech CE L2 armour", listOf("Hi-Vis Reflectors"))
    )

    // 3. RIDING PANTS & JEANS (12 Top Brands, 33 Products)
    val ridingPantsProducts: List<GearProductDetail> = listOf(
        p("Rynox", "Stealth Evo 4 Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 12550, "Flagship all-season touring pants with CE Level 2 knee & hip protection, SuperFabric/Cordura & modular liners", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Rynox", "Outlander Pro Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 11950, "CE Class AA heavy-duty adventure touring pants matching the Outlander Pro jacket", listOf("Waterproof Rain Liner", "Thermal Liner", "Stretch Accordion Panels", "Jacket Connection Zip")),
        p("Rynox", "Downtown Pro Motorcycle Jeans (D3O)", "CE Class AA • D3O Level 2", "Kevlar Riding Denim", 10950, "CE Class AA abrasion-resistant motorcycle riding jeans equipped with D3O impact protectors", listOf("Stretch Accordion Panels")),
        p("Rynox", "Storm Evo Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 9450, "Mid-tier all-season touring pants balancing abrasion safety, weather layering & highway ventilation", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Rynox", "Downtown Pro Motorcycle Jeans (Rheon)", "CE Class AA • Level 2 Knee/Hip", "Kevlar Riding Denim", 8950, "CE Class AA abrasion-resistant motorcycle riding jeans equipped with Rheon adaptive impact protectors", listOf("Stretch Accordion Panels")),
        p("Rynox", "Advento Pro Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 8650, "ADV touring textile pants with DWR water resistance, detachable winter liner & external rain pant pairing", listOf("Waterproof Rain Liner", "Thermal Liner", "Stretch Accordion Panels", "Jacket Connection Zip")),
        p("Rynox", "Airtex Riding Pants", "CE Class AA • Level 2 Knee/Hip", "High-Airflow Mesh", 6950, "Full-mesh hot-weather summer touring pants with CE Level 2 knee & hip armour and heat-resistant inner calf", listOf("Full-Length Side Zip", "Stretch Accordion Panels", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Viaterra", "Munro Riding Pants", "CE Class AA • Level 2 Knee/Hip", "High-Airflow Mesh", 9999, "SAS-TEC CE Level 2 knee & hip, Cordura 500D seat & knees, tailored Indian touring fit", listOf("Stretch Accordion Panels", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Viaterra", "Austin Riding Jeans", "CE Class AA • Level 2 Knee/Hip", "Kevlar Riding Denim", 8499, "Single-layer Cordura stretch denim, SAS-TEC L2 ghost knee/hip armour, casual fit", listOf("Stretch Accordion Panels")),
        p("Viaterra", "Kruger ADV Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 13999, "3-season ADV pants matching Kruger jacket, SAS-TEC L2, leather inner knee grip", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Alpinestars", "Andes v3 Drystar Pants", "CE Class A • Level 1 Knee", "3-Layer Waterproof", 24999, "Waterproof Drystar membrane, Nucleon Flex Plus knee, detachable thermal liner & bibs", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Alpinestars", "Bogota Pro Drystar Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 36999, "Liner-to-Drop Drystar ADV pants, Nucleon Flex Pro L2 knee, Bio-Flex hip, thigh vents", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Alpinestars", "Copper v3 Denim", "CE Class A • Level 1 Knee", "Kevlar Riding Denim", 19999, "Aramid-reinforced slim riding jeans, Nucleon Flex Plus knee protectors", listOf("Stretch Accordion Panels")),
        p("Dainese", "Drake 2 Super Air Tex", "CE Class A • Level 1 Knee", "High-Airflow Mesh", 24999, "Maximum summer mesh airflow pants, removable composite knee armour, calf zips", listOf("Full-Length Side Zip", "Jacket Connection Zip")),
        p("Dainese", "Springbok 3L Absoluteshell", "CE Class AA • Level 2 Knee/Hip", "3-Layer Waterproof", 49999, "3-layer ADV pants with Pro-Armor L2 knee, suede inner knee patches, waterproof shell", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Dainese", "Superior Protection Pants", "CE Class AAA • Aramid/Leather", "Kevlar Riding Denim", 29999, "Armalith single-layer AAA denim, Pro-Shape 2.0 knee & hip protectors", listOf("Stretch Accordion Panels")),
        p("Rev'It", "Airwave 4 Pants", "CE Class AA • Level 1 Knee/Hip", "High-Airflow Mesh", 22999, "PWR|Shell mesh summer overpants, Seesmart CE L1 knee & hip, full-length easy-entry zip", listOf("Full-Length Side Zip", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Rev'It", "Sand 4 H2O Pants", "CE Class AA • Level 2 Knee/Hip", "3-Layer Waterproof", 38999, "Seeflex CE L2 knee + Seesmart hip, detachable Hydratex 3L waterproof & thermal liners", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Rev'It", "Lombard 3 RF Jeans", "CE Class AA • Level 1 Knee/Hip", "Kevlar Riding Denim", 21999, "15 oz Cordura denim, Seesmart CE L1 knee & hip, triple-needle safety stitching", listOf("Stretch Accordion Panels")),
        p("Klim", "Marrakesh Pants", "CE Class AA • D3O Level 1/2", "High-Airflow Mesh", 39999, "1000D Karbonite micromesh stretch Cordura, D3O IP Ghost armour, ultra-breathable", listOf("Hi-Vis Reflectors")),
        p("Klim", "Dakar In-The-Boot Pants", "Off-Road / ADV Shell", "All-Season Touring", 27999, "840D Cordura knee/seat, goat leather inner knees, huge zippered thigh vents", listOf("Stretch Accordion Panels")),
        p("Klim", "Badlands Pro Pants", "CE Class AA • D3O Level 2", "3-Layer Waterproof", 79999, "3-layer Gore-Tex Pro laminate, SuperFabric knees, D3O Aero Pro L2 knee & hip", listOf("Waterproof Rain Liner", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Royal Enfield", "Nirvik Riding Pants", "CE Class AA • Level 2 Knee/Hip", "All-Season Touring", 11950, "500D Cordura + mesh, D3O CE L2 knee & hip, detachable waterproof & thermal liners", listOf("Waterproof Rain Liner", "Thermal Liner", "Jacket Connection Zip")),
        p("Royal Enfield", "Tso Kar Mesh Pants", "CE Class A • Level 2 Knee/Hip", "High-Airflow Mesh", 7950, "Ventilated touring pants, CE L2 knee/hip, accordion stretch & boot zips", listOf("Stretch Accordion Panels", "Jacket Connection Zip")),
        p("Solace", "Coolpro Mesh Pants v3", "CE Class AA • Level 2 Knee/Hip", "High-Airflow Mesh", 5950, "600D Cordura + heavy mesh, Powertector CE L2 knee & hip, adjustable waist", listOf("Full-Length Side Zip", "Jacket Connection Zip", "Hi-Vis Reflectors")),
        p("Solace", "Thrift Touring Pants", "CE Class A • Level 2 Knee/Hip", "All-Season Touring", 5450, "Value touring pants with CE L2 knee & hip and detachable rain liner", listOf("Waterproof Rain Liner", "Jacket Connection Zip")),
        p("Knox", "Shield Spectra Jeans", "CE Class AAA • Aramid/Leather", "Kevlar Riding Denim", 27999, "Single-layer ultra-high-molecular-weight Spectra fiber AAA jeans, Micro-Lock knee & hip", listOf("Stretch Accordion Panels")),
        p("Knox", "Urbane Pro Trousers", "CE Class AA • Level 2 Knee/Hip", "High-Airflow Mesh", 21999, "High-tenacity stretch mesh trousers with Micro-Lock L2 knee & hip", listOf("Stretch Accordion Panels")),
        p("Komine", "PK-746 Protect Adventure Mesh", "CE Class AA • Level 2 Knee/Hip", "High-Airflow Mesh", 14999, "Japanese ADV half-mesh pants, CE L2 knee armour, anti-slip seat patch", listOf("Stretch Accordion Panels", "Jacket Connection Zip")),
        p("Komine", "PK-718II SuperFit Kevlar Jeans", "CE Class AA • Level 2 Knee/Hip", "Kevlar Riding Denim", 12999, "Stretch Kevlar-lined slim denim with external-access CE L2 knee guards", listOf("Stretch Accordion Panels")),
        p("Bull-it", "Tactical Icon Slim Jeans", "CE Class AA • Level 2 Knee/Hip", "Kevlar Riding Denim", 15999, "Covec Oneskin single-layer AA denim, shower-resistant finish, CE L2 knee & hip", listOf("Stretch Accordion Panels")),
        p("Pando Moto", "Karl Devil 9 Jeans", "CE Class AA • Level 2 Knee/Hip", "Kevlar Riding Denim", 28999, "12 oz Cordura super-stretch denim, SAS-TEC TripleFlex knee & hip, ventilation zips", listOf("Stretch Accordion Panels")),
        p("Pando Moto", "Skin UH AAA Leggings", "CE Class AAA • Aramid/Leather", "Armoured Base Layer", 31999, "65% UHMWPE Balistex base leggings worn under any jeans, SAS-TEC knee & hip", listOf("Stretch Accordion Panels"))
    )

    // 4. RIDING GLOVES (14 Top Brands, 36 Products)
    val glovesProducts: List<GearProductDetail> = listOf(
        p("Alpinestars", "GP Pro R3", "Full Gauntlet Track", "Kangaroo Leather Palm", 24999, "DFS knuckle & cuff shields, aramid lining, finger bridge, bovine + goat + kangaroo leather", listOf("Pinky Bridge", "Perforated Leather")),
        p("Alpinestars", "SP-8 v3", "Full Gauntlet Track", "Full-Grain Goatskin + TPU", 11999, "SP dual-density knuckle, full-grain goat leather, touchscreen tip, pinky bridge", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Alpinestars", "SMX-1 Air v2", "Short Mesh Street", "Full-Grain Goatskin + TPU", 6999, "Perforated goatskin + 3D air mesh, carbon-look hard knuckle, summer city staple", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Alpinestars", "Corozal v2 Drystar", "ADV Mid-Cuff", "CE Level 1 KP", 9499, "Waterproof Drystar membrane, over-molded polymer knuckle, touring suede palm", listOf("Touchscreen Index Tip", "Waterproof Membrane")),
        p("Rynox", "Advento Pro Gloves", "Full Gauntlet Track", "Carbon Knuckle + Knox Scaphoid Slider", 4950, "Premium full-gauntlet ADV/touring gloves with FAST-R slider tech, high-grade leather & joint protection", listOf("Touchscreen Index Tip", "Visor Wiper Blade", "Pinky Bridge", "Perforated Leather")),
        p("Rynox", "Tornado Pro 5 Gloves (Carbon Edition)", "Full Gauntlet Track", "Carbon Knuckle + Knox Scaphoid Slider", 4750, "Flagship long-cuff carbon-armoured touring gloves with advanced scaphoid sliders & pre-curved highway fit", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Rynox", "Dry Ice Waterproof Gloves", "Winter Waterproof", "CE Level 1 KP", 4750, "Insulated waterproof cold-weather gloves engineered for winter & high-altitude Himalayan rides", listOf("Touchscreen Index Tip", "Visor Wiper Blade", "Waterproof Membrane")),
        p("Rynox", "Delta GT Gloves", "ADV Mid-Cuff", "Full-Grain Goatskin + TPU", 4350, "Full-grain leather semi-gauntlet with TPU moulded knuckles, FAST-R Cerros palm sliders & accordion flex", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Rynox", "Storm Evo 3 Gloves", "Winter Waterproof", "CE Level 1 KP", 3650, "All-weather waterproof & breathable touring gloves with reinforced knuckle and palm grip", listOf("Touchscreen Index Tip", "Visor Wiper Blade", "Waterproof Membrane")),
        p("Rynox", "Air GT 2 Gloves", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 3650, "High-airflow leather + heavy mesh summer touring & street gloves with robust knuckle protection", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Rynox", "Gravel Dualsport Gloves", "ADV Mid-Cuff", "Full-Grain Goatskin + TPU", 3450, "Flexible dual-sport dirt-to-tarmac adventure gloves with reinforced off-road protection & high-grip palm", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Rynox", "Striker GT Gloves", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 3150, "Carbon-fibre floating knuckle, TPU palm slider with HD foam, perforated leather + mesh & touch fingertips", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Rynox", "Ridge Pro Gloves", "MX Dirt", "CE Level 1 KP", 2499, "Ultra-light off-road/MX gloves with ImpactOn knuckle & carpus foam, perforated leather & silicone palm", listOf("Perforated Leather")),
        p("Rynox", "Urban X Gloves", "Short Mesh Street", "CE Level 1 KP", 2450, "Minimalist daily city commuter short-cuff gloves with active fit and urban protection", listOf("Touchscreen Index Tip")),
        p("Rynox", "Helium GT Gloves", "Short Mesh Street", "CE Level 1 KP", 2199, "Rynox's lightest short-cuff summer commuter mesh gloves with knuckle protection & TapFingertips", listOf("Touchscreen Index Tip")),
        p("Viaterra", "Grid Mk3", "Full Gauntlet Track", "Carbon Knuckle + Knox Scaphoid Slider", 5999, "Full gauntlet track/touring, Knox SPS + dual TPU cuff, goatskin, pinky bridge", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Viaterra", "Holeshot Pro", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 4299, "Perforated goatskin short-cuff, Knox SPS scaphoid slider, carbon knuckle, touchscreen", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Viaterra", "Shifter Air", "Short Mesh Street", "Full-Grain Goatskin + TPU", 2999, "Breathable 3D mesh + leather palm, TPU sliders, ideal Indian summer commuter", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Viaterra", "Tundra Waterproof", "Winter Waterproof", "CE Level 1 KP", 5499, "Sub-zero touring gloves, waterproof membrane + Thinsulate, built-in visor wiper", listOf("Touchscreen Index Tip", "Visor Wiper Blade", "Waterproof Membrane")),
        p("Dainese", "Full Metal 7", "Full Gauntlet Track", "Kangaroo Leather Palm", 44999, "Titanium Pro-Tek knuckles, Kevlar stitching, DCP pinky system, MotoGP spec", listOf("Pinky Bridge", "Perforated Leather")),
        p("Dainese", "Carbon 4 Short", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 14999, "Composite carbon knuckles, sheepskin palm, DCP little finger, smart touch", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Dainese", "Mig 3 Air", "Short Mesh Street", "Full-Grain Goatskin + TPU", 9999, "Vented mesh + Amica suede palm, TPU knuckle, lightweight street grip", listOf("Touchscreen Index Tip")),
        p("Rev'It", "Sand 4 Gloves", "ADV Mid-Cuff", "Full-Grain Goatskin + TPU", 10999, "High-flow ADV gloves, TPR injected knuckle & finger vents, goatskin palm", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Rev'It", "Dirt 4 Gloves", "MX Dirt", "Full-Grain Goatskin + TPU", 9999, "Dual-sport mesh + goatskin palm, TPR hard knuckle, Temperfoam palm slider", listOf("Touchscreen Index Tip")),
        p("Rev'It", "Jerez 4", "Full Gauntlet Track", "Kangaroo Leather Palm", 28999, "Kangaroo + Pittards goatskin, dual-comp TPU palm/knuckle, Harmony race fit", listOf("Pinky Bridge", "Perforated Leather")),
        p("Five", "RFX1 Evo", "Full Gauntlet Track", "Kangaroo Leather Palm", 24999, "AirGO Protec ventilated knuckle, full-grain cowhide + goat palm, Kevlar lining", listOf("Pinky Bridge", "Perforated Leather")),
        p("Five", "Stunt Evo 2", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 8999, "Iconic urban short glove, AirGO Protec knuckle, ErgoProtech palm slider, Touch Screen", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Five", "RS3 Evo", "Short Mesh Street", "CE Level 1 KP", 4499, "4-way Spandex + synthetic leather, ErgoProtech soft TPR knuckle & palm", listOf("Touchscreen Index Tip")),
        p("Knox", "Handroid Mk5", "Full Gauntlet Track", "Kangaroo Leather Palm", 28999, "Exoskeleton finger spines, BOA wrist closure, Knox SPS scaphoid system, kangaroo palm", listOf("Pinky Bridge", "Perforated Leather")),
        p("Knox", "Orsa Textile Mk3", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 9999, "BOA dial cuff, honeycombed knuckle, Knox Micro-Lock SPS palm slider, off-road/street", listOf("Touchscreen Index Tip")),
        p("Cramster", "Flux SP", "Short Mesh Street", "Full-Grain Goatskin + TPU", 2650, "Perforated goatskin + mesh, hard TPU knuckle & palm slider, touchscreen tip", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Cramster", "TRG-2 Gauntlet", "Full Gauntlet Track", "Carbon Knuckle + Knox Scaphoid Slider", 3850, "Full leather gauntlet with carbon knuckle, wrist strap & scaphoid padding", listOf("Perforated Leather")),
        p("Raida", "Airwave Mesh", "Short Mesh Street", "CE Level 1 KP", 1850, "Value city summer mesh gloves, TPR knuckle + suede palm, touchscreen finger", listOf("Touchscreen Index Tip")),
        p("Raida", "Drift Full Gauntlet", "Full Gauntlet Track", "Full-Grain Goatskin + TPU", 4250, "Full-grain leather gauntlet, TPU knuckle & cuff, pinky bridge", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Solace", "Furious CE v3", "Full Gauntlet Track", "Carbon Knuckle + Knox Scaphoid Slider", 4450, "CE L1 KP full gauntlet, Knox SPS palm sliders, goatskin leather", listOf("Touchscreen Index Tip", "Pinky Bridge", "Perforated Leather")),
        p("Solace", "Rival Mesh", "Short Mesh Street", "Full-Grain Goatskin + TPU", 2450, "Breathable summer mesh + leather palm with TPU knuckle", listOf("Touchscreen Index Tip")),
        p("DSG", "Revive Leather", "Short Mesh Street", "Full-Grain Goatskin + TPU", 3250, "Full leather short cuff with carbon-look TPU knuckle & palm slider", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Royal Enfield", "Stalwart Leather", "Short Mesh Street", "Full-Grain Goatskin + TPU", 3450, "Classic goatskin touring gloves, TPR knuckle, Knox palm slider, touchscreen", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Royal Enfield", "Rambler v3", "ADV Mid-Cuff", "CE Level 1 KP", 2950, "Mesh + leather dual-sport gloves with hard knuckle & suede palm", listOf("Touchscreen Index Tip")),
        p("Klim", "Baja S4 Gloves", "ADV Mid-Cuff", "Full-Grain Goatskin + TPU", 11999, "Hot-weather ADV glove, perforated leather, ceramic SuperFabric palm, TPU knuckle", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Klim", "Badlands Aero Pro Short", "ADV Mid-Cuff", "Carbon Knuckle + Knox Scaphoid Slider", 14999, "Vented goatskin + carbon fiber/polycarbonate knuckle, Poron XRD palm", listOf("Touchscreen Index Tip", "Perforated Leather")),
        p("Komine", "GK-242 Protect Mesh", "Short Mesh Street", "Carbon Knuckle + Knox Scaphoid Slider", 5999, "Japanese precision fit, carbon knuckle + palm slider, smart tip", listOf("Touchscreen Index Tip"))
    )

    // 5. RIDING BOOTS & SHOES (14 Top Brands, 36 Products)
    val bootsProducts: List<GearProductDetail> = listOf(
        p("Forma", "Adventure Dry High", "Tall ADV / Touring", "3-Buckle + Velcro", 27999, "Oiled full-grain leather, Drytex waterproof membrane, TPU shin & ankle, lug sole", listOf("Gore-Tex / Drytex Waterproof", "Steel Shank", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Forma", "Adventure Low", "Short Urban / Touring", "2-Buckle + Velcro", 21999, "Mid-height ADV waterproof boot, oiled leather, Drytex liner, high-grip sole", listOf("Gore-Tex / Drytex Waterproof", "Steel Shank", "Vibram Lug Sole")),
        p("Forma", "Terra Evo", "Tall ADV / Touring", "3-Buckle + Velcro", 31999, "FCS ankle hinge support, replaceable steel toe cap, Drytex waterproof, Enduro sole", listOf("Gore-Tex / Drytex Waterproof", "Steel Shank", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Forma", "Ice Pro Flow", "Track Sport", "Side Zip + Ratchet", 32999, "Perforated race boot, FCS anti-torsion frame, stainless steel toe slider", listOf("Replaceable Toe Slider", "TPU Shin Plate")),
        p("Alpinestars", "Tech 7 Enduro", "MX Enduro Hard-Shell", "4-Buckle + Velcro", 41999, "Biomechanical ankle pivot, dual-compound enduro lug sole, TPU shin & calf armor", listOf("Steel Shank", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Alpinestars", "Corozal Adventure Drystar", "Tall ADV / Touring", "2-Buckle + Velcro", 33999, "Oiled leather + Drystar waterproof, biomechanical flexi-blade ankle, touring lug sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Alpinestars", "SMX-6 v3", "Track Sport", "Side Zip + Ratchet", 29999, "Microfiber sport-track boot, TPU ankle brace, replaceable bi-injected toe slider", listOf("Replaceable Toe Slider", "TPU Shin Plate")),
        p("Alpinestars", "Faster-3 Rideknit", "Short Urban / Touring", "Lace + Ankle Strap", 18999, "Breathable knitted urban riding shoe, dual-density ankle discs, TPR heel counter", listOf("Replaceable Toe Slider")),
        p("TCX", "Infinity 3 Gore-Tex", "Tall ADV / Touring", "BOA Fit System", 36999, "Gore-Tex Performance Comfort, dial closure system, Groundtrax ADV lug sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("TCX", "Street 3 Waterproof", "Short Urban / Touring", "Lace + Ankle Strap", 16999, "Sneaker-styled T-Dry waterproof shoe, D3O ankle inserts, Zplate shank", listOf("Gore-Tex / Drytex Waterproof")),
        p("TCX", "RT-Race Pro Air", "Track Sport", "Side Zip + Ratchet", 44999, "Double Flex Control anti-torsion, magnesium toe/heel sliders, Michelin Burnout sole", listOf("Replaceable Toe Slider", "TPU Shin Plate")),
        p("Gaerne", "G-Midland Gore-Tex", "Tall ADV / Touring", "2-Buckle + Velcro", 34999, "Italian handmade full-grain leather, Gore-Tex waterproof, alloy buckles, lugged sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Gaerne", "SG-12 Enduro", "MX Enduro Hard-Shell", "4-Buckle + Velcro", 56999, "Dual-stage pivot system, memory cell interior foam, Goodyear welted enduro sole", listOf("Steel Shank", "TPU Shin Plate")),
        p("Gaerne", "G-Dakar Gore-Tex", "Tall ADV / Touring", "2-Buckle + Velcro", 39999, "Ankle pivot wrap system, Gore-Tex membrane, suede heat-guard inner leg", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Sidi", "Adventure 2 Gore-Tex", "Tall ADV / Touring", "2-Buckle + Velcro", 44999, "Flex-System hinged ankle, Gore-Tex waterproof, full-grain microfiber, replaceable buckles", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Sidi", "Rex Air", "Track Sport", "BOA Fit System", 49999, "Triple Techno-3 push dials, ankle support brace, perforated track ventilation", listOf("Replaceable Toe Slider", "TPU Shin Plate")),
        p("Sidi", "Crossfire 3 SRS", "MX Enduro Hard-Shell", "4-Buckle + Velcro", 58999, "Dovetail replaceable sole system, hyper-extension block, adjustable calf", listOf("Steel Shank", "TPU Shin Plate")),
        p("Dainese", "Torque 4 Out", "Track Sport", "Side Zip + Ratchet", 41999, "D-Axial articulated TPU anti-twist system, magnesium toe & heel sliders, Groundtrax sole", listOf("Replaceable Toe Slider", "TPU Shin Plate")),
        p("Dainese", "Seeker Gore-Tex", "Tall ADV / Touring", "2-Buckle + Velcro", 46999, "Quick-lacing + buckles, Gore-Tex membrane, asymmetric Groundtrax off-road sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Dainese", "Metractive Air", "Short Urban / Touring", "Lace + Ankle Strap", 22999, "Breathable knitted casual riding sneaker, Groundtrax sole, Ortholite footbed", listOf("Vibram Lug Sole")),
        p("Clan", "Scout Waterproof", "Short Urban / Touring", "Lace + Ankle Strap", 6499, "CE certified urban riding sneaker, D3O/TPU ankle protection, waterproof liner, oil-resistant sole", listOf("Gore-Tex / Drytex Waterproof")),
        p("Clan", "SNKR SE", "Short Urban / Touring", "Lace + Ankle Strap", 5499, "Everyday motorcycle sneaker with reinforced toe/heel box & ankle cups", listOf("Steel Shank")),
        p("Clan", "FR-1 Touring", "Short Urban / Touring", "Lace + Ankle Strap", 7999, "Mid-calf Indian touring boot, waterproof membrane, TPU gear shifter pad", listOf("Gore-Tex / Drytex Waterproof")),
        p("Royal Enfield", "E39 Mid-Ankle", "Short Urban / Touring", "Lace + Ankle Strap", 7500, "Full-grain leather touring boot, D3O ankle inserts, TPU toe/heel, high-grip sole", listOf("Steel Shank")),
        p("Royal Enfield", "Cabo WP", "Short Urban / Touring", "Lace + Ankle Strap", 6500, "Waterproof riding shoe with ankle protection and gear shift reinforcement", listOf("Gore-Tex / Drytex Waterproof")),
        p("Orazo", "Piccus Waterproof", "Tall ADV / Touring", "Side Zip + Ratchet", 4800, "Budget Indian tall touring boot, waterproof membrane, steel toe & shin guard", listOf("Gore-Tex / Drytex Waterproof", "Steel Shank", "TPU Shin Plate")),
        p("Orazo", "Ibis Mid-Height", "Short Urban / Touring", "Lace + Ankle Strap", 3800, "Value daily commuter & weekend touring boot with ankle support", listOf("Steel Shank")),
        p("Solace", "Rival Touring Boot", "Short Urban / Touring", "Side Zip + Ratchet", 7950, "CE certified touring boot, waterproof Hipora liner, TPU ankle & shin armor", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate")),
        p("Rev'It", "Expedition GTX", "Tall ADV / Touring", "BOA Fit System", 64999, "Dynamic Support Frame, BOA closure, Gore-Tex waterproof, Vibram Apex sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Rev'It", "Pioneer GTX", "Short Urban / Touring", "BOA Fit System", 36999, "Mid-height ADV boot, BOA dial, Gore-Tex membrane, Vibram Apex lug sole", listOf("Gore-Tex / Drytex Waterproof", "Vibram Lug Sole")),
        p("Klim", "Adventure GTX Boot", "Tall ADV / Touring", "BOA Fit System", 44999, "Gore-Tex waterproof, BOA fit + ankle buckle, Michelin lug sole, XRD impact foam", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Klim", "Ridgeline Boot", "Short Urban / Touring", "BOA Fit System", 25999, "Breathable hot-weather touring shoe, BOA lacing, Nestfit midsole", listOf("Vibram Lug Sole")),
        p("Falco", "Avantour 2", "Tall ADV / Touring", "2-Buckle + Velcro", 24999, "ESO-Motion 2 articulated ankle, High-Tex waterproof, D3O ankle cups, Vibram sole", listOf("Gore-Tex / Drytex Waterproof", "TPU Shin Plate", "Vibram Lug Sole")),
        p("Falco", "Lennox 2", "Short Urban / Touring", "Lace + Ankle Strap", 14999, "Air-Tech ventilated casual riding sneaker with D3O ankle protection", listOf("Steel Shank")),
        p("Stylmartin", "Rocket", "Short Urban / Touring", "Lace + Ankle Strap", 24999, "Vintage full-grain leather cafe-racer boot, waterproof lining, side zip + laces", listOf("Gore-Tex / Drytex Waterproof")),
        p("Stylmartin", "Impact Pro", "Tall ADV / Touring", "3-Buckle + Velcro", 29999, "Trials/ADV leather boot, water-repellent full-grain leather, anti-slip rubber sole", listOf("TPU Shin Plate", "Vibram Lug Sole"))
    )

    // 6. BODY ARMOUR & PROTECTORS (10 Top Brands, 24 Products)
    val armourProducts: List<GearProductDetail> = listOf(
        p("Leatt", "Dual Axis Knee & Shin Guard", "CE Level 1 / 2 Pivoting", "Knee & Shin Guards", 9999, "Anatomically pivoting dual-axis hinge, hard shell + 3DF ventilated impact foam", listOf("Articulated Hinge", "Breathable 3D Mesh", "Adjustable Straps")),
        p("Leatt", "Z-Frame Knee Brace (Pair)", "Medical-Grade Knee Brace", "Knee & Shin Guards", 34999, "Injected carbon composite chassis, hyper-extension limiters, ACL/meniscus protection", listOf("Articulated Hinge", "Hyper-Extension Stop", "Adjustable Straps")),
        p("Leatt", "3DF AirFit Evo Body Protector", "CE Level 2 Full Upper", "Armoured Base Shirt", 29999, "Soft ventilated 3DF AirFit foam chest/back/shoulder/elbow, BraceOn neck brace fit", listOf("CE Level 2 Back", "CE Level 2 Chest", "Breathable 3D Mesh")),
        p("Leatt", "GPX 5.5 Neck Brace", "CE Certified Neck Brace", "Neck Brace", 36999, "47% reduction in serious neck injury risk, CoreFlex rear strut, tool-free adjustment", listOf("Adjustable Straps")),
        p("Alpinestars", "Tech-Air 5 Airbag Vest", "Electronic Autonomous Airbag", "Airbag Vest", 69999, "6 gyro/accelerometer sensors, 20-40ms inflation, 30-hour battery, Bluetooth app", listOf("Autonomous Sensors", "Bluetooth App Sync", "CE Level 2 Back")),
        p("Alpinestars", "Bionic Action v2 Jacket", "CE Level 1 / 2 Upper", "Armoured Base Shirt", 18999, "Cell Technology ultra-light chest/back/shoulder/elbow shells, elastic kidney belt", listOf("Breathable 3D Mesh", "Adjustable Straps")),
        p("Alpinestars", "Bionic Plus Knee Protector", "CE Level 1 Knee", "Knee & Shin Guards", 5499, "Asymmetric ergonomic hard shell, dual-strap closure, vented thermoformed padding", listOf("Adjustable Straps")),
        p("Alpinestars", "Nucleon KR-2i Back Insert", "CE Level 2 Back", "Back & Chest Protector", 6499, "Viscoelastic memory foam CE Level 2 back insert compatible with most jackets", listOf("CE Level 2 Back", "Breathable 3D Mesh")),
        p("Dainese", "Smart Jacket Airbag", "Electronic Autonomous Airbag", "Airbag Vest", 64999, "MotoGP D-air algorithm, foldable ventilated vest worn over or under any jacket", listOf("Autonomous Sensors", "Breathable 3D Mesh")),
        p("Dainese", "Pro-Armor Back G1/G2", "CE Level 2 Back", "Back & Chest Protector", 7999, "43% perforated fractal carbon elastomer structure, longitudinal flex & stretch", listOf("CE Level 2 Back", "Breathable 3D Mesh")),
        p("Dainese", "Knee V E1 Guards", "CE Level 1 Knee", "Knee & Shin Guards", 6999, "Articulated hard polypropylene plates with perforated Crash Absorb foam", listOf("Articulated Hinge", "Adjustable Straps")),
        p("Knox", "Microlock Chest Protector", "CE Level 1 / 2 Chest", "Back & Chest Protector", 3499, "Smart viscoelastic Micro-Lock foam soft at rest, locks on impact, Velcro mount", listOf("CE Level 2 Chest", "Breathable 3D Mesh")),
        p("Knox", "Action Pro Armoured Shorts", "CE Level 1 Hip/Tailbone", "Armoured Shorts", 10999, "Sorona stretch shorts with Micro-Lock hip, thigh & coccyx pads for ADV/MX", listOf("Breathable 3D Mesh")),
        p("Rynox", "Quest Pro 2 Protective Base Layer – Upper", "CE Level 2 Full Upper", "Armoured Base Shirt", 10950, "Breathable armoured mesh protective base shirt worn standalone or under outer touring/off-road shells", listOf("CE Level 2 Back", "CE Level 2 Chest", "Breathable 3D Mesh")),
        p("Rynox", "Quest Pro 2 Protective Base Layer – Lower", "CE Level 2 Knee/Shin", "Armoured Shorts", 5950, "Armoured protective lower base tights/leggings engineered for off-road & adventure layering", listOf("Breathable 3D Mesh")),
        p("Rynox", "Bastion Bionic Knee Guards", "CE Level 2 Knee/Shin", "Knee & Shin Guards", 3950, "Dual-pivot hard-shell articulated external knee & shin guards with quick-release straps", listOf("Articulated Hinge", "Adjustable Straps")),
        p("Rynox", "Rheon L2 Type B Curved Protectors", "CE Level 2 Knee/Shin", "Back & Chest Protector", 2950, "CE Level 2 Type B Rheon adaptive impact protector inserts for shoulders, elbows, or knees", listOf("Breathable 3D Mesh")),
        p("Rynox", "K-Tech CE Level 2 Back Armour", "CE Level 2 Back", "Back & Chest Protector", 1950, "Upgrade CE Level 2 viscoelastic back armour insert compatible with Rynox & touring jackets", listOf("CE Level 2 Back")),
        p("Rynox", "K-Tech CE Level 2 Chest Pair", "CE Level 2 Chest", "Back & Chest Protector", 1450, "Split CE Level 2 vented chest protectors fitting Rynox Stealth/Tornado/Storm jackets", listOf("CE Level 2 Chest")),
        p("Forcefield", "Pro L2K Dynamic Back Protector", "CE Level 2 Back", "Back & Chest Protector", 16999, "Repeat Performance Technology multi-impact Nitrex Evo, Kevlar stitched, waist + shoulder straps", listOf("CE Level 2 Back", "Adjustable Straps")),
        p("Forcefield", "Pro Tube XV2 Knee", "CE Level 2 Knee", "Knee & Shin Guards", 9999, "Breathable BeCool compression sleeve with removable CE Level 2 Isolator 2 knee pad", listOf("Breathable 3D Mesh")),
        p("Fox Racing", "Titan Pro D3O Knee Guard", "CE Level 1 D3O Pivoting", "Knee & Shin Guards", 11999, "Variable axis hinge + D3O impact foam + Posi-Lock buckles for aggressive off-road", listOf("Articulated Hinge", "Adjustable Straps")),
        p("Fox Racing", "R3 Roost Deflector", "CE Level 1 Chest", "Back & Chest Protector", 10999, "Ventilated MX polycarbonate roost shield with adjustable shoulder & waist straps", listOf("Adjustable Straps")),
        p("Scoyco", "K12 Hinged Knee Guards", "Hard-Shell Pivoting", "Knee & Shin Guards", 2650, "Budget dual-axis hinged TPU knee & shin guard with quick-clip straps", listOf("Articulated Hinge", "Adjustable Straps")),
        p("Pod Active", "K4 2.0 Knee Brace (Pair)", "Medical-Grade Knee Brace", "Knee & Shin Guards", 59999, "Human Motion synthetic ligament hinge, Impact Modified composite frame, CE medical device", listOf("Articulated Hinge", "Hyper-Extension Stop", "Adjustable Straps")),
        p("EVS", "Axis Pro Knee Brace", "Medical-Grade Knee Brace", "Knee & Shin Guards", 49999, "Carbon fiber upper cuff + aluminum monocoque hinge, Tru-Motion 2.0 anatomical pivot", listOf("Articulated Hinge", "Hyper-Extension Stop")),
        p("EVS", "TP199 Knee Pad", "CE Level 1 Soft", "Knee & Shin Guards", 7999, "Reactive Memory Foam low-profile knee & upper shin sleeve developed with Travis Pastrana", listOf("Breathable 3D Mesh"))
    )

    // 7. TOURING LUGGAGE & BAGS (13 Top Brands, 34 Products)
    val luggageProducts: List<GearProductDetail> = listOf(
        p("Viaterra", "Claw Mini 48L", "Tailbag / Rackless", "Quick-Release Straps", 4499, "48L universal rackless tailbag, 100% waterproof inner dryliner, 3-point anchor straps", listOf("100% Waterproof Dryliner", "Rain Cover Included")),
        p("Viaterra", "Claw 72L", "Tailbag / Rackless", "Quick-Release Straps", 5499, "Expedition 72L tailbag for 10+ day Himalayan tours, roll-top dryliner, external bottle pockets", listOf("100% Waterproof Dryliner", "Rain Cover Included")),
        p("Viaterra", "Leh Saddlebags 60L", "Saddlebags Pair", "Quick-Release Straps", 5299, "60L pair contoured for upswept exhausts, heat-shield base, waterproof dryliners", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Viaterra", "Oxus Magnetic Tankbag 13L", "Magnetic / Strap Tank Bag", "Magnetic Tank Mount", 2999, "Rare-earth magnets for metal tanks, clear phone map pocket, rain cover included", listOf("Rain Cover Included")),
        p("Viaterra", "Pod 22L Tailpack", "Tailbag / Rackless", "Quick-Release Straps", 2499, "22L weekend dry-tailpack, 100% seam-sealed waterproof liner, modular stackable", listOf("100% Waterproof Dryliner")),
        p("Viaterra", "Drybag 40L", "Tailbag / Rackless", "Quick-Release Straps", 2699, "Heavy-duty RF-welded PVC waterproof duffle with air purge valve & ROK-compatible loops", listOf("100% Waterproof Dryliner")),
        p("Givi", "Trekker Outback 42L", "Aluminium Top Box", "Monokey Plate", 36999, "1.5mm natural/black aluminium monokey top case, fits 1 full-face helmet, Security Lock", listOf("Lockable Latches", "100% Waterproof Dryliner")),
        p("Givi", "Trekker Outback 37L Panniers", "Hard Panniers", "Monokey Plate", 74999, "Pair of rugged aluminium side cases with Hold-It-Active system & tie-down strap loops", listOf("Lockable Latches", "100% Waterproof Dryliner")),
        p("Givi", "ST611B Tanklock 6L", "Magnetic / Strap Tank Bag", "Tanklock Flange", 11999, "Thermoformed EVA hard-shell tanklock bag, quick flange release, waterproof zips", listOf("Rain Cover Included", "Lockable Latches")),
        p("Givi", "Canyon GRT709B 35L Soft Panniers", "Saddlebags Pair", "MOLLE Webbing", 48999, "IPX5 waterproof TPU soft panniers with quick-lock security plates & MOLLE loops", listOf("100% Waterproof Dryliner", "Lockable Latches")),
        p("SW-Motech", "PRO Engage Tank Bag 7–10L", "Magnetic / Strap Tank Bag", "Tanklock Flange", 19999, "Magnetic PRO tank-ring guide, 1680D ballistic nylon, MOLLE top attachment", listOf("Rain Cover Included")),
        p("SW-Motech", "SysBag WP L (40L)", "Saddlebags Pair", "MOLLE Webbing", 29999, "Welded TPU 100% waterproof ADV soft bag with EVA front armor & quick-lock plate", listOf("100% Waterproof Dryliner")),
        p("SW-Motech", "TRAX ADV Top Case 38L", "Aluminium Top Box", "Monokey Plate", 39999, "Robot-welded 1.5mm anodized aluminium top box, chamfered corners, stainless latches", listOf("Lockable Latches", "100% Waterproof Dryliner")),
        p("Kriega", "US-30 Drypack", "Tailbag / Rackless", "Quick-Release Straps", 16999, "Cordura 420D Lite, 100% waterproof roll-top liner, alloy G-hook subframe loops, 10-yr warranty", listOf("100% Waterproof Dryliner")),
        p("Kriega", "OS-32 Soft Pannier", "Saddlebags Pair", "MOLLE Webbing", 28999, "Hypalon + 1000D Cordura expedition pannier, aircraft alloy buckles, waterproof roll-top", listOf("100% Waterproof Dryliner")),
        p("Kriega", "Trail 18 Adventure Backpack", "Hydration Backpack", "Quick-Release Straps", 19999, "Quadloc-Lite harness removes shoulder strain, 11L waterproof roll-top + 7L hydration bay", listOf("100% Waterproof Dryliner", "Quick-Access Hydration")),
        p("Kriega", "R25 Backpack", "Hydration Backpack", "Quick-Release Straps", 18999, "25L daily/touring moto pack, Quadloc harness, CE back protector pocket", listOf("Quick-Access Hydration")),
        p("Rynox", "Navigator Tail Bag (50L WP)", "Tailbag / Rackless", "Quick-Release Straps", 7550, "Flagship tactical-grade 50L waterproof ADV tail bag with modular mounting straps", listOf("100% Waterproof Dryliner", "Rain Cover Included")),
        p("Rynox", "Expedition Saddlebags (Stormproof)", "Saddlebags Pair", "Quick-Release Straps", 6950, "Stormproof expedition touring saddlebags built for harsh monsoon & Himalayan trails", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Rynox", "Optimus Saddlebags (75L WP)", "Saddlebags Pair", "Quick-Release Straps", 5990, "High-capacity 75L waterproof touring saddlebags for extended overland expeditions", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Rynox", "Nomad Saddlebags", "Saddlebags Pair", "Quick-Release Straps", 5950, "Long-distance touring Cordura saddlebags with rigid shape retention & storm covers", listOf("Rain Cover Included", "Heat Shield Pad")),
        p("Rynox", "Drystack Saddlebags", "Saddlebags Pair", "Quick-Release Straps", 5450, "Roll-top stormproof off-road saddlebags with detachable internal drybags & muck covers", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Rynox", "Optimus Saddlebags (60L WP)", "Saddlebags Pair", "Quick-Release Straps", 4950, "60L stormproof/waterproof universal touring saddlebags with heat-resistant underside", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Rynox", "Pod Saddlebags (52L WP)", "Saddlebags Pair", "Quick-Release Straps", 4950, "52L heavy-duty adventure stormproof modular saddlebags for upswept exhausts", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Rynox", "Pod Maglock Tank Bag (8L)", "Magnetic / Strap Tank Bag", "Tanklock Flange", 4950, "Bike-specific quick-lock 8L tank bag for RE Himalayan, Dominar, BMW G310GS & KTM Adv", listOf("Rain Cover Included")),
        p("Rynox", "Navigator Tank Bag (15L WP)", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 4750, "15L waterproof tactical-grade adventure tank bag with clear map pocket & quick straps", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Stacker 30L WP+", "Tailbag / Rackless", "MOLLE Webbing", 4650, "30L modular waterproof+ stackable roll-top dry bag for tail racks or pannier tops", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Stacker Tank Bag (10L WP+)", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 4500, "10L waterproof+ modular tank bag pairing with the Stacker Tank Harness", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Expedition Trail Bag 2 (50L WP)", "Tailbag / Rackless", "Quick-Release Straps", 4450, "50L 100% seam-sealed stormproof TPU drybag with air release valve & heavy-duty G-hooks", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Stacker 20L WP+", "Tailbag / Rackless", "MOLLE Webbing", 3950, "20L modular waterproof+ stackable roll-top dry pack for weekend & overland rigs", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Optimus 3 Tank Bag (21L)", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 3900, "Universal 21L expandable touring tank bag for metal/plastic tanks with backpack straps", listOf("Rain Cover Included")),
        p("Rynox", "Stacker Tank Bag (5L WP+)", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 3800, "Compact 5L waterproof+ modular tank bag built for dual-sport & trail motorcycles", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Navigator Hydration Backpack", "Hydration Backpack", "Quick-Release Straps", 3750, "Adventure hydration backpack engineered for Reload 2L bladder & trail ergonomics", listOf("Quick-Access Hydration")),
        p("Rynox", "MagnaPod Tank / Tail Bag (21L–28L)", "Magnetic / Strap Tank Bag", "Magnetic Tank Mount", 3575, "Versatile magnetic tank bag expandable 21L to 28L, converts to tail bag or backpack", listOf("Rain Cover Included")),
        p("Rynox", "Navigator Frame Bags (24L WP)", "Tailbag / Rackless", "MOLLE Webbing", 3550, "24L waterproof crash-guard frame bags tailored for Royal Enfield Himalayan 450", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Stacker 10L WP+", "Tailbag / Rackless", "MOLLE Webbing", 3150, "10L modular waterproof+ stackable dry pack for tail racks or pannier lids", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Optimus 3 Tank Bag (10L)", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 2850, "Compact 10L universal touring tank bag for daily commutes & short weekend rides", listOf("Rain Cover Included")),
        p("Rynox", "Stacker 05L WP+", "Tailbag / Rackless", "MOLLE Webbing", 2450, "5L compact waterproof+ modular stacker dry pouch for tools, electronics & rainwear", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Navigator Tool Roll", "Tailbag / Rackless", "MOLLE Webbing", 1750, "Tactical-grade roll-up motorcycle toolkit organizer with heavy-duty zippered pockets", listOf("Rain Cover Included")),
        p("Rynox", "Optimus Stormproof Waist Pack (3L)", "Hydration Backpack", "Quick-Release Straps", 1650, "3L waterproof waist pack for toll passes, phone, wallet & action camera batteries", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Expedition Dry Bag 2 (WP+)", "Tailbag / Rackless", "Quick-Release Straps", 1450, "Lightweight WP+ waterproof inner/outer dry sack for monsoon touring protection", listOf("100% Waterproof Dryliner")),
        p("Rynox", "Stacker Tank Harness", "Magnetic / Strap Tank Bag", "Quick-Release Straps", 1350, "Universal mounting harness for Stacker 5L and 10L WP+ modular tank bags", listOf("Rain Cover Included")),
        p("Rynox", "Reload Hydration Bladder (2L)", "Hydration Backpack", "Quick-Release Straps", 1250, "BPA-free 2-litre hydration bladder with bite valve fitting Rynox jackets & Navigator backpack", listOf("Quick-Access Hydration")),
        p("Carbonado", "Drift GT35 Backpack", "Hydration Backpack", "Quick-Release Straps", 5499, "Aero hard-shell carbon-finish moto backpack, 16-inch laptop sleeve, rain cover", listOf("Rain Cover Included")),
        p("Carbonado", "Modpac Pro 30L", "Tailbag / Rackless", "MOLLE Webbing", 4299, "Modular tailpack + backpack convertible with MOLLE webbing & dryliner", listOf("100% Waterproof Dryliner")),
        p("Dirtsack", "Frogman 60L Waterproof", "Saddlebags Pair", "Quick-Release Straps", 5950, "100% waterproof RF-welded PVC saddlebags built for deep water crossings", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Dirtsack", "Gypsy 50L Tailbag", "Tailbag / Rackless", "Quick-Release Straps", 3950, "50L ballistic nylon tailbag with removable dryliner & external bungee net", listOf("100% Waterproof Dryliner")),
        p("Guardian Gears", "Shark Universal Tank Bag 28L", "Magnetic / Strap Tank Bag", "Magnetic Tank Mount", 2999, "Expandable 28L budget touring tankbag, fits full-face helmet when expanded", listOf("Rain Cover Included")),
        p("Guardian Gears", "Mustang 50L Saddlebags", "Saddlebags Pair", "Quick-Release Straps", 3699, "50L Cordura saddlebags with rain covers and heat-resistant underside", listOf("Rain Cover Included", "Heat Shield Pad")),
        p("Zana", "45L Aluminium Top Box", "Aluminium Top Box", "Monokey Plate", 14999, "Indian-made 2mm aluminium top case with quick-release base plate, inner liner & backrest", listOf("Lockable Latches", "100% Waterproof Dryliner")),
        p("Zana", "36L Aluminium Pannier Set", "Hard Panniers", "Monokey Plate", 32999, "Pair of powder-coated aluminium touring panniers with stainless locks", listOf("Lockable Latches")),
        p("Lone Rider", "MotoBags 31L/38L Pair", "Saddlebags Pair", "MOLLE Webbing", 114999, "Semi-rigid Hypalon waterproof ADV bags with internal collapsible armor plate & lock", listOf("100% Waterproof Dryliner", "Lockable Latches")),
        p("Enduristan", "Blizzard L Saddlebags 24L", "Saddlebags Pair", "Quick-Release Straps", 32999, "Rackless 3-layer waterproof off-road saddlebags for dual-sport & enduro trails", listOf("100% Waterproof Dryliner")),
        p("Enduristan", "Tornado 2 Pack Sack 51L", "Tailbag / Rackless", "Quick-Release Straps", 11999, "IP6X dust & waterproof expedition duffle with red high-visibility interior", listOf("100% Waterproof Dryliner")),
        p("Mosko Moto", "Reckless 80L Revolver v4", "Tailbag / Rackless", "MOLLE Webbing", 94999, "Rackless modular ADV luggage harness with 2×25L + 22L Stinger + BeaverTail", listOf("100% Waterproof Dryliner", "Heat Shield Pad")),
        p("Shad", "SH58X Expandable Top Case", "Aluminium Top Box", "Monokey Plate", 24999, "3-position expandable 46L/52L/58L top box holding 2 full-face ADV helmets", listOf("Lockable Latches"))
    )

    // 8. RAIN GEAR & BASE LAYERS (10 Top Brands, 25 Products)
    val rainBaseLayerProducts: List<GearProductDetail> = listOf(
        p("Rynox", "H2Go Pro Waterproof Socks", "15,000mm Waterproof", "Rain Accessories", 3450, "3-layer breathable waterproof touring socks keeping feet dry inside non-waterproof riding boots", listOf("100% Seam-Sealed", "Quick-Dry Anti-Odor")),
        p("Rynox", "H2Go Pro 4 Rain Jacket", "15,000mm Waterproof", "2-Piece Rain Suit", 1990, "Seam-sealed breathable over-gear rain jacket with hi-vis panels & compact carry pouch", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch", "Over-Gear Cut")),
        p("Rynox", "Surge Puffer Winter Jacket", "Sub-Zero Thermal", "Winter Base Layer", 1850, "Lightweight packable insulated puffer mid-layer worn under riding jackets for cold rides", listOf("Windproof Chest Panel", "Packs Into Pouch")),
        p("Rynox", "Vapour Pro Performance Base Layer – Upper", "Moisture-Wicking Cooling", "Summer Base Layer", 1700, "4-way stretch dry-fit compression top with anti-odor flatlock seams under mesh jackets", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Rynox", "Vapour Pro Performance Base Layer – Lower", "Moisture-Wicking Cooling", "Summer Base Layer", 1700, "Moisture-wicking cooling riding tights preventing chafing & sticking inside riding pants", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Rynox", "H2Go Pro Rain Pants", "15,000mm Waterproof", "2-Piece Rain Suit", 1550, "Seam-sealed over-gear rain pants with wide boot openings and reflective strips", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Over-Gear Cut")),
        p("Rynox", "Vapour Pro Performance Balaclava", "Moisture-Wicking Cooling", "Balaclava / Neck Tube", 700, "Hinged breathable helmet liner keeping EPS & cheek pads sweat-free on long rides", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Rynox", "Defender Pro R95 Mask Pack", "Moisture-Wicking Cooling", "Balaclava / Neck Tube", 399, "Reusable anti-pollution riding face mask pack built for dusty city & highway commutes", listOf("Quick-Dry Anti-Odor")),
        p("Viaterra", "Monsoon Over-Jacket & Pant", "10,000mm Waterproof", "2-Piece Rain Suit", 4299, "Tailored over-gear rain suit with taped seams, heat-resistant inner calf & storm flap", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Over-Gear Cut")),
        p("Viaterra", "Coolmax Balaclava", "Moisture-Wicking Cooling", "Balaclava / Neck Tube", 649, "Flat-seam stretch helmet balaclava with breathable mesh nose panel", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Viaterra", "Waterproof Boot Covers", "10,000mm Waterproof", "Rain Accessories", 1299, "Slip-on rubberized lug-sole monsoon overshoes with reflective heel strip", listOf("100% Seam-Sealed", "Packs Into Pouch")),
        p("Alpinestars", "Hurricane v2 Rain Suit", "10,000mm Waterproof", "1-Piece Rain Suit", 13999, "Ultra-light PU-coated poly-nylon 1-piece monsoon suit, double storm flap, waterproof bag", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch", "Over-Gear Cut")),
        p("Alpinestars", "Ride Tech v2 Summer Top", "Moisture-Wicking Cooling", "Summer Base Layer", 6499, "Seamless tubular compression base layer with open-mesh sweat zones", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Alpinestars", "Ride Tech Winter Top", "Sub-Zero Thermal", "Winter Base Layer", 7499, "Dual-density polypropylene thermal layer keeping core dry in cold mountain runs", listOf("Windproof Chest Panel", "4-Way Stretch")),
        p("Rev'It", "Pacific 4 H2O Rain Suit", "15,000mm Waterproof", "1-Piece Rain Suit", 14999, "Hydratex|Lite waterproof 1-piece suit with diagonal easy-entry waterproof zipper", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch", "Over-Gear Cut")),
        p("Rev'It", "Acid 4 H2O Rain Pants", "15,000mm Waterproof", "2-Piece Rain Suit", 6499, "Packable Hydratex|Lite rain overpants with wide boot openings", listOf("100% Seam-Sealed", "Packs Into Pouch", "Over-Gear Cut")),
        p("Klim", "Forecast Gore-Tex Jacket", "28,000mm Gore-Tex", "2-Piece Rain Suit", 36999, "Ultra-packable 2-layer Gore-Tex Paclite monsoon over-shell with YKK AquaGuard zips", listOf("100% Seam-Sealed", "Packs Into Pouch", "Over-Gear Cut")),
        p("Klim", "Aggressor Cool -1.0 Shirt", "Moisture-Wicking Cooling", "Summer Base Layer", 6999, "Chemical-free Coolcore fabric cools on sweat contact, UPF sun protection", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Dainese", "Ultra Rain Suit", "10,000mm Waterproof", "2-Piece Rain Suit", 12999, "Packable waterproof jacket + pant combo with ultrasonic welded seams", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch")),
        p("Dainese", "Dry LS Compression Top", "Moisture-Wicking Cooling", "Summer Base Layer", 7999, "Italian Dryarn hydrophobic fiber base layer for 4-season track & touring", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Decathlon / Quechua", "Raincut Overpants + Jacket", "5,000mm Waterproof", "2-Piece Rain Suit", 1999, "Budget compact backup rain set popular among daily commuters", listOf("Packs Into Pouch")),
        p("Decathlon / Quechua", "Keepdry 500 Thermal Set", "Sub-Zero Thermal", "Winter Base Layer", 1799, "Affordable breathable thermal top & bottom for cold morning highway starts", listOf("Quick-Dry Anti-Odor", "4-Way Stretch")),
        p("Zeel", "FZ301 Heavy-Duty Rain Suit", "10,000mm Waterproof", "2-Piece Rain Suit", 1650, "Heavy PVC-coated Indian monsoon 2-piece rain suit with reflective back strip", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels")),
        p("Royal Enfield", "Monsoon Over-Suit", "10,000mm Waterproof", "2-Piece Rain Suit", 3950, "Seam-sealed touring rain jacket & pants with hi-vis piping and carry pouch", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch", "Over-Gear Cut")),
        p("Oxford", "Rainseal Over-Jacket & Pant", "10,000mm Waterproof", "2-Piece Rain Suit", 5999, "Intelligently sized over-gear British rain shell, half-lined mesh & storm cuffs", listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Over-Gear Cut"))
    )

    // 9. HELMET INTERCOMS & COMMS (9 Top Brands, 22 Products)
    val intercomProducts: List<GearProductDetail> = listOf(
        p("Cardo", "Packtalk Edge", "DMC Dynamic Mesh Gen 2", "8–15 Riders • 1.6 km", 35999, "Air Mount magnetic cradle, 40mm JBL HD speakers, IP67 waterproof, USB-C fast charge", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Cardo", "Packtalk Pro", "DMC Dynamic Mesh Gen 2", "8–15 Riders • 1.6 km", 42999, "Built-in crash detection chip, 45mm JBL speakers, auto on/off, Air Mount, IP67", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Cardo", "Packtalk Neo", "DMC Dynamic Mesh Gen 2", "8–15 Riders • 1.6 km", 30999, "DMC Gen 2 mesh + 40mm JBL speakers + Natural Voice, clip mount, IP67 waterproof", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Cardo", "Freecom 4X", "Bluetooth 5.2 Live Intercom", "4 Riders • 1.2 km", 23999, "4-rider auto-reconnecting Bluetooth, 40mm JBL audio, Natural Voice, waterproof", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Cardo", "Spirit HD", "Bluetooth 5.2 Intercom", "2 Riders • 600m", 13999, "2-rider pillion/buddy comms, 40mm HD speakers, FM radio, USB-C fast charge, IP67", listOf("USB-C Fast Charge", "IP67 Waterproof")),
        p("Sena", "50S Harman Kardon", "Mesh 2.0 + Bluetooth 5", "Open Mesh • 2+ km", 32999, "Sound by Harman Kardon, jog-dial glove control, 9-channel Open Mesh + 24-rider Group Mesh", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge")),
        p("Sena", "50R Harman Kardon", "Mesh 2.0 + Bluetooth 5", "Open Mesh • 2+ km", 32999, "Low-profile 3-button Mesh 2.0 unit with Harman Kardon speakers & Wi-Fi auto-update cable", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge")),
        p("Sena", "60S Mesh 3.0", "Mesh 3.0 + Wave Intercom", "Open Mesh • 2+ km", 39999, "Dual-version Mesh 3.0 + cellular Wave Intercom, 2nd-gen Harman Kardon, IPX7, magnetic mount", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Sena", "30K Mesh", "Mesh 2.0 + Bluetooth 5", "Open Mesh • 2+ km", 24999, "Dual-antenna Mesh 2.0 + Bluetooth, HD speakers, fast 20-min charge gives 3 hrs mesh", listOf("Firmware Updated", "Music Sharing", "Voice Assistant")),
        p("Sena", "20S Evo", "Bluetooth 4.1 / 5 Intercom", "8–15 Riders • 1.6 km", 19999, "Shark-fin fixed antenna, 8-way Bluetooth intercom, Audio Multitasking, jog dial", listOf("Music Sharing", "Voice Assistant")),
        p("Sena", "SF4", "Bluetooth 5.1 Intercom", "4 Riders • 1.2 km", 16999, "Slim 4-way Bluetooth intercom with HD speakers & smartphone app setup", listOf("Music Sharing")),
        p("BluArmor", "C30 Mesh", "RideGrid + Bluetooth", "8–15 Riders • 1.6 km", 10999, "Made-in-India RideGrid 2.0 mesh (up to 20 riders), magnetic dock, crash detection, IP67", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("BluArmor", "C50 Pro", "RideGrid + Bluetooth", "Open Mesh • 2+ km", 18999, "Flagship RideGrid 2.0 mesh + RideAura tail-light sync, Tuned-by-BluArmor HD audio, IP67", listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("BluArmor", "HS1", "Bluetooth 5.1 Intercom", "Solo / Nav Audio", 2999, "Ultra-clean Bluetooth 5.3 helmet audio + voice assistant + WhatsApp/nav alerts, IP67", listOf("Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Midland", "Rush RCF", "Mesh + Bluetooth 5", "8–15 Riders • 1.6 km", 26999, "RCF studio audio speakers, Midland Mesh 10-rider comms, magnetic mount, IPX6", listOf("Music Sharing", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Midland", "BTX2 Pro S LR", "Bluetooth 5.1 Intercom", "8–15 Riders • 1.6 km", 19999, "Long-range 1.6 km 6-rider Bluetooth conference with DNK noise cancellation", listOf("Music Sharing")),
        p("Lexin", "B4FM Pro", "Bluetooth 5.1 Intercom", "8–15 Riders • 1.6 km", 7999, "Value 10-rider Bluetooth intercom, music sharing, IP67 waterproof, USB-C", listOf("Music Sharing", "USB-C Fast Charge", "IP67 Waterproof")),
        p("Lexin", "G2P", "Bluetooth 5.1 Intercom", "4 Riders • 1.2 km", 6499, "6-way budget Bluetooth comms with swappable shells & 800mAh battery", listOf("USB-C Fast Charge", "IP67 Waterproof")),
        p("Parani", "M10 (by Sena)", "Bluetooth 5.1 Intercom", "4 Riders • 1.2 km", 7499, "Sena-backed 4-way Bluetooth intercom with built-in LCD status screen & jog dial", listOf("USB-C Fast Charge")),
        p("FreedConn", "T-Max S Pro", "Bluetooth 5.1 Intercom", "4 Riders • 1.2 km", 5499, "6-rider budget Bluetooth intercom with FM radio, music share & IP65 rating", listOf("Music Sharing")),
        p("Ejeas / Vnetphone", "V6 Pro+", "Bluetooth 5.1 Intercom", "2 Riders • 800m", 3999, "Entry-level 1-to-1 switchable 6-rider Bluetooth comms, 850mAh USB-C battery", listOf("USB-C Fast Charge", "IP67 Waterproof")),
        p("UClear", "Motion Infinity", "Mesh + Bluetooth 5", "Open Mesh • 2+ km", 24999, "Boomless dual-mic ABF noise cancellation, DynaMESH unlimited riders, Pulse Pro 2.0 audio", listOf("Music Sharing", "Voice Assistant", "IP67 Waterproof"))
    )

    // 10. ACTION CAMERAS & GPS (9 Top Brands, 22 Products)
    val cameraProducts: List<GearProductDetail> = listOf(
        p("GoPro", "Hero 13 Black", "5.3K 60fps • HyperSmooth", "Helmet Chin Mount", 44990, "HB-Series auto-detect lenses, 1900mAh Enduro battery, magnetic latch mount, GPS built-in", listOf("External Helmet Mic", "Media Mod / Mic Adapter", "GPS Telemetry Overlay", "ND Filter Set")),
        p("GoPro", "Hero 12 Black", "5.3K 60fps • HyperSmooth", "Helmet Chin Mount", 36990, "5.3K HDR + GP-Log, Bluetooth helmet intercom mic support, 1/4-20 thread, HyperSmooth 6.0", listOf("External Helmet Mic", "Media Mod / Mic Adapter", "ND Filter Set")),
        p("GoPro", "Hero 11 Black Mini", "5.3K 60fps • HyperSmooth", "Helmet Chin Mount", 24990, "Compact screenless chin-mount form factor, dual mounting fingers, 8:7 sensor", listOf("Waterproof Case")),
        p("Insta360", "X4 8K", "8K / 5.7K 360° FlowState", "Selfie Stick Tail 360°", 49990, "8K30 & 5.7K60 360° capture, removable lens guards, 135-min battery, invisible selfie stick", listOf("External Helmet Mic", "GPS Telemetry Overlay")),
        p("Insta360", "Ace Pro 2", "8K / 4K 120fps • FlowState", "Helmet Chin Mount", 41990, "Leica 1/1.3-inch dual-AI sensor, built-in wind guard, 4K60 PureVideo low-light motovlogging", listOf("External Helmet Mic", "GPS Telemetry Overlay", "ND Filter Set")),
        p("Insta360", "X3", "8K / 5.7K 360° FlowState", "Selfie Stick Tail 360°", 34990, "5.7K 360° Active HDR, 1/2-inch sensors, 2.29-inch touchscreen, 10m waterproof", listOf("GPS Telemetry Overlay")),
        p("Insta360", "GO 3S", "4K 30fps • FlowState", "Helmet Chin Mount", 39990, "39g thumb-sized magnetic POV camera clips inside helmet visor or chest, Action Pod", listOf("Waterproof Case")),
        p("DJI", "Osmo Action 5 Pro", "4K 120fps • RockSteady", "Helmet Chin Mount", 36990, "1/1.3-inch Next-Gen sensor, 4-hr battery, direct DJI Mic 2 Bluetooth pairing, 47GB built-in storage", listOf("External Helmet Mic", "ND Filter Set")),
        p("DJI", "Osmo Action 4", "4K 120fps • RockSteady", "Helmet Chin Mount", 26990, "1/1.3-inch low-light sensor, magnetic quick-release mount, 10-bit D-Log M, cold-resistant", listOf("External Helmet Mic", "ND Filter Set")),
        p("DJI", "Osmo Action 3", "4K 120fps • RockSteady", "Helmet Chin Mount", 19990, "Value 4K120 motovlog camera, fast charge, magnetic quick-release, 16m waterproof", listOf("External Helmet Mic")),
        p("Garmin", "zumo XT2", "Dedicated Moto GPS • 6\" Ultra-Bright", "Handlebar RAM Clamp", 58990, "6-inch glove-friendly sunlight-readable moto sat-nav, IPX7, Adventurous Routing, Group Ride", listOf("GPS Telemetry Overlay")),
        p("Garmin", "inReach Mini 2", "Satellite SOS & Tracker", "Handlebar RAM Clamp", 39990, "Global Iridium 2-way satellite texting & SOS for zero-network Ladakh/Spiti expeditions", listOf("GPS Telemetry Overlay")),
        p("Beeline", "Moto II", "Minimalist Turn-by-Turn GPS", "Handlebar RAM Clamp", 22999, "Compact circular IP67 metal/polymer moto nav dial, 14-hr battery, compass & route modes", listOf("GPS Telemetry Overlay")),
        p("Beeline", "Moto Metal Edition", "Minimalist Turn-by-Turn GPS", "Handlebar RAM Clamp", 19999, "CNC machined alloy minimalist navigation puck, 30-hr battery, glove buttons", listOf("GPS Telemetry Overlay")),
        p("Chigee", "AIO-5 Lite", "5\" CarPlay / Android Auto + Dual Dashcam", "Handlebar RAM Clamp", 49999, "1000-nit IP67 moto display, wireless CarPlay/Android Auto, dual 1080p Sony IMX307 dashcams + BSD", listOf("GPS Telemetry Overlay")),
        p("Chigee", "AIO-5 Play", "5\" CarPlay / Android Auto", "Handlebar RAM Clamp", 34999, "Sleek IP68 wireless CarPlay & Android Auto navigation screen for motorcycles", listOf("GPS Telemetry Overlay")),
        p("Aoocci", "C6 Pro Moto CarPlay", "6.25\" CarPlay / Android Auto + TPMS", "Handlebar RAM Clamp", 18999, "6.25-inch waterproof CarPlay/AA display with front+rear 1080p dashcams & tire pressure sensors", listOf("GPS Telemetry Overlay")),
        p("Aoocci", "C3 Moto CarPlay", "5\" CarPlay / Android Auto", "Handlebar RAM Clamp", 11999, "Value 5-inch IP67 wireless CarPlay & Android Auto handlebar display", listOf("GPS Telemetry Overlay")),
        p("Akaso", "Brave 7 LE", "4K 30fps • EIS 2.0", "Helmet Chin Mount", 11999, "Dual color screen budget action cam, IPX7 weather-resistant, remote control included", listOf("Waterproof Case")),
        p("Akaso", "EK7000 Pro", "4K 30fps • EIS", "Helmet Chin Mount", 6999, "Entry-level motovlog camera with waterproof housing & mount accessory kit", listOf("Waterproof Case")),
        p("Drift", "Ghost XL Pro", "4K 30fps • EIS", "Helmet Side Mount", 24999, "Aerodynamic side-mount bullet cam, 4.5-hr continuous battery, IPX7 waterproof, dashcam loop", listOf("External Helmet Mic")),
        p("Drift", "Ghost XL", "1080p 60fps Loop Dashcam", "Helmet Side Mount", 16999, "9-hour marathon battery life, rotating lens, waterproof side-mount helmet dashcam", listOf("External Helmet Mic"))
    )

    fun brandsFrom(products: List<GearProductDetail>, extraBrands: List<String> = emptyList()): List<String> =
        (products.map { it.brand } + extraBrands).distinctBy { it.lowercase() }

    fun modelsMapFrom(products: List<GearProductDetail>): Map<String, List<String>> =
        products.groupBy { it.brand }.mapValues { (_, list) -> list.map { it.model }.distinct() }
}
