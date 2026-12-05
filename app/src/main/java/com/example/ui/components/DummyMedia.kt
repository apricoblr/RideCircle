package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.ui.theme.*
import kotlin.math.abs

data class DummyPhotoSpec(
    @DrawableRes val drawableRes: Int,
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val tintOverlay: Color = Color.Transparent,
    val tintAlpha: Float = 0f,
    val badgeIcon: ImageVector? = null,
    val badgeLabel: String? = null
)

data class DummyAvatarSpec(
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val icon: ImageVector
)

object DummyMediaResolver {

    private val imgAdv = R.drawable.img_adv_mountain_ride_1794644674324
    private val imgBicycleTrail = R.drawable.img_bicycle_trail_1794993510995
    private val imgBicycleShop = R.drawable.img_bicycle_shop_1794993511075
    private val imgTrack = R.drawable.img_track_sport_bike_1794644673254
    private val imgGear = R.drawable.img_riding_gear_kit_1794644673615
    private val imgGarage = R.drawable.img_garage_workshop_1794644675315

    fun isLocalDummyUri(url: String): Boolean =
        url.startsWith("rc://") || url.contains("picsum.photos/seed/")

    fun extractKey(url: String): String {
        val raw = when {
            url.startsWith("rc://") -> url.removePrefix("rc://")
            url.contains("picsum.photos/seed/") -> url
                .substringAfter("picsum.photos/seed/")
                .substringBefore("/")
            else -> url
        }
        return raw.lowercase()
    }

    fun resolvePhoto(url: String, contentDescription: String = ""): DummyPhotoSpec {
        val key = extractKey(url)
        val desc = contentDescription.lowercase()
        val combined = "$key $desc"

        // ---- Club Franchise Merch, Giveaways & Freebies ----
        return when {
            "merch_tshirt" in combined || "t-shirt" in combined || "crewneck" in combined ||
                "polo" in combined || "tee" in combined || "merch_jersey" in combined || "jersey" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.65f,
                panX = 0.24f,
                panY = -0.05f,
                tintOverlay = if ("jersey" in combined) Color(0xFFEA580C) else Color(0xFF0F172A),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Checkroom,
                badgeLabel = if ("jersey" in combined) "Club Jersey" else "Club T-Shirt"
            )
            "merch_cap" in combined || "snapback" in combined || "trucker" in combined ||
                "dad hat" in combined || "beanie" in combined || "cap" in combined || "hat" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.75f,
                panX = 0.12f,
                panY = -0.22f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.SportsMotorsports,
                badgeLabel = "Club Hat / Cap"
            )
            "merch_keychain" in combined || "keychain" in combined || "keyring" in combined ||
                "key tag" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 2.0f,
                panX = -0.22f,
                panY = 0.12f,
                tintOverlay = Color(0xFF0369A1),
                tintAlpha = 0.18f,
                badgeIcon = Icons.Default.VpnKey,
                badgeLabel = "Club Keychain"
            )
            "merch_patch" in combined || "patch" in combined || "decal" in combined ||
                "sticker" in combined || "badge" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.85f,
                panX = -0.15f,
                panY = 0.08f,
                tintOverlay = Color(0xFF7C3AED),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.AutoAwesome,
                badgeLabel = "Patch & Decal"
            )
            "merch_accessory" in combined || "flask" in combined || "sipper" in combined ||
                "bandana" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.6f,
                panX = -0.18f,
                panY = -0.14f,
                tintOverlay = Color(0xFF047857),
                tintAlpha = 0.18f,
                badgeIcon = Icons.Default.CardGiftcard,
                badgeLabel = "Club Accessory"
            )

            // ---- Exact Gear & Spares Crops / Badges ----
            "gear_helmet_adv" in combined || "dual-sport" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.95f,
                panX = -0.20f,
                panY = -0.25f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.SportsMotorsports,
                badgeLabel = "ADV Peak Helmet"
            )
            "gear_helmet_track" in combined || "race visor" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 2.0f,
                panX = 0.24f,
                panY = -0.18f,
                tintOverlay = Color(0xFFB91C1C),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.SportsMotorsports,
                badgeLabel = "Track Race Helmet"
            )
            "helmet" in combined || "shoei" in combined || "agv" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.95f,
                panX = 0.38f,
                panY = 0.34f,
                badgeIcon = Icons.Default.SportsMotorsports,
                badgeLabel = "Carbon Helmet"
            )
            "gear_jacket_touring" in combined || "all-season" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.75f,
                panX = 0.08f,
                panY = -0.10f,
                tintOverlay = Color(0xFF0F766E),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Checkroom,
                badgeLabel = "Touring Shell"
            )
            "gear_jacket_leather" in combined || "leather" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.80f,
                panX = -0.14f,
                panY = 0.06f,
                tintOverlay = Color(0xFF7C2D12),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Checkroom,
                badgeLabel = "Track Leather"
            )
            "jacket" in combined || "mesh" in combined || "rynox" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.85f,
                panX = 0.28f,
                panY = -0.04f,
                badgeIcon = Icons.Default.Checkroom,
                badgeLabel = "Mesh Jacket"
            )
            "gear_gloves_mesh" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 2.05f,
                panX = 0.06f,
                panY = -0.36f,
                tintOverlay = Color(0xFF0284C7),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.PanTool,
                badgeLabel = "Street Mesh Gloves"
            )
            "gear_gloves_adv" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.90f,
                panX = 0.22f,
                panY = 0.12f,
                tintOverlay = Color(0xFF047857),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.PanTool,
                badgeLabel = "ADV Gloves"
            )
            "glove" in combined || "gauntlet" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 2.15f,
                panX = -0.02f,
                panY = -0.45f,
                badgeIcon = Icons.Default.PanTool,
                badgeLabel = "Full Gauntlet"
            )
            "gear_boots_track" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.95f,
                panX = -0.18f,
                panY = 0.22f,
                tintOverlay = Color(0xFF991B1B),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Hiking,
                badgeLabel = "Track Race Boots"
            )
            "gear_boots_urban" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.85f,
                panX = 0.20f,
                panY = 0.20f,
                tintOverlay = Color(0xFF475569),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Hiking,
                badgeLabel = "Urban Boots"
            )
            "boot" in combined || "forma" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.85f,
                panX = -0.35f,
                panY = -0.02f,
                badgeIcon = Icons.Default.Hiking,
                badgeLabel = "ADV Dry Boots"
            )
            "gear_intercom_speakers" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.65f,
                panX = 0.26f,
                panY = 0.22f,
                tintOverlay = Color(0xFF0369A1),
                tintAlpha = 0.18f,
                badgeIcon = Icons.Default.Headphones,
                badgeLabel = "HD Speaker Kit"
            )
            "gear_intercom_pod" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.75f,
                panX = 0.12f,
                panY = -0.16f,
                tintOverlay = Color(0xFF0E7490),
                tintAlpha = 0.18f,
                badgeIcon = Icons.Default.Bluetooth,
                badgeLabel = "Slim Comm Pod"
            )
            "sena" in combined || "intercom" in combined || "bluetooth" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.45f,
                panX = 0.15f,
                panY = 0.15f,
                tintOverlay = Color(0xFF0E7490),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Bluetooth,
                badgeLabel = "Mesh Intercom"
            )
            "gear_camera_360" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.60f,
                panX = -0.26f,
                panY = -0.18f,
                tintOverlay = Color(0xFF4338CA),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.CameraEnhance,
                badgeLabel = "360° Tail Rig"
            )
            "gear_camera_bar" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.75f,
                panX = 0.18f,
                panY = -0.12f,
                tintOverlay = Color(0xFF1E40AF),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Videocam,
                badgeLabel = "Bar Telemetry Cam"
            )
            "gopro" in combined || "camera" in combined || "chin mount" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.55f,
                panX = 0.20f,
                panY = 0.18f,
                tintOverlay = Color(0xFF1D4ED8),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Videocam,
                badgeLabel = "Chin Mount Cam"
            )
            "gear_luggage_tankbag" in combined || "tankbag" in combined || "tank bag" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.95f,
                panX = -0.08f,
                panY = -0.18f,
                tintOverlay = Color(0xFF0F766E),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Luggage,
                badgeLabel = "Tank Bag"
            )
            "gear_luggage_panniers" in combined || "pannier" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.70f,
                panX = -0.16f,
                panY = 0.10f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Luggage,
                badgeLabel = "Touring Panniers"
            )
            "luggage" in combined || "tailbag" in combined || "topbox" in combined ||
                "top box" in combined || "saddle" in combined || "givi" in combined || "viaterra" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.80f,
                panX = 0.18f,
                panY = -0.26f,
                badgeIcon = Icons.Default.Luggage,
                badgeLabel = "Touring Tailbag"
            )
            "brembo" in combined || "brake" in combined || "caliper" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.95f,
                panX = 0.22f,
                panY = -0.28f,
                tintOverlay = Color(0xFFB91C1C),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.DiscFull,
                badgeLabel = "Braking Spares"
            )
            "exhaust" in combined || "akrapovic" in combined || "take-off" in combined || "acc_exhaust" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.85f,
                panX = -0.18f,
                panY = -0.25f,
                badgeIcon = Icons.Default.Speed,
                badgeLabel = "Exhaust System"
            )

            // ---- Vehicle & Bicycle Accessories Mock Pics ----
            "acc_crash_bars" in combined || "acc_protection_armor" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.80f,
                panX = -0.12f,
                panY = 0.14f,
                tintOverlay = Color(0xFF9A3412),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Shield,
                badgeLabel = "Crash Guard"
            )
            "acc_bash_plate" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.95f,
                panX = 0.14f,
                panY = 0.24f,
                tintOverlay = Color(0xFF475569),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Shield,
                badgeLabel = "Bash Plate"
            )
            "acc_handguards" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 2.05f,
                panX = 0.24f,
                panY = -0.18f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.PanTool,
                badgeLabel = "Handguards"
            )
            "acc_frame_guard" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.85f,
                panX = -0.14f,
                panY = 0.12f,
                tintOverlay = Color(0xFF047857),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Shield,
                badgeLabel = "Frame Guard"
            )
            "acc_aux_pods" in combined || "acc_lighting_electrical" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.95f,
                panX = -0.26f,
                panY = -0.06f,
                tintOverlay = Color(0xFFD97706),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Lightbulb,
                badgeLabel = "Aux Fog Pods"
            )
            "acc_led_headlight" in combined || "varia" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.85f,
                panX = 0.10f,
                panY = -0.18f,
                tintOverlay = Color(0xFF0284C7),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Lightbulb,
                badgeLabel = "Cycling Radar & Light"
            )
            "acc_wiring_horn" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.75f,
                panX = -0.24f,
                panY = 0.08f,
                tintOverlay = Color(0xFF0369A1),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.ElectricalServices,
                badgeLabel = "CANsmart Harness"
            )
            "acc_air_filter" in combined || "acc_ecu_tuner" in combined || "acc_exhaust_performance" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.90f,
                panX = 0.22f,
                panY = -0.14f,
                tintOverlay = Color(0xFFB91C1C),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Speed,
                badgeLabel = "Performance Mod"
            )
            "acc_mtb_fork" in combined || "acc_suspension_chassis" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.75f,
                panX = 0.18f,
                panY = 0.18f,
                tintOverlay = Color(0xFF047857),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Tune,
                badgeLabel = "MTB Fork & Dropper"
            )
            "acc_coilovers" in combined || "acc_steering_damper" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.85f,
                panX = 0.18f,
                panY = 0.16f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.Tune,
                badgeLabel = "Suspension Tuning"
            )
            "acc_bicycle_tyres" in combined || "acc_tyres_wheels" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.90f,
                panX = -0.22f,
                panY = 0.20f,
                tintOverlay = Color(0xFF78350F),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.TireRepair,
                badgeLabel = "Tubeless Tyres"
            )
            "acc_carbon_wheels" in combined || "zipp" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.85f,
                panX = -0.18f,
                panY = 0.16f,
                tintOverlay = Color(0xFF1E3A8A),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.PedalBike,
                badgeLabel = "Carbon Wheelset"
            )
            "acc_track_tyres" in combined || "acc_alloy_wheels" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.95f,
                panX = -0.22f,
                panY = 0.22f,
                tintOverlay = Color(0xFF1E3A8A),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.TireRepair,
                badgeLabel = "Sport Wheels & Tyres"
            )
            "acc_panniers" in combined || "acc_luggage_racks" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.75f,
                panX = 0.24f,
                panY = 0.10f,
                tintOverlay = Color(0xFF0F766E),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Luggage,
                badgeLabel = "ADV Panniers"
            )
            "acc_tail_rack" in combined || "acc_bikepacking" in combined || "ortlieb" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleTrail,
                zoom = 1.65f,
                panX = -0.10f,
                panY = -0.18f,
                tintOverlay = Color(0xFF0369A1),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.Luggage,
                badgeLabel = "Bikepacking Bag"
            )
            "acc_windscreen" in combined || "acc_comfort_seat" in combined || "acc_rearsets" in combined ||
                "acc_ergonomics_controls" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = 1.80f,
                panX = 0.08f,
                panY = -0.20f,
                tintOverlay = Color(0xFF7C3AED),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.PanTool,
                badgeLabel = "Cockpit & Ergo"
            )
            "acc_brake_caliper" in combined || "acc_chain_sprocket" in combined || "acc_braided_lines" in combined ||
                "acc_braking_drivetrain" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 2.0f,
                panX = 0.28f,
                panY = 0.12f,
                tintOverlay = Color(0xFFB91C1C),
                tintAlpha = 0.15f,
                badgeIcon = Icons.Default.DiscFull,
                badgeLabel = "Brakes & Drivetrain"
            )
            "acc_phone_mount" in combined || "acc_cyclocomp" in combined || "acc_dashcam" in combined ||
                "acc_navigation_mount" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.75f,
                panX = -0.04f,
                panY = -0.22f,
                tintOverlay = Color(0xFF0284C7),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Navigation,
                badgeLabel = "GPS & Cockpit"
            )
            "acc_multitool" in combined || "acc_bike_lock" in combined || "acc_air_compressor" in combined ||
                "acc_recovery_offroad" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.70f,
                panX = 0.14f,
                panY = 0.10f,
                tintOverlay = Color(0xFF065F46),
                tintAlpha = 0.16f,
                badgeIcon = Icons.Default.Build,
                badgeLabel = "Trail Tool & Pump"
            )
            "acc_tail_tidy" in combined || "acc_ppf_wrap" in combined || "acc_bar_tape" in combined ||
                "acc_styling_detailing" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.70f,
                panX = -0.14f,
                panY = -0.16f,
                tintOverlay = Color(0xFFEA580C),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.AutoAwesome,
                badgeLabel = "Bar Tape & Care"
            )

            // ---- Partner Products, Stores, Showrooms & Workshops ----
            "prod_riding_gear" in combined || "orion" in combined || "bikenbiker" in combined -> DummyPhotoSpec(
                drawableRes = imgGear,
                zoom = 1.45f,
                panX = 0.08f,
                panY = -0.05f,
                badgeIcon = Icons.Default.Storefront,
                badgeLabel = if ("bikenbiker" in combined) "Gear & Mods Store" else "Riding Gear Store"
            )
            "prod_vehicle_accessory" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.75f,
                panX = -0.10f,
                panY = 0.08f,
                tintOverlay = Color(0xFF9A3412),
                tintAlpha = 0.12f,
                badgeIcon = Icons.Default.Extension,
                badgeLabel = "Vehicle Accessory"
            )
            "prod_fluids_care" in combined || "motul" in combined || "lube" in combined || "oil" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.80f,
                panX = 0.18f,
                panY = 0.14f,
                tintOverlay = Color(0xFF0369A1),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.WaterDrop,
                badgeLabel = "Oils & Care"
            )
            "bums" in combined || "cycle_studio" in combined || "bicycle_shop" in combined ||
                "gar_bicycle" in combined || "malabar" in combined || "rajputana" in combined -> DummyPhotoSpec(
                drawableRes = imgBicycleShop,
                zoom = 1.25f,
                panX = 0.0f,
                panY = 0.0f,
                badgeIcon = Icons.Default.PedalBike,
                badgeLabel = "Cycle Studio & Workshop"
            )
            "showroom" in combined || "keerthi" in combined || "company_store" in combined || "autocraft" in combined -> DummyPhotoSpec(
                drawableRes = if ("autocraft" in combined) imgBicycleShop else imgTrack,
                zoom = 1.35f,
                panX = -0.06f,
                panY = -0.04f,
                tintOverlay = Color(0xFFB45309),
                tintAlpha = 0.10f,
                badgeIcon = Icons.Default.TwoWheeler,
                badgeLabel = "Moto & Cycle Showroom"
            )
            "rev_fitment" in combined || "rev_service" in combined || "rev_delivery" in combined -> DummyPhotoSpec(
                drawableRes = if ("delivery" in combined) imgTrack else imgGarage,
                zoom = 1.60f,
                panX = 0.08f,
                panY = -0.06f,
                badgeIcon = Icons.Default.Verified,
                badgeLabel = "Customer Photo"
            )
            "madhus" in combined || "tyre" in combined || "alignment" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 2.15f,
                panX = -0.52f,
                panY = 0.0f,
                badgeIcon = Icons.Default.TireRepair,
                badgeLabel = "Tyres & Wheel Truing"
            )
            "detail" in combined || "ceramic" in combined || "ppf" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = 1.65f,
                panX = 0.04f,
                panY = -0.18f,
                tintOverlay = Color(0xFF0284C7),
                tintAlpha = 0.14f,
                badgeIcon = Icons.Default.AutoAwesome,
                badgeLabel = "Ceramic & PPF"
            )
            "tow" in combined || "flatbed" in combined || "rescue" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = 1.35f,
                panX = 0.10f,
                panY = -0.05f,
                tintOverlay = Color(0xFF991B1B),
                tintAlpha = 0.18f,
                badgeIcon = Icons.Default.LocalShipping,
                badgeLabel = "24x7 Sag & Recovery"
            )
            "gar_highlander" in combined || "garage_wrench" in combined || "gar_pune" in combined ||
                "gar_chd" in combined || "gar_chennai" in combined || "gar/" in combined ||
                "gar_" in combined || "garage" in combined || "workshop" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = if ("pune" in combined || "chennai" in combined) 1.55f else 1.25f,
                panX = if ("highlander" in combined || "wrench" in combined) 0.10f else -0.08f,
                panY = 0.04f,
                tintOverlay = if ("chd" in combined) Color(0xFF0369A1) else Color.Transparent,
                tintAlpha = if ("chd" in combined) 0.10f else 0f
            )

            // ---- Bicycles: Gravel, MTB, Road Peloton & Trail ----
            "bicycle" in combined || "cycle" in combined || "gravel" in combined || "mtb" in combined ||
                "peloton" in combined || "trek" in combined || "specialized" in combined || "giant" in combined ||
                "cannondale" in combined || "canyon" in combined || "polygon" in combined || "scott" in combined ||
                "brompton" in combined || "bianchi" in combined || "checkpoint" in combined || "tarmac" in combined ||
                "sakleshpur" in combined || "coorg" in combined || "sambhar" in combined || "dirt" in combined -> DummyPhotoSpec(
                drawableRes = if ("road" in combined || "tarmac" in combined || "peloton" in combined || "bianchi" in combined) imgBicycleShop else imgBicycleTrail,
                zoom = when {
                    "sambhar" in combined -> 1.40f
                    "coorg" in combined -> 1.30f
                    "tarmac" in combined || "road" in combined -> 1.25f
                    else -> 1.0f
                },
                panX = when {
                    "coorg" in combined -> 0.12f
                    else -> 0f
                },
                panY = if ("sambhar" in combined) -0.05f else 0f,
                tintOverlay = when {
                    "sambhar" in combined -> Color(0xFFD97706)
                    "sakleshpur" in combined -> Color(0xFF065F46)
                    "dirt" in combined -> Color(0xFF9A3412)
                    else -> Color.Transparent
                },
                tintAlpha = when {
                    "sambhar" in combined -> 0.20f
                    "sakleshpur" in combined -> 0.10f
                    "dirt" in combined -> 0.12f
                    else -> 0f
                }
            )

            // ---- Track / Sportbikes ----
            "track" in combined || "kari" in combined || "mmrt" in combined ||
                "sprinter" in combined || "rc390" in combined || "rc 390" in combined ||
                "zx4r" in combined || "zx-4r" in combined || "striple" in combined ||
                "street triple" in combined || "wheels" in combined -> DummyPhotoSpec(
                drawableRes = imgTrack,
                zoom = when {
                    "zx4r" in combined || "kari" in combined -> 1.75f
                    "rc390" in combined || "rc 390" in combined || "mmrt" in combined -> 1.70f
                    else -> 1.0f
                },
                panX = when {
                    "zx4r" in combined || "kari" in combined -> 0.25f
                    "rc390" in combined || "rc 390" in combined || "mmrt" in combined -> -0.22f
                    else -> 0f
                },
                panY = if ("zx4r" in combined || "rc390" in combined) -0.14f else 0f,
                tintOverlay = when {
                    "striple" in combined -> Color(0xFF7C2D12)
                    else -> Color.Transparent
                },
                tintAlpha = if ("striple" in combined) 0.12f else 0f
            )

            // ---- Classics / Cafe Racers / Coffee Meets / IBW ----
            "bullets" in combined || "int650" in combined || "interceptor" in combined ||
                "scrambler" in combined || "vintage" in combined || "classic" in combined ||
                "coffee" in combined || "ibw" in combined || "bonneville" in combined -> DummyPhotoSpec(
                drawableRes = imgGarage,
                zoom = when {
                    "int650" in combined || "scrambler" in combined -> 1.65f
                    "vintage" in combined || "classic" in combined -> 1.50f
                    else -> 1.25f
                },
                panX = if ("int650_2" in combined) -0.10f else 0.05f,
                panY = -0.12f,
                tintOverlay = when {
                    "coffee" in combined -> Color(0xFF92400E)
                    "ibw" in combined -> Color(0xFFEA580C)
                    else -> Color.Transparent
                },
                tintAlpha = if ("coffee" in combined || "ibw" in combined) 0.12f else 0f
            )

            // ---- Mountain Passes, Touring, ADV Bikes & Travelogues ----
            "himalayan" in combined || "him1" in combined || "him2" in combined || "him3" in combined ||
                "tiger" in combined || "r1250" in combined || "gs" in combined ||
                "cb500" in combined || "vstrom" in combined || "ktm390" in combined ||
                "ktm 390" in combined || "spiti" in combined || "atal" in combined ||
                "nandi" in combined || "tamhini" in combined || "brhills" in combined ||
                "alibaug" in combined || "chikmagalur" in combined || "ckm" in combined ||
                "kolli" in combined || "konkan" in combined || "munnar" in combined ||
                "mountain" in combined || "dawn" in combined || "hero" in combined -> DummyPhotoSpec(
                drawableRes = imgAdv,
                zoom = when {
                    "tiger" in combined || "him2" in combined || "ktm390" in combined -> 1.78f
                    "r1250" in combined || "him3" in combined -> 1.80f
                    "spiti" in combined || "ckm_d1" in combined -> 1.35f
                    "kolli" in combined || "tamhini" in combined -> 1.30f
                    else -> 1.0f
                },
                panX = when {
                    "tiger" in combined || "him2" in combined || "ktm390" in combined -> -0.32f
                    "r1250" in combined || "him3" in combined -> 0.16f
                    "spiti" in combined -> 0.12f
                    else -> 0f
                },
                panY = when {
                    "tiger" in combined || "r1250" in combined || "him2" in combined || "him3" in combined -> -0.25f
                    "spiti" in combined || "ckm_d1" in combined -> 0.14f
                    else -> 0f
                },
                tintOverlay = when {
                    "spiti" in combined || "atal" in combined -> Color(0xFF0284C7)
                    "munnar" in combined || "brhills" in combined || "tamhini" in combined -> Color(0xFF059669)
                    "konkan" in combined || "alibaug" in combined -> Color(0xFF0EA5E9)
                    else -> Color.Transparent
                },
                tintAlpha = when {
                    "spiti" in combined || "atal" in combined -> 0.16f
                    "munnar" in combined || "brhills" in combined || "tamhini" in combined -> 0.12f
                    "konkan" in combined || "alibaug" in combined -> 0.12f
                    else -> 0f
                }
            )

            // ---- Fallback for arbitrary ride albums / travelogue presets ----
            else -> {
                val pool = listOf(
                    DummyPhotoSpec(imgAdv, 1.0f, 0f, 0f),
                    DummyPhotoSpec(imgBicycleTrail, 1.0f, 0f, 0f),
                    DummyPhotoSpec(imgTrack, 1.0f, 0f, 0f),
                    DummyPhotoSpec(imgBicycleShop, 1.25f, 0f, 0f),
                    DummyPhotoSpec(imgGarage, 1.35f, 0.04f, -0.10f),
                    DummyPhotoSpec(imgAdv, 1.65f, -0.24f, -0.20f)
                )
                pool[abs(combined.hashCode()) % pool.size]
            }
        }
    }

    fun resolveAvatar(avatarUrl: String?, initials: String): DummyAvatarSpec? {
        if (avatarUrl.isNullOrBlank()) return null
        if (!isLocalDummyUri(avatarUrl)) return null
        val key = extractKey(avatarUrl)
        return when {
            "arjun" in key -> DummyAvatarSpec(Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFFED7AA), Icons.Default.TwoWheeler)
            "vikram" in key -> DummyAvatarSpec(Color(0xFFB45309), Color(0xFF451A03), Color(0xFFFDE68A), Icons.Default.Tour)
            "meera" in key -> DummyAvatarSpec(Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFECACA), Icons.Default.SportsScore)
            "kabir" in key -> DummyAvatarSpec(Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFFBAE6FD), Icons.Default.Terrain)
            "rohan" in key -> DummyAvatarSpec(Color(0xFF15803D), Color(0xFF14532D), Color(0xFFBBF7D0), Icons.Default.PedalBike)
            "ananya" in key -> DummyAvatarSpec(Color(0xFF16A34A), Color(0xFF064E3B), Color(0xFFA7F3D0), Icons.Default.Speed)
            "sid" in key -> DummyAvatarSpec(Color(0xFF0F766E), Color(0xFF134E4A), Color(0xFF99F6E4), Icons.Default.Landscape)
            "devika" in key -> DummyAvatarSpec(Color(0xFF9333EA), Color(0xFF4C1D95), Color(0xFFE9D5FF), Icons.Default.PhotoCamera)
            "karthik" in key -> DummyAvatarSpec(Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFDE68A), Icons.Default.Build)
            "zoya" in key -> DummyAvatarSpec(Color(0xFFDB2777), Color(0xFF831843), Color(0xFFFBCFE8), Icons.Default.Coffee)
            "pranav" in key -> DummyAvatarSpec(Color(0xFF2563EB), Color(0xFF1E3A8A), Color(0xFFBFDBFE), Icons.Default.MedicalServices)
            "harsh" in key -> DummyAvatarSpec(Color(0xFFC2410C), Color(0xFF431407), Color(0xFFFDBA74), Icons.Default.Explore)
            else -> {
                val palettes = listOf(
                    DummyAvatarSpec(RideOrange, RideOrangeDim, RideOrangeBright, Icons.Default.TwoWheeler),
                    DummyAvatarSpec(Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFFBAE6FD), Icons.Default.PedalBike),
                    DummyAvatarSpec(Color(0xFF0F766E), Color(0xFF134E4A), Color(0xFF99F6E4), Icons.Default.Terrain)
                )
                palettes[abs((key + initials).hashCode()) % palettes.size]
            }
        }
    }
}
