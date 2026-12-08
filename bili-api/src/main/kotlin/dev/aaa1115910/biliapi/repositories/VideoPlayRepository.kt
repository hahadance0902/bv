package dev.aaa1115910.biliapi.repositories

import bilibili.app.playerunite.v1.PlayerGrpcKt
import bilibili.app.playerunite.v1.playViewUniteReq
import bilibili.community.service.dm.v1.DMGrpcKt
import bilibili.community.service.dm.v1.dmViewReq
import bilibili.pgc.gateway.player.v2.playViewReq
import bilibili.playershared.videoVod
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.entity.CodeType
import dev.aaa1115910.biliapi.entity.PlayData
import dev.aaa1115910.biliapi.entity.danmaku.DanmakuMask
import dev.aaa1115910.biliapi.entity.danmaku.DanmakuMaskSegment
import dev.aaa1115910.biliapi.entity.danmaku.DanmakuMaskType
import dev.aaa1115910.biliapi.entity.video.HeartbeatVideoType
import dev.aaa1115910.biliapi.entity.video.Subtitle
import dev.aaa1115910.biliapi.entity.video.VideoShot
import dev.aaa1115910.biliapi.grpc.utils.handleGrpcException
import dev.aaa1115910.biliapi.http.BiliHttpApi
import dev.aaa1115910.biliapi.http.BiliHttpProxyApi
import dev.aaa1115910.biliapi.http.entity.video.PlayUrlData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.random.Random
import bilibili.pgc.gateway.player.v2.PlayURLGrpcKt as PgcPlayURLGrpcKt

@Single
class VideoPlayRepository(
    private val authRepository: AuthRepository,
    private val channelRepository: ChannelRepository
) {
    private val playerStub
        get() = runCatching {
            PlayerGrpcKt.PlayerCoroutineStub(channelRepository.defaultChannel!!)
        }.getOrNull()
    private val pgcPlayUrlStub
        get() = runCatching {
            PgcPlayURLGrpcKt.PlayURLCoroutineStub(channelRepository.defaultChannel!!)
        }.getOrNull()
    private val danmakuStub
        get() = runCatching {
            DMGrpcKt.DMCoroutineStub(channelRepository.defaultChannel!!)
        }.getOrNull()

    private val proxyPgcPlayUrlStub
        get() = runCatching {
            PgcPlayURLGrpcKt.PlayURLCoroutineStub(channelRepository.proxyChannel!!)
        }.getOrNull()


    private val fakeDedeUserId: Long by lazy { Random.nextLong(1L, 10_000_000_000L) }

    private fun PlayUrlData.maxDashQuality(): Int =
        dash?.video?.maxOfOrNull { it.id } ?: 0

    private fun PlayUrlData.isTrialOrLowQuality(targetQn: Int = 80): Boolean =
        isPreview == 1 || dash?.video.isNullOrEmpty() || maxDashQuality() < targetQn

    private fun pickBetterPlayUrlData(vararg candidates: PlayUrlData?): PlayUrlData? {
        val playable = candidates.filterNotNull().filter { !it.dash?.video.isNullOrEmpty() }
        if (playable.isEmpty()) return null
        val nonPreview = playable.filter { it.isPreview != 1 }
        val pool = nonPreview.ifEmpty { playable }
        return pool.maxByOrNull { it.maxDashQuality() }
    }

    private suspend fun getGuestVideoPlayUrlData(aid: Long, cid: Long): PlayUrlData {
        val first = runCatching {
            BiliHttpApi.getVideoPlayUrl(
                av = aid,
                cid = cid,
                fnval = 4048,
                qn = 80,
                fnver = 0,
                fourk = 1,
                platform = "pc",
                tryLook = 1,
                dedeUserID = fakeDedeUserId,
                buvid3 = authRepository.buvid3
            ).getResponseData()
        }.getOrNull()

        if (first != null && !first.isTrialOrLowQuality(80)) {
            return first
        }

        val second = runCatching {
            BiliHttpApi.getVideoWbiPlayUrl(
                av = aid,
                cid = cid,
                fnval = 4048,
                qn = 80,
                fnver = 0,
                fourk = 1,
                platform = "pc",
                highQuality = 1,
                isHtml5 = 1,
                tryLook = 1,
                dedeUserID = fakeDedeUserId,
                buvid3 = authRepository.buvid3
            ).getResponseData()
        }.getOrNull()

        if (second != null && !second.isTrialOrLowQuality(80)) {
            return second
        }

        val third = runCatching {
            BiliHttpApi.getVideoPlayUrl(
                av = aid,
                cid = cid,
                fnval = 4048,
                qn = 80,
                fnver = 0,
                fourk = 1,
                platform = "pc",
                tryLook = null,
                dedeUserID = fakeDedeUserId,
                buvid3 = authRepository.buvid3
            ).getResponseData()
        }.getOrNull()

        return pickBetterPlayUrlData(first, second, third)
            ?: BiliHttpApi.getVideoPlayUrl(
                av = aid,
                cid = cid,
                fnval = 4048,
                qn = 127,
                fnver = 0,
                fourk = 1,
                sessData = authRepository.sessionData,
                dedeUserID = authRepository.mid
            ).getResponseData()
    }

    private suspend fun getGuestPgcPlayUrlData(aid: Long?, cid: Long?, epid: Int): PlayUrlData {
        val first = runCatching {
            BiliHttpApi.getPgcVideoPlayUrl(
                av = aid,
                cid = cid,
                epid = epid,
                fnval = 4048,
                qn = 80,
                fnver = 0,
                fourk = 1,
                tryLook = 1,
                dedeUserID = fakeDedeUserId,
                buvid3 = authRepository.buvid3
            ).getResponseData()
        }.getOrNull()

        if (first != null && !first.isTrialOrLowQuality(80)) {
            return first
        }

        val second = runCatching {
            BiliHttpApi.getPgcVideoPlayUrl(
                av = aid,
                cid = cid,
                epid = epid,
                fnval = 4048,
                qn = 80,
                fnver = 0,
                fourk = 1,
                tryLook = null,
                dedeUserID = fakeDedeUserId,
                buvid3 = authRepository.buvid3
            ).getResponseData()
        }.getOrNull()

        return pickBetterPlayUrlData(first, second)
            ?: BiliHttpApi.getPgcVideoPlayUrl(
                av = aid,
                cid = cid,
                fnval = 4048,
                qn = 127,
                fnver = 0,
                fourk = 1,
                sessData = authRepository.sessionData,
                dedeUserID = authRepository.mid
            ).getResponseData()
    }

    suspend fun getPlayData(
        aid: Long,
        cid: Long,
        preferApiType: ApiType = ApiType.Web
    ): PlayData {
        return when (preferApiType) {
            ApiType.Web -> {
                val playUrlData = if (!authRepository.sessionData.isNullOrBlank()) {
                    BiliHttpApi.getVideoPlayUrl(
                        av = aid,
                        cid = cid,
                        fnval = 4048,
                        qn = 127,
                        fnver = 0,
                        fourk = 1,
                        sessData = authRepository.sessionData,
                        dedeUserID = authRepository.mid
                    ).getResponseData()
                } else {
                    getGuestVideoPlayUrlData(aid = aid, cid = cid)
                }
                PlayData.fromPlayUrlData(playUrlData)
            }

            ApiType.App -> {
                withContext(Dispatchers.IO) {
                    val codecTypes = listOf(
                        CodeType.Code264,
                        CodeType.Code265,
                        CodeType.CodeAv1
                    )
                    val replies = codecTypes.map { codecType ->
                        async {
                            val playUniteReply = runCatching {
                                playerStub?.playViewUnite(playViewUniteReq {
                                    vod = videoVod {
                                        this.aid = aid
                                        this.cid = cid
                                        fnval = 4048
                                        qn = 127
                                        fnver = 0
                                        fourk = true
                                        preferCodecType = codecType.toPlayerSharedCodeType()
                                    }
                                }) ?: throw IllegalStateException("Player stub is not initialized")
                            }.onFailure {
                                // dont throw
                                runCatching { handleGrpcException(it) }
                                    .onFailure {
                                        println("get play data failed: [aid=$aid, cid=$cid, preferCodec=$codecType, preferApiType=$preferApiType]")
                                        it.printStackTrace()
                                    }
                            }.getOrNull()
                            playUniteReply
                        }
                    }.awaitAll()
                    val grpcResult = replies.map {
                        it?.let { PlayData.fromPlayViewUniteReply(it) }
                    }.reduceOrNull { acc, playData ->
                        acc?.let { playData?.let { acc + playData } ?: acc } ?: playData
                    }

                    if (authRepository.accessToken.isNullOrBlank()) {
                        val grpcMaxQn = grpcResult?.dashVideos?.maxOfOrNull { it.quality } ?: 0
                        if (grpcMaxQn < 80) {
                            val guestWebData = runCatching {
                                PlayData.fromPlayUrlData(getGuestVideoPlayUrlData(aid = aid, cid = cid))
                            }.getOrNull()
                            val guestMaxQn = guestWebData?.dashVideos?.maxOfOrNull { it.quality } ?: 0
                            if (guestMaxQn > grpcMaxQn) {
                                return@withContext guestWebData!!
                            }
                        }
                    }

                    grpcResult ?: throw IllegalStateException("All codec types are failed to get play data")
                }
            }
        }
    }

    suspend fun getPgcPlayData(
        aid: Long?,
        cid: Long?,
        epid: Int,
        preferCodec: CodeType = CodeType.NoCode,
        preferApiType: ApiType = ApiType.Web,
        enableProxy: Boolean = false,
        proxyArea: String = ""
    ): PlayData {
        println("get pgc play data: [aid=$aid, cid=$cid, epid=$epid, preferCodec=$preferCodec, preferApiType=$preferApiType, enableProxy=$enableProxy, proxyArea=$proxyArea]")
        return when (preferApiType) {
            ApiType.Web -> {
                val playUrlData = if (enableProxy) {
                    BiliHttpProxyApi.getPgcVideoPlayUrl(
                        av = aid,
                        cid = cid,
                        epid = epid,
                        fnval = 4048,
                        qn = 127,
                        fnver = 0,
                        fourk = 1,
                        sessData = authRepository.sessionData,
                        dedeUserID = authRepository.mid
                    ).getResponseData()
                } else if (!authRepository.sessionData.isNullOrBlank()) {
                    BiliHttpApi.getPgcVideoPlayUrl(
                        av = aid,
                        cid = cid,
                        fnval = 4048,
                        qn = 127,
                        fnver = 0,
                        fourk = 1,
                        sessData = authRepository.sessionData,
                        dedeUserID = authRepository.mid
                    ).getResponseData()
                } else {
                    getGuestPgcPlayUrlData(aid = aid, cid = cid, epid = epid)
                }

                PlayData.fromPlayUrlData(playUrlData)
            }

            ApiType.App -> {
                withContext(Dispatchers.IO) {
                    val codecTypes = listOf(
                        CodeType.Code264,
                        CodeType.Code265,
                        CodeType.CodeAv1
                    )
                    val replies = codecTypes.map { codecType ->
                        val req = playViewReq {
                            this.epid = epid.toLong()
                            cid?.let { this.cid = it }
                            qn = 127
                            fnver = 0
                            fnval = 4048
                            fourk = true
                            forceHost = 0
                            download = 0
                            preferCodecType = codecType.toPgcPlayUrlCodeType()
                        }
                        async {
                            val playReply = runCatching {
                                if (enableProxy) {
                                    proxyPgcPlayUrlStub?.playView(req)
                                        ?: throw IllegalStateException("Proxy pgc play url stub is not initialized")
                                } else {
                                    pgcPlayUrlStub?.playView(req)
                                        ?: throw IllegalStateException("Pgc play url stub is not initialized")
                                }
                            }.onFailure {
                                // dont throw
                                runCatching { handleGrpcException(it) }
                                    .onFailure {
                                        println("get pgc play data failed: [aid=$aid, cid=$cid, epid=$epid, preferCodec=$codecType, preferApiType=$preferApiType]")
                                        it.printStackTrace()
                                    }
                            }.getOrNull()
                            playReply
                        }
                    }.awaitAll()
                    val grpcResult = replies.map {
                        it?.let { PlayData.fromPgcPlayViewReply(it) }
                    }.reduceOrNull { acc, playData ->
                        acc?.let { playData?.let { acc + playData } ?: acc } ?: playData
                    }

                    if (!enableProxy && authRepository.accessToken.isNullOrBlank()) {
                        val grpcMaxQn = grpcResult?.dashVideos?.maxOfOrNull { it.quality } ?: 0
                        if (grpcMaxQn < 80) {
                            val guestWebData = runCatching {
                                PlayData.fromPlayUrlData(getGuestPgcPlayUrlData(aid = aid, cid = cid, epid = epid))
                            }.getOrNull()
                            val guestMaxQn = guestWebData?.dashVideos?.maxOfOrNull { it.quality } ?: 0
                            if (guestMaxQn > grpcMaxQn) {
                                return@withContext guestWebData!!
                            }
                        }
                    }

                    grpcResult ?: throw IllegalStateException("All codec types are failed to get play data")
                }
            }
        }
    }

    suspend fun getSubtitle(
        aid: Long,
        cid: Long,
        preferApiType: ApiType = ApiType.Web
    ): List<Subtitle> {
        return when (preferApiType) {
            ApiType.Web -> {
                val response = BiliHttpApi.getVideoMoreInfo(
                    avid = aid,
                    cid = cid,
                    sessData = authRepository.sessionData ?: "",
                    buvid3 = authRepository.buvid3 ?: ""
                ).getResponseData()
                response.subtitle?.subtitles
                    ?.map { Subtitle.fromSubtitleItem(it) }
                    ?: emptyList()
            }

            ApiType.App -> {
                val dmViewReply = runCatching {
                    danmakuStub?.dmView(dmViewReq {
                        pid = aid.toLong()
                        oid = cid.toLong()
                        type = 1
                    })
                }.onFailure { handleGrpcException(it) }.getOrThrow()
                dmViewReply?.subtitle?.subtitlesList
                    ?.map { Subtitle.fromSubtitleItem(it) }
                    ?: emptyList()
            }
        }
    }

    suspend fun sendHeartbeat(
        aid: Long,
        cid: Long,
        time: Int,
        type: HeartbeatVideoType = HeartbeatVideoType.Video,
        subType: Int? = null,
        epid: Int? = null,
        seasonId: Int? = null,
        preferApiType: ApiType = ApiType.Web
    ) {
        val result = when (preferApiType) {
            ApiType.Web -> BiliHttpApi.sendHeartbeat(
                avid = aid.toLong(),
                cid = cid,
                playedTime = time,
                type = type.value,
                subType = subType,
                epid = epid,
                sid = seasonId,
                csrf = authRepository.biliJct,
                sessData = authRepository.sessionData ?: ""
            )

            ApiType.App -> BiliHttpApi.sendHeartbeat(
                avid = aid.toLong(),
                cid = cid,
                playedTime = time,
                type = type.value,
                subType = subType,
                epid = epid,
                sid = seasonId,
                accessKey = authRepository.accessToken ?: ""
            )
        }
        println("send heartbeat result: $result")
    }

    suspend fun getDanmakuMask(
        aid: Long,
        cid: Long,
        preferApiType: ApiType = ApiType.Web
    ): List<DanmakuMaskSegment> {
        val danmakuMaskUrl = when (preferApiType) {
            ApiType.Web -> {
                val response = BiliHttpApi.getVideoMoreInfo(
                    avid = aid,
                    cid = cid,
                    sessData = authRepository.sessionData ?: "",
                    buvid3 = authRepository.buvid3 ?: ""
                ).getResponseData()
                response.dmMask?.maskUrl
            }

            ApiType.App -> {
                val dmViewReply = runCatching {
                    danmakuStub?.dmView(dmViewReq {
                        pid = aid
                        oid = cid
                        type = 1
                    })
                }.onFailure { handleGrpcException(it) }.getOrThrow()
                dmViewReply?.mask?.maskUrl
            }
        } ?: return emptyList()

        val maskBinary = BiliHttpApi.download(danmakuMaskUrl.apply {
            when (preferApiType) {
                ApiType.Web -> replace("mobmask", "webmask")
                ApiType.App -> replace("webmask", "mobmask")
            }
        })
        val danmakuMaskType = when (preferApiType) {
            ApiType.Web -> DanmakuMaskType.WebMask
            ApiType.App -> DanmakuMaskType.MobMask
        }
        return DanmakuMask.fromBinary(maskBinary, danmakuMaskType).segments
    }

    suspend fun getVideoShot(
        aid: Long,
        cid: Long,
        preferApiType: ApiType = ApiType.Web
    ): VideoShot? {
        val videoShortResponse = when (preferApiType) {
            ApiType.Web -> BiliHttpApi.getWebVideoShot(aid = aid, cid = cid)
            ApiType.App -> BiliHttpApi.getAppVideoShot(aid = aid, cid = cid)
        }
        val videoShot = VideoShot.fromVideoShot(videoShortResponse.getResponseData())
        return videoShot
    }
}
