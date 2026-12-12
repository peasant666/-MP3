package com.bydyuan.mp3player.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bydyuan.mp3player.MainActivity
import com.bydyuan.mp3player.data.PlaybackCheckpointStore

class CarIgnitionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_SHUTDOWN,
            "android.intent.action.QUICKBOOT_POWEROFF" -> Unit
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
