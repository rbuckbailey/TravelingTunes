package com.travelingtunes.app.core.crash

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.travelingtunes.app.core.datastore.SettingsDataStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogManager {

    private const val TAG = "CrashLogManager"
    private const val CRASH_PREFS_NAME = "travelingtunes_crash_prefs"
    private const val KEY_HAS_PRIOR_CRASH = "has_prior_crash"
    private const val KEY_LAST_CRASH_FILE = "last_crash_file"
    private const val KEY_RESET_SETTINGS_SUBMENU = "reset_settings_submenu"
    private const val CRASH_DIR_NAME = "crash_logs"
    private const val ONE_DAY_MILLIS = 24 * 60 * 60 * 1000L

    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    fun installHandler(context: Context, settingsDataStore: SettingsDataStore? = null) {
        if (defaultHandler != null) return
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                logException(context, throwable, threadName = thread.name, settingsDataStore = settingsDataStore)
            } catch (e: Exception) {
                Log.e(TAG, "Error logging uncaught exception", e)
            } finally {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun logException(
        context: Context,
        throwable: Throwable,
        threadName: String = Thread.currentThread().name,
        settingsDataStore: SettingsDataStore? = null,
        extraInfo: String? = null
    ) {
        try {
            val crashDir = File(context.filesDir, CRASH_DIR_NAME)
            if (!crashDir.exists()) {
                crashDir.mkdirs()
            }

            val timeFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
            val timestamp = timeFormat.format(Date())
            val crashFile = File(crashDir, "crash_$timestamp.txt")

            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val stackTrace = sw.toString()

            val isPlaybackError = throwable is androidx.media3.common.PlaybackException || extraInfo?.contains("Playback Error") == true
            val logTitle = if (isPlaybackError) "TravelingTunes Playback Error Log" else "TravelingTunes Crash Log"

            val displayTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val logContent = buildString {
                appendLine("=========================================")
                appendLine(logTitle)
                appendLine("Time: ${displayTimeFormat.format(Date())}")
                appendLine("Thread: $threadName")
                if (!extraInfo.isNullOrBlank()) {
                    appendLine("Context Info:")
                    appendLine(extraInfo)
                }
                appendLine("=========================================")
                appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message}")
                appendLine()
                appendLine("Stacktrace:")
                appendLine(stackTrace)
            }

            crashFile.writeText(logContent)

            // Commit synchronously to disk before process termination
            val prefs = getPrefs(context)
            prefs.edit()
                .putBoolean(KEY_HAS_PRIOR_CRASH, true)
                .putString(KEY_LAST_CRASH_FILE, crashFile.absolutePath)
                .putBoolean(KEY_RESET_SETTINGS_SUBMENU, true)
                .commit()

            Log.e(TAG, "Crash logged synchronously to ${crashFile.absolutePath}", throwable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write crash log file", e)
        }
    }

    fun shouldResetSettingsSubmenu(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_RESET_SETTINGS_SUBMENU, false)
    }

    fun clearResetSettingsSubmenuFlag(context: Context) {
        getPrefs(context).edit().remove(KEY_RESET_SETTINGS_SUBMENU).apply()
    }

    fun cleanupOldLogs(context: Context) {
        try {
            val crashDir = File(context.filesDir, CRASH_DIR_NAME)
            if (!crashDir.exists() || !crashDir.isDirectory) return

            val now = System.currentTimeMillis()
            val files = crashDir.listFiles() ?: return

            for (file in files) {
                if (file.isFile) {
                    val age = now - file.lastModified()
                    if (age > ONE_DAY_MILLIS) {
                        file.delete()
                        Log.i(TAG, "Deleted old crash log file: ${file.name}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during daily log cleanup", e)
        }
    }

    fun hasPriorCrash(context: Context): Boolean {
        val prefs = getPrefs(context)
        if (!prefs.getBoolean(KEY_HAS_PRIOR_CRASH, false)) return false
        val latestFile = getLatestCrashLogFile(context)
        return latestFile != null && latestFile.exists()
    }

    fun getLatestCrashLogFile(context: Context): File? {
        val prefs = getPrefs(context)
        val path = prefs.getString(KEY_LAST_CRASH_FILE, null)
        if (path != null) {
            val file = File(path)
            if (file.exists()) return file
        }

        val crashDir = File(context.filesDir, CRASH_DIR_NAME)
        if (!crashDir.exists()) return null
        return crashDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("crash_") }
            ?.maxByOrNull { it.lastModified() }
    }

    fun getLatestCrashLogText(context: Context): String? {
        val file = getLatestCrashLogFile(context) ?: return null
        return try {
            file.readText()
        } catch (e: Exception) {
            null
        }
    }

    fun getAppCrashLogHistoryText(context: Context): String {
        val crashDir = File(context.filesDir, CRASH_DIR_NAME)
        if (!crashDir.exists()) return "No app crash logs recorded."
        val files = crashDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("crash_") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

        val appCrashFiles = files.filter { file ->
            val text = try { file.readText() } catch (_: Exception) { "" }
            !text.contains("Playback Error")
        }

        if (appCrashFiles.isEmpty()) return "No app crash logs recorded."

        return appCrashFiles.joinToString("\n\n-----------------------------------------\n\n") { file ->
            try { file.readText() } catch (_: Exception) { "Error reading ${file.name}" }
        }
    }

    fun getPlaybackErrorLogHistoryText(context: Context): String {
        val crashDir = File(context.filesDir, CRASH_DIR_NAME)
        if (!crashDir.exists()) return "No playback error logs recorded."
        val files = crashDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("crash_") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

        val playbackErrorFiles = files.filter { file ->
            val text = try { file.readText() } catch (_: Exception) { "" }
            text.contains("Playback Error")
        }

        if (playbackErrorFiles.isEmpty()) return "No playback error logs recorded."

        return playbackErrorFiles.joinToString("\n\n-----------------------------------------\n\n") { file ->
            try { file.readText() } catch (_: Exception) { "Error reading ${file.name}" }
        }
    }

    fun clearCrashLogs(context: Context) {
        try {
            val crashDir = File(context.filesDir, CRASH_DIR_NAME)
            if (crashDir.exists()) {
                crashDir.listFiles()?.forEach { it.delete() }
            }
            getPrefs(context).edit().clear().apply()
            Log.i(TAG, "All crash logs cleared.")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing crash logs", e)
        }
    }

    fun clearAppCrashLogs(context: Context) {
        try {
            val crashDir = File(context.filesDir, CRASH_DIR_NAME)
            if (crashDir.exists()) {
                crashDir.listFiles()?.forEach { file ->
                    val text = try { file.readText() } catch (_: Exception) { "" }
                    if (!text.contains("Playback Error")) {
                        file.delete()
                    }
                }
            }
            Log.i(TAG, "App crash logs cleared.")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing app crash logs", e)
        }
    }

    fun clearPlaybackErrorLogs(context: Context) {
        try {
            val crashDir = File(context.filesDir, CRASH_DIR_NAME)
            if (crashDir.exists()) {
                crashDir.listFiles()?.forEach { file ->
                    val text = try { file.readText() } catch (_: Exception) { "" }
                    if (text.contains("Playback Error")) {
                        file.delete()
                    }
                }
            }
            Log.i(TAG, "Playback error logs cleared.")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing playback error logs", e)
        }
    }

    fun shareCrashLog(context: Context, crashText: String) {
        val subject = if (crashText.contains("Playback Error")) {
            "TravelingTunes Playback Error Report"
        } else {
            "TravelingTunes Crash Report"
        }
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, crashText)
            type = "text/plain"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserTitle = if (crashText.contains("Playback Error")) "Share Playback Error Log" else "Share Crash Log"
        val chooserIntent = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooserIntent)
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
    }
}
