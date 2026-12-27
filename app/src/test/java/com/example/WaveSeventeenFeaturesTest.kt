package com.example

import android.view.KeyEvent
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.CareerUnlockFilter
import com.example.model.ControlBindings
import com.example.model.FighterSkinId
import com.example.model.MilestoneSpec
import com.example.model.PlayerCustomization
import com.example.model.StageMoodId
import com.example.model.VfxHueId
import com.example.model.countOverriddenBindings
import com.example.model.filterCodexItemsByUnlock
import com.example.model.filterMilestonesByUnlock
import com.example.model.isDefaultFighterLook
import com.example.model.resetFighterLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveSeventeenFeaturesTest {

    @Test
    fun fighterLookHelpersDetectAndResetOverrides() {
        val base = PlayerCustomization()
        assertTrue(isDefaultFighterLook(base, "kaze"))

        val customized = base
            .withFighterSkin("kaze", FighterSkinId.ASTRAL, nowMillis = 100L)
            .copy(vfxHue = VfxHueId.CRIMSON_VOID, stageMood = StageMoodId.ECLIPSE)
        assertFalse(isDefaultFighterLook(customized, "kaze"))
        assertFalse(isDefaultFighterLook(customized, "nyx"))

        val reset = resetFighterLook(customized, "kaze", nowMillis = 200L)
        assertTrue(isDefaultFighterLook(reset, "kaze"))
        assertEquals(200L, reset.updatedAtMillis)
        assertEquals(FighterSkinId.ORIGINAL, reset.skinFor("kaze"))
        assertEquals(VfxHueId.FIGHTER_DEFAULT, reset.vfxHue)
        assertEquals(StageMoodId.DEFAULT, reset.stageMood)
    }

    @Test
    fun resetFighterLookPreservesOtherFighterSkins() {
        val customized = PlayerCustomization()
            .withFighterSkin("kaze", FighterSkinId.EMBER, nowMillis = 10L)
            .withFighterSkin("nyx", FighterSkinId.OBSIDIAN, nowMillis = 11L)

        val resetKaze = resetFighterLook(customized, "kaze", nowMillis = 20L)
        assertEquals(FighterSkinId.ORIGINAL, resetKaze.skinFor("kaze"))
        assertEquals(FighterSkinId.OBSIDIAN, resetKaze.skinFor("nyx"))
    }

    @Test
    fun countOverriddenBindingsCountsOnlyChangedActions() {
        val defaults = ControlBindings()
        assertEquals(0, countOverriddenBindings(defaults, BindingProfile.P1_KEYBOARD))

        val (updated, _) = defaults.rebindWithSwap(
            profile = BindingProfile.P1_KEYBOARD,
            action = BindableAction.LIGHT,
            newCode = KeyEvent.KEYCODE_Q
        )
        assertTrue(countOverriddenBindings(updated, BindingProfile.P1_KEYBOARD) >= 1)
        assertEquals(0, countOverriddenBindings(updated, BindingProfile.P2_KEYBOARD))
    }

    @Test
    fun careerUnlockFiltersWorkForMilestonesAndCodex() {
        val specs = listOf(
            MilestoneSpec("m1", "First Win", "Win once", current = 1, target = 1, rewardTitleLabel = "Rookie"),
            MilestoneSpec("m2", "Champion", "Win 3 crowns", current = 1, target = 3, rewardTitleLabel = "Champ")
        )
        assertEquals(2, filterMilestonesByUnlock(specs, CareerUnlockFilter.ALL).size)
        assertEquals(listOf("m1"), filterMilestonesByUnlock(specs, CareerUnlockFilter.UNLOCKED).map { it.id })
        assertEquals(listOf("m2"), filterMilestonesByUnlock(specs, CareerUnlockFilter.LOCKED).map { it.id })

        val codex = listOf("a" to true, "b" to false, "c" to true)
        assertEquals(3, filterCodexItemsByUnlock(codex, CareerUnlockFilter.ALL) { it.second }.size)
        assertEquals(listOf("a", "c"), filterCodexItemsByUnlock(codex, CareerUnlockFilter.UNLOCKED) { it.second }.map { it.first })
        assertEquals(listOf("b"), filterCodexItemsByUnlock(codex, CareerUnlockFilter.LOCKED) { it.second }.map { it.first })
    }
}
