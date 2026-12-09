package dev.aaa1115910.bv.tv.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import dev.aaa1115910.bv.repository.WatchHistoryItem
import dev.aaa1115910.bv.tv.activities.video.VideoInfoActivity
import dev.aaa1115910.bv.tv.component.VideoPlaylistMenuHost
import dev.aaa1115910.bv.tv.component.videocard.SmallVideoCard

@Composable
fun WatchHistoryScreen(
    modifier: Modifier = Modifier,
    defaultFocusRequester: FocusRequester = remember { FocusRequester() }
) {
    val context = LocalContext.current
    val historyItems by LocalLibraryRepository.watchHistoryFlow.collectAsState()
    var selectedItemForMenu by remember { mutableStateOf<WatchHistoryItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "觀看記錄",
            style = MaterialTheme.typography.headlineMedium
        )

        if (historyItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "目前沒有觀看記錄",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(historyItems, key = { _, item -> item.avid }) { index, item ->
                    SmallVideoCard(
                        modifier = if (index == 0) {
                            Modifier.focusRequester(defaultFocusRequester)
                        } else {
                            Modifier
                        },
                        data = item.toVideoCardData(),
                        onClick = {
                            VideoInfoActivity.actionStart(
                                context = context,
                                aid = item.avid,
                                fromSeason = item.fromSeason
                            )
                        },
                        onLongClick = {
                            selectedItemForMenu = item
                        }
                    )
                }
            }
        }
    }

    VideoPlaylistMenuHost(
        showMenu = selectedItemForMenu != null,
        videoItem = selectedItemForMenu?.toPlaylistVideoItem(),
        onDismiss = { selectedItemForMenu = null },
        onRemoveWatchHistory = {
            selectedItemForMenu?.let { LocalLibraryRepository.removeWatchHistory(it.avid) }
        }
    )
}
