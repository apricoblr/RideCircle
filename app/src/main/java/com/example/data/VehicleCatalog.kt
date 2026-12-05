package com.example.data

data class VehicleModelEntry(
    val model: String,
    val yearFrom: Int,
    val yearTo: Int,
    val defaultSpecs: String
)

data class VehicleMakeEntry(
    val make: String,
    val type: VehicleType,
    val models: List<VehicleModelEntry>
)

object VehicleCatalog {
    const val MIN_YEAR = 1995
    const val MAX_YEAR = 2026

    val entries: List<VehicleMakeEntry> = listOf(
        // ---- MOTORCYCLES ----
        VehicleMakeEntry(
            make = "Royal Enfield",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("Himalayan 450", 2023, 2026, "452cc Sherpa Liquid-Cooled • 40 bhp • 40 Nm • 6-Speed Slipper Clutch"),
                VehicleModelEntry("Guerrilla 450", 2024, 2026, "452cc Sherpa Liquid-Cooled • 40 bhp • 17-in Road Wheels"),
                VehicleModelEntry("Interceptor 650", 2018, 2026, "648cc Parallel Twin • 47 bhp • 52 Nm • 6-Speed"),
                VehicleModelEntry("Continental GT 650", 2018, 2026, "648cc Parallel Twin • 47 bhp • Clip-Ons & Cafe Ergonomics"),
                VehicleModelEntry("Super Meteor 650", 2023, 2026, "648cc Parallel Twin • Showa USD Forks • Cruiser"),
                VehicleModelEntry("Shotgun 650", 2024, 2026, "648cc Parallel Twin • 47 bhp • Modular Bobber"),
                VehicleModelEntry("Bear 650", 2024, 2026, "648cc Parallel Twin • 56.5 Nm • 2-in-1 Scrambler Exhaust"),
                VehicleModelEntry("Himalayan 411", 2016, 2023, "411cc LS410 Air-Oil Cooled • 24.3 bhp • 21-in Front Spoke"),
                VehicleModelEntry("Scram 411", 2022, 2025, "411cc SOHC Single • 24.3 bhp • 19-in Front Wheel"),
                VehicleModelEntry("Classic 350", 2009, 2026, "349cc J-Series Single • 20.2 bhp • 27 Nm"),
                VehicleModelEntry("Meteor 350", 2020, 2026, "349cc J-Series Single • 20.2 bhp • Tripper Cruiser"),
                VehicleModelEntry("Hunter 350", 2022, 2026, "349cc J-Series Single • 20.2 bhp • 17-in Alloys"),
                VehicleModelEntry("Bullet 350", 1995, 2026, "349cc Single • Iconic Thumper • Hand-Painted Pinstripes")
            )
        ),
        VehicleMakeEntry(
            make = "KTM",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("390 Adventure", 2020, 2026, "373cc/399cc LC4c Single • Quickshifter+ • Cornering ABS"),
                VehicleModelEntry("390 Adventure X", 2023, 2026, "373cc Single • 43 bhp • Dual-Channel ABS"),
                VehicleModelEntry("250 Adventure", 2020, 2026, "248.8cc DOHC Single • 30 bhp • WP Apex Suspension"),
                VehicleModelEntry("Duke 390", 2013, 2026, "398.6cc LC4c Single • 45 bhp • Launch Control & TFT"),
                VehicleModelEntry("RC 390", 2014, 2026, "373cc DOHC Single • 43 bhp • WP Apex Adjustable"),
                VehicleModelEntry("Duke 250", 2017, 2026, "249cc SOHC/DOHC • 31 bhp • Quickshifter+"),
                VehicleModelEntry("Duke 200", 2012, 2026, "199.5cc Liquid-Cooled • 25 bhp • Trellis Frame")
            )
        ),
        VehicleMakeEntry(
            make = "Triumph",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("Tiger 900 Rally Pro", 2020, 2026, "888cc T-Plane Triple • 106 bhp • Showa Long-Travel"),
                VehicleModelEntry("Tiger 900 GT", 2020, 2026, "888cc T-Plane Triple • Marzocchi Suspension • Cruise Control"),
                VehicleModelEntry("Tiger Sport 660", 2022, 2026, "660cc Inline-3 • 80 bhp • Sport Tourer"),
                VehicleModelEntry("Street Triple 765 R", 2017, 2026, "765cc Inline-3 • 118 bhp • Brembo M4.32 • Quickshifter"),
                VehicleModelEntry("Street Triple 765 RS", 2017, 2026, "765cc Inline-3 • 128 bhp • Brembo Stylema • Ohlins STX40"),
                VehicleModelEntry("Speed 400", 2023, 2026, "398cc TR-Series Single • 39.5 bhp • USD Forks"),
                VehicleModelEntry("Scrambler 400 X", 2023, 2026, "398cc TR-Series Single • 19-in Front • Switchable ABS"),
                VehicleModelEntry("Bonneville T120", 2016, 2026, "1200cc High-Torque Twin • 79 bhp • 105 Nm"),
                VehicleModelEntry("Trident 660", 2021, 2026, "660cc Inline-3 • 80 bhp • Showa USD")
            )
        ),
        VehicleMakeEntry(
            make = "BMW Motorrad",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("R 1300 GS", 2024, 2026, "1300cc ShiftCam Boxer • 145 bhp • Radar Adaptive Cruise"),
                VehicleModelEntry("R 1250 GS Adventure", 2019, 2024, "1254cc ShiftCam Boxer • 136 bhp • Dynamic ESA • 30L Tank"),
                VehicleModelEntry("F 900 GS", 2024, 2026, "895cc Parallel Twin • 105 bhp • Enduro Pro Package"),
                VehicleModelEntry("F 850 GS", 2018, 2024, "853cc Parallel Twin • 95 bhp • 21-in Tubeless Cross-Spoke"),
                VehicleModelEntry("G 310 GS", 2018, 2026, "313cc Reverse-Inclined Single • 34 bhp • Long-Travel USD"),
                VehicleModelEntry("G 310 R", 2018, 2026, "313cc Single • 34 bhp • Ride-by-Wire"),
                VehicleModelEntry("S 1000 RR", 2010, 2026, "999cc ShiftCam Inline-4 • 210 bhp • Aero Winglets")
            )
        ),
        VehicleMakeEntry(
            make = "Kawasaki",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("Ninja ZX-4RR", 2023, 2026, "399cc Inline-4 • 77 bhp @ 14,500 rpm • Bi-Directional Quickshifter"),
                VehicleModelEntry("Ninja ZX-6R", 2013, 2026, "636cc Inline-4 • 129 bhp • Showa SFF-BP"),
                VehicleModelEntry("Ninja ZX-10R", 2011, 2026, "998cc Inline-4 • 200 bhp • Showa BFF • Brembo M50"),
                VehicleModelEntry("Versys 650", 2015, 2026, "649cc Parallel Twin • 66 bhp • KTRC Traction Control"),
                VehicleModelEntry("Ninja 650", 2012, 2026, "649cc Parallel Twin • 68 bhp • TFT Display"),
                VehicleModelEntry("Ninja 300", 2013, 2026, "296cc Parallel Twin • 39 bhp • Assist & Slipper Clutch"),
                VehicleModelEntry("Z900", 2017, 2026, "948cc Inline-4 • 125 bhp • Sugomi Naked"),
                VehicleModelEntry("KLX 230", 2024, 2026, "233cc Air-Cooled Dual Sport • 21/18 Spoke • 265mm Clearance")
            )
        ),
        VehicleMakeEntry(
            make = "Honda",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("NX500", 2024, 2026, "471cc Parallel Twin • 47 bhp • Showa SFF-BP • HSTC"),
                VehicleModelEntry("CB500X Adventure", 2019, 2024, "471cc Parallel Twin • 47 bhp • 19-in Front Wheel"),
                VehicleModelEntry("CRF1100L Africa Twin", 2020, 2026, "1084cc Parallel Twin • DCT / MT • 21-in Front"),
                VehicleModelEntry("XL750 Transalp", 2023, 2026, "755cc Unicam Parallel Twin • 90.5 bhp • 5 Ride Modes"),
                VehicleModelEntry("CB350 H'ness", 2020, 2026, "348.3cc Air-Cooled Single • 21 bhp • HSTC"),
                VehicleModelEntry("CB350RS", 2021, 2026, "348.3cc Single • 21 bhp • Block Pattern Rear Tyre"),
                VehicleModelEntry("CBR650R", 2019, 2026, "649cc Inline-4 • 94 bhp • E-Clutch Option")
            )
        ),
        VehicleMakeEntry(
            make = "Ducati",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("Scrambler Icon Next-Gen", 2015, 2026, "803cc L-Twin Desmodromic • 73 bhp • Ride-by-Wire"),
                VehicleModelEntry("DesertX", 2022, 2026, "937cc Testastretta 11° • 110 bhp • 21/18 Rally Wheels"),
                VehicleModelEntry("Multistrada V4", 2021, 2026, "1158cc V4 Granturismo • 170 bhp • Radar Blind-Spot"),
                VehicleModelEntry("Multistrada V2", 2022, 2026, "937cc Testastretta • 113 bhp • Skyhook Evo"),
                VehicleModelEntry("Monster", 2021, 2026, "937cc L-Twin • 111 bhp • Aluminium Front Frame")
            )
        ),
        VehicleMakeEntry(
            make = "Suzuki",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("V-Strom 800 DE", 2023, 2026, "776cc Parallel Twin • 83 bhp • Gravel Mode & 21-in Front"),
                VehicleModelEntry("V-Strom 650 XT", 2018, 2024, "645cc 90° V-Twin • 70 bhp • Tubeless Wire-Spoke"),
                VehicleModelEntry("V-Strom SX 250", 2022, 2026, "249cc SOCS Oil-Cooled • 26.5 bhp • 19-in Front"),
                VehicleModelEntry("Hayabusa", 1999, 2026, "1340cc Inline-4 • 190 bhp • Launch Control & Quickshifter")
            )
        ),
        VehicleMakeEntry(
            make = "Hero",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("XPulse 210", 2025, 2026, "210cc DOHC Liquid-Cooled • 24.6 bhp • 210mm Travel"),
                VehicleModelEntry("XPulse 200 4V", 2021, 2026, "199.6cc Oil-Cooled 4V • 19 bhp • Rally Kit Option"),
                VehicleModelEntry("XPulse 200 4V Pro", 2023, 2026, "199.6cc 4V • Long-Travel 250mm Adjustable Suspension"),
                VehicleModelEntry("Mavrick 440", 2024, 2026, "440cc TorqX Air-Oil Cooled • 27 bhp • 36 Nm"),
                VehicleModelEntry("Karizma XMR", 2023, 2026, "210cc DOHC Liquid-Cooled • 25.5 bhp • 6-Speed")
            )
        ),
        VehicleMakeEntry(
            make = "Yamaha",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("MT-03", 2023, 2026, "321cc Parallel Twin • 41.4 bhp • KYB USD Forks"),
                VehicleModelEntry("YZF-R3", 2015, 2026, "321cc Parallel Twin • 41.4 bhp • Supersport"),
                VehicleModelEntry("R15 V4", 2021, 2026, "155cc VVA Liquid-Cooled • 18.4 bhp • Traction Control"),
                VehicleModelEntry("MT-15 V2", 2022, 2026, "155cc VVA • 18.4 bhp • USD Forks & Deltabox"),
                VehicleModelEntry("Tenere 700", 2019, 2026, "689cc CP2 Parallel Twin • 72 bhp • Rally Raid Spec")
            )
        ),
        VehicleMakeEntry(
            make = "Aprilia / Husqvarna / Bajaj",
            type = VehicleType.BIKE,
            models = listOf(
                VehicleModelEntry("Aprilia RS 457", 2024, 2026, "457cc Parallel Twin • 47.6 bhp • Aluminium Twin-Spar"),
                VehicleModelEntry("Aprilia Tuareg 660", 2022, 2026, "659cc Parallel Twin • 80 bhp • Kayaba 240mm"),
                VehicleModelEntry("Husqvarna Svartpilen 401", 2020, 2026, "398.6cc LC4c • 45 bhp • Wire-Spoke Scrambler"),
                VehicleModelEntry("Bajaj Dominar 400", 2017, 2026, "373.3cc DOHC • 40 bhp • Touring Accessory Kit"),
                VehicleModelEntry("Harley-Davidson X440", 2023, 2026, "440cc Air-Oil Single • 27 bhp • 38 Nm")
            )
        ),

        // ---- BICYCLES (Road, Gravel, MTB, Hybrid & Folding) ----
        VehicleMakeEntry(
            make = "Trek",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Checkpoint SL 6 AXS", 2022, 2026, "500 Series OCLV Carbon • SRAM Rival AXS • IsoSpeed Gravel"),
                VehicleModelEntry("Madone SL 7 Gen 8", 2023, 2026, "Carbon Aero Road • Shimano Ultegra Di2 12-Speed • Aeolus Pro 51"),
                VehicleModelEntry("Domane AL 4 Gen 4", 2020, 2026, "Alpha Aluminium Endurance • Shimano Tiagra Hydraulic Disc"),
                VehicleModelEntry("Fuel EX 8 XT", 2021, 2026, "Full-Suspension Trail MTB • Fox Rhythm 36 150mm • Shimano XT"),
                VehicleModelEntry("FX Sport 5", 2021, 2026, "400 Series OCLV Carbon Fitness Hybrid • Shimano GRX 1x11"),
                VehicleModelEntry("Dual Sport 3 Gen 5", 2022, 2026, "All-Road Hybrid • 650x50c Gravel Tyres • Carbon Fork")
            )
        ),
        VehicleMakeEntry(
            make = "Specialized",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Tarmac SL8 Expert", 2024, 2026, "FACT 10r Carbon Race • SRAM Rival eTap AXS • Roval C38"),
                VehicleModelEntry("Allez Sprint Comp", 2022, 2026, "D'Aluisio Smartweld Alloy Aero Road • Shimano 105 12-Speed"),
                VehicleModelEntry("Diverge Comp Carbon", 2021, 2026, "Future Shock 3.2 Gravel • SRAM Apex AXS • SWAT Storage"),
                VehicleModelEntry("Stumpjumper 15 Comp", 2023, 2026, "GENIE Air Shock Trail MTB • Fox Float 36 • 145mm Rear Travel"),
                VehicleModelEntry("Sirrus X 4.0", 2021, 2026, "A1 SL Alloy + Carbon Fork • Future Shock 1.5 Urban Hybrid")
            )
        ),
        VehicleMakeEntry(
            make = "Giant",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Revolt Advanced 2", 2021, 2026, "Advanced Composite Carbon Gravel • Shimano GRX 2x12 • Flip-Chip"),
                VehicleModelEntry("TCR Advanced Pro 1", 2021, 2026, "Carbon Climbing Road • Shimano 105 Di2 • SLR 1 Carbon Wheels"),
                VehicleModelEntry("Defy Advanced 2", 2020, 2026, "Endurance Carbon Road • D-Fuse Cockpit • 38mm Clearance"),
                VehicleModelEntry("Trance X 29 2", 2021, 2026, "ALUXX SL Maestro Trail MTB • Fox 36 Float • 135/150mm"),
                VehicleModelEntry("Escape 1 Disc", 2019, 2026, "ALUXX Alloy Commuter Hybrid • Carbon Fork • Hydraulic Disc")
            )
        ),
        VehicleMakeEntry(
            make = "Cannondale",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("SuperSix EVO 3", 2023, 2026, "Carbon Aero All-Rounder • Shimano 105 Di2 12-Speed"),
                VehicleModelEntry("Topstone Carbon 3", 2021, 2026, "Kingpin Rear Suspension Gravel • Shimano GRX 610/820"),
                VehicleModelEntry("Scalpel HT Carbon 4", 2022, 2026, "XC Race Hardtail • RockShox SID SL 100mm • 29er"),
                VehicleModelEntry("Quick CX 1", 2020, 2026, "All-Road Fitness • Suntour NEX Lockout Fork • Shimano Deore")
            )
        ),
        VehicleMakeEntry(
            make = "Scott",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Addict RC 20", 2021, 2026, "HMX Carbon Road • SRAM Force eTap AXS • Syncros Creston"),
                VehicleModelEntry("Speedster Gravel 30", 2021, 2026, "Double-Butted Alloy Gravel • Shimano GRX RX400 • 45mm Tyres"),
                VehicleModelEntry("Spark 910", 2022, 2026, "Integrated Hidden Shock XC/Trail MTB • Fox 34 Performance"),
                VehicleModelEntry("Metrix 20", 2020, 2026, "Flat-Bar Endurance Hybrid • Shimano Tiagra Disc")
            )
        ),
        VehicleMakeEntry(
            make = "Canyon",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Aeroad CF SLX 7", 2022, 2026, "Pro-Level Aero Carbon • Shimano 105 Di2 • DT Swiss ARC 1600"),
                VehicleModelEntry("Ultimate CF SL 7", 2021, 2026, "Lightweight Carbon Climber • Shimano 105 12-Speed"),
                VehicleModelEntry("Grail CF SL 7", 2021, 2026, "Fast Carbon Gravel Race • Shimano GRX RX820 2x12"),
                VehicleModelEntry("Grizl CF SL 6 AXS", 2022, 2026, "Bikepacking & Rough Gravel • 50mm Tyre Clearance • SRAM Apex"),
                VehicleModelEntry("Neuron CF 8", 2021, 2026, "Carbon All-Mountain Trail • Fox 34 Performance 140mm")
            )
        ),
        VehicleMakeEntry(
            make = "Polygon / Marin",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Polygon Strattos S7D", 2020, 2026, "ACX Carbon Endurance Road • Shimano 105 Hydraulic"),
                VehicleModelEntry("Polygon Tambora G7", 2023, 2026, "Carbon Gravel Explorer • SRAM Apex • Flip-Chip Dropout"),
                VehicleModelEntry("Polygon Siskiu T8", 2021, 2026, "ALX Alloy Trail MTB • Fox 34 Rhythm 140mm • SLX 12-Speed"),
                VehicleModelEntry("Marin Gestalt X10", 2020, 2026, "Beyond-Road Gravel • MicroSHIFT Advent X 1x10 • Dropper Ready"),
                VehicleModelEntry("Marin Four Corners", 2018, 2026, "CrMo Steel Touring & Bikepacking • Utilitour Geometry")
            )
        ),
        VehicleMakeEntry(
            make = "Van Rysel / Triban / Rockrider",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Van Rysel NCR CF", 2023, 2026, "Full Carbon Neo-Racer Road • SRAM Rival AXS / Shimano Tiagra"),
                VehicleModelEntry("Triban RC 520 Gravel", 2019, 2026, "6061 T6 Alloy Endurance • Shimano 105 • Carbon Fork"),
                VehicleModelEntry("Rockrider XC 500", 2021, 2026, "Boost 29er Hardtail MTB • RockShox Reba RL • SRAM GX Eagle"),
                VehicleModelEntry("Riverside Touring 920", 2021, 2026, "Expedition Bikepacking 29er • SRAM Rival 1 • Dynamo Hub")
            )
        ),
        VehicleMakeEntry(
            make = "Firefox / Brompton / Bianchi",
            type = VehicleType.BICYCLE,
            models = listOf(
                VehicleModelEntry("Bianchi Oltre Comp", 2023, 2026, "Celeste Aero Carbon • Shimano Ultegra Di2 • Velomann 50mm"),
                VehicleModelEntry("Brompton C Line Explore", 2018, 2026, "Hand-Brazed Steel Folding • 6-Speed • Urban & Multimodal"),
                VehicleModelEntry("Firefox Tremor X 29", 2021, 2026, "Alloy Trail Hardtail • Lockout Suspension • 21-Speed"),
                VehicleModelEntry("Montra Madrock 29", 2019, 2026, "6061 Alloy Trail MTB • Mechanical Disc • 100mm Fork")
            )
        )
    )

    fun makesFor(type: VehicleType): List<String> =
        entries.filter { it.type == type }.map { it.make }

    fun modelsFor(type: VehicleType, make: String, year: Int? = null): List<VehicleModelEntry> {
        val allForMake = entries
            .firstOrNull { it.type == type && it.make.equals(make, ignoreCase = true) }
            ?.models
            ?: emptyList()
        if (year == null) return allForMake
        val inYear = allForMake.filter { year in it.yearFrom..it.yearTo }
        return inYear.ifEmpty { allForMake }
    }

    fun yearsFor(type: VehicleType, make: String, model: String): List<Int> {
        val entry = entries
            .firstOrNull { it.type == type && it.make.equals(make, ignoreCase = true) }
            ?.models
            ?.firstOrNull { it.model.equals(model, ignoreCase = true) }
        val from = entry?.yearFrom ?: MIN_YEAR
        val to = entry?.yearTo ?: MAX_YEAR
        return (to downTo from).toList()
    }

    fun findModel(type: VehicleType, make: String, model: String): VehicleModelEntry? =
        entries
            .firstOrNull { it.type == type && it.make.equals(make, ignoreCase = true) }
            ?.models
            ?.firstOrNull { it.model.equals(model, ignoreCase = true) }
}
