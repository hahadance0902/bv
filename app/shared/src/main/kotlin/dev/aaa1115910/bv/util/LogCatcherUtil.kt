package dev.aaa1115910.bv.util

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dev.aaa1115910.bv.BVApp
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

object LogCatcherUtil {
    private val logger = KotlinLogging.logger("LogCatcher")
    const val LOG_DIR = "crash_logs"
    private const val MANUAL_LOG_PREFIX = "logs_manual"
    private const val CRASH_LOG_PREFIX = "logs_crash"
    private const val ERROR_LOG_PREFIX = "logs_error"
    private const val MAX_LOG_COUNT = 10
    var manualFiles: List<File> = emptyList()
    var crashFiles: List<File> = emptyList()

    fun installLogCatcher() {
        runCatching {
            Runtime.getRuntime().exec("logcat -c")
            logger.info { "clear logcat" }
        }
        val originHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            logger.error(exception) { "======== UncaughtException ========" }
            logLogcat()
            if (Prefs.autoSaveCrashLog) {
                saveLogToDownloads(
                    prefix = CRASH_LOG_PREFIX,
                    extraHeader = "UncaughtException on ${thread.name}: ${exception.stackTraceToString()}"
                )
            }
            originHandler?.uncaughtException(thread, exception)
        }
        clearOldLogFiles()
    }

    fun logLogcat(manual: Boolean = false) {
        runCatching {
            val process = Runtime.getRuntime().exec("logcat -t 10000 -v threadtime")
            val reader = BufferedReader(InputStreamReader(process.inputStream))

            val logDir = File(BVApp.context.filesDir, LOG_DIR)
            if (!logDir.exists()) logDir.mkdir()

            val logFile = File(logDir, createFilename(manual))
            logFile.createNewFile()
            logger.info { "Log file: $logFile" }

            with(logFile.writer()) {
                writeDeviceInfo()
                writeAppInfo()
                appendLine("======== Logs ========")
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    appendLine(line)
                }
                flush()
                close()
                reader.close()
            }
        }.onFailure {
            logger.error(it) { "write log to file failed" }
        }
    }

    private fun OutputStreamWriter.writeDeviceInfo() {
        val info = BVApp.context.packageManager.getPackageInfo(BVApp.context.packageName, 0)
        appendLine("======== Device info ========")
        appendLine("App Version: ${info.versionName} (${info.versionCode})")
        appendLine("Android Version: ${android.os.Build.VERSION.RELEASE} (${android.os.Build.VERSION.SDK_INT})")
        appendLine("Device: ${android.os.Build.DEVICE}")
        appendLine("Model: ${android.os.Build.MODEL}")
        appendLine("Manufacturer: ${android.os.Build.MANUFACTURER}")
        appendLine("Brand: ${android.os.Build.BRAND}")
        appendLine("Product: ${android.os.Build.PRODUCT}")
        appendLine("Type: ${android.os.Build.TYPE}")
    }

    private fun OutputStreamWriter.writeAppInfo() {
        appendLine("======== App Prefs ========")
        appendLine("Login: ${Prefs.isLogin}")
        appendLine("Incognito Mode: ${Prefs.incognitoMode}")
        appendLine("Api Type: ${Prefs.apiType.name}")
        appendLine("Default Resolution: ${Prefs.defaultQuality}")
        appendLine("Default Codec: ${Prefs.defaultVideoCodec.name}")
        appendLine("Default Audio: ${Prefs.defaultAudio.name}")
        appendLine("Enabled Proxy: ${Prefs.enableProxy}")
    }

    private fun createFilename(manual: Boolean): String {
        var filename = ""
        filename += if (manual) MANUAL_LOG_PREFIX else CRASH_LOG_PREFIX
        val date = SimpleDateFormat("yyyy-MM-dd_HH:mm:ss", Locale.getDefault()).format(Date())
        filename += "_$date.log"
        return filename
    }

    fun updateLogFiles() {
        val files = File(BVApp.context.filesDir, LOG_DIR).listFiles()
        manualFiles = files
            ?.filter { it.name.startsWith(MANUAL_LOG_PREFIX) }
            ?.sortedBy { it.lastModified() }
            ?: emptyList()
        crashFiles = files
            ?.filter { it.name.startsWith(CRASH_LOG_PREFIX) }
            ?.sortedBy { it.lastModified() }
            ?: emptyList()
    }

    private fun clearOldLogFiles() {
        updateLogFiles()

        if (manualFiles.size > MAX_LOG_COUNT) {
            manualFiles.take(manualFiles.size - MAX_LOG_COUNT).forEach { it.delete() }
        }
        if (crashFiles.size > MAX_LOG_COUNT) {
            crashFiles.take(crashFiles.size - MAX_LOG_COUNT).forEach { it.delete() }
        }
    }

    @Volatile
    private var lastErrorLogTime = 0L

    fun saveManualLogToDownloads(): Result<String> =
        saveLogToDownloads(prefix = MANUAL_LOG_PREFIX)

    fun saveToastErrorAsync(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastErrorLogTime < 5_000L) return
        lastErrorLogTime = now
        thread(isDaemon = true) {
            saveLogToDownloads(
                prefix = ERROR_LOG_PREFIX,
                extraHeader = "ToastError: $message"
            )
        }
    }

    fun savePlayerErrorAsync(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastErrorLogTime < 5_000L) return
        lastErrorLogTime = now
        thread(isDaemon = true) {
            logLogcat(manual = false)
            saveLogToDownloads(
                prefix = ERROR_LOG_PREFIX,
                extraHeader = "PlayerError: $message"
            )
        }
    }

    private fun saveLogToDownloads(
        prefix: String,
        extraHeader: String? = null
    ): Result<String> = runCatching {
        val date = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
        val filename = "${prefix}_$date.log"
        val content = buildLogContent(extraHeader)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = BVApp.context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/bv"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, filename)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("無法開啟下載輸出串流")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return@runCatching "$relativePath/$filename"
            }
        }

        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val bvDir = File(downloadsDir, "bv").apply { mkdirs() }
        val targetFile = File(bvDir, filename)
        FileOutputStream(targetFile).use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
        targetFile.absolutePath
    }

    private fun buildLogContent(extraHeader: String? = null): String {
        val sw = StringWriter()
        val info = BVApp.context.packageManager.getPackageInfo(BVApp.context.packageName, 0)
        sw.appendLine("======== Device info ========")
        sw.appendLine("App Version: ${info.versionName} (${info.versionCode})")
        sw.appendLine("Android Version: ${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT})")
        sw.appendLine("Device: ${Build.DEVICE}")
        sw.appendLine("Model: ${Build.MODEL}")
        sw.appendLine("Manufacturer: ${Build.MANUFACTURER}")
        sw.appendLine("Brand: ${Build.BRAND}")
        sw.appendLine("Product: ${Build.PRODUCT}")
        sw.appendLine("Type: ${Build.TYPE}")
        sw.appendLine("======== App Prefs ========")
        sw.appendLine("Login: ${Prefs.isLogin}")
        sw.appendLine("Incognito Mode: ${Prefs.incognitoMode}")
        sw.appendLine("Api Type: ${Prefs.apiType.name}")
        sw.appendLine("Default Resolution: ${Prefs.defaultQuality}")
        sw.appendLine("Default Codec: ${Prefs.defaultVideoCodec.name}")
        sw.appendLine("Default Audio: ${Prefs.defaultAudio.name}")
        sw.appendLine("Enabled Proxy: ${Prefs.enableProxy}")
        sw.appendLine("Http Retry Count: ${Prefs.httpRetryCount}")
        if (!extraHeader.isNullOrBlank()) {
            sw.appendLine("======== Error Summary ========")
            sw.appendLine(extraHeader)
        }
        sw.appendLine("======== Logs ========")
        runCatching {
            val process = Runtime.getRuntime().exec("logcat -d -t 5000 -v threadtime")
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sw.appendLine(line)
                }
            }
        }.onFailure {
            sw.appendLine("Failed to read logcat: ${it.message}")
        }
        return sw.toString()
    }
}