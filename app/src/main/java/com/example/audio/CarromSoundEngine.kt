package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class CarromSoundEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    private val clackBuffer: ShortArray = buildClackSample(freqA = 1150.0, freqB = 2350.0, durationMs = 45)
    private val wallBuffer: ShortArray = buildClackSample(freqA = 340.0, freqB = 620.0, durationMs = 55)
    private val pocketBuffer: ShortArray = buildPocketSample()
    private val winBuffer: ShortArray = buildWinSample()

    private var lastClackTimeMs = 0L

    fun playClack(intensity: Float) {
        val now = System.currentTimeMillis()
        if (now - lastClackTimeMs < 35L) return
        lastClackTimeMs = now
        val gain = intensity.coerceIn(0.15f, 1.0f)
        playBuffer(clackBuffer, gain)
    }

    fun playWallHit(intensity: Float) {
        val now = System.currentTimeMillis()
        if (now - lastClackTimeMs < 45L) return
        lastClackTimeMs = now
        val gain = (intensity * 0.8f).coerceIn(0.12f, 0.85f)
        playBuffer(wallBuffer, gain)
    }

    fun playPocket() {
        playBuffer(pocketBuffer, 0.9f)
    }

    fun playWin() {
        playBuffer(winBuffer, 0.85f)
    }

    private fun playBuffer(samples: ShortArray, gain: Float) {
        executor.execute {
            try {
                val scaled = ShortArray(samples.size) { idx ->
                    (samples[idx] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val byteCount = scaled.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(scaled, 0, scaled.size)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio errors on headless/restricted environments
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun buildClackSample(freqA: Double, freqB: Double, durationMs: Int): ShortArray {
        val count = sampleRate * durationMs / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 95.0)
            val wave = 0.65 * sin(2.0 * PI * freqA * t) + 0.35 * sin(2.0 * PI * freqB * t)
            (wave * env * Short.MAX_VALUE * 0.7).toInt().toShort()
        }
    }

    private fun buildPocketSample(): ShortArray {
        val count = sampleRate * 140 / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            val freq = 260.0 - 110.0 * (i.toDouble() / count)
            val wave = 0.75 * sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * (freq * 1.9) * t)
            (wave * env * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
    }

    private fun buildWinSample(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val noteLen = sampleRate * 120 / 1000
        val total = noteLen * notes.size
        return ShortArray(total) { i ->
            val noteIdx = (i / noteLen).coerceAtMost(notes.lastIndex)
            val localT = (i % noteLen).toDouble() / sampleRate
            val env = exp(-localT * 9.0)
            val wave = sin(2.0 * PI * notes[noteIdx] * localT)
            (wave * env * Short.MAX_VALUE * 0.5).toInt().toShort()
        }
    }
}
