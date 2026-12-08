package com.sujan.pipe.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import com.sujan.pipe.data.ExternalTextMode
import com.sujan.pipe.domain.CalcTapeEntry
import com.sujan.pipe.domain.DirectNumberPrimaryMode
import com.sujan.pipe.domain.FuzzyMatcher
import com.sujan.pipe.domain.ParsedCalendarEvent
import com.sujan.pipe.domain.PipeCalculator
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.domain.QuickAddKind
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.EngineColorRole
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.InstalledAppItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.AppShortcutKind
import com.sujan.pipe.model.DefaultSystemShortcuts
import com.sujan.pipe.model.SystemSettingShortcut
import com.sujan.pipe.model.UniversalAlias
import com.sujan.pipe.model.WhatsAppFlavor
import com.sujan.pipe.model.YouTubeWatchEntry
import com.sujan.pipe.ui.ascii.AsciiBox
import com.sujan.pipe.ui.ascii.AsciiButton
import com.sujan.pipe.ui.ascii.AsciiCommandBar
import com.sujan.pipe.ui.ascii.AsciiDropdownRow
import com.sujan.pipe.ui.ascii.AsciiInlineSegmentedRow
import com.sujan.pipe.ui.ascii.AsciiModalBox
import com.sujan.pipe.ui.ascii.AsciiRule
import com.sujan.pipe.ui.ascii.AsciiSection
import com.sujan.pipe.ui.ascii.AsciiStatusBar
import com.sujan.pipe.ui.ascii.AsciiText
import com.sujan.pipe.ui.ascii.AsciiTextField
import com.sujan.pipe.ui.ascii.AsciiToggleRow
import com.sujan.pipe.ui.ascii.AsciiTopHeader
import com.sujan.pipe.ui.ascii.AsciiType
import com.sujan.pipe.ui.ascii.AsciiUndoBanner
import com.sujan.pipe.ui.ascii.CellBitmapImage
import com.sujan.pipe.ui.ascii.CellGrid
import com.sujan.pipe.ui.ascii.LocalGridMetrics
import com.sujan.pipe.ui.ascii.LocalAscii
import com.sujan.pipe.ui.ascii.PaletteChoice
import com.sujan.pipe.ui.ascii.PipeTheme
import com.sujan.pipe.ui.ascii.ThemeMode
import com.sujan.pipe.ui.ascii.bar
import com.sujan.pipe.ui.ascii.leader
import com.sujan.pipe.ui.ascii.rememberBlinkingCaret
import com.sujan.pipe.ui.ascii.rememberCols
import com.sujan.pipe.ui.ascii.row
import com.sujan.pipe.ui.ascii.rule
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PipePromptScreen(
    state: PipeUiState,
    onNavigate: (PipeView) -> Unit,
    onSearchInputChange: (TextFieldValue) -> Unit,
    onChipClick: (SearchEngine) -> Unit,
    onAliasPillClick: (String) -> Unit,
    onSubmitPrimaryAction: () -> Unit,
    onSubmitEngineAction: (com.sujan.pipe.domain.PaletteItem.EngineAction) -> Unit,
    onOpenDirectUrl: (String) -> Unit,
    onOpenSystemSetting: (SystemSettingShortcut) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit = {},
    onSaveUniversalAlias: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveUniversalAlias: (String) -> Unit = {},
    onExecuteDirectNumber: (com.sujan.pipe.domain.PaletteItem.DirectNumberAction, DirectNumberPrimaryMode) -> Unit,
    onExecuteTimerAlarm: (com.sujan.pipe.domain.PaletteItem.TimerAlarmAction, Boolean) -> Unit,
    onInsertCalendarEvent: (ParsedCalendarEvent, Boolean) -> Unit = { _, _ -> },
    onSelectDictionaryItem: (com.sujan.pipe.domain.PaletteItem.DictionaryAction) -> Unit,
    onOpenYouTubeWatch: (YouTubeWatchEntry, Boolean) -> Unit,
    onSetupYouTubeHistoryClick: () -> Unit,
    onDeleteYouTubeWatch: (YouTubeWatchEntry) -> Unit,
    onRequestYouTubeListenerAccess: () -> Unit,
    onOpenFloccusBookmark: (FloccusBookmarkItem) -> Unit = {},
    onSetupFloccusClick: () -> Unit = {},
    onExecuteClipboardAction: (com.sujan.pipe.domain.PaletteItem.ClipboardAction) -> Unit,
    onOpenBookmark: (PipeBookmark) -> Unit,
    onOpenLocalFile: (LocalFileItem) -> Unit,
    onShareLocalFile: (LocalFileItem) -> Unit,
    onPreviewImageFile: (LocalFileItem?) -> Unit,
    onLaunchInstalledApp: (InstalledAppItem) -> Unit,
    onAppInfoInstalledApp: (InstalledAppItem) -> Unit,
    onUninstallInstalledApp: (InstalledAppItem) -> Unit,
    onBookmarkLocalFile: (LocalFileItem) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit,
    onQuickSaveContact: (String, String) -> Unit,
    onQuickSaveBookmark: (String, String, String, BookmarkKind, String, String?) -> Unit,
    onQuickSavePipe: (String, String, String, String?) -> Unit,
    onQuickRemoveItem: (Boolean, String, Boolean) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onRerunHistory: (SearchHistoryEntry) -> Unit,
    onFillHistory: (SearchHistoryEntry) -> Unit,
    onDeleteHistory: (SearchHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onLaunchOverlay: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var inlineQuickAdd by remember { mutableStateOf<com.sujan.pipe.domain.PaletteItem.QuickAddAction?>(null) }
    var isCalcMode by remember { mutableStateOf(false) }
    var calcExpression by remember { mutableStateOf("") }
    var calcTape by remember { mutableStateOf<List<CalcTapeEntry>>(emptyList()) }
    val p = state.prefixConfig

    val enterCalcMode: (String) -> Unit = { seedExpr ->
        inlineQuickAdd = null
        if (seedExpr.isNotBlank()) {
            calcExpression = PipeCalculator.prettifyExpression(seedExpr)
        }
        isCalcMode = true
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val exitCalcMode: () -> Unit = {
        isCalcMode = false
        if (state.parsedCommand.mode == PromptIntentMode.CALCULATOR_ONLY) {
            onSearchInputChange(TextFieldValue(""))
        }
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = isCalcMode) {
        exitCalcMode()
    }

    val executePaletteItem: (com.sujan.pipe.domain.PaletteItem) -> Unit = { item ->
        when (item) {
            is com.sujan.pipe.domain.PaletteItem.CalculatorAction -> enterCalcMode(item.expression)
            is com.sujan.pipe.domain.PaletteItem.DirectUrlAction -> onOpenDirectUrl(item.targetUrl)
            is com.sujan.pipe.domain.PaletteItem.SystemSettingAction -> onOpenSystemSetting(item.shortcut)
            is com.sujan.pipe.domain.PaletteItem.AppShortcutAction -> onLaunchAppShortcut(item.shortcut)
            is com.sujan.pipe.domain.PaletteItem.DirectNumberAction -> onExecuteDirectNumber(item, item.primaryMode)
            is com.sujan.pipe.domain.PaletteItem.TimerAlarmAction -> onExecuteTimerAlarm(item, true)
            is com.sujan.pipe.domain.PaletteItem.CalendarEventAction -> onInsertCalendarEvent(item.event, true)
            is com.sujan.pipe.domain.PaletteItem.DictionaryAction -> onSelectDictionaryItem(item)
            is com.sujan.pipe.domain.PaletteItem.ClipboardAction -> onExecuteClipboardAction(item)
            is com.sujan.pipe.domain.PaletteItem.EngineAction -> onSubmitEngineAction(item)
            is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> onOpenBookmark(item.bookmark)
            is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction -> {
                if (item.isSetupPrompt || item.bookmark == null) {
                    onSetupFloccusClick()
                } else {
                    onOpenFloccusBookmark(item.bookmark)
                }
            }
            is com.sujan.pipe.domain.PaletteItem.FileAction -> onOpenLocalFile(item.file)
            is com.sujan.pipe.domain.PaletteItem.ContactAction -> {
                when (item.preferredAction) {
                    com.sujan.pipe.model.ContactQuickAction.WHATSAPP -> onWhatsAppContact(item.contact)
                    com.sujan.pipe.model.ContactQuickAction.WHATSAPP_BUSINESS -> onWhatsAppBusinessContact(item.contact)
                    com.sujan.pipe.model.ContactQuickAction.SMS -> onSmsContact(item.contact)
                    com.sujan.pipe.model.ContactQuickAction.CALL -> onCallContact(item.contact)
                }
            }
            is com.sujan.pipe.domain.PaletteItem.AppAction -> onLaunchInstalledApp(item.app)
            is com.sujan.pipe.domain.PaletteItem.QuickAddAction -> {
                if (item.isReadyToCommit) {
                    when (item.kind) {
                        QuickAddKind.CONTACT -> onQuickSaveContact(item.arg1, item.arg2)
                        QuickAddKind.BOOKMARK -> onQuickSaveBookmark(item.arg1, item.arg2, item.arg3, item.bookmarkKind, "", item.editingId)
                        QuickAddKind.PIPE -> onQuickSavePipe(item.arg1, item.arg2, item.arg3, item.editingId)
                    }
                } else {
                    inlineQuickAdd = item
                }
            }
            is com.sujan.pipe.domain.PaletteItem.QuickRemoveAction -> {
                onQuickRemoveItem(item.isBookmark, item.targetId, item.isHistory)
            }
            is com.sujan.pipe.domain.PaletteItem.HistoryAction -> onRerunHistory(item.entry)
            is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction -> {
                if (item.isSetupPrompt || item.entry == null) {
                    onSetupYouTubeHistoryClick()
                } else {
                    onOpenYouTubeWatch(item.entry, true)
                }
            }
        }
    }

    var lastAutoLaunchedQuery by remember { mutableStateOf("") }
    LaunchedEffect(state.searchInput.text, state.paletteResults, state.autoLaunchExactAlias, state.universalAliases) {
        val raw = state.searchInput.text.trim().lowercase()
        if (raw.isEmpty()) {
            lastAutoLaunchedQuery = ""
            return@LaunchedEffect
        }
        if (state.autoLaunchExactAlias && raw != lastAutoLaunchedQuery) {
            val matchedAlias = state.universalAliases.firstOrNull { it.aliasLower == raw }
            val top = state.paletteResults.firstOrNull()
            if (matchedAlias != null && top != null && top.usageKey == matchedAlias.targetKey) {
                lastAutoLaunchedQuery = raw
                onSearchInputChange(TextFieldValue(""))
                executePaletteItem(top)
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        AsciiRaycastPaletteWindow(
            titlePath = "~/pipe",
            searchInput = state.searchInput,
            onSearchInputChange = onSearchInputChange,
            parsedCommand = state.parsedCommand,
            results = state.paletteResults,
            universalAliases = state.universalAliases,
            prefixes = p,
            onSaveUniversalAlias = onSaveUniversalAlias,
            onRemoveUniversalAlias = onRemoveUniversalAlias,
            hasContactsPermission = state.hasContactsPermission,
            hasFilesPermission = state.hasFilesPermission,
            isYouTubeListenerEnabled = state.isYouTubeListenerEnabled,
            launchError = state.launchError ?: state.jsonStatusMessage,
            promptPrefix = state.searchBoxPrefix,
            placeholderText = state.searchBoxPlaceholder,
            showScopeBadge = state.showSearchBoxScopeBadge,
            monochromeAppIcons = state.monochromeAppIcons,
            focusRequester = focusRequester,
            inlineQuickAdd = inlineQuickAdd,
            onDismissInlineQuickAdd = { inlineQuickAdd = null },
            onQuickSaveContact = { name, phone ->
                inlineQuickAdd = null
                onQuickSaveContact(name, phone)
            },
            onQuickSaveBookmark = { alias, title, target, kind, tags, editingId ->
                inlineQuickAdd = null
                onQuickSaveBookmark(alias, title, target, kind, tags, editingId)
            },
            onQuickSavePipe = { kw, name, url, editingId ->
                inlineQuickAdd = null
                onQuickSavePipe(kw, name, url, editingId)
            },
            onQuickEditBookmark = { bm ->
                inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
                    kind = QuickAddKind.BOOKMARK,
                    title = "Edit Bookmark [${p.bookmarksClean} ${bm.alias}]",
                    subtitle = bm.target,
                    isReadyToCommit = false,
                    arg1 = bm.alias,
                    arg2 = bm.title,
                    arg3 = bm.target,
                    bookmarkKind = bm.kind,
                    editingId = bm.id,
                )
            },
            onQuickEditEngine = { eng ->
                inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
                    kind = QuickAddKind.PIPE,
                    title = "Edit Pipe [${p.pipesClean} ${eng.keyword}]",
                    subtitle = eng.urlTemplate,
                    isReadyToCommit = false,
                    arg1 = eng.keyword,
                    arg2 = eng.name,
                    arg3 = eng.urlTemplate,
                    editingId = eng.id,
                )
            },
            existingBookmarks = state.bookmarks,
            existingEngines = state.engines,
            onQuickDeleteBookmark = { bm -> onQuickRemoveItem(true, bm.id, false) },
            onQuickDeleteEngine = { eng -> onQuickRemoveItem(false, eng.id, false) },
            onQuickDeleteHistory = onDeleteHistory,
            onAppInfoInstalledApp = onAppInfoInstalledApp,
            onUninstallInstalledApp = onUninstallInstalledApp,
            headerRightActions = {
                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.CALCULATOR,
                    onClick = { if (isCalcMode) exitCalcMode() else enterCalcMode("") },
                    spokenLabel = "t9 calculator",
                    primary = isCalcMode,
                )
                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.QUICK_ADD,
                    onClick = {
                        if (inlineQuickAdd != null) {
                            inlineQuickAdd = null
                        } else {
                            val raw = state.searchInput.text.trim().removePrefix("+").removePrefix("add").trim()
                            inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
                                kind = QuickAddKind.BOOKMARK,
                                title = "Quick Add",
                                subtitle = "",
                                isReadyToCommit = false,
                                arg1 = raw,
                            )
                        }
                    },
                    spokenLabel = "quick add",
                    primary = inlineQuickAdd != null,
                )
                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.BOOKMARK,
                    onClick = { onNavigate(PipeView.BOOKMARKS) },
                    spokenLabel = "open library",
                )
                AsciiBracketIconButton(
                    glyph = PipeActionGlyph.SETTINGS,
                    onClick = { onNavigate(PipeView.SETTINGS) },
                    spokenLabel = "open settings",
                )
            },
            onAliasPillClick = { alias ->
                onAliasPillClick(alias)
                runCatching { focusRequester.requestFocus() }
            },
            onSubmitPrimary = onSubmitPrimaryAction,
            onExecuteItem = executePaletteItem,
            onOpenYouTubeWatch = onOpenYouTubeWatch,
            onDeleteYouTubeWatch = onDeleteYouTubeWatch,
            onBookmarkYouTubeWatch = { w ->
                val suggestedAlias = w.title.lowercase().filter { it.isLetterOrDigit() }.take(6)
                inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
                    kind = QuickAddKind.BOOKMARK,
                    title = "Bookmark Video: ${w.title}",
                    subtitle = w.watchUrl,
                    isReadyToCommit = false,
                    arg1 = suggestedAlias,
                    arg2 = w.title,
                    arg3 = w.watchUrl,
                    bookmarkKind = BookmarkKind.LINK,
                )
            },
            onSearchYouTubeChannel = { channel ->
                val url = "https://www.youtube.com/results?search_query=${java.net.URLEncoder.encode(channel, "UTF-8")}"
                onOpenDirectUrl(url)
            },
            onBookmarkFloccusBookmark = { fb ->
                val suggestedAlias = fb.title.lowercase().filter { it.isLetterOrDigit() }.take(6)
                inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
                    kind = QuickAddKind.BOOKMARK,
                    title = "Bookmark: ${fb.title}",
                    subtitle = fb.url,
                    isReadyToCommit = false,
                    arg1 = suggestedAlias,
                    arg2 = fb.title,
                    arg3 = fb.url,
                    bookmarkKind = BookmarkKind.LINK,
                )
            },
            onRequestYouTubeListenerAccess = onRequestYouTubeListenerAccess,
            onCallContact = onCallContact,
            onSmsContact = onSmsContact,
            onWhatsAppContact = onWhatsAppContact,
            onWhatsAppBusinessContact = onWhatsAppBusinessContact,
            onExecuteDirectNumber = onExecuteDirectNumber,
            onExecuteTimerAlarm = onExecuteTimerAlarm,
            onInsertCalendarEvent = onInsertCalendarEvent,
            onScopeIntoFolder = { alias ->
                onAliasPillClick(alias)
                runCatching { focusRequester.requestFocus() }
            },
            onOpenChildFile = onOpenLocalFile,
            onBookmarkFile = { f ->
                val suggestedAlias = f.name.lowercase().filter { it.isLetterOrDigit() }.take(6)
                inlineQuickAdd = com.sujan.pipe.domain.PaletteItem.QuickAddAction(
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
            onShareFile = onShareLocalFile,
            onPreviewImage = { onPreviewImageFile(it) },
            onRequestContactsPermission = onRequestContactsPermission,
            onRequestFilesPermission = onRequestFilesPermission,
            isCalcMode = isCalcMode,
            calcExpression = calcExpression,
            calcTape = calcTape,
            onCalcExpressionChange = { calcExpression = it },
            onCommitCalcResult = { entry ->
                calcTape = (listOf(entry) + calcTape.filterNot { it.expression == entry.expression && it.plainValue == entry.plainValue }).take(10)
            },
            onEnterCalcMode = enterCalcMode,
            onExitCalcMode = exitCalcMode,
            modifier = Modifier.weight(1f),
        )
    }
}

