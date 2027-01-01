package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.BundledArtCatalog
import com.example.model.FighterSkinId
import com.example.model.FighterSpec
import com.example.model.PlayerCustomization
import com.example.model.StageMoodId
import com.example.model.VfxHueId
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import com.example.model.BackdropGradientStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.LocalUiCustomization
import com.example.ui.theme.TextSecondary

enum class CustomizeTab(val icon: ImageVector) {
    FIGHTERS(Icons.Filled.Style),
    THEME(Icons.Filled.Palette),
    PROFILE(Icons.Filled.Person),
    AUDIO(Icons.Filled.GraphicEq),
    RULES(Icons.Filled.Tune)
}

@Composable
fun CustomizeStudioScreen(
    customization: PlayerCustomization,
    previewFighter: FighterSpec,
    onSelectPreviewFighter: (FighterSpec) -> Unit,
    onUpdate: ((PlayerCustomization) -> PlayerCustomization) -> Unit,
    onPreviewSfx: () -> Unit,
    onPreviewVoice: () -> Unit,
    onOpenCloudHub: () -> Unit,
    peakMasteryLevel: Int = 1,
    enforceMasteryLocks: Boolean = false,
    onToggleEnforceMasteryLocks: (Boolean) -> Unit = {},
    loadoutPresets: List<com.example.model.FighterLoadoutPreset> = emptyList(),
    onSaveLoadoutPreset: (String) -> Unit = {},
    onApplyLoadoutPreset: (com.example.model.FighterLoadoutPreset) -> Unit = {},
    onDeleteLoadoutPreset: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var activeTab by remember { mutableStateOf(CustomizeTab.FIGHTERS) }

    val armoryBannerRes = remember { BundledArtCatalog.customizeArmoryBannerRes() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(armoryBannerRes) else null
    val tokens = LocalThemeTokens.current
    val globalBackdrop = LocalUiCustomization.current.backdropFor(com.example.model.BackdropScreenId.CUSTOMIZE_STUDIO)
    val bgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        Modifier.fillMaxSize().blur(globalBackdrop.blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }
    val veilAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && globalBackdrop.blurDp > 0.5f) {
        (globalBackdrop.dimAlpha + (globalBackdrop.blurDp / 20f) * 0.14f).coerceIn(0.20f, 0.98f)
    } else {
        globalBackdrop.dimAlpha
    }

    Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
        AsyncImage(
            model = armoryBannerRes,
            contentDescription = "Fighter customization armory backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = bgModifier
        )
        val veilBrush = when (globalBackdrop.gradientStyle) {
            BackdropGradientStyle.VERTICAL_FADE -> Brush.verticalGradient(
                0.0f to tokens.background.copy(alpha = (veilAlpha * 0.72f).coerceIn(0.16f, 0.98f)),
                0.5f to tokens.background.copy(alpha = veilAlpha.coerceIn(0.24f, 0.98f)),
                1.0f to tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.36f, 0.99f))
            )
            BackdropGradientStyle.DIAGONAL_GLOW -> Brush.linearGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = if (tokens.isLight) 0.18f else 0.15f),
                    tokens.background.copy(alpha = veilAlpha),
                    tokens.background.copy(alpha = (veilAlpha + 0.12f).coerceIn(0.36f, 0.99f))
                ),
                start = Offset(0f, 0f),
                end = Offset(1400f, 1200f)
            )
            BackdropGradientStyle.RADIAL_SPOTLIGHT -> Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.08f),
                    tokens.background.copy(alpha = (veilAlpha * 0.80f).coerceIn(0.20f, 0.98f)),
                    tokens.background.copy(alpha = (veilAlpha + 0.14f).coerceIn(0.45f, 0.99f))
                ),
                radius = 1100f
            )
            BackdropGradientStyle.SOLID_MINIMAL -> Brush.horizontalGradient(
                listOf(
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f)),
                    tokens.background.copy(alpha = veilAlpha.coerceIn(0.35f, 0.99f))
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWide = maxWidth >= 700.dp

        val panelContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AetherDimens.Space16, vertical = AetherDimens.Space10)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("customize_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back_cd),
                            tint = tokens.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.customize_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.customize_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Surface(
                        onClick = {
                            val currentSkin = customization.skinFor(previewFighter.id)
                            val nextSkin = FighterSkinId.entries.filter { it != currentSkin }.random()
                            val nextHue = VfxHueId.entries.filter { it != customization.vfxHue }.random()
                            val nextMood = StageMoodId.entries.filter { it != customization.stageMood }.random()
                            val now = System.currentTimeMillis()
                            onUpdate {
                                it.withFighterSkin(previewFighter.id, nextSkin, now)
                                    .copy(vfxHue = nextHue, stageMood = nextMood, updatedAtMillis = now)
                            }
                        },
                        color = tokens.surface.copy(alpha = 0.90f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("customize_randomize_style_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = "Randomize fighter look",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SHUFFLE",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(AetherDimens.Space10))

                if (!isWide) {
                    Surface(
                        color = tokens.surface.copy(alpha = 0.90f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customize_compact_look_summary")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = previewFighter.name.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${customization.skinFor(previewFighter.id).displayLabel} • ${customization.vfxHue.displayLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(AetherDimens.Space8))
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(CustomizeTab.entries) { tab ->
                        val selected = tab == activeTab
                        val label = when (tab) {
                            CustomizeTab.FIGHTERS -> stringResource(R.string.customize_tab_fighters)
                            CustomizeTab.THEME -> stringResource(R.string.customize_tab_theme)
                            CustomizeTab.PROFILE -> stringResource(R.string.customize_tab_profile)
                            CustomizeTab.AUDIO -> stringResource(R.string.customize_tab_audio)
                            CustomizeTab.RULES -> stringResource(R.string.customize_tab_rules)
                        }
                        Surface(
                            onClick = { activeTab = tab },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("customize_tab_${tab.name.lowercase()}"),
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) MaterialTheme.colorScheme.primary else tokens.surface.copy(alpha = 0.90f),
                            border = BorderStroke(0.5.dp, if (selected) MaterialTheme.colorScheme.primary else tokens.outline.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(AetherDimens.Space16))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = AetherDimens.Space20)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "customizeTabTransition"
                    ) { tab ->
                        when (tab) {
                            CustomizeTab.FIGHTERS -> CustomizeFightersTab(
                                customization = customization,
                                previewFighter = previewFighter,
                                onSelectPreviewFighter = onSelectPreviewFighter,
                                onUpdate = onUpdate
                            )
                            CustomizeTab.THEME -> CustomizeThemeTab(
                                customization = customization,
                                onUpdate = onUpdate
                            )
                            CustomizeTab.PROFILE -> CustomizeProfileTab(
                                customization = customization,
                                onUpdate = onUpdate,
                                onOpenCloudHub = onOpenCloudHub,
                                peakMasteryLevel = peakMasteryLevel,
                                enforceMasteryLocks = enforceMasteryLocks,
                                onToggleEnforceMasteryLocks = onToggleEnforceMasteryLocks,
                                loadoutPresets = loadoutPresets,
                                onSaveLoadoutPreset = onSaveLoadoutPreset,
                                onApplyLoadoutPreset = onApplyLoadoutPreset,
                                onDeleteLoadoutPreset = onDeleteLoadoutPreset
                            )
                            CustomizeTab.AUDIO -> CustomizeAudioTab(
                                customization = customization,
                                onUpdate = onUpdate,
                                onPreviewSfx = onPreviewSfx,
                                onPreviewVoice = onPreviewVoice
                            )
                            CustomizeTab.RULES -> CustomizeRulesTab(
                                customization = customization,
                                onUpdate = onUpdate
                            )
                        }
                    }
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left side reveals live 3D fighter turntable + skin/VFX/mood tint preview
                Box(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .padding(AetherDimens.Space16),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Surface(
                        color = tokens.surface.copy(alpha = 0.80f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = previewFighter.name.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "${customization.skinFor(previewFighter.id).displayLabel} • ${customization.vfxHue.displayLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Surface(
                    color = tokens.surface.copy(alpha = 0.90f),
                    border = BorderStroke(0.5.dp, tokens.outline.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .weight(0.64f)
                        .fillMaxHeight()
                ) {
                    panelContent()
                }
            }
        } else {
            Surface(
                color = tokens.background.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxSize()
            ) {
                panelContent()
            }
        }
        }
    }
}
