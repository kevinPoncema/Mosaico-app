package com.example.mosaico.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.ExportStage
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.CollageRendererPort
import com.example.mosaico.domain.ImageDecoderPort
import com.example.mosaico.domain.VideoExporterPort
import com.example.mosaico.domain.VideoProject
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Hardware-accelerated local MP4 video slideshow exporter built on Jetpack Media3 Transformer.
 * Supports multi-effect combinable slide transitions and custom transition timing.
 */
@UnstableApi
class VideoSlideshowExporterService(
    private val context: Context,
    private val imageDecoder: ImageDecoderPort,
    private val collageRenderer: CollageRendererPort
) : VideoExporterPort {

    private val _progressFlow = MutableStateFlow(0f)
    override val progressFlow: StateFlow<Float> = _progressFlow.asStateFlow()

    @Volatile
    private var activeTransformer: Transformer? = null

    override suspend fun exportVideo(
        project: VideoProject,
        resolvedMusicUri: Uri?,
        outputFile: File,
        onProgress: (progress: Float, stageLabel: String) -> Unit
    ): File {
        require(project.photos.size >= AppMediaConfig.MIN_PHOTOS_VIDEO) {
            "Se necesitan al menos ${AppMediaConfig.MIN_PHOTOS_VIDEO} fotos para crear un video."
        }

        _progressFlow.value = 0f
        onProgress(0.02f, ExportStage.PREPARING_PHOTOS.label)

        val tempFrameDir = File(context.cacheDir, AppMediaConfig.VIDEO_FRAME_CACHE_DIR).apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        var overlayBitmap: Bitmap? = null
        val preparedPhotoFiles = mutableListOf<File>()

        try {
            val totalPhotos = project.photos.size
            project.photos.forEachIndexed { index, selectedPhoto ->
                val decoded = imageDecoder.decodeSafely(
                    uri = selectedPhoto.uri,
                    reqWidth = AppMediaConfig.VIDEO_PREPARED_IMAGE_MAX_DIMENSION,
                    reqHeight = AppMediaConfig.VIDEO_PREPARED_IMAGE_MAX_DIMENSION
                ) ?: error("No se pudo leer la fotografía #${index + 1}.")

                val frameFile = File(tempFrameDir, "slide_$index${AppMediaConfig.EXPORT_JPEG_EXTENSION}")
                withContext(Dispatchers.IO) {
                    FileOutputStream(frameFile).use { out ->
                        decoded.compress(Bitmap.CompressFormat.JPEG, AppMediaConfig.JPEG_EXPORT_QUALITY, out)
                    }
                }
                decoded.recycle()
                preparedPhotoFiles += frameFile

                val prepFraction = 0.04f + 0.16f * ((index + 1).toFloat() / totalPhotos.toFloat())
                _progressFlow.value = prepFraction
                onProgress(prepFraction, ExportStage.PREPARING_PHOTOS.label)
            }

            onProgress(0.22f, ExportStage.APPLYING_DESIGN.label)
            val widthPx = project.aspectRatio.widthPx
            val heightPx = project.aspectRatio.heightPx
            overlayBitmap = withContext(Dispatchers.Default) {
                collageRenderer.renderOverlayOnly(
                    widthPx = widthPx,
                    heightPx = heightPx,
                    frameStyle = project.frameStyle,
                    frameColorArgb = project.frameColorArgb,
                    textOverlay = project.textOverlay
                )
            }

            val lastSlideIdx = preparedPhotoFiles.lastIndex
            val videoItems = preparedPhotoFiles.mapIndexed { index, file ->
                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.fromFile(file))
                    .setImageDurationMs(project.photoDurationMs)
                    .build()

                val perSlideEffects = buildList<Effect> {
                    add(
                        Presentation.createForWidthAndHeight(
                            widthPx,
                            heightPx,
                            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                        )
                    )
                    add(
                        createCombinedMotionEffect(
                            effects = project.transitionEffects,
                            slideDurationMs = project.photoDurationMs,
                            transitionDurationMs = project.transitionDurationMs,
                            slideIndex = index
                        )
                    )
                    if (VideoTransitionEffect.SOFT_FADE in project.transitionEffects) {
                        add(
                            createSoftFadeEffect(
                                slideDurationMs = project.photoDurationMs,
                                transitionDurationMs = project.transitionDurationMs,
                                fadeInOnStart = index > 0,
                                fadeOutOnEnd = index < lastSlideIdx
                            )
                        )
                    }
                }

                EditedMediaItem.Builder(mediaItem)
                    .setFrameRate(AppMediaConfig.OUTPUT_FPS)
                    .setEffects(Effects(emptyList(), perSlideEffects))
                    .build()
            }

            val videoSequence = EditedMediaItemSequence.withVideoFrom(videoItems)
            val sequences = mutableListOf(videoSequence)

            val compositionAudioProcessors = mutableListOf<AudioProcessor>()
            if (resolvedMusicUri != null) {
                val audioItem = EditedMediaItem.Builder(MediaItem.fromUri(resolvedMusicUri))
                    .setRemoveVideo(true)
                    .build()
                val audioSequence = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
                    .addItem(audioItem)
                    .setIsLooping(true)
                    .build()
                sequences += audioSequence

                compositionAudioProcessors += VolumeAndFadeOutAudioProcessor(
                    totalDurationMs = project.totalDurationMs,
                    volume = project.musicVolume,
                    fadeOutDurationMs = AppMediaConfig.AUDIO_FADE_OUT_MS,
                    enableFadeOut = project.fadeOutEnabled
                )
            }

            val compositionVideoEffects = buildList<Effect> {
                addAll(createFilterEffects(project.filter))
                add(
                    OverlayEffect(
                        ImmutableList.of<TextureOverlay>(
                            BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
                        )
                    )
                )
            }

            val composition = Composition.Builder(sequences)
                .setEffects(Effects(compositionAudioProcessors, compositionVideoEffects))
                .build()

            if (outputFile.exists()) {
                outputFile.delete()
            }
            outputFile.parentFile?.mkdirs()

            onProgress(0.25f, ExportStage.MIXING_AND_ENCODING.label)
            runTransformerToCompletion(
                composition = composition,
                outputPath = outputFile.absolutePath,
                onEncodeProgress = { rawProgress ->
                    val overall = (0.25f + rawProgress * 0.72f).coerceIn(0.25f, 0.97f)
                    _progressFlow.value = overall
                    onProgress(overall, ExportStage.MIXING_AND_ENCODING.label)
                }
            )

            _progressFlow.value = 1f
            onProgress(1f, ExportStage.FINALIZING.label)
            return outputFile
        } finally {
            activeTransformer = null
            overlayBitmap?.recycle()
            tempFrameDir.deleteRecursively()
        }
    }

    override fun cancelActiveExport() {
        activeTransformer?.cancel()
        activeTransformer = null
    }

    private suspend fun runTransformerToCompletion(
        composition: Composition,
        outputPath: String,
        onEncodeProgress: (Float) -> Unit
    ) = withContext(Dispatchers.Main) {
        val deferred = CompletableDeferred<Unit>()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (!deferred.isCompleted) {
                        deferred.complete(Unit)
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    if (!deferred.isCompleted) {
                        deferred.completeExceptionally(exportException)
                    }
                }
            })
            .build()

        activeTransformer = transformer
        transformer.start(composition, outputPath)

        val progressHolder = ProgressHolder()
        val pollJob = launch {
            while (isActive && !deferred.isCompleted) {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onEncodeProgress(progressHolder.progress / 100f)
                }
                delay(AppMediaConfig.TRANSFORMER_POLL_INTERVAL_MS)
            }
        }

        try {
            deferred.await()
        } catch (cancel: CancellationException) {
            transformer.cancel()
            throw cancel
        } finally {
            pollJob.cancel()
            activeTransformer = null
        }
    }

    private fun createCombinedMotionEffect(
        effects: Set<VideoTransitionEffect>,
        slideDurationMs: Long,
        transitionDurationMs: Long,
        slideIndex: Int
    ): MatrixTransformation {
        val durationUs = (slideDurationMs * 1000L).coerceAtLeast(1L)
        val transitionUs = (transitionDurationMs * 1000L).coerceIn(1L, durationUs / 2L)
        val direction = if (slideIndex % 2 == 0) 1f else -1f

        val hasKenBurns = VideoTransitionEffect.KEN_BURNS in effects
        val hasSlide = VideoTransitionEffect.SLIDE in effects
        val hasZoomIn = VideoTransitionEffect.ZOOM_IN in effects
        val hasTilt = VideoTransitionEffect.SUBTLE_TILT in effects

        return MatrixTransformation { presentationTimeUs ->
            val matrix = Matrix()
            val t = (presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 1f)
            val easedFull = t * t * (3f - 2f * t)

            val transT = (presentationTimeUs.toFloat() / transitionUs.toFloat()).coerceIn(0f, 1f)
            val easedTrans = 1f - (1f - transT) * (1f - transT) * (1f - transT)

            var scale = 1f
            if (hasKenBurns) {
                scale *= 1f + (VideoTransitionEffect.KEN_BURNS.kenBurnsEndScale - 1f) * easedFull
            }
            if (hasZoomIn) {
                val entryScale = VideoTransitionEffect.ZOOM_IN.zoomEntryStartScale
                scale *= entryScale + (1f - entryScale) * easedTrans
            }

            var tx = 0f
            if (hasKenBurns) {
                val maxPan = (scale - 1f).coerceAtLeast(0f) * 0.35f
                tx += direction * (easedFull - 0.5f) * maxPan
            }
            if (hasSlide) {
                tx += (1f - easedTrans) * VideoTransitionEffect.SLIDE.slideOffsetFraction * direction
            }

            val rotationDeg = if (hasTilt) {
                (1f - easedTrans) * VideoTransitionEffect.SUBTLE_TILT.tiltStartDegrees * direction
            } else {
                0f
            }

            matrix.setScale(scale, scale)
            if (rotationDeg != 0f) {
                matrix.postRotate(rotationDeg)
            }
            if (tx != 0f) {
                matrix.postTranslate(tx, 0f)
            }
            matrix
        }
    }

    private fun createSoftFadeEffect(
        slideDurationMs: Long,
        transitionDurationMs: Long,
        fadeInOnStart: Boolean,
        fadeOutOnEnd: Boolean
    ): RgbMatrix {
        val durationUs = (slideDurationMs * 1000L).coerceAtLeast(1L)
        val fadeUs = (transitionDurationMs * 1000L).coerceIn(1L, durationUs / 2L)

        return RgbMatrix { presentationTimeUs, _ ->
            var factor = 1f
            if (fadeInOnStart && presentationTimeUs < fadeUs) {
                val t = (presentationTimeUs.toFloat() / fadeUs.toFloat()).coerceIn(0f, 1f)
                factor = minOf(factor, t * t * (3f - 2f * t))
            }
            val remainingUs = durationUs - presentationTimeUs
            if (fadeOutOnEnd && remainingUs < fadeUs) {
                val t = (remainingUs.toFloat() / fadeUs.toFloat()).coerceIn(0f, 1f)
                factor = minOf(factor, t * t * (3f - 2f * t))
            }
            floatArrayOf(
                factor, 0f, 0f, 0f,
                0f, factor, 0f, 0f,
                0f, 0f, factor, 0f,
                0f, 0f, 0f, 1f
            )
        }
    }

    private fun createFilterEffects(filter: VideoFilterPreset): List<Effect> = when (filter) {
        VideoFilterPreset.ORIGINAL -> emptyList()
        VideoFilterPreset.BLACK_AND_WHITE -> listOf(
            RgbFilter.createGrayscaleFilter(),
            Contrast(filter.contrastDelta)
        )
        VideoFilterPreset.WARM,
        VideoFilterPreset.LUMINOUS,
        VideoFilterPreset.VINTAGE -> buildList {
            add(
                RgbAdjustment.Builder()
                    .setRedScale(filter.redScale)
                    .setGreenScale(filter.greenScale)
                    .setBlueScale(filter.blueScale)
                    .build()
            )
            if (filter.contrastDelta != 0f) {
                add(Contrast(filter.contrastDelta))
            }
            val normalizedBrightness = (filter.brightnessOffset / 255f).coerceIn(-0.4f, 0.4f)
            if (normalizedBrightness != 0f) {
                add(Brightness(normalizedBrightness))
            }
        }
    }
}
