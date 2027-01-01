package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.model.MusicMoodId
import com.example.model.SfxPackId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    UI_CLICK,
    WHOOSH_LIGHT,
    WHOOSH_HEAVY,
    HIT_LIGHT,
    HIT_HEAVY,
    BLOCK,
    PERFECT_BLOCK,
    SPECIAL,
    EX_BURST,
    COUNTER_HIT,
    SIDESTEP,
    CLASH,
    ULTIMATE,
    KO_BOOM,
    VICTORY_STING,
    DEFEAT_STING,
    WALL_BOUNCE,
    CORNER_BREAK,
    GHOST_CHIME,
    DRIVE_CANCEL,
    ASSIST_STRIKE,
    STAGE_DESTRUCT,
    OVERDRIVE_SURGE,
    ARMOR_CLASH,
    HAZARD_BLAST,
    PILLAR_BREAK,
    WALL_SPLAT,
    GROUND_BOUNCE,
    CROWD_CHEER
}

class CombatAudioEngine(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val appContext = context.applicationContext

    @Volatile
    private var soundPool: SoundPool? = null
    private val loadedSoundIds = HashMap<SfxType, Int>()
    private val readySoundIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile
    var sfxVolume: Float = 0.85f

    private val musicVolumeFlow = MutableStateFlow(0.55f)
    var musicVolume: Float
        get() = musicVolumeFlow.value
        set(value) {
            musicVolumeFlow.value = value.coerceIn(0f, 1f)
        }

    @Volatile
    var musicIntensity: Float = 0.35f

    @Volatile
    var weatherIntensity: Float = 0.25f

    @Volatile
    var announcerEnabled: Boolean = true

    @Volatile
    var musicMood: MusicMoodId = MusicMoodId.PULSE_HORIZON

    @Volatile
    var sfxPack: SfxPackId = SfxPackId.CLASSIC

    @Volatile
    var announcerPitch: Float = 0.86f

    @Volatile
    var announcerSpeed: Float = 1.06f

    private var sfxRebuildJob: Job? = null
    private var musicJob: Job? = null
    @Volatile
    private var musicPlaying = false

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    @Volatile
    private var released = false

    init {
        initSoundPool()
        scope.launch(Dispatchers.Main) {
            delay(1200L)
            if (released) return@launch
            try {
                var createdEngine: TextToSpeech? = null
                var pendingSuccess = false
                val engine = TextToSpeech(appContext) { status ->
                    val inst = createdEngine ?: tts
                    if (released) {
                        if (inst != null) runCatching { inst.shutdown() }
                        return@TextToSpeech
                    }
                    if (status == TextToSpeech.SUCCESS) {
                        if (inst != null) {
                            inst.language = Locale.US
                            inst.setPitch(announcerPitch.coerceIn(0.60f, 1.40f))
                            inst.setSpeechRate(announcerSpeed.coerceIn(0.75f, 1.35f))
                            ttsReady = true
                        } else {
                            pendingSuccess = true
                        }
                    }
                }
                createdEngine = engine
                if (released) {
                    runCatching { engine.shutdown() }
                } else {
                    tts = engine
                    if (pendingSuccess) {
                        engine.language = Locale.US
                        engine.setPitch(announcerPitch.coerceIn(0.60f, 1.40f))
                        engine.setSpeechRate(announcerSpeed.coerceIn(0.75f, 1.35f))
                        ttsReady = true
                    }
                }
            } catch (e: Exception) {
                Log.w("CombatAudioEngine", "TTS init unavailable", e)
            }
        }
    }

    fun updateAudioCustomization(
        mood: MusicMoodId,
        pack: SfxPackId,
        pitch: Float,
        speed: Float
    ) {
        musicMood = mood
        val safePitch = pitch.coerceIn(0.60f, 1.40f)
        val safeSpeed = speed.coerceIn(0.75f, 1.35f)
        announcerPitch = safePitch
        announcerSpeed = safeSpeed
        if (ttsReady) {
            runCatching {
                tts?.setPitch(safePitch)
                tts?.setSpeechRate(safeSpeed)
            }
        }
        if (pack != sfxPack) {
            sfxPack = pack
            if (!released) {
                val pool = soundPool
                if (pool != null) {
                    sfxRebuildJob?.cancel()
                    sfxRebuildJob = scope.launch(Dispatchers.IO) {
                        loadSfxBank(pool, pack)
                    }
                }
            }
        }
    }

    fun previewAnnouncerVoice(sampleText: String = "Aether Clash! Ready for battle.") {
        if (released) return
        val safePitch = announcerPitch.coerceIn(0.60f, 1.40f)
        val safeSpeed = announcerSpeed.coerceIn(0.75f, 1.35f)
        if (ttsReady) {
            runCatching {
                tts?.setPitch(safePitch)
                tts?.setSpeechRate(safeSpeed)
                tts?.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "preview_${System.currentTimeMillis()}")
            }
        } else {
            playSfx(SfxType.UI_CLICK)
        }
    }

    private fun initSoundPool() {
        scope.launch(Dispatchers.IO) {
            if (released) return@launch
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(10)
                    .setAudioAttributes(attrs)
                    .build()
                if (released) {
                    runCatching { pool.release() }
                    return@launch
                }
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0 && !released) {
                        readySoundIds.add(sampleId)
                    }
                }
                soundPool = pool
                loadSfxBank(pool, sfxPack)
            } catch (e: Exception) {
                Log.w("CombatAudioEngine", "SoundPool init unavailable", e)
            }
        }
    }

    private fun loadSfxBank(pool: SoundPool, pack: SfxPackId) {
        if (released) return
        val pm = pack.pitchMult
        val nm = pack.noiseScale
        val dm = pack.hitDurMult
        val tag = pack.name.lowercase()
        val cacheDir = File(appContext.cacheDir, "sfx_bank").apply { mkdirs() }
        loadCachedSfx(pool, cacheDir, tag, SfxType.UI_CLICK, 0.055f) {
            synthTone(0.055f, 780f * pm, 1120f * pm, 0.35f, noise = (0.05f * nm).coerceIn(0f, 0.9f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.WHOOSH_LIGHT, 0.11f) {
            synthNoiseSweep(0.11f, (0.25f * nm).coerceIn(0.12f, 0.5f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.WHOOSH_HEAVY, 0.18f) {
            synthTone(0.18f, 240f * pm, 95f * pm, 0.40f, noise = (0.45f * nm).coerceIn(0.1f, 0.9f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.HIT_LIGHT, 0.13f * dm) {
            synthImpactLayer(0.13f * dm, 195f * pm, 58f * pm, 620f * pm, 0.72f, (0.42f * nm).coerceIn(0.1f, 0.85f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.HIT_HEAVY, 0.27f * dm) {
            synthImpactLayer(0.27f * dm, 148f * pm, 34f * pm, 480f * pm, 0.94f, (0.62f * nm).coerceIn(0.15f, 0.92f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.BLOCK, 0.13f) {
            synthImpactLayer(0.13f, 440f * pm, 240f * pm, 980f * pm, 0.58f, (0.20f * nm).coerceIn(0.05f, 0.75f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.PERFECT_BLOCK, 0.30f) {
            synthBellChord(0.30f, floatArrayOf(880f * pm, 1320f * pm, 1760f * pm, 2640f * pm), 0.78f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.SPECIAL, 0.34f) {
            synthImpactLayer(0.34f, 340f * pm, 980f * pm, 720f * pm, 0.78f, (0.24f * nm).coerceIn(0.05f, 0.8f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.EX_BURST, 0.36f) {
            synthBellChord(0.36f, floatArrayOf(440f * pm, 660f * pm, 990f * pm, 1320f * pm), 0.84f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.COUNTER_HIT, 0.30f) {
            synthImpactLayer(0.30f, 180f * pm, 42f * pm, 1180f * pm, 0.92f, (0.48f * nm).coerceIn(0.12f, 0.85f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.SIDESTEP, 0.14f) {
            synthNoiseSweep(0.14f, 0.34f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.CLASH, 0.32f) {
            synthBellChord(0.32f, floatArrayOf(660f * pm, 990f * pm, 1480f * pm, 2220f * pm), 0.86f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.ULTIMATE, 0.58f) {
            synthBellChord(0.58f, floatArrayOf(110f * pm, 220f * pm, 440f * pm, 660f * pm, 1100f * pm), 0.90f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.KO_BOOM, 0.72f * dm) {
            synthImpactLayer(0.72f * dm, 128f * pm, 26f * pm, 310f * pm, 0.98f, (0.52f * nm).coerceIn(0.15f, 0.92f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.VICTORY_STING, 0.75f) {
            synthBellChord(0.75f, floatArrayOf(261.63f, 329.63f, 392.0f, 523.25f), 0.84f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.DEFEAT_STING, 0.75f) {
            synthChord(0.75f, floatArrayOf(196.0f, 233.08f, 293.66f), 0.78f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.WALL_BOUNCE, 0.28f) {
            synthImpactLayer(0.28f, 165f * pm, 48f * pm, 560f * pm, 0.90f, (0.58f * nm).coerceIn(0.15f, 0.92f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.CORNER_BREAK, 0.48f) {
            synthImpactLayer(0.48f, 118f * pm, 24f * pm, 820f * pm, 0.98f, (0.72f * nm).coerceIn(0.20f, 0.95f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.GHOST_CHIME, 0.44f) {
            synthBellChord(0.44f, floatArrayOf(523.25f * pm, 659.25f * pm, 987.77f * pm, 1318.5f * pm), 0.76f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.DRIVE_CANCEL, 0.24f) {
            synthBellChord(0.24f, floatArrayOf(440f * pm, 880f * pm, 1320f * pm), 0.88f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.ASSIST_STRIKE, 0.30f) {
            synthNoiseSweep(0.30f, 0.62f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.STAGE_DESTRUCT, 0.62f) {
            synthImpactLayer(0.62f, 92f * pm, 20f * pm, 480f * pm, 0.99f, (0.85f * nm).coerceIn(0.30f, 0.98f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.OVERDRIVE_SURGE, 0.44f) {
            synthBellChord(0.44f, floatArrayOf(220f * pm, 330f * pm, 440f * pm, 659f * pm), 5.5f)
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.ARMOR_CLASH, 0.36f) {
            synthImpactLayer(0.36f, 240f * pm, 62f * pm, 1250f * pm, 0.95f, (0.76f * nm).coerceIn(0.28f, 0.96f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.HAZARD_BLAST, 0.48f) {
            synthImpactLayer(0.48f, 118f * pm, 28f * pm, 680f * pm, 0.92f, (0.82f * nm).coerceIn(0.30f, 0.98f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.PILLAR_BREAK, 0.54f) {
            synthImpactLayer(0.54f, 84f * pm, 22f * pm, 740f * pm, 0.98f, (0.90f * nm).coerceIn(0.35f, 0.99f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.WALL_SPLAT, 0.34f) {
            synthImpactLayer(0.34f, 145f * pm, 36f * pm, 920f * pm, 0.90f, (0.78f * nm).coerceIn(0.30f, 0.96f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.GROUND_BOUNCE, 0.28f) {
            synthImpactLayer(0.28f, 108f * pm, 34f * pm, 420f * pm, 0.85f, (0.64f * nm).coerceIn(0.25f, 0.92f))
        }
        loadCachedSfx(pool, cacheDir, tag, SfxType.CROWD_CHEER, 0.85f) {
            synthCrowdCheer(0.85f)
        }
    }

    private fun synthCrowdCheer(durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(128)
        val out = ShortArray(count)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val env = kotlin.math.sin(t * PI).toFloat().let { it * it }
            val n = Random.nextFloat() * 2f - 1f
            lp1 += 0.14f * (n - lp1)
            lp2 += 0.04f * (n - lp2)
            val shimmer = 0.65f + 0.35f * sin(2.0 * PI * 6.5 * i / sampleRate).toFloat()
            val s = ((lp1 - lp2) * 1.9f * shimmer) * env
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE * 0.52f).toInt().toShort()
        }
        return out
    }

    private fun loadCachedSfx(
        pool: SoundPool,
        cacheDir: File,
        packTag: String,
        type: SfxType,
        durSec: Float,
        synthesize: () -> ShortArray
    ) {
        if (released) return
        val wavFile = File(cacheDir, "v3_${packTag}_${type.name.lowercase()}.wav")
        val expectedBytes = 44L + (sampleRate * durSec).toInt().coerceAtLeast(64) * 2L
        if (wavFile.length() != expectedBytes) {
            writeWavFile(wavFile, synthesize())
        }
        if (released) return
        val sid = pool.load(wavFile.absolutePath, 1)
        if (sid != 0) {
            synchronized(loadedSoundIds) {
                loadedSoundIds[type] = sid
            }
        }
    }

    private fun writeWavFile(file: File, pcm16: ShortArray) {
        val dataBytes = pcm16.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }
        val body = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm16) body.putShort(s)
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(body.array())
        }
    }

    fun playSfx(type: SfxType, comboCount: Int = 0) {
        if (released) return
        val vol = sfxVolume.coerceIn(0f, 1f)
        if (vol <= 0.02f) return
        val pool = soundPool ?: return
        val soundId = synchronized(loadedSoundIds) { loadedSoundIds[type] } ?: return
        if (soundId !in readySoundIds) return
        val comboBoost = if (type == SfxType.HIT_LIGHT || type == SfxType.HIT_HEAVY || type == SfxType.COUNTER_HIT) {
            (comboCount.coerceIn(0, 12) * 0.036f)
        } else {
            0f
        }
        val baseRate = when (type) {
            SfxType.HIT_LIGHT, SfxType.HIT_HEAVY,
            SfxType.WHOOSH_LIGHT, SfxType.WHOOSH_HEAVY,
            SfxType.BLOCK, SfxType.SIDESTEP -> 0.94f + Random.nextFloat() * 0.12f
            else -> 1.0f
        }
        val rate = (baseRate + comboBoost).coerceIn(0.80f, 1.48f)
        // Subtle stereo spread on combat exchanges so hits feel wide instead of flat mono
        val pan = if (type == SfxType.HIT_LIGHT || type == SfxType.HIT_HEAVY || type == SfxType.WHOOSH_LIGHT || type == SfxType.SIDESTEP) {
            (Random.nextFloat() - 0.5f) * 0.22f
        } else {
            0f
        }
        val leftVol = (vol * (1f - pan.coerceAtLeast(0f))).coerceIn(0f, 1f)
        val rightVol = (vol * (1f + pan.coerceAtMost(0f))).coerceIn(0f, 1f)
        try {
            pool.play(soundId, leftVol, rightVol, 1, 0, rate)
        } catch (_: Exception) {
            // Ignore transient pool errors
        }
    }

    /**
     * Plays a hit impact pitched and shaped subtly to match the attacker's weapon/fighting archetype.
     */
    fun playArchetypeHit(
        silhouette: com.example.model.FighterSilhouette,
        heavy: Boolean,
        comboCount: Int = 0
    ) {
        if (released) return
        val vol = sfxVolume.coerceIn(0f, 1f)
        if (vol <= 0.02f) return
        val pool = soundPool ?: return
        val type = if (heavy) SfxType.HIT_HEAVY else SfxType.HIT_LIGHT
        val soundId = synchronized(loadedSoundIds) { loadedSoundIds[type] } ?: return
        if (soundId !in readySoundIds) return
        val archetypeRate = when (silhouette) {
            com.example.model.FighterSilhouette.BLADE_ANDROID,
            com.example.model.FighterSilhouette.CYBER_NINJA -> 1.18f
            com.example.model.FighterSilhouette.TAEKWONDO_DOBOK,
            com.example.model.FighterSilhouette.MUAY_THAI -> 1.08f
            com.example.model.FighterSilhouette.KARATE_GI,
            com.example.model.FighterSilhouette.BARE_BOXER -> 1.0f
            com.example.model.FighterSilhouette.TRIBAL_MMA,
            com.example.model.FighterSilhouette.MECH_BRAWLER -> 0.90f
            com.example.model.FighterSilhouette.ARMORED_WRESTLER,
            com.example.model.FighterSilhouette.WAR_MACHINE -> 0.80f
        }
        val rate = (archetypeRate + comboCount.coerceIn(0, 10) * 0.03f + (Random.nextFloat() - 0.5f) * 0.06f).coerceIn(0.72f, 1.52f)
        try {
            pool.play(soundId, vol, vol, 1, 0, rate)
        } catch (_: Exception) {
        }
    }

    fun announce(text: String) {
        if (released || !announcerEnabled || !ttsReady) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aether_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    @Volatile
    private var lastCrowdCheerMs: Long = 0L

    fun playCrowdCheer(excitement: Float) {
        val now = System.currentTimeMillis()
        if (released || excitement < 0.58f || now - lastCrowdCheerMs < 2400L) return
        val pool = soundPool ?: return
        val soundId = synchronized(loadedSoundIds) { loadedSoundIds[SfxType.CROWD_CHEER] } ?: return
        if (soundId !in readySoundIds) return
        lastCrowdCheerMs = now
        val vol = (sfxVolume * ((excitement - 0.35f) * 0.95f)).coerceIn(0.08f, 0.72f)
        try {
            pool.play(soundId, vol, vol, 0, 0, 0.94f + excitement * 0.14f)
        } catch (_: Exception) {
        }
    }

    fun startCombatMusic() {
        if (released || musicPlaying || !scope.isActive) return
        musicPlaying = true
        musicJob?.cancel()
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                var trackPlaying = false

                val chunk = ShortArray(1024)
                // 4-bar Am -> F -> G -> E7-ish fighting-game progression (audible register on phone speakers)
                val barBass = arrayOf(
                    floatArrayOf(110f, 110f, 130.81f, 146.83f, 110f, 110f, 164.81f, 130.81f),
                    floatArrayOf(87.31f, 87.31f, 110f, 130.81f, 87.31f, 87.31f, 98f, 110f),
                    floatArrayOf(98f, 98f, 123.47f, 146.83f, 98f, 98f, 110f, 123.47f),
                    floatArrayOf(82.41f, 82.41f, 98f, 123.47f, 82.41f, 82.41f, 103.83f, 123.47f)
                )
                val barLead = arrayOf(
                    floatArrayOf(220f, 261.63f, 329.63f, 293.66f, 220f, 392f, 329.63f, 261.63f),
                    floatArrayOf(174.61f, 220f, 261.63f, 329.63f, 261.63f, 220f, 293.66f, 261.63f),
                    floatArrayOf(196f, 246.94f, 293.66f, 392f, 329.63f, 293.66f, 246.94f, 293.66f),
                    floatArrayOf(164.81f, 207.65f, 246.94f, 329.63f, 246.94f, 293.66f, 329.63f, 392f)
                )
                val twoPi = 2.0 * PI
                val invSr = twoPi / sampleRate
                var bassPhase = 0.0
                var leadPhase = 0.0
                var kickPhase = 0.0
                var snarePhase = 0.0
                var sampleIndex = 0L
                var smoothIntensity = musicIntensity.coerceIn(0.25f, 1.0f)
                var smoothWeather = weatherIntensity.coerceIn(0f, 1f)
                var windLp = 0f
                var rainLp = 0f
                var noiseState = 0x1234567

                while (isActive && musicPlaying) {
                    val rawVol = musicVolumeFlow.value
                    if (rawVol <= 0.01f) {
                        if (trackPlaying) {
                            runCatching {
                                track.pause()
                                track.flush()
                            }
                            trackPlaying = false
                        }
                        musicVolumeFlow.first { it > 0.01f }
                        continue
                    }
                    if (!trackPlaying) {
                        track.play()
                        trackPlaying = true
                    }
                    val vol = rawVol * 0.28f
                    val mood = musicMood
                    val activeStepSamples = (sampleRate / mood.stepDivisor).toInt().coerceAtLeast(2200)
                    val targetIntensity = musicIntensity.coerceIn(0.25f, 1.0f)
                    for (i in chunk.indices) {
                        smoothIntensity += (targetIntensity - smoothIntensity) * 0.0008f
                        val fadeIn = (sampleIndex / (sampleRate * 0.35f)).coerceIn(0f, 1f)

                        val totalSteps = sampleIndex / activeStepSamples
                        val bar = ((totalSteps / 8L) % 4L).toInt()
                        val step = (totalSteps % 8L).toInt()
                        val localT = (sampleIndex % activeStepSamples).toFloat() / activeStepSamples

                        val bassFreq = barBass[bar][step]
                        bassPhase += bassFreq * invSr
                        if (bassPhase > twoPi) bassPhase -= twoPi
                        val bassEnv = exp(-localT * (4.5f - smoothIntensity * 1.1f))
                        val bassFund = sin(bassPhase).toFloat()
                        val bassDrive = sin(bassPhase * 2.0).toFloat() * (0.28f * smoothIntensity * mood.bassDriveMult)
                        val bass = (bassFund + bassDrive) * bassEnv * 0.62f

                        val arpFreq = barLead[bar][(step * 2 + (if (localT > 0.5f) 1 else 0)) % 8]
                        leadPhase += arpFreq * invSr
                        if (leadPhase > twoPi) leadPhase -= twoPi
                        val arpEnv = exp(-(localT * 2f % 1f) * 5.0f)
                        val leadHarm = sin(leadPhase * 2.0).toFloat() * (0.18f * smoothIntensity * mood.leadBrightness)
                        val lead = (sin(leadPhase).toFloat() + leadHarm) * arpEnv * (0.22f + 0.12f * smoothIntensity) * mood.leadBrightness

                        val ghostKick = if (smoothIntensity > 0.62f && step == 7 && localT > 0.5f) {
                            exp(-((localT - 0.5f) * 2f) * 18f) * 0.52f
                        } else {
                            0f
                        }
                        val kickEnv = (if (step % 2 == 0) exp(-localT * 14f) else 0f) + ghostKick
                        if (kickEnv > 0.002f) {
                            kickPhase += (48f + 92f * kickEnv) * invSr
                            if (kickPhase > twoPi) kickPhase -= twoPi
                        } else {
                            kickPhase = 0.0
                        }
                        val kick = sin(kickPhase).toFloat() * kickEnv * 0.54f * mood.drumEnergy

                        noiseState = noiseState * 1664525 + 1013904223
                        val white = ((noiseState ushr 16) and 0x7FFF) / 16383.5f - 1f
                        val hatT = (localT * 2f) % 1f
                        val hatEnv = exp(-hatT * 28f)
                        val hatAccent = if (step % 2 == 1) 1.28f else 0.78f
                        val hatGain = ((smoothIntensity - 0.30f) / 0.70f).coerceIn(0f, 1f) * 0.19f * mood.drumEnergy * hatAccent
                        val hat = white * hatEnv * hatGain

                        val snareEnv = if (step % 4 == 2) exp(-localT * 18f) else 0f
                        snarePhase += 195.0 * invSr
                        if (snarePhase > twoPi) snarePhase -= twoPi
                        val snareGain = ((smoothIntensity - 0.44f) / 0.56f).coerceIn(0f, 1f) * 0.25f * mood.drumEnergy
                        val snare = (white * 0.7f + sin(snarePhase).toFloat() * 0.3f) * snareEnv * snareGain

                        // Subtle octave pad breath on downbeats for harmonic depth
                        val padEnv = if (bar % 2 == 0) 0.08f else 0.05f
                        val pad = sin(bassPhase * 4.0).toFloat() * padEnv * (0.35f + 0.65f * smoothIntensity)

                        // Unified procedural wind rush & rain patter synced to arena weatherIntensity
                        smoothWeather += (weatherIntensity.coerceIn(0f, 1f) - smoothWeather) * 0.0005f
                        windLp += 0.032f * (white - windLp)
                        rainLp += 0.28f * (white - rainLp)
                        val gustMod = 0.62f + 0.38f * sin(sampleIndex * (invSr * 0.35)).toFloat()
                        val windBed = windLp * smoothWeather * 0.24f * gustMod
                        val rainPatter = (rainLp - windLp) * ((smoothWeather - 0.25f).coerceAtLeast(0f)) * 0.20f

                        val mixed = ((bass + lead + kick + hat + snare + pad + windBed + rainPatter) * vol * fadeIn).coerceIn(-0.95f, 0.95f)
                        chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                try {
                    track?.let { activeTrack ->
                        val playState = activeTrack.playState
                        if (playState == AudioTrack.PLAYSTATE_PLAYING || playState == AudioTrack.PLAYSTATE_PAUSED) {
                            activeTrack.stop()
                        }
                        activeTrack.release()
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopCombatMusic() {
        musicPlaying = false
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        released = true
        stopCombatMusic()
        ttsReady = false
        scope.cancel()
        val poolToRelease = soundPool
        soundPool = null
        readySoundIds.clear()
        synchronized(loadedSoundIds) { loadedSoundIds.clear() }
        try {
            poolToRelease?.release()
        } catch (_: Exception) {
        }
        val ttsToRelease = tts
        tts = null
        try {
            ttsToRelease?.stop()
            ttsToRelease?.shutdown()
        } catch (_: Exception) {
        }
    }

    private fun synthTone(
        durSec: Float,
        fStart: Float,
        fEnd: Float,
        amp: Float,
        noise: Float
    ): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(64)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val freq = fStart + (fEnd - fStart) * u
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-u * 4.2f)
            val n = (Random.nextFloat() * 2f - 1f) * noise
            val s = (sin(phase).toFloat() * (1f - noise) + n) * env * amp
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthNoiseSweep(durSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(64)
        val out = ShortArray(count)
        var lp = 0f
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val env = sin(u * PI.toFloat())
            val raw = Random.nextFloat() * 2f - 1f
            lp = lp * 0.7f + raw * 0.3f
            out[i] = ((lp * env * amp).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthChord(durSec: Float, freqs: FloatArray, amp: Float): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(64)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val env = exp(-u * 3.5f)
            var sum = 0f
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t).toFloat()
            }
            val s = (sum / freqs.size) * env * amp
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /** Multi-layer impact combining sub-bass body drop, mid transient crack, and decaying noise snap. */
    private fun synthImpactLayer(
        durSec: Float,
        subStart: Float,
        subEnd: Float,
        snapFreq: Float,
        amp: Float,
        noise: Float
    ): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(64)
        val out = ShortArray(count)
        var subPhase = 0.0
        var snapPhase = 0.0
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val freq = subStart + (subEnd - subStart) * (u * (2f - u))
            subPhase += 2.0 * PI * freq / sampleRate
            snapPhase += 2.0 * PI * snapFreq * (1f - u * 0.45f) / sampleRate
            val bodyEnv = exp(-u * 4.4f)
            val snapEnv = exp(-u * 22.0f)
            val noiseEnv = exp(-u * 13.5f)
            val body = sin(subPhase).toFloat() * bodyEnv * 0.72f
            val crack = sin(snapPhase).toFloat() * snapEnv * 0.46f
            val grit = (Random.nextFloat() * 2f - 1f) * noise * noiseEnv
            val raw = (body + crack + grit) * amp
            // Gentle cubic soft-clip keeps layered punches loud without harsh digital clipping
            val clamped = raw.coerceIn(-1.2f, 1.2f)
            val soft = clamped - (clamped * clamped * clamped) * 0.22f
            out[i] = (soft.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /** Harmonic shimmer chord for parries, clashes, EX bursts, and ultimates. */
    private fun synthBellChord(durSec: Float, freqs: FloatArray, amp: Float): ShortArray {
        val count = (sampleRate * durSec).toInt().coerceAtLeast(64)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val env = exp(-u * 3.1f)
            val shimmerEnv = exp(-u * 7.8f)
            var sum = 0f
            for (k in freqs.indices) {
                val f = freqs[k]
                val wt = if (k >= freqs.size - 1) shimmerEnv * 0.65f else env
                sum += sin(2.0 * PI * f * t).toFloat() * wt
            }
            val s = (sum / freqs.size) * 1.18f * amp
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
