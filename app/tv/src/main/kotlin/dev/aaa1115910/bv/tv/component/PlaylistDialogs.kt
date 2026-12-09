package dev.aaa1115910.bv.tv.component

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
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
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import dev.aaa1115910.bv.repository.PlaylistVideoItem
import dev.aaa1115910.bv.tv.activities.video.UpInfoActivity
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.toast
import org.koin.compose.koinInject

@Composable
fun VideoPlaylistMenuHost(
    showMenu: Boolean,
    videoItem: PlaylistVideoItem?,
    onDismiss: () -> Unit,
    onRemoveWatchHistory: (() -> Unit)? = null,
    directToChecklist: Boolean = false
) {
    val context = LocalContext.current
    val videoDetailRepository: VideoDetailRepository = koinInject()
    val subscriptions by LocalLibraryRepository.subscriptionsFlow.collectAsState()

    var showChecklist by remember(showMenu, directToChecklist) {
        mutableStateOf(showMenu && directToChecklist)
    }
    var showCreateDialog by remember(showMenu) { mutableStateOf(false) }
    var resolvedAuthor by remember(videoItem?.avid) {
        mutableStateOf<Triple<Long, String, String>?>(null)
    }

    LaunchedEffect(showMenu, directToChecklist) {
        if (showMenu && directToChecklist) {
            showChecklist = true
        } else if (!showMenu) {
            showChecklist = false
            showCreateDialog = false
        }
    }

    LaunchedEffect(showMenu, videoItem?.avid) {
        val aid = videoItem?.avid ?: return@LaunchedEffect
        if (showMenu && aid > 0L && resolvedAuthor == null) {
            runCatching {
                val detail = videoDetailRepository.getVideoDetail(
                    aid = aid,
                    preferApiType = Prefs.apiType
                )
                if (detail.author.mid > 0L) {
                    resolvedAuthor = Triple(
                        detail.author.mid,
                        detail.author.name,
                        detail.author.face
                    )
                }
            }
        }
    }

    if (!showMenu || videoItem == null) return

    val author = resolvedAuthor
    val isSubscribed = author?.first?.let { mid -> subscriptions.any { it.mid == mid } } == true

    if (showCreateDialog) {
        CreatePlaylistDialog(
            initialItem = videoItem,
            onDismiss = {
                showCreateDialog = false
                if (directToChecklist) onDismiss()
            },
            onCreated = {
                showCreateDialog = false
                onDismiss()
            }
        )
    } else if (showChecklist) {
        PlaylistChecklistDialog(
            videoItem = videoItem,
            onDismiss = {
                showChecklist = false
                onDismiss()
            },
            onRequestCreateNew = {
                showChecklist = false
                showCreateDialog = true
            }
        )
    } else {
        VideoLongPressActionDialog(
            title = videoItem.title,
            onDismiss = onDismiss,
            onRemoveWatchHistory = onRemoveWatchHistory,
            onSelectAddRemovePlaylist = {
                showChecklist = true
            },
            onSelectCreatePlaylist = {
                showCreateDialog = true
            },
            subscribeLabel = author?.let { (_, name, _) ->
                if (isSubscribed) "取消訂閱頻道（$name）" else "訂閱頻道（$name）"
            },
            onToggleSubscribe = author?.let { (mid, name, face) ->
                {
                    val nowSubscribed = LocalLibraryRepository.toggleSubscribeChannel(
                        mid = mid,
                        name = name,
                        face = face
                    )
                    (if (nowSubscribed) "已訂閱 $name" else "已取消訂閱 $name").toast(context)
                    onDismiss()
                }
            },
            onOpenChannel = author?.let { (mid, name, _) ->
                {
                    UpInfoActivity.actionStart(context, mid, name)
                    onDismiss()
                }
            }
        )
    }
}

@Composable
fun VideoLongPressActionDialog(
    title: String,
    onDismiss: () -> Unit,
    onRemoveWatchHistory: (() -> Unit)? = null,
    onSelectAddRemovePlaylist: () -> Unit,
    onSelectCreatePlaylist: (() -> Unit)? = null,
    subscribeLabel: String? = null,
    onToggleSubscribe: (() -> Unit)? = null,
    onOpenChannel: (() -> Unit)? = null
) {
    val neutralFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { neutralFocusRequester.requestFocus() }
    }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .focusRequester(neutralFocusRequester)
                        .focusable()
                )
                if (onRemoveWatchHistory != null) {
                    ListItem(
                        selected = false,
                        onClick = {
                            onRemoveWatchHistory()
                            onDismiss()
                        },
                        headlineContent = {
                            Text(text = "移除此觀看紀錄")
                        }
                    )
                }
                ListItem(
                    selected = false,
                    onClick = onSelectAddRemovePlaylist,
                    headlineContent = {
                        Text(text = "新增/刪除播放清單")
                    }
                )
                if (onSelectCreatePlaylist != null) {
                    ListItem(
                        selected = false,
                        onClick = onSelectCreatePlaylist,
                        headlineContent = {
                            Text(text = "建立新的播放清單")
                        }
                    )
                }
                if (subscribeLabel != null && onToggleSubscribe != null) {
                    ListItem(
                        selected = false,
                        onClick = onToggleSubscribe,
                        headlineContent = {
                            Text(text = subscribeLabel)
                        }
                    )
                }
                if (onOpenChannel != null) {
                    ListItem(
                        selected = false,
                        onClick = onOpenChannel,
                        headlineContent = {
                            Text(text = "開啟頻道")
                        }
                    )
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "關閉")
            }
        }
    )
}

@Composable
fun PlaylistChecklistDialog(
    videoItem: PlaylistVideoItem,
    onDismiss: () -> Unit,
    onRequestCreateNew: () -> Unit
) {
    val playlists by LocalLibraryRepository.playlistsFlow.collectAsState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "選擇播放清單")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (playlists.isEmpty()) {
                    Text(
                        text = "目前沒有播放清單，請先建立新的播放清單",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists, key = { it.id }) { group ->
                            val isChecked = group.items.any { it.avid == videoItem.avid }
                            ListItem(
                                modifier = if (group == playlists.firstOrNull()) {
                                    Modifier.focusRequester(focusRequester)
                                } else {
                                    Modifier
                                },
                                selected = isChecked,
                                onClick = {
                                    LocalLibraryRepository.toggleVideoInPlaylist(group.id, videoItem)
                                },
                                headlineContent = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${group.name} (${group.items.size})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = null
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                modifier = if (playlists.isEmpty()) Modifier.focusRequester(focusRequester) else Modifier,
                onClick = onRequestCreateNew
            ) {
                Text(text = "建立新清單")
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "完成")
            }
        }
    )
}

@Composable
fun CreatePlaylistDialog(
    initialItem: PlaylistVideoItem? = null,
    onDismiss: () -> Unit,
    onCreated: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    val inputFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { inputFocusRequester.requestFocus() }
    }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "建立新的播放清單")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester),
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("播放清單名稱") }
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = "取消")
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        "請輸入播放清單名稱".toast(context)
                        return@OutlinedButton
                    }
                    LocalLibraryRepository.createPlaylist(trimmed, initialItem)
                    if (initialItem != null) {
                        "已建立並加入「$trimmed」".toast(context)
                    } else {
                        "已建立播放清單「$trimmed」".toast(context)
                    }
                    onCreated()
                }
            ) {
                Text(text = "確認")
            }
        }
    )
}
