package com.example.mosaico.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.MusicMoodFilter
import com.example.mosaico.config.TextFontPreset
import com.example.mosaico.config.TextVerticalPosition
import com.example.mosaico.config.VideoFilterPreset
import com.example.mosaico.config.VideoTransitionEffect
import com.example.mosaico.domain.MusicTrack
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.ui.components.EditorialBackCircleButton
import com.example.mosaico.ui.components.StudioPreviewCanvas
import com.example.mosaico.ui.theme.MosaicoTheme

private data class StudioTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun StudioScreen(
    uiState: CreationUiState,
    onBack: () -> Unit,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    // Collage dynamic controls
    onSelectCollageStyle: (CollageStyleConfig) -> Unit,
    onUpdateOuterMargin: (Float) -> Unit,
    onUpdateSpacing: (Float) -> Unit,
    onUpdateCornerRadius: (Float) -> Unit,
    onUpdateCellStrokeWidth: (Float) -> Unit,
    onUpdateCellStrokeColor: (Long) -> Unit,
    onSelectCellStrokeStyle: (CellBorderStyle) -> Unit,
    onSelectCollageOuterFrameStyle: (FrameStylePreset) -> Unit,
    onSelectCollageOuterFrameColor: (Long) -> Unit,
    onUpdateBackgroundColor: (Long) -> Unit,
    onSelectCollageAnimation: (CollageAnimationConfig?) -> Unit,
    onUpdateCollageAnimationDuration: (Long) -> Unit,
    onToggleCollageParticles: (Boolean) -> Unit,
    onUpdateSlotTransform: (Int, Float, Float, Float) -> Unit,
    onResetSlotTransform: (Int) -> Unit,
    onReplacePhotoAt: (Int, Uri) -> Unit,
    // Video controls
    onSelectFrameStyle: (FrameStylePreset) -> Unit,
    onSelectFrameColor: (Long) -> Unit,
    onSelectPhotoDuration: (Long) -> Unit,
    onSelectTransitionDuration: (Long) -> Unit,
    onToggleTransitionEffect: (VideoTransitionEffect) -> Unit,
    onSelectFilter: (VideoFilterPreset) -> Unit,
    // Dedication controls
    onUpdateDedicationText: (String) -> Unit,
    onSelectTextFont: (TextFontPreset) -> Unit,
    onSelectTextColor: (Long) -> Unit,
    onToggleTextBackdrop: (Boolean) -> Unit,
    onSelectTextPosition: (TextVerticalPosition) -> Unit,
    onDragFreeText: (Float, Float) -> Unit,
    // Music controls (Video only)
    onSelectMusicTrack: (MusicTrack?) -> Unit,
    onAddDeviceAudioTrack: (Uri) -> Unit,
    onToggleTrackPreview: (MusicTrack) -> Unit,
    onStopAudioPreview: () -> Unit,
    onUpdateMusicVolume: (Float) -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onLoadOnlineCatalog: (MusicMoodFilter, String) -> Unit,
    onCreateAndSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onDispose {
            onStopAudioPreview()
        }
    }

    // Strictly separate tabs between Collage (zero music/video controls) and Video
    val tabs = remember(uiState.mode) {
        when (uiState.mode) {
            CreationMode.COLLAGE -> listOf(
                StudioTabItem("collage_styles", "Estilos", Icons.Rounded.GridView),
                StudioTabItem("collage_ratio", "Formato", Icons.Rounded.AspectRatio),
                StudioTabItem("collage_borders", "Bordes", Icons.Rounded.BorderStyle),
                StudioTabItem("collage_animate", "Animar", Icons.Rounded.AutoAwesome),
                StudioTabItem("dedication", "Texto", Icons.Rounded.TextFields)
            )
            CreationMode.VIDEO -> listOf(
                StudioTabItem("video_effects", "Efectos", Icons.Rounded.AutoAwesome),
                StudioTabItem("dedication", "Texto", Icons.Rounded.TextFields),
                StudioTabItem("music", "Música", Icons.Rounded.MusicNote)
            )
        }
    }

    var selectedTabIndex by remember(uiState.mode) { mutableIntStateOf(0) }
    var selectedSlotIndex by remember { mutableStateOf<Int?>(null) }
    var pendingSlotReplacement by remember { mutableStateOf<Int?>(null) }

    val replaceSlotPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slotIdx = pendingSlotReplacement
        if (uri != null && slotIdx != null) {
            onReplacePhotoAt(slotIdx, uri)
        }
        pendingSlotReplacement = null
    }

    val deviceAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onAddDeviceAudioTrack(uri)
        }
    }

    val extended = MosaicoTheme.extendedColors
    val activeTabTint = if (extended.isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialBackCircleButton(onClick = onBack)

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Estudio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when (uiState.mode) {
                            CreationMode.COLLAGE -> {
                                val outputTag = if (uiState.isAnimatedCollage) "MP4" else uiState.aspectRatio.shortLabel
                                "${uiState.selectedCollageStyle.name} · $outputTag"
                            }
                            CreationMode.VIDEO -> "Video · ${uiState.aspectRatio.shortLabel}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onCreateAndSave,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isAnimatedCollage) "Exportar MP4" else "Exportar",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top half: Live interactive preview workspace
            StudioPreviewCanvas(
                uiState = uiState,
                selectedSlotIndex = selectedSlotIndex,
                onSelectSlot = { selectedSlotIndex = it },
                onUpdateSlotTransform = onUpdateSlotTransform,
                onResetSlotTransform = onResetSlotTransform,
                onRequestReplaceSlotPhoto = { slotIdx ->
                    pendingSlotReplacement = slotIdx
                    replaceSlotPhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDragFreeText = onDragFreeText,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
            )

            // Bottom half: Elevated editing sheet with mode-specific tabs
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = extended.elevatedSheetSurface,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = selectedTabIndex == index
                            val compactStack = tabs.size > 3
                            if (compactStack) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable { selectedTabIndex = index }
                                        .padding(horizontal = 4.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (isSelected) {
                                            activeTabTint
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            activeTabTint
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable { selectedTabIndex = index }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (isSelected) {
                                            activeTabTint
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            activeTabTint
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.55f))

                    Box(modifier = Modifier.weight(1f)) {
                        when (tabs.getOrNull(selectedTabIndex.coerceIn(0, tabs.lastIndex))?.id) {
                            "collage_styles" -> CollageStylesTab(
                                uiState = uiState,
                                onSelectStyle = { style ->
                                    selectedSlotIndex = null
                                    onSelectCollageStyle(style)
                                }
                            )
                            "collage_ratio" -> CollageProportionsTab(
                                uiState = uiState,
                                onSelectAspectRatio = onSelectAspectRatio,
                                onSelectStyle = onSelectCollageStyle
                            )
                            "collage_borders" -> CollageBordersTab(
                                uiState = uiState,
                                onUpdateOuterMargin = onUpdateOuterMargin,
                                onUpdateInnerSpacing = onUpdateSpacing,
                                onUpdateCornerRadius = onUpdateCornerRadius,
                                onUpdateCellStrokeWidth = onUpdateCellStrokeWidth,
                                onUpdateCellStrokeColor = onUpdateCellStrokeColor,
                                onSelectCellStrokeStyle = onSelectCellStrokeStyle,
                                onUpdateBackgroundColor = onUpdateBackgroundColor,
                                onSelectOuterFrameStyle = onSelectCollageOuterFrameStyle,
                                onSelectOuterFrameColor = onSelectCollageOuterFrameColor
                            )
                            "collage_animate" -> CollageAnimationsTab(
                                uiState = uiState,
                                onSelectAnimation = onSelectCollageAnimation,
                                onUpdateDurationMs = onUpdateCollageAnimationDuration,
                                onToggleParticles = onToggleCollageParticles
                            )
                            "video_effects" -> VideoEffectsAndTimingTab(
                                uiState = uiState,
                                onSelectPhotoDuration = onSelectPhotoDuration,
                                onSelectTransitionDuration = onSelectTransitionDuration,
                                onToggleTransitionEffect = onToggleTransitionEffect,
                                onSelectFilter = onSelectFilter,
                                onSelectFrameStyle = onSelectFrameStyle,
                                onSelectFrameColor = onSelectFrameColor,
                                onSelectAspectRatio = onSelectAspectRatio
                            )
                            "dedication" -> DedicationTab(
                                uiState = uiState,
                                onUpdateText = onUpdateDedicationText,
                                onSelectFont = onSelectTextFont,
                                onSelectColor = onSelectTextColor,
                                onToggleBackdrop = onToggleTextBackdrop,
                                onSelectPosition = onSelectTextPosition
                            )
                            "music" -> MusicSelectionTab(
                                uiState = uiState,
                                onSelectTrack = onSelectMusicTrack,
                                onTogglePreview = onToggleTrackPreview,
                                onUpdateVolume = onUpdateMusicVolume,
                                onToggleFadeOut = onToggleFadeOut,
                                onLoadOnlineCatalog = onLoadOnlineCatalog,
                                onOpenDeviceAudioPicker = { deviceAudioLauncher.launch("audio/*") }
                            )
                        }
                    }
                }
            }
        }
    }
}
