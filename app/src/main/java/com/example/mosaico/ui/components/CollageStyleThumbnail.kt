package com.example.mosaico.ui.components

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.SlotShapeType
import com.example.mosaico.services.CollageShapePathBuilder
import kotlin.math.max
import kotlin.math.min

/**
 * Dynamically renders a crisp vector preview thumbnail for ANY JSON-configured
 * CollageStyleConfig (floral petals, hearts, stars, arches, Polaroids, diagonal polygons,
 * or Stitch strips) using the exact same CollageShapePathBuilder geometry.
 */
@Composable
fun CollageStyleVectorThumbnail(
    style: CollageStyleConfig,
    cellFillColor: Color,
    cellStrokeColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val previewPhotoCount = if (style.isStitch) 3 else style.slots.size.coerceAtLeast(1)
        val slots = style.resolveSlotsForPhotoCount(previewPhotoCount)
        val ordered = slots.indices.sortedWith(compareBy<Int> { slots[it].zIndex }.thenBy { it })

        val minDim = min(w, h)
        val pad = minDim * 0.06f
        val content = RectF(pad, pad, w - pad, h - pad)
        val gap = minDim * 0.045f
        val corner = minDim * 0.08f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            color = cellFillColor.toArgb()
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (minDim * 0.032f).coerceAtLeast(1.4f)
            color = cellStrokeColor.toArgb()
            strokeJoin = Paint.Join.ROUND
        }
        val highlightFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            color = accentColor.copy(alpha = 0.24f).toArgb()
        }

        drawIntoCanvas { composeCanvas ->
            val native = composeCanvas.nativeCanvas
            for (idx in ordered) {
                val slot = slots[idx]
                val inset = if (slot.shape.resolvedType() == SlotShapeType.POLYGON) gap * 0.25f else gap * 0.5f
                val baseRect = RectF(
                    content.left + slot.left * content.width() + inset,
                    content.top + slot.top * content.height() + inset,
                    content.left + slot.right * content.width() - inset,
                    content.top + slot.bottom * content.height() - inset
                )
                val safeRect = RectF(
                    baseRect.left,
                    baseRect.top,
                    max(baseRect.left + 2f, baseRect.right),
                    max(baseRect.top + 2f, baseRect.bottom)
                )

                native.save()
                native.translate(safeRect.centerX(), safeRect.centerY())
                if (slot.rotationDeg != 0f) native.rotate(slot.rotationDeg)
                val localRect = RectF(
                    -safeRect.width() / 2f,
                    -safeRect.height() / 2f,
                    safeRect.width() / 2f,
                    safeRect.height() / 2f
                )

                val path = CollageShapePathBuilder.buildSlotPath(
                    rect = localRect,
                    shapeConfig = slot.shape,
                    cornerRadiusPx = corner
                )
                native.drawPath(path, if (slot.zIndex > 0) highlightFillPaint else fillPaint)
                native.drawPath(path, strokePaint)
                native.restore()
            }
        }
    }
}
