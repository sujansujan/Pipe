package com.sujan.pipe.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sujan.pipe.data.ExternalTextMode
import com.sujan.pipe.data.PipeRepository
import com.sujan.pipe.domain.EngineValidationErrors
import com.sujan.pipe.domain.FuzzyMatcher
import com.sujan.pipe.domain.ParsedPromptCommand
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.domain.QuickAddKind
import com.sujan.pipe.domain.RouteResolution
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.DefaultBookmarks
import com.sujan.pipe.model.DefaultEngines
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.EngineColorRole
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.UniversalAlias
import com.sujan.pipe.model.YouTubeWatchEntry
import com.sujan.pipe.ui.ascii.PaletteChoice
import com.sujan.pipe.ui.ascii.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PipeView { PROMPT, BOOKMARKS, ENGINES, SETTINGS }

enum class SettingsSection(val index: Int, val label: String, val title: String) {
    OVERLAY(1, "overlay", "overlay & search box"),
    INDEX(2, "index", "storage index & permissions"),
    THEME(3, "theme", "theme & color palette"),
    ROUTING(4, "routing", "routing & custom prefixes"),
    BACKUP(5, "backup", "json backup & about"),
}

sealed interface UndoPayload {
    data class DeletedEngine(val engine: SearchEngine, val index: Int) : UndoPayload
    data class ResetEngines(val previousEngines: List<SearchEngine>) : UndoPayload
    data class DeletedBookmark(val bookmark: PipeBookmark, val index: Int) : UndoPayload
    data class DeletedHistoryItem(val entry: SearchHistoryEntry, val index: Int) : UndoPayload
    data class ClearedHistory(val previousEntries: List<SearchHistoryEntry>) : UndoPayload
}

data class UndoBannerState(val message: String, val payload: UndoPayload)

data class EngineFormState(
    val isOpen: Boolean = false,
    val editingId: String? = null,
    val name: TextFieldValue = TextFieldValue(""),
    val keyword: TextFieldValue = TextFieldValue(""),
    val urlTemplate: TextFieldValue = TextFieldValue("https://"),
    val glyph: String = "|",
    val colorRole: EngineColorRole = EngineColorRole.ACCENT2,
    val isDefault: Boolean = false,
    val errors: EngineValidationErrors = EngineValidationErrors(),
)

data class BookmarkFormState(
    val isOpen: Boolean = false,
    val editingId: String? = null,
    val alias: TextFieldValue = TextFieldValue(""),
    val title: TextFieldValue = TextFieldValue(""),
    val target: TextFieldValue = TextFieldValue("/storage/emulated/0/"),
    val tags: TextFieldValue = TextFieldValue(""),
    val kind: BookmarkKind = BookmarkKind.FOLDER,
    val errorText: String? = null,
)

enum class JsonDialogMode { EXPORT, IMPORT }

data class PipeUiState(
    val activeView: PipeView = PipeView.PROMPT,
    val searchInput: TextFieldValue = TextFieldValue(""),
    val engines: List<SearchEngine> = DefaultEngines.LIST,
    val bookmarks: List<PipeBookmark> = DefaultBookmarks.LIST,
    val prefixConfig: PrefixConfig = PrefixConfig(),
    val contacts: List<ContactItem> = emptyList(),
    val installedApps: List<com.sujan.pipe.model.InstalledAppItem> = emptyList(),
    val appShortcuts: List<AppShortcutItem> = emptyList(),
    val discoveredSystemSettings: List<com.sujan.pipe.model.SystemSettingShortcut> = emptyList(),
    val universalAliases: List<UniversalAlias> = emptyList(),
    val installedBrowsers: List<com.sujan.pipe.model.InstalledAppItem> = emptyList(),
    val preferredBrowserPackage: String = "auto",
    val whatsAppFlavor: com.sujan.pipe.model.WhatsAppFlavor = com.sujan.pipe.model.WhatsAppFlavor.BOTH,
    val whatsAppCountryCode: String = "977",
    val excludedFolders: List<String> = listOf(".Statuses", ".thumbnails"),
    val excludedExtensions: List<String> = emptyList(),
    val hiddenItemKeys: Set<String> = emptySet(),
    val searchBoxPrefix: String = "> ",
    val searchBoxPlaceholder: String = "pipe for???",
    val showSearchBoxScopeBadge: Boolean = true,
    val showSearchBoxMenuBtn: Boolean = true,
    val autoLaunchExactAlias: Boolean = false,
    val previewImageFile: LocalFileItem? = null,
    val activeDictionaryEntry: DictionaryEntry? = null,
    val isDictionaryInstalled: Boolean = false,
    val dictionaryWordCount: Int = 0,
    val dictionarySourceName: String = "not linked",
    val dictionaryMatches: List<DictionaryEntry> = emptyList(),
    val isDictionaryIndexing: Boolean = false,
    val youtubeHistoryEnabled: Boolean = true,
    val youtubeSaveThumbnails: Boolean = true,
    val youtubeResolveVideoId: Boolean = true,
    val youtubeKeepAliveEnabled: Boolean = true,
    val youtubeMonitoredPackagesCustom: Boolean = false,
    val youtubeMonitoredPackages: Set<String> = emptySet(),
    val isYouTubeListenerEnabled: Boolean = false,
    val isYouTubeTrackerLive: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val youtubeHistoryCount: Int = 0,
    val youtubeHistoryMatches: List<YouTubeWatchEntry> = emptyList(),
    val isYouTubeHistoryImporting: Boolean = false,
    val floccusBookmarks: List<FloccusBookmarkItem> = emptyList(),
    val floccusSourceLabel: String = "not linked",
    val floccusUnifiedSearch: Boolean = true,
    val floccusLastSyncedMs: Long = 0L,
    val isFloccusSyncing: Boolean = false,
    val clipboardPreviewText: String = "",
    val storageFiles: List<LocalFileItem> = emptyList(),
    val scopedFolderFiles: List<LocalFileItem> = emptyList(),
    val hasContactsPermission: Boolean = false,
    val hasFilesPermission: Boolean = false,
    val history: List<SearchHistoryEntry> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.System,
    val paletteChoice: PaletteChoice = PaletteChoice.DRACULA,
    val monochromeAppIcons: Boolean = false,
    val historyEnabled: Boolean = true,
    val externalTextMode: ExternalTextMode = ExternalTextMode.OPEN_OVERLAY,
    val overlayOpacity: Float = 0.88f,
    val overlayDimAmount: Float = 0.35f,
    val overlayBlurRadiusDp: Int = 18,
    val overlayCornerRadiusDp: Int = 10,
    val overlayBottomAnchored: Boolean = true,
    val overlayForceDark: Boolean = false,
    val overlayShowIdleSuggestions: Boolean = false,
    val settingsSection: SettingsSection = SettingsSection.OVERLAY,
    val hourlyAutoIndexEnabled: Boolean = true,
    val lastIndexedTimestampMs: Long = 0L,
    val indexedFileCount: Int = 0,
    val indexedFolderCount: Int = 0,
    val isIndexingInProgress: Boolean = false,
    val engineForm: EngineFormState = EngineFormState(),
    val bookmarkForm: BookmarkFormState = BookmarkFormState(),
    val undoBanner: UndoBannerState? = null,
    val launchError: String? = null,
    val usageCounts: Map<String, Int> = emptyMap(),
    val paletteResults: List<com.sujan.pipe.domain.PaletteItem> = emptyList(),
    val jsonDialogMode: JsonDialogMode? = null,
    val jsonStatusMessage: String? = null,
) {
    val parsedCommand: ParsedPromptCommand by lazy(LazyThreadSafetyMode.NONE) {
        QueryRouter.parsePromptCommand(searchInput.text, bookmarks, engines, prefixConfig)
    }

    val liveResolution: RouteResolution by lazy(LazyThreadSafetyMode.NONE) {
        QueryRouter.resolve(searchInput.text, engines, prefixConfig)
    }

    val suggestedEngines: List<SearchEngine> by lazy(LazyThreadSafetyMode.NONE) {
        QueryRouter.suggestEngines(searchInput.text, engines)
    }
}

class PipeViewModel(private val repository: PipeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PipeUiState(
            engines = repository.loadEngines(),
            bookmarks = repository.loadBookmarks(),
            prefixConfig = repository.loadPrefixConfig(),
            universalAliases = repository.loadUniversalAliases(),
            dictionaryWordCount = repository.loadDictionaryWordCount(),
            dictionarySourceName = repository.loadDictionarySourceName(),
            youtubeHistoryEnabled = repository.loadYouTubeHistoryEnabled(),
            youtubeSaveThumbnails = repository.loadYouTubeSaveThumbnails(),
            youtubeResolveVideoId = repository.loadYouTubeResolveVideoId(),
            youtubeKeepAliveEnabled = repository.loadYouTubeKeepAliveEnabled(),
            youtubeMonitoredPackagesCustom = repository.hasCustomYouTubeMonitoredPackages(),
            youtubeMonitoredPackages = repository.loadYouTubeMonitoredPackages(),
            floccusSourceLabel = repository.loadFloccusSourceLabel(),
            floccusUnifiedSearch = repository.loadFloccusUnifiedSearch(),
            floccusLastSyncedMs = repository.loadFloccusLastSyncedMs(),
            history = repository.loadHistory(),
            usageCounts = repository.loadUsageCounts(),
            themeMode = repository.loadThemeMode(),
            paletteChoice = repository.loadPaletteChoice(),
            monochromeAppIcons = repository.loadMonochromeAppIcons(),
            historyEnabled = repository.isHistoryEnabled(),
            externalTextMode = repository.loadExternalTextMode(),
            overlayOpacity = repository.loadOverlayOpacity(),
            overlayDimAmount = repository.loadOverlayDimAmount(),
            overlayBlurRadiusDp = repository.loadOverlayBlurRadiusDp(),
            overlayCornerRadiusDp = repository.loadOverlayCornerRadiusDp(),
            overlayBottomAnchored = repository.loadOverlayBottomAnchored(),
            overlayForceDark = repository.loadOverlayForceDark(),
            overlayShowIdleSuggestions = repository.loadOverlayShowIdleSuggestions(),
            hourlyAutoIndexEnabled = repository.loadHourlyAutoIndexEnabled(),
            lastIndexedTimestampMs = repository.loadLastIndexedTimestampMs(),
            indexedFileCount = repository.loadIndexedFileCount(),
            indexedFolderCount = repository.loadIndexedFolderCount(),
            preferredBrowserPackage = repository.loadPreferredBrowserPackage(),
            whatsAppFlavor = repository.loadWhatsAppFlavor(),
            whatsAppCountryCode = repository.loadWhatsAppCountryCode(),
            excludedFolders = repository.loadExcludedFolders(),
            excludedExtensions = repository.loadExcludedExtensions(),
            hiddenItemKeys = repository.loadHiddenItemKeys(),
            searchBoxPrefix = repository.loadSearchBoxPrefix(),
            searchBoxPlaceholder = repository.loadSearchBoxPlaceholder(),
            showSearchBoxScopeBadge = repository.loadShowSearchBoxScopeBadge(),
            showSearchBoxMenuBtn = repository.loadShowSearchBoxMenuBtn(),
            autoLaunchExactAlias = repository.loadAutoLaunchExactAlias(),
        )
    )
    val uiState: StateFlow<PipeUiState> = _uiState.asStateFlow()
    private var undoJob: Job? = null
    private var searchJob: Job? = null

    init {
        recomputePaletteAsync()
    }

    private fun recomputePaletteAsync(debounceMs: Long = 0L) {
        searchJob?.cancel()
        val snap = _uiState.value
        searchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            if (debounceMs > 0L) delay(debounceMs)
            val computed = QueryRouter.buildPaletteResults(
                rawInput = snap.searchInput.text,
                engines = snap.engines,
                bookmarks = snap.bookmarks,
                contacts = snap.contacts,
                storageFiles = snap.storageFiles,
                scopedFolderFiles = snap.scopedFolderFiles,
                history = snap.history,
                usageMap = snap.usageCounts,
                installedApps = snap.installedApps,
                clipboardText = snap.clipboardPreviewText,
                prefixes = snap.prefixConfig,
                dictionaryMatches = snap.dictionaryMatches,
                isDictionaryInstalled = snap.isDictionaryInstalled,
                whatsAppFlavor = snap.whatsAppFlavor,
                whatsAppCountryCode = snap.whatsAppCountryCode,
                appShortcuts = snap.appShortcuts,
                universalAliases = snap.universalAliases,
                youtubeHistoryMatches = snap.youtubeHistoryMatches,
                youtubeHistoryTotalCount = snap.youtubeHistoryCount,
                isYouTubeListenerEnabled = snap.isYouTubeListenerEnabled,
                floccusBookmarks = snap.floccusBookmarks,
                includeFloccusInUnified = snap.floccusUnifiedSearch,
                hiddenItemKeys = snap.hiddenItemKeys,
                discoveredSystemSettings = snap.discoveredSystemSettings,
            )
            _uiState.update { it.copy(paletteResults = computed) }
        }
    }

    fun setUniversalAlias(
        targetKey: String,
        alias: String,
        label: String,
        category: String,
        subtitle: String = "",
    ) {
        val cleanAlias = alias.trim().lowercase().filter { !it.isWhitespace() }
        val current = _uiState.value.universalAliases
        val updated = if (cleanAlias.isEmpty()) {
            current.filterNot { it.targetKey == targetKey }
        } else {
            val entry = UniversalAlias(
                targetKey = targetKey,
                alias = cleanAlias,
                label = label.trim().ifEmpty { cleanAlias },
                category = category,
                subtitle = subtitle,
            )
            val withoutTargetOrDup = current.filterNot {
                it.targetKey == targetKey || it.alias.equals(cleanAlias, ignoreCase = true)
            }
            withoutTargetOrDup + entry
        }
        repository.saveUniversalAliases(updated)
        _uiState.update {
            it.copy(
                universalAliases = updated,
                jsonStatusMessage = if (cleanAlias.isEmpty()) "ok: removed alias for $label" else "ok: set alias [@$cleanAlias] -> $label",
            )
        }
        recomputePaletteAsync()
    }

    fun removeUniversalAlias(targetKey: String) {
        val current = _uiState.value.universalAliases
        val removed = current.firstOrNull { it.targetKey == targetKey }
        val updated = current.filterNot { it.targetKey == targetKey }
        repository.saveUniversalAliases(updated)
        _uiState.update {
            it.copy(
                universalAliases = updated,
                jsonStatusMessage = if (removed != null) "ok: removed alias [@${removed.alias}]" else null,
            )
        }
        recomputePaletteAsync()
    }

    fun updateClipboardPreviewText(clip: String) {
        if (_uiState.value.clipboardPreviewText != clip) {
            _uiState.update { it.copy(clipboardPreviewText = clip) }
            recomputePaletteAsync()
        }
    }

    fun syncDictionaryState(
        installed: Boolean,
        wordCount: Int = repository.loadDictionaryWordCount(),
        sourceName: String = repository.loadDictionarySourceName(),
        isIndexing: Boolean = false,
    ) {
        _uiState.update {
            it.copy(
                isDictionaryInstalled = installed,
                dictionaryWordCount = wordCount,
                dictionarySourceName = sourceName,
                isDictionaryIndexing = isIndexing,
            )
        }
        recomputePaletteAsync()
    }

    fun updateDictionaryMatches(matches: List<DictionaryEntry>) {
        _uiState.update { it.copy(dictionaryMatches = matches) }
        recomputePaletteAsync()
    }

    fun setActiveDictionaryEntry(entry: DictionaryEntry?) {
        _uiState.update { it.copy(activeDictionaryEntry = entry) }
    }

    fun syncYouTubeHistoryState(
        listenerEnabled: Boolean,
        totalCount: Int,
        isImporting: Boolean = false,
        trackerLive: Boolean = _uiState.value.isYouTubeTrackerLive,
        batteryUnrestricted: Boolean = _uiState.value.isBatteryUnrestricted,
    ) {
        _uiState.update {
            it.copy(
                isYouTubeListenerEnabled = listenerEnabled,
                youtubeHistoryCount = totalCount,
                isYouTubeHistoryImporting = isImporting,
                isYouTubeTrackerLive = trackerLive,
                isBatteryUnrestricted = batteryUnrestricted,
            )
        }
        recomputePaletteAsync()
    }

    fun updateYouTubeHistoryMatches(matches: List<YouTubeWatchEntry>) {
        _uiState.update { it.copy(youtubeHistoryMatches = matches) }
        recomputePaletteAsync()
    }

    fun setYouTubeHistoryEnabled(enabled: Boolean) {
        repository.saveYouTubeHistoryEnabled(enabled)
        _uiState.update { it.copy(youtubeHistoryEnabled = enabled) }
    }

    fun setYouTubeSaveThumbnails(enabled: Boolean) {
        repository.saveYouTubeSaveThumbnails(enabled)
        _uiState.update { it.copy(youtubeSaveThumbnails = enabled) }
    }

    fun setYouTubeResolveVideoId(enabled: Boolean) {
        repository.saveYouTubeResolveVideoId(enabled)
        _uiState.update { it.copy(youtubeResolveVideoId = enabled) }
    }

    fun setYouTubeKeepAliveEnabled(enabled: Boolean) {
        repository.saveYouTubeKeepAliveEnabled(enabled)
        _uiState.update { it.copy(youtubeKeepAliveEnabled = enabled) }
    }

    fun toggleYouTubeMonitoredPackage(pkg: String) {
        val cleanPkg = pkg.trim()
        if (cleanPkg.isEmpty()) return
        val cur = _uiState.value
        val baseSet = if (cur.youtubeMonitoredPackagesCustom) {
            cur.youtubeMonitoredPackages.toMutableSet()
        } else {
            // Seed from currently installed known YouTube apps so toggling one app keeps defaults intact
            cur.installedApps
                .map { it.packageName }
                .filter { com.sujan.pipe.service.YouTubeWatchListenerService.isKnownYouTubePackage(it) }
                .toMutableSet()
        }
        if (cleanPkg in baseSet) {
            baseSet.remove(cleanPkg)
        } else {
            baseSet.add(cleanPkg)
        }
        repository.saveYouTubeMonitoredPackages(baseSet)
        _uiState.update {
            it.copy(
                youtubeMonitoredPackagesCustom = true,
                youtubeMonitoredPackages = baseSet.toSet(),
            )
        }
    }

    fun resetYouTubeMonitoredPackagesToDefaults() {
        repository.resetYouTubeMonitoredPackagesToDefaults()
        _uiState.update {
            it.copy(
                youtubeMonitoredPackagesCustom = false,
                youtubeMonitoredPackages = emptySet(),
            )
        }
    }

    fun clearYouTubeMonitoredPackages() {
        repository.saveYouTubeMonitoredPackages(emptySet())
        _uiState.update {
            it.copy(
                youtubeMonitoredPackagesCustom = true,
                youtubeMonitoredPackages = emptySet(),
            )
        }
    }

    fun syncFloccusState(
        bookmarks: List<FloccusBookmarkItem>,
        sourceLabel: String = repository.loadFloccusSourceLabel(),
        lastSyncedMs: Long = repository.loadFloccusLastSyncedMs(),
        isSyncing: Boolean = false,
    ) {
        _uiState.update {
            it.copy(
                floccusBookmarks = bookmarks,
                floccusSourceLabel = sourceLabel,
                floccusLastSyncedMs = lastSyncedMs,
                isFloccusSyncing = isSyncing,
            )
        }
        recomputePaletteAsync()
    }

    fun setFloccusUnifiedSearch(unified: Boolean) {
        repository.saveFloccusUnifiedSearch(unified)
        _uiState.update { it.copy(floccusUnifiedSearch = unified) }
        recomputePaletteAsync()
    }

    fun setPrefixConfig(config: PrefixConfig) {
        val normalized = PrefixConfig(
            files = config.filesClean,
            pipes = config.pipesClean,
            bookmarks = config.bookmarksClean,
            apps = config.appsClean,
            history = config.historyClean,
            contacts = config.contactsClean,
            dictionary = config.dictionaryClean,
            clipboard = config.clipboardClean,
            systemSettings = config.systemSettingsClean,
            youtubeHistory = config.youtubeHistoryClean,
            floccus = config.floccusClean,
        )
        repository.savePrefixConfig(normalized)
        _uiState.update { it.copy(prefixConfig = normalized) }
        recomputePaletteAsync()
    }

    fun resetPrefixConfig() {
        val def = PrefixConfig()
        repository.savePrefixConfig(def)
        _uiState.update { it.copy(prefixConfig = def, jsonStatusMessage = "ok: restored default prefixes (f, s, b, app, hist, c, def, clip, set, yth, fl)") }
        recomputePaletteAsync()
    }

    fun syncDeviceState(
        hasContactsPerm: Boolean,
        hasFilesPerm: Boolean,
        contacts: List<ContactItem>,
        files: List<LocalFileItem>,
        apps: List<com.sujan.pipe.model.InstalledAppItem> = _uiState.value.installedApps,
        appShortcuts: List<AppShortcutItem> = _uiState.value.appShortcuts,
        browsers: List<com.sujan.pipe.model.InstalledAppItem> = _uiState.value.installedBrowsers,
        discoveredSystemSettings: List<com.sujan.pipe.model.SystemSettingShortcut> = _uiState.value.discoveredSystemSettings,
        isIndexing: Boolean = false,
    ) {
        _uiState.update {
            it.copy(
                hasContactsPermission = hasContactsPerm,
                hasFilesPermission = hasFilesPerm,
                contacts = contacts,
                installedApps = apps,
                appShortcuts = appShortcuts,
                installedBrowsers = browsers,
                discoveredSystemSettings = discoveredSystemSettings,
                storageFiles = files,
                isIndexingInProgress = isIndexing,
                lastIndexedTimestampMs = repository.loadLastIndexedTimestampMs(),
                indexedFileCount = repository.loadIndexedFileCount().takeIf { c -> c > 0 } ?: files.count { f -> !f.isDirectory },
                indexedFolderCount = repository.loadIndexedFolderCount().takeIf { c -> c > 0 } ?: files.count { f -> f.isDirectory },
            )
        }
        recomputePaletteAsync()
    }

    fun selectSettingsSection(section: SettingsSection) {
        _uiState.update { it.copy(settingsSection = section, jsonStatusMessage = null) }
    }

    fun setHourlyAutoIndexEnabled(enabled: Boolean) {
        repository.saveHourlyAutoIndexEnabled(enabled)
        _uiState.update { it.copy(hourlyAutoIndexEnabled = enabled) }
    }

    fun setIndexingInProgress(inProgress: Boolean) {
        _uiState.update { it.copy(isIndexingInProgress = inProgress) }
    }

    fun updateScopedFolderFiles(files: List<LocalFileItem>) {
        _uiState.update { it.copy(scopedFolderFiles = files) }
        recomputePaletteAsync()
    }

    fun updateStorageFiles(files: List<LocalFileItem>) {
        _uiState.update { it.copy(storageFiles = files) }
        recomputePaletteAsync()
    }

    fun recordItemUsage(usageKey: String) {
        val updated = repository.incrementUsage(usageKey)
        _uiState.update { it.copy(usageCounts = updated) }
        recomputePaletteAsync()
    }

    fun navigateTo(view: PipeView) {
        _uiState.update { it.copy(activeView = view, launchError = null, jsonStatusMessage = null) }
    }

    fun updateSearchInput(newValue: TextFieldValue) {
        val textChanged = _uiState.value.searchInput.text != newValue.text
        _uiState.update { it.copy(searchInput = newValue, launchError = null) }
        if (textChanged) {
            val debounce = if (_uiState.value.storageFiles.size > 2000 && newValue.text.isNotEmpty()) 30L else 0L
            recomputePaletteAsync(debounceMs = debounce)
        }
    }

    fun setSearchTextFromExternal(text: String) {
        _uiState.update {
            it.copy(
                activeView = PipeView.PROMPT,
                searchInput = TextFieldValue(text, TextRange(text.length)),
                launchError = null,
            )
        }
        recomputePaletteAsync()
    }

    fun applyKeywordChip(engine: SearchEngine) {
        val current = _uiState.value.searchInput.text
        val trimmedStart = current.trimStart()
        val tokens = trimmedStart.split(Regex("\\s+"), limit = 2)
        val existingFirst = tokens.firstOrNull().orEmpty()
        val remainder = if (tokens.size > 1) tokens[1] else ""
        val firstMatchesAnyEngine = _uiState.value.engines.any { it.keyword.equals(existingFirst, ignoreCase = true) }

        val updatedText = when {
            trimmedStart.isEmpty() -> "${engine.keyword} "
            firstMatchesAnyEngine && remainder.isNotEmpty() -> "${engine.keyword} $remainder"
            !trimmedStart.contains(' ') -> "${engine.keyword} "
            else -> "${engine.keyword} $trimmedStart"
        }
        _uiState.update {
            it.copy(
                searchInput = TextFieldValue(updatedText, TextRange(updatedText.length)),
                launchError = null,
            )
        }
        recomputePaletteAsync()
    }

    fun applyPrefixAlias(alias: String) {
        val text = "$alias "
        _uiState.update {
            it.copy(
                searchInput = TextFieldValue(text, TextRange(text.length)),
                launchError = null,
            )
        }
        recomputePaletteAsync()
    }

    fun submitSearch(overrideInput: String? = null, onOpenUrl: (String) -> Boolean) {
        val state = _uiState.value
        val raw = overrideInput ?: state.searchInput.text
        val resolution = QueryRouter.resolve(raw, state.engines, state.prefixConfig)
        if (!onOpenUrl(resolution.targetUrl)) {
            _uiState.update { it.copy(launchError = "! could not pipe to ${resolution.targetUrl}") }
            return
        }
        repository.recordResolutionInHistory(raw, resolution)
        _uiState.update { it.copy(history = repository.loadHistory(), launchError = null) }
    }

    fun openAddBookmarkForm(
        prefillTitle: String = "",
        prefillTarget: String = "/storage/emulated/0/",
        prefillKind: BookmarkKind = BookmarkKind.FOLDER,
    ) {
        val suggestedAlias = prefillTitle.lowercase().filter { it.isLetterOrDigit() }.take(6)
        _uiState.update {
            it.copy(
                bookmarkForm = BookmarkFormState(
                    isOpen = true,
                    editingId = null,
                    alias = TextFieldValue(suggestedAlias, TextRange(suggestedAlias.length)),
                    title = TextFieldValue(prefillTitle, TextRange(prefillTitle.length)),
                    target = TextFieldValue(prefillTarget, TextRange(prefillTarget.length)),
                    kind = prefillKind,
                )
            )
        }
    }

    fun openEditBookmarkForm(bm: PipeBookmark) {
        _uiState.update {
            it.copy(
                bookmarkForm = BookmarkFormState(
                    isOpen = true,
                    editingId = bm.id,
                    alias = TextFieldValue(bm.alias, TextRange(bm.alias.length)),
                    title = TextFieldValue(bm.title, TextRange(bm.title.length)),
                    target = TextFieldValue(bm.target, TextRange(bm.target.length)),
                    tags = TextFieldValue(bm.tags, TextRange(bm.tags.length)),
                    kind = bm.kind,
                )
            )
        }
    }

    fun closeBookmarkForm() = _uiState.update { it.copy(bookmarkForm = BookmarkFormState(isOpen = false)) }

    fun updateBookmarkFormAlias(v: TextFieldValue) = _uiState.update {
        it.copy(bookmarkForm = it.bookmarkForm.copy(alias = v, errorText = null))
    }

    fun updateBookmarkFormTitle(v: TextFieldValue) = _uiState.update {
        it.copy(bookmarkForm = it.bookmarkForm.copy(title = v, errorText = null))
    }

    fun updateBookmarkFormTarget(v: TextFieldValue) = _uiState.update {
        it.copy(bookmarkForm = it.bookmarkForm.copy(target = v, errorText = null))
    }

    fun updateBookmarkFormTags(v: TextFieldValue) = _uiState.update {
        it.copy(bookmarkForm = it.bookmarkForm.copy(tags = v, errorText = null))
    }

    fun setPreviewImageFile(file: LocalFileItem?) = _uiState.update {
        it.copy(previewImageFile = file)
    }

    fun setPreferredBrowserPackage(pkg: String) {
        repository.savePreferredBrowserPackage(pkg)
        _uiState.update { it.copy(preferredBrowserPackage = pkg) }
    }

    fun setWhatsAppFlavor(flavor: com.sujan.pipe.model.WhatsAppFlavor) {
        repository.saveWhatsAppFlavor(flavor)
        _uiState.update { it.copy(whatsAppFlavor = flavor) }
        recomputePaletteAsync()
    }

    fun setWhatsAppCountryCode(code: String) {
        val clean = code.filter { it.isDigit() }.take(4)
        repository.saveWhatsAppCountryCode(clean)
        _uiState.update { it.copy(whatsAppCountryCode = clean) }
        recomputePaletteAsync()
    }

    fun addExcludedFolder(pattern: String) {
        val clean = pattern.trim().trimEnd('/')
        if (clean.isEmpty()) return
        val updated = (_uiState.value.excludedFolders + clean).distinctBy { it.lowercase() }
        repository.saveExcludedFolders(updated)
        _uiState.update { it.copy(excludedFolders = updated) }
    }

    fun removeExcludedFolder(pattern: String) {
        val updated = _uiState.value.excludedFolders.filterNot { it.equals(pattern, ignoreCase = true) }
        repository.saveExcludedFolders(updated)
        _uiState.update { it.copy(excludedFolders = updated) }
    }

    fun addExcludedExtension(rawExt: String) {
        val parts = rawExt.split(',', ';', ' ')
            .map { it.trim().lowercase().removePrefix(".") }
            .filter { it.isNotEmpty() }
        if (parts.isEmpty()) return
        val updated = (_uiState.value.excludedExtensions + parts).distinct()
        repository.saveExcludedExtensions(updated)
        _uiState.update { it.copy(excludedExtensions = updated) }
    }

    fun removeExcludedExtension(ext: String) {
        val clean = ext.trim().lowercase().removePrefix(".")
        val updated = _uiState.value.excludedExtensions.filterNot { it.equals(clean, ignoreCase = true) }
        repository.saveExcludedExtensions(updated)
        _uiState.update { it.copy(excludedExtensions = updated) }
    }

    fun hideItemKey(usageKey: String) {
        val updated = repository.hideItemKey(usageKey)
        _uiState.update { it.copy(hiddenItemKeys = updated) }
        recomputePaletteAsync()
    }

    fun unhideItemKey(usageKey: String) {
        val updated = repository.unhideItemKey(usageKey)
        _uiState.update { it.copy(hiddenItemKeys = updated) }
        recomputePaletteAsync()
    }

    fun clearHiddenItemKeys() {
        repository.saveHiddenItemKeys(emptySet())
        _uiState.update { it.copy(hiddenItemKeys = emptySet()) }
        recomputePaletteAsync()
    }

    fun reloadExclusionsAndHiddenFromDisk() {
        _uiState.update {
            it.copy(
                excludedFolders = repository.loadExcludedFolders(),
                excludedExtensions = repository.loadExcludedExtensions(),
                hiddenItemKeys = repository.loadHiddenItemKeys(),
                universalAliases = repository.loadUniversalAliases(),
            )
        }
        recomputePaletteAsync()
    }

    fun setSearchBoxPrefix(prefix: String) {
        repository.saveSearchBoxPrefix(prefix)
        _uiState.update { it.copy(searchBoxPrefix = prefix) }
    }

    fun setSearchBoxPlaceholder(hint: String) {
        repository.saveSearchBoxPlaceholder(hint)
        _uiState.update { it.copy(searchBoxPlaceholder = hint) }
    }

    fun setShowSearchBoxScopeBadge(show: Boolean) {
        repository.saveShowSearchBoxScopeBadge(show)
        _uiState.update { it.copy(showSearchBoxScopeBadge = show) }
    }

    fun setAutoLaunchExactAlias(enabled: Boolean) {
        repository.saveAutoLaunchExactAlias(enabled)
        _uiState.update { it.copy(autoLaunchExactAlias = enabled) }
    }

    fun setShowSearchBoxMenuBtn(show: Boolean) {
        repository.saveShowSearchBoxMenuBtn(show)
        _uiState.update { it.copy(showSearchBoxMenuBtn = show) }
    }

    fun updateBookmarkFormKind(k: BookmarkKind) = _uiState.update {
        val defaultTarget = when (k) {
            BookmarkKind.LINK -> if (it.bookmarkForm.target.text.startsWith("/")) "https://" else it.bookmarkForm.target.text
            else -> if (it.bookmarkForm.target.text.startsWith("http")) "/storage/emulated/0/" else it.bookmarkForm.target.text
        }
        it.copy(
            bookmarkForm = it.bookmarkForm.copy(
                kind = k,
                target = TextFieldValue(defaultTarget, TextRange(defaultTarget.length)),
                errorText = null,
            )
        )
    }

    fun saveBookmarkForm() {
        val state = _uiState.value
        val f = state.bookmarkForm
        val cleanAlias = f.alias.text.trim().lowercase()
        val cleanTitle = f.title.text.trim()
        val cleanTarget = f.target.text.trim()
        val cleanTags = f.tags.text.trim()

        if (cleanTitle.isEmpty() || cleanTarget.isEmpty()) {
            _uiState.update { it.copy(bookmarkForm = f.copy(errorText = "! title and target path/url are required")) }
            return
        }
        if (cleanAlias.any { it.isWhitespace() }) {
            _uiState.update { it.copy(bookmarkForm = f.copy(errorText = "! alias cannot contain spaces")) }
            return
        }

        val updated = if (f.editingId != null) {
            state.bookmarks.map { existing ->
                if (existing.id == f.editingId) {
                    existing.copy(alias = cleanAlias, title = cleanTitle, target = cleanTarget, kind = f.kind, tags = cleanTags)
                } else existing
            }
        } else {
            state.bookmarks + PipeBookmark(
                id = "bm_${System.currentTimeMillis()}",
                alias = cleanAlias,
                title = cleanTitle,
                target = cleanTarget,
                kind = f.kind,
                tags = cleanTags,
            )
        }
        repository.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated, bookmarkForm = BookmarkFormState(isOpen = false)) }
        recomputePaletteAsync()
    }

    fun deleteBookmark(bm: PipeBookmark) {
        val current = _uiState.value.bookmarks
        val idx = current.indexOfFirst { it.id == bm.id }
        if (idx < 0) return
        val updated = current.toMutableList().apply { removeAt(idx) }
        repository.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated) }
        postUndo("deleted bookmark ${bm.title}", UndoPayload.DeletedBookmark(bm, idx))
        recomputePaletteAsync()
    }

    fun quickSaveBookmark(
        alias: String,
        title: String,
        target: String,
        kind: BookmarkKind,
        tags: String = "",
        editingId: String? = null,
    ) {
        val cleanAlias = alias.trim().lowercase().filter { !it.isWhitespace() }
        val cleanTitle = title.trim().ifEmpty { cleanAlias.ifEmpty { "Bookmark" } }
        val cleanTarget = target.trim()
        val cleanTags = tags.trim()
        if (cleanTarget.isEmpty()) {
            _uiState.update { it.copy(launchError = "! bookmark url or path is required") }
            return
        }
        val current = _uiState.value.bookmarks
        val existingIdx = when {
            editingId != null -> current.indexOfFirst { it.id == editingId }
            cleanAlias.isNotEmpty() -> current.indexOfFirst { it.alias.equals(cleanAlias, ignoreCase = true) }
            else -> -1
        }

        val updated = if (existingIdx >= 0) {
            current.mapIndexed { idx, bm ->
                if (idx == existingIdx) {
                    bm.copy(alias = cleanAlias, title = cleanTitle, target = cleanTarget, kind = kind, tags = cleanTags.ifEmpty { bm.tags })
                } else bm
            }
        } else {
            current + PipeBookmark(
                id = "bm_${System.currentTimeMillis()}",
                alias = cleanAlias,
                title = cleanTitle,
                target = cleanTarget,
                kind = kind,
                tags = cleanTags,
            )
        }
        repository.saveBookmarks(updated)
        val bPre = _uiState.value.prefixConfig.bookmarksClean
        _uiState.update {
            it.copy(
                bookmarks = updated,
                searchInput = TextFieldValue(""),
                launchError = null,
                jsonStatusMessage = "ok: saved bookmark [$bPre ${cleanAlias.ifEmpty { cleanTitle }}]",
            )
        }
        recomputePaletteAsync()
    }

    fun quickSavePipe(keyword: String, name: String, rawUrl: String, editingId: String? = null) {
        val cleanKey = keyword.trim().lowercase().filter { !it.isWhitespace() }
        val cleanName = name.trim().ifEmpty { cleanKey.uppercase() }
        val cleanUrl = QueryRouter.normalizePipeUrlTemplate(rawUrl)
        if (cleanKey.isEmpty() || cleanUrl.isEmpty()) {
            _uiState.update { it.copy(launchError = "! pipe keyword and url are required") }
            return
        }
        val current = _uiState.value.engines
        val existingIdx = when {
            editingId != null -> current.indexOfFirst { it.id == editingId }
            else -> current.indexOfFirst { it.keyword.equals(cleanKey, ignoreCase = true) }
        }
        val updated = if (existingIdx >= 0) {
            current.mapIndexed { idx, eng ->
                if (idx == existingIdx) eng.copy(name = cleanName, keyword = cleanKey, urlTemplate = cleanUrl) else eng
            }
        } else {
            current + SearchEngine(
                id = "eng_${cleanKey}_${System.currentTimeMillis()}",
                name = cleanName,
                keyword = cleanKey,
                urlTemplate = cleanUrl,
                colorRole = EngineColorRole.ACCENT2,
                isDefault = false,
            )
        }
        repository.saveEngines(updated)
        val sPre = _uiState.value.prefixConfig.pipesClean
        _uiState.update {
            it.copy(
                engines = repository.loadEngines(),
                searchInput = TextFieldValue(""),
                launchError = null,
                jsonStatusMessage = "ok: saved pipe [$sPre $cleanKey] $cleanName",
            )
        }
        recomputePaletteAsync()
    }

    fun quickRemoveById(isBookmark: Boolean, targetId: String, isHistory: Boolean = false) {
        when {
            isHistory -> {
                val h = _uiState.value.history.firstOrNull { it.id.toString() == targetId } ?: return
                deleteHistoryItem(h)
                _uiState.update { it.copy(searchInput = TextFieldValue(""), launchError = null) }
                recomputePaletteAsync()
            }
            isBookmark -> {
                val bm = _uiState.value.bookmarks.firstOrNull { it.id == targetId } ?: return
                deleteBookmark(bm)
                _uiState.update { it.copy(searchInput = TextFieldValue(""), launchError = null) }
                recomputePaletteAsync()
            }
            else -> {
                val eng = _uiState.value.engines.firstOrNull { it.id == targetId } ?: return
                deleteEngine(eng)
                _uiState.update { it.copy(searchInput = TextFieldValue(""), launchError = null) }
                recomputePaletteAsync()
            }
        }
    }

    fun deleteHistoryItem(entry: SearchHistoryEntry) {
        val current = _uiState.value.history
        val idx = current.indexOfFirst { it.id == entry.id }
        if (idx < 0) return
        val updated = current.toMutableList().apply { removeAt(idx) }
        repository.saveHistory(updated)
        _uiState.update { it.copy(history = updated) }
        postUndo("deleted \"${entry.rawInput.take(18)}\"", UndoPayload.DeletedHistoryItem(entry, idx))
        recomputePaletteAsync()
    }

    fun clearAllHistory() {
        val prev = _uiState.value.history
        if (prev.isEmpty()) return
        repository.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList()) }
        postUndo("cleared ${prev.size} history items", UndoPayload.ClearedHistory(prev))
        recomputePaletteAsync()
    }

    fun openAddEngineForm() {
        _uiState.update { it.copy(engineForm = EngineFormState(isOpen = true)) }
    }

    fun openEditEngineForm(e: SearchEngine) {
        _uiState.update {
            it.copy(
                engineForm = EngineFormState(
                    isOpen = true,
                    editingId = e.id,
                    name = TextFieldValue(e.name, TextRange(e.name.length)),
                    keyword = TextFieldValue(e.keyword, TextRange(e.keyword.length)),
                    urlTemplate = TextFieldValue(e.urlTemplate, TextRange(e.urlTemplate.length)),
                    glyph = e.glyph,
                    colorRole = e.colorRole,
                    isDefault = e.isDefault,
                )
            )
        }
    }

    fun closeEngineForm() = _uiState.update { it.copy(engineForm = EngineFormState(isOpen = false)) }

    fun updateFormName(v: TextFieldValue) = _uiState.update { s ->
        s.copy(engineForm = revalidate(s.engineForm.copy(name = v), s.engines))
    }

    fun updateFormKeyword(v: TextFieldValue) = _uiState.update { s ->
        s.copy(engineForm = revalidate(s.engineForm.copy(keyword = v), s.engines))
    }

    fun updateFormUrlTemplate(v: TextFieldValue) = _uiState.update { s ->
        s.copy(engineForm = revalidate(s.engineForm.copy(urlTemplate = v), s.engines))
    }

    fun updateFormColorRole(r: EngineColorRole) = _uiState.update { s ->
        s.copy(engineForm = s.engineForm.copy(colorRole = r))
    }

    fun updateFormDefault(d: Boolean) = _uiState.update { s ->
        s.copy(engineForm = s.engineForm.copy(isDefault = d))
    }

    private fun revalidate(form: EngineFormState, engines: List<SearchEngine>): EngineFormState =
        form.copy(
            errors = QueryRouter.validateEngine(
                name = form.name.text,
                keyword = form.keyword.text,
                urlTemplate = form.urlTemplate.text,
                existingEngines = engines,
                editingEngineId = form.editingId,
            )
        )

    fun saveEngineForm() {
        val s = _uiState.value
        val validated = revalidate(s.engineForm, s.engines)
        if (!validated.errors.isValid) {
            _uiState.update { it.copy(engineForm = validated) }
            return
        }
        val cleanName = validated.name.text.trim()
        val cleanKey = validated.keyword.text.trim().lowercase()
        val cleanUrl = validated.urlTemplate.text.trim()

        val updated = if (validated.editingId != null) {
            s.engines.map { existing ->
                if (existing.id == validated.editingId) {
                    existing.copy(
                        name = cleanName, keyword = cleanKey, urlTemplate = cleanUrl,
                        colorRole = validated.colorRole, isDefault = validated.isDefault || existing.isDefault,
                    )
                } else if (validated.isDefault) existing.copy(isDefault = false) else existing
            }
        } else {
            val created = SearchEngine(
                id = "eng_${cleanKey}_${System.currentTimeMillis()}",
                name = cleanName, keyword = cleanKey, urlTemplate = cleanUrl,
                colorRole = validated.colorRole, isDefault = validated.isDefault,
            )
            val base = if (validated.isDefault) s.engines.map { it.copy(isDefault = false) } else s.engines
            base + created
        }
        repository.saveEngines(updated)
        _uiState.update { it.copy(engines = repository.loadEngines(), engineForm = EngineFormState(isOpen = false)) }
        recomputePaletteAsync()
    }

    fun setDefaultEngine(id: String) {
        val updated = _uiState.value.engines.map { it.copy(isDefault = it.id == id) }
        repository.saveEngines(updated)
        _uiState.update { it.copy(engines = updated) }
        recomputePaletteAsync()
    }

    fun moveEngine(index: Int, delta: Int) {
        val list = _uiState.value.engines.toMutableList()
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        val item = list.removeAt(index)
        list.add(target, item)
        repository.saveEngines(list)
        _uiState.update { it.copy(engines = list) }
        recomputePaletteAsync()
    }

    fun deleteEngine(engine: SearchEngine) {
        val current = _uiState.value.engines
        if (current.size <= 1) return
        val idx = current.indexOfFirst { it.id == engine.id }
        if (idx < 0) return
        val rem = current.toMutableList().apply { removeAt(idx) }
        if (engine.isDefault && rem.isNotEmpty()) rem[0] = rem[0].copy(isDefault = true)
        repository.saveEngines(rem)
        _uiState.update { it.copy(engines = rem) }
        postUndo("deleted |${engine.keyword}", UndoPayload.DeletedEngine(engine, idx))
        recomputePaletteAsync()
    }

    fun resetEnginesToDefault() {
        val prev = _uiState.value.engines
        repository.saveEngines(DefaultEngines.LIST)
        _uiState.update { it.copy(engines = DefaultEngines.LIST, jsonStatusMessage = "ok: reset to ${DefaultEngines.LIST.size} default pipes") }
        postUndo("reset engines to defaults", UndoPayload.ResetEngines(prev))
        recomputePaletteAsync()
    }

    fun setThemeMode(m: ThemeMode) {
        repository.saveThemeMode(m)
        _uiState.update { it.copy(themeMode = m) }
    }

    fun setPaletteChoice(c: PaletteChoice) {
        repository.savePaletteChoice(c)
        _uiState.update { it.copy(paletteChoice = c) }
    }

    fun setMonochromeAppIcons(enabled: Boolean) {
        repository.saveMonochromeAppIcons(enabled)
        _uiState.update { it.copy(monochromeAppIcons = enabled) }
    }

    fun setHistoryEnabled(e: Boolean) {
        repository.setHistoryEnabled(e)
        _uiState.update { it.copy(historyEnabled = e) }
    }

    fun setOverlayOpacity(alpha: Float) {
        val clamped = alpha.coerceIn(0.15f, 1.0f)
        repository.saveOverlayOpacity(clamped)
        _uiState.update { it.copy(overlayOpacity = clamped) }
    }

    fun setOverlayDimAmount(dim: Float) {
        val clamped = dim.coerceIn(0.0f, 0.85f)
        repository.saveOverlayDimAmount(clamped)
        _uiState.update { it.copy(overlayDimAmount = clamped) }
    }

    fun setOverlayBlurRadiusDp(dp: Int) {
        val clamped = dp.coerceIn(0, 40)
        repository.saveOverlayBlurRadiusDp(clamped)
        _uiState.update { it.copy(overlayBlurRadiusDp = clamped) }
    }

    fun setOverlayCornerRadiusDp(dp: Int) {
        val clamped = dp.coerceIn(0, 28)
        repository.saveOverlayCornerRadiusDp(clamped)
        _uiState.update { it.copy(overlayCornerRadiusDp = clamped) }
    }

    fun setOverlayBottomAnchored(bottom: Boolean) {
        repository.saveOverlayBottomAnchored(bottom)
        _uiState.update { it.copy(overlayBottomAnchored = bottom) }
    }

    fun setOverlayForceDark(forceDark: Boolean) {
        repository.saveOverlayForceDark(forceDark)
        _uiState.update { it.copy(overlayForceDark = forceDark) }
    }

    fun setOverlayShowIdleSuggestions(show: Boolean) {
        repository.saveOverlayShowIdleSuggestions(show)
        _uiState.update { it.copy(overlayShowIdleSuggestions = show) }
    }

    fun setExternalTextMode(m: ExternalTextMode) {
        repository.saveExternalTextMode(m)
        _uiState.update { it.copy(externalTextMode = m) }
    }

    fun openJsonDialog(m: JsonDialogMode) = _uiState.update { it.copy(jsonDialogMode = m, jsonStatusMessage = null) }
    fun closeJsonDialog() = _uiState.update { it.copy(jsonDialogMode = null) }

    // Full v3 JSON Backup (bundles pipes, bookmarks, search history, YT watch history, Floccus bookmarks, aliases, prefixes, and all app settings)
    fun exportJsonString(): String = QueryRouter.exportFullBackupToJson(repository.buildFullBackupBundle())

    fun importJsonBundle(rawJson: String): Pair<com.sujan.pipe.model.FullBackupBundle?, String?> = try {
        val bundle = QueryRouter.importFullBackupFromJson(rawJson)
        repository.applyFullBackupBundle(bundle)
        val restoredYtCount = com.sujan.pipe.data.OfflineYouTubeHistoryManager.peekMemoryHistory().size
        val restoredFloccus = com.sujan.pipe.data.FloccusBookmarkManager.peekMemoryBookmarks()
        val parts = buildList {
            add("${bundle.engines.size} pipes")
            if (bundle.bookmarks.isNotEmpty()) add("${bundle.bookmarks.size} bookmarks")
            if (bundle.floccusBookmarks.isNotEmpty()) add("${bundle.floccusBookmarks.size} floccus")
            if (bundle.youtubeHistory.isNotEmpty()) add("${bundle.youtubeHistory.size} yt watches")
            if (bundle.universalAliases.isNotEmpty()) add("${bundle.universalAliases.size} aliases")
        }
        _uiState.update {
            it.copy(
                engines = repository.loadEngines(),
                bookmarks = repository.loadBookmarks(),
                history = repository.loadHistory(),
                prefixConfig = repository.loadPrefixConfig(),
                excludedFolders = repository.loadExcludedFolders(),
                excludedExtensions = repository.loadExcludedExtensions(),
                hiddenItemKeys = repository.loadHiddenItemKeys(),
                usageCounts = repository.loadUsageCounts(),
                universalAliases = repository.loadUniversalAliases(),
                whatsAppCountryCode = repository.loadWhatsAppCountryCode(),
                whatsAppFlavor = repository.loadWhatsAppFlavor(),
                preferredBrowserPackage = repository.loadPreferredBrowserPackage(),
                themeMode = repository.loadThemeMode(),
                paletteChoice = repository.loadPaletteChoice(),
                monochromeAppIcons = repository.loadMonochromeAppIcons(),
                historyEnabled = repository.isHistoryEnabled(),
                externalTextMode = repository.loadExternalTextMode(),
                hourlyAutoIndexEnabled = repository.loadHourlyAutoIndexEnabled(),
                autoLaunchExactAlias = repository.loadAutoLaunchExactAlias(),
                overlayOpacity = repository.loadOverlayOpacity(),
                overlayDimAmount = repository.loadOverlayDimAmount(),
                overlayBlurRadiusDp = repository.loadOverlayBlurRadiusDp(),
                overlayCornerRadiusDp = repository.loadOverlayCornerRadiusDp(),
                overlayBottomAnchored = repository.loadOverlayBottomAnchored(),
                overlayForceDark = repository.loadOverlayForceDark(),
                overlayShowIdleSuggestions = repository.loadOverlayShowIdleSuggestions(),
                searchBoxPrefix = repository.loadSearchBoxPrefix(),
                searchBoxPlaceholder = repository.loadSearchBoxPlaceholder(),
                showSearchBoxScopeBadge = repository.loadShowSearchBoxScopeBadge(),
                showSearchBoxMenuBtn = repository.loadShowSearchBoxMenuBtn(),
                youtubeHistoryEnabled = repository.loadYouTubeHistoryEnabled(),
                youtubeSaveThumbnails = repository.loadYouTubeSaveThumbnails(),
                youtubeResolveVideoId = repository.loadYouTubeResolveVideoId(),
                youtubeKeepAliveEnabled = repository.loadYouTubeKeepAliveEnabled(),
                youtubeMonitoredPackagesCustom = repository.hasCustomYouTubeMonitoredPackages(),
                youtubeMonitoredPackages = repository.loadYouTubeMonitoredPackages(),
                youtubeHistoryCount = maxOf(it.youtubeHistoryCount, restoredYtCount),
                floccusBookmarks = if (restoredFloccus.isNotEmpty()) restoredFloccus else it.floccusBookmarks,
                floccusSourceLabel = repository.loadFloccusSourceLabel(),
                floccusUnifiedSearch = repository.loadFloccusUnifiedSearch(),
                jsonDialogMode = null,
                jsonStatusMessage = "ok: restored ${parts.joinToString(", ")}",
            )
        }
        recomputePaletteAsync()
        bundle to null
    } catch (e: IllegalArgumentException) {
        null to (e.message ?: "! invalid json")
    }

    fun importJsonString(rawJson: String): String? = importJsonBundle(rawJson).second

    fun setJsonStatusMessage(msg: String?) = _uiState.update { it.copy(jsonStatusMessage = msg) }

    private fun postUndo(msg: String, payload: UndoPayload) {
        undoJob?.cancel()
        _uiState.update { it.copy(undoBanner = UndoBannerState(msg, payload)) }
        undoJob = viewModelScope.launch {
            delay(6_000)
            _uiState.update { it.copy(undoBanner = null) }
        }
    }

    fun performUndo() {
        val banner = _uiState.value.undoBanner ?: return
        undoJob?.cancel()
        when (val p = banner.payload) {
            is UndoPayload.DeletedEngine -> {
                val base = if (p.engine.isDefault) {
                    _uiState.value.engines.map { it.copy(isDefault = false) }.toMutableList()
                } else {
                    _uiState.value.engines.toMutableList()
                }
                base.add(p.index.coerceIn(0, base.size), p.engine)
                repository.saveEngines(base)
                _uiState.update { it.copy(engines = base, undoBanner = null) }
            }
            is UndoPayload.ResetEngines -> {
                repository.saveEngines(p.previousEngines)
                _uiState.update { it.copy(engines = p.previousEngines, undoBanner = null) }
            }
            is UndoPayload.DeletedBookmark -> {
                val list = _uiState.value.bookmarks.toMutableList()
                list.add(p.index.coerceIn(0, list.size), p.bookmark)
                repository.saveBookmarks(list)
                _uiState.update { it.copy(bookmarks = list, undoBanner = null) }
            }
            is UndoPayload.DeletedHistoryItem -> {
                val list = _uiState.value.history.toMutableList()
                list.add(p.index.coerceIn(0, list.size), p.entry)
                repository.saveHistory(list)
                _uiState.update { it.copy(history = list, undoBanner = null) }
            }
            is UndoPayload.ClearedHistory -> {
                repository.saveHistory(p.previousEntries)
                _uiState.update { it.copy(history = p.previousEntries, undoBanner = null) }
            }
        }
        recomputePaletteAsync()
    }

    fun dismissUndo() {
        undoJob?.cancel()
        _uiState.update { it.copy(undoBanner = null) }
    }

    class Factory(private val repository: PipeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PipeViewModel(repository) as T
    }
}
