package com.example.model

/**
 * Pure-JVM selectable AI rival personality presets for Versus and Training Lab.
 * Modulates decision biases inside CombatAiBrain on top of each fighter's base style.
 */
enum class AiRivalStyle(
    val label: String,
    val shortLabel: String,
    val rushDelta: Float,
    val blockDelta: Float,
    val zoneDelta: Float,
    val grabDelta: Float,
    val antiAirDelta: Float
) {
    BALANCED("Balanced", "BAL", 0f, 0f, 0f, 0f, 0f),
    AGGRESSIVE("Aggressive", "AGG", 0.24f, -0.14f, -0.12f, 0.08f, 0.05f),
    DEFENSIVE("Defensive", "DEF", -0.18f, 0.26f, 0.06f, 0.04f, 0.14f),
    ZONER("Zoner", "ZON", -0.14f, 0.10f, 0.28f, -0.06f, 0.18f),
    GRAPPLER("Grappler", "GRP", 0.14f, 0.04f, -0.16f, 0.30f, 0.04f)
}
