package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AetherCyan

/**
 * Adds a high-contrast focus ring when an interactive card, chip, or button receives
 * keyboard or gamepad D-pad focus. Place before `.clickable(...)` so Compose renders
 * the ring cleanly around focused elements.
 */
fun Modifier.menuFocusableCard(
    accent: Color = AetherCyan,
    shape: Shape = RoundedCornerShape(10.dp),
    strokeWidth: Dp = 2.5.dp
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { isFocused = it.isFocused }
        .border(
            width = if (isFocused) strokeWidth else 0.dp,
            color = if (isFocused) accent else Color.Transparent,
            shape = shape
        )
}
