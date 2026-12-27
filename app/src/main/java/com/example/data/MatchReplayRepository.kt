package com.example.data

import android.content.Context
import com.example.engine.MatchReplayMetadata
import com.example.engine.MatchReplayTape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Local file-backed repository for deterministic match replay tapes.
 * Keeps up to [MAX_REPLAYS] newest replays and auto-prunes older files.
 */
class MatchReplayRepository(private val context: Context) {

    private val replayDir: File
        get() = File(context.filesDir, REPLAY_DIR_NAME).apply { mkdirs() }

    suspend fun saveReplay(tape: MatchReplayTape): Result<MatchReplayMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val safeId = sanitizeId(tape.metadata.id)
            val normalized = tape.copy(metadata = tape.metadata.copy(id = safeId))
            val outFile = File(replayDir, "$safeId$REPLAY_EXT")
            outFile.writeText(normalized.encode(), Charsets.UTF_8)
            pruneOverflow()
            normalized.metadata
        }
    }

    suspend fun listReplays(): List<MatchReplayMetadata> = withContext(Dispatchers.IO) {
        val dir = replayDir
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(REPLAY_EXT) } ?: return@withContext emptyList()
        files.mapNotNull { file ->
            runCatching { MatchReplayTape.decode(file.readText(Charsets.UTF_8))?.metadata }.getOrNull()
        }.sortedByDescending { it.timestampMillis }
    }

    suspend fun loadReplay(replayId: String): MatchReplayTape? = withContext(Dispatchers.IO) {
        val safeId = sanitizeId(replayId)
        val file = File(replayDir, "$safeId$REPLAY_EXT")
        if (!file.isFile) return@withContext null
        runCatching { MatchReplayTape.decode(file.readText(Charsets.UTF_8)) }.getOrNull()
    }

    suspend fun deleteReplay(replayId: String): Boolean = withContext(Dispatchers.IO) {
        val safeId = sanitizeId(replayId)
        val file = File(replayDir, "$safeId$REPLAY_EXT")
        file.exists() && file.delete()
    }

    suspend fun deleteNonFavoriteReplays(): Int = withContext(Dispatchers.IO) {
        val files = replayDir.listFiles { f -> f.isFile && f.name.endsWith(REPLAY_EXT) } ?: return@withContext 0
        var removed = 0
        for (file in files) {
            val isFav = runCatching { MatchReplayTape.decode(file.readText(Charsets.UTF_8))?.metadata?.isFavorite == true }.getOrDefault(false)
            if (!isFav && file.delete()) {
                removed++
            }
        }
        removed
    }

    suspend fun toggleFavorite(replayId: String): Boolean? = withContext(Dispatchers.IO) {
        val safeId = sanitizeId(replayId)
        val file = File(replayDir, "$safeId$REPLAY_EXT")
        if (!file.isFile) return@withContext null
        runCatching {
            val tape = MatchReplayTape.decode(file.readText(Charsets.UTF_8)) ?: return@withContext null
            val nextFav = !tape.metadata.isFavorite
            val updated = tape.copy(metadata = tape.metadata.copy(isFavorite = nextFav))
            file.writeText(updated.encode(), Charsets.UTF_8)
            nextFav
        }.getOrNull()
    }

    private fun pruneOverflow() {
        val files = replayDir.listFiles { f -> f.isFile && f.name.endsWith(REPLAY_EXT) } ?: return
        if (files.size <= MAX_REPLAYS) return
        files.sortedByDescending { it.lastModified() }
            .drop(MAX_REPLAYS)
            .forEach { it.delete() }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80).ifBlank { "replay_${System.currentTimeMillis()}" }

    companion object {
        const val REPLAY_DIR_NAME = "replays"
        const val REPLAY_EXT = ".replay"
        const val MAX_REPLAYS = 20
    }
}
