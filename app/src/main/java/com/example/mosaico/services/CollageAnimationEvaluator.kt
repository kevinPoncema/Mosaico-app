package com.example.mosaico.services

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.mosaico.config.AnimationKeyframeConfig
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.KeyframeEasing
import com.example.mosaico.config.ParticleSystemConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class EvaluatedSlotMotion(
    val scale: Float = 1f,
    val alpha: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val rotationDeg: Float = 0f
)

data class EvaluatedTextMotion(
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val offsetYFraction: Float = 0f
)

/**
 * Pure deterministic evaluator for JSON-defined collage animations (keyframes,
 * radial flower bloom expansion, continuous loop waves, particles, and text motion).
 */
object CollageAnimationEvaluator {

    fun evaluateSlot(
        animation: CollageAnimationConfig,
        slotIndex: Int,
        totalSlots: Int,
        slotCenterX: Float,
        slotCenterY: Float,
        normalizedTime: Float,
        durationMs: Long
    ): EvaluatedSlotMotion {
        val motion = animation.slotMotion
        val safeDuration = durationMs.coerceAtLeast(1000L).toFloat()

        // Order slots either by index or radially from center (for floral bloom effects)
        val orderRank = if (motion.centerFirst) {
            val dist = hypot((slotCenterX - 0.5f).toDouble(), (slotCenterY - 0.5f).toDouble()).toFloat()
            if (dist < 0.14f) 0 else (slotIndex + 1)
        } else {
            slotIndex
        }

        val maxStaggerFraction = 0.42f
        val delayFraction = ((orderRank * motion.staggerDelayMs) / safeDuration)
            .coerceIn(0f, maxStaggerFraction)
        val activeWindow = (1f - delayFraction).coerceAtLeast(0.25f)
        val localT = ((normalizedTime - delayFraction) / activeWindow).coerceIn(0f, 1f)

        val keyframes = motion.keyframes.sortedBy { it.timeFraction }
        var scale = 1f
        var alpha = 1f
        var offsetX = 0f
        var offsetY = 0f
        var rotation = 0f

        if (keyframes.size >= 2) {
            var k0 = keyframes.first()
            var k1 = keyframes.last()
            for (i in 0 until keyframes.size - 1) {
                if (localT >= keyframes[i].timeFraction && localT <= keyframes[i + 1].timeFraction) {
                    k0 = keyframes[i]
                    k1 = keyframes[i + 1]
                    break
                }
            }
            val span = (k1.timeFraction - k0.timeFraction).coerceAtLeast(0.0001f)
            val rawSegT = ((localT - k0.timeFraction) / span).coerceIn(0f, 1f)
            val easedT = applyEasing(rawSegT, k1.resolvedEasing())

            scale = lerp(k0.scale, k1.scale, easedT)
            alpha = lerp(k0.alpha, k1.alpha, easedT)
            offsetX = lerp(k0.offsetX, k1.offsetX, easedT)
            offsetY = lerp(k0.offsetY, k1.offsetY, easedT)
            rotation = lerp(k0.rotationDeg, k1.rotationDeg, easedT)
        } else if (keyframes.size == 1) {
            val k = keyframes.first()
            scale = k.scale
            alpha = k.alpha
            offsetX = k.offsetX
            offsetY = k.offsetY
            rotation = k.rotationDeg
        }

        // Radial bloom pull-in at start that expands smoothly outward to final petal position
        if (motion.radialExpandAmount > 0.001f) {
            val bloomProgress = applyEasing((localT / 0.45f).coerceIn(0f, 1f), KeyframeEasing.EASE_OUT_CUBIC)
            val pullFactor = (1f - bloomProgress) * motion.radialExpandAmount
            val dx = 0.5f - slotCenterX
            val dy = 0.5f - slotCenterY
            offsetX += dx * pullFactor
            offsetY += dy * pullFactor
        }

        // Continuous smooth wave during steady state (ramps in smoothly after entry)
        motion.wave?.let { wave ->
            val waveWeight = ((localT - 0.18f) / 0.25f).coerceIn(0f, 1f)
            val angle = (normalizedTime * wave.cyclesPerLoop * 2.0 * PI) +
                (slotIndex.coerceAtMost(totalSlots) * wave.phaseStepRad)
            val sinVal = sin(angle).toFloat() * waveWeight
            val cosVal = cos(angle).toFloat() * waveWeight

            offsetX += wave.ampX * cosVal
            offsetY += wave.ampY * sinVal
            scale += wave.ampScale * sinVal
            rotation += wave.ampRotationDeg * sinVal
        }

        return EvaluatedSlotMotion(
            scale = scale.coerceIn(0.05f, 2.2f),
            alpha = alpha.coerceIn(0f, 1f),
            offsetXFraction = offsetX,
            offsetYFraction = offsetY,
            rotationDeg = rotation
        )
    }

    fun evaluateText(
        animation: CollageAnimationConfig,
        normalizedTime: Float
    ): EvaluatedTextMotion {
        val tm = animation.textMotion
        val progress = ((normalizedTime - tm.delayFraction) / tm.durationFraction.coerceAtLeast(0.05f))
            .coerceIn(0f, 1f)
        val eased = applyEasing(progress, KeyframeEasing.EASE_OUT_CUBIC)

        return when (tm.type.uppercase()) {
            "FADE_UP" -> EvaluatedTextMotion(
                alpha = eased,
                scale = 0.96f + 0.04f * eased,
                offsetYFraction = (1f - eased) * 0.045f
            )
            "POP_IN" -> {
                val pop = applyEasing(progress, KeyframeEasing.OVERSHOOT)
                EvaluatedTextMotion(
                    alpha = progress.coerceAtMost(1f),
                    scale = 0.72f + 0.28f * pop,
                    offsetYFraction = 0f
                )
            }
            "SOFT_FADE" -> EvaluatedTextMotion(
                alpha = eased,
                scale = 1f,
                offsetYFraction = 0f
            )
            else -> EvaluatedTextMotion(alpha = 1f, scale = 1f, offsetYFraction = 0f)
        }
    }

    fun drawParticles(
        canvas: Canvas,
        particles: ParticleSystemConfig,
        width: Float,
        height: Float,
        normalizedTime: Float
    ) {
        val count = particles.count.coerceIn(1, 48)
        val minDim = min(width, height)
        val colors = particles.colorsHex.map { CollageShapePathBuilder.parseColorSafe(it) }
            .ifEmpty { listOf(0xFFE09F3E.toInt()) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val type = particles.type.uppercase()

        for (i in 0 until count) {
            // Deterministic pseudo-random seeds per particle index
            val seedA = hash01(i * 31 + 7)
            val seedB = hash01(i * 53 + 19)
            val seedC = hash01(i * 97 + 41)

            val rawY = (seedB + normalizedTime * particles.driftY * (0.75f + seedC * 0.5f))
            val wrappedY = ((rawY % 1f) + 1f) % 1f
            val sway = sin(normalizedTime * 2.0 * PI + seedA * 6.28).toFloat() * particles.swayX
            val wrappedX = ((seedA + sway) % 1f + 1f) % 1f

            // Fade smoothly near top/bottom wrap edges so particles never pop abruptly
            val edgeFade = (min(wrappedY, 1f - wrappedY) / 0.12f).coerceIn(0f, 1f)
            val twinkle = if (type == "SPARKLE" || type == "BOKEH") {
                0.55f + 0.45f * sin(normalizedTime * 4.0 * PI + seedC * 6.28).toFloat()
            } else {
                1f
            }

            val alphaInt = (particles.alpha.coerceIn(0f, 1f) * edgeFade * twinkle * 255).toInt()
            if (alphaInt <= 2) continue

            val sizePx = lerp(particles.minSize, particles.maxSize, seedC) * minDim
            val half = sizePx / 2f
            val px = wrappedX * width
            val py = wrappedY * height
            val rotation = seedA * 360f + normalizedTime * particles.spinDegPerLoop * (if (i % 2 == 0) 1f else -1f)

            paint.color = colors[i % colors.size]
            paint.alpha = alphaInt

            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(rotation)

            when (type) {
                "PETAL" -> {
                    val p = CollageShapePathBuilder.buildSlotPath(
                        RectF(-half * 0.65f, -half, half * 0.65f, half),
                        com.example.mosaico.config.SlotShapeConfig("PETAL"),
                        0f
                    )
                    canvas.drawPath(p, paint)
                }
                "HEART" -> {
                    val p = CollageShapePathBuilder.buildSlotPath(
                        RectF(-half, -half, half, half),
                        com.example.mosaico.config.SlotShapeConfig("HEART"),
                        0f
                    )
                    canvas.drawPath(p, paint)
                }
                "CONFETTI" -> {
                    canvas.drawRoundRect(
                        RectF(-half * 0.45f, -half, half * 0.45f, half),
                        half * 0.25f,
                        half * 0.25f,
                        paint
                    )
                }
                "SPARKLE" -> {
                    val p = CollageShapePathBuilder.buildSlotPath(
                        RectF(-half, -half, half, half),
                        com.example.mosaico.config.SlotShapeConfig("STAR", points = 4, innerRadiusRatio = 0.28f),
                        0f
                    )
                    canvas.drawPath(p, paint)
                }
                else -> { // BOKEH / DOT
                    canvas.drawCircle(0f, 0f, half, paint)
                }
            }
            canvas.restore()
        }
    }

    private fun applyEasing(t: Float, easing: KeyframeEasing): Float {
        val x = t.coerceIn(0f, 1f)
        return when (easing) {
            KeyframeEasing.LINEAR -> x
            KeyframeEasing.EASE_OUT_CUBIC -> 1f - (1f - x).pow(3)
            KeyframeEasing.EASE_IN_OUT -> if (x < 0.5f) {
                4f * x * x * x
            } else {
                1f - (-2f * x + 2f).pow(3) / 2f
            }
            KeyframeEasing.OVERSHOOT -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
            }
            KeyframeEasing.BOUNCE_OUT -> {
                val n1 = 7.5625f
                val d1 = 2.75f
                when {
                    x < 1f / d1 -> n1 * x * x
                    x < 2f / d1 -> {
                        val u = x - 1.5f / d1
                        n1 * u * u + 0.75f
                    }
                    x < 2.5f / d1 -> {
                        val u = x - 2.25f / d1
                        n1 * u * u + 0.9375f
                    }
                    else -> {
                        val u = x - 2.625f / d1
                        n1 * u * u + 0.984375f
                    }
                }
            }
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun hash01(n: Int): Float {
        var x = n xor (n shl 13)
        x = x xor (x shr 17)
        x = x xor (x shl 5)
        return ((x and 0x7FFFFFFF) % 10_000) / 10_000f
    }
}
