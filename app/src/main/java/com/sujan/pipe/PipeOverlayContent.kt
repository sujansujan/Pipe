package com.sujan.pipe

import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sujan.pipe.data.DeviceIntegrationManager
import com.sujan.pipe.data.FloccusBookmarkManager
import com.sujan.pipe.data.OfflineDictionaryManager
import com.sujan.pipe.data.OfflineYouTubeHistoryManager
import com.sujan.pipe.data.PipeRepository
import com.sujan.pipe.service.YouTubeWatchListenerService
import com.sujan.pipe.domain.ClipActionKind
import com.sujan.pipe.domain.DirectNumberPrimaryMode
import com.sujan.pipe.domain.PaletteItem
import com.sujan.pipe.domain.ParsedCalendarEvent
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.domain.QuickAddKind
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.AppShortcutKind
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.ContactQuickAction
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.EngineColorRole
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.InstalledAppItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.SystemSettingShortcut
import com.sujan.pipe.model.UniversalAlias
import com.sujan.pipe.model.WhatsAppFlavor
import com.sujan.pipe.model.YouTubeWatchEntry
import com.sujan.pipe.ui.AsciiContactAvatar
import com.sujan.pipe.ui.AsciiFaviconBadge
import com.sujan.pipe.ui.AsciiFileTypeBadge
import com.sujan.pipe.ui.AsciiDictionaryDetailDialog
import com.sujan.pipe.ui.AsciiImagePreviewDialog
import com.sujan.pipe.ui.AsciiThumbnailBadge
import com.sujan.pipe.ui.AsciiBracketIconButton
import com.sujan.pipe.ui.AsciiYouTubeThumbBadge
import com.sujan.pipe.ui.OverlayActionsPanel
import com.sujan.pipe.ui.PipeActionGlyph
import com.sujan.pipe.ui.PipeActionIcon
import com.sujan.pipe.ui.QuickAddInlineCard
import com.sujan.pipe.ui.buildOverlayActionsForItem
import com.sujan.pipe.ui.compactScopeLabel
import com.sujan.pipe.ui.describeActionTarget
import com.sujan.pipe.ui.glyphForScopeMode
import com.sujan.pipe.ui.ascii.AsciiButton
import com.sujan.pipe.ui.ascii.AsciiText
import com.sujan.pipe.ui.ascii.AsciiTextField
import com.sujan.pipe.ui.ascii.AsciiType
import com.sujan.pipe.ui.ascii.LocalAscii
import com.sujan.pipe.ui.ascii.NerdGlyph
import com.sujan.pipe.ui.ascii.NerdIcon
import com.sujan.pipe.ui.ascii.PipeTheme
import com.sujan.pipe.ui.ascii.ThemeMode
import com.sujan.pipe.ui.buildFzfHighlightedText
import com.sujan.pipe.ui.extractAliasTargetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface OverlayUndoAction {
    data class UnhideItem(val key: String, val label: String) : OverlayUndoAction
    data class RestoreFolder(val exactPath: String, val label: String) : OverlayUndoAction
    data class RestoreExtension(val ext: String) : OverlayUndoAction
}

@Composable
internal fun SleekRaycastOverlay(
    launchNonce: Long = 0L,
    initialQuery: String,
    initialOpenCalcMode: Boolean = false,
    initialOpenQuickAdd: Boolean = false,
    engines: List<SearchEngine>,
    bookmarks: List<PipeBookmark>,
    prefixes: PrefixConfig,
    history: List<SearchHistoryEntry>,
    initialUsage: Map<String, Int>,
    initialUniversalAliases: List<UniversalAlias> = emptyList(),
    initialHiddenItemKeys: Set<String> = emptySet(),
    cardOpacity: Float,
    cornerRadiusDp: Int,
    bottomAnchored: Boolean,
    showIdleSuggestions: Boolean,
    promptPrefix: String,
    placeholderText: String,
    showScopeBadge: Boolean,
    showMenuBtn: Boolean,
    whatsAppFlavor: WhatsAppFlavor = WhatsAppFlavor.BOTH,
    whatsAppCountryCode: String = "977",
    autoLaunchExactAlias: Boolean = false,
    monochromeAppIcons: Boolean = false,
    initialCachedContacts: List<ContactItem> = emptyList(),
    initialCachedFiles: List<LocalFileItem>,
    initialCachedApps: List<InstalledAppItem>,
    initialCachedShortcuts: List<AppShortcutItem> = emptyList(),
    initialCachedFloccus: List<FloccusBookmarkItem> = emptyList(),
    initialCachedDiscoveredSettings: List<SystemSettingShortcut> = emptyList(),
    floccusUnifiedSearch: Boolean = true,
    initialDictInstalled: Boolean = false,
    initialYtListenerEnabled: Boolean = false,
    initialYtHistoryCount: Int = 0,
    searchDictionaryOnDemand: suspend (String) -> List<DictionaryEntry>,
    searchYouTubeHistoryOnDemand: suspend (String, Int) -> Pair<List<YouTubeWatchEntry>, Int> = { _, _ -> emptyList<YouTubeWatchEntry>() to 0 },
    onOpenYouTubeWatch: (YouTubeWatchEntry, Boolean) -> Unit = { _, _ -> },
    onDeleteYouTubeWatch: suspend (YouTubeWatchEntry) -> Int = { 0 },
    onOpenYouTubeSettings: () -> Unit = {},
    loadContacts: suspend () -> List<ContactItem>,
    loadApps: suspend () -> List<InstalledAppItem>,
    loadShortcuts: suspend () -> List<AppShortcutItem> = { emptyList() },
    loadDiscoveredSettings: suspend () -> List<SystemSettingShortcut> = { emptyList() },
    loadFloccus: suspend () -> List<FloccusBookmarkItem> = { emptyList() },
    loadFiles: suspend (String?) -> List<LocalFileItem>,
    refreshRecentFiles: suspend () -> List<LocalFileItem> = { emptyList() },
    syncDeltaFiles: suspend () -> List<LocalFileItem> = { emptyList() },
    onRecordUsage: (String) -> Map<String, Int>,
    onSaveUniversalAliases: (List<UniversalAlias>) -> Unit = {},
    onHideItemKey: (String) -> Set<String> = { emptySet() },
    onUnhideItemKey: (String) -> Set<String> = { emptySet() },
    onExcludeFolderPath: suspend (String) -> List<LocalFileItem> = { emptyList() },
    onRemoveExcludedFolderPath: suspend (String) -> List<LocalFileItem> = { emptyList() },
    onExcludeFileExtension: suspend (String) -> List<LocalFileItem> = { emptyList() },
    onRemoveExcludedFileExtension: suspend (String) -> List<LocalFileItem> = { emptyList() },
    onOpenContainingFolder: (String) -> Boolean = { false },
    onDispatchUrl: (String, String) -> Boolean,
    onOpenPath: (String) -> Boolean,
    onShareFile: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit = {},
    onAppInfoApp: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit = {},
    onDialNumber: (String) -> Unit,
    onSmsNumber: (String) -> Unit = {},
    onWhatsAppNumber: (String) -> Unit,
    onWhatsAppBusinessNumber: (String) -> Unit = {},
    onWhatsAppDirectWithMsg: (String, String?, String) -> Unit = { _, _, _ -> },
    onOpenSystemSetting: (SystemSettingShortcut) -> Unit = {},
    onStartTimer: (Int, String, Boolean) -> Unit = { _, _, _ -> },
    onSetAlarm: (Int, Int, String, Boolean) -> Unit = { _, _, _, _ -> },
    onInsertCalendarEvent: (ParsedCalendarEvent, Boolean) -> Boolean = { _, _ -> false },
    onSaveNewContact: (String, String) -> Boolean,
    onSaveBookmarksList: (List<PipeBookmark>) -> Unit,
    onSaveEnginesList: (List<SearchEngine>) -> Unit,
    onSaveHistoryList: (List<SearchHistoryEntry>) -> Unit = {},
    onOpenFullApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val windowInfo = LocalWindowInfo.current
    var focusedLaunchNonce by remember { mutableStateOf(-1L) }

    var input by remember(launchNonce, initialQuery) {
        mutableStateOf(TextFieldValue(initialQuery, TextRange(initialQuery.length)))
    }
    var activeEngines by remember { mutableStateOf(engines) }
    var activeBookmarks by remember { mutableStateOf(bookmarks) }
    var activeHistory by remember { mutableStateOf(history) }
    var universalAliases by remember { mutableStateOf(initialUniversalAliases) }
    var hiddenItemKeys by remember { mutableStateOf(initialHiddenItemKeys) }
    var actionsMenuOpen by remember { mutableStateOf(false) }
    var actionsMenuTarget by remember { mutableStateOf<PaletteItem?>(null) }
    var aliasEditTarget by remember { mutableStateOf<UniversalAlias?>(null) }
    var aliasEditText by remember { mutableStateOf(TextFieldValue("")) }
    var usageMap by remember { mutableStateOf(initialUsage) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var pendingUndo by remember { mutableStateOf<OverlayUndoAction?>(null) }
    val haptics = LocalHapticFeedback.current
    var inlineQuickAdd by remember {
        mutableStateOf<PaletteItem.QuickAddAction?>(
            if (initialOpenQuickAdd) {
                PaletteItem.QuickAddAction(
                    kind = QuickAddKind.BOOKMARK,
                    title = "Quick Add",
                    subtitle = "",
                    isReadyToCommit = false,
                )
            } else null
        )
    }
    var contacts by remember { mutableStateOf(initialCachedContacts) }
    var installedApps by remember { mutableStateOf(initialCachedApps) }
    var appShortcuts by remember { mutableStateOf(initialCachedShortcuts) }
    var discoveredSettings by remember { mutableStateOf(initialCachedDiscoveredSettings) }
    var floccusBookmarks by remember { mutableStateOf(initialCachedFloccus) }
    var storageFiles by remember { mutableStateOf(initialCachedFiles) }
    var scopedFiles by remember { mutableStateOf<List<LocalFileItem>>(emptyList()) }
    var dictionaryMatches by remember { mutableStateOf<List<DictionaryEntry>>(emptyList()) }
    var activeDictEntry by remember { mutableStateOf<DictionaryEntry?>(null) }
    var ytHistoryMatches by remember { mutableStateOf<List<YouTubeWatchEntry>>(emptyList()) }
    var ytHistoryTotalCount by remember { mutableStateOf(initialYtHistoryCount) }
    var expandedFolderPath by remember { mutableStateOf<String?>(null) }
    var expandedFolderChildren by remember { mutableStateOf<List<LocalFileItem>>(emptyList()) }
    var previewImageFile by remember { mutableStateOf<LocalFileItem?>(null) }
    var clipText by remember { mutableStateOf("") }
    var isCalcMode by remember(launchNonce) { mutableStateOf(initialOpenCalcMode) }
    var calcExpression by remember { mutableStateOf("") }
    var calcTape by remember { mutableStateOf<List<com.sujan.pipe.domain.CalcTapeEntry>>(emptyList()) }
    val focusManager = LocalFocusManager.current
    val dictInstalled = initialDictInstalled

    LaunchedEffect(launchNonce) {
        inlineQuickAdd = if (initialOpenQuickAdd) {
            PaletteItem.QuickAddAction(
                kind = QuickAddKind.BOOKMARK,
                title = "Quick Add",
                subtitle = "",
                isReadyToCommit = false,
            )
        } else null
        aliasEditTarget = null
        actionsMenuOpen = false
        actionsMenuTarget = null
        errorMsg = null
        statusMsg = null
        pendingUndo = null
    }

    // Auto-dismiss transient status toasts (longer window when an inline undo button is active)
    LaunchedEffect(statusMsg, pendingUndo) {
        if (statusMsg != null) {
            delay(if (pendingUndo != null) 4500L else 3200L)
            statusMsg = null
            pendingUndo = null
        }
    }

    LaunchedEffect(errorMsg) {
        if (errorMsg != null) {
            delay(4000L)
            errorMsg = null
        }
    }

    // Single authoritative focus/IME trigger: waits until the overlay window actually has focus
    // and fires strictly once per launchNonce, preventing Android's stateAlwaysVisible + restartInput
    // double-open bounce.
    LaunchedEffect(launchNonce, windowInfo.isWindowFocused) {
        if (!windowInfo.isWindowFocused || focusedLaunchNonce == launchNonce) return@LaunchedEffect
        focusedLaunchNonce = launchNonce
        runCatching {
            if (initialOpenCalcMode) {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            } else {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val enterCalcMode: (String) -> Unit = { seedExpr ->
        inlineQuickAdd = null
        aliasEditTarget = null
        actionsMenuOpen = false
        actionsMenuTarget = null
        errorMsg = null
        statusMsg = null
        if (seedExpr.isNotBlank()) {
            calcExpression = com.sujan.pipe.domain.PipeCalculator.prettifyExpression(seedExpr)
        }
        isCalcMode = true
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val exitCalcMode: () -> Unit = {
        isCalcMode = false
        val t = input.text.trimStart().lowercase()
        if (t.startsWith("=") || t == "calc" || t.startsWith("calc ") || t == "calculator" || t.startsWith("calculator ")) {
            input = TextFieldValue("")
        }
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = isCalcMode) {
        exitCalcMode()
    }

    // Synchronized 185ms FastOutSlowIn entrance curve matching Android system IME animation
    val enterAnim = remember { Animatable(0f) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeTargetRefPx = remember(density) { with(density) { 260.dp.toPx().coerceAtLeast(1f) } }
    val slideDistancePx = remember(density, bottomAnchored) {
        with(density) { (if (bottomAnchored) 22.dp else -18.dp).toPx() }
    }

    val parsedCommand = remember(input.text, activeBookmarks, activeEngines, prefixes) {
        QueryRouter.parsePromptCommand(input.text, activeBookmarks, activeEngines, prefixes)
    }

    // Read clipboard ONLY when entering clipboard/quick-add/direct-number mode (zero IPC on startup or normal typing)
    LaunchedEffect(parsedCommand.mode, inlineQuickAdd != null) {
        if (parsedCommand.mode == PromptIntentMode.CLIPBOARD_ONLY ||
            parsedCommand.mode == PromptIntentMode.ADD_COMMAND ||
            parsedCommand.mode == PromptIntentMode.DIRECT_NUMBER_ONLY ||
            inlineQuickAdd != null
        ) {
            clipText = runCatching { clipboard.getText()?.text?.trim().orEmpty() }.getOrDefault("")
        }
    }

    // Strictly on-demand dictionary seek only when `def <word>` is active
    LaunchedEffect(parsedCommand.mode, parsedCommand.filterQuery, dictInstalled) {
        if (parsedCommand.mode == PromptIntentMode.DICTIONARY_ONLY && dictInstalled) {
            dictionaryMatches = searchDictionaryOnDemand(parsedCommand.filterQuery)
        } else if (parsedCommand.mode != PromptIntentMode.DICTIONARY_ONLY && dictionaryMatches.isNotEmpty()) {
            dictionaryMatches = emptyList()
        }
    }

    // Ultra-fast recent downloads/screenshots refresh when entering `f` / `f recent` mode
    LaunchedEffect(parsedCommand.mode) {
        if (parsedCommand.mode == PromptIntentMode.FILES_ONLY) {
            val fresh = refreshRecentFiles()
            if (fresh.isNotEmpty()) {
                storageFiles = fresh
            }
        }
    }

    // On-demand offline YouTube watch history search (`yth <query>` or under `yt`/`ytt`/`ytw`/`ytm`)
    val isYtEngineMode = parsedCommand.mode == PromptIntentMode.ENGINE_ONLY &&
        parsedCommand.matchedEngine?.keyword?.lowercase() in setOf("yt", "ytt", "ytw", "ytm")
    LaunchedEffect(parsedCommand.mode, parsedCommand.filterQuery, isYtEngineMode, ytHistoryTotalCount) {
        if (parsedCommand.mode == PromptIntentMode.YOUTUBE_HISTORY_ONLY) {
            val (matches, total) = searchYouTubeHistoryOnDemand(parsedCommand.filterQuery, 10)
            ytHistoryMatches = matches
            ytHistoryTotalCount = total
        } else if (isYtEngineMode) {
            val (matches, total) = searchYouTubeHistoryOnDemand(parsedCommand.filterQuery, 3)
            ytHistoryMatches = matches
            ytHistoryTotalCount = total
        } else if (ytHistoryMatches.isNotEmpty()) {
            ytHistoryMatches = emptyList()
        }
    }

    var results by remember {
        mutableStateOf(
            if (initialQuery.isBlank() && !showIdleSuggestions) {
                emptyList()
            } else {
                QueryRouter.buildPaletteResults(
                    rawInput = initialQuery,
                    engines = activeEngines,
                    bookmarks = activeBookmarks,
                    contacts = initialCachedContacts,
                    storageFiles = initialCachedFiles,
                    scopedFolderFiles = emptyList(),
                    history = activeHistory,
                    usageMap = initialUsage,
                    installedApps = initialCachedApps,
                    clipboardText = "",
                    prefixes = prefixes,
                    dictionaryMatches = emptyList(),
                    isDictionaryInstalled = dictInstalled,
                    whatsAppFlavor = whatsAppFlavor,
                    whatsAppCountryCode = whatsAppCountryCode,
                    appShortcuts = initialCachedShortcuts,
                    universalAliases = initialUniversalAliases,
                    youtubeHistoryMatches = emptyList(),
                    youtubeHistoryTotalCount = initialYtHistoryCount,
                    isYouTubeListenerEnabled = initialYtListenerEnabled,
                    floccusBookmarks = initialCachedFloccus,
                    includeFloccusInUnified = floccusUnifiedSearch,
                    hiddenItemKeys = initialHiddenItemKeys,
                    discoveredSystemSettings = initialCachedDiscoveredSettings,
                )
            }
        )
    }

    LaunchedEffect(input.text, showIdleSuggestions, activeEngines, activeBookmarks, activeHistory, contacts, installedApps, appShortcuts, discoveredSettings, universalAliases, hiddenItemKeys, storageFiles, scopedFiles, usageMap, clipText, prefixes, dictionaryMatches, dictInstalled, ytHistoryMatches, ytHistoryTotalCount, floccusBookmarks) {
        if (input.text.isBlank() && !showIdleSuggestions) {
            if (results.isNotEmpty()) results = emptyList()
            return@LaunchedEffect
        }
        if (storageFiles.size > 2000 && input.text.isNotEmpty()) {
            delay(30L)
        }
        val computed = withContext(Dispatchers.Default) {
            QueryRouter.buildPaletteResults(
                rawInput = input.text,
                engines = activeEngines,
                bookmarks = activeBookmarks,
                contacts = contacts,
                storageFiles = storageFiles,
                scopedFolderFiles = scopedFiles,
                history = activeHistory,
                usageMap = usageMap,
                installedApps = installedApps,
                clipboardText = clipText,
                prefixes = prefixes,
                dictionaryMatches = dictionaryMatches,
                isDictionaryInstalled = dictInstalled,
                whatsAppFlavor = whatsAppFlavor,
                whatsAppCountryCode = whatsAppCountryCode,
                appShortcuts = appShortcuts,
                universalAliases = universalAliases,
                youtubeHistoryMatches = ytHistoryMatches,
                youtubeHistoryTotalCount = ytHistoryTotalCount,
                isYouTubeListenerEnabled = initialYtListenerEnabled,
                floccusBookmarks = floccusBookmarks,
                includeFloccusInUnified = floccusUnifiedSearch,
                hiddenItemKeys = hiddenItemKeys,
                discoveredSystemSettings = discoveredSettings,
            )
        }
        results = computed
    }

    LaunchedEffect(Unit) {
        // 1. Run synchronized 185ms FastOutSlowIn entrance animation (focus & IME are handled once
        //    in the window-focused LaunchedEffect above so the keyboard never double-opens)
        enterAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
        )
        // 2. Only load cold caches AFTER the 185ms entrance + keyboard animation is 100% finished
        delay(30L)
        val freshFloccus = loadFloccus()
        if (freshFloccus != floccusBookmarks) floccusBookmarks = freshFloccus
        if (contacts.isEmpty() || installedApps.isEmpty() || appShortcuts.isEmpty() || storageFiles.isEmpty() || discoveredSettings.isEmpty()) {
            val loadedContacts = if (contacts.isEmpty()) loadContacts() else contacts
            val loadedApps = if (installedApps.isEmpty()) loadApps() else installedApps
            val loadedShortcuts = if (appShortcuts.isEmpty()) loadShortcuts() else appShortcuts
            val loadedFiles = if (storageFiles.isEmpty()) loadFiles(null) else storageFiles
            val loadedDiscSettings = if (discoveredSettings.isEmpty()) loadDiscoveredSettings() else discoveredSettings
            contacts = loadedContacts
            installedApps = loadedApps
            appShortcuts = loadedShortcuts
            storageFiles = loadedFiles
            discoveredSettings = loadedDiscSettings
        }
        // 3. Fast incremental MediaStore + Download/DCIM/Documents delta check so newly saved files appear in seconds
        val deltaFiles = syncDeltaFiles()
        if (deltaFiles.isNotEmpty() && deltaFiles !== storageFiles) {
            storageFiles = deltaFiles
        }
    }

    LaunchedEffect(parsedCommand.scopedFolderBookmark?.target) {
        val target = parsedCommand.scopedFolderBookmark?.target
        if (target != null) {
            scopedFiles = loadFiles(target)
        }
    }

    LaunchedEffect(expandedFolderPath) {
        val path = expandedFolderPath
        expandedFolderChildren = if (path != null) {
            withContext(Dispatchers.IO) {
                DeviceIntegrationManager.listDirectChildren(path)
            }
        } else {
            emptyList()
        }
    }

    val saveOverlayAlias: (UniversalAlias, String) -> Unit = { target, rawAlias ->
        val cleanAlias = rawAlias.trim().lowercase().filter { !it.isWhitespace() }
        val updated = if (cleanAlias.isEmpty()) {
            universalAliases.filterNot { it.targetKey == target.targetKey }
        } else {
            val withoutDup = universalAliases.filterNot {
                it.targetKey == target.targetKey || it.alias.equals(cleanAlias, ignoreCase = true)
            }
            withoutDup + target.copy(alias = cleanAlias)
        }
        universalAliases = updated
        onSaveUniversalAliases(updated)
        aliasEditTarget = null
        statusMsg = if (cleanAlias.isEmpty()) "ok: removed alias for ${target.label}" else "ok: set [@$cleanAlias] -> ${target.label}"
    }

    val commitNewContact: (String, String) -> Unit = { name, phone ->
        val ok = onSaveNewContact(name, phone)
        if (ok) {
            val newContact = ContactItem(
                id = "local_${System.currentTimeMillis()}",
                displayName = name.trim(),
                phoneNumber = phone.trim(),
            )
            contacts = (contacts + newContact).sortedBy { it.nameLower }
            inlineQuickAdd = null
            input = TextFieldValue("")
            statusMsg = "ok: saved contact ${name.trim()} (${phone.trim()})"
        } else {
            errorMsg = "! could not save contact"
        }
    }

    val commitNewBookmark: (String, String, String, BookmarkKind, String, String?) -> Unit = { alias, title, target, kind, tags, editingId ->
        val cleanAlias = alias.trim().lowercase().filter { !it.isWhitespace() }
        val cleanTitle = title.trim().ifEmpty { cleanAlias.ifEmpty { "Bookmark" } }
        val cleanTarget = target.trim()
        val existingIdx = when {
            editingId != null -> activeBookmarks.indexOfFirst { it.id == editingId }
            cleanAlias.isNotEmpty() -> activeBookmarks.indexOfFirst { it.alias.equals(cleanAlias, ignoreCase = true) }
            else -> -1
        }
        val updated = if (existingIdx >= 0) {
            activeBookmarks.mapIndexed { idx, bm ->
                if (idx == existingIdx) bm.copy(alias = cleanAlias, title = cleanTitle, target = cleanTarget, kind = kind, tags = tags.ifEmpty { bm.tags }) else bm
            }
        } else {
            activeBookmarks + PipeBookmark(
                id = "bm_${System.currentTimeMillis()}",
                alias = cleanAlias,
                title = cleanTitle,
                target = cleanTarget,
                kind = kind,
                tags = tags,
            )
        }
        activeBookmarks = updated
        onSaveBookmarksList(updated)
        inlineQuickAdd = null
        input = TextFieldValue("")
        statusMsg = "ok: saved bookmark [${prefixes.bookmarksClean} ${cleanAlias.ifEmpty { cleanTitle }}]"
    }

    val commitNewPipe: (String, String, String, String?) -> Unit = { keyword, name, rawUrl, editingId ->
        val cleanKey = keyword.trim().lowercase().filter { !it.isWhitespace() }
        val cleanName = name.trim().ifEmpty { cleanKey.uppercase() }
        val cleanUrl = QueryRouter.normalizePipeUrlTemplate(rawUrl)
        val existingIdx = when {
            editingId != null -> activeEngines.indexOfFirst { it.id == editingId }
            else -> activeEngines.indexOfFirst { it.keyword.equals(cleanKey, ignoreCase = true) }
        }
        val updated = if (existingIdx >= 0) {
            activeEngines.mapIndexed { idx, eng ->
                if (idx == existingIdx) eng.copy(name = cleanName, keyword = cleanKey, urlTemplate = cleanUrl) else eng
            }
        } else {
            activeEngines + SearchEngine(
                id = "eng_${cleanKey}_${System.currentTimeMillis()}",
                name = cleanName,
                keyword = cleanKey,
                urlTemplate = cleanUrl,
                colorRole = EngineColorRole.ACCENT2,
                isDefault = false,
            )
        }
        activeEngines = updated
        onSaveEnginesList(updated)
        inlineQuickAdd = null
        input = TextFieldValue("")
        statusMsg = "ok: saved pipe [${prefixes.pipesClean} $cleanKey] $cleanName"
    }

    val executeItem: (PaletteItem) -> Unit = { item ->
        usageMap = onRecordUsage(item.usageKey)
        when (item) {
            is PaletteItem.CalculatorAction -> {
                enterCalcMode(item.expression)
            }
            is PaletteItem.DirectUrlAction -> {
                if (!onDispatchUrl(item.displayHost, item.targetUrl)) errorMsg = "! no browser found"
            }
            is PaletteItem.SystemSettingAction -> {
                onOpenSystemSetting(item.shortcut)
            }
            is PaletteItem.AppShortcutAction -> {
                onLaunchAppShortcut(item.shortcut)
            }
            is PaletteItem.DirectNumberAction -> {
                when (item.primaryMode) {
                    DirectNumberPrimaryMode.WHATSAPP_PERSONAL ->
                        onWhatsAppDirectWithMsg(item.normalizedWhatsAppDigits, "com.whatsapp", item.messageText)
                    DirectNumberPrimaryMode.WHATSAPP_BUSINESS ->
                        onWhatsAppDirectWithMsg(item.normalizedWhatsAppDigits, "com.whatsapp.w4b", item.messageText)
                    DirectNumberPrimaryMode.CALL ->
                        onDialNumber(item.rawPhone)
                    DirectNumberPrimaryMode.SMS ->
                        onSmsNumber(item.rawPhone)
                }
            }
            is PaletteItem.TimerAlarmAction -> {
                if (item.isAlarm) {
                    onSetAlarm(item.hour24, item.minute, item.label, true)
                } else {
                    onStartTimer(item.totalSeconds, item.label, true)
                }
            }
            is PaletteItem.CalendarEventAction -> {
                if (!onInsertCalendarEvent(item.event, true)) {
                    errorMsg = "! no calendar app found"
                }
            }
            is PaletteItem.DictionaryAction -> {
                if (item.isSetupPrompt) {
                    onOpenFullApp(input.text)
                } else if (item.entry != null) {
                    activeDictEntry = item.entry
                }
            }
            is PaletteItem.ClipboardAction -> {
                when (item.kind) {
                    ClipActionKind.OPEN_URL -> if (!onDispatchUrl(item.payloadText, item.payloadText)) errorMsg = "! no browser found"
                    ClipActionKind.COPY_CLEAN_URL -> {
                        clipboard.setText(AnnotatedString(item.payloadText))
                        statusMsg = "ok: copied clean URL"
                    }
                    ClipActionKind.SAVE_BOOKMARK -> {
                        val inferred = QueryRouter.inferTitleFromTarget("bm", item.payloadText)
                        inlineQuickAdd = PaletteItem.QuickAddAction(
                            kind = QuickAddKind.BOOKMARK,
                            title = "Save Bookmark",
                            subtitle = item.payloadText,
                            isReadyToCommit = false,
                            arg1 = inferred.lowercase().take(5),
                            arg2 = inferred,
                            arg3 = item.payloadText,
                        )
                    }
                    ClipActionKind.CALL_NUMBER -> onDialNumber(item.payloadText)
                    ClipActionKind.WA_NUMBER -> onWhatsAppNumber(item.payloadText)
                    ClipActionKind.WAB_NUMBER -> onWhatsAppBusinessNumber(item.payloadText)
                    ClipActionKind.SAVE_CONTACT -> {
                        inlineQuickAdd = PaletteItem.QuickAddAction(
                            kind = QuickAddKind.CONTACT,
                            title = "Save Contact",
                            subtitle = item.payloadText,
                            isReadyToCommit = false,
                            arg2 = item.payloadText,
                        )
                    }
                    ClipActionKind.COPY_TEXT -> {
                        if (item.payloadText.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(item.payloadText))
                            statusMsg = "ok: copied \"${item.payloadText.take(28)}\""
                        }
                    }
                }
            }
            is PaletteItem.EngineAction -> {
                val raw = if (item.query.isNotEmpty()) "${item.engine.keyword} ${item.query}" else item.engine.keyword
                if (!onDispatchUrl(raw, item.targetUrl)) errorMsg = "! no browser found"
            }
            is PaletteItem.BookmarkAction -> {
                val bm = item.bookmark
                val ok = if (bm.kind == BookmarkKind.LINK) onDispatchUrl(bm.alias, bm.target) else onOpenPath(bm.target)
                if (!ok) errorMsg = "! could not open ${bm.title}"
            }
            is PaletteItem.FloccusBookmarkAction -> {
                if (item.isSetupPrompt || item.bookmark == null) {
                    onOpenYouTubeSettings()
                } else {
                    if (!onDispatchUrl(item.bookmark.title, item.bookmark.url)) errorMsg = "! no browser found"
                }
            }
            is PaletteItem.FileAction -> {
                if (!onOpenPath(item.file.absolutePath)) errorMsg = "! could not open ${item.file.name}"
            }
            is PaletteItem.ContactAction -> {
                when (item.preferredAction) {
                    ContactQuickAction.WHATSAPP -> onWhatsAppContact(item.contact)
                    ContactQuickAction.WHATSAPP_BUSINESS -> onWhatsAppBusinessContact(item.contact)
                    ContactQuickAction.SMS -> onSmsContact(item.contact)
                    ContactQuickAction.CALL -> onCallContact(item.contact)
                }
            }
            is PaletteItem.AppAction -> onLaunchApp(item.app.packageName)
            is PaletteItem.QuickAddAction -> {
                if (item.isReadyToCommit) {
                    when (item.kind) {
                        QuickAddKind.CONTACT -> commitNewContact(item.arg1, item.arg2)
                        QuickAddKind.BOOKMARK -> commitNewBookmark(item.arg1, item.arg2, item.arg3, item.bookmarkKind, "", item.editingId)
                        QuickAddKind.PIPE -> commitNewPipe(item.arg1, item.arg2, item.arg3, item.editingId)
                    }
                } else {
                    inlineQuickAdd = item
                }
            }
            is PaletteItem.QuickRemoveAction -> {
                if (item.isHistory) {
                    val updated = activeHistory.filterNot { it.id.toString() == item.targetId }
                    activeHistory = updated
                    onSaveHistoryList(updated)
                    input = TextFieldValue("")
                    statusMsg = "ok: removed history \"${item.aliasOrKeyword.take(24)}\""
                } else if (item.isBookmark) {
                    val updated = activeBookmarks.filterNot { it.id == item.targetId }
                    activeBookmarks = updated
                    onSaveBookmarksList(updated)
                    input = TextFieldValue("")
                    statusMsg = "ok: removed bookmark [${item.aliasOrKeyword}]"
                } else if (activeEngines.size > 1) {
                    val updated = activeEngines.filterNot { it.id == item.targetId }
                    activeEngines = updated
                    onSaveEnginesList(updated)
                    input = TextFieldValue("")
                    statusMsg = "ok: removed pipe [|${item.aliasOrKeyword}]"
                }
            }
            is PaletteItem.HistoryAction -> {
                if (!onDispatchUrl(item.entry.rawInput, item.entry.resolvedUrl)) errorMsg = "! no browser found"
            }
            is PaletteItem.YouTubeWatchAction -> {
                if (item.isSetupPrompt || item.entry == null) {
                    onOpenYouTubeSettings()
                } else {
                    if (!item.entry.hasDirectVideoId) {
                        statusMsg = "resolving video link..."
                    }
                    onOpenYouTubeWatch(item.entry, true)
                }
            }
        }
    }

    var lastOverlayAutoAlias by remember { mutableStateOf("") }
    LaunchedEffect(input.text, results, autoLaunchExactAlias, universalAliases) {
        val raw = input.text.trim().lowercase()
        if (raw.isEmpty()) {
            lastOverlayAutoAlias = ""
            return@LaunchedEffect
        }
        if (autoLaunchExactAlias && raw != lastOverlayAutoAlias && aliasEditTarget == null && inlineQuickAdd == null && !actionsMenuOpen) {
            val matched = universalAliases.firstOrNull { it.aliasLower == raw }
            val top = results.firstOrNull()
            if (matched != null && top != null && top.usageKey == matched.targetKey) {
                lastOverlayAutoAlias = raw
                executeItem(top)
            }
        }
    }

    val openActionsFor: (PaletteItem?) -> Unit = { target ->
        inlineQuickAdd = null
        aliasEditTarget = null
        errorMsg = null
        statusMsg = null
        actionsMenuTarget = target
        actionsMenuOpen = true
    }

    val closeActionsMenu: () -> Unit = {
        actionsMenuOpen = false
        actionsMenuTarget = null
        runCatching { focusRequester.requestFocus() }
    }

    val openQuickAddCard: () -> Unit = {
        val raw = input.text.trim().removePrefix("+").removePrefix("add").trim()
        inlineQuickAdd = PaletteItem.QuickAddAction(
            kind = QuickAddKind.BOOKMARK,
            title = "Quick Add",
            subtitle = "",
            isReadyToCommit = false,
            arg1 = raw,
            arg3 = clipText,
        )
    }

    val effectiveHighlightQuery = remember(parsedCommand.mode, parsedCommand.filterQuery) {
        if (parsedCommand.mode == PromptIntentMode.FILES_ONLY) {
            val fq = parsedCommand.filterQuery.trim()
            when {
                fq.equals("recent", ignoreCase = true) -> ""
                fq.startsWith("recent ", ignoreCase = true) -> fq.substring(7).trim()
                else -> fq
            }
        } else {
            parsedCommand.filterQuery
        }
    }

    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val glassBg = c.bg.copy(alpha = cardOpacity)
    val glassSurface = c.surface.copy(alpha = (cardOpacity + 0.08f).coerceAtMost(0.95f))
    val glassBorder = c.border.copy(alpha = 0.75f)
    val compactScope = compactScopeLabel(
        mode = parsedCommand.mode,
        prefixes = prefixes,
        scopedAlias = parsedCommand.scopedFolderBookmark?.alias,
        engineKeyword = parsedCommand.matchedEngine?.keyword,
    )
    val scopeGlyph = glyphForScopeMode(parsedCommand.mode)
    val shouldShowList = input.text.isNotBlank() || showIdleSuggestions

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 16.dp),
        contentAlignment = if (bottomAnchored) Alignment.BottomCenter else Alignment.TopCenter,
    ) {
        val imeFraction = (imeBottomPx.toFloat() / imeTargetRefPx).coerceIn(0f, 1f)
        val syncProgress = maxOf(imeFraction, enterAnim.value).coerceIn(0f, 1f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isCalcMode) 520.dp else 420.dp)
                .graphicsLayer {
                    alpha = syncProgress
                    translationY = (1f - syncProgress) * slideDistancePx
                    val scale = 0.97f + (0.03f * syncProgress)
                    scaleX = scale
                    scaleY = scale
                }
                .animateContentSize(
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                )
                .clip(shape)
                .background(glassBg, shape)
                .border(1.dp, glassBorder, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (isCalcMode) {
                com.sujan.pipe.ui.PipeCalculatorT9Panel(
                    expression = calcExpression,
                    tape = calcTape,
                    onExpressionChange = {
                        calcExpression = it
                        statusMsg = null
                    },
                    onCommitResult = { entry ->
                        calcTape = (listOf(entry) + calcTape.filterNot { it.expression == entry.expression && it.plainValue == entry.plainValue }).take(10)
                    },
                    onCopyResult = { plain ->
                        clipboard.setText(AnnotatedString(plain))
                        statusMsg = "ok: copied $plain"
                    },
                    onExitToQwerty = exitCalcMode,
                    isOverlayStyle = true,
                    keySurfaceColor = glassSurface,
                    keyBorderColor = glassBorder,
                    cornerRadiusDp = cornerRadiusDp,
                )
                if (statusMsg != null) {
                    AsciiText(
                        text = statusMsg!!,
                        style = AsciiType.small,
                        color = c.good,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            } else if (actionsMenuOpen) {
                val targetItem = actionsMenuTarget
                val (targetTitle, targetSubtitle) = remember(targetItem) {
                    describeActionTarget(targetItem)
                }
                val aliasTarget = remember(targetItem, universalAliases) {
                    targetItem?.let { extractAliasTargetInfo(it, universalAliases) }
                }
                val menuActions = remember(targetItem, aliasTarget, activeEngines.size) {
                    buildOverlayActionsForItem(
                        item = targetItem,
                        canOpenAliasEditor = aliasTarget != null,
                        canDeleteEngine = activeEngines.size > 1,
                        onExecutePrimary = { executeItem(it) },
                        onOpenAliasEditor = {
                            if (aliasTarget != null) {
                                aliasEditTarget = aliasTarget
                                aliasEditText = TextFieldValue(aliasTarget.alias, TextRange(aliasTarget.alias.length))
                            }
                        },
                        onCopyText = { text, msg ->
                            clipboard.setText(AnnotatedString(text))
                            statusMsg = "ok: $msg"
                        },
                        onHideItem = { toHide ->
                            val lbl = describeActionTarget(toHide).first.take(26)
                            hiddenItemKeys = onHideItemKey(toHide.usageKey)
                            pendingUndo = OverlayUndoAction.UnhideItem(toHide.usageKey, lbl)
                            statusMsg = "ok: hidden \"$lbl\""
                        },
                        onExcludeFolderPath = { exactPath, label ->
                            pendingUndo = OverlayUndoAction.RestoreFolder(exactPath, label)
                            statusMsg = "ok: excluded folder \"$label\""
                            coroutineScope.launch {
                                val pruned = onExcludeFolderPath(exactPath)
                                storageFiles = pruned
                            }
                        },
                        onExcludeExtension = { ext ->
                            pendingUndo = OverlayUndoAction.RestoreExtension(ext)
                            statusMsg = "ok: ignoring all .$ext files"
                            coroutineScope.launch {
                                val pruned = onExcludeFileExtension(ext)
                                storageFiles = pruned
                            }
                        },
                        onPreviewImage = { f -> previewImageFile = f },
                        onShareFile = { f -> onShareFile(f.absolutePath) },
                        onOpenContainingFolder = { f ->
                            if (!onOpenContainingFolder(f.absolutePath)) errorMsg = "! could not open parent folder"
                        },
                        onToggleFolderPeek = { folderPath ->
                            expandedFolderPath = if (expandedFolderPath == folderPath) null else folderPath
                        },
                        onBookmarkFile = { f ->
                            val suggestedAlias = f.name.lowercase().filter { it.isLetterOrDigit() }.take(6)
                            inlineQuickAdd = PaletteItem.QuickAddAction(
                                kind = QuickAddKind.BOOKMARK,
                                title = "Add Bookmark for ${f.name}",
                                subtitle = f.absolutePath,
                                isReadyToCommit = false,
                                arg1 = suggestedAlias,
                                arg2 = f.name,
                                arg3 = f.absolutePath,
                                bookmarkKind = if (f.isDirectory) BookmarkKind.FOLDER else BookmarkKind.FILE,
                            )
                        },
                        onAppInfo = { pkg -> onAppInfoApp(pkg) },
                        onUninstallApp = { pkg -> onUninstallApp(pkg) },
                        onCallContact = onCallContact,
                        onSmsContact = onSmsContact,
                        onWhatsAppContact = onWhatsAppContact,
                        onWhatsAppBusinessContact = onWhatsAppBusinessContact,
                        onDirectWhatsAppPersonal = { digits, msg -> onWhatsAppDirectWithMsg(digits, "com.whatsapp", msg) },
                        onDirectWhatsAppBusiness = { digits, msg -> onWhatsAppDirectWithMsg(digits, "com.whatsapp.w4b", msg) },
                        onDirectDial = onDialNumber,
                        onDirectSms = onSmsNumber,
                        onDirectSaveContact = { rawPhone ->
                            inlineQuickAdd = PaletteItem.QuickAddAction(
                                kind = QuickAddKind.CONTACT,
                                title = "Save Contact",
                                subtitle = rawPhone,
                                isReadyToCommit = false,
                                arg2 = rawPhone,
                            )
                        },
                        onEditBookmark = { bm ->
                            inlineQuickAdd = PaletteItem.QuickAddAction(
                                kind = QuickAddKind.BOOKMARK,
                                title = "Edit Bookmark [${prefixes.bookmarksClean} ${bm.alias}]",
                                subtitle = bm.target,
                                isReadyToCommit = false,
                                arg1 = bm.alias,
                                arg2 = bm.title,
                                arg3 = bm.target,
                                bookmarkKind = bm.kind,
                                editingId = bm.id,
                            )
                        },
                        onDeleteBookmark = { bm ->
                            val updated = activeBookmarks.filterNot { it.id == bm.id }
                            activeBookmarks = updated
                            onSaveBookmarksList(updated)
                            statusMsg = "ok: deleted [${prefixes.bookmarksClean} ${bm.alias}]"
                        },
                        onEditEngine = { eng ->
                            inlineQuickAdd = PaletteItem.QuickAddAction(
                                kind = QuickAddKind.PIPE,
                                title = "Edit Pipe [${prefixes.pipesClean} ${eng.keyword}]",
                                subtitle = eng.urlTemplate,
                                isReadyToCommit = false,
                                arg1 = eng.keyword,
                                arg2 = eng.name,
                                arg3 = eng.urlTemplate,
                                editingId = eng.id,
                            )
                        },
                        onDeleteEngine = { eng ->
                            if (activeEngines.size > 1) {
                                val updated = activeEngines.filterNot { it.id == eng.id }
                                activeEngines = updated
                                onSaveEnginesList(updated)
                                statusMsg = "ok: deleted [${prefixes.pipesClean} ${eng.keyword}]"
                            }
                        },
                        onDeleteHistory = { entry ->
                            val updated = activeHistory.filterNot { it.id == entry.id }
                            activeHistory = updated
                            onSaveHistoryList(updated)
                            statusMsg = "ok: deleted history \"${entry.rawInput.take(24)}\""
                        },
                        onOpenYouTubeWatch = { entry, resume ->
                            usageMap = onRecordUsage("ytw:${entry.id}")
                            if (!entry.hasDirectVideoId) statusMsg = "resolving video link..."
                            onOpenYouTubeWatch(entry, resume)
                        },
                        onDeleteYouTubeWatch = { entry ->
                            ytHistoryMatches = ytHistoryMatches.filterNot { it.id == entry.id }
                            statusMsg = "ok: removed \"${entry.title.take(24)}\""
                            coroutineScope.launch {
                                val remaining = onDeleteYouTubeWatch(entry)
                                ytHistoryTotalCount = remaining
                            }
                        },
                        onOpenTimerAlarmClockUi = { tItem ->
                            if (tItem.isAlarm) onSetAlarm(tItem.hour24, tItem.minute, tItem.label, false)
                            else onStartTimer(tItem.totalSeconds, tItem.label, false)
                        },
                        onInsertCalendarEvent = { ev, preferGoogle ->
                            if (!onInsertCalendarEvent(ev, preferGoogle)) {
                                errorMsg = "! no calendar app found"
                            }
                        },
                        onJumpQuery = { q ->
                            input = TextFieldValue(q, TextRange(q.length))
                        },
                        onOpenCalculator = { enterCalcMode("") },
                        onOpenQuickAdd = openQuickAddCard,
                        onOpenFullApp = { onOpenFullApp(input.text) },
                    )
                }
                OverlayActionsPanel(
                    targetTitle = targetTitle,
                    targetSubtitle = targetSubtitle,
                    actions = menuActions,
                    bottomAnchored = bottomAnchored,
                    glassSurface = glassSurface,
                    glassBorder = glassBorder,
                    onClose = closeActionsMenu,
                )
            } else {
            val searchBarDismissThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
            val scopeCyclePrefixes = remember(prefixes) {
                listOf(
                    "${prefixes.filesClean} ",
                    "${prefixes.appsClean} ",
                    "${prefixes.systemSettingsClean} ",
                    "${prefixes.youtubeHistoryClean} ",
                    "cal ",
                    "",
                )
            }
            val searchBarContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .pointerInput(Unit) {
                        var accumY = 0f
                        var dismissed = false
                        detectVerticalDragGestures(
                            onDragStart = { accumY = 0f; dismissed = false },
                            onDragEnd = { accumY = 0f; dismissed = false },
                            onDragCancel = { accumY = 0f; dismissed = false },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f) {
                                    accumY += dragAmount
                                    if (!dismissed && accumY >= searchBarDismissThresholdPx) {
                                        dismissed = true
                                        runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                        onDismiss()
                                    }
                                } else {
                                    accumY = (accumY + dragAmount).coerceAtLeast(0f)
                                }
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (promptPrefix.isNotEmpty()) {
                    AsciiText(
                        text = promptPrefix,
                        style = AsciiType.title,
                        color = c.accent,
                    )
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (input.text.isEmpty() && placeholderText.isNotEmpty()) {
                        AsciiText(
                            text = placeholderText,
                            style = AsciiType.body,
                            color = c.dim,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            errorMsg = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.K && (ev.isCtrlPressed || ev.isMetaPressed)) {
                                    openActionsFor(results.firstOrNull())
                                    true
                                } else {
                                    false
                                }
                            },
                        textStyle = AsciiType.body.copy(color = c.fg),
                        cursorBrush = SolidColor(c.accent),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val top = results.firstOrNull()
                                if (top != null) {
                                    executeItem(top)
                                } else if (input.text.isNotBlank()) {
                                    val res = QueryRouter.resolve(input.text, activeEngines, prefixes)
                                    usageMap = onRecordUsage("eng:${res.engine.id}")
                                    if (!onDispatchUrl(input.text, res.targetUrl)) errorMsg = "! no browser found"
                                }
                            }
                        ),
                    )
                }

                if (showScopeBadge) {
                    val scopeColor = if (parsedCommand.mode == PromptIntentMode.ALL) c.dim else c.accent
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                    if (parsedCommand.mode != PromptIntentMode.ALL && parsedCommand.filterQuery.isNotBlank()) {
                                        val stripped = parsedCommand.filterQuery
                                        input = TextFieldValue(stripped, TextRange(stripped.length))
                                    } else {
                                        val curText = input.text.lowercase()
                                        val curIdx = scopeCyclePrefixes.indexOfFirst { pfx ->
                                            pfx.isNotEmpty() && curText.trimEnd() == pfx.trimEnd().lowercase()
                                        }
                                        val nextPrefix = when {
                                            parsedCommand.mode == PromptIntentMode.ALL && input.text.isBlank() -> scopeCyclePrefixes.first()
                                            curIdx >= 0 -> scopeCyclePrefixes[(curIdx + 1) % scopeCyclePrefixes.size]
                                            else -> ""
                                        }
                                        input = TextFieldValue(nextPrefix, TextRange(nextPrefix.length))
                                    }
                                },
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AsciiText(text = "[", style = AsciiType.small, color = scopeColor, softWrap = false)
                        if (parsedCommand.mode != PromptIntentMode.ALL) {
                            PipeActionIcon(
                                glyph = scopeGlyph,
                                tint = scopeColor,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                        AsciiText(text = "$compactScope]", style = AsciiType.small, color = scopeColor, softWrap = false)
                    }
                }

                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.CALCULATOR,
                    onClick = { enterCalcMode("") },
                    spokenLabel = "open t9 calculator",
                    primary = isCalcMode,
                )

                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.ACTIONS_MENU,
                    onClick = { openActionsFor(results.firstOrNull()) },
                    spokenLabel = "open actions menu",
                    primary = actionsMenuOpen,
                )

                if (input.text.isNotEmpty()) {
                    AsciiBracketIconButton(
                        glyph = PipeActionGlyph.CLEAR,
                        onClick = { input = TextFieldValue("") },
                        spokenLabel = "clear",
                    )
                }
            }

            if (errorMsg != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    NerdIcon(glyph = NerdGlyph.ALERT, tint = c.error, size = 13.sp)
                    AsciiText(
                        text = errorMsg!!.removePrefix("! ").removePrefix("!"),
                        style = AsciiType.small,
                        color = c.error,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (statusMsg != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NerdIcon(glyph = NerdGlyph.DONE, tint = c.good, size = 13.sp)
                    AsciiText(
                        text = statusMsg!!.removePrefix("ok: "),
                        style = AsciiType.small,
                        color = c.good,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    val undoAct = pendingUndo
                    if (undoAct != null) {
                        AsciiButton(
                            label = "undo",
                            primary = true,
                            spokenLabel = "undo last action",
                            onClick = {
                                pendingUndo = null
                                when (undoAct) {
                                    is OverlayUndoAction.UnhideItem -> {
                                        hiddenItemKeys = onUnhideItemKey(undoAct.key)
                                        statusMsg = "ok: restored \"${undoAct.label}\""
                                    }
                                    is OverlayUndoAction.RestoreFolder -> {
                                        statusMsg = "ok: restoring folder \"${undoAct.label}\"..."
                                        coroutineScope.launch {
                                            val rebuilt = onRemoveExcludedFolderPath(undoAct.exactPath)
                                            storageFiles = rebuilt
                                            statusMsg = "ok: restored folder \"${undoAct.label}\""
                                        }
                                    }
                                    is OverlayUndoAction.RestoreExtension -> {
                                        statusMsg = "ok: restoring .${undoAct.ext} files..."
                                        coroutineScope.launch {
                                            val rebuilt = onRemoveExcludedFileExtension(undoAct.ext)
                                            storageFiles = rebuilt
                                            statusMsg = "ok: restored .${undoAct.ext} files"
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
            }

            val inlineAndResultsContent: @Composable (Modifier) -> Unit = { listModifier ->
            if (aliasEditTarget != null) {
                val target = aliasEditTarget!!
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(glassSurface, RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsciiText(
                            text = "alias for [${target.category}] ${target.label}",
                            style = AsciiType.small,
                            color = c.accent2,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        AsciiButton("x", { aliasEditTarget = null })
                    }
                    AsciiTextField(
                        label = "type quick alias (no spaces) to jump to #1",
                        promptPrefix = "@",
                        value = aliasEditText,
                        onValueChange = { aliasEditText = it },
                        placeholder = "e.g. wcfg, mix, citi, dev",
                        trailingControl = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (target.alias.isNotBlank()) {
                                    AsciiButton("rm", { saveOverlayAlias(target, "") })
                                }
                                AsciiButton(
                                    label = "save",
                                    primary = true,
                                    onClick = { saveOverlayAlias(target, aliasEditText.text) },
                                )
                            }
                        },
                    )
                }
            }

            if (inlineQuickAdd != null) {
                Spacer(Modifier.height(4.dp))
                QuickAddInlineCard(
                    initialAction = inlineQuickAdd!!,
                    existingBookmarks = activeBookmarks,
                    existingEngines = activeEngines,
                    onSaveContact = commitNewContact,
                    onSaveBookmark = commitNewBookmark,
                    onSavePipe = commitNewPipe,
                    onDeleteBookmark = { bm ->
                        val updated = activeBookmarks.filterNot { it.id == bm.id }
                        activeBookmarks = updated
                        onSaveBookmarksList(updated)
                        statusMsg = "ok: deleted bookmark [${prefixes.bookmarksClean} ${bm.alias}]"
                    },
                    onDeleteEngine = { eng ->
                        if (activeEngines.size > 1) {
                            val updated = activeEngines.filterNot { it.id == eng.id }
                            activeEngines = updated
                            onSaveEnginesList(updated)
                            statusMsg = "ok: deleted pipe [${prefixes.pipesClean} ${eng.keyword}]"
                        }
                    },
                    onCancel = { inlineQuickAdd = null },
                )
            }

            if (inlineQuickAdd == null && aliasEditTarget == null && shouldShowList && results.isNotEmpty()) {
                if (!bottomAnchored) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(glassBorder),
                    )
                    Spacer(Modifier.height(4.dp))
                }

                val aliasByTargetKey = remember(universalAliases) {
                    universalAliases.associateBy { it.targetKey }
                }
                val resultsListState = rememberLazyListState()
                val canFadeTop by remember(bottomAnchored) {
                    derivedStateOf {
                        if (bottomAnchored) resultsListState.canScrollForward else resultsListState.canScrollBackward
                    }
                }
                val canFadeBottom by remember(bottomAnchored) {
                    derivedStateOf {
                        if (bottomAnchored) resultsListState.canScrollBackward else resultsListState.canScrollForward
                    }
                }
                LazyColumn(
                    state = resultsListState,
                    modifier = listModifier
                        .fillMaxWidth()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val fadePx = 18.dp.toPx().coerceAtMost(size.height * 0.25f)
                            if (fadePx > 1f) {
                                if (canFadeTop) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black),
                                            startY = 0f,
                                            endY = fadePx,
                                        ),
                                        size = Size(size.width, fadePx),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                                if (canFadeBottom) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Black, Color.Transparent),
                                            startY = size.height - fadePx,
                                            endY = size.height,
                                        ),
                                        topLeft = Offset(0f, size.height - fadePx),
                                        size = Size(size.width, fadePx),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                            }
                        },
                    reverseLayout = bottomAnchored,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(results, key = { idx, item -> "${idx}_${item.usageKey}" }) { index, item ->
                        val isTop = index == 0
                        val itemCustomAlias = aliasByTargetKey[item.usageKey]?.alias
                        val aliasTarget = remember(item, universalAliases) {
                            extractAliasTargetInfo(item, universalAliases)
                        }
                        SleekOverlayRow(
                            item = item,
                            isTop = isTop,
                            highlightBg = glassSurface,
                            highlightQuery = effectiveHighlightQuery,
                            prefixes = prefixes,
                            customAlias = itemCustomAlias,
                            monochromeAppIcons = monochromeAppIcons,
                            expandedFolderPath = expandedFolderPath,
                            expandedFolderChildren = expandedFolderChildren,
                            onExecute = { executeItem(item) },
                            onOpenActionsMenu = { openActionsFor(item) },
                            onOpenAliasEditor = if (aliasTarget != null) {
                                {
                                    aliasEditTarget = aliasTarget
                                    aliasEditText = TextFieldValue(aliasTarget.alias, TextRange(aliasTarget.alias.length))
                                }
                            } else null,
                            onSwipeRightSecondary = {
                                when (item) {
                                    is PaletteItem.ContactAction -> onWhatsAppContact(item.contact)
                                    is PaletteItem.AppAction -> onAppInfoApp(item.app.packageName)
                                    is PaletteItem.AppShortcutAction -> onAppInfoApp(item.shortcut.packageName)
                                    is PaletteItem.FileAction -> {
                                        if (item.file.isDirectory) {
                                            expandedFolderPath = if (expandedFolderPath == item.file.absolutePath) null else item.file.absolutePath
                                        } else {
                                            onShareFile(item.file.absolutePath)
                                        }
                                    }
                                    is PaletteItem.DirectNumberAction -> {
                                        val altPkg = if (item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL) "com.whatsapp.w4b" else "com.whatsapp"
                                        onWhatsAppDirectWithMsg(item.normalizedWhatsAppDigits, altPkg, item.messageText)
                                    }
                                    is PaletteItem.TimerAlarmAction -> {
                                        if (item.isAlarm) onSetAlarm(item.hour24, item.minute, item.label, false)
                                        else onStartTimer(item.totalSeconds, item.label, false)
                                    }
                                    is PaletteItem.CalendarEventAction -> {
                                        if (!onInsertCalendarEvent(item.event, false)) {
                                            errorMsg = "! no calendar app found"
                                        }
                                    }
                                    else -> executeItem(item)
                                }
                            },
                            onToggleFolderPeek = { folderPath ->
                                expandedFolderPath = if (expandedFolderPath == folderPath) null else folderPath
                            },
                            onOpenChildFile = { child ->
                                usageMap = onRecordUsage("file:${child.absolutePath}")
                                onOpenPath(child.absolutePath)
                            },
                            onShareFile = { f -> onShareFile(f.absolutePath) },
                            onPreviewImage = { f -> previewImageFile = f },
                            onBookmarkFile = { f ->
                                val suggestedAlias = f.name.lowercase().filter { it.isLetterOrDigit() }.take(6)
                                inlineQuickAdd = PaletteItem.QuickAddAction(
                                    kind = QuickAddKind.BOOKMARK,
                                    title = "Add Bookmark for ${f.name}",
                                    subtitle = f.absolutePath,
                                    isReadyToCommit = false,
                                    arg1 = suggestedAlias,
                                    arg2 = f.name,
                                    arg3 = f.absolutePath,
                                    bookmarkKind = if (f.isDirectory) BookmarkKind.FOLDER else BookmarkKind.FILE,
                                )
                            },
                            onEditBookmark = { bm ->
                                inlineQuickAdd = PaletteItem.QuickAddAction(
                                    kind = QuickAddKind.BOOKMARK,
                                    title = "Edit Bookmark [${prefixes.bookmarksClean} ${bm.alias}]",
                                    subtitle = bm.target,
                                    isReadyToCommit = false,
                                    arg1 = bm.alias,
                                    arg2 = bm.title,
                                    arg3 = bm.target,
                                    bookmarkKind = bm.kind,
                                    editingId = bm.id,
                                )
                            },
                            onEditEngine = { eng ->
                                inlineQuickAdd = PaletteItem.QuickAddAction(
                                    kind = QuickAddKind.PIPE,
                                    title = "Edit Pipe [${prefixes.pipesClean} ${eng.keyword}]",
                                    subtitle = eng.urlTemplate,
                                    isReadyToCommit = false,
                                    arg1 = eng.keyword,
                                    arg2 = eng.name,
                                    arg3 = eng.urlTemplate,
                                    editingId = eng.id,
                                )
                            },
                            onDeleteBookmark = { bm ->
                                val updated = activeBookmarks.filterNot { it.id == bm.id }
                                activeBookmarks = updated
                                onSaveBookmarksList(updated)
                                statusMsg = "ok: deleted [${prefixes.bookmarksClean} ${bm.alias}]"
                            },
                            onDeleteEngine = if (activeEngines.size > 1) {
                                { eng ->
                                    val updated = activeEngines.filterNot { it.id == eng.id }
                                    activeEngines = updated
                                    onSaveEnginesList(updated)
                                    statusMsg = "ok: deleted [${prefixes.pipesClean} ${eng.keyword}]"
                                }
                            } else null,
                            onAppInfo = { pkg -> onAppInfoApp(pkg) },
                            onUninstallApp = { pkg -> onUninstallApp(pkg) },
                            onCallContact = onCallContact,
                            onSmsContact = onSmsContact,
                            onWhatsAppContact = onWhatsAppContact,
                            onWhatsAppBusinessContact = onWhatsAppBusinessContact,
                            onDirectWhatsAppPersonal = { digits, msg -> onWhatsAppDirectWithMsg(digits, "com.whatsapp", msg) },
                            onDirectWhatsAppBusiness = { digits, msg -> onWhatsAppDirectWithMsg(digits, "com.whatsapp.w4b", msg) },
                            onDirectDial = onDialNumber,
                            onDirectSms = onSmsNumber,
                            onDirectSaveContact = { rawPhone ->
                                inlineQuickAdd = PaletteItem.QuickAddAction(
                                    kind = QuickAddKind.CONTACT,
                                    title = "Save Contact",
                                    subtitle = rawPhone,
                                    isReadyToCommit = false,
                                    arg2 = rawPhone,
                                )
                            },
                            onOpenTimerAlarmClockUi = { tItem ->
                                if (tItem.isAlarm) onSetAlarm(tItem.hour24, tItem.minute, tItem.label, false)
                                else onStartTimer(tItem.totalSeconds, tItem.label, false)
                            },
                            onResumeYouTubeWatch = { entry ->
                                usageMap = onRecordUsage("ytw:${entry.id}")
                                if (!entry.hasDirectVideoId) statusMsg = "resolving video link..."
                                onOpenYouTubeWatch(entry, true)
                            },
                            onDeleteYouTubeWatch = { entry ->
                                ytHistoryMatches = ytHistoryMatches.filterNot { it.id == entry.id }
                                statusMsg = "ok: removed \"${entry.title.take(24)}\""
                                coroutineScope.launch {
                                    val remaining = onDeleteYouTubeWatch(entry)
                                    ytHistoryTotalCount = remaining
                                }
                            },
                        )
                    }
                }

                if (bottomAnchored) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(glassBorder),
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
            }

            if (bottomAnchored) {
                inlineAndResultsContent(Modifier.weight(1f, fill = false))
                searchBarContent()
            } else {
                searchBarContent()
                inlineAndResultsContent(Modifier.weight(1f, fill = false))
            }
            }
        }
    }

    if (activeDictEntry != null) {
        val entry = activeDictEntry!!
        AsciiDictionaryDetailDialog(
            entry = entry,
            onCopy = {
                clipboard.setText(AnnotatedString("${entry.word} (${entry.partOfSpeech}): ${entry.definition}"))
                statusMsg = "ok: copied ${entry.word}"
                activeDictEntry = null
            },
            onPipeToWiki = {
                val url = "https://en.wikipedia.org/w/index.php?search=${java.net.URLEncoder.encode(entry.word, "UTF-8")}"
                activeDictEntry = null
                onDispatchUrl("w ${entry.word}", url)
            },
            onDismiss = { activeDictEntry = null },
        )
    }

    if (previewImageFile != null) {
        AsciiImagePreviewDialog(
            file = previewImageFile!!,
            onOpen = {
                val target = previewImageFile!!
                previewImageFile = null
                onOpenPath(target.absolutePath)
            },
            onShare = {
                val target = previewImageFile!!
                previewImageFile = null
                onShareFile(target.absolutePath)
            },
            onDismiss = { previewImageFile = null },
        )
    }
}
