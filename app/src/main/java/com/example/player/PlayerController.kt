package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.remote.JioSaavnClient
import com.example.data.remote.YouTubeResolver
import com.example.model.PlaybackUiState
import com.example.model.RepeatModeChoice
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerController(
  private val context: Context,
  private val jioSaavnClient: JioSaavnClient,
  private val youTubeResolver: YouTubeResolver,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _state = MutableStateFlow(PlaybackUiState())
  val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var progressJob: Job? = null
  private var currentQueue: List<Track> = emptyList()
  private var currentIndex: Int = -1
  private var onTrackStartedCallback: ((Track) -> Unit)? = null

  private val playerListener = object : Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {
      _state.update { it.copy(isPlaying = isPlaying) }
      if (isPlaying) startProgressPolling() else stopProgressPolling()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
      val buffering = playbackState == Player.STATE_BUFFERING
      val controller = mediaController
      _state.update {
        it.copy(
          isBuffering = buffering,
          durationMs = controller?.duration?.takeIf { d -> d > 0 } ?: it.currentTrack?.durationMs ?: 0L,
        )
      }
      if (playbackState == Player.STATE_ENDED) {
        handleTrackEnded()
      }
    }

    override fun onPlayerError(error: PlaybackException) {
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = "Playback issue: ${error.localizedMessage ?: "Unable to stream this track"}",
        )
      }
    }
  }

  fun connect(onTrackStarted: (Track) -> Unit) {
    onTrackStartedCallback = onTrackStarted
    if (controllerFuture != null) return
    val token = SessionToken(context, ComponentName(context, XplayPlaybackService::class.java))
    val future = MediaController.Builder(context, token).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching {
          val controller = future.get()
          mediaController = controller
          controller.addListener(playerListener)
          _state.update {
            it.copy(
              isPlaying = controller.isPlaying,
              currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
              durationMs = controller.duration.coerceAtLeast(0L),
            )
          }
          if (controller.isPlaying) startProgressPolling()
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  fun disconnect() {
    stopProgressPolling()
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    mediaController = null
  }

  fun playTrack(track: Track, queue: List<Track> = listOf(track), offlineOnly: Boolean = false) {
    scope.launch {
      _state.update { it.copy(isBuffering = true, errorMessage = null, currentTrack = track) }
      val resolvedQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
      currentQueue = resolvedQueue
      currentIndex = resolvedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
      _state.update { it.copy(queue = resolvedQueue) }

      val playableUri = resolvePlayableUri(track, offlineOnly)
      if (playableUri == null) {
        _state.update {
          it.copy(
            isBuffering = false,
            isPlaying = false,
            errorMessage = if (offlineOnly) {
              "\"${track.title}\" is not downloaded for Offline Mode."
            } else {
              "Could not resolve full audio stream for \"${track.title}\"."
            },
          )
        }
        return@launch
      }

      val controller = mediaController
      if (controller == null) {
        connect { onTrackStartedCallback?.invoke(it) }
        delay(250)
      }

      val activeController = mediaController ?: run {
        _state.update {
          it.copy(isBuffering = false, errorMessage = "Audio service is still initializing. Tap play again.")
        }
        return@launch
      }

      val metadataBuilder = MediaMetadata.Builder()
        .setTitle(track.title)
        .setArtist(track.artist)
        .setAlbumTitle(track.album)
      if (track.artworkUrl.isNotBlank()) {
        runCatching { metadataBuilder.setArtworkUri(Uri.parse(track.artworkUrl)) }
      }

      val mediaItem = MediaItem.Builder()
        .setMediaId(track.id)
        .setUri(playableUri)
        .setMediaMetadata(metadataBuilder.build())
        .build()

      activeController.setMediaItem(mediaItem)
      activeController.prepare()
      activeController.play()
      _state.update {
        it.copy(
          currentTrack = track,
          currentPositionMs = 0L,
          durationMs = track.durationMs,
        )
      }
      onTrackStartedCallback?.invoke(track)
    }
  }

  fun togglePlayPause() {
    val controller = mediaController ?: return
    if (controller.isPlaying) {
      controller.pause()
    } else {
      if (controller.mediaItemCount == 0 && _state.value.currentTrack != null) {
        playTrack(_state.value.currentTrack!!, currentQueue)
      } else {
        controller.play()
      }
    }
  }

  fun seekTo(positionMs: Long) {
    val controller = mediaController ?: return
    val clamped = positionMs.coerceAtLeast(0L)
    controller.seekTo(clamped)
    _state.update { it.copy(currentPositionMs = clamped) }
  }

  fun skipNext(offlineOnly: Boolean = false) {
    if (currentQueue.isEmpty()) return
    val nextIdx = if (_state.value.shuffleEnabled && currentQueue.size > 1) {
      val candidates = currentQueue.indices.filter { it != currentIndex }
      candidates.random()
    } else {
      (currentIndex + 1) % currentQueue.size
    }
    playTrack(currentQueue[nextIdx], currentQueue, offlineOnly)
  }

  fun skipPrevious(offlineOnly: Boolean = false) {
    val controller = mediaController
    if (controller != null && controller.currentPosition > 3_500L) {
      seekTo(0L)
      return
    }
    if (currentQueue.isEmpty()) return
    val prevIdx = if (currentIndex - 1 < 0) currentQueue.lastIndex else currentIndex - 1
    playTrack(currentQueue[prevIdx], currentQueue, offlineOnly)
  }

  fun toggleShuffle() {
    _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
  }

  fun cycleRepeatMode() {
    val next = when (_state.value.repeatMode) {
      RepeatModeChoice.OFF -> RepeatModeChoice.ALL
      RepeatModeChoice.ALL -> RepeatModeChoice.ONE
      RepeatModeChoice.ONE -> RepeatModeChoice.OFF
    }
    _state.update { it.copy(repeatMode = next) }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  fun updateCurrentTrackMetadata(updated: Track) {
    _state.update { state ->
      val updatedQueue = state.queue.map { if (it.id == updated.id) updated else it }
      currentQueue = updatedQueue
      state.copy(
        currentTrack = if (state.currentTrack?.id == updated.id) updated else state.currentTrack,
        queue = updatedQueue,
      )
    }
  }

  private fun handleTrackEnded() {
    when (_state.value.repeatMode) {
      RepeatModeChoice.ONE -> {
        seekTo(0L)
        mediaController?.play()
      }
      RepeatModeChoice.ALL -> skipNext()
      RepeatModeChoice.OFF -> {
        if (currentIndex in 0 until currentQueue.lastIndex) {
          playTrack(currentQueue[currentIndex + 1], currentQueue)
        } else {
          _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
        }
      }
    }
  }

  private suspend fun resolvePlayableUri(track: Track, offlineOnly: Boolean): Uri? {
    // 1. Local file or imported phone audio always takes priority!
    track.localAudioPath?.let { path ->
      if (path.startsWith("content://")) {
        return Uri.parse(path)
      }
      val file = File(path)
      if (file.exists() && file.length() > 0L) {
        return Uri.fromFile(file)
      }
    }

    if (offlineOnly) return null

    // 2. Direct stream URL
    if (track.streamUrl.isNotBlank()) {
      return Uri.parse(track.streamUrl)
    }

    // 3. JioSaavn encrypted URL or song details lookup
    if (track.encryptedMediaUrl.isNotBlank()) {
      jioSaavnClient.decryptMediaUrl(track.encryptedMediaUrl)?.let { decrypted ->
        val hq = decrypted.replace("_96.mp4", "_320.mp4").replace("_160.mp4", "_320.mp4")
        return Uri.parse(hq)
      }
    }
    if (track.id.startsWith("saavn_")) {
      jioSaavnClient.getSongStreamById(track.id)?.let { return Uri.parse(it) }
    }

    // 4. YouTube video ID lazy resolution
    if (track.youtubeVideoId.isNotBlank()) {
      val ytTrack = youTubeResolver.resolveFromUrl("https://www.youtube.com/watch?v=${track.youtubeVideoId}")
      if (ytTrack != null && ytTrack.streamUrl.isNotBlank()) {
        return Uri.parse(ytTrack.streamUrl)
      }
    }
    return null
  }

  private fun startProgressPolling() {
    if (progressJob?.isActive == true) return
    progressJob = scope.launch {
      while (isActive) {
        val controller = mediaController
        if (controller != null) {
          val pos = controller.currentPosition.coerceAtLeast(0L)
          val dur = controller.duration.takeIf { it > 0 } ?: _state.value.durationMs
          _state.update { it.copy(currentPositionMs = pos, durationMs = dur) }
        }
        delay(200L)
      }
    }
  }

  private fun stopProgressPolling() {
    progressJob?.cancel()
    progressJob = null
  }
}
