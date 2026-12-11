package com.bydyuan.mp3player.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.bydyuan.mp3player.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 扫描比亚迪车机本机存储及挂载 U 盘中的本地音频文件（MP3 / FLAC / WAV / M4A）。
 */
object MediaStoreScanner {

    suspend fun scanLocalAudio(context: Context, lyricsManager: LyricsManager): List<AudioTrack> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<AudioTrack>()
            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 15000"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "未知曲目" }
                    val artist = cursor.getString(artistCol).orEmpty()
                        .let { if (it == "<unknown>" || it.isBlank()) "本地音频" else it }
                    val duration = cursor.getLong(durationCol)
                    val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val contentUri = ContentUris.withAppendedId(collection, id)

                    val track = AudioTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        durationMs = duration,
                        contentUri = contentUri,
                        filePath = filePath
                    )
                    result.add(track.copy(lrcOnDisk = lyricsManager.existsOnDisk(track)))
                }
            }
            result
        }
}
