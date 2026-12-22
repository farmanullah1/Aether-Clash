package com.example.viewmodel

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.model.BindableAction
import com.example.model.BindingProfile
import com.example.model.ControlBindings
import kotlin.math.abs

/**
 * Routes hardware gamepad/joystick KeyEvents and MotionEvents to Player 1 and (when local 2P is
 * active) Player 2 based on distinct Android [InputDevice] IDs.
 */
class GamepadInputRouter {

    interface ActionSink {
        fun setAxis(moveX: Float, crouch: Boolean, up: Boolean)
        fun setUpHeld(held: Boolean)
        fun triggerJump()
        fun triggerDodge()
        fun setBlockHeld(held: Boolean)
        fun triggerLight()
        fun triggerHeavy()
        fun triggerSpecial()
        fun triggerExSpecial()
        fun triggerGrab()
        fun triggerBurst()
        fun triggerUltimate()
        fun triggerSidestep(dir: Float) {}
    }

    private class SlotState {
        var dpadLeft = false
        var dpadRight = false
        var dpadUp = false
        var dpadDown = false
        var stickX = 0f
        var stickY = 0f
        var upHeld = false
        var l1Held = false
        var r1Held = false
        var ltPressed = false
        var rtPressed = false

        fun clear() {
            dpadLeft = false
            dpadRight = false
            dpadUp = false
            dpadDown = false
            stickX = 0f
            stickY = 0f
            upHeld = false
            l1Held = false
            r1Held = false
            ltPressed = false
            rtPressed = false
        }
    }

    private var p1DeviceId: Int? = null
    private var p2DeviceId: Int? = null
    private val slotStates = arrayOf(SlotState(), SlotState())

    fun reset(clearDeviceSlots: Boolean = false) {
        slotStates[0].clear()
        slotStates[1].clear()
        if (clearDeviceSlots) {
            p1DeviceId = null
            p2DeviceId = null
        }
    }

    fun onKeyEvent(
        event: KeyEvent,
        isP2Human: Boolean,
        gameVm: GameViewModel,
        isPaused: Boolean = false,
        bindings: ControlBindings = ControlBindings()
    ): Boolean {
        val deviceSources = if (event.deviceId >= 0) {
            InputDevice.getDevice(event.deviceId)?.sources ?: 0
        } else {
            0
        }
        val combinedSources = event.source or deviceSources
        if (!shouldHandleKeySource(event.deviceId, combinedSources, event.keyCode)) {
            return false
        }
        return dispatchKey(
            deviceId = event.deviceId,
            action = event.action,
            keyCode = event.keyCode,
            repeatCount = event.repeatCount,
            isP2Human = isP2Human,
            isPaused = isPaused,
            p1Sink = p1Sink(gameVm),
            p2Sink = p2Sink(gameVm),
            onPause = {
                reset(clearDeviceSlots = false)
                gameVm.togglePause()
            },
            bindings = bindings
        )
    }

    fun onGenericMotionEvent(
        event: MotionEvent,
        isP2Human: Boolean,
        gameVm: GameViewModel
    ): Boolean {
        if (event.action != MotionEvent.ACTION_MOVE) return false
        if (!isGamepadSource(event.source)) return false
        return dispatchMotion(
            deviceId = event.deviceId,
            axisX = event.getAxisValue(MotionEvent.AXIS_X),
            axisY = event.getAxisValue(MotionEvent.AXIS_Y),
            hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X),
            hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y),
            leftTrigger = maxOf(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            ),
            rightTrigger = maxOf(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            ),
            isP2Human = isP2Human,
            p1Sink = p1Sink(gameVm),
            p2Sink = p2Sink(gameVm)
        )
    }

    internal fun dispatchKey(
        deviceId: Int,
        action: Int,
        keyCode: Int,
        repeatCount: Int,
        isP2Human: Boolean,
        isPaused: Boolean,
        p1Sink: ActionSink,
        p2Sink: ActionSink,
        bindings: ControlBindings = ControlBindings(),
        onPause: () -> Unit
    ): Boolean {
        val isDown = action == KeyEvent.ACTION_DOWN
        val isUp = action == KeyEvent.ACTION_UP
        if (!isDown && !isUp) return false
        val isFreshDown = isDown && repeatCount == 0

        if (keyCode == KeyEvent.KEYCODE_BUTTON_START) {
            if (deviceId < 0) return false
            if (isFreshDown) onPause()
            return true
        }

        val slot = resolveSlot(deviceId, isP2Human) ?: return false
        val state = slotStates[slot]
        val sink = if (slot == 0) p1Sink else p2Sink

        if (isPaused) {
            if (isUp) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> state.dpadLeft = false
                    KeyEvent.KEYCODE_DPAD_RIGHT -> state.dpadRight = false
                    KeyEvent.KEYCODE_DPAD_UP -> state.dpadUp = false
                    KeyEvent.KEYCODE_DPAD_DOWN -> state.dpadDown = false
                    KeyEvent.KEYCODE_BUTTON_L1 -> state.l1Held = false
                    KeyEvent.KEYCODE_BUTTON_R1 -> state.r1Held = false
                    KeyEvent.KEYCODE_BUTTON_L2 -> state.ltPressed = false
                    KeyEvent.KEYCODE_BUTTON_R2 -> state.rtPressed = false
                }
            }
            return false
        }

        val boundAction = bindings.actionForCode(BindingProfile.GAMEPAD, keyCode)
        if (boundAction != null) {
            when (boundAction) {
                BindableAction.LIGHT -> if (isFreshDown) sink.triggerLight()
                BindableAction.HEAVY -> if (isFreshDown) sink.triggerHeavy()
                BindableAction.SPECIAL -> if (isFreshDown) sink.triggerSpecial()
                BindableAction.GRAB -> if (isFreshDown) sink.triggerGrab()
                BindableAction.BLOCK -> {
                    if (isDown) {
                        val triggerBurst = keyCode == KeyEvent.KEYCODE_BUTTON_L1 && !state.l1Held && state.r1Held
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_L1) state.l1Held = true
                        if (triggerBurst) {
                            sink.triggerBurst()
                        } else {
                            sink.setBlockHeld(true)
                        }
                    } else {
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_L1) state.l1Held = false
                        sink.setBlockHeld(false)
                    }
                }
                BindableAction.EX_SPECIAL -> {
                    if (isDown) {
                        val triggerBurst = keyCode == KeyEvent.KEYCODE_BUTTON_R1 && !state.r1Held && state.l1Held
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_R1) state.r1Held = true
                        if (triggerBurst) {
                            sink.triggerBurst()
                        } else if (isFreshDown) {
                            sink.triggerExSpecial()
                        }
                    } else {
                        if (keyCode == KeyEvent.KEYCODE_BUTTON_R1) state.r1Held = false
                    }
                }
                BindableAction.DODGE -> {
                    if (isDown) {
                        if (!state.ltPressed || keyCode != KeyEvent.KEYCODE_BUTTON_L2) {
                            if (keyCode == KeyEvent.KEYCODE_BUTTON_L2) state.ltPressed = true
                            if (isFreshDown || keyCode == KeyEvent.KEYCODE_BUTTON_L2) sink.triggerDodge()
                        }
                    } else if (keyCode == KeyEvent.KEYCODE_BUTTON_L2) {
                        state.ltPressed = false
                    }
                }
                BindableAction.ULTIMATE -> {
                    if (isDown) {
                        if (!state.rtPressed || keyCode != KeyEvent.KEYCODE_BUTTON_R2) {
                            if (keyCode == KeyEvent.KEYCODE_BUTTON_R2) state.rtPressed = true
                            if (isFreshDown || keyCode == KeyEvent.KEYCODE_BUTTON_R2) sink.triggerUltimate()
                        }
                    } else if (keyCode == KeyEvent.KEYCODE_BUTTON_R2) {
                        state.rtPressed = false
                    }
                }
                BindableAction.BURST -> if (isFreshDown) sink.triggerBurst()
                BindableAction.SIDESTEP_IN -> if (isFreshDown) sink.triggerSidestep(-1f)
                BindableAction.SIDESTEP_OUT -> if (isFreshDown) sink.triggerSidestep(1f)
            }
            return true
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                state.dpadLeft = isDown
                pushCombinedAxis(state, sink)
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                state.dpadRight = isDown
                pushCombinedAxis(state, sink)
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                state.dpadUp = isDown
                pushCombinedAxis(state, sink)
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                state.dpadDown = isDown
                pushCombinedAxis(state, sink)
                true
            }
            else -> false
        }
    }

    internal fun dispatchMotion(
        deviceId: Int,
        axisX: Float,
        axisY: Float,
        hatX: Float,
        hatY: Float,
        leftTrigger: Float,
        rightTrigger: Float,
        isP2Human: Boolean,
        p1Sink: ActionSink,
        p2Sink: ActionSink
    ): Boolean {
        val slot = resolveSlot(deviceId, isP2Human) ?: return false
        val state = slotStates[slot]
        val sink = if (slot == 0) p1Sink else p2Sink

        val resolvedX = when {
            abs(hatX) > STICK_DEADZONE -> hatX
            abs(axisX) > STICK_DEADZONE -> axisX
            else -> 0f
        }.coerceIn(-1f, 1f)
        val resolvedY = when {
            abs(hatY) > STICK_DEADZONE -> hatY
            abs(axisY) > STICK_DEADZONE -> axisY
            else -> 0f
        }.coerceIn(-1f, 1f)

        state.stickX = resolvedX
        state.stickY = resolvedY
        pushCombinedAxis(state, sink)

        if (leftTrigger > TRIGGER_PRESS_THRESHOLD && !state.ltPressed) {
            state.ltPressed = true
            sink.triggerDodge()
        } else if (leftTrigger < TRIGGER_RELEASE_THRESHOLD && state.ltPressed) {
            state.ltPressed = false
        }

        if (rightTrigger > TRIGGER_PRESS_THRESHOLD && !state.rtPressed) {
            state.rtPressed = true
            sink.triggerUltimate()
        } else if (rightTrigger < TRIGGER_RELEASE_THRESHOLD && state.rtPressed) {
            state.rtPressed = false
        }

        return true
    }

    private fun pushCombinedAxis(state: SlotState, sink: ActionSink) {
        val dpadX = (if (state.dpadRight) 1f else 0f) - (if (state.dpadLeft) 1f else 0f)
        val moveX = if (dpadX != 0f) dpadX else state.stickX
        val crouch = state.dpadDown || state.stickY > CROUCH_THRESHOLD
        val upNow = state.dpadUp || state.stickY < -JUMP_THRESHOLD
        val risingUp = upNow && !state.upHeld
        state.upHeld = upNow
        sink.setUpHeld(upNow)
        sink.setAxis(moveX, crouch, upNow)
        if (risingUp) {
            sink.triggerJump()
        }
    }

    private fun shouldHandleKeySource(deviceId: Int, source: Int, keyCode: Int): Boolean {
        if (isGamepadSource(source)) return true
        val isDpadSource = (source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
        if (isDpadSource && (deviceId == p1DeviceId || deviceId == p2DeviceId)) return true
        return KeyEvent.isGamepadButton(keyCode)
    }

    private fun resolveSlot(deviceId: Int, isP2Human: Boolean): Int? {
        if (deviceId < 0) return null
        if (p1DeviceId == null || p1DeviceId == deviceId) {
            p1DeviceId = deviceId
            return 0
        }
        if (!isP2Human) return null
        if (p2DeviceId == null || p2DeviceId == deviceId) {
            p2DeviceId = deviceId
            return 1
        }
        return null
    }

    private fun p1Sink(gameVm: GameViewModel): ActionSink = object : ActionSink {
        override fun setAxis(moveX: Float, crouch: Boolean, up: Boolean) = gameVm.setJoystickAxis(moveX, crouch, up)
        override fun setUpHeld(held: Boolean) = gameVm.setUpHeld(held)
        override fun triggerJump() = gameVm.triggerJump()
        override fun triggerDodge() = gameVm.triggerDodge()
        override fun setBlockHeld(held: Boolean) = gameVm.setBlockHeld(held)
        override fun triggerLight() = gameVm.triggerLight()
        override fun triggerHeavy() = gameVm.triggerHeavy()
        override fun triggerSpecial() = gameVm.triggerSpecial()
        override fun triggerExSpecial() = gameVm.triggerExSpecial()
        override fun triggerGrab() = gameVm.triggerGrab()
        override fun triggerBurst() = gameVm.triggerBurst()
        override fun triggerUltimate() = gameVm.triggerUltimate()
        override fun triggerSidestep(dir: Float) = gameVm.triggerSidestep(dir)
    }

    private fun p2Sink(gameVm: GameViewModel): ActionSink = object : ActionSink {
        override fun setAxis(moveX: Float, crouch: Boolean, up: Boolean) = gameVm.setP2JoystickAxis(moveX, crouch, up)
        override fun setUpHeld(held: Boolean) = gameVm.setP2UpHeld(held)
        override fun triggerJump() = gameVm.triggerP2Jump()
        override fun triggerDodge() = gameVm.triggerP2Dodge()
        override fun setBlockHeld(held: Boolean) = gameVm.setP2BlockHeld(held)
        override fun triggerLight() = gameVm.triggerP2Light()
        override fun triggerHeavy() = gameVm.triggerP2Heavy()
        override fun triggerSpecial() = gameVm.triggerP2Special()
        override fun triggerExSpecial() = gameVm.triggerP2ExSpecial()
        override fun triggerGrab() = gameVm.triggerP2Grab()
        override fun triggerBurst() = gameVm.triggerP2Burst()
        override fun triggerUltimate() = gameVm.triggerP2Ultimate()
        override fun triggerSidestep(dir: Float) = gameVm.triggerP2Sidestep(dir)
    }

    companion object {
        const val STICK_DEADZONE = 0.25f
        const val CROUCH_THRESHOLD = 0.50f
        const val JUMP_THRESHOLD = 0.50f
        const val TRIGGER_PRESS_THRESHOLD = 0.50f
        const val TRIGGER_RELEASE_THRESHOLD = 0.25f

        fun isGamepadSource(source: Int): Boolean {
            val isGamepad = (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val isJoystick = (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            return isGamepad || isJoystick
        }
    }
}
