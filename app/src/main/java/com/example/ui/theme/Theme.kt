package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AetherDarkColorScheme = darkColorScheme(
    primary = AetherCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = AetherCyanDark,
    onPrimaryContainer = TextPrimary,
    secondary = CrimsonStrike,
    onSecondary = TextPrimary,
    secondaryContainer = CrimsonDark,
    onSecondaryContainer = TextPrimary,
    tertiary = SolarGold,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianOutline,
    error = CrimsonStrike,
    onError = TextPrimary
)

@Composable
fun AetherClashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AetherDarkColorScheme,
        typography = AetherTypography,
        content = content
    )
}
