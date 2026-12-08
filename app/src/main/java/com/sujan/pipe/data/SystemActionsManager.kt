package com.sujan.pipe.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import com.sujan.pipe.domain.ParsedCalendarEvent
import com.sujan.pipe.model.DefaultSystemShortcuts
import com.sujan.pipe.model.SystemSettingShortcut

/**
 * Launches deep Android system settings shortcuts (direct component launch, `:settings:fragment_args_key`
 * auto-scroll/highlight, Settings Panels, and runtime PackageManager discovery of exported Settings activities),
 * plus countdown timers and system alarms.
 */
object SystemActionsManager {

    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"

    private val SETTINGS_PACKAGES_TO_SCAN = listOf(
        "com.android.settings",
        "com.miui.securitycenter",
        "com.miui.powerkeeper",
        "com.samsung.android.lool",
    )

    private val IGNORED_ACTIVITY_TOKENS = listOf(
        "trampoline",
        "fallback",
        "setupwizard",
        "suw",
        "chooser",
        "resolver",
        "subsettings",
        "createshortcut",
        "deeplink",
        "homepage",
        "mainsettings",
        "settings\$settingsactivity",
        "cryptkeeper",
        "factoryreset",
        "masterclear",
        "confirmdevicecredential",
        "chooseLock",
    )

    @Volatile
    private var cachedDiscoveredSettings: List<SystemSettingShortcut>? = null

    fun peekMemoryDiscoveredSettings(): List<SystemSettingShortcut> =
        cachedDiscoveredSettings ?: emptyList()

    /**
     * Pure helper to normalize an exported activity class name into a short alias/subtitle.
     */
    internal fun shortActivityName(className: String): String {
        val raw = className.substringAfterLast('.').substringAfterLast('$')
        return raw.removeSuffix("Activity").removeSuffix("Settings").ifBlank { raw }
    }

    internal fun shouldSkipDiscoveredActivity(className: String, label: String): Boolean {
        val lowerClass = className.lowercase()
        val lowerLabel = label.trim().lowercase()
        if (lowerLabel.isEmpty() || lowerLabel == "settings" || lowerLabel == "security" || lowerLabel == "system") {
            return true
        }
        return IGNORED_ACTIVITY_TOKENS.any { lowerClass.contains(it.lowercase()) }
    }

    /**
     * Automatically discovers exported, permission-free deep Settings activities on the user's phone
     * (AOSP Settings + OEM settings packages like HyperOS / MIUI / OneUI) so `set <query>` adapts
     * to the exact device automatically without root.
     */
    @Suppress("DEPRECATION")
    fun discoverExportedSettingsShortcuts(context: Context): List<SystemSettingShortcut> {
        cachedDiscoveredSettings?.let { return it }
        val pm = context.packageManager
        val curatedClasses = DefaultSystemShortcuts.ANDROID_SYSTEM_LIST
            .mapNotNull { it.targetClass?.lowercase() }
            .toHashSet()
        val curatedTitles = DefaultSystemShortcuts.ANDROID_SYSTEM_LIST
            .map { it.titleLower }
            .toHashSet()

        val seenTitles = HashSet<String>(curatedTitles)
        val discovered = mutableListOf<SystemSettingShortcut>()

        for (pkg in SETTINGS_PACKAGES_TO_SCAN) {
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()))
                } else {
                    pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                }
            }.getOrNull() ?: continue

            val activities = pkgInfo.activities ?: continue
            for (act in activities) {
                if (!act.exported || !act.enabled) continue
                // Never expose activities gated by privileged/signature permissions
                if (!act.permission.isNullOrBlank()) continue
                val cls = act.name ?: continue
                if (cls.lowercase() in curatedClasses) continue

                val label = runCatching { act.loadLabel(pm)?.toString()?.trim().orEmpty() }.getOrDefault("")
                if (shouldSkipDiscoveredActivity(cls, label)) continue
                val labelLower = label.lowercase()
                if (!seenTitles.add(labelLower)) continue

                val shortCls = shortActivityName(cls)
                val cleanAlias = labelLower
                    .replace(Regex("[^a-z0-9]+"), "")
                    .take(10)
                    .ifEmpty { shortCls.lowercase().take(10) }

                val pkgTag = when (pkg) {
                    "com.android.settings" -> "Settings"
                    "com.miui.securitycenter" -> "HyperOS Security"
                    "com.miui.powerkeeper" -> "HyperOS Power"
                    "com.samsung.android.lool" -> "Device Care"
                    else -> pkg.substringAfterLast('.')
                }
                val id = "disc_${pkg.substringAfterLast('.')}_${cls.substringAfterLast('.').lowercase().replace('$', '_')}"
                discovered.add(
                    SystemSettingShortcut(
                        id = id,
                        alias = cleanAlias,
                        title = label,
                        subtitle = "$pkgTag \u00B7 $shortCls",
                        intentAction = android.provider.Settings.ACTION_SETTINGS,
                        targetPackage = pkg,
                        targetClass = cls,
                        keywords = "$labelLower ${shortCls.lowercase()} ${pkgTag.lowercase()} deep setting",
                        isDiscovered = true,
                    )
                )
            }
        }

        val sorted = discovered.sortedBy { it.titleLower }
        cachedDiscoveredSettings = sorted
        return sorted
    }

    private fun attachHighlightExtras(intent: Intent, highlightKey: String?) {
        val key = highlightKey?.trim().orEmpty()
        if (key.isEmpty()) return
        intent.putExtra(EXTRA_FRAGMENT_ARG_KEY, key)
        val args = Bundle().apply {
            putString(EXTRA_FRAGMENT_ARG_KEY, key)
        }
        intent.putExtra(EXTRA_SHOW_FRAGMENT_ARGS, args)
    }

    fun openSystemSettingShortcut(
        context: Context,
        shortcut: SystemSettingShortcut,
    ): Boolean {
        // Stage 1: Direct exported component launch (e.g. PrivateDnsSettingsActivity, WifiTetherSettingsActivity, discovered deep screens)
        if (!shortcut.targetPackage.isNullOrBlank() && !shortcut.targetClass.isNullOrBlank()) {
            val directLaunched = runCatching {
                val intent = Intent().apply {
                    component = ComponentName(shortcut.targetPackage, shortcut.targetClass)
                    attachHighlightExtras(this, shortcut.highlightKey)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (directLaunched) return true
        }

        // Stage 2 & 3: Standard Android action (with optional `:settings:fragment_args_key` auto-scroll/highlight) + fallback
        val actionsToTry = listOfNotNull(
            shortcut.intentAction,
            shortcut.fallbackAction,
            android.provider.Settings.ACTION_SETTINGS,
        ).distinct()

        for (action in actionsToTry) {
            val launched = runCatching {
                val intent = Intent(action).apply {
                    if (action == android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION ||
                        action == android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS
                    ) {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    if (action == shortcut.intentAction) {
                        attachHighlightExtras(this, shortcut.highlightKey)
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
     * Zero-bloat Google Calendar event creation via Android's standard [CalendarContract.Events]
     * insert intent (no SDKs, no extra permissions). Prefers Google Calendar when installed and
     * falls back cleanly to the system's default calendar app.
     */
    fun openCalendarInsertIntent(
        context: Context,
        event: ParsedCalendarEvent,
        preferGoogleCalendar: Boolean = true,
    ): Boolean {
        fun buildIntent(targetPkg: String?): Intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.isAllDay)
            if (event.location.isNotBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
            }
            if (!targetPkg.isNullOrBlank()) {
                setPackage(targetPkg)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (preferGoogleCalendar) {
            val launchedGoogle = runCatching {
                context.startActivity(buildIntent("com.google.android.calendar"))
                true
            }.getOrDefault(false)
            if (launchedGoogle) return true
        }

        return runCatching {
            context.startActivity(buildIntent(null))
            true
        }.getOrDefault(false)
    }
}
