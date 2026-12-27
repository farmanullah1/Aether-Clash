package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianOutline

/**
 * Shared minimal hairline border helpers to keep cards, pills, and modals calm
 * and visually lightweight over the live 3D arena and bundled artwork.
 */
object MinimalSurfaceTokens {
    val HairlineWidth = 0.5.dp
    val AccentWidth = 0.75.dp

    fun hairline(color: Color, alpha: Float = 0.45f): BorderStroke =
        BorderStroke(HairlineWidth, color.copy(alpha = alpha))

    fun selectable(
        selected: Boolean,
        accent: Color,
        inactiveColor: Color = ObsidianOutline,
        activeAlpha: Float = 0.78f,
        inactiveAlpha: Float = 0.42f
    ): BorderStroke = BorderStroke(
        width = if (selected) AccentWidth else HairlineWidth,
        color = if (selected) accent.copy(alpha = activeAlpha) else inactiveColor.copy(alpha = inactiveAlpha)
    )
}
