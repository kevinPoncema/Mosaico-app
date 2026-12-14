package com.example.mosaico.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.config.CreationMode
import com.example.mosaico.config.ExportAspectRatio
import com.example.mosaico.domain.SelectedPhoto
import com.example.mosaico.orchestrator.CreationUiState
import com.example.mosaico.ui.components.EditorialBackCircleButton
import com.example.mosaico.ui.components.EditorialPillBadge
import com.example.mosaico.ui.components.EditorialSegmentedRatioToggle
import com.example.mosaico.ui.theme.MosaicoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotoSelectionScreen(
    uiState: CreationUiState,
    onBack: () -> Unit,
    onSelectAspectRatio: (ExportAspectRatio) -> Unit,
    onAddPhotos: (List<Uri>) -> Unit,
    onReplacePhoto: (Int, Uri) -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onMovePhoto: (Int, Int) -> Unit,
    onContinueToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var replacingIndex by remember { mutableIntStateOf(-1) }
    var actionTargetIndex by remember { mutableIntStateOf(-1) }
    var deviceGalleryUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var hasGalleryPermission by remember {
        mutableStateOf(checkImagesPermissionGranted(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasGalleryPermission = granted || checkImagesPermissionGranted(context)
    }

    LaunchedEffect(hasGalleryPermission) {
        if (hasGalleryPermission) {
            deviceGalleryUris = queryRecentGalleryImages(context)
        }
    }

    val multipleCollageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = AppMediaConfig.MAX_PHOTOS_COLLAGE
        )
    ) { uris ->
        if (uris.isNotEmpty()) onAddPhotos(uris)
    }

    val multipleVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = AppMediaConfig.MAX_PHOTOS_VIDEO
        )
    ) { uris ->
        if (uris.isNotEmpty()) onAddPhotos(uris)
    }

    val singleAddLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddPhotos(listOf(uri))
    }

    val replaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && replacingIndex >= 0) {
            onReplacePhoto(replacingIndex, uri)
        }
        replacingIndex = -1
    }

    val launchGalleryPicker: () -> Unit = {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        when {
            uiState.remainingPhotoCapacity <= 0 -> Unit
            uiState.remainingPhotoCapacity == 1 -> singleAddLauncher.launch(request)
            uiState.mode == CreationMode.COLLAGE -> multipleCollageLauncher.launch(request)
            else -> multipleVideoLauncher.launch(request)
        }
    }

    val selectedIndexByUri = remember(uiState.photos) {
        buildMap {
            uiState.photos.forEachIndexed { idx, photo ->
                putIfAbsent(photo.uri.toString(), idx)
            }
        }
    }

    val galleryThumbnails = remember(uiState.photos, deviceGalleryUris) {
        val combined = LinkedHashMap<String, Uri>()
        uiState.photos.forEach { combined[it.uri.toString()] = it.uri }
        deviceGalleryUris.forEach { combined.putIfAbsent(it.toString(), it) }
        combined.values.toList()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorialBackCircleButton(onClick = onBack)

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EditorialSegmentedRatioToggle(
                        selectedRatio = uiState.aspectRatio,
                        onSelectRatio = onSelectAspectRatio
                    )
                }

                EditorialPillBadge(
                    text = "${uiState.photos.size}/${uiState.mode.maxPhotos} fotos",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    useMonoText = true
                )
            }
        },
        bottomBar = {
            PhotoOrderBottomTray(
                photos = uiState.photos,
                minPhotos = uiState.mode.minPhotos,
                canProceed = uiState.canProceedToStudio,
                onMovePhoto = onMovePhoto,
                onTapPhoto = { index -> actionTargetIndex = index },
                onContinue = onContinueToStudio
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Elige tus fotos favoritas",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Toca para ordenar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Always-available Photo Picker bar (zero permissions required)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = launchGalleryPicker,
                            enabled = uiState.remainingPhotoCapacity > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.photos.isEmpty()) {
                                    "Elegir Fotos de la Galería"
                                } else {
                                    "Agregar más fotos"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            if (galleryThumbnails.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyGalleryPromptCard(
                        mode = uiState.mode,
                        hasPermission = hasGalleryPermission,
                        onPickFromSystem = launchGalleryPicker,
                        onGrantInlineGallery = {
                            val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Manifest.permission.READ_MEDIA_IMAGES
                            } else {
                                Manifest.permission.READ_EXTERNAL_STORAGE
                            }
                            permissionLauncher.launch(perm)
                        }
                    )
                }
            } else {
                items(
                    items = galleryThumbnails,
                    key = { it.toString() }
                ) { uri ->
                    val selectedIndex = selectedIndexByUri[uri.toString()]
                    EditorialPhotoGridTile(
                        uri = uri,
                        orderNumber = selectedIndex?.plus(1),
                        onClick = {
                            if (selectedIndex != null) {
                                actionTargetIndex = selectedIndex
                            } else if (uiState.remainingPhotoCapacity > 0) {
                                onAddPhotos(listOf(uri))
                            }
                        }
                    )
                }

                if (uiState.remainingPhotoCapacity > 0) {
                    item {
                        val extended = MosaicoTheme.extendedColors
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(extended.subtleSurface)
                                .border(
                                    1.dp,
                                    extended.cardBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { launchGalleryPicker() },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Agregar fotos",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "Más fotos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (actionTargetIndex in uiState.photos.indices) {
        val photoNumber = actionTargetIndex + 1
        val extended = MosaicoTheme.extendedColors
        AlertDialog(
            onDismissRequest = { actionTargetIndex = -1 },
            shape = RoundedCornerShape(24.dp),
            containerColor = extended.elevatedSheetSurface,
            title = {
                Text(
                    text = "Foto #$photoNumber",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "¿Qué deseas hacer con esta fotografía?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        replacingIndex = actionTargetIndex
                        actionTargetIndex = -1
                        replaceLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cambiar foto")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            val idx = actionTargetIndex
                            actionTargetIndex = -1
                            onRemovePhoto(idx)
                        }
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quitar", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { actionTargetIndex = -1 }) {
                        Text("Cerrar")
                    }
                }
            }
        )
    }
}

@Composable
private fun EditorialPhotoGridTile(
    uri: Uri,
    orderNumber: Int?,
    onClick: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    val isSelected = orderNumber != null
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier.border(
                        width = 1.dp,
                        color = extended.cardBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            )
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = uri,
            contentDescription = orderNumber?.let { "Foto número $it" } ?: "Foto de galería",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (isSelected && orderNumber != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$orderNumber",
                    style = MosaicoTheme.monoStyle,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (extended.isDark) {
                            Color.Black.copy(alpha = 0.48f)
                        } else {
                            Color.White.copy(alpha = 0.72f)
                        }
                    )
                    .border(
                        1.dp,
                        if (extended.isDark) Color.White.copy(alpha = 0.45f) else Color.White,
                        CircleShape
                    )
            )
        }
    }
}

@Composable
private fun EmptyGalleryPromptCard(
    mode: CreationMode,
    hasPermission: Boolean,
    onPickFromSystem: () -> Unit,
    onGrantInlineGallery: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = extended.cardSurface,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = "Empieza eligiendo tus fotos",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Puedes seleccionar entre ${mode.minPhotos} y ${mode.maxPhotos} fotos desde tu galería sin subir nada a internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onPickFromSystem,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir Galería", style = MaterialTheme.typography.labelLarge)
            }

            if (!hasPermission) {
                TextButton(onClick = onGrantInlineGallery) {
                    Text(
                        text = "O mostrar cuadrícula directa aquí",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoOrderBottomTray(
    photos: List<SelectedPhoto>,
    minPhotos: Int,
    canProceed: Boolean,
    onMovePhoto: (Int, Int) -> Unit,
    onTapPhoto: (Int) -> Unit,
    onContinue: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    Surface(
        color = extended.cardSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            HorizontalDivider(color = extended.cardBorder.copy(alpha = 0.6f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Orden en tu mosaico",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (photos.isEmpty()) {
                            val word = if (minPhotos == 1) "foto" else "fotos"
                            "Elige al menos $minPhotos $word"
                        } else {
                            "Usa las flechas para mover"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (photos.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(
                            items = photos,
                            key = { _, item -> item.id }
                        ) { index, photo ->
                            PhotoTrayOrderChip(
                                photo = photo,
                                orderNumber = index + 1,
                                canMoveLeft = index > 0,
                                canMoveRight = index < photos.lastIndex,
                                onMoveLeft = { onMovePhoto(index, index - 1) },
                                onMoveRight = { onMovePhoto(index, index + 1) },
                                onTapThumbnail = { onTapPhoto(index) }
                            )
                        }
                    }
                }

                Button(
                    onClick = onContinue,
                    enabled = canProceed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Continuar al Estudio",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoTrayOrderChip(
    photo: SelectedPhoto,
    orderNumber: Int,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onTapThumbnail: () -> Unit
) {
    val extended = MosaicoTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extended.subtleSurface,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canMoveLeft) { onMoveLeft() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Mover atrás",
                    tint = if (canMoveLeft) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onTapThumbnail() }
            ) {
                AsyncImage(
                    model = photo.uri,
                    contentDescription = "Foto $orderNumber",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$orderNumber",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canMoveRight) { onMoveRight() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Mover adelante",
                    tint = if (canMoveRight) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun checkImagesPermissionGranted(context: Context): Boolean {
    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
}

private suspend fun queryRecentGalleryImages(context: Context): List<Uri> =
    withContext(Dispatchers.IO) {
        val uris = mutableListOf<Uri>()
        runCatching {
            val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Images.Media._ID),
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (cursor.moveToNext() && uris.size < 45) {
                    val id = cursor.getLong(idCol)
                    uris += ContentUris.withAppendedId(collection, id)
                }
            }
        }
        uris
    }
