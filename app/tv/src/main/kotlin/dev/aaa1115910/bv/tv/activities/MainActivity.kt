package dev.aaa1115910.bv.tv.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.bv.R
import dev.aaa1115910.bv.repository.UserRepository
import dev.aaa1115910.bv.repository.VideoInfoRepository
import dev.aaa1115910.bv.tv.screens.MainScreen
import dev.aaa1115910.bv.tv.screens.RegionBlockScreen
import dev.aaa1115910.bv.tv.screens.user.lock.UnlockUserScreen
import dev.aaa1115910.bv.tv.util.IntentUrlUtil
import dev.aaa1115910.bv.ui.theme.BVTheme
import dev.aaa1115910.bv.util.NetworkUtil
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val userRepository: UserRepository by inject()
    private val videoDetailRepository: VideoDetailRepository by inject()
    private val videoInfoRepository: VideoInfoRepository by inject()
    private val logger = KotlinLogging.logger {}
    private var pendingIntentUrl by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IntentUrlUtil.extractUrlFromIntent(intent)?.let { url ->
            pendingIntentUrl = url
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().apply {
            setKeepOnScreenCondition { false }
        }
        super.onCreate(savedInstanceState)
        pendingIntentUrl = IntentUrlUtil.extractUrlFromIntent(intent)

        setContent {
            val scope = rememberCoroutineScope()
            var isCheckingNetwork by remember { mutableStateOf(true) }
            var isCheckingUserLock by remember { mutableStateOf(true) }
            val isChecking by remember {
                derivedStateOf { isCheckingNetwork || isCheckingUserLock }
            }
            var isMainlandChina by remember { mutableStateOf(false) }
            var userLockLocked by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                val user = withContext(Dispatchers.IO) {
                    userRepository.findUserByUid(userRepository.uid)
                }
                userLockLocked = user?.lock?.isNotBlank() ?: false
                logger.info { "default user: ${user?.username}" }
                isCheckingUserLock = false
            }

            LaunchedEffect(Unit) {
                scope.launch(Dispatchers.Default) {
                    isMainlandChina = NetworkUtil.isMainlandChina()
                    isCheckingNetwork = false
                }
            }

            LaunchedEffect(pendingIntentUrl, isChecking, isMainlandChina, userLockLocked) {
                val url = pendingIntentUrl
                if (url != null && !isChecking && !isMainlandChina && !userLockLocked) {
                    pendingIntentUrl = null
                    scope.launch {
                        IntentUrlUtil.playUrlFromIntent(
                            context = this@MainActivity,
                            rawUrl = url,
                            videoDetailRepository = videoDetailRepository,
                            videoInfoRepository = videoInfoRepository
                        )
                    }
                }
            }

            BVTheme {
                if (isChecking) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.size(160.dp)
                        )
                    }
                } else if (isMainlandChina) {
                    RegionBlockScreen()
                } else {
                    //HomeScreen()
                    if (!userLockLocked) {
                        MainScreen()
                    } else {
                        UnlockUserScreen(
                            onUnlockSuccess = { user ->
                                logger.info { "unlock user lock for user ${user.uid}" }
                                userLockLocked = false
                            }
                        )
                    }
                }
            }
        }
    }
}

