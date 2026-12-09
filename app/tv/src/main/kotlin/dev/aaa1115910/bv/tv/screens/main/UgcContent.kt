package dev.aaa1115910.bv.tv.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import dev.aaa1115910.bv.tv.component.TopNav
import dev.aaa1115910.bv.tv.component.UgcTopNavItem
import dev.aaa1115910.bv.tv.screens.main.ugc.AiContent
import dev.aaa1115910.bv.tv.screens.main.ugc.AnimalContent
import dev.aaa1115910.bv.tv.screens.main.ugc.CarContent
import dev.aaa1115910.bv.tv.screens.main.ugc.CinephileContent
import dev.aaa1115910.bv.tv.screens.main.ugc.DanceContent
import dev.aaa1115910.bv.tv.screens.main.ugc.DougaContent
import dev.aaa1115910.bv.tv.screens.main.ugc.EmotionContent
import dev.aaa1115910.bv.tv.screens.main.ugc.EntContent
import dev.aaa1115910.bv.tv.screens.main.ugc.FashionContent
import dev.aaa1115910.bv.tv.screens.main.ugc.FoodContent
import dev.aaa1115910.bv.tv.screens.main.ugc.GameContent
import dev.aaa1115910.bv.tv.screens.main.ugc.GymContent
import dev.aaa1115910.bv.tv.screens.main.ugc.HandmakeContent
import dev.aaa1115910.bv.tv.screens.main.ugc.HealthContent
import dev.aaa1115910.bv.tv.screens.main.ugc.HomeContent
import dev.aaa1115910.bv.tv.screens.main.ugc.InformationContent
import dev.aaa1115910.bv.tv.screens.main.ugc.KichikuContent
import dev.aaa1115910.bv.tv.screens.main.ugc.KnowledgeContent
import dev.aaa1115910.bv.tv.screens.main.ugc.LifeExperienceContent
import dev.aaa1115910.bv.tv.screens.main.ugc.LifeJoyContent
import dev.aaa1115910.bv.tv.screens.main.ugc.MusicContent
import dev.aaa1115910.bv.tv.screens.main.ugc.MysticismContent
import dev.aaa1115910.bv.tv.screens.main.ugc.OutdoorsContent
import dev.aaa1115910.bv.tv.screens.main.ugc.PaintingContent
import dev.aaa1115910.bv.tv.screens.main.ugc.ParentingContent
import dev.aaa1115910.bv.tv.screens.main.ugc.RuralContent
import dev.aaa1115910.bv.tv.screens.main.ugc.ShortPlayContent
import dev.aaa1115910.bv.tv.screens.main.ugc.SportsContent
import dev.aaa1115910.bv.tv.screens.main.ugc.TechContent
import dev.aaa1115910.bv.tv.screens.main.ugc.TravelContent
import dev.aaa1115910.bv.tv.screens.main.ugc.VlogContent
import dev.aaa1115910.bv.util.fInfo
import dev.aaa1115910.bv.util.requestFocus
import dev.aaa1115910.bv.viewmodel.ugc.UgcAiViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcAnimalViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcCarViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcCinephileViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcDanceViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcDougaViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcEmotionViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcEntViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcFashionViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcFoodViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcGameViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcGymViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcHandmakeViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcHealthViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcHomeViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcInformationViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcKichikuViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcKnowledgeViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcLifeExperienceViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcLifeJoyViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcMusicViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcMysticismViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcOutdoorsViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcPaintingViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcParentingViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcRuralViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcShortplayViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcSportsViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcTechViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcTravelViewModel
import dev.aaa1115910.bv.viewmodel.ugc.UgcVlogViewModel
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun UgcContent(
    modifier: Modifier = Modifier,
    navFocusRequester: FocusRequester,
    refreshTrigger: Int = 0
) {
    val scope = rememberCoroutineScope()
    val logger = KotlinLogging.logger("UgcContent")

    val listStates = remember { mutableMapOf<UgcTopNavItem, androidx.compose.foundation.lazy.LazyListState>() }
    fun stateFor(tab: UgcTopNavItem) = listStates.getOrPut(tab) { androidx.compose.foundation.lazy.LazyListState() }

    var selectedTab by remember { mutableStateOf(UgcTopNavItem.Douga) }
    var focusOnContent by remember { mutableStateOf(false) }
    var isReady by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            refreshKey++
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.yield()
        isReady = true
    }

    BackHandler(focusOnContent) {
        logger.fInfo { "onFocusBackToNav" }
        navFocusRequester.requestFocus(scope)
        // scroll to top
        scope.launch(Dispatchers.Main) {
            stateFor(selectedTab).animateScrollToItem(0)
        }
    }

    if (!isReady) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            dev.aaa1115910.bv.tv.component.LoadingTip()
        }
        return
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopNav(
                focusRequester = navFocusRequester,
                items = UgcTopNavItem.entries,
                isLargePadding = !focusOnContent,
                onSelectedChanged = { nav ->
                    selectedTab = nav as UgcTopNavItem
                },
                onClick = { _ ->
                    refreshKey++
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .onFocusChanged { focusOnContent = it.hasFocus }
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                dev.aaa1115910.bv.tv.screens.main.ugc.LocalUgcRefreshKey provides refreshKey
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    label = "ugc animated content",
                    transitionSpec = {
                        val coefficient = 10
                        if (targetState.ordinal < initialState.ordinal) {
                            fadeIn() + slideInHorizontally { -it / coefficient } togetherWith
                                    fadeOut() + slideOutHorizontally { it / coefficient }
                        } else {
                            fadeIn() + slideInHorizontally { it / coefficient } togetherWith
                                    fadeOut() + slideOutHorizontally { -it / coefficient }
                        }
                    }
                ) { screen ->
                    val state = stateFor(screen)
                    when (screen) {
                        UgcTopNavItem.Douga -> DougaContent(lazyListState = state)
                        UgcTopNavItem.Game -> GameContent(lazyListState = state)
                        UgcTopNavItem.Kichiku -> KichikuContent(lazyListState = state)
                        UgcTopNavItem.Music -> MusicContent(lazyListState = state)
                        UgcTopNavItem.Dance -> DanceContent(lazyListState = state)
                        UgcTopNavItem.Cinephile -> CinephileContent(lazyListState = state)
                        UgcTopNavItem.Ent -> EntContent(lazyListState = state)
                        UgcTopNavItem.Knowledge -> KnowledgeContent(lazyListState = state)
                        UgcTopNavItem.Tech -> TechContent(lazyListState = state)
                        UgcTopNavItem.Information -> InformationContent(lazyListState = state)
                        UgcTopNavItem.Food -> FoodContent(lazyListState = state)
                        UgcTopNavItem.ShortPlay -> ShortPlayContent(lazyListState = state)
                        UgcTopNavItem.Car -> CarContent(lazyListState = state)
                        UgcTopNavItem.Fashion -> FashionContent(lazyListState = state)
                        UgcTopNavItem.Sports -> SportsContent(lazyListState = state)
                        UgcTopNavItem.Animal -> AnimalContent(lazyListState = state)
                        UgcTopNavItem.Vlog -> VlogContent(lazyListState = state)
                        UgcTopNavItem.Painting -> PaintingContent(lazyListState = state)
                        UgcTopNavItem.Ai -> AiContent(lazyListState = state)
                        UgcTopNavItem.Home -> HomeContent(lazyListState = state)
                        UgcTopNavItem.Outdoors -> OutdoorsContent(lazyListState = state)
                        UgcTopNavItem.Gym -> GymContent(lazyListState = state)
                        UgcTopNavItem.Handmake -> HandmakeContent(lazyListState = state)
                        UgcTopNavItem.Travel -> TravelContent(lazyListState = state)
                        UgcTopNavItem.Rural -> RuralContent(lazyListState = state)
                        UgcTopNavItem.Parenting -> ParentingContent(lazyListState = state)
                        UgcTopNavItem.Health -> HealthContent(lazyListState = state)
                        UgcTopNavItem.Emotion -> EmotionContent(lazyListState = state)
                        UgcTopNavItem.LifeJoy -> LifeJoyContent(lazyListState = state)
                        UgcTopNavItem.LifeExperience -> LifeExperienceContent(lazyListState = state)
                        UgcTopNavItem.Mysticism -> MysticismContent(lazyListState = state)
                    }
                }
            }
        }
    }
}

@Composable
fun StandaloneUgcContent(
    modifier: Modifier = Modifier,
    ugcType: dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2,
    navFocusRequester: FocusRequester,
    refreshTrigger: Int = 0
) {
    val lazyListState = rememberLazyListState()
    val ugcViewModel: dev.aaa1115910.bv.viewmodel.ugc.UgcViewModel = when (ugcType) {
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Douga -> koinViewModel<UgcDougaViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Game -> koinViewModel<UgcGameViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Kichiku -> koinViewModel<UgcKichikuViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Music -> koinViewModel<UgcMusicViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Dance -> koinViewModel<UgcDanceViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Cinephile -> koinViewModel<UgcCinephileViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Ent -> koinViewModel<UgcEntViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Knowledge -> koinViewModel<UgcKnowledgeViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Tech -> koinViewModel<UgcTechViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Information -> koinViewModel<UgcInformationViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Food -> koinViewModel<UgcFoodViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Shortplay -> koinViewModel<UgcShortplayViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Car -> koinViewModel<UgcCarViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Fashion -> koinViewModel<UgcFashionViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Sports -> koinViewModel<UgcSportsViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Animal -> koinViewModel<UgcAnimalViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Vlog -> koinViewModel<UgcVlogViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Painting -> koinViewModel<UgcPaintingViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Ai -> koinViewModel<UgcAiViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Home -> koinViewModel<UgcHomeViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Outdoors -> koinViewModel<UgcOutdoorsViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Gym -> koinViewModel<UgcGymViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Handmake -> koinViewModel<UgcHandmakeViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Travel -> koinViewModel<UgcTravelViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Rural -> koinViewModel<UgcRuralViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Parenting -> koinViewModel<UgcParentingViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Health -> koinViewModel<UgcHealthViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Emotion -> koinViewModel<UgcEmotionViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.LifeJoy -> koinViewModel<UgcLifeJoyViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.LifeExperience -> koinViewModel<UgcLifeExperienceViewModel>()
        dev.aaa1115910.biliapi.entity.ugc.UgcTypeV2.Mysticism -> koinViewModel<UgcMysticismViewModel>()
        else -> koinViewModel<UgcDougaViewModel>()
    }

    androidx.compose.runtime.CompositionLocalProvider(
        dev.aaa1115910.bv.tv.screens.main.ugc.LocalUgcRefreshKey provides refreshTrigger
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(top = 24.dp)
        ) {
            dev.aaa1115910.bv.tv.screens.main.ugc.UgcRegionScaffold(
                lazyListState = lazyListState,
                ugcViewModel = ugcViewModel,
                childRegionButtons = null,
                showCarousel = false,
                firstItemFocusRequester = navFocusRequester
            )
        }
    }
}