package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ColorblindPaletteId
import com.example.model.UiAccentThemeId

@Immutable
data class AetherCombatColors(
    val p1Bar: Color = AetherCyan,
    val p2Bar: Color = CrimsonStrike,
    val meter: Color = SolarGold,
    val hitbox: Color = CrimsonStrike,
    val hurtbox: Color = EmeraldGuard,
    val startup: Color = SolarGold,
    val advantagePlus: Color = EmeraldGuard,
    val advantageMinus: Color = CrimsonText
)

val LocalCombatColors = staticCompositionLocalOf { AetherCombatColors() }

fun combatColorsFor(palette: ColorblindPaletteId): AetherCombatColors = AetherCombatColors(
    p1Bar = Color(palette.p1BarHex),
    p2Bar = Color(palette.p2BarHex),
    meter = Color(palette.meterHex),
    hitbox = Color(palette.hitboxHex),
    hurtbox = Color(palette.hurtboxHex),
    startup = Color(palette.startupHex),
    advantagePlus = Color(palette.plusHex),
    advantageMinus = Color(palette.minusHex)
)

@Composable
fun AetherClashTheme(
    accentTheme: UiAccentThemeId = UiAccentThemeId.AETHER_CYAN,
    colorblindPalette: ColorblindPaletteId = ColorblindPaletteId.STANDARD,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = Color(accentTheme.primaryHex),
        onPrimary = ObsidianVoid,
        primaryContainer = Color(accentTheme.primaryContainerHex),
        onPrimaryContainer = TextPrimary,
        secondary = Color(accentTheme.secondaryHex),
        onSecondary = ObsidianVoid,
        secondaryContainer = Color(accentTheme.secondaryContainerHex),
        onSecondaryContainer = TextPrimary,
        tertiary = Color(accentTheme.tertiaryHex),
        onTertiary = ObsidianVoid,
        background = ObsidianVoid,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianElevated,
        onSurfaceVariant = TextSecondary,
        outline = ObsidianOutline,
        error = CrimsonStrike,
        onError = ObsidianVoid
    )
    val combatColors = combatColorsFor(colorblindPalette)
    CompositionLocalProvider(LocalCombatColors provides combatColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AetherTypography,
            shapes = AetherShapes,
            content = content
        )
    }
}
