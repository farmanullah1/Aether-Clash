package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.DojoBootcampCatalog
import com.example.model.DojoLessonSpec
import com.example.model.FighterGearCatalog
import com.example.model.FighterGearMod
import com.example.model.NextBestGoal
import com.example.model.NextGoalKind
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold
import com.example.ui.theme.VioletPlasma

@Composable
fun NextBestGoalCard(
    goal: NextBestGoal,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (goal.kind) {
        NextGoalKind.CONTINUE_RUN -> SolarGold
        NextGoalKind.CLAIM_QUESTS -> EmeraldGuard
        NextGoalKind.DAILY_BOUNTY -> SolarGold
        NextGoalKind.DOJO_LESSON -> AetherCyan
        NextGoalKind.CHALLENGE_GHOST -> VioletPlasma
        NextGoalKind.TOWER_PUSH -> CrimsonStrike
    }
    val icon = when (goal.kind) {
        NextGoalKind.CONTINUE_RUN -> Icons.Filled.PlayArrow
        NextGoalKind.CLAIM_QUESTS -> Icons.Filled.Star
        NextGoalKind.DAILY_BOUNTY -> Icons.Filled.EmojiEvents
        NextGoalKind.DOJO_LESSON -> Icons.Filled.School
        NextGoalKind.CHALLENGE_GHOST -> Icons.Filled.Bolt
        NextGoalKind.TOWER_PUSH -> Icons.Filled.Shield
    }

    val tokens = LocalThemeTokens.current
    Surface(
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.94f else 0.84f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .menuFocusableCard(accent = accent, shape = RoundedCornerShape(12.dp))
            .testTag("menu_next_best_goal_card")
            .clickable(onClick = onAction)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = goal.badge,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        ),
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = goal.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Surface(
                color = accent.copy(alpha = 0.20f),
                border = BorderStroke(0.5.dp, accent.copy(alpha = 0.72f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "${goal.ctaLabel} →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun FighterGearPickerRow(
    selectedModId: String,
    onSelectMod: (FighterGearMod) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val activeMod = FighterGearCatalog.byId(selectedModId)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GEAR MOD",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = AetherCyan
            )
            Text(
                text = "${activeMod.name} • ${activeMod.roleLabel}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = SolarGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FighterGearCatalog.mods.forEach { mod ->
                val selected = mod.id == activeMod.id
                val chipAccent = when (mod.shortBadge) {
                    "ATK" -> CrimsonStrike
                    "DEF" -> EmeraldGuard
                    "MTR" -> VioletPlasma
                    "SPD" -> AetherCyan
                    "PRY" -> SolarGold
                    else -> AetherCyan
                }
                Surface(
                    color = if (selected) chipAccent.copy(alpha = 0.22f) else tokens.elevated.copy(alpha = if (tokens.isLight) 0.90f else 0.72f),
                    border = BorderStroke(
                        width = if (selected) 1.dp else 0.5.dp,
                        color = if (selected) chipAccent else tokens.outline.copy(alpha = 0.52f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .testTag("cs_gear_mod_${mod.id}")
                        .clickable { onSelectMod(mod) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mod.shortBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (selected) chipAccent else tokens.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = mod.name.split(" ").first(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = if (selected) tokens.textPrimary else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Text(
            text = activeMod.description,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DojoBootcampDialog(
    onSelectLesson: (DojoLessonSpec) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        val tokens = LocalThemeTokens.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.background.copy(alpha = if (tokens.isLight) 0.62f else 0.80f))
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = tokens.surface,
                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.52f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("dojo_bootcamp_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = "Dojo Bootcamp",
                                tint = AetherCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "DOJO BOOTCAMP",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "5 interactive drills launching straight into Training Lab",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dojo_dialog_close")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Dojo Bootcamp",
                                tint = tokens.textSecondary
                            )
                        }
                    }

                    DojoBootcampCatalog.lessons.forEach { lesson ->
                        val badgeColor = when (lesson.difficultyLabel) {
                            "BASICS" -> EmeraldGuard
                            "DEFENSE" -> AetherCyan
                            "JUGGLE" -> SolarGold
                            "ADVANCED" -> VioletPlasma
                            else -> CrimsonStrike
                        }
                        Surface(
                            color = tokens.elevated.copy(alpha = if (tokens.isLight) 0.92f else 0.78f),
                            border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.48f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                                .testTag("dojo_lesson_${lesson.id}")
                                .clickable { onSelectLesson(lesson) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = badgeColor.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = lesson.difficultyLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black
                                                ),
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = lesson.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = lesson.objective,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = lesson.inputHint,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = AetherCyan,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "+${lesson.rewardXp} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = SolarGold
                                    )
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.20f),
                                        border = BorderStroke(0.5.dp, badgeColor),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "DRILL →",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
