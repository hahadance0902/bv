package dev.aaa1115910.bv.tv.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.rememberDrawerState
import dev.aaa1115910.bv.R
import dev.aaa1115910.bv.tv.component.LoadingTip
import dev.aaa1115910.bv.tv.component.UserPanel
import dev.aaa1115910.bv.tv.activities.settings.SettingsActivity
import dev.aaa1115910.bv.tv.activities.user.FavoriteActivity
import dev.aaa1115910.bv.tv.activities.user.FollowingSeasonActivity
import dev.aaa1115910.bv.tv.activities.user.HistoryActivity
import dev.aaa1115910.bv.tv.activities.user.LoginActivity
import dev.aaa1115910.bv.tv.activities.user.ToViewActivity
import dev.aaa1115910.bv.tv.activities.user.UserInfoActivity
import dev.aaa1115910.bv.tv.screens.main.DrawerContent
import dev.aaa1115910.bv.tv.screens.main.DrawerItem
import dev.aaa1115910.bv.tv.screens.main.DynamicsContent
import dev.aaa1115910.bv.tv.screens.main.HomeContent
import dev.aaa1115910.bv.tv.screens.main.PlaylistScreen
import dev.aaa1115910.bv.tv.screens.main.PopularContent
import dev.aaa1115910.bv.tv.screens.main.SubscriptionScreen
import dev.aaa1115910.bv.tv.screens.main.WatchHistoryScreen
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.tv.screens.main.PgcContent
import dev.aaa1115910.bv.tv.screens.main.StandaloneUgcContent
import dev.aaa1115910.bv.tv.screens.main.UgcContent
import dev.aaa1115910.bv.tv.screens.search.SearchInputScreen
import dev.aaa1115910.bv.util.fException
import dev.aaa1115910.bv.util.fInfo
import dev.aaa1115910.bv.util.toast
import dev.aaa1115910.bv.viewmodel.UserViewModel
import dev.aaa1115910.bv.viewmodel.home.DynamicViewModel
import dev.aaa1115910.bv.viewmodel.home.PopularViewModel
import dev.aaa1115910.bv.viewmodel.home.RecommendViewModel
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.androidx.compose.koinViewModel

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    recommendViewModel: RecommendViewModel = koinViewModel(),
    popularViewModel: PopularViewModel = koinViewModel(),
    dynamicViewModel: DynamicViewModel = koinViewModel(),
    userViewModel: UserViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val logger = KotlinLogging.logger("MainScreen")
    var showUserPanel by remember { mutableStateOf(false) }
    var lastPressBack: Long by remember { mutableLongStateOf(0L) }
    var highlightedDrawerItem by remember { mutableStateOf(DrawerItem.Home) }
    var selectedDrawerItem by remember { mutableStateOf(DrawerItem.Home) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val mainFocusRequester = remember { FocusRequester() }
    val popularFocusRequester = remember { FocusRequester() }
    val dynamicsFocusRequester = remember { FocusRequester() }
    val ugcFocusRequester = remember { FocusRequester() }
    val pgcFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val watchHistoryFocusRequester = remember { FocusRequester() }
    val playlistFocusRequester = remember { FocusRequester() }
    val subscriptionsFocusRequester = remember { FocusRequester() }
    val drawerFocusRequester = remember { FocusRequester() }
    val ugcDrawerFocusRequesters = remember {
        DrawerItem.entries.filter { it.ugcType != null }.associateWith { FocusRequester() }
    }
    var isDrawerFocused by remember { mutableStateOf(false) }
    var isTabMoving by remember { mutableStateOf(false) }
    var focusDrawerTrigger by remember { mutableIntStateOf(0) }
    var searchInputFocusTrigger by remember { mutableIntStateOf(0) }
    var visitedScreens by remember { mutableStateOf(emptySet<DrawerItem>()) }
    var refreshCounters by remember { mutableStateOf(emptyMap<DrawerItem, Int>()) }
    val keepDrawerExpanded by Prefs.keepDrawerExpandedFlow.collectAsState(Prefs.keepDrawerExpanded)
    val hideDrawerWhenContentFocused by Prefs.hideDrawerWhenContentFocusedFlow.collectAsState(
        Prefs.hideDrawerWhenContentFocused
    )

    val handleBack = {
        val shouldFocusDrawer = (highlightedDrawerItem == DrawerItem.Search && !isDrawerFocused) ||
                (Prefs.doubleBackExitOnDrawer && !isDrawerFocused)
        if (shouldFocusDrawer) {
            focusDrawerTrigger++
        } else {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastPressBack < 1000 * 3) {
                logger.fInfo { "Exiting bug video" }
                (context as Activity).finish()
            } else {
                lastPressBack = currentTime
                R.string.home_press_back_again_to_exit.toast(context)
            }
        }
    }

    val onFocusToContent: () -> Unit = {
        runCatching {
            when (selectedDrawerItem) {
                DrawerItem.Home -> mainFocusRequester.requestFocus()
                DrawerItem.Popular -> popularFocusRequester.requestFocus()
                DrawerItem.Dynamics -> dynamicsFocusRequester.requestFocus()
                DrawerItem.WatchHistory -> watchHistoryFocusRequester.requestFocus()
                DrawerItem.Playlist -> playlistFocusRequester.requestFocus()
                DrawerItem.Subscriptions -> subscriptionsFocusRequester.requestFocus()
                DrawerItem.UGC -> ugcFocusRequester.requestFocus()
                DrawerItem.PGC -> pgcFocusRequester.requestFocus()
                DrawerItem.Search -> searchFocusRequester.requestFocus()
                else -> {
                    if (selectedDrawerItem.ugcType != null) {
                        ugcDrawerFocusRequesters[selectedDrawerItem]?.requestFocus()
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        focusDrawerTrigger++
    }

    BackHandler {
        handleBack()
    }

    val drawerContentLambda: @Composable (Boolean) -> Unit = { isExpanded ->
        DrawerContent(
            isExpanded = isExpanded,
            isLogin = userViewModel.isLogin,
            avatar = userViewModel.face,
            username = userViewModel.username,
            drawerFocusRequester = drawerFocusRequester,
            focusDrawerTrigger = focusDrawerTrigger,
            onDrawerFocusChanged = { isDrawerFocused = it },
            onHighlightedItemChanged = { highlightedDrawerItem = it },
            onTabMoving = { isTabMoving = it },
            onDrawerItemChanged = { item ->
                selectedDrawerItem = item
                if (item != DrawerItem.User && item != DrawerItem.Settings && item !in visitedScreens) {
                    visitedScreens = visitedScreens + item
                }
            },
            onDrawerItemRefresh = { item ->
                when (item) {
                    DrawerItem.Home -> {
                        recommendViewModel.clearData()
                        refreshCounters = refreshCounters + (item to ((refreshCounters[item] ?: 0) + 1))
                    }
                    DrawerItem.Popular -> {
                        popularViewModel.clearData()
                        refreshCounters = refreshCounters + (item to ((refreshCounters[item] ?: 0) + 1))
                    }
                    DrawerItem.Dynamics -> {
                        dynamicViewModel.clearVideoData()
                        refreshCounters = refreshCounters + (item to ((refreshCounters[item] ?: 0) + 1))
                    }
                    DrawerItem.UGC, DrawerItem.PGC -> {
                        refreshCounters = refreshCounters + (item to ((refreshCounters[item] ?: 0) + 1))
                    }
                    else -> {
                        if (item.ugcType != null) {
                            refreshCounters = refreshCounters + (item to ((refreshCounters[item] ?: 0) + 1))
                        }
                    }
                }
            },
            onSearchClick = {
                searchInputFocusTrigger++
            },
            onOpenSettings = {
                context.startActivity(Intent(context, SettingsActivity::class.java))
            },
            onShowUserPanel = {
                showUserPanel = true
            },
            onFocusToContent = onFocusToContent,
            onLogin = {
                context.startActivity(Intent(context, LoginActivity::class.java))
            }
        )
    }

    val mainBodyLambda: @Composable () -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val isNoContentDrawerItem = highlightedDrawerItem == DrawerItem.User ||
                    highlightedDrawerItem == DrawerItem.Settings
            val activeScreen = if (isNoContentDrawerItem) null else selectedDrawerItem

            visitedScreens.forEach { screen ->
                val isActive = screen == activeScreen && !isTabMoving
                val keyCounter = if (screen == DrawerItem.UGC || screen == DrawerItem.PGC || screen.ugcType != null) 0 else (refreshCounters[screen] ?: 0)
                androidx.compose.runtime.key(screen, keyCounter) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (isActive) 1f else 0f)
                            .drawWithContent { if (isActive) drawContent() }
                            .focusProperties { canFocus = isActive }
                    ) {
                        when (screen) {
                            DrawerItem.Home -> HomeContent(navFocusRequester = mainFocusRequester)
                            DrawerItem.Popular -> PopularContent(navFocusRequester = popularFocusRequester)
                            DrawerItem.Dynamics -> DynamicsContent(navFocusRequester = dynamicsFocusRequester)
                            DrawerItem.WatchHistory -> WatchHistoryScreen(defaultFocusRequester = watchHistoryFocusRequester)
                            DrawerItem.Playlist -> PlaylistScreen(
                                defaultFocusRequester = playlistFocusRequester,
                                isActive = isActive
                            )
                            DrawerItem.Subscriptions -> SubscriptionScreen(
                                defaultFocusRequester = subscriptionsFocusRequester
                            )
                            DrawerItem.UGC -> UgcContent(
                                navFocusRequester = ugcFocusRequester,
                                refreshTrigger = refreshCounters[DrawerItem.UGC] ?: 0
                            )
                            DrawerItem.PGC -> PgcContent(
                                navFocusRequester = pgcFocusRequester,
                                refreshTrigger = refreshCounters[DrawerItem.PGC] ?: 0
                            )
                            DrawerItem.Search -> SearchInputScreen(
                                defaultFocusRequester = searchFocusRequester,
                                focusInputTrigger = searchInputFocusTrigger,
                                onBackToDrawer = { focusDrawerTrigger++ }
                            )
                            else -> {
                                val ugcType = screen.ugcType
                                if (ugcType != null) {
                                    StandaloneUgcContent(
                                        ugcType = ugcType,
                                        navFocusRequester = ugcDrawerFocusRequesters[screen]!!,
                                        refreshTrigger = refreshCounters[screen] ?: 0
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isTabMoving && !isNoContentDrawerItem) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingTip()
                }
            }

            AnimatedVisibility(
                visible = showUserPanel,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    AnimatedVisibility(
                        modifier = Modifier
                            .align(Alignment.Center),
                        visible = showUserPanel,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut()
                    ) {
                        UserPanel(
                            modifier = Modifier
                                .padding(12.dp),
                            username = userViewModel.username,
                            face = userViewModel.face,
                            onHide = { showUserPanel = false },
                            onGoMy = {
                                context.startActivity(Intent(context, UserInfoActivity::class.java))
                            },
                            onGoHistory = {
                                context.startActivity(Intent(context, HistoryActivity::class.java))
                            },
                            onGoFavorite = {
                                context.startActivity(Intent(context, FavoriteActivity::class.java))
                            },
                            onGoFollowing = {
                                context.startActivity(
                                    Intent(
                                        context,
                                        FollowingSeasonActivity::class.java
                                    )
                                )
                            },
                            onGoLater = {
                                context.startActivity(Intent(context, ToViewActivity::class.java))
                            }
                        )
                    }
                }
            }
        }
    }

    if (hideDrawerWhenContentFocused) {
        val drawerProgress by animateFloatAsState(
            targetValue = if (isDrawerFocused) 1f else 0f,
            animationSpec = tween(durationMillis = 160),
            label = "drawer slide progress"
        )
        Box(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                mainBodyLambda()
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(192.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = -size.width * (1f - drawerProgress)
                        alpha = drawerProgress
                    },
                colors = SurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                drawerContentLambda(true)
            }
        }
    } else if (keepDrawerExpanded) {
        Row(
            modifier = modifier.fillMaxSize()
        ) {
            Surface(
                modifier = Modifier.fillMaxHeight(),
                colors = SurfaceDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                drawerContentLambda(true)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                mainBodyLambda()
            }
        }
    } else {
        NavigationDrawer(
            modifier = modifier,
            drawerContent = { drawerValue ->
                drawerContentLambda(drawerValue == DrawerValue.Open)
            },
            drawerState = drawerState,
            content = mainBodyLambda
        )
    }
}
