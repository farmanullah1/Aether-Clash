package com.example.ai

import android.app.Application
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

private const val TAG = "ArtStudioViewModel"
internal const val PRIMARY_ART_MODEL = "gemini-nano-banana-3"
internal const val FALLBACK_ART_MODEL = "gemini-nano-banana-2.1"
private const val ART_TIMEOUT_MS = 60_000L
private const val MAX_UNDO_DEPTH = 2
private const val PORTRAIT_THUMB_MAX_PX = 256
private const val STAGE_THUMB_MAX_PX = 512
private const val KEY_ART_THUMB_MAX_PX = 1024
private const val BUNDLED_INSPECT_MAX_PX = 1280
private const val ART_DIR_NAME = "ai_art"
private const val PORTRAIT_PREFIX = "portrait_"
private const val STAGE_PREFIX = "stage_"
private const val POSTER_FILE_NAME = "poster_last.png"
private const val KEY_ART_FILE_NAME = "key_art_main.png"

internal const val FEATURED_ANDROID_CLASH_PROMPT =
    "A hyper-realistic, Unreal Engine 5 cinematic render of two humanoid combat androids locked in a fierce mid-air clash. One android is sleek and white with gold accents, emitting a glowing blue energy blade from its forearm. The other is a brutal, dark-chrome war machine with exposed hydraulic pistons and a glowing red visor, throwing a heavy punch. They collide in a ruined, neon-lit cyberpunk cityscape at night, with sparks flying and glass shattering. Dramatic volumetric lighting, ray-traced reflections on wet pavement, motion blur, 8K resolution, intricate mechanical details, photorealistic textures, intense atmosphere, dynamic action pose."

private val ART_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val ART_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403|404)\\b")
private val ART_SAFE_ID_REGEX = Regex("[^a-z0-9_]")
private val ART_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)
private val ART_BILLING_HINTS = listOf(
    "quota",
    "billing",
    "blaze",
    "resource_exhausted",
    "resource exhausted",
    "permission_denied",
    "403"
)

enum class ArtMode(val label: String, val isWide: Boolean) {
    KEY_ART("KEY ART", isWide = true),
    FIGHTER_PORTRAIT("PORTRAIT", isWide = false),
    ARENA_CONCEPT("ARENA", isWide = true),
    VICTORY_POSTER("POSTER", isWide = true)
}

enum class ArtStylePreset(val label: String, val directive: String) {
    UE5_CINEMATIC(
        label = "UE5 8K Render",
        directive = "Hyper-realistic Unreal Engine 5 cinematic render, dramatic volumetric lighting, ray-traced reflections on wet surfaces, subtle dynamic motion blur, intricate mechanical details, photorealistic PBR textures, 8K clarity, intense atmosphere."
    ),
    ARCADE_KEY_ART(
        label = "Arcade Key Art",
        directive = "High-budget modern arcade fighting game promotional key art, crisp painterly brushstrokes, dramatic specular edge highlights, deep contrast shadows, sharp studio focus."
    ),
    REALISTIC_CINEMATIC(
        label = "Cinematic PBR",
        directive = "Photorealistic cinematic film still shot on 50mm anamorphic lens, physically accurate fabric, brushed metal and skin subsurface scattering, volumetric rim light, shallow depth of field."
    ),
    CYBER_ANIME(
        label = "Cyber Anime",
        directive = "High-contrast theatrical cyber-anime illustration, razor-sharp ink linework, bold cel-shaded shadows, glowing chromatic energy arcs, vibrant luminous highlights."
    ),
    COMIC_INK(
        label = "Graphic Ink",
        directive = "Dynamic graphic-novel cover art, expressive black ink hatching, kinetic halftone accents, heroic low-angle framing, rich saturated color blocks."
    ),
    NEON_HOLOGRAM(
        label = "Neon Hologram",
        directive = "Sleek futuristic synth-noir fighting illustration, electric rim lighting, dark obsidian backdrop (#07090F), reflective wet accents, glowing cyan (#00E5FF) and crimson (#FF2A55) energy trails."
    )
}

sealed interface ArtGenUiState {
    data object Idle : ArtGenUiState
    data class Loading(
        val mode: ArtMode,
        val targetId: String,
        val statusLabel: String
    ) : ArtGenUiState

    data class Success(
        val bitmap: Bitmap,
        val mode: ArtMode,
        val targetId: String,
        val caption: String,
        val modelLabel: String,
        val isSaved: Boolean = false,
        val canUndo: Boolean = false,
        val isBundledPreset: Boolean = false
    ) : ArtGenUiState

    data class Error(
        val mode: ArtMode,
        val targetId: String,
        val message: String
    ) : ArtGenUiState
}

private data class GeneratedArtResult(
    val bitmap: Bitmap,
    val modelUsed: String
)

class ArtStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val artDir: File = File(application.filesDir, ART_DIR_NAME)

    private fun createSquareModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                // Omitting imageConfig selects the verified 1:1 1K baseline across SDK versions.
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )

    private fun createWideModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )

    private val primarySquareModel by lazy { createSquareModel(PRIMARY_ART_MODEL) }
    private val fallbackSquareModel by lazy { createSquareModel(FALLBACK_ART_MODEL) }
    private val primaryWideModel by lazy { createWideModel(PRIMARY_ART_MODEL) }
    private val fallbackWideModel by lazy { createWideModel(FALLBACK_ART_MODEL) }

    private val _uiState = MutableStateFlow<ArtGenUiState>(ArtGenUiState.Idle)
    val uiState: StateFlow<ArtGenUiState> = _uiState.asStateFlow()

    private val _fighterPortraits = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val fighterPortraits: StateFlow<Map<String, Bitmap>> = _fighterPortraits.asStateFlow()

    private val _stageArt = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val stageArt: StateFlow<Map<String, Bitmap>> = _stageArt.asStateFlow()

    private val _customKeyArt = MutableStateFlow<Bitmap?>(null)
    val customKeyArt: StateFlow<Bitmap?> = _customKeyArt.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val undoStack = ArrayDeque<ArtGenUiState.Success>()
    private val inspectSeq = AtomicLong(0L)
    private var activeJob: Job? = null
    private var shareJob: Job? = null

    init {
        loadSavedThumbnails()
    }

    private fun loadSavedThumbnails() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!artDir.exists()) return@launch
            val portraits = LinkedHashMap<String, Bitmap>()
            val stages = LinkedHashMap<String, Bitmap>()
            for (fighter in FighterCatalog.fighters) {
                val file = File(artDir, artFileName(ArtMode.FIGHTER_PORTRAIT, fighter.id))
                decodeSampledBitmap(file, PORTRAIT_THUMB_MAX_PX)?.let { portraits[fighter.id] = it }
            }
            for (stage in StageCatalog.stages) {
                val file = File(artDir, artFileName(ArtMode.ARENA_CONCEPT, stage.id))
                decodeSampledBitmap(file, STAGE_THUMB_MAX_PX)?.let { stages[stage.id] = it }
            }
            val keyArt = decodeSampledBitmap(File(artDir, KEY_ART_FILE_NAME), KEY_ART_THUMB_MAX_PX)
            _fighterPortraits.value = portraits
            _stageArt.value = stages
            _customKeyArt.value = keyArt
        }
    }

    fun inspectSavedArt(
        mode: ArtMode,
        targetId: String,
        caption: String,
        @DrawableRes bundledDrawableRes: Int? = null
    ) {
        if (activeJob?.isActive == true) return
        val current = _uiState.value
        if (current is ArtGenUiState.Success && current.mode == mode && current.targetId == targetId) {
            return
        }
        _statusBanner.value = null
        undoStack.clear()
        val token = inspectSeq.incrementAndGet()
        val resources = getApplication<Application>().resources
        viewModelScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                val file = File(artDir, artFileName(mode, targetId))
                val saved = if (file.isFile && file.length() > 0L) {
                    decodeSampledBitmap(file, BUNDLED_INSPECT_MAX_PX)
                        ?: runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                } else {
                    null
                }
                when {
                    saved != null -> Triple(saved, "SAVED ART", true)
                    bundledDrawableRes != null -> decodeSampledResource(
                        resources = resources,
                        resId = bundledDrawableRes,
                        maxDimensionPx = BUNDLED_INSPECT_MAX_PX
                    )?.let { Triple(it, "BUNDLED PRESET", false) }
                    else -> null
                }
            }
            if (activeJob?.isActive == true || inspectSeq.get() != token) return@launch
            _uiState.value = if (resolved != null) {
                val (loaded, label, isSaved) = resolved
                ArtGenUiState.Success(
                    bitmap = loaded,
                    mode = mode,
                    targetId = targetId,
                    caption = caption,
                    modelLabel = label,
                    isSaved = isSaved,
                    canUndo = false,
                    isBundledPreset = !isSaved
                )
            } else {
                ArtGenUiState.Idle
            }
        }
    }

    fun generateKeyArt(
        style: ArtStylePreset,
        customPrompt: String
    ) {
        val prompt = buildKeyArtPrompt(style, customPrompt)
        runGeneration(
            mode = ArtMode.KEY_ART,
            targetId = "main",
            caption = "ANDROID CLASH • ${style.label}",
            statusLabel = "Rendering 16:9 key art (${style.label})...",
            isWide = true,
            previousForUndo = null
        ) { model ->
            extractBitmap(model.generateContent(prompt))
        }
    }

    fun generateFighterPortrait(
        fighter: FighterSpec,
        style: ArtStylePreset,
        customTwist: String
    ) {
        val prompt = buildFighterPortraitPrompt(fighter, style, customTwist)
        runGeneration(
            mode = ArtMode.FIGHTER_PORTRAIT,
            targetId = fighter.id,
            caption = "${fighter.name.uppercase()} • ${style.label}",
            statusLabel = "Crafting ${fighter.name} portrait (${style.label})...",
            isWide = false,
            previousForUndo = null
        ) { model ->
            extractBitmap(model.generateContent(prompt))
        }
    }

    fun generateArenaConcept(
        stage: StageSpec,
        style: ArtStylePreset,
        customTwist: String
    ) {
        val prompt = buildArenaConceptPrompt(stage, style, customTwist)
        runGeneration(
            mode = ArtMode.ARENA_CONCEPT,
            targetId = stage.id,
            caption = "${stage.name.uppercase()} • ${style.label}",
            statusLabel = "Painting ${stage.name} concept (${style.label})...",
            isWide = true,
            previousForUndo = null
        ) { model ->
            extractBitmap(model.generateContent(prompt))
        }
    }

    fun generateVictoryPoster(
        telemetry: MatchTelemetry,
        matchGrade: String,
        isArcadeChampion: Boolean,
        style: ArtStylePreset,
        customTwist: String
    ) {
        val p1 = FighterCatalog.byId(telemetry.p1FighterId)
        val p2 = FighterCatalog.byId(telemetry.p2FighterId)
        val stage = StageCatalog.byId(telemetry.stageId)
        val prompt = buildVictoryPosterPrompt(
            telemetry = telemetry,
            p1 = p1,
            p2 = p2,
            stage = stage,
            matchGrade = matchGrade,
            isArcadeChampion = isArcadeChampion,
            style = style,
            customTwist = customTwist
        )
        runGeneration(
            mode = ArtMode.VICTORY_POSTER,
            targetId = "last",
            caption = "${p1.name.uppercase()} VS ${p2.name.uppercase()} • GRADE $matchGrade",
            statusLabel = "Designing ${p1.name} vs ${p2.name} match poster...",
            isWide = true,
            previousForUndo = null
        ) { model ->
            extractBitmap(model.generateContent(prompt))
        }
    }

    fun editCurrentArt(editInstruction: String) {
        val trimmed = editInstruction.trim()
        if (trimmed.isEmpty()) return
        val current = _uiState.value as? ArtGenUiState.Success ?: return
        val prompt = buildEditPrompt(current.mode, trimmed)
        val inputBitmap = current.bitmap
        runGeneration(
            mode = current.mode,
            targetId = current.targetId,
            caption = current.caption,
            statusLabel = "Editing with Nano Banana 3: \"$trimmed\"",
            isWide = current.mode.isWide,
            previousForUndo = current
        ) { model ->
            val response = model.generateContent(
                content {
                    image(inputBitmap)
                    text(prompt)
                }
            )
            extractBitmap(response)
        }
    }

    fun undoLastEdit() {
        if (activeJob?.isActive == true) return
        val previous = undoStack.removeLastOrNull() ?: return
        _statusBanner.value = "Reverted to previous version."
        _uiState.value = previous.copy(canUndo = undoStack.isNotEmpty())
    }

    fun saveCurrentArtToRoster() {
        val current = _uiState.value as? ArtGenUiState.Success ?: return
        viewModelScope.launch {
            val savedThumb = withContext(Dispatchers.IO) {
                runCatching {
                    if (!artDir.exists()) artDir.mkdirs()
                    val file = File(artDir, artFileName(current.mode, current.targetId))
                    FileOutputStream(file).use { out ->
                        current.bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    when (current.mode) {
                        ArtMode.KEY_ART -> decodeSampledBitmap(file, KEY_ART_THUMB_MAX_PX)
                        ArtMode.FIGHTER_PORTRAIT -> decodeSampledBitmap(file, PORTRAIT_THUMB_MAX_PX)
                        ArtMode.ARENA_CONCEPT -> decodeSampledBitmap(file, STAGE_THUMB_MAX_PX)
                        ArtMode.VICTORY_POSTER -> null
                    }
                }
            }
            if (savedThumb.isSuccess) {
                when (current.mode) {
                    ArtMode.KEY_ART -> {
                        _customKeyArt.value = savedThumb.getOrNull() ?: current.bitmap
                        _statusBanner.value = "Equipped on splash, main menu, and VS banner."
                    }
                    ArtMode.FIGHTER_PORTRAIT -> {
                        val updated = _fighterPortraits.value.toMutableMap()
                        updated[current.targetId] = savedThumb.getOrNull() ?: current.bitmap
                        _fighterPortraits.value = updated
                        _statusBanner.value = "Equipped on fighter roster, showcase, and HUD."
                    }
                    ArtMode.ARENA_CONCEPT -> {
                        val updated = _stageArt.value.toMutableMap()
                        updated[current.targetId] = savedThumb.getOrNull() ?: current.bitmap
                        _stageArt.value = updated
                        _statusBanner.value = "Equipped on arena select card."
                    }
                    ArtMode.VICTORY_POSTER -> {
                        _statusBanner.value = "Saved match poster locally."
                    }
                }
                val latest = _uiState.value
                if (latest is ArtGenUiState.Success && latest.bitmap === current.bitmap) {
                    _uiState.value = latest.copy(
                        isSaved = true,
                        isBundledPreset = false,
                        modelLabel = if (latest.isBundledPreset) "SAVED ART" else latest.modelLabel
                    )
                }
            } else {
                Log.e(TAG, "Failed saving generated artwork", savedThumb.exceptionOrNull())
                _statusBanner.value = "Could not save artwork to device storage."
            }
        }
    }

    fun clearSavedArt(
        mode: ArtMode,
        targetId: String,
        @DrawableRes bundledDrawableRes: Int? = null
    ) {
        val token = inspectSeq.incrementAndGet()
        val resources = getApplication<Application>().resources
        viewModelScope.launch {
            val bundledBitmap = withContext(Dispatchers.IO) {
                runCatching { File(artDir, artFileName(mode, targetId)).delete() }
                if (bundledDrawableRes != null) {
                    decodeSampledResource(resources, bundledDrawableRes, BUNDLED_INSPECT_MAX_PX)
                } else {
                    null
                }
            }
            when (mode) {
                ArtMode.KEY_ART -> {
                    _customKeyArt.value = null
                    _statusBanner.value = "Reverted to default Android Clash key art."
                }
                ArtMode.FIGHTER_PORTRAIT -> {
                    _fighterPortraits.value = _fighterPortraits.value - targetId
                    _statusBanner.value = if (targetId in BundledArtCatalog.FEATURED_FIGHTER_IDS) {
                        "Reverted to default fighter portrait."
                    } else {
                        "Reverted to default fighter emblem."
                    }
                }
                ArtMode.ARENA_CONCEPT -> {
                    _stageArt.value = _stageArt.value - targetId
                    _statusBanner.value = "Reverted to default arena backdrop."
                }
                ArtMode.VICTORY_POSTER -> {
                    _statusBanner.value = "Cleared saved match poster."
                }
            }
            val current = _uiState.value
            if (current is ArtGenUiState.Success && current.mode == mode && current.targetId == targetId) {
                if (bundledBitmap != null && inspectSeq.get() == token && activeJob?.isActive != true) {
                    undoStack.clear()
                    _uiState.value = current.copy(
                        bitmap = bundledBitmap,
                        modelLabel = "BUNDLED PRESET",
                        isSaved = false,
                        canUndo = false,
                        isBundledPreset = true
                    )
                } else {
                    _uiState.value = current.copy(isSaved = false)
                }
            }
        }
    }

    fun cancelActiveGeneration() {
        val job = activeJob
        if (job?.isActive == true) {
            job.cancel()
            activeJob = null
            _statusBanner.value = "Generation canceled."
            _uiState.value = ArtGenUiState.Idle
        }
    }

    fun shareCurrentArt(onReady: (Uri, String) -> Unit) {
        if (activeJob?.isActive == true || shareJob?.isActive == true) return
        val current = _uiState.value as? ArtGenUiState.Success ?: return
        shareJob = viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                exportBitmapForShare(
                    context = getApplication(),
                    bitmap = current.bitmap,
                    mode = current.mode,
                    targetId = current.targetId
                )
            }
            if (uri != null) {
                onReady(uri, current.caption)
            } else {
                _statusBanner.value = "Could not prepare artwork for sharing."
            }
        }
    }

    fun showStatusMessage(message: String) {
        _statusBanner.value = message
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearError() {
        if (_uiState.value is ArtGenUiState.Error) {
            _uiState.value = ArtGenUiState.Idle
        }
    }

    private fun runGeneration(
        mode: ArtMode,
        targetId: String,
        caption: String,
        statusLabel: String,
        isWide: Boolean,
        previousForUndo: ArtGenUiState.Success?,
        request: suspend (GenerativeModel) -> Bitmap?
    ) {
        activeJob?.cancel()
        inspectSeq.incrementAndGet()
        _statusBanner.value = null
        activeJob = viewModelScope.launch {
            _uiState.value = ArtGenUiState.Loading(mode = mode, targetId = targetId, statusLabel = statusLabel)
            try {
                val result = executeWithTransientFallback(isWide = isWide, request = request)
                if (result != null) {
                    if (previousForUndo != null) {
                        undoStack.addLast(previousForUndo)
                        while (undoStack.size > MAX_UNDO_DEPTH) {
                            undoStack.removeFirst()
                        }
                    } else {
                        undoStack.clear()
                    }
                    val badge = if (result.modelUsed == PRIMARY_ART_MODEL) {
                        "NANO BANANA 3"
                    } else {
                        "NANO BANANA 2.1 FALLBACK"
                    }
                    _uiState.value = ArtGenUiState.Success(
                        bitmap = result.bitmap,
                        mode = mode,
                        targetId = targetId,
                        caption = caption,
                        modelLabel = badge,
                        isSaved = false,
                        canUndo = undoStack.isNotEmpty()
                    )
                } else {
                    _uiState.value = ArtGenUiState.Error(
                        mode = mode,
                        targetId = targetId,
                        message = "No image was returned by Nano Banana 3. Try adjusting your prompt and retrying."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _uiState.value = ArtGenUiState.Error(
                    mode = mode,
                    targetId = targetId,
                    message = "Image generation timed out after 60 seconds. Tap Retry to try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _uiState.value = ArtGenUiState.Error(
                    mode = mode,
                    targetId = targetId,
                    message = "Quota exceeded for image generation. Nano Banana 3 requires a Firebase Blaze pay-as-you-go plan or available quota tier."
                )
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Image generation failed."
                val lower = raw.lowercase(Locale.US)
                val hint = if (ART_BILLING_HINTS.any { it in lower } && "blaze" !in lower) {
                    " Note: image generation requires Firebase Blaze billing."
                } else {
                    ""
                }
                _uiState.value = ArtGenUiState.Error(
                    mode = mode,
                    targetId = targetId,
                    message = "$raw$hint"
                )
            }
        }
    }

    private suspend fun executeWithTransientFallback(
        isWide: Boolean,
        request: suspend (GenerativeModel) -> Bitmap?
    ): GeneratedArtResult? {
        val primary = if (isWide) primaryWideModel else primarySquareModel
        val fallback = if (isWide) fallbackWideModel else fallbackSquareModel
        try {
            val bmp = withTimeout(ART_TIMEOUT_MS) { request(primary) }
            return bmp?.let { GeneratedArtResult(it, PRIMARY_ART_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$PRIMARY_ART_MODEL timed out; falling back to $FALLBACK_ART_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientArtFailure(e)) throw e
            Log.w(TAG, "$PRIMARY_ART_MODEL transient error; falling back to $FALLBACK_ART_MODEL", e)
        }
        val fallbackBmp = withTimeout(ART_TIMEOUT_MS) { request(fallback) }
        return fallbackBmp?.let { GeneratedArtResult(it, FALLBACK_ART_MODEL) }
    }

    private fun extractBitmap(response: com.google.firebase.ai.type.GenerateContentResponse): Bitmap? {
        return response.candidates.firstOrNull()
            ?.content?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
            ?.image
    }

    override fun onCleared() {
        activeJob?.cancel()
        shareJob?.cancel()
        super.onCleared()
    }
}

private fun decodeSampledBitmap(file: File, maxDimensionPx: Int): Bitmap? {
    if (!file.isFile || file.length() <= 0L) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
            bounds.outHeight / sampleSize > maxDimensionPx * 2
        ) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()
}

private fun decodeSampledResource(
    resources: Resources,
    @DrawableRes resId: Int,
    maxDimensionPx: Int
): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, bounds)
        var sampleSize = 1
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            while (bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
                bounds.outHeight / sampleSize > maxDimensionPx * 2
            ) {
                sampleSize *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeResource(resources, resId, opts)
    }.getOrNull()
}

internal fun artFileName(mode: ArtMode, rawId: String): String {
    val sanitized = rawId.lowercase(Locale.US).replace(ART_SAFE_ID_REGEX, "").ifEmpty { "default" }
    return when (mode) {
        ArtMode.KEY_ART -> KEY_ART_FILE_NAME
        ArtMode.FIGHTER_PORTRAIT -> "$PORTRAIT_PREFIX$sanitized.png"
        ArtMode.ARENA_CONCEPT -> "$STAGE_PREFIX$sanitized.png"
        ArtMode.VICTORY_POSTER -> POSTER_FILE_NAME
    }
}

internal fun rgbToHex(rgb: FloatArray): String {
    if (rgb.size < 3) return "#FFFFFF"
    val r = (rgb[0].coerceIn(0f, 1f) * 255f).roundToInt()
    val g = (rgb[1].coerceIn(0f, 1f) * 255f).roundToInt()
    val b = (rgb[2].coerceIn(0f, 1f) * 255f).roundToInt()
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}

internal fun isTransientServerMessage(rawMessage: String?): Boolean {
    val message = rawMessage.orEmpty().lowercase(Locale.US)
    if ("app check" in message || ART_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
        return false
    }
    return ART_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
        ART_TRANSIENT_PHRASES.any { it in message }
}

internal fun isTransientArtFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
        return isTransientServerMessage(e.message)
    }
    return false
}

internal fun buildFighterPortraitPrompt(
    fighter: FighterSpec,
    style: ArtStylePreset,
    customTwist: String
): String {
    val silhouetteLabel = fighter.silhouette.name.lowercase(Locale.US).replace('_', ' ')
    val outfitHex = rgbToHex(fighter.primaryOutfitRgb)
    val trimHex = rgbToHex(fighter.secondaryTrimRgb)
    val energyHex = rgbToHex(fighter.energyRgb)
    return buildString {
        append("Square 1:1 fighting-game character select portrait of ${fighter.name}, a ${fighter.style} warrior. ")
        append("Design archetype: $silhouetteLabel. Visual motif: ${fighter.visualMotif}. ")
        append("Exact color palette: primary outfit $outfitHex, secondary trim $trimHex, glowing signature energy aura $energyHex inspired by the move '${fighter.signatureSpecialName}'. ")
        append("Tight head-and-shoulders to upper-chest three-quarter hero framing centered cleanly inside the square so it reads sharply as both a showcase portrait and a small roster icon. ")
        append("Dark atmospheric studio vignette background (#07090F) with luminous rim light matching $energyHex. ")
        append("No text, no logos, no watermarks, no UI frames, no extra limbs. ")
        append(style.directive)
        val twist = customTwist.trim()
        if (twist.isNotEmpty()) {
            append(" Creative direction: $twist.")
        }
    }
}

internal fun buildArenaConceptPrompt(
    stage: StageSpec,
    style: ArtStylePreset,
    customTwist: String
): String {
    val skyTopHex = rgbToHex(stage.skyTopRgb)
    val skyBottomHex = rgbToHex(stage.skyBottomRgb)
    val floorHex = rgbToHex(stage.floorColorRgb)
    val keyHex = rgbToHex(stage.keyLightRgb)
    val rimHex = rgbToHex(stage.rimLightRgb)
    val particleLabel = stage.particleType.name.lowercase(Locale.US).replace('_', ' ')
    val hazardLabel = stage.mechanic.hazardType.label
    return buildString {
        append("Widescreen 16:9 concept art painting of a 1v1 fighting game arena named '${stage.name}': ${stage.subtitle}. ")
        append("Environment details: ${stage.environmentDetails}. Ambient atmosphere: drifting $particleLabel; arena theme: $hazardLabel. ")
        append("Exact color palette: upper sky $skyTopHex blending to horizon $skyBottomHex, battle floor $floorHex, key light $keyHex, dramatic accent rim light $rimHex. ")
        append("Camera angle: slightly low-angle horizontal side-view across a wide, flat, unobstructed foreground combat platform with rich layered architectural depth in the background. ")
        append("Empty arena with no fighters or people in frame. No text, no logos, no UI overlays, no watermarks. ")
        append(style.directive)
        val twist = customTwist.trim()
        if (twist.isNotEmpty()) {
            append(" Creative direction: $twist.")
        }
    }
}

internal fun buildVictoryPosterPrompt(
    telemetry: MatchTelemetry,
    p1: FighterSpec,
    p2: FighterSpec,
    stage: StageSpec,
    matchGrade: String,
    isArcadeChampion: Boolean,
    style: ArtStylePreset,
    customTwist: String
): String {
    val headline = when {
        isArcadeChampion -> "ARCADE CHAMPION"
        telemetry.p1Won -> "VICTORY"
        else -> "REMATCH CALL"
    }
    val dominant = if (telemetry.p1Won) p1 else p2
    val rival = if (telemetry.p1Won) p2 else p1
    val dominantHex = rgbToHex(dominant.energyRgb)
    val dominantOutfit = rgbToHex(dominant.primaryOutfitRgb)
    val rivalHex = rgbToHex(rival.energyRgb)
    val stageSkyHex = rgbToHex(stage.skyBottomRgb)
    return buildString {
        append("Widescreen 16:9 esports championship fighting-game promotional poster. ")
        append("Foreground focal hero: ${dominant.name} (${dominant.style}, ${dominant.visualMotif}, outfit $dominantOutfit, blazing $dominantHex energy) in a triumphant dynamic pose after unleashing '${dominant.signatureSpecialName}'. ")
        append("Background rival: ${rival.name} (${rival.style}, ${rival.visualMotif}, $rivalHex rim glow) framed in dramatic backlit silhouette across the '${stage.name}' arena (${stage.environmentDetails}, horizon glow $stageSkyHex). ")
        append("Render razor-sharp, properly spelled, high-contrast metallic arcade typography integrated cleanly into the layout: ")
        append("top small banner 'AETHER CLASH'; bold main headline '$headline'; ")
        append("matchup subtitle '${p1.name.uppercase(Locale.US)} VS ${p2.name.uppercase(Locale.US)}'; ")
        append("compact stat ribbon '${telemetry.p1RoundsWon}-${telemetry.p2RoundsWon}  •  ${telemetry.p1MaxCombo}X COMBO  •  ${telemetry.p1DamageDealt.toInt()} DMG'; ")
        append("and a crisp embossed corner badge 'GRADE $matchGrade'. ")
        append("Obsidian dark outer vignette (#07090F) with solar gold (#FFB800) and cyan (#00E5FF) foil accents. No watermarks, no gibberish text, no misspelled letters. ")
        append(style.directive)
        val twist = customTwist.trim()
        if (twist.isNotEmpty()) {
            append(" Creative direction: $twist.")
        }
    }
}

internal fun buildKeyArtPrompt(
    style: ArtStylePreset,
    customPrompt: String
): String {
    val base = customPrompt.trim().ifEmpty { FEATURED_ANDROID_CLASH_PROMPT }
    return buildString {
        append(base)
        if (!base.endsWith(".")) append(".")
        append(" Widescreen 16:9 composition with the fierce clash framed toward the center-right and a darker atmospheric left-third safe zone so main-menu typography stays crisp and readable.")
        append(" No text, no logos, no UI overlays, no watermarks. ")
        append(style.directive)
    }
}

internal fun buildEditPrompt(mode: ArtMode, instruction: String): String {
    val guard = when (mode) {
        ArtMode.KEY_ART -> "Preserve the dramatic widescreen 16:9 mid-air clash framing, keep the dark left-third safe zone readable for menu text, and add no text or watermarks."
        ArtMode.FIGHTER_PORTRAIT -> "Preserve the fighter's identity, centered square portrait framing, and no-text/no-watermark rule."
        ArtMode.ARENA_CONCEPT -> "Preserve the wide horizontal 16:9 fighting-arena layout, keep the arena empty of characters, and add no text or watermarks."
        ArtMode.VICTORY_POSTER -> "Preserve the 16:9 poster composition, both fighters' identities, and keep all rendered text crisp and accurately spelled."
    }
    return "Edit this Aether Clash artwork with the following adjustment: $instruction. $guard"
}
