package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.NoiseType
import kotlin.concurrent.thread
import kotlin.random.Random

class FocusSoundSynthesizer {
    private val sampleRate = 22050
    private val bufferSamples = 2048

    @Volatile
    private var isPlaying = false

    @Volatile
    private var currentNoiseType = NoiseType.NONE

    @Volatile
    private var volume: Float = 0.5f

    private var workerThread: Thread? = null

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun start(noiseType: NoiseType, initialVolume: Float) {
        volume = initialVolume.coerceIn(0f, 1f)
        if (noiseType == NoiseType.NONE) {
            stop()
            return
        }
        currentNoiseType = noiseType
        if (isPlaying) return

        isPlaying = true
        workerThread = thread(start = true, isDaemon = true, name = "FocusAudioSynth") {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                isPlaying = false
                return@thread
            }

            try {
                track.play()
                val pcm = ShortArray(bufferSamples)
                var brownLast = 0.0
                val rng = Random(System.currentTimeMillis())

                while (isPlaying) {
                    val gain = volume
                    val mode = currentNoiseType
                    for (i in 0 until bufferSamples) {
                        val white = rng.nextDouble() * 2.0 - 1.0
                        val sampleDouble = when (mode) {
                            NoiseType.BROWN -> {
                                brownLast = (brownLast + 0.028 * white) / 1.028
                                (brownLast * 3.1).coerceIn(-1.0, 1.0)
                            }
                            NoiseType.WHITE -> white * 0.25
                            NoiseType.NONE -> 0.0
                        }
                        pcm[i] = (sampleDouble * gain * Short.MAX_VALUE * 0.65)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
                // Ignore AudioTrack stop interruptions safely
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            }
        }
    }

    fun stop() {
        isPlaying = false
        currentNoiseType = NoiseType.NONE
        workerThread?.interrupt()
        workerThread = null
    }
}
