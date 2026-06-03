package com.yusufpolat.target.ui.zen

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Faz tamamlandığında çalınan programatik sinüs tonu.
 * Dosya varlığı gerektirmez; [AudioTrack] ile arka planda üretilir ve oynatılır.
 * Ses seviyesi cihazın alarm akışına ([AudioManager.STREAM_ALARM]) bağlıdır.
 */
object PomodoroSoundPlayer {

    private const val SAMPLE_RATE = 44_100
    private const val FADE_IN_MS = 50
    private const val HOLD_MS = 300
    private const val FADE_OUT_MS = 200
    private val TOTAL_MS = FADE_IN_MS + HOLD_MS + FADE_OUT_MS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Odak fazı bitti — 440 Hz */
    fun playWorkPhaseComplete(context: Context) {
        play(context, frequencyHz = 440.0)
    }

    /** Mola fazı bitti — 528 Hz (yumuşak “bell”) */
    fun playBreakPhaseComplete(context: Context) {
        play(context, frequencyHz = 528.0)
    }

    private fun play(context: Context, frequencyHz: Double) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { playToneBlocking(appContext, frequencyHz) }
        }
    }

    private fun playToneBlocking(context: Context, frequencyHz: Double) {
        val samples = synthesizeTone(frequencyHz)
        val bufferSize = samples.size * 2

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setLegacyStreamType(AudioManager.STREAM_ALARM)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(samples, 0, samples.size)
        audioTrack.play()
        try {
            Thread.sleep(TOTAL_MS.toLong() + 40L)
        } finally {
            runCatching {
                audioTrack.stop()
                audioTrack.release()
            }
        }
    }

    /**
     * Zarf: 50 ms fade-in → 300 ms tam genlik → 200 ms fade-out (~550 ms).
     */
    internal fun synthesizeTone(frequencyHz: Double): ShortArray {
        val totalSamples = (SAMPLE_RATE * TOTAL_MS / 1000.0).toInt()
        val fadeInSamples = (SAMPLE_RATE * FADE_IN_MS / 1000.0).toInt().coerceAtLeast(1)
        val holdEndSample = (SAMPLE_RATE * (FADE_IN_MS + HOLD_MS) / 1000.0).toInt()
        val fadeOutSamples = (SAMPLE_RATE * FADE_OUT_MS / 1000.0).toInt().coerceAtLeast(1)

        val audioManagerScale = 0.35
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = sin(2.0 * PI * frequencyHz * t)
            val envelope = when {
                i < fadeInSamples -> i.toDouble() / fadeInSamples
                i < holdEndSample -> 1.0
                else -> 1.0 - ((i - holdEndSample).toDouble() / fadeOutSamples).coerceIn(0.0, 1.0)
            }
            val sample = (wave * envelope * audioManagerScale * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
