package com.example.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

/**
 * Width-based Material 3 adaptive size classification derived from container constraints
 * (never from hardcoded LocalConfiguration pixel math).
 */
enum class AetherWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun classifyWidthDp(widthDp: Float): AetherWindowWidthClass = when {
    widthDp < 600f -> AetherWindowWidthClass.COMPACT
    widthDp < 840f -> AetherWindowWidthClass.MEDIUM
    else -> AetherWindowWidthClass.EXPANDED
}

fun classifyWidth(width: Dp): AetherWindowWidthClass = classifyWidthDp(width.value)

fun isPortraitContainer(widthDp: Float, heightDp: Float): Boolean =
    widthDp > 0f && heightDp > 0f && heightDp > widthDp * 1.05f

fun shouldUseNavRail(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 840f || (widthDp >= 600f && !isPortraitContainer(widthDp, heightDp))

/**
 * Computes a clamped column count from available container width so grids keep their
 * canonical layout on standard landscape screens while adapting to narrower split-screen panes.
 */
internal fun computeAdaptiveGridColumns(
    availableWidthDp: Float,
    minCellWidthDp: Float,
    spacingDp: Float,
    minColumns: Int = 2,
    maxColumns: Int = 4
): Int {
    val safeMin = minColumns.coerceAtLeast(1)
    val safeMax = maxColumns.coerceAtLeast(safeMin)
    if (availableWidthDp <= 0f || minCellWidthDp <= 0f) return safeMin
    val step = minCellWidthDp + spacingDp.coerceAtLeast(0f)
    if (step <= 0f) return safeMin
    val raw = floor((availableWidthDp + spacingDp.coerceAtLeast(0f)) / step).toInt()
    return raw.coerceIn(safeMin, safeMax)
}

/**
 * Returns true when a split-screen or narrow container should stack two-column panes vertically
 * rather than squeezing controls below readable widths.
 */
internal fun shouldStackPanes(
    availableWidthDp: Float,
    breakpointDp: Float = 600f
): Boolean = availableWidthDp in 0.1f..<breakpointDp
