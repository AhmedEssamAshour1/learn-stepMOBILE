package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundType(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    WHITE("white", "أبيض", "White Noise"),
    BROWN("brown", "بني", "Brown Noise"),
    RAIN("rain", "مطر", "Rain"),
    FOREST("forest", "غابة", "Forest"),
    CAFE("cafe", "مقهى", "Cafe");

    companion object {
        fun fromId(id: String?): AmbientSoundType? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Pure PCM ambient noise synthesizer usable both on-device and in JVM unit tests.
 */
class AmbientSampleGenerator(
    private val sampleRate: Int = 22_050,
    private val random: Random = Random(42)
) {
    private var brownState = 0.0
    private var lowPassState = 0.0
    private var phase = 0L

    fun fillBuffer(
        buffer: ShortArray,
        activeSounds: Set<AmbientSoundType>,
        volume: Float
    ) {
        val clampedVol = volume.coerceIn(0f, 1f)
        if (activeSounds.isEmpty() || clampedVol <= 0.001f) {
            buffer.fill(0)
            return
        }

        val normFactor = 1.0 / activeSounds.size.coerceAtLeast(1)
        for (i in buffer.indices) {
            val white = random.nextDouble(-1.0, 1.0)
            var mixed = 0.0

            if (AmbientSoundType.WHITE in activeSounds) {
                mixed += white * 0.28
            }
            if (AmbientSoundType.BROWN in activeSounds) {
                brownState = (brownState + (0.04 * white)).coerceIn(-1.0, 1.0)
                mixed += brownState * 0.65
            }
            if (AmbientSoundType.RAIN in activeSounds) {
                lowPassState = lowPassState * 0.72 + white * 0.28
                val droplet = if (random.nextInt(900) == 0) random.nextDouble(-0.7, 0.7) else 0.0
                mixed += (lowPassState * 0.55) + (droplet * 0.35)
            }
            if (AmbientSoundType.FOREST in activeSounds) {
                val t = phase.toDouble() / sampleRate.toDouble()
                val breeze = 0.45 + 0.45 * sin(2.0 * PI * 0.16 * t)
                lowPassState = lowPassState * 0.86 + white * 0.14
                mixed += lowPassState * breeze * 0.6
            }
            if (AmbientSoundType.CAFE in activeSounds) {
                val t = phase.toDouble() / sampleRate.toDouble()
                val murmurMod = 0.55 + 0.25 * sin(2.0 * PI * 0.42 * t) + 0.15 * sin(2.0 * PI * 1.13 * t)
                brownState = (brownState + (0.06 * white)).coerceIn(-1.0, 1.0)
                mixed += (brownState * 0.42 + white * 0.08) * murmurMod
            }

            val sample = (mixed * normFactor * clampedVol * Short.MAX_VALUE * 0.75)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
            phase++
        }
    }
}

/**
 * Zero-permission, offline procedural AudioTrack mixer for the 5 ambient focus soundscapes.
 */
class FocusSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playbackJob: Job? = null
    @Volatile
    private var activeSounds: Set<AmbientSoundType> = emptySet()
    @Volatile
    private var volume: Float = 0.45f

    fun updateMix(sounds: Set<AmbientSoundType>, volumeLevel: Float) {
        activeSounds = sounds
        volume = volumeLevel.coerceIn(0f, 1f)
        if (sounds.isEmpty() || volume <= 0.01f) {
            stopPlayback()
        } else if (playbackJob?.isActive != true) {
            startPlayback()
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stopPlayback()
        scope.cancel()
    }

    private fun startPlayback() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val sampleRate = 22_050
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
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
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val generator = AmbientSampleGenerator(sampleRate = sampleRate)
            val pcmBuffer = ShortArray(minBufBytes / 2)

            try {
                track.play()
                while (isActive && activeSounds.isNotEmpty()) {
                    generator.fillBuffer(pcmBuffer, activeSounds, volume)
                    track.write(pcmBuffer, 0, pcmBuffer.size)
                }
            } catch (_: Throwable) {
                // Gracefully exit if audio hardware is unavailable (e.g. headless test container)
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }
}
