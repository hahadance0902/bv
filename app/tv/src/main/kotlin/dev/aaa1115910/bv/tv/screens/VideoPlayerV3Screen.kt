package dev.aaa1115910.bv.tv.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.biliapi.util.toBv
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerConfigData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerDanmakuMasksData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerHistoryData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerLoadStateData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerLogsData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerPaymentData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerSeekThumbData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerVideoInfoData
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerVideoShotData
import dev.aaa1115910.bv.player.entity.VideoListItemData
import dev.aaa1115910.bv.player.entity.VideoPlayerConfigData
import dev.aaa1115910.bv.player.entity.VideoPlayerDanmakuMasksData
import dev.aaa1115910.bv.player.entity.VideoPlayerHistoryData
import dev.aaa1115910.bv.player.entity.VideoPlayerLoadStateData
import dev.aaa1115910.bv.player.entity.VideoPlayerLogsData
import dev.aaa1115910.bv.player.entity.VideoPlayerPaymentData
import dev.aaa1115910.bv.player.entity.VideoPlayerSeekThumbData
import dev.aaa1115910.bv.player.entity.VideoPlayerVideoInfoData
import dev.aaa1115910.bv.player.entity.VideoPlayerVideoShotData
import dev.aaa1115910.bv.player.tv.BvPlayer
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import dev.aaa1115910.bv.repository.PlaylistVideoItem
import dev.aaa1115910.bv.tv.component.VideoPlaylistMenuHost
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.swapList
import dev.aaa1115910.bv.util.toast
import dev.aaa1115910.bv.viewmodel.VideoPlayerV3ViewModel
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun VideoPlayerV3Screen(
    modifier: Modifier = Modifier,
    playerViewModel: VideoPlayerV3ViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logger = KotlinLogging.logger { }
    val videoDetailRepository: VideoDetailRepository = koinInject()

    val videoInfoAutoHideSeconds by Prefs.videoInfoAutoHideSecondsFlow.collectAsState(Prefs.videoInfoAutoHideSeconds)
    val shortPressShowVideoInfo by Prefs.shortPressShowVideoInfoFlow.collectAsState(Prefs.shortPressShowVideoInfo)
    val subscriptions by LocalLibraryRepository.subscriptionsFlow.collectAsState()
    val playlists by LocalLibraryRepository.playlistsFlow.collectAsState()

    var authorInfo by remember(playerViewModel.currentAid) {
        mutableStateOf<Triple<Long, String, String>?>(null)
    }
    var videoCover by remember(playerViewModel.currentAid) { mutableStateOf("") }
    var showPlaylistMenu by remember { mutableStateOf(false) }

    LaunchedEffect(playerViewModel.currentAid) {
        val aid = playerViewModel.currentAid
        if (aid > 0L) {
            runCatching {
                val detail = videoDetailRepository.getVideoDetail(
                    aid = aid,
                    preferApiType = Prefs.apiType
                )
                videoCover = detail.cover
                if (detail.author.mid > 0L) {
                    authorInfo = Triple(detail.author.mid, detail.author.name, detail.author.face)
                }
            }
        }
    }

    val isChannelSubscribed = authorInfo?.first?.let { mid ->
        subscriptions.any { it.mid == mid }
    } == true
    val isInPlaylist = playlists.any { group ->
        group.items.any { it.avid == playerViewModel.currentAid }
    }

    CompositionLocalProvider(
        LocalVideoPlayerSeekThumbData provides VideoPlayerSeekThumbData(
            idleIcon = playerViewModel.playerIconIdle,
            movingIcon = playerViewModel.playerIconMoving
        ),
        LocalVideoPlayerVideoInfoData provides VideoPlayerVideoInfoData(
            width = playerViewModel.currentVideoWidth,
            height = playerViewModel.currentVideoHeight,
            codec = playerViewModel.currentVideoCodec.name,
            title = playerViewModel.title,
            partTitle = playerViewModel.partTitle,
        ),
        LocalVideoPlayerLogsData provides VideoPlayerLogsData(
            logs = playerViewModel.logs
        ),
        LocalVideoPlayerHistoryData provides VideoPlayerHistoryData(
            lastPlayed = playerViewModel.lastPlayed,
        ),
        LocalVideoPlayerPaymentData provides VideoPlayerPaymentData(
            needPay = playerViewModel.needPay,
            epid = playerViewModel.epid,
        ),
        LocalVideoPlayerLoadStateData provides VideoPlayerLoadStateData(
            loadState = playerViewModel.loadState,
            errorMessage = playerViewModel.errorMessage,
        ),
        LocalVideoPlayerConfigData provides VideoPlayerConfigData(
            availableResolutions = playerViewModel.availableQuality,
            availableVideoCodec = playerViewModel.availableVideoCodec,
            availableAudio = playerViewModel.availableAudio,
            availableSubtitleTracks = playerViewModel.availableSubtitle,
            availableVideoList = playerViewModel.availableVideoList,
            currentVideoCid = playerViewModel.currentCid,
            currentResolution = playerViewModel.currentQuality,
            currentVideoCodec = playerViewModel.currentVideoCodec,
            currentVideoAspectRatio = playerViewModel.currentVideoAspectRatio,
            currentVideoSpeed = playerViewModel.currentPlaySpeed,
            currentAudio = playerViewModel.currentAudio,
            currentDanmakuEnabled = playerViewModel.currentDanmakuEnabled,
            currentDanmakuEnabledList = playerViewModel.currentDanmakuTypes,
            currentDanmakuScale = playerViewModel.currentDanmakuScale,
            currentDanmakuOpacity = playerViewModel.currentDanmakuOpacity,
            currentDanmakuArea = playerViewModel.currentDanmakuArea,
            currentDanmakuMask = playerViewModel.currentDanmakuMask,
            currentSubtitleId = playerViewModel.currentSubtitleId,
            currentSubtitleData = playerViewModel.currentSubtitleData,
            currentSubtitleFontSize = playerViewModel.currentSubtitleFontSize,
            currentSubtitleBackgroundOpacity = playerViewModel.currentSubtitleBackgroundOpacity,
            currentSubtitleBottomPadding = playerViewModel.currentSubtitleBottomPadding,
            currentPlayMode = playerViewModel.currentPlayMode,
            incognitoMode = Prefs.incognitoMode,
            showTopLeftInfo = playerViewModel.showTopLeftInfo,
            videoInfoAutoHideSeconds = videoInfoAutoHideSeconds,
            shortPressShowVideoInfo = shortPressShowVideoInfo,
            isChannelSubscribed = isChannelSubscribed,
            isInPlaylist = isInPlaylist,
        ),
        LocalVideoPlayerDanmakuMasksData provides VideoPlayerDanmakuMasksData(
            danmakuMasks = playerViewModel.danmakuMasks,
        ),
        LocalVideoPlayerVideoShotData provides VideoPlayerVideoShotData(
            videoShot = playerViewModel.videoShot,
        ),
    ) {
        BvPlayer(
            modifier = modifier.fillMaxSize(),
            videoPlayer = playerViewModel.videoPlayer!!,
            danmakuPlayer = playerViewModel.danmakuPlayer,
            onSendHeartbeat = playerViewModel::uploadHistory,
            onClearBackToHistoryData = { playerViewModel.lastPlayed = 0 },
            onLoadNextVideo = playerViewModel::playNextVideo,
            onExit = { (context as Activity).finish() },
            onPlayerError = { error ->
                val errorText = "${error.message}\n${error.cause?.message}\n${error.stackTraceToString()}"
                val is403 = errorText.contains("403")
                val switched = if (is403) {
                    playerViewModel.tryFallbackBackupCdnOn403(error)
                } else {
                    false
                }
                if (!switched && Prefs.autoSaveCrashLog && (is403 || errorText.contains("567"))) {
                    dev.aaa1115910.bv.util.LogCatcherUtil.savePlayerErrorAsync(
                        error.cause?.message ?: error.message ?: "HTTP 403/567"
                    )
                }
                switched
            },
            onLoadNewVideo = { videoListItem ->
                when (videoListItem) {
                    is VideoListItemData -> {
                        playerViewModel.partTitle = videoListItem.title
                        playerViewModel.loadPlayUrl(
                            avid = videoListItem.aid,
                            cid = videoListItem.cid,
                            epid = videoListItem.epid,
                            seasonId = videoListItem.seasonId,
                            continuePlayNext = true
                        )
                    }
                }
            },
            onResolutionChange = { resolutionCode, afterChange ->
                scope.launch(Dispatchers.Default) {
                    playerViewModel.playQuality(resolutionCode)
                    afterChange()
                    playerViewModel.currentQuality = resolutionCode
                }
            },
            onCodecChange = { videoCodec, afterChange ->
                playerViewModel.currentVideoCodec = videoCodec
                scope.launch(Dispatchers.Default) {
                    playerViewModel.playQuality(
                        playerViewModel.currentQuality,
                        playerViewModel.currentVideoCodec
                    )
                    afterChange()
                }
            },
            onAspectRatioChange = { aspectRatio ->
                playerViewModel.currentVideoAspectRatio = aspectRatio
            },
            onPlaySpeedChange = { speed ->
                Prefs.defaultPlaySpeed = speed
                playerViewModel.currentPlaySpeed = speed
            },
            onAudioChange = { audio, afterChange ->
                playerViewModel.currentAudio = audio
                scope.launch(Dispatchers.Default) {
                    playerViewModel.playQuality(audio = audio)
                    afterChange()
                }
            },
            onDanmakuSwitchChange = { enabledDanmakuTypes ->
                Prefs.defaultDanmakuTypes = enabledDanmakuTypes
                playerViewModel.currentDanmakuTypes.swapList(enabledDanmakuTypes)
            },
            onDanmakuSizeChange = { scale ->
                Prefs.defaultDanmakuScale = scale
                playerViewModel.currentDanmakuScale = scale
            },
            onDanmakuOpacityChange = { opacity ->
                Prefs.defaultDanmakuOpacity = opacity
                playerViewModel.currentDanmakuOpacity = opacity
            },
            onDanmakuAreaChange = { area ->
                Prefs.defaultDanmakuArea = area
                playerViewModel.currentDanmakuArea = area
            },
            onDanmakuMaskChange = { mask ->
                Prefs.defaultDanmakuMask = mask
                playerViewModel.currentDanmakuMask = mask
            },
            onSubtitleChange = { subtitle ->
                playerViewModel.loadSubtitle(subtitle.id)
            },
            onSubtitleSizeChange = { size ->
                Prefs.defaultSubtitleFontSize = size
                playerViewModel.currentSubtitleFontSize = size
            },
            onSubtitleBackgroundOpacityChange = { opacity ->
                Prefs.defaultSubtitleBackgroundOpacity = opacity
                playerViewModel.currentSubtitleBackgroundOpacity = opacity
            },
            onSubtitleBottomPadding = { padding ->
                Prefs.defaultSubtitleBottomPadding = padding
                playerViewModel.currentSubtitleBottomPadding = padding
            },
            onPlayModeChange = { playMode ->
                Prefs.defaultPlayMode = playMode
                playerViewModel.currentPlayMode = playMode
            },
            onShowTopLeftInfoChange = { show ->
                Prefs.showPlayerTopLeftInfo = show
                playerViewModel.showTopLeftInfo = show
            },
            onShare = {
                val aid = playerViewModel.currentAid
                if (aid > 0L) {
                    val shareUrl = "https://www.bilibili.com/video/${aid.toBv()}"
                    val shareTitle = playerViewModel.title.ifBlank { shareUrl }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                        putExtra(Intent.EXTRA_TEXT, "$shareTitle\n$shareUrl")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "分享影片"))
                }
            },
            onToggleSubscribeChannel = {
                val author = authorInfo
                if (author != null) {
                    val nowSubscribed = LocalLibraryRepository.toggleSubscribeChannel(
                        mid = author.first,
                        name = author.second,
                        face = author.third
                    )
                    (if (nowSubscribed) "已訂閱 ${author.second}" else "已取消訂閱 ${author.second}").toast(context)
                } else {
                    "尚未取得頻道資訊".toast(context)
                }
            },
            onTogglePlaylist = {
                if (playerViewModel.currentAid > 0L) {
                    showPlaylistMenu = true
                }
            }
        )

        VideoPlaylistMenuHost(
            showMenu = showPlaylistMenu,
            videoItem = if (playerViewModel.currentAid > 0L) {
                PlaylistVideoItem(
                    avid = playerViewModel.currentAid,
                    title = playerViewModel.title,
                    cover = videoCover,
                    upName = authorInfo?.second ?: ""
                )
            } else {
                null
            },
            onDismiss = { showPlaylistMenu = false },
            directToChecklist = true
        )
    }
}
