package com.example.ballsort.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    PICK,
    DROP,
    INVALID,
    UNDO,
    TUBE_COMPLETE,
    LEVEL_WIN
}

class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundPool: SoundPool
    private val soundIds = ConcurrentHashMap<SoundEffect, Int>()

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var released: Boolean = false

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()

        scope.launch {
            prepareSounds()
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun play(effect: SoundEffect) {
        if (!enabled || released) return
        val id = soundIds[effect] ?: return
        soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun release() {
        released = true
        scope.cancel()
        soundPool.release()
    }

    private fun prepareSounds() {
        val cacheDir = File(appContext.cacheDir, "ballsort_sfx_v1").apply { mkdirs() }
        for (effect in SoundEffect.entries) {
            if (released) return
            val wavFile = File(cacheDir, "${effect.name.lowercase()}.wav")
            if (!wavFile.exists() || wavFile.length() == 0L) {
                val samples = synthesizeEffect(effect)
                writeWavFile(wavFile, samples)
            }
            val loadedId = soundPool.load(wavFile.absolutePath, 1)
            soundIds[effect] = loadedId
        }
    }

    private fun synthesizeEffect(effect: SoundEffect): ShortArray {
        return when (effect) {
            SoundEffect.PICK -> synthesizeSweep(
                startFreq = 420.0,
                endFreq = 680.0,
                durationMs = 75,
                volume = 0.45
            )
            SoundEffect.DROP -> synthesizeSweep(
                startFreq = 540.0,
                endFreq = 360.0,
                durationMs = 95,
                volume = 0.55
            )
            SoundEffect.INVALID -> synthesizeSweep(
                startFreq = 180.0,
                endFreq = 125.0,
                durationMs = 115,
                volume = 0.45
            )
            SoundEffect.UNDO -> synthesizeSweep(
                startFreq = 500.0,
                endFreq = 340.0,
                durationMs = 65,
                volume = 0.38
            )
            SoundEffect.TUBE_COMPLETE -> synthesizeArpeggio(
                frequencies = doubleArrayOf(523.25, 659.25, 783.99),
                noteDurationMs = 85,
                volume = 0.5
            )
            SoundEffect.LEVEL_WIN -> synthesizeArpeggio(
                frequencies = doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
                noteDurationMs = 115,
                volume = 0.55
            )
        }
    }

    private fun synthesizeSweep(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / totalSamples
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
            val decay = exp(-4.5 * t)
            val sample = (sin(phase) + 0.25 * sin(phase * 2.0)) * attack * decay * volume
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        frequencies: DoubleArray,
        noteDurationMs: Int,
        volume: Double
    ): ShortArray {
        val perNote = (SAMPLE_RATE * noteDurationMs) / 1000
        val tail = (SAMPLE_RATE * 140) / 1000
        val totalSamples = perNote * frequencies.size + tail
        val mix = DoubleArray(totalSamples)

        frequencies.forEachIndexed { noteIdx, freq ->
            val startOffset = noteIdx * perNote
            val noteLength = perNote + tail
            for (i in 0 until noteLength) {
                val pos = startOffset + i
                if (pos >= totalSamples) break
                val seconds = i.toDouble() / SAMPLE_RATE
                val t = i.toDouble() / noteLength
                val attack = (i / (SAMPLE_RATE * 0.006)).coerceAtMost(1.0)
                val decay = exp(-5.0 * t)
                val wave = sin(2.0 * PI * freq * seconds) + 0.2 * sin(4.0 * PI * freq * seconds)
                mix[pos] += wave * attack * decay * volume
            }
        }

        return ShortArray(totalSamples) { idx ->
            (mix[idx].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWavFile(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            pcmBuffer.putShort(sample)
        }

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            fos.write(pcmBuffer.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
    }
}
