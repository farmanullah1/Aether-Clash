package com.example

import android.app.Application
import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.ai.ArtStudioViewModel
import com.example.ai.PosterMetadata
import com.example.ai.writePosterMetadataSync
import com.example.data.PlayerPrefsRepository
import com.example.model.GameMode
import com.example.model.ScreenRoute
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h480dp-land-xhdpi")
class WaveThreeUiSmokeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun pumpFrames(totalMs: Long = 350L) {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(totalMs)
        composeRule.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun releaseActivity(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { activity ->
            val vm = ViewModelProvider(activity)[GameViewModel::class.java]
            vm.navigateTo(ScreenRoute.MAIN_MENU)
            vm.audioEngine.release()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun dismissSplash() {
        pumpFrames(150L)
        composeRule.onNodeWithTag("launch_splash_overlay").assertExists().performClick()
        pumpFrames(500L)
    }

    private fun scrollToTag(tag: String, maxDrags: Int = 10) {
        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        repeat(maxDrags) {
            val matches = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
            val b = matches.firstOrNull()?.boundsInRoot
            if (b != null && b.width > 0f && b.height > 0f) {
                val margin = 24f
                val targetCenterY = (rootBounds.top + rootBounds.bottom) * 0.5f
                if (b.top >= rootBounds.top + margin && b.bottom <= rootBounds.bottom - margin) {
                    return
                }
                val dy = (targetCenterY - b.center.y).coerceIn(-rootBounds.height * 0.55f, rootBounds.height * 0.55f)
                composeRule.onRoot().performTouchInput {
                    val startY = if (dy < 0f) bottom * 0.78f else bottom * 0.25f
                    down(Offset(centerX, startY))
                    moveBy(Offset(0f, dy))
                    advanceEventTime(250L)
                    up()
                }
            } else {
                composeRule.onRoot().performTouchInput {
                    down(Offset(centerX, bottom * 0.78f))
                    moveBy(Offset(0f, -height * 0.45f))
                    advanceEventTime(250L)
                    up()
                }
            }
            pumpFrames(300L)
        }
    }

    @Test
    fun `main menu shows continue survival button and resumes active run`() {
        composeRule.mainClock.autoAdvance = false
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = PlayerPrefsRepository(app)
        runBlocking {
            repo.clearProgress(clearRecords = false, clearArcadeAndSurvival = true, clearTrials = false)
            repo.saveSurvivalActiveRun(
                fighterId = "seraph",
                nextWave = 4,
                healthFraction = 0.8f,
                meter = 30f,
                seenOpponentIds = listOf("titan", "nyx", "drax"),
                seenStageIds = listOf("ruined_sector")
            )
        }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()
                pumpFrames(350L)

                composeRule.onNodeWithTag("menu_continue_survival_button").assertExists().performClick()
                pumpFrames(300L)
                composeRule.onNodeWithTag("vs_clash_banner_overlay").assertExists().performClick()
                pumpFrames(500L)

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertEquals(GameMode.SURVIVAL, vm.gameMode.value)
                    assertEquals(4, vm.survivalWave.value)
                    assertEquals("seraph", vm.selectedP1.value.id)
                    assertEquals(ScreenRoute.COMBAT, vm.route.value)
                }
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun `character select versus toggle switches cpu and local p2 hint chip`() {
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()

                composeRule.scrollTagIntoViewAndClick("menu_versus_button", fallbackXFraction = 0.28f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoView("versus_mode_cpu_button", fallbackXFraction = 0.72f, pump = ::pumpFrames)
                composeRule.onNodeWithTag("versus_mode_cpu_button").assertExists()
                composeRule.scrollTagIntoViewAndClick("versus_mode_p2_button", fallbackXFraction = 0.72f, pump = ::pumpFrames)
                pumpFrames(200L)
                composeRule.onNodeWithTag("versus_p2_hint_chip").assertExists()

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertTrue(vm.isP2Human.value)
                }
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun `settings screen shows survival ramp, touch presets, gamepad tab, and reset dialog`() {
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()

                composeRule.scrollTagIntoViewAndClick("menu_settings_button", fallbackXFraction = 0.28f, pump = ::pumpFrames)
                pumpFrames(350L)

                composeRule.scrollTagIntoViewAndClick("settings_tab_controls", fallbackXFraction = 0.14f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoView("settings_survival_ramp_switch", fallbackXFraction = 0.65f, pump = ::pumpFrames)
                composeRule.onNodeWithTag("settings_survival_ramp_switch").assertExists()

                composeRule.scrollTagIntoViewAndClick("settings_touch_preset_compact_inner", fallbackXFraction = 0.65f, pump = ::pumpFrames)
                pumpFrames(200L)

                composeRule.scrollTagIntoViewAndClick("settings_bind_tab_gamepad", fallbackXFraction = 0.65f, pump = ::pumpFrames)
                pumpFrames(200L)

                composeRule.scrollTagIntoViewAndClick("settings_tab_profiles", fallbackXFraction = 0.14f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("settings_reset_progress_button", fallbackXFraction = 0.65f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.onNodeWithTag("reset_option_records", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("reset_progress_cancel_button", useUnmergedTree = true).performClick()
                pumpFrames(250L)
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun `training hud exposes 3 slot buttons, rec, play, rnd, and frames toggle`() {
        composeRule.mainClock.autoAdvance = false

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()

                composeRule.scrollTagIntoViewAndClick("menu_training_button", fallbackXFraction = 0.28f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("char_select_confirm_button", fallbackXFraction = 0.72f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.onNodeWithTag("stage_select_fight_button").assertExists().performClick()
                pumpFrames(300L)

                composeRule.onNodeWithTag("vs_clash_banner_overlay").assertExists().performClick()
                pumpFrames(500L)

                composeRule.onNodeWithTag("training_slot_1_button").assertExists()
                composeRule.onNodeWithTag("training_slot_2_button").assertExists().performClick()
                pumpFrames(150L)
                composeRule.onNodeWithTag("training_slot_3_button").assertExists()
                composeRule.onNodeWithTag("training_rec_button").assertExists()
                composeRule.onNodeWithTag("training_play_button").assertExists()
                composeRule.onNodeWithTag("training_rnd_button").assertExists()
                composeRule.onNodeWithTag("training_frames_button").assertExists()
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun `art studio victory poster mode displays all poster filter chips`() {
        composeRule.mainClock.autoAdvance = false
        val app = ApplicationProvider.getApplicationContext<Application>()
        val artDir = File(app.filesDir, "ai_art").apply { mkdirs() }
        val posterName = "poster_1700000000123.png"
        val posterFile = File(artDir, posterName)
        val bmp = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888)
        FileOutputStream(posterFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        writePosterMetadataSync(
            artDir,
            posterName,
            PosterMetadata(
                matchupLabel = "SERAPH VS TITAN",
                p1Id = "seraph",
                p2Id = "titan",
                mode = "SURVIVAL",
                grade = "S",
                savedAtMs = 1700000000123L
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()
                val deadline = System.currentTimeMillis() + 10_000L
                var loaded = false
                while (System.currentTimeMillis() < deadline && !loaded) {
                    shadowOf(Looper.getMainLooper()).idle()
                    composeRule.mainClock.advanceTimeByFrame()
                    composeRule.mainClock.advanceTimeBy(50L)
                    scenario.onActivity { activity ->
                        loaded = ViewModelProvider(activity)[ArtStudioViewModel::class.java].savedPosters.value.isNotEmpty()
                    }
                    if (!loaded) Thread.sleep(25L)
                }
                assertTrue("Expected seeded poster to load into ArtStudioViewModel", loaded)
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("menu_art_studio_button", fallbackXFraction = 0.28f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.onNodeWithTag("art_mode_victory_poster").assertExists().performClick()
                pumpFrames(250L)

                composeRule.onNodeWithTag("poster_filter_all", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("poster_gallery_item_0", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("poster_filter_s_rank", useUnmergedTree = true).assertExists().performClick()
                pumpFrames(150L)
                composeRule.onNodeWithTag("poster_gallery_item_0", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("poster_filter_arcade", useUnmergedTree = true).assertExists().performClick()
                pumpFrames(150L)
                composeRule.onNodeWithTag("poster_gallery_item_0", useUnmergedTree = true).assertDoesNotExist()
                composeRule.onNodeWithTag("poster_filter_survival", useUnmergedTree = true).assertExists()
                composeRule.onNodeWithTag("poster_filter_versus", useUnmergedTree = true).assertExists()
            } finally {
                posterFile.delete()
                File(artDir, "poster_1700000000123.json").delete()
                releaseActivity(scenario)
            }
        }
    }
}
