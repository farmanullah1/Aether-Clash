package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.os.Looper
import android.view.TextureView
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ArtGenUiState
import com.example.ai.ArtMode
import com.example.ai.ArtStudioViewModel
import com.example.ai.BundledArtCatalog
import com.example.ai.SHARED_ART_DIR_NAME
import com.example.ai.exportBitmapForShare
import com.example.ai.sanitizeShareFileName
import com.example.data.PlayerPrefsRepository
import com.example.gl.CombatGLSurfaceView
import com.example.model.ArcadeProgress
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.MatchTelemetry
import com.example.model.ScreenRoute
import com.example.model.StageCatalog
import com.example.model.VisualStyle
import com.example.ui.screens.computeMatchAccuracyPercent
import com.example.ui.screens.computeMatchGrade
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
import java.io.FileOutputStream
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Aether Clash", appName)
  }

  @Test
  fun `cleared combo trials persist in PlayerPrefsRepository`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = PlayerPrefsRepository(context)
    repo.markComboTrialCleared("mira_sweep_knee")
    val cleared = repo.clearedComboTrialsFlow.first()
    assertTrue("Expected mira_sweep_knee to persist in clearedComboTrialsFlow", "mira_sweep_knee" in cleared)
  }

  @Test
  fun `GameViewModel cycles showcase and swaps fighters in Versus`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.viewmodel.GameViewModel(app)
    val initialP1 = vm.selectedP1.value
    val initialStage = vm.selectedStage.value

    vm.cycleMenuShowcase()
    assertTrue("Expected showcase fighter to advance", vm.selectedP1.value.id != initialP1.id)
    assertTrue("Expected showcase stage to advance", vm.selectedStage.value.id != initialStage.id)

    val beforeP1 = vm.selectedP1.value
    val beforeP2 = vm.selectedP2.value
    vm.swapFighters()
    assertEquals(beforeP2.id, vm.selectedP1.value.id)
    assertEquals(beforeP1.id, vm.selectedP2.value.id)
  }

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

  @Test
  fun `GameViewModel resetSettingsToDefaults restores defaults`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    val vm = GameViewModel(app)
    shadowOf(Looper.getMainLooper()).idle()

    vm.updateDifficulty(Difficulty.HARD)
    vm.updateGraphicsQuality(GraphicsQuality.PERFORMANCE)
    vm.updateVisualStyle(VisualStyle.NEON_ARCADE)
    vm.updateSfxVolume(0.2f)
    assertTrue(vm.settings.value.hapticsEnabled)
    vm.toggleStageHazards(false)
    vm.toggleMenuCinematicBackdrop(false)
    vm.toggleHaptics(false)
    assertFalse(vm.settings.value.hapticsEnabled)
    assertTrue(vm.settings.value != GameSettings())
    awaitMainLooperCondition {
      val s = runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }
      !s.stageHazardsEnabled &&
        s.graphicsQuality == GraphicsQuality.PERFORMANCE &&
        !s.menuCinematicBackdrop &&
        !s.hapticsEnabled
    }

    vm.resetSettingsToDefaults()
    assertEquals(GameSettings(), vm.settings.value)
    awaitMainLooperCondition {
      runBlocking(Dispatchers.IO) { repo.settingsFlow.first() } == GameSettings()
    }
    assertEquals(GameSettings(), vm.settings.value)
  }

  @Test
  fun `GameViewModel practiceMatchup launches Training keeping matchup`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = GameViewModel(app)
    try {
      vm.openMode(GameMode.VERSUS)
      vm.swapFighters()
      vm.selectStage(StageCatalog.byId("space_station"))
      val expectedP1 = vm.selectedP1.value.id
      val expectedP2 = vm.selectedP2.value.id
      val expectedStage = vm.selectedStage.value.id

      vm.practiceMatchup()

      assertEquals(GameMode.TRAINING, vm.gameMode.value)
      assertEquals(ScreenRoute.COMBAT, vm.route.value)
      assertEquals(expectedP1, vm.selectedP1.value.id)
      assertEquals(expectedP2, vm.selectedP2.value.id)
      assertEquals(expectedStage, vm.selectedStage.value.id)
    } finally {
      vm.navigateTo(ScreenRoute.MAIN_MENU)
    }
  }

  @Test
  fun `GameViewModel preserves completed arcade champion score while resetting stored run`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    repo.saveArcadeProgress(
      ArcadeProgress(
        stageIndex = 3,
        winStreak = 3,
        score = 4200,
        bestScore = 4200,
        championCleared = false
      )
    )
    val vm = GameViewModel(app)
    val telemetry = MatchTelemetry(
      p1FighterId = "kaelen",
      p2FighterId = "drax",
      stageId = "final_throne",
      difficulty = Difficulty.NORMAL,
      gameMode = GameMode.ARCADE,
      p1Won = true,
      p1RoundsWon = 2,
      p2RoundsWon = 0,
      p1DamageDealt = 2100f,
      p2DamageDealt = 400f,
      p1MaxCombo = 5,
      p1LightHits = 8,
      p1HeavyHits = 4,
      p1SpecialsUsed = 3,
      p1SpecialsHit = 2,
      p1GrabsLanded = 1,
      p1UltimatesUsed = 1,
      p1BlocksSucceeded = 4,
      p1PerfectBlocks = 2,
      p1WhiffedAttacks = 2,
      totalMatchSeconds = 75,
      timeBonus = 1200
    )

    vm.commitMatchOutcome(telemetry, currentStageIndex = 3)

    // 4200 + 1000 + (4 * 250) + 1200 = 7400
    assertEquals(7400, vm.lastCompletedArcadeScore.value)
    assertEquals(4, vm.lastCompletedArcadeStreak.value)

    val saved = repo.arcadeProgressFlow.first()
    assertEquals(0, saved.stageIndex)
    assertEquals(0, saved.winStreak)
    assertEquals(0, saved.score)
    assertEquals(7400, saved.bestScore)
    assertTrue("Expected championCleared flag to persist", saved.championCleared)
  }

  @Test
  fun `post match accuracy and grade helpers score dominant win as S`() {
    val dominantWin = MatchTelemetry(
      p1FighterId = "kaelen",
      p2FighterId = "mira",
      stageId = "neon_rooftop",
      difficulty = Difficulty.HARD,
      gameMode = GameMode.VERSUS,
      p1Won = true,
      p1RoundsWon = 2,
      p2RoundsWon = 0,
      p1DamageDealt = 2000f,
      p2DamageDealt = 150f,
      p1MaxCombo = 6,
      p1LightHits = 10,
      p1HeavyHits = 4,
      p1SpecialsUsed = 4,
      p1SpecialsHit = 4,
      p1GrabsLanded = 2,
      p1UltimatesUsed = 1,
      p1BlocksSucceeded = 5,
      p1PerfectBlocks = 2,
      p1WhiffedAttacks = 5,
      totalMatchSeconds = 60,
      p1CounterHits = 3
    )
    assertEquals(80, computeMatchAccuracyPercent(dominantWin))
    assertEquals("S", computeMatchGrade(dominantWin))

    val emptyLoss = MatchTelemetry(
      p1FighterId = "kaelen",
      p2FighterId = "mira",
      stageId = "neon_rooftop",
      difficulty = Difficulty.NORMAL,
      gameMode = GameMode.VERSUS,
      p1Won = false,
      p1RoundsWon = 0,
      p2RoundsWon = 2,
      p1DamageDealt = 0f,
      p2DamageDealt = 2000f,
      p1MaxCombo = 0,
      p1LightHits = 0,
      p1HeavyHits = 0,
      p1SpecialsUsed = 0,
      p1SpecialsHit = 0,
      p1GrabsLanded = 0,
      p1UltimatesUsed = 0,
      p1BlocksSucceeded = 0,
      p1PerfectBlocks = 0,
      p1WhiffedAttacks = 0,
      totalMatchSeconds = 40
    )
    assertEquals(0, computeMatchAccuracyPercent(emptyLoss))
    assertEquals("C", computeMatchGrade(emptyLoss))
  }

  private fun sampleArcadeTelemetry(
    p1Won: Boolean,
    p1FighterId: String = "sable"
  ) = MatchTelemetry(
    p1FighterId = p1FighterId,
    p2FighterId = "mira",
    stageId = "neon_rooftop",
    difficulty = Difficulty.NORMAL,
    gameMode = GameMode.ARCADE,
    p1Won = p1Won,
    p1RoundsWon = if (p1Won) 2 else 0,
    p2RoundsWon = if (p1Won) 0 else 2,
    p1DamageDealt = if (p1Won) 2000f else 600f,
    p2DamageDealt = if (p1Won) 500f else 2000f,
    p1MaxCombo = 4,
    p1LightHits = 6,
    p1HeavyHits = 3,
    p1SpecialsUsed = 2,
    p1SpecialsHit = 2,
    p1GrabsLanded = 1,
    p1UltimatesUsed = 0,
    p1BlocksSucceeded = 2,
    p1PerfectBlocks = 1,
    p1WhiffedAttacks = 2,
    totalMatchSeconds = 50,
    timeBonus = 400
  )

  @Test
  fun `openMode Arcade preserves saved progress and continueArcadeRun restores fighter`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    runBlocking(Dispatchers.IO) {
      repo.saveArcadeProgress(
        ArcadeProgress(
          stageIndex = 2,
          winStreak = 2,
          score = 2500,
          bestScore = 3000,
          championCleared = true,
          fighterId = "sable"
        )
      )
    }
    val vm = GameViewModel(app)
    awaitMainLooperCondition {
      vm.arcadeProgress.value.stageIndex == 2 && vm.arcadeProgress.value.fighterId == "sable"
    }

    vm.openMode(GameMode.ARCADE)
    shadowOf(Looper.getMainLooper()).idle()
    Thread.sleep(50L)
    shadowOf(Looper.getMainLooper()).idle()

    val savedAfterOpen = runBlocking(Dispatchers.IO) { repo.arcadeProgressFlow.first() }
    assertEquals(2, savedAfterOpen.stageIndex)
    assertEquals(3000, savedAfterOpen.bestScore)
    assertTrue(savedAfterOpen.championCleared)
    assertEquals("sable", savedAfterOpen.fighterId)

    try {
      vm.continueArcadeRun()
      assertEquals("sable", vm.selectedP1.value.id)
      assertEquals(2, vm.arcadeStageIndex.value)
      assertEquals(GameMode.ARCADE, vm.gameMode.value)
    } finally {
      vm.navigateTo(ScreenRoute.MAIN_MENU)
    }
  }

  @Test
  @Suppress("UNCHECKED_CAST")
  fun `advanceArcadeOrRematch resets ladder to stage 0 after arcade defeat`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    runBlocking(Dispatchers.IO) {
      repo.saveArcadeProgress(
        ArcadeProgress(
          stageIndex = 2,
          winStreak = 2,
          score = 2000,
          bestScore = 2000,
          championCleared = false,
          fighterId = "sable"
        )
      )
    }
    val vm = GameViewModel(app)
    awaitMainLooperCondition { vm.arcadeProgress.value.stageIndex == 2 }

    try {
      vm.continueArcadeRun()
      assertEquals(2, vm.arcadeStageIndex.value)

      val lossTelemetry = sampleArcadeTelemetry(p1Won = false)
      runBlocking(Dispatchers.IO) {
        vm.commitMatchOutcome(lossTelemetry, currentStageIndex = 2)
      }
      val telemetryField = GameViewModel::class.java.getDeclaredField("_lastTelemetry").apply {
        isAccessible = true
      }
      (telemetryField.get(vm) as MutableStateFlow<MatchTelemetry?>).value = lossTelemetry

      vm.advanceArcadeOrRematch()
      assertEquals(0, vm.arcadeStageIndex.value)

      val saved = runBlocking(Dispatchers.IO) { repo.arcadeProgressFlow.first() }
      assertEquals(0, saved.stageIndex)
      assertEquals("", saved.fighterId)
      assertEquals(2000, saved.bestScore)
    } finally {
      vm.navigateTo(ScreenRoute.MAIN_MENU)
    }
  }

  @Test
  fun `commitMatchOutcome saves fighterId mid-ladder and clears on completion`() = runBlocking(Dispatchers.IO) {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    repo.saveArcadeProgress(
      ArcadeProgress(
        stageIndex = 0,
        winStreak = 0,
        score = 0,
        bestScore = 500,
        championCleared = false,
        fighterId = ""
      )
    )
    val vm = GameViewModel(app)

    vm.commitMatchOutcome(sampleArcadeTelemetry(p1Won = true, p1FighterId = "sable"), currentStageIndex = 0)
    val midRun = repo.arcadeProgressFlow.first()
    assertEquals(1, midRun.stageIndex)
    assertEquals("sable", midRun.fighterId)

    vm.commitMatchOutcome(sampleArcadeTelemetry(p1Won = true, p1FighterId = "sable"), currentStageIndex = 3)
    val completed = repo.arcadeProgressFlow.first()
    assertEquals(0, completed.stageIndex)
    assertEquals("", completed.fighterId)
    assertTrue(completed.championCleared)
  }

  @Test
  fun `CombatGLSurfaceView extends TextureView rather than GLSurfaceView`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val view: Any = CombatGLSurfaceView(context)
    assertTrue("Expected CombatGLSurfaceView to extend TextureView", view is TextureView)
    assertFalse("Expected CombatGLSurfaceView not to extend GLSurfaceView", view is GLSurfaceView)
    val glView = view as CombatGLSurfaceView
    assertTrue(glView.isOpaque)
    glView.onPause()
    glView.onResume()
    glView.setRenderActive(false)
    glView.releaseGl()
  }

  @Test
  fun `ArtStudioViewModel starts Idle and loads and clears saved portrait art`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val artDir = File(app.filesDir, "ai_art").apply {
      deleteRecursively()
      mkdirs()
    }
    val portraitFile = File(artDir, "portrait_kaelen.png")
    val sample = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
    FileOutputStream(portraitFile).use { out ->
      sample.compress(Bitmap.CompressFormat.PNG, 100, out)
    }

    val vm = ArtStudioViewModel(app)
    assertEquals(ArtGenUiState.Idle, vm.uiState.value)

    awaitMainLooperCondition { "kaelen" in vm.fighterPortraits.value }
    assertTrue(vm.fighterPortraits.value.containsKey("kaelen"))

    vm.inspectSavedArt(ArtMode.FIGHTER_PORTRAIT, "kaelen", "KAELEN • Karate")
    awaitMainLooperCondition { vm.uiState.value is ArtGenUiState.Success }
    val loaded = vm.uiState.value as ArtGenUiState.Success
    assertTrue(loaded.isSaved)
    assertEquals("kaelen", loaded.targetId)

    vm.clearSavedArt(ArtMode.FIGHTER_PORTRAIT, "kaelen")
    awaitMainLooperCondition { "kaelen" !in vm.fighterPortraits.value }
    assertFalse(portraitFile.exists())
    assertFalse((vm.uiState.value as ArtGenUiState.Success).isSaved)
  }

  @Test
  fun `GameViewModel defaults to featured clash and persists menu backdrop toggle`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = PlayerPrefsRepository(app)
    val vm = GameViewModel(app)
    assertEquals("seraph", vm.selectedP1.value.id)
    assertEquals("titan", vm.selectedP2.value.id)
    assertEquals("ruined_sector", vm.selectedStage.value.id)
    assertTrue(vm.settings.value.menuCinematicBackdrop)

    vm.toggleMenuCinematicBackdrop(false)
    assertFalse(vm.settings.value.menuCinematicBackdrop)
    awaitMainLooperCondition {
      !runBlocking(Dispatchers.IO) { repo.settingsFlow.first() }.menuCinematicBackdrop
    }

    vm.openMode(GameMode.TRAINING)
    vm.cycleMenuShowcase()
    vm.prepareFeaturedClash()
    assertEquals(GameMode.VERSUS, vm.gameMode.value)
    assertEquals("seraph", vm.selectedP1.value.id)
    assertEquals("titan", vm.selectedP2.value.id)
    assertEquals("ruined_sector", vm.selectedStage.value.id)
    assertEquals(0, vm.arcadeStageIndex.value)

    assertNotNull(BundledArtCatalog.bundledArtRes(ArtMode.KEY_ART, "main"))
    FighterCatalog.fighters.forEach { fighter ->
      assertNotNull(
        "Expected bundled portrait for ${fighter.id}",
        BundledArtCatalog.bundledArtRes(ArtMode.FIGHTER_PORTRAIT, fighter.id)
      )
    }
    StageCatalog.stages.forEach { stage ->
      assertNotNull(
        "Expected bundled backdrop for ${stage.id}",
        BundledArtCatalog.bundledArtRes(ArtMode.ARENA_CONCEPT, stage.id)
      )
    }
    assertNull(BundledArtCatalog.bundledArtRes(ArtMode.FIGHTER_PORTRAIT, "unknown_fighter"))
    assertNull(BundledArtCatalog.bundledArtRes(ArtMode.ARENA_CONCEPT, "unknown_stage"))
    assertNull(BundledArtCatalog.bundledArtRes(ArtMode.VICTORY_POSTER, "last"))
  }

  @Test
  @Suppress("UNCHECKED_CAST")
  fun `ArtStudioViewModel inspects bundled key art and saves and clears custom key art`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val artDir = File(app.filesDir, "ai_art").apply { deleteRecursively() }
    val vm = ArtStudioViewModel(app)
    val heroRes = BundledArtCatalog.heroKeyArtRes()

    vm.inspectSavedArt(ArtMode.KEY_ART, "main", "ANDROID CLASH", heroRes)
    awaitMainLooperCondition { vm.uiState.value is ArtGenUiState.Success }
    val bundled = vm.uiState.value as ArtGenUiState.Success
    assertTrue(bundled.isBundledPreset)
    assertFalse(bundled.isSaved)
    assertEquals("BUNDLED PRESET", bundled.modelLabel)

    val generated = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
    val uiField = ArtStudioViewModel::class.java.getDeclaredField("_uiState").apply { isAccessible = true }
    (uiField.get(vm) as MutableStateFlow<ArtGenUiState>).value = ArtGenUiState.Success(
      bitmap = generated,
      mode = ArtMode.KEY_ART,
      targetId = "main",
      caption = "ANDROID CLASH • UE5 8K Render",
      modelLabel = "NANO BANANA 3",
      isSaved = false,
      isBundledPreset = false
    )
    vm.saveCurrentArtToRoster()
    val keyArtFile = File(artDir, "key_art_main.png")
    awaitMainLooperCondition { vm.customKeyArt.value != null && keyArtFile.isFile }
    assertTrue((vm.uiState.value as ArtGenUiState.Success).isSaved)

    vm.clearSavedArt(ArtMode.KEY_ART, "main", heroRes)
    awaitMainLooperCondition {
      vm.customKeyArt.value == null &&
        (vm.uiState.value as? ArtGenUiState.Success)?.isBundledPreset == true
    }
    assertFalse(keyArtFile.exists())
    assertEquals("BUNDLED PRESET", (vm.uiState.value as ArtGenUiState.Success).modelLabel)
  }

  @Test
  fun `ArtShareHelper sanitizes filenames exports PNG via FileProvider and prunes cache`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val shareDir = File(app.cacheDir, SHARED_ART_DIR_NAME).apply { deleteRecursively() }

    assertEquals(
      "aether_clash_fighter_portrait_kaelen.png",
      sanitizeShareFileName(ArtMode.FIGHTER_PORTRAIT, "../Kaelen!@#")
    )
    assertEquals(
      "aether_clash_key_art_default.png",
      sanitizeShareFileName(ArtMode.KEY_ART, "   ")
    )

    val sample = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
    val uri = exportBitmapForShare(app, sample, ArtMode.KEY_ART, "main")
    assertNotNull("Expected FileProvider URI for exported artwork", uri)
    assertEquals("content", uri!!.scheme)
    assertEquals("${app.packageName}.fileprovider", uri.authority)
    val exported = File(shareDir, "aether_clash_key_art_main.png")
    assertTrue("Expected exported PNG to exist", exported.isFile && exported.length() > 0L)

    for (i in 0 until 10) {
      val itemUri = exportBitmapForShare(app, sample, ArtMode.FIGHTER_PORTRAIT, "fighter_$i")
      assertNotNull(itemUri)
      File(shareDir, "aether_clash_fighter_portrait_fighter_$i.png")
        .setLastModified(1_000_000L + i * 1_000L)
    }
    val remaining = shareDir.listFiles()?.count { it.isFile } ?: 0
    assertTrue("Expected shared_art cache to stay pruned to <= 8 files, found $remaining", remaining <= 8)
  }
}
