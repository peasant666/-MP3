package com.bydyuan.mp3player.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bydyuan.mp3player.MainActivity
import com.bydyuan.mp3player.data.PlaybackCheckpointStore

/**
 * 监听比亚迪车机系统关机（熄火）与开机（通电）广播：
 * - 关机前确保断点状态标记完整
 * - 开机后若上次熄火前正在听歌，可自动拉起播放器并从断点继续播放
 */
class CarIgnitionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_SHUTDOWN,
            "android.intent.action.QUICKBOOT_POWEROFF" -> {
                // PlaybackService 与 MainActivity 已实时同步落盘，此处兜底保留状态
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                val store = PlaybackCheckpointStore(context)
                val checkpoint = store.load()
                if (checkpoint != null && checkpoint.wasPlaying && !checkpoint.trackUri.isNullOrBlank()) {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(MainActivity.EXTRA_AUTO_RESUME, true)
                    }
                    runCatching { context.startActivity(launchIntent) }
                }
            }
        }
    }
}
