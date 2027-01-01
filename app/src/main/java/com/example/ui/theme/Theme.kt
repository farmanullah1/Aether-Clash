package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ColorblindPaletteId
import com.example.model.UiAccentThemeId
import com.example.model.UiCustomizationConfig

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

@Immutable
data class AetherThemeTokens(
    val isLight: Boolean = false,
    val background: Color = ObsidianVoid,
    val surface: Color = ObsidianSurface,
    val elevated: Color = ObsidianElevated,
    val outline: Color = ObsidianOutline,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val accentPrimary: Color = AetherCyan,
    val accentSecondary: Color = CrimsonStrike,
    val accentTertiary: Color = SolarGold,
    val borderGlowEnabled: Boolean = true,
    val paddingScale: Float = 1.0f,
    val spacingScale: Float = 1.0f,
    val motionScale: Float = 1.0f
)

val LocalCombatColors = staticCompositionLocalOf { AetherCombatColors() }
val LocalUiCustomization = staticCompositionLocalOf { UiCustomizationConfig() }
val LocalThemeTokens = staticCompositionLocalOf { AetherThemeTokens() }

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
    uiConfig: UiCustomizationConfig = UiCustomizationConfig(),
    content: @Composable () -> Unit
) {
    val safeConfig = uiConfig.sanitized()
    val surfaceTheme = safeConfig.surfaceTheme
    val customAccentArgb = UiCustomizationConfig.parseHexColorArgb(safeConfig.customAccentHex)
    val primaryArgb = customAccentArgb ?: accentTheme.primaryHex
    val primaryContainerArgb = if (customAccentArgb != null) {
        UiCustomizationConfig.deriveContainerArgb(customAccentArgb, surfaceTheme.isLight)
    } else {
        accentTheme.primaryContainerHex
    }
    val onPrimaryColor = Color(UiCustomizationConfig.readableOnAccentArgb(primaryArgb))
    val bg = Color(surfaceTheme.backgroundHex)
    val surf = Color(surfaceTheme.surfaceHex)
    val elev = Color(surfaceTheme.elevatedHex)
    val out = Color(surfaceTheme.outlineHex)
    val textP = Color(surfaceTheme.textPrimaryHex)
    val textS = Color(surfaceTheme.textSecondaryHex)
    val primaryColor = Color(primaryArgb)
    val secondaryColor = Color(accentTheme.secondaryHex)
    val tertiaryColor = Color(accentTheme.tertiaryHex)

    val scheme = if (surfaceTheme.isLight) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = Color(primaryContainerArgb),
            onPrimaryContainer = textP,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = Color(UiCustomizationConfig.deriveContainerArgb(accentTheme.secondaryHex, true)),
            onSecondaryContainer = textP,
            tertiary = tertiaryColor,
            onTertiary = Color(UiCustomizationConfig.readableOnAccentArgb(accentTheme.tertiaryHex)),
            background = bg,
            onBackground = textP,
            surface = surf,
            onSurface = textP,
            surfaceVariant = elev,
            onSurfaceVariant = textS,
            outline = out,
            error = CrimsonStrike,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = Color(primaryContainerArgb),
            onPrimaryContainer = textP,
            secondary = secondaryColor,
            onSecondary = bg,
            secondaryContainer = Color(accentTheme.secondaryContainerHex),
            onSecondaryContainer = textP,
            tertiary = tertiaryColor,
            onTertiary = bg,
            background = bg,
            onBackground = textP,
            surface = surf,
            onSurface = textP,
            surfaceVariant = elev,
            onSurfaceVariant = textS,
            outline = out,
            error = CrimsonStrike,
            onError = bg
        )
    }

    val tokens = AetherThemeTokens(
        isLight = surfaceTheme.isLight,
        background = bg,
        surface = surf,
        elevated = elev,
        outline = out,
        textPrimary = textP,
        textSecondary = textS,
        accentPrimary = primaryColor,
        accentSecondary = secondaryColor,
        accentTertiary = tertiaryColor,
        borderGlowEnabled = safeConfig.borderGlowEnabled,
        paddingScale = safeConfig.densityMode.paddingScale,
        spacingScale = safeConfig.densityMode.spacingScale,
        motionScale = safeConfig.motionSpeed.durationScale
    )

    val combatColors = combatColorsFor(colorblindPalette)
    val typography = typographyFor(safeConfig.fontStyle, safeConfig.fontScale)
    val shapes = shapesFor(safeConfig.cardShapeStyle, safeConfig.cornerScale)

    CompositionLocalProvider(
        LocalCombatColors provides combatColors,
        LocalUiCustomization provides safeConfig,
        LocalThemeTokens provides tokens
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
