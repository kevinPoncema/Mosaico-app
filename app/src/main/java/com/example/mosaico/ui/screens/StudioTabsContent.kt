package com.example.mosaico.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.ColorSwatchOption
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.MusicSourceType
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.AudioPreviewState
import com.example.mosaico.domain.MusicTrack
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.ui.components.AspectRatioSelectorBar
import com.example.mosaico.ui.components.ColorPickerDialog
import com.example.mosaico.ui.theme.MosaicoTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Video-only Effects & Timing tab: customizable photo duration, customizable transition duration,
 * multi-select combinable transition effects, color filter, decorative frame (+ custom color), and ratio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoEffectsAndTimingTab(
    uiState: CreationUiState,
    onSelectPhotoDuration: (Long) -> Unit,
    onSelectTransitionDuration: (Long) -> Unit,
    onToggleTransitionEffect: (VideoTransitionEffect) -> Unit,
    onSelectFilter: (VideoFilterPreset) -> Unit,
    onSelectFrameStyle: (FrameStylePreset) -> Unit,
    onSelectFrameColor: (Long) -> Unit,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    var showFrameColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Custom photo duration (presets + custom slider)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Duración por foto", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = String.format(Locale.US, "%.1f s", uiState.videoPhotoDurationMs / 1000f),
                    style = MosaicoTheme.monoStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppMediaConfig.QUICK_PHOTO_DURATIONS_MS.forEach { durationMs ->
                    val seconds = durationMs / 1000L
                    FilterChip(
                        selected = uiState.videoPhotoDurationMs == durationMs,
                        onClick = { onSelectPhotoDuration(durationMs) },
                        label = {
                            Text(
                                text = "${seconds}s",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Slider(
                value = uiState.videoPhotoDurationMs.toFloat(),
                onValueChange = { rawMs ->
                    // Snap smoothly to 0.5s increments
                    val snapped = ((rawMs / 500f).roundToInt() * 500L)
                    onSelectPhotoDuration(snapped)
                },
                valueRange = AppMediaConfig.MIN_PHOTO_DURATION_MS.toFloat()..AppMediaConfig.MAX_PHOTO_DURATION_MS.toFloat()
            )
        }

        // Custom transition duration between photos (presets + custom slider)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val maxTransMs = uiState.maxAllowedTransitionMs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tiempo de transición",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = String.format(Locale.US, "%.1f s", uiState.videoTransitionDurationMs / 1000f),
                    style = MosaicoTheme.monoStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppMediaConfig.QUICK_TRANSITION_DURATIONS_MS
                    .filter { it <= maxTransMs }
                    .forEach { transMs ->
                        FilterChip(
                            selected = uiState.videoTransitionDurationMs == transMs,
                            onClick = { onSelectTransitionDuration(transMs) },
                            label = {
                                Text(
                                    text = String.format(Locale.US, "%.1fs", transMs / 1000f),
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
            }

            Slider(
                value = uiState.videoTransitionDurationMs.coerceAtMost(maxTransMs).toFloat(),
                onValueChange = { rawMs ->
                    // Snap smoothly to 0.1s increments
                    val snapped = ((rawMs / 100f).roundToInt() * 100L)
                    onSelectTransitionDuration(snapped)
                },
                valueRange = AppMediaConfig.MIN_TRANSITION_DURATION_MS.toFloat()..maxTransMs.toFloat()
            )
        }

        HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.55f))

        // Multi-select transition effects
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Efectos de transición",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${uiState.videoTransitionEffects.size} elegidos",
                style = MosaicoTheme.monoStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = "Puedes combinar varios efectos a la vez",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoTransitionEffect.entries.forEach { effect ->
                val isChecked = effect in uiState.videoTransitionEffects
                Surface(
                    onClick = { onToggleTransitionEffect(effect) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isChecked) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        extended.subtleSurface
                    },
                    border = BorderStroke(
                        width = if (isChecked) 1.5.dp else 1.dp,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extended.cardBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isChecked) {
                                Icons.Rounded.CheckBox
                            } else {
                                Icons.Rounded.CheckBoxOutlineBlank
                            },
                            contentDescription = if (isChecked) "Activado" else "Desactivado",
                            tint = if (isChecked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effect.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = effect.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.55f))

        Text(text = "Filtro de color", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VideoFilterPreset.entries.forEach { filter ->
                FilterChip(
                    selected = uiState.videoFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = filter.displayName,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.55f))

        FrameStyleAndColorSection(
            frameStyle = uiState.frameStyle,
            frameColorArgb = uiState.frameColorArgb,
            onSelectFrameStyle = onSelectFrameStyle,
            onSelectFrameColor = onSelectFrameColor,
            onOpenCustomFrameColor = { showFrameColorPicker = true }
        )

        HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.55f))

        Text(text = "Formato de salida", style = MaterialTheme.typography.titleSmall)
        AspectRatioSelectorBar(
            selectedRatio = uiState.aspectRatio,
            onSelectRatio = onSelectAspectRatio,
            compact = true
        )
    }

    if (showFrameColorPicker) {
        ColorPickerDialog(
            title = "Color del marco",
            initialColorArgb = uiState.frameColorArgb,
            onColorConfirmed = { color ->
                onSelectFrameColor(color)
                showFrameColorPicker = false
            },
            onDismiss = { showFrameColorPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FrameStyleAndColorSection(
    frameStyle: FrameStylePreset,
    frameColorArgb: Long,
    onSelectFrameStyle: (FrameStylePreset) -> Unit,
    onSelectFrameColor: (Long) -> Unit,
    onOpenCustomFrameColor: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = "Marco decorativo", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FrameStylePreset.entries.forEach { preset ->
                FilterChip(
                    selected = frameStyle == preset,
                    onClick = { onSelectFrameStyle(preset) },
                    label = {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        if (frameStyle != FrameStylePreset.NONE) {
            Text(text = "Color del marco", style = MaterialTheme.typography.titleSmall)
            ColorSwatchWithCustomRow(
                swatches = AppMediaConfig.FRAME_COLOR_SWATCHES,
                selectedArgb = frameColorArgb,
                onSelect = onSelectFrameColor,
                onOpenCustomPicker = onOpenCustomFrameColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DedicationTab(
    uiState: CreationUiState,
    onUpdateText: (String) -> Unit,
    onSelectFont: (TextFontPreset) -> Unit,
    onSelectColor: (Long) -> Unit,
    onToggleBackdrop: (Boolean) -> Unit,
    onSelectPosition: (TextVerticalPosition) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val spec = uiState.textOverlay
    var showTextColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dedicatoria o título",
                style = MaterialTheme.typography.titleMedium
            )
            if (spec.text.isNotEmpty()) {
                TextButton(onClick = { onUpdateText("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Borrar")
                }
            }
        }

        OutlinedTextField(
            value = spec.text,
            onValueChange = onUpdateText,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Escribe tu mensaje aquí (opcional)...") },
            supportingText = {
                Text(
                    text = "${spec.text.length}/${AppMediaConfig.MAX_DEDICATION_LENGTH}",
                    style = MosaicoTheme.monoStyle
                )
            },
            maxLines = 2,
            shape = RoundedCornerShape(16.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppMediaConfig.QUICK_DEDICATION_PHRASES.forEach { phrase ->
                FilterChip(
                    selected = spec.text == phrase,
                    onClick = { onUpdateText(phrase) },
                    label = { Text(phrase, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Text(text = "Estilo de letra", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextFontPreset.entries.forEach { preset ->
                FilterChip(
                    selected = spec.fontPreset == preset,
                    onClick = { onSelectFont(preset) },
                    label = {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        Text(text = "Color del texto", style = MaterialTheme.typography.titleSmall)
        ColorSwatchWithCustomRow(
            swatches = AppMediaConfig.TEXT_COLOR_SWATCHES,
            selectedArgb = spec.colorArgb,
            onSelect = onSelectColor,
            onOpenCustomPicker = { showTextColorPicker = true }
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = extended.subtleSurface,
            border = BorderStroke(1.dp, extended.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fondo suavizado detrás del texto",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Mejora lectura cuando el texto va sobre las fotos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = spec.hasSoftBackdrop,
                    onCheckedChange = onToggleBackdrop
                )
            }
        }

        Text(text = "Posición del texto", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextVerticalPosition.entries.forEach { pos ->
                FilterChip(
                    selected = spec.position == pos,
                    onClick = { onSelectPosition(pos) },
                    label = {
                        Text(
                            text = if (pos == TextVerticalPosition.FREE) "Arrastre libre" else pos.displayName,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }
    }

    if (showTextColorPicker) {
        ColorPickerDialog(
            title = "Color del texto",
            initialColorArgb = spec.colorArgb,
            onColorConfirmed = { color ->
                onSelectColor(color)
                showTextColorPicker = false
            },
            onDismiss = { showTextColorPicker = false }
        )
    }
}

@Composable
fun MusicSelectionTab(
    uiState: CreationUiState,
    onSelectTrack: (MusicTrack?) -> Unit,
    onTogglePreview: (MusicTrack) -> Unit,
    onUpdateVolume: (Float) -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onLoadOnlineCatalog: (MusicMoodFilter, String) -> Unit,
    onOpenDeviceAudioPicker: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    var activeSourceTab by remember { mutableStateOf(MusicSourceType.BUNDLED_OFFLINE) }
    var searchDraft by remember(uiState.musicSearchQuery) { mutableStateOf(uiState.musicSearchQuery) }

    LaunchedEffect(activeSourceTab) {
        if (activeSourceTab == MusicSourceType.ONLINE_CATALOG &&
            uiState.onlineTracks.isEmpty() &&
            !uiState.onlineLoading &&
            uiState.onlineError == null
        ) {
            onLoadOnlineCatalog(uiState.selectedMusicMood, searchDraft)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val chosen = uiState.selectedMusicTrack
        if (chosen != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Música elegida",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = chosen.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = { onSelectTrack(null) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Quitar", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Volumen de la música", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${(uiState.musicVolume * 100).roundToInt()} %",
                            style = MosaicoTheme.monoStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = uiState.musicVolume,
                        onValueChange = onUpdateVolume,
                        valueRange = AppMediaConfig.MIN_AUDIO_VOLUME..AppMediaConfig.MAX_AUDIO_VOLUME
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Fundido suave al final del video",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.fadeOutEnabled,
                            onCheckedChange = onToggleFadeOut
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MusicSourceType.entries.forEach { source ->
                val isSelected = activeSourceTab == source
                Surface(
                    onClick = { activeSourceTab = source },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        extended.subtleSurface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extended.cardBorder
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = source.tabLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = source.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (activeSourceTab) {
            MusicSourceType.BUNDLED_OFFLINE -> {
                if (uiState.bundledTracks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.subtleSurface
                    ) {
                        Text(
                            text = "Todavía no hay pistas integradas en res/raw. Usa la Biblioteca gratuita o elige una canción de tu teléfono.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.bundledTracks.forEach { track ->
                            MusicTrackItemCard(
                                track = track,
                                isSelected = uiState.selectedMusicTrack?.id == track.id,
                                previewState = uiState.audioPreviewState,
                                onTogglePreview = { onTogglePreview(track) },
                                onSelect = { onSelectTrack(track) }
                            )
                        }
                    }
                }
            }

            MusicSourceType.ONLINE_CATALOG -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchDraft,
                        onValueChange = { searchDraft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Buscar por ambiente...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = { onLoadOnlineCatalog(uiState.selectedMusicMood, searchDraft) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buscar")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MusicMoodFilter.entries.forEach { mood ->
                        FilterChip(
                            selected = uiState.selectedMusicMood == mood,
                            onClick = { onLoadOnlineCatalog(mood, searchDraft) },
                            label = { Text(mood.displayName, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }

                if (uiState.onlineLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Cargando biblioteca gratuita...", style = MaterialTheme.typography.bodyMedium)
                    }
                } else if (uiState.onlineError != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.subtleSurface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = uiState.onlineError, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(
                                onClick = { onLoadOnlineCatalog(uiState.selectedMusicMood, searchDraft) },
                                shape = CircleShape
                            ) {
                                Text("Reintentar conexión")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.onlineTracks.forEach { track ->
                            MusicTrackItemCard(
                                track = track,
                                isSelected = uiState.selectedMusicTrack?.id == track.id,
                                previewState = uiState.audioPreviewState,
                                onTogglePreview = { onTogglePreview(track) },
                                onSelect = { onSelectTrack(track) }
                            )
                        }
                    }
                }
            }

            MusicSourceType.DEVICE_STORAGE -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.subtleSurface,
                    border = BorderStroke(1.dp, extended.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Usa cualquier canción MP3 o M4A guardada en tu teléfono",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenDeviceAudioPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Elegir audio de mi teléfono", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicTrackItemCard(
    track: MusicTrack,
    isSelected: Boolean,
    previewState: AudioPreviewState,
    onTogglePreview: () -> Unit,
    onSelect: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val isPreviewPlaying = previewState.playingTrackId == track.id

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                extended.subtleSurface
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                extended.cardBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${track.moodTag}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPreviewPlaying) {
                if (previewState.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { previewState.progressFraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePreview,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPreviewPlaying) "Detener" else "Escuchar 15 s",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (isSelected) {
                    FilledTonalButton(
                        onClick = onSelect,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Elegida", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        shape = CircleShape
                    ) {
                        Text("Elegir canción", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ColorSwatchWithCustomRow(
    swatches: List<ColorSwatchOption>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val isCustomSelected = swatches.none { it.argb == selectedArgb }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Custom Color Picker button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenCustomPicker() }
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCustomSelected) {
                            Brush.linearGradient(listOf(Color(selectedArgb), Color(selectedArgb)))
                        } else {
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFFE5534B),
                                    Color(0xFFE09F3E),
                                    Color(0xFF1B7A43),
                                    Color(0xFF006575),
                                    Color(0xFF8C2D47),
                                    Color(0xFFE5534B)
                                )
                            )
                        }
                    )
                    .border(
                        width = if (isCustomSelected) 2.5.dp else 1.dp,
                        color = if (isCustomSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extended.cardBorder
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Elegir color personalizado",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Otro",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isCustomSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isCustomSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
        }

        swatches.forEach { swatch ->
            val isSelected = swatch.argb == selectedArgb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(swatch.argb) }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(swatch.argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                extended.cardBorder
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val isLight = isColorLightArgb(swatch.argb)
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = swatch.label,
                            tint = if (isLight) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = swatch.label,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            }
        }
    }
}

private fun isColorLightArgb(argb: Long): Boolean {
    val c = argb.toInt()
    val r = android.graphics.Color.red(c)
    val g = android.graphics.Color.green(c)
    val b = android.graphics.Color.blue(c)
    val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    return lum > 0.62
}
