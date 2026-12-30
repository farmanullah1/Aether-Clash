package com.example.viewmodel

import com.example.model.PlayerInputState

/**
 * Thread-safe latch bridging UI/hardware input callbacks and the fixed-step 60 Hz simulation loop.
 * Held states persist across frames; edge-triggered actions are consumed once per simulation step.
 */
class LiveInputLatch {
    @Volatile private var moveX: Float = 0f
    @Volatile private var upHeld: Boolean = false
    @Volatile private var crouchHeld: Boolean = false
    @Volatile private var blockHeld: Boolean = false
    @Volatile private var pendingJump: Boolean = false
    @Volatile private var pendingDodge: Boolean = false
    @Volatile private var pendingSidestepDir: Float = 0f
    @Volatile private var pendingLight: Boolean = false
    @Volatile private var pendingHeavy: Boolean = false
    @Volatile private var pendingSpecial: Boolean = false
    @Volatile private var pendingExSpecial: Boolean = false
    @Volatile private var pendingGrab: Boolean = false
    @Volatile private var pendingBurst: Boolean = false
    @Volatile private var pendingUltimate: Boolean = false
    @Volatile private var pendingDriveCancel: Boolean = false
    @Volatile private var pendingAssist: Boolean = false

    fun currentUpHeld(): Boolean = upHeld

    fun setAxis(moveX: Float, crouch: Boolean, up: Boolean = upHeld) {
        this.moveX = moveX.coerceIn(-1f, 1f)
        this.crouchHeld = crouch
        this.upHeld = up
    }

    fun setUpHeld(held: Boolean) {
        upHeld = held
    }

    fun setBlockHeld(held: Boolean) {
        blockHeld = held
    }

    fun triggerJump() { pendingJump = true }
    fun triggerDodge() { pendingDodge = true }
    fun triggerSidestep(dir: Float) { pendingSidestepDir = if (dir >= 0f) 1f else -1f }
    fun triggerLight() { pendingLight = true }
    fun triggerHeavy() { pendingHeavy = true }
    fun triggerSpecial() { pendingSpecial = true }
    fun triggerExSpecial() { pendingExSpecial = true }
    fun triggerGrab() { pendingGrab = true }
    fun triggerBurst() { pendingBurst = true }
    fun triggerUltimate() { pendingUltimate = true }
    fun triggerDriveCancel() { pendingDriveCancel = true }
    fun triggerAssist() { pendingAssist = true }

    fun reset() {
        moveX = 0f
        upHeld = false
        crouchHeld = false
        blockHeld = false
        pendingJump = false
        pendingDodge = false
        pendingSidestepDir = 0f
        pendingLight = false
        pendingHeavy = false
        pendingSpecial = false
        pendingExSpecial = false
        pendingGrab = false
        pendingBurst = false
        pendingUltimate = false
        pendingDriveCancel = false
        pendingAssist = false
    }

    fun consume(): PlayerInputState {
        val state = PlayerInputState(
            moveX = moveX,
            jumpPressed = pendingJump,
            upHeld = upHeld,
            crouchHeld = crouchHeld,
            dodgeTrigger = pendingDodge,
            sidestepDir = pendingSidestepDir,
            blockHeld = blockHeld,
            lightPressed = pendingLight,
            heavyPressed = pendingHeavy,
            specialPressed = pendingSpecial,
            exSpecialPressed = pendingExSpecial,
            grabPressed = pendingGrab,
            burstPressed = pendingBurst,
            ultimatePressed = pendingUltimate,
            driveCancelPressed = pendingDriveCancel,
            assistPressed = pendingAssist
        )
        pendingJump = false
        pendingDodge = false
        pendingSidestepDir = 0f
        pendingLight = false
        pendingHeavy = false
        pendingSpecial = false
        pendingExSpecial = false
        pendingGrab = false
        pendingBurst = false
        pendingUltimate = false
        pendingDriveCancel = false
        pendingAssist = false
        return state
    }
}
