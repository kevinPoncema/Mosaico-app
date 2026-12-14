package com.example.mosaico.ui.screens

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mosaico.R
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.AppThemeMode
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.ui.components.AspectRatioSelectorBar
import com.example.mosaico.ui.components.EditorialCircleIconButton
import com.example.mosaico.ui.components.EditorialPillBadge
import com.example.mosaico.ui.components.MosaicoBrandMark
import com.example.mosaico.ui.components.SectionHeaderLabel
import com.example.mosaico.ui.components.ThemeModeSegmentedSelector
import com.example.mosaico.ui.theme.MosaicoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class HomeBottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Inicio", Icons.Rounded.Home, Icons.Outlined.Home),
    CREATIONS("Mis Creaciones", Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen)
}

private data class SavedCreationItem(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean
)

@Composable
fun HomeScreen(
    selectedThemeMode: AppThemeMode,
    selectedAspectRatio: ExportAspectRatio,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    onSelectCreationMode: (CreationMode, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(HomeBottomTab.HOME) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HomeEditorialTopBar(
                selectedThemeMode = selectedThemeMode,
                onSelectThemeMode = onSelectThemeMode,
                onOpenSettings = { showSettingsDialog = true }
            )
        },
        bottomBar = {
            HomeEditorialBottomBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                HomeBottomTab.HOME -> {
                    HomeDashboardContent(
                        selectedAspectRatio = selectedAspectRatio,
                        onSelectAspectRatio = onSelectAspectRatio,
                        onSelectCreationMode = onSelectCreationMode
                    )
                }

                HomeBottomTab.CREATIONS -> {
                    SavedCreationsTab(
                        onCreateFirst = { activeTab = HomeBottomTab.HOME }
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        HomeSettingsDialog(
            selectedThemeMode = selectedThemeMode,
            selectedAspectRatio = selectedAspectRatio,
            onSelectThemeMode = onSelectThemeMode,
            onSelectAspectRatio = onSelectAspectRatio,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun HomeEditorialTopBar(
    selectedThemeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onOpenSettings: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    var showThemeMenu by remember { mutableStateOf(false) }

    val themeIcon = when (selectedThemeMode) {
        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MosaicoBrandMark(size = 34.dp)
            Text(
                text = AppMediaConfig.APP_DISPLAY_NAME,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        EditorialPillBadge(
            text = "Sin internet",
            containerColor = extended.cardSurface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            borderColor = extended.cardBorder,
            icon = Icons.Rounded.Lock
        )

        Box {
            EditorialCircleIconButton(
                icon = themeIcon,
                contentDescription = "Cambiar tema",
                onClick = { showThemeMenu = true },
                size = 34.dp,
                tint = MaterialTheme.colorScheme.primary
            )

            DropdownMenu(
                expanded = showThemeMenu,
                onDismissRequest = { showThemeMenu = false },
                containerColor = extended.elevatedSheetSurface
            ) {
                AppThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selectedThemeMode
                    val modeIcon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Activo",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectThemeMode(mode)
                            showThemeMenu = false
                        }
                    )
                }
            }
        }

        EditorialCircleIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "Ajustes y formato",
            onClick = onOpenSettings,
            size = 34.dp
        )
    }
}

@Composable
private fun HomeEditorialBottomBar(
    activeTab: HomeBottomTab,
    onSelectTab: (HomeBottomTab) -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    Surface(
        color = extended.cardSurface,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeBottomTab.entries.forEach { tab ->
                    val isSelected = tab == activeTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .padding(horizontal = 20.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardContent(
    selectedAspectRatio: ExportAspectRatio,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    onSelectCreationMode: (CreationMode, String?) -> Unit
) {
    val extended = MosaicoTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Format selector
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeaderLabel(
                title = "Formato de salida",
                trailingText = "Editable luego"
            )
            AspectRatioSelectorBar(
                selectedRatio = selectedAspectRatio,
                onSelectRatio = onSelectAspectRatio
            )
        }

        // Main Creation Choices (Collage, Video, and quick Stitch strip)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeaderLabel(
                title = "¿Qué deseas crear?",
                trailingText = "100 % en tu teléfono"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CollageHeroCard(
                    onClick = { onSelectCreationMode(CreationMode.COLLAGE, null) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                VideoHeroCard(
                    onClick = { onSelectCreationMode(CreationMode.VIDEO, null) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Quick Stitch entry card
            Surface(
                onClick = { onSelectCreationMode(CreationMode.COLLAGE, "stitch_vertical") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.cardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Coser fotos en tira",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Une de 2 a 9 fotos en tira vertical u horizontal continua",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    EditorialPillBadge(
                        text = "Nuevo",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Clean local privacy reminder card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = extended.cardSurface,
            border = BorderStroke(1.dp, extended.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privacidad total, sin anuncios",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Tus fotos se editan y guardan directamente en tu dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CollageHeroCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MosaicoTheme.extendedColors
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = extended.cardSurface),
        border = BorderStroke(1.dp, extended.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.04f)
                    .clip(RoundedCornerShape(14.dp)),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.sample_birthday),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.sample_family),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.sample_gifts),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.sample_anniversary),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesomeMosaic,
                        contentDescription = null,
                        tint = extended.terracottaVibrante,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = CreationMode.COLLAGE.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                }
                Text(
                    text = CreationMode.COLLAGE.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun VideoHeroCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = MosaicoTheme.extendedColors
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = extended.cardSurface),
        border = BorderStroke(1.dp, extended.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.04f)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.sample_anniversary),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp),
                    shape = CircleShape,
                    color = extended.cardSurface.copy(alpha = 0.92f),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .height(30.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = extended.cardSurface.copy(alpha = 0.92f),
                    border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
                    shadowElevation = 2.dp
                ) {
                    AudioWaveformPreview(
                        startColor = extended.terracottaVibrante,
                        endColor = extended.doradoCalido,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = extended.doradoCalido,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = CreationMode.VIDEO.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                }
                Text(
                    text = CreationMode.VIDEO.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun AudioWaveformPreview(
    startColor: Color,
    endColor: Color,
    modifier: Modifier = Modifier
) {
    val heights = remember {
        listOf(0.35f, 0.72f, 0.50f, 0.92f, 0.65f, 1.0f, 0.56f, 0.88f, 0.48f, 0.78f, 0.36f)
    }
    Canvas(modifier = modifier) {
        val count = heights.size
        val barWidth = (size.width / (count * 2f - 1f)).coerceAtLeast(2.dp.toPx())
        val step = size.width / count
        val brush = Brush.horizontalGradient(listOf(startColor, endColor))

        heights.forEachIndexed { index, ratio ->
            val barHeight = size.height * ratio
            val left = index * step + (step - barWidth) / 2f
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun SavedCreationsTab(
    onCreateFirst: () -> Unit
) {
    val context = LocalContext.current
    val extended = MosaicoTheme.extendedColors
    var items by remember { mutableStateOf<List<SavedCreationItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        items = querySavedRecuerdos(context)
        loaded = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeaderLabel(
            title = "Mis Creaciones",
            trailingText = AppMediaConfig.GALLERY_PICTURES_DISPLAY_PATH
        )

        if (loaded && items.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = extended.cardSurface,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "Tus recuerdos guardados aparecerán aquí",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Todo lo que crees y guardes en Galería / Recuerdos se almacena únicamente en tu teléfono.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onCreateFirst,
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Crear mi primer recuerdo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.uri.toString() }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = extended.cardSurface),
                        border = BorderStroke(1.dp, extended.cardBorder)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            ) {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (item.isVideo) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(28.dp),
                                        shape = CircleShape,
                                        color = extended.cardSurface.copy(alpha = 0.92f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Video",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (item.isVideo) "Video" else "Collage",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = item.mimeType
                                            putExtra(Intent.EXTRA_STREAM, item.uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(share, "Enviar recuerdo")
                                        )
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Enviar",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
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
}

@Composable
private fun HomeSettingsDialog(
    selectedThemeMode: AppThemeMode,
    selectedAspectRatio: ExportAspectRatio,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    onDismiss: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = extended.elevatedSheetSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ajustes y Apariencia",
                    style = MaterialTheme.typography.headlineMedium
                )
                EditorialCircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    onClick = onDismiss,
                    size = 34.dp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Apariencia (Modo claro / oscuro)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    ThemeModeSegmentedSelector(
                        selectedThemeMode = selectedThemeMode,
                        onSelectThemeMode = onSelectThemeMode
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Formato de salida predeterminado",
                        style = MaterialTheme.typography.titleSmall
                    )
                    AspectRatioSelectorBar(
                        selectedRatio = selectedAspectRatio,
                        onSelectRatio = onSelectAspectRatio,
                        compact = true
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.subtleSurface,
                    border = BorderStroke(1.dp, extended.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sin anuncios, sin cuentas ni suscripciones. Todo el procesamiento se realiza en tu dispositivo y se guarda en ${AppMediaConfig.GALLERY_PICTURES_DISPLAY_PATH}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) {
                Text("Listo", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

private suspend fun querySavedRecuerdos(context: Context): List<SavedCreationItem> =
    withContext(Dispatchers.IO) {
        val results = mutableListOf<SavedCreationItem>()
        val albumSuffix = "/${AppMediaConfig.GALLERY_ALBUM_NAME}"

        runCatching {
            val imgUri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            context.contentResolver.query(
                imgUri,
                arrayOf(
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.RELATIVE_PATH
                ),
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
                arrayOf("%${Environment.DIRECTORY_PICTURES}$albumSuffix%"),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Collage"
                    results += SavedCreationItem(
                        uri = ContentUris.withAppendedId(imgUri, id),
                        displayName = name,
                        mimeType = AppMediaConfig.EXPORT_JPEG_MIME,
                        isVideo = false
                    )
                }
            }
        }

        runCatching {
            val vidUri = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            context.contentResolver.query(
                vidUri,
                arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.RELATIVE_PATH
                ),
                "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?",
                arrayOf("%${Environment.DIRECTORY_MOVIES}$albumSuffix%"),
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Video"
                    results += SavedCreationItem(
                        uri = ContentUris.withAppendedId(vidUri, id),
                        displayName = name,
                        mimeType = AppMediaConfig.EXPORT_MP4_MIME,
                        isVideo = true
                    )
                }
            }
        }

        results
    }
