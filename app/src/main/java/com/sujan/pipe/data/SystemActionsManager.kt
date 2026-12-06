package com.sujan.pipe.data

import android.content.Context
import android.content.Intent

/**
 * Launches Android system settings shortcuts, countdown timers, and system alarms.
 */
object SystemActionsManager {
    fun openSystemSettingShortcut(
        context: Context,
        shortcut: com.sujan.pipe.model.SystemSettingShortcut,
    ): Boolean {
        val actionsToTry = listOfNotNull(
            shortcut.intentAction,
            shortcut.fallbackAction,
            android.provider.Settings.ACTION_SETTINGS,
        )
        for (action in actionsToTry) {
            val launched = runCatching {
                val intent = Intent(action).apply {
                    if (action == android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION) {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    /**
     * Feature #10: Starts an Android system countdown timer via `AlarmClock.ACTION_SET_TIMER`.
     */
    fun startCountdownTimer(
        context: Context,
        totalSeconds: Int,
        label: String = "",
        skipUi: Boolean = true,
    ): Boolean {
        val secs = totalSeconds.coerceAtLeast(1)
        val primaryIntent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(android.provider.AlarmClock.EXTRA_LENGTH, secs)
            if (label.isNotBlank()) {
                putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, skipUi)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching {
            context.startActivity(primaryIntent)
            true
        }.getOrDefault(false)
        if (ok) return true

        return runCatching {
            val fallback = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(android.provider.AlarmClock.EXTRA_LENGTH, secs)
                if (label.isNotBlank()) {
                    putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
                }
                putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    /**
     * Feature #10: Sets an Android system alarm via `AlarmClock.ACTION_SET_ALARM`.
     */
    fun setSystemAlarm(
        context: Context,
        hour24: Int,
        minute: Int,
        label: String = "",
        skipUi: Boolean = true,
    ): Boolean {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val primaryIntent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(android.provider.AlarmClock.EXTRA_HOUR, h)
            putExtra(android.provider.AlarmClock.EXTRA_MINUTES, m)
            if (label.isNotBlank()) {
                putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, skipUi)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching {
            context.startActivity(primaryIntent)
            true
        }.getOrDefault(false)
        if (ok) return true

        return runCatching {
            val fallback = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(android.provider.AlarmClock.EXTRA_HOUR, h)
                putExtra(android.provider.AlarmClock.EXTRA_MINUTES, m)
                if (label.isNotBlank()) {
                    putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
                }
                putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    /**
     * Opens a local file or directory on the device:
     * - For DIRECTORIES: NEVER uses `FileProvider` (which causes `read failed: EISDIR` in MiXplorer).
     *   Instead, relaxes `StrictMode.VmPolicy` and passes a real `file://` URI (`Uri.fromFile(file)`)
     *   with `"resource/folder"` to MiXplorer / third-party file managers, or a `DocumentsContract`
     *   `com.android.externalstorage.documents` directory URI to Android's DocumentsUI.
     * - For FILES: Uses `FileProvider` `content://` URI with the file's MIME type.
}
