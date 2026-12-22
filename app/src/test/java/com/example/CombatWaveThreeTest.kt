package com.example

import com.example.engine.AiFighterProfile
import com.example.engine.SurvivalDifficultyScaler
import com.example.engine.TrainingRecorder
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.ControlBindings
import com.example.model.Difficulty
import com.example.model.PlayerInputState
import com.example.model.SpecialStyle
import com.example.model.TouchLayoutPreset
import com.example.model.TrainingRecorderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CombatWaveThreeTest {

    @Test
    fun `ai fighter profile covers all special styles with distinct archetypes`() {
        val profiles = SpecialStyle.entries.map { AiFighterProfile.forStyle(it) }
        assertEquals(10, profiles.size)
        profiles.forEach { profile ->
            assertTrue(profile.archetypeLabel.isNotBlank())
            assertTrue(profile.preferredCloseRange in 1.0f..2.5f)
            assertTrue(profile.preferredZoneRange > profile.preferredCloseRange)
            assertTrue(profile.grabBias in 0f..1f)
            assertTrue(profile.specialPokeBias in 0f..1f)
            assertTrue(profile.rushLightBias in 0f..1f)
            assertTrue(profile.antiAirBias in 0f..1f)
            assertTrue(profile.exBias in 0f..1f)
        }

        val grappler = AiFighterProfile.forStyle(SpecialStyle.GUILLOTINE_CHOKE_GRAB)
        val zoner = AiFighterProfile.forStyle(SpecialStyle.THUNDER_PALM_PROJECTILE)
        val rushdown = AiFighterProfile.forStyle(SpecialStyle.KNEE_STRIKE_RUSH)

        assertTrue(grappler.grabBias > zoner.grabBias)
        assertTrue(zoner.specialPokeBias > grappler.specialPokeBias)
        assertTrue(zoner.preferredZoneRange > rushdown.preferredZoneRange)
        assertTrue(rushdown.rushLightBias > grappler.rushLightBias)
    }

    @Test
    fun `survival difficulty scaler ramps per wave only when enabled`() {
        // Auto-ramp enabled
        assertEquals(Difficulty.EASY, SurvivalDifficultyScaler.resolve(Difficulty.EASY, 1, true))
        assertEquals(Difficulty.EASY, SurvivalDifficultyScaler.resolve(Difficulty.EASY, 2, true))
        assertEquals(Difficulty.NORMAL, SurvivalDifficultyScaler.resolve(Difficulty.EASY, 3, true))
        assertEquals(Difficulty.NORMAL, SurvivalDifficultyScaler.resolve(Difficulty.EASY, 5, true))
        assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.EASY, 6, true))

        assertEquals(Difficulty.NORMAL, SurvivalDifficultyScaler.resolve(Difficulty.NORMAL, 1, true))
        assertEquals(Difficulty.NORMAL, SurvivalDifficultyScaler.resolve(Difficulty.NORMAL, 3, true))
        assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.NORMAL, 4, true))
        assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.NORMAL, 9, true))

        assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.HARD, 1, true))
        assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.HARD, 10, true))

        // Auto-ramp disabled keeps base difficulty unchanged
        for (wave in listOf(1, 3, 4, 6, 12)) {
            assertEquals(Difficulty.EASY, SurvivalDifficultyScaler.resolve(Difficulty.EASY, wave, false))
            assertEquals(Difficulty.NORMAL, SurvivalDifficultyScaler.resolve(Difficulty.NORMAL, wave, false))
            assertEquals(Difficulty.HARD, SurvivalDifficultyScaler.resolve(Difficulty.HARD, wave, false))
        }
    }

    @Test
    fun `training recorder isolates 3 slots, normalizes facing, and cycles randomly`() {
        val recorder = TrainingRecorder(maxFrames = 10, random = Random(42))
        assertEquals(3, TrainingRecorder.SLOT_COUNT)
        assertFalse(recorder.hasAnyRecordedSlot)
        assertEquals(listOf(0, 0, 0), recorder.slotFrameCounts)

        // Slot 0: light punch moving forward (right when facing +1)
        recorder.selectSlot(0)
        recorder.startRecording()
        recorder.recordFrame(PlayerInputState(moveX = 1f, lightPressed = true), dummyFacing = 1f)
        recorder.recordFrame(PlayerInputState(moveX = 1f), dummyFacing = 1f)
        recorder.stop()

        // Slot 2: heavy punch moving forward (left when facing -1 -> normalized +1)
        recorder.selectSlot(2)
        recorder.startRecording()
        recorder.recordFrame(PlayerInputState(moveX = -1f, heavyPressed = true), dummyFacing = -1f)
        recorder.stop()

        assertTrue(recorder.hasAnyRecordedSlot)
        assertEquals(listOf(2, 0, 1), recorder.slotFrameCounts)
        assertEquals(TrainingRecorderMode.IDLE, recorder.mode)

        // Switching slots stops without erasing
        recorder.selectSlot(0)
        assertEquals(2, recorder.recordedFrames)
        assertTrue(recorder.startPlayback())
        val mirrored = recorder.nextPlaybackFrame(dummyFacing = -1f)
        assertEquals(-1f, mirrored.moveX, 0.001f)
        assertTrue(mirrored.lightPressed)

        // Random playback picks only populated slots (0 or 2, never empty slot 1)
        assertTrue(recorder.startRandomPlayback())
        assertTrue(recorder.isRandomPlayback)
        var sawLight = false
        var sawHeavy = false
        repeat(24) {
            val frame = recorder.nextPlaybackFrame(dummyFacing = 1f)
            if (frame.lightPressed) sawLight = true
            if (frame.heavyPressed) sawHeavy = true
        }
        assertTrue(sawLight)
        assertTrue(sawHeavy)

        // stop() retains all slots; clear() wipes all slots
        recorder.stop()
        assertFalse(recorder.isRandomPlayback)
        assertEquals(listOf(2, 0, 1), recorder.slotFrameCounts)

        recorder.clear()
        assertFalse(recorder.hasAnyRecordedSlot)
        assertEquals(listOf(0, 0, 0), recorder.slotFrameCounts)
    }

    @Test
    fun `control bindings swap conflicts, serialize overrides, and reset single profile`() {
        val defaults = ControlBindings()
        val p1LightDefault = defaults.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.LIGHT)
        val p1HeavyDefault = defaults.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.HEAVY)
        assertNotEquals(p1LightDefault, p1HeavyDefault)

        // Swapping LIGHT onto HEAVY's code exchanges both cleanly
        val (swapped, displaced) = defaults.rebindWithSwap(
            BindingProfile.P1_KEYBOARD,
            BindableAction.LIGHT,
            p1HeavyDefault
        )
        assertEquals(BindableAction.HEAVY, displaced)
        assertEquals(p1HeavyDefault, swapped.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.LIGHT))
        assertEquals(p1LightDefault, swapped.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.HEAVY))
        assertEquals(BindableAction.LIGHT, swapped.actionForCode(BindingProfile.P1_KEYBOARD, p1HeavyDefault))
        assertEquals(BindableAction.HEAVY, swapped.actionForCode(BindingProfile.P1_KEYBOARD, p1LightDefault))

        // Rebinding to an unused code leaves displaced null
        val customPadCode = 188
        val (padUpdated, padDisplaced) = swapped.rebindWithSwap(
            BindingProfile.GAMEPAD,
            BindableAction.BURST,
            customPadCode
        )
        assertNull(padDisplaced)
        assertEquals(customPadCode, padUpdated.codeFor(BindingProfile.GAMEPAD, BindableAction.BURST))

        // Serialize/parse roundtrip ignores malformed entries
        val serialized = ControlBindings.serializeOverrides(padUpdated.p1KeyOverrides)
        val parsed = ControlBindings.parseOverrides(serialized)
        assertEquals(padUpdated.p1KeyOverrides, parsed)
        assertEquals(emptyMap<BindableAction, Int>(), ControlBindings.parseOverrides("BAD:XYZ,NOPE"))

        // Resetting P1_KEYBOARD preserves GAMEPAD override
        val p1Reset = padUpdated.resetProfile(BindingProfile.P1_KEYBOARD)
        assertTrue(p1Reset.p1KeyOverrides.isEmpty())
        assertEquals(p1LightDefault, p1Reset.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.LIGHT))
        assertEquals(customPadCode, p1Reset.codeFor(BindingProfile.GAMEPAD, BindableAction.BURST))

        // Verify touch layout preset scale/inset sanity
        assertTrue(TouchLayoutPreset.COMPACT_INNER.extraHorizontalDp > TouchLayoutPreset.DEFAULT.extraHorizontalDp)
        assertTrue(TouchLayoutPreset.WIDE_TABLET.extraHorizontalDp > TouchLayoutPreset.COMPACT_INNER.extraHorizontalDp)
    }
}
