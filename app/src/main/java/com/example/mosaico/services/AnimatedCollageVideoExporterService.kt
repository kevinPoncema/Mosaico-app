package com.example.mosaico.services

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.Surface
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.ExportStage
import com.example.mosaico.domain.AnimatedCollageExporterPort
import com.example.mosaico.domain.CollageProject
import com.example.mosaico.domain.CollageRendererPort
import com.example.mosaico.domain.ImageDecoderPort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Hardware-accelerated MP4 exporter for JSON-animated collages.
 * Renders every frame via the shared CollageRendererPort Skia Canvas directly into a
 * hardware MediaCodec H.264 input Surface and muxes deterministic 30 FPS timestamps into MP4.
 */
class AnimatedCollageVideoExporterService(
    private val imageDecoder: ImageDecoderPort,
    private val collageRenderer: CollageRendererPort
) : AnimatedCollageExporterPort {

    private val cancelRequested = AtomicBoolean(false)

    override suspend fun exportAnimatedCollage(
        project: CollageProject,
        outputFile: File,
        onProgress: (progress: Float, stageLabel: String) -> Unit
    ): File = withContext(Dispatchers.Default) {
        cancelRequested.set(false)
        onProgress(0.03f, ExportStage.PREPARING_PHOTOS.label)

        val (width, height) = project.aspectRatio.resolveExportDimensions(
            style = project.style,
            photoCount = project.photos.size,
            forVideo = true
        )

        val slots = project.style.resolveSlotsForPhotoCount(project.photos.size)
        val totalSlots = slots.size.coerceAtLeast(1)
        val decodedBitmaps = ArrayList<Bitmap?>(project.photos.size)

        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            project.photos.forEachIndexed { idx, photo ->
                ensureActive()
                if (cancelRequested.get()) throw CancellationException("Exportación cancelada")

                val slot = slots.getOrNull(idx % totalSlots)
                val estW = ((slot?.let { it.right - it.left } ?: 0.5f) * width).toInt().coerceAtLeast(320)
                val estH = ((slot?.let { it.bottom - it.top } ?: 0.5f) * height).toInt().coerceAtLeast(320)
                decodedBitmaps.add(imageDecoder.decodeSafely(photo.uri, estW, estH))

                val prepProgress = 0.04f + 0.14f * ((idx + 1).toFloat() / project.photos.size.coerceAtLeast(1))
                onProgress(prepProgress, ExportStage.PREPARING_PHOTOS.label)
            }

            if (outputFile.exists()) outputFile.delete()

            val fps = AppMediaConfig.OUTPUT_FPS
            val durationMs = project.animationDurationMs.coerceIn(
                AppMediaConfig.MIN_ANIM_COLLAGE_DURATION_MS,
                AppMediaConfig.MAX_ANIM_COLLAGE_DURATION_MS
            )
            val totalFrames = ((durationMs / 1000f) * fps).toInt().coerceAtLeast(fps * 2)
            val frameDurationUs = 1_000_000L / fps

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, AppMediaConfig.ANIMATED_COLLAGE_BITRATE_BPS)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
            }

            val activeEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            encoder = activeEncoder
            val surface = activeEncoder.createInputSurface()
            inputSurface = surface
            activeEncoder.start()

            val activeMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            var trackIndex = -1
            var encodedFrames = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    activeEncoder.signalEndOfInputStream()
                }
                val timeoutUs = if (endOfStream) 10_000L else 0L

                while (true) {
                    val outputIndex = activeEncoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = activeMuxer.addTrack(activeEncoder.outputFormat)
                                activeMuxer.start()
                                muxerStarted = true
                            }
                        }
                        outputIndex >= 0 -> {
                            val encodedData = activeEncoder.getOutputBuffer(outputIndex)
                            if (encodedData != null) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                    bufferInfo.size = 0
                                }
                                if (bufferInfo.size > 0 && muxerStarted && trackIndex >= 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = encodedFrames * frameDurationUs
                                    activeMuxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                    encodedFrames++
                                }
                            }
                            activeEncoder.releaseOutputBuffer(outputIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                ensureActive()
                if (cancelRequested.get()) throw CancellationException("Exportación cancelada")

                val normalizedTime = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1).toFloat()
                val canvas = try {
                    surface.lockHardwareCanvas()
                } catch (_: UnsupportedOperationException) {
                    surface.lockCanvas(null)
                }

                try {
                    collageRenderer.renderCollageFrame(
                        canvas = canvas,
                        project = project,
                        decodedBitmaps = decodedBitmaps,
                        widthPx = width,
                        heightPx = height,
                        normalizedTime = normalizedTime
                    )
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frameIdx % 3 == 0 || frameIdx == totalFrames - 1) {
                    val renderProgress = 0.18f + 0.76f * ((frameIdx + 1).toFloat() / totalFrames.toFloat())
                    onProgress(renderProgress, ExportStage.RENDERING_ANIMATED_COLLAGE.label)
                }
            }

            onProgress(0.96f, ExportStage.FINALIZING.label)
            drainEncoder(endOfStream = true)
            outputFile
        } catch (ce: CancellationException) {
            outputFile.delete()
            throw ce
        } catch (ex: Exception) {
            outputFile.delete()
            throw ex
        } finally {
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            decodedBitmaps.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
        }
    }

    override fun cancelActiveExport() {
        cancelRequested.set(true)
    }
}
