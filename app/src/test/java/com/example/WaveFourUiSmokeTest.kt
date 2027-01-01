package com.example

import android.app.Application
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
import com.example.ai.CoachUiState
import com.example.ai.FightCoachViewModel
import com.example.ai.ScoutingUiState
import com.example.audio.CombatAudioEngine
import com.example.model.ScreenRoute
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h480dp-land-xhdpi")
class WaveFourUiSmokeTest {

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

    private fun scrollToTag(tag: String, maxDrags: Int = 12) {
        val rootBounds = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        repeat(maxDrags) {
            val matches = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
            val b = matches.firstOrNull()?.boundsInRoot
            if (b != null && b.width > 0f && b.height > 0f) {
                if (b.top >= rootBounds.top + 8f && b.bottom <= rootBounds.bottom - 8f) return
            }
            val startY = rootBounds.center.y + rootBounds.height * 0.28f
            val endY = rootBounds.center.y - rootBounds.height * 0.28f
            composeRule.onRoot().performTouchInput {
                down(Offset(rootBounds.center.x, startY))
                moveBy(Offset(0f, endY - startY))
                advanceEventTime(250L)
                up()
            }
            pumpFrames(180L)
        }
    }

    @Test
    fun mainMenu_showsDailyChallengeCard_andOpensReplayTheaterAndCloudHub() {
        composeRule.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()
                scrollToTag("daily_challenge_card", maxDrags = 6)
                composeRule.onNodeWithTag("daily_challenge_card").assertExists()

                // Navigate to Replay Theater via NavigationRail or menu tile
                if (composeRule.onAllNodesWithTag("menu_rail_replays").fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithTag("menu_rail_replays").performClick()
                } else {
                    scrollToTag("menu_replays_button", maxDrags = 6)
                    composeRule.onNodeWithTag("menu_replays_button").performClick()
                }
                pumpFrames(300L)
                composeRule.onNodeWithTag("replay_theater_screen").assertExists()
                composeRule.onNodeWithTag("replay_empty_state").assertExists()
                composeRule.onNodeWithTag("replay_back_button").performClick()
                pumpFrames(300L)

                // Navigate to Cloud & Leaderboards (optional Google Sign-In)
                if (composeRule.onAllNodesWithTag("menu_rail_cloud").fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithTag("menu_rail_cloud").performClick()
                } else {
                    scrollToTag("menu_cloud_button", maxDrags = 6)
                    composeRule.onNodeWithTag("menu_cloud_button").performClick()
                }
                pumpFrames(300L)
                composeRule.onNodeWithTag("cloud_hub_screen").assertExists()
                composeRule.onNodeWithTag("cloud_signed_out_card").assertExists()
                composeRule.onNodeWithTag("cloud_google_signin_button").assertExists()
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun settings_opensTouchLayoutEditor_savesAndMarksCustom() {
        composeRule.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            try {
                dismissSplash()
                if (composeRule.onAllNodesWithTag("menu_rail_settings").fetchSemanticsNodes().isNotEmpty()) {
                    composeRule.onNodeWithTag("menu_rail_settings").performClick()
                } else {
                    scrollToTag("menu_settings_button", maxDrags = 6)
                    composeRule.onNodeWithTag("menu_settings_button").performClick()
                }
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("settings_tab_controls", fallbackXFraction = 0.14f, pump = ::pumpFrames)
                pumpFrames(300L)

                composeRule.scrollTagIntoViewAndClick("settings_open_touch_editor_button", fallbackXFraction = 0.65f, pump = ::pumpFrames)
                pumpFrames(250L)
                composeRule.onNodeWithTag("touch_layout_editor_overlay").assertExists()
                composeRule.onNodeWithTag("touch_editor_snap_switch").performClick()
                composeRule.onNodeWithTag("touch_editor_reset_button").performClick()
                composeRule.onNodeWithTag("touch_editor_save_button").performClick()
                pumpFrames(250L)

                scenario.onActivity { activity ->
                    val vm = ViewModelProvider(activity)[GameViewModel::class.java]
                    assertTrue(vm.settings.value.customTouchLayout.hasCustomPlacements)
                }
            } finally {
                releaseActivity(scenario)
            }
        }
    }

    @Test
    fun audioEngine_clampsMuteAndUnmuteAndReleasesSafely() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val engine = CombatAudioEngine(app)
        engine.musicVolume = -1f
        assertEquals(0f, engine.musicVolume, 0.001f)
        engine.musicVolume = 2f
        assertEquals(1f, engine.musicVolume, 0.001f)
        engine.sfxVolume = 0f
        engine.announcerEnabled = false
        assertFalse(engine.announcerEnabled)
        engine.release()
        // Repeated release must be idempotent and never crash
        engine.release()
    }

    @Test
    fun fightCoachViewModel_resetAndBlankFollowUpStayIdle() {
        val vm = FightCoachViewModel()
        assertEquals(CoachUiState.Idle, vm.uiState.value)
        assertEquals(ScoutingUiState.Idle, vm.scoutingState.value)
        vm.askFollowUp("   ")
        assertEquals(CoachUiState.Idle, vm.uiState.value)
        vm.prepareForRematch()
        assertEquals(CoachUiState.Idle, vm.uiState.value)
        vm.clearScouting()
        assertEquals(ScoutingUiState.Idle, vm.scoutingState.value)
        vm.resetSession()
        assertEquals(CoachUiState.Idle, vm.uiState.value)
    }
}
