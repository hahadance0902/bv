package dev.aaa1115910.bv.tv.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.aaa1115910.bv.tv.component.LoadingTip
import dev.aaa1115910.bv.tv.screens.main.home.DynamicsScreen
import dev.aaa1115910.bv.tv.screens.main.home.PopularScreen
import dev.aaa1115910.bv.tv.screens.main.home.RecommendScreen
import dev.aaa1115910.bv.viewmodel.UserViewModel
import dev.aaa1115910.bv.viewmodel.home.DynamicViewModel
import dev.aaa1115910.bv.viewmodel.home.PopularViewModel
import dev.aaa1115910.bv.viewmodel.home.RecommendViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeContent(
    modifier: Modifier = Modifier,
    navFocusRequester: FocusRequester,
    recommendViewModel: RecommendViewModel = koinViewModel(),
    userViewModel: UserViewModel = koinViewModel()
) {
    val scope = rememberCoroutineScope()
    val recommendState = rememberLazyListState()

    LaunchedEffect(Unit) {
        kotlinx.coroutines.yield()
        recommendViewModel.ensureLoaded()
        scope.launch(Dispatchers.IO) {
            userViewModel.updateUserInfo()
        }
    }

    LaunchedEffect(userViewModel.isLogin) {
        if (userViewModel.isLogin) {
            userViewModel.updateUserInfo()
        } else {
            userViewModel.clearUserInfo()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 24.dp)
            .focusRequester(navFocusRequester)
    ) {
        if (recommendViewModel.recommendVideoList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingTip()
            }
        } else {
            RecommendScreen(lazyListState = recommendState)
        }
    }
}

@Composable
fun PopularContent(
    modifier: Modifier = Modifier,
    navFocusRequester: FocusRequester,
    popularViewModel: PopularViewModel = koinViewModel()
) {
    val popularState = rememberLazyListState()

    LaunchedEffect(Unit) {
        popularViewModel.ensureLoaded()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 24.dp)
            .focusRequester(navFocusRequester)
    ) {
        if (popularViewModel.popularVideoList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingTip()
            }
        } else {
            PopularScreen(lazyListState = popularState)
        }
    }
}

@Composable
fun DynamicsContent(
    modifier: Modifier = Modifier,
    navFocusRequester: FocusRequester,
    dynamicViewModel: DynamicViewModel = koinViewModel()
) {
    val dynamicState = rememberLazyListState()

    LaunchedEffect(Unit) {
        dynamicViewModel.ensureVideoLoaded()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 24.dp)
            .focusRequester(navFocusRequester)
    ) {
        if (dynamicViewModel.loadingVideo && dynamicViewModel.dynamicVideoList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingTip()
            }
        } else {
            DynamicsScreen(lazyListState = dynamicState)
        }
    }
}
