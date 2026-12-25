package com.example.model

/**
 * Pure-JVM tiered tactile feedback policy with per-event cooldown gating so multi-hit
 * supers and clashes deliver crisp distinct impacts instead of buzzing continuously.
 */
enum class HapticImpactKind(
    val durationMs: Long,
    val amplitude: Int,
    val minCooldownMs: Long
) {
    LIGHT_TAP(durationMs = 16L, amplitude = 75, minCooldownMs = 45L),
    HEAVY_THUD(durationMs = 34L, amplitude = 175, minCooldownMs = 75L),
    PARRY_RING(durationMs = 26L, amplitude = 210, minCooldownMs = 90L),
    GUARD_BREAK(durationMs = 68L, amplitude = 245, minCooldownMs = 180L),
    KO_IMPACT(durationMs = 95L, amplitude = 255, minCooldownMs = 300L),
    UI_CONFIRM(durationMs = 12L, amplitude = 60, minCooldownMs = 60L)
}

class HapticFeedbackPolicy {
    private val lastFiredMs = HashMap<HapticImpactKind, Long>()

    fun shouldTrigger(kind: HapticImpactKind, nowMs: Long, enabled: Boolean): Boolean {
        if (!enabled) return false
        val last = lastFiredMs[kind] ?: Long.MIN_VALUE
        if (last != Long.MIN_VALUE && (nowMs - last) < kind.minCooldownMs) {
            return false
        }
        lastFiredMs[kind] = nowMs
        return true
    }

    fun reset() {
        lastFiredMs.clear()
    }

    companion object {
        fun classifySpark(intensity: Float, isPerfectBlock: Boolean): HapticImpactKind = when {
            isPerfectBlock -> HapticImpactKind.PARRY_RING
            intensity >= 0.75f -> HapticImpactKind.HEAVY_THUD
            else -> HapticImpactKind.LIGHT_TAP
        }
    }
}
