package com.sujan.pipe.model

enum class BookmarkKind(val badge: String) {
    FOLDER("dir"),
    FILE("file"),
    LINK("url");

    companion object {
        fun fromString(raw: String?): BookmarkKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LINK
    }
}

data class PipeBookmark(
    val id: String,
    val alias: String,
    val title: String,
    val target: String,
    val kind: BookmarkKind,
    val tags: String = "",
) {
    val tagsLower: String = tags.trim().lowercase()
}

/**
 * Bookmark synced live from a local Floccus `.xbel` (or exported Netscape `.html`) file.
 */
data class FloccusBookmarkItem(
    val id: String,
    val title: String,
    val url: String,
    val folderPath: String = "",
) {
    val usageKey: String = "floccus:$id"
    val titleLower: String = title.trim().lowercase()
    val titleNormalized: String = com.sujan.pipe.domain.FuzzyMatcher.normalizeForSearch(titleLower)
    val urlLower: String = url.trim().lowercase()
    val folderPathLower: String = folderPath.trim().lowercase()
    val folderPathNormalized: String = com.sujan.pipe.domain.FuzzyMatcher.normalizeForSearch(folderPathLower)
    val hostLower: String = run {
        val afterScheme = urlLower.substringAfter("://", urlLower)
        afterScheme.substringBefore('/').substringBefore('?').removePrefix("www.")
    }

    val subtitleDisplay: String
        get() = when {
            folderPath.isNotBlank() && hostLower.isNotBlank() -> "$folderPath \u00B7 $hostLower"
            folderPath.isNotBlank() -> "$folderPath \u00B7 $url"
            else -> url
        }
}

object DefaultBookmarks {
    val LIST: List<PipeBookmark> = listOf(
        PipeBookmark("bm_dl", "dl", "Downloads", "/storage/emulated/0/Download", BookmarkKind.FOLDER),
        PipeBookmark("bm_docs", "docs", "Documents", "/storage/emulated/0/Documents", BookmarkKind.FOLDER),
        PipeBookmark("bm_dcim", "dcim", "DCIM / Camera", "/storage/emulated/0/DCIM", BookmarkKind.FOLDER),
        PipeBookmark("bm_pic", "pic", "Pictures", "/storage/emulated/0/Pictures", BookmarkKind.FOLDER),
        PipeBookmark("bm_music", "music", "Music", "/storage/emulated/0/Music", BookmarkKind.FOLDER),
        PipeBookmark("bm_sd", "sd", "Internal Storage", "/storage/emulated/0", BookmarkKind.FOLDER),
    )
}
