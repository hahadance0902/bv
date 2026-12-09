package dev.aaa1115910.bv.tv.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.biliapi.util.AvBvConverter
import dev.aaa1115910.bv.player.entity.VideoListPart
import dev.aaa1115910.bv.repository.VideoInfoRepository
import dev.aaa1115910.bv.tv.activities.video.SeasonInfoActivity
import dev.aaa1115910.bv.tv.activities.video.VideoInfoActivity
import dev.aaa1115910.bv.tv.activities.video.VideoPlayerV3Activity
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.toast
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object IntentUrlUtil {
    private val logger = KotlinLogging.logger {}
    private val urlRegex = Regex("""(https?://\S+|bilibili://\S+)""")
    private val bvRegex = Regex("""(BV[0-9A-Za-z]{10})""")
    private val avRegex = Regex("""(?:video/av|bilibili://video/)(\d+)""", RegexOption.IGNORE_CASE)
    private val epRegex = Regex("""/ep(\d+)""", RegexOption.IGNORE_CASE)
    private val ssRegex = Regex("""/ss(\d+)""", RegexOption.IGNORE_CASE)

    private fun isLaunchOnlyUrl(url: String): Boolean {
        val normalized = url.trim().trimEnd('/').lowercase()
        return normalized == "bilibili:" ||
            normalized == "bilibili://home" ||
            normalized == "bilibili://main" ||
            normalized == "bilibili://open"
    }

    fun extractUrlFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val dataStr = intent.dataString?.trim()
        val candidate = when {
            !dataStr.isNullOrEmpty() && (dataStr.startsWith("http") || dataStr.startsWith("bilibili://")) -> dataStr
            else -> {
                val extraUrl = intent.getStringExtra("url")?.trim()
                if (!extraUrl.isNullOrEmpty()) {
                    urlRegex.find(extraUrl)?.value ?: extraUrl
                } else {
                    val extraText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (!extraText.isNullOrEmpty()) {
                        urlRegex.find(extraText)?.value
                    } else {
                        val clipText = intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim()
                        if (!clipText.isNullOrEmpty()) {
                            urlRegex.find(clipText)?.value
                        } else {
                            null
                        }
                    }
                }
            }
        } ?: return null
        return candidate.takeUnless { isLaunchOnlyUrl(it) }
    }

    private fun resolveRedirectIfShortUrl(rawUrl: String): String {
        if (!rawUrl.contains("b23.tv") && !rawUrl.contains("bili2233.cn")) {
            return rawUrl
        }
        return runCatching {
            var current = rawUrl
            repeat(5) {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
                    )
                }
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !location.isNullOrBlank()) {
                    current = URL(URL(current), location).toString()
                } else {
                    return@runCatching current
                }
            }
            current
        }.getOrDefault(rawUrl)
    }

    suspend fun playUrlFromIntent(
        context: Context,
        rawUrl: String,
        videoDetailRepository: VideoDetailRepository,
        videoInfoRepository: VideoInfoRepository
    ) {
        val resolvedUrl = withContext(Dispatchers.IO) {
            resolveRedirectIfShortUrl(rawUrl)
        }
        logger.info { "Intent URL resolved: $rawUrl -> $resolvedUrl" }

        val bvMatch = bvRegex.find(resolvedUrl)
        val avMatch = avRegex.find(resolvedUrl)
        val aid: Long? = when {
            bvMatch != null -> runCatching { AvBvConverter.bv2av(bvMatch.groupValues[1]) }.getOrNull()
            avMatch != null -> avMatch.groupValues[1].toLongOrNull()
            else -> null
        }

        if (aid != null && aid > 0L) {
            val pageNumber = runCatching {
                Uri.parse(resolvedUrl).getQueryParameter("p")?.toIntOrNull()
            }.getOrNull() ?: 1
            val pageIndex = (pageNumber - 1).coerceAtLeast(0)

            runCatching {
                val detail = withContext(Dispatchers.IO) {
                    videoDetailRepository.getVideoDetail(
                        aid = aid,
                        preferApiType = Prefs.apiType
                    )
                }
                val pages = detail.pages
                if (pages.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        "找不到可播放的影片分P".toast(context)
                    }
                    return
                }
                val targetPage = pages.getOrNull(pageIndex) ?: pages.first()
                val partVideoList = pages.mapIndexed { index, videoPage ->
                    VideoListPart(
                        aid = detail.aid,
                        cid = videoPage.cid,
                        title = videoPage.title,
                        index = index
                    )
                }
                videoInfoRepository.videoList.clear()
                videoInfoRepository.videoList.addAll(partVideoList)
                videoInfoRepository.currentCover = detail.cover
                videoInfoRepository.currentUpName = detail.author.name

                withContext(Dispatchers.Main) {
                    VideoPlayerV3Activity.actionStart(
                        context = context,
                        avid = detail.aid,
                        cid = targetPage.cid,
                        title = detail.title,
                        partTitle = targetPage.title,
                        played = 0,
                        fromSeason = false,
                        playerIconIdle = detail.playerIcon?.idle ?: "",
                        playerIconMoving = detail.playerIcon?.moving ?: ""
                    )
                }
            }.onFailure { e ->
                logger.warn(e) { "Failed to play video from intent url: $resolvedUrl" }
                withContext(Dispatchers.Main) {
                    "載入影片失敗：${e.localizedMessage ?: "未知錯誤"}".toast(context)
                }
            }
            return
        }

        val epId = epRegex.find(resolvedUrl)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val seasonId = ssRegex.find(resolvedUrl)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (epId != null || seasonId != null) {
            withContext(Dispatchers.Main) {
                SeasonInfoActivity.actionStart(
                    context = context,
                    epId = epId,
                    seasonId = seasonId
                )
            }
            return
        }

        withContext(Dispatchers.Main) {
            "不支援的影片網址：$rawUrl".toast(context)
        }
    }
}

suspend fun playAidDirectly(
    context: Context,
    aid: Long,
    videoDetailRepository: VideoDetailRepository,
    videoInfoRepository: VideoInfoRepository
) {
    runCatching {
        val detail = withContext(Dispatchers.IO) {
            videoDetailRepository.getVideoDetail(
                aid = aid,
                preferApiType = Prefs.apiType
            )
        }
        val targetPage = detail.pages.firstOrNull()
        if (targetPage == null) {
            withContext(Dispatchers.Main) {
                VideoInfoActivity.actionStart(context = context, aid = aid)
            }
            return
        }
        val partVideoList = detail.pages.mapIndexed { index, videoPage ->
            VideoListPart(
                aid = detail.aid,
                cid = videoPage.cid,
                title = videoPage.title,
                index = index
            )
        }
        videoInfoRepository.videoList.clear()
        videoInfoRepository.videoList.addAll(partVideoList)
        videoInfoRepository.currentCover = detail.cover
        videoInfoRepository.currentUpName = detail.author.name

        withContext(Dispatchers.Main) {
            VideoPlayerV3Activity.actionStart(
                context = context,
                avid = detail.aid,
                cid = targetPage.cid,
                title = detail.title,
                partTitle = targetPage.title,
                played = 0,
                fromSeason = false,
                playerIconIdle = detail.playerIcon?.idle ?: "",
                playerIconMoving = detail.playerIcon?.moving ?: ""
            )
        }
    }.onFailure {
        withContext(Dispatchers.Main) {
            VideoInfoActivity.actionStart(context = context, aid = aid)
        }
    }
}

