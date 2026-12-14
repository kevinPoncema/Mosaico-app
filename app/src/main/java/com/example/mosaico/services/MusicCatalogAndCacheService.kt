package com.example.mosaico.services

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.MusicSourceType
import com.example.mosaico.domain.MusicCatalogPort
import com.example.mosaico.domain.MusicTrack
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

private interface FreeToUseMusicApi {
    @GET(AppMediaConfig.FREE_MUSIC_TRACKS_ENDPOINT)
    suspend fun getTracks(
        @Query("search") search: String? = null,
        @Query("mood") mood: String? = null,
        @Query("limit") limit: Int = AppMediaConfig.ONLINE_CATALOG_PAGE_LIMIT
    ): JsonElement
}

/**
 * Unified music catalog and progressive local cache manager:
 * 1) Safely discovers offline bundled tracks in res/raw/ (zero crash even when empty).
 * 2) Queries Free To Use Music API via Retrofit + OkHttp with mood & search filtering.
 * 3) Progressively downloads remote audio files into cacheDir/music_cache on demand.
 * 4) Resolves metadata for user-picked local MP3/M4A files.
 */
class MusicCatalogAndCacheService(
    private val context: Context
) : MusicCatalogPort {

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(AppMediaConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AppMediaConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val api: FreeToUseMusicApi by lazy {
        Retrofit.Builder()
            .baseUrl(AppMediaConfig.FREE_MUSIC_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FreeToUseMusicApi::class.java)
    }

    private val cacheDirectory: File
        get() = File(context.cacheDir, AppMediaConfig.AUDIO_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }

    override fun getBundledOfflineTracks(): List<MusicTrack> {
        // Reflect safely over R.raw so the app never fails if no audio files exist in res/raw/
        val rawFields = runCatching {
            val rawClass = Class.forName("${context.packageName}.R\$raw")
            rawClass.fields
        }.getOrElse { emptyArray() }

        return rawFields.mapNotNull { field ->
            runCatching {
                val resId = field.getInt(null)
                val rawName = field.name
                val displayTitle = rawName
                    .replace('_', ' ')
                    .split(' ')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word ->
                        word.replaceFirstChar { ch ->
                            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                        }
                    }

                val durationMs = readRawResourceDurationMs(resId)
                MusicTrack(
                    id = "raw_$rawName",
                    title = displayTitle.ifBlank { rawName },
                    artist = "Incluida en ${AppMediaConfig.APP_DISPLAY_NAME}",
                    durationMs = durationMs,
                    moodTag = inferMoodLabelFromName(rawName),
                    sourceType = MusicSourceType.BUNDLED_OFFLINE,
                    rawResId = resId
                )
            }.getOrNull()
        }
    }

    override suspend fun fetchOnlineCatalog(
        mood: MusicMoodFilter,
        query: String
    ): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedQuery = query.trim()
            val effectiveSearch = when {
                trimmedQuery.isNotBlank() -> trimmedQuery
                mood != MusicMoodFilter.ALL -> mood.queryTerm
                else -> null
            }
            val effectiveMood = mood.queryTerm.takeIf { it.isNotBlank() }

            val response = api.getTracks(
                search = effectiveSearch,
                mood = effectiveMood,
                limit = AppMediaConfig.ONLINE_CATALOG_PAGE_LIMIT
            )
            val parsed = parseTracksFromJson(response)

            // Apply client-side filter refinement if API returns broader results
            val filterNeedle = (trimmedQuery.ifBlank { mood.queryTerm }).lowercase(Locale.getDefault())
            if (filterNeedle.isBlank()) {
                parsed
            } else {
                val filtered = parsed.filter { track ->
                    track.title.lowercase(Locale.getDefault()).contains(filterNeedle) ||
                        track.artist.lowercase(Locale.getDefault()).contains(filterNeedle) ||
                        track.moodTag.lowercase(Locale.getDefault()).contains(filterNeedle)
                }
                filtered.ifEmpty { parsed }
            }
        }
    }

    override suspend fun resolvePlayableUri(track: MusicTrack): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            when (track.sourceType) {
                MusicSourceType.BUNDLED_OFFLINE -> {
                    val resId = track.rawResId ?: error("La pista local no tiene recurso asociado.")
                    "android.resource://${context.packageName}/$resId".toUri()
                }
                MusicSourceType.DEVICE_STORAGE -> {
                    track.localUri ?: error("El archivo de audio del teléfono no está disponible.")
                }
                MusicSourceType.ONLINE_CATALOG -> {
                    val existingCached = track.cachedFilePath?.let { File(it) }
                    if (existingCached != null && existingCached.exists() && existingCached.length() > 0L) {
                        return@runCatching Uri.fromFile(existingCached)
                    }

                    val remoteUrl = track.remoteUrl
                        ?: error("La pista seleccionada no tiene enlace de descarga.")
                    val safeFileName = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".mp3"
                    val cachedFile = File(cacheDirectory, safeFileName)
                    if (cachedFile.exists() && cachedFile.length() > 0L) {
                        return@runCatching Uri.fromFile(cachedFile)
                    }

                    downloadToCache(remoteUrl, cachedFile)
                    Uri.fromFile(cachedFile)
                }
            }
        }
    }

    override fun createTrackFromDeviceUri(uri: Uri): MusicTrack {
        val fileName = queryDisplayName(uri) ?: "Audio del dispositivo"
        val cleanTitle = fileName.substringBeforeLast('.').ifBlank { fileName }
        val durationMs = readUriDurationMs(uri)
        return MusicTrack(
            id = "device_${uri.toString().hashCode()}",
            title = cleanTitle,
            artist = "Mi teléfono",
            durationMs = durationMs,
            moodTag = "Audio local",
            sourceType = MusicSourceType.DEVICE_STORAGE,
            localUri = uri
        )
    }

    private fun downloadToCache(url: String, destination: File) {
        val request = Request.Builder().url(url).build()
        val tempFile = File(destination.parentFile, "${destination.name}.part")
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Error de descarga HTTP ${response.code}")
            }
            response.body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        if (destination.exists()) {
            destination.delete()
        }
        if (!tempFile.renameTo(destination)) {
            tempFile.copyTo(destination, overwrite = true)
            tempFile.delete()
        }
    }

    private fun parseTracksFromJson(root: JsonElement): List<MusicTrack> {
        val arrayElement = when {
            root.isJsonArray -> root.asJsonArray
            root.isJsonObject -> {
                val obj = root.asJsonObject
                when {
                    obj.has("tracks") && obj.get("tracks").isJsonArray -> obj.getAsJsonArray("tracks")
                    obj.has("data") && obj.get("data").isJsonArray -> obj.getAsJsonArray("data")
                    obj.has("results") && obj.get("results").isJsonArray -> obj.getAsJsonArray("results")
                    obj.has("items") && obj.get("items").isJsonArray -> obj.getAsJsonArray("items")
                    else -> null
                }
            }
            else -> null
        } ?: return emptyList()

        return arrayElement.mapNotNull { item ->
            if (!item.isJsonObject) return@mapNotNull null
            val obj = item.asJsonObject
            val audioUrl = obj.firstString("audioUrl", "audio_url", "downloadUrl", "download_url", "streamUrl", "previewUrl", "url", "mp3")
                ?: return@mapNotNull null
            if (!audioUrl.startsWith("http")) return@mapNotNull null

            val title = obj.firstString("title", "name") ?: "Pista gratuita"
            val artist = obj.firstString("artist", "artistName", "author", "creator") ?: "Free To Use Music"
            val id = obj.firstString("id", "_id", "slug") ?: "${title}_${artist}".hashCode().toString()
            val durationSeconds = obj.firstLong("duration", "durationSeconds", "length") ?: 90L
            val durationMs = if (durationSeconds > 1000L) durationSeconds else durationSeconds * 1000L
            val mood = obj.firstString("mood", "genre", "category") ?: "Música gratuita"

            MusicTrack(
                id = "online_$id",
                title = title,
                artist = artist,
                durationMs = durationMs,
                moodTag = mood,
                sourceType = MusicSourceType.ONLINE_CATALOG,
                remoteUrl = audioUrl
            )
        }
    }

    private fun JsonObject.firstString(vararg keys: String): String? {
        for (key in keys) {
            val el = get(key)
            if (el != null && el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                val value = el.asString.trim()
                if (value.isNotEmpty()) return value
            } else if (el != null && el.isJsonObject && key == "artist") {
                val nestedName = el.asJsonObject.firstString("name", "title")
                if (!nestedName.isNullOrBlank()) return nestedName
            }
        }
        return null
    }

    private fun JsonObject.firstLong(vararg keys: String): Long? {
        for (key in keys) {
            val el = get(key)
            if (el != null && el.isJsonPrimitive) {
                val parsed = runCatching { el.asLong }.getOrNull()
                if (parsed != null && parsed > 0L) return parsed
            }
        }
        return null
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun readUriDurationMs(uri: Uri): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 30_000L
        } finally {
            retriever.release()
        }
    }.getOrDefault(30_000L)

    private fun readRawResourceDurationMs(resId: Int): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            context.resources.openRawResourceFd(resId).use { afd ->
                retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
            }
        } finally {
            retriever.release()
        }
    }.getOrDefault(15_000L)

    private fun inferMoodLabelFromName(rawName: String): String {
        val lower = rawName.lowercase(Locale.getDefault())
        return when {
            lower.contains("cumple") || lower.contains("feliz") -> "Cumpleaños"
            lower.contains("piano") -> "Piano"
            lower.contains("amor") || lower.contains("roman") -> "Romántico"
            lower.contains("alegre") || lower.contains("fiesta") -> "Alegre"
            else -> "Sin internet"
        }
    }
}
