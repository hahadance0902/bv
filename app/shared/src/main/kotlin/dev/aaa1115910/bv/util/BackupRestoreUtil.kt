package dev.aaa1115910.bv.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dev.aaa1115910.bv.dao.AppDatabase
import dev.aaa1115910.bv.repository.LocalLibraryRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

sealed class BackupResult {
    data class Success(val path: String) : BackupResult()
    data class Error(val message: String) : BackupResult()
}

sealed class RestoreResult {
    data object Success : RestoreResult()
    data object NeedsFilePicker : RestoreResult()
    data object NotFound : RestoreResult()
    data class Error(val message: String) : RestoreResult()
}

object BackupRestoreUtil {
    private val logger = KotlinLogging.logger {}
    private const val BACKUP_DIR_NAME = "bv"
    private const val BACKUP_FILE_NAME = "bv.zip"
    private const val DB_NAME = "AppDatabase.db"

    fun getFixedBackupFile(): File {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(File(downloadsDir, BACKUP_DIR_NAME), BACKUP_FILE_NAME)
    }

    fun backup(context: Context): BackupResult {
        return runCatching {
            val zipBytes = createBackupZipBytes(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_DIR_NAME"

                // Delete existing bv.zip in Download/bv if owned by this app
                runCatching {
                    val selection =
                        "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                    val selectionArgs = arrayOf(BACKUP_FILE_NAME, "%$BACKUP_DIR_NAME%")
                    resolver.delete(collection, selection, selectionArgs)
                }

                // Also remove direct file if accessible
                runCatching {
                    val directFile = getFixedBackupFile()
                    if (directFile.exists()) directFile.delete()
                }

                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, BACKUP_FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val uri = resolver.insert(collection, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(zipBytes)
                    } ?: error("無法開啟備份輸出串流")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    return BackupResult.Success("$relativePath/$BACKUP_FILE_NAME")
                }
            }

            val targetFile = getFixedBackupFile()
            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { out ->
                out.write(zipBytes)
            }
            BackupResult.Success(targetFile.absolutePath)
        }.getOrElse { e ->
            logger.warn(e) { "Backup failed" }
            BackupResult.Error(e.localizedMessage ?: "備份失敗")
        }
    }

    fun restoreFromFixedPath(context: Context): RestoreResult {
        val directFile = getFixedBackupFile()
        if (directFile.exists() && directFile.canRead()) {
            return runCatching {
                FileInputStream(directFile).use { input ->
                    restoreFromInputStream(context, input)
                }
                RestoreResult.Success
            }.getOrElse { e ->
                logger.warn(e) { "Restore from direct file failed" }
                RestoreResult.Error(e.localizedMessage ?: "還原失敗")
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val projection = arrayOf(MediaStore.Downloads._ID)
            val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf(BACKUP_FILE_NAME)
            val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"
            runCatching {
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        val uri = Uri.withAppendedPath(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            id.toString()
                        )
                        resolver.openInputStream(uri)?.use { input ->
                            restoreFromInputStream(context, input)
                            return RestoreResult.Success
                        }
                    }
                }
            }.onFailure {
                logger.warn(it) { "MediaStore restore query failed" }
            }
            return RestoreResult.NeedsFilePicker
        }

        return RestoreResult.NotFound
    }

    fun restoreFromUri(context: Context, uri: Uri): RestoreResult {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                restoreFromInputStream(context, input)
            } ?: return RestoreResult.Error("無法讀取選取的檔案")
            RestoreResult.Success
        }.getOrElse { e ->
            logger.warn(e) { "Restore from uri failed" }
            RestoreResult.Error(e.localizedMessage ?: "還原失敗")
        }
    }

    private fun createBackupZipBytes(context: Context): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            val filesToBackup = mutableListOf<Pair<File, String>>()

            val prefsFile = File(context.filesDir, "datastore/settings.preferences_pb")
            if (prefsFile.exists()) {
                filesToBackup.add(prefsFile to "datastore/settings.preferences_pb")
            }

            val watchHistoryFile = File(context.filesDir, "watch_history.json")
            if (watchHistoryFile.exists()) {
                filesToBackup.add(watchHistoryFile to "watch_history.json")
            }

            val playlistsFile = File(context.filesDir, "playlists.json")
            if (playlistsFile.exists()) {
                filesToBackup.add(playlistsFile to "playlists.json")
            }

            // Checkpoint Room WAL so main db file has latest state
            runCatching {
                val db = AppDatabase.getDatabase(context)
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
            }

            val dbFile = context.getDatabasePath(DB_NAME)
            listOf(
                dbFile to "databases/$DB_NAME",
                File("${dbFile.absolutePath}-wal") to "databases/$DB_NAME-wal",
                File("${dbFile.absolutePath}-shm") to "databases/$DB_NAME-shm",
            ).forEach { (file, entryName) ->
                if (file.exists()) {
                    filesToBackup.add(file to entryName)
                }
            }

            filesToBackup.forEach { (file, entryName) ->
                zos.putNextEntry(ZipEntry(entryName))
                FileInputStream(file).use { fis ->
                    fis.copyTo(zos)
                }
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun restoreFromInputStream(context: Context, inputStream: InputStream) {
        val dbDir = context.getDatabasePath(DB_NAME).parentFile
        runCatching {
            AppDatabase.getDatabase(context).close()
        }

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val targetFile = when (entry.name) {
                        "datastore/settings.preferences_pb" ->
                            File(context.filesDir, "datastore/settings.preferences_pb")
                        "watch_history.json" ->
                            File(context.filesDir, "watch_history.json")
                        "playlists.json" ->
                            File(context.filesDir, "playlists.json")
                        "databases/$DB_NAME" ->
                            File(dbDir, DB_NAME)
                        "databases/$DB_NAME-wal" ->
                            File(dbDir, "$DB_NAME-wal")
                        "databases/$DB_NAME-shm" ->
                            File(dbDir, "$DB_NAME-shm")
                        else -> null
                    }
                    targetFile?.let { file ->
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        LocalLibraryRepository.reloadFromDisk()
    }
}
