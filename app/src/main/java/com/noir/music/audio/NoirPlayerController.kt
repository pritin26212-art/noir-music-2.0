package com.noir.music.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.noir.music.data.local.TrackEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerUiState(
    val currentTrack: TrackEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isHiFiMode: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
)

class NoirPlayerController(context: Context) {
    private val appContext = context.applicationContext
    private var mediaController: MediaController? = null
    private var queue: List<TrackEntity> = emptyList()

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        val sessionToken = SessionToken(appContext, ComponentName(appContext, NoirPlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        future.addListener({
            mediaController = future.get().apply {
                addListener(playerListener)
                syncState()
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = syncState()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = syncState()
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = syncState()
        override fun onRepeatModeChanged(repeatMode: Int) = syncState()
    }

    fun playTracks(tracks: List<TrackEntity>, startIndex: Int) {
        val controller = mediaController ?: return
        if (tracks.isEmpty()) return
        queue = tracks
        val mediaItems = tracks.map { track ->
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkUri(track.artworkUri?.let(Uri::parse))
                .build()
            MediaItem.Builder().setMediaId(track.id).setUri(track.uri).setMediaMetadata(metadata).build()
        }
        controller.setMediaItems(mediaItems, startIndex.coerceIn(0, mediaItems.lastIndex), 0L)
        controller.prepare()
        controller.play()
        syncState()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
        syncState()
    }

    fun skipNext() = mediaController?.seekToNextMediaItem()
    fun skipPrevious() = mediaController?.seekToPreviousMediaItem()
    fun seekTo(positionMs: Long) { mediaController?.seekTo(positionMs); syncState() }
    fun toggleShuffle() { val c = mediaController ?: return; c.shuffleModeEnabled = !c.shuffleModeEnabled; syncState() }
    fun cycleRepeatMode() {
        val c = mediaController ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncState()
    }
    fun toggleHiFiMode() { _uiState.value = _uiState.value.copy(isHiFiMode = !_uiState.value.isHiFiMode) }
    fun refreshPosition() {
        val c = mediaController ?: return
        _uiState.value = _uiState.value.copy(
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = c.duration.coerceAtLeast(0L)
        )
    }

    private fun syncState() {
        val c = mediaController ?: return
        val currentId = c.currentMediaItem?.mediaId
        val matched = queue.firstOrNull { it.id == currentId } ?: _uiState.value.currentTrack
        _uiState.value = _uiState.value.copy(
            currentTrack = matched,
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = c.duration.coerceAtLeast(0L),
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode = c.repeatMode
        )
    }

    fun release() {
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }
}
