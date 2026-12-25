package com.example.model

/**
 * Pure-JVM rolling Frame Meter ring buffer (SF6-style dual timeline for Training Lab).
 * Records one bar slot per 60 FPS simulation tick with zero per-frame garbage beyond the snapshot list.
 */
enum class FrameBarKind(val shortLabel: String, val colorHex: Long) {
    NEUTRAL("·", 0xFF1E293BL),
    STARTUP("ST", 0xFF22D3EEL),
    ACTIVE("ACT", 0xFFEF4444L),
    RECOVERY("REC", 0xFF3B82F6L),
    HITSTUN("HIT", 0xFFF59E0BL),
    BLOCKSTUN("BLK", 0xFFE2E8F0L),
    INVULN("INV", 0xFFA855F7L)
}

data class FrameMeterState(
    val p1Frames: List<FrameBarKind> = emptyList(),
    val p2Frames: List<FrameBarKind> = emptyList(),
    val lastStartup: Int = 0,
    val lastActive: Int = 0,
    val lastRecovery: Int = 0,
    val lastAdvantage: Int = 0
)

class FrameMeterBuffer(val capacity: Int = 48) {
    private val p1Ring = ArrayDeque<FrameBarKind>(capacity)
    private val p2Ring = ArrayDeque<FrameBarKind>(capacity)
    private var lastStartup: Int = 0
    private var lastActive: Int = 0
    private var lastRecovery: Int = 0
    private var lastAdvantage: Int = 0

    fun reset() {
        p1Ring.clear()
        p2Ring.clear()
        lastStartup = 0
        lastActive = 0
        lastRecovery = 0
        lastAdvantage = 0
    }

    fun record(p1: FighterState, p2: FighterState, advantage: Int) {
        val k1 = classify(p1)
        val k2 = classify(p2)
        if (p1Ring.size >= capacity) p1Ring.removeFirst()
        if (p2Ring.size >= capacity) p2Ring.removeFirst()
        p1Ring.addLast(k1)
        p2Ring.addLast(k2)
        if (p1.action.isAttack) {
            lastStartup = p1.action.startupFrames
            lastActive = p1.action.activeFrames
            lastRecovery = p1.action.recoveryFrames
        }
        lastAdvantage = advantage
    }

    fun snapshot(): FrameMeterState = FrameMeterState(
        p1Frames = p1Ring.toList(),
        p2Frames = p2Ring.toList(),
        lastStartup = lastStartup,
        lastActive = lastActive,
        lastRecovery = lastRecovery,
        lastAdvantage = lastAdvantage
    )

    companion object {
        fun classify(state: FighterState): FrameBarKind {
            if (state.invulnerableFrames > 0 || state.action == ActionType.DODGE || state.action == ActionType.SIDESTEP || state.action == ActionType.WAKEUP_ROLL) {
                return FrameBarKind.INVULN
            }
            return when (state.action) {
                ActionType.HITSTUN, ActionType.KNOCKDOWN, ActionType.GUARD_BREAK -> FrameBarKind.HITSTUN
                ActionType.BLOCKSTUN -> FrameBarKind.BLOCKSTUN
                else -> if (state.action.isAttack) {
                    val s = state.action.startupFrames
                    val a = state.action.activeFrames
                    when {
                        state.actionFrame < s -> FrameBarKind.STARTUP
                        state.actionFrame < s + a -> FrameBarKind.ACTIVE
                        else -> FrameBarKind.RECOVERY
                    }
                } else {
                    FrameBarKind.NEUTRAL
                }
            }
        }
    }
}
