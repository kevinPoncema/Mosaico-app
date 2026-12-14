package com.example.mosaico.services

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.domain.GalleryPublishResult
import com.example.mosaico.domain.MediaPublisherPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Publishes exported static collages (.jpg) and animated collages / videos (.mp4) to public
 * Pictures/Recuerdos and Movies/Recuerdos folders via scoped MediaStore APIs
 * and exposes secure FileProvider URIs for instant sharing (WhatsApp, etc.).
 */
class MediaStorePublisherService(
    private val context: Context
) : MediaPublisherPort {

    private val exportCacheDir: File
        get() = File(context.cacheDir, AppMediaConfig.EXPORT_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }

    override fun createTempExportFile(isVideoOutput: Boolean): File {
        val timestamp = SimpleDateFormat(
            AppMediaConfig.TIMESTAMP_PATTERN,
            Locale.US
        ).format(Date())
        val fileName = if (isVideoOutput) {
            "${AppMediaConfig.VIDEO_FILE_PREFIX}$timestamp${AppMediaConfig.EXPORT_MP4_EXTENSION}"
        } else {
            "${AppMediaConfig.COLLAGE_FILE_PREFIX}$timestamp${AppMediaConfig.EXPORT_JPEG_EXTENSION}"
        }
        return File(exportCacheDir, fileName)
    }

    override fun getShareUri(file: File): Uri {
        val authority = "${context.packageName}${AppMediaConfig.FILE_PROVIDER_AUTHORITY_SUFFIX}"
        return FileProvider.getUriForFile(context, authority, file)
    }

    override suspend fun saveToPublicGallery(
        file: File,
        isVideoOutput: Boolean
    ): Result<GalleryPublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 0L) {
                "El archivo exportado no existe o está vacío."
            }

            val resolver = context.contentResolver
            val (collectionUri, mimeType, relativeDir, displayPath) = if (isVideoOutput) {
                Quadruple(
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    AppMediaConfig.EXPORT_MP4_MIME,
                    "${Environment.DIRECTORY_MOVIES}/${AppMediaConfig.GALLERY_ALBUM_NAME}",
                    AppMediaConfig.GALLERY_MOVIES_DISPLAY_PATH
                )
            } else {
                Quadruple(
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    AppMediaConfig.EXPORT_JPEG_MIME,
                    "${Environment.DIRECTORY_PICTURES}/${AppMediaConfig.GALLERY_ALBUM_NAME}",
                    AppMediaConfig.GALLERY_PICTURES_DISPLAY_PATH
                )
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val targetUri = resolver.insert(collectionUri, values)
                ?: error("No se pudo crear el archivo en la galería del dispositivo.")

            try {
                resolver.openOutputStream(targetUri)?.use { outputStream ->
                    FileInputStream(file).use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: error("No se pudo escribir el archivo en la galería.")

                val completedValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(targetUri, completedValues, null, null)

                GalleryPublishResult(
                    savedUri = targetUri,
                    displayPath = displayPath
                )
            } catch (ex: Exception) {
                resolver.delete(targetUri, null, null)
                throw ex
            }
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
