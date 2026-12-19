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
    private val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 85)

    // हल्का और सुकून देने वाला बैकग्राउंड म्यूजिक लूप
    fun startBackgroundMusic() {
        if (isMusicRunning || !isSoundEnabled) return
        isMusicRunning = true
        musicThread = Thread {
            val notes = doubleArrayOf(261.63, 329.63, 392.00, 329.63, 293.66, 349.23, 440.00, 349.23)
            var index = 0
            while (isMusicRunning && isSoundEnabled) {
                playSoftNote(notes[index % notes.size], 380, 0.08)
                index++
                try {
                    Thread.sleep(420)
                } catch (e: InterruptedException) {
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

    // टच करके आगे बढ़ने पर हल्की टोन
    fun playStepTone() {
        if (!isSoundEnabled) return
        try {
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
        } catch (_: Exception) {}
    }

    // दीवार या बंद रास्ते से टकराने (Red Stop) पर अलर्ट टोन
    fun playCrashTone() {
        if (!isSoundEnabled) return
        Thread {
            playSoftNote(150.0, 250, 0.35)
            playSoftNote(110.0, 300, 0.35)
        }.start()
    }

    // सही मुंह से बाहर निकलने (Level Win) पर जीत की धुन
    fun playWinTone() {
        if (!isSoundEnabled) return
        Thread {
            playSoftNote(523.25, 120, 0.30) // C5
            playSoftNote(659.25, 120, 0.30) // E5
            playSoftNote(783.99, 150, 0.30) // G5
            playSoftNote(1046.50, 300, 0.35) // C6
        }.start()
    }

    private fun playSoftNote(freqHz: Double, durationMs: Int, volume: Double) {
        try {
            val sampleRate = 22050
            val numSamples = (durationMs * sampleRate) / 1000
            val samples = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val angle = 2.0 * Math.PI * i / (sampleRate / freqHz)
                val envelope = if (i > numSamples - 400) (numSamples - i) / 400.0 else 1.0
                samples[i] = (sin(angle) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
            }
            val audioTrack = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                samples.size * 2,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong())
            audioTrack.release()
        } catch (_: Exception) {}
    }

    fun release() {
        stopBackgroundMusic()
        try {
            toneGen.release()
        } catch (_: Exception) {}
    }
}
