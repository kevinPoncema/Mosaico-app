package com.example.mosaico.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CellBorderStyle
import com.example.mosaico.config.CollageAnimationConfig
import com.example.mosaico.config.CollageStyleCategory
import com.example.mosaico.config.CollageStyleConfig
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.config.FrameStylePreset
import com.example.mosaico.config.StitchDirection
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.ui.components.CollageStyleVectorThumbnail
import com.example.mosaico.ui.components.ColorPickerDialog
import com.example.mosaico.ui.theme.MosaicoTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Tab 1 (Collage): Dynamic JSON-driven Style Selector with category chips
 * (Clásicos, Formas y Flor, Editorial, Creativos, Coser) and procedural vector thumbnails.
 */
@Composable
fun CollageStylesTab(
    uiState: CreationUiState,
    onSelectStyle: (CollageStyleConfig) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    var selectedCategory by rememberSaveable { mutableStateOf(CollageStyleCategory.ALL) }

    val filteredStyles = remember(uiState.availableCollageStyles, selectedCategory) {
        if (selectedCategory == CollageStyleCategory.ALL) {
            uiState.availableCollageStyles
        } else {
            uiState.availableCollageStyles.filter { it.resolvedCategory() == selectedCategory }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dynamic category filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CollageStyleCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                val count = if (category == CollageStyleCategory.ALL) {
                    uiState.availableCollageStyles.size
                } else {
                    uiState.availableCollageStyles.count { it.resolvedCategory() == category }
                }
                if (count > 0) {
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

        // Dynamic 3-column visual style cards rendered directly from JSON definitions
        val rows = remember(filteredStyles) { filteredStyles.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowStyles.forEach { style ->
                        val isSelected = style.id == uiState.selectedCollageStyle.id
                        Surface(
                            onClick = { onSelectStyle(style) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                extended.subtleSurface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    extended.cardBorder
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CollageStyleVectorThumbnail(
                                    style = style,
                                    cellFillColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
                                    },
                                    cellStrokeColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    },
                                    accentColor = extended.terracottaVibrante,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = style.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val slotHint = if (style.isStitch) {
                                    "2–${style.maxPhotos} fotos"
                                } else if (style.slots.size == 1) {
                                    "1 foto"
                                } else {
                                    "${style.slots.size} fotos"
                                }
                                Text(
                                    text = slotHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(3 - rowStyles.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Tab 2 (Collage): Dynamic Proportions Selector + Stitch Mode Switcher.
 */
@Composable
fun CollageProportionsTab(
    uiState: CreationUiState,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    onSelectStyle: (CollageStyleConfig) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val isStitchActive = uiState.selectedCollageStyle.isStitch
    val verticalStitch = remember(uiState.availableCollageStyles) {
        uiState.availableCollageStyles.firstOrNull { it.resolvedStitchDirection() == StitchDirection.VERTICAL }
    }
    val horizontalStitch = remember(uiState.availableCollageStyles) {
        uiState.availableCollageStyles.firstOrNull { it.resolvedStitchDirection() == StitchDirection.HORIZONTAL }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isStitchActive) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Modo Coser activo (${uiState.selectedCollageStyle.name})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "La proporción se ajusta automáticamente a tus ${uiState.photos.size.coerceAtLeast(2)} fotos para unirlas sin recortes bruscos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Quick Stitch strip selector
        if (verticalStitch != null || horizontalStitch != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Coser fotos en tira continua",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (verticalStitch != null) {
                        val selected = uiState.selectedCollageStyle.id == verticalStitch.id
                        Surface(
                            onClick = { onSelectStyle(verticalStitch) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.subtleSurface,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else extended.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewAgenda,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Coser Vertical",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tira larga",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (horizontalStitch != null) {
                        val selected = uiState.selectedCollageStyle.id == horizontalStitch.id
                        Surface(
                            onClick = { onSelectStyle(horizontalStitch) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else extended.subtleSurface,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else extended.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewColumn,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Coser Horiz.",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Panorámica",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Proporciones del lienzo",
                style = MaterialTheme.typography.titleMedium
            )
            val rows = remember { ExportAspectRatio.entries.chunked(3) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowRatios ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowRatios.forEach { ratio ->
                            val isSelected = !isStitchActive && ratio == uiState.aspectRatio
                            Surface(
                                onClick = {
                                    onSelectAspectRatio(ratio)
                                    if (isStitchActive) {
                                        val nonStitch = uiState.availableCollageStyles
                                            .firstOrNull { !it.isStitch && uiState.photos.size in it.minPhotos..it.maxPhotos }
                                            ?: uiState.availableCollageStyles.firstOrNull { !it.isStitch }
                                        if (nonStitch != null) onSelectStyle(nonStitch)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else extended.subtleSurface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else extended.cardBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ProportionDiagramPreview(
                                        ratio = ratio.ratio,
                                        selected = isSelected
                                    )
                                    Text(
                                        text = ratio.shortLabel,
                                        style = MosaicoTheme.monoStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = ratio.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProportionDiagramPreview(
    ratio: Float,
    selected: Boolean
) {
    val maxBox = 32.dp
    val (w, h) = if (ratio >= 1f) {
        maxBox to (maxBox / ratio.coerceAtMost(1.85f))
    } else {
        (maxBox * ratio.coerceAtLeast(0.52f)) to maxBox
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(width = w, height = h),
            shape = RoundedCornerShape(5.dp),
            color = borderColor.copy(alpha = if (selected) 0.22f else 0.10f),
            border = BorderStroke(1.8.dp, borderColor)
        ) {}
    }
}

/**
 * Tab 3 (Collage): Dedicated Border, Outline, Margin & Background Editor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollageBordersTab(
    uiState: CreationUiState,
    onUpdateOuterMargin: (Float) -> Unit,
    onUpdateInnerSpacing: (Float) -> Unit,
    onUpdateCornerRadius: (Float) -> Unit,
    onUpdateCellStrokeWidth: (Float) -> Unit,
    onUpdateCellStrokeColor: (Long) -> Unit,
    onSelectCellStrokeStyle: (CellBorderStyle) -> Unit,
    onUpdateBackgroundColor: (Long) -> Unit,
    onSelectOuterFrameStyle: (FrameStylePreset) -> Unit,
    onSelectOuterFrameColor: (Long) -> Unit
) {
    val border = uiState.collageBorderSpec
    var showStrokePicker by remember { mutableStateOf(false) }
    var showBgPicker by remember { mutableStateOf(false) }
    var showOuterFramePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Cell Outline Controls (Contorno)
        Text(text = "Contorno de cada foto", style = MaterialTheme.typography.titleMedium)

        LabeledSliderRow(
            label = "Grosor del contorno",
            valueLabel = "${border.cellStrokeWidthDp.roundToInt()} dp",
            value = border.cellStrokeWidthDp,
            valueRange = AppMediaConfig.MIN_CELL_BORDER_DP..AppMediaConfig.MAX_CELL_BORDER_DP,
            onValueChange = onUpdateCellStrokeWidth
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CellBorderStyle.entries.forEach { style ->
                FilterChip(
                    selected = border.cellStrokeStyle == style,
                    onClick = { onSelectCellStrokeStyle(style) },
                    label = {
                        Text(style.displayName, style = MaterialTheme.typography.labelLarge)
                    }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Color del contorno", style = MaterialTheme.typography.titleSmall)
            ColorSwatchWithCustomRow(
                swatches = AppMediaConfig.CELL_BORDER_COLOR_SWATCHES,
                selectedArgb = border.cellStrokeColorArgb,
                onSelect = onUpdateCellStrokeColor,
                onOpenCustomPicker = { showStrokePicker = true }
            )
        }

        HorizontalDivider(color = MosaicoTheme.extendedColors.cardBorder.copy(alpha = 0.55f))

        // 2. Margin, Spacing & Corner Radius
        Text(text = "Márgenes y forma", style = MaterialTheme.typography.titleMedium)

        LabeledSliderRow(
            label = "Margen exterior",
            valueLabel = "${border.outerMarginDp.roundToInt()} dp",
            value = border.outerMarginDp,
            valueRange = AppMediaConfig.MIN_OUTER_MARGIN_DP..AppMediaConfig.MAX_OUTER_MARGIN_DP,
            onValueChange = onUpdateOuterMargin
        )

        LabeledSliderRow(
            label = "Separación entre fotos",
            valueLabel = "${border.innerSpacingDp.roundToInt()} dp",
            value = border.innerSpacingDp,
            valueRange = AppMediaConfig.MIN_COLLAGE_SPACING_DP..AppMediaConfig.MAX_COLLAGE_SPACING_DP,
            onValueChange = onUpdateInnerSpacing
        )

        LabeledSliderRow(
            label = "Redondeo de esquinas",
            valueLabel = "${border.cornerRadiusDp.roundToInt()} dp",
            value = border.cornerRadiusDp,
            valueRange = AppMediaConfig.MIN_COLLAGE_CORNER_RADIUS_DP..AppMediaConfig.MAX_COLLAGE_CORNER_RADIUS_DP,
            onValueChange = onUpdateCornerRadius
        )

        HorizontalDivider(color = MosaicoTheme.extendedColors.cardBorder.copy(alpha = 0.55f))

        // 3. Canvas Background Color
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Color de fondo", style = MaterialTheme.typography.titleSmall)
            ColorSwatchWithCustomRow(
                swatches = AppMediaConfig.COLLAGE_BACKGROUND_SWATCHES,
                selectedArgb = uiState.collageBackgroundColorArgb,
                onSelect = onUpdateBackgroundColor,
                onOpenCustomPicker = { showBgPicker = true }
            )
        }

        HorizontalDivider(color = MosaicoTheme.extendedColors.cardBorder.copy(alpha = 0.55f))

        // 4. Outer Decorative Frame
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Marco exterior del lienzo", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrameStylePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = border.outerFrameStyle == preset,
                        onClick = { onSelectOuterFrameStyle(preset) },
                        label = {
                            Text(preset.displayName, style = MaterialTheme.typography.labelLarge)
                        }
                    )
                }
            }

            if (border.outerFrameStyle != FrameStylePreset.NONE) {
                Text(text = "Color del marco", style = MaterialTheme.typography.titleSmall)
                ColorSwatchWithCustomRow(
                    swatches = AppMediaConfig.FRAME_COLOR_SWATCHES,
                    selectedArgb = border.outerFrameColorArgb,
                    onSelect = onSelectOuterFrameColor,
                    onOpenCustomPicker = { showOuterFramePicker = true }
                )
            }
        }
    }

    if (showStrokePicker) {
        ColorPickerDialog(
            title = "Color del contorno",
            initialColorArgb = border.cellStrokeColorArgb,
            onColorConfirmed = { argb ->
                onUpdateCellStrokeColor(argb)
                showStrokePicker = false
            },
            onDismiss = { showStrokePicker = false }
        )
    }

    if (showBgPicker) {
        ColorPickerDialog(
            title = "Color de fondo",
            initialColorArgb = uiState.collageBackgroundColorArgb,
            onColorConfirmed = { argb ->
                onUpdateBackgroundColor(argb)
                showBgPicker = false
            },
            onDismiss = { showBgPicker = false }
        )
    }

    if (showOuterFramePicker) {
        ColorPickerDialog(
            title = "Color del marco exterior",
            initialColorArgb = border.outerFrameColorArgb,
            onColorConfirmed = { argb ->
                onSelectOuterFrameColor(argb)
                showOuterFramePicker = false
            },
            onDismiss = { showOuterFramePicker = false }
        )
    }
}

/**
 * Tab 4 (Collage): JSON-driven Animated Collage selector.
 * Selecting any animation previews live in Canvas and exports hardware-encoded MP4.
 */
@Composable
fun CollageAnimationsTab(
    uiState: CreationUiState,
    onSelectAnimation: (CollageAnimationConfig?) -> Unit,
    onUpdateDurationMs: (Long) -> Unit,
    onToggleParticles: (Boolean) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val activeAnim = uiState.selectedCollageAnimation

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Static vs Animated banner
        Surface(
            onClick = { onSelectAnimation(null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (activeAnim == null) MaterialTheme.colorScheme.primaryContainer else extended.subtleSurface,
            border = BorderStroke(
                if (activeAnim == null) 2.dp else 1.dp,
                if (activeAnim == null) MaterialTheme.colorScheme.primary else extended.cardBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (activeAnim == null) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                extended.cardSurface
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = if (activeAnim == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estático (Imagen JPG)",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (activeAnim == null) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = "Foto clásica en alta resolución sin movimiento",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeAnim == null) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Seleccionado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Animation duration & particle controls when an animation is active
        if (activeAnim != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = extended.subtleSurface,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Se exportará como video MP4 animado",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LabeledSliderRow(
                        label = "Duración de la animación",
                        valueLabel = String.format(Locale.US, "%.1f s", uiState.collageAnimationDurationMs / 1000f),
                        value = uiState.collageAnimationDurationMs.toFloat(),
                        valueRange = AppMediaConfig.MIN_ANIM_COLLAGE_DURATION_MS.toFloat()..AppMediaConfig.MAX_ANIM_COLLAGE_DURATION_MS.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 500f).roundToInt() * 500L)
                            onUpdateDurationMs(snapped)
                        }
                    )

                    if (activeAnim.particles != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Partículas decorativas",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Pétalos, brillos, corazones o confeti en movimiento",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.showCollageParticles,
                                onCheckedChange = onToggleParticles
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Animaciones dinámicas",
            style = MaterialTheme.typography.titleMedium
        )

        // Dynamic 2-column grid of JSON animations
        val rows = remember(uiState.availableCollageAnimations) {
            uiState.availableCollageAnimations.chunked(2)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowAnims ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowAnims.forEach { anim ->
                        val isSelected = anim.id == activeAnim?.id
                        Surface(
                            onClick = { onSelectAnimation(anim) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else extended.subtleSurface,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else extended.cardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            extended.terracottaVibrante
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.0fs", anim.defaultDurationMs / 1000f),
                                        style = MosaicoTheme.monoStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = anim.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = anim.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (rowAnims.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = valueLabel,
                style = MosaicoTheme.monoStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
