package com.asmo.browser.engine

import android.content.Context
import java.io.File

data class BootStartupDecision(
    val nextCrashCount: Int,
    val triggeredRecovery: Boolean,
)

object BootCrashGuardLogic {
    const val RECOVERY_THRESHOLD = 2

    fun evaluateStartup(previousCrashCount: Int): BootStartupDecision {
        val safePrev = previousCrashCount.coerceAtLeast(0)
        return if (safePrev >= RECOVERY_THRESHOLD) {
            BootStartupDecision(
                nextCrashCount = 1,
                triggeredRecovery = true,
            )
        } else {
            BootStartupDecision(
                nextCrashCount = safePrev + 1,
                triggeredRecovery = false,
            )
        }
    }
}

object BootCrashBreaker {
    private const val PREFS_NAME = "asmo_boot_guard"
    private const val KEY_CRASH_BOOT_COUNTER = "crash_boot_counter"
    private const val SESSION_FILE_NAME = "session_tabs.json"
    private const val SHORTCUTS_PREFS_NAME = "asmo_home_shortcuts"

    const val HEALTHY_UPTIME_MS = 3000L

    fun prepareStartup(context: Context): Boolean {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevCount = runCatching { prefs.getInt(KEY_CRASH_BOOT_COUNTER, 0) }.getOrDefault(0)
        val decision = BootCrashGuardLogic.evaluateStartup(prevCount)

        if (decision.triggeredRecovery) {
            clearPotentiallyCorruptedStartupState(appContext)
        }
        prefs.edit().putInt(KEY_CRASH_BOOT_COUNTER, decision.nextCrashCount).commit()
        return decision.triggeredRecovery
    }

    fun markStartupHealthy(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (runCatching { prefs.getInt(KEY_CRASH_BOOT_COUNTER, 0) }.getOrDefault(0) != 0) {
            prefs.edit().putInt(KEY_CRASH_BOOT_COUNTER, 0).apply()
        }
    }

    private fun clearPotentiallyCorruptedStartupState(appContext: Context) {
        runCatching {
            val sessionFile = File(appContext.filesDir, SESSION_FILE_NAME)
            if (sessionFile.exists()) {
                sessionFile.delete()
            }
        }
        runCatching {
            appContext.getSharedPreferences(SHORTCUTS_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }
}
