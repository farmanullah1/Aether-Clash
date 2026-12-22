package com.example

import android.app.Application
import android.graphics.Bitmap
import android.os.Looper
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ArtGenUiState
import com.example.ai.ArtMode
import com.example.ai.ArtStudioViewModel
import com.example.ai.BundledArtCatalog
import com.example.ai.MAX_SAVED_POSTERS
import com.example.ai.artFileName
import com.example.ai.buildScoutKey
import com.example.ai.buildScoutingPrompt
import com.example.data.PlayerPrefsRepository
import com.example.model.ArcadeProgress
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.HeadToHeadRecord
import com.example.model.MatchTelemetry
import com.example.model.ScreenRoute
import com.example.model.StageCatalog
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.GamepadInputRouter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WaveOneUpgradesTest {

    private fun awaitMainLooperCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15L)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not satisfied within ${timeoutMs}ms", predicate())
    }

    private fun sampleTelemetry(
        p1Id: String = "seraph",
        p2Id: String = "titan",
        stageId: String = "ruined_sector",
        mode: GameMode = GameMode.VERSUS,
        p1Won: Boolean = true,
        isP2Human: Boolean = false,
        p1RemainingHealth: Float = 600f,
        p1RemainingMeter: Float = 50f
    ): MatchTelemetry = MatchTelemetry(
        p1FighterId = p1Id,
        p2FighterId = p2Id,
        stageId = stageId,
        difficulty = Difficulty.NORMAL,
        gameMode = mode,
        p1Won = p1Won,
        p1RoundsWon = if (p1Won) 2 else 0,
        p2RoundsWon = if (p1Won) 0 else 2,
        p1DamageDealt = 1800f,
        p2DamageDealt = 400f,
        p1MaxCombo = 4,
        p1LightHits = 8,
        p1HeavyHits = 4,
        p1SpecialsUsed = 2,
        p1SpecialsHit = 2,
        p1GrabsLanded = 1,
        p1UltimatesUsed = 0,
        p1BlocksSucceeded = 3,
        p1PerfectBlocks = 1,
        p1WhiffedAttacks = 2,
        totalMatchSeconds = 42,
        timeBonus = 500,
        isP2Human = isP2Human,
        p1RemainingHealth = p1RemainingHealth,
        p1RemainingMeter = p1RemainingMeter
    )

    @Test
    fun `buildArcadeLadder generates distinct 4-stage ladders with boss rotation and ruined_sector`() {
        var sawSeraph = false
        var sawTitanBoss = false
        var sawDraxBoss = false
        var sawNyxBoss = false

        for (seed in 0 until 80) {
            val (opponents, stages) = GameViewModel.buildArcadeLadder("kaelen", Random(seed))
            assertTrue(GameViewModel.isValidArcadeLadder("kaelen", opponents, stages))
            assertEquals(4, opponents.size)
            assertEquals(4, opponents.toSet().size)
            assertFalse("kaelen" in opponents)
            assertTrue(opponents.last() in GameViewModel.ARCADE_BOSS_POOL)

            assertEquals(4, stages.size)
            assertEquals(4, stages.toSet().size)
            val ruinsIdx = stages.indexOf(BundledArtCatalog.FEATURED_STAGE_ID)
            assertTrue("Expected ruined_sector at stage 3 or 4, got $ruinsIdx", ruinsIdx == 2 || ruinsIdx == 3)

            if ("seraph" in opponents) sawSeraph = true
            when (opponents.last()) {
                "titan" -> sawTitanBoss = true
                "drax" -> sawDraxBoss = true
                "nyx" -> sawNyxBoss = true
            }
        }

        assertTrue("Expected seraph to appear as an Arcade opponent", sawSeraph)
        assertTrue("Expected titan in boss rotation", sawTitanBoss)
        assertTrue("Expected drax in boss rotation", sawDraxBoss)
        assertTrue("Expected nyx in boss rotation", sawNyxBoss)

        // Boss pool excludes P1
        val (titanOpps, _) = GameViewModel.buildArcadeLadder("titan", Random(123))
        assertFalse("titan" in titanOpps)
        assertTrue(titanOpps.last() in listOf("drax", "nyx"))
    }

    @Test
    fun `Arcade ladder persists across resume and falls back deterministically for legacy saves`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        val p1 = FighterCatalog.byId("seraph")

        val vm1 = GameViewModel(app)
        vm1.openMode(GameMode.ARCADE)
        vm1.selectP1Fighter(p1)
        val (firstFoe, firstStage) = vm1.prepareNewArcadeRun(p1, Random(7))
        val (secondFoe, secondStage) = vm1.previewArcadeMatchup(p1, 1)

        runBlocking(Dispatchers.IO) {
            vm1.commitMatchOutcome(
                sampleTelemetry(
                    p1Id = p1.id,
                    p2Id = firstFoe.id,
                    stageId = firstStage.id,
                    mode = GameMode.ARCADE,
                    p1Won = true
                ),
                currentStageIndex = 0
            )
        }

        val saved = runBlocking(Dispatchers.IO) { repo.arcadeProgressFlow.first() }
        assertEquals(1, saved.stageIndex)
        assertEquals(4, saved.opponentIds.size)
        assertEquals(4, saved.stageIds.size)
        assertEquals(secondFoe.id, saved.opponentIds[1])
        assertEquals(secondStage.id, saved.stageIds[1])

        // Fresh ViewModel resumes the exact persisted ladder
        val vm2 = GameViewModel(app)
        awaitMainLooperCondition { vm2.arcadeProgress.value.stageIndex == 1 && vm2.arcadeProgress.value.opponentIds.size == 4 }
        val (resumedFoe, resumedStage) = vm2.previewArcadeMatchup(p1, 1)
        assertEquals(secondFoe.id, resumedFoe.id)
        assertEquals(secondStage.id, resumedStage.id)

        // Legacy empty-ladder save uses deterministic fallback
        runBlocking(Dispatchers.IO) {
            repo.saveArcadeProgress(
                ArcadeProgress(stageIndex = 3, fighterId = p1.id, opponentIds = emptyList(), stageIds = emptyList())
            )
        }
        val vmLegacy = GameViewModel(app)
        awaitMainLooperCondition { vmLegacy.arcadeProgress.value.stageIndex == 3 && vmLegacy.arcadeProgress.value.opponentIds.isEmpty() }
        val (legacyBoss, legacyStage) = vmLegacy.previewArcadeMatchup(p1, 3)
        assertEquals("drax", legacyBoss.id)
        assertEquals(StageCatalog.stages[GameViewModel.ARCADE_STAGE_INDICES[3]].id, legacyStage.id)
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `Survival carries over 30 percent HP heal capped at max, 25 percent meter, and tracks best streak`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        val vm = GameViewModel(app)
        val p1 = FighterCatalog.byId("seraph")
        val maxHp = p1.maxHealth

        vm.openMode(GameMode.SURVIVAL)
        vm.selectP1Fighter(p1)

        val winWave1 = sampleTelemetry(
            p1Id = p1.id,
            p2Id = "kaelen",
            mode = GameMode.SURVIVAL,
            p1Won = true,
            p1RemainingHealth = maxHp * 0.50f,
            p1RemainingMeter = 80f
        )
        runBlocking(Dispatchers.IO) { vm.commitMatchOutcome(winWave1) }
        assertEquals(1, vm.survivalLastClearedStreak.value)
        assertEquals(0.80f, vm.survivalCarryHealthFraction.value, 0.001f)
        val saved1 = runBlocking(Dispatchers.IO) { repo.survivalProgressFlow.first() }
        assertEquals(1, saved1.bestStreak)
        assertEquals(p1.id, saved1.bestFighterId)

        // Advance to wave 2 and verify carried HP + 25% meter (80 * 0.25 = 20)
        val telField = GameViewModel::class.java.getDeclaredField("_lastTelemetry").apply { isAccessible = true }
        (telField.get(vm) as MutableStateFlow<MatchTelemetry?>).value = winWave1
        vm.advanceArcadeOrRematch()
        val wave2Snap = vm.combatSnapshot.value!!
        assertEquals(2, vm.survivalWave.value)
        assertEquals(maxHp * 0.80f, wave2Snap.p1.health, 0.05f)
        assertEquals(20f, wave2Snap.p1.ultimateMeter, 0.05f)
        vm.navigateTo(ScreenRoute.MAIN_MENU)

        // Win wave 2 near full HP -> capped at 100%
        val winWave2 = sampleTelemetry(
            p1Id = p1.id,
            p2Id = "mira",
            mode = GameMode.SURVIVAL,
            p1Won = true,
            p1RemainingHealth = maxHp * 0.90f,
            p1RemainingMeter = 100f
        )
        runBlocking(Dispatchers.IO) { vm.commitMatchOutcome(winWave2) }
        assertEquals(2, vm.survivalLastClearedStreak.value)
        assertEquals(1.0f, vm.survivalCarryHealthFraction.value, 0.001f)

        // Lose on wave 2 -> active streak resets, best streak stays 2
        val loss = sampleTelemetry(p1Id = p1.id, p2Id = "drax", mode = GameMode.SURVIVAL, p1Won = false)
        runBlocking(Dispatchers.IO) { vm.commitMatchOutcome(loss) }
        assertEquals(1, vm.survivalWave.value)
        assertEquals(1, vm.survivalLastClearedStreak.value)
        assertEquals(1.0f, vm.survivalCarryHealthFraction.value, 0.001f)
        val savedAfterLoss = runBlocking(Dispatchers.IO) { repo.survivalProgressFlow.first() }
        assertEquals(2, savedAfterLoss.bestStreak)
    }

    @Test
    fun `Local 2P toggle is restricted to Versus and skips fighter and head-to-head stats`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        val vm = GameViewModel(app)

        vm.openMode(GameMode.VERSUS)
        vm.setP2Human(true)
        assertTrue(vm.isP2Human.value)

        runBlocking(Dispatchers.IO) {
            vm.commitMatchOutcome(
                sampleTelemetry(p1Id = "seraph", p2Id = "titan", mode = GameMode.VERSUS, p1Won = true, isP2Human = true)
            )
        }
        val recordsAfter2P = runBlocking(Dispatchers.IO) { repo.fighterRecordsFlow.first() }
        val h2hAfter2P = runBlocking(Dispatchers.IO) { repo.headToHeadRecordsFlow.first() }
        assertEquals(0, recordsAfter2P["seraph"]?.wins ?: 0)
        assertTrue(h2hAfter2P.isEmpty())

        // Opening Arcade or Training forces isP2Human off
        vm.openMode(GameMode.ARCADE)
        assertFalse(vm.isP2Human.value)
        vm.setP2Human(true)
        assertFalse(vm.isP2Human.value)
    }

    @Test
    fun `PlayerPrefsRepository clearProgress selectively clears buckets without resetting settings`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)

        val customSettings = GameSettings(difficulty = Difficulty.HARD, sfxVolume = 0.25f, hapticsEnabled = false)
        repo.saveSettings(customSettings)
        repo.recordMatchResult("seraph", won = true, maxCombo = 6, opponentId = "titan")
        repo.saveArcadeProgress(ArcadeProgress(stageIndex = 2, bestScore = 3500, fighterId = "seraph"))
        repo.saveSurvivalBest(4, "seraph")
        repo.markComboTrialCleared("seraph_trial_1")

        // Clear records only
        repo.clearProgress(clearRecords = true, clearArcadeAndSurvival = false, clearTrials = false)
        assertEquals(0, repo.fighterRecordsFlow.first()["seraph"]?.wins ?: 0)
        assertTrue(repo.headToHeadRecordsFlow.first().isEmpty())
        assertEquals(3500, repo.arcadeProgressFlow.first().bestScore)
        assertEquals(4, repo.survivalProgressFlow.first().bestStreak)
        assertTrue("seraph_trial_1" in repo.clearedComboTrialsFlow.first())
        assertEquals(customSettings, repo.settingsFlow.first())

        // Clear arcade & survival only
        repo.clearProgress(clearRecords = false, clearArcadeAndSurvival = true, clearTrials = false)
        assertEquals(ArcadeProgress(), repo.arcadeProgressFlow.first())
        assertEquals(0, repo.survivalProgressFlow.first().bestStreak)
        assertTrue("seraph_trial_1" in repo.clearedComboTrialsFlow.first())
        assertEquals(customSettings, repo.settingsFlow.first())

        // Clear trials only
        repo.clearProgress(clearRecords = false, clearArcadeAndSurvival = false, clearTrials = true)
        assertTrue(repo.clearedComboTrialsFlow.first().isEmpty())
        assertEquals(customSettings, repo.settingsFlow.first())
    }

    @Test
    fun `FightCoach scouting key and prompt change with career and head-to-head records`() {
        val p1 = FighterCatalog.byId("seraph")
        val p2 = FighterCatalog.byId("titan")
        val stage = StageCatalog.byId("ruined_sector")

        val baseKey = buildScoutKey(p1, p2, stage, Difficulty.NORMAL)
        val rec = FighterRecord(wins = 5, losses = 2, highestCombo = 7)
        val h2h = HeadToHeadRecord(wins = 1, losses = 3)
        val updatedKey = buildScoutKey(p1, p2, stage, Difficulty.NORMAL, rec, h2h)
        assertNotEquals(baseKey, updatedKey)

        val prompt = buildScoutingPrompt(p1, p2, stage, Difficulty.NORMAL, rec, h2h)
        assertTrue("Expected career W-L in prompt", "5W-2L" in prompt)
        assertTrue("Expected H2H W-L in prompt", "1W-3L" in prompt)
        assertTrue("Expected trailing hint in prompt", "trailing" in prompt)
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `ArtStudioViewModel loads legacy poster, caps gallery at 12, deletes items, and keeps artFileName contract`() {
        assertEquals("poster_last.png", artFileName(ArtMode.VICTORY_POSTER, "anything"))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val artDir = File(app.filesDir, "ai_art").apply {
            deleteRecursively()
            mkdirs()
        }
        val legacyFile = File(artDir, "poster_last.png")
        val sample = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888)
        FileOutputStream(legacyFile).use { out -> sample.compress(Bitmap.CompressFormat.PNG, 100, out) }
        legacyFile.setLastModified(1_000_000L)

        val vm = ArtStudioViewModel(app)
        awaitMainLooperCondition { vm.savedPosters.value.size == 1 && vm.savedPosters.value.first().id == "last" }

        val uiField = ArtStudioViewModel::class.java.getDeclaredField("_uiState").apply { isAccessible = true }
        val totalToSave = MAX_SAVED_POSTERS + 1
        for (i in 0 until totalToSave) {
            val bmp = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888)
            (uiField.get(vm) as MutableStateFlow<ArtGenUiState>).value = ArtGenUiState.Success(
                bitmap = bmp,
                mode = ArtMode.VICTORY_POSTER,
                targetId = "pending_$i",
                caption = "POSTER $i",
                modelLabel = "NANO BANANA 3",
                isSaved = false
            )
            vm.saveCurrentArtToRoster()
            awaitMainLooperCondition {
                val cur = vm.uiState.value as? ArtGenUiState.Success
                cur != null && cur.bitmap === bmp && cur.isSaved
            }
        }

        assertEquals(MAX_SAVED_POSTERS, vm.savedPosters.value.size)
        val diskCount = artDir.listFiles()?.count { it.name.startsWith("poster_") && it.name.endsWith(".png") } ?: 0
        assertEquals(MAX_SAVED_POSTERS, diskCount)
        assertFalse("Oldest legacy poster should be pruned beyond cap", legacyFile.exists())

        val newestId = vm.savedPosters.value.first().id
        vm.deletePoster(newestId)
        awaitMainLooperCondition { vm.savedPosters.value.size == MAX_SAVED_POSTERS - 1 }
        assertTrue(vm.savedPosters.value.none { it.id == newestId })
    }

    private class RecordingSink : GamepadInputRouter.ActionSink {
        val events = mutableListOf<String>()
        var lastMoveX = 0f
        var lastCrouch = false
        var isBlocking = false

        override fun setAxis(moveX: Float, crouch: Boolean, up: Boolean) {
            lastMoveX = moveX
            lastCrouch = crouch
        }
        override fun setUpHeld(held: Boolean) {}
        override fun triggerJump() { events += "jump" }
        override fun triggerDodge() { events += "dodge" }
        override fun setBlockHeld(held: Boolean) { isBlocking = held }
        override fun triggerLight() { events += "light" }
        override fun triggerHeavy() { events += "heavy" }
        override fun triggerSpecial() { events += "special" }
        override fun triggerExSpecial() { events += "ex" }
        override fun triggerGrab() { events += "grab" }
        override fun triggerBurst() { events += "burst" }
        override fun triggerUltimate() { events += "ultimate" }
    }

    @Test
    fun `GamepadInputRouter maps buttons, deadzone, LB+RB burst, Start pause, and second controller to P2`() {
        val router = GamepadInputRouter()
        val p1 = RecordingSink()
        val p2 = RecordingSink()
        var pauses = 0

        assertTrue(router.dispatchKey(10, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A, 0, true, false, p1, p2) { pauses++ })
        assertTrue(router.dispatchKey(10, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_B, 0, true, false, p1, p2) { pauses++ })
        assertTrue(router.dispatchKey(10, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_START, 0, true, false, p1, p2) { pauses++ })
        assertEquals(listOf("light", "heavy"), p1.events)
        assertEquals(1, pauses)

        // LB + RB chord triggers burst
        router.dispatchKey(10, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_L1, 0, true, false, p1, p2) {}
        router.dispatchKey(10, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R1, 0, true, false, p1, p2) {}
        assertTrue("burst" in p1.events)

        // Stick inside deadzone -> 0; outside deadzone -> applied
        router.dispatchMotion(10, 0.12f, 0f, 0f, 0f, 0f, 0f, true, p1, p2)
        assertEquals(0f, p1.lastMoveX, 0.001f)
        router.dispatchMotion(10, 0.8f, 0.7f, 0f, 0f, 0.9f, 0f, true, p1, p2)
        assertEquals(0.8f, p1.lastMoveX, 0.001f)
        assertTrue(p1.lastCrouch)
        assertTrue("dodge" in p1.events)

        // Second device ignored in solo mode, routed to P2 in local 2P
        assertFalse(router.dispatchKey(20, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_X, 0, false, false, p1, p2) {})
        assertTrue(p2.events.isEmpty())
        assertTrue(router.dispatchKey(20, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_X, 0, true, false, p1, p2) {})
        assertEquals(listOf("special"), p2.events)
    }
}
