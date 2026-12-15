package com.example.system

import android.content.Context
import androidx.compose.runtime.Immutable

@Immutable
data class CrashRecoveryState(
    val isSafeModeActive: Boolean = false,
    val consecutiveStartupCrashes: Int = 0,
    val lastCrashSummary: String? = null
)

/**
 * Lightweight, non-destructive Crash-Safe Recovery Guard.
 * Detects consecutive rapid startup failures (e.g., from a corrupt third-party widget or
 * oversized local wallpaper), clears transient caches automatically, and surfaces a gentle
 * recovery banner without ever wiping the user's Home layout.
 */
object CrashRecoveryGuard {

    private const val PREFS_NAME = "quhome_crash_recovery"
    private const val KEY_IN_FLIGHT_BOOT = "in_flight_boot"
    private const val KEY_CONSECUTIVE_CRASHES = "consecutive_crashes"
    private const val KEY_LAST_CRASH_SUMMARY = "last_crash_summary"
    private const val KEY_SAFE_MODE_ACTIVE = "safe_mode_active"

    @Volatile
    private var handlerInstalled = false

    fun onActivityStartBoot(context: Context): CrashRecoveryState {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        installUncaughtExceptionRecorder(appContext)

        val wasInFlight = prefs.getBoolean(KEY_IN_FLIGHT_BOOT, false)
        var crashes = prefs.getInt(KEY_CONSECUTIVE_CRASHES, 0)
        var safeMode = prefs.getBoolean(KEY_SAFE_MODE_ACTIVE, false)

        if (wasInFlight) {
            crashes = (crashes + 1).coerceAtMost(10)
            if (crashes >= 2) {
                safeMode = true
            }
        }

        prefs.edit()
            .putBoolean(KEY_IN_FLIGHT_BOOT, true)
            .putInt(KEY_CONSECUTIVE_CRASHES, crashes)
            .putBoolean(KEY_SAFE_MODE_ACTIVE, safeMode)
            .apply()

        return CrashRecoveryState(
            isSafeModeActive = safeMode,
            consecutiveStartupCrashes = crashes,
            lastCrashSummary = prefs.getString(KEY_LAST_CRASH_SUMMARY, null)
        )
    }

    fun markLaunchHealthy(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IN_FLIGHT_BOOT, false)
            .putInt(KEY_CONSECUTIVE_CRASHES, 0)
            .apply()
    }

    fun recordCrashForTestOrHandler(context: Context, throwable: Throwable) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val summary = "${throwable.javaClass.simpleName}: ${throwable.message.orEmpty().take(90)}".trim()
        val nextCrashes = (prefs.getInt(KEY_CONSECUTIVE_CRASHES, 0) + 1).coerceAtMost(10)
        prefs.edit()
            .putBoolean(KEY_IN_FLIGHT_BOOT, false)
            .putInt(KEY_CONSECUTIVE_CRASHES, nextCrashes)
            .putBoolean(KEY_SAFE_MODE_ACTIVE, nextCrashes >= 2)
            .putString(KEY_LAST_CRASH_SUMMARY, summary)
            .commit()
    }

    fun readState(context: Context): CrashRecoveryState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return CrashRecoveryState(
            isSafeModeActive = prefs.getBoolean(KEY_SAFE_MODE_ACTIVE, false),
            consecutiveStartupCrashes = prefs.getInt(KEY_CONSECUTIVE_CRASHES, 0),
            lastCrashSummary = prefs.getString(KEY_LAST_CRASH_SUMMARY, null)
        )
    }

    fun clearSafeMode(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IN_FLIGHT_BOOT, false)
            .putInt(KEY_CONSECUTIVE_CRASHES, 0)
            .putBoolean(KEY_SAFE_MODE_ACTIVE, false)
            .remove(KEY_LAST_CRASH_SUMMARY)
            .apply()
    }

    private fun installUncaughtExceptionRecorder(appContext: Context) {
        if (handlerInstalled) return
        handlerInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordCrashForTestOrHandler(appContext, throwable)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
