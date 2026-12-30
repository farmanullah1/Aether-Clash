package com.example.model

/**
 * Pure-JVM catalog of Round 1 pre-fight intro lines, post-match victory quotes,
 * and Arcade Champion endings for all 10 roster fighters.
 */
data class FighterDialogue(
    val introLine: String,
    val victoryQuote: String,
    val arcadeEnding: String
)

object FighterDialogueCatalog {
    private val byFighterId: Map<String, FighterDialogue> = mapOf(
        "kaelen" to FighterDialogue(
            introLine = "Feel the circuit spike—let's see if you can keep pace.",
            victoryQuote = "Too slow. The storm always lands first.",
            arcadeEnding = "Kaelen rewired the Sector Spire's storm grid, turning rogue lightning into a beacon for every challenger who follows."
        ),
        "mira" to FighterDialogue(
            introLine = "Step inside the ring. Distance won't save you.",
            victoryQuote = "Eight strikes, one decision. Stay sharp next time.",
            arcadeEnding = "After claiming the Aether crown, Mira reopened the Old Harbor dojo—training a new generation to break steel with bare discipline."
        ),
        "drax" to FighterDialogue(
            introLine = "The floor cracks before I even swing.",
            victoryQuote = "Stand back up when the quake settles.",
            arcadeEnding = "Drax hauled the broken throne to the outer ridge and forged it into a monument for the builders the Arena forgot."
        ),
        "sable" to FighterDialogue(
            introLine = "Blink once and I'm already behind you.",
            victoryQuote = "Shadows don't trade hits—they finish them.",
            arcadeEnding = "Sable vanished from the champion's ledger before the lights dimmed, leaving only a twin-crescent sigil on the grand vault door."
        ),
        "rook" to FighterDialogue(
            introLine = "Keep that guard tight. I'm testing every seam.",
            victoryQuote = "Textbook timing. Come back with a cleaner jab.",
            arcadeEnding = "Rook hung the belt above his corner gym, promising every rookie on the docks a fair shot at the top rung."
        ),
        "lyn" to FighterDialogue(
            introLine = "Three breaths. That's all this bout takes.",
            victoryQuote = "Precision outlasts force every single time.",
            arcadeEnding = "Lyn returned to the high terraces with the Aether seal, keeping the silent watch until another worthy blade ascends."
        ),
        "gor" to FighterDialogue(
            introLine = "Charge in! Show me the weight behind your hands!",
            victoryQuote = "Now that was a real clash! Ready for round two?",
            arcadeEnding = "Gor tossed the victory trophy into the foundry furnace, forging twin gauntlets to challenge the legends of the next cycle."
        ),
        "nyx" to FighterDialogue(
            introLine = "Every move you plan is already echoing in the frost.",
            victoryQuote = "Stillness wins before the first spark fades.",
            arcadeEnding = "Nyx sealed the unstable rift beneath the Glacial Shrine, trading fame for the quiet calm of an unbroken winter sky."
        ),
        "seraph" to FighterDialogue(
            introLine = "Calibration complete. Show me your peak output.",
            victoryQuote = "Grace in motion. The Aether resonates clearly.",
            arcadeEnding = "Seraph ascended above the Neon Spire and opened the Grand Archive, preserving every fighter's finest clash for eternity."
        ),
        "titan" to FighterDialogue(
            introLine = "Reactor online. Brace for full chassis impact.",
            victoryQuote = "Frame integrity holds. Opponent neutralized.",
            arcadeEnding = "Titan powered down beside the ruined sector gate, standing as an unyielding guardian while the city rebuilt beneath its shadow."
        )
    )

    private val defaultDialogue = FighterDialogue(
        introLine = "Ready your stance. The clash begins now.",
        victoryQuote = "Another arena conquered. Who stands next?",
        arcadeEnding = "With the Grand Finals won, a new name is etched into the Aether Clash chronicle."
    )

    fun forFighter(fighterId: String): FighterDialogue = byFighterId[fighterId] ?: defaultDialogue

    fun rivalryFor(p1Id: String, p2Id: String): RivalryExchange {
        if (p1Id == p2Id) {
            val f = forFighter(p1Id)
            return RivalryExchange(
                rivalryTitle = "MIRROR ECHO",
                p1Line = f.introLine,
                p2Line = "An imitation? Let's prove which frame is real."
            )
        }
        val key = listOf(p1Id, p2Id).sorted().joinToString("_")
        val curated = rivalriesByKey[key]
        if (curated != null) {
            return if (p1Id < p2Id) curated else curated.copy(
                p1Line = curated.p2Line,
                p2Line = curated.p1Line
            )
        }
        return RivalryExchange(
            rivalryTitle = "CLASH PROTOCOL",
            p1Line = forFighter(p1Id).introLine,
            p2Line = forFighter(p2Id).introLine
        )
    }

    private val rivalriesByKey: Map<String, RivalryExchange> = mapOf(
        "seraph_titan" to RivalryExchange(
            rivalryTitle = "EDGE VS SIEGE",
            p1Line = "Your chassis is heavy, Titan. Let's test your turn speed.",
            p2Line = "Speed shatters on armor. Brace for hydraulic impact."
        ),
        "kaelen_sable" to RivalryExchange(
            rivalryTitle = "STORM VS SHADOW",
            p1Line = "Lightning lights every dark corner, Sable.",
            p2Line = "You only strike where you can see, Kaelen."
        ),
        "drax_gor" to RivalryExchange(
            rivalryTitle = "TITANS OF IRON",
            p1Line = "Let's crack this stage straight down the center!",
            p2Line = "First one to blink loses the ring!"
        ),
        "mira_rook" to RivalryExchange(
            rivalryTitle = "RINGSIDE RIVALS",
            p1Line = "Boxing distance ends the moment my clinch lands.",
            p2Line = "Step close and meet a clean right hook, Mira."
        ),
        "lyn_nyx" to RivalryExchange(
            rivalryTitle = "GALE VS FROST",
            p1Line = "Winter slows the careless—I move faster than ice.",
            p2Line = "Your spinning kicks only stir the blizzard."
        ),
        "kaelen_seraph" to RivalryExchange(
            rivalryTitle = "VOLT CALIBRATION",
            p1Line = "Let's see which blade conducts cleaner current.",
            p2Line = "Outputs synced. No holding back."
        ),
        "nyx_sable" to RivalryExchange(
            rivalryTitle = "SILENT PROTOCOL",
            p1Line = "I read your shadow before you step.",
            p2Line = "Then catch the echo after I vanish."
        )
    )
}

data class RivalryExchange(
    val rivalryTitle: String,
    val p1Line: String,
    val p2Line: String
)

