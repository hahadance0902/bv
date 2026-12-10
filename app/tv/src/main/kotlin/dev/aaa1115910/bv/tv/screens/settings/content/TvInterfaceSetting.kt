package dev.aaa1115910.bv.tv.screens.settings.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import dev.aaa1115910.bv.tv.component.TvAlertDialog
import dev.aaa1115910.bv.tv.component.settings.SettingListItem
import dev.aaa1115910.bv.tv.component.settings.SettingSwitchListItem
import dev.aaa1115910.bv.tv.screens.settings.SettingsMenuNavItem
import dev.aaa1115910.bv.util.Prefs

@Composable
fun TvInterfaceSetting(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val showPlayerTopLeftInfo by Prefs.showPlayerTopLeftInfoFlow.collectAsState(Prefs.showPlayerTopLeftInfo)
    val doubleBackExitOnDrawer by Prefs.doubleBackExitOnDrawerFlow.collectAsState(Prefs.doubleBackExitOnDrawer)
    val keepDrawerExpanded by Prefs.keepDrawerExpandedFlow.collectAsState(Prefs.keepDrawerExpanded)
    val hideDrawerWhenContentFocused by Prefs.hideDrawerWhenContentFocusedFlow.collectAsState(Prefs.hideDrawerWhenContentFocused)
    val autoShowImeOnSearch by Prefs.autoShowImeOnSearchFlow.collectAsState(Prefs.autoShowImeOnSearch)
    val showSearchHotwords by Prefs.showSearchHotwordsFlow.collectAsState(Prefs.showSearchHotwords)
    val directPlayOnCardClick by Prefs.directPlayOnCardClickFlow.collectAsState(Prefs.directPlayOnCardClick)
    val videoInfoAutoHideSeconds by Prefs.videoInfoAutoHideSecondsFlow.collectAsState(Prefs.videoInfoAutoHideSeconds)
    val shortPressShowVideoInfo by Prefs.shortPressShowVideoInfoFlow.collectAsState(Prefs.shortPressShowVideoInfo)
    var showDrawerVisibilityDialog by remember { mutableStateOf(false) }

    val autoHideOptions = listOf(3, 5, 8, 10, 15, 0)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = SettingsMenuNavItem.TvInterface.getDisplayName(context),
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SettingSwitchListItem(
                        title = "顯示播放左上方影片資訊",
                        supportText = "播放影片時在左上方顯示半透明背景的影片資訊",
                        checked = showPlayerTopLeftInfo,
                        onCheckedChange = { Prefs.showPlayerTopLeftInfo = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "短按確認鍵顯示影片資訊畫面",
                        supportText = "開啟後，播放影片時短按確認鍵將改為顯示影片資訊與操作按鈕畫面，而非直接暫停/播放",
                        checked = shortPressShowVideoInfo,
                        onCheckedChange = { Prefs.shortPressShowVideoInfo = it }
                    )
                }
                item {
                    val currentLabel = if (videoInfoAutoHideSeconds <= 0) "不自動隱藏" else "${videoInfoAutoHideSeconds} 秒"
                    SettingListItem(
                        title = "影片資訊畫面自動隱藏時間（$currentLabel）",
                        supportText = "點擊可切換影片資訊畫面的自動隱藏秒數",
                        onClick = {
                            val idx = autoHideOptions.indexOf(videoInfoAutoHideSeconds)
                            val next = autoHideOptions[(idx + 1) % autoHideOptions.size]
                            Prefs.videoInfoAutoHideSeconds = next
                        }
                    )
                }
                item {
                    SettingListItem(
                        title = "左側工具列顯示項目",
                        supportText = "勾選左側工具列要顯示或隱藏的項目（含點擊登入）",
                        onClick = { showDrawerVisibilityDialog = true }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "左側工具列維持展開",
                        supportText = "開啟後，左側工具列將固定維持展開，焦點在工具列與內容間切換時不播放展開縮小動畫",
                        checked = keepDrawerExpanded,
                        onCheckedChange = { Prefs.keepDrawerExpanded = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "點擊首頁 / UGC 縮圖直接播放",
                        supportText = "開啟後，點擊首頁與 UGC 影片縮圖將直接進入播放畫面，不先開啟影片資訊頁面",
                        checked = directPlayOnCardClick,
                        onCheckedChange = { Prefs.directPlayOnCardClick = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "焦點移至右側內容時隱藏左側工具列",
                        supportText = "開啟後，從左側工具列往右移動到右側內容區時，左側工具列會向左收合至完全隱藏",
                        checked = hideDrawerWhenContentFocused,
                        onCheckedChange = { Prefs.hideDrawerWhenContentFocused = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "焦點在左側工具列時連按兩次 Back 退出",
                        supportText = "開啟後，於內容區按 Back 會先退回左側工具列，在工具列連按兩次 Back 才退出",
                        checked = doubleBackExitOnDrawer,
                        onCheckedChange = { Prefs.doubleBackExitOnDrawer = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "點選搜尋時自動彈出輸入法鍵盤",
                        supportText = "點擊左側工具列的搜尋按鈕進入搜尋輸入框時，自動開啟軟體鍵盤",
                        checked = autoShowImeOnSearch,
                        onCheckedChange = { Prefs.autoShowImeOnSearch = it }
                    )
                }
                item {
                    SettingSwitchListItem(
                        title = "搜尋頁面顯示 Bilibili 熱搜",
                        supportText = "關閉時進入搜尋頁面不讀取熱搜，可加速切換顯示搜尋頁面",
                        checked = showSearchHotwords,
                        onCheckedChange = { Prefs.showSearchHotwords = it }
                    )
                }
            }
        }
    }

    if (showDrawerVisibilityDialog) {
        DrawerVisibilityDialog(
            onDismiss = { showDrawerVisibilityDialog = false }
        )
    }
}

@Composable
private fun DrawerVisibilityDialog(
    onDismiss: () -> Unit
) {
    val showUser by Prefs.showDrawerUserFlow.collectAsState(Prefs.showDrawerUser)
    val showSearch by Prefs.showDrawerSearchFlow.collectAsState(Prefs.showDrawerSearch)
    val showHome by Prefs.showDrawerHomeFlow.collectAsState(Prefs.showDrawerHome)
    val showPopular by Prefs.showDrawerPopularFlow.collectAsState(Prefs.showDrawerPopular)
    val showDynamics by Prefs.showDrawerDynamicsFlow.collectAsState(Prefs.showDrawerDynamics)
    val showWatchHistory by Prefs.showDrawerWatchHistoryFlow.collectAsState(Prefs.showDrawerWatchHistory)
    val showPlaylist by Prefs.showDrawerPlaylistFlow.collectAsState(Prefs.showDrawerPlaylist)
    val showSubscriptions by Prefs.showDrawerSubscriptionsFlow.collectAsState(Prefs.showDrawerSubscriptions)
    val showUgc by Prefs.showDrawerUgcFlow.collectAsState(Prefs.showDrawerUgc)
    val showPgc by Prefs.showDrawerPgcFlow.collectAsState(Prefs.showDrawerPgc)
    val visibleUgcTypes by Prefs.visibleUgcDrawerTypesFlow.collectAsState(Prefs.visibleUgcDrawerTypes)

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
        kotlinx.coroutines.delay(50)
        runCatching { focusRequester.requestFocus() }
    }

    val baseItems = listOf(
        Triple("點擊登入", showUser) { v: Boolean -> Prefs.showDrawerUser = v },
        Triple("搜尋", showSearch) { v: Boolean -> Prefs.showDrawerSearch = v },
        Triple("首頁", showHome) { v: Boolean -> Prefs.showDrawerHome = v },
        Triple("熱門", showPopular) { v: Boolean -> Prefs.showDrawerPopular = v },
        Triple("動態", showDynamics) { v: Boolean -> Prefs.showDrawerDynamics = v },
        Triple("觀看記錄", showWatchHistory) { v: Boolean -> Prefs.showDrawerWatchHistory = v },
        Triple("播放清單", showPlaylist) { v: Boolean -> Prefs.showDrawerPlaylist = v },
        Triple("訂閱清單", showSubscriptions) { v: Boolean -> Prefs.showDrawerSubscriptions = v },
        Triple("UGC", showUgc) { v: Boolean -> Prefs.showDrawerUgc = v },
        Triple("PGC", showPgc) { v: Boolean -> Prefs.showDrawerPgc = v },
    )
    val ugcItems = dev.aaa1115910.bv.tv.component.UgcTopNavItem.entries.map { navItem ->
        val ugcType = navItem.ugcType
        val name = navItem.getDisplayName(context)
        val checked = ugcType.name in visibleUgcTypes
        Triple("UGC：$name", checked) { v: Boolean ->
            Prefs.visibleUgcDrawerTypes = if (v) {
                visibleUgcTypes + ugcType.name
            } else {
                visibleUgcTypes - ugcType.name
            }
        }
    }
    val items = baseItems + ugcItems

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "左側工具列顯示項目") },
        text = {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items.size) { index ->
                    val (label, checked, onChanged) = items[index]
                    ListItem(
                        modifier = if (index == 0) Modifier.focusRequester(focusRequester) else Modifier,
                        selected = checked,
                        onClick = { onChanged(!checked) },
                        headlineContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null
                                )
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "完成")
            }
        }
    )
}
