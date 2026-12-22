package com.example.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Centralized spacing, radius, stroke, elevation, and touch-target tokens for Aether Clash.
 */
object AetherDimens {
    // 8.dp grid spacing scale
    val Space2 = 2.dp
    val Space4 = 4.dp
    val Space6 = 6.dp
    val Space8 = 8.dp
    val Space10 = 10.dp
    val Space12 = 12.dp
    val Space14 = 14.dp
    val Space16 = 16.dp
    val Space20 = 20.dp
    val Space24 = 24.dp
    val Space32 = 32.dp

    // Minimum accessible interactive touch target
    val MinTouchTarget = 48.dp

    // Surface & border strokes
    val StrokeHairline = 0.75.dp
    val StrokeThin = 1.dp
    val StrokeMedium = 1.5.dp
    val StrokeFocus = 2.dp
    val StrokeAccent = 2.5.dp

    // Corner radii aligned with AetherShapes
    val RadiusXs = 4.dp
    val RadiusSm = 8.dp
    val RadiusMd = 12.dp
    val RadiusLg = 16.dp
    val RadiusXl = 24.dp
    val RadiusPill = 999.dp

    // Canonical layout measurements
    val ScreenHorizontalPadding = 16.dp
    val ScreenVerticalPadding = 12.dp
    val CardPaddingCompact = 10.dp
    val CardPaddingStandard = 14.dp
    val CardPaddingLarge = 18.dp
    val NavRailWidth = 84.dp
    val MaxContentWidth = 960.dp
    val MaxModalWidth = 760.dp
    val MaxFormWidth = 600.dp

    // Elevation tokens
    val ElevationNone = 0.dp
    val ElevationCard = 4.dp
    val ElevationOverlay = 8.dp
    val ElevationModal = 12.dp
}
