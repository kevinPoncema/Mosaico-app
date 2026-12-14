package com.example.mosaico.domain

import android.net.Uri
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicSourceType
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import java.io.File
import java.util.UUID

data class SelectedPhoto(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri
)

data class PhotoSlotTransform(
    val scale: Float = AppMediaConfig.MIN_PHOTO_ZOOM,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f
)

data class TextOverlaySpec(
    val text: String = "",
    val fontPreset: TextFontPreset = TextFontPreset.CLASSIC_SERIF,
    val colorArgb: Long = AppMediaConfig.DEFAULT_TEXT_COLOR_ARGB,
    val hasSoftBackdrop: Boolean = true,
    val position: TextVerticalPosition = TextVerticalPosition.BOTTOM,
    val customXFraction: Float = 0.5f,
    val customYFraction: Float = TextVerticalPosition.BOTTOM.defaultNormalizedY
)

/**
 * Complete customization state for the dedicated Collage Border & Margin Editor.
 */
data class CollageBorderSpec(
    val outerMarginDp: Float = AppMediaConfig.DEFAULT_OUTER_MARGIN_DP,
    val innerSpacingDp: Float = AppMediaConfig.DEFAULT_COLLAGE_SPACING_DP,
    val cornerRadiusDp: Float = AppMediaConfig.DEFAULT_COLLAGE_CORNER_RADIUS_DP,
    val cellStrokeWidthDp: Float = AppMediaConfig.DEFAULT_CELL_BORDER_DP,
    val cellStrokeColorArgb: Long = AppMediaConfig.DEFAULT_CELL_BORDER_COLOR_ARGB,
    val cellStrokeStyle: CellBorderStyle = CellBorderStyle.SOLID,
    val outerFrameStyle: FrameStylePreset = FrameStylePreset.THIN_BORDER,
    val outerFrameColorArgb: Long = AppMediaConfig.DEFAULT_FRAME_COLOR_ARGB
)

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val moodTag: String,
    val sourceType: MusicSourceType,
    val rawResId: Int? = null,
    val remoteUrl: String? = null,
    val localUri: Uri? = null,
    val cachedFilePath: String? = null
)

data class CollageProject(
    val photos: List<SelectedPhoto>,
    val aspectRatio: ExportAspectRatio = ExportAspectRatio.SQUARE_1_1,
    val style: CollageStyleConfig = CollageStyleConfig(),
    val borderSpec: CollageBorderSpec = CollageBorderSpec(),
    val backgroundColorArgb: Long = AppMediaConfig.DEFAULT_BACKGROUND_COLOR_ARGB,
    val slotTransforms: Map<Int, PhotoSlotTransform> = emptyMap(),
    val textOverlay: TextOverlaySpec = TextOverlaySpec(),
    val animation: CollageAnimationConfig? = null,
    val animationDurationMs: Long = AppMediaConfig.DEFAULT_ANIM_COLLAGE_DURATION_MS,
    val showAnimationParticles: Boolean = true
) {
    val isAnimated: Boolean
        get() = animation != null

    /**
     * Effective preview aspect ratio. For STITCH styles, dynamically reflects the stitched strip proportion.
     */
    fun effectivePreviewAspectRatio(): Float {
        val (w, h) = aspectRatio.resolveExportDimensions(
            style = style,
            photoCount = photos.size.coerceAtLeast(2),
            forVideo = isAnimated
        )
        return (w.toFloat() / h.toFloat()).coerceIn(0.42f, 2.2f)
    }
}

data class VideoProject(
    val photos: List<SelectedPhoto>,
    val aspectRatio: ExportAspectRatio = ExportAspectRatio.VERTICAL_9_16,
    val frameStyle: FrameStylePreset = FrameStylePreset.THIN_BORDER,
    val frameColorArgb: Long = AppMediaConfig.DEFAULT_FRAME_COLOR_ARGB,
    val photoDurationMs: Long = AppMediaConfig.DEFAULT_PHOTO_DURATION_MS,
    val transitionDurationMs: Long = AppMediaConfig.DEFAULT_TRANSITION_DURATION_MS,
    val transitionEffects: Set<VideoTransitionEffect> = VideoTransitionEffect.DEFAULT_SELECTION,
    val filter: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val textOverlay: TextOverlaySpec = TextOverlaySpec(),
    val musicTrack: MusicTrack? = null,
    val musicVolume: Float = AppMediaConfig.DEFAULT_AUDIO_VOLUME,
    val fadeOutEnabled: Boolean = true
) {
    val totalDurationMs: Long
        get() = photos.size.coerceAtLeast(1) * photoDurationMs
}

sealed interface ExportProgressState {
    data object Idle : ExportProgressState

    data class InProgress(
        val progress: Float,
        val stageLabel: String
    ) : ExportProgressState

    data class Completed(
        val outputFile: File,
        val shareUri: Uri,
        val mode: CreationMode,
        val isVideoOutput: Boolean = mode == CreationMode.VIDEO,
        val savedToGallery: Boolean = false,
        val galleryDisplayPath: String? = null
    ) : ExportProgressState

    data class Error(
        val message: String
    ) : ExportProgressState
}

data class AudioPreviewState(
    val playingTrackId: String? = null,
    val isLoading: Boolean = false,
    val progressFraction: Float = 0f,
    val errorMessage: String? = null
)

data class GalleryPublishResult(
    val savedUri: Uri,
    val displayPath: String
)
