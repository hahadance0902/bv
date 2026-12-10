package dev.aaa1115910.bv.player.tv.controller

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.aaa1115910.biliapi.entity.video.Subtitle
import dev.aaa1115910.bv.player.entity.DanmakuType
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerClockData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerConfigData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerSeekData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerSeekThumbData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerStateData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerVideoInfoData
import dev.aaa1115910.bv.player.entity.VideoPlayerClockData
import dev.aaa1115910.bv.player.entity.VideoPlayerConfigData
import dev.aaa1115910.bv.player.entity.VideoPlayerSeekData
import dev.aaa1115910.bv.player.entity.VideoPlayerSeekThumbData
import dev.aaa1115910.bv.player.entity.VideoPlayerStateData
import dev.aaa1115910.bv.player.entity.VideoPlayerVideoInfoData
import dev.aaa1115910.bv.player.seekbar.SeekMoveState
import dev.aaa1115910.bv.player.tv.VideoSeekBar
import dev.aaa1115910.bv.util.formatHourMinSec
import dev.aaa1115910.bv.util.toast
import kotlinx.coroutines.delay

@Composable
fun ControllerVideoInfo(
    modifier: Modifier = Modifier,
    show: Boolean,
    onHideInfo: () -> Unit,
    onPlay: () -> Unit = {},
    onPause: () -> Unit = {},
    onPlaySpeedChange: (Float) -> Unit = {},
    onOpenResolutionMenu: () -> Unit = {},
    onToggleSubscribeChannel: () -> Unit = {},
    onTogglePlaylist: () -> Unit = {},
    onSubtitleChange: (Subtitle) -> Unit = {},
    onDanmakuSwitchChange: (List<DanmakuType>) -> Unit = {},
    onShare: () -> Unit = {}
) {
    val videoPlayerClockData = LocalVideoPlayerClockData.current
    val videoPlayerSeekData = LocalVideoPlayerSeekData.current
    val videoPlayerSeekThumbData = LocalVideoPlayerSeekThumbData.current
    val videoPlayerVideoInfoData = LocalVideoPlayerVideoInfoData.current
    val videoPlayerStateData = LocalVideoPlayerStateData.current
    val videoPlayerConfigData = LocalVideoPlayerConfigData.current

    var interactionTick by remember { mutableIntStateOf(0) }
    val autoHideSeconds = videoPlayerConfigData.videoInfoAutoHideSeconds
    val firstButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(show, interactionTick, autoHideSeconds) {
        if (show && autoHideSeconds > 0) {
            delay(autoHideSeconds * 1000L)
            onHideInfo()
        }
    }

    LaunchedEffect(show) {
        if (show) {
            delay(50)
            runCatching { firstButtonFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        AnimatedVisibility(
            modifier = Modifier.align(Alignment.TopCenter),
            visible = show,
            enter = expandVertically(),
            exit = shrinkVertically(),
            label = "ControllerTopVideoInfo"
        ) {
            ControllerVideoInfoTop(
                modifier = Modifier.align(Alignment.TopCenter),
                title = videoPlayerVideoInfoData.title,
                clock = Triple(
                    videoPlayerClockData.hour,
                    videoPlayerClockData.minute,
                    videoPlayerClockData.second
                )
            )
        }
        AnimatedVisibility(
            modifier = Modifier.align(Alignment.BottomCenter),
            visible = show,
            enter = expandVertically(),
            exit = shrinkVertically(),
            label = "ControllerBottomVideoInfo"
        ) {
            ControllerVideoInfoBottom(
                seekData = videoPlayerSeekData,
                stateData = videoPlayerStateData,
                configData = videoPlayerConfigData,
                idleIcon = videoPlayerSeekThumbData.idleIcon,
                movingIcon = videoPlayerSeekThumbData.movingIcon,
                firstButtonFocusRequester = firstButtonFocusRequester,
                onInteraction = { interactionTick++ },
                onPlay = onPlay,
                onPause = onPause,
                onPlaySpeedChange = onPlaySpeedChange,
                onOpenResolutionMenu = onOpenResolutionMenu,
                onToggleSubscribeChannel = onToggleSubscribeChannel,
                onTogglePlaylist = onTogglePlaylist,
                onSubtitleChange = onSubtitleChange,
                onDanmakuSwitchChange = onDanmakuSwitchChange,
                onShare = onShare
            )
        }
    }
}

@Composable
fun ControllerVideoInfoTop(
    modifier: Modifier = Modifier,
    title: String,
    clock: Triple<Int, Int, Int>
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(
                MaterialTheme.shapes.large
                    .copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp))
            )
            .background(Color.Black.copy(0.5f))
            .padding(horizontal = 32.dp, vertical = 16.dp),
    ) {
        Box {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 100.dp),
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Clock(
                modifier = Modifier.align(Alignment.CenterEnd),
                hour = clock.first,
                minute = clock.second,
                second = clock.third
            )
        }
    }
}

@Composable
fun ControllerVideoInfoBottom(
    modifier: Modifier = Modifier,
    seekData: VideoPlayerSeekData,
    stateData: VideoPlayerStateData,
    configData: VideoPlayerConfigData = VideoPlayerConfigData(),
    idleIcon: String,
    movingIcon: String,
    firstButtonFocusRequester: FocusRequester = remember { FocusRequester() },
    onInteraction: () -> Unit = {},
    onPlay: () -> Unit = {},
    onPause: () -> Unit = {},
    onPlaySpeedChange: (Float) -> Unit = {},
    onOpenResolutionMenu: () -> Unit = {},
    onToggleSubscribeChannel: () -> Unit = {},
    onTogglePlaylist: () -> Unit = {},
    onSubtitleChange: (Subtitle) -> Unit = {},
    onDanmakuSwitchChange: (List<DanmakuType>) -> Unit = {},
    onShare: () -> Unit = {}
) {
    val context = LocalContext.current
    var waving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit, stateData.isPlaying) { waving = stateData.isPlaying }

    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val isSubtitleEnabled = configData.currentSubtitleId > 0L
    val isDanmakuEnabled = configData.currentDanmakuEnabledList.isNotEmpty()

    Column(
        modifier = modifier
            .clip(
                MaterialTheme.shapes.large
                    .copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))
            )
            .background(Color.Black.copy(0.5f))
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 24.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    InfoActionButton(
                        modifier = Modifier.focusRequester(firstButtonFocusRequester),
                        text = if (stateData.isPlaying) "暫停" else "播放",
                        isActive = !stateData.isPlaying,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            if (stateData.isPlaying) onPause() else onPlay()
                        }
                    )
                }
                item {
                    val speedText = if (configData.currentVideoSpeed == 1.0f) "1.0x" else "${configData.currentVideoSpeed}x"
                    InfoActionButton(
                        text = "倍速 $speedText",
                        isActive = configData.currentVideoSpeed != 1.0f,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            val idx = speedOptions.indexOfFirst { it == configData.currentVideoSpeed }
                            val next = speedOptions[(idx + 1) % speedOptions.size]
                            onPlaySpeedChange(next)
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = configData.currentResolution.getShortDisplayName(context),
                        isActive = false,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            onOpenResolutionMenu()
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = if (configData.isChannelSubscribed) "已訂閱頻道" else "訂閱頻道",
                        isActive = configData.isChannelSubscribed,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            onToggleSubscribeChannel()
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = if (configData.isInPlaylist) "已加播放清單" else "加入播放清單",
                        isActive = configData.isInPlaylist,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            onTogglePlaylist()
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = if (isSubtitleEnabled) "字幕：開" else "字幕：關",
                        isActive = isSubtitleEnabled,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            if (isSubtitleEnabled) {
                                val offTrack = configData.availableSubtitleTracks.firstOrNull { it.id == -1L || it.id == 0L }
                                if (offTrack != null) {
                                    onSubtitleChange(offTrack)
                                }
                            } else {
                                val firstTrack = configData.availableSubtitleTracks.firstOrNull { it.id > 0L }
                                if (firstTrack != null) {
                                    onSubtitleChange(firstTrack)
                                } else {
                                    "此影片沒有字幕".toast(context)
                                }
                            }
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = if (isDanmakuEnabled) "彈幕：開" else "彈幕：關",
                        isActive = isDanmakuEnabled,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            if (isDanmakuEnabled) {
                                onDanmakuSwitchChange(emptyList())
                            } else {
                                onDanmakuSwitchChange(DanmakuType.entries)
                            }
                        }
                    )
                }
                item {
                    InfoActionButton(
                        text = "分享",
                        isActive = false,
                        onFocus = onInteraction,
                        onClick = {
                            onInteraction()
                            onShare()
                        }
                    )
                }
            }
            Text(
                modifier = Modifier
                    .padding(start = 12.dp, end = 40.dp)
                    .focusable(false),
                text = "${seekData.position.formatHourMinSec()} / ${seekData.duration.formatHourMinSec()}",
                color = Color.White
            )
        }
        VideoSeekBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            duration = seekData.duration,
            position = seekData.position,
            bufferedPercentage = seekData.bufferedPercentage,
            moveState = SeekMoveState.Idle,
            idleIcon = idleIcon,
            movingIcon = movingIcon,
            playing = waving
        )
    }
}

@Composable
private fun InfoActionButton(
    modifier: Modifier = Modifier,
    text: String,
    isActive: Boolean,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.onFocusChanged {
            if (it.hasFocus) onFocus()
        },
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isActive) Color(0xFF00A1D6).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.2f),
            contentColor = Color.White,
            focusedContainerColor = MaterialTheme.colorScheme.inverseSurface,
            focusedContentColor = MaterialTheme.colorScheme.inverseOnSurface
        )
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun Clock(
    modifier: Modifier = Modifier,
    hour: Int,
    minute: Int,
    second: Int
) {
    Text(
        modifier = modifier,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontSize = 32.sp)) {
                append("$hour".padStart(2, '0'))
                append(":")
                append("$minute".padStart(2, '0'))
            }
            withStyle(SpanStyle(fontSize = 18.sp)) {
                append(":")
                append("$second".padStart(2, '0'))
            }
        }
    )
}

@Preview
@Composable
private fun ClockPreview() {
    val clock = Triple(12, 30, 30)
    MaterialTheme {
        Clock(
            hour = clock.first,
            minute = clock.second,
            second = clock.third
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ControllerVideoInfoPreview() {
    var show by remember { mutableStateOf(true) }

    CompositionLocalProvider(
        LocalVideoPlayerSeekData provides VideoPlayerSeekData(
            duration = 100,
            position = 33,
            bufferedPercentage = 66
        ),
        LocalVideoPlayerVideoInfoData provides VideoPlayerVideoInfoData(
            title = "【A320】民航史上最佳逆袭！A320的前世今生！民航史上最佳逆袭！A320的前世今生！",
            partTitle = "2023车队车手介绍分析预测"
        ),
        LocalVideoPlayerClockData provides VideoPlayerClockData(
            hour = 12,
            minute = 30,
            second = 30
        ),
        LocalVideoPlayerSeekThumbData provides VideoPlayerSeekThumbData(
            idleIcon = "",
            movingIcon = ""
        )
    ) {
        MaterialTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = { show = !show }) {
                    Text(text = "Switch")
                }
            }
            ControllerVideoInfo(
                modifier = Modifier.fillMaxSize(),
                show = show,
                onHideInfo = {},
            )
        }
    }
}