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


/**
 * 44dp square-cornered, 1dp-bordered ASCII scope/tab chip.
 */
@Composable
fun AsciiScopeChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val highlighted = active || pressed
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clickable(
                interactionSource = src,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val formattedLabel = if (label.contains('[')) label else if (active) "[*$label*]" else "[$label]"
        AsciiText(
            text = formattedLabel,
            style = if (active || pressed) AsciiType.title else AsciiType.body,
            color = if (active) c.pink else if (pressed) c.cyan else c.dim,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .background(if (highlighted) c.surface else Color.Transparent)
                .padding(horizontal = 3.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun AsciiRaycastPaletteWindow(
    titlePath: String,
    searchInput: TextFieldValue,
    onSearchInputChange: (TextFieldValue) -> Unit,
    parsedCommand: com.sujan.pipe.domain.ParsedPromptCommand,
    results: List<com.sujan.pipe.domain.PaletteItem>,
    universalAliases: List<UniversalAlias> = emptyList(),
    prefixes: PrefixConfig = PrefixConfig(),
    onSaveUniversalAlias: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveUniversalAlias: (String) -> Unit = {},
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    isYouTubeListenerEnabled: Boolean = false,
    launchError: String?,
    focusRequester: FocusRequester,
    promptPrefix: String = "> ",
    placeholderText: String = "pipe for???",
    showScopeBadge: Boolean = true,
    monochromeAppIcons: Boolean = false,
    inlineQuickAdd: com.sujan.pipe.domain.PaletteItem.QuickAddAction? = null,
    onDismissInlineQuickAdd: () -> Unit = {},
    onQuickSaveContact: (String, String) -> Unit = { _, _ -> },
    onQuickSaveBookmark: (String, String, String, BookmarkKind, String, String?) -> Unit = { _, _, _, _, _, _ -> },
    onQuickSavePipe: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    existingBookmarks: List<PipeBookmark> = emptyList(),
    existingEngines: List<SearchEngine> = emptyList(),
    onQuickEditBookmark: ((PipeBookmark) -> Unit)? = null,
    onQuickEditEngine: ((SearchEngine) -> Unit)? = null,
    onQuickDeleteBookmark: ((PipeBookmark) -> Unit)? = null,
    onQuickDeleteEngine: ((SearchEngine) -> Unit)? = null,
    onQuickDeleteHistory: ((SearchHistoryEntry) -> Unit)? = null,
    onAppInfoInstalledApp: ((InstalledAppItem) -> Unit)? = null,
    onUninstallInstalledApp: ((InstalledAppItem) -> Unit)? = null,
    headerRightActions: @Composable () -> Unit,
    onAliasPillClick: (String) -> Unit,
    onSubmitPrimary: () -> Unit,
    onExecuteItem: (com.sujan.pipe.domain.PaletteItem) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit = {},
    onExecuteDirectNumber: (com.sujan.pipe.domain.PaletteItem.DirectNumberAction, DirectNumberPrimaryMode) -> Unit = { _, _ -> },
    onExecuteTimerAlarm: (com.sujan.pipe.domain.PaletteItem.TimerAlarmAction, Boolean) -> Unit = { _, _ -> },
    onInsertCalendarEvent: (ParsedCalendarEvent, Boolean) -> Unit = { _, _ -> },
    onScopeIntoFolder: (String) -> Unit,
    onOpenChildFile: ((LocalFileItem) -> Unit)? = null,
    onBookmarkFile: ((LocalFileItem) -> Unit)? = null,
    onShareFile: ((LocalFileItem) -> Unit)? = null,
    onPreviewImage: ((LocalFileItem) -> Unit)? = null,
    onRequestContactsPermission: (() -> Unit)? = null,
    onRequestFilesPermission: (() -> Unit)? = null,
    onRequestYouTubeListenerAccess: (() -> Unit)? = null,
    onOpenYouTubeWatch: ((YouTubeWatchEntry, Boolean) -> Unit)? = null,
    onDeleteYouTubeWatch: ((YouTubeWatchEntry) -> Unit)? = null,
    onBookmarkYouTubeWatch: ((YouTubeWatchEntry) -> Unit)? = null,
    onSearchYouTubeChannel: ((String) -> Unit)? = null,
    onBookmarkFloccusBookmark: ((FloccusBookmarkItem) -> Unit)? = null,
    isCalcMode: Boolean = false,
    calcExpression: String = "",
    calcTape: List<CalcTapeEntry> = emptyList(),
    onCalcExpressionChange: (String) -> Unit = {},
    onCommitCalcResult: (CalcTapeEntry) -> Unit = {},
    onEnterCalcMode: (String) -> Unit = {},
    onExitCalcMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    var actionSheetItem by remember { mutableStateOf<com.sujan.pipe.domain.PaletteItem?>(null) }
    var aliasDialogTarget by remember { mutableStateOf<UniversalAlias?>(null) }
    var expandedFolderPath by remember { mutableStateOf<String?>(null) }
    var expandedFolderChildren by remember { mutableStateOf<List<LocalFileItem>>(emptyList()) }

    LaunchedEffect(expandedFolderPath) {
        val path = expandedFolderPath
        expandedFolderChildren = if (path != null) {
            withContext(Dispatchers.IO) {
                com.sujan.pipe.data.DeviceIntegrationManager.listDirectChildren(path)
            }
        } else {
            emptyList()
        }
    }

    val scopeBadge = if (isCalcMode) {
        "=:calc"
    } else when (parsedCommand.mode) {
        PromptIntentMode.SCOPED_FOLDER -> "${prefixes.bookmarksClean}:${parsedCommand.scopedFolderBookmark?.alias ?: "folder"}"
        PromptIntentMode.ENGINE_ONLY -> "${prefixes.pipesClean}:${parsedCommand.matchedEngine?.keyword ?: "pipe"}"
        PromptIntentMode.CONTACTS_ONLY -> "${prefixes.contactsClean}:contacts"
        PromptIntentMode.FILES_ONLY -> "${prefixes.filesClean}:files"
        PromptIntentMode.BOOKMARKS_ONLY -> "${prefixes.bookmarksClean}:bookmarks"
        PromptIntentMode.FLOCCUS_ONLY -> "${prefixes.floccusClean}:floccus"
        PromptIntentMode.PIPES_LIST -> "${prefixes.pipesClean}:pipes"
        PromptIntentMode.APPS_ONLY -> "${prefixes.appsClean}:launcher"
        PromptIntentMode.HISTORY_ONLY -> "${prefixes.historyClean}:history"
        PromptIntentMode.YOUTUBE_HISTORY_ONLY -> "${prefixes.youtubeHistoryClean}:watch"
        PromptIntentMode.DICTIONARY_ONLY -> "${prefixes.dictionaryClean}:dictionary"
        PromptIntentMode.CLIPBOARD_ONLY -> "${prefixes.clipboardClean}:clipboard"
        PromptIntentMode.SYSTEM_SETTINGS_ONLY -> "${prefixes.systemSettingsClean}:settings"
        PromptIntentMode.DIRECT_NUMBER_ONLY -> "wa:number"
        PromptIntentMode.TIMER_ALARM_ONLY -> "clk:timer"
        PromptIntentMode.CALENDAR_ONLY -> "cal:event"
        PromptIntentMode.CALCULATOR_ONLY -> "=:calc"
        else -> parsedCommand.mode.scopeBadge
    }

    val scopeChips = listOf(
        Triple(prefixes.appsClean, "[a]pp", parsedCommand.mode == PromptIntentMode.APPS_ONLY),
        Triple(prefixes.filesClean, "[f]ile", parsedCommand.mode == PromptIntentMode.FILES_ONLY || parsedCommand.mode == PromptIntentMode.DIRS_ONLY),
        Triple(prefixes.contactsClean, "[c]ontact", parsedCommand.mode == PromptIntentMode.CONTACTS_ONLY),
        Triple(prefixes.systemSettingsClean, "[s]et", parsedCommand.mode == PromptIntentMode.SYSTEM_SETTINGS_ONLY),
        Triple("=", "[=]calc", isCalcMode || parsedCommand.mode == PromptIntentMode.CALCULATOR_ONLY),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .background(c.surface)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsciiText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = c.purple, fontWeight = FontWeight.Bold)) { append("PIPE  ") }
                    withStyle(SpanStyle(color = c.orange, fontWeight = FontWeight.Bold)) { append(scopeBadge.uppercase()) }
                },
                style = AsciiType.title,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                headerRightActions()
            }
        }

        AsciiRule(glyph = "-", color = c.border)

        var calcStatusMsg by remember { mutableStateOf<String?>(null) }
        if (isCalcMode) {
            Spacer(Modifier.weight(1f))
            if (calcStatusMsg != null) {
                AsciiText(
                    text = "  $calcStatusMsg",
                    style = AsciiType.small,
                    color = c.good,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            PipeCalculatorT9Panel(
                expression = calcExpression,
                tape = calcTape,
                onExpressionChange = {
                    onCalcExpressionChange(it)
                    calcStatusMsg = null
                },
                onCommitResult = onCommitCalcResult,
                onCopyResult = { plain ->
                    clipboard.setText(AnnotatedString(plain))
                    calcStatusMsg = "ok: copied $plain"
                },
                onExitToQwerty = {
                    calcStatusMsg = null
                    onExitCalcMode()
                },
                isOverlayStyle = false,
            )
        } else {

        if (!hasContactsPermission && parsedCommand.mode == PromptIntentMode.CONTACTS_ONLY && onRequestContactsPermission != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("! contacts permission needed for `${prefixes.contactsClean}:`", style = AsciiType.small, color = c.warn)
                AsciiButton("grant", onRequestContactsPermission, primary = true)
            }
            AsciiRule(glyph = "-", color = c.border)
        }
        if (!hasFilesPermission && (parsedCommand.mode == PromptIntentMode.FILES_ONLY || parsedCommand.mode == PromptIntentMode.DIRS_ONLY || parsedCommand.mode == PromptIntentMode.SCOPED_FOLDER) && onRequestFilesPermission != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("! storage access needed for `${prefixes.filesClean}:` / `dl:`", style = AsciiType.small, color = c.warn)
                AsciiButton("grant", onRequestFilesPermission, primary = true)
            }
            AsciiRule(glyph = "-", color = c.border)
        }
        if (!isYouTubeListenerEnabled && parsedCommand.mode == PromptIntentMode.YOUTUBE_HISTORY_ONLY && onRequestYouTubeListenerAccess != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("! enable Notification Access to auto-capture YouTube watches offline", style = AsciiType.small, color = c.warn, modifier = Modifier.weight(1f))
                AsciiButton("grant", onRequestYouTubeListenerAccess, primary = true)
            }
            AsciiRule(glyph = "-", color = c.border)
        }

        if (inlineQuickAdd != null) {
            QuickAddInlineCard(
                initialAction = inlineQuickAdd,
                existingBookmarks = existingBookmarks,
                existingEngines = existingEngines,
                onSaveContact = onQuickSaveContact,
                onSaveBookmark = onQuickSaveBookmark,
                onSavePipe = onQuickSavePipe,
                onDeleteBookmark = onQuickDeleteBookmark,
                onDeleteEngine = onQuickDeleteEngine,
                onCancel = onDismissInlineQuickAdd,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
            AsciiRule(glyph = "-", color = c.border)
        }

        val aliasByTargetKey = remember(universalAliases) {
            universalAliases.associateBy { it.targetKey }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            reverseLayout = true,
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (results.isEmpty()) {
                item {
                    AsciiText(
                        text = "  | no matching items in [$scopeBadge].",
                        style = AsciiType.small,
                        color = c.dim,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    )
                }
            } else {
                itemsIndexed(results, key = { idx, item -> "${idx}_${item.usageKey}" }) { index, item ->
                    val isTop = index == 0
                    val accentCol = c.accent
                    val folderPath = when (item) {
                        is com.sujan.pipe.domain.PaletteItem.FileAction -> if (item.file.isDirectory) item.file.absolutePath else null
                        is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> if (item.bookmark.kind == BookmarkKind.FOLDER) item.bookmark.target else null
                        else -> null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                if (isTop) {
                                    drawRect(
                                        color = accentCol,
                                        topLeft = Offset.Zero,
                                        size = Size(3.dp.toPx(), size.height),
                                    )
                                }
                            },
                    ) {
                        val itemCustomAlias = aliasByTargetKey[item.usageKey]?.alias
                        val rowAliasTarget = remember(item, universalAliases) {
                            extractAliasTargetInfo(item, universalAliases)
                        }
                        AsciiRaycastRow(
                            item = item,
                            isTop = isTop,
                            prefixes = prefixes,
                            customAlias = itemCustomAlias,
                            monochromeAppIcons = monochromeAppIcons,
                            highlightQuery = if (parsedCommand.mode == PromptIntentMode.FILES_ONLY) {
                                val fq = parsedCommand.filterQuery.trim()
                                when {
                                    fq.equals("recent", ignoreCase = true) -> ""
                                    fq.startsWith("recent ", ignoreCase = true) -> fq.substring(7).trim()
                                    else -> fq
                                }
                            } else {
                                parsedCommand.filterQuery
                            },
                            isFolderExpanded = folderPath != null && expandedFolderPath == folderPath,
                            expandedChildren = if (folderPath != null && expandedFolderPath == folderPath) expandedFolderChildren else emptyList(),
                            onExecute = { onExecuteItem(item) },
                            onOpenActionSheet = { actionSheetItem = item },
                            onOpenAliasDialog = if (rowAliasTarget != null) {
                                { aliasDialogTarget = rowAliasTarget }
                            } else null,
                            onSwipeRightSecondary = {
                                when (item) {
                                    is com.sujan.pipe.domain.PaletteItem.ContactAction -> onWhatsAppContact(item.contact)
                                    is com.sujan.pipe.domain.PaletteItem.AppAction -> onAppInfoInstalledApp?.invoke(item.app)
                                    is com.sujan.pipe.domain.PaletteItem.AppShortcutAction -> onAppInfoInstalledApp?.invoke(InstalledAppItem(item.shortcut.appLabel, item.shortcut.packageName))
                                    is com.sujan.pipe.domain.PaletteItem.FileAction -> {
                                        if (item.file.isDirectory) {
                                            expandedFolderPath = if (expandedFolderPath == item.file.absolutePath) null else item.file.absolutePath
                                        } else {
                                            onShareFile?.invoke(item.file)
                                        }
                                    }
                                    is com.sujan.pipe.domain.PaletteItem.DirectNumberAction -> {
                                        val alt = if (item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL) DirectNumberPrimaryMode.WHATSAPP_BUSINESS else DirectNumberPrimaryMode.WHATSAPP_PERSONAL
                                        onExecuteDirectNumber(item, alt)
                                    }
                                    is com.sujan.pipe.domain.PaletteItem.TimerAlarmAction -> onExecuteTimerAlarm(item, false)
                                    is com.sujan.pipe.domain.PaletteItem.CalendarEventAction -> onInsertCalendarEvent(item.event, false)
                                    else -> actionSheetItem = item
                                }
                            },
                            onToggleFolderPeek = if (folderPath != null) {
                                { path -> expandedFolderPath = if (expandedFolderPath == path) null else path }
                            } else null,
                            onOpenChildFile = onOpenChildFile,
                            onShareChildFile = onShareFile,
                            onPreviewChildImage = onPreviewImage,
                            onExecuteDirectNumber = onExecuteDirectNumber,
                            onExecuteTimerAlarm = onExecuteTimerAlarm,
                            onResumeYouTubeWatch = { w -> onOpenYouTubeWatch?.invoke(w, true) },
                        )
                    }
                }
            }
        }

        if (launchError != null) {
            AsciiRule(glyph = "-", color = c.border)
            AsciiText(
                text = "  $launchError",
                style = AsciiType.small,
                color = if (launchError.startsWith("!")) c.error else c.good,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        if (searchInput.text.isBlank()) {
            AsciiRule(glyph = "-", color = c.dim)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                scopeChips.forEach { (alias, chipLabel, isActive) ->
                    AsciiScopeChip(
                        label = chipLabel,
                        active = isActive,
                        onClick = {
                            if (alias == "=") {
                                onEnterCalcMode("")
                            } else if (isActive) {
                                onSearchInputChange(TextFieldValue(""))
                            } else {
                                onAliasPillClick(alias)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        AsciiRule(glyph = "-", color = c.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .background(c.bg)
                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val effectivePrefix = promptPrefix.ifEmpty { "> " }
            AsciiText(
                text = effectivePrefix,
                style = AsciiType.title,
                color = c.accent,
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchInput.text.isEmpty() && placeholderText.isNotEmpty()) {
                    AsciiText(
                        text = placeholderText.lowercase(),
                        style = AsciiType.body,
                        color = c.dim,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = searchInput,
                    onValueChange = onSearchInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = "command prompt" },
                    textStyle = AsciiType.body.copy(color = c.fg),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.pink),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val firstItem = results.firstOrNull()
                            if (firstItem != null) onExecuteItem(firstItem) else onSubmitPrimary()
                        },
                    ),
                )
            }
            if (showScopeBadge) {
                AsciiText(
                    text = "[$scopeBadge]",
                    style = AsciiType.small,
                    color = if (parsedCommand.mode == PromptIntentMode.ALL) c.dim else c.accent,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (searchInput.text.isNotEmpty()) {
                AsciiButton(
                    label = "x",
                    onClick = { onSearchInputChange(TextFieldValue("")) },
                    spokenLabel = "clear input",
                )
            }
            AsciiButton(
                label = "RET ->",
                onClick = {
                    val firstItem = results.firstOrNull()
                    if (firstItem != null) onExecuteItem(firstItem) else onSubmitPrimary()
                },
                primary = true,
                spokenLabel = "run top match",
            )
        }
        }
    }

    if (aliasDialogTarget != null) {
        val target = aliasDialogTarget!!
        AsciiSetAliasDialog(
            target = target,
            onSave = { newAlias ->
                onSaveUniversalAlias(target.targetKey, newAlias, target.label, target.category, target.subtitle)
                aliasDialogTarget = null
            },
            onRemove = {
                onRemoveUniversalAlias(target.targetKey)
                aliasDialogTarget = null
            },
            onDismiss = { aliasDialogTarget = null },
        )
    }

    if (actionSheetItem != null) {
        val currentSheetItem = actionSheetItem!!
        val sheetAliasTarget = remember(currentSheetItem, universalAliases) {
            extractAliasTargetInfo(currentSheetItem, universalAliases)
        }
        AsciiResultActionSheet(
            item = currentSheetItem,
            prefixes = prefixes,
            currentAlias = sheetAliasTarget?.alias,
            onSetAliasClick = {
                actionSheetItem = null
                if (sheetAliasTarget != null) {
                    aliasDialogTarget = sheetAliasTarget
                }
            },
            canDeleteEngine = existingEngines.size > 1,
            onDismiss = { actionSheetItem = null },
            onPrimaryExecute = {
                actionSheetItem = null
                onExecuteItem(currentSheetItem)
            },
            onCallContact = { contact ->
                actionSheetItem = null
                onCallContact(contact)
            },
            onSmsContact = { contact ->
                actionSheetItem = null
                onSmsContact(contact)
            },
            onWhatsAppContact = { contact ->
                actionSheetItem = null
                onWhatsAppContact(contact)
            },
            onWhatsAppBusinessContact = { contact ->
                actionSheetItem = null
                onWhatsAppBusinessContact(contact)
            },
            onExecuteDirectNumber = { act, mode ->
                actionSheetItem = null
                onExecuteDirectNumber(act, mode)
            },
            onInsertCalendarEvent = { ev, preferGoogle ->
                actionSheetItem = null
                onInsertCalendarEvent(ev, preferGoogle)
            },
            onScopeFolder = { scopeCmd ->
                actionSheetItem = null
                onScopeIntoFolder(scopeCmd)
            },
            onBookmarkFile = { f ->
                actionSheetItem = null
                onBookmarkFile?.invoke(f)
            },
            onShareFile = { f ->
                actionSheetItem = null
                onShareFile?.invoke(f)
            },
            onPreviewImage = { f ->
                actionSheetItem = null
                onPreviewImage?.invoke(f)
            },
            onEditBookmark = { bm ->
                actionSheetItem = null
                onQuickEditBookmark?.invoke(bm)
            },
            onDeleteBookmark = { bm ->
                actionSheetItem = null
                onQuickDeleteBookmark?.invoke(bm)
            },
            onEditEngine = { eng ->
                actionSheetItem = null
                onQuickEditEngine?.invoke(eng)
            },
            onDeleteEngine = { eng ->
                actionSheetItem = null
                onQuickDeleteEngine?.invoke(eng)
            },
            onDeleteHistory = { h ->
                actionSheetItem = null
                onQuickDeleteHistory?.invoke(h)
            },
            onResumeYouTubeWatch = { w ->
                actionSheetItem = null
                onOpenYouTubeWatch?.invoke(w, true)
            },
            onPlayFromStartYouTubeWatch = { w ->
                actionSheetItem = null
                onOpenYouTubeWatch?.invoke(w, false)
            },
            onSearchYouTubeChannel = { ch ->
                actionSheetItem = null
                onSearchYouTubeChannel?.invoke(ch)
            },
            onBookmarkYouTubeWatch = { w ->
                actionSheetItem = null
                onBookmarkYouTubeWatch?.invoke(w)
            },
            onDeleteYouTubeWatch = { w ->
                actionSheetItem = null
                onDeleteYouTubeWatch?.invoke(w)
            },
            onBookmarkFloccusBookmark = { fb ->
                actionSheetItem = null
                onBookmarkFloccusBookmark?.invoke(fb)
            },
            onAppInfoInstalledApp = { app ->
                actionSheetItem = null
                onAppInfoInstalledApp?.invoke(app)
            },
            onUninstallInstalledApp = { app ->
                actionSheetItem = null
                onUninstallInstalledApp?.invoke(app)
            },
            onCopyText = { textToCopy ->
                clipboard.setText(AnnotatedString(textToCopy))
                actionSheetItem = null
            },
        )
    }
}
