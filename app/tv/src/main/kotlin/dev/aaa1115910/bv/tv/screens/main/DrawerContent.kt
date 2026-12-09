package dev.aaa1115910.bv.tv.screens.main

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.rememberDrawerState
import coil.compose.AsyncImage
import dev.aaa1115910.bv.ui.theme.BVTheme
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.ifElse
import dev.aaa1115910.bv.util.isDpadRight
import dev.aaa1115910.bv.util.isKeyDown
import kotlinx.coroutines.delay

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DrawerContent(
    modifier: Modifier = Modifier,
    isExpanded: Boolean = true,
    isLogin: Boolean = false,
    avatar: String = "",
    username: String = "",
    drawerFocusRequester: FocusRequester = remember { FocusRequester() },
    focusDrawerTrigger: Int = 0,
    onDrawerFocusChanged: (Boolean) -> Unit = {},
    onHighlightedItemChanged: (DrawerItem) -> Unit = {},
    onTabMoving: (Boolean) -> Unit = {},
    onDrawerItemChanged: (DrawerItem) -> Unit = {},
    onDrawerItemRefresh: (DrawerItem) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onShowUserPanel: () -> Unit = {},
    onFocusToContent: () -> Unit = {},
    onLogin: () -> Unit = {}
) {
    var selectedItem by remember { mutableStateOf(DrawerItem.Home) }
    var highlightedItem by remember { mutableStateOf(DrawerItem.Home) }
    val centerFocusRequester = remember { FocusRequester() }
    val itemFocusRequesters = remember { DrawerItem.entries.associateWith { FocusRequester() } }
    var tabMoved by remember { mutableStateOf(true) }

    val showUser by Prefs.showDrawerUserFlow.collectAsState(initial = Prefs.showDrawerUser)
    val showHome by Prefs.showDrawerHomeFlow.collectAsState(initial = Prefs.showDrawerHome)
    val showPopular by Prefs.showDrawerPopularFlow.collectAsState(initial = Prefs.showDrawerPopular)
    val showDynamics by Prefs.showDrawerDynamicsFlow.collectAsState(initial = Prefs.showDrawerDynamics)
    val showWatchHistory by Prefs.showDrawerWatchHistoryFlow.collectAsState(initial = Prefs.showDrawerWatchHistory)
    val showPlaylist by Prefs.showDrawerPlaylistFlow.collectAsState(initial = Prefs.showDrawerPlaylist)
    val showSubscriptions by Prefs.showDrawerSubscriptionsFlow.collectAsState(initial = Prefs.showDrawerSubscriptions)
    val showSearch by Prefs.showDrawerSearchFlow.collectAsState(initial = Prefs.showDrawerSearch)
    val showUgc by Prefs.showDrawerUgcFlow.collectAsState(initial = Prefs.showDrawerUgc)
    val showPgc by Prefs.showDrawerPgcFlow.collectAsState(initial = Prefs.showDrawerPgc)
    val visibleUgcTypes by Prefs.visibleUgcDrawerTypesFlow.collectAsState(initial = Prefs.visibleUgcDrawerTypes)

    LaunchedEffect(focusDrawerTrigger) {
        if (focusDrawerTrigger > 0) {
            delay(50L)
            runCatching {
                itemFocusRequesters[highlightedItem]?.requestFocus()
                    ?: itemFocusRequesters[selectedItem]?.requestFocus()
                    ?: drawerFocusRequester.requestFocus()
            }
        }
    }

    var isFirstLaunch by remember { mutableStateOf(true) }

    LaunchedEffect(highlightedItem) {
        val isNetworkItem = highlightedItem.ugcType != null || highlightedItem in listOf(
            DrawerItem.Home,
            DrawerItem.Popular,
            DrawerItem.Dynamics,
            DrawerItem.UGC,
            DrawerItem.PGC
        )
        if (isFirstLaunch) {
            isFirstLaunch = false
            onHighlightedItemChanged(highlightedItem)
            onDrawerItemChanged(highlightedItem)
            tabMoved = true
            onTabMoving(false)
            return@LaunchedEffect
        }
        if (isNetworkItem) {
            tabMoved = false
            onTabMoving(true)
            delay(350L)
        }
        onHighlightedItemChanged(highlightedItem)
        onDrawerItemChanged(highlightedItem)
        tabMoved = true
        onTabMoving(false)
    }

    val drawerItemColors = ListItemDefaults.colors(
        selectedContainerColor = Color.White,
        selectedContentColor = Color.Black,
        focusedContainerColor = Color.White,
        focusedContentColor = Color.Black
    )
    val drawerItemShape = ListItemDefaults.shape(shape = RoundedCornerShape(50))

    Column(
        modifier = modifier
            .widthIn(max = 192.dp)
            .fillMaxHeight()
            .padding(12.dp)
            .focusProperties {
                enter = {
                    itemFocusRequesters[highlightedItem]
                        ?: itemFocusRequesters[selectedItem]
                        ?: FocusRequester.Default
                }
            }
            .focusGroup()
            .onFocusChanged { onDrawerFocusChanged(it.hasFocus) }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.isDpadRight()) {
                    if (keyEvent.isKeyDown()) {
                        if (tabMoved) onFocusToContent()
                        return@onPreviewKeyEvent true
                    }
                }
                false
            },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showUser) {
                ListItem(
                    modifier = Modifier
                        .focusRequester(itemFocusRequesters[DrawerItem.User]!!)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                highlightedItem = DrawerItem.User
                            }
                        },
                    onClick = {
                        if (isLogin) {
                            onShowUserPanel()
                        } else {
                            onLogin()
                        }
                    },
                    selected = highlightedItem == DrawerItem.User,
                    colors = drawerItemColors,
                    shape = drawerItemShape,
                    leadingContent = {
                        if (isLogin) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                colors = SurfaceDefaults.colors(
                                    containerColor = Color.Gray
                                )
                            ) {
                                AsyncImage(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    model = avatar,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds
                                )
                            }
                        } else {
                            Icon(
                                imageVector = DrawerItem.User.displayIcon,
                                contentDescription = null
                            )
                        }
                    },
                    headlineContent = {
                        if (isExpanded) {
                            Text(
                                modifier = Modifier
                                    .basicMarquee(),
                                text = if (isLogin) username
                                else DrawerItem.User.displayName,
                                maxLines = 1
                            )
                        }
                    }
                )
            }
            if (showSearch) {
                ListItem(
                    modifier = Modifier
                        .focusRequester(itemFocusRequesters[DrawerItem.Search]!!)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                selectedItem = DrawerItem.Search
                                highlightedItem = DrawerItem.Search
                            }
                        },
                    onClick = {
                        selectedItem = DrawerItem.Search
                        highlightedItem = DrawerItem.Search
                        onHighlightedItemChanged(DrawerItem.Search)
                        onDrawerItemChanged(DrawerItem.Search)
                        onSearchClick()
                    },
                    selected = highlightedItem == DrawerItem.Search,
                    colors = drawerItemColors,
                    shape = drawerItemShape,
                    leadingContent = {
                        Icon(
                            imageVector = DrawerItem.Search.displayIcon,
                            contentDescription = null
                        )
                    },
                    headlineContent = {
                        if (isExpanded) {
                            Text(text = DrawerItem.Search.displayName, maxLines = 1)
                        }
                    }
                )
            }
        }
        val visibleItems = listOfNotNull(
            DrawerItem.Home.takeIf { showHome },
            DrawerItem.Popular.takeIf { showPopular },
            DrawerItem.Dynamics.takeIf { showDynamics },
            DrawerItem.WatchHistory.takeIf { showWatchHistory },
            DrawerItem.Playlist.takeIf { showPlaylist },
            DrawerItem.Subscriptions.takeIf { showSubscriptions },
            DrawerItem.UGC.takeIf { showUgc },
            DrawerItem.PGC.takeIf { showPgc },
        ) + DrawerItem.entries.filter { it.ugcType != null && it.ugcType.name in visibleUgcTypes }
        val listState = rememberLazyListState()
        LaunchedEffect(visibleItems.size, highlightedItem) {
            if (highlightedItem == DrawerItem.Settings && visibleItems.isNotEmpty()) {
                listState.scrollToItem(visibleItems.lastIndex)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .focusRequester(drawerFocusRequester),
            verticalArrangement = Arrangement.Center
        ) {
            itemsIndexed(visibleItems, key = { _, item -> item }) { index, item ->
                ListItem(
                    modifier = Modifier
                        .focusRequester(itemFocusRequesters[item]!!)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                selectedItem = item
                                highlightedItem = item
                            }
                        }
                        .ifElse(
                            item == DrawerItem.Home || (!showHome && index == 0),
                            Modifier.focusRequester(centerFocusRequester)
                        ),
                    onClick = {
                        selectedItem = item
                        highlightedItem = item
                        onHighlightedItemChanged(item)
                        onDrawerItemChanged(item)
                        onDrawerItemRefresh(item)
                    },
                    selected = highlightedItem == item,
                    colors = drawerItemColors,
                    shape = drawerItemShape,
                    leadingContent = {
                        Icon(
                            imageVector = item.displayIcon,
                            contentDescription = null
                        )
                    },
                    headlineContent = {
                        if (isExpanded) {
                            Text(text = item.displayName, maxLines = 1)
                        }
                    }
                )
            }
        }
        ListItem(
            modifier = Modifier
                .focusRequester(itemFocusRequesters[DrawerItem.Settings]!!)
                .focusProperties {
                    up = visibleItems.lastOrNull()?.let { itemFocusRequesters[it] }
                        ?: FocusRequester.Default
                }
                .onFocusChanged {
                    if (it.hasFocus) {
                        highlightedItem = DrawerItem.Settings
                    }
                },
            onClick = onOpenSettings,
            selected = highlightedItem == DrawerItem.Settings,
            colors = drawerItemColors,
            shape = drawerItemShape,
            leadingContent = {
                Icon(
                    imageVector = DrawerItem.Settings.displayIcon,
                    contentDescription = null
                )
            },
            headlineContent = {
                if (isExpanded) {
                    Text(text = DrawerItem.Settings.displayName, maxLines = 1)
                }
            }
        )
    }
}

enum class DrawerItem(
    val displayName: String,
    val displayIcon: ImageVector,
    val ugcType: dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2? = null
) {
    User(displayName = "點擊登入", displayIcon = Icons.Default.AccountCircle),
    Search(displayName = "搜尋", displayIcon = Icons.Default.Search),
    Home(displayName = "首頁", displayIcon = Icons.Default.Home),
    Popular(displayName = "熱門", displayIcon = Icons.Default.LocalFireDepartment),
    Dynamics(displayName = "動態", displayIcon = Icons.Default.Subscriptions),
    WatchHistory(displayName = "觀看記錄", displayIcon = Icons.Default.History),
    Playlist(displayName = "播放清單", displayIcon = Icons.AutoMirrored.Rounded.PlaylistPlay),
    Subscriptions(displayName = "訂閱清單", displayIcon = Icons.Default.Subscriptions),
    UGC(displayName = "UGC", displayIcon = Icons.Default.OndemandVideo),
    PGC(displayName = "PGC", displayIcon = Icons.Default.Movie),
    UgcDouga("動畫", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Douga),
    UgcGame("遊戲", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Game),
    UgcKichiku("鬼畜", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Kichiku),
    UgcMusic("音樂", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Music),
    UgcDance("舞蹈", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Dance),
    UgcCinephile("影視", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Cinephile),
    UgcEnt("娛樂", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Ent),
    UgcKnowledge("知識", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Knowledge),
    UgcTech("科技數碼", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Tech),
    UgcInformation("資訊", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Information),
    UgcFood("美食", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Food),
    UgcShortPlay("小劇場", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Shortplay),
    UgcCar("汽車", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Car),
    UgcFashion("時尚美妝", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Fashion),
    UgcSports("體育運動", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Sports),
    UgcAnimal("動物", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Animal),
    UgcVlog("VLOG", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Vlog),
    UgcPainting("繪畫", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Painting),
    UgcAi("人工智能", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Ai),
    UgcHome("家裝房產", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Home),
    UgcOutdoors("戶外潮流", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Outdoors),
    UgcGym("健身", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Gym),
    UgcHandmake("手工", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Handmake),
    UgcTravel("旅遊出行", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Travel),
    UgcRural("三農", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Rural),
    UgcParenting("親子", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Parenting),
    UgcHealth("健康", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Health),
    UgcEmotion("情感", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Emotion),
    UgcLifeJoy("生活興趣", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.LifeJoy),
    UgcLifeExperience("生活經驗", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.LifeExperience),
    UgcMysticism("玄學", Icons.Default.OndemandVideo, dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Mysticism),
    Settings(displayName = "設定", displayIcon = Icons.Default.Settings);
}

@Preview(device = "id:tv_1080p")
@Composable
private fun DrawerContentClosedPreview() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    BVTheme {
        NavigationDrawer(
            drawerContent = {
                DrawerContent()
            },
            drawerState = drawerState
        ) { }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun DrawerContentOpenPreview() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Open)
    BVTheme {
        NavigationDrawer(
            drawerContent = {
                DrawerContent()
            },
            drawerState = drawerState
        ) { }
    }
}