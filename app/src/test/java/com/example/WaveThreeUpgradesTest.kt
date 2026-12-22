package com.example

import android.app.Application
import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.PosterFilter
import com.example.ai.PosterGalleryItem
import com.example.ai.PosterMetadata
import com.example.ai.filterPosters
import com.example.ai.readPosterMetadataSync
import com.example.ai.writePosterMetadataSync
import com.example.data.PlayerPrefsRepository
import com.example.engine.CombatAiBrain
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.ControlBindings
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterState
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.SpecialStyle
import com.example.model.TouchLayoutPreset
import com.example.model.TrainingDummyPreset
import com.example.viewmodel.GamepadInputRouter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WaveThreeUpgradesTest {

    @Test
    fun `player prefs persists survival active run, per-fighter bests, and wave 3 control settings`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(context)

        // Start clean
        repo.clearProgress(clearRecords = true, clearArcadeAndSurvival = true, clearTrials = true)

        val (customBindings, _) = ControlBindings().rebindWithSwap(
            BindingProfile.GAMEPAD,
            BindableAction.GRAB,
            KeyEvent.KEYCODE_BUTTON_THUMBL
        )
        val (customBindings2, _) = customBindings.rebindWithSwap(
            BindingProfile.P1_KEYBOARD,
            BindableAction.SPECIAL,
            KeyEvent.KEYCODE_P
        )
        val updatedSettings = GameSettings(
            survivalDifficultyRamp = false,
            touchLayoutPreset = TouchLayoutPreset.COMPACT_INNER,
            touchEdgeInsetDp = 28f,
            controlBindings = customBindings2
        )
        repo.saveSettings(updatedSettings)
        val loadedSettings = repo.settingsFlow.first()
        assertFalse(loadedSettings.survivalDifficultyRamp)
        assertEquals(TouchLayoutPreset.COMPACT_INNER, loadedSettings.touchLayoutPreset)
        assertEquals(28f, loadedSettings.touchEdgeInsetDp, 0.01f)
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_THUMBL,
            loadedSettings.controlBindings.codeFor(BindingProfile.GAMEPAD, BindableAction.GRAB)
        )
        assertEquals(
            KeyEvent.KEYCODE_P,
            loadedSettings.controlBindings.codeFor(BindingProfile.P1_KEYBOARD, BindableAction.SPECIAL)
        )

        // Per-fighter Survival bests + global best
        repo.saveSurvivalBest(streak = 4, fighterId = "seraph")
        repo.saveSurvivalBest(streak = 6, fighterId = "titan")
        repo.saveSurvivalBest(streak = 2, fighterId = "seraph") // lower should not overwrite

        // Active resumable Survival run
        repo.saveSurvivalActiveRun(
            fighterId = "seraph",
            nextWave = 5,
            healthFraction = 0.72f,
            meter = 45f,
            seenOpponentIds = listOf("titan", "nyx", "drax"),
            seenStageIds = listOf("ruined_sector", "cyber_alley")
        )
        val savedSurvival = repo.survivalProgressFlow.first()
        assertTrue(savedSurvival.hasActiveRun)
        assertEquals("seraph", savedSurvival.activeFighterId)
        assertEquals(5, savedSurvival.activeWave)
        assertEquals(0.72f, savedSurvival.activeHealthFraction, 0.01f)
        assertEquals(45f, savedSurvival.activeMeter, 0.01f)
        assertEquals(listOf("titan", "nyx", "drax"), savedSurvival.seenOpponentIds)
        assertEquals(listOf("ruined_sector", "cyber_alley"), savedSurvival.seenStageIds)
        assertEquals(6, savedSurvival.bestStreak)
        assertEquals("titan", savedSurvival.bestFighterId)
        assertEquals(4, savedSurvival.perFighterBest["seraph"])
        assertEquals(6, savedSurvival.perFighterBest["titan"])

        // clearSurvivalActiveRun removes only active run, keeps bests
        repo.clearSurvivalActiveRun()
        val afterActiveClear = repo.survivalProgressFlow.first()
        assertFalse(afterActiveClear.hasActiveRun)
        assertEquals(4, afterActiveClear.perFighterBest["seraph"])
        assertEquals(6, afterActiveClear.bestStreak)

        // clearProgress(clearArcadeAndSurvival = true) clears per-fighter bests and active run
        repo.saveSurvivalActiveRun("titan", 3, 0.5f, 10f, listOf("seraph"), listOf("ruined_sector"))
        repo.clearProgress(clearRecords = false, clearArcadeAndSurvival = true, clearTrials = false)
        val wiped = repo.survivalProgressFlow.first()
        assertFalse(wiped.hasActiveRun)
        assertEquals(0, wiped.bestStreak)
        assertTrue(wiped.perFighterBest.isEmpty())
    }

    @Test
    fun `poster metadata sidecar roundtrip, legacy fallback, and filterPosters work cleanly`() {
        val tempDir = File(ApplicationProvider.getApplicationContext<Application>().cacheDir, "poster_meta_test")
        tempDir.deleteRecursively()
        tempDir.mkdirs()

        try {
            val fileName = "poster_1700000000000.png"
            val meta = PosterMetadata(
                matchupLabel = "SERAPH VS TITAN",
                p1Id = "seraph",
                p2Id = "titan",
                mode = "SURVIVAL",
                grade = "S",
                savedAtMs = 1700000000000L
            )
            writePosterMetadataSync(tempDir, fileName, meta)
            val parsed = readPosterMetadataSync(tempDir, fileName)
            assertNotNull(parsed)
            assertEquals(meta, parsed)

            // Missing sidecar -> null (legacy fallback)
            assertNull(readPosterMetadataSync(tempDir, "poster_last.png"))

            // Corrupt JSON sidecar -> null (no crash)
            File(tempDir, "poster_corrupt.json").writeText("{not valid json")
            assertNull(readPosterMetadataSync(tempDir, "poster_corrupt.png"))

            // Filter verification across all 5 PosterFilter modes
            val thumb = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
            val items = listOf(
                PosterGalleryItem("1", "p1.png", 1L, "L1", thumb, meta), // SURVIVAL, S
                PosterGalleryItem(
                    "2",
                    "p2.png",
                    2L,
                    "L2",
                    thumb,
                    PosterMetadata("KAELEN VS NYX", "kaelen", "nyx", "ARCADE", "A", 2L)
                ),
                PosterGalleryItem(
                    "3",
                    "p3.png",
                    3L,
                    "L3",
                    thumb,
                    PosterMetadata("SERAPH VS DRAX", "seraph", "drax", "VERSUS", "S", 3L)
                ),
                PosterGalleryItem("4", "last.png", 4L, "LEGACY", thumb, null)
            )
            assertEquals(4, filterPosters(items, PosterFilter.ALL).size)
            assertEquals(listOf("1", "3"), filterPosters(items, PosterFilter.S_RANK).map { it.id })
            assertEquals(listOf("2"), filterPosters(items, PosterFilter.ARCADE).map { it.id })
            assertEquals(listOf("1"), filterPosters(items, PosterFilter.SURVIVAL).map { it.id })
            assertEquals(listOf("3"), filterPosters(items, PosterFilter.VERSUS).map { it.id })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `gamepad input router honors custom rebound action and sidestep bindings`() {
        val router = GamepadInputRouter()
        val p1Events = mutableListOf<String>()
        val sink = object : GamepadInputRouter.ActionSink {
            override fun setAxis(moveX: Float, crouch: Boolean, up: Boolean) {}
            override fun setUpHeld(held: Boolean) {}
            override fun triggerJump() {}
            override fun triggerDodge() { p1Events += "dodge" }
            override fun setBlockHeld(held: Boolean) { p1Events += "block:$held" }
            override fun triggerLight() { p1Events += "light" }
            override fun triggerHeavy() { p1Events += "heavy" }
            override fun triggerSpecial() { p1Events += "special" }
            override fun triggerExSpecial() { p1Events += "ex" }
            override fun triggerGrab() { p1Events += "grab" }
            override fun triggerBurst() { p1Events += "burst" }
            override fun triggerUltimate() { p1Events += "ultimate" }
            override fun triggerSidestep(dir: Float) { p1Events += "step:$dir" }
        }
        val noopSink = object : GamepadInputRouter.ActionSink {
            override fun setAxis(moveX: Float, crouch: Boolean, up: Boolean) {}
            override fun setUpHeld(held: Boolean) {}
            override fun triggerJump() {}
            override fun triggerDodge() {}
            override fun setBlockHeld(held: Boolean) {}
            override fun triggerLight() {}
            override fun triggerHeavy() {}
            override fun triggerSpecial() {}
            override fun triggerExSpecial() {}
            override fun triggerGrab() {}
            override fun triggerBurst() {}
            override fun triggerUltimate() {}
        }

        // Swap BUTTON_A (default LIGHT) with BUTTON_Y (default GRAB)
        val (custom, swapped) = ControlBindings().rebindWithSwap(
            BindingProfile.GAMEPAD,
            BindableAction.GRAB,
            KeyEvent.KEYCODE_BUTTON_A
        )
        assertEquals(BindableAction.LIGHT, swapped)

        val handledA = router.dispatchKey(
            deviceId = 7,
            action = KeyEvent.ACTION_DOWN,
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            repeatCount = 0,
            isP2Human = false,
            isPaused = false,
            p1Sink = sink,
            p2Sink = noopSink,
            onPause = {},
            bindings = custom
        )
        val handledY = router.dispatchKey(
            deviceId = 7,
            action = KeyEvent.ACTION_DOWN,
            keyCode = KeyEvent.KEYCODE_BUTTON_Y,
            repeatCount = 0,
            isP2Human = false,
            isPaused = false,
            p1Sink = sink,
            p2Sink = noopSink,
            onPause = {},
            bindings = custom
        )
        val handledStepIn = router.dispatchKey(
            deviceId = 7,
            action = KeyEvent.ACTION_DOWN,
            keyCode = custom.codeFor(BindingProfile.GAMEPAD, BindableAction.SIDESTEP_IN),
            repeatCount = 0,
            isP2Human = false,
            isPaused = false,
            p1Sink = sink,
            p2Sink = noopSink,
            onPause = {},
            bindings = custom
        )

        assertTrue(handledA)
        assertTrue(handledY)
        assertTrue(handledStepIn)
        assertEquals(listOf("grab", "light", "step:-1.0"), p1Events)
    }

    @Test
    fun `combat ai brain clears one-shot triggers during cooldown ticks`() {
        val grapplerSpec = FighterCatalog.fighters.first { it.specialStyle == SpecialStyle.GUILLOTINE_CHOKE_GRAB }
        val p1 = FighterState(fighter = FighterCatalog.fighters.first { it.id != grapplerSpec.id }, x = 0.0f, facing = 1f)
        val p2 = FighterState(fighter = grapplerSpec, x = 1.2f, facing = -1f)
        val brain = CombatAiBrain(Random(123))

        var sawAttack = false
        var previousHadOneShot = false
        for (tick in 0L until 40L) {
            val input = brain.computeInput(
                mode = GameMode.VERSUS,
                preset = TrainingDummyPreset.STAND,
                difficulty = Difficulty.HARD,
                frameTick = tick,
                p1 = p1,
                p2 = p2,
                projectiles = emptyList()
            )
            val hasOneShot = input.lightPressed || input.heavyPressed || input.specialPressed ||
                input.exSpecialPressed || input.grabPressed || input.burstPressed ||
                input.ultimatePressed || input.dodgeTrigger || input.jumpPressed
            if (previousHadOneShot) {
                // Immediately after a decision sets cooldown > 0, one-shot presses must be cleared.
                assertFalse("Expected one-shot triggers cleared on cooldown tick $tick", hasOneShot)
            }
            if (hasOneShot) sawAttack = true
            previousHadOneShot = hasOneShot
        }
        assertTrue(sawAttack)
    }
}
