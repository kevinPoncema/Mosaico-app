package com.example.mosaico.services

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.mosaico.config.CollageDecorationConfig
import com.example.mosaico.config.SlotShapeConfig
import com.example.mosaico.config.SlotShapeType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Procedural vector path builder for all JSON-defined collage slot shapes
 * (petals, flowers, hearts, stars, arches, hexagons, diamonds, arbitrary polygons)
 * and decorative accents. Used identically across static export, MP4 export, and Compose UI previews.
 */
object CollageShapePathBuilder {

    fun buildSlotPath(
        rect: RectF,
        shapeConfig: SlotShapeConfig,
        cornerRadiusPx: Float
    ): Path {
        val path = Path()
        if (rect.width() <= 0f || rect.height() <= 0f) return path

        when (shapeConfig.resolvedType()) {
            SlotShapeType.RECTANGLE -> {
                val r = cornerRadiusPx.coerceIn(0f, min(rect.width(), rect.height()) * 0.48f)
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }

            SlotShapeType.CIRCLE -> {
                val radius = min(rect.width(), rect.height()) / 2f
                path.addCircle(rect.centerX(), rect.centerY(), radius, Path.Direction.CW)
            }

            SlotShapeType.OVAL -> {
                path.addOval(rect, Path.Direction.CW)
            }

            SlotShapeType.HEART -> {
                buildHeartPath(path, rect)
            }

            SlotShapeType.STAR -> {
                buildStarPath(
                    path = path,
                    rect = rect,
                    points = shapeConfig.points.coerceIn(4, 12),
                    innerRatio = shapeConfig.innerRadiusRatio.coerceIn(0.22f, 0.75f)
                )
            }

            SlotShapeType.HEXAGON -> {
                buildRegularPolygonPath(path, rect, sides = 6, startAngleDeg = -90f)
            }

            SlotShapeType.DIAMOND -> {
                val cx = rect.centerX()
                val cy = rect.centerY()
                path.moveTo(cx, rect.top)
                path.lineTo(rect.right, cy)
                path.lineTo(cx, rect.bottom)
                path.lineTo(rect.left, cy)
                path.close()
            }

            SlotShapeType.ARCH -> {
                buildArchPath(path, rect, cornerRadiusPx)
            }

            SlotShapeType.PETAL -> {
                buildPetalPath(path, rect)
            }

            SlotShapeType.POLYGON -> {
                val verts = shapeConfig.vertices
                if (verts.size >= 3) {
                    verts.forEachIndexed { idx, v ->
                        val px = rect.left + v.x.coerceIn(0f, 1f) * rect.width()
                        val py = rect.top + v.y.coerceIn(0f, 1f) * rect.height()
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                } else {
                    val r = cornerRadiusPx.coerceIn(0f, min(rect.width(), rect.height()) * 0.45f)
                    path.addRoundRect(rect, r, r, Path.Direction.CW)
                }
            }
        }
        return path
    }

    private fun buildHeartPath(path: Path, rect: RectF) {
        val w = rect.width()
        val h = rect.height()
        val l = rect.left
        val t = rect.top
        val cx = rect.centerX()

        path.moveTo(cx, t + h * 0.94f)
        path.cubicTo(
            l + w * 0.04f, t + h * 0.68f,
            l, t + h * 0.30f,
            l + w * 0.25f, t + h * 0.12f
        )
        path.cubicTo(
            l + w * 0.40f, t + h * 0.01f,
            cx - w * 0.03f, t + h * 0.14f,
            cx, t + h * 0.27f
        )
        path.cubicTo(
            cx + w * 0.03f, t + h * 0.14f,
            l + w * 0.60f, t + h * 0.01f,
            l + w * 0.75f, t + h * 0.12f
        )
        path.cubicTo(
            l + w, t + h * 0.30f,
            l + w * 0.96f, t + h * 0.68f,
            cx, t + h * 0.94f
        )
        path.close()
    }

    private fun buildStarPath(
        path: Path,
        rect: RectF,
        points: Int,
        innerRatio: Float
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val outerRx = rect.width() / 2f
        val outerRy = rect.height() / 2f
        val innerRx = outerRx * innerRatio
        val innerRy = outerRy * innerRatio
        val totalVerts = points * 2
        val startRad = -PI / 2.0
        val step = PI / points

        for (i in 0 until totalVerts) {
            val angle = startRad + i * step
            val rx = if (i % 2 == 0) outerRx else innerRx
            val ry = if (i % 2 == 0) outerRy else innerRy
            val x = cx + (rx * cos(angle)).toFloat()
            val y = cy + (ry * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun buildRegularPolygonPath(
        path: Path,
        rect: RectF,
        sides: Int,
        startAngleDeg: Float
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val rx = rect.width() / 2f
        val ry = rect.height() / 2f
        val startRad = Math.toRadians(startAngleDeg.toDouble())
        val step = 2.0 * PI / sides

        for (i in 0 until sides) {
            val angle = startRad + i * step
            val x = cx + (rx * cos(angle)).toFloat()
            val y = cy + (ry * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun buildArchPath(path: Path, rect: RectF, cornerRadiusPx: Float) {
        val domeRadius = (rect.width() / 2f).coerceAtMost(rect.height() * 0.55f)
        val bottomRadius = cornerRadiusPx.coerceIn(0f, min(rect.width(), rect.height()) * 0.16f)
        val radii = floatArrayOf(
            domeRadius, domeRadius,
            domeRadius, domeRadius,
            bottomRadius, bottomRadius,
            bottomRadius, bottomRadius
        )
        path.addRoundRect(rect, radii, Path.Direction.CW)
    }

    /**
     * Botanical flower petal pointing upward (tip at top, soft rounded base at bottom).
     * Rotating the slot around its center arranges petals naturally into blossoms.
     */
    private fun buildPetalPath(path: Path, rect: RectF) {
        val w = rect.width()
        val h = rect.height()
        val l = rect.left
        val t = rect.top
        val cx = rect.centerX()

        path.moveTo(cx, t)
        path.cubicTo(
            l + w * 0.96f, t + h * 0.24f,
            l + w * 0.98f, t + h * 0.72f,
            cx, t + h
        )
        path.cubicTo(
            l + w * 0.02f, t + h * 0.72f,
            l + w * 0.04f, t + h * 0.24f,
            cx, t
        )
        path.close()
    }

    /**
     * Renders optional JSON-declared decorative vectors over/around the collage.
     */
    fun drawDecoration(
        canvas: Canvas,
        decoration: CollageDecorationConfig,
        contentRect: RectF
    ) {
        val minDim = min(contentRect.width(), contentRect.height())
        val cx = contentRect.left + decoration.x * contentRect.width()
        val cy = contentRect.top + decoration.y * contentRect.height()
        val sizePx = (decoration.size * minDim).coerceAtLeast(4f)
        val colorInt = parseColorSafe(decoration.colorHex)
        val alphaInt = (decoration.alpha.coerceIn(0f, 1f) * 255).toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            alpha = alphaInt
            style = Paint.Style.FILL
        }

        val type = decoration.type.uppercase()
        if (type == "FILM_PERFORATIONS") {
            drawFilmPerforations(canvas, contentRect, paint, minDim)
            return
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(decoration.rotationDeg)
        val half = sizePx / 2f
        val box = RectF(-half, -half, half, half)

        when (type) {
            "RING" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (minDim * 0.008f).coerceAtLeast(1.5f)
                canvas.drawCircle(0f, 0f, half, paint)
            }
            "HEART" -> {
                val p = Path()
                buildHeartPath(p, box)
                canvas.drawPath(p, paint)
            }
            "STAR" -> {
                val p = Path()
                buildStarPath(p, box, points = 5, innerRatio = 0.45f)
                canvas.drawPath(p, paint)
            }
            "SPARKLE" -> {
                val p = Path()
                buildStarPath(p, box, points = 4, innerRatio = 0.26f)
                canvas.drawPath(p, paint)
            }
            "LEAF", "PETAL" -> {
                val p = Path()
                buildPetalPath(p, RectF(-half * 0.65f, -half, half * 0.65f, half))
                canvas.drawPath(p, paint)
            }
            else -> {
                canvas.drawCircle(0f, 0f, half, paint)
            }
        }
        canvas.restore()
    }

    private fun drawFilmPerforations(
        canvas: Canvas,
        contentRect: RectF,
        paint: Paint,
        minDim: Float
    ) {
        val holeW = (minDim * 0.022f).coerceAtLeast(3f)
        val holeH = (minDim * 0.032f).coerceAtLeast(4f)
        val radius = holeW * 0.3f
        val leftX = contentRect.left + contentRect.width() * 0.045f
        val rightX = contentRect.right - contentRect.width() * 0.045f - holeW
        val count = 12
        val stepY = contentRect.height() / count

        for (i in 0 until count) {
            val y = contentRect.top + i * stepY + (stepY - holeH) / 2f
            canvas.drawRoundRect(RectF(leftX, y, leftX + holeW, y + holeH), radius, radius, paint)
            canvas.drawRoundRect(RectF(rightX, y, rightX + holeW, y + holeH), radius, radius, paint)
        }
    }

    fun parseColorSafe(hex: String, fallback: Int = 0xFFE09F3E.toInt()): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
}
