package com.bydyuan.mp3player.ui

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.bydyuan.mp3player.data.LyricsDownloadResult
import com.bydyuan.mp3player.data.LyricsManager
import com.bydyuan.mp3player.data.MediaStoreScanner
import com.bydyuan.mp3player.data.PlaybackCheckpointStore
import com.bydyuan.mp3player.model.AudioTrack
import com.bydyuan.mp3player.model.LyricLine
import com.bydyuan.mp3player.model.PlaybackMode
import com.bydyuan.mp3player.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val tracks: List<AudioTrack> = emptyList(),
    val currentTrack: AudioTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val mode: PlaybackMode = PlaybackMode.LIST_LOOP,
    val volume: Float = 0.75f,
    val isMuted: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val statusMessage: String? = null,
    val isDownloadingLyrics: Boolean = false
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val checkpointStore = PlaybackCheckpointStore(application)
    private val lyricsManager = LyricsManager(application)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null
    private var hasRestoredCheckpoint = false

    init {
        connectMediaController()
        startProgressTicker()
    }

    private fun connectMediaController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val ctrl = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = ctrl
            ctrl.volume = if (_uiState.value.isMuted) 0f else _uiState.value.volume
            ctrl.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _uiState.update { it.copy(isPlaying = isPlaying) }
                    saveCheckpointNow(immediate = !isPlaying)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    syncCurrentTrackFromPlayer()
                }
            })
            if (_uiState.value.tracks.isNotEmpty() && !hasRestoredCheckpoint) {
                preparePlaylistAndRestore(autoResume = true)
            }
        }, MoreExecutors.directExecutor())
    }

    fun scanTracks(autoResume: Boolean = true) {
        viewModelScope.launch {
            val scanned = MediaStoreScanner.scanLocalAudio(getApplication(), lyricsManager)
            _uiState.update { it.copy(tracks = scanned) }
            if (controller != null && scanned.isNotEmpty()) {
                preparePlaylistAndRestore(autoResume = autoResume)
            }
        }
    }

    private fun preparePlaylistAndRestore(autoResume: Boolean) {
        val ctrl = controller ?: return
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty()) return

        hasRestoredCheckpoint = true
        val checkpoint = checkpointStore.load()

        val mediaItems = tracks.map { t ->
            MediaItem.Builder()
                .setUri(t.contentUri)
                .setMediaId(t.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .build()
                )
                .build()
        }

        val startIndex = checkpoint?.trackUri?.let { savedUri ->
            tracks.indexOfFirst { it.contentUri.toString() == savedUri }.takeIf { it >= 0 }
        } ?: 0
        val startPos = checkpoint?.positionMs ?: 0L
        val mode = checkpoint?.mode ?: PlaybackMode.LIST_LOOP

        ctrl.setMediaItems(mediaItems, startIndex, startPos)
        applyModeToPlayer(ctrl, mode)
        ctrl.prepare()

        val targetTrack = tracks[startIndex]
        _uiState.update {
            it.copy(
                currentTrack = targetTrack,
                positionMs = startPos,
                durationMs = targetTrack.durationMs,
                mode = mode,
                statusMessage = if (startPos > 0L) "已恢复上次熄火断点：${formatMs(startPos)}" else null
            )
        }
        loadLyricsFor(targetTrack)

        if (autoResume && (checkpoint?.wasPlaying == true)) {
            ctrl.play()
        }
    }

    private fun syncCurrentTrackFromPlayer() {
        val ctrl = controller ?: return
        val idx = ctrl.currentMediaItemIndex
        val track = _uiState.value.tracks.getOrNull(idx) ?: return
        _uiState.update {
            it.copy(
                currentTrack = track,
                durationMs = ctrl.duration.takeIf { d -> d > 0 } ?: track.durationMs,
                positionMs = ctrl.currentPosition
            )
        }
        loadLyricsFor(track)
        saveCheckpointNow(immediate = false)
    }

    private fun loadLyricsFor(track: AudioTrack) {
        viewModelScope.launch {
            val lines = lyricsManager.loadLocalLyricsIfPresent(track)
            _uiState.update { it.copy(lyrics = lines) }
        }
    }

    private fun startProgressTicker() {
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(500L)
                val ctrl = controller
                if (ctrl != null && ctrl.isPlaying) {
                    _uiState.update {
                        it.copy(
                            positionMs = ctrl.currentPosition,
                            durationMs = ctrl.duration.takeIf { d -> d > 0 } ?: it.durationMs
                        )
                    }
                    tick++
                    if (tick % 4 == 0) {
                        saveCheckpointNow(immediate = false)
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun skipNext() {
        controller?.seekToNext()
    }

    fun skipPrevious() {
        controller?.seekToPrevious()
    }

    fun selectTrack(index: Int) {
        val ctrl = controller ?: return
        if (index in _uiState.value.tracks.indices) {
            ctrl.seekTo(index, 0L)
            ctrl.play()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _uiState.update { it.copy(positionMs = positionMs) }
        saveCheckpointNow(immediate = false)
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        val muted = clamped == 0f
        controller?.volume = clamped
        _uiState.update { it.copy(volume = clamped, isMuted = muted) }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        val targetVol = if (nextMuted) 0f else _uiState.value.volume.takeIf { it > 0f } ?: 0.75f
        controller?.volume = targetVol
        _uiState.update { it.copy(isMuted = nextMuted, volume = if (!nextMuted) targetVol else it.volume) }
    }

    fun cyclePlaybackMode() {
        val ctrl = controller ?: return
        val nextMode = _uiState.value.mode.next()
        applyModeToPlayer(ctrl, nextMode)
        _uiState.update { it.copy(mode = nextMode, statusMessage = "已切换为：${nextMode.label}") }
        saveCheckpointNow(immediate = false)
    }

    private fun applyModeToPlayer(ctrl: Player, mode: PlaybackMode) {
        when (mode) {
            PlaybackMode.LIST_LOOP -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ALL
            }
            PlaybackMode.SINGLE_LOOP -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ONE
            }
            PlaybackMode.SHUFFLE -> {
                ctrl.shuffleModeEnabled = true
                ctrl.repeatMode = Player.REPEAT_MODE_ALL
            }
        }
    }

    fun downloadCurrentLyricsIfMissing() {
        val track = _uiState.value.currentTrack ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingLyrics = true) }
            when (val res = lyricsManager.downloadIfMissing(track)) {
                is LyricsDownloadResult.SkippedAlreadyOnDisk -> {
                    markTrackLrcOnDisk(track.id)
                    _uiState.update {
                        it.copy(
                            isDownloadingLyrics = false,
                            lyrics = res.lines,
                            statusMessage = "磁盘已存在「${res.file.name}」，已跳过重复下载"
                        )
                    }
                }
                is LyricsDownloadResult.DownloadedAndSaved -> {
                    markTrackLrcOnDisk(track.id)
                    _uiState.update {
                        it.copy(
                            isDownloadingLyrics = false,
                            lyrics = res.lines,
                            statusMessage = "已下载并保存到磁盘：${res.file.name}"
                        )
                    }
                }
                is LyricsDownloadResult.NotFound -> {
                    _uiState.update {
                        it.copy(
                            isDownloadingLyrics = false,
                            statusMessage = res.reason
                        )
                    }
                }
            }
        }
    }

    fun batchDownloadMissingLyrics() {
        val list = _uiState.value.tracks
        if (list.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingLyrics = true) }
            var downloaded = 0
            var skipped = 0
            for (track in list) {
                when (lyricsManager.downloadIfMissing(track)) {
                    is LyricsDownloadResult.SkippedAlreadyOnDisk -> {
                        skipped++
                        markTrackLrcOnDisk(track.id)
                    }
                    is LyricsDownloadResult.DownloadedAndSaved -> {
                        downloaded++
                        markTrackLrcOnDisk(track.id)
                    }
                    is LyricsDownloadResult.NotFound -> Unit
                }
            }
            _uiState.value.currentTrack?.let { loadLyricsFor(it) }
            _uiState.update {
                it.copy(
                    isDownloadingLyrics = false,
                    statusMessage = "已下载 $downloaded 首缺失歌词，自动跳过 $skipped 首磁盘已有歌词"
                )
            }
        }
    }

    private fun markTrackLrcOnDisk(trackId: Long) {
        _uiState.update { state ->
            val updatedList = state.tracks.map { if (it.id == trackId) it.copy(lrcOnDisk = true) else it }
            val updatedCurrent = state.currentTrack?.let {
                if (it.id == trackId) it.copy(lrcOnDisk = true) else it
            }
            state.copy(tracks = updatedList, currentTrack = updatedCurrent)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun saveCheckpointNow(immediate: Boolean = true) {
        val ctrl = controller
        val track = _uiState.value.currentTrack ?: return
        checkpointStore.save(
            trackUri = track.contentUri.toString(),
            trackTitle = track.title,
            positionMs = ctrl?.currentPosition ?: _uiState.value.positionMs,
            mode = _uiState.value.mode,
            wasPlaying = ctrl?.isPlaying ?: _uiState.value.isPlaying,
            immediateCommit = immediate
        )
    }

    override fun onCleared() {
        saveCheckpointNow(immediate = true)
        controller?.release()
        super.onCleared()
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(totalSec / 60, totalSec % 60)
    }
}
