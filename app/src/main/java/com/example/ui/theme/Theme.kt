package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun RideCircleTheme(
    preset: RideCircleThemePreset = RideCircleThemePreset.DAYLIGHT_TRAIL,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(preset)
    activeRideCirclePalette = palette

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.rideOrange,
            onPrimary = Color.White,
            primaryContainer = palette.rideOrangeDim,
            onPrimaryContainer = palette.rideOrangeBright,
            secondary = palette.rideAmber,
            onSecondary = palette.asphaltBlack,
            secondaryContainer = palette.rideAmberDim,
            onSecondaryContainer = palette.rideAmber,
            tertiary = palette.statusBlue,
            onTertiary = palette.asphaltBlack,
            tertiaryContainer = palette.statusBlueDim,
            onTertiaryContainer = palette.statusBlue,
            background = palette.asphaltBlack,
            onBackground = palette.textPrimary,
            surface = palette.charcoalSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedCard,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.asphaltBlack,
            surfaceContainerLow = palette.charcoalSurface,
            surfaceContainer = palette.elevatedCard,
            surfaceContainerHigh = palette.elevatedCardHigh,
            outline = palette.subtleBorder,
            outlineVariant = palette.subtleBorder.copy(alpha = 0.6f),
            error = palette.statusRed,
            onError = Color.White,
            errorContainer = palette.statusRedDim,
            onErrorContainer = palette.statusRed
        )
    } else {
        lightColorScheme(
            primary = palette.rideOrange,
            onPrimary = Color.White,
            primaryContainer = palette.rideOrangeDim,
            onPrimaryContainer = palette.rideOrangeBright,
            secondary = palette.rideAmber,
            onSecondary = Color.White,
            secondaryContainer = palette.rideAmberDim,
            onSecondaryContainer = palette.rideAmber,
            tertiary = palette.statusBlue,
            onTertiary = Color.White,
            tertiaryContainer = palette.statusBlueDim,
            onTertiaryContainer = palette.statusBlue,
            background = palette.asphaltBlack,
            onBackground = palette.textPrimary,
            surface = palette.charcoalSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.elevatedCardHigh,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.charcoalSurface,
            surfaceContainerLow = palette.asphaltBlack,
            surfaceContainer = palette.elevatedCard,
            surfaceContainerHigh = palette.elevatedCardHigh,
            outline = palette.subtleBorder,
            outlineVariant = palette.subtleBorder.copy(alpha = 0.6f),
            error = palette.statusRed,
            onError = Color.White,
            errorContainer = palette.statusRedDim,
            onErrorContainer = palette.statusRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RideCircleTypography,
        content = content
    )
}
