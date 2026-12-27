package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OnboardingTutorialCatalog
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.EmeraldGuard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary

@Composable
fun OnboardingTutorialModal(
    alreadyCompleted: Boolean,
    onLaunchTraining: () -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val steps = OnboardingTutorialCatalog.steps
    var currentIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentIndex.coerceIn(0, steps.lastIndex)]
    val isLast = currentIndex >= steps.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .clickable(onClick = onDismiss)
            .testTag("onboarding_tutorial_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, AetherCyan.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 520.dp)
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "Beginner Tutorial",
                            tint = AetherCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "COMBAT BOOTCAMP",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = Color.White
                            )
                            Text(
                                text = if (alreadyCompleted) "REVIEW COMPLETED • 5 CORE LESSONS" else "INTERACTIVE BEGINNER GUIDE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (alreadyCompleted) EmeraldGuard else AetherCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tutorial_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close tutorial", tint = Color.White)
                    }
                }

                // Step progress indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        idx < currentIndex -> EmeraldGuard
                                        idx == currentIndex -> AetherCyan
                                        else -> ObsidianOutline
                                    }
                                )
                        )
                    }
                }

                // Current lesson card
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.86f),
                    border = BorderStroke(0.5.dp, AetherCyan.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = SolarGold.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, SolarGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = step.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = SolarGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                        Text(
                            text = step.objective,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.72f),
                            border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = step.controlsHint,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AetherCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Text(
                            text = "TIP: ${step.practiceTip}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGuard
                        )
                    }
                }

                // Navigation controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (currentIndex > 0) currentIndex-- },
                        enabled = currentIndex > 0,
                        border = BorderStroke(0.5.dp, ObsidianOutline.copy(alpha = 0.75f)),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tutorial_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BACK", style = MaterialTheme.typography.labelLarge)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isLast) {
                            OutlinedButton(
                                onClick = {
                                    onComplete()
                                    onLaunchTraining()
                                },
                                border = BorderStroke(0.5.dp, EmeraldGuard.copy(alpha = 0.6f)),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tutorial_drill_button")
                            ) {
                                Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = EmeraldGuard, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("LAB", style = MaterialTheme.typography.labelLarge, color = EmeraldGuard)
                            }
                            Button(
                                onClick = {
                                    onComplete()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGuard, contentColor = ObsidianVoid),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tutorial_finish_button")
                            ) {
                                Text("DONE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                            }
                        } else {
                            Button(
                                onClick = { currentIndex++ },
                                colors = ButtonDefaults.buttonColors(containerColor = AetherCyan, contentColor = ObsidianVoid),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tutorial_next_button")
                            ) {
                                Text("NEXT", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
