package com.example.model

/**
 * Pure-JVM interactive beginner tutorial steps used in the Onboarding Tutorial dialog
 * and quick-drill launches from the Main Menu.
 */
data class TutorialStepSpec(
    val index: Int,
    val title: String,
    val badge: String,
    val objective: String,
    val controlsHint: String,
    val practiceTip: String
)

enum class ComboTrialTier(val label: String) {
    ALL("ALL"),
    FUNDAMENTALS("BASICS"),
    INTERMEDIATE("MID"),
    ADVANCED("ADV");

    companion object {
        fun classify(trial: ComboTrialSpec): ComboTrialTier = when {
            trial.steps.size >= 4 || trial.steps.any { it == ActionType.EX_SPECIAL || it == ActionType.AIR_SPECIAL } -> ADVANCED
            trial.steps.size == 3 && trial.steps.all { it == ActionType.LIGHT_1 || it == ActionType.LIGHT_2 || it == ActionType.LIGHT_3 } -> FUNDAMENTALS
            trial.steps.size <= 2 -> FUNDAMENTALS
            else -> INTERMEDIATE
        }
    }
}

object OnboardingTutorialCatalog {
    val steps: List<TutorialStepSpec> = listOf(
        TutorialStepSpec(
            index = 0,
            title = "Move, Dash & 3D Sidestep",
            badge = "STEP 1 • FOOTWORK",
            objective = "Control spacing with horizontal movement and weave laterally out of projectiles.",
            controlsHint = "Left Stick / A-D to move • Double-tap or Shift to Dodge Roll • Q/E to 3D Sidestep",
            practiceTip = "Sidestepping beats linear beams and opens clean whiff-punish angles."
        ),
        TutorialStepSpec(
            index = 1,
            title = "Guard & Perfect Parry",
            badge = "STEP 2 • DEFENSE",
            objective = "Hold guard to absorb pressure and tap block right before impact for a Perfect Parry.",
            controlsHint = "Hold Block (Space / Shield button) • Tap within 7 frames of impact to Parry",
            practiceTip = "Parries restore +18 Guard, reflect projectiles, and hand you instant frame advantage."
        ),
        TutorialStepSpec(
            index = 2,
            title = "Light → Heavy Chain Combos",
            badge = "STEP 3 • OFFENSE",
            objective = "Link fast Light strikes into Knockdown finishers or Heavy wall-bounce launchers.",
            controlsHint = "J (Light) → J → J (3-Piece Finisher)  •  Down + J/K (Low Sweep)  •  K (Heavy)",
            practiceTip = "Low Sweeps beat high guards and cancel straight into Specials on hit."
        ),
        TutorialStepSpec(
            index = 3,
            title = "Signature Specials & EX Surge",
            badge = "STEP 4 • SPECIALS",
            objective = "Cancel normals into your fighter's signature Special or spend 35% meter for armored EX.",
            controlsHint = "L (Signature Special)  •  R or K+L (EX Special, 35% Meter)  •  Up + L (Anti-Air Launcher)",
            practiceTip = "EX Specials start fast (6f) and pierce straight through standard enemy projectiles."
        ),
        TutorialStepSpec(
            index = 4,
            title = "Throw, Aether Burst & Ultimate",
            badge = "STEP 5 • BREAKERS",
            objective = "Crack turtles with unblockable throws, escape combos with Burst, and seal rounds with Ultimates.",
            controlsHint = "O (Throw / Grab)  •  B (Aether Burst, 50% Meter)  •  U (Ultimate Cut-In, 100% Meter)",
            practiceTip = "You can press Burst even while stuck in hitstun or blockstun to blow the opponent back."
        )
    )
}
