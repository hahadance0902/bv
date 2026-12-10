@file:Suppress("SpellCheckingInspection")

package dev.aaa1115910.bv.util

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.schnettler.datastore.manager.PreferenceRequest
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.http.util.generateBuvid
import dev.aaa1115910.bv.BVApp
import dev.aaa1115910.bv.BuildConfig
import dev.aaa1115910.bv.entity.PlayerType
import dev.aaa1115910.bv.entity.ThemeType
import dev.aaa1115910.bv.player.entity.Audio
import dev.aaa1115910.bv.player.entity.DanmakuType
import dev.aaa1115910.bv.player.entity.PlayMode
import dev.aaa1115910.bv.player.entity.Resolution
import dev.aaa1115910.bv.player.entity.VideoCodec
import kotlinx.coroutines.flow.map
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.runBlocking
import java.util.Date
import java.util.UUID
import kotlin.math.roundToInt

object Prefs {
    private val dsm = BVApp.dataStoreManager
    val logger = KotlinLogging.logger { }

    var isLogin: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefIsLoginRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefIsLoginKey, value) }

    var uid: Long
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefUidRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefUidKey, value) }

    var sid: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSidRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSidKey, value) }

    var sessData: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSessDataRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSessDataKey, value) }

    var biliJct: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefBiliJctRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBiliJctKey, value) }

    var uidCkMd5: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefUidCkMd5Request).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefUidCkMd5Key, value) }

    var tokenExpiredData: Date
        get() = Date(runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefTokenExpiredDateRequest).first()
        })
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefTokenExpiredDateKey, value.time)
        }

    var defaultQuality: Resolution
        get() = runBlocking {
            Resolution.fromCode(dsm.getPreferenceFlow(PrefKeys.prefDefaultQualityRequest).first())
                ?: Resolution.R1080P
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultQualityKey, value.code)
        }

    var defaultPlaySpeed: Float
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultPlaySpeedRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultPlaySpeedKey, value) }

    var defaultAudio: Audio
        get() = runBlocking {
            Audio.fromCode(dsm.getPreferenceFlow(PrefKeys.prefDefaultAudioRequest).first())
                ?: Audio.A192K
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultAudioKey, value.code) }

    var defaultDanmakuSize: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuSizeRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuSizeKey, value) }

    var defaultDanmakuScale: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuScaleRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuScaleKey, value) }

    var defaultDanmakuTransparency: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuTransparencyRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuTransparencyKey, value)
        }

    var defaultDanmakuOpacity: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuOpacityRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuOpacityKey, value)
        }

    var defaultDanmakuEnabled: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuEnabledRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuEnabledKey, value)
        }

    var defaultDanmakuTypes: List<DanmakuType>
        get() = runBlocking {
            val danmakuTypeIdsString =
                dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuTypesRequest).first()
            if (danmakuTypeIdsString == "") {
                emptyList()
            } else {
                danmakuTypeIdsString.split(",").map { DanmakuType.entries[it.toInt()] }
            }
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultDanmakuTypesKey,
                value.map { it.ordinal }.joinToString(",")
            )
        }

    var defaultDanmakuArea: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuAreaRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuAreaKey, value) }

    var defaultVideoCodec: dev.aaa1115910.bv.player.entity.VideoCodec
        get() = dev.aaa1115910.bv.player.entity.VideoCodec.Companion.fromCode(
            runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultVideoCodecRequest).first() }
        )
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultVideoCodecKey, value.ordinal)
        }

    var enableFirebaseCollection: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefEnabledFirebaseCollectionRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefEnabledFirebaseCollectionKey, value)
        }

    var incognitoMode: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefIncognitoModeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefIncognitoModeKey, value) }

    var defaultSubtitleFontSize: TextUnit
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleFontSizeRequest).first().sp
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSubtitleFontSizeKey, value.value.roundToInt())
        }

    var defaultSubtitleBackgroundOpacity: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleBackgroundOpacityRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSubtitleBackgroundOpacityKey, value)
        }

    var defaultSubtitleBottomPadding: Dp
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleBottomPaddingRequest).first().dp
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultSubtitleBottomPaddingKey, value.value.roundToInt()
            )
        }

    var showFps: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowFpsRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowFpsKey, value) }

    var buvid: String
        get() = runBlocking {
            val id = dsm.getPreferenceFlow(PrefKeys.prefBuvidRequest).first()
            if (id != "") {
                id
            } else {
                val randomBuvid = generateBuvid()
                buvid3 = randomBuvid
                randomBuvid
            }
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBuvidKey, value) }

    var buvid3: String
        get() = runBlocking {
            val id = dsm.getPreferenceFlow(PrefKeys.prefBuvid3Request).first()
            if (id != "") {
                id
            } else {
                //random buvid3
                val randomBuvid3 = "${UUID.randomUUID()}${(0..9).random()}infoc"
                buvid3 = randomBuvid3
                randomBuvid3
            }
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBuvid3Key, value) }

    var playerType: PlayerType
        get() = runBlocking {
            runCatching {
                PlayerType.entries[dsm.getPreferenceFlow(PrefKeys.prefPlayerTypeRequest).first()]
            }.getOrDefault(PlayerType.Media3)
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerTypeKey, value.ordinal) }

    val densityFlow: Flow<Float> get() = dsm.getPreferenceFlow(PrefKeys.prefDensityRequest)
    var density: Float
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDensityRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDensityKey, value) }

    var updateAlpha: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefAlphaRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefAlphaKey, value) }

    var accessToken: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefAccessTokenRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefAccessTokenKey, value) }

    var refreshToken: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefRefreshTokenRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefRefreshTokenKey, value) }

    var apiType: ApiType
        get() = runBlocking {
            ApiType.entries[dsm.getPreferenceFlow(PrefKeys.prefApiTypeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefApiTypeKey, value.ordinal) }

    var enableProxy: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnabelProxyRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableProxyKey, value) }

    var proxyHttpServer: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefProxyHttpServerRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefProxyHttpServerKey, value) }

    var proxyGRPCServer: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefProxyGRPCServerRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefProxyGRPCServerKey, value) }

    var lastVersionCode: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefLastVersionCodeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefLastVersionCodeKey, value) }

    var showedRemoteControllerPanelDemo: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowedRemoteControllerPanelDemoRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowedRemoteControllerPanelDemoKey, value)
        }

    var preferOfficialCdn: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPreferOfficialCdnRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPreferOfficialCdn, value) }

    var defaultDanmakuMask: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuMaskRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuMask, value) }

    var enableFfmpegAudioRenderer: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefEnableFfmpegEndererRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefEnableFfmpegAudioRenderer,
                value
            )
        }

    var blacklistUser: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefBlacklistUserRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBlacklistUserKey, value) }

    var themeType: ThemeType
        get() = runBlocking {
            ThemeType.entries[dsm.getPreferenceFlow(PrefKeys.prefThemeTypeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefThemeTypeKey, value.ordinal) }

    val themeTypeFlow: Flow<ThemeType>
        get() = dsm.getPreferenceFlow(PrefKeys.prefThemeTypeRequest)
            .transform { ordinal -> emit(ThemeType.entries[ordinal]) }

    var defaultPlayMode: PlayMode
        get() = runBlocking {
            PlayMode.entries[dsm.getPreferenceFlow(PrefKeys.prefPlayModeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayModeKey, value.ordinal) }

    var showPlayerTopLeftInfo: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowPlayerTopLeftInfoRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowPlayerTopLeftInfoKey, value)
        }
    val showPlayerTopLeftInfoFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowPlayerTopLeftInfoRequest)

    var showDrawerUser: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDrawerUserRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDrawerUserKey, value) }
    val showDrawerUserFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerUserRequest)

    var showDrawerHome: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDrawerHomeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDrawerHomeKey, value) }
    val showDrawerHomeFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerHomeRequest)

    var showDrawerWatchHistory: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDrawerWatchHistoryRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDrawerWatchHistoryKey, value)
        }
    val showDrawerWatchHistoryFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerWatchHistoryRequest)

    var showDrawerPlaylist: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPlaylistRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDrawerPlaylistKey, value)
        }
    val showDrawerPlaylistFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPlaylistRequest)

    var showDrawerSearch: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDrawerSearchRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDrawerSearchKey, value) }
    val showDrawerSearchFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerSearchRequest)

    var showDrawerUgc: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDrawerUgcRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDrawerUgcKey, value) }
    val showDrawerUgcFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerUgcRequest)

    var showDrawerPgc: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPgcRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDrawerPgcKey, value) }
    val showDrawerPgcFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPgcRequest)

    var doubleBackExitOnDrawer: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDoubleBackExitOnDrawerRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDoubleBackExitOnDrawerKey, value)
        }
    val doubleBackExitOnDrawerFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefDoubleBackExitOnDrawerRequest)

    var showDrawerPopular: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPopularRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDrawerPopularKey, value)
        }
    val showDrawerPopularFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerPopularRequest)

    var showDrawerDynamics: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDrawerDynamicsRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDrawerDynamicsKey, value)
        }
    val showDrawerDynamicsFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerDynamicsRequest)

    var httpRetryCount: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefHttpRetryCountRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefHttpRetryCountKey, value)
        }
    val httpRetryCountFlow: Flow<Int>
        get() = dsm.getPreferenceFlow(PrefKeys.prefHttpRetryCountRequest)

    var autoSaveCrashLog: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefAutoSaveCrashLogRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefAutoSaveCrashLogKey, value)
        }
    val autoSaveCrashLogFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefAutoSaveCrashLogRequest)

    var autoShowImeOnSearch: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefAutoShowImeOnSearchRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefAutoShowImeOnSearchKey, value)
        }
    val autoShowImeOnSearchFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefAutoShowImeOnSearchRequest)

    var showSearchHotwords: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowSearchHotwordsRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowSearchHotwordsKey, value)
        }
    val showSearchHotwordsFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowSearchHotwordsRequest)

    var keepDrawerExpanded: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefKeepDrawerExpandedRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefKeepDrawerExpandedKey, value)
        }
    val keepDrawerExpandedFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefKeepDrawerExpandedRequest)

    var hideDrawerWhenContentFocused: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefHideDrawerWhenContentFocusedRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefHideDrawerWhenContentFocusedKey, value)
        }
    val hideDrawerWhenContentFocusedFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefHideDrawerWhenContentFocusedRequest)

    var fallbackBackupCdnOn403: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefFallbackBackupCdnOn403Request).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefFallbackBackupCdnOn403Key, value)
        }
    val fallbackBackupCdnOn403Flow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefFallbackBackupCdnOn403Request)

    var useConsistentUserAgent: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefUseConsistentUserAgentRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefUseConsistentUserAgentKey, value)
        }
    val useConsistentUserAgentFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefUseConsistentUserAgentRequest)

    var visibleUgcDrawerTypes: Set<String>
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefVisibleUgcDrawerTypesRequest).first()
                .split(",").filter { it.isNotBlank() }.toSet()
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefVisibleUgcDrawerTypesKey,
                value.filter { it.isNotBlank() }.joinToString(",")
            )
        }
    val visibleUgcDrawerTypesFlow: Flow<Set<String>>
        get() = dsm.getPreferenceFlow(PrefKeys.prefVisibleUgcDrawerTypesRequest)
            .map { raw -> raw.split(",").filter { it.isNotBlank() }.toSet() }

    var showDrawerSubscriptions: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDrawerSubscriptionsRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDrawerSubscriptionsKey, value)
        }
    val showDrawerSubscriptionsFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDrawerSubscriptionsRequest)

    var directPlayOnCardClick: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDirectPlayOnCardClickRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDirectPlayOnCardClickKey, value)
        }
    val directPlayOnCardClickFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefDirectPlayOnCardClickRequest)

    var videoInfoAutoHideSeconds: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefVideoInfoAutoHideSecondsRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefVideoInfoAutoHideSecondsKey, value)
        }
    val videoInfoAutoHideSecondsFlow: Flow<Int>
        get() = dsm.getPreferenceFlow(PrefKeys.prefVideoInfoAutoHideSecondsRequest)

    var shortPressShowVideoInfo: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShortPressShowVideoInfoRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShortPressShowVideoInfoKey, value)
        }
    val shortPressShowVideoInfoFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShortPressShowVideoInfoRequest)
}

object PrefKeys {
    val prefIsLoginKey = booleanPreferencesKey("il")
    val prefUidKey = longPreferencesKey("uid")
    val prefSidKey = stringPreferencesKey("sid")
    val prefSessDataKey = stringPreferencesKey("sd")
    val prefBiliJctKey = stringPreferencesKey("bj")
    val prefUidCkMd5Key = stringPreferencesKey("ucm")
    val prefTokenExpiredDateKey = longPreferencesKey("ted")
    val prefDefaultQualityKey = intPreferencesKey("dq")
    val prefDefaultAudioKey = intPreferencesKey("da")
    val prefDefaultPlaySpeedKey = floatPreferencesKey("dps")
    val prefDefaultDanmakuSizeKey = intPreferencesKey("dds")
    val prefDefaultDanmakuScaleKey = floatPreferencesKey("dds2")
    val prefDefaultDanmakuTransparencyKey = intPreferencesKey("ddt")
    val prefDefaultDanmakuOpacityKey = floatPreferencesKey("ddo")
    val prefDefaultDanmakuEnabledKey = booleanPreferencesKey("dde")
    val prefDefaultDanmakuTypesKey = stringPreferencesKey("ddts")
    val prefDefaultDanmakuAreaKey = floatPreferencesKey("dda")
    val prefDefaultVideoCodecKey = intPreferencesKey("dvc")
    val prefEnabledFirebaseCollectionKey = booleanPreferencesKey("efc")
    val prefIncognitoModeKey = booleanPreferencesKey("im")
    val prefDefaultSubtitleFontSizeKey = intPreferencesKey("dsfs")
    val prefDefaultSubtitleBackgroundOpacityKey = floatPreferencesKey("dsbo")
    val prefDefaultSubtitleBottomPaddingKey = intPreferencesKey("dsbp")
    val prefShowFpsKey = booleanPreferencesKey("sf")
    val prefBuvidKey = stringPreferencesKey("random_buvid")
    val prefBuvid3Key = stringPreferencesKey("random_buvid3")
    val prefPlayerTypeKey = intPreferencesKey("pt")
    val prefDensityKey = floatPreferencesKey("density")
    val prefAlphaKey = booleanPreferencesKey("alpha")
    val prefAccessTokenKey = stringPreferencesKey("access_token")
    val prefRefreshTokenKey = stringPreferencesKey("refresh_token")
    val prefApiTypeKey = intPreferencesKey("api_type")
    val prefEnableProxyKey = booleanPreferencesKey("enable_proxy")
    val prefProxyHttpServerKey = stringPreferencesKey("proxy_http_server")
    val prefProxyGRPCServerKey = stringPreferencesKey("proxy_grpc_server")
    val prefLastVersionCodeKey = intPreferencesKey("last_version_code")
    val prefShowedRemoteControllerPanelDemoKey = booleanPreferencesKey("showed_rcpd")
    val prefPreferOfficialCdn = booleanPreferencesKey("prefer_official_cdn")
    val prefDefaultDanmakuMask = booleanPreferencesKey("prefer_enable_webmark")
    val prefEnableFfmpegAudioRenderer = booleanPreferencesKey("enable_ffmpeg_audio_renderer")
    val prefBlacklistUserKey = booleanPreferencesKey("blacklist_user")
    val prefThemeTypeKey = intPreferencesKey("theme_type")
    val prefPlayModeKey = intPreferencesKey("play_mode")
    val prefShowPlayerTopLeftInfoKey = booleanPreferencesKey("tv_show_player_top_left_info")
    val prefShowDrawerUserKey = booleanPreferencesKey("tv_show_drawer_user")
    val prefShowDrawerHomeKey = booleanPreferencesKey("tv_show_drawer_home")
    val prefShowDrawerWatchHistoryKey = booleanPreferencesKey("tv_show_drawer_watch_history")
    val prefShowDrawerPlaylistKey = booleanPreferencesKey("tv_show_drawer_playlist")
    val prefShowDrawerSearchKey = booleanPreferencesKey("tv_show_drawer_search")
    val prefShowDrawerUgcKey = booleanPreferencesKey("tv_show_drawer_ugc")
    val prefShowDrawerPgcKey = booleanPreferencesKey("tv_show_drawer_pgc")
    val prefDoubleBackExitOnDrawerKey = booleanPreferencesKey("tv_double_back_exit_on_drawer")
    val prefShowDrawerPopularKey = booleanPreferencesKey("tv_show_drawer_popular")
    val prefShowDrawerDynamicsKey = booleanPreferencesKey("tv_show_drawer_dynamics")
    val prefHttpRetryCountKey = intPreferencesKey("http_retry_count")
    val prefAutoSaveCrashLogKey = booleanPreferencesKey("auto_save_crash_log")
    val prefAutoShowImeOnSearchKey = booleanPreferencesKey("auto_show_ime_on_search")
    val prefShowSearchHotwordsKey = booleanPreferencesKey("show_search_hotwords")
    val prefKeepDrawerExpandedKey = booleanPreferencesKey("tv_keep_drawer_expanded")
    val prefHideDrawerWhenContentFocusedKey = booleanPreferencesKey("tv_hide_drawer_on_content")
    val prefFallbackBackupCdnOn403Key = booleanPreferencesKey("fallback_backup_cdn_on_403")
    val prefUseConsistentUserAgentKey = booleanPreferencesKey("use_consistent_user_agent")
    val prefVisibleUgcDrawerTypesKey = stringPreferencesKey("tv_drawer_ugc_visible_types")
    val prefShowDrawerSubscriptionsKey = booleanPreferencesKey("tv_show_drawer_subscriptions")
    val prefDirectPlayOnCardClickKey = booleanPreferencesKey("tv_direct_play_on_card_click")
    val prefVideoInfoAutoHideSecondsKey = intPreferencesKey("tv_video_info_auto_hide_seconds")
    val prefShortPressShowVideoInfoKey = booleanPreferencesKey("tv_short_press_show_video_info")

    val prefIsLoginRequest = PreferenceRequest(prefIsLoginKey, false)
    val prefUidRequest = PreferenceRequest(prefUidKey, 0)
    val prefSidRequest = PreferenceRequest(prefSidKey, "")
    val prefSessDataRequest = PreferenceRequest(prefSessDataKey, "")
    val prefBiliJctRequest = PreferenceRequest(prefBiliJctKey, "")
    val prefUidCkMd5Request = PreferenceRequest(prefUidCkMd5Key, "")
    val prefTokenExpiredDateRequest = PreferenceRequest(prefTokenExpiredDateKey, 0)
    val prefDefaultPlaySpeedRequest = PreferenceRequest(prefDefaultPlaySpeedKey, 1f)
    val prefDefaultQualityRequest = PreferenceRequest(prefDefaultQualityKey, Resolution.R1080P.code)
    val prefDefaultAudioRequest = PreferenceRequest(prefDefaultAudioKey, Audio.A192K.code)
    val prefDefaultDanmakuSizeRequest = PreferenceRequest(prefDefaultDanmakuSizeKey, 6)
    val prefDefaultDanmakuScaleRequest = PreferenceRequest(prefDefaultDanmakuScaleKey, 1f)
    val prefDefaultDanmakuTransparencyRequest =
        PreferenceRequest(prefDefaultDanmakuTransparencyKey, 0)
    val prefDefaultDanmakuOpacityRequest = PreferenceRequest(prefDefaultDanmakuOpacityKey, 1f)
    val prefDefaultDanmakuEnabledRequest = PreferenceRequest(prefDefaultDanmakuEnabledKey, false)
    val prefDefaultDanmakuTypesRequest =
        PreferenceRequest(prefDefaultDanmakuTypesKey, "")
    val prefDefaultDanmakuAreaRequest = PreferenceRequest(prefDefaultDanmakuAreaKey, 1f)
    val prefDefaultVideoCodecRequest =
        PreferenceRequest(prefDefaultVideoCodecKey, VideoCodec.AVC.ordinal)
    val prefEnabledFirebaseCollectionRequest =
        PreferenceRequest(prefEnabledFirebaseCollectionKey, false)
    val prefIncognitoModeRequest = PreferenceRequest(prefIncognitoModeKey, false)
    val prefDefaultSubtitleFontSizeRequest = PreferenceRequest(prefDefaultSubtitleFontSizeKey, 24)
    val prefDefaultSubtitleBackgroundOpacityRequest =
        PreferenceRequest(prefDefaultSubtitleBackgroundOpacityKey, 0.4f)
    val prefDefaultSubtitleBottomPaddingRequest =
        PreferenceRequest(prefDefaultSubtitleBottomPaddingKey, 12)
    val prefShowFpsRequest = PreferenceRequest(prefShowFpsKey, false)
    val prefBuvidRequest = PreferenceRequest(prefBuvidKey, "")
    val prefBuvid3Request = PreferenceRequest(prefBuvid3Key, "")
    val prefPlayerTypeRequest = PreferenceRequest(prefPlayerTypeKey, PlayerType.Media3.ordinal)
    val prefDensityRequest =
        PreferenceRequest(
            prefDensityKey,
            runCatching { BVApp.context.resources.displayMetrics.widthPixels / 960f }
                .getOrDefault(2f)
        )

    @Suppress("KotlinConstantConditions")
    val prefAlphaRequest = PreferenceRequest(prefAlphaKey, BuildConfig.BUILD_TYPE == "alpha")
    val prefAccessTokenRequest = PreferenceRequest(prefAccessTokenKey, "")
    val prefRefreshTokenRequest = PreferenceRequest(prefRefreshTokenKey, "")
    val prefApiTypeRequest = PreferenceRequest(prefApiTypeKey, 0)
    val prefEnabelProxyRequest = PreferenceRequest(prefEnableProxyKey, false)
    val prefProxyHttpServerRequest = PreferenceRequest(prefProxyHttpServerKey, "")
    val prefProxyGRPCServerRequest = PreferenceRequest(prefProxyGRPCServerKey, "")
    val prefLastVersionCodeRequest = PreferenceRequest(prefLastVersionCodeKey, 0)
    val prefShowedRemoteControllerPanelDemoRequest =
        PreferenceRequest(prefShowedRemoteControllerPanelDemoKey, false)
    val prefPreferOfficialCdnRequest = PreferenceRequest(prefPreferOfficialCdn, false)
    val prefDefaultDanmakuMaskRequest = PreferenceRequest(prefDefaultDanmakuMask, false)
    val prefEnableFfmpegEndererRequest = PreferenceRequest(prefEnableFfmpegAudioRenderer, false)
    val prefBlacklistUserRequest = PreferenceRequest(prefBlacklistUserKey, false)
    val prefThemeTypeRequest = PreferenceRequest(prefThemeTypeKey, ThemeType.Auto.ordinal)
    val prefPlayModeRequest = PreferenceRequest(prefPlayModeKey, PlayMode.Sequential.ordinal)
    val prefShowPlayerTopLeftInfoRequest = PreferenceRequest(prefShowPlayerTopLeftInfoKey, true)
    val prefShowDrawerUserRequest = PreferenceRequest(prefShowDrawerUserKey, true)
    val prefShowDrawerHomeRequest = PreferenceRequest(prefShowDrawerHomeKey, true)
    val prefShowDrawerWatchHistoryRequest = PreferenceRequest(prefShowDrawerWatchHistoryKey, true)
    val prefShowDrawerPlaylistRequest = PreferenceRequest(prefShowDrawerPlaylistKey, true)
    val prefShowDrawerSearchRequest = PreferenceRequest(prefShowDrawerSearchKey, true)
    val prefShowDrawerUgcRequest = PreferenceRequest(prefShowDrawerUgcKey, false)
    val prefShowDrawerPgcRequest = PreferenceRequest(prefShowDrawerPgcKey, false)
    val prefDoubleBackExitOnDrawerRequest = PreferenceRequest(prefDoubleBackExitOnDrawerKey, true)
    val prefShowDrawerPopularRequest = PreferenceRequest(prefShowDrawerPopularKey, false)
    val prefShowDrawerDynamicsRequest = PreferenceRequest(prefShowDrawerDynamicsKey, false)
    val prefHttpRetryCountRequest = PreferenceRequest(prefHttpRetryCountKey, 2)
    val prefAutoSaveCrashLogRequest = PreferenceRequest(prefAutoSaveCrashLogKey, true)
    val prefAutoShowImeOnSearchRequest = PreferenceRequest(prefAutoShowImeOnSearchKey, true)
    val prefShowSearchHotwordsRequest = PreferenceRequest(prefShowSearchHotwordsKey, false)
    val prefKeepDrawerExpandedRequest = PreferenceRequest(prefKeepDrawerExpandedKey, true)
    val prefHideDrawerWhenContentFocusedRequest = PreferenceRequest(prefHideDrawerWhenContentFocusedKey, false)
    val prefFallbackBackupCdnOn403Request = PreferenceRequest(prefFallbackBackupCdnOn403Key, true)
    val prefUseConsistentUserAgentRequest = PreferenceRequest(prefUseConsistentUserAgentKey, true)
    val prefVisibleUgcDrawerTypesRequest = PreferenceRequest(prefVisibleUgcDrawerTypesKey, "Douga")
    val prefShowDrawerSubscriptionsRequest = PreferenceRequest(prefShowDrawerSubscriptionsKey, true)
    val prefDirectPlayOnCardClickRequest = PreferenceRequest(prefDirectPlayOnCardClickKey, false)
    val prefVideoInfoAutoHideSecondsRequest = PreferenceRequest(prefVideoInfoAutoHideSecondsKey, 5)
    val prefShortPressShowVideoInfoRequest = PreferenceRequest(prefShortPressShowVideoInfoKey, false)
}