package com.example.mosaico.orchestrator

import android.graphics.Bitmap
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.AppThemeMode
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.AudioPreviewState
import com.example.mosaico.domain.CollageBorderSpec
import com.example.mosaico.domain.CollageProject
import com.example.mosaico.domain.ExportProgressState
import com.example.mosaico.domain.MusicTrack
import com.example.mosaico.domain.PhotoSlotTransform
import com.example.mosaico.domain.SelectedPhoto
import com.example.mosaico.domain.TextOverlaySpec
import com.example.mosaico.domain.VideoProject

data class CreationUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val mode: CreationMode = CreationMode.COLLAGE,
    val aspectRatio: ExportAspectRatio = ExportAspectRatio.SQUARE_1_1,
    val photos: List<SelectedPhoto> = emptyList(),

    // Collage JSON-driven style, border editor, and animation state
    val availableCollageStyles: List<CollageStyleConfig> = emptyList(),
    val selectedCollageStyle: CollageStyleConfig = CollageStyleConfig(),
    val userPinnedCollageStyle: Boolean = false,
    val collageBorderSpec: CollageBorderSpec = CollageBorderSpec(),
    val collageBackgroundColorArgb: Long = AppMediaConfig.DEFAULT_BACKGROUND_COLOR_ARGB,
    val slotTransforms: Map<Int, PhotoSlotTransform> = emptyMap(),
    val availableCollageAnimations: List<CollageAnimationConfig> = emptyList(),
    val selectedCollageAnimation: CollageAnimationConfig? = null,
    val collageAnimationDurationMs: Long = AppMediaConfig.DEFAULT_ANIM_COLLAGE_DURATION_MS,
    val showCollageParticles: Boolean = true,

    // Video studio state
    val frameStyle: FrameStylePreset = FrameStylePreset.THIN_BORDER,
    val frameColorArgb: Long = AppMediaConfig.DEFAULT_FRAME_COLOR_ARGB,
    val videoPhotoDurationMs: Long = AppMediaConfig.DEFAULT_PHOTO_DURATION_MS,
    val videoTransitionDurationMs: Long = AppMediaConfig.DEFAULT_TRANSITION_DURATION_MS,
    val videoTransitionEffects: Set<VideoTransitionEffect> = VideoTransitionEffect.DEFAULT_SELECTION,
    val videoFilter: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val textOverlay: TextOverlaySpec = TextOverlaySpec(),
    val selectedMusicTrack: MusicTrack? = null,
    val musicVolume: Float = AppMediaConfig.DEFAULT_AUDIO_VOLUME,
    val fadeOutEnabled: Boolean = true,
    val bundledTracks: List<MusicTrack> = emptyList(),
    val onlineTracks: List<MusicTrack> = emptyList(),
    val onlineLoading: Boolean = false,
    val onlineError: String? = null,
    val selectedMusicMood: MusicMoodFilter = MusicMoodFilter.ALL,
    val musicSearchQuery: String = "",
    val audioPreviewState: AudioPreviewState = AudioPreviewState(),

    // Export & feedback
    val exportState: ExportProgressState = ExportProgressState.Idle,
    val renderedPreviewBitmap: Bitmap? = null,
    val isSavingToGallery: Boolean = false,
    val userNoticeMessage: String? = null
) {
    val canProceedToStudio: Boolean
        get() {
            val minNeeded = if (mode == CreationMode.COLLAGE && selectedCollageStyle.isStitch) {
                selectedCollageStyle.minPhotos.coerceAtLeast(2)
            } else {
                mode.minPhotos
            }
            return photos.size >= minNeeded
        }

    val remainingPhotoCapacity: Int
        get() = (mode.maxPhotos - photos.size).coerceAtLeast(0)

    val maxAllowedTransitionMs: Long
        get() = (videoPhotoDurationMs / 2L)
            .coerceAtMost(AppMediaConfig.MAX_TRANSITION_DURATION_MS)
            .coerceAtLeast(AppMediaConfig.MIN_TRANSITION_DURATION_MS)

    val isAnimatedCollage: Boolean
        get() = mode == CreationMode.COLLAGE && selectedCollageAnimation != null

    fun toCollageProject(): CollageProject = CollageProject(
        photos = photos,
        aspectRatio = aspectRatio,
        style = selectedCollageStyle,
        borderSpec = collageBorderSpec,
        backgroundColorArgb = collageBackgroundColorArgb,
        slotTransforms = slotTransforms,
        textOverlay = textOverlay,
        animation = selectedCollageAnimation,
        animationDurationMs = collageAnimationDurationMs,
        showAnimationParticles = showCollageParticles
    )

    fun toVideoProject(): VideoProject = VideoProject(
        photos = photos,
        aspectRatio = aspectRatio,
        frameStyle = frameStyle,
        frameColorArgb = frameColorArgb,
        photoDurationMs = videoPhotoDurationMs,
        transitionDurationMs = videoTransitionDurationMs.coerceIn(
            AppMediaConfig.MIN_TRANSITION_DURATION_MS,
            maxAllowedTransitionMs
        ),
        transitionEffects = videoTransitionEffects,
        filter = videoFilter,
        textOverlay = textOverlay,
        musicTrack = selectedMusicTrack,
        musicVolume = musicVolume,
        fadeOutEnabled = fadeOutEnabled
    )
}
