package com.example.mosaico.services

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.mosaico.R
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.domain.TextOverlaySpec
import kotlin.math.min

/**
 * Shared procedural vector renderer for decorative frame borders and dedication typography.
 * Used identically by high-resolution export rendering and live Compose previews.
 */
object ThematicDecorationRenderer {

    @Volatile
    private var playfairBold: Typeface? = null

    @Volatile
    private var poppinsSemiBold: Typeface? = null

    fun ensureFontsInitialized(context: Context) {
        if (playfairBold == null) {
            playfairBold = runCatching {
                ResourcesCompat.getFont(context, R.font.playfair_display_bold)
            }.getOrNull()
        }
        if (poppinsSemiBold == null) {
            poppinsSemiBold = runCatching {
                ResourcesCompat.getFont(context, R.font.poppins_semibold)
            }.getOrNull()
        }
    }

    /**
     * Computes the exact collage photo-grid rectangle inside the frame and user outer margin,
     * leaving clean editorial caption room at the bottom when a bottom dedication is shown.
     */
    fun computeCollageContentRect(
        width: Float,
        height: Float,
        frameStyle: FrameStylePreset,
        textOverlay: TextOverlaySpec,
        outerMarginDp: Float = AppMediaConfig.DEFAULT_OUTER_MARGIN_DP
    ): RectF {
        val minDim = min(width, height)
        val densityScale = minDim / 360f
        val userMarginPx = outerMarginDp.coerceIn(
            AppMediaConfig.MIN_OUTER_MARGIN_DP,
            AppMediaConfig.MAX_OUTER_MARGIN_DP
        ) * densityScale
        val frameBaseInset = if (frameStyle == FrameStylePreset.NONE) {
            0f
        } else {
            minDim * 0.030f
        }
        val sideMargin = maxOf(userMarginPx, frameBaseInset)
        val hasBottomEditorialFooter = textOverlay.text.isNotBlank() &&
            textOverlay.position == TextVerticalPosition.BOTTOM
        val bottomMargin = if (hasBottomEditorialFooter) {
            maxOf(sideMargin, height * AppMediaConfig.EDITORIAL_FOOTER_RATIO)
        } else {
            sideMargin
        }
        return RectF(
            sideMargin,
            sideMargin,
            (width - sideMargin).coerceAtLeast(sideMargin + 1f),
            (height - bottomMargin).coerceAtLeast(sideMargin + 1f)
        )
    }

    fun drawFrameAndDedication(
        canvas: Canvas,
        width: Float,
        height: Float,
        frameStyle: FrameStylePreset,
        frameColorArgb: Long,
        textOverlay: TextOverlaySpec,
        isCollageEditorialFooter: Boolean = false,
        textMotion: EvaluatedTextMotion = EvaluatedTextMotion()
    ) {
        drawFrameBorder(canvas, width, height, frameStyle, frameColorArgb)
        if (textOverlay.text.isNotBlank() && textMotion.alpha > 0.01f) {
            drawDedicationOverlay(
                canvas = canvas,
                width = width,
                height = height,
                spec = textOverlay,
                isEditorialFooter = isCollageEditorialFooter &&
                    textOverlay.position == TextVerticalPosition.BOTTOM,
                textMotion = textMotion
            )
        }
    }

    fun drawFrameBorder(
        canvas: Canvas,
        width: Float,
        height: Float,
        frameStyle: FrameStylePreset,
        frameColorArgb: Long
    ) {
        val minDim = min(width, height)
        val primaryColor = frameColorArgb.toInt()
        val secondaryColor = ColorUtils.blendARGB(primaryColor, Color.WHITE, 0.25f)
        val accentColor = ColorUtils.blendARGB(primaryColor, 0xFFD95D39.toInt(), 0.35f)

        when (frameStyle) {
            FrameStylePreset.NONE -> return
            FrameStylePreset.THIN_BORDER -> {
                drawThinEditorialBorder(canvas, width, height, minDim, primaryColor)
            }
            FrameStylePreset.DOUBLE_LINE -> {
                drawDoubleLineFrame(canvas, width, height, minDim, primaryColor, secondaryColor)
            }
            FrameStylePreset.FESTIVE_DOTS -> {
                drawFestiveDotsFrame(canvas, width, height, minDim, primaryColor, accentColor)
            }
        }
    }

    private fun drawThinEditorialBorder(
        canvas: Canvas,
        width: Float,
        height: Float,
        minDim: Float,
        primary: Int
    ) {
        val inset = minDim * 0.022f
        val cornerRadius = minDim * 0.032f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = minDim * 0.0055f
            color = primary
        }
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            cornerRadius,
            cornerRadius,
            linePaint
        )
    }

    private fun drawDoubleLineFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        minDim: Float,
        primary: Int,
        secondary: Int
    ) {
        val outerInset = minDim * 0.020f
        val innerInset = minDim * 0.034f
        val corner = minDim * 0.028f

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = minDim * 0.005f
            color = primary
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = minDim * 0.0025f
            color = secondary
            alpha = 215
        }

        canvas.drawRoundRect(
            RectF(outerInset, outerInset, width - outerInset, height - outerInset),
            corner,
            corner,
            outerPaint
        )
        canvas.drawRoundRect(
            RectF(innerInset, innerInset, width - innerInset, height - innerInset),
            corner * 0.78f,
            corner * 0.78f,
            innerPaint
        )

        val diamondRadius = minDim * 0.012f
        val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = primary
        }

        val corners = listOf(
            outerInset to outerInset,
            (width - outerInset) to outerInset,
            outerInset to (height - outerInset),
            (width - outerInset) to (height - outerInset)
        )

        corners.forEach { (cx, cy) ->
            val diamond = Path().apply {
                moveTo(cx, cy - diamondRadius)
                lineTo(cx + diamondRadius, cy)
                lineTo(cx, cy + diamondRadius)
                lineTo(cx - diamondRadius, cy)
                close()
            }
            canvas.drawPath(diamond, diamondPaint)
        }
    }

    private fun drawFestiveDotsFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        minDim: Float,
        primary: Int,
        accent: Int
    ) {
        val inset = minDim * 0.022f
        val cornerRadius = minDim * 0.036f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = minDim * 0.0055f
            color = primary
        }
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            cornerRadius,
            cornerRadius,
            borderPaint
        )

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val r = minDim * 0.007f
        val anchors = listOf(
            Triple(inset + r * 3.2f, inset, accent),
            Triple(inset + r * 5.8f, inset, primary),
            Triple(width - inset - r * 3.2f, inset, accent),
            Triple(width - inset - r * 5.8f, inset, primary),
            Triple(inset + r * 3.2f, height - inset, primary),
            Triple(width - inset - r * 3.2f, height - inset, accent)
        )
        anchors.forEach { (cx, cy, color) ->
            dotPaint.color = color
            dotPaint.alpha = 230
            canvas.drawCircle(cx, cy, r, dotPaint)
        }
    }

    private fun drawDedicationOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        spec: TextOverlaySpec,
        isEditorialFooter: Boolean,
        textMotion: EvaluatedTextMotion = EvaluatedTextMotion()
    ) {
        val minDim = min(width, height)
        val textSizePx = minDim * if (isEditorialFooter) {
            AppMediaConfig.EDITORIAL_FOOTER_TEXT_SIZE_RATIO
        } else {
            AppMediaConfig.DEFAULT_TEXT_SIZE_RATIO
        }
        val textColorInt = spec.colorArgb.toInt()
        val motionAlpha = textMotion.alpha.coerceIn(0f, 1f)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorInt
            alpha = (Color.alpha(textColorInt) * motionAlpha).toInt()
            textSize = textSizePx
            typeface = resolveTypeface(spec.fontPreset)
            if (!isEditorialFooter && !spec.hasSoftBackdrop) {
                val shadowColor = if (isColorLight(textColorInt)) {
                    Color.argb((180 * motionAlpha).toInt(), 18, 16, 20)
                } else {
                    Color.argb((190 * motionAlpha).toInt(), 255, 255, 255)
                }
                setShadowLayer(
                    minDim * AppMediaConfig.TEXT_SHADOW_RADIUS_RATIO,
                    0f,
                    minDim * 0.003f,
                    shadowColor
                )
            }
        }

        val maxTextWidth = (width * 0.80f).toInt().coerceAtLeast(100)
        val staticLayout = StaticLayout.Builder
            .obtain(spec.text.trim(), 0, spec.text.trim().length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.12f)
            .build()

        var widestLine = 0f
        for (line in 0 until staticLayout.lineCount) {
            widestLine = maxOf(widestLine, staticLayout.getLineWidth(line))
        }
        val textBlockWidth = widestLine.coerceAtMost(maxTextWidth.toFloat())
        val textBlockHeight = staticLayout.height.toFloat()

        val centerXFraction = if (spec.position == TextVerticalPosition.FREE) {
            spec.customXFraction.coerceIn(0.18f, 0.82f)
        } else {
            0.5f
        }
        val centerYFraction = when {
            isEditorialFooter -> 1f - (AppMediaConfig.EDITORIAL_FOOTER_RATIO * 0.54f)
            spec.position == TextVerticalPosition.TOP -> TextVerticalPosition.TOP.defaultNormalizedY
            spec.position == TextVerticalPosition.CENTER -> TextVerticalPosition.CENTER.defaultNormalizedY
            spec.position == TextVerticalPosition.BOTTOM -> TextVerticalPosition.BOTTOM.defaultNormalizedY
            else -> spec.customYFraction.coerceIn(0.10f, 0.90f)
        }

        val centerX = width * centerXFraction
        val centerY = height * (centerYFraction + textMotion.offsetYFraction)

        val padH = minDim * AppMediaConfig.TEXT_HORIZONTAL_PADDING_RATIO
        val padV = minDim * AppMediaConfig.TEXT_VERTICAL_PADDING_RATIO

        canvas.save()
        if (textMotion.scale != 1f) {
            canvas.scale(textMotion.scale, textMotion.scale, centerX, centerY)
        }

        if (!isEditorialFooter && spec.hasSoftBackdrop) {
            val baseBackdropAlpha = if (isColorLight(textColorInt)) {
                AppMediaConfig.TEXT_BACKDROP_ALPHA
            } else {
                AppMediaConfig.TEXT_BACKDROP_ALPHA + 40
            }
            val backdropColor = if (isColorLight(textColorInt)) {
                Color.argb((baseBackdropAlpha * motionAlpha).toInt(), 24, 20, 28)
            } else {
                Color.argb((baseBackdropAlpha * motionAlpha).toInt(), 250, 248, 245)
            }
            val backdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = backdropColor
            }
            val backdropRect = RectF(
                centerX - textBlockWidth / 2f - padH,
                centerY - textBlockHeight / 2f - padV,
                centerX + textBlockWidth / 2f + padH,
                centerY + textBlockHeight / 2f + padV
            )
            val corner = minDim * AppMediaConfig.TEXT_BACKDROP_CORNER_RATIO
            canvas.drawRoundRect(backdropRect, corner, corner, backdropPaint)
        }

        canvas.translate(
            centerX - maxTextWidth / 2f,
            centerY - textBlockHeight / 2f
        )
        staticLayout.draw(canvas)
        canvas.restore()
    }

    private fun resolveTypeface(preset: TextFontPreset): Typeface = when (preset) {
        TextFontPreset.CLASSIC_SERIF -> playfairBold ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
        TextFontPreset.MODERN_SANS -> poppinsSemiBold ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        TextFontPreset.FESTIVE_BOLD -> Typeface.create(playfairBold ?: Typeface.DEFAULT_BOLD, Typeface.BOLD_ITALIC)
        TextFontPreset.HANDWRITTEN_SCRIPT -> Typeface.create("cursive", Typeface.BOLD)
    }

    private fun isColorLight(colorInt: Int): Boolean {
        val luminance = (0.299 * Color.red(colorInt) +
            0.587 * Color.green(colorInt) +
            0.114 * Color.blue(colorInt)) / 255.0
        return luminance > 0.58
    }
}
