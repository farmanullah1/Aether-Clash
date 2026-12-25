package com.example

import com.example.engine.CombatEngine
import com.example.model.AiRivalStyle
import com.example.model.ChallengeTowerCatalog
import com.example.model.CustomMatchRuleset
import com.example.model.DailyTowerBountyCatalog
import com.example.model.DailyTowerBountySpec
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterLoadoutPreset
import com.example.model.FighterSkinId
import com.example.model.GameMode
import com.example.model.MatchModifier
import com.example.model.MatchupChallengeCode
import com.example.model.PlayerInputState
import com.example.model.StageCatalog
import com.example.model.TrainingDrillScorecard
import com.example.model.TrainingDummyPreset
import com.example.model.VfxHueId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WaveElevenFeaturesTest {

    @Test
    fun dailyTowerBountyIsDeterministicAndValid() {
        val b1 = DailyTowerBountyCatalog.specForDateKey("2026-12-25")
        val b2 = DailyTowerBountyCatalog.specForDateKey("2026-12-25")
        assertEquals(b1.floorSpec.floor, b2.floorSpec.floor)
        assertEquals(DailyTowerBountySpec.DAILY_BOUNTY_XP_BONUS, b1.bonusMasteryXp)
        assertTrue(b1.floorSpec.floor in 1..ChallengeTowerCatalog.floors.size)
    }

    @Test
    fun matchupChallengeCodeRoundTripsAndRejectsGarbage() {
        val p1 = FighterCatalog.fighters[0].id
        val p2 = FighterCatalog.fighters[1].id
        val stg = StageCatalog.stages[0].id
        val original = MatchupChallengeCode(
            p1FighterId = p1,
            p2FighterId = p2,
            stageId = stg,
            difficulty = Difficulty.HARD,
            p1RivalStyle = AiRivalStyle.AGGRESSIVE,
            p2RivalStyle = AiRivalStyle.DEFENSIVE,
            ruleset = CustomMatchRuleset(
                roundsToWin = 3,
                roundTimerSec = 60,
                startingMeter = 50f,
                damageScale = 1.25f,
                modifiers = setOf(MatchModifier.TURBO_SPEED, MatchModifier.LOW_GRAVITY)
            )
        )
        val encoded = original.encode()
        assertTrue(encoded.startsWith("AC1|"))
        val decoded = MatchupChallengeCode.decode(encoded)
        assertNotNull(decoded)
        assertEquals(p1, decoded!!.p1FighterId)
        assertEquals(p2, decoded.p2FighterId)
        assertEquals(stg, decoded.stageId)
        assertEquals(Difficulty.HARD, decoded.difficulty)
        assertEquals(AiRivalStyle.AGGRESSIVE, decoded.p1RivalStyle)
        assertEquals(AiRivalStyle.DEFENSIVE, decoded.p2RivalStyle)
        assertEquals(3, decoded.ruleset.roundsToWin)
        assertTrue(MatchModifier.TURBO_SPEED in decoded.ruleset.modifiers)

        assertNull(MatchupChallengeCode.decode("INVALID"))
        assertNull(MatchupChallengeCode.decode("AC1|fake|fake|fake|HARD|BALANCED|BALANCED|x"))
    }

    @Test
    fun fighterLoadoutPresetsEncodeDecodeAndCapAtFour() {
        val list = (1..6).map { i ->
            FighterLoadoutPreset(
                id = "id_$i",
                label = "Build $i",
                fighterSkin = FighterSkinId.entries[i % FighterSkinId.entries.size],
                vfxHue = VfxHueId.entries[i % VfxHueId.entries.size],
                aiRivalStyle = AiRivalStyle.entries[i % AiRivalStyle.entries.size]
            )
        }
        val encoded = FighterLoadoutPreset.encodeList(list)
        val decoded = FighterLoadoutPreset.decodeList(encoded)
        assertEquals(FighterLoadoutPreset.MAX_PRESETS, decoded.size)
        assertEquals("Build 1", decoded[0].label)
    }

    @Test
    fun engineExposesTowerModifiersDrillScorecardAndP1AiStyle() {
        val engine = CombatEngine(onSfx = {}, onAnnounce = {}, onSpark = {}, aiRandom = Random(19))
        val floor = ChallengeTowerCatalog.floorByNumber(10)
        val towerSnap = engine.startMatch(
            p1Fighter = FighterCatalog.fighters[0],
            p2Fighter = FighterCatalog.byId(floor.opponentId),
            stageSpec = StageCatalog.byId(floor.stageId),
            gameMode = GameMode.CHALLENGE_TOWER,
            aiDifficulty = floor.difficulty,
            customRuleset = floor.toRuleset(),
            towerFloorNumber = floor.floor
        )
        assertEquals(10, towerSnap.activeTowerFloorNumber)
        assertTrue(towerSnap.activeTowerModifiers.isNotEmpty())

        val trainSnap = engine.startMatch(
            p1Fighter = FighterCatalog.fighters[0],
            p2Fighter = FighterCatalog.fighters[1],
            stageSpec = StageCatalog.stages[0],
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL,
            dummyPreset = TrainingDummyPreset.DRILL_PARRY
        )
        assertNotNull(trainSnap.drillScorecard)
        assertTrue(trainSnap.drillScorecard!!.isDrill)
        assertFalse(TrainingDrillScorecard(TrainingDummyPreset.STAND).isDrill)

        val specSnap = engine.startMatch(
            p1Fighter = FighterCatalog.fighters[0],
            p2Fighter = FighterCatalog.fighters[1],
            stageSpec = StageCatalog.stages[0],
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.NORMAL,
            isSpectatorMode = true,
            p1RivalStyle = AiRivalStyle.ZONER,
            p2RivalStyle = AiRivalStyle.GRAPPLER
        )
        repeat(90) {
            engine.step(PlayerInputState())
        }
        assertTrue(specSnap.isSpectatorMode)
    }
}
