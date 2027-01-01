package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.LocalThemeTokens

@Composable
fun ResetProgressDialog(
    onDismiss: () -> Unit,
    onConfirm: (clearRecords: Boolean, clearArcadeAndSurvival: Boolean, clearTrials: Boolean) -> Unit
) {
    val tokens = LocalThemeTokens.current
    var clearRecords by remember { mutableStateOf(false) }
    var clearArcadeAndSurvival by remember { mutableStateOf(false) }
    var clearTrials by remember { mutableStateOf(false) }
    val anySelected = clearRecords || clearArcadeAndSurvival || clearTrials

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.testTag("reset_progress_dialog"),
        title = {
            Text(
                text = stringResource(R.string.settings_reset_progress_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_reset_progress_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                ResetOptionRow(
                    title = stringResource(R.string.settings_reset_records_label),
                    description = stringResource(R.string.settings_reset_records_desc),
                    checked = clearRecords,
                    onToggle = { clearRecords = !clearRecords },
                    testTag = "reset_option_records"
                )
                ResetOptionRow(
                    title = stringResource(R.string.settings_reset_arcade_label),
                    description = stringResource(R.string.settings_reset_arcade_desc),
                    checked = clearArcadeAndSurvival,
                    onToggle = { clearArcadeAndSurvival = !clearArcadeAndSurvival },
                    testTag = "reset_option_arcade_survival"
                )
                ResetOptionRow(
                    title = stringResource(R.string.settings_reset_trials_label),
                    description = stringResource(R.string.settings_reset_trials_desc),
                    checked = clearTrials,
                    onToggle = { clearTrials = !clearTrials },
                    testTag = "reset_option_trials"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("reset_progress_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_reset_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(clearRecords, clearArcadeAndSurvival, clearTrials) },
                enabled = anySelected,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonStrike,
                    contentColor = Color.White,
                    disabledContainerColor = tokens.elevated,
                    disabledContentColor = tokens.textSecondary
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("reset_progress_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_reset_confirm),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@Composable
private fun ResetOptionRow(
    title: String,
    description: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val tokens = LocalThemeTokens.current
    Surface(
        color = if (checked) CrimsonStrike.copy(alpha = 0.14f) else tokens.elevated,
        border = BorderStroke(1.dp, if (checked) CrimsonStrike else tokens.outline),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = CrimsonStrike,
                    uncheckedColor = tokens.textSecondary,
                    checkmarkColor = Color.White
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }
    }
}
