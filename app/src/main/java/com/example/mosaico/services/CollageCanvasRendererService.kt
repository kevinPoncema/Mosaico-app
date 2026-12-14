package com.example.mosaico.services

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageSlotConfig
import com.example.mosaico.config.ExportStage
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.SlotShapeType
import com.example.mosaico.domain.CollageProject
import com.example.mosaico.domain.CollageRendererPort
import com.example.mosaico.domain.ImageDecoderPort
import com.example.mosaico.domain.PhotoSlotTransform
import com.example.mosaico.domain.TextOverlaySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified high-performance Skia Canvas renderer for JSON-configured collages.
 * Supports floral/petal/heart/arch/polygon shapes, Stitch strips, Polaroid paper cards,
 * rich cell borders (solid/dashed/double/shadow), custom outer margins, and animated frames.
 */
class CollageCanvasRendererService(
    private val imageDecoder: ImageDecoderPort
) : CollageRendererPort {

    override suspend fun renderCollage(
        project: CollageProject,
        targetWidthPx: Int,
        targetHeightPx: Int,
        onProgress: (progress: Float, stageLabel: String) -> Unit
    ): Bitmap = withContext(Dispatchers.Default) {
        onProgress(0.05f, ExportStage.PREPARING_PHOTOS.label)

        val slots = project.style.resolveSlotsForPhotoCount(project.photos.size)
        val totalSlots = slots.size.coerceAtLeast(1)
        val decodedBitmaps = ArrayList<Bitmap?>(project.photos.size)

        try {
            project.photos.forEachIndexed { idx, photo ->
                val slot = slots.getOrNull(idx % totalSlots)
                val estW = ((slot?.let { it.right - it.left } ?: 0.5f) * targetWidthPx).toInt().coerceAtLeast(320)
                val estH = ((slot?.let { it.bottom - it.top } ?: 0.5f) * targetHeightPx).toInt().coerceAtLeast(320)
                val bmp = imageDecoder.decodeSafely(photo.uri, estW, estH)
                decodedBitmaps.add(bmp)
                val p = 0.08f + 0.62f * ((idx + 1).toFloat() / project.photos.size.coerceAtLeast(1))
                onProgress(p, ExportStage.PREPARING_PHOTOS.label)
            }

            onProgress(0.78f, ExportStage.APPLYING_DESIGN.label)
            val output = Bitmap.createBitmap(
                targetWidthPx,
                targetHeightPx,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(output)
            renderCollageFrame(
                canvas = canvas,
                project = project,
                decodedBitmaps = decodedBitmaps,
                widthPx = targetWidthPx,
                heightPx = targetHeightPx,
                normalizedTime = 1f
            )
            onProgress(0.95f, ExportStage.RENDERING_COLLAGE.label)
            output
        } finally {
            decodedBitmaps.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
        }
    }

    override fun renderCollageFrame(
        canvas: Canvas,
        project: CollageProject,
        decodedBitmaps: List<Bitmap?>,
        widthPx: Int,
        heightPx: Int,
        normalizedTime: Float
    ) {
        val width = widthPx.toFloat()
        val height = heightPx.toFloat()
        canvas.drawColor(project.backgroundColorArgb.toInt())

        val minDim = min(width, height)
        val densityScale = minDim / 360f
        val borderSpec = project.borderSpec
        val spacingPx = borderSpec.innerSpacingDp * densityScale
        val cornerRadiusPx = borderSpec.cornerRadiusDp * densityScale
        val strokeWidthPx = borderSpec.cellStrokeWidthDp * densityScale

        val contentArea = ThematicDecorationRenderer.computeCollageContentRect(
            width = width,
            height = height,
            frameStyle = borderSpec.outerFrameStyle,
            textOverlay = project.textOverlay,
            outerMarginDp = borderSpec.outerMarginDp
        )

        val slots = project.style.resolveSlotsForPhotoCount(project.photos.size)
        val totalSlots = slots.size.coerceAtLeast(1)

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val emptySlotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6DFD7.toInt()
            style = Paint.Style.FILL
        }

        // Render slots in ascending zIndex order so center flower discs / foreground cards layer properly
        val orderedIndices = slots.indices.sortedWith(
            compareBy<Int> { slots[it].zIndex }.thenBy { it }
        )

        val activeAnimation = project.animation

        for (slotIndex in orderedIndices) {
            val slot = slots[slotIndex]
            val baseRect = computeSlotRect(slot, contentArea, spacingPx)
            val slotCenterNormX = (slot.left + slot.right) * 0.5f
            val slotCenterNormY = (slot.top + slot.bottom) * 0.5f

            val motion = if (activeAnimation != null) {
                CollageAnimationEvaluator.evaluateSlot(
                    animation = activeAnimation,
                    slotIndex = slotIndex,
                    totalSlots = totalSlots,
                    slotCenterX = slotCenterNormX,
                    slotCenterY = slotCenterNormY,
                    normalizedTime = normalizedTime,
                    durationMs = project.animationDurationMs
                )
            } else {
                EvaluatedSlotMotion()
            }

            if (motion.alpha <= 0.01f) continue

            val cx = baseRect.centerX() + motion.offsetXFraction * contentArea.width()
            val cy = baseRect.centerY() + motion.offsetYFraction * contentArea.height()
            val totalRotation = slot.rotationDeg + motion.rotationDeg

            canvas.save()
            canvas.translate(cx, cy)
            if (totalRotation != 0f) canvas.rotate(totalRotation)
            if (motion.scale != 1f) canvas.scale(motion.scale, motion.scale)

            val localRect = RectF(
                -baseRect.width() / 2f,
                -baseRect.height() / 2f,
                baseRect.width() / 2f,
                baseRect.height() / 2f
            )

            // Apply per-slot alpha via saveLayer only when animated alpha < 1
            val needsLayer = motion.alpha < 0.99f
            if (needsLayer) {
                val pad = max(localRect.width(), localRect.height()) * 0.25f + strokeWidthPx * 2f + 32f
                canvas.saveLayerAlpha(
                    localRect.left - pad,
                    localRect.top - pad,
                    localRect.right + pad,
                    localRect.bottom + pad,
                    (motion.alpha * 255).toInt().coerceIn(0, 255)
                )
            }

            // Optional Polaroid paper backing & soft drop shadow
            val effectivePhotoRect = if (slot.polaroidStyle) {
                drawPolaroidBacking(canvas, localRect, densityScale, slot.shadowDp)
            } else {
                if (slot.shadowDp > 0f || borderSpec.cellStrokeStyle == CellBorderStyle.SOFT_SHADOW) {
                    val shadowPx = max(slot.shadowDp, if (borderSpec.cellStrokeStyle == CellBorderStyle.SOFT_SHADOW) 8f else 0f) * densityScale
                    drawSoftShapeShadow(canvas, localRect, slot, cornerRadiusPx, shadowPx)
                }
                localRect
            }

            val effectiveCorner = if (slot.polaroidStyle) {
                (cornerRadiusPx * 0.35f).coerceAtMost(6f * densityScale)
            } else {
                cornerRadiusPx
            }

            val clipPath = CollageShapePathBuilder.buildSlotPath(
                rect = effectivePhotoRect,
                shapeConfig = slot.shape,
                cornerRadiusPx = effectiveCorner
            )

            val photoBitmap = if (decodedBitmaps.isNotEmpty()) {
                decodedBitmaps.getOrNull(slotIndex)
                    ?: decodedBitmaps.getOrNull(slotIndex % decodedBitmaps.size)
            } else {
                null
            }

            if (photoBitmap != null && !photoBitmap.isRecycled) {
                val transform = project.slotTransforms[slotIndex] ?: PhotoSlotTransform()
                canvas.save()
                canvas.clipPath(clipPath)
                drawPhotoInCell(
                    canvas = canvas,
                    bitmap = photoBitmap,
                    cellRect = effectivePhotoRect,
                    transform = transform,
                    paint = imagePaint
                )
                canvas.restore()
            } else {
                canvas.drawPath(clipPath, emptySlotPaint)
            }

            // Cell outline stroke (Border Editor)
            if (strokeWidthPx > 0.2f && !slot.polaroidStyle) {
                drawCellOutline(
                    canvas = canvas,
                    path = clipPath,
                    strokeWidthPx = strokeWidthPx,
                    strokeColorInt = borderSpec.cellStrokeColorArgb.toInt(),
                    style = borderSpec.cellStrokeStyle,
                    densityScale = densityScale
                )
            }

            if (needsLayer) {
                canvas.restore()
            }
            canvas.restore()
        }

        // JSON-configured static vector decorations (leaves, sparkles, film perforations, rings)
        project.style.decorations.forEach { deco ->
            CollageShapePathBuilder.drawDecoration(canvas, deco, contentArea)
        }

        // Optional animated ambient particles
        if (activeAnimation?.particles != null && project.showAnimationParticles) {
            CollageAnimationEvaluator.drawParticles(
                canvas = canvas,
                particles = activeAnimation.particles,
                width = width,
                height = height,
                normalizedTime = normalizedTime
            )
        }

        // Outer frame + dedication text (with optional text entry motion)
        val textMotion = if (activeAnimation != null) {
            CollageAnimationEvaluator.evaluateText(activeAnimation, normalizedTime)
        } else {
            EvaluatedTextMotion()
        }

        ThematicDecorationRenderer.drawFrameAndDedication(
            canvas = canvas,
            width = width,
            height = height,
            frameStyle = borderSpec.outerFrameStyle,
            frameColorArgb = borderSpec.outerFrameColorArgb,
            textOverlay = project.textOverlay,
            isCollageEditorialFooter = true,
            textMotion = textMotion
        )
    }

    override fun renderOverlayOnly(
        widthPx: Int,
        heightPx: Int,
        frameStyle: FrameStylePreset,
        frameColorArgb: Long,
        textOverlay: TextOverlaySpec
    ): Bitmap {
        val overlayBitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlayBitmap)
        canvas.drawColor(Color.TRANSPARENT)
        ThematicDecorationRenderer.drawFrameAndDedication(
            canvas = canvas,
            width = widthPx.toFloat(),
            height = heightPx.toFloat(),
            frameStyle = frameStyle,
            frameColorArgb = frameColorArgb,
            textOverlay = textOverlay
        )
        return overlayBitmap
    }

    private fun computeSlotRect(
        slot: CollageSlotConfig,
        contentArea: RectF,
        spacingPx: Float
    ): RectF {
        // For diagonal polygon splits that share full bounds, keep inset smaller so edges stay aligned
        val inset = if (slot.shape.resolvedType() == SlotShapeType.POLYGON) {
            spacingPx * 0.22f
        } else {
            spacingPx * 0.5f
        }
        val left = contentArea.left + slot.left * contentArea.width() + inset
        val top = contentArea.top + slot.top * contentArea.height() + inset
        val right = contentArea.left + slot.right * contentArea.width() - inset
        val bottom = contentArea.top + slot.bottom * contentArea.height() - inset
        return RectF(
            left,
            top,
            max(left + 2f, right),
            max(top + 2f, bottom)
        )
    }

    private fun drawPolaroidBacking(
        canvas: Canvas,
        cardRect: RectF,
        densityScale: Float,
        shadowDp: Float
    ): RectF {
        val cardCorner = 4f * densityScale
        val shadowOffset = (shadowDp.coerceAtLeast(4f)) * densityScale * 0.45f
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 24, 20, 18)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(
                cardRect.left + shadowOffset * 0.4f,
                cardRect.top + shadowOffset,
                cardRect.right + shadowOffset * 0.8f,
                cardRect.bottom + shadowOffset * 1.25f
            ),
            cardCorner,
            cardCorner,
            shadowPaint
        )

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFEFC.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, paperPaint)

        val paperBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6DFD7.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1f * densityScale
        }
        canvas.drawRoundRect(cardRect, cardCorner, cardCorner, paperBorder)

        val sidePad = cardRect.width() * 0.068f
        val topPad = cardRect.height() * 0.065f
        val bottomPad = cardRect.height() * 0.20f
        return RectF(
            cardRect.left + sidePad,
            cardRect.top + topPad,
            max(cardRect.left + sidePad + 2f, cardRect.right - sidePad),
            max(cardRect.top + topPad + 2f, cardRect.bottom - bottomPad)
        )
    }

    private fun drawSoftShapeShadow(
        canvas: Canvas,
        rect: RectF,
        slot: CollageSlotConfig,
        cornerRadiusPx: Float,
        shadowPx: Float
    ) {
        if (shadowPx <= 0.5f) return
        val shadowRect = RectF(
            rect.left + shadowPx * 0.15f,
            rect.top + shadowPx * 0.42f,
            rect.right + shadowPx * 0.25f,
            rect.bottom + shadowPx * 0.55f
        )
        val shadowPath = CollageShapePathBuilder.buildSlotPath(shadowRect, slot.shape, cornerRadiusPx)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 20, 17, 16)
            style = Paint.Style.FILL
        }
        canvas.drawPath(shadowPath, shadowPaint)
    }

    private fun drawCellOutline(
        canvas: Canvas,
        path: Path,
        strokeWidthPx: Float,
        strokeColorInt: Int,
        style: CellBorderStyle,
        densityScale: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColorInt
            this.style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        when (style) {
            CellBorderStyle.SOLID -> {
                canvas.drawPath(path, paint)
            }
            CellBorderStyle.DASHED -> {
                val dash = (strokeWidthPx * 2.2f).coerceAtLeast(6f * densityScale)
                val gap = (strokeWidthPx * 1.5f).coerceAtLeast(4f * densityScale)
                paint.pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
                canvas.drawPath(path, paint)
            }
            CellBorderStyle.DOUBLE -> {
                paint.strokeWidth = strokeWidthPx * 1.15f
                canvas.drawPath(path, paint)
                val innerCut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, 255, 255, 255)
                    this.style = Paint.Style.STROKE
                    strokeWidth = (strokeWidthPx * 0.36f).coerceAtLeast(1f)
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(path, innerCut)
            }
            CellBorderStyle.SOFT_SHADOW -> {
                paint.strokeWidth = strokeWidthPx * 0.85f
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawPhotoInCell(
        canvas: Canvas,
        bitmap: Bitmap,
        cellRect: RectF,
        transform: PhotoSlotTransform,
        paint: Paint
    ) {
        val bmpWidth = bitmap.width.toFloat()
        val bmpHeight = bitmap.height.toFloat()
        if (bmpWidth <= 0f || bmpHeight <= 0f) return

        val baseScale = max(cellRect.width() / bmpWidth, cellRect.height() / bmpHeight)
        val userScale = transform.scale.coerceIn(
            AppMediaConfig.MIN_PHOTO_ZOOM,
            AppMediaConfig.MAX_PHOTO_ZOOM
        )
        val finalScale = baseScale * userScale

        val scaledWidth = bmpWidth * finalScale
        val scaledHeight = bmpHeight * finalScale

        val dxCenter = cellRect.left + (cellRect.width() - scaledWidth) / 2f
        val dyCenter = cellRect.top + (cellRect.height() - scaledHeight) / 2f

        val userPanX = transform.offsetXFraction * cellRect.width()
        val userPanY = transform.offsetYFraction * cellRect.height()

        val matrix = Matrix().apply {
            setScale(finalScale, finalScale)
            postTranslate(dxCenter + userPanX, dyCenter + userPanY)
        }
        canvas.drawBitmap(bitmap, matrix, paint)
    }

    companion object {
        /**
         * Hit-tests a tap point on the preview canvas against rotated/layered collage slots,
         * prioritizing higher zIndex slots first.
         */
        fun hitTestSlot(
            project: CollageProject,
            widthPx: Float,
            heightPx: Float,
            touchX: Float,
            touchY: Float
        ): Int? {
            if (widthPx <= 0f || heightPx <= 0f) return null
            val minDim = min(widthPx, heightPx)
            val densityScale = minDim / 360f
            val spacingPx = project.borderSpec.innerSpacingDp * densityScale
            val contentArea = ThematicDecorationRenderer.computeCollageContentRect(
                width = widthPx,
                height = heightPx,
                frameStyle = project.borderSpec.outerFrameStyle,
                textOverlay = project.textOverlay,
                outerMarginDp = project.borderSpec.outerMarginDp
            )
            val slots = project.style.resolveSlotsForPhotoCount(project.photos.size)
            val topDownIndices = slots.indices.sortedWith(
                compareByDescending<Int> { slots[it].zIndex }.thenByDescending { it }
            )

            for (idx in topDownIndices) {
                val slot = slots[idx]
                val inset = if (slot.shape.resolvedType() == SlotShapeType.POLYGON) spacingPx * 0.22f else spacingPx * 0.5f
                val rect = RectF(
                    contentArea.left + slot.left * contentArea.width() + inset,
                    contentArea.top + slot.top * contentArea.height() + inset,
                    contentArea.left + slot.right * contentArea.width() - inset,
                    contentArea.top + slot.bottom * contentArea.height() - inset
                )
                val cx = rect.centerX()
                val cy = rect.centerY()
                val rad = Math.toRadians((-slot.rotationDeg).toDouble())
                val dx = touchX - cx
                val dy = touchY - cy
                val localX = (dx * cos(rad) - dy * sin(rad)).toFloat() + cx
                val localY = (dx * sin(rad) + dy * cos(rad)).toFloat() + cy
                if (rect.contains(localX, localY)) {
                    return idx
                }
            }
            return null
        }
    }
}
