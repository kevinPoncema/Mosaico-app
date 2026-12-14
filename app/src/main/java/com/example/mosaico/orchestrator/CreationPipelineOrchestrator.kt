package com.example.mosaico.orchestrator

import android.graphics.Bitmap
import android.net.Uri
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.AppThemeMode
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.ExportStage
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.AnimatedCollageExporterPort
import com.example.mosaico.domain.AudioPreviewPort
import com.example.mosaico.domain.CollageCatalogPort
import com.example.mosaico.domain.CollageProject
import com.example.mosaico.domain.CollageRendererPort
import com.example.mosaico.domain.ExportProgressState
import com.example.mosaico.domain.MediaPublisherPort
import com.example.mosaico.domain.MusicCatalogPort
import com.example.mosaico.domain.MusicTrack
import com.example.mosaico.domain.PhotoSlotTransform
import com.example.mosaico.domain.SelectedPhoto
import com.example.mosaico.domain.VideoExporterPort
import com.example.mosaico.domain.VideoProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Orchestrator coordinating JSON collage catalog loading, static & animated collage export,
 * Media3 slideshow video export, music catalog resolution/caching, audio previewing, and MediaStore publishing.
 */
class CreationPipelineOrchestrator(
    private val collageCatalog: CollageCatalogPort,
    private val collageRenderer: CollageRendererPort,
    private val animatedCollageExporter: AnimatedCollageExporterPort,
    private val videoExporter: VideoExporterPort,
    private val musicCatalog: MusicCatalogPort,
    private val audioPreview: AudioPreviewPort,
    private val mediaPublisher: MediaPublisherPort,
    initialThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    private val onPersistThemeMode: (AppThemeMode) -> Unit = {},
    private val scope: CoroutineScope
) {
    private val initialStyles: List<CollageStyleConfig> = collageCatalog.getAllStyles()
    private val initialAnimations: List<CollageAnimationConfig> = collageCatalog.getAllAnimations()

    private val _uiState = MutableStateFlow(
        CreationUiState(
            themeMode = initialThemeMode,
            availableCollageStyles = initialStyles,
            selectedCollageStyle = collageCatalog.recommendedStyleForPhotoCount(4),
            availableCollageAnimations = initialAnimations,
            bundledTracks = musicCatalog.getBundledOfflineTracks()
        )
    )
    val uiState: StateFlow<CreationUiState> = _uiState.asStateFlow()

    private var activeExportJob: Job? = null
    private var onlineSearchJob: Job? = null

    init {
        scope.launch {
            audioPreview.previewState.collect { preview ->
                _uiState.update { it.copy(audioPreviewState = preview) }
            }
        }
    }

    fun selectThemeMode(themeMode: AppThemeMode) {
        onPersistThemeMode(themeMode)
        _uiState.update { it.copy(themeMode = themeMode) }
    }

    fun selectMode(mode: CreationMode, preselectStyleId: String? = null) {
        audioPreview.stopPreview()
        _uiState.update { current ->
            val trimmedPhotos = current.photos.take(mode.maxPhotos)
            val preselectedStyle = preselectStyleId?.let { id ->
                current.availableCollageStyles.firstOrNull { it.id == id }
            }
            val nextStyle = when {
                preselectedStyle != null -> preselectedStyle
                current.userPinnedCollageStyle -> current.selectedCollageStyle
                else -> collageCatalog.recommendedStyleForPhotoCount(trimmedPhotos.size.coerceAtLeast(1))
            }
            current.copy(
                mode = mode,
                photos = trimmedPhotos,
                selectedCollageStyle = nextStyle,
                userPinnedCollageStyle = preselectedStyle != null,
                exportState = ExportProgressState.Idle
            )
        }
    }

    fun selectAspectRatio(aspectRatio: ExportAspectRatio) {
        _uiState.update { it.copy(aspectRatio = aspectRatio) }
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { current ->
            val capacity = current.remainingPhotoCapacity
            if (capacity <= 0) return@update current
            val newPhotos = uris.take(capacity).map { SelectedPhoto(uri = it) }
            val updated = current.photos + newPhotos
            val nextStyle = if (current.userPinnedCollageStyle) {
                current.selectedCollageStyle
            } else {
                collageCatalog.recommendedStyleForPhotoCount(updated.size)
            }
            current.copy(
                photos = updated,
                selectedCollageStyle = nextStyle
            )
        }
    }

    fun replacePhotoAt(index: Int, newUri: Uri) {
        _uiState.update { current ->
            if (index !in current.photos.indices) return@update current
            val mutable = current.photos.toMutableList()
            mutable[index] = SelectedPhoto(uri = newUri)
            val updatedTransforms = current.slotTransforms.toMutableMap().apply {
                remove(index)
            }
            current.copy(photos = mutable, slotTransforms = updatedTransforms)
        }
    }

    fun removePhotoAt(index: Int) {
        _uiState.update { current ->
            if (index !in current.photos.indices) return@update current
            val mutable = current.photos.toMutableList().apply { removeAt(index) }
            val nextStyle = if (current.userPinnedCollageStyle) {
                current.selectedCollageStyle
            } else {
                collageCatalog.recommendedStyleForPhotoCount(mutable.size.coerceAtLeast(1))
            }
            current.copy(
                photos = mutable,
                slotTransforms = emptyMap(),
                selectedCollageStyle = nextStyle
            )
        }
    }

    fun movePhoto(fromIndex: Int, toIndex: Int) {
        _uiState.update { current ->
            if (fromIndex !in current.photos.indices || toIndex !in current.photos.indices) {
                return@update current
            }
            val mutable = current.photos.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            current.copy(photos = mutable, slotTransforms = emptyMap())
        }
    }

    // --- Collage Dynamic Styles, Border Editor & Animations ---

    fun selectCollageStyle(style: CollageStyleConfig) {
        _uiState.update {
            it.copy(
                selectedCollageStyle = style,
                userPinnedCollageStyle = true,
                slotTransforms = emptyMap()
            )
        }
    }

    fun updateCollageOuterMargin(marginDp: Float) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    outerMarginDp = marginDp.coerceIn(
                        AppMediaConfig.MIN_OUTER_MARGIN_DP,
                        AppMediaConfig.MAX_OUTER_MARGIN_DP
                    )
                )
            )
        }
    }

    fun updateCollageSpacing(spacingDp: Float) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    innerSpacingDp = spacingDp.coerceIn(
                        AppMediaConfig.MIN_COLLAGE_SPACING_DP,
                        AppMediaConfig.MAX_COLLAGE_SPACING_DP
                    )
                )
            )
        }
    }

    fun updateCollageCornerRadius(radiusDp: Float) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    cornerRadiusDp = radiusDp.coerceIn(
                        AppMediaConfig.MIN_COLLAGE_CORNER_RADIUS_DP,
                        AppMediaConfig.MAX_COLLAGE_CORNER_RADIUS_DP
                    )
                )
            )
        }
    }

    fun updateCellStrokeWidth(widthDp: Float) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    cellStrokeWidthDp = widthDp.coerceIn(
                        AppMediaConfig.MIN_CELL_BORDER_DP,
                        AppMediaConfig.MAX_CELL_BORDER_DP
                    )
                )
            )
        }
    }

    fun updateCellStrokeColor(colorArgb: Long) {
        _uiState.update { current ->
            val currentWidth = current.collageBorderSpec.cellStrokeWidthDp
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    cellStrokeColorArgb = colorArgb,
                    cellStrokeWidthDp = if (currentWidth < 0.5f) 3f else currentWidth
                )
            )
        }
    }

    fun selectCellStrokeStyle(style: CellBorderStyle) {
        _uiState.update { current ->
            val currentWidth = current.collageBorderSpec.cellStrokeWidthDp
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(
                    cellStrokeStyle = style,
                    cellStrokeWidthDp = if (style != CellBorderStyle.SOFT_SHADOW && currentWidth < 0.5f) {
                        3f
                    } else {
                        currentWidth
                    }
                )
            )
        }
    }

    fun selectCollageOuterFrameStyle(style: FrameStylePreset) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(outerFrameStyle = style)
            )
        }
    }

    fun selectCollageOuterFrameColor(colorArgb: Long) {
        _uiState.update { current ->
            current.copy(
                collageBorderSpec = current.collageBorderSpec.copy(outerFrameColorArgb = colorArgb)
            )
        }
    }

    fun updateCollageBackgroundColor(colorArgb: Long) {
        _uiState.update { it.copy(collageBackgroundColorArgb = colorArgb) }
    }

    fun selectCollageAnimation(animation: CollageAnimationConfig?) {
        _uiState.update { current ->
            current.copy(
                selectedCollageAnimation = animation,
                collageAnimationDurationMs = animation?.defaultDurationMs
                    ?.coerceIn(
                        AppMediaConfig.MIN_ANIM_COLLAGE_DURATION_MS,
                        AppMediaConfig.MAX_ANIM_COLLAGE_DURATION_MS
                    )
                    ?: current.collageAnimationDurationMs
            )
        }
    }

    fun updateCollageAnimationDuration(durationMs: Long) {
        _uiState.update {
            it.copy(
                collageAnimationDurationMs = durationMs.coerceIn(
                    AppMediaConfig.MIN_ANIM_COLLAGE_DURATION_MS,
                    AppMediaConfig.MAX_ANIM_COLLAGE_DURATION_MS
                )
            )
        }
    }

    fun toggleCollageParticles(enabled: Boolean) {
        _uiState.update { it.copy(showCollageParticles = enabled) }
    }

    fun updateSlotTransform(slotIndex: Int, deltaZoom: Float, deltaXFraction: Float, deltaYFraction: Float) {
        _uiState.update { current ->
            val existing = current.slotTransforms[slotIndex] ?: PhotoSlotTransform()
            val nextScale = (existing.scale * deltaZoom).coerceIn(
                AppMediaConfig.MIN_PHOTO_ZOOM,
                AppMediaConfig.MAX_PHOTO_ZOOM
            )
            val nextOffsetX = (existing.offsetXFraction + deltaXFraction).coerceIn(
                -AppMediaConfig.MAX_PHOTO_PAN_FRACTION,
                AppMediaConfig.MAX_PHOTO_PAN_FRACTION
            )
            val nextOffsetY = (existing.offsetYFraction + deltaYFraction).coerceIn(
                -AppMediaConfig.MAX_PHOTO_PAN_FRACTION,
                AppMediaConfig.MAX_PHOTO_PAN_FRACTION
            )
            val updatedMap = current.slotTransforms.toMutableMap().apply {
                put(
                    slotIndex,
                    PhotoSlotTransform(
                        scale = nextScale,
                        offsetXFraction = nextOffsetX,
                        offsetYFraction = nextOffsetY
                    )
                )
            }
            current.copy(slotTransforms = updatedMap)
        }
    }

    fun resetSlotTransform(slotIndex: Int) {
        _uiState.update { current ->
            val updated = current.slotTransforms.toMutableMap().apply { remove(slotIndex) }
            current.copy(slotTransforms = updated)
        }
    }

    // --- Video Controls ---

    fun selectFrameStyle(style: FrameStylePreset) {
        _uiState.update { it.copy(frameStyle = style) }
    }

    fun selectFrameColor(colorArgb: Long) {
        _uiState.update { it.copy(frameColorArgb = colorArgb) }
    }

    fun selectVideoPhotoDuration(durationMs: Long) {
        val clampedPhotoMs = durationMs.coerceIn(
            AppMediaConfig.MIN_PHOTO_DURATION_MS,
            AppMediaConfig.MAX_PHOTO_DURATION_MS
        )
        _uiState.update { current ->
            val maxTransition = (clampedPhotoMs / 2L)
                .coerceAtMost(AppMediaConfig.MAX_TRANSITION_DURATION_MS)
                .coerceAtLeast(AppMediaConfig.MIN_TRANSITION_DURATION_MS)
            current.copy(
                videoPhotoDurationMs = clampedPhotoMs,
                videoTransitionDurationMs = current.videoTransitionDurationMs.coerceIn(
                    AppMediaConfig.MIN_TRANSITION_DURATION_MS,
                    maxTransition
                )
            )
        }
    }

    fun selectVideoTransitionDuration(durationMs: Long) {
        _uiState.update { current ->
            val clamped = durationMs.coerceIn(
                AppMediaConfig.MIN_TRANSITION_DURATION_MS,
                current.maxAllowedTransitionMs
            )
            current.copy(videoTransitionDurationMs = clamped)
        }
    }

    fun toggleVideoTransitionEffect(effect: VideoTransitionEffect) {
        _uiState.update { current ->
            val updated = current.videoTransitionEffects.toMutableSet()
            if (effect in updated) {
                updated.remove(effect)
            } else {
                updated.add(effect)
            }
            current.copy(videoTransitionEffects = updated)
        }
    }

    fun selectVideoFilter(filter: VideoFilterPreset) {
        _uiState.update { it.copy(videoFilter = filter) }
    }

    // --- Dedication Text ---

    fun updateDedicationText(text: String) {
        val clipped = text.take(AppMediaConfig.MAX_DEDICATION_LENGTH)
        _uiState.update { it.copy(textOverlay = it.textOverlay.copy(text = clipped)) }
    }

    fun selectTextFont(fontPreset: TextFontPreset) {
        _uiState.update { it.copy(textOverlay = it.textOverlay.copy(fontPreset = fontPreset)) }
    }

    fun selectTextColor(colorArgb: Long) {
        _uiState.update { it.copy(textOverlay = it.textOverlay.copy(colorArgb = colorArgb)) }
    }

    fun toggleTextBackdrop(enabled: Boolean) {
        _uiState.update { it.copy(textOverlay = it.textOverlay.copy(hasSoftBackdrop = enabled)) }
    }

    fun selectTextPosition(position: TextVerticalPosition) {
        _uiState.update {
            it.copy(
                textOverlay = it.textOverlay.copy(
                    position = position,
                    customXFraction = 0.5f,
                    customYFraction = position.defaultNormalizedY
                )
            )
        }
    }

    fun updateFreeTextPosition(deltaXFraction: Float, deltaYFraction: Float) {
        _uiState.update { current ->
            val spec = current.textOverlay
            val nextX = (spec.customXFraction + deltaXFraction).coerceIn(0.18f, 0.82f)
            val nextY = (spec.customYFraction + deltaYFraction).coerceIn(0.10f, 0.90f)
            current.copy(
                textOverlay = spec.copy(
                    position = TextVerticalPosition.FREE,
                    customXFraction = nextX,
                    customYFraction = nextY
                )
            )
        }
    }

    // --- Music (Video Mode Only) ---

    fun selectMusicTrack(track: MusicTrack?) {
        _uiState.update { it.copy(selectedMusicTrack = track) }
        if (track == null) {
            audioPreview.stopPreview()
        }
    }

    fun addDeviceAudioTrack(uri: Uri) {
        val track = musicCatalog.createTrackFromDeviceUri(uri)
        _uiState.update {
            it.copy(
                selectedMusicTrack = track,
                userNoticeMessage = "Canción elegida: ${track.title}"
            )
        }
    }

    fun updateMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(AppMediaConfig.MIN_AUDIO_VOLUME, AppMediaConfig.MAX_AUDIO_VOLUME)
        _uiState.update { it.copy(musicVolume = clamped) }
        audioPreview.updateVolume(clamped)
    }

    fun toggleFadeOut(enabled: Boolean) {
        _uiState.update { it.copy(fadeOutEnabled = enabled) }
    }

    fun loadOnlineMusicCatalog(
        mood: MusicMoodFilter = _uiState.value.selectedMusicMood,
        query: String = _uiState.value.musicSearchQuery
    ) {
        onlineSearchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedMusicMood = mood,
                musicSearchQuery = query,
                onlineLoading = true,
                onlineError = null
            )
        }
        onlineSearchJob = scope.launch {
            musicCatalog.fetchOnlineCatalog(mood = mood, query = query)
                .onSuccess { tracks ->
                    _uiState.update {
                        it.copy(
                            onlineTracks = tracks,
                            onlineLoading = false,
                            onlineError = if (tracks.isEmpty()) {
                                "No encontramos canciones con ese filtro. Prueba otro ambiente."
                            } else {
                                null
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            onlineLoading = false,
                            onlineError = "Sin conexión a la biblioteca online. Puedes usar música de la app o de tu teléfono."
                        )
                    }
                }
        }
    }

    fun toggleTrackPreview(track: MusicTrack) {
        if (_uiState.value.audioPreviewState.playingTrackId == track.id) {
            audioPreview.stopPreview()
            return
        }
        scope.launch {
            musicCatalog.resolvePlayableUri(track)
                .onSuccess { uri ->
                    audioPreview.togglePreview(
                        track = track,
                        playableUri = uri,
                        volume = _uiState.value.musicVolume
                    )
                }
                .onFailure {
                    _uiState.update {
                        it.copy(userNoticeMessage = "No se pudo cargar la escucha previa de esta canción.")
                    }
                }
        }
    }

    fun stopAudioPreview() {
        audioPreview.stopPreview()
    }

    fun clearUserNotice() {
        _uiState.update { it.copy(userNoticeMessage = null) }
    }

    @Suppress("unused")
    suspend fun renderCollagePreview(project: CollageProject = _uiState.value.toCollageProject()): Bitmap {
        val ratio = project.effectivePreviewAspectRatio()
        val maxDim = AppMediaConfig.COLLAGE_PREVIEW_MAX_DIMENSION
        val (targetW, targetH) = if (ratio >= 1f) {
            maxDim to (maxDim / ratio).roundToInt()
        } else {
            (maxDim * ratio).roundToInt() to maxDim
        }
        val bitmap = collageRenderer.renderCollage(
            project = project,
            targetWidthPx = targetW,
            targetHeightPx = targetH
        )
        _uiState.update { it.copy(renderedPreviewBitmap = bitmap) }
        return bitmap
    }

    // --- Export Orchestration ---

    fun startActiveCreationExport() {
        audioPreview.stopPreview()
        val current = _uiState.value
        when (current.mode) {
            CreationMode.COLLAGE -> exportCollage(current.toCollageProject())
            CreationMode.VIDEO -> exportVideo(current.toVideoProject())
        }
    }

    fun exportCollage(project: CollageProject) {
        cancelExport()
        activeExportJob = scope.launch {
            _uiState.update {
                it.copy(
                    exportState = ExportProgressState.InProgress(
                        progress = 0.02f,
                        stageLabel = ExportStage.PREPARING_PHOTOS.label
                    )
                )
            }
            try {
                if (project.isAnimated) {
                    val outputFile = mediaPublisher.createTempExportFile(isVideoOutput = true)
                    animatedCollageExporter.exportAnimatedCollage(
                        project = project,
                        outputFile = outputFile
                    ) { progress, stage ->
                        _uiState.update {
                            it.copy(
                                exportState = ExportProgressState.InProgress(
                                    progress = progress.coerceIn(0f, 1f),
                                    stageLabel = stage
                                )
                            )
                        }
                    }
                    val shareUri = mediaPublisher.getShareUri(outputFile)
                    _uiState.update {
                        it.copy(
                            exportState = ExportProgressState.Completed(
                                outputFile = outputFile,
                                shareUri = shareUri,
                                mode = CreationMode.COLLAGE,
                                isVideoOutput = true
                            )
                        )
                    }
                } else {
                    val (targetW, targetH) = project.aspectRatio.resolveExportDimensions(
                        style = project.style,
                        photoCount = project.photos.size,
                        forVideo = false
                    )
                    val bitmap = collageRenderer.renderCollage(
                        project = project,
                        targetWidthPx = targetW,
                        targetHeightPx = targetH
                    ) { progress, stage ->
                        _uiState.update {
                            it.copy(
                                exportState = ExportProgressState.InProgress(
                                    progress = progress.coerceIn(0f, 0.94f),
                                    stageLabel = stage
                                )
                            )
                        }
                    }

                    _uiState.update {
                        it.copy(
                            exportState = ExportProgressState.InProgress(
                                progress = 0.96f,
                                stageLabel = ExportStage.FINALIZING.label
                            )
                        )
                    }

                    val outputFile = mediaPublisher.createTempExportFile(isVideoOutput = false)
                    withContext(Dispatchers.IO) {
                        FileOutputStream(outputFile).use { stream ->
                            bitmap.compress(
                                Bitmap.CompressFormat.JPEG,
                                AppMediaConfig.JPEG_EXPORT_QUALITY,
                                stream
                            )
                        }
                    }
                    bitmap.recycle()

                    val shareUri = mediaPublisher.getShareUri(outputFile)
                    _uiState.update {
                        it.copy(
                            exportState = ExportProgressState.Completed(
                                outputFile = outputFile,
                                shareUri = shareUri,
                                mode = CreationMode.COLLAGE,
                                isVideoOutput = false
                            )
                        )
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState.Error(
                            message = ex.localizedMessage ?: "Ocurrió un problema al crear el collage."
                        )
                    )
                }
            }
        }
    }

    fun exportVideo(project: VideoProject) {
        cancelExport()
        activeExportJob = scope.launch {
            _uiState.update {
                it.copy(
                    exportState = ExportProgressState.InProgress(
                        progress = 0.01f,
                        stageLabel = ExportStage.PREPARING_PHOTOS.label
                    )
                )
            }
            try {
                val resolvedMusicUri = project.musicTrack?.let { track ->
                    _uiState.update {
                        it.copy(
                            exportState = ExportProgressState.InProgress(
                                progress = 0.03f,
                                stageLabel = ExportStage.DOWNLOADING_MUSIC.label
                            )
                        )
                    }
                    musicCatalog.resolvePlayableUri(track).getOrThrow()
                }

                val outputFile = mediaPublisher.createTempExportFile(isVideoOutput = true)
                videoExporter.exportVideo(
                    project = project,
                    resolvedMusicUri = resolvedMusicUri,
                    outputFile = outputFile
                ) { progress, stage ->
                    _uiState.update {
                        it.copy(
                            exportState = ExportProgressState.InProgress(
                                progress = progress.coerceIn(0f, 1f),
                                stageLabel = stage
                            )
                        )
                    }
                }

                val shareUri = mediaPublisher.getShareUri(outputFile)
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState.Completed(
                            outputFile = outputFile,
                            shareUri = shareUri,
                            mode = CreationMode.VIDEO,
                            isVideoOutput = true
                        )
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        exportState = ExportProgressState.Error(
                            message = ex.localizedMessage ?: "No se pudo generar el video en este momento."
                        )
                    )
                }
            }
        }
    }

    fun saveCompletedExportToGallery() {
        val completed = _uiState.value.exportState as? ExportProgressState.Completed ?: return
        if (_uiState.value.isSavingToGallery) return

        scope.launch {
            _uiState.update { it.copy(isSavingToGallery = true) }
            mediaPublisher.saveToPublicGallery(completed.outputFile, completed.isVideoOutput)
                .onSuccess { result ->
                    _uiState.update { current ->
                        val updatedExport = (current.exportState as? ExportProgressState.Completed)
                            ?.copy(
                                savedToGallery = true,
                                galleryDisplayPath = result.displayPath
                            ) ?: current.exportState
                        current.copy(
                            isSavingToGallery = false,
                            exportState = updatedExport,
                            userNoticeMessage = "Guardado con éxito en ${result.displayPath}"
                        )
                    }
                }
                .onFailure { ex ->
                    _uiState.update {
                        it.copy(
                            isSavingToGallery = false,
                            userNoticeMessage = ex.localizedMessage ?: "No se pudo guardar en la galería."
                        )
                    }
                }
        }
    }

    fun resetExportState() {
        cancelExport()
        _uiState.update { it.copy(exportState = ExportProgressState.Idle) }
    }

    fun cancelExport() {
        videoExporter.cancelActiveExport()
        animatedCollageExporter.cancelActiveExport()
        activeExportJob?.cancel()
        activeExportJob = null
    }

    fun dispose() {
        cancelExport()
        onlineSearchJob?.cancel()
        audioPreview.release()
    }
}
