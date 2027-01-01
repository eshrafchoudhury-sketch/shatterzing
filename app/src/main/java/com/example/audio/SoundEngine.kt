package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% local procedural sound effects synthesizer (zero external audio files, zero API cost).
 * Generates short 16-bit mono PCM WAV clips in cacheDir and plays them with low-latency SoundPool.
 */
class SoundEngine(context: Context) {
    private val sampleRate = 22050
    private val cacheDir = File(context.cacheDir, "blitz_sfx").apply { mkdirs() }

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds = mutableMapOf<Effect, Int>()
    @Volatile
    var isMuted: Boolean = false

    enum class Effect {
        PISTOL,
        SHOTGUN,
        LASER,
        SHATTER,
        GOLD_SHATTER,
        COIN,
        MISS,
        LAUNCH,
        UPGRADE,
        TICK,
        LEVEL_CLEAR,
        VICTORY,
        DEFEAT,
    }

    init {
        generateAndLoad(Effect.PISTOL, synthPistol())
        generateAndLoad(Effect.SHOTGUN, synthShotgun())
        generateAndLoad(Effect.LASER, synthLaser())
        generateAndLoad(Effect.SHATTER, synthShatter())
        generateAndLoad(Effect.GOLD_SHATTER, synthGoldShatter())
        generateAndLoad(Effect.COIN, synthCoin())
        generateAndLoad(Effect.MISS, synthMiss())
        generateAndLoad(Effect.LAUNCH, synthLaunch())
        generateAndLoad(Effect.UPGRADE, synthUpgrade())
        generateAndLoad(Effect.TICK, synthTick())
        generateAndLoad(Effect.LEVEL_CLEAR, synthLevelClear())
        generateAndLoad(Effect.VICTORY, synthVictory())
        generateAndLoad(Effect.DEFEAT, synthDefeat())
    }

    fun play(effect: Effect, volume: Float = 0.8f, pitchRate: Float = 1.0f) {
        if (isMuted) return
        val id = soundIds[effect] ?: return
        soundPool.play(id, volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f), 1, 0, pitchRate.coerceIn(0.6f, 1.8f))
    }

    fun release() {
        soundPool.release()
    }

    private fun generateAndLoad(effect: Effect, samples: ShortArray) {
        try {
            val file = File(cacheDir, "${effect.name.lowercase()}.wav")
            writeWav(file, samples, sampleRate)
            soundIds[effect] = soundPool.load(file.absolutePath, 1)
        } catch (_: Exception) {
            // Silently ignore if audio file write fails on constrained environments
        }
    }

    private fun synth(durationSec: Double, generator: (t: Double, progress: Double) -> Double): ShortArray {
        val count = (durationSec * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val v = generator(t, p).coerceIn(-1.0, 1.0)
            out[i] = (v * 32000.0).toInt().toShort()
        }
        return out
    }

    private fun synthPistol(): ShortArray {
        val rng = Random(11)
        return synth(0.14) { t, _ ->
            val envNoise = exp(-t * 38.0)
            val envBody = exp(-t * 26.0)
            val freq = 260.0 * exp(-t * 14.0) + 70.0
            val crack = (rng.nextDouble() * 2.0 - 1.0) * envNoise * 0.72
            val thump = sin(2.0 * PI * freq * t) * envBody * 0.65
            crack + thump
        }
    }

    private fun synthShotgun(): ShortArray {
        val rng = Random(22)
        return synth(0.28) { t, _ ->
            val envNoise = exp(-t * 14.0)
            val envLow = exp(-t * 12.0)
            val freq = 140.0 * exp(-t * 9.0) + 42.0
            val roar = (rng.nextDouble() * 2.0 - 1.0) * envNoise * 0.78
            val boom = sin(2.0 * PI * freq * t) * envLow * 0.72
            (roar + boom).coerceIn(-1.0, 1.0)
        }
    }

    private fun synthLaser(): ShortArray {
        return synth(0.15) { t, _ ->
            val env = exp(-t * 18.0)
            val freq = 1480.0 * exp(-t * 15.0) + 210.0
            val s1 = sin(2.0 * PI * freq * t)
            val s2 = sin(4.0 * PI * freq * t) * 0.35
            (s1 + s2) * env * 0.55
        }
    }

    private fun synthShatter(): ShortArray {
        val rng = Random(33)
        return synth(0.19) { t, _ ->
            val env = exp(-t * 18.0)
            val highClick = (rng.nextDouble() * 2.0 - 1.0) * env * 0.65
            val ring1 = sin(2.0 * PI * 1950.0 * t) * exp(-t * 32.0) * 0.25
            val ring2 = sin(2.0 * PI * 2840.0 * t) * exp(-t * 40.0) * 0.18
            highClick + ring1 + ring2
        }
    }

    private fun synthGoldShatter(): ShortArray {
        return synth(0.36) { t, _ ->
            val n1 = sin(2.0 * PI * 880.0 * t) * exp(-t * 10.0) * 0.36
            val n2 = if (t > 0.05) sin(2.0 * PI * 1174.66 * (t - 0.05)) * exp(-(t - 0.05) * 9.0) * 0.34 else 0.0
            val n3 = if (t > 0.10) sin(2.0 * PI * 1567.98 * (t - 0.10)) * exp(-(t - 0.10) * 7.0) * 0.36 else 0.0
            n1 + n2 + n3
        }
    }

    private fun synthCoin(): ShortArray {
        return synth(0.18) { t, _ ->
            val f = if (t < 0.06) 987.77 else 1318.51
            val localT = if (t < 0.06) t else t - 0.06
            sin(2.0 * PI * f * t) * exp(-localT * 18.0) * 0.45
        }
    }

    private fun synthMiss(): ShortArray {
        return synth(0.28) { t, _ ->
            val freq = 185.0 - 55.0 * (t / 0.28)
            val env = exp(-t * 7.5)
            (sin(2.0 * PI * freq * t) * 0.65 + sin(2.0 * PI * freq * 2.0 * t) * 0.25) * env * 0.55
        }
    }

    private fun synthLaunch(): ShortArray {
        return synth(0.10) { t, _ ->
            val freq = 120.0 + 360.0 * (t / 0.10)
            sin(2.0 * PI * freq * t) * exp(-t * 22.0) * 0.35
        }
    }

    private fun synthUpgrade(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        return synth(0.42) { t, _ ->
            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val start = idx * 0.075
                if (t >= start) {
                    val lt = t - start
                    sum += sin(2.0 * PI * freq * lt) * exp(-lt * 10.0) * 0.28
                }
            }
            sum
        }
    }

    private fun synthTick(): ShortArray {
        return synth(0.06) { t, _ ->
            sin(2.0 * PI * 920.0 * t) * exp(-t * 55.0) * 0.38
        }
    }

    private fun synthLevelClear(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        return synth(0.65) { t, _ ->
            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val start = idx * 0.11
                if (t >= start) {
                    val lt = t - start
                    sum += (sin(2.0 * PI * freq * lt) * 0.32 + sin(4.0 * PI * freq * lt) * 0.1) * exp(-lt * 5.0)
                }
            }
            sum
        }
    }

    private fun synthVictory(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51)
        return synth(0.85) { t, _ ->
            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val start = idx * 0.10
                if (t >= start) {
                    val lt = t - start
                    sum += (sin(2.0 * PI * freq * lt) * 0.28 + sin(3.0 * PI * freq * lt) * 0.08) * exp(-lt * 4.0)
                }
            }
            sum
        }
    }

    private fun synthDefeat(): ShortArray {
        val notes = doubleArrayOf(392.0, 349.23, 311.13, 261.63)
        return synth(0.75) { t, _ ->
            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val start = idx * 0.14
                if (t >= start) {
                    val lt = t - start
                    sum += sin(2.0 * PI * freq * lt) * exp(-lt * 5.5) * 0.32
                }
            }
            sum
        }
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        val byteDataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + byteDataSize)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat PCM
        header.putShort(1) // Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2) // ByteRate
        header.putShort(2) // BlockAlign
        header.putShort(16) // BitsPerSample
        header.put("data".toByteArray())
        header.putInt(byteDataSize)

        val pcmBuffer = ByteBuffer.allocate(byteDataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBuffer.putShort(s)
        }

        val stream = ByteArrayOutputStream(44 + byteDataSize)
        stream.write(header.array())
        stream.write(pcmBuffer.array())
        FileOutputStream(file).use { it.write(stream.toByteArray()) }
    }
}
