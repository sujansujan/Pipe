package com.sujan.pipe.model

/**
 * Complete application preferences snapshot stored inside a v3 [FullBackupBundle] so restoring
 * a JSON backup returns Pipe to the exact state it was in when exported.
 */
data class BackupAppSettings(
    val themeMode: String? = null,
    val paletteChoice: String? = null,
    val historyEnabled: Boolean? = null,
    val whatsAppFlavor: String? = null,
    val preferredBrowserPackage: String? = null,
    val externalTextMode: String? = null,
    val hourlyAutoIndexEnabled: Boolean? = null,
    val autoLaunchExactAlias: Boolean? = null,
    val overlayOpacity: Float? = null,
    val overlayDimAmount: Float? = null,
    val overlayBlurRadiusDp: Int? = null,
    val overlayCornerRadiusDp: Int? = null,
    val overlayBottomAnchored: Boolean? = null,
    val overlayForceDark: Boolean? = null,
    val overlayShowIdleSuggestions: Boolean? = null,
    val searchBoxPrefix: String? = null,
    val searchBoxPlaceholder: String? = null,
    val showSearchBoxScopeBadge: Boolean? = null,
    val showSearchBoxMenuBtn: Boolean? = null,
    val youtubeHistoryEnabled: Boolean? = null,
    val youtubeSaveThumbnails: Boolean? = null,
    val youtubeResolveVideoId: Boolean? = null,
    val youtubeKeepAliveEnabled: Boolean? = null,
    val youtubeMonitoredPackagesCustom: Boolean? = null,
    val youtubeMonitoredPackages: List<String> = emptyList(),
    val floccusSourcePath: String? = null,
    val floccusSourceLabel: String? = null,
    val floccusUnifiedSearch: Boolean? = null,
    val dictionaryInstalled: Boolean? = null,
    val dictionarySourceName: String? = null,
    val dictionarySourcePath: String? = null,
    val excludedExtensions: List<String> = emptyList(),
    val hiddenItemKeys: List<String> = emptyList(),
    val monochromeAppIcons: Boolean? = null,
)

/**
 * Full JSON backup bundle (v3, backward-compatible with v1/v2) containing search pipes, bookmarks,
 * custom prefixes, excluded folders, usage counts, universal aliases, search history, offline
 * YouTube watch history, Floccus bookmarks snapshot, and all app/overlay/dictionary settings.
 */
data class FullBackupBundle(
    val version: Int = 3,
    val engines: List<SearchEngine>,
    val bookmarks: List<PipeBookmark> = emptyList(),
    val prefixes: PrefixConfig? = null,
    val excludedFolders: List<String> = emptyList(),
    val usageCounts: Map<String, Int> = emptyMap(),
    val universalAliases: List<UniversalAlias> = emptyList(),
    val whatsAppCountryCode: String? = null,
    val searchHistory: List<SearchHistoryEntry> = emptyList(),
    val youtubeHistory: List<YouTubeWatchEntry> = emptyList(),
    val floccusBookmarks: List<FloccusBookmarkItem> = emptyList(),
    val appSettings: BackupAppSettings? = null,
)
