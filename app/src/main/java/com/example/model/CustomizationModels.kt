package com.example.model

/**
 * Pure-JVM customization catalogs, rulesets, player card flair, audio presets,
 * and conflict-safe merge/serialization helpers. Zero Android/Compose dependencies.
 */

enum class FighterSkinId(
    val displayLabel: String,
    val swatchHex: Long
) {
    ORIGINAL("Original", 0xFF00E5FFL),
    ASTRAL("Astral", 0xFF818CF8L),
    EMBER("Ember", 0xFFFF6D00L),
    OBSIDIAN("Obsidian", 0xFF475569L);

    companion object {
        fun fromNameOrDefault(raw: String?): FighterSkinId =
            entries.firstOrNull { it.name == raw } ?: ORIGINAL
    }
}

enum class VfxHueId(
    val displayLabel: String,
    val swatchHex: Long,
    val rgb: FloatArray?
) {
    FIGHTER_DEFAULT("Fighter", 0xFF94A3B8L, null),
    CYBER_CYAN("Cyber Cyan", 0xFF00E5FFL, floatArrayOf(0.0f, 0.90f, 1.0f)),
    SOLAR_GOLD("Solar Gold", 0xFFFFB800L, floatArrayOf(1.0f, 0.72f, 0.08f)),
    CRIMSON_VOID("Crimson", 0xFFFF2A55L, floatArrayOf(1.0f, 0.16f, 0.34f)),
    EMERALD_FLUX("Emerald", 0xFF00E676L, floatArrayOf(0.0f, 0.92f, 0.48f)),
    VIOLET_PLASMA("Violet", 0xFFC084FCL, floatArrayOf(0.75f, 0.52f, 1.0f));

    companion object {
        fun fromNameOrDefault(raw: String?): VfxHueId =
            entries.firstOrNull { it.name == raw } ?: FIGHTER_DEFAULT
    }
}

enum class StageMoodId(
    val displayLabel: String,
    val swatchHex: Long,
    val skyTint: FloatArray,
    val keyTint: FloatArray,
    val rimTint: FloatArray,
    val ambientScale: Float
) {
    DEFAULT(
        "Default",
        0xFF38BDF8L,
        floatArrayOf(1f, 1f, 1f),
        floatArrayOf(1f, 1f, 1f),
        floatArrayOf(1f, 1f, 1f),
        1f
    ),
    ECLIPSE(
        "Eclipse",
        0xFF6366F1L,
        floatArrayOf(0.55f, 0.48f, 0.95f),
        floatArrayOf(0.70f, 0.76f, 1.12f),
        floatArrayOf(0.82f, 0.45f, 1.18f),
        0.78f
    ),
    SOLAR_FLARE(
        "Solar Flare",
        0xFFFF9800L,
        floatArrayOf(1.22f, 0.78f, 0.50f),
        floatArrayOf(1.18f, 0.92f, 0.70f),
        floatArrayOf(1.25f, 0.62f, 0.25f),
        1.10f
    ),
    OVERDRIVE(
        "Overdrive",
        0xFFE879F9L,
        floatArrayOf(0.82f, 0.42f, 1.24f),
        floatArrayOf(0.88f, 1.12f, 1.18f),
        floatArrayOf(1.30f, 0.30f, 1.10f),
        1.05f
    );

    companion object {
        fun fromNameOrDefault(raw: String?): StageMoodId =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class UiAccentThemeId(
    val displayLabel: String,
    val primaryHex: Long,
    val primaryContainerHex: Long,
    val secondaryHex: Long,
    val secondaryContainerHex: Long,
    val tertiaryHex: Long
) {
    AETHER_CYAN(
        "Aether Cyan",
        primaryHex = 0xFF00E5FFL,
        primaryContainerHex = 0xFF006D82L,
        secondaryHex = 0xFFFF2A55L,
        secondaryContainerHex = 0xFF8C102BL,
        tertiaryHex = 0xFFFFB800L
    ),
    SOLAR_GOLD(
        "Solar Gold",
        primaryHex = 0xFFFFC107L,
        primaryContainerHex = 0xFF7A5900L,
        secondaryHex = 0xFFFF5252L,
        secondaryContainerHex = 0xFF7F1D1DL,
        tertiaryHex = 0xFF38BDF8L
    ),
    VIOLET_PLASMA(
        "Violet Plasma",
        primaryHex = 0xFFC084FCL,
        primaryContainerHex = 0xFF581C87L,
        secondaryHex = 0xFFFF4DA6L,
        secondaryContainerHex = 0xFF831843L,
        tertiaryHex = 0xFF38BDF8L
    ),
    EMERALD_GUARD(
        "Emerald Guard",
        primaryHex = 0xFF00E676L,
        primaryContainerHex = 0xFF065F46L,
        secondaryHex = 0xFFFF9100L,
        secondaryContainerHex = 0xFF7C2D12L,
        tertiaryHex = 0xFF60A5FAL
    ),
    CRIMSON_OVERDRIVE(
        "Crimson Pulse",
        primaryHex = 0xFFFF4D6DL,
        primaryContainerHex = 0xFF8C102BL,
        secondaryHex = 0xFFFFB800L,
        secondaryContainerHex = 0xFF713F12L,
        tertiaryHex = 0xFF38BDF8L
    );

    companion object {
        fun fromNameOrDefault(raw: String?): UiAccentThemeId =
            entries.firstOrNull { it.name == raw } ?: AETHER_CYAN
    }
}

enum class ColorblindPaletteId(
    val displayLabel: String,
    val p1BarHex: Long,
    val p2BarHex: Long,
    val meterHex: Long,
    val hitboxHex: Long,
    val hurtboxHex: Long,
    val startupHex: Long,
    val plusHex: Long,
    val minusHex: Long
) {
    STANDARD(
        "Standard",
        p1BarHex = 0xFF00E5FFL,
        p2BarHex = 0xFFFF2A55L,
        meterHex = 0xFFFFB800L,
        hitboxHex = 0xFFFF2A55L,
        hurtboxHex = 0xFF00E676L,
        startupHex = 0xFFFFB800L,
        plusHex = 0xFF00E676L,
        minusHex = 0xFFFF7A96L
    ),
    BLUE_AMBER(
        "Blue-Amber",
        p1BarHex = 0xFF38BDF8L,
        p2BarHex = 0xFFF59E0BL,
        meterHex = 0xFFE2E8F0L,
        hitboxHex = 0xFFF59E0BL,
        hurtboxHex = 0xFF38BDF8L,
        startupHex = 0xFFE2E8F0L,
        plusHex = 0xFF38BDF8L,
        minusHex = 0xFFFBBF24L
    ),
    TEAL_MAGENTA(
        "Teal-Magenta",
        p1BarHex = 0xFF2DD4BFL,
        p2BarHex = 0xFFE879F9L,
        meterHex = 0xFFFDE047L,
        hitboxHex = 0xFFE879F9L,
        hurtboxHex = 0xFF2DD4BFL,
        startupHex = 0xFFFDE047L,
        plusHex = 0xFF2DD4BFL,
        minusHex = 0xFFF0ABFCL
    ),
    HIGH_CONTRAST(
        "High Contrast",
        p1BarHex = 0xFFFFFFFFL,
        p2BarHex = 0xFFFFEA00L,
        meterHex = 0xFF00FFFFL,
        hitboxHex = 0xFFFFEA00L,
        hurtboxHex = 0xFF00FFFFL,
        startupHex = 0xFFFFFFFFL,
        plusHex = 0xFF00FFFFL,
        minusHex = 0xFFFFEA00L
    );

    companion object {
        fun fromNameOrDefault(raw: String?): ColorblindPaletteId =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class MatchModifier(val label: String, val shortLabel: String) {
    LOW_GRAVITY("Low Gravity", "LOW-G"),
    TURBO_SPEED("Turbo Speed", "TURBO"),
    HYPER_METER("Hyper Meter", "HYPER"),
    GLASS_CANNON("Glass Cannon", "GLASS");

    companion object {
        fun parseSet(raw: String?): Set<MatchModifier> =
            raw.orEmpty()
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()

        fun serializeSet(mods: Set<MatchModifier>): String =
            mods.map { it.name }.sorted().joinToString(",")
    }
}

data class CustomMatchRuleset(
    val roundsToWin: Int = 2,
    val roundTimerSec: Int = 99, // 0 = infinite
    val startingMeter: Float = 0f,
    val damageScale: Float = 1.0f,
    val modifiers: Set<MatchModifier> = emptySet()
) {
    val sanitized: CustomMatchRuleset
        get() = CustomMatchRuleset(
            roundsToWin = roundsToWin.coerceIn(1, 3),
            roundTimerSec = when (roundTimerSec) {
                0, 60, 99 -> roundTimerSec
                else -> if (roundTimerSec < 30) 0 else if (roundTimerSec < 80) 60 else 99
            },
            startingMeter = when {
                startingMeter >= 75f -> 100f
                startingMeter >= 25f -> 50f
                else -> 0f
            },
            damageScale = when {
                damageScale >= 1.25f -> 1.5f
                damageScale <= 0.875f -> 0.75f
                else -> 1.0f
            },
            modifiers = modifiers
        )

    val isStandard: Boolean
        get() = sanitized.let {
            it.roundsToWin == 2 &&
                it.roundTimerSec == 99 &&
                it.startingMeter == 0f &&
                it.damageScale == 1.0f &&
                it.modifiers.isEmpty()
        }

    fun encodeCompact(): String {
        val s = sanitized
        val mods = MatchModifier.serializeSet(s.modifiers)
        return "${s.roundsToWin}|${s.roundTimerSec}|${s.startingMeter.toInt()}|${s.damageScale}|$mods"
    }

    companion object {
        val STANDARD = CustomMatchRuleset()

        fun decodeCompact(raw: String?): CustomMatchRuleset {
            if (raw.isNullOrBlank()) return STANDARD
            val parts = raw.split('|')
            if (parts.size < 4) return STANDARD
            return CustomMatchRuleset(
                roundsToWin = parts[0].toIntOrNull() ?: 2,
                roundTimerSec = parts[1].toIntOrNull() ?: 99,
                startingMeter = parts[2].toFloatOrNull() ?: 0f,
                damageScale = parts[3].toFloatOrNull() ?: 1.0f,
                modifiers = if (parts.size >= 5) MatchModifier.parseSet(parts[4]) else emptySet()
            ).sanitized
        }
    }
}

enum class PlayerTitleId(val displayLabel: String) {
    CHALLENGER("Challenger"),
    RIFT_STRIKER("Rift Striker"),
    COMBO_ARCHITECT("Combo Architect"),
    SURVIVAL_SOVEREIGN("Survival Sovereign"),
    FRAME_WIZARD("Frame Wizard"),
    AETHER_VETERAN("Aether Veteran"),
    PARRY_PHANTOM("Parry Phantom"),
    SKY_BREAKER("Sky Breaker"),
    CRIMSON_EDGE("Crimson Edge"),
    IRON_VANGUARD("Iron Vanguard"),
    ARCADE_ACE("Arcade Ace"),
    CHRONO_DUELIST("Chrono Duelist");

    companion object {
        fun fromNameOrDefault(raw: String?): PlayerTitleId =
            entries.firstOrNull { it.name == raw } ?: CHALLENGER
    }
}

enum class PlayerBadgeId(val displayLabel: String) {
    BOLT("Bolt"),
    FLAME("Flame"),
    CROWN("Crown"),
    SHIELD("Shield"),
    STAR("Star"),
    DIAMOND("Diamond"),
    SWORD("Blade"),
    NOVA("Nova"),
    WING("Wing"),
    TARGET("Target");

    companion object {
        fun fromNameOrDefault(raw: String?): PlayerBadgeId =
            entries.firstOrNull { it.name == raw } ?: BOLT
    }
}

enum class CardBorderId(val displayLabel: String, val colorHex: Long) {
    CYAN("Cyan", 0xFF00E5FFL),
    GOLD("Gold", 0xFFFFB800L),
    CRIMSON("Crimson", 0xFFFF2A55L),
    VIOLET("Violet", 0xFFC084FCL),
    EMERALD("Emerald", 0xFF00E676L),
    CHROME("Chrome", 0xFFC6D0DEL);

    companion object {
        fun fromNameOrDefault(raw: String?): CardBorderId =
            entries.firstOrNull { it.name == raw } ?: CYAN
    }
}

enum class MusicMoodId(
    val displayLabel: String,
    val stepDivisor: Float, // samples = sampleRate / stepDivisor
    val bassDriveMult: Float,
    val leadBrightness: Float,
    val drumEnergy: Float
) {
    PULSE_HORIZON("Pulse Horizon", 4.0f, 1.0f, 1.0f, 1.0f),
    ECLIPSE_BASS("Eclipse Bass", 3.4f, 1.45f, 0.72f, 1.15f),
    ARCADE_HYPER("Arcade Hyper", 4.8f, 0.85f, 1.38f, 1.25f),
    ZEN_DOJO("Zen Dojo", 2.9f, 0.45f, 0.85f, 0.35f);

    companion object {
        fun fromNameOrDefault(raw: String?): MusicMoodId =
            entries.firstOrNull { it.name == raw } ?: PULSE_HORIZON
    }
}

enum class SfxPackId(
    val displayLabel: String,
    val pitchMult: Float,
    val noiseScale: Float,
    val hitDurMult: Float
) {
    CLASSIC("Classic", 1.0f, 1.0f, 1.0f),
    HEAVY_BASS("Heavy Bass", 0.76f, 1.18f, 1.22f),
    ARCADE_RETRO("Arcade Retro", 1.28f, 0.72f, 0.86f);

    companion object {
        fun fromNameOrDefault(raw: String?): SfxPackId =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

data class PlayerCustomization(
    val fighterSkins: Map<String, FighterSkinId> = emptyMap(),
    val vfxHue: VfxHueId = VfxHueId.FIGHTER_DEFAULT,
    val stageMood: StageMoodId = StageMoodId.DEFAULT,
    val uiAccentTheme: UiAccentThemeId = UiAccentThemeId.AETHER_CYAN,
    val colorblindPalette: ColorblindPaletteId = ColorblindPaletteId.STANDARD,
    val matchRuleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD,
    val playerCallsign: String = "Challenger",
    val titleId: PlayerTitleId = PlayerTitleId.CHALLENGER,
    val badgeId: PlayerBadgeId = PlayerBadgeId.BOLT,
    val cardBorderId: CardBorderId = CardBorderId.CYAN,
    val musicMood: MusicMoodId = MusicMoodId.PULSE_HORIZON,
    val sfxPack: SfxPackId = SfxPackId.CLASSIC,
    val announcerPitch: Float = 0.86f,
    val announcerSpeed: Float = 1.06f,
    val updatedAtMillis: Long = 0L
) {
    fun skinFor(fighterId: String): FighterSkinId = fighterSkins[fighterId] ?: FighterSkinId.ORIGINAL

    fun withFighterSkin(fighterId: String, skin: FighterSkinId, nowMillis: Long): PlayerCustomization {
        val nextMap = fighterSkins.toMutableMap().apply {
            if (skin == FighterSkinId.ORIGINAL) remove(fighterId) else put(fighterId, skin)
        }
        return copy(fighterSkins = nextMap, updatedAtMillis = nowMillis)
    }

    fun sanitized(): PlayerCustomization = copy(
        fighterSkins = fighterSkins.entries.take(20).associate { (k, v) -> k.take(40) to v },
        matchRuleset = matchRuleset.sanitized,
        playerCallsign = sanitizeDisplayName(playerCallsign),
        announcerPitch = announcerPitch.coerceIn(0.60f, 1.40f),
        announcerSpeed = announcerSpeed.coerceIn(0.75f, 1.35f),
        updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
    )

    companion object {
        fun serializeFighterSkins(skins: Map<String, FighterSkinId>): String =
            skins.entries
                .sortedBy { it.key }
                .filter { it.value != FighterSkinId.ORIGINAL }
                .joinToString(",") { "${it.key}:${it.value.name}" }

        fun parseFighterSkins(raw: String?): Map<String, FighterSkinId> {
            if (raw.isNullOrBlank()) return emptyMap()
            return buildMap {
                raw.split(',').forEach { entry ->
                    val sep = entry.indexOf(':')
                    if (sep > 0) {
                        val id = entry.substring(0, sep).trim()
                        val skin = FighterSkinId.fromNameOrDefault(entry.substring(sep + 1).trim())
                        if (id.isNotBlank() && skin != FighterSkinId.ORIGINAL) {
                            put(id, skin)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Timestamped last-updated-wins merge for player customization preferences so newly
 * chosen skins, themes, audio presets, and profile flair travel smoothly across devices.
 */
fun mergeCustomizations(
    local: PlayerCustomization,
    remote: PlayerCustomization
): PlayerCustomization {
    val l = local.sanitized()
    val r = remote.sanitized()
    return when {
        r.updatedAtMillis > l.updatedAtMillis -> r
        l.updatedAtMillis > r.updatedAtMillis -> l
        else -> l
    }
}

/** Automatically shifts P2 to a contrasting palette on mirror matches with identical skins. */
fun resolveMirrorP2Skin(
    p1Skin: FighterSkinId,
    p2Skin: FighterSkinId,
    isMirrorMatch: Boolean
): FighterSkinId {
    if (!isMirrorMatch || p1Skin != p2Skin) return p2Skin
    return when (p1Skin) {
        FighterSkinId.ORIGINAL -> FighterSkinId.EMBER
        FighterSkinId.EMBER -> FighterSkinId.ASTRAL
        FighterSkinId.ASTRAL -> FighterSkinId.OBSIDIAN
        FighterSkinId.OBSIDIAN -> FighterSkinId.ORIGINAL
    }
}

/**
 * Pure-JVM color tinting for fighter skins and global VFX hues.
 * Zero texture allocation — drives OpenGL ES 3.0 uniform colors directly.
 */
fun applySkinAndVfx(
    spec: FighterSpec,
    skinId: FighterSkinId,
    vfxHueId: VfxHueId
): FighterSpec {
    if (skinId == FighterSkinId.ORIGINAL && vfxHueId == VfxHueId.FIGHTER_DEFAULT) return spec

    val primary = spec.primaryOutfitRgb.copyOf()
    val trim = spec.secondaryTrimRgb.copyOf()
    val energy = vfxHueId.rgb?.copyOf() ?: spec.energyRgb.copyOf()
    var metalness = spec.metalness
    var roughness = spec.roughness
    var accentArgb = spec.accentColorArgb

    when (skinId) {
        FighterSkinId.ORIGINAL -> Unit
        FighterSkinId.ASTRAL -> {
            blendInto(primary, 0.28f, 0.34f, 0.88f, 0.68f)
            blendInto(trim, 0.68f, 0.84f, 1.0f, 0.72f)
            if (vfxHueId == VfxHueId.FIGHTER_DEFAULT) {
                blendInto(energy, 0.56f, 0.64f, 1.0f, 0.78f)
            }
            metalness = (metalness + 0.14f).coerceAtMost(0.95f)
            roughness = (roughness - 0.08f).coerceAtLeast(0.14f)
            accentArgb = 0xFF818CF8L
        }
        FighterSkinId.EMBER -> {
            blendInto(primary, 0.84f, 0.22f, 0.10f, 0.70f)
            blendInto(trim, 1.0f, 0.68f, 0.16f, 0.72f)
            if (vfxHueId == VfxHueId.FIGHTER_DEFAULT) {
                blendInto(energy, 1.0f, 0.44f, 0.12f, 0.78f)
            }
            roughness = (roughness - 0.04f).coerceAtLeast(0.18f)
            accentArgb = 0xFFFF6D00L
        }
        FighterSkinId.OBSIDIAN -> {
            blendInto(primary, 0.08f, 0.10f, 0.14f, 0.76f)
            blendInto(trim, 0.72f, 0.78f, 0.86f, 0.60f)
            if (vfxHueId == VfxHueId.FIGHTER_DEFAULT) {
                blendInto(energy, 0.25f, 0.90f, 1.0f, 0.45f)
            }
            metalness = (metalness + 0.22f).coerceAtMost(0.96f)
            roughness = (roughness - 0.12f).coerceAtLeast(0.12f)
            accentArgb = 0xFF94A3B8L
        }
    }

    if (vfxHueId != VfxHueId.FIGHTER_DEFAULT) {
        accentArgb = vfxHueId.swatchHex
    }

    return spec.copy(
        primaryOutfitRgb = primary,
        secondaryTrimRgb = trim,
        energyRgb = energy,
        metalness = metalness,
        roughness = roughness,
        accentColorArgb = accentArgb
    )
}

/** Pure-JVM atmospheric lighting tint for stage mood presets. */
fun applyStageMood(stage: StageSpec, mood: StageMoodId): StageSpec {
    if (mood == StageMoodId.DEFAULT) return stage
    return stage.copy(
        skyTopRgb = mulRgb(stage.skyTopRgb, mood.skyTint),
        skyBottomRgb = mulRgb(stage.skyBottomRgb, mood.skyTint),
        fogColorRgb = mulRgb(stage.fogColorRgb, mood.skyTint),
        keyLightRgb = mulRgb(stage.keyLightRgb, mood.keyTint),
        rimLightRgb = mulRgb(stage.rimLightRgb, mood.rimTint),
        ambientRgb = scaleRgb(stage.ambientRgb, mood.ambientScale)
    )
}

private fun blendInto(dst: FloatArray, r: Float, g: Float, b: Float, weight: Float) {
    val inv = 1f - weight
    dst[0] = (dst[0] * inv + r * weight).coerceIn(0f, 1f)
    dst[1] = (dst[1] * inv + g * weight).coerceIn(0f, 1f)
    dst[2] = (dst[2] * inv + b * weight).coerceIn(0f, 1f)
}

private fun mulRgb(src: FloatArray, tint: FloatArray): FloatArray = floatArrayOf(
    (src[0] * tint[0]).coerceIn(0f, 1.8f),
    (src[1] * tint[1]).coerceIn(0f, 1.8f),
    (src[2] * tint[2]).coerceIn(0f, 1.8f)
)

private fun scaleRgb(src: FloatArray, scale: Float): FloatArray = floatArrayOf(
    (src[0] * scale).coerceIn(0f, 1.5f),
    (src[1] * scale).coerceIn(0f, 1.5f),
    (src[2] * scale).coerceIn(0f, 1.5f)
)
