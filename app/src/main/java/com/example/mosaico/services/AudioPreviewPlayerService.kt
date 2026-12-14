package com.example.mosaico.services

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.mosaico.config.AppMediaConfig
import com.example.mosaico.domain.AudioPreviewPort
import com.example.mosaico.domain.AudioPreviewState
import com.example.mosaico.domain.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Controlled ExoPlayer wrapper for 15-second audio previews inside the Studio screen,
 * with automatic cutoff and safe resource cleanup.
 */
class AudioPreviewPlayerService(
    private val context: Context
) : AudioPreviewPort {

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _previewState = MutableStateFlow(AudioPreviewState())
    override val previewState: StateFlow<AudioPreviewState> = _previewState.asStateFlow()

    private var player: ExoPlayer? = null
    private var limitTickerJob: Job? = null

    private fun ensurePlayer(): ExoPlayer {
        val existing = player
        if (existing != null) return existing

        return ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            _previewState.value = _previewState.value.copy(isLoading = true)
                        }
                        Player.STATE_READY -> {
                            _previewState.value = _previewState.value.copy(isLoading = false)
                        }
                        Player.STATE_ENDED -> {
                            stopPreview()
                        }
                        else -> Unit
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    limitTickerJob?.cancel()
                    _previewState.value = AudioPreviewState(
                        errorMessage = "No se pudo reproducir la muestra de audio."
                    )
                }
            })
            player = this
        }
    }

    override fun togglePreview(
        track: MusicTrack,
        playableUri: Uri,
        volume: Float
    ) {
        mainScope.launch {
            if (_previewState.value.playingTrackId == track.id) {
                stopPreview()
                return@launch
            }

            limitTickerJob?.cancel()
            val exo = ensurePlayer()
            exo.stop()
            exo.clearMediaItems()
            exo.volume = volume.coerceIn(AppMediaConfig.MIN_AUDIO_VOLUME, AppMediaConfig.MAX_AUDIO_VOLUME)
            exo.setMediaItem(MediaItem.fromUri(playableUri))
            exo.prepare()
            exo.playWhenReady = true

            _previewState.value = AudioPreviewState(
                playingTrackId = track.id,
                isLoading = true,
                progressFraction = 0f,
                errorMessage = null
            )

            limitTickerJob = launch {
                val limitMs = AppMediaConfig.PREVIEW_AUDIO_LIMIT_MS
                while (isActive) {
                    val currentPosition = exo.currentPosition.coerceAtLeast(0L)
                    if (currentPosition >= limitMs) {
                        stopPreview()
                        break
                    }
                    _previewState.value = _previewState.value.copy(
                        progressFraction = (currentPosition.toFloat() / limitMs.toFloat()).coerceIn(0f, 1f)
                    )
                    delay(AppMediaConfig.PREVIEW_AUDIO_POLL_INTERVAL_MS)
                }
            }
        }
    }

    override fun updateVolume(volume: Float) {
        mainScope.launch {
            player?.volume = volume.coerceIn(
                AppMediaConfig.MIN_AUDIO_VOLUME,
                AppMediaConfig.MAX_AUDIO_VOLUME
            )
        }
    }

    override fun stopPreview() {
        mainScope.launch {
            limitTickerJob?.cancel()
            limitTickerJob = null
            player?.stop()
            _previewState.value = AudioPreviewState()
        }
    }

    override fun release() {
        mainScope.launch {
            limitTickerJob?.cancel()
            limitTickerJob = null
            player?.release()
            player = null
            _previewState.value = AudioPreviewState()
            mainScope.cancel()
        }
    }
}
