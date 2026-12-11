package com.bydyuan.mp3player.data

import android.content.Context
import com.bydyuan.mp3player.model.PlaybackCheckpoint
import com.bydyuan.mp3player.model.PlaybackMode

/**
 * 熄火断点持久化仓库：
 * 在播放过程定时写入，并在车辆熄火 / 音频焦点丢失 / 关机广播时执行同步 commit()，
 * 确保比亚迪元EV 535 断电前精确落盘，下次通电开机无缝续播。
 */
class PlaybackCheckpointStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(
        trackUri: String?,
        trackTitle: String?,
        positionMs: Long,
        mode: PlaybackMode,
        wasPlaying: Boolean,
        immediateCommit: Boolean = false
    ) {
        val editor = prefs.edit()
            .putString(KEY_TRACK_URI, trackUri)
            .putString(KEY_TRACK_TITLE, trackTitle)
            .putLong(KEY_POSITION_MS, positionMs.coerceAtLeast(0L))
            .putString(KEY_MODE, mode.name)
            .putBoolean(KEY_WAS_PLAYING, wasPlaying)
            .putLong(KEY_SAVED_AT, System.currentTimeMillis())

        if (immediateCommit) {
            editor.commit() // 同步刷盘，防止熄火断电丢失
        } else {
            editor.apply()
        }
    }

    fun load(): PlaybackCheckpoint? {
        val uri = prefs.getString(KEY_TRACK_URI, null) ?: return null
        val modeName = prefs.getString(KEY_MODE, PlaybackMode.LIST_LOOP.name)
        val mode = runCatching { PlaybackMode.valueOf(modeName ?: "") }
            .getOrDefault(PlaybackMode.LIST_LOOP)
        return PlaybackCheckpoint(
            trackUri = uri,
            trackTitle = prefs.getString(KEY_TRACK_TITLE, null),
            positionMs = prefs.getLong(KEY_POSITION_MS, 0L),
            mode = mode,
            wasPlaying = prefs.getBoolean(KEY_WAS_PLAYING, true),
            savedAtEpochMs = prefs.getLong(KEY_SAVED_AT, 0L)
        )
    }

    companion object {
        private const val PREFS_NAME = "byd_yuan_ev535_playback_checkpoint"
        private const val KEY_TRACK_URI = "track_uri"
        private const val KEY_TRACK_TITLE = "track_title"
        private const val KEY_POSITION_MS = "position_ms"
        private const val KEY_MODE = "playback_mode"
        private const val KEY_WAS_PLAYING = "was_playing"
        private const val KEY_SAVED_AT = "saved_at"
    }
}
