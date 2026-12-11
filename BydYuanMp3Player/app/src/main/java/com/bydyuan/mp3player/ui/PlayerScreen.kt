package com.bydyuan.mp3player.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydyuan.mp3player.model.PlaybackMode

private val BgDark = Color(0xFF0A0F1C)
private val CardDark = Color(0xFF131B2E)
private val BydCyan = Color(0xFF00D2FF)
private val BydBlue = Color(0xFF2563EB)
private val DiskGreen = Color(0xFF10B981)

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleMode: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onDownloadLrc: () -> Unit,
    onBatchDownloadLrc: () -> Unit,
    onToggleOrientation: () -> Unit,
    onDismissStatus: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedTab by remember { mutableIntStateOf(0) } // 横屏: 0歌词/1歌单；竖屏: 0播放器/1歌词/2歌单

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(14.dp)
    ) {
        // 顶部 DiLink 车机状态与旋转按钮栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "BYD 元EV 535 · 车载MP3",
                    color = BydCyan,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isLandscape) "横屏·平板模式" else "竖屏·手机模式",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
            OutlinedButton(
                onClick = onToggleOrientation,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "旋转屏幕", tint = BydCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isLandscape) "转竖屏" else "转横屏", color = Color.White, fontSize = 12.sp)
            }
        }

        // 状态提示条（断点恢复 / 磁盘已有词跳过提示）
        state.statusMessage?.let { msg ->
            Surface(
                color = Color(0xFF172554),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clickable { onDismissStatus() }
            ) {
                Text(
                    text = msg,
                    color = BydCyan,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (isLandscape) {
            // 横屏平板双栏布局
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(modifier = Modifier.weight(1.05f).fillMaxHeight()) {
                    PlayerControlCard(
                        state = state,
                        onTogglePlay = onTogglePlay,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSeek = onSeek,
                        onCycleMode = onCycleMode,
                        onDownloadLrc = onDownloadLrc
                    )
                }
                Column(modifier = Modifier.weight(0.95f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(CardDark).padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = selectedTab != 1, onClick = { selectedTab = 0 }, label = { Text("同步歌词") })
                        FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("本地歌单 (${state.tracks.size})") })
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onBatchDownloadLrc) {
                            Text("仅补缺失词", color = BydCyan, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (selectedTab == 1) {
                        PlaylistPanel(state, onSelectTrack)
                    } else {
                        LyricsPanel(state, onSeek, onDownloadLrc)
                    }
                }
            }
        } else {
            // 竖屏手机单栏布局
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("播放器", "同步歌词", "歌单 (${state.tracks.size})").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    1 -> Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(CardDark).padding(12.dp)) {
                        LyricsPanel(state, onSeek, onDownloadLrc)
                    }
                    2 -> Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(CardDark).padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onBatchDownloadLrc) {
                                Text("扫描歌单 · 仅补缺失词", color = BydCyan, fontSize = 12.sp)
                            }
                        }
                        PlaylistPanel(state, onSelectTrack = {
                            onSelectTrack(it)
                            selectedTab = 0
                        })
                    }
                    else -> PlayerControlCard(
                        state = state,
                        onTogglePlay = onTogglePlay,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSeek = onSeek,
                        onCycleMode = onCycleMode,
                        onDownloadLrc = onDownloadLrc
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerControlCard(
    state: PlayerUiState,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleMode: () -> Unit,
    onDownloadLrc: () -> Unit
) {
    val track = state.currentTrack
    val onDisk = track?.lrcOnDisk == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(CardDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 歌名与一键下歌词按钮（带磁盘已有状态）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "未检测到本地 MP3",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track?.artist ?: "请将 MP3 放入本机或 U 盘",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onDownloadLrc,
                enabled = !state.isDownloadingLyrics && track != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (onDisk) Color(0xFF064E3B) else Color(0xFF0C4A6E)
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (onDisk) Icons.Default.CheckCircle else Icons.Default.Download,
                    contentDescription = null,
                    tint = if (onDisk) DiskGreen else BydCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (state.isDownloadingLyrics) "匹配中..." else if (onDisk) "磁盘已有词" else "一键下歌词",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }

        // 中央大唱片视觉
        Box(
            modifier = Modifier
                .size(150.dp)
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(BydCyan, BydBlue))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
        }

        // 进度条与车载大按钮
        Column {
            val dur = state.durationMs.coerceAtLeast(1L)
            Slider(
                value = (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac -> onSeek((frac * dur).toLong()) },
                colors = SliderDefaults.colors(thumbColor = BydCyan, activeTrackColor = BydCyan)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(state.positionMs), color = Color(0xFF94A3B8), fontSize = 12.sp)
                Text("熄火断点实时记忆", color = Color(0xFF64748B), fontSize = 11.sp)
                Text(formatTime(state.durationMs), color = Color(0xFF94A3B8), fontSize = 12.sp)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 播放模式按钮（列表循环 / 单曲循环 / 随机）
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onCycleMode, modifier = Modifier.size(48.dp)) {
                        val icon = when (state.mode) {
                            PlaybackMode.LIST_LOOP -> Icons.Default.Repeat
                            PlaybackMode.SINGLE_LOOP -> Icons.Default.RepeatOne
                            PlaybackMode.SHUFFLE -> Icons.Default.Shuffle
                        }
                        Icon(icon, contentDescription = state.mode.label, tint = BydCyan, modifier = Modifier.size(26.dp))
                    }
                    Text(state.mode.label, color = Color(0xFFCBD5E1), fontSize = 10.sp)
                }

                IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(34.dp))
                }

                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(68.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = BydCyan)
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = Color(0xFF090D16),
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    state: PlayerUiState,
    onSeek: (Long) -> Unit,
    onDownloadLrc: () -> Unit
) {
    if (state.lyrics.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("当前磁盘暂无同步歌词", color = Color(0xFF94A3B8), fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onDownloadLrc, colors = ButtonDefaults.buttonColors(containerColor = BydBlue)) {
                Text("一键匹配并保存到磁盘 (.lrc)", color = Color.White)
            }
        }
        return
    }

    val activeIdx = state.lyrics.indexOfLast { state.positionMs >= it.timeMs }.coerceAtLeast(0)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 24.dp)
    ) {
        itemsIndexed(state.lyrics) { index, line ->
            val isActive = index == activeIdx
            Text(
                text = line.text,
                color = if (isActive) BydCyan else Color(0xFF94A3B8),
                fontSize = if (isActive) 18.sp else 14.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(line.timeMs) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun PlaylistPanel(
    state: PlayerUiState,
    onSelectTrack: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(state.tracks) { index, track ->
            val isCurrent = track.id == state.currentTrack?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) Color(0xFF164E63) else Color(0xFF0F172A))
                    .clickable { onSelectTrack(index) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = if (isCurrent) BydCyan else Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${formatTime(track.durationMs)}",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = if (track.lrcOnDisk) "磁盘有词" else "缺歌词",
                    color = if (track.lrcOnDisk) DiskGreen else Color(0xFFFBBF24),
                    fontSize = 11.sp
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(sec / 60, sec % 60)
}
