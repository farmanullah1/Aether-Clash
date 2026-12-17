package com.example

import com.example.audio.SfxType
import com.example.engine.CombatEngine
import com.example.model.ActionType
import com.example.model.AmbientParticleType
import com.example.model.CameraCueType
import com.example.model.CombatBoxKind
import com.example.model.CombatSnapshot
import com.example.model.CombatVfxType
import com.example.model.ComboTrialsCatalog
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterSilhouette
import com.example.model.FighterState
import com.example.model.GameMode
import com.example.model.MatchPhase
import com.example.model.PlayerInputState
import com.example.model.ProjectileState
import com.example.model.SpecialStyle
import com.example.model.StageCatalog
import com.example.model.StageThemeType
import com.example.model.TrainingDummyPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class CombatEngineTest {

    private fun startFighting(
        p1Id: String = "kaelen",
        p2Id: String = "mira",
        stageId: String = "neon_rooftop",
        mode: GameMode = GameMode.TRAINING,
        difficulty: Difficulty = Difficulty.NORMAL,
        hazardsEnabled: Boolean = true,
        dummyPreset: TrainingDummyPreset = TrainingDummyPreset.STAND
    ): Pair<CombatEngine, CombatSnapshot> {
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {},
            aiRandom = Random(42)
        )
        var snap = engine.startMatch(
            p1Fighter = FighterCatalog.byId(p1Id),
            p2Fighter = FighterCatalog.byId(p2Id),
            stageSpec = StageCatalog.byId(stageId),
            gameMode = mode,
            aiDifficulty = difficulty,
            hazardsEnabled = hazardsEnabled,
            dummyPreset = dummyPreset
        )
        repeat(80) {
            snap = engine.step(PlayerInputState())
        }
        assertEquals(MatchPhase.FIGHTING, snap.phase)
        return engine to snap
    }

    @Test
    fun rosterAndStagesHaveFullExpectedCounts() {
        assertEquals(10, FighterCatalog.fighters.size)
        assertEquals(13, StageCatalog.stages.size)
    }

    @Test
    fun introTransitionsToFightingAndAttacksDealDamage() {
        val (engine, initial) = startFighting(difficulty = Difficulty.EASY)
        var snap = initial

        // Walk closer until within strike range
        repeat(35) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }

        val initialP2Hp = snap.p2.health
        snap = engine.step(PlayerInputState(lightPressed = true))
        assertEquals(ActionType.LIGHT_1, snap.p1.action)

        repeat(8) {
            snap = engine.step(PlayerInputState(lightPressed = true))
        }
        assertTrue("Expected P2 to take damage from melee combo", snap.p2.health < initialP2Hp)
    }

    @Test
    fun projectileSpecialSpawnsAndHitsOpponent() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "nyx", stageId = "neon_rooftop")
        var snap = initial
        val hpBefore = snap.p2.health

        snap = engine.step(PlayerInputState(specialPressed = true))
        var sawProjectile = false
        repeat(45) {
            snap = engine.step(PlayerInputState())
            if (snap.projectiles.isNotEmpty()) sawProjectile = true
        }
        assertTrue("Expected Thunder Palm to spawn a projectile", sawProjectile)
        assertTrue("Expected projectile to hit Training dummy", snap.p2.health < hpBefore)
    }

    @Test
    fun perfectBlockReflectsChipDamageAndGrantsUltimateMeter() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "rook",
            mode = GameMode.VERSUS,
            difficulty = Difficulty.HARD,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var snap = initial

        // Walk into close range and trigger counter-attack pressure from Hard AI
        repeat(36) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }

        var perfectBlockObserved = false
        var bestUlt = snap.p1.ultimateMeter
        var p2DamagedViaParry = false

        // Tap block right when P2 enters attack startup/active frames
        repeat(240) {
            val shouldBlock = snap.p2.action.isAttack && snap.p2.actionFrame >= (snap.p2.action.startupFrames - 2)
            val prevP2Hp = snap.p2.health
            snap = engine.step(PlayerInputState(blockHeld = shouldBlock))
            if (snap.p1.perfectBlockFlashFrames > 0) {
                perfectBlockObserved = true
                if (snap.p1.ultimateMeter > bestUlt) {
                    bestUlt = snap.p1.ultimateMeter
                }
                if (snap.p2.health < prevP2Hp) {
                    p2DamagedViaParry = true
                }
            }
        }
        assertTrue("Expected player to land a perfect block within 6-frame window", perfectBlockObserved)
        assertTrue("Expected perfect block to grant ultimate meter", bestUlt >= 16f)
        assertTrue("Expected perfect block to reflect chip damage onto attacker", p2DamagedViaParry)
    }

    @Test
    fun grabBreaksBlockAndSwapsSides() {
        val (engine, initial) = startFighting(
            p1Id = "gor",
            p2Id = "drax",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.AUTO_BLOCK
        )
        var snap = initial

        // Walk into grab range (<= 1.45f)
        repeat(40) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }
        val p1XBefore = snap.p1.x
        val p2XBefore = snap.p2.x
        val p2HpBefore = snap.p2.health
        val facingBefore = snap.p1.facing

        snap = engine.step(PlayerInputState(grabPressed = true))
        assertEquals(ActionType.GRAB, snap.p1.action)

        repeat(15) {
            snap = engine.step(PlayerInputState())
        }
        assertTrue("Expected grab to bypass Auto-Block dummy guard and deal damage", snap.p2.health < p2HpBefore)
        assertNotEquals("Expected grab throw to swap fighter sides", p2XBefore > p1XBefore, snap.p2.x > snap.p1.x)
        assertTrue("Expected initial facing to have been defined", abs(facingBefore) == 1f)
    }

    @Test
    fun specialRequiresSufficientStamina() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "nyx", mode = GameMode.VERSUS)
        var snap = initial

        // Drain stamina below SPECIAL cost (32f) by throwing consecutive specials & dodges
        snap = engine.step(PlayerInputState(specialPressed = true)) // -32 -> 68
        repeat(42) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(specialPressed = true)) // ~83 -> ~51
        repeat(42) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(dodgeTrigger = true))
        repeat(22) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(specialPressed = true))
        repeat(42) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(dodgeTrigger = true))
        repeat(22) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(dodgeTrigger = true))
        repeat(22) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(dodgeTrigger = true))
        repeat(22) { snap = engine.step(PlayerInputState()) }

        // Keep dodging until stamina < 32
        var guard = 0
        while (snap.p1.stamina >= ActionType.SPECIAL.staminaCost && guard < 20) {
            snap = engine.step(PlayerInputState(dodgeTrigger = true))
            repeat(22) { snap = engine.step(PlayerInputState()) }
            guard++
        }
        assertTrue("Stamina should be below SPECIAL threshold", snap.p1.stamina < ActionType.SPECIAL.staminaCost)

        snap = engine.step(PlayerInputState(specialPressed = true))
        assertNotEquals("SPECIAL must not start when stamina < 32", ActionType.SPECIAL, snap.p1.action)
    }

    @Test
    fun multiHitSpecialLandsMultipleHits() {
        val (engine, initial) = startFighting(p1Id = "mira", p2Id = "drax", mode = GameMode.TRAINING)
        var snap = initial

        // Walk close to Drax so all 3 Knee Strike Rush hits connect
        repeat(35) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }
        val hpBefore = snap.p2.health
        snap = engine.step(PlayerInputState(specialPressed = true))
        assertEquals(ActionType.SPECIAL, snap.p1.action)

        var maxHitsLanded = 0
        repeat(42) {
            snap = engine.step(PlayerInputState())
            if (snap.p1.hitsLandedThisAction > maxHitsLanded) {
                maxHitsLanded = snap.p1.hitsLandedThisAction
            }
        }
        assertTrue("Expected Mira's Knee Strike Rush to land 3 multi-hit intervals, got $maxHitsLanded", maxHitsLanded >= 3)
        assertTrue("Expected multi-hit rush to deal substantial total damage", hpBefore - snap.p2.health > 100f)
    }

    @Test
    fun directionalLowSweepAndAntiAirLauncherWork() {
        val (engine, initial) = startFighting(p1Id = "lyn", p2Id = "kaelen", mode = GameMode.TRAINING)
        var snap = initial

        repeat(35) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }

        val hpBeforeSweep = snap.p2.health
        snap = engine.step(PlayerInputState(crouchHeld = true, lightPressed = true))
        assertEquals(ActionType.LOW_SWEEP, snap.p1.action)
        repeat(28) { snap = engine.step(PlayerInputState()) }
        assertTrue("Expected Low Sweep to damage opponent", snap.p2.health < hpBeforeSweep)

        // Wait for recovery and knockdown to clear
        repeat(45) { snap = engine.step(PlayerInputState()) }

        snap = engine.step(PlayerInputState(upHeld = true, specialPressed = true))
        assertEquals(ActionType.ANTI_AIR_LAUNCHER, snap.p1.action)
        assertTrue("Expected Anti-Air Launcher to propel attacker upward", snap.p1.vy > 0f)
    }

    @Test
    fun spaceStationHasLowGravityAndVolcanicEdgeCausesHazardDamage() {
        val (spaceEngine, spaceInit) = startFighting(
            p1Id = "sable",
            p2Id = "nyx",
            stageId = "space_station",
            mode = GameMode.VERSUS
        )
        var spaceSnap = spaceEngine.step(PlayerInputState(jumpPressed = true))
        var airFrames = 0
        repeat(60) {
            spaceSnap = spaceEngine.step(PlayerInputState())
            if (!spaceSnap.p1.isGrounded) airFrames++
        }

        val (normalEngine, normalInit) = startFighting(
            p1Id = "sable",
            p2Id = "nyx",
            stageId = "neon_rooftop",
            mode = GameMode.VERSUS
        )
        var normalSnap = normalEngine.step(PlayerInputState(jumpPressed = true))
        var normalAirFrames = 0
        repeat(60) {
            normalSnap = normalEngine.step(PlayerInputState())
            if (!normalSnap.p1.isGrounded) normalAirFrames++
        }
        assertTrue("Space Station low gravity ($airFrames) should allow longer hangtime than Neon Rooftop ($normalAirFrames)", airFrames > normalAirFrames)

        // Volcanic Forge edge heat
        val (volcEngine, volcInit) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            stageId = "volcanic_forge",
            mode = GameMode.TRAINING,
            hazardsEnabled = true
        )
        var volcSnap = volcInit
        // Walk all the way to the left edge (x < -5.35f)
        repeat(75) {
            volcSnap = volcEngine.step(PlayerInputState(moveX = -1f))
        }
        val hpAtEdge = volcSnap.p1.health
        repeat(30) {
            volcSnap = volcEngine.step(PlayerInputState(moveX = -1f))
        }
        assertTrue("Expected Volcanic Forge edge heat to sear fighter near arena boundary", volcSnap.p1.health < hpAtEdge)
    }

    @Test
    fun guardGaugeDrainsOnBlockAndTriggersGuardBreak() {
        val (engine, initial) = startFighting(
            p1Id = "drax",
            p2Id = "rook",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.AUTO_BLOCK
        )
        var snap = initial

        // Walk into close range
        repeat(36) {
            snap = engine.step(PlayerInputState(moveX = 1f))
        }

        var sawGuardDrain = false
        var sawGuardBreak = false
        var sawBreakCue = false

        // Pressure blocking dummy repeatedly with Heavy strikes (bypassing hit-stop & cooldowns cleanly)
        repeat(280) { tick ->
            val pressHeavy = tick % 40 == 0
            snap = engine.step(PlayerInputState(heavyPressed = pressHeavy))
            if (snap.p2.guardMeter < 100f) sawGuardDrain = true
            if (snap.p2.action == ActionType.GUARD_BREAK) sawGuardBreak = true
            if (snap.cameraCue == CameraCueType.GUARD_BREAK) sawBreakCue = true
        }

        assertTrue("Expected blocked heavy attacks to drain opponent guardMeter", sawGuardDrain)
        assertTrue("Expected sustained guard pressure to trigger GUARD_BREAK", sawGuardBreak)
        assertTrue("Expected GUARD_BREAK to trigger dynamic camera cue", sawBreakCue)
    }

    @Test
    fun airAttacksAndAirSpecialWorkAndResetOnLanding() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var snap = initial

        // Walk closer and jump
        repeat(34) { snap = engine.step(PlayerInputState(moveX = 1f)) }
        snap = engine.step(PlayerInputState(jumpPressed = true))
        assertFalse(snap.p1.isGrounded)

        repeat(4) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(lightPressed = true))
        assertEquals(ActionType.AIR_LIGHT, snap.p1.action)

        // Cancel/chain into AIR_SPECIAL once in the air
        repeat(8) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(specialPressed = true))
        assertEquals(ActionType.AIR_SPECIAL, snap.p1.action)
        assertTrue(snap.p1.airSpecialUsed)

        var sawAirProjectile = false
        repeat(40) {
            snap = engine.step(PlayerInputState())
            if (snap.projectiles.any { it.vy < 0f }) sawAirProjectile = true
        }
        assertTrue("Expected Kaelen's Air Special to fire downward-angled projectile", sawAirProjectile)
        assertTrue("Expected fighter to land back on ground", snap.p1.isGrounded)
        assertFalse("Expected airSpecialUsed to reset upon landing", snap.p1.airSpecialUsed)
    }

    @Test
    fun trainingDebugBoxesAndGrabCameraCueAreEmitted() {
        val (engine, initial) = startFighting(
            p1Id = "gor",
            p2Id = "nyx",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var snap = initial

        assertTrue("Training mode should emit hurtboxes when enabled", snap.debugBoxes.any { it.kind == CombatBoxKind.HURTBOX })

        // Walk close and perform Light + Grab
        repeat(38) { snap = engine.step(PlayerInputState(moveX = 1f)) }
        snap = engine.step(PlayerInputState(lightPressed = true))
        var sawStartupOrHitbox = false
        repeat(18) {
            snap = engine.step(PlayerInputState())
            if (snap.debugBoxes.any { it.kind == CombatBoxKind.STARTUP || it.kind == CombatBoxKind.HITBOX }) {
                sawStartupOrHitbox = true
            }
        }
        assertTrue("Expected attack startup/active debug boxes during strike", sawStartupOrHitbox)

        // Toggle hitboxes off and verify empty list
        engine.setTrainingShowHitboxes(false)
        snap = engine.step(PlayerInputState())
        assertTrue("Disabling hitboxes should emit empty debugBoxes", snap.debugBoxes.isEmpty())

        // Perform grab and verify GRAB_THROW camera cue
        snap = engine.step(PlayerInputState(grabPressed = true))
        var sawGrabCue = false
        repeat(16) {
            snap = engine.step(PlayerInputState())
            if (snap.cameraCue == CameraCueType.GRAB_THROW) sawGrabCue = true
        }
        assertTrue("Expected successful grab throw to emit GRAB_THROW camera cue", sawGrabCue)
    }

    @Test
    fun sidestepMovesFighterOutOfZLaneAndGrantsInvulnerability() {
        val (engine, initial) = startFighting(p1Id = "lyn", p2Id = "kaelen", mode = GameMode.TRAINING)
        var snap = initial
        assertEquals(0f, snap.p1.z, 0.001f)

        snap = engine.step(PlayerInputState(sidestepDir = 1f))
        assertEquals(ActionType.SIDESTEP, snap.p1.action)
        assertTrue("Expected sidestep to grant Z-evade invulnerability", snap.p1.invulnerableFrames > 0)

        var maxZ = 0f
        repeat(18) {
            snap = engine.step(PlayerInputState())
            maxZ = maxOf(maxZ, abs(snap.p1.z))
        }
        assertTrue("Expected sidestep to displace fighter in Z depth lane, got $maxZ", maxZ > 0.65f)
    }

    @Test
    fun sixFrameInputBufferFiresQueuedHeavyAfterWhiffRecovery() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "mira", mode = GameMode.TRAINING)
        var snap = initial

        // Whiff LIGHT_1 from afar (totalFrames = 17)
        snap = engine.step(PlayerInputState(lightPressed = true))
        assertEquals(ActionType.LIGHT_1, snap.p1.action)

        // Advance to 3 frames before recovery ends, then tap HEAVY once
        repeat(13) { snap = engine.step(PlayerInputState()) }
        assertEquals(ActionType.LIGHT_1, snap.p1.action)
        snap = engine.step(PlayerInputState(heavyPressed = true))

        // Do not press heavy again; buffer should auto-fire HEAVY when LIGHT_1 completes
        var sawBufferedHeavy = false
        repeat(6) {
            snap = engine.step(PlayerInputState())
            if (snap.p1.action == ActionType.HEAVY) sawBufferedHeavy = true
        }
        assertTrue("Expected 6-frame input buffer to execute queued HEAVY after LIGHT_1 recovery", sawBufferedHeavy)
    }

    @Test
    fun exSpecialConsumes35MeterAndDealsBoostedDamage() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "nyx", mode = GameMode.TRAINING)
        var snap = initial

        // Let Training passive meter fill above 35%
        repeat(200) {
            snap = engine.step(PlayerInputState())
        }
        assertTrue("Expected Training meter >= 35 for EX Special", snap.p1.isExReady)
        val meterBefore = snap.p1.ultimateMeter
        val hpBefore = snap.p2.health

        snap = engine.step(PlayerInputState(exSpecialPressed = true))
        assertEquals(ActionType.EX_SPECIAL, snap.p1.action)
        assertTrue("Expected EX Special to consume 35% meter", meterBefore - snap.p1.ultimateMeter >= 34.5f)
        assertEquals("EX BURST!", snap.calloutText)

        var minP2Hp = hpBefore
        repeat(45) {
            snap = engine.step(PlayerInputState())
            if (snap.p2.health < minP2Hp) minP2Hp = snap.p2.health
        }
        assertTrue("Expected EX Thunder Palm to deal boosted damage", hpBefore - minP2Hp > 130f)
    }

    @Test
    fun counterHitAndCrouchBlockBehaveAccurately() {
        val (engine, initial) = startFighting(
            p1Id = "lyn",
            p2Id = "kaelen",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.WAKEUP_SWEEP
        )
        var snap = initial
        // Walk in 24 frames (ends at tick 104, before tick 108 sweep) into LIGHT_1 range
        repeat(24) { snap = engine.step(PlayerInputState(moveX = 1f)) }

        var sawCounterCallout = false
        var sawCounterFrames = false
        repeat(160) {
            // Beat 6f LOW_SWEEP startup with fast 4f LIGHT_1
            val p2Swinging = snap.p2.action == ActionType.LOW_SWEEP && snap.p2.actionFrame <= 1
            snap = engine.step(PlayerInputState(lightPressed = p2Swinging))
            if (snap.calloutText == "COUNTER!" && snap.calloutIsP1) sawCounterCallout = true
            if (snap.p2.counterHitFrames > 0) sawCounterFrames = true
        }
        assertTrue("Expected P1 Counter-Hit to trigger COUNTER! callout", sawCounterCallout)
        assertTrue("Expected P1 Counter-Hit to mark defender counterHitFrames", sawCounterFrames)

        // Verify CROUCH_BLOCK blocks LOW_SWEEP while AUTO_BLOCK (high block) is bypassed
        val (crouchEng, crouchInit) = startFighting(
            p1Id = "lyn",
            p2Id = "kaelen",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.CROUCH_BLOCK
        )
        var cSnap = crouchInit
        repeat(35) { cSnap = crouchEng.step(PlayerInputState(moveX = 1f)) }
        val hpBeforeCrouchSweep = cSnap.p2.health
        cSnap = crouchEng.step(PlayerInputState(crouchHeld = true, lightPressed = true))
        assertEquals(ActionType.LOW_SWEEP, cSnap.p1.action)
        repeat(20) { cSnap = crouchEng.step(PlayerInputState()) }
        assertTrue("Expected Crouch Guard dummy to block Low Sweep with chip-only damage", hpBeforeCrouchSweep - cSnap.p2.health < 35f)
    }

    @Test
    fun perfectParryReflectsEnemyProjectile() {
        val (engine, initial) = startFighting(
            p1Id = "mira",
            p2Id = "kaelen",
            mode = GameMode.VERSUS,
            difficulty = Difficulty.HARD
        )
        var snap = initial
        var sawReflectedProjectile = false

        repeat(900) {
            val incomingSoon = snap.projectiles.any { !it.ownerIsP1 && abs(it.x - snap.p1.x) < 1.15f }
            val dist = abs(snap.p2.x - snap.p1.x)
            val towardOpp = if (snap.p2.x >= snap.p1.x) 1f else -1f
            val cornered = abs(snap.p1.x) > 4.8f && dist < 3.5f
            val moveDir = when {
                incomingSoon -> 0f
                cornered -> towardOpp
                dist < 4.5f -> -towardOpp
                else -> 0f
            }
            snap = engine.step(
                PlayerInputState(
                    moveX = moveDir,
                    jumpPressed = cornered && snap.p1.isGrounded,
                    blockHeld = incomingSoon
                )
            )
            if (snap.projectiles.any { it.ownerIsP1 && it.reflectedOnce }) {
                sawReflectedProjectile = true
            }
        }
        assertTrue("Expected 7f Perfect Parry to reflect incoming Kaelen projectile back as P1 projectile", sawReflectedProjectile)
    }

    @Test
    fun trainingInputHistoryAndComboTrialsProgressAndCycle() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "mira", mode = GameMode.TRAINING)
        var snap = initial
        assertEquals(0, snap.comboTrial?.trialIndex)

        repeat(35) { snap = engine.step(PlayerInputState(moveX = 1f)) }
        snap = engine.step(PlayerInputState(lightPressed = true))
        assertTrue("Expected inputHistory to record Light press", snap.inputHistory.isNotEmpty())

        repeat(8) { snap = engine.step(PlayerInputState(lightPressed = true)) }
        repeat(10) { snap = engine.step(PlayerInputState(specialPressed = true)) }
        repeat(25) { snap = engine.step(PlayerInputState()) }

        assertTrue("Expected combo trial to record cleared or progressed steps", (snap.comboTrial?.clearedCount ?: 0) >= 1)

        val cycled = engine.cycleComboTrial()
        assertEquals(1, cycled.comboTrial?.trialIndex)
    }

    @Test
    fun onBlockSpecialCancelLowSweepCancelAndLight2JumpCancelWork() {
        // 1. On-block Special cancel against AUTO_BLOCK dummy
        val (blkEng, blkInit) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.AUTO_BLOCK
        )
        var blkSnap = blkInit
        repeat(35) { blkSnap = blkEng.step(PlayerInputState(moveX = 1f)) }
        blkSnap = blkEng.step(PlayerInputState(lightPressed = true))
        assertEquals(ActionType.LIGHT_1, blkSnap.p1.action)
        var canceledOnBlock = false
        repeat(10) {
            val pressSpecial = blkSnap.p1.hitConnectedThisAction
            blkSnap = blkEng.step(PlayerInputState(specialPressed = pressSpecial))
            if (blkSnap.p1.action == ActionType.SPECIAL) canceledOnBlock = true
        }
        assertTrue("Expected LIGHT_1 to cancel into SPECIAL on block", canceledOnBlock)

        // 2. LOW_SWEEP Special cancel + LIGHT_2 Jump-cancel on hit
        val (hitEng, hitInit) = startFighting(
            p1Id = "lyn",
            p2Id = "kaelen",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var hitSnap = hitInit
        repeat(35) { hitSnap = hitEng.step(PlayerInputState(moveX = 1f)) }

        hitSnap = hitEng.step(PlayerInputState(crouchHeld = true, lightPressed = true))
        assertEquals(ActionType.LOW_SWEEP, hitSnap.p1.action)
        var sweepCanceledToSpecial = false
        repeat(12) {
            val pressSpecial = hitSnap.p1.hitConnectedThisAction
            hitSnap = hitEng.step(PlayerInputState(specialPressed = pressSpecial))
            if (hitSnap.p1.action == ActionType.SPECIAL) sweepCanceledToSpecial = true
        }
        assertTrue("Expected LOW_SWEEP to cancel into SPECIAL on hit", sweepCanceledToSpecial)

        // Wait for recovery and knockdown to clear, then test LIGHT_2 -> Jump cancel
        repeat(55) { hitSnap = hitEng.step(PlayerInputState()) }
        repeat(15) { hitSnap = hitEng.step(PlayerInputState(moveX = 1f)) }
        hitSnap = hitEng.step(PlayerInputState(lightPressed = true))
        var jumpCanceled = false
        repeat(24) {
            val inp = when {
                hitSnap.p1.action == ActionType.LIGHT_1 && hitSnap.p1.hitConnectedThisAction -> PlayerInputState(lightPressed = true)
                hitSnap.p1.action == ActionType.LIGHT_2 && hitSnap.p1.hitConnectedThisAction -> PlayerInputState(jumpPressed = true)
                else -> PlayerInputState()
            }
            hitSnap = hitEng.step(inp)
            if (hitSnap.p1.action == ActionType.JUMP && !hitSnap.p1.isGrounded) jumpCanceled = true
        }
        assertTrue("Expected LIGHT_2 to jump-cancel on hit", jumpCanceled)
    }

    @Test
    fun projectileClashMutuallyCancelsEqualTierProjectiles() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "kaelen",
            mode = GameMode.VERSUS,
            difficulty = Difficulty.HARD
        )
        var snap = initial
        var sawClash = false

        repeat(900) {
            val dist = abs(snap.p2.x - snap.p1.x)
            val towardOpp = if (snap.p2.x >= snap.p1.x) 1f else -1f
            val cornered = abs(snap.p1.x) > 4.8f && dist < 3.6f
            val moveDir = when {
                cornered -> towardOpp
                dist < 4.6f -> -towardOpp
                else -> 0f
            }
            val p2StartingSpecial = snap.p2.action == ActionType.SPECIAL && snap.p2.actionFrame <= 3
            val p2HasOrb = snap.projectiles.any { !it.ownerIsP1 && !it.isEx && !it.isBeam }
            val fireNow = (p2StartingSpecial || p2HasOrb) &&
                snap.p1.stamina >= ActionType.SPECIAL.staminaCost &&
                dist > 3.0f
            snap = engine.step(
                PlayerInputState(
                    moveX = if (fireNow) 0f else moveDir,
                    jumpPressed = cornered && snap.p1.isGrounded,
                    specialPressed = fireNow
                )
            )
            if (snap.calloutText == "CLASH!") {
                sawClash = true
            }
        }
        assertTrue("Expected equal-tier opposing projectiles to collide and trigger CLASH!", sawClash)
    }

    @Test
    fun lateKnockdownSupportsDirectionalWakeupRoll() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.WAKEUP_SWEEP
        )
        var snap = initial
        repeat(30) { snap = engine.step(PlayerInputState(moveX = 1f)) }

        var sawKnockdown = false
        var sawWakeupRoll = false
        var xAtRollStart = 0f
        var xAfterRoll = 0f

        repeat(180) {
            if (snap.p1.action == ActionType.KNOCKDOWN) sawKnockdown = true
            val canRoll = snap.p1.action == ActionType.KNOCKDOWN &&
                snap.p1.actionFrame >= ActionType.KNOCKDOWN.activeFrames - 4
            snap = engine.step(PlayerInputState(moveX = if (canRoll) -1f else 0f))
            if (snap.p1.action == ActionType.WAKEUP_ROLL && !sawWakeupRoll) {
                sawWakeupRoll = true
                xAtRollStart = snap.p1.x
                assertTrue("Expected Wakeup Roll to grant invulnerability frames", snap.p1.invulnerableFrames > 0)
            }
            if (sawWakeupRoll && snap.p1.action == ActionType.WAKEUP_ROLL) {
                xAfterRoll = snap.p1.x
            }
        }
        assertTrue("Expected dummy sweep to knock P1 down", sawKnockdown)
        assertTrue("Expected directional input in late knockdown to trigger WAKEUP_ROLL", sawWakeupRoll)
        assertTrue("Expected directional Wakeup Roll to displace P1 backward", xAfterRoll < xAtRollStart - 0.3f)
    }

    @Test
    fun aetherBurstBreaksOutOfHitstunUsing50Meter() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "rook",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.COUNTER_ATTACK
        )
        var snap = initial
        // Let Training passive meter charge above 50% (Burst cost at 0.20f/frame -> >= 250 frames)
        repeat(265) { snap = engine.step(PlayerInputState()) }
        assertTrue("Expected Training meter >= 50 for Aether Burst", snap.p1.isBurstReady)

        // Walk into dummy counter range (52 * 0.7 * 0.088 ~= 3.20 -> dist ~= 1.20 <= 1.38)
        repeat(52) { snap = engine.step(PlayerInputState(moveX = 0.7f)) }

        var sawBurst = false
        var meterSpent = 0f
        var p2KnockedDownByBurst = false

        repeat(160) {
            val triggerBurst = snap.p1.action == ActionType.HITSTUN && snap.p1.isBurstReady
            val meterBefore = snap.p1.ultimateMeter
            snap = engine.step(PlayerInputState(burstPressed = triggerBurst))
            if (triggerBurst && snap.p1.action == ActionType.AETHER_BURST) {
                sawBurst = true
                meterSpent = meterBefore - snap.p1.ultimateMeter
                assertEquals("AETHER BURST!", snap.calloutText)
                assertTrue("Expected Aether Burst to grant invulnerability", snap.p1.invulnerableFrames > 0)
            }
            if (sawBurst && snap.p2.action == ActionType.KNOCKDOWN) {
                p2KnockedDownByBurst = true
            }
        }
        assertTrue("Expected Aether Burst to cancel out of HITSTUN", sawBurst)
        assertTrue("Expected Aether Burst to consume 50% meter, spent=$meterSpent", meterSpent >= 49.5f)
        assertTrue("Expected Aether Burst shockwave to blow back attacker into KNOCKDOWN", p2KnockedDownByBurst)
    }

    @Test
    fun allFightersHaveDistinctValidComboTrials() {
        val allIds = HashSet<String>()
        for (fighter in FighterCatalog.fighters) {
            val trials = ComboTrialsCatalog.trialsFor(fighter)
            assertEquals("Expected 3 trials for ${fighter.id}", 3, trials.size)
            for (trial in trials) {
                assertTrue("Duplicate trial id ${trial.id}", allIds.add(trial.id))
                assertTrue("Trial ${trial.id} must have >= 2 steps", trial.steps.size >= 2)
                assertEquals("Step/label size mismatch in ${trial.id}", trial.steps.size, trial.stepLabels.size)
            }
        }
        assertEquals(30, allIds.size)
    }

    @Test
    fun trainingQuickResetRestoresPositionsMetersAndFightingPhase() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "mira", mode = GameMode.TRAINING)
        var snap = initial

        repeat(35) { snap = engine.step(PlayerInputState(moveX = 1f)) }
        snap = engine.step(PlayerInputState(specialPressed = true))
        repeat(15) { snap = engine.step(PlayerInputState()) }
        assertTrue("Expected P1 to have moved from starting position", snap.p1.x > -1.5f)

        val reset = engine.resetTrainingPositions()
        assertEquals(MatchPhase.FIGHTING, reset.phase)
        assertEquals(-2.2f, reset.p1.x, 0.001f)
        assertEquals(2.2f, reset.p2.x, 0.001f)
        assertEquals(0f, reset.p1.z, 0.001f)
        assertEquals(0f, reset.p2.z, 0.001f)
        assertEquals(reset.p1.fighter.maxHealth, reset.p1.health, 0.001f)
        assertEquals(reset.p2.fighter.maxHealth, reset.p2.health, 0.001f)
        assertEquals(100f, reset.p1.stamina, 0.001f)
        assertTrue("Expected projectiles cleared on reset", reset.projectiles.isEmpty())
        assertEquals("LAB RESET", reset.calloutText)
    }

    @Test
    fun wallBounceEmitsCalloutAndShockwaveVfx() {
        val vfxTypes = ArrayList<CombatVfxType>()
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {},
            onVfx = { vfxTypes.add(it.type) },
            aiRandom = Random(42)
        )
        var snap = engine.startMatch(
            p1Fighter = FighterCatalog.byId("drax"),
            p2Fighter = FighterCatalog.byId("sable"),
            stageSpec = StageCatalog.byId("neon_rooftop"),
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL
        )
        repeat(80) { snap = engine.step(PlayerInputState()) }

        // Push Sable all the way to the right arena corner, then land HEAVY knockback
        repeat(120) { snap = engine.step(PlayerInputState(moveX = 1f)) }
        var sawWallBounce = false
        repeat(50) {
            snap = engine.step(PlayerInputState(heavyPressed = (it == 0), moveX = 1f))
            if (snap.calloutText == "WALL BOUNCE!") {
                sawWallBounce = true
            }
        }
        assertTrue("Expected corner Heavy hit to trigger WALL BOUNCE! callout", sawWallBounce)
        assertTrue("Expected wall bounce to emit SHOCKWAVE_RING VFX", CombatVfxType.SHOCKWAVE_RING in vfxTypes)
        assertTrue("Expected wall bounce to emit FLOATING_TEXT VFX", CombatVfxType.FLOATING_TEXT in vfxTypes)
    }

    private fun updateEngineFighter(engine: CombatEngine, fieldName: String, transform: (FighterState) -> FighterState) {
        val field = CombatEngine::class.java.getDeclaredField(fieldName).apply { isAccessible = true }
        val current = field.get(engine) as FighterState
        field.set(engine, transform(current))
    }

    @Test
    fun simultaneousGrabsTriggerThrowTechWithoutDamage() {
        val sfxEvents = ArrayList<SfxType>()
        val engine = CombatEngine(
            onSfx = { sfxEvents.add(it) },
            onAnnounce = {},
            onSpark = {},
            aiRandom = Random(42)
        )
        engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("mira"),
            stageSpec = StageCatalog.byId("neon_rooftop"),
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL,
            dummyPreset = TrainingDummyPreset.STAND
        )
        repeat(80) { engine.step(PlayerInputState()) }

        updateEngineFighter(engine, "p1") {
            it.copy(
                x = -0.55f,
                y = 0f,
                z = 0f,
                facing = 1f,
                action = ActionType.GRAB,
                actionFrame = ActionType.GRAB.startupFrames,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                invulnerableFrames = 0
            )
        }
        updateEngineFighter(engine, "p2") {
            it.copy(
                x = 0.55f,
                y = 0f,
                z = 0f,
                facing = -1f,
                action = ActionType.GRAB,
                actionFrame = ActionType.GRAB.startupFrames,
                hitConnectedThisAction = false,
                hitsLandedThisAction = 0,
                invulnerableFrames = 0
            )
        }

        val p1HpBefore = FighterCatalog.byId("kaelen").maxHealth
        val p2HpBefore = FighterCatalog.byId("mira").maxHealth
        val snap = engine.step(PlayerInputState())

        assertEquals("TECH!", snap.calloutText)
        assertEquals(ActionType.BLOCKSTUN, snap.p1.action)
        assertEquals(ActionType.BLOCKSTUN, snap.p2.action)
        assertTrue("Expected Throw Tech to emit CLASH SFX", SfxType.CLASH in sfxEvents)
        assertEquals(p1HpBefore, snap.p1.health, 0.001f)
        assertEquals(p2HpBefore, snap.p2.health, 0.001f)
        assertTrue("Expected P1 pushback velocity on Throw Tech", snap.p1.vx < 0f)
        assertTrue("Expected P2 pushback velocity on Throw Tech", snap.p2.vx > 0f)
        assertTrue("Expected Throw Tech invulnerability frames on both fighters", snap.p1.invulnerableFrames > 0 && snap.p2.invulnerableFrames > 0)
    }

    @Test
    fun fullHealthKoTriggersPerfectRoundAnnouncement() {
        val announcements = ArrayList<String>()
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = { announcements.add(it) },
            onSpark = {},
            aiRandom = Random(42)
        )
        engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("mira"),
            stageSpec = StageCatalog.byId("neon_rooftop"),
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.EASY
        )
        var snap = engine.step(PlayerInputState())
        repeat(80) { snap = engine.step(PlayerInputState()) }
        assertEquals(MatchPhase.FIGHTING, snap.phase)

        updateEngineFighter(engine, "p1") {
            it.copy(
                x = -0.95f,
                y = 0f,
                z = 0f,
                facing = 1f,
                health = it.fighter.maxHealth,
                action = ActionType.IDLE,
                actionFrame = 0
            )
        }
        updateEngineFighter(engine, "p2") {
            it.copy(
                x = -0.05f,
                y = 0f,
                z = 0f,
                facing = -1f,
                health = 5f,
                action = ActionType.GUARD_BREAK,
                actionFrame = 0
            )
        }

        snap = engine.step(PlayerInputState(lightPressed = true))
        repeat(15) {
            if (snap.phase == MatchPhase.FIGHTING) {
                snap = engine.step(PlayerInputState())
            }
        }

        assertEquals(MatchPhase.ROUND_END, snap.phase)
        assertEquals("PERFECT K.O.!", snap.announcementText)
        assertEquals("PERFECT!", snap.calloutText)
        assertTrue("Expected Perfect! voice announcement", "Perfect!" in announcements)
    }

    @Test
    fun trainingModeClampsLethalHealthAndNeverEndsMatch() {
        val (engine, initial) = startFighting(p1Id = "kaelen", p2Id = "mira", mode = GameMode.TRAINING)
        var snap = initial

        updateEngineFighter(engine, "p1") {
            it.copy(x = -0.95f, y = 0f, z = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0)
        }
        updateEngineFighter(engine, "p2") {
            it.copy(x = -0.05f, y = 0f, z = 0f, facing = -1f, health = 5f, action = ActionType.GUARD_BREAK, actionFrame = 0)
        }

        var minP2Health = Float.MAX_VALUE
        snap = engine.step(PlayerInputState(lightPressed = true))
        repeat(18) {
            snap = engine.step(PlayerInputState())
            if (snap.p2.health < minP2Health) minP2Health = snap.p2.health
            assertEquals("Training mode must remain in FIGHTING phase", MatchPhase.FIGHTING, snap.phase)
            assertTrue("Training mode must clamp P2 HP to >= 1f", snap.p2.health >= 1f)
            assertTrue("Training mode must clamp P1 HP to >= 1f", snap.p1.health >= 1f)
        }
        assertEquals("Expected lethal hit in Training to clamp P2 HP at 1f", 1f, minP2Health, 0.001f)
        assertEquals(0, snap.p1.roundsWon)
        assertEquals(null, snap.lastTelemetry)
    }

    @Test
    fun setDifficultyUpdatesEngineAndIntroAnnouncesRoundThenFight() {
        val announcements = ArrayList<String>()
        val engine = CombatEngine(
            onSfx = {},
            onAnnounce = { announcements.add(it) },
            onSpark = {},
            aiRandom = Random(42)
        )
        var snap = engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("mira"),
            stageSpec = StageCatalog.byId("neon_rooftop"),
            gameMode = GameMode.VERSUS,
            aiDifficulty = Difficulty.EASY
        )
        assertEquals(listOf("Round 1"), announcements)

        engine.setDifficulty(Difficulty.HARD)
        val diffField = CombatEngine::class.java.getDeclaredField("difficulty").apply { isAccessible = true }
        assertEquals(Difficulty.HARD, diffField.get(engine))

        repeat(80) { snap = engine.step(PlayerInputState()) }
        assertEquals(MatchPhase.FIGHTING, snap.phase)
        assertEquals(listOf("Round 1", "Fight!"), announcements)

        announcements.clear()
        engine.startMatch(
            p1Fighter = FighterCatalog.byId("kaelen"),
            p2Fighter = FighterCatalog.byId("mira"),
            stageSpec = StageCatalog.byId("neon_rooftop"),
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL
        )
        assertEquals(listOf("Training"), announcements)
    }

    @Test
    fun comboDamageAccumulatesAcrossHitsAndResetsOnTimerExpiry() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var snap = initial

        fun placeClose() {
            updateEngineFighter(engine, "p1") {
                it.copy(x = -0.95f, y = 0f, z = 0f, vx = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0)
            }
            updateEngineFighter(engine, "p2") {
                it.copy(
                    x = -0.05f,
                    y = 0f,
                    z = 0f,
                    vx = 0f,
                    facing = -1f,
                    health = it.fighter.maxHealth,
                    action = ActionType.IDLE,
                    actionFrame = 0
                )
            }
        }

        placeClose()
        snap = engine.step(PlayerInputState(lightPressed = true))
        var ticks = 0
        while (snap.p1.comboCount < 1 && ticks < 15) {
            snap = engine.step(PlayerInputState())
            ticks++
        }
        assertEquals(1, snap.p1.comboCount)
        val firstDmg = snap.p1.comboDamage
        assertTrue("Expected first hit to record positive comboDamage", firstDmg > 0f)

        ticks = 0
        while (snap.p1.comboCount < 2 && ticks < 24) {
            val chain = snap.p1.action == ActionType.LIGHT_1 && snap.p1.hitConnectedThisAction
            snap = engine.step(PlayerInputState(lightPressed = chain))
            ticks++
        }
        assertEquals("Expected LIGHT_1 -> LIGHT_2 to reach 2-hit combo", 2, snap.p1.comboCount)
        assertTrue("Expected comboDamage (${snap.p1.comboDamage}) to exceed first hit ($firstDmg)", snap.p1.comboDamage > firstDmg)
        assertEquals(firstDmg + snap.lastHitDamage, snap.p1.comboDamage, 0.05f)

        repeat(80) { snap = engine.step(PlayerInputState()) }
        assertEquals(0, snap.p1.comboCount)
        assertEquals(0f, snap.p1.comboDamage, 0.001f)

        placeClose()
        snap = engine.step(PlayerInputState(lightPressed = true))
        ticks = 0
        while (snap.p1.comboCount < 1 && ticks < 15) {
            snap = engine.step(PlayerInputState())
            ticks++
        }
        assertTrue("Expected comboDamage > 0 before training reset", snap.p1.comboDamage > 0f)

        val reset = engine.resetTrainingPositions()
        assertEquals(0, reset.p1.comboCount)
        assertEquals(0f, reset.p1.comboDamage, 0.001f)
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun p2ProjectileHitIncrementsComboCountAndDamage() {
        val (engine, initial) = startFighting(
            p1Id = "kaelen",
            p2Id = "mira",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.STAND
        )
        var snap = initial

        updateEngineFighter(engine, "p1") {
            it.copy(
                x = -1.5f,
                y = 0f,
                z = 0f,
                vx = 0f,
                facing = 1f,
                action = ActionType.IDLE,
                actionFrame = 0,
                invulnerableFrames = 0
            )
        }
        updateEngineFighter(engine, "p2") {
            it.copy(
                x = 1.5f,
                y = 0f,
                z = 0f,
                vx = 0f,
                facing = -1f,
                action = ActionType.IDLE,
                actionFrame = 0,
                comboCount = 0,
                comboDamage = 0f,
                comboResetTimer = 0,
                ultimateMeter = 0f
            )
        }

        val projectilesField = CombatEngine::class.java.getDeclaredField("projectiles").apply { isAccessible = true }
        val projectiles = projectilesField.get(engine) as MutableList<ProjectileState>

        projectiles.add(
            ProjectileState(
                id = 9001,
                ownerIsP1 = false,
                x = -1.05f,
                y = 1.1f,
                z = 0f,
                vx = -0.25f,
                radius = 0.28f,
                damage = 120f,
                colorRgb = floatArrayOf(1f, 0.2f, 0.2f)
            )
        )
        repeat(6) { snap = engine.step(PlayerInputState()) }
        assertEquals(1, snap.p2.comboCount)
        assertEquals(120f, snap.p2.comboDamage, 0.01f)
        assertTrue("Expected P2 comboResetTimer > 0 after projectile hit", snap.p2.comboResetTimer > 0)
        assertTrue("Expected P2 non-EX projectile hit to award ultimate meter", snap.p2.ultimateMeter >= 12f - 0.01f)

        projectiles.add(
            ProjectileState(
                id = 9002,
                ownerIsP1 = false,
                x = snap.p1.x + 0.45f,
                y = 1.1f,
                z = 0f,
                vx = -0.25f,
                radius = 0.28f,
                damage = 120f,
                colorRgb = floatArrayOf(1f, 0.2f, 0.2f)
            )
        )
        repeat(10) { snap = engine.step(PlayerInputState()) }
        assertEquals(2, snap.p2.comboCount)
        assertEquals(240f, snap.p2.comboDamage, 0.01f)
        assertTrue("Expected second P2 projectile hit to award ultimate meter", snap.p2.ultimateMeter >= 24f - 0.01f)
    }

    @Test
    fun seraphEnergyBladeLungeLandsTwoHitsAndSupportsAirLungeOnRuinedSector() {
        val seraph = FighterCatalog.byId("seraph")
        val ruins = StageCatalog.byId("ruined_sector")
        assertEquals(FighterSilhouette.BLADE_ANDROID, seraph.silhouette)
        assertEquals(SpecialStyle.ENERGY_BLADE_LUNGE, seraph.specialStyle)
        assertEquals(1.68f, seraph.attackReach, 0.001f)
        assertEquals(3, ComboTrialsCatalog.trialsFor(seraph).size)
        assertEquals(StageThemeType.RUINED_SECTOR, ruins.themeType)
        assertEquals(AmbientParticleType.SHATTER_SPARKS, ruins.particleType)
        assertEquals(0.84f, ruins.floorReflectivity, 0.001f)

        val (engine, _) = startFighting(p1Id = "seraph", p2Id = "titan", stageId = "ruined_sector", mode = GameMode.TRAINING)
        updateEngineFighter(engine, "p1") {
            it.copy(x = -0.95f, y = 0f, z = 0f, vx = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0)
        }
        updateEngineFighter(engine, "p2") {
            it.copy(x = 0.05f, y = 0f, z = 0f, vx = 0f, facing = -1f, action = ActionType.IDLE, actionFrame = 0)
        }

        var snap = engine.step(PlayerInputState(specialPressed = true))
        assertEquals(ActionType.SPECIAL, snap.p1.action)
        var maxHits = 0
        repeat(35) {
            snap = engine.step(PlayerInputState())
            if (snap.p1.hitsLandedThisAction > maxHits) maxHits = snap.p1.hitsLandedThisAction
        }
        assertTrue("Expected Seraph's ENERGY_BLADE_LUNGE to land 2 hits, got $maxHits", maxHits >= 2)

        updateEngineFighter(engine, "p1") {
            it.copy(x = -2.0f, y = 0f, z = 0f, vx = 0f, vy = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0, isGrounded = true, airSpecialUsed = false, stamina = 100f)
        }
        snap = engine.step(PlayerInputState(jumpPressed = true))
        repeat(5) { snap = engine.step(PlayerInputState()) }
        snap = engine.step(PlayerInputState(specialPressed = true))
        assertEquals(ActionType.AIR_SPECIAL, snap.p1.action)
        assertTrue("Expected Seraph's aerial blade lunge to propel forward", snap.p1.vx > 0.2f)
    }

    @Test
    fun titanHydraulicOverdriveDrainsGuardAndEmitsFloorCrackOnHit() {
        val titan = FighterCatalog.byId("titan")
        assertEquals(FighterSilhouette.WAR_MACHINE, titan.silhouette)
        assertEquals(SpecialStyle.HYDRAULIC_OVERDRIVE, titan.specialStyle)
        assertEquals(1200f, titan.maxHealth, 0.001f)
        assertEquals(3, ComboTrialsCatalog.trialsFor(titan).size)

        val (blkEngine, _) = startFighting(
            p1Id = "titan",
            p2Id = "seraph",
            stageId = "ruined_sector",
            mode = GameMode.TRAINING,
            dummyPreset = TrainingDummyPreset.AUTO_BLOCK
        )
        updateEngineFighter(blkEngine, "p1") {
            it.copy(x = -0.95f, y = 0f, z = 0f, vx = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0)
        }
        updateEngineFighter(blkEngine, "p2") {
            it.copy(x = -0.05f, y = 0f, z = 0f, vx = 0f, facing = -1f, guardMeter = 100f, action = ActionType.IDLE, actionFrame = 0)
        }
        var blkSnap = blkEngine.step(PlayerInputState(specialPressed = true))
        var minGuard = 100f
        repeat(30) {
            blkSnap = blkEngine.step(PlayerInputState())
            if (blkSnap.p2.guardMeter < minGuard) minGuard = blkSnap.p2.guardMeter
        }
        assertTrue("Expected Titan's HYDRAULIC_OVERDRIVE to drain 54 guard (minGuard=$minGuard)", minGuard <= 46.5f)

        val vfxTypes = ArrayList<CombatVfxType>()
        val hitEngine = CombatEngine(
            onSfx = {},
            onAnnounce = {},
            onSpark = {},
            onVfx = { vfxTypes.add(it.type) },
            aiRandom = Random(42)
        )
        hitEngine.startMatch(
            p1Fighter = titan,
            p2Fighter = FighterCatalog.byId("seraph"),
            stageSpec = StageCatalog.byId("ruined_sector"),
            gameMode = GameMode.TRAINING,
            aiDifficulty = Difficulty.NORMAL,
            dummyPreset = TrainingDummyPreset.STAND
        )
        repeat(80) { hitEngine.step(PlayerInputState()) }
        updateEngineFighter(hitEngine, "p1") {
            it.copy(x = -0.95f, y = 0f, z = 0f, vx = 0f, facing = 1f, action = ActionType.IDLE, actionFrame = 0)
        }
        updateEngineFighter(hitEngine, "p2") {
            it.copy(x = -0.05f, y = 0f, z = 0f, vx = 0f, facing = -1f, action = ActionType.IDLE, actionFrame = 0)
        }
        val hpBefore = FighterCatalog.byId("seraph").maxHealth
        var hitSnap = hitEngine.step(PlayerInputState(specialPressed = true))
        repeat(30) { hitSnap = hitEngine.step(PlayerInputState()) }
        assertTrue("Expected Titan's Piston Impact to damage Seraph", hitSnap.p2.health < hpBefore)
        assertTrue("Expected Titan's Piston Impact hit to emit FLOOR_CRACK VFX", CombatVfxType.FLOOR_CRACK in vfxTypes)
    }
}

