package com.example.engine

import com.example.model.ActionType
import com.example.model.Difficulty
import com.example.model.FighterState

/**
 * Pure-JVM rolling habit observer that helps CPU opponents adapt mid-match to player
 * tendencies (guard turtles, frequent jumpers, special spam) scaled cleanly by Difficulty.
 */
class AdaptiveAiTracker(
    private val windowSize: Int = 24
) {
    private var blockSamples = 0
    private var lowBlockSamples = 0
    private var jumpSamples = 0
    private var specialSamples = 0
    private var totalSamples = 0

    private var lastObservedAction: ActionType = ActionType.IDLE
    private var lastObservedFrame: Int = -1

    fun reset() {
        blockSamples = 0
        lowBlockSamples = 0
        jumpSamples = 0
        specialSamples = 0
        totalSamples = 0
        lastObservedAction = ActionType.IDLE
        lastObservedFrame = -1
    }

    fun observe(player: FighterState) {
        if (player.action == lastObservedAction && player.actionFrame == lastObservedFrame) return
        // Record only on fresh action transitions so long holds don't skew habit averages unfairly
        if (player.action == lastObservedAction) {
            lastObservedFrame = player.actionFrame
            return
        }
        lastObservedAction = player.action
        lastObservedFrame = player.actionFrame

        val isTracked = when (player.action) {
            ActionType.BLOCK,
            ActionType.CROUCH,
            ActionType.JUMP,
            ActionType.SPECIAL,
            ActionType.EX_SPECIAL,
            ActionType.LIGHT_1,
            ActionType.HEAVY,
            ActionType.LOW_SWEEP,
            ActionType.GRAB -> true
            else -> false
        }
        if (!isTracked) return

        // Decay counters smoothly once window fills to remain responsive to player adaptation
        if (totalSamples >= windowSize) {
            blockSamples = (blockSamples * 3) / 4
            lowBlockSamples = (lowBlockSamples * 3) / 4
            jumpSamples = (jumpSamples * 3) / 4
            specialSamples = (specialSamples * 3) / 4
            totalSamples = (totalSamples * 3) / 4
        }

        totalSamples++
        when (player.action) {
            ActionType.BLOCK -> blockSamples++
            ActionType.CROUCH -> lowBlockSamples++
            ActionType.JUMP -> jumpSamples++
            ActionType.SPECIAL, ActionType.EX_SPECIAL -> specialSamples++
            else -> Unit
        }
    }

    val guardTendency: Float
        get() = if (totalSamples < 4) 0f else (blockSamples.toFloat() / totalSamples).coerceIn(0f, 1f)

    val jumpTendency: Float
        get() = if (totalSamples < 4) 0f else (jumpSamples.toFloat() / totalSamples).coerceIn(0f, 1f)

    val specialTendency: Float
        get() = if (totalSamples < 4) 0f else (specialSamples.toFloat() / totalSamples).coerceIn(0f, 1f)

    val crouchTendency: Float
        get() = if (totalSamples < 4) 0f else (lowBlockSamples.toFloat() / totalSamples).coerceIn(0f, 1f)

    /**
     * Adjusts an archetype profile based on observed habits.
     * EASY stays unadapted so newcomers can learn freely; NORMAL adapts lightly; HARD actively counters.
     */
    fun adaptProfile(base: AiFighterProfile, difficulty: Difficulty): AiFighterProfile {
        val scale = when (difficulty) {
            Difficulty.EASY -> 0f
            Difficulty.NORMAL -> 0.45f
            Difficulty.HARD -> 1.0f
        }
        if (scale <= 0f || totalSamples < 4) return base

        val turtleBoost = ((guardTendency - 0.25f).coerceAtLeast(0f)) * 0.42f * scale
        val antiAirBoost = ((jumpTendency - 0.18f).coerceAtLeast(0f)) * 0.55f * scale
        val patienceBoost = ((specialTendency - 0.25f).coerceAtLeast(0f)) * 0.22f * scale
        val exBoost = if (guardTendency > 0.35f) 0.14f * scale else 0f

        return base.copy(
            grabBias = (base.grabBias + turtleBoost).coerceIn(0.15f, 0.92f),
            antiAirBias = (base.antiAirBias + antiAirBoost).coerceIn(0.02f, 0.72f),
            blockPatienceDelta = (base.blockPatienceDelta + patienceBoost).coerceIn(-0.12f, 0.24f),
            exBias = (base.exBias + exBoost).coerceIn(0.10f, 0.55f)
        )
    }
}
