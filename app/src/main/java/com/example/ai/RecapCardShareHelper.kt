package com.example.ai

import android.app.Activity
import android.content.ClipData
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
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.FighterCatalog
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val RECAP_TAG = "RecapCardShareHelper"
private const val RECAP_WIDTH = 1080
private const val RECAP_HEIGHT = 608

data class RecapCardData(
    val telemetry: MatchTelemetry,
    val matchGrade: String,
    val accuracyPercent: Int,
    val callsign: String,
    val titleLabel: String,
    val score: Int,
    val tournamentCrowns: Int
)

/**
 * Renders a crisp high-contrast PNG match recap card entirely into app cache and launches
 * Android's native ACTION_SEND chooser using FileProvider (zero storage permissions).
 */
fun renderRecapCardBitmap(data: RecapCardData): Bitmap {
    val bmp = Bitmap.createBitmap(RECAP_WIDTH, RECAP_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val p1 = FighterCatalog.byId(data.telemetry.p1FighterId)
    val p2 = FighterCatalog.byId(data.telemetry.p2FighterId)
    val stage = StageCatalog.byId(data.telemetry.stageId)
    val winner = if (data.telemetry.p1Won) p1 else p2

    val accentColor = when (data.matchGrade) {
        "S" -> Color.rgb(255, 200, 61)
        "A" -> Color.rgb(34, 211, 238)
        "B" -> Color.rgb(52, 211, 153)
        else -> Color.rgb(244, 63, 94)
    }

    // Deep obsidian gradient backdrop
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, RECAP_WIDTH.toFloat(), RECAP_HEIGHT.toFloat(),
            intArrayOf(
                Color.rgb(7, 10, 18),
                Color.rgb(16, 23, 40),
                Color.rgb(10, 12, 22)
            ),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, RECAP_WIDTH.toFloat(), RECAP_HEIGHT.toFloat(), bgPaint)

    // Diagonal cyan / crimson clash glow ribbons
    val leftGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 520f, 0f,
            Color.argb(68, 34, 211, 238),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, 520f, RECAP_HEIGHT.toFloat(), leftGlow)

    val rightGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            RECAP_WIDTH.toFloat(), 0f, 560f, 0f,
            Color.argb(64, 244, 63, 94),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(560f, 0f, RECAP_WIDTH.toFloat(), RECAP_HEIGHT.toFloat(), rightGlow)

    // Outer frame border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = accentColor
    }
    canvas.drawRoundRect(RectF(20f, 20f, RECAP_WIDTH - 20f, RECAP_HEIGHT - 20f), 28f, 28f, borderPaint)

    // Top branding & mode badge
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.14f
    }
    canvas.drawText("AETHER CLASH", 56f, 78f, brandPaint)

    val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(148, 163, 184)
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(
        "${data.telemetry.gameMode.label}  •  ${stage.name.uppercase(Locale.US)}",
        RECAP_WIDTH - 56f,
        76f,
        modePaint
    )

    // Result headline
    val resultPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        textSize = 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
    }
    canvas.drawText(
        if (data.telemetry.p1Won) "VICTORY" else "DEFEAT",
        56f,
        164f,
        resultPaint
    )

    val matchupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("${p1.name.uppercase(Locale.US)}  VS  ${p2.name.uppercase(Locale.US)}", 56f, 214f, matchupPaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(203, 213, 225)
        textSize = 24f
    }
    canvas.drawText(
        "${data.callsign.ifBlank { "Challenger" }}  •  ${data.titleLabel}  •  Winner: ${winner.name}",
        56f,
        254f,
        subPaint
    )

    // Grade emblem circle on the right
    val gradeCx = RECAP_WIDTH - 150f
    val gradeCy = 185f
    val gradeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(46, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
    }
    canvas.drawCircle(gradeCx, gradeCy, 76f, gradeFill)
    val gradeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = accentColor
    }
    canvas.drawCircle(gradeCx, gradeCy, 76f, gradeRing)
    val gradeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        textSize = 78f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(data.matchGrade, gradeCx, gradeCy + 28f, gradeText)

    // Stat tiles row
    val stats = listOf(
        "MAX COMBO" to "${data.telemetry.p1MaxCombo} HIT",
        "ACCURACY" to "${data.accuracyPercent}%",
        "DAMAGE" to "${data.telemetry.p1DamageDealt.toInt()}",
        "PERFECT BLK" to "${data.telemetry.p1PerfectBlocks}"
    )
    val tileTop = 310f
    val tileBottom = 460f
    val gap = 22f
    val startX = 56f
    val tileW = (RECAP_WIDTH - 112f - gap * (stats.size - 1)) / stats.size
    val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 18, 26, 44) }
    val tileBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(110, 148, 163, 184)
    }
    val statLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(148, 163, 184)
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    val statVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    stats.forEachIndexed { idx, (label, value) ->
        val left = startX + idx * (tileW + gap)
        val rect = RectF(left, tileTop, left + tileW, tileBottom)
        canvas.drawRoundRect(rect, 18f, 18f, tileBg)
        canvas.drawRoundRect(rect, 18f, 18f, tileBorder)
        canvas.drawText(label, left + 22f, tileTop + 52f, statLabel)
        canvas.drawText(value, left + 22f, tileTop + 112f, statVal)
    }

    // Bottom score / crowns strip
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(226, 232, 240)
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val scorePart = if (data.score > 0) "SCORE ${data.score}  •  " else ""
    canvas.drawText(
        "${scorePart}TOURNAMENT CROWNS ${data.tournamentCrowns}  •  DURATION ${data.telemetry.totalMatchSeconds}s",
        56f,
        536f,
        footerPaint
    )

    val cornerTag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        textSize = 20f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("MATCH RECAP CARD", RECAP_WIDTH - 56f, 536f, cornerTag)
    return bmp
}

fun shareMatchRecapCard(context: Context, data: RecapCardData): Boolean {
    return runCatching {
        val bmp = renderRecapCardBitmap(data)
        val shareDir = File(context.cacheDir, SHARED_ART_DIR_NAME)
        if (!shareDir.exists()) shareDir.mkdirs()
        val file = File(shareDir, "aether_clash_recap_${System.currentTimeMillis()}.png")
        val saved = FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
        if (!saved || !file.isFile || file.length() <= 0L) return false

        val uri: Uri = FileProvider.getUriForFile(context, artShareAuthority(context), file)
        val caption = "${if (data.telemetry.p1Won) "Victory" else "Defeat"} (${data.matchGrade}-Rank) in Aether Clash!"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Aether Clash Match Recap")
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri("Aether Clash Recap", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Match Recap").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.onFailure { err ->
        Log.e(RECAP_TAG, "Failed to share recap card", err)
    }.getOrDefault(false)
}
