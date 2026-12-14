package com.example.mosaico.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.mosaico.config.AppThemeMode
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.CollageRendererPort
import com.example.mosaico.domain.ImageDecoderPort
import com.example.mosaico.domain.MusicTrack
import com.example.mosaico.orchestrator.CreationPipelineOrchestrator
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.services.AnimatedCollageVideoExporterService
import com.example.mosaico.services.AudioPreviewPlayerService
import com.example.mosaico.services.CollageCanvasRendererService
import com.example.mosaico.services.JsonCollageCatalogService
import com.example.mosaico.services.MediaStorePublisherService
import com.example.mosaico.services.MusicCatalogAndCacheService
import com.example.mosaico.services.SafeBitmapDecoderService
import com.example.mosaico.services.ThematicDecorationRenderer
import com.example.mosaico.services.ThemePreferenceStore
import com.example.mosaico.services.VideoSlideshowExporterService
import kotlinx.coroutines.flow.StateFlow

@UnstableApi
class MosaicoViewModel(application: Application) : AndroidViewModel(application) {

    private val orchestrator: CreationPipelineOrchestrator
    private val themeStore: ThemePreferenceStore
    val imageDecoder: ImageDecoderPort
    val collageRenderer: CollageRendererPort

    val uiState: StateFlow<CreationUiState>
        get() = orchestrator.uiState

    init {
        val appContext = application.applicationContext
        ThematicDecorationRenderer.ensureFontsInitialized(appContext)
        themeStore = ThemePreferenceStore(appContext)
        val collageCatalog = JsonCollageCatalogService(appContext)
        imageDecoder = SafeBitmapDecoderService(appContext)
        collageRenderer = CollageCanvasRendererService(imageDecoder)
        val animatedCollageExporter = AnimatedCollageVideoExporterService(
            imageDecoder = imageDecoder,
            collageRenderer = collageRenderer
        )
        val videoExporter = VideoSlideshowExporterService(
            context = appContext,
            imageDecoder = imageDecoder,
            collageRenderer = collageRenderer
        )
        val musicCatalog = MusicCatalogAndCacheService(appContext)
        val audioPreview = AudioPreviewPlayerService(appContext)
        val mediaPublisher = MediaStorePublisherService(appContext)

        orchestrator = CreationPipelineOrchestrator(
            collageCatalog = collageCatalog,
            collageRenderer = collageRenderer,
            animatedCollageExporter = animatedCollageExporter,
            videoExporter = videoExporter,
            musicCatalog = musicCatalog,
            audioPreview = audioPreview,
            mediaPublisher = mediaPublisher,
            initialThemeMode = themeStore.readThemeMode(),
            onPersistThemeMode = themeStore::writeThemeMode,
            scope = viewModelScope
        )
    }

    fun selectThemeMode(themeMode: AppThemeMode) = orchestrator.selectThemeMode(themeMode)
    fun selectMode(mode: CreationMode, preselectStyleId: String? = null) =
        orchestrator.selectMode(mode, preselectStyleId)
    fun selectAspectRatio(aspectRatio: ExportAspectRatio) = orchestrator.selectAspectRatio(aspectRatio)
    fun addPhotos(uris: List<Uri>) = orchestrator.addPhotos(uris)
    fun replacePhotoAt(index: Int, newUri: Uri) = orchestrator.replacePhotoAt(index, newUri)
    fun removePhotoAt(index: Int) = orchestrator.removePhotoAt(index)
    fun movePhoto(fromIndex: Int, toIndex: Int) = orchestrator.movePhoto(fromIndex, toIndex)

    // Collage dynamic styles, border editor & animations
    fun selectCollageStyle(style: CollageStyleConfig) = orchestrator.selectCollageStyle(style)
    fun updateCollageOuterMargin(marginDp: Float) = orchestrator.updateCollageOuterMargin(marginDp)
    fun updateCollageSpacing(spacingDp: Float) = orchestrator.updateCollageSpacing(spacingDp)
    fun updateCollageCornerRadius(radiusDp: Float) = orchestrator.updateCollageCornerRadius(radiusDp)
    fun updateCellStrokeWidth(widthDp: Float) = orchestrator.updateCellStrokeWidth(widthDp)
    fun updateCellStrokeColor(colorArgb: Long) = orchestrator.updateCellStrokeColor(colorArgb)
    fun selectCellStrokeStyle(style: CellBorderStyle) = orchestrator.selectCellStrokeStyle(style)
    fun selectCollageOuterFrameStyle(style: FrameStylePreset) =
        orchestrator.selectCollageOuterFrameStyle(style)
    fun selectCollageOuterFrameColor(colorArgb: Long) =
        orchestrator.selectCollageOuterFrameColor(colorArgb)
    fun updateCollageBackgroundColor(colorArgb: Long) = orchestrator.updateCollageBackgroundColor(colorArgb)
    fun selectCollageAnimation(animation: CollageAnimationConfig?) =
        orchestrator.selectCollageAnimation(animation)
    fun updateCollageAnimationDuration(durationMs: Long) =
        orchestrator.updateCollageAnimationDuration(durationMs)
    fun toggleCollageParticles(enabled: Boolean) = orchestrator.toggleCollageParticles(enabled)
    fun updateSlotTransform(slotIndex: Int, deltaZoom: Float, deltaXFraction: Float, deltaYFraction: Float) =
        orchestrator.updateSlotTransform(slotIndex, deltaZoom, deltaXFraction, deltaYFraction)
    fun resetSlotTransform(slotIndex: Int) = orchestrator.resetSlotTransform(slotIndex)

    // Video studio controls
    fun selectFrameStyle(style: FrameStylePreset) = orchestrator.selectFrameStyle(style)
    fun selectFrameColor(colorArgb: Long) = orchestrator.selectFrameColor(colorArgb)
    fun selectVideoPhotoDuration(durationMs: Long) = orchestrator.selectVideoPhotoDuration(durationMs)
    fun selectVideoTransitionDuration(durationMs: Long) =
        orchestrator.selectVideoTransitionDuration(durationMs)
    fun toggleVideoTransitionEffect(effect: VideoTransitionEffect) =
        orchestrator.toggleVideoTransitionEffect(effect)
    fun selectVideoFilter(filter: VideoFilterPreset) = orchestrator.selectVideoFilter(filter)

    // Dedication
    fun updateDedicationText(text: String) = orchestrator.updateDedicationText(text)
    fun selectTextFont(fontPreset: TextFontPreset) = orchestrator.selectTextFont(fontPreset)
    fun selectTextColor(colorArgb: Long) = orchestrator.selectTextColor(colorArgb)
    fun toggleTextBackdrop(enabled: Boolean) = orchestrator.toggleTextBackdrop(enabled)
    fun selectTextPosition(position: TextVerticalPosition) = orchestrator.selectTextPosition(position)
    fun updateFreeTextPosition(deltaXFraction: Float, deltaYFraction: Float) =
        orchestrator.updateFreeTextPosition(deltaXFraction, deltaYFraction)

    // Music
    fun selectMusicTrack(track: MusicTrack?) = orchestrator.selectMusicTrack(track)
    fun addDeviceAudioTrack(uri: Uri) = orchestrator.addDeviceAudioTrack(uri)
    fun updateMusicVolume(volume: Float) = orchestrator.updateMusicVolume(volume)
    fun toggleFadeOut(enabled: Boolean) = orchestrator.toggleFadeOut(enabled)
    fun loadOnlineMusicCatalog(mood: MusicMoodFilter, query: String) =
        orchestrator.loadOnlineMusicCatalog(mood, query)
    fun toggleTrackPreview(track: MusicTrack) = orchestrator.toggleTrackPreview(track)
    fun stopAudioPreview() = orchestrator.stopAudioPreview()
    fun clearUserNotice() = orchestrator.clearUserNotice()

    // Export
    fun startExport() = orchestrator.startActiveCreationExport()
    fun saveCompletedExportToGallery() = orchestrator.saveCompletedExportToGallery()
    fun resetExportState() = orchestrator.resetExportState()
    fun cancelExport() = orchestrator.cancelExport()

    override fun onCleared() {
        super.onCleared()
        orchestrator.dispose()
    }
}
