package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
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
    DEFEAT_STING
}

class CombatAudioEngine(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val appContext = context.applicationContext

    private var soundPool: SoundPool? = null
    private val loadedSoundIds = HashMap<SfxType, Int>()

    @Volatile
    var sfxVolume: Float = 0.85f

    @Volatile
    var musicVolume: Float = 0.55f

    @Volatile
    var musicIntensity: Float = 0.35f

    @Volatile
    var announcerEnabled: Boolean = true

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
            delay(400L)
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
                            inst.setPitch(0.86f)
                            inst.setSpeechRate(1.06f)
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
                        engine.setPitch(0.86f)
                        engine.setSpeechRate(1.06f)
                        ttsReady = true
                    }
                }
            } catch (e: Exception) {
                Log.w("CombatAudioEngine", "TTS init unavailable", e)
            }
        }
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build()
            soundPool = pool

            scope.launch(Dispatchers.IO) {
                val cacheDir = File(appContext.cacheDir, "sfx_bank").apply { mkdirs() }
                loadCachedSfx(pool, cacheDir, SfxType.UI_CLICK, 0.055f) { synthTone(0.055f, 780f, 1120f, 0.35f, noise = 0.05f) }
                loadCachedSfx(pool, cacheDir, SfxType.WHOOSH_LIGHT, 0.11f) { synthNoiseSweep(0.11f, 0.25f) }
                loadCachedSfx(pool, cacheDir, SfxType.WHOOSH_HEAVY, 0.18f) { synthTone(0.18f, 240f, 95f, 0.40f, noise = 0.45f) }
                loadCachedSfx(pool, cacheDir, SfxType.HIT_LIGHT, 0.12f) { synthTone(0.12f, 210f, 65f, 0.65f, noise = 0.45f) }
                loadCachedSfx(pool, cacheDir, SfxType.HIT_HEAVY, 0.24f) { synthTone(0.24f, 160f, 38f, 0.88f, noise = 0.65f) }
                loadCachedSfx(pool, cacheDir, SfxType.BLOCK, 0.13f) { synthTone(0.13f, 520f, 340f, 0.55f, noise = 0.2f) }
                loadCachedSfx(pool, cacheDir, SfxType.PERFECT_BLOCK, 0.26f) { synthChord(0.26f, floatArrayOf(880f, 1320f, 1760f), 0.72f) }
                loadCachedSfx(pool, cacheDir, SfxType.SPECIAL, 0.32f) { synthTone(0.32f, 320f, 980f, 0.72f, noise = 0.22f) }
                loadCachedSfx(pool, cacheDir, SfxType.EX_BURST, 0.34f) { synthChord(0.34f, floatArrayOf(440f, 660f, 990f, 1320f), 0.78f) }
                loadCachedSfx(pool, cacheDir, SfxType.COUNTER_HIT, 0.28f) { synthChord(0.28f, floatArrayOf(220f, 587f, 1174f), 0.82f) }
                loadCachedSfx(pool, cacheDir, SfxType.SIDESTEP, 0.14f) { synthNoiseSweep(0.14f, 0.32f) }
                loadCachedSfx(pool, cacheDir, SfxType.CLASH, 0.30f) { synthChord(0.30f, floatArrayOf(660f, 990f, 1480f, 2093f), 0.80f) }
                loadCachedSfx(pool, cacheDir, SfxType.ULTIMATE, 0.55f) { synthChord(0.55f, floatArrayOf(110f, 220f, 440f, 660f), 0.85f) }
                loadCachedSfx(pool, cacheDir, SfxType.KO_BOOM, 0.65f) { synthTone(0.65f, 120f, 28f, 0.95f, noise = 0.50f) }
                loadCachedSfx(pool, cacheDir, SfxType.VICTORY_STING, 0.75f) { synthChord(0.75f, floatArrayOf(261.63f, 329.63f, 392.0f, 523.25f), 0.82f) }
                loadCachedSfx(pool, cacheDir, SfxType.DEFEAT_STING, 0.75f) { synthChord(0.75f, floatArrayOf(196.0f, 233.08f, 293.66f), 0.76f) }
            }
        } catch (e: Exception) {
            Log.w("CombatAudioEngine", "SoundPool init unavailable", e)
        }
    }

    private fun loadCachedSfx(
        pool: SoundPool,
        cacheDir: File,
        type: SfxType,
        durSec: Float,
        synthesize: () -> ShortArray
    ) {
        if (released) return
        val wavFile = File(cacheDir, "v1_${type.name.lowercase()}.wav")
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

    fun playSfx(type: SfxType) {
        val vol = sfxVolume.coerceIn(0f, 1f)
        if (vol <= 0.02f) return
        val pool = soundPool ?: return
        val soundId = synchronized(loadedSoundIds) { loadedSoundIds[type] } ?: return
        val rate = when (type) {
            SfxType.HIT_LIGHT, SfxType.HIT_HEAVY,
            SfxType.WHOOSH_LIGHT, SfxType.WHOOSH_HEAVY,
            SfxType.BLOCK, SfxType.SIDESTEP -> 0.94f + Random.nextFloat() * 0.12f
            else -> 1.0f
        }
        try {
            pool.play(soundId, vol, vol, 1, 0, rate)
        } catch (_: Exception) {
            // Ignore transient pool errors
        }
    }

    fun announce(text: String) {
        if (released || !announcerEnabled || !ttsReady) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aether_${System.currentTimeMillis()}")
        } catch (_: Exception) {
        }
    }

    fun startCombatMusic() {
        if (musicPlaying || !scope.isActive) return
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
                track.play()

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
                val stepSamples = sampleRate / 4 // 120 BPM 8th notes
                var smoothIntensity = musicIntensity.coerceIn(0.25f, 1.0f)
                var noiseState = 0x1234567

                while (isActive && musicPlaying) {
                    val rawVol = musicVolume.coerceIn(0f, 1f)
                    if (rawVol <= 0.01f) {
                        delay(80L)
                        continue
                    }
                    val vol = rawVol * 0.28f
                    val targetIntensity = musicIntensity.coerceIn(0.25f, 1.0f)
                    for (i in chunk.indices) {
                        smoothIntensity += (targetIntensity - smoothIntensity) * 0.0008f
                        val fadeIn = (sampleIndex / (sampleRate * 0.35f)).coerceIn(0f, 1f)

                        val totalSteps = sampleIndex / stepSamples
                        val bar = ((totalSteps / 8L) % 4L).toInt()
                        val step = (totalSteps % 8L).toInt()
                        val localT = (sampleIndex % stepSamples).toFloat() / stepSamples

                        val bassFreq = barBass[bar][step]
                        bassPhase += bassFreq * invSr
                        if (bassPhase > twoPi) bassPhase -= twoPi
                        val bassEnv = exp(-localT * (4.5f - smoothIntensity * 1.1f))
                        val bassFund = sin(bassPhase).toFloat()
                        val bassDrive = sin(bassPhase * 2.0).toFloat() * (0.28f * smoothIntensity)
                        val bass = (bassFund + bassDrive) * bassEnv * 0.62f

                        val arpFreq = barLead[bar][(step * 2 + (if (localT > 0.5f) 1 else 0)) % 8]
                        leadPhase += arpFreq * invSr
                        if (leadPhase > twoPi) leadPhase -= twoPi
                        val arpEnv = exp(-(localT * 2f % 1f) * 5.0f)
                        val leadHarm = sin(leadPhase * 2.0).toFloat() * (0.18f * smoothIntensity)
                        val lead = (sin(leadPhase).toFloat() + leadHarm) * arpEnv * (0.22f + 0.12f * smoothIntensity)

                        val kickEnv = if (step % 2 == 0) exp(-localT * 14f) else 0f
                        if (kickEnv > 0.002f) {
                            kickPhase += (48f + 90f * kickEnv) * invSr
                            if (kickPhase > twoPi) kickPhase -= twoPi
                        } else {
                            kickPhase = 0.0
                        }
                        val kick = sin(kickPhase).toFloat() * kickEnv * 0.54f

                        noiseState = noiseState * 1664525 + 1013904223
                        val white = ((noiseState ushr 16) and 0x7FFF) / 16383.5f - 1f
                        val hatT = (localT * 2f) % 1f
                        val hatEnv = exp(-hatT * 28f)
                        val hatGain = ((smoothIntensity - 0.32f) / 0.68f).coerceIn(0f, 1f) * 0.18f
                        val hat = white * hatEnv * hatGain

                        val snareEnv = if (step % 4 == 2) exp(-localT * 18f) else 0f
                        snarePhase += 195.0 * invSr
                        if (snarePhase > twoPi) snarePhase -= twoPi
                        val snareGain = ((smoothIntensity - 0.45f) / 0.55f).coerceIn(0f, 1f) * 0.24f
                        val snare = (white * 0.7f + sin(snarePhase).toFloat() * 0.3f) * snareEnv * snareGain

                        val mixed = ((bass + lead + kick + hat + snare) * vol * fadeIn).coerceIn(-0.95f, 0.95f)
                        chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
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
}
