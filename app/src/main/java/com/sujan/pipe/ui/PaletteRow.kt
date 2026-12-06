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


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AsciiRaycastRow(
    item: com.sujan.pipe.domain.PaletteItem,
    isTop: Boolean,
    onExecute: () -> Unit,
    onOpenActionSheet: () -> Unit = {},
    onOpenAliasDialog: (() -> Unit)? = null,
    onSwipeRightSecondary: (() -> Unit)? = null,
    prefixes: PrefixConfig = PrefixConfig(),
    customAlias: String? = null,
    highlightQuery: String = "",
    isFolderExpanded: Boolean = false,
    expandedChildren: List<LocalFileItem> = emptyList(),
    onToggleFolderPeek: ((String) -> Unit)? = null,
    onOpenChildFile: ((LocalFileItem) -> Unit)? = null,
    onShareChildFile: ((LocalFileItem) -> Unit)? = null,
    onPreviewChildImage: ((LocalFileItem) -> Unit)? = null,
    onExecuteDirectNumber: (com.sujan.pipe.domain.PaletteItem.DirectNumberAction, DirectNumberPrimaryMode) -> Unit = { _, _ -> },
    onExecuteTimerAlarm: (com.sujan.pipe.domain.PaletteItem.TimerAlarmAction, Boolean) -> Unit = { _, _ -> },
    onResumeYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
) {
    val c = LocalAscii.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val rowBg = when {
        pressed || isTop -> c.surface
        else -> Color.Transparent
    }
    val pointer = if (isTop) ">" else " "

    val tagText: String
    val tagColor: Color
    val titleText: String
    val subtitleText: String
    val hasActionSheet: Boolean
    val folderPeekPath: String?

    when (item) {
        is com.sujan.pipe.domain.PaletteItem.DirectUrlAction -> {
            tagText = "url"
            tagColor = c.good
            titleText = "Open ${item.displayHost}"
            subtitleText = item.targetUrl
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.SystemSettingAction -> {
            tagText = "${prefixes.systemSettingsClean}:${item.shortcut.alias}"
            tagColor = if (item.shortcut.internalPipeSection != null) c.accent else c.accent2
            titleText = item.shortcut.title
            subtitleText = item.shortcut.subtitle
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.AppShortcutAction -> {
            val sc = item.shortcut
            tagText = "${prefixes.appsClean}:${sc.kind.badge}"
            tagColor = when (sc.kind) {
                AppShortcutKind.APP_PREFERENCES, AppShortcutKind.APP_SYSTEM_INFO -> c.accent2
                else -> c.accent
            }
            titleText = "${sc.appLabel} - ${sc.shortLabel}"
            subtitleText = sc.longLabel
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.DirectNumberAction -> {
            tagText = item.primaryMode.badge
            tagColor = c.good
            titleText = "${item.primaryMode.label}: +${item.normalizedWhatsAppDigits}"
            subtitleText = if (item.messageText.isNotBlank()) "msg: \"${item.messageText}\" - raw: ${item.rawPhone}" else "tap [wa], [wa.b], [call], or [...] for SMS / Save Contact"
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.TimerAlarmAction -> {
            tagText = if (item.isAlarm) "alm" else "tmr"
            tagColor = c.warn
            titleText = item.title
            subtitleText = item.subtitle
            hasActionSheet = false
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.CalculatorAction -> {
            tagText = "="
            tagColor = c.accent
            titleText = when {
                item.isValid -> "= ${item.formattedValue}"
                item.expression.isBlank() -> "Open T9 Calculator"
                else -> "! ${item.errorMessage ?: "invalid expression"}"
            }
            subtitleText = if (item.expression.isBlank()) {
                "tap or press RET to switch keyboard to T9 keypad"
            } else {
                "${PipeCalculator.prettifyExpression(item.expression)} â€¢ tap to open T9 keypad"
            }
            hasActionSheet = false
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.DictionaryAction -> {
            tagText = prefixes.dictionaryClean
            tagColor = c.accent2
            if (item.isSetupPrompt || item.entry == null) {
                titleText = item.setupTitle.ifEmpty { "Load Offline Dictionary File" }
                subtitleText = item.setupSubtitle
                hasActionSheet = false
            } else {
                val pos = if (item.entry.partOfSpeech.isNotBlank()) " (${item.entry.partOfSpeech})" else ""
                titleText = "${item.entry.word}$pos"
                subtitleText = item.entry.definition
                hasActionSheet = true
            }
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.ClipboardAction -> {
            tagText = prefixes.clipboardClean
            tagColor = c.accent3
            titleText = item.title
            subtitleText = item.subtitle
            hasActionSheet = false
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.AppAction -> {
            tagText = prefixes.appsClean
            tagColor = c.accent
            titleText = item.app.label
            subtitleText = item.app.packageName
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.ContactAction -> {
            tagText = prefixes.contactsClean
            tagColor = c.good
            titleText = item.contact.displayName
            subtitleText = item.contact.phoneNumber
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.FileAction -> {
            val f = item.file
            tagText = if (f.isDirectory) "d/" else "${prefixes.filesClean}."
            tagColor = if (f.isDirectory) c.warn else c.accent3
            titleText = f.name
            subtitleText = f.subtitleSummary
            hasActionSheet = true
            folderPeekPath = if (f.isDirectory) f.absolutePath else null
        }
        is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> {
            val bm = item.bookmark
            val bPre = prefixes.bookmarksClean
            tagText = when (bm.kind) {
                BookmarkKind.FOLDER -> "$bPre:d/"
                BookmarkKind.FILE -> "$bPre:f."
                BookmarkKind.LINK -> "$bPre:bm"
            }
            tagColor = when (bm.kind) {
                BookmarkKind.FOLDER -> c.warn
                BookmarkKind.FILE -> c.accent3
                BookmarkKind.LINK -> c.accent2
            }
            titleText = if (bm.alias.isNotBlank()) "${bm.title} (${bm.alias})" else bm.title
            subtitleText = if (bm.tags.isNotBlank()) "${bm.target} - ${bm.tags}" else bm.target
            hasActionSheet = true
            folderPeekPath = if (bm.kind == BookmarkKind.FOLDER) bm.target else null
        }
        is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction -> {
            val fb = item.bookmark
            tagText = prefixes.floccusClean
            tagColor = c.accent3
            if (item.isSetupPrompt || fb == null) {
                titleText = item.setupTitle
                subtitleText = item.setupSubtitle
                hasActionSheet = false
            } else {
                titleText = fb.title
                subtitleText = fb.subtitleDisplay
                hasActionSheet = true
            }
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.EngineAction -> {
            val eng = item.engine
            tagText = "${prefixes.pipesClean}:${eng.keyword}"
            tagColor = c.forRole(eng.colorRole)
            titleText = if (item.isHome) eng.name else "${eng.name}: \"${item.query}\""
            subtitleText = if (item.isHome) eng.homeUrl else item.targetUrl
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.HistoryAction -> {
            val h = item.entry
            tagText = prefixes.historyClean
            tagColor = c.accent2
            titleText = h.rawInput
            subtitleText = "-> ${h.engineName.lowercase()} (${h.resolvedUrl})"
            hasActionSheet = true
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction -> {
            val w = item.entry
            tagText = prefixes.youtubeHistoryClean
            tagColor = c.accent2
            if (item.isSetupPrompt || w == null) {
                titleText = item.setupTitle
                subtitleText = item.setupSubtitle
                hasActionSheet = false
            } else {
                titleText = w.title
                subtitleText = w.subtitleSummary()
                hasActionSheet = true
            }
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.QuickAddAction -> {
            tagText = item.kind.tag
            tagColor = when (item.kind) {
                QuickAddKind.CONTACT -> c.good
                QuickAddKind.BOOKMARK -> c.accent2
                QuickAddKind.PIPE -> c.accent
            }
            titleText = item.title
            subtitleText = item.subtitle
            hasActionSheet = false
            folderPeekPath = null
        }
        is com.sujan.pipe.domain.PaletteItem.QuickRemoveAction -> {
            tagText = "-del"
            tagColor = c.error
            titleText = item.displayTitle
            subtitleText = "tap or press RET to delete"
            hasActionSheet = false
            folderPeekPath = null
        }
    }

    val effectiveTitleText = if (!customAlias.isNullOrBlank()) "$titleText (@$customAlias)" else titleText
    val titleAnnotated = remember(effectiveTitleText, highlightQuery, c.fg, c.yellow) {
        buildFzfHighlightedText(
            text = effectiveTitleText,
            highlightQuery = highlightQuery,
            baseColor = c.fg,
            highlightColor = c.yellow,
        )
    }
    val subAnnotated = remember(subtitleText, highlightQuery, c.dim, c.cyan) {
        buildFzfHighlightedText(
            text = subtitleText,
            highlightQuery = highlightQuery,
            baseColor = c.dim,
            highlightColor = c.cyan,
        )
    }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .background(rowBg)
                .pointerInput(item.usageKey, onOpenAliasDialog, onSwipeRightSecondary) {
                    var accumX = 0f
                    var triggered = false
                    detectHorizontalDragGestures(
                        onDragStart = { accumX = 0f; triggered = false },
                        onDragEnd = { accumX = 0f; triggered = false },
                        onDragCancel = { accumX = 0f; triggered = false },
                        onHorizontalDrag = { change, dragAmount ->
                            accumX += dragAmount
                            if (!triggered && accumX <= -swipeThresholdPx && onOpenAliasDialog != null) {
                                triggered = true
                                change.consume()
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                onOpenAliasDialog()
                            } else if (!triggered && accumX >= swipeThresholdPx && onSwipeRightSecondary != null) {
                                triggered = true
                                change.consume()
                                runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                                onSwipeRightSecondary()
                            }
                        },
                    )
                }
                .combinedClickable(
                    interactionSource = src,
                    indication = null,
                    role = Role.Button,
                    onClick = onExecute,
                    onLongClick = {
                        if (hasActionSheet) onOpenActionSheet() else onExecute()
                    },
                )
                .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsciiText(
                text = "$pointer ",
                style = if (isTop) AsciiType.title else AsciiType.body,
                color = if (isTop) c.purple else c.dim,
            )

            AsciiKindBadge(
                tag = tagText,
                color = tagColor,
                inverted = false,
            )

            Spacer(Modifier.width(6.dp))

            when {
                item is com.sujan.pipe.domain.PaletteItem.ContactAction -> {
                    AsciiContactAvatar(contact = item.contact)
                }
                item is com.sujan.pipe.domain.PaletteItem.FileAction -> {
                    AsciiFileTypeBadge(
                        name = item.file.name,
                        isDirectory = item.file.isDirectory,
                        filePath = item.file.absolutePath,
                        isImageFile = item.file.isImageFile,
                        onImageClick = { onPreviewChildImage?.invoke(item.file) ?: onOpenActionSheet() },
                    )
                }
                item is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> {
                    if (item.bookmark.kind == BookmarkKind.LINK) {
                        AsciiFaviconBadge(
                            url = item.bookmark.target,
                            fallbackText = item.bookmark.alias.ifBlank { item.bookmark.title },
                            fallbackColor = c.cyan,
                        )
                    } else {
                        val targetName = item.bookmark.target.substringAfterLast('/').ifBlank { item.bookmark.title }
                        val lowerName = targetName.lowercase()
                        val isImg = item.bookmark.kind == BookmarkKind.FILE && (
                            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                                lowerName.endsWith(".png") || lowerName.endsWith(".webp") ||
                                lowerName.endsWith(".gif") || lowerName.endsWith(".bmp")
                            )
                        AsciiFileTypeBadge(
                            name = targetName,
                            isDirectory = item.bookmark.kind == BookmarkKind.FOLDER,
                            filePath = item.bookmark.target,
                            isImageFile = isImg,
                        )
                    }
                }
                item is com.sujan.pipe.domain.PaletteItem.EngineAction -> {
                    AsciiFaviconBadge(
                        url = item.engine.homeUrl,
                        fallbackText = item.engine.keyword,
                        fallbackColor = c.forRole(item.engine.colorRole),
                    )
                }
                item is com.sujan.pipe.domain.PaletteItem.DirectUrlAction -> {
                    AsciiFaviconBadge(
                        url = item.targetUrl,
                        fallbackText = item.displayHost.removePrefix("www."),
                        fallbackColor = c.green,
                    )
                }
                item is com.sujan.pipe.domain.PaletteItem.HistoryAction -> {
                    AsciiFaviconBadge(
                        url = item.entry.resolvedUrl,
                        fallbackText = item.entry.engineKeyword.ifBlank { item.entry.engineName },
                        fallbackColor = c.purple,
                    )
                }
                item is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction -> {
                    AsciiYouTubeThumbBadge(
                        thumbnailPath = item.entry?.thumbnailPath.orEmpty(),
                    )
                }
                item is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction -> {
                    val fb = item.bookmark
                    if (fb != null) {
                        AsciiFaviconBadge(
                            url = fb.url,
                            fallbackText = prefixes.floccusClean,
                            fallbackColor = c.accent3,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
            ) {
                AsciiText(
                    text = titleAnnotated,
                    style = if (isTop) AsciiType.title else AsciiType.body,
                    color = c.fg,
                    maxLines = 1,
                )
                AsciiText(
                    text = subAnnotated,
                    style = AsciiType.small,
                    color = c.dim,
                    maxLines = if (item is com.sujan.pipe.domain.PaletteItem.DictionaryAction) 2 else 1,
                )
            }

            if (folderPeekPath != null && onToggleFolderPeek != null) {
                AsciiButton(
                    label = if (isFolderExpanded) "-" else "+",
                    onClick = { onToggleFolderPeek(folderPeekPath) },
                    spokenLabel = "peek inside $titleText",
                )
            }



            if (isTop) {
                AsciiText(
                    text = "*1",
                    style = AsciiType.title,
                    color = c.yellow,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            if (item is com.sujan.pipe.domain.PaletteItem.DirectNumberAction) {
                AsciiButton(
                    label = "wa",
                    onClick = { onExecuteDirectNumber(item, DirectNumberPrimaryMode.WHATSAPP_PERSONAL) },
                    primary = isTop && item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL,
                )
                AsciiButton(
                    label = "wa.b",
                    onClick = { onExecuteDirectNumber(item, DirectNumberPrimaryMode.WHATSAPP_BUSINESS) },
                    primary = isTop && item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_BUSINESS,
                )
                AsciiButton(
                    label = "call",
                    onClick = { onExecuteDirectNumber(item, DirectNumberPrimaryMode.CALL) },
                    primary = isTop && item.primaryMode == DirectNumberPrimaryMode.CALL,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.TimerAlarmAction) {
                AsciiButton(
                    label = "ui",
                    onClick = { onExecuteTimerAlarm(item, false) },
                )
                AsciiButton(
                    label = "start",
                    onClick = { onExecuteTimerAlarm(item, true) },
                    primary = isTop,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction && item.entry != null && item.entry.hasResumePosition) {
                AsciiButton(
                    label = "res",
                    onClick = { onResumeYouTubeWatch(item.entry) },
                    primary = isTop,
                    spokenLabel = "resume at ${item.entry.formattedPosition}",
                )
            }

            if (hasActionSheet) {
                AsciiButton(
                    label = "...",
                    onClick = onOpenActionSheet,
                    spokenLabel = "more actions for $titleText",
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction && item.isSetupPrompt) {
                AsciiButton(
                    label = "setup",
                    onClick = onExecute,
                    primary = true,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction && item.isSetupPrompt) {
                AsciiButton(
                    label = "setup",
                    onClick = onExecute,
                    primary = true,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.CalculatorAction) {
                AsciiButton(
                    label = "t9",
                    onClick = onExecute,
                    primary = true,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.DictionaryAction && item.isSetupPrompt) {
                AsciiButton(
                    label = "load",
                    onClick = onExecute,
                    primary = true,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.ClipboardAction) {
                AsciiButton(
                    label = "run",
                    onClick = onExecute,
                    primary = isTop,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.QuickAddAction) {
                AsciiButton(
                    label = if (item.isReadyToCommit) "save" else "form",
                    onClick = onExecute,
                    primary = item.isReadyToCommit,
                )
            } else if (item is com.sujan.pipe.domain.PaletteItem.QuickRemoveAction) {
                AsciiButton(
                    label = "del",
                    onClick = onExecute,
                    primary = true,
                )
            }
        }

        if (isFolderExpanded && folderPeekPath != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(start = 28.dp, end = 6.dp, top = 2.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (expandedChildren.isEmpty()) {
                    AsciiText(
                        text = "`-- (empty folder)",
                        style = AsciiType.small,
                        color = c.dim,
                    )
                } else {
                    val visibleChildren = expandedChildren.take(8)
                    visibleChildren.forEachIndexed { childIdx, child ->
                        val branchPrefix = if (childIdx == visibleChildren.lastIndex) "`-- " else "|-- "
                        val childBaseCol = if (child.isDirectory) c.warn else c.fg
                        val childHighlighted = remember(child.name, highlightQuery, childBaseCol, c.accent) {
                            buildFzfHighlightedText(
                                text = "$branchPrefix${child.name}",
                                highlightQuery = highlightQuery,
                                baseColor = childBaseCol,
                                highlightColor = c.accent,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onOpenChildFile?.invoke(child) },
                                )
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsciiFileTypeBadge(
                                name = child.name,
                                isDirectory = child.isDirectory,
                                filePath = child.absolutePath,
                                isImageFile = child.isImageFile,
                                onImageClick = { onPreviewChildImage?.invoke(child) },
                            )
                            AsciiText(
                                text = childHighlighted,
                                style = AsciiType.small,
                                color = childBaseCol,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            if (!child.isDirectory && onShareChildFile != null) {
                                AsciiButton(
                                    label = "shr",
                                    onClick = { onShareChildFile(child) },
                                    spokenLabel = "share ${child.name}",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
