package com.bydyuan.mp3player.ui

import android.content.res.Configuration
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydyuan.mp3player.model.PlaybackMode
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

// 1:1 还原原型深空座舱配色
private val BgTop = Color(0xFF0E172A)
private val BgMid = Color(0xFF090E1A)
private val BgBottom = Color(0xFF0D1526)
private val StatusBarBg = Color(0xCC020617)
private val SurfacePill = Color(0xFF0B1222)
private val BtnDarkBg = Color(0xCC1E293B)
private val BorderSlate = Color(0x55475569)
private val BydCyan = Color(0xFF00D2FF)
private val BydBlue = Color(0xFF2563EB)
private val BydIndigo = Color(0xFF1E1B4B)
private val DiskGreen = Color(0xFF10B981)
private val DiskGreenBg = Color(0x2610B981)
private val DiskGreenBorder = Color(0x6634D399)
private val TextMuted = Color(0xFF94A3B8)
private val TextDim = Color(0xFF64748B)

@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onCycleMode: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onDownloadLrc: () -> Unit,
    onBatchDownloadLrc: () -> Unit,
    onToggleOrientation: () -> Unit,
    onDismissStatus: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedTab by remember { mutableIntStateOf(0) } // 竖屏: 0播放器/1同步歌词/2歌单; 横屏右侧: 0同步歌词/1本地歌单

    var currentTimeText by remember { mutableStateOf(currentClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = currentClock()
            delay(15_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(BgTop, BgMid, BgBottom)))
            .systemBarsPadding()
    ) {
        // 顶部 BYD DiLink 状态栏（1:1 复刻原型）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(StatusBarBg)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BydCyan)
                )
                Text(
                    text = "BYD DiLink",
                    color = BydCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E293B))
                        .clickable { onToggleOrientation() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isLandscape) "横屏 · 平板模式" else "竖屏 · 手机模式",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = "旋转屏幕",
                    tint = BydCyan,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onToggleOrientation() }
                )
                Text(
                    text = currentTimeText,
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = Color(0xFF1E293B), thickness = 1.dp)

        // 状态提示条
        state.statusMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F2942))
                    .border(1.dp, BydCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .clickable { onDismissStatus() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = BydCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = msg, color = Color(0xFFE2E8F0), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (isLandscape) {
            // 横屏双栏平板布局
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                ) {
                    PlayerMainPanel(
                        state = state,
                        isLandscape = true,
                        onTogglePlay = onTogglePlay,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSeek = onSeek,
                        onVolumeChange = onVolumeChange,
                        onToggleMute = onToggleMute,
                        onCycleMode = onCycleMode,
                        onDownloadLrc = onDownloadLrc
                    )
                }
                VerticalDivider(color = Color(0xFF1E293B), thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .background(Color(0x66020617))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TopPillTab(
                                text = "同步歌词",
                                selected = selectedTab != 1,
                                onClick = { selectedTab = 0 }
                            )
                            TopPillTab(
                                text = "本地歌单 (${state.tracks.size})",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 }
                            )
                        }
                        Text(
                            text = "仅补缺失词",
                            color = BydCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BydCyan.copy(alpha = 0.14f))
                                .clickable { onBatchDownloadLrc() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (selectedTab == 1) {
                        PlaylistPanel(state, onSelectTrack)
                    } else {
                        LyricsPanel(state, onSeek, onDownloadLrc)
                    }
                }
            }
        } else {
            // 竖屏手机模式：顶部深色分段标签条（1:1 复刻原型）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfacePill)
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("播放器", "同步歌词", "歌单 (${state.tracks.size})").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) BydCyan.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) BydCyan else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    1 -> Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        LyricsPanel(state, onSeek, onDownloadLrc)
                    }
                    2 -> Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BydCyan.copy(alpha = 0.15f))
                                    .border(1.dp, BydCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable { onBatchDownloadLrc() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("扫描歌单 · 仅补缺失词", color = BydCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        PlaylistPanel(state, onSelectTrack = {
                            onSelectTrack(it)
                            selectedTab = 0
                        })
                    }
                    else -> PlayerMainPanel(
                        state = state,
                        isLandscape = false,
                        onTogglePlay = onTogglePlay,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSeek = onSeek,
                        onVolumeChange = onVolumeChange,
                        onToggleMute = onToggleMute,
                        onCycleMode = onCycleMode,
                        onDownloadLrc = onDownloadLrc
                    )
                }
            }
        }
    }
}

@Composable
private fun TopPillTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) BydCyan.copy(alpha = 0.2f) else Color(0xB31E293B))
            .border(
                1.dp,
                if (selected) BydCyan.copy(alpha = 0.4f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            color = if (selected) BydCyan else TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PlayerMainPanel(
    state: PlayerUiState,
    isLandscape: Boolean,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onCycleMode: () -> Unit,
    onDownloadLrc: () -> Unit
) {
    val track = state.currentTrack
    val onDisk = track?.lrcOnDisk == true
    val activeLyric = remember(state.lyrics, state.positionMs) {
        val idx = state.lyrics.indexOfLast { state.positionMs >= it.timeMs }
        if (idx >= 0) state.lyrics[idx].text
        else if (track == null) "请将 MP3 放入本机或 U 盘"
        else if (onDisk) "磁盘歌词已就绪"
        else "暂无歌词 · 点击「一键下歌词」"
    }

    // 旋转黑胶角度动画
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinylSpin"
    )
    val vizPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vizPhase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = if (isLandscape) 14.dp else 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 顶部曲目标签、歌名、歌手 + 右侧「磁盘已有词 / 一键下歌词」按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BydCyan.copy(alpha = 0.15f))
                            .border(1.dp, BydCyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("MP3 · 本地", color = BydCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (track != null) "本机 / U盘存储" else "等待扫描",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = track?.title ?: "未检测到本地 MP3",
                    color = Color.White,
                    fontSize = if (isLandscape) 22.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track?.artist ?: "请授予存储权限或插入音乐U盘",
                    color = TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            // 磁盘已有词（绿色） / 一键下歌词（青色）按钮
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (onDisk) DiskGreenBg else BydCyan.copy(alpha = 0.15f))
                    .border(
                        1.dp,
                        if (onDisk) DiskGreenBorder else BydCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = !state.isDownloadingLyrics && track != null) { onDownloadLrc() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (onDisk) Icons.Default.Storage else Icons.Default.Download,
                    contentDescription = null,
                    tint = if (onDisk) DiskGreen else BydCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (state.isDownloadingLyrics) "匹配中" else if (onDisk) "磁盘已有词" else "一键下歌词",
                    color = if (onDisk) Color(0xFF6EE7B7) else Color(0xFF67E8F9),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 中央旋转黑胶唱片 + 青色光晕 + 28柱动态频谱 + 单行同步歌词预览
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val discSize = if (isLandscape) 160.dp else 188.dp
            Box(
                modifier = Modifier.size(discSize + 36.dp),
                contentAlignment = Alignment.Center
            ) {
                // 青色背景柔光晕
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(BydCyan.copy(alpha = 0.32f), Color.Transparent),
                            radius = size.minDimension / 2f
                        )
                    )
                }

                // 外圈黑胶边框
                Box(
                    modifier = Modifier
                        .size(discSize)
                        .rotate(if (state.isPlaying) spinAngle else 0f)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF020617), Color(0xFF1E293B))))
                        .border(2.dp, Color(0xFF334155), CircleShape)
                        .padding(11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // 内圈青蓝渐变唱片面
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BydCyan, BydBlue, BydIndigo))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(44.dp)
                        )
                        // 唱片中心黑孔
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF020617))
                                .border(2.dp, Color(0xFF475569), CircleShape)
                        )
                    }
                }
            }

            // 28 柱青蓝动态频谱
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(28.dp)
            ) {
                val barCount = 28
                val gap = 5.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val wave = if (state.isPlaying) {
                        val env = sin(i.toFloat() / barCount * Math.PI).toFloat()
                        0.2f + 0.8f * abs(sin(vizPhase + i * 0.48f)) * (0.4f + 0.6f * env)
                    } else {
                        0.16f
                    }
                    val bh = (size.height * wave).coerceAtLeast(4.dp.toPx())
                    val x = i * (barW + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(BydCyan, BydBlue)),
                        topLeft = Offset(x, size.height - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 当前句同步歌词预览
            Text(
                text = activeLyric,
                color = BydCyan.copy(alpha = 0.95f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )
        }

        // 底部进度条 + 5 个车载大按键 + 音量条
        Column(modifier = Modifier.fillMaxWidth()) {
            val dur = state.durationMs.coerceAtLeast(1L)
            Slider(
                value = (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac -> onSeek((frac * dur).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = BydCyan,
                    inactiveTrackColor = Color(0x4094A3B8)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatTime(state.positionMs), color = TextMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Text("熄火断点实时记忆", color = TextDim, fontSize = 11.sp)
                Text(formatTime(state.durationMs), color = TextMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }

            Spacer(Modifier.height(12.dp))

            // 5 个车载防误触大按钮（完全对应原型底部 5 键）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 播放模式
                CarSquareButton(
                    width = 62.dp,
                    height = 56.dp,
                    onClick = onCycleMode
                ) {
                    val icon = when (state.mode) {
                        PlaybackMode.LIST_LOOP -> Icons.Default.Repeat
                        PlaybackMode.SINGLE_LOOP -> Icons.Default.RepeatOne
                        PlaybackMode.SHUFFLE -> Icons.Default.Shuffle
                    }
                    Icon(icon, contentDescription = state.mode.label, tint = BydCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(state.mode.label, color = Color(0xFFE2E8F0), fontSize = 10.sp)
                }

                // 2. 上一首
                CarSquareButton(width = 56.dp, height = 56.dp, onClick = onPrev) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(28.dp))
                }

                // 3. 超大青蓝渐变播放/暂停键
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BydCyan, BydBlue)))
                        .clickable { onTogglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "播放或暂停",
                        tint = Color(0xFF090D16),
                        modifier = Modifier.size(36.dp)
                    )
                }

                // 4. 下一首
                CarSquareButton(width = 56.dp, height = 56.dp, onClick = onNext) {
                    Icon(Icons.Default.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(28.dp))
                }

                // 5. 静音 / 音量百分比
                CarSquareButton(
                    width = 62.dp,
                    height = 56.dp,
                    onClick = onToggleMute
                ) {
                    val volIcon = if (state.isMuted || state.volume == 0f) Icons.Default.VolumeOff else Icons.Default.VolumeUp
                    Icon(volIcon, contentDescription = "静音", tint = Color(0xFFE2E8F0), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (state.isMuted) "静音" else "${(state.volume * 100).toInt()}%",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 底部独立音量滑块
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.VolumeDown, contentDescription = null, tint = TextDim, modifier = Modifier.size(18.dp))
                Slider(
                    value = if (state.isMuted) 0f else state.volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = BydCyan,
                        inactiveTrackColor = Color(0x4094A3B8)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CarSquareButton(
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(16.dp))
            .background(BtnDarkBg)
            .border(1.dp, BorderSlate, RoundedCornerShape(16.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content
    )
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
            Icon(Icons.Default.Description, contentDescription = null, tint = BydCyan, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text("当前本地 MP3 暂无同步歌词", color = Color(0xFFE2E8F0), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("点击下方按钮一键匹配并保存到磁盘 (.lrc)", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onDownloadLrc,
                colors = ButtonDefaults.buttonColors(containerColor = BydCyan),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("一键匹配并下载歌词", color = Color(0xFF090D16), fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val activeIdx = state.lyrics.indexOfLast { state.positionMs >= it.timeMs }.coerceAtLeast(0)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 28.dp)
    ) {
        itemsIndexed(state.lyrics) { index, line ->
            val isActive = index == activeIdx
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isActive) BydCyan.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { onSeek(line.timeMs) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = line.text,
                    color = if (isActive) BydCyan else TextMuted,
                    fontSize = if (isActive) 17.sp else 14.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PlaylistPanel(
    state: PlayerUiState,
    onSelectTrack: (Int) -> Unit
) {
    if (state.tracks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("暂未扫描到本机 MP3 文件", color = TextMuted, fontSize = 13.sp)
        }
        return
    }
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
                    .background(if (isCurrent) BydCyan.copy(alpha = 0.16f) else Color(0xB30F172A))
                    .border(
                        1.dp,
                        if (isCurrent) BydCyan.copy(alpha = 0.45f) else Color(0xFF1E293B),
                        RoundedCornerShape(12.dp)
                    )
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
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (track.lrcOnDisk) DiskGreenBg else Color(0x22F59E0B))
                        .border(
                            1.dp,
                            if (track.lrcOnDisk) DiskGreenBorder else Color(0x55F59E0B),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (track.lrcOnDisk) "磁盘有词" else "缺歌词",
                        color = if (track.lrcOnDisk) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(sec / 60, sec % 60)
}

private fun currentClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
