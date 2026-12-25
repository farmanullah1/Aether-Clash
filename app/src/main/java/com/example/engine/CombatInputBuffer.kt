package com.example.engine

import com.example.model.ActionType
import com.example.model.ComboTrialSpec
import com.example.model.ComboTrialState
import com.example.model.ComboTrialsCatalog
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.InputHistoryEntry
import com.example.model.PlayerInputState
import kotlin.math.abs

enum class BufferedKind {
    LIGHT,
    HEAVY,
    SPECIAL,
    EX_SPECIAL,
    GRAB,
    JUMP,
    DODGE,
    SIDESTEP,
    BURST,
    ULTIMATE
}

data class BufferedCommand(
    val kind: BufferedKind,
    val upHeld: Boolean,
    val crouchHeld: Boolean,
    val sidestepDir: Float,
    val moveX: Float,
    val expiresAtTick: Long
)

class CombatInputBuffer {
    private var pending: BufferedCommand? = null
    private val history = ArrayDeque<InputHistoryEntry>(12)
    private var nextHistoryId = 1L
    private var lastRecordedTick = 0L
    private var lastRecordedTag = ""

    fun clear() {
        pending = null
        history.clear()
        lastRecordedTick = 0L
        lastRecordedTag = ""
    }

    fun recordPlayerInput(input: PlayerInputState, frameTick: Long, mode: GameMode) {
        val kind = extractPriorityKind(input)
        if (kind != null) {
            pending = BufferedCommand(
                kind = kind,
                upHeld = input.upHeld,
                crouchHeld = input.crouchHeld,
                sidestepDir = input.sidestepDir,
                moveX = input.moveX,
                expiresAtTick = frameTick + BUFFER_WINDOW_FRAMES
            )
        }

        if (mode == GameMode.TRAINING) {
            val tagAndLabel = describeInput(input, kind)
            if (tagAndLabel != null) {
                val (tag, label) = tagAndLabel
                val delta = (frameTick - lastRecordedTick).toInt().coerceIn(0, 999)
                val isHoldRepeat = tag == lastRecordedTag && kind == null && delta < 14
                if (!isHoldRepeat) {
                    if (history.size >= MAX_HISTORY_ENTRIES) {
                        history.removeLast()
                    }
                    history.addFirst(
                        InputHistoryEntry(
                            id = nextHistoryId++,
                            label = label,
                            tag = tag,
                            frameDelta = if (lastRecordedTick == 0L) 0 else delta
                        )
                    )
                    lastRecordedTick = frameTick
                    lastRecordedTag = tag
                }
            }
        }
    }

    fun peekValid(frameTick: Long): BufferedCommand? {
        val cmd = pending ?: return null
        if (frameTick > cmd.expiresAtTick) {
            pending = null
            return null
        }
        return cmd
    }

    fun consume() {
        pending = null
    }

    fun mergeForFreeAction(liveInput: PlayerInputState, frameTick: Long): PlayerInputState {
        if (extractPriorityKind(liveInput) != null) {
            return liveInput
        }
        val buffered = peekValid(frameTick) ?: return liveInput
        return liveInput.copy(
            upHeld = liveInput.upHeld || buffered.upHeld,
            crouchHeld = liveInput.crouchHeld || buffered.crouchHeld,
            moveX = if (abs(liveInput.moveX) > 0.15f) liveInput.moveX else buffered.moveX,
            sidestepDir = if (buffered.kind == BufferedKind.SIDESTEP) buffered.sidestepDir else liveInput.sidestepDir,
            jumpPressed = buffered.kind == BufferedKind.JUMP,
            dodgeTrigger = buffered.kind == BufferedKind.DODGE,
            lightPressed = buffered.kind == BufferedKind.LIGHT,
            heavyPressed = buffered.kind == BufferedKind.HEAVY,
            specialPressed = buffered.kind == BufferedKind.SPECIAL,
            exSpecialPressed = buffered.kind == BufferedKind.EX_SPECIAL,
            grabPressed = buffered.kind == BufferedKind.GRAB,
            burstPressed = buffered.kind == BufferedKind.BURST,
            ultimatePressed = buffered.kind == BufferedKind.ULTIMATE
        )
    }

    fun snapshotHistory(): List<InputHistoryEntry> = history.toList()

    private fun extractPriorityKind(input: PlayerInputState): BufferedKind? = when {
        input.ultimatePressed -> BufferedKind.ULTIMATE
        input.burstPressed -> BufferedKind.BURST
        input.exSpecialPressed || (input.heavyPressed && input.specialPressed) -> BufferedKind.EX_SPECIAL
        input.specialPressed -> BufferedKind.SPECIAL
        input.grabPressed -> BufferedKind.GRAB
        input.heavyPressed -> BufferedKind.HEAVY
        input.lightPressed -> BufferedKind.LIGHT
        abs(input.sidestepDir) > 0.2f -> BufferedKind.SIDESTEP
        input.dodgeTrigger -> BufferedKind.DODGE
        input.jumpPressed -> BufferedKind.JUMP
        else -> null
    }

    private fun describeInput(input: PlayerInputState, kind: BufferedKind?): Pair<String, String>? {
        val dirPrefix = when {
            input.upHeld -> "Up+"
            input.crouchHeld -> "Down+"
            input.moveX > 0.35f -> "Fwd+"
            input.moveX < -0.35f -> "Back+"
            else -> ""
        }
        return when (kind) {
            BufferedKind.ULTIMATE -> "ULT" to "Ultimate"
            BufferedKind.BURST -> "BRS" to "Aether Burst"
            BufferedKind.EX_SPECIAL -> "EX" to "${dirPrefix}EX Special"
            BufferedKind.SPECIAL -> "SP" to "${dirPrefix}Special"
            BufferedKind.GRAB -> "GRB" to "Throw"
            BufferedKind.HEAVY -> "HVY" to "${dirPrefix}Heavy"
            BufferedKind.LIGHT -> "LGT" to "${dirPrefix}Light"
            BufferedKind.SIDESTEP -> (if (input.sidestepDir < 0f) "STEP-" else "STEP+") to "3D Sidestep"
            BufferedKind.DODGE -> "DDG" to "Dodge"
            BufferedKind.JUMP -> "JMP" to "Jump"
            null -> when {
                input.blockHeld -> "BLK" to if (input.crouchHeld) "Crouch Guard" else "Guard"
                input.crouchHeld -> "DN" to "Crouch"
                input.upHeld -> "UP" to "Aim Up"
                abs(input.moveX) > 0.82f -> "RUN" to "Dash"
                else -> null
            }
        }
    }

    companion object {
        const val BUFFER_WINDOW_FRAMES = 6L
        const val MAX_HISTORY_ENTRIES = 10
    }
}

class ComboTrialTracker {
    private var trials: List<ComboTrialSpec> = emptyList()
    private var trialIndex = 0
    private var completedSteps = 0
    private var clearedCount = 0
    private var justClearedFrames = 0

    fun resetForFighter(fighter: FighterSpec) {
        trials = ComboTrialsCatalog.trialsFor(fighter)
        trialIndex = 0
        completedSteps = 0
        clearedCount = 0
        justClearedFrames = 0
    }

    fun cycleTrial() {
        if (trials.isEmpty()) return
        trialIndex = (trialIndex + 1) % trials.size
        completedSteps = 0
        justClearedFrames = 0
    }

    fun selectTrial(index: Int) {
        if (trials.isEmpty()) return
        trialIndex = index.coerceIn(0, trials.lastIndex)
        completedSteps = 0
        justClearedFrames = 0
    }

    fun onTick(p1ComboCount: Int) {
        if (justClearedFrames > 0) {
            justClearedFrames--
        }
        if (p1ComboCount == 0 && justClearedFrames == 0) {
            completedSteps = 0
        }
    }

    fun onAttackConnected(action: ActionType) {
        val current = trials.getOrNull(trialIndex) ?: return
        val expected = current.steps.getOrNull(completedSteps)
        if (action == expected) {
            completedSteps++
            if (completedSteps >= current.steps.size) {
                clearedCount++
                justClearedFrames = 75
                completedSteps = 0
            }
        } else if (action == current.steps.firstOrNull()) {
            completedSteps = 1
        }
    }

    fun buildState(mode: GameMode): ComboTrialState? {
        if (mode != GameMode.TRAINING) return null
        val current = trials.getOrNull(trialIndex) ?: return null
        return ComboTrialState(
            trial = current,
            trialIndex = trialIndex,
            totalTrials = trials.size,
            completedSteps = completedSteps,
            clearedCount = clearedCount,
            justClearedFrames = justClearedFrames
        )
    }
}
