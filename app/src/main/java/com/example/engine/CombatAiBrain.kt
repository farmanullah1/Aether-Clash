package com.example.engine

import com.example.model.ActionType
import com.example.model.AiRivalStyle
import com.example.model.Difficulty
import com.example.model.FighterState
import com.example.model.GameMode
import com.example.model.PlayerInputState
import com.example.model.ProjectileState
import com.example.model.TrainingDummyPreset
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

class CombatAiBrain(private val rng: Random = Random.Default) {
    private var decisionCooldown = 0
    private var cachedInput = PlayerInputState()
    private var wasRecoveringFromHitOrKnockdown = false
    private var randomGuardHigh = true
    private val habitTracker = AdaptiveAiTracker()

    fun reset() {
        decisionCooldown = 0
        cachedInput = PlayerInputState()
        wasRecoveringFromHitOrKnockdown = false
        randomGuardHigh = true
        habitTracker.reset()
    }

    fun computeInput(
        mode: GameMode,
        preset: TrainingDummyPreset,
        difficulty: Difficulty,
        frameTick: Long,
        p1: FighterState,
        p2: FighterState,
        projectiles: List<ProjectileState>,
        rivalStyle: AiRivalStyle = AiRivalStyle.BALANCED,
        overrideProfile: AiFighterProfile? = null
    ): PlayerInputState {
        if (mode == GameMode.TRAINING) {
            return computeTrainingDummyInput(preset, frameTick, p1, p2)
        }
        habitTracker.observe(p1)

        if (decisionCooldown > 0) {
            decisionCooldown--
            return cachedInput.copy(
                jumpPressed = false,
                dodgeTrigger = false,
                lightPressed = false,
                heavyPressed = false,
                specialPressed = false,
                exSpecialPressed = false,
                grabPressed = false,
                burstPressed = false,
                ultimatePressed = false,
                sidestepDir = 0f
            )
        }

        val dist = abs(p1.x - p2.x)
        val zDist = abs(p1.z - p2.z)
        val towardP1 = sign(p1.x - p2.x)
        val r = rng.nextFloat()
        val baseProfile = overrideProfile ?: AiFighterProfile.forStyle(p2.fighter.specialStyle)
        val styleModProfile = if (overrideProfile != null) {
            overrideProfile
        } else {
            baseProfile.copy(
                rushLightBias = (baseProfile.rushLightBias + rivalStyle.rushDelta).coerceIn(0.12f, 0.85f),
                specialPokeBias = (baseProfile.specialPokeBias + rivalStyle.zoneDelta).coerceIn(0.08f, 0.88f),
                grabBias = (baseProfile.grabBias + rivalStyle.grabDelta).coerceIn(0.06f, 0.82f),
                antiAirBias = (baseProfile.antiAirBias + rivalStyle.antiAirDelta).coerceIn(0.05f, 0.65f),
                blockPatienceDelta = (baseProfile.blockPatienceDelta + rivalStyle.blockDelta).coerceIn(-0.28f, 0.34f)
            )
        }
        val profile = habitTracker.adaptProfile(styleModProfile, difficulty)
        val effectiveBlockChance = (difficulty.blockChance + profile.blockPatienceDelta).coerceIn(0.08f, 0.85f)

        // Defensive Aether Burst combo-breaker on Hard when caught in a combo
        if (difficulty == Difficulty.HARD &&
            p2.action == ActionType.HITSTUN &&
            p2.isBurstReady &&
            p1.comboCount >= 3 &&
            r < 0.32f
        ) {
            decisionCooldown = 12
            cachedInput = PlayerInputState(burstPressed = true)
            return cachedInput
        }

        // Directional Wake-up Roll from late knockdown on Normal/Hard
        if (difficulty != Difficulty.EASY &&
            p2.action == ActionType.KNOCKDOWN &&
            p2.actionFrame >= ActionType.KNOCKDOWN.activeFrames - 3 &&
            p2.actionFrame < ActionType.KNOCKDOWN.totalFrames &&
            r < 0.45f
        ) {
            decisionCooldown = 10
            cachedInput = PlayerInputState(moveX = if (rng.nextBoolean()) -towardP1 else towardP1)
            return cachedInput
        }

        // Sidestep or block incoming linear projectiles / rushes
        val incomingProjectile = projectiles.any {
            it.ownerIsP1 && abs(it.x - p2.x) < 2.6f && abs(it.z - p2.z) < 0.7f
        }
        if (incomingProjectile && difficulty != Difficulty.EASY && p2.stamina >= 14f && r < 0.42f) {
            decisionCooldown = 12
            cachedInput = PlayerInputState(sidestepDir = if (p2.z >= 0f) -1f else 1f)
            return cachedInput
        }

        if (((p1.action.isAttack && dist < 2.25f && zDist < 0.9f) || incomingProjectile) && p2.guardMeter > 25f) {
            if (r < effectiveBlockChance) {
                decisionCooldown = 10
                cachedInput = PlayerInputState(
                    blockHeld = true,
                    crouchHeld = p1.action == ActionType.LOW_SWEEP
                )
                return cachedInput
            } else if (r < effectiveBlockChance + 0.14f && p2.stamina >= 14f && difficulty != Difficulty.EASY) {
                decisionCooldown = 10
                cachedInput = PlayerInputState(sidestepDir = if (rng.nextBoolean()) 1f else -1f)
                return cachedInput
            } else if (r < effectiveBlockChance + 0.24f && p2.stamina > 20f) {
                decisionCooldown = 8
                cachedInput = PlayerInputState(dodgeTrigger = true, moveX = -towardP1)
                return cachedInput
            }
        }

        if (p1.action == ActionType.GUARD_BREAK && dist < 2.6f) {
            decisionCooldown = 10
            cachedInput = when {
                p2.isUltimateReady -> PlayerInputState(ultimatePressed = true)
                p2.isExReady && p2.stamina >= ActionType.EX_SPECIAL.staminaCost -> PlayerInputState(exSpecialPressed = true)
                else -> PlayerInputState(heavyPressed = true)
            }
            return cachedInput
        }

        if (p1.action.isAttack && p1.actionFrame > p1.action.startupFrames + p1.action.activeFrames && dist < 2.1f) {
            if (r < difficulty.punishChance) {
                decisionCooldown = 8
                cachedInput = when {
                    p2.isUltimateReady -> PlayerInputState(ultimatePressed = true)
                    p2.isExReady && p2.stamina >= ActionType.EX_SPECIAL.staminaCost && difficulty != Difficulty.EASY ->
                        PlayerInputState(exSpecialPressed = true)
                    p2.stamina >= 35f && rng.nextBoolean() -> PlayerInputState(specialPressed = true)
                    else -> PlayerInputState(heavyPressed = true)
                }
                return cachedInput
            }
        }

        decisionCooldown = when (difficulty) {
            Difficulty.EASY -> 18
            Difficulty.NORMAL -> 10
            Difficulty.HARD -> 5
        }

        val engageReach = maxOf(p2.fighter.attackReach, profile.preferredCloseRange)
        cachedInput = when {
            p2.isUltimateReady && dist < 2.4f && r < difficulty.reactionRate -> {
                PlayerInputState(ultimatePressed = true)
            }
            !p1.isGrounded && dist < 2.15f && p2.stamina >= 25f && r < (difficulty.reactionRate + profile.antiAirBias).coerceAtMost(0.96f) -> {
                PlayerInputState(specialPressed = true, upHeld = true)
            }
            dist > profile.preferredZoneRange -> {
                if (p2.isExReady && p2.stamina >= 20f && difficulty == Difficulty.HARD && r < profile.exBias) {
                    PlayerInputState(exSpecialPressed = true)
                } else if (p2.stamina > 45f && r < profile.specialPokeBias * difficulty.reactionRate) {
                    PlayerInputState(specialPressed = true)
                } else {
                    PlayerInputState(moveX = towardP1 * if (difficulty == Difficulty.HARD) 0.95f else 0.72f)
                }
            }
            dist > engageReach -> {
                PlayerInputState(moveX = towardP1 * 0.78f)
            }
            p1.action == ActionType.BLOCK && r < (0.34f + profile.grabBias * 0.3f) * difficulty.reactionRate -> {
                if (rng.nextFloat() < profile.grabBias) {
                    PlayerInputState(grabPressed = true)
                } else {
                    PlayerInputState(crouchHeld = true, lightPressed = true)
                }
            }
            p2.isExReady && p2.stamina >= ActionType.EX_SPECIAL.staminaCost && difficulty != Difficulty.EASY && r < profile.exBias -> {
                PlayerInputState(exSpecialPressed = true)
            }
            r < profile.rushLightBias * difficulty.reactionRate -> {
                PlayerInputState(lightPressed = true)
            }
            r < (profile.rushLightBias + 0.24f).coerceAtMost(0.86f) * difficulty.reactionRate -> {
                PlayerInputState(heavyPressed = true)
            }
            r < (profile.rushLightBias + 0.38f).coerceAtMost(0.95f) * difficulty.reactionRate && p2.stamina >= 35f -> {
                PlayerInputState(specialPressed = true)
            }
            else -> {
                PlayerInputState(moveX = -towardP1 * 0.5f)
            }
        }
        return cachedInput
    }

    private fun computeTrainingDummyInput(
        preset: TrainingDummyPreset,
        frameTick: Long,
        p1: FighterState,
        p2: FighterState
    ): PlayerInputState {
        val dist = abs(p1.x - p2.x)
        if (frameTick % 26L == 0L) {
            randomGuardHigh = !randomGuardHigh
        }
        val inKnockOrStun = p2.action == ActionType.KNOCKDOWN || p2.action == ActionType.HITSTUN
        val justWokeUp = wasRecoveringFromHitOrKnockdown && !inKnockOrStun && p2.action == ActionType.IDLE
        wasRecoveringFromHitOrKnockdown = inKnockOrStun

        return when (preset) {
            TrainingDummyPreset.STAND -> PlayerInputState()
            TrainingDummyPreset.AUTO_BLOCK -> PlayerInputState(blockHeld = true)
            TrainingDummyPreset.CROUCH_BLOCK -> PlayerInputState(crouchHeld = true, blockHeld = true)
            TrainingDummyPreset.RANDOM_BLOCK -> {
                val shouldBlock = (frameTick / 20L) % 3L != 0L
                PlayerInputState(blockHeld = shouldBlock, crouchHeld = shouldBlock && !randomGuardHigh)
            }
            TrainingDummyPreset.JUMP -> PlayerInputState(jumpPressed = p2.isGrounded && (frameTick % 40L == 0L))
            TrainingDummyPreset.WAKEUP_SWEEP -> {
                if (justWokeUp || (p2.isGrounded && p2.action == ActionType.IDLE && dist < 2.0f && frameTick % 36L == 0L)) {
                    PlayerInputState(crouchHeld = true, lightPressed = true)
                } else {
                    PlayerInputState()
                }
            }
            TrainingDummyPreset.COUNTER_ATTACK -> {
                if (p1.action.isAttack && dist < 2.2f) {
                    PlayerInputState(blockHeld = true)
                } else if (dist < 2.0f && frameTick % 28L == 0L) {
                    PlayerInputState(lightPressed = true)
                } else {
                    PlayerInputState()
                }
            }
            TrainingDummyPreset.DRILL_DEFENSE -> {
                val towardP1 = sign(p1.x - p2.x)
                val step = frameTick % 90L
                when {
                    dist > 1.85f -> PlayerInputState(moveX = towardP1 * 0.85f)
                    step == 10L -> PlayerInputState(lightPressed = true)
                    step == 26L -> PlayerInputState(heavyPressed = true)
                    step == 52L -> PlayerInputState(crouchHeld = true, lightPressed = true)
                    else -> PlayerInputState(blockHeld = step in 68L..85L)
                }
            }
            TrainingDummyPreset.DRILL_ANTI_AIR -> {
                val towardP1 = sign(p1.x - p2.x)
                val cycle = frameTick % 78L
                when {
                    !p2.isGrounded && dist < 2.0f && cycle in 24L..30L -> PlayerInputState(heavyPressed = true)
                    p2.isGrounded && cycle == 18L && dist in 1.2f..3.6f -> PlayerInputState(moveX = towardP1 * 0.9f, jumpPressed = true)
                    p2.isGrounded && dist > 3.2f -> PlayerInputState(moveX = towardP1 * 0.7f)
                    p2.isGrounded && dist < 1.2f -> PlayerInputState(moveX = -towardP1 * 0.75f)
                    else -> PlayerInputState()
                }
            }
            TrainingDummyPreset.DRILL_WHIFF_PUNISH -> {
                val towardP1 = sign(p1.x - p2.x)
                val cycle = frameTick % 96L
                when {
                    cycle < 28L && dist < 2.5f -> PlayerInputState(moveX = -towardP1 * 0.65f)
                    cycle < 28L && dist > 3.0f -> PlayerInputState(moveX = towardP1 * 0.65f)
                    cycle == 34L -> PlayerInputState(heavyPressed = true)
                    cycle == 70L && p2.stamina >= 30f -> PlayerInputState(specialPressed = true)
                    else -> PlayerInputState()
                }
            }
            TrainingDummyPreset.DRILL_PARRY -> {
                val towardP1 = sign(p1.x - p2.x)
                val cycle = frameTick % 68L
                when {
                    dist > 2.0f -> PlayerInputState(moveX = towardP1 * 0.85f)
                    cycle == 16L -> PlayerInputState(heavyPressed = true)
                    cycle == 50L -> PlayerInputState(heavyPressed = true)
                    else -> PlayerInputState()
                }
            }
        }
    }
}
