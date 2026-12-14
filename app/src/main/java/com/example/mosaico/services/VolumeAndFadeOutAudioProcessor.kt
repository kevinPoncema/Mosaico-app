package com.example.mosaico.services

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Real-time Media3 AudioProcessor applying user volume scaling and an automatic
 * smooth linear fade-out across the tail of the exported video.
 *
 * Architectural Performance Note (Hardware Libraries vs. NDK/C++):
 * Operating directly on Media3's reusable direct ByteBuffer in-place inside the
 * Media3 audio pipeline processes a typical 1024-sample PCM chunk in microseconds
 * with zero intermediate array allocations, avoiding JNI marshalling overhead and
 * multi-ABI binary bloat while keeping video frames 100% GPU-accelerated via OpenGL ES.
 */
@UnstableApi
class VolumeAndFadeOutAudioProcessor(
    private val totalDurationMs: Long,
    private val volume: Float,
    private val fadeOutDurationMs: Long,
    private val enableFadeOut: Boolean
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!supported) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        val totalFrames = (totalDurationMs * sampleRate) / 1000L
        val fadeFrames = if (enableFadeOut) {
            ((fadeOutDurationMs * sampleRate) / 1000L).coerceAtMost(totalFrames)
        } else {
            0L
        }
        val fadeStartFrame = (totalFrames - fadeFrames).coerceAtLeast(0L)

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameByteSize = channels * 2
                val frameCount = remaining / frameByteSize
                repeat(frameCount) {
                    val gain = computeGain(processedFrames, fadeStartFrame, fadeFrames)
                    repeat(channels) {
                        val sample = inputBuffer.short.toInt()
                        val scaled = (sample * gain).roundToInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        outputBuffer.putShort(scaled.toShort())
                    }
                    processedFrames++
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                val frameByteSize = channels * 4
                val frameCount = remaining / frameByteSize
                repeat(frameCount) {
                    val gain = computeGain(processedFrames, fadeStartFrame, fadeFrames)
                    repeat(channels) {
                        val sample = inputBuffer.float
                        val scaled = (sample * gain).coerceIn(-1f, 1f)
                        outputBuffer.putFloat(scaled)
                    }
                    processedFrames++
                }
            }
            else -> {
                outputBuffer.put(inputBuffer)
            }
        }

        outputBuffer.flip()
    }

    private fun computeGain(
        currentFrame: Long,
        fadeStartFrame: Long,
        fadeFrames: Long
    ): Float {
        if (!enableFadeOut || fadeFrames <= 0L || currentFrame < fadeStartFrame) {
            return volume
        }
        val elapsedFade = (currentFrame - fadeStartFrame).coerceIn(0L, fadeFrames)
        val fadeFactor = 1f - (elapsedFade.toFloat() / fadeFrames.toFloat())
        return (volume * fadeFactor).coerceIn(0f, 1f)
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        processedFrames = 0L
    }

    override fun onReset() {
        processedFrames = 0L
    }
}
