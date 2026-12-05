package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class RideCircleThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    ASPHALT_EMBER(
        id = "asphalt_ember",
        displayName = "Asphalt & Ember",
        subtitle = "Obsidian dark with burnt orange accent",
        isDark = true
    ),
    DAYLIGHT_TRAIL(
        id = "daylight_trail",
        displayName = "Daylight Trail",
        subtitle = "Sun-glare friendly warm chalk & terracotta (Default)",
        isDark = false
    ),
    TRACK_CRIMSON(
        id = "track_crimson",
        displayName = "Tarmac & Telemetry",
        subtitle = "True OLED black with racing crimson & cyan",
        isDark = true
    ),
    HERITAGE_BRASS(
        id = "heritage_brass",
        displayName = "Heritage & Brass",
        subtitle = "British racing green with copper & brushed brass",
        isDark = true
    ),
    MONSOON_SLATE(
        id = "monsoon_slate",
        displayName = "Monsoon & Ghats",
        subtitle = "Storm slate with alpine teal & fog-lamp amber",
        isDark = true
    )
}

data class RideCirclePalette(
    val isDark: Boolean,
    val asphaltBlack: Color,
    val charcoalSurface: Color,
    val elevatedCard: Color,
    val elevatedCardHigh: Color,
    val subtleBorder: Color,
    val rideOrange: Color,
    val rideOrangeBright: Color,
    val rideOrangeDim: Color,
    val rideAmber: Color,
    val rideAmberDim: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val statusGreen: Color,
    val statusGreenDim: Color,
    val statusRed: Color,
    val statusRedDim: Color,
    val statusBlue: Color,
    val statusBlueDim: Color
)

fun paletteFor(preset: RideCircleThemePreset): RideCirclePalette = when (preset) {
    RideCircleThemePreset.ASPHALT_EMBER -> RideCirclePalette(
        isDark = true,
        asphaltBlack = Color(0xFF0B0D11),
        charcoalSurface = Color(0xFF13161D),
        elevatedCard = Color(0xFF1B1F29),
        elevatedCardHigh = Color(0xFF232836),
        subtleBorder = Color(0xFF2D3343),
        rideOrange = Color(0xFFFF6B1A),
        rideOrangeBright = Color(0xFFFF8542),
        rideOrangeDim = Color(0xFF3A1E10),
        rideAmber = Color(0xFFFFB020),
        rideAmberDim = Color(0xFF36270B),
        textPrimary = Color(0xFFF4F6FA),
        textSecondary = Color(0xFFA0A8BA),
        textMuted = Color(0xFF6B7385),
        statusGreen = Color(0xFF22C55E),
        statusGreenDim = Color(0xFF0E2C1B),
        statusRed = Color(0xFFEF4444),
        statusRedDim = Color(0xFF351316),
        statusBlue = Color(0xFF38BDF8),
        statusBlueDim = Color(0xFF0E2A3A)
    )

    RideCircleThemePreset.DAYLIGHT_TRAIL -> RideCirclePalette(
        isDark = false,
        asphaltBlack = Color(0xFFF4F1EA),
        charcoalSurface = Color(0xFFFFFFFF),
        elevatedCard = Color(0xFFFFFFFF),
        elevatedCardHigh = Color(0xFFEAE5DC),
        subtleBorder = Color(0xFFD5CEC0),
        rideOrange = Color(0xFFD94E04),
        rideOrangeBright = Color(0xFFB83E00),
        rideOrangeDim = Color(0xFFFFE5D6),
        rideAmber = Color(0xFFB45309),
        rideAmberDim = Color(0xFFFEF3C7),
        textPrimary = Color(0xFF14171D),
        textSecondary = Color(0xFF4B5563),
        textMuted = Color(0xFF6B7280),
        statusGreen = Color(0xFF15803D),
        statusGreenDim = Color(0xFFDCFCE7),
        statusRed = Color(0xFFDC2626),
        statusRedDim = Color(0xFFFEE2E2),
        statusBlue = Color(0xFF0284C7),
        statusBlueDim = Color(0xFFE0F2FE)
    )

    RideCircleThemePreset.TRACK_CRIMSON -> RideCirclePalette(
        isDark = true,
        asphaltBlack = Color(0xFF000000),
        charcoalSurface = Color(0xFF0B0D11),
        elevatedCard = Color(0xFF13161D),
        elevatedCardHigh = Color(0xFF1D222D),
        subtleBorder = Color(0xFF272D3B),
        rideOrange = Color(0xFFE11D48),
        rideOrangeBright = Color(0xFFFB7185),
        rideOrangeDim = Color(0xFF3B0B19),
        rideAmber = Color(0xFF00E5FF),
        rideAmberDim = Color(0xFF092A33),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        textMuted = Color(0xFF64748B),
        statusGreen = Color(0xFF22C55E),
        statusGreenDim = Color(0xFF0E2C1B),
        statusRed = Color(0xFFF43F5E),
        statusRedDim = Color(0xFF3B0B19),
        statusBlue = Color(0xFF00E5FF),
        statusBlueDim = Color(0xFF092A33)
    )

    RideCircleThemePreset.HERITAGE_BRASS -> RideCirclePalette(
        isDark = true,
        asphaltBlack = Color(0xFF0B1410),
        charcoalSurface = Color(0xFF111E18),
        elevatedCard = Color(0xFF182921),
        elevatedCardHigh = Color(0xFF21372D),
        subtleBorder = Color(0xFF2D493C),
        rideOrange = Color(0xFFB4691E),
        rideOrangeBright = Color(0xFFE0A95B),
        rideOrangeDim = Color(0xFF33210D),
        rideAmber = Color(0xFFE5B96D),
        rideAmberDim = Color(0xFF352A11),
        textPrimary = Color(0xFFF3EAD8),
        textSecondary = Color(0xFFB3C0B6),
        textMuted = Color(0xFF7A8C80),
        statusGreen = Color(0xFF34D399),
        statusGreenDim = Color(0xFF0D2E22),
        statusRed = Color(0xFFEF4444),
        statusRedDim = Color(0xFF3B1517),
        statusBlue = Color(0xFF60A5FA),
        statusBlueDim = Color(0xFF12263F)
    )

    RideCircleThemePreset.MONSOON_SLATE -> RideCirclePalette(
        isDark = true,
        asphaltBlack = Color(0xFF0C141A),
        charcoalSurface = Color(0xFF121E26),
        elevatedCard = Color(0xFF192833),
        elevatedCardHigh = Color(0xFF223544),
        subtleBorder = Color(0xFF2E4556),
        rideOrange = Color(0xFF0D9488),
        rideOrangeBright = Color(0xFF2DD4BF),
        rideOrangeDim = Color(0xFF0E2F2D),
        rideAmber = Color(0xFFFFA62B),
        rideAmberDim = Color(0xFF36240B),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF9FB3C8),
        textMuted = Color(0xFF6B8196),
        statusGreen = Color(0xFF22C55E),
        statusGreenDim = Color(0xFF0E2C1B),
        statusRed = Color(0xFFEF4444),
        statusRedDim = Color(0xFF351316),
        statusBlue = Color(0xFF38BDF8),
        statusBlueDim = Color(0xFF0E2A3A)
    )
}

var activeRideCirclePalette by mutableStateOf(paletteFor(RideCircleThemePreset.DAYLIGHT_TRAIL))

// Dynamic palette-backed semantic tokens (automatically recompose & redraw Canvas on theme change)
val AsphaltBlack: Color get() = activeRideCirclePalette.asphaltBlack
val CharcoalSurface: Color get() = activeRideCirclePalette.charcoalSurface
val ElevatedCard: Color get() = activeRideCirclePalette.elevatedCard
val ElevatedCardHigh: Color get() = activeRideCirclePalette.elevatedCardHigh
val SubtleBorder: Color get() = activeRideCirclePalette.subtleBorder

val RideOrange: Color get() = activeRideCirclePalette.rideOrange
val RideOrangeBright: Color get() = activeRideCirclePalette.rideOrangeBright
val RideOrangeDim: Color get() = activeRideCirclePalette.rideOrangeDim
val RideAmber: Color get() = activeRideCirclePalette.rideAmber
val RideAmberDim: Color get() = activeRideCirclePalette.rideAmberDim

val TextPrimary: Color get() = activeRideCirclePalette.textPrimary
val TextSecondary: Color get() = activeRideCirclePalette.textSecondary
val TextMuted: Color get() = activeRideCirclePalette.textMuted

val StatusGreen: Color get() = activeRideCirclePalette.statusGreen
val StatusGreenDim: Color get() = activeRideCirclePalette.statusGreenDim
val StatusRed: Color get() = activeRideCirclePalette.statusRed
val StatusRedDim: Color get() = activeRideCirclePalette.statusRedDim
val StatusBlue: Color get() = activeRideCirclePalette.statusBlue
val StatusBlueDim: Color get() = activeRideCirclePalette.statusBlueDim
