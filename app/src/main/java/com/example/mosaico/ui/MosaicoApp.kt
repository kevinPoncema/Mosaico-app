package com.example.mosaico.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mosaico.ui.navigation.MosaicoRoutes
import com.example.mosaico.ui.screens.ExportResultScreen
import com.example.mosaico.ui.screens.HomeScreen
import com.example.mosaico.ui.screens.PhotoSelectionScreen
import com.example.mosaico.ui.screens.StudioScreen

private val EditorialEaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@UnstableApi
@Composable
fun MosaicoApp(
    viewModel: MosaicoViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userNoticeMessage) {
        val message = uiState.userNoticeMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearUserNotice()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MosaicoRoutes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(240, easing = EditorialEaseOut)) },
            exitTransition = { fadeOut(animationSpec = tween(180, easing = EditorialEaseOut)) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(MosaicoRoutes.HOME) {
                HomeScreen(
                    selectedThemeMode = uiState.themeMode,
                    selectedAspectRatio = uiState.aspectRatio,
                    onSelectThemeMode = viewModel::selectThemeMode,
                    onSelectAspectRatio = viewModel::selectAspectRatio,
                    onSelectCreationMode = { mode, preselectStyleId ->
                        viewModel.selectMode(mode, preselectStyleId)
                        navController.navigate(MosaicoRoutes.PHOTO_SELECTION)
                    }
                )
            }

            composable(MosaicoRoutes.PHOTO_SELECTION) {
                PhotoSelectionScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSelectAspectRatio = viewModel::selectAspectRatio,
                    onAddPhotos = viewModel::addPhotos,
                    onReplacePhoto = viewModel::replacePhotoAt,
                    onRemovePhoto = viewModel::removePhotoAt,
                    onMovePhoto = viewModel::movePhoto,
                    onContinueToStudio = {
                        navController.navigate(MosaicoRoutes.STUDIO)
                    }
                )
            }

            composable(MosaicoRoutes.STUDIO) {
                StudioScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSelectAspectRatio = viewModel::selectAspectRatio,
                    onSelectCollageStyle = viewModel::selectCollageStyle,
                    onUpdateOuterMargin = viewModel::updateCollageOuterMargin,
                    onUpdateSpacing = viewModel::updateCollageSpacing,
                    onUpdateCornerRadius = viewModel::updateCollageCornerRadius,
                    onUpdateCellStrokeWidth = viewModel::updateCellStrokeWidth,
                    onUpdateCellStrokeColor = viewModel::updateCellStrokeColor,
                    onSelectCellStrokeStyle = viewModel::selectCellStrokeStyle,
                    onSelectCollageOuterFrameStyle = viewModel::selectCollageOuterFrameStyle,
                    onSelectCollageOuterFrameColor = viewModel::selectCollageOuterFrameColor,
                    onUpdateBackgroundColor = viewModel::updateCollageBackgroundColor,
                    onSelectCollageAnimation = viewModel::selectCollageAnimation,
                    onUpdateCollageAnimationDuration = viewModel::updateCollageAnimationDuration,
                    onToggleCollageParticles = viewModel::toggleCollageParticles,
                    onUpdateSlotTransform = viewModel::updateSlotTransform,
                    onResetSlotTransform = viewModel::resetSlotTransform,
                    onReplacePhotoAt = viewModel::replacePhotoAt,
                    onSelectFrameStyle = viewModel::selectFrameStyle,
                    onSelectFrameColor = viewModel::selectFrameColor,
                    onSelectPhotoDuration = viewModel::selectVideoPhotoDuration,
                    onSelectTransitionDuration = viewModel::selectVideoTransitionDuration,
                    onToggleTransitionEffect = viewModel::toggleVideoTransitionEffect,
                    onSelectFilter = viewModel::selectVideoFilter,
                    onUpdateDedicationText = viewModel::updateDedicationText,
                    onSelectTextFont = viewModel::selectTextFont,
                    onSelectTextColor = viewModel::selectTextColor,
                    onToggleTextBackdrop = viewModel::toggleTextBackdrop,
                    onSelectTextPosition = viewModel::selectTextPosition,
                    onDragFreeText = viewModel::updateFreeTextPosition,
                    onSelectMusicTrack = viewModel::selectMusicTrack,
                    onAddDeviceAudioTrack = viewModel::addDeviceAudioTrack,
                    onToggleTrackPreview = viewModel::toggleTrackPreview,
                    onStopAudioPreview = viewModel::stopAudioPreview,
                    onUpdateMusicVolume = viewModel::updateMusicVolume,
                    onToggleFadeOut = viewModel::toggleFadeOut,
                    onLoadOnlineCatalog = viewModel::loadOnlineMusicCatalog,
                    onCreateAndSave = {
                        viewModel.startExport()
                        navController.navigate(MosaicoRoutes.EXPORT)
                    }
                )
            }

            composable(MosaicoRoutes.EXPORT) {
                ExportResultScreen(
                    uiState = uiState,
                    onSaveToGallery = viewModel::saveCompletedExportToGallery,
                    onRetryExport = viewModel::startExport,
                    onCancelAndBackToStudio = {
                        viewModel.cancelExport()
                        viewModel.resetExportState()
                        navController.popBackStack()
                    },
                    onBackToStudio = {
                        viewModel.resetExportState()
                        navController.popBackStack()
                    },
                    onCreateAnother = {
                        viewModel.resetExportState()
                        navController.popBackStack(MosaicoRoutes.HOME, inclusive = false)
                    }
                )
            }
        }
    }
}
