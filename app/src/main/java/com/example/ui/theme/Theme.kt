package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CloudCineDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = InkPrimary,
    secondary = CinemaAmber,
    onSecondary = OnCinemaAmber,
    secondaryContainer = CinemaAmberContainer,
    onSecondaryContainer = InkPrimary,
    tertiary = VerifiedEmerald,
    onTertiary = OnElectricCyan,
    tertiaryContainer = VerifiedEmeraldContainer,
    onTertiaryContainer = InkPrimary,
    error = CinemaRose,
    onError = InkPrimary,
    errorContainer = CinemaRoseContainer,
    onErrorContainer = InkPrimary,
    background = ObsidianBackground,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianOutline,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle
)

private val CloudCineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CloudCineTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CloudCineDarkColorScheme,
        typography = CloudCineTypography,
        shapes = CloudCineShapes,
        content = content
    )
}
