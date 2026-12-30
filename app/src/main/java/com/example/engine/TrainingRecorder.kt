package com.example.engine

import com.example.model.PlayerInputState
import com.example.model.TrainingRecorderMode
import kotlin.random.Random

/**
 * Pure-JVM 3-slot input recorder for Training mode dummy playback.
 * Supports single-slot looping and randomized cycling across all non-empty slots.
 * Horizontal movement is normalized against the dummy's facing direction so
 * playback mirrors accurately when fighters switch sides.
 */
class TrainingRecorder(
    private val maxFrames: Int = MAX_RECORD_FRAMES,
    private val slotCount: Int = SLOT_COUNT,
    private val random: Random = Random.Default
) {

    private val slots: Array<ArrayList<PlayerInputState>> = Array(slotCount) { ArrayList(maxFrames) }
    private val slotLabels: Array<String> = Array(slotCount) { "Slot ${it + 1}" }
    private var playhead = 0
    private var playbackSlot = 0
    private var loopGapRemaining = 0

    var loopGapFrames: Int = 0
        set(value) {
            field = value.coerceIn(0, 90)
        }

    fun slotLabel(index: Int): String = slotLabels[index.coerceIn(0, slotCount - 1)]

    fun setSlotLabel(index: Int, label: String) {
        val clean = label.trim().take(16)
        if (clean.isNotEmpty()) {
            slotLabels[index.coerceIn(0, slotCount - 1)] = clean
        }
    }

    var activeSlot: Int = 0
        private set

    var isRandomPlayback: Boolean = false
        private set

    var mode: TrainingRecorderMode = TrainingRecorderMode.IDLE
        private set

    val recordedFrames: Int
        get() = slots[activeSlot].size

    val slotFrameCounts: List<Int>
        get() = slots.map { it.size }

    val hasAnyRecordedSlot: Boolean
        get() = slots.any { it.isNotEmpty() }

    val elapsedFrames: Int
        get() = when (mode) {
            TrainingRecorderMode.IDLE -> 0
            TrainingRecorderMode.RECORDING -> slots[activeSlot].size
            TrainingRecorderMode.PLAYING -> {
                val activeFrames = slots[playbackSlot]
                if (activeFrames.isEmpty()) 0 else playhead % activeFrames.size
            }
        }

    fun selectSlot(index: Int): Int {
        val clamped = index.coerceIn(0, slotCount - 1)
        if (clamped != activeSlot) {
            stop()
            activeSlot = clamped
            playbackSlot = clamped
        }
        return activeSlot
    }

    fun startRecording() {
        isRandomPlayback = false
        slots[activeSlot].clear()
        playhead = 0
        playbackSlot = activeSlot
        mode = TrainingRecorderMode.RECORDING
    }

    fun startPlayback(): Boolean {
        val target = slots[activeSlot]
        if (target.isEmpty()) {
            stop()
            return false
        }
        isRandomPlayback = false
        playbackSlot = activeSlot
        playhead = 0
        mode = TrainingRecorderMode.PLAYING
        return true
    }

    fun startRandomPlayback(): Boolean {
        val filled = populatedSlotIndices()
        if (filled.isEmpty()) {
            stop()
            return false
        }
        isRandomPlayback = true
        playbackSlot = pickRandomSlot(filled)
        playhead = 0
        mode = TrainingRecorderMode.PLAYING
        return true
    }

    /** Stops active recording or playback without discarding any saved slot sequences. */
    fun stop() {
        mode = TrainingRecorderMode.IDLE
        isRandomPlayback = false
        playhead = 0
        playbackSlot = activeSlot
    }

    fun clear() {
        slots.forEach { it.clear() }
        playhead = 0
        playbackSlot = 0
        activeSlot = 0
        isRandomPlayback = false
        mode = TrainingRecorderMode.IDLE
    }

    fun clearActiveSlot() {
        slots[activeSlot].clear()
        if (playbackSlot == activeSlot) {
            playhead = 0
        }
        if (mode == TrainingRecorderMode.RECORDING || (mode == TrainingRecorderMode.PLAYING && !isRandomPlayback)) {
            mode = TrainingRecorderMode.IDLE
        } else if (isRandomPlayback && !hasAnyRecordedSlot) {
            stop()
        }
    }

    fun toggleRecording(): TrainingRecorderMode {
        if (mode == TrainingRecorderMode.RECORDING) {
            stop()
        } else {
            startRecording()
        }
        return mode
    }

    fun togglePlayback(): Boolean {
        return if (mode == TrainingRecorderMode.PLAYING && !isRandomPlayback) {
            stop()
            false
        } else {
            startPlayback()
        }
    }

    fun toggleRandomPlayback(): Boolean {
        return if (mode == TrainingRecorderMode.PLAYING && isRandomPlayback) {
            stop()
            false
        } else {
            startRandomPlayback()
        }
    }

    /**
     * Appends one captured frame into [activeSlot] while recording. Returns true while
     * recording remains active, or false if the cap was reached and recording stopped.
     */
    fun recordFrame(rawInput: PlayerInputState, dummyFacing: Float): Boolean {
        if (mode != TrainingRecorderMode.RECORDING) return false
        val current = slots[activeSlot]
        val sign = normalizeFacing(dummyFacing)
        current.add(rawInput.copy(moveX = rawInput.moveX * sign))
        if (current.size >= maxFrames) {
            stop()
            return false
        }
        return true
    }

    /** Returns the next facing-adjusted input frame while looping single or random playback. */
    fun nextPlaybackFrame(dummyFacing: Float): PlayerInputState {
        if (mode != TrainingRecorderMode.PLAYING) {
            return PlayerInputState()
        }
        val current = slots[playbackSlot]
        if (current.isEmpty()) {
            return PlayerInputState()
        }
        if (loopGapRemaining > 0) {
            loopGapRemaining--
            return PlayerInputState()
        }
        val stored = current[playhead % current.size]
        playhead++
        if (playhead >= current.size) {
            playhead = 0
            loopGapRemaining = loopGapFrames
            if (isRandomPlayback) {
                val filled = populatedSlotIndices()
                if (filled.isNotEmpty()) {
                    playbackSlot = pickRandomSlot(filled)
                }
            }
        }
        val sign = normalizeFacing(dummyFacing)
        return stored.copy(moveX = stored.moveX * sign)
    }

    private fun populatedSlotIndices(): List<Int> =
        slots.indices.filter { slots[it].isNotEmpty() }

    private fun pickRandomSlot(filled: List<Int>): Int =
        filled[random.nextInt(filled.size)]

    private fun normalizeFacing(facing: Float): Float = if (facing < 0f) -1f else 1f

    companion object {
        const val MAX_RECORD_FRAMES = 300
        const val SLOT_COUNT = 3
    }
}
