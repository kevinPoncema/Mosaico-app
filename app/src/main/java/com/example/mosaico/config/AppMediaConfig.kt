package com.example.mosaico.config

/**
 * Centralized application configuration to eliminate magic numbers, URLs,
 * color literals, and formatting constants across UI and media services.
 */
object AppMediaConfig {
    const val APP_DISPLAY_NAME = "Mosaico"
    const val APP_SUBTITLE = "Crea collages y videos en tu teléfono, sin anuncios ni internet"
    const val PREFS_NAME = "mosaico_preferences"
    const val KEY_THEME_MODE = "theme_mode"

    const val COLLAGE_STYLES_ASSET = "collage_styles.json"
    const val COLLAGE_ANIMATIONS_ASSET = "collage_animations.json"

    const val MIN_PHOTOS_COLLAGE = 1
    const val MAX_PHOTOS_COLLAGE = 9
    const val MIN_PHOTOS_VIDEO = 2
    const val MAX_PHOTOS_VIDEO = 15

    val QUICK_PHOTO_DURATIONS_MS: List<Long> = listOf(2000L, 3000L, 4000L, 6000L)
    const val MIN_PHOTO_DURATION_MS = 1500L
    const val MAX_PHOTO_DURATION_MS = 8000L
    const val DEFAULT_PHOTO_DURATION_MS = 3000L

    val QUICK_TRANSITION_DURATIONS_MS: List<Long> = listOf(300L, 600L, 1000L, 1500L)
    const val MIN_TRANSITION_DURATION_MS = 200L
    const val MAX_TRANSITION_DURATION_MS = 2000L
    const val DEFAULT_TRANSITION_DURATION_MS = 600L

    const val MIN_ANIM_COLLAGE_DURATION_MS = 3000L
    const val MAX_ANIM_COLLAGE_DURATION_MS = 10000L
    const val DEFAULT_ANIM_COLLAGE_DURATION_MS = 6000L
    const val ANIMATED_COLLAGE_BITRATE_BPS = 8_000_000
    const val COLLAGE_ANIMATION_TICK_MS = 33L

    const val OUTPUT_FPS = 30
    const val JPEG_EXPORT_QUALITY = 95
    const val AUDIO_FADE_OUT_MS = 2000L
    const val PREVIEW_AUDIO_LIMIT_MS = 15000L

    const val STITCH_SEGMENT_PX = 640
    const val MAX_STITCH_JPG_DIMENSION = 3840
    const val MAX_VIDEO_CODEC_DIMENSION = 1920

    const val GALLERY_ALBUM_NAME = "Recuerdos"
    const val GALLERY_PICTURES_DISPLAY_PATH = "Galería / Recuerdos"
    const val GALLERY_MOVIES_DISPLAY_PATH = "Galería / Recuerdos"
    const val AUDIO_CACHE_DIR = "music_cache"
    const val EXPORT_CACHE_DIR = "exports"
    const val VIDEO_FRAME_CACHE_DIR = "video_frames"

    const val FREE_MUSIC_API_BASE_URL = "https://api.freetouse.com/v3/"
    const val FREE_MUSIC_TRACKS_ENDPOINT = "music/tracks"
    const val NETWORK_TIMEOUT_SECONDS = 20L
    const val ONLINE_CATALOG_PAGE_LIMIT = 24

    const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"

    const val EXPORT_JPEG_MIME = "image/jpeg"
    const val EXPORT_MP4_MIME = "video/mp4"
    const val EXPORT_JPEG_EXTENSION = ".jpg"
    const val EXPORT_MP4_EXTENSION = ".mp4"
    const val COLLAGE_FILE_PREFIX = "Mosaico_Collage_"
    const val VIDEO_FILE_PREFIX = "Mosaico_Video_"
    const val TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss"

    const val MIN_OUTER_MARGIN_DP = 0f
    const val MAX_OUTER_MARGIN_DP = 40f
    const val DEFAULT_OUTER_MARGIN_DP = 14f

    const val MIN_COLLAGE_SPACING_DP = 0f
    const val MAX_COLLAGE_SPACING_DP = 28f
    const val DEFAULT_COLLAGE_SPACING_DP = 10f

    const val MIN_COLLAGE_CORNER_RADIUS_DP = 0f
    const val MAX_COLLAGE_CORNER_RADIUS_DP = 36f
    const val DEFAULT_COLLAGE_CORNER_RADIUS_DP = 14f

    const val MIN_CELL_BORDER_DP = 0f
    const val MAX_CELL_BORDER_DP = 14f
    const val DEFAULT_CELL_BORDER_DP = 0f
    const val DEFAULT_CELL_BORDER_COLOR_ARGB = 0xFFFFFFFFL

    const val COLLAGE_PREVIEW_MAX_DIMENSION = 900
    const val VIDEO_PREPARED_IMAGE_MAX_DIMENSION = 1920
    const val DEFAULT_FRAME_MARGIN_RATIO = 0.048f
    const val EDITORIAL_FOOTER_RATIO = 0.20f
    const val EDITORIAL_FOOTER_TEXT_SIZE_RATIO = 0.056f
    const val MIN_PHOTO_ZOOM = 1.0f
    const val MAX_PHOTO_ZOOM = 3.5f
    const val MAX_PHOTO_PAN_FRACTION = 0.65f

    const val DEFAULT_AUDIO_VOLUME = 0.85f
    const val MIN_AUDIO_VOLUME = 0.10f
    const val MAX_AUDIO_VOLUME = 1.0f

    const val TRANSFORMER_POLL_INTERVAL_MS = 120L
    const val VIDEO_PREVIEW_TICK_MS = 45L
    const val PREVIEW_AUDIO_POLL_INTERVAL_MS = 200L

    const val DEFAULT_TEXT_SIZE_RATIO = 0.048f
    const val TEXT_HORIZONTAL_PADDING_RATIO = 0.045f
    const val TEXT_VERTICAL_PADDING_RATIO = 0.022f
    const val TEXT_BACKDROP_CORNER_RATIO = 0.025f
    const val TEXT_BACKDROP_ALPHA = 185
    const val TEXT_SHADOW_RADIUS_RATIO = 0.008f
    const val MAX_DEDICATION_LENGTH = 90

    const val DEFAULT_BACKGROUND_COLOR_ARGB = 0xFFFFFFFFL
    const val DEFAULT_FRAME_COLOR_ARGB = 0xFFE09F3EL
    const val DEFAULT_TEXT_COLOR_ARGB = 0xFF1C1B1FL

    const val PRIVACY_PROCESSING_NOTICE =
        "Procesando 100 % en tu teléfono para proteger tu privacidad: tus fotos nunca salen de tu dispositivo."

    val QUICK_DEDICATION_PHRASES: List<String> = listOf(
        "¡Felicidades!",
        "Un recuerdo especial",
        "Con mucho cariño",
        "Momentos inolvidables"
    )

    val COLLAGE_BACKGROUND_SWATCHES: List<ColorSwatchOption> = listOf(
        ColorSwatchOption("Blanco", 0xFFFFFFFF),
        ColorSwatchOption("Marfil", 0xFFFAF8F5),
        ColorSwatchOption("Lino", 0xFFF5F2EC),
        ColorSwatchOption("Durazno", 0xFFFFEDE8),
        ColorSwatchOption("Salvia", 0xFFE8F1EA),
        ColorSwatchOption("Terracota", 0xFFA43716),
        ColorSwatchOption("Grafito", 0xFF1C1B1F)
    )

    val FRAME_COLOR_SWATCHES: List<ColorSwatchOption> = listOf(
        ColorSwatchOption("Dorado", 0xFFE09F3E),
        ColorSwatchOption("Terracota", 0xFFA43716),
        ColorSwatchOption("Coral", 0xFFD95D39),
        ColorSwatchOption("Blanco", 0xFFFFFFFF),
        ColorSwatchOption("Petróleo", 0xFF006575),
        ColorSwatchOption("Bosque", 0xFF1B7A43),
        ColorSwatchOption("Carbón", 0xFF1C1B1F)
    )

    val TEXT_COLOR_SWATCHES: List<ColorSwatchOption> = listOf(
        ColorSwatchOption("Carbón", 0xFF1C1B1F),
        ColorSwatchOption("Terracota", 0xFFA43716),
        ColorSwatchOption("Dorado", 0xFF835500),
        ColorSwatchOption("Blanco", 0xFFFFFFFF),
        ColorSwatchOption("Petróleo", 0xFF006575),
        ColorSwatchOption("Bosque", 0xFF1B7A43),
        ColorSwatchOption("Vino", 0xFF601500)
    )

    val CELL_BORDER_COLOR_SWATCHES: List<ColorSwatchOption> = listOf(
        ColorSwatchOption("Blanco", 0xFFFFFFFF),
        ColorSwatchOption("Marfil", 0xFFFAF8F5),
        ColorSwatchOption("Dorado", 0xFFE09F3E),
        ColorSwatchOption("Terracota", 0xFFA43716),
        ColorSwatchOption("Coral", 0xFFD95D39),
        ColorSwatchOption("Bosque", 0xFF1B7A43),
        ColorSwatchOption("Carbón", 0xFF1C1B1F)
    )
}

data class ColorSwatchOption(
    val label: String,
    val argb: Long
)
