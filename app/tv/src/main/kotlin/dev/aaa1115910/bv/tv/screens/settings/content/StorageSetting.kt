package dev.aaa1115910.bv.tv.screens.settings.content

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import dev.aaa1115910.bv.R
import dev.aaa1115910.bv.tv.component.TvAlertDialog
import dev.aaa1115910.bv.tv.component.settings.SettingListItem
import dev.aaa1115910.bv.tv.screens.settings.SettingsMenuNavItem
import dev.aaa1115910.bv.util.BackupRestoreUtil
import dev.aaa1115910.bv.util.BackupResult
import dev.aaa1115910.bv.util.LogCatcherUtil
import dev.aaa1115910.bv.util.RestoreResult
import dev.aaa1115910.bv.util.fInfo
import dev.aaa1115910.bv.util.toast
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

@Composable
fun StorageSetting(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logger = KotlinLogging.logger { }

    var loading by remember { mutableStateOf(false) }
    var imageCacheSize by remember { mutableLongStateOf(0L) }
    var updateCacheSize by remember { mutableLongStateOf(0L) }
    var crashLogsSize by remember { mutableLongStateOf(0L) }
    //var libVLCCacheSize by remember { mutableLongStateOf(0L) }
    //var libVLCFileSize by remember { mutableLongStateOf(0L) }

    var showConfirmDialog by remember { mutableStateOf(false) }
    var clearFun: (() -> Unit)? by remember { mutableStateOf(null) }
    var content by remember { mutableStateOf("") }
    var size by remember { mutableLongStateOf(0L) }

    val calSize = {
        val imageCacheDir = File(context.cacheDir, "image_cache")
        val updateCacheDir = File(context.cacheDir, "update_downloader")
        val crashLogsDir = File(context.filesDir, LogCatcherUtil.LOG_DIR)
        //val libVLCCacheDir = File(context.cacheDir, "libvlc_downloader")
        //val libVLCFileDir = File(context.filesDir, "vlc_libs")

        imageCacheSize = getFolderSize(imageCacheDir)
        updateCacheSize = getFolderSize(updateCacheDir)
        crashLogsSize = getFolderSize(crashLogsDir)
        //libVLCCacheSize = getFolderSize(libVLCCacheDir)
        //libVLCFileSize = getFolderSize(libVLCFileDir)
    }

    val clearImageCaches: () -> Unit = {
        logger.fInfo { "clearImageCaches" }
        val imageCacheDir = File(context.cacheDir, "image_cache")
        imageCacheDir.deleteRecursively()
    }

    val clearCrashLogs: () -> Unit = {
        logger.fInfo { "clearCrashLogs" }
        val crashLogsDir = File(context.filesDir, LogCatcherUtil.LOG_DIR)
        crashLogsDir.deleteRecursively()
    }

    val clearOthersCaches: () -> Unit = {
        logger.fInfo { "clearOthersCaches" }
        val updateCacheDir = File(context.cacheDir, "update_downloader")
        //val libVLCCacheDir = File(context.cacheDir, "libvlc_downloader")
        updateCacheDir.deleteRecursively()
        //libVLCCacheDir.deleteRecursively()
    }

    //val clearLibVLCFiles: () -> Unit = {
    //    logger.fInfo { "clearLibVLCFiles" }
    //    val libVLCFileDir = File(context.filesDir, "vlc_libs")
    //    libVLCFileDir.deleteRecursively()
    //}

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            loading = true
            calSize()
            loading = false
        }
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = SettingsMenuNavItem.Storage.getDisplayName(context),
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SettingListItem(
                        title = stringResource(R.string.settings_storage_image_cache),
                        supportText = if (loading) stringResource(R.string.settings_storage_calculating)
                        else "${imageCacheSize / 1024 / 1024} MB",
                        onClick = {
                            clearFun = clearImageCaches
                            content = context.getString(R.string.settings_storage_image_cache)
                            size = imageCacheSize
                            showConfirmDialog = true
                        }
                    )
                }
                item {
                    SettingListItem(
                        title = stringResource(R.string.settings_storage_others_cache),
                        supportText = if (loading) stringResource(R.string.settings_storage_calculating)
                        //else "${updateCacheSize + libVLCCacheSize / 1024 / 1024} MB",
                        else "${updateCacheSize / 1024 / 1024} MB",
                        onClick = {
                            clearFun = clearOthersCaches
                            content = context.getString(R.string.settings_storage_others_cache)
                            size = updateCacheSize// + libVLCCacheSize
                            showConfirmDialog = true
                        }
                    )
                }
                //item {
                //    SettingListItem(
                //        title = stringResource(R.string.settings_storage_libvlc_files),
                //        supportText = if (loading) stringResource(R.string.settings_storage_calculating)
                //        else "${libVLCFileSize / 1024 / 1024} MB",
                //        onClick = {
                //            clearFun = clearLibVLCFiles
                //            content = context.getString(R.string.settings_storage_libvlc_files)
                //            size = libVLCFileSize
                //            showConfirmDialog = true
                //        }
                //    )
                //}

                item {
                    SettingListItem(
                        title = stringResource(R.string.settings_storage_crash_logs),
                        supportText = if (loading) stringResource(R.string.settings_storage_calculating)
                        else "${crashLogsSize / 1024 / 1024} MB",
                        onClick = {
                            clearFun = clearCrashLogs
                            content = context.getString(R.string.settings_storage_crash_logs)
                            size = crashLogsSize
                            showConfirmDialog = true
                        }
                    )
                }

                item {
                    SettingListItem(
                        title = "備份設定",
                        supportText = "備份設定、播放清單、觀看記錄與搜尋記錄至下載路徑 bv/bv_時間.zip",
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                val result = BackupRestoreUtil.backup(context)
                                withContext(Dispatchers.Main) {
                                    when (result) {
                                        is BackupResult.Success -> "備份成功：${result.path}".toast(context)
                                        is BackupResult.Error -> "備份失敗：${result.message}".toast(context)
                                    }
                                }
                            }
                        }
                    )
                }

                item {
                    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

                    val restartApp = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            context.startActivity(launchIntent)
                        }
                        exitProcess(0)
                    }

                    val restorePickerLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.OpenDocument()
                    ) { uri ->
                        if (uri != null) {
                            scope.launch(Dispatchers.IO) {
                                val result = BackupRestoreUtil.restoreFromUri(context, uri)
                                withContext(Dispatchers.Main) {
                                    when (result) {
                                        is RestoreResult.Success -> {
                                            "還原成功，正在重新啟動應用程式".toast(context)
                                            restartApp()
                                        }
                                        is RestoreResult.Error -> "還原失敗：${result.message}".toast(context)
                                        else -> "找不到備份檔案".toast(context)
                                    }
                                }
                            }
                        }
                    }

                    SettingListItem(
                        title = "還原設定",
                        supportText = "從下載路徑 bv/ 目錄中最新的備份檔還原所有設定與瀏覽資訊",
                        onClick = { showRestoreConfirmDialog = true }
                    )

                    if (showRestoreConfirmDialog) {
                        TvAlertDialog(
                            onDismissRequest = { showRestoreConfirmDialog = false },
                            title = { Text(text = "還原設定") },
                            text = { Text(text = "確定要從下載路徑 bv/ 目錄中的備份檔還原所有設定與瀏覽資訊嗎？目前的資料將會被覆蓋，還原後將自動重啟。") },
                            dismissButton = {
                                OutlinedButton(onClick = { showRestoreConfirmDialog = false }) {
                                    Text(text = "取消")
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showRestoreConfirmDialog = false
                                        scope.launch(Dispatchers.IO) {
                                            val result = BackupRestoreUtil.restoreFromFixedPath(context)
                                            withContext(Dispatchers.Main) {
                                                when (result) {
                                                    is RestoreResult.Success -> {
                                                        "還原成功，正在重新啟動應用程式".toast(context)
                                                        restartApp()
                                                    }
                                                    is RestoreResult.NeedsFilePicker -> {
                                                        "請選取下載資料夾 bv/ 中的備份 zip 檔案".toast(context)
                                                        restorePickerLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                                    }
                                                    is RestoreResult.NotFound -> "找不到下載路徑 bv/ 中的備份檔案".toast(context)
                                                    is RestoreResult.Error -> "還原失敗：${result.message}".toast(context)
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Text(text = "確認還原")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    ConfirmDeleteDialog(
        show = showConfirmDialog,
        onHideDialog = { showConfirmDialog = false },
        content = content,
        size = size,
        clearFiles = {
            clearFun?.invoke()
            calSize()
        }
    )
}

private fun getFolderSize(f: File): Long {
    var size: Long = 0
    if (f.isDirectory) {
        for (file in f.listFiles()!!) {
            size += getFolderSize(file)
        }
    } else {
        size = f.length()
    }
    return size
}

@Composable
private fun ConfirmDeleteDialog(
    modifier: Modifier = Modifier,
    show: Boolean,
    onHideDialog: () -> Unit,
    content: String,
    size: Long,
    clearFiles: () -> Unit
) {
    if (show) {
        TvAlertDialog(
            modifier = modifier,
            onDismissRequest = onHideDialog,
            title = { Text(text = "清除$content") },
            text = { Text(text = "${size / 1024 / 1024} MB") },
            confirmButton = {
                Button(onClick = {
                    clearFiles()
                    onHideDialog()
                }) {
                    Text(text = "確定")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onHideDialog) {
                    Text(text = "取消")
                }
            }
        )
    }
}