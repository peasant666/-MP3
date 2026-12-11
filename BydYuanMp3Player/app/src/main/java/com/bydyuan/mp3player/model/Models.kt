package com.bydyuan.mp3player.model

import android.net.Uri

enum class PlaybackMode(val label: String) {
    LIST_LOOP("列表循环"),
    SINGLE_LOOP("单曲循环"),
    SHUFFLE("随机播放");

    fun next(): PlaybackMode = when (this) {
        LIST_LOOP -> SINGLE_LOOP
        SINGLE_LOOP -> SHUFFLE
        SHUFFLE -> LIST_LOOP
    }
}

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val contentUri: Uri,
    val filePath: String?,
    val lrcOnDisk: Boolean = false
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class PlaybackCheckpoint(
    val trackUri: String?,
    val trackTitle: String?,
    val positionMs: Long,
    val mode: PlaybackMode,
    val wasPlaying: Boolean,
    val savedAtEpochMs: Long
)
