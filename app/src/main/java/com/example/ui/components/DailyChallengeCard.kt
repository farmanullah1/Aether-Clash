package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyChallengeCatalog
import com.example.model.DailyChallengeProgress
import com.example.model.DailyChallengeSpec
import com.example.model.FighterCatalog
import com.example.ui.theme.AetherDimens
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SolarGold

@Composable
fun DailyChallengeCard(
    spec: DailyChallengeSpec,
    progress: DailyChallengeProgress,
    countdownText: String,
    onRunComboTrial: () -> Unit,
    onRunSurvivalWave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val fighter = remember(spec.fighterId) { FighterCatalog.byId(spec.fighterId) }
    val comboDone = progress.isComboClearedFor(spec.dateKey)
    val survivalDone = progress.isSurvivalClearedFor(spec.dateKey)
    val allDone = comboDone && survivalDone
    val borderAccent = if (allDone) SolarGold else tokens.accentPrimary.copy(alpha = 0.65f)

    Surface(
        color = tokens.surface.copy(alpha = 0.94f),
        border = BorderStroke(AetherDimens.StrokeThin, borderAccent),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_challenge_card")
    ) {
        Column(
            modifier = Modifier.padding(AetherDimens.CardPaddingCompact),
            verticalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space6),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (allDone) Icons.Filled.CheckCircle else Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (allDone) SolarGold else tokens.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.menu_daily_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (allDone) SolarGold else tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (progress.currentStreak > 0) {
                    Surface(
                        color = SolarGold.copy(alpha = 0.16f),
                        border = BorderStroke(AetherDimens.StrokeThin, SolarGold.copy(alpha = 0.6f)),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = stringResource(R.string.menu_daily_streak, progress.currentStreak),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SolarGold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fighter.name.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = tokens.textSecondary.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.menu_daily_reset, countdownText),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AetherDimens.Space8)
            ) {
                DailyTaskButton(
                    title = stringResource(R.string.menu_daily_combo_task, spec.comboTrialTitle),
                    actionLabel = if (comboDone) stringResource(R.string.menu_daily_done) else stringResource(R.string.menu_daily_play_combo),
                    completed = comboDone,
                    accent = tokens.accentPrimary,
                    tag = "daily_combo_button",
                    onClick = onRunComboTrial,
                    modifier = Modifier.weight(1f)
                )
                DailyTaskButton(
                    title = stringResource(
                        R.string.menu_daily_survival_task,
                        spec.targetSurvivalWave,
                        spec.modifier.label
                    ),
                    actionLabel = if (survivalDone) stringResource(R.string.menu_daily_done) else stringResource(R.string.menu_daily_play_survival),
                    completed = survivalDone,
                    accent = SolarGold,
                    tag = "daily_survival_button",
                    onClick = onRunSurvivalWave,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DailyTaskButton(
    title: String,
    actionLabel: String,
    completed: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val activeColor = if (completed) EmeraldGuard else accent
    Surface(
        color = if (completed) EmeraldGuard.copy(alpha = 0.14f) else tokens.elevated,
        border = BorderStroke(AetherDimens.StrokeThin, activeColor.copy(alpha = if (completed) 0.7f else 0.45f)),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .defaultMinSize(minHeight = AetherDimens.MinTouchTarget)
            .minimumInteractiveComponentSize()
            .menuFocusableCard(accent = activeColor, shape = MaterialTheme.shapes.small)
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = activeColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = activeColor,
                    maxLines = 1
                )
            }
        }
    }
}

fun rememberDailyChallengeCountdown(nowMillis: Long = System.currentTimeMillis()): String =
    DailyChallengeCatalog.formatCountdown(DailyChallengeCatalog.millisUntilNextUtcReset(nowMillis))
