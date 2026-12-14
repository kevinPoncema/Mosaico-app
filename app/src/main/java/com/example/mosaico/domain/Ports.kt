package com.example.mosaico.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import kotlinx.coroutines.flow.StateFlow
import java.io.File

interface ImageDecoderPort {
    suspend fun decodeSafely(
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap?
}

interface CollageCatalogPort {
    fun getAllStyles(): List<CollageStyleConfig>
    fun getAllAnimations(): List<CollageAnimationConfig>
    fun recommendedStyleForPhotoCount(photoCount: Int): CollageStyleConfig
}

interface CollageRendererPort {
    suspend fun renderCollage(
        project: CollageProject,
        targetWidthPx: Int,
        targetHeightPx: Int,
        onProgress: (progress: Float, stageLabel: String) -> Unit = { _, _ -> }
    ): Bitmap

    /**
     * Draws a single frame of a static or animated collage directly onto an Android Canvas.
     * Shared across static JPG export, live Compose preview, and hardware MP4 Surface rendering.
     */
    fun renderCollageFrame(
        canvas: Canvas,
        project: CollageProject,
        decodedBitmaps: List<Bitmap?>,
        widthPx: Int,
        heightPx: Int,
        normalizedTime: Float = 1f
    )

    fun renderOverlayOnly(
        widthPx: Int,
        heightPx: Int,
        frameStyle: FrameStylePreset,
        frameColorArgb: Long,
        textOverlay: TextOverlaySpec
    ): Bitmap
}

interface AnimatedCollageExporterPort {
    suspend fun exportAnimatedCollage(
        project: CollageProject,
        outputFile: File,
        onProgress: (progress: Float, stageLabel: String) -> Unit
    ): File

    fun cancelActiveExport()
}

interface VideoExporterPort {
    val progressFlow: StateFlow<Float>

    suspend fun exportVideo(
        project: VideoProject,
        resolvedMusicUri: Uri?,
        outputFile: File,
        onProgress: (progress: Float, stageLabel: String) -> Unit
    ): File

    fun cancelActiveExport()
}

interface MusicCatalogPort {
    fun getBundledOfflineTracks(): List<MusicTrack>

    suspend fun fetchOnlineCatalog(
        mood: MusicMoodFilter,
        query: String
    ): Result<List<MusicTrack>>

    suspend fun resolvePlayableUri(track: MusicTrack): Result<Uri>

    fun createTrackFromDeviceUri(uri: Uri): MusicTrack
}

interface AudioPreviewPort {
    val previewState: StateFlow<AudioPreviewState>

    fun togglePreview(
        track: MusicTrack,
        playableUri: Uri,
        volume: Float
    )

    fun updateVolume(volume: Float)

    fun stopPreview()

    fun release()
}

interface MediaPublisherPort {
    fun createTempExportFile(isVideoOutput: Boolean): File

    fun getShareUri(file: File): Uri

    suspend fun saveToPublicGallery(
        file: File,
        isVideoOutput: Boolean
    ): Result<GalleryPublishResult>
}
