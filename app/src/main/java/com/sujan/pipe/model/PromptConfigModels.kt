package com.sujan.pipe.model

/**
 * User-customizable command prefixes and row badge tags for `f`, `s`, `b`, `app`, `hist`, `c`, `def`, `clip`, `set`, `yth`, and `fl`.
 */
data class PrefixConfig(
    val files: String = "f",
    val pipes: String = "s",
    val bookmarks: String = "b",
    val apps: String = "app",
    val history: String = "hist",
    val contacts: String = "c",
    val dictionary: String = "def",
    val clipboard: String = "clip",
    val systemSettings: String = "set",
    val youtubeHistory: String = "yth",
    val floccus: String = "fl",
) {
    val filesClean: String get() = files.trim().lowercase().ifEmpty { "f" }
    val pipesClean: String get() = pipes.trim().lowercase().ifEmpty { "s" }
    val bookmarksClean: String get() = bookmarks.trim().lowercase().ifEmpty { "b" }
    val appsClean: String get() = apps.trim().lowercase().ifEmpty { "app" }
    val historyClean: String get() = history.trim().lowercase().ifEmpty { "hist" }
    val contactsClean: String get() = contacts.trim().lowercase().ifEmpty { "c" }
    val dictionaryClean: String get() = dictionary.trim().lowercase().ifEmpty { "def" }
    val clipboardClean: String get() = clipboard.trim().lowercase().ifEmpty { "clip" }
    val systemSettingsClean: String get() = systemSettings.trim().lowercase().ifEmpty { "set" }
    val youtubeHistoryClean: String get() = youtubeHistory.trim().lowercase().ifEmpty { "yth" }
    val floccusClean: String get() = floccus.trim().lowercase().ifEmpty { "fl" }
}

/**
 * Universal Alias entry allowing ANY item that `pipe` searches (system settings, app settings,
 * apps, app shortcuts, files, folders, contacts, bookmarks, pipes) to be assigned a short alias.
 */
data class UniversalAlias(
    val targetKey: String,
    val alias: String,
    val label: String,
    val category: String,
    val subtitle: String = "",
) {
    val aliasLower: String = alias.trim().lowercase()
}

data class SearchHistoryEntry(
    val id: Long,
    val rawInput: String,
    val engineName: String,
    val engineKeyword: String,
    val queryText: String,
    val resolvedUrl: String,
    val timestampEpochMs: Long,
)
