package com.sujan.pipe.model

/**
 * Preferred WhatsApp app flavor when opening WhatsApp chats (`com.whatsapp` vs `com.whatsapp.w4b`).
 */
enum class WhatsAppFlavor(val label: String, val badge: String, val packageName: String?) {
    BOTH("Show both [wa] & [wa.b] buttons", "wa/b", null),
    PERSONAL("WhatsApp (Personal)", "wa", "com.whatsapp"),
    BUSINESS("WhatsApp Business", "wa.b", "com.whatsapp.w4b");

    companion object {
        fun fromString(raw: String?): WhatsAppFlavor =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BOTH
    }
}

/**
 * Discoverable App Shortcut or App Settings activity (parsed from static `android.app.shortcuts` XML,
 * `LauncherApps`, `ACTION_APPLICATION_PREFERENCES`, or per-app Android App Info settings).
 */
enum class AppShortcutKind(val badge: String) {
    STATIC_SHORTCUT("cut"),
    DYNAMIC_SHORTCUT("cut"),
    APP_PREFERENCES("cfg"),
    APP_SYSTEM_INFO("inf"),
}

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val shortcutLabel: String = "",
    val kind: AppShortcutKind = AppShortcutKind.STATIC_SHORTCUT,
    val targetClass: String? = null,
    val intentAction: String? = null,
    val dataUri: String? = null,
    val launcherShortcutId: String? = null,
    val shortLabel: String = shortcutLabel,
    val longLabel: String = when (kind) {
        AppShortcutKind.APP_SYSTEM_INFO -> "$appLabel \u00B7 Storage, permissions, battery & force stop"
        AppShortcutKind.APP_PREFERENCES -> "$appLabel \u00B7 Open in-app preferences ($packageName)"
        else -> "$appLabel \u00B7 ${shortcutLabel.ifEmpty { shortLabel }} ($packageName)"
    },
    val targetAction: String? = intentAction,
) {
    val effectiveShortLabel: String = shortLabel.ifEmpty { shortcutLabel }
    val usageKey: String = "shortcut:$packageName:$id"
    val appLabelLower: String = appLabel.trim().lowercase()
    val shortcutLabelLower: String = effectiveShortLabel.trim().lowercase()
    val combinedLower: String = "$appLabelLower $shortcutLabelLower ${longLabel.trim().lowercase()}"
}

enum class ContactQuickAction(val badge: String) {
    CALL("call"),
    SMS("sms"),
    WHATSAPP("wa"),
    WHATSAPP_BUSINESS("wa.b"),
}

data class InstalledAppItem(
    val label: String,
    val packageName: String,
) {
    val labelLower: String = label.trim().lowercase()
    val pkgLower: String = packageName.trim().lowercase()
}

data class ContactItem(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val photoUri: String? = null,
) {
    val nameLower: String = displayName.trim().lowercase()
    val nameNormalized: String = com.sujan.pipe.domain.FuzzyMatcher.normalizeForSearch(nameLower)
    val cleanPhone: String = phoneNumber.filter { it.isDigit() }
    val monogram: String = run {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].uppercase()
            else -> "@"
        }
    }
}

data class LocalFileItem(
    val name: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val parentName: String,
    val sizeBytes: Long = 0L,
    val lastModifiedMs: Long = 0L,
) {
    val nameLower: String = name.trim().lowercase()
    val nameNormalized: String = com.sujan.pipe.domain.FuzzyMatcher.normalizeForSearch(nameLower)
    val parentLower: String = parentName.trim().lowercase()
    val parentNormalized: String = com.sujan.pipe.domain.FuzzyMatcher.normalizeForSearch(parentLower)
    val pathLower: String = absolutePath.trim().lowercase()

    val isImageFile: Boolean = !isDirectory && (
        nameLower.endsWith(".jpg") || nameLower.endsWith(".jpeg") ||
            nameLower.endsWith(".png") || nameLower.endsWith(".webp") ||
            nameLower.endsWith(".bmp") || nameLower.endsWith(".gif")
        )

    fun formattedRecency(nowMs: Long = System.currentTimeMillis()): String {
        if (lastModifiedMs <= 0L) return ""
        val diffSec = ((nowMs - lastModifiedMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            diffSec < 30 * 86_400L -> "${diffSec / 86_400L}d ago"
            else -> ""
        }
    }

    val formattedSize: String
        get() {
            if (isDirectory) return "dir"
            if (sizeBytes <= 0L) return "file"
            val kb = sizeBytes / 1024.0
            if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
            val mb = kb / 1024.0
            return String.format(java.util.Locale.US, "%.1f MB", mb)
        }

    val subtitleSummary: String
        get() {
            val age = formattedRecency()
            return if (age.isNotEmpty()) "$parentName - $formattedSize \u00B7 $age" else "$parentName - $formattedSize"
        }
}
