package com.example.mosaico.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.SlotShapeType
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.services.CollageCanvasRendererService
import com.example.mosaico.services.CollageShapePathBuilder
import com.example.mosaico.services.SafeBitmapDecoderService
import com.example.mosaico.services.ThematicDecorationRenderer
import com.example.mosaico.ui.theme.MosaicoTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Composable
fun StudioPreviewCanvas(
    uiState: CreationUiState,
    selectedSlotIndex: Int?,
    onSelectSlot: (Int?) -> Unit,
    onUpdateSlotTransform: (slotIndex: Int, deltaZoom: Float, deltaXFraction: Float, deltaYFraction: Float) -> Unit,
    onResetSlotTransform: (Int) -> Unit,
    onRequestReplaceSlotPhoto: (Int) -> Unit,
    onDragFreeText: (deltaXFraction: Float, deltaYFraction: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var videoPlaying by remember { mutableStateOf(true) }
    var collageAnimPlaying by remember { mutableStateOf(true) }

    val extended = MosaicoTheme.extendedColors
    val workspaceBg = if (extended.isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    LaunchedEffect(uiState.selectedCollageAnimation?.id) {
        if (uiState.selectedCollageAnimation != null) {
            collageAnimPlaying = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(workspaceBg)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (uiState.mode) {
                CreationMode.COLLAGE -> {
                    LiveCollagePreviewCanvas(
                        uiState = uiState,
                        selectedSlotIndex = selectedSlotIndex,
                        isPlayingAnimation = collageAnimPlaying,
                        onSelectSlot = onSelectSlot,
                        onUpdateSlotTransform = onUpdateSlotTransform,
                        onDragFreeText = onDragFreeText
                    )
                }

                CreationMode.VIDEO -> {
                    LiveVideoPreviewCanvas(
                        uiState = uiState,
                        isPlaying = videoPlaying,
                        onTogglePlay = { videoPlaying = !videoPlaying },
                        onDragFreeText = onDragFreeText
                    )
                }
            }
        }

        when {
            uiState.textOverlay.position == TextVerticalPosition.FREE &&
                uiState.textOverlay.text.isNotBlank() -> {
                StudioActionPill(
                    icon = Icons.Rounded.OpenWith,
                    label = "Arrastra la dedicatoria libremente",
                    accent = true,
                    onClick = {}
                )
            }

            uiState.mode == CreationMode.COLLAGE && uiState.isAnimatedCollage -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioActionPill(
                        icon = if (collageAnimPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (collageAnimPlaying) "Pausar" else "Reproducir",
                        accent = true,
                        onClick = { collageAnimPlaying = !collageAnimPlaying }
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.Timer,
                        label = String.format(
                            Locale.US,
                            "%.1f s · MP4",
                            uiState.collageAnimationDurationMs / 1000f
                        ),
                        onClick = {}
                    )
                }
            }

            uiState.mode == CreationMode.COLLAGE -> {
                val activeSlot = selectedSlotIndex ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioActionPill(
                        icon = Icons.Rounded.ZoomIn,
                        label = "Zoom",
                        accent = selectedSlotIndex != null,
                        onClick = {
                            if (selectedSlotIndex == null) {
                                onSelectSlot(0)
                            } else {
                                onUpdateSlotTransform(activeSlot, 1.15f, 0f, 0f)
                            }
                        }
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Cambiar foto",
                        onClick = {
                            onSelectSlot(activeSlot)
                            onRequestReplaceSlotPhoto(activeSlot)
                        }
                    )
                    StudioActionPill(
                        icon = if (selectedSlotIndex != null) Icons.Rounded.Refresh else Icons.Rounded.CropFree,
                        label = "Centrar",
                        onClick = {
                            onResetSlotTransform(activeSlot)
                            onSelectSlot(null)
                        }
                    )
                }
            }

            else -> {
                val totalSeconds = uiState.toVideoProject().totalDurationMs / 1000f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioActionPill(
                        icon = if (videoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (videoPlaying) "Pausar vista" else "Reproducir vista",
                        accent = true,
                        onClick = { videoPlaying = !videoPlaying }
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.Timer,
                        label = String.format(Locale.US, "%.1f s · %d fotos", totalSeconds, uiState.photos.size),
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    accent: Boolean = false
) {
    val extended = MosaicoTheme.extendedColors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (accent) MaterialTheme.colorScheme.primaryContainer else extended.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else extended.cardBorder
        ),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LiveCollagePreviewCanvas(
    uiState: CreationUiState,
    selectedSlotIndex: Int?,
    isPlayingAnimation: Boolean,
    onSelectSlot: (Int?) -> Unit,
    onUpdateSlotTransform: (Int, Float, Float, Float) -> Unit,
    onDragFreeText: (Float, Float) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val decoder = remember(context) { SafeBitmapDecoderService(context.applicationContext) }
    val renderer = remember(decoder) { CollageCanvasRendererService(decoder) }

    val project = uiState.toCollageProject()
    val previewAspectRatio = project.effectivePreviewAspectRatio()
    val isFreeTextDrag = uiState.textOverlay.position == TextVerticalPosition.FREE &&
        uiState.textOverlay.text.isNotBlank()

    // Decode lightweight preview bitmaps cleanly off the main thread
    var previewBitmaps by remember { mutableStateOf<List<Bitmap?>>(emptyList()) }
    val photoUrisKey = remember(uiState.photos) { uiState.photos.map { it.uri } }

    LaunchedEffect(photoUrisKey) {
        val loaded = photoUrisKey.map { uri ->
            decoder.decodeSafely(uri, reqWidth = 540, reqHeight = 540)
        }
        val previous = previewBitmaps
        previewBitmaps = loaded
        previous.forEach { old ->
            if (old != null && !old.isRecycled) old.recycle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmaps.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
        }
    }

    // Live animation clock for animated collages
    var animNormalizedTime by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(uiState.selectedCollageAnimation?.id, isPlayingAnimation, uiState.collageAnimationDurationMs) {
        if (uiState.selectedCollageAnimation == null) {
            animNormalizedTime = 1f
            return@LaunchedEffect
        }
        if (!isPlayingAnimation) return@LaunchedEffect

        val durationMs = uiState.collageAnimationDurationMs.coerceAtLeast(1500L)
        var elapsed = 0L
        while (true) {
            animNormalizedTime = (elapsed % durationMs).toFloat() / durationMs.toFloat()
            delay(AppMediaConfig.COLLAGE_ANIMATION_TICK_MS)
            elapsed += AppMediaConfig.COLLAGE_ANIMATION_TICK_MS
        }
    }

    val highlightColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(previewAspectRatio)
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color(uiState.collageBackgroundColorArgb))
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFreeTextDrag) {
                        Modifier.pointerInput(widthPx, heightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragFreeText(
                                    dragAmount.x / widthPx,
                                    dragAmount.y / heightPx
                                )
                            }
                        }
                    } else {
                        Modifier
                            .pointerInput(project.style.id, project.photos.size, widthPx, heightPx) {
                                detectTapGestures { offset ->
                                    val hit = CollageCanvasRendererService.hitTestSlot(
                                        project = project,
                                        widthPx = widthPx,
                                        heightPx = heightPx,
                                        touchX = offset.x,
                                        touchY = offset.y
                                    )
                                    onSelectSlot(if (hit == selectedSlotIndex) null else hit)
                                }
                            }
                            .pointerInput(selectedSlotIndex, widthPx, heightPx) {
                                if (selectedSlotIndex != null) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        onUpdateSlotTransform(
                                            selectedSlotIndex,
                                            zoom,
                                            pan.x / (widthPx * 0.55f),
                                            pan.y / (heightPx * 0.55f)
                                        )
                                    }
                                }
                            }
                    }
                )
        ) {
            drawIntoCanvas { composeCanvas ->
                val native = composeCanvas.nativeCanvas
                renderer.renderCollageFrame(
                    canvas = native,
                    project = project,
                    decodedBitmaps = previewBitmaps,
                    widthPx = size.width.toInt().coerceAtLeast(1),
                    heightPx = size.height.toInt().coerceAtLeast(1),
                    normalizedTime = if (project.isAnimated) animNormalizedTime else 1f
                )

                // Draw crisp selection outline on the active slot in static collage editing
                if (!project.isAnimated && selectedSlotIndex != null) {
                    val slots = project.style.resolveSlotsForPhotoCount(project.photos.size)
                    val slot = slots.getOrNull(selectedSlotIndex)
                    if (slot != null) {
                        val minDim = min(size.width, size.height)
                        val densityScale = minDim / 360f
                        val spacingPx = project.borderSpec.innerSpacingDp * densityScale
                        val cornerPx = project.borderSpec.cornerRadiusDp * densityScale
                        val contentArea = ThematicDecorationRenderer.computeCollageContentRect(
                            width = size.width,
                            height = size.height,
                            frameStyle = project.borderSpec.outerFrameStyle,
                            textOverlay = project.textOverlay,
                            outerMarginDp = project.borderSpec.outerMarginDp
                        )
                        val inset = if (slot.shape.resolvedType() == SlotShapeType.POLYGON) {
                            spacingPx * 0.22f
                        } else {
                            spacingPx * 0.5f
                        }
                        val rect = RectF(
                            contentArea.left + slot.left * contentArea.width() + inset,
                            contentArea.top + slot.top * contentArea.height() + inset,
                            max(
                                contentArea.left + slot.left * contentArea.width() + inset + 2f,
                                contentArea.left + slot.right * contentArea.width() - inset
                            ),
                            max(
                                contentArea.top + slot.top * contentArea.height() + inset + 2f,
                                contentArea.top + slot.bottom * contentArea.height() - inset
                            )
                        )
                        val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 3f * densityScale
                            color = highlightColor.toArgb()
                        }
                        native.save()
                        native.translate(rect.centerX(), rect.centerY())
                        if (slot.rotationDeg != 0f) native.rotate(slot.rotationDeg)
                        val local = RectF(-rect.width() / 2f, -rect.height() / 2f, rect.width() / 2f, rect.height() / 2f)
                        val path = CollageShapePathBuilder.buildSlotPath(local, slot.shape, cornerPx)
                        native.drawPath(path, selectionPaint)
                        native.restore()
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVideoPreviewCanvas(
    uiState: CreationUiState,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onDragFreeText: (Float, Float) -> Unit
) {
    val photos = uiState.photos
    val slideDurationMs = uiState.videoPhotoDurationMs.coerceAtLeast(1000L)
    val transitionMs = uiState.videoTransitionDurationMs
        .coerceIn(AppMediaConfig.MIN_TRANSITION_DURATION_MS, uiState.maxAllowedTransitionMs)
    val totalDurationMs = (photos.size.coerceAtLeast(1) * slideDurationMs)

    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(
        isPlaying,
        photos.size,
        slideDurationMs,
        transitionMs,
        uiState.videoTransitionEffects
    ) {
        if (!isPlaying || photos.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(AppMediaConfig.VIDEO_PREVIEW_TICK_MS)
            elapsedMs = (elapsedMs + AppMediaConfig.VIDEO_PREVIEW_TICK_MS) % totalDurationMs
        }
    }

    val currentIndex = if (photos.isEmpty()) 0 else ((elapsedMs / slideDurationMs).toInt() % photos.size)
    val slideElapsedMs = elapsedMs % slideDurationMs
    val slideProgress = (slideElapsedMs.toFloat() / slideDurationMs.toFloat()).coerceIn(0f, 1f)
    val easedFull = slideProgress * slideProgress * (3f - 2f * slideProgress)

    val transT = (slideElapsedMs.toFloat() / transitionMs.toFloat()).coerceIn(0f, 1f)
    val easedTrans = 1f - (1f - transT) * (1f - transT) * (1f - transT)

    val effects = uiState.videoTransitionEffects
    val hasSoftFade = VideoTransitionEffect.SOFT_FADE in effects
    val hasKenBurns = VideoTransitionEffect.KEN_BURNS in effects
    val hasSlide = VideoTransitionEffect.SLIDE in effects
    val hasZoomIn = VideoTransitionEffect.ZOOM_IN in effects
    val hasTilt = VideoTransitionEffect.SUBTLE_TILT in effects

    val filterMatrix = remember(uiState.videoFilter) {
        ColorMatrix(uiState.videoFilter.toColorMatrixValues())
    }

    val isFreeTextDrag = uiState.textOverlay.position == TextVerticalPosition.FREE &&
        uiState.textOverlay.text.isNotBlank()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(uiState.aspectRatio.ratio)
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .clickable(enabled = !isFreeTextDrag) { onTogglePlay() }
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }
        val canvasHeightPx = with(density) { maxHeight.toPx() }

        val currentPhoto = photos.getOrNull(currentIndex)
        val prevIndex = if (photos.size > 1) (currentIndex - 1 + photos.size) % photos.size else currentIndex
        val prevPhoto = photos.getOrNull(prevIndex)

        if (prevPhoto != null && photos.size > 1 && transT < 1f) {
            AsyncImage(
                model = prevPhoto.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(filterMatrix),
                modifier = Modifier.fillMaxSize()
            )
        }

        if (currentPhoto != null) {
            val direction = if (currentIndex % 2 == 0) 1f else -1f

            var scale = 1f
            if (hasKenBurns) {
                scale *= 1f + (VideoTransitionEffect.KEN_BURNS.kenBurnsEndScale - 1f) * easedFull
            }
            if (hasZoomIn) {
                val entryScale = VideoTransitionEffect.ZOOM_IN.zoomEntryStartScale
                scale *= entryScale + (1f - entryScale) * easedTrans
            }

            var translationXVal = 0f
            if (hasKenBurns) {
                translationXVal += direction * (easedFull - 0.5f) * (scale - 1f).coerceAtLeast(0f) * canvasWidthPx * 0.45f
            }
            if (hasSlide) {
                translationXVal += (1f - easedTrans) * canvasWidthPx * VideoTransitionEffect.SLIDE.slideOffsetFraction * direction
            }

            val rotationVal = if (hasTilt) {
                (1f - easedTrans) * VideoTransitionEffect.SUBTLE_TILT.tiltStartDegrees * direction
            } else {
                0f
            }

            val alphaVal = if (hasSoftFade) easedTrans else 1f

            AsyncImage(
                model = currentPhoto.uri,
                contentDescription = "Foto ${currentIndex + 1}",
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(filterMatrix),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = translationXVal
                        rotationZ = rotationVal
                        alpha = alphaVal
                    }
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFreeTextDrag) {
                        Modifier.pointerInput(canvasWidthPx, canvasHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragFreeText(
                                    dragAmount.x / canvasWidthPx,
                                    dragAmount.y / canvasHeightPx
                                )
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            drawIntoCanvas { canvas ->
                ThematicDecorationRenderer.drawFrameAndDedication(
                    canvas = canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    frameStyle = uiState.frameStyle,
                    frameColorArgb = uiState.frameColorArgb,
                    textOverlay = uiState.textOverlay,
                    isCollageEditorialFooter = false
                )
            }
        }
    }
}
