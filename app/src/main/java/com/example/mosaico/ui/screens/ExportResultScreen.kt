package com.example.mosaico.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.domain.ExportProgressState
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.ui.components.EditorialBackCircleButton
import com.example.mosaico.ui.components.EditorialCircleIconButton
import com.example.mosaico.ui.theme.MosaicoTheme
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ExportResultScreen(
    uiState: CreationUiState,
    onSaveToGallery: () -> Unit,
    onRetryExport: () -> Unit,
    onCancelAndBackToStudio: () -> Unit,
    onBackToStudio: () -> Unit,
    onCreateAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    when (val state = uiState.exportState) {
        is ExportProgressState.Idle,
        is ExportProgressState.InProgress -> {
            val progress = (state as? ExportProgressState.InProgress)?.progress ?: 0f
            val stageLabel = (state as? ExportProgressState.InProgress)?.stageLabel
                ?: "Preparando tu recuerdo..."
            LocalProcessingOverlayScreen(
                previewPhotoUri = uiState.photos.firstOrNull()?.uri,
                progress = progress,
                stageLabel = stageLabel,
                onCancel = onCancelAndBackToStudio,
                modifier = modifier
            )
        }

        is ExportProgressState.Completed -> {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        EditorialBackCircleButton(onClick = onBackToStudio)

                        Text(
                            text = "Tu Recuerdo Listo",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        EditorialCircleIconButton(
                            icon = Icons.Rounded.Home,
                            contentDescription = "Volver al inicio",
                            onClick = onCreateAnother
                        )
                    }
                }
            ) { innerPadding ->
                val effectiveAspectRatio = if (uiState.mode == CreationMode.COLLAGE) {
                    uiState.toCollageProject().effectivePreviewAspectRatio()
                } else {
                    uiState.aspectRatio.ratio
                }
                val activeFrameStyle = if (uiState.mode == CreationMode.COLLAGE) {
                    uiState.collageBorderSpec.outerFrameStyle
                } else {
                    uiState.frameStyle
                }
                val activeFrameColor = if (uiState.mode == CreationMode.COLLAGE) {
                    uiState.collageBorderSpec.outerFrameColorArgb
                } else {
                    uiState.frameColorArgb
                }
                CompletedExportView(
                    completed = state,
                    aspectRatio = effectiveAspectRatio,
                    frameBorderColor = if (activeFrameStyle == FrameStylePreset.NONE) {
                        MosaicoTheme.extendedColors.cardBorder
                    } else {
                        Color(activeFrameColor)
                    },
                    isSavingToGallery = uiState.isSavingToGallery,
                    onSaveToGallery = onSaveToGallery,
                    onShareWhatsApp = {
                        launchShareIntent(
                            context = context,
                            shareUri = state.shareUri,
                            isVideoOutput = state.isVideoOutput
                        )
                    },
                    onBackToStudio = onBackToStudio,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        is ExportProgressState.Error -> {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        EditorialBackCircleButton(onClick = onBackToStudio)
                        Text(
                            text = "Hubo un inconveniente",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.size(40.dp))
                    }
                }
            ) { innerPadding ->
                ErrorExportView(
                    message = state.message,
                    onRetry = onRetryExport,
                    onBackToStudio = onBackToStudio,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun LocalProcessingOverlayScreen(
    previewPhotoUri: Uri?,
    progress: Float,
    stageLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MosaicoTheme.extendedColors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "exportProgress"
    )
    val percentage = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val stepIndex = when {
        percentage < 30 -> 1
        percentage < 85 -> 2
        else -> 3
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // Blurred soft memory backdrop
        if (previewPhotoUri != null) {
            AsyncImage(
                model = previewPhotoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(32.dp)
                        } else {
                            Modifier
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.80f))
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = extended.elevatedSheetSurface
            ),
            border = BorderStroke(1.dp, extended.cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Circular photo thumbnail with terracotta progress ring + percentage pill
                Box(
                    modifier = Modifier.size(width = 116.dp, height = 122.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainer
                    val ringColor = extended.terracottaVibrante

                    Box(
                        modifier = Modifier.size(108.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 5.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }

                        if (previewPhotoUri != null) {
                            AsyncImage(
                                model = previewPhotoUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "$percentage %",
                            style = MosaicoTheme.monoStyle,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Creando tu recuerdo",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stageLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Linear progress bar + step indicator
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(extended.terracottaVibrante)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paso $stepIndex de 3",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$percentage %",
                            style = MosaicoTheme.monoStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Privacy assurance card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = extended.subtleSurface,
                    border = BorderStroke(1.dp, extended.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = AppMediaConfig.PRIVACY_PROCESSING_NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCancel) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ver resultado",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedExportView(
    completed: ExportProgressState.Completed,
    aspectRatio: Float,
    frameBorderColor: Color,
    isSavingToGallery: Boolean,
    onSaveToGallery: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onBackToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MosaicoTheme.extendedColors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Framed editorial output card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = extended.cardSurface,
            border = BorderStroke(1.5.dp, frameBorderColor.copy(alpha = 0.75f)),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (completed.isVideoOutput) {
                    EditorialFinalVideoPlayerCard(
                        videoFile = completed.outputFile,
                        aspectRatio = aspectRatio
                    )
                } else {
                    AsyncImage(
                        model = completed.outputFile,
                        contentDescription = "Collage terminado en alta resolución",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(if (aspectRatio < 0.8f) 0.78f else 1f)
                            .aspectRatio(aspectRatio)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        // Saved status confirmation banner (matches screen 5 green pill)
        if (completed.savedToGallery) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = extended.successContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = extended.success,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardado en ${AppMediaConfig.GALLERY_ALBUM_NAME}",
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.onSuccessContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Primary WhatsApp button (#1B7A43)
        Button(
            onClick = onShareWhatsApp,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = extended.whatsapp,
                contentColor = extended.onWhatsapp
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Enviar por WhatsApp",
                style = MaterialTheme.typography.titleMedium
            )
        }

        // Secondary Save to Gallery pill button
        OutlinedButton(
            onClick = onSaveToGallery,
            enabled = !isSavingToGallery && !completed.savedToGallery,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, extended.cardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = extended.cardSurface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = extended.cardSurface,
                disabledContentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            if (isSavingToGallery) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Guardando en Galería...", style = MaterialTheme.typography.titleSmall)
            } else {
                Icon(
                    imageVector = if (completed.savedToGallery) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = if (completed.savedToGallery) {
                        extended.success
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (completed.savedToGallery) {
                        "Guardado en Galería"
                    } else {
                        "Guardar en Galería"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }

        TextButton(onClick = onBackToStudio) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Volver a editar", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun EditorialFinalVideoPlayerCard(
    videoFile: File,
    aspectRatio: Float
) {
    val context = LocalContext.current
    val extended = MosaicoTheme.extendedColors

    val exoPlayer = remember(videoFile.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(videoFile)))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(150L)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            update = { view ->
                if (view.player != exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier
                .fillMaxWidth(if (aspectRatio < 0.8f) 0.78f else 1f)
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black)
        )

        // Warm editorial video/audio control bar matching screen 5
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = extended.subtleSurface,
            border = BorderStroke(1.dp, extended.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    },
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            if (durationMs > 0L) {
                                exoPlayer.seekTo((frac * durationMs).toLong())
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = extended.terracottaVibrante,
                            activeTrackColor = extended.terracottaVibrante,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(22.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMmSs(positionMs),
                            style = MosaicoTheme.monoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDurationMmSs(durationMs),
                            style = MosaicoTheme.monoStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                EditorialCircleIconButton(
                    icon = if (isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = if (isMuted) "Activar sonido" else "Silenciar",
                    onClick = {
                        isMuted = !isMuted
                        exoPlayer.volume = if (isMuted) 0f else 1f
                    },
                    size = 36.dp
                )
            }
        }
    }
}

@Composable
private fun ErrorExportView(
    message: String,
    onRetry: () -> Unit,
    onBackToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(60.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "No pudimos terminar el proceso",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reintentar ahora", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onBackToStudio,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Volver a editar", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun formatDurationMmSs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

private fun launchShareIntent(
    context: Context,
    shareUri: Uri,
    isVideoOutput: Boolean
) {
    val mimeType = if (isVideoOutput) {
        AppMediaConfig.EXPORT_MP4_MIME
    } else {
        AppMediaConfig.EXPORT_JPEG_MIME
    }
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, shareUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(baseIntent, "Enviar recuerdo")
    context.startActivity(chooser)
}
