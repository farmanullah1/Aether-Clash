package com.example.ai

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val SHARE_TAG = "ArtShareHelper"
internal const val SHARED_ART_DIR_NAME = "shared_art"
private const val MAX_CACHED_SHARES = 8
private val SHARE_SAFE_ID_REGEX = Regex("[^a-z0-9_]")

internal fun artShareAuthority(context: Context): String = "${context.packageName}.fileprovider"

internal fun sanitizeShareFileName(mode: ArtMode, rawTargetId: String): String {
    val sanitized = rawTargetId.lowercase(Locale.US).replace(SHARE_SAFE_ID_REGEX, "").ifEmpty { "default" }
    return "aether_clash_${mode.name.lowercase(Locale.US)}_$sanitized.png"
}

/**
 * Exports [bitmap] to a PNG inside `cacheDir/shared_art/` and returns a `FileProvider` content URI
 * suitable for zero-permission `Intent.ACTION_SEND` sharing.
 */
internal fun exportBitmapForShare(
    context: Context,
    bitmap: Bitmap,
    mode: ArtMode,
    targetId: String
): Uri? {
    return runCatching {
        val shareDir = File(context.cacheDir, SHARED_ART_DIR_NAME)
        if (!shareDir.exists()) {
            shareDir.mkdirs()
        }
        val outFile = File(shareDir, sanitizeShareFileName(mode, targetId))
        val compressed = FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        if (!compressed || !outFile.isFile || outFile.length() <= 0L) {
            return null
        }
        pruneOldSharedFiles(shareDir, keepFile = outFile)
        FileProvider.getUriForFile(context, artShareAuthority(context), outFile)
    }.onFailure { err ->
        Log.e(SHARE_TAG, "Failed exporting artwork for share", err)
    }.getOrNull()
}

private fun pruneOldSharedFiles(shareDir: File, keepFile: File) {
    val files = shareDir.listFiles()?.filter { it.isFile } ?: return
    if (files.size <= MAX_CACHED_SHARES) return
    files.sortedByDescending { it.lastModified() }
        .drop(MAX_CACHED_SHARES)
        .filter { it.name != keepFile.name }
        .forEach { runCatching { it.delete() } }
}

/**
 * Launches Android's native share chooser for an exported PNG [uri].
 * Returns `true` if a chooser activity was launched, `false` if unavailable.
 */
fun launchArtworkShareChooser(context: Context, uri: Uri, caption: String): Boolean {
    return runCatching {
        val label = caption.ifBlank { "Aether Clash Artwork" }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Aether Clash — $label")
            putExtra(Intent.EXTRA_TEXT, "Created in Aether Clash: $label")
            clipData = ClipData.newRawUri(label, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Aether Clash Artwork").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
        true
    }.onFailure { err ->
        Log.w(SHARE_TAG, "Unable to open share chooser", err)
    }.getOrDefault(false)
}
