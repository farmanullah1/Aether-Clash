package com.example.model

import kotlin.math.roundToInt

/**
 * Controls that players can reposition and scale in the Freeform Touch Layout Editor.
 * Positions are stored as normalized fractions [0..1] inside safe display bounds so custom
 * layouts adapt across aspect ratios, foldables, tablets, and rotations.
 */
enum class TouchControlId(
    val shortLabel: String,
    val defaultX: Float,
    val defaultY: Float,
    val defaultScale: Float = 1.0f
) {
    JOYSTICK("STICK", 0.14f, 0.72f, 1.0f),
    SIDESTEP_IN("IN", 0.27f, 0.56f, 0.90f),
    SIDESTEP_OUT("OUT", 0.27f, 0.80f, 0.90f),
    LIGHT("LT", 0.77f, 0.80f, 1.0f),
    HEAVY("HV", 0.86f, 0.74f, 1.0f),
    SPECIAL("SP", 0.80f, 0.61f, 1.0f),
    EX_SPECIAL("EX", 0.90f, 0.56f, 0.95f),
    GRAB("GR", 0.70f, 0.70f, 0.92f),
    BLOCK("BK", 0.71f, 0.86f, 0.95f),
    DODGE("DG", 0.64f, 0.82f, 0.90f),
    BURST("BR", 0.66f, 0.60f, 0.90f),
    ULTIMATE("ULT", 0.89f, 0.86f, 1.05f)
}

data class TouchControlPlacement(
    val xPercent: Float,
    val yPercent: Float,
    val scale: Float = 1.0f
) {
    fun clamped(): TouchControlPlacement = copy(
        xPercent = xPercent.coerceIn(MIN_X, MAX_X),
        yPercent = yPercent.coerceIn(MIN_Y, MAX_Y),
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
    )

    fun snappedToGrid(gridStep: Float = 0.025f): TouchControlPlacement {
        if (gridStep <= 0f) return clamped()
        val sx = (xPercent / gridStep).roundToInt() * gridStep
        val sy = (yPercent / gridStep).roundToInt() * gridStep
        return copy(xPercent = sx, yPercent = sy).clamped()
    }

    companion object {
        const val MIN_X = 0.05f
        const val MAX_X = 0.95f
        const val MIN_Y = 0.22f
        const val MAX_Y = 0.92f
        const val MIN_SCALE = 0.65f
        const val MAX_SCALE = 1.45f
    }
}

/**
 * Complete map of custom touch placements keyed by [TouchControlId].
 * Empty map means "use the selected [TouchLayoutPreset] positions".
 */
data class CustomTouchLayout(
    val placements: Map<TouchControlId, TouchControlPlacement> = emptyMap(),
    val snapToGrid: Boolean = true
) {
    val hasCustomPlacements: Boolean get() = placements.isNotEmpty()

    fun placementFor(id: TouchControlId, preset: TouchLayoutPreset = TouchLayoutPreset.DEFAULT): TouchControlPlacement =
        placements[id]?.clamped() ?: presetPlacement(id, preset)

    fun withPlacement(id: TouchControlId, placement: TouchControlPlacement): CustomTouchLayout {
        val normalized = if (snapToGrid) placement.snappedToGrid() else placement.clamped()
        return copy(placements = placements + (id to normalized))
    }

    fun materializeFromPreset(preset: TouchLayoutPreset): CustomTouchLayout {
        val seeded = TouchControlId.entries.associateWith { presetPlacement(it, preset) }
        return copy(placements = seeded)
    }

    companion object {
        fun presetPlacement(id: TouchControlId, preset: TouchLayoutPreset): TouchControlPlacement {
            val inwardShift = when (preset) {
                TouchLayoutPreset.DEFAULT -> 0f
                TouchLayoutPreset.COMPACT_INNER -> if (id.defaultX < 0.5f) 0.045f else -0.045f
                TouchLayoutPreset.WIDE_TABLET -> if (id.defaultX < 0.5f) -0.025f else 0.025f
            }
            val scale = (id.defaultScale * preset.scaleFactor).coerceIn(
                TouchControlPlacement.MIN_SCALE,
                TouchControlPlacement.MAX_SCALE
            )
            return TouchControlPlacement(
                xPercent = id.defaultX + inwardShift,
                yPercent = id.defaultY,
                scale = scale
            ).clamped()
        }

        fun serialize(layout: CustomTouchLayout): String {
            if (layout.placements.isEmpty()) return ""
            return layout.placements.entries.joinToString(";") { (id, p) ->
                val c = p.clamped()
                "${id.name}:${c.xPercent},${c.yPercent},${c.scale}"
            }
        }

        fun parse(raw: String?, snapToGrid: Boolean = true): CustomTouchLayout {
            if (raw.isNullOrBlank()) return CustomTouchLayout(emptyMap(), snapToGrid)
            val parsed = buildMap {
                raw.split(';').forEach { entry ->
                    val kv = entry.split(':')
                    if (kv.size == 2) {
                        val id = runCatching { TouchControlId.valueOf(kv[0]) }.getOrNull()
                        val nums = kv[1].split(',')
                        if (id != null && nums.size == 3) {
                            val x = nums[0].toFloatOrNull()
                            val y = nums[1].toFloatOrNull()
                            val s = nums[2].toFloatOrNull()
                            if (x != null && y != null && s != null && x.isFinite() && y.isFinite() && s.isFinite()) {
                                put(id, TouchControlPlacement(x, y, s).clamped())
                            }
                        }
                    }
                }
            }
            return CustomTouchLayout(parsed, snapToGrid)
        }
    }
}
