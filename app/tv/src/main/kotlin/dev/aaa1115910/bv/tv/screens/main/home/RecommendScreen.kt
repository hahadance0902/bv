package dev.aaa1115910.bv.tv.screens.main.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.aaa1115910.biliapi.entity.ugc.UgcItem
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.bv.tv.component.LoadingTip
import dev.aaa1115910.bv.entity.carddata.VideoCardData
import dev.aaa1115910.bv.repository.VideoInfoRepository
import dev.aaa1115910.bv.tv.activities.video.VideoInfoActivity
import dev.aaa1115910.bv.tv.component.videocard.SmallVideoCard
import dev.aaa1115910.bv.tv.component.videocard.SmallVideoCardPlaceholder
import dev.aaa1115910.bv.tv.screens.main.ugc.gridItems
import dev.aaa1115910.bv.tv.util.playAidDirectly
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.viewmodel.home.RecommendViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun RecommendScreen(
    modifier: Modifier = Modifier,
    lazyListState: LazyListState,
    navFocusRequester: FocusRequester = remember { FocusRequester() },
    recommendViewModel: RecommendViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val videoDetailRepository: VideoDetailRepository = koinInject()
    val videoInfoRepository: VideoInfoRepository = koinInject()
    var currentFocusedIndex by remember { mutableIntStateOf(0) }
    val shouldLoadMore by remember {
        derivedStateOf {
            recommendViewModel.recommendVideoList.isNotEmpty() &&
                currentFocusedIndex + 24 > recommendViewModel.recommendVideoList.size
        }
    }

    val onClickVideo: (UgcItem) -> Unit = { ugcItem ->
        if (Prefs.directPlayOnCardClick) {
            scope.launch {
                playAidDirectly(
                    context = context,
                    aid = ugcItem.aid,
                    videoDetailRepository = videoDetailRepository,
                    videoInfoRepository = videoInfoRepository
                )
            }
        } else {
            VideoInfoActivity.actionStart(context, ugcItem.aid)
        }
    }

    //不能直接使用 LaunchedEffect(currentFocusedIndex)，会导致整个页面重组
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            scope.launch(Dispatchers.IO) {
                recommendViewModel.loadMore()
                //加载完成后重置shouldLoadMore为false，避免如果加载失败后无法重新加载
                currentFocusedIndex = -100
            }
        }
    }

    val placeholderCount = 12
    val realItems = recommendViewModel.recommendVideoList
    val displayList: List<UgcItem?> = if (realItems.size < placeholderCount && (recommendViewModel.loading || realItems.isEmpty())) {
        realItems + List(placeholderCount - realItems.size) { null }
    } else {
        realItems
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState
        ) {
            gridItems(
                data = displayList,
                columnCount = 4,
                modifier = Modifier
                    .width(880.dp)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                itemContent = { index, item ->
                    if (item == null) {
                        SmallVideoCardPlaceholder()
                    } else {
                        SmallVideoCard(
                            modifier = if (index == 0) Modifier.focusRequester(navFocusRequester) else Modifier,
                            data = VideoCardData(
                                avid = item.aid,
                                title = item.title,
                                cover = item.cover,
                                play = with(item.play) { if (this == -1) null else this },
                                danmaku = with(item.danmaku) { if (this == -1) null else this },
                                upName = item.author,
                                time = item.duration * 1000L
                            ),
                            onClick = { onClickVideo(item) },
                            onFocus = { currentFocusedIndex = index }
                        )
                    }
                }
            )

            if (recommendViewModel.loading && realItems.isNotEmpty())
                item {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingTip()
                    }
                }
        }

        if (realItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingTip()
            }
        }
    }
}