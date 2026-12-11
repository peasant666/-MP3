package com.bydyuan.mp3player.player

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.bydyuan.mp3player.data.PlaybackCheckpointStore
import com.bydyuan.mp3player.model.PlaybackMode

/**
 * 后台媒体播放服务：
 * - 支持熄火/切换导航时稳定后台播放
 * - 响应比亚迪方向盘多媒体按键
 * - 在服务被系统回收或车机断电前自动同步保存断点
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var checkpointStore: PlaybackCheckpointStore

    override fun onCreate() {
        super.onCreate()
        checkpointStore = PlaybackCheckpointStore(this)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun persistNow() {
        val player = mediaSession?.player ?: return
        val currentItem = player.currentMediaItem ?: return
        val mode = when {
            player.shuffleModeEnabled -> PlaybackMode.SHUFFLE
            player.repeatMode == ExoPlayer.REPEAT_MODE_ONE -> PlaybackMode.SINGLE_LOOP
            else -> PlaybackMode.LIST_LOOP
        }
        checkpointStore.save(
            trackUri = currentItem.localConfiguration?.uri?.toString(),
            trackTitle = currentItem.mediaMetadata.title?.toString(),
            positionMs = player.currentPosition,
            mode = mode,
            wasPlaying = player.isPlaying,
            immediateCommit = true
        )
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistNow()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        persistNow()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
