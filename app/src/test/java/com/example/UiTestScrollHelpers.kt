package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput

/**
 * Scrolls a Compose node into the visible viewport using raw touch gestures instead of
 * [androidx.compose.ui.test.performScrollTo], which can block indefinitely when
 * `mainClock.autoAdvance = false` on screens with infinite animations.
 */
internal fun ComposeTestRule.scrollTagIntoView(
    tag: String,
    fallbackXFraction: Float = 0.5f,
    maxDrags: Int = 12,
    pump: (Long) -> Unit
) {
    val rootBounds = onRoot().fetchSemanticsNode().boundsInRoot
    val margin = 12f
    repeat(maxDrags) {
        val node = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()
        val b = node?.boundsInRoot
        if (b != null && b.width > 0f && b.height > 0f) {
            if (b.top >= rootBounds.top + margin && b.bottom <= rootBounds.bottom - margin) {
                return
            }
            val dragX = b.center.x.coerceIn(rootBounds.left + 16f, rootBounds.right - 16f)
            val targetCenterY = (rootBounds.top + rootBounds.bottom) * 0.5f
            val dy = (targetCenterY - b.center.y)
                .coerceIn(-rootBounds.height * 0.55f, rootBounds.height * 0.55f)
            val startY = if (dy < 0f) rootBounds.bottom * 0.78f else rootBounds.bottom * 0.25f
            onRoot().performTouchInput {
                down(Offset(dragX, startY))
                moveBy(Offset(0f, dy))
                advanceEventTime(200L)
                up()
            }
        } else {
            val dragX = (rootBounds.left + rootBounds.width * fallbackXFraction)
                .coerceIn(rootBounds.left + 16f, rootBounds.right - 16f)
            onRoot().performTouchInput {
                down(Offset(dragX, rootBounds.bottom * 0.78f))
                moveBy(Offset(0f, -rootBounds.height * 0.45f))
                advanceEventTime(200L)
                up()
            }
        }
        pump(200L)
    }
}

internal fun ComposeTestRule.scrollTagIntoViewAndClick(
    tag: String,
    fallbackXFraction: Float = 0.5f,
    maxDrags: Int = 12,
    pump: (Long) -> Unit
) {
    scrollTagIntoView(tag = tag, fallbackXFraction = fallbackXFraction, maxDrags = maxDrags, pump = pump)
    onNodeWithTag(tag).assertExists().performClick()
}
