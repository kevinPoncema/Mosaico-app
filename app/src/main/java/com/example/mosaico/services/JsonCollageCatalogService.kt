package com.example.mosaico.services

import android.content.Context
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageAnimationsDocument
import com.example.mosaico.config.CollageSlotConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CollageStylesDocument
import com.example.mosaico.config.SlotShapeConfig
import com.example.mosaico.domain.CollageCatalogPort
import com.google.gson.Gson

/**
 * Loads dynamic collage templates and motion presets from bundled JSON configuration
 * files in assets/ (collage_styles.json & collage_animations.json), with safe fallback
 * defaults so adding or editing JSON entries updates the app dynamically without code edits.
 */
class JsonCollageCatalogService(
    private val context: Context,
    private val gson: Gson = Gson()
) : CollageCatalogPort {
    private val cachedStyles: List<CollageStyleConfig> by lazy { loadStylesFromAssets() }
    private val cachedAnimations: List<CollageAnimationConfig> by lazy { loadAnimationsFromAssets() }

    override fun getAllStyles(): List<CollageStyleConfig> = cachedStyles

    override fun getAllAnimations(): List<CollageAnimationConfig> = cachedAnimations

    override fun recommendedStyleForPhotoCount(photoCount: Int): CollageStyleConfig {
        val styles = getAllStyles()
        val exactClassic = styles.firstOrNull { style ->
            !style.isStitch &&
                style.category.equals("CLASSIC", ignoreCase = true) &&
                photoCount in style.minPhotos..style.maxPhotos
        }
        return exactClassic
            ?: styles.firstOrNull { !it.isStitch && photoCount in it.minPhotos..it.maxPhotos }
            ?: styles.first()
    }

    private fun loadStylesFromAssets(): List<CollageStyleConfig> {
        val parsed = runCatching {
            context.assets.open(AppMediaConfig.COLLAGE_STYLES_ASSET).bufferedReader().use { reader ->
                gson.fromJson(reader, CollageStylesDocument::class.java)?.styles.orEmpty()
            }
        }.getOrElse { emptyList() }

        return parsed.ifEmpty { listOf(fallbackSingleStyle()) }
    }

    private fun loadAnimationsFromAssets(): List<CollageAnimationConfig> {
        return runCatching {
            context.assets.open(AppMediaConfig.COLLAGE_ANIMATIONS_ASSET).bufferedReader().use { reader ->
                gson.fromJson(reader, CollageAnimationsDocument::class.java)?.animations.orEmpty()
            }
        }.getOrElse { emptyList() }
    }

    private fun fallbackSingleStyle(): CollageStyleConfig = CollageStyleConfig(
        id = "classic_single",
        name = "1 Foto",
        category = "CLASSIC",
        minPhotos = 1,
        maxPhotos = 1,
        slots = listOf(
            CollageSlotConfig(0f, 0f, 1f, 1f, shape = SlotShapeConfig("RECTANGLE"))
        )
    )
}
