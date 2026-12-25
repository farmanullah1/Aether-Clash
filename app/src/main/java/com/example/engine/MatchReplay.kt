package com.example.engine

import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.PlayerInputState
import kotlin.math.roundToInt

/**
 * Pure-JVM deterministic input-stream match replay format.
 * Stores match setup + run-length encoded per-frame P1/P2 input snapshots so replays are
 * tiny (~few KB), versioned, and support pause, slow-mo, frame-step, round jump, and hitbox review.
 */
data class MatchReplayFrame(
    val p1MoveX: Float,
    val p1Flags: Int,
    val p1SidestepDir: Float,
    val p2MoveX: Float,
    val p2Flags: Int,
    val p2SidestepDir: Float
) {
    fun toP1Input(): PlayerInputState = decodeInput(p1MoveX, p1Flags, p1SidestepDir)
    fun toP2Input(): PlayerInputState = decodeInput(p2MoveX, p2Flags, p2SidestepDir)

    companion object {
        private const val BIT_JUMP = 1 shl 0
        private const val BIT_UP = 1 shl 1
        private const val BIT_CROUCH = 1 shl 2
        private const val BIT_DODGE = 1 shl 3
        private const val BIT_BLOCK = 1 shl 4
        private const val BIT_LIGHT = 1 shl 5
        private const val BIT_HEAVY = 1 shl 6
        private const val BIT_SPECIAL = 1 shl 7
        private const val BIT_EX = 1 shl 8
        private const val BIT_GRAB = 1 shl 9
        private const val BIT_ULT = 1 shl 10
        private const val BIT_BURST = 1 shl 11

        fun fromInputs(p1: PlayerInputState, p2: PlayerInputState): MatchReplayFrame =
            MatchReplayFrame(
                p1MoveX = quantize(p1.moveX),
                p1Flags = encodeFlags(p1),
                p1SidestepDir = quantize(p1.sidestepDir),
                p2MoveX = quantize(p2.moveX),
                p2Flags = encodeFlags(p2),
                p2SidestepDir = quantize(p2.sidestepDir)
            )

        private fun quantize(v: Float): Float = ((v.coerceIn(-1f, 1f) * 20f).roundToInt() / 20f)

        private fun encodeFlags(inp: PlayerInputState): Int {
            var bits = 0
            if (inp.jumpPressed) bits = bits or BIT_JUMP
            if (inp.upHeld) bits = bits or BIT_UP
            if (inp.crouchHeld) bits = bits or BIT_CROUCH
            if (inp.dodgeTrigger) bits = bits or BIT_DODGE
            if (inp.blockHeld) bits = bits or BIT_BLOCK
            if (inp.lightPressed) bits = bits or BIT_LIGHT
            if (inp.heavyPressed) bits = bits or BIT_HEAVY
            if (inp.specialPressed) bits = bits or BIT_SPECIAL
            if (inp.exSpecialPressed) bits = bits or BIT_EX
            if (inp.grabPressed) bits = bits or BIT_GRAB
            if (inp.ultimatePressed) bits = bits or BIT_ULT
            if (inp.burstPressed) bits = bits or BIT_BURST
            return bits
        }

        private fun decodeInput(moveX: Float, flags: Int, sidestepDir: Float): PlayerInputState =
            PlayerInputState(
                moveX = moveX,
                jumpPressed = (flags and BIT_JUMP) != 0,
                upHeld = (flags and BIT_UP) != 0,
                crouchHeld = (flags and BIT_CROUCH) != 0,
                dodgeTrigger = (flags and BIT_DODGE) != 0,
                sidestepDir = sidestepDir,
                blockHeld = (flags and BIT_BLOCK) != 0,
                lightPressed = (flags and BIT_LIGHT) != 0,
                heavyPressed = (flags and BIT_HEAVY) != 0,
                specialPressed = (flags and BIT_SPECIAL) != 0,
                exSpecialPressed = (flags and BIT_EX) != 0,
                grabPressed = (flags and BIT_GRAB) != 0,
                ultimatePressed = (flags and BIT_ULT) != 0,
                burstPressed = (flags and BIT_BURST) != 0
            )
    }
}

data class ReplayRunEntry(
    val count: Int,
    val frame: MatchReplayFrame
)

data class MatchReplayMetadata(
    val id: String,
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val rulesVersion: Int = CURRENT_RULES_VERSION,
    val timestampMillis: Long,
    val p1FighterId: String,
    val p2FighterId: String,
    val stageId: String,
    val mode: GameMode,
    val difficulty: Difficulty,
    val isP2Human: Boolean,
    val stageHazardsEnabled: Boolean,
    val p1StartHealthFraction: Float = 1f,
    val p1StartMeter: Float = 0f,
    val p1Won: Boolean,
    val p1RoundsWon: Int,
    val p2RoundsWon: Int,
    val grade: String,
    val totalFrames: Int,
    val roundStartFrames: List<Int> = listOf(0),
    val customRulesetCompact: String = "",
    val isFavorite: Boolean = false
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
        const val CURRENT_RULES_VERSION = 5
    }
}

data class MatchReplayTape(
    val metadata: MatchReplayMetadata,
    val runs: List<ReplayRunEntry>
) {
    fun frameAt(index: Int): MatchReplayFrame {
        if (runs.isEmpty()) return EMPTY_FRAME
        val clamped = index.coerceIn(0, (metadata.totalFrames - 1).coerceAtLeast(0))
        var cursor = 0
        for (run in runs) {
            if (clamped < cursor + run.count) return run.frame
            cursor += run.count
        }
        return runs.last().frame
    }

    fun expandFrames(): List<MatchReplayFrame> = buildList(metadata.totalFrames.coerceAtLeast(0)) {
        for (run in runs) {
            repeat(run.count) { add(run.frame) }
        }
    }

    /** Compact line-based pure-JVM encoding (safe on API 24+ and unit tests without org.json). */
    fun encode(): String = buildString {
        val m = metadata
        appendLine("AETHER_REPLAY_V1")
        appendLine("id=${escape(m.id)}")
        appendLine("fv=${m.formatVersion}")
        appendLine("rv=${m.rulesVersion}")
        appendLine("ts=${m.timestampMillis}")
        appendLine("p1=${escape(m.p1FighterId)}")
        appendLine("p2=${escape(m.p2FighterId)}")
        appendLine("stage=${escape(m.stageId)}")
        appendLine("mode=${m.mode.name}")
        appendLine("diff=${m.difficulty.name}")
        appendLine("p2h=${m.isP2Human}")
        appendLine("haz=${m.stageHazardsEnabled}")
        appendLine("hp=${m.p1StartHealthFraction}")
        appendLine("mt=${m.p1StartMeter}")
        appendLine("win=${m.p1Won}")
        appendLine("r1=${m.p1RoundsWon}")
        appendLine("r2=${m.p2RoundsWon}")
        appendLine("grade=${escape(m.grade)}")
        appendLine("tf=${m.totalFrames}")
        appendLine("rs=${m.roundStartFrames.joinToString(",")}")
        if (m.customRulesetCompact.isNotBlank()) {
            appendLine("rsc=${escape(m.customRulesetCompact)}")
        }
        if (m.isFavorite) {
            appendLine("fav=true")
        }
        appendLine("RUNS")
        for (run in runs) {
            val f = run.frame
            append(run.count).append(',')
                .append(f.p1MoveX).append(',')
                .append(f.p1Flags).append(',')
                .append(f.p1SidestepDir).append(',')
                .append(f.p2MoveX).append(',')
                .append(f.p2Flags).append(',')
                .append(f.p2SidestepDir).append('\n')
        }
    }

    companion object {
        val EMPTY_FRAME = MatchReplayFrame(0f, 0, 0f, 0f, 0, 0f)

        fun decode(raw: String): MatchReplayTape? = runCatching {
            val lines = raw.lineSequence().map { it.trimEnd('\r') }.toList()
            if (lines.firstOrNull() != "AETHER_REPLAY_V1") return null
            val header = mutableMapOf<String, String>()
            var runsStartIdx = -1
            for (i in 1 until lines.size) {
                val line = lines[i]
                if (line == "RUNS") {
                    runsStartIdx = i + 1
                    break
                }
                val eq = line.indexOf('=')
                if (eq > 0) header[line.substring(0, eq)] = line.substring(eq + 1)
            }
            if (runsStartIdx < 0) return null
            val runs = mutableListOf<ReplayRunEntry>()
            for (i in runsStartIdx until lines.size) {
                val line = lines[i]
                if (line.isBlank()) continue
                val parts = line.split(',')
                if (parts.size != 7) continue
                val count = parts[0].toInt().coerceAtLeast(1)
                runs.add(
                    ReplayRunEntry(
                        count = count,
                        frame = MatchReplayFrame(
                            p1MoveX = parts[1].toFloat(),
                            p1Flags = parts[2].toInt(),
                            p1SidestepDir = parts[3].toFloat(),
                            p2MoveX = parts[4].toFloat(),
                            p2Flags = parts[5].toInt(),
                            p2SidestepDir = parts[6].toFloat()
                        )
                    )
                )
            }
            val computedTotal = runs.sumOf { it.count }
            val roundStarts = header["rs"]?.split(',')?.mapNotNull { it.toIntOrNull() }?.ifEmpty { listOf(0) }
                ?: listOf(0)
            val metadata = MatchReplayMetadata(
                id = unescape(header.getValue("id")),
                formatVersion = header["fv"]?.toIntOrNull() ?: MatchReplayMetadata.CURRENT_FORMAT_VERSION,
                rulesVersion = header["rv"]?.toIntOrNull() ?: MatchReplayMetadata.CURRENT_RULES_VERSION,
                timestampMillis = header["ts"]?.toLongOrNull() ?: 0L,
                p1FighterId = unescape(header.getValue("p1")),
                p2FighterId = unescape(header.getValue("p2")),
                stageId = unescape(header.getValue("stage")),
                mode = enumValues<GameMode>().firstOrNull { it.name == header["mode"] } ?: GameMode.VERSUS,
                difficulty = enumValues<Difficulty>().firstOrNull { it.name == header["diff"] } ?: Difficulty.NORMAL,
                isP2Human = header["p2h"]?.toBooleanStrictOrNull() ?: false,
                stageHazardsEnabled = header["haz"]?.toBooleanStrictOrNull() ?: true,
                p1StartHealthFraction = (header["hp"]?.toFloatOrNull() ?: 1f).coerceIn(0.05f, 1f),
                p1StartMeter = (header["mt"]?.toFloatOrNull() ?: 0f).coerceIn(0f, 100f),
                p1Won = header["win"]?.toBooleanStrictOrNull() ?: false,
                p1RoundsWon = header["r1"]?.toIntOrNull() ?: 0,
                p2RoundsWon = header["r2"]?.toIntOrNull() ?: 0,
                grade = unescape(header["grade"] ?: "B"),
                totalFrames = computedTotal,
                roundStartFrames = roundStarts,
                customRulesetCompact = header["rsc"]?.let { unescape(it) }.orEmpty(),
                isFavorite = header["fav"]?.toBooleanStrictOrNull() ?: false
            )
            MatchReplayTape(metadata = metadata, runs = runs)
        }.getOrNull()

        private fun escape(s: String): String =
            s.replace("\\", "\\\\").replace("\n", "\\n").replace("=", "\\e")

        private fun unescape(s: String): String =
            s.replace("\\e", "=").replace("\\n", "\n").replace("\\\\", "\\")
    }
}

/**
 * Lightweight rolling recorder attached during combat matches.
 * Caps memory at 18,000 frames (~5 minutes at 60 FPS) using run-length encoding.
 */
class MatchReplayRecorder(private val maxFrames: Int = 18_000) {
    private val runs = mutableListOf<ReplayRunEntry>()
    private val roundStarts = mutableListOf(0)
    private var totalFrames = 0
    private var lastRoundSeen = 1

    fun reset() {
        runs.clear()
        roundStarts.clear()
        roundStarts.add(0)
        totalFrames = 0
        lastRoundSeen = 1
    }

    fun recordFrame(roundNumber: Int, p1Input: PlayerInputState, p2Input: PlayerInputState) {
        if (totalFrames >= maxFrames) return
        if (roundNumber > lastRoundSeen) {
            lastRoundSeen = roundNumber
            roundStarts.add(totalFrames)
        }
        val frame = MatchReplayFrame.fromInputs(p1Input, p2Input)
        val last = runs.lastOrNull()
        if (last != null && last.frame == frame) {
            runs[runs.lastIndex] = last.copy(count = last.count + 1)
        } else {
            runs.add(ReplayRunEntry(count = 1, frame = frame))
        }
        totalFrames++
    }

    val recordedFrameCount: Int get() = totalFrames

    fun buildTape(
        id: String,
        timestampMillis: Long,
        p1FighterId: String,
        p2FighterId: String,
        stageId: String,
        mode: GameMode,
        difficulty: Difficulty,
        isP2Human: Boolean,
        stageHazardsEnabled: Boolean,
        p1StartHealthFraction: Float,
        p1StartMeter: Float,
        p1Won: Boolean,
        p1RoundsWon: Int,
        p2RoundsWon: Int,
        grade: String,
        customRulesetCompact: String = ""
    ): MatchReplayTape = MatchReplayTape(
        metadata = MatchReplayMetadata(
            id = id,
            timestampMillis = timestampMillis,
            p1FighterId = p1FighterId,
            p2FighterId = p2FighterId,
            stageId = stageId,
            mode = mode,
            difficulty = difficulty,
            isP2Human = isP2Human,
            stageHazardsEnabled = stageHazardsEnabled,
            p1StartHealthFraction = p1StartHealthFraction,
            p1StartMeter = p1StartMeter,
            p1Won = p1Won,
            p1RoundsWon = p1RoundsWon,
            p2RoundsWon = p2RoundsWon,
            grade = grade,
            totalFrames = totalFrames,
            roundStartFrames = roundStarts.toList(),
            customRulesetCompact = customRulesetCompact
        ),
        runs = runs.toList()
    )
}
