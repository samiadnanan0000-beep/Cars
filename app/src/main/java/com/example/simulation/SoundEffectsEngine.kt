package com.example.simulation

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

class SoundEffectsEngine {
    @Volatile
    var enabled: Boolean = true

    private var engineTrack: AudioTrack? = null
    private var running = false
    private var thread: Thread? = null

    @Volatile
    private var currentRpm = 0f

    @Volatile
    private var currentEngineOn = false

    @Volatile
    private var indicatorActive = false

    private var lastBlinkState = false

    fun start() {
        if (running) return
        running = true
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        engineTrack = track
        runCatching { track.play() }

        thread = Thread {
            val buf = ShortArray(512)
            var phase1 = 0.0
            var phase2 = 0.0
            var clickSamplesRemaining = 0
            while (running) {
                if (!enabled) {
                    Thread.sleep(60)
                    continue
                }
                if (indicatorActive && clickSamplesRemaining == 0) {
                    // Checked by external toggle edge
                }
                val baseFreq = if (currentEngineOn) {
                    36.0 + (currentRpm.coerceIn(700f, 6500f) / 6500.0) * 115.0
                } else {
                    0.0
                }
                for (i in buf.indices) {
                    var sample = 0.0
                    if (baseFreq > 0.0) {
                        phase1 += 2.0 * PI * baseFreq / sampleRate
                        phase2 += 2.0 * PI * (baseFreq * 2.0) / sampleRate
                        sample += (sin(phase1) * 0.55 + sin(phase2) * 0.25) * 0.14
                    }
                    if (clickSamplesRemaining > 0) {
                        sample += sin(clickSamplesRemaining * 0.45) * 0.28
                        clickSamplesRemaining--
                    }
                    buf[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
                runCatching { track.write(buf, 0, buf.size) }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun updateTelemetry(engineOn: Boolean, rpm: Float, indicatorBlinkOn: Boolean, anyIndicator: Boolean) {
        currentEngineOn = engineOn
        currentRpm = rpm
        indicatorActive = anyIndicator && indicatorBlinkOn
        lastBlinkState = indicatorBlinkOn
    }

    fun playAlertChime() {
        if (!enabled) return
        Thread {
            runCatching {
                val sr = 22050
                val count = sr / 6
                val buf = ShortArray(count)
                for (i in 0 until count) {
                    val env = 1.0 - (i.toDouble() / count)
                    val freq = if (i < count / 2) 660.0 else 520.0
                    buf[i] = (sin(2.0 * PI * freq * i / sr) * env * 0.30 * Short.MAX_VALUE).toInt().toShort()
                }
                val t = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                t.write(buf, 0, buf.size)
                t.play()
                Thread.sleep(220)
                t.release()
            }
        }.start()
    }

    fun stop() {
        running = false
        runCatching {
            engineTrack?.stop()
            engineTrack?.release()
        }
        engineTrack = null
    }
}
