package com.shariq.greenpathmaze

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlin.math.sin

class SoundManager {
    var isSoundEnabled = true
    private var isMusicRunning = false
    private var musicThread: Thread? = null
    private var toneGen: ToneGenerator? = null

    private fun getToneGenerator(): ToneGenerator? {
        if (toneGen == null) {
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 75)
            } catch (_: Throwable) {
                toneGen = null
            }
        }
        return toneGen
    }

    fun startBackgroundMusic() {
        if (isMusicRunning || !isSoundEnabled) return
        isMusicRunning = true
        musicThread = Thread {
            val notes = doubleArrayOf(261.63, 329.63, 392.00, 329.63, 293.66, 349.23, 440.00, 349.23)
            var index = 0
            while (isMusicRunning && isSoundEnabled) {
                playSoftNote(notes[index % notes.size], 350, 0.06)
                index++
                try {
                    Thread.sleep(450)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        musicThread?.start()
    }

    fun stopBackgroundMusic() {
        isMusicRunning = false
        musicThread?.interrupt()
        musicThread = null
    }

    fun playStepTone() {
        if (!isSoundEnabled) return
        try {
            getToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 20)
        } catch (_: Throwable) {}
    }

    fun playCrashTone() {
        if (!isSoundEnabled) return
        Thread {
            playSoftNote(150.0, 220, 0.30)
            playSoftNote(110.0, 280, 0.30)
        }.start()
    }

    fun playWinTone() {
        if (!isSoundEnabled) return
        Thread {
            playSoftNote(523.25, 110, 0.25)
            playSoftNote(659.25, 110, 0.25)
            playSoftNote(783.99, 140, 0.25)
            playSoftNote(1046.50, 260, 0.30)
        }.start()
    }

    private fun playSoftNote(freqHz: Double, durationMs: Int, volume: Double) {
        var audioTrack: AudioTrack? = null
        try {
            val sampleRate = 22050
            val numSamples = (durationMs * sampleRate) / 1000
            val samples = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val angle = 2.0 * Math.PI * i / (sampleRate / freqHz)
                val envelope = if (i > numSamples - 400) (numSamples - i) / 400.0 else 1.0
                samples[i] = (sin(angle) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
            }
            val bufferSize = samples.size * 2
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (bufferSize < minBuffer) return

            audioTrack = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                bufferSize,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
        } catch (_: Throwable) {
        } finally {
            try {
                audioTrack?.stop()
                audioTrack?.release()
            } catch (_: Throwable) {}
        }
    }

    fun release() {
        stopBackgroundMusic()
        try {
            toneGen?.release()
            toneGen = null
        } catch (_: Throwable) {}
    }
}
