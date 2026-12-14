package com.example.mosaico.config

/**
 * Strongly-typed models parsed directly from assets/collage_styles.json
 * and assets/collage_animations.json. Adding new collage styles (e.g. floral,
 * heart, polygonal, stitch) or motion presets requires editing JSON only.
 */

enum class CollageStyleCategory(val displayName: String) {
    ALL("Todos"),
    CLASSIC("Clásicos"),
    SHAPES("Formas y Flor"),
    EDITORIAL("Editorial"),
    CREATIVE("Creativos"),
    STITCH("Coser")
}

enum class StitchDirection {
    NONE,
    VERTICAL,
    HORIZONTAL
}

enum class SlotShapeType {
    RECTANGLE,
    CIRCLE,
    OVAL,
    HEART,
    STAR,
    HEXAGON,
    DIAMOND,
    ARCH,
    PETAL,
    POLYGON
}

data class NormalizedVertex(
    val x: Float = 0f,
    val y: Float = 0f
)

data class SlotShapeConfig(
    val type: String = "RECTANGLE",
    val points: Int = 5,
    val innerRadiusRatio: Float = 0.48f,
    val vertices: List<NormalizedVertex> = emptyList()
) {
    fun resolvedType(): SlotShapeType =
        SlotShapeType.entries.firstOrNull { it.name.equals(type, ignoreCase = true) }
            ?: SlotShapeType.RECTANGLE
}

data class CollageSlotConfig(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val rotationDeg: Float = 0f,
    val zIndex: Int = 0,
    val polaroidStyle: Boolean = false,
    val shadowDp: Float = 0f,
    val shape: SlotShapeConfig = SlotShapeConfig()
)

data class CollageDecorationConfig(
    val type: String = "DOT",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val size: Float = 0.05f,
    val rotationDeg: Float = 0f,
    val colorHex: String = "#E09F3E",
    val alpha: Float = 0.8f
)

data class CollageStyleConfig(
    val id: String = "classic_4_grid",
    val name: String = "4 Fotos",
    val category: String = "CLASSIC",
    val minPhotos: Int = 1,
    val maxPhotos: Int = 9,
    val stitchDirection: String = "NONE",
    val slots: List<CollageSlotConfig> = emptyList(),
    val decorations: List<CollageDecorationConfig> = emptyList()
) {
    fun resolvedCategory(): CollageStyleCategory =
        CollageStyleCategory.entries.firstOrNull { it.name.equals(category, ignoreCase = true) }
            ?: CollageStyleCategory.CLASSIC

    fun resolvedStitchDirection(): StitchDirection =
        StitchDirection.entries.firstOrNull { it.name.equals(stitchDirection, ignoreCase = true) }
            ?: StitchDirection.NONE

    val isStitch: Boolean
        get() = resolvedStitchDirection() != StitchDirection.NONE

    /**
     * Resolves active slots dynamically. For STITCH styles, generates N contiguous cells
     * matching the exact number of selected photos (2..9).
     */
    fun resolveSlotsForPhotoCount(photoCount: Int): List<CollageSlotConfig> {
        val dir = resolvedStitchDirection()
        if (dir == StitchDirection.NONE) return slots

        val count = photoCount.coerceIn(minPhotos.coerceAtLeast(1), maxPhotos.coerceAtLeast(1))
        val step = 1f / count.toFloat()
        return List(count) { idx ->
            if (dir == StitchDirection.VERTICAL) {
                CollageSlotConfig(
                    left = 0f,
                    top = idx * step,
                    right = 1f,
                    bottom = (idx + 1) * step,
                    shape = SlotShapeConfig(type = "RECTANGLE")
                )
            } else {
                CollageSlotConfig(
                    left = idx * step,
                    top = 0f,
                    right = (idx + 1) * step,
                    bottom = 1f,
                    shape = SlotShapeConfig(type = "RECTANGLE")
                )
            }
        }
    }
}

data class CollageStylesDocument(
    val version: Int = 1,
    val styles: List<CollageStyleConfig> = emptyList()
)

// --- JSON Collage Animation Models ---

enum class KeyframeEasing {
    LINEAR,
    EASE_OUT_CUBIC,
    EASE_IN_OUT,
    OVERSHOOT,
    BOUNCE_OUT
}

data class AnimationKeyframeConfig(
    val timeFraction: Float = 0f,
    val scale: Float = 1f,
    val alpha: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationDeg: Float = 0f,
    val easing: String = "EASE_OUT_CUBIC"
) {
    fun resolvedEasing(): KeyframeEasing =
        KeyframeEasing.entries.firstOrNull { it.name.equals(easing, ignoreCase = true) }
            ?: KeyframeEasing.EASE_OUT_CUBIC
}

data class ContinuousWaveConfig(
    val ampX: Float = 0f,
    val ampY: Float = 0f,
    val ampScale: Float = 0f,
    val ampRotationDeg: Float = 0f,
    val cyclesPerLoop: Float = 1f,
    val phaseStepRad: Float = 0.8f
)

data class SlotMotionConfig(
    val staggerDelayMs: Long = 120L,
    val centerFirst: Boolean = false,
    val radialExpandAmount: Float = 0f,
    val keyframes: List<AnimationKeyframeConfig> = emptyList(),
    val wave: ContinuousWaveConfig? = null
)

data class ParticleSystemConfig(
    val type: String = "SPARKLE",
    val count: Int = 12,
    val colorsHex: List<String> = listOf("#E09F3E", "#FFFFFF"),
    val minSize: Float = 0.015f,
    val maxSize: Float = 0.032f,
    val driftY: Float = -0.35f,
    val swayX: Float = 0.04f,
    val spinDegPerLoop: Float = 180f,
    val alpha: Float = 0.75f
)

data class TextMotionConfig(
    val type: String = "FADE_UP",
    val delayFraction: Float = 0.2f,
    val durationFraction: Float = 0.25f
)

data class CollageAnimationConfig(
    val id: String = "anim_none",
    val name: String = "Estático",
    val description: String = "Imagen fija en alta resolución",
    val defaultDurationMs: Long = 6000L,
    val slotMotion: SlotMotionConfig = SlotMotionConfig(),
    val particles: ParticleSystemConfig? = null,
    val textMotion: TextMotionConfig = TextMotionConfig()
)

data class CollageAnimationsDocument(
    val version: Int = 1,
    val animations: List<CollageAnimationConfig> = emptyList()
)
