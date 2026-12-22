package com.example.model

/**
 * Ergonomic virtual touch-control layout presets applied to combat joystick & buttons.
 */
enum class TouchLayoutPreset(val label: String, val scaleFactor: Float, val extraHorizontalDp: Float) {
    DEFAULT("DEFAULT", 1.0f, 0f),
    COMPACT_INNER("COMPACT", 0.90f, 22f),
    WIDE_TABLET("WIDE", 1.08f, 40f)
}

/**
 * Player-remappable combat actions for P1 keyboard, P2 keyboard, and hardware gamepad.
 * Stored as integer key codes (Compose/Android nativeKeyCode for keyboards, Android KeyEvent
 * keyCode for gamepads) so the model remains strictly pure-JVM.
 */
enum class BindableAction(val label: String) {
    LIGHT("Light"),
    HEAVY("Heavy"),
    SPECIAL("Special"),
    EX_SPECIAL("EX Special"),
    GRAB("Grab"),
    BLOCK("Block"),
    DODGE("Dodge"),
    BURST("Burst"),
    ULTIMATE("Ultimate"),
    SIDESTEP_IN("Step In"),
    SIDESTEP_OUT("Step Out")
}

enum class BindingProfile(val label: String) {
    P1_KEYBOARD("P1 KEY"),
    P2_KEYBOARD("P2 KEY"),
    GAMEPAD("PAD")
}

/**
 * Persisted custom key/button overrides layered over default bindings.
 * Empty maps mean "use factory default for every action".
 */
data class ControlBindings(
    val p1KeyOverrides: Map<BindableAction, Int> = emptyMap(),
    val p2KeyOverrides: Map<BindableAction, Int> = emptyMap(),
    val gamepadOverrides: Map<BindableAction, Int> = emptyMap()
) {
    fun effectiveMap(profile: BindingProfile): Map<BindableAction, Int> {
        val defaults = defaultCodes(profile)
        val overrides = when (profile) {
            BindingProfile.P1_KEYBOARD -> p1KeyOverrides
            BindingProfile.P2_KEYBOARD -> p2KeyOverrides
            BindingProfile.GAMEPAD -> gamepadOverrides
        }
        return defaults + overrides
    }

    fun codeFor(profile: BindingProfile, action: BindableAction): Int =
        effectiveMap(profile)[action] ?: defaultCodes(profile).getValue(action)

    fun actionForCode(profile: BindingProfile, code: Int): BindableAction? =
        effectiveMap(profile).entries.firstOrNull { it.value == code }?.key

    /**
     * Rebinds [action] in [profile] to [newCode]. If another action in the same profile
     * already owns [newCode], the two actions swap codes so no move is left dead.
     * Returns the updated [ControlBindings] and the swapped action (if any).
     */
    fun rebindWithSwap(
        profile: BindingProfile,
        action: BindableAction,
        newCode: Int
    ): Pair<ControlBindings, BindableAction?> {
        val current = effectiveMap(profile).toMutableMap()
        val defaults = defaultCodes(profile)
        val oldCode = current.getValue(action)
        val displaced = current.entries.firstOrNull { it.key != action && it.value == newCode }?.key
        current[action] = newCode
        if (displaced != null) {
            current[displaced] = oldCode
        }
        val compactOverrides = current.filter { (act, code) -> defaults[act] != code }
        val updated = when (profile) {
            BindingProfile.P1_KEYBOARD -> copy(p1KeyOverrides = compactOverrides)
            BindingProfile.P2_KEYBOARD -> copy(p2KeyOverrides = compactOverrides)
            BindingProfile.GAMEPAD -> copy(gamepadOverrides = compactOverrides)
        }
        return updated to displaced
    }

    fun resetProfile(profile: BindingProfile): ControlBindings = when (profile) {
        BindingProfile.P1_KEYBOARD -> copy(p1KeyOverrides = emptyMap())
        BindingProfile.P2_KEYBOARD -> copy(p2KeyOverrides = emptyMap())
        BindingProfile.GAMEPAD -> copy(gamepadOverrides = emptyMap())
    }

    companion object {
        // Android KeyEvent integer key codes (kept as constants to avoid android.* imports in model)
        private const val KEYCODE_J = 38
        private const val KEYCODE_K = 39
        private const val KEYCODE_L = 40
        private const val KEYCODE_R = 46
        private const val KEYCODE_O = 43
        private const val KEYCODE_I = 37
        private const val KEYCODE_SHIFT_LEFT = 59
        private const val KEYCODE_B = 30
        private const val KEYCODE_U = 49
        private const val KEYCODE_Q = 45
        private const val KEYCODE_E = 33

        private const val KEYCODE_NUMPAD_1 = 145
        private const val KEYCODE_NUMPAD_2 = 146
        private const val KEYCODE_NUMPAD_3 = 147
        private const val KEYCODE_NUMPAD_4 = 148
        private const val KEYCODE_NUMPAD_5 = 149
        private const val KEYCODE_NUMPAD_6 = 150
        private const val KEYCODE_NUMPAD_7 = 151
        private const val KEYCODE_NUMPAD_8 = 152
        private const val KEYCODE_NUMPAD_9 = 153
        private const val KEYCODE_NUMPAD_0 = 144
        private const val KEYCODE_NUMPAD_ENTER = 160

        private const val KEYCODE_BUTTON_A = 96
        private const val KEYCODE_BUTTON_B = 97
        private const val KEYCODE_BUTTON_X = 99
        private const val KEYCODE_BUTTON_Y = 100
        private const val KEYCODE_BUTTON_L1 = 102
        private const val KEYCODE_BUTTON_R1 = 103
        private const val KEYCODE_BUTTON_L2 = 104
        private const val KEYCODE_BUTTON_R2 = 105
        private const val KEYCODE_BUTTON_THUMBR = 107
        private const val KEYCODE_BUTTON_LSTICK = 106
        private const val KEYCODE_BUTTON_SELECT = 109

        fun defaultCodes(profile: BindingProfile): Map<BindableAction, Int> = when (profile) {
            BindingProfile.P1_KEYBOARD -> mapOf(
                BindableAction.LIGHT to KEYCODE_J,
                BindableAction.HEAVY to KEYCODE_K,
                BindableAction.SPECIAL to KEYCODE_L,
                BindableAction.EX_SPECIAL to KEYCODE_R,
                BindableAction.GRAB to KEYCODE_O,
                BindableAction.BLOCK to KEYCODE_I,
                BindableAction.DODGE to KEYCODE_SHIFT_LEFT,
                BindableAction.BURST to KEYCODE_B,
                BindableAction.ULTIMATE to KEYCODE_U,
                BindableAction.SIDESTEP_IN to KEYCODE_Q,
                BindableAction.SIDESTEP_OUT to KEYCODE_E
            )
            BindingProfile.P2_KEYBOARD -> mapOf(
                BindableAction.LIGHT to KEYCODE_NUMPAD_1,
                BindableAction.HEAVY to KEYCODE_NUMPAD_2,
                BindableAction.SPECIAL to KEYCODE_NUMPAD_3,
                BindableAction.EX_SPECIAL to KEYCODE_NUMPAD_6,
                BindableAction.GRAB to KEYCODE_NUMPAD_5,
                BindableAction.BLOCK to KEYCODE_NUMPAD_4,
                BindableAction.DODGE to KEYCODE_NUMPAD_0,
                BindableAction.BURST to KEYCODE_NUMPAD_8,
                BindableAction.ULTIMATE to KEYCODE_NUMPAD_ENTER,
                BindableAction.SIDESTEP_IN to KEYCODE_NUMPAD_7,
                BindableAction.SIDESTEP_OUT to KEYCODE_NUMPAD_9
            )
            BindingProfile.GAMEPAD -> mapOf(
                BindableAction.LIGHT to KEYCODE_BUTTON_A,
                BindableAction.HEAVY to KEYCODE_BUTTON_B,
                BindableAction.SPECIAL to KEYCODE_BUTTON_X,
                BindableAction.EX_SPECIAL to KEYCODE_BUTTON_R1,
                BindableAction.GRAB to KEYCODE_BUTTON_Y,
                BindableAction.BLOCK to KEYCODE_BUTTON_L1,
                BindableAction.DODGE to KEYCODE_BUTTON_L2,
                BindableAction.BURST to KEYCODE_BUTTON_THUMBR,
                BindableAction.ULTIMATE to KEYCODE_BUTTON_R2,
                BindableAction.SIDESTEP_IN to KEYCODE_BUTTON_LSTICK,
                BindableAction.SIDESTEP_OUT to KEYCODE_BUTTON_SELECT
            )
        }

        fun serializeOverrides(map: Map<BindableAction, Int>): String =
            map.entries.joinToString(",") { "${it.key.name}:${it.value}" }

        fun parseOverrides(raw: String?): Map<BindableAction, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return buildMap {
                raw.split(',').forEach { token ->
                    val parts = token.split(':')
                    if (parts.size == 2) {
                        val action = runCatching { BindableAction.valueOf(parts[0]) }.getOrNull()
                        val code = parts[1].toIntOrNull()
                        if (action != null && code != null) {
                            put(action, code)
                        }
                    }
                }
            }
        }
    }
}
