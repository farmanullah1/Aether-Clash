package com.example.ai

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.ChallengeTowerCatalog
import com.example.model.FighterCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a shareable 1080x600 Career Stats & Tower Progress recap card PNG
 * into cacheDir/shared_art and shares it via the existing zero-permission FileProvider.
 */
object CareerCardShareHelper {

    suspend fun renderCareerCard(
        callsign: String,
        winRatePercent: Int,
        totalWins: Int,
        totalLosses: Int,
        bestCombo: Int,
        towerStars: Int,
        tournamentCrowns: Int,
        totalMasteryXp: Int,
        peakMasteryLevel: Int,
        codexUnlockedCount: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 600
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.rgb(9, 12, 22),
                    Color.rgb(16, 24, 42),
                    Color.rgb(11, 14, 26)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Outer neon frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.rgb(0, 229, 255)
        }
        c.drawRoundRect(RectF(24f, 24f, w - 24f, h - 24f), 28f, 28f, borderPaint)

        // Top accent bar
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                48f, 0f, w - 48f, 0f,
                Color.rgb(0, 229, 255),
                Color.rgb(255, 209, 102),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(RectF(56f, 52f, w - 56f, 60f), 4f, 4f, accentBar)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        c.drawText("AETHER CLASH // CAREER CARD", 64f, 102f, titlePaint)

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(callsign.uppercase().take(18), 64f, 168f, namePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 209, 102)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(
            "PEAK MASTERY LV $peakMasteryLevel  •  $totalMasteryXp TOTAL XP",
            64f,
            208f,
            subPaint
        )

        // Stat grid (2 rows x 3 cols)
        val tiles = listOf(
            Triple("WIN RATE", "$winRatePercent%", "$totalWins W • $totalLosses L"),
            Triple("TOWER STARS", "$towerStars / ${ChallengeTowerCatalog.TOTAL_MAX_STARS}", "20 FLOORS"),
            Triple("CROWNS", "$tournamentCrowns", "TOURNAMENTS"),
            Triple("BEST COMBO", "$bestCombo", "MAX HITS"),
            Triple("STORY CODEX", "$codexUnlockedCount / ${FighterCatalog.fighters.size}", "ENDINGS"),
            Triple("RANK TIER", if (towerStars >= 45) "LEGEND" else if (towerStars >= 20) "VETERAN" else "CONTENDER", "SEASON CARD")
        )
        val tileColors = listOf(
            Color.rgb(52, 211, 153),
            Color.rgb(255, 209, 102),
            Color.rgb(168, 85, 247),
            Color.rgb(0, 229, 255),
            Color.rgb(244, 63, 94),
            Color.rgb(0, 229, 255)
        )

        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 20, 28, 46)
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 174, 196)
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 136, 160)
            textSize = 16f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        val startX = 64f
        val startY = 246f
        val tileW = 304f
        val tileH = 128f
        val gap = 20f

        tiles.forEachIndexed { idx, (label, value, foot) ->
            val col = idx % 3
            val row = idx / 3
            val left = startX + col * (tileW + gap)
            val top = startY + row * (tileH + gap)
            val rect = RectF(left, top, left + tileW, top + tileH)
            c.drawRoundRect(rect, 16f, 16f, cardFill)
            cardStroke.color = tileColors[idx]
            c.drawRoundRect(rect, 16f, 16f, cardStroke)
            c.drawText(label, left + 20f, top + 34f, labelPaint)
            valuePaint.color = tileColors[idx]
            c.drawText(value, left + 20f, top + 82f, valuePaint)
            c.drawText(foot, left + 20f, top + 110f, footPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(112, 128, 152)
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        c.drawText("PLAY AETHER CLASH • 3D ARENA FIGHTER", 64f, h - 48f, footerPaint)

        bmp
    }

    suspend fun shareCareerCard(
        context: Context,
        callsign: String,
        winRatePercent: Int,
        totalWins: Int,
        totalLosses: Int,
        bestCombo: Int,
        towerStars: Int,
        tournamentCrowns: Int,
        totalMasteryXp: Int,
        peakMasteryLevel: Int,
        codexUnlockedCount: Int
    ): Boolean {
        val bitmap = renderCareerCard(
            callsign = callsign,
            winRatePercent = winRatePercent,
            totalWins = totalWins,
            totalLosses = totalLosses,
            bestCombo = bestCombo,
            towerStars = towerStars,
            tournamentCrowns = tournamentCrowns,
            totalMasteryXp = totalMasteryXp,
            peakMasteryLevel = peakMasteryLevel,
            codexUnlockedCount = codexUnlockedCount
        )
        val uri: Uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared_art").apply { mkdirs() }
            val outFile = File(dir, "aether_career_card.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            FileProvider.getUriForFile(context, artShareAuthority(context), outFile)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "$callsign's Aether Clash Career Card • $towerStars/${ChallengeTowerCatalog.TOTAL_MAX_STARS}★ Tower • Lv $peakMasteryLevel Mastery"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Career Card")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return true
    }
}
