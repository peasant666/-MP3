package com.bydyuan.mp3player

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.bydyuan.mp3player.ui.PlayerScreen
import com.bydyuan.mp3player.ui.PlayerViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.scanTracks(autoResume = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestAudioPermissions()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            PlayerScreen(
                state = uiState,
                onTogglePlay = viewModel::togglePlayPause,
                onPrev = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onSeek = viewModel::seekTo,
                onVolumeChange = viewModel::setVolume,
                onToggleMute = viewModel::toggleMute,
                onCycleMode = viewModel::cyclePlaybackMode,
                onSelectTrack = viewModel::selectTrack,
                onDownloadLrc = viewModel::downloadCurrentLyricsIfMissing,
                onBatchDownloadLrc = viewModel::batchDownloadMissingLyrics,
                onToggleOrientation = ::toggleScreenOrientation,
                onDismissStatus = viewModel::clearStatusMessage
            )
        }
    }

    private fun requestAudioPermissions() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
        permissionLauncher.launch(perms)
    }

    private fun toggleScreenOrientation() {
        val isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        requestedOrientation = if (isLand) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveCheckpointNow(immediate = true)
    }

    override fun onStop() {
        super.onStop()
        viewModel.saveCheckpointNow(immediate = true)
    }

    companion object {
        const val EXTRA_AUTO_RESUME = "extra_auto_resume"
    }
}
