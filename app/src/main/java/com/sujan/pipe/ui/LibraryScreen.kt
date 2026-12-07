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


enum class LibraryTab(val label: String) {
    PIPES("pipes"),
    BOOKMARKS("bookmarks"),
    ALIASES("aliases"),
    HISTORY("history"),
}

private sealed interface LibrarySheetTarget {
    data class PipeTarget(val engine: SearchEngine) : LibrarySheetTarget
    data class BookmarkTarget(val bookmark: PipeBookmark) : LibrarySheetTarget
    data class HistoryTarget(val entry: SearchHistoryEntry) : LibrarySheetTarget
}

/**
 * Merged Library Screen (`~/pipe/lib`) with flush-aligned equal-width tabs (`Modifier.weight(1f)`).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun PipeLibraryScreen(
    initialTab: LibraryTab = LibraryTab.PIPES,
    engines: List<SearchEngine>,
    bookmarks: List<PipeBookmark>,
    history: List<SearchHistoryEntry>,
    universalAliases: List<UniversalAlias> = emptyList(),
    prefixes: PrefixConfig = PrefixConfig(),
    onSaveUniversalAlias: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveUniversalAlias: (String) -> Unit = {},
    onOpenSystemSetting: (SystemSettingShortcut) -> Unit = {},
    engineForm: EngineFormState,
    bookmarkForm: BookmarkFormState,
    onBack: () -> Unit,
    onOpenBookmark: (PipeBookmark) -> Unit,
    onAddBookmarkClick: () -> Unit,
    onEditBookmarkClick: (PipeBookmark) -> Unit,
    onDeleteBookmarkClick: (PipeBookmark) -> Unit,
    onBookmarkAliasChange: (TextFieldValue) -> Unit,
    onBookmarkTitleChange: (TextFieldValue) -> Unit,
    onBookmarkTargetChange: (TextFieldValue) -> Unit,
    onBookmarkTagsChange: (TextFieldValue) -> Unit,
    onBookmarkKindChange: (BookmarkKind) -> Unit,
    onBookmarkSave: () -> Unit,
    onBookmarkCancel: () -> Unit,
    onAddEngineClick: () -> Unit,
    onEditEngineClick: (SearchEngine) -> Unit,
    onDeleteEngineClick: (SearchEngine) -> Unit,
    onMoveEngineUp: (Int) -> Unit,
    onMoveEngineDown: (Int) -> Unit,
    onSetDefaultEngine: (String) -> Unit,
    onEngineNameChange: (TextFieldValue) -> Unit,
    onEngineKeywordChange: (TextFieldValue) -> Unit,
    onEngineUrlChange: (TextFieldValue) -> Unit,
    onEngineColorChange: (EngineColorRole) -> Unit,
    onEngineDefaultChange: (Boolean) -> Unit,
    onEngineSave: () -> Unit,
    onEngineCancel: () -> Unit,
    onRerunHistory: (SearchHistoryEntry) -> Unit,
    onFillHistory: (SearchHistoryEntry) -> Unit,
    onDeleteHistory: (SearchHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current
    val dragStepPx = remember(density) { with(density) { 48.dp.toPx() } }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var sheetTarget by remember { mutableStateOf<LibrarySheetTarget?>(null) }
    var editingAliasTarget by remember { mutableStateOf<UniversalAlias?>(null) }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        AsciiTopHeader(
            path = "~/pipe/lib",
            actions = {
                AsciiButton(label = "< back", onClick = onBack, spokenLabel = "back to search prompt")
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxSize()) {
        when (activeTab) {
            LibraryTab.PIPES -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        AsciiText(
                            text = "drag [::] to reorder pipes. `*` marks the default fallback pipe.",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                    }

                    itemsIndexed(engines, key = { _, item -> item.id }) { idx, eng ->
                        var dragAccumY by remember(eng.id, idx) { mutableStateOf(0f) }
                        var isDragging by remember(eng.id) { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .background(if (isDragging) c.surface else c.bg)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSetDefaultEngine(eng.id) },
                                    onLongClick = { sheetTarget = LibrarySheetTarget.PipeTarget(eng) },
                                )
                                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 44.dp)
                                    .pointerInput(idx, engines.size) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                dragAccumY = 0f
                                                isDragging = true
                                            },
                                            onDragEnd = {
                                                dragAccumY = 0f
                                                isDragging = false
                                            },
                                            onDragCancel = {
                                                dragAccumY = 0f
                                                isDragging = false
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumY += dragAmount
                                                if (dragAccumY >= dragStepPx && idx < engines.lastIndex) {
                                                    dragAccumY -= dragStepPx
                                                    onMoveEngineDown(idx)
                                                } else if (dragAccumY <= -dragStepPx && idx > 0) {
                                                    dragAccumY += dragStepPx
                                                    onMoveEngineUp(idx)
                                                }
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                AsciiText(
                                    text = "::",
                                    style = AsciiType.title,
                                    color = if (isDragging) c.accent else c.dim,
                                )
                            }

                            AsciiFaviconBadge(
                                url = eng.homeUrl,
                                fallbackText = eng.keyword,
                                fallbackColor = c.forRole(eng.colorRole),
                            )
                            AsciiKindBadge(
                                tag = "${prefixes.pipesClean}:${eng.keyword}",
                                color = c.forRole(eng.colorRole),
                            )

                            Spacer(Modifier.width(6.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsciiText(
                                        text = eng.name,
                                        style = AsciiType.title,
                                        color = if (eng.isDefault) c.accent else c.fg,
                                        maxLines = 1,
                                    )
                                    if (eng.isDefault) {
                                        AsciiText(
                                            text = " *",
                                            style = AsciiType.title,
                                            color = c.accent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                AsciiText(
                                    text = eng.urlTemplate,
                                    style = AsciiType.small,
                                    color = c.dim,
                                    maxLines = 1,
                                )
                            }

                            AsciiButton(
                                label = "...",
                                onClick = { sheetTarget = LibrarySheetTarget.PipeTarget(eng) },
                                spokenLabel = "options for ${eng.name}",
                            )
                        }
                    }
                }

                AsciiRule(glyph = "-", color = c.border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    AsciiButton(
                        label = "+ add pipe",
                        onClick = onAddEngineClick,
                        primary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        spokenLabel = "add pipe",
                    )
                }
            }

            LibraryTab.BOOKMARKS -> {
                val bPre = prefixes.bookmarksClean
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        val badge = when (bm.kind) {
                            BookmarkKind.FOLDER -> "$bPre:d/"
                            BookmarkKind.FILE -> "$bPre:f."
                            BookmarkKind.LINK -> "$bPre:bm"
                        }
                        val badgeCol = when (bm.kind) {
                            BookmarkKind.FOLDER -> c.warn
                            BookmarkKind.FILE -> c.accent3
                            BookmarkKind.LINK -> c.accent2
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .background(c.bg)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onOpenBookmark(bm) },
                                    onLongClick = { sheetTarget = LibrarySheetTarget.BookmarkTarget(bm) },
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (bm.kind == BookmarkKind.LINK) {
                                AsciiFaviconBadge(
                                    url = bm.target,
                                    fallbackText = bm.alias.ifBlank { bm.title },
                                    fallbackColor = c.cyan,
                                )
                            } else {
                                AsciiFileTypeBadge(
                                    name = bm.target.substringAfterLast('/').ifBlank { bm.title },
                                    isDirectory = bm.kind == BookmarkKind.FOLDER,
                                    filePath = bm.target,
                                )
                            }
                            AsciiKindBadge(tag = badge, color = badgeCol)
                            Spacer(Modifier.width(6.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                            ) {
                                AsciiText(
                                    text = if (bm.alias.isNotBlank()) "${bm.title} (${bm.alias})" else bm.title,
                                    style = AsciiType.title,
                                    color = c.fg,
                                    maxLines = 1,
                                )
                                AsciiText(
                                    text = if (bm.tags.isNotBlank()) "${bm.target} - ${bm.tags}" else bm.target,
                                    style = AsciiType.small,
                                    color = c.dim,
                                    maxLines = 1,
                                )
                            }
                            AsciiButton(
                                label = "...",
                                onClick = { sheetTarget = LibrarySheetTarget.BookmarkTarget(bm) },
                                spokenLabel = "options for ${bm.title}",
                            )
                        }
                    }
                }

                AsciiRule(glyph = "-", color = c.border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    AsciiButton(
                        label = "+ add bookmark",
                        onClick = onAddBookmarkClick,
                        primary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        spokenLabel = "add bookmark",
                    )
                }
            }

            LibraryTab.ALIASES -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        AsciiText(
                            text = "universal aliases (@alias) boost any setting, app, shortcut, file, contact, bookmark, or pipe to #1:",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                    }
                    if (universalAliases.isEmpty()) {
                        item {
                            AsciiText(
                                text = "no custom aliases yet. tap [@+] or [...] -> [alias] on any search result in ~/pipe or the overlay to set one.",
                                style = AsciiType.small,
                                color = c.accent2,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        items(universalAliases, key = { it.targetKey }) { ua: UniversalAlias ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .background(c.bg)
                                    .clickable { editingAliasTarget = ua }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiKindBadge(tag = "@${ua.alias}", color = c.accent)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    AsciiText(
                                        text = "${ua.label} [${ua.category}]",
                                        style = AsciiType.title,
                                        color = c.fg,
                                        maxLines = 1,
                                    )
                                    if (ua.subtitle.isNotBlank()) {
                                        AsciiText(
                                            text = ua.subtitle,
                                            style = AsciiType.small,
                                            color = c.dim,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                AsciiButton("edit", { editingAliasTarget = ua })
                                AsciiButton("x", { onRemoveUniversalAlias(ua.targetKey) })
                            }
                        }
                    }

                    item {
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiText(
                            text = "+- pipe & android settings jumpers (tap [@+] to set custom alias):",
                            style = AsciiType.title,
                            color = c.accent2,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    items(DefaultSystemShortcuts.LIST, key = { it.id }) { sc: SystemSettingShortcut ->
                        val tKey = "sys:${sc.id}"
                        val curAlias = universalAliases.firstOrNull { it.targetKey == tKey }?.alias
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .background(c.bg)
                                .clickable { onOpenSystemSetting(sc) }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsciiKindBadge(
                                tag = "${prefixes.systemSettingsClean}:${sc.alias}",
                                color = if (sc.internalPipeSection != null) c.accent else c.accent2,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AsciiText(
                                    text = if (!curAlias.isNullOrBlank()) "${sc.title} (@$curAlias)" else sc.title,
                                    style = AsciiType.body,
                                    color = c.fg,
                                    maxLines = 1,
                                )
                                AsciiText(
                                    text = sc.subtitle,
                                    style = AsciiType.small,
                                    color = c.dim,
                                    maxLines = 1,
                                )
                            }
                            AsciiButton(
                                label = if (!curAlias.isNullOrBlank()) "@$curAlias" else "@+",
                                onClick = {
                                    editingAliasTarget = UniversalAlias(
                                        targetKey = tKey,
                                        alias = curAlias.orEmpty(),
                                        label = sc.title,
                                        category = if (sc.internalPipeSection != null) "pipe:set" else "sys:${sc.alias}",
                                        subtitle = sc.subtitle,
                                    )
                                },
                            )
                            AsciiButton("open", { onOpenSystemSetting(sc) })
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (history.isEmpty()) {
                        item {
                            AsciiText(
                                text = "no command history recorded yet.",
                                style = AsciiType.small,
                                color = c.dim,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(history, key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .background(c.bg)
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = { onRerunHistory(entry) },
                                        onLongClick = { sheetTarget = LibrarySheetTarget.HistoryTarget(entry) },
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiFaviconBadge(
                                    url = entry.resolvedUrl,
                                    fallbackText = entry.engineKeyword.ifBlank { entry.engineName },
                                    fallbackColor = c.purple,
                                )
                                AsciiKindBadge(tag = prefixes.historyClean, color = c.accent2)
                                Spacer(Modifier.width(6.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 4.dp),
                                ) {
                                    AsciiText(
                                        text = entry.rawInput,
                                        style = AsciiType.title,
                                        color = c.fg,
                                        maxLines = 1,
                                    )
                                    AsciiText(
                                        text = "-> ${entry.engineName.lowercase()} (${entry.resolvedUrl})",
                                        style = AsciiType.small,
                                        color = c.dim,
                                        maxLines = 1,
                                    )
                                }
                                AsciiButton(
                                    label = "...",
                                    onClick = { sheetTarget = LibrarySheetTarget.HistoryTarget(entry) },
                                    spokenLabel = "options for ${entry.rawInput}",
                                )
                            }
                        }
                    }
                }

                AsciiRule(glyph = "-", color = c.border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.bg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    AsciiButton(
                        label = "clear history",
                        destructive = true,
                        onClick = onClearHistory,
                        enabled = history.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        spokenLabel = "clear history",
                    )
                }
            }
        }
        }
        }

        // Thumb-zone bottom tabs with terminal glyphs & FULL NAMES (2 rows x 2 columns)
        Column(modifier = Modifier.fillMaxWidth().background(c.bg)) {
            val libTabRows = listOf(
                listOf(
                    Triple("pipes (${engines.size})", PipeActionGlyph.SEARCH_PIPE, LibraryTab.PIPES),
                    Triple("bookmarks (${bookmarks.size})", PipeActionGlyph.BOOKMARK, LibraryTab.BOOKMARKS),
                ),
                listOf(
                    Triple("aliases (${universalAliases.size})", PipeActionGlyph.ALIAS, LibraryTab.ALIASES),
                    Triple("history (${history.size})", PipeActionGlyph.HISTORY, LibraryTab.HISTORY),
                ),
            )
            libTabRows.forEach { tabRow ->
                AsciiRule(glyph = "-", color = c.dim)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .background(c.bg)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabRow.forEach { (lbl, glyph, tab) ->
                        val active = activeTab == tab
                        val src = remember { MutableInteractionSource() }
                        val pressed by src.collectIsPressedAsState()
                        val highlighted = active || pressed
                        val ink = if (active) c.accent else if (pressed) c.cyan else c.dim
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .background(if (highlighted) c.surface else Color.Transparent)
                                .clickable(
                                    interactionSource = src,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { activeTab = tab },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                PipeActionIcon(
                                    glyph = glyph,
                                    tint = ink,
                                    modifier = Modifier.size(12.dp),
                                )
                                AsciiText(
                                    text = lbl,
                                    style = if (active) AsciiType.title else AsciiType.body,
                                    color = ink,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val currentTarget = sheetTarget
    if (currentTarget != null) {
        Dialog(onDismissRequest = { sheetTarget = null }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { sheetTarget = null },
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (currentTarget) {
                        is LibrarySheetTarget.PipeTarget -> {
                            val eng = currentTarget.engine
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge("${prefixes.pipesClean}:${eng.keyword}", c.forRole(eng.colorRole))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText(if (eng.isDefault) "${eng.name} *" else eng.name, style = AsciiType.title, color = c.fg, maxLines = 1)
                                        AsciiText(eng.urlTemplate, style = AsciiType.small, color = c.dim, maxLines = 1)
                                    }
                                }
                                AsciiButton("x", { sheetTarget = null })
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            if (!eng.isDefault) {
                                AsciiSheetActionRow("default", "Set as default pipe (*)", {
                                    sheetTarget = null
                                    onSetDefaultEngine(eng.id)
                                }, isPrimary = true)
                            }
                            AsciiSheetActionRow("edit", "Edit search pipe", {
                                sheetTarget = null
                                onEditEngineClick(eng)
                            }, isPrimary = eng.isDefault)
                            if (engines.size > 1) {
                                AsciiSheetActionRow("delete", "Delete search pipe", {
                                    sheetTarget = null
                                    onDeleteEngineClick(eng)
                                }, isDestructive = true)
                            }
                        }

                        is LibrarySheetTarget.BookmarkTarget -> {
                            val bm = currentTarget.bookmark
                            val bPre = prefixes.bookmarksClean
                            val badge = when (bm.kind) {
                                BookmarkKind.FOLDER -> "$bPre:d/"
                                BookmarkKind.FILE -> "$bPre:f."
                                BookmarkKind.LINK -> "$bPre:bm"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge(badge, c.accent2)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText("${bm.title} (${bm.alias})", style = AsciiType.title, color = c.fg, maxLines = 1)
                                        AsciiText(bm.target, style = AsciiType.small, color = c.dim, maxLines = 1)
                                    }
                                }
                                AsciiButton("x", { sheetTarget = null })
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            AsciiSheetActionRow("open", "Open ${bm.title}", {
                                sheetTarget = null
                                onOpenBookmark(bm)
                            }, isPrimary = true)
                            AsciiSheetActionRow("edit", "Edit bookmark", {
                                sheetTarget = null
                                onEditBookmarkClick(bm)
                            })
                            AsciiSheetActionRow("copy", "Copy target URL / path", {
                                clipboard.setText(AnnotatedString(bm.target))
                                sheetTarget = null
                            })
                            AsciiSheetActionRow("delete", "Delete bookmark", {
                                sheetTarget = null
                                onDeleteBookmarkClick(bm)
                            }, isDestructive = true)
                        }

                        is LibrarySheetTarget.HistoryTarget -> {
                            val entry = currentTarget.entry
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge(prefixes.historyClean, c.accent2)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText(entry.rawInput, style = AsciiType.title, color = c.fg, maxLines = 1)
                                        AsciiText(entry.resolvedUrl, style = AsciiType.small, color = c.dim, maxLines = 1)
                                    }
                                }
                                AsciiButton("x", { sheetTarget = null })
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            AsciiSheetActionRow("open", "Re-run query", {
                                sheetTarget = null
                                onRerunHistory(entry)
                            }, isPrimary = true)
                            AsciiSheetActionRow("fill", "Fill into search box", {
                                sheetTarget = null
                                onFillHistory(entry)
                            })
                            AsciiSheetActionRow("copy", "Copy query text", {
                                clipboard.setText(AnnotatedString(entry.rawInput))
                                sheetTarget = null
                            })
                            AsciiSheetActionRow("delete", "Delete history item", {
                                sheetTarget = null
                                onDeleteHistory(entry)
                            }, isDestructive = true)
                        }
                    }
                }
            }
        }
    }

    if (editingAliasTarget != null) {
        val t = editingAliasTarget!!
        AsciiSetAliasDialog(
            target = t,
            onSave = { newAlias ->
                onSaveUniversalAlias(t.targetKey, newAlias, t.label, t.category, t.subtitle)
                editingAliasTarget = null
            },
            onRemove = {
                onRemoveUniversalAlias(t.targetKey)
                editingAliasTarget = null
            },
            onDismiss = { editingAliasTarget = null },
        )
    }

    if (bookmarkForm.isOpen) {
        Dialog(onDismissRequest = onBookmarkCancel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
            ) {
                AsciiBox(title = if (bookmarkForm.editingId != null) "edit bookmark?" else "new bookmark?", isModal = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsciiDropdownRow(
                            label = "bookmark type",
                            selectedValue = bookmarkForm.kind,
                            options = BookmarkKind.entries.map { it to it.name.lowercase() },
                            onSelect = onBookmarkKindChange,
                        )
                        AsciiTextField(
                            label = "${prefixes.bookmarksClean} alias (e.g. dl, docs, hn)",
                            promptPrefix = "${prefixes.bookmarksClean} ",
                            value = bookmarkForm.alias,
                            onValueChange = onBookmarkAliasChange,
                            placeholder = "dl",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                        )
                        AsciiTextField(
                            label = "title",
                            promptPrefix = "> ",
                            value = bookmarkForm.title,
                            onValueChange = onBookmarkTitleChange,
                            placeholder = "Downloads",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                        AsciiTextField(
                            label = if (bookmarkForm.kind == BookmarkKind.LINK) "url (https://...)" else "phone path (/storage/emulated/0/...)",
                            promptPrefix = "> ",
                            value = bookmarkForm.target,
                            onValueChange = onBookmarkTargetChange,
                            placeholder = if (bookmarkForm.kind == BookmarkKind.LINK) "https://news.ycombinator.com" else "/storage/emulated/0/Download",
                            errorText = bookmarkForm.errorText,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                        )
                        AsciiTextField(
                            label = "optional #tags",
                            promptPrefix = "# ",
                            value = bookmarkForm.tags,
                            onValueChange = onBookmarkTagsChange,
                            placeholder = "#legal #id",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            AsciiButton("cancel", onBookmarkCancel)
                            AsciiButton("save", onBookmarkSave, primary = true)
                        }
                    }
                }
            }
        }
    }

    if (engineForm.isOpen) {
        Dialog(onDismissRequest = onEngineCancel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
            ) {
                AsciiBox(title = if (engineForm.editingId != null) "edit pipe?" else "new pipe?", isModal = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsciiTextField(
                            label = "name",
                            promptPrefix = "> ",
                            value = engineForm.name,
                            onValueChange = onEngineNameChange,
                            placeholder = "DuckDuckGo",
                            errorText = engineForm.errors.nameError,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                        AsciiTextField(
                            label = "${prefixes.pipesClean} keyword (unique, no spaces)",
                            promptPrefix = "${prefixes.pipesClean} ",
                            value = engineForm.keyword,
                            onValueChange = onEngineKeywordChange,
                            placeholder = "ddg",
                            errorText = engineForm.errors.keywordError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                        )
                        AsciiTextField(
                            label = "url template (must contain {query})",
                            promptPrefix = "> ",
                            value = engineForm.urlTemplate,
                            onValueChange = onEngineUrlChange,
                            placeholder = "https://duckduckgo.com/?q={query}",
                            errorText = engineForm.errors.urlTemplateError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                        )
                        AsciiDropdownRow(
                            label = "tag color role",
                            selectedValue = engineForm.colorRole,
                            options = EngineColorRole.entries.map { it to it.label },
                            onSelect = onEngineColorChange,
                        )
                        AsciiToggleRow(
                            label = "set as default fallback pipe (*)",
                            checked = engineForm.isDefault,
                            onCheckedChange = onEngineDefaultChange,
                        )
                        val dlgKw = engineForm.keyword.text.trim().lowercase().ifEmpty { "gh" }
                        val dlgPreviewUrl = if (engineForm.urlTemplate.text.contains("{query}")) {
                            QueryRouter.buildSearchUrl(engineForm.urlTemplate.text, "compose")
                                .removePrefix("https://")
                                .removePrefix("http://")
                                .removePrefix("www.")
                        } else {
                            "github.com/search?q=compose"
                        }
                        AsciiLivePreviewLine(
                            previewText = "$dlgKw compose -> $dlgPreviewUrl",
                            isValid = engineForm.errors.isValid,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            AsciiButton("cancel", onEngineCancel)
                            AsciiButton("save", onEngineSave, enabled = engineForm.errors.isValid, primary = engineForm.errors.isValid)
                        }
                    }
                }
            }
        }
    }
}
