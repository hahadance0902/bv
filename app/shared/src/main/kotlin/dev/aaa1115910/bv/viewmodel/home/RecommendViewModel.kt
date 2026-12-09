package dev.aaa1115910.bv.viewmodel.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.aaa1115910.biliapi.entity.home.RecommendPage
import dev.aaa1115910.biliapi.entity.ugc.UgcItem
import dev.aaa1115910.biliapi.repositories.RecommendVideoRepository
import dev.aaa1115910.bv.BVApp
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.addAllWithMainContext
import dev.aaa1115910.bv.util.fError
import dev.aaa1115910.bv.util.fInfo
import dev.aaa1115910.bv.util.toast
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.annotation.KoinViewModel

@KoinViewModel
class RecommendViewModel(
    private val recommendVideoRepository: RecommendVideoRepository
) : ViewModel() {
    private val logger = KotlinLogging.logger {}
    val recommendVideoList = mutableStateListOf<UgcItem>()

    private var nextPage = RecommendPage()
    var refreshing by mutableStateOf(true)
    var loading by mutableStateOf(false)

    fun ensureLoaded() {
        if (recommendVideoList.isEmpty() && !loading) {
            viewModelScope.launch(Dispatchers.IO) {
                loadMore()
            }
        }
    }

    suspend fun loadMore(
        beforeAppendData: () -> Unit = {}
    ) {
        var loadCount = 0
        val maxLoadMoreCount = 3
        if (!loading) {
            if (recommendVideoList.size == 0) {
                // first load data
                while (recommendVideoList.size < 24 && loadCount < maxLoadMoreCount) {
                    val emptyFun: () -> Unit = {}
                    loadData(beforeAppendData = if (loadCount == 0) beforeAppendData else emptyFun)
                    if (loadCount != 0) logger.fInfo { "Load more recommend videos because items too less" }
                    loadCount++
                }
            } else {
                val emptyFun: () -> Unit = {}
                loadData(beforeAppendData = if (loadCount == 0) beforeAppendData else emptyFun)
            }
        }
    }

    private suspend fun loadData(
        beforeAppendData: () -> Unit
    ) {
        loading = true
        try {
            logger.fInfo { "Load more recommend videos" }
            runCatching {
                val recommendData = withContext(Dispatchers.IO) {
                    recommendVideoRepository.getRecommendVideos(
                        page = nextPage,
                        preferApiType = Prefs.apiType
                    )
                }
                beforeAppendData()
                nextPage = recommendData.nextPage
                val chunks = recommendData.items.chunked(4)
                chunks.forEachIndexed { index, chunk ->
                    withContext(Dispatchers.Main) {
                        recommendVideoList.addAll(chunk)
                    }
                    if (index < chunks.lastIndex) {
                        delay(32L)
                    }
                }
            }.onFailure {
                logger.fError { "Load recommend video list failed: ${it.stackTraceToString()}" }
                withContext(Dispatchers.Main) {
                    "加载推荐视频失败: ${it.localizedMessage}".toast(BVApp.context)
                }
            }
        } finally {
            loading = false
        }
    }

    fun clearData() {
        recommendVideoList.clear()
        resetPage()
        loading = false
    }

    fun resetPage() {
        nextPage = RecommendPage()
        refreshing = true
    }
}