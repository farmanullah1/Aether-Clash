package com.example.viewmodel

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.ControlBindings
import com.example.model.GameMode

/**
 * Tracks held directional keys and dispatches Compose keyboard events during live combat.
 * Supports single-player (WASD + Arrows for P1) and local 2-player split keyboard
 * (WASD + J/K/L/R/I/O/B/U for P1; Arrows + Numpad or tenkeyless right-hand cluster for P2).
 */
internal class CombatKeyboardController {
    private var p1Left = false
    private var p1Right = false
    private var p1Down = false
    private var p1Up = false
    private var p1Shift = false

    private var p2Left = false
    private var p2Right = false
    private var p2Down = false
    private var p2Up = false

    fun clearAll() {
        p1Left = false
        p1Right = false
        p1Down = false
        p1Up = false
        p1Shift = false
        clearP2()
    }

    fun clearP2() {
        p2Left = false
        p2Right = false
        p2Down = false
        p2Up = false
    }

    fun onKeyEvent(
        event: KeyEvent,
        gameMode: GameMode,
        isP2Human: Boolean,
        isPaused: Boolean,
        gameVm: GameViewModel,
        bindings: ControlBindings = ControlBindings()
    ): Boolean {
        val isDown = event.type == KeyEventType.KeyDown
        val isUp = event.type == KeyEventType.KeyUp
        if (!isDown && !isUp) return false
        val isFreshDown = isDown && event.nativeKeyEvent.repeatCount == 0

        if (event.key == Key.Escape) {
            if (isFreshDown) {
                clearAll()
                gameVm.togglePause()
            }
            return true
        }
        if (isPaused) {
            if (isUp) {
                when (event.key) {
                    Key.A -> p1Left = false
                    Key.D -> p1Right = false
                    Key.S -> p1Down = false
                    Key.W -> p1Up = false
                    Key.ShiftLeft -> p1Shift = false
                    Key.DirectionLeft -> if (isP2Human) p2Left = false else p1Left = false
                    Key.DirectionRight -> if (isP2Human) p2Right = false else p1Right = false
                    Key.DirectionDown -> if (isP2Human) p2Down = false else p1Down = false
                    Key.DirectionUp -> if (isP2Human) p2Up = false else p1Up = false
                    Key.ShiftRight -> if (!isP2Human) p1Shift = false
                    else -> {}
                }
            }
            return true
        }

        val k = event.key
        if (k == Key.Tab || k == Key.F1 || k == Key.F2) {
            if (gameMode != GameMode.TRAINING) return false
            if (isFreshDown) {
                when (k) {
                    Key.Tab -> gameVm.resetTrainingLab()
                    Key.F1 -> gameVm.toggleTrainingRecord()
                    Key.F2 -> gameVm.toggleTrainingPlayback()
                    else -> {}
                }
            }
            return true
        }

        val nativeCode = event.nativeKeyEvent.keyCode
        if (isP2Human && handleP2Key(k, nativeCode, isDown, isFreshDown, gameVm, bindings)) {
            return true
        }

        return handleP1Key(
            key = k,
            nativeCode = nativeCode,
            isDown = isDown,
            isFreshDown = isFreshDown,
            allowArrowsAndRightShift = !isP2Human,
            gameVm = gameVm,
            bindings = bindings
        )
    }

    private fun handleP1Key(
        key: Key,
        nativeCode: Int,
        isDown: Boolean,
        isFreshDown: Boolean,
        allowArrowsAndRightShift: Boolean,
        gameVm: GameViewModel,
        bindings: ControlBindings
    ): Boolean {
        val customAction = bindings.actionForCode(BindingProfile.P1_KEYBOARD, nativeCode)
        if (customAction != null) {
            return dispatchP1Action(customAction, isDown, isFreshDown, gameVm)
        }
        return when {
            key == Key.A || (allowArrowsAndRightShift && key == Key.DirectionLeft) -> {
                p1Left = isDown
                pushP1Axis(gameVm)
                true
            }
            key == Key.D || (allowArrowsAndRightShift && key == Key.DirectionRight) -> {
                p1Right = isDown
                pushP1Axis(gameVm)
                true
            }
            key == Key.S || (allowArrowsAndRightShift && key == Key.DirectionDown) -> {
                val wasHeld = p1Down
                p1Down = isDown
                if (isDown && !wasHeld && p1Shift) {
                    gameVm.triggerSidestep(1f)
                } else {
                    pushP1Axis(gameVm)
                }
                true
            }
            key == Key.W || (allowArrowsAndRightShift && key == Key.DirectionUp) -> {
                val wasHeld = p1Up
                p1Up = isDown
                if (isDown && !wasHeld && p1Shift) {
                    gameVm.triggerSidestep(-1f)
                } else {
                    gameVm.setUpHeld(isDown)
                    if (isDown && !wasHeld) gameVm.triggerJump()
                }
                true
            }
            key == Key.Spacebar -> {
                if (isFreshDown) gameVm.triggerJump()
                true
            }
            allowArrowsAndRightShift && key == Key.ShiftRight -> {
                p1Shift = isDown
                if (isFreshDown) {
                    when {
                        p1Up -> gameVm.triggerSidestep(-1f)
                        p1Down -> gameVm.triggerSidestep(1f)
                        else -> gameVm.triggerDodge()
                    }
                }
                true
            }
            key == Key.Z -> {
                if (isFreshDown) gameVm.triggerSidestep(-1f)
                true
            }
            key == Key.C -> {
                if (isFreshDown) gameVm.triggerSidestep(1f)
                true
            }
            else -> false
        }
    }

    private fun dispatchP1Action(
        action: BindableAction,
        isDown: Boolean,
        isFreshDown: Boolean,
        gameVm: GameViewModel
    ): Boolean {
        when (action) {
            BindableAction.LIGHT -> if (isFreshDown) gameVm.triggerLight()
            BindableAction.HEAVY -> if (isFreshDown) gameVm.triggerHeavy()
            BindableAction.SPECIAL -> if (isFreshDown) gameVm.triggerSpecial()
            BindableAction.EX_SPECIAL -> if (isFreshDown) gameVm.triggerExSpecial()
            BindableAction.GRAB -> if (isFreshDown) gameVm.triggerGrab()
            BindableAction.BLOCK -> gameVm.setBlockHeld(isDown)
            BindableAction.DODGE -> {
                p1Shift = isDown
                if (isFreshDown) {
                    when {
                        p1Up -> gameVm.triggerSidestep(-1f)
                        p1Down -> gameVm.triggerSidestep(1f)
                        else -> gameVm.triggerDodge()
                    }
                }
            }
            BindableAction.BURST -> if (isFreshDown) gameVm.triggerBurst()
            BindableAction.ULTIMATE -> if (isFreshDown) gameVm.triggerUltimate()
            BindableAction.SIDESTEP_IN -> if (isFreshDown) gameVm.triggerSidestep(-1f)
            BindableAction.SIDESTEP_OUT -> if (isFreshDown) gameVm.triggerSidestep(1f)
        }
        return true
    }

    private fun handleP2Key(
        key: Key,
        nativeCode: Int,
        isDown: Boolean,
        isFreshDown: Boolean,
        gameVm: GameViewModel,
        bindings: ControlBindings
    ): Boolean {
        val customAction = bindings.actionForCode(BindingProfile.P2_KEYBOARD, nativeCode)
        if (customAction != null) {
            when (customAction) {
                BindableAction.LIGHT -> if (isFreshDown) gameVm.triggerP2Light()
                BindableAction.HEAVY -> if (isFreshDown) gameVm.triggerP2Heavy()
                BindableAction.SPECIAL -> if (isFreshDown) gameVm.triggerP2Special()
                BindableAction.EX_SPECIAL -> if (isFreshDown) gameVm.triggerP2ExSpecial()
                BindableAction.GRAB -> if (isFreshDown) gameVm.triggerP2Grab()
                BindableAction.BLOCK -> gameVm.setP2BlockHeld(isDown)
                BindableAction.DODGE -> if (isFreshDown) gameVm.triggerP2Dodge()
                BindableAction.BURST -> if (isFreshDown) gameVm.triggerP2Burst()
                BindableAction.ULTIMATE -> if (isFreshDown) gameVm.triggerP2Ultimate()
                BindableAction.SIDESTEP_IN -> if (isFreshDown) gameVm.triggerP2Sidestep(-1f)
                BindableAction.SIDESTEP_OUT -> if (isFreshDown) gameVm.triggerP2Sidestep(1f)
            }
            return true
        }
        return when (key) {
            Key.DirectionLeft -> {
                p2Left = isDown
                pushP2Axis(gameVm)
                true
            }
            Key.DirectionRight -> {
                p2Right = isDown
                pushP2Axis(gameVm)
                true
            }
            Key.DirectionDown -> {
                p2Down = isDown
                pushP2Axis(gameVm)
                true
            }
            Key.DirectionUp -> {
                val wasHeld = p2Up
                p2Up = isDown
                gameVm.setP2UpHeld(isDown)
                if (isDown && !wasHeld) gameVm.triggerP2Jump()
                true
            }
            Key.Comma -> {
                if (isFreshDown) gameVm.triggerP2Light()
                true
            }
            Key.Period -> {
                if (isFreshDown) gameVm.triggerP2Heavy()
                true
            }
            Key.Slash -> {
                if (isFreshDown) gameVm.triggerP2Special()
                true
            }
            Key.Apostrophe -> {
                gameVm.setP2BlockHeld(isDown)
                true
            }
            Key.LeftBracket -> {
                if (isFreshDown) gameVm.triggerP2Grab()
                true
            }
            Key.Semicolon -> {
                if (isFreshDown) gameVm.triggerP2ExSpecial()
                true
            }
            Key.Minus -> {
                if (isFreshDown) gameVm.triggerP2Sidestep(-1f)
                true
            }
            Key.RightBracket -> {
                if (isFreshDown) gameVm.triggerP2Burst()
                true
            }
            Key.Equals -> {
                if (isFreshDown) gameVm.triggerP2Sidestep(1f)
                true
            }
            Key.ShiftRight -> {
                if (isFreshDown) gameVm.triggerP2Dodge()
                true
            }
            Key.Enter -> {
                if (isFreshDown) gameVm.triggerP2Ultimate()
                true
            }
            else -> false
        }
    }

    private fun pushP1Axis(gameVm: GameViewModel) {
        val mx = (if (p1Right) 1f else 0f) - (if (p1Left) 1f else 0f)
        gameVm.setJoystickAxis(mx, p1Down, p1Up)
    }

    private fun pushP2Axis(gameVm: GameViewModel) {
        val mx = (if (p2Right) 1f else 0f) - (if (p2Left) 1f else 0f)
        gameVm.setP2JoystickAxis(mx, p2Down, p2Up)
    }
}
