package com.example

import com.example.engine.CombatAiBrain
import com.example.engine.CombatEngine
import com.example.engine.TrainingRecorder
import com.example.model.ActionType
import com.example.model.CombatFrameDataCatalog
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterState
import com.example.model.GameMode
import com.example.model.MatchPhase
import com.example.model.PlayerInputState
import com.example.model.StageCatalog
import com.example.model.TrainingDummyPreset
import com.example.model.TrainingRecorderMode
import com.example.ui.components.shouldStackPanes
import com.example.viewmodel.LiveInputLatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatWaveOneTest {

    private fun createEngine(): CombatEngine = CombatEngine(
        onSfx = {},
        onAnnounce = {},
        onSpark = {},
        onVfx = {}
    )

    private fun advanceToFighting(engine: CombatEngine): com.example.model.CombatSnapshot {
        var snap = engine.step(PlayerInputState())
        var guard = 0
        while (snap.phase != MatchPhase.FIGHTING && guard < 240) {
            snap = engine.step(PlayerInputState())
            guard++
        }
        assertEquals("Engine did not reach FIGHTING phase", MatchPhase.FIGHTING, snap.phase)
        return snap
    }

    @Test
    fun `TrainingRecorder normalizes facing, loops playback, retains on stop, and clears`() {
        val recorder = TrainingRecorder()
        assertEquals(TrainingRecorderMode.IDLE, recorder.mode)
        assertEquals(0, recorder.recordedFrames)
        assertFalse(recorder.togglePlayback())

        assertEquals(TrainingRecorderMode.RECORDING, recorder.toggleRecording())
        assertTrue(recorder.recordFrame(PlayerInputState(moveX = 1f, lightPressed = true), dummyFacing = 1f))
        assertTrue(recorder.recordFrame(PlayerInputState(moveX = 1f), dummyFacing = -1f))
        assertEquals(2, recorder.recordedFrames)
        assertEquals(2, recorder.elapsedFrames)

        assertEquals(TrainingRecorderMode.IDLE, recorder.toggleRecording())
        assertEquals(2, recorder.recordedFrames)

        assertTrue(recorder.togglePlayback())
        val f0 = recorder.nextPlaybackFrame(dummyFacing = -1f)
        assertEquals(-1f, f0.moveX, 0.0001f)
        assertTrue(f0.lightPressed)

        val f1 = recorder.nextPlaybackFrame(dummyFacing = -1f)
        assertEquals(1f, f1.moveX, 0.0001f)
        assertFalse(f1.lightPressed)

        // Wraps cleanly back to frame 0
        val f2 = recorder.nextPlaybackFrame(dummyFacing = 1f)
        assertEquals(1f, f2.moveX, 0.0001f)
        assertTrue(f2.lightPressed)

        recorder.stop()
        assertEquals(TrainingRecorderMode.IDLE, recorder.mode)
        assertEquals(2, recorder.recordedFrames)

        recorder.clear()
        assertEquals(0, recorder.recordedFrames)
        assertFalse(recorder.togglePlayback())
    }

    @Test
    fun `TrainingRecorder auto-stops at 300-frame cap`() {
        val recorder = TrainingRecorder()
        recorder.startRecording()
        for (i in 1 until TrainingRecorder.MAX_RECORD_FRAMES) {
            assertTrue("Expected recording active at frame $i", recorder.recordFrame(PlayerInputState(), 1f))
        }
        assertFalse(recorder.recordFrame(PlayerInputState(), 1f))
        assertEquals(TrainingRecorderMode.IDLE, recorder.mode)
        assertEquals(TrainingRecorder.MAX_RECORD_FRAMES, recorder.recordedFrames)
    }

    @Test
    fun `CombatEngine routes explicit P2 input only when local 2P is active in Versus`() {
        val engine = createEngine()
        val p1 = FighterCatalog.byId("seraph")
        val p2 = FighterCatalog.byId("titan")
        val stage = StageCatalog.byId("ruined_sector")

        val arcadeSnap = engine.startMatch(p1, p2, stage, GameMode.ARCADE, Difficulty.NORMAL, isP2Human = true)
        assertFalse("Local 2P must be forced off outside Versus", arcadeSnap.isP2Human)

        val vsSnap = engine.startMatch(p1, p2, stage, GameMode.VERSUS, Difficulty.NORMAL, isP2Human = true)
        assertTrue(vsSnap.isP2Human)
        val startSnap = advanceToFighting(engine)
        val startP2X = startSnap.p2.x

        var snap = startSnap
        repeat(10) {
            snap = engine.step(PlayerInputState(), p2Input = PlayerInputState(moveX = -1f))
        }
        assertTrue("Expected P2 to walk left under explicit P2 input", snap.p2.x < startP2X)

        snap = engine.step(PlayerInputState(), p2Input = PlayerInputState(lightPressed = true))
        assertEquals(ActionType.LIGHT_1, snap.p2.action)
    }

    @Test
    fun `CombatEngine applies Survival starting HP and meter and ends match on roundsToWin = 1`() {
        val engine = createEngine()
        val p1 = FighterCatalog.byId("titan")
        val p2 = FighterCatalog.byId("sable")
        val stage = StageCatalog.byId("neon_rooftop")

        val initial = engine.startMatch(
            p1Fighter = p1,
            p2Fighter = p2,
            stageSpec = stage,
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.EASY,
            isP2Human = true,
            roundsToWin = 1,
            p1StartingHealth = 520f,
            p1StartingMeter = 22.5f
        )
        assertEquals(520f, initial.p1.health, 0.01f)
        assertEquals(22.5f, initial.p1.ultimateMeter, 0.01f)

        var snap = advanceToFighting(engine)
        var ticks = 0
        while (snap.phase != MatchPhase.MATCH_OVER && ticks < 3000) {
            val dx = snap.p2.x - snap.p1.x
            val dir = if (dx >= 0f) 1f else -1f
            val inRange = kotlin.math.abs(dx) <= 1.25f
            val attack = inRange && ticks % 6 == 0
            snap = engine.step(
                p1Input = PlayerInputState(moveX = if (inRange) 0f else dir, heavyPressed = attack),
                p2Input = PlayerInputState()
            )
            ticks++
        }
        assertEquals(
            "Expected MATCH_OVER after KO (p2Hp=${snap.p2.health}, p1Hp=${snap.p1.health}, rounds=${snap.p1.roundsWon}-${snap.p2.roundsWon}, dist=${snap.p2.x - snap.p1.x})",
            MatchPhase.MATCH_OVER,
            snap.phase
        )
        assertEquals(1, snap.p1.roundsWon)
        assertEquals(0, snap.p2.roundsWon)
        val telemetry = snap.lastTelemetry!!
        assertTrue(telemetry.p1Won)
        assertTrue(telemetry.isP2Human)
        assertEquals(snap.p1.health, telemetry.p1RemainingHealth, 0.01f)
    }

    @Test
    fun `CombatEngine training recorder stops on reset and preset change without clearing frames`() {
        val engine = createEngine()
        val p1 = FighterCatalog.byId("kaelen")
        val p2 = FighterCatalog.byId("mira")
        val stage = StageCatalog.byId("neon_rooftop")

        engine.startMatch(p1, p2, stage, GameMode.TRAINING, Difficulty.NORMAL)
        advanceToFighting(engine)

        val recSnap = engine.toggleTrainingRecord()
        assertEquals(TrainingRecorderMode.RECORDING, recSnap.trainingRecorderMode)
        repeat(5) {
            engine.step(PlayerInputState(moveX = 1f))
        }
        val stopped = engine.toggleTrainingRecord()
        assertEquals(TrainingRecorderMode.IDLE, stopped.trainingRecorderMode)
        assertEquals(5, stopped.trainingRecordedFrames)

        val playing = engine.toggleTrainingPlayback()
        assertEquals(TrainingRecorderMode.PLAYING, playing.trainingRecorderMode)

        val afterReset = engine.resetTrainingPositions()
        assertEquals(TrainingRecorderMode.IDLE, afterReset.trainingRecorderMode)
        assertEquals(5, afterReset.trainingRecordedFrames)

        engine.toggleTrainingPlayback()
        engine.setTrainingDummyPreset(TrainingDummyPreset.AUTO_BLOCK)
        val afterPreset = engine.step(PlayerInputState())
        assertEquals(TrainingRecorderMode.IDLE, afterPreset.trainingRecorderMode)
        assertEquals(5, afterPreset.trainingRecordedFrames)
    }

    @Test
    fun `CombatFrameDataCatalog computes exact first-active-frame advantage and cancel tags`() {
        val entries = CombatFrameDataCatalog.entriesFor(FighterCatalog.byId("kaelen"))
            .associateBy { it.action }

        val light1 = entries.getValue(ActionType.LIGHT_1)
        assertEquals(1, light1.onHitAdvantage)
        assertEquals("+1f", light1.onHitText)
        assertEquals(-3, light1.onBlockAdvantage)
        assertEquals("-3f", light1.onBlockText)
        assertEquals(listOf("CHAIN", "SP/EX"), light1.cancelTags)

        val light3 = entries.getValue(ActionType.LIGHT_3)
        assertEquals(18, light3.onHitAdvantage)
        assertEquals("+18f KD", light3.onHitText)
        assertEquals(-10, light3.onBlockAdvantage)
        assertEquals("-10f", light3.onBlockText)
        assertEquals(listOf("KD"), light3.cancelTags)

        val grab = entries.getValue(ActionType.GRAB)
        assertNull(grab.onBlockAdvantage)
        assertEquals("UNBLK", grab.onBlockText)

        val dodge = entries.getValue(ActionType.DODGE)
        assertNull(dodge.onHitAdvantage)
        assertEquals("—", dodge.onHitText)
        assertNull(dodge.onBlockAdvantage)
        assertEquals("—", dodge.onBlockText)
    }

    @Test
    fun `shouldStackPanes respects 600dp breakpoint and ignores zero or negative width`() {
        assertTrue(shouldStackPanes(599f))
        assertTrue(shouldStackPanes(360f))
        assertFalse(shouldStackPanes(600f))
        assertFalse(shouldStackPanes(840f))
        assertFalse(shouldStackPanes(0f))
        assertFalse(shouldStackPanes(-12f))
    }

    @Test
    fun `LiveInputLatch preserves held axes and consumes edge triggers once`() {
        val latch = LiveInputLatch()
        latch.setAxis(0.65f, crouch = true, up = false)
        latch.setBlockHeld(true)
        latch.triggerLight()
        latch.triggerSidestep(-1f)

        val first = latch.consume()
        assertEquals(0.65f, first.moveX, 0.0001f)
        assertTrue(first.crouchHeld)
        assertTrue(first.blockHeld)
        assertTrue(first.lightPressed)
        assertEquals(-1f, first.sidestepDir, 0.0001f)

        val second = latch.consume()
        assertEquals(0.65f, second.moveX, 0.0001f)
        assertTrue(second.crouchHeld)
        assertTrue(second.blockHeld)
        assertFalse(second.lightPressed)
        assertEquals(0f, second.sidestepDir, 0.0001f)

        latch.reset()
        val afterReset = latch.consume()
        assertEquals(0f, afterReset.moveX, 0.0001f)
        assertFalse(afterReset.crouchHeld)
        assertFalse(afterReset.blockHeld)
    }

    @Test
    fun `CombatAiBrain emits one-shot presses once and clears them during decisionCooldown`() {
        val brain = CombatAiBrain(kotlin.random.Random(1))
        val f1 = FighterCatalog.byId("kaelen")
        val f2 = FighterCatalog.byId("mira")
        val p1 = FighterState(fighter = f1, x = 0f, facing = 1f, action = ActionType.GUARD_BREAK)
        val p2 = FighterState(fighter = f2, x = 1.4f, facing = -1f, health = f2.maxHealth, ultimateMeter = 100f)

        val first = brain.computeInput(GameMode.VERSUS, TrainingDummyPreset.STAND, Difficulty.HARD, 1L, p1, p2, emptyList())
        assertTrue("Expected initial punish decision to emit ultimatePressed", first.ultimatePressed)

        val duringCooldown = brain.computeInput(GameMode.VERSUS, TrainingDummyPreset.STAND, Difficulty.HARD, 2L, p1, p2, emptyList())
        assertFalse(duringCooldown.ultimatePressed)
        assertFalse(duringCooldown.exSpecialPressed)
        assertFalse(duringCooldown.specialPressed)
        assertFalse(duringCooldown.heavyPressed)
        assertFalse(duringCooldown.lightPressed)
        assertFalse(duringCooldown.grabPressed)
        assertFalse(duringCooldown.burstPressed)
        assertFalse(duringCooldown.dodgeTrigger)
        assertFalse(duringCooldown.jumpPressed)
        assertEquals(0f, duringCooldown.sidestepDir, 0.0001f)
    }
}
