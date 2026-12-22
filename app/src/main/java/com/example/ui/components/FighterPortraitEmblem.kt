package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.FighterSilhouette
import com.example.model.FighterSpec
import com.example.ui.theme.ChromeSteel
import com.example.ui.theme.SolarGold
import com.example.ui.theme.accentColor

@Composable
fun FighterPortraitEmblem(
    fighter: FighterSpec,
    modifier: Modifier = Modifier
) {
    val primary = Color(fighter.primaryOutfitRgb[0], fighter.primaryOutfitRgb[1], fighter.primaryOutfitRgb[2])
    val energy = Color(fighter.energyRgb[0], fighter.energyRgb[1], fighter.energyRgb[2])
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(energy.copy(alpha = 0.45f), primary.copy(alpha = 0.9f)),
                center = c,
                radius = w * 0.5f
            ),
            radius = w * 0.46f,
            center = c
        )
        drawCircle(
            color = fighter.accentColor,
            radius = w * 0.46f,
            center = c,
            style = Stroke(width = w * 0.08f)
        )
        when (fighter.silhouette) {
            FighterSilhouette.KARATE_GI -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.22f)
                    lineTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.78f)
                    lineTo(w * 0.66f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(p, color = energy)
            }
            FighterSilhouette.MUAY_THAI -> {
                drawLine(fighter.accentColor, Offset(w * 0.28f, h * 0.30f), Offset(w * 0.72f, h * 0.70f), strokeWidth = w * 0.10f)
                drawLine(energy, Offset(w * 0.72f, h * 0.30f), Offset(w * 0.28f, h * 0.70f), strokeWidth = w * 0.10f)
            }
            FighterSilhouette.ARMORED_WRESTLER -> {
                drawRect(fighter.accentColor, topLeft = Offset(w * 0.26f, h * 0.28f), size = Size(w * 0.48f, h * 0.44f), style = Stroke(w * 0.10f))
                drawCircle(energy, radius = w * 0.12f, center = c)
            }
            FighterSilhouette.CYBER_NINJA -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.80f)
                    lineTo(w * 0.38f, h * 0.50f)
                    close()
                }
                drawPath(p, color = energy)
            }
            FighterSilhouette.BARE_BOXER -> {
                drawRoundRect(fighter.accentColor, topLeft = Offset(w * 0.28f, h * 0.30f), size = Size(w * 0.44f, h * 0.40f))
            }
            FighterSilhouette.TAEKWONDO_DOBOK -> {
                drawArc(energy, startAngle = -35f, sweepAngle = 210f, useCenter = false, style = Stroke(w * 0.11f))
            }
            FighterSilhouette.TRIBAL_MMA -> {
                drawLine(energy, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.46f, h * 0.26f), strokeWidth = w * 0.08f)
                drawLine(energy, Offset(w * 0.44f, h * 0.72f), Offset(w * 0.60f, h * 0.26f), strokeWidth = w * 0.08f)
                drawLine(energy, Offset(w * 0.58f, h * 0.72f), Offset(w * 0.74f, h * 0.30f), strokeWidth = w * 0.08f)
            }
            FighterSilhouette.MECH_BRAWLER -> {
                drawRect(energy, topLeft = Offset(w * 0.22f, h * 0.42f), size = Size(w * 0.56f, h * 0.16f))
            }
            FighterSilhouette.BLADE_ANDROID -> {
                drawLine(energy, Offset(w * 0.26f, h * 0.72f), Offset(w * 0.76f, h * 0.22f), strokeWidth = w * 0.11f)
                drawLine(Color.White, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.74f, h * 0.24f), strokeWidth = w * 0.04f)
                drawCircle(SolarGold, radius = w * 0.09f, center = Offset(w * 0.32f, h * 0.66f))
            }
            FighterSilhouette.WAR_MACHINE -> {
                drawRect(energy, topLeft = Offset(w * 0.20f, h * 0.43f), size = Size(w * 0.60f, h * 0.14f))
                drawLine(ChromeSteel, Offset(w * 0.24f, h * 0.28f), Offset(w * 0.24f, h * 0.72f), strokeWidth = w * 0.07f)
                drawLine(ChromeSteel, Offset(w * 0.76f, h * 0.28f), Offset(w * 0.76f, h * 0.72f), strokeWidth = w * 0.07f)
            }
        }
    }
}
