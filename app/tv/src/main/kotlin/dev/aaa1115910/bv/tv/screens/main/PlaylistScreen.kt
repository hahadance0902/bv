package dev.aaa1115910.bv.tv.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import dev.aaa1115910.bv.repository.PlaylistGroup
import dev.aaa1115910.bv.repository.PlaylistVideoItem
import dev.aaa1115910.bv.tv.activities.video.VideoInfoActivity
import dev.aaa1115910.bv.tv.component.CreatePlaylistDialog
import dev.aaa1115910.bv.tv.component.TvAlertDialog
import dev.aaa1115910.bv.tv.component.VideoPlaylistMenuHost
import dev.aaa1115910.bv.tv.component.videocard.SmallVideoCard

@Composable
fun PlaylistScreen(
    modifier: Modifier = Modifier,
    defaultFocusRequester: FocusRequester = remember { FocusRequester() },
    isActive: Boolean = true
) {
    val context = LocalContext.current
    val playlists by LocalLibraryRepository.playlistsFlow.collectAsState()
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var groupToDelete by remember { mutableStateOf<PlaylistGroup?>(null) }
    var selectedVideoForChecklist by remember { mutableStateOf<PlaylistVideoItem?>(null) }

    val selectedGroup = playlists.firstOrNull { it.id == selectedGroupId }

    LaunchedEffect(playlists, selectedGroupId) {
        if (selectedGroupId != null && selectedGroup == null) {
            selectedGroupId = null
        }
    }

    if (selectedGroup != null) {
        BackHandler(enabled = isActive) {
            selectedGroupId = null
        }

        val backButtonFocusRequester = remember { FocusRequester() }
        val firstVideoFocusRequester = remember { FocusRequester() }

        LaunchedEffect(selectedGroup.id) {
            runCatching {
                if (selectedGroup.items.isNotEmpty()) {
                    firstVideoFocusRequester.requestFocus()
                } else {
                    backButtonFocusRequester.requestFocus()
                }
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.focusRequester(backButtonFocusRequester),
                    onClick = { selectedGroupId = null }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null
                    )
                    Text(
                        text = "返回",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Text(
                    text = "${selectedGroup.name} (${selectedGroup.items.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selectedGroup.items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "此播放清單目前沒有影片",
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
                    itemsIndexed(selectedGroup.items, key = { _, item -> item.avid }) { index, item ->
                        SmallVideoCard(
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstVideoFocusRequester)
                            } else {
                                Modifier
                            },
                            data = item.toVideoCardData(),
                            onClick = {
                                VideoInfoActivity.actionStart(
                                    context = context,
                                    aid = item.avid,
                                    fromSeason = item.jumpToSeason
                                )
                            },
                            onLongClick = {
                                selectedVideoForChecklist = item
                            }
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "播放清單",
                    style = MaterialTheme.typography.headlineMedium
                )
                OutlinedButton(
                    modifier = if (playlists.isEmpty()) {
                        Modifier.focusRequester(defaultFocusRequester)
                    } else {
                        Modifier
                    },
                    onClick = { showCreateDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                    Text(
                        text = "建立播放清單",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "目前沒有播放清單，可於影片卡片長按 OK 或點擊右上角建立",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(playlists, key = { _, group -> group.id }) { index, group ->
                        Card(
                            modifier = if (index == 0) {
                                Modifier.focusRequester(defaultFocusRequester)
                            } else {
                                Modifier
                            },
                            onClick = { selectedGroupId = group.id },
                            onLongClick = { groupToDelete = group }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${group.items.size} 部影片",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    VideoPlaylistMenuHost(
        showMenu = selectedVideoForChecklist != null,
        videoItem = selectedVideoForChecklist,
        onDismiss = { selectedVideoForChecklist = null },
        directToChecklist = true
    )

    if (showCreateDialog) {
        CreatePlaylistDialog(
            initialItem = null,
            onDismiss = { showCreateDialog = false },
            onCreated = { showCreateDialog = false }
        )
    }

    if (groupToDelete != null) {
        val group = groupToDelete!!
        TvAlertDialog(
            onDismissRequest = { groupToDelete = null },
            title = { Text(text = "刪除播放清單") },
            text = { Text(text = "確定要刪除播放清單「${group.name}」嗎？") },
            dismissButton = {
                OutlinedButton(onClick = { groupToDelete = null }) {
                    Text(text = "取消")
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        LocalLibraryRepository.deletePlaylist(group.id)
                        groupToDelete = null
                    }
                ) {
                    Text(text = "刪除")
                }
            }
        )
    }
}
