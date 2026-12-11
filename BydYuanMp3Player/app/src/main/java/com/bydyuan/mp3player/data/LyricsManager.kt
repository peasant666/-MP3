package com.bydyuan.mp3player.data

import android.content.Context
import android.os.Environment
import com.bydyuan.mp3player.model.AudioTrack
import com.bydyuan.mp3player.model.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class LyricsDownloadResult {
    data class SkippedAlreadyOnDisk(val file: File, val lines: List<LyricLine>) : LyricsDownloadResult()
    data class DownloadedAndSaved(val file: File, val lines: List<LyricLine>) : LyricsDownloadResult()
    data class NotFound(val reason: String) : LyricsDownloadResult()
}

/**
 * 歌词管理器：
 * 1. 优先检查磁盘是否已有同名 .lrc（歌曲同目录 + 应用专用歌词目录 + 公共 /Music/Lyrics）。
 * 2. 若磁盘内已存在，严格跳过网络下载，直接读取本地文件。
 * 3. 仅当磁盘缺失时，调用开源免费的 LRCLIB 接口一键下载并写入磁盘。
 */
class LyricsManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun sanitizedFileName(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "unknown" }

    private fun appLyricsDir(): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "Lyrics").apply { mkdirs() }

    private fun candidateDiskFiles(track: AudioTrack): List<File> {
        val list = mutableListOf<File>()
        val safeTitle = sanitizedFileName(track.title)

        // 1) 与 MP3 文件同目录下的同名 .lrc（例如 U 盘或 /Music 下自带的 .lrc）
        track.filePath?.let { path ->
            val mp3File = File(path)
            val parent = mp3File.parentFile
            if (parent != null) {
                list.add(File(parent, "${mp3File.nameWithoutExtension}.lrc"))
                list.add(File(parent, "$safeTitle.lrc"))
            }
        }
        // 2) 应用专属持久化歌词目录
        list.add(File(appLyricsDir(), "$safeTitle.lrc"))
        // 3) 公共 Music/Lyrics 目录
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            "Lyrics"
        )
        list.add(File(publicDir, "$safeTitle.lrc"))
        return list.distinctBy { it.absolutePath }
    }

    fun findExistingLrcFile(track: AudioTrack): File? =
        candidateDiskFiles(track).firstOrNull { it.exists() && it.isFile && it.length() > 0L }

    fun existsOnDisk(track: AudioTrack): Boolean = findExistingLrcFile(track) != null

    suspend fun loadLocalLyricsIfPresent(track: AudioTrack): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val existing = findExistingLrcFile(track) ?: return@withContext emptyList()
            parseLrc(existing.readText(Charsets.UTF_8))
        }

    /**
     * 一键下载歌词（内置磁盘去重：磁盘已有则直接跳过，不发网络请求、不重复写入）
     */
    suspend fun downloadIfMissing(track: AudioTrack): LyricsDownloadResult =
        withContext(Dispatchers.IO) {
            val existing = findExistingLrcFile(track)
            if (existing != null) {
                val lines = parseLrc(existing.readText(Charsets.UTF_8))
                return@withContext LyricsDownloadResult.SkippedAlreadyOnDisk(existing, lines)
            }

            try {
                val query = URLEncoder.encode("${track.title} ${track.artist}".trim(), "UTF-8")
                val url = "https://lrclib.net/api/search?q=$query"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "BydYuanEv535Mp3Player/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext LyricsDownloadResult.NotFound("歌词服务响应异常 (${response.code})")
                    }
                    val body = response.body?.string().orEmpty()
                    val arr = JSONArray(body)
                    var bestLrc: String? = null
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val synced = obj.optString("syncedLyrics", "")
                        if (synced.isNotBlank()) {
                            bestLrc = synced
                            break
                        }
                    }
                    if (bestLrc.isNullOrBlank()) {
                        return@withContext LyricsDownloadResult.NotFound("未匹配到带时间轴的同步歌词")
                    }

                    val targetFile = File(appLyricsDir(), "${sanitizedFileName(track.title)}.lrc")
                    targetFile.writeText(bestLrc, Charsets.UTF_8)
                    val parsed = parseLrc(bestLrc)
                    LyricsDownloadResult.DownloadedAndSaved(targetFile, parsed)
                }
            } catch (e: Exception) {
                LyricsDownloadResult.NotFound("网络异常或未联网：${e.localizedMessage ?: "请检查车机网络"}")
            }
        }

    fun parseLrc(rawText: String): List<LyricLine> {
        val pattern = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\](.*)")
        val result = mutableListOf<LyricLine>()
        rawText.lineSequence().forEach { line ->
            val match = pattern.find(line) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val msStr = match.groupValues[3]
            val ms = if (msStr.isNotEmpty()) msStr.padEnd(3, '0').take(3).toLongOrNull() ?: 0L else 0L
            val content = match.groupValues[4].trim()
            if (content.isNotEmpty()) {
                result.add(LyricLine(timeMs = min * 60_000L + sec * 1000L + ms, text = content))
            }
        }
        return result.sortedBy { it.timeMs }
    }
}
