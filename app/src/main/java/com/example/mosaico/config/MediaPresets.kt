package com.example.mosaico.config

import android.graphics.RectF

enum class CreationMode(
    val title: String,
    val subtitle: String,
    val minPhotos: Int,
    val maxPhotos: Int
) {
    COLLAGE(
        title = "Collage de Fotos",
        subtitle = "Combina de 1 a 9 fotos con marcos y texto",
        minPhotos = AppMediaConfig.MIN_PHOTOS_COLLAGE,
        maxPhotos = AppMediaConfig.MAX_PHOTOS_COLLAGE
    ),
    VIDEO(
        title = "Video con Música",
        subtitle = "Transiciones animadas, filtros y canciones",
        minPhotos = AppMediaConfig.MIN_PHOTOS_VIDEO,
        maxPhotos = AppMediaConfig.MAX_PHOTOS_VIDEO
    )
}

enum class ExportAspectRatio(
    val shortLabel: String,
    val displayName: String,
    val description: String,
    val widthPx: Int,
    val heightPx: Int
) {
    SQUARE_1_1(
        shortLabel = "1:1",
        displayName = "Cuadrado 1:1",
        description = "Perfil y publicaciones",
        widthPx = 1080,
        heightPx = 1080
    ),
    PORTRAIT_4_5(
        shortLabel = "4:5",
        displayName = "Retrato 4:5",
        description = "Feed vertical clásico",
        widthPx = 1080,
        heightPx = 1350
    ),
    CLASSIC_3_4(
        shortLabel = "3:4",
        displayName = "Álbum 3:4",
        description = "Postal impresa",
        widthPx = 1080,
        heightPx = 1440
    ),
    VERTICAL_9_16(
        shortLabel = "9:16",
        displayName = "Vertical 9:16",
        description = "Estados e historias",
        widthPx = 1080,
        heightPx = 1920
    ),
    POSTER_2_3(
        shortLabel = "2:3",
        displayName = "Póster 2:3",
        description = "Fotografía tradicional",
        widthPx = 1080,
        heightPx = 1620
    ),
    LANDSCAPE_16_9(
        shortLabel = "16:9",
        displayName = "Panorámico 16:9",
        description = "Pantalla completa",
        widthPx = 1920,
        heightPx = 1080
    );

    val ratio: Float
        get() = widthPx.toFloat() / heightPx.toFloat()

    /**
     * Computes export dimensions. For STITCH styles, expands dynamically along the stitch axis
     * while guaranteeing 16-pixel alignment when exporting hardware-encoded MP4 video.
     */
    fun resolveExportDimensions(
        style: CollageStyleConfig?,
        photoCount: Int,
        forVideo: Boolean
    ): Pair<Int, Int> {
        val dir = style?.resolvedStitchDirection() ?: StitchDirection.NONE
        val rawPair = when (dir) {
            StitchDirection.VERTICAL -> {
                val segments = photoCount.coerceIn(2, AppMediaConfig.MAX_PHOTOS_COLLAGE)
                val maxDim = if (forVideo) AppMediaConfig.MAX_VIDEO_CODEC_DIMENSION else AppMediaConfig.MAX_STITCH_JPG_DIMENSION
                val desiredHeight = (segments * AppMediaConfig.STITCH_SEGMENT_PX).coerceAtMost(maxDim)
                val width = if (forVideo) {
                    (desiredHeight * 0.5625f).toInt().coerceIn(720, 1080)
                } else {
                    1080
                }
                width to desiredHeight
            }
            StitchDirection.HORIZONTAL -> {
                val segments = photoCount.coerceIn(2, AppMediaConfig.MAX_PHOTOS_COLLAGE)
                val maxDim = if (forVideo) AppMediaConfig.MAX_VIDEO_CODEC_DIMENSION else AppMediaConfig.MAX_STITCH_JPG_DIMENSION
                val desiredWidth = (segments * AppMediaConfig.STITCH_SEGMENT_PX).coerceAtMost(maxDim)
                val height = if (forVideo) {
                    (desiredWidth * 0.5625f).toInt().coerceIn(720, 1080)
                } else {
                    1080
                }
                desiredWidth to height
            }
            StitchDirection.NONE -> widthPx to heightPx
        }
        return if (forVideo) {
            align16(rawPair.first) to align16(rawPair.second)
        } else {
            rawPair
        }
    }

    companion object {
        private fun align16(value: Int): Int {
            val clamped = value.coerceIn(256, AppMediaConfig.MAX_VIDEO_CODEC_DIMENSION)
            return (clamped / 16) * 16
        }
    }
}

enum class CellBorderStyle(
    val displayName: String,
    val description: String
) {
    SOLID("Sólido", "Contorno limpio continuo"),
    DASHED("Punteado", "Línea estilo costura"),
    DOUBLE("Doble", "Doble contorno fino"),
    SOFT_SHADOW("Sombra", "Relieve suave elevado")
}

enum class FrameStylePreset(
    val displayName: String,
    val description: String
) {
    NONE(
        displayName = "Sin marco",
        description = "Limpio sin bordes"
    ),
    THIN_BORDER(
        displayName = "Borde fino",
        description = "Línea editorial simple"
    ),
    DOUBLE_LINE(
        displayName = "Doble línea",
        description = "Marco clásico doble"
    ),
    FESTIVE_DOTS(
        displayName = "Decorado",
        description = "Borde con acentos"
    )
}

data class NormalizedCell(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun toRectF(): RectF = RectF(left, top, right, bottom)
}

enum class CollageGridLayout(
    val displayName: String,
    val slotCount: Int,
    val cells: List<NormalizedCell>
) {
    SINGLE_1(
        displayName = "1 foto",
        slotCount = 1,
        cells = listOf(
            NormalizedCell(0f, 0f, 1f, 1f)
        )
    ),
    TWO_VERTICAL(
        displayName = "2 vertical",
        slotCount = 2,
        cells = listOf(
            NormalizedCell(0f, 0f, 0.5f, 1f),
            NormalizedCell(0.5f, 0f, 1f, 1f)
        )
    ),
    TWO_HORIZONTAL(
        displayName = "2 horiz.",
        slotCount = 2,
        cells = listOf(
            NormalizedCell(0f, 0f, 1f, 0.5f),
            NormalizedCell(0f, 0.5f, 1f, 1f)
        )
    ),
    THREE_FEATURE(
        displayName = "3 fotos",
        slotCount = 3,
        cells = listOf(
            NormalizedCell(0f, 0f, 1f, 0.52f),
            NormalizedCell(0f, 0.52f, 0.5f, 1f),
            NormalizedCell(0.5f, 0.52f, 1f, 1f)
        )
    ),
    FOUR_GRID(
        displayName = "4 fotos",
        slotCount = 4,
        cells = listOf(
            NormalizedCell(0f, 0f, 0.5f, 0.5f),
            NormalizedCell(0.5f, 0f, 1f, 0.5f),
            NormalizedCell(0f, 0.5f, 0.5f, 1f),
            NormalizedCell(0.5f, 0.5f, 1f, 1f)
        )
    ),
    SIX_GRID(
        displayName = "6 fotos",
        slotCount = 6,
        cells = listOf(
            NormalizedCell(0f, 0f, 0.5f, 1f / 3f),
            NormalizedCell(0.5f, 0f, 1f, 1f / 3f),
            NormalizedCell(0f, 1f / 3f, 0.5f, 2f / 3f),
            NormalizedCell(0.5f, 1f / 3f, 1f, 2f / 3f),
            NormalizedCell(0f, 2f / 3f, 0.5f, 1f),
            NormalizedCell(0.5f, 2f / 3f, 1f, 1f)
        )
    ),
    NINE_GRID(
        displayName = "9 fotos",
        slotCount = 9,
        cells = listOf(
            NormalizedCell(0f, 0f, 1f / 3f, 1f / 3f),
            NormalizedCell(1f / 3f, 0f, 2f / 3f, 1f / 3f),
            NormalizedCell(2f / 3f, 0f, 1f, 1f / 3f),
            NormalizedCell(0f, 1f / 3f, 1f / 3f, 2f / 3f),
            NormalizedCell(1f / 3f, 1f / 3f, 2f / 3f, 2f / 3f),
            NormalizedCell(2f / 3f, 1f / 3f, 1f, 2f / 3f),
            NormalizedCell(0f, 2f / 3f, 1f / 3f, 1f),
            NormalizedCell(1f / 3f, 2f / 3f, 2f / 3f, 1f),
            NormalizedCell(2f / 3f, 2f / 3f, 1f, 1f)
        )
    );

    fun toRectFList(): List<RectF> = cells.map { it.toRectF() }

    companion object {
        fun recommendedForPhotoCount(photoCount: Int): CollageGridLayout = when {
            photoCount <= 1 -> SINGLE_1
            photoCount == 2 -> TWO_VERTICAL
            photoCount == 3 -> THREE_FEATURE
            photoCount == 4 -> FOUR_GRID
            photoCount <= 6 -> SIX_GRID
            else -> NINE_GRID
        }
    }
}

enum class VideoFilterPreset(
    val displayName: String,
    val redScale: Float,
    val greenScale: Float,
    val blueScale: Float,
    val contrastDelta: Float,
    val saturation: Float,
    val brightnessOffset: Float
) {
    ORIGINAL(
        displayName = "Original",
        redScale = 1.0f,
        greenScale = 1.0f,
        blueScale = 1.0f,
        contrastDelta = 0.0f,
        saturation = 1.0f,
        brightnessOffset = 0.0f
    ),
    WARM(
        displayName = "Cálido",
        redScale = 1.12f,
        greenScale = 1.03f,
        blueScale = 0.87f,
        contrastDelta = 0.06f,
        saturation = 1.08f,
        brightnessOffset = 6f
    ),
    LUMINOUS(
        displayName = "Luminoso",
        redScale = 1.07f,
        greenScale = 1.07f,
        blueScale = 1.05f,
        contrastDelta = 0.08f,
        saturation = 1.06f,
        brightnessOffset = 18f
    ),
    VINTAGE(
        displayName = "Vintage",
        redScale = 1.10f,
        greenScale = 0.98f,
        blueScale = 0.78f,
        contrastDelta = 0.10f,
        saturation = 0.68f,
        brightnessOffset = -4f
    ),
    BLACK_AND_WHITE(
        displayName = "Blanco y Negro",
        redScale = 1.0f,
        greenScale = 1.0f,
        blueScale = 1.0f,
        contrastDelta = 0.14f,
        saturation = 0.0f,
        brightnessOffset = 0f
    );

    fun toColorMatrixValues(): FloatArray {
        val invSat = 1f - saturation
        val lumR = 0.213f * invSat
        val lumG = 0.715f * invSat
        val lumB = 0.072f * invSat

        val contrastScale = 1f + contrastDelta
        val contrastTranslate = (-0.5f * contrastScale + 0.5f) * 255f + brightnessOffset

        return floatArrayOf(
            (lumR + saturation) * redScale * contrastScale,
            lumG * redScale * contrastScale,
            lumB * redScale * contrastScale,
            0f,
            contrastTranslate,

            lumR * greenScale * contrastScale,
            (lumG + saturation) * greenScale * contrastScale,
            lumB * greenScale * contrastScale,
            0f,
            contrastTranslate,

            lumR * blueScale * contrastScale,
            lumG * blueScale * contrastScale,
            (lumB + saturation) * blueScale * contrastScale,
            0f,
            contrastTranslate,

            0f, 0f, 0f, 1f, 0f
        )
    }
}

/**
 * Combinable transition & motion effects applied between and during video slides.
 * Multiple effects may be active simultaneously.
 */
enum class VideoTransitionEffect(
    val displayName: String,
    val description: String,
    val kenBurnsEndScale: Float = 1.15f,
    val zoomEntryStartScale: Float = 1.24f,
    val slideOffsetFraction: Float = 0.34f,
    val tiltStartDegrees: Float = 3.5f
) {
    SOFT_FADE(
        displayName = "Fundido suave",
        description = "Transición gradual de entrada y salida"
    ),
    KEN_BURNS(
        displayName = "Acercamiento suave",
        description = "Movimiento lento continuo en la foto"
    ),
    SLIDE(
        displayName = "Deslizamiento lateral",
        description = "Entrada lateral fluida al cambiar de foto"
    ),
    ZOOM_IN(
        displayName = "Zoom de entrada",
        description = "Ajuste dinámico al entrar cada foto"
    ),
    SUBTLE_TILT(
        displayName = "Giro sutil",
        description = "Inclinación suave que se endereza"
    );

    companion object {
        val DEFAULT_SELECTION: Set<VideoTransitionEffect> = setOf(SOFT_FADE, KEN_BURNS)
    }
}

enum class MusicSourceType(
    val tabLabel: String,
    val subtitle: String
) {
    BUNDLED_OFFLINE(
        tabLabel = "En la app",
        subtitle = "Sin internet"
    ),
    ONLINE_CATALOG(
        tabLabel = "Biblioteca",
        subtitle = "Gratuita online"
    ),
    DEVICE_STORAGE(
        tabLabel = "Mi teléfono",
        subtitle = "MP3 o M4A local"
    )
}

enum class MusicMoodFilter(
    val displayName: String,
    val queryTerm: String
) {
    ALL("Todas", ""),
    HAPPY("Alegre", "happy"),
    BIRTHDAY("Festiva", "birthday"),
    PIANO("Piano", "piano"),
    ROMANTIC("Suave", "romantic")
}

enum class TextFontPreset(
    val displayName: String
) {
    CLASSIC_SERIF("Elegante"),
    MODERN_SANS("Moderna"),
    FESTIVE_BOLD("Destacada"),
    HANDWRITTEN_SCRIPT("Manuscrita")
}

enum class TextVerticalPosition(
    val displayName: String,
    val defaultNormalizedY: Float
) {
    TOP("Arriba", 0.13f),
    CENTER("Centro", 0.50f),
    BOTTOM("Abajo", 0.87f),
    FREE("Libre", 0.84f)
}

enum class ExportStage(val label: String) {
    PREPARING_PHOTOS("Optimizando fotografías..."),
    APPLYING_DESIGN("Aplicando marco y dedicatoria..."),
    RENDERING_COLLAGE("Generando imagen en alta resolución..."),
    RENDERING_ANIMATED_COLLAGE("Renderizando collage animado en video..."),
    DOWNLOADING_MUSIC("Preparando música seleccionada..."),
    MIXING_AND_ENCODING("Mezclando música y generando video..."),
    FINALIZING("Finalizando archivo...")
}

enum class AppThemeMode(
    val displayName: String,
    val description: String
) {
    SYSTEM(
        displayName = "Automático",
        description = "Según tu teléfono"
    ),
    LIGHT(
        displayName = "Claro",
        description = "Papel marfil"
    ),
    DARK(
        displayName = "Oscuro",
        description = "Estudio nocturno"
    )
}
