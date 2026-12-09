package dev.aaa1115910.bv.tv.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import dev.aaa1115910.biliapi.entity.user.SpaceVideoPage
import dev.aaa1115910.biliapi.repositories.UserRepository
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.bv.entity.carddata.VideoCardData
import dev.aaa1115910.bv.entity.proxy.ProxyArea
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import dev.aaa1115910.bv.repository.VideoInfoRepository
import dev.aaa1115910.bv.tv.activities.video.UpInfoActivity
import dev.aaa1115910.bv.tv.activities.video.VideoInfoActivity
import dev.aaa1115910.bv.tv.component.videocard.SmallVideoCard
import dev.aaa1115910.bv.tv.util.playAidDirectly
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.toast
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubscriptionScreen(
    modifier: Modifier = Modifier,
    defaultFocusRequester: FocusRequester = remember { FocusRequester() }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userRepository: UserRepository = koinInject()
    val videoDetailRepository: VideoDetailRepository = koinInject()
    val videoInfoRepository: VideoInfoRepository = koinInject()

    val subscriptions by LocalLibraryRepository.subscriptionsFlow.collectAsState()
    var filterText by remember { mutableStateOf("") }
    var selectedMid by remember { mutableStateOf<Long?>(null) }

    val filteredChannels = remember(subscriptions, filterText) {
        val query = filterText.trim()
        if (query.isEmpty()) {
            subscriptions
        } else {
            subscriptions.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.mid.toString().contains(query)
            }
        }
    }

    LaunchedEffect(filteredChannels) {
        if (filteredChannels.isNotEmpty() && filteredChannels.none { it.mid == selectedMid }) {
            selectedMid = filteredChannels.first().mid
        } else if (filteredChannels.isEmpty()) {
            selectedMid = null
        }
    }

    val selectedChannel = filteredChannels.firstOrNull { it.mid == selectedMid }
    val channelVideosCache = remember { mutableStateMapOf<Long, List<VideoCardData>>() }
    var isLoadingVideos by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedChannel?.mid) {
        val channel = selectedChannel ?: return@LaunchedEffect
        if (channelVideosCache.containsKey(channel.mid)) {
            loadError = null
            return@LaunchedEffect
        }
        isLoadingVideos = true
        loadError = null
        runCatching {
            val data = userRepository.getSpaceVideos(
                mid = channel.mid,
                page = SpaceVideoPage(),
                preferApiType = Prefs.apiType
            )
            channelVideosCache[channel.mid] = data.videos.map { video ->
                VideoCardData(
                    avid = video.aid,
                    title = video.title,
                    cover = video.cover,
                    upName = video.author.ifBlank { channel.name },
                    play = video.play,
                    danmaku = video.danmaku,
                    time = video.duration * 1000L
                )
            }
        }.onFailure {
            loadError = it.localizedMessage ?: "載入頻道影片失敗"
        }
        isLoadingVideos = false
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(
            modifier = Modifier
                .width(280.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "訂閱清單 (${subscriptions.size})",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = filterText,
                onValueChange = { filterText = it },
                label = { Text(text = "過濾頻道") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(defaultFocusRequester)
            )
            if (filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (subscriptions.isEmpty()) {
                            "尚未訂閱任何頻道\n可於影片縮圖或 UP 主按鈕長按訂閱"
                        } else {
                            "找不到符合「$filterText」的頻道"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = filteredChannels,
                        key = { it.mid }
                    ) { channel ->
                        val isSelected = channel.mid == selectedChannel?.mid
                        ListItem(
                            modifier = Modifier.onFocusChanged {
                                if (it.hasFocus) {
                                    selectedMid = channel.mid
                                }
                            },
                            selected = isSelected,
                            onClick = {
                                selectedMid = channel.mid
                            },
                            headlineContent = {
                                Text(
                                    text = channel.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedChannel == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "請選擇一個訂閱頻道",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedChannel.name} 的最新影片",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                UpInfoActivity.actionStart(
                                    context = context,
                                    mid = selectedChannel.mid,
                                    name = selectedChannel.name
                                )
                            }
                        ) {
                            Text(text = "開啟頻道")
                        }
                        OutlinedButton(
                            onClick = {
                                LocalLibraryRepository.unsubscribeChannel(selectedChannel.mid)
                                "已取消訂閱 ${selectedChannel.name}".toast(context)
                            }
                        ) {
                            Text(text = "取消訂閱")
                        }
                    }
                }

                val videos = channelVideosCache[selectedChannel.mid].orEmpty()
                when {
                    isLoadingVideos && videos.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator()
                        }
                    }
                    loadError != null && videos.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = loadError ?: "載入失敗")
                        }
                    }
                    videos.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "目前沒有影片")
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            modifier = Modifier.fillMaxSize(),
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                items = videos,
                                key = { index, item -> "${item.avid}_$index" }
                            ) { _, video ->
                                SmallVideoCard(
                                    data = video,
                                    onClick = {
                                        if (Prefs.directPlayOnCardClick) {
                                            scope.launch {
                                                playAidDirectly(
                                                    context = context,
                                                    aid = video.avid,
                                                    videoDetailRepository = videoDetailRepository,
                                                    videoInfoRepository = videoInfoRepository
                                                )
                                            }
                                        } else {
                                            VideoInfoActivity.actionStart(
                                                context = context,
                                                aid = video.avid,
                                                proxyArea = ProxyArea.checkProxyArea(video.title)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
