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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.sp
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
import com.sujan.pipe.ui.ascii.NerdGlyph
import com.sujan.pipe.ui.ascii.NerdIcon
import com.sujan.pipe.ui.ascii.inferButtonIconSpec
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


@Composable
fun AsciiSheetActionRow(
    tag: String,
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    isPrimary: Boolean = false,
) {
    val c = LocalAscii.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val ink = when {
        isDestructive -> c.error
        isPrimary -> c.accent
        else -> c.fg
    }
    val iconInk = when {
        pressed -> c.bg
        isDestructive -> c.error
        isPrimary -> c.accent
        else -> c.cyan
    }
    val glyph = remember(tag, label) {
        inferButtonIconSpec(tag).leadingIcon
            ?: inferButtonIconSpec(label).leadingIcon
            ?: NerdGlyph.OPEN
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .background(if (pressed) ink else if (isPrimary) c.surface else Color.Transparent)
            .drawBehind {
                if (isPrimary && !pressed) {
                    drawRect(
                        color = c.accent,
                        topLeft = Offset.Zero,
                        size = Size(2.5.dp.toPx(), size.height),
                    )
                }
            }
            .clickable(
                interactionSource = src,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            NerdIcon(
                glyph = glyph,
                tint = iconInk,
                size = 16.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        AsciiText(
            text = label,
            style = if (isPrimary) AsciiType.title else AsciiType.body,
            color = if (pressed) c.bg else ink,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun AsciiResultActionSheet(
    item: com.sujan.pipe.domain.PaletteItem,
    currentAlias: String? = null,
    onSetAliasClick: () -> Unit = {},
    canDeleteEngine: Boolean,
    onDismiss: () -> Unit,
    onPrimaryExecute: () -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit = {},
    onExecuteDirectNumber: (com.sujan.pipe.domain.PaletteItem.DirectNumberAction, DirectNumberPrimaryMode) -> Unit = { _, _ -> },
    onInsertCalendarEvent: (ParsedCalendarEvent, Boolean) -> Unit = { _, _ -> },
    onScopeFolder: (String) -> Unit,
    onBookmarkFile: (LocalFileItem) -> Unit,
    onShareFile: (LocalFileItem) -> Unit,
    onPreviewImage: (LocalFileItem) -> Unit,
    onEditBookmark: (PipeBookmark) -> Unit,
    onDeleteBookmark: (PipeBookmark) -> Unit,
    onEditEngine: (SearchEngine) -> Unit,
    onDeleteEngine: (SearchEngine) -> Unit,
    onDeleteHistory: (SearchHistoryEntry) -> Unit = {},
    onResumeYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
    onPlayFromStartYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
    onSearchYouTubeChannel: (String) -> Unit = {},
    onBookmarkYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
    onDeleteYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
    onBookmarkFloccusBookmark: (FloccusBookmarkItem) -> Unit = {},
    onAppInfoInstalledApp: (InstalledAppItem) -> Unit = {},
    onUninstallInstalledApp: (InstalledAppItem) -> Unit = {},
    onCopyText: (String) -> Unit,
    prefixes: PrefixConfig = PrefixConfig(),
) {
    val c = LocalAscii.current
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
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
                when (item) {
                    is com.sujan.pipe.domain.PaletteItem.DirectNumberAction -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge(item.primaryMode.badge, c.good)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText("+${item.normalizedWhatsAppDigits}", style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText("raw: ${item.rawPhone}", style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("wa", "Open in WhatsApp (Personal)", { onExecuteDirectNumber(item, DirectNumberPrimaryMode.WHATSAPP_PERSONAL) }, isPrimary = item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL)
                        AsciiSheetActionRow("wa.b", "Open in WhatsApp Business", { onExecuteDirectNumber(item, DirectNumberPrimaryMode.WHATSAPP_BUSINESS) }, isPrimary = item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_BUSINESS)
                        AsciiSheetActionRow("call", "Dial ${item.rawPhone}", { onExecuteDirectNumber(item, DirectNumberPrimaryMode.CALL) })
                        AsciiSheetActionRow("sms", "Send SMS to ${item.rawPhone}", { onExecuteDirectNumber(item, DirectNumberPrimaryMode.SMS) })
                        AsciiSheetActionRow("copy", "Copy phone number", { onCopyText(item.rawPhone) })
                    }

                    is com.sujan.pipe.domain.PaletteItem.DirectUrlAction -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge("url", c.good)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(item.displayHost, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(item.targetUrl, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("open", "Open ${item.targetUrl}", onPrimaryExecute, isPrimary = true)
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("copy", "Copy clean URL", { onCopyText(QueryRouter.stripTrackingParams(item.targetUrl)) })
                    }

                    is com.sujan.pipe.domain.PaletteItem.DictionaryAction -> {
                        val entry = item.entry
                        if (entry != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge(prefixes.dictionaryClean, c.accent2)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText("${entry.word} (${entry.partOfSpeech})", style = AsciiType.title, color = c.fg, maxLines = 1)
                                        AsciiText(entry.definition, style = AsciiType.small, color = c.dim, maxLines = 2)
                                    }
                                }
                                AsciiButton("x", onDismiss)
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            AsciiSheetActionRow("view", "View full definition card", onPrimaryExecute, isPrimary = true)
                            AsciiSheetActionRow("copy", "Copy definition", { onCopyText("${entry.word} (${entry.partOfSpeech}): ${entry.definition}") })
                        } else {
                            AsciiButton("close", onDismiss)
                        }
                    }

                    is com.sujan.pipe.domain.PaletteItem.ContactAction -> {
                        val contact = item.contact
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge(prefixes.contactsClean, c.good)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(contact.displayName, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(contact.phoneNumber, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("call", "Call ${contact.phoneNumber}", { onCallContact(contact) }, isPrimary = true)
                        AsciiSheetActionRow("sms", "Send SMS to ${contact.displayName}", { onSmsContact(contact) })
                        AsciiSheetActionRow("wa", "Message on WhatsApp (Personal)", { onWhatsAppContact(contact) })
                        AsciiSheetActionRow("wa.b", "Message on WhatsApp Business", { onWhatsAppBusinessContact(contact) })
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("copy", "Copy phone number", { onCopyText(contact.phoneNumber) })
                    }

                    is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> {
                        val bm = item.bookmark
                        val bPre = prefixes.bookmarksClean
                        val tag = when (bm.kind) {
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
                                AsciiKindBadge(tag, c.accent2)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText("${bm.title} (${bm.alias})", style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(bm.target, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("open", "Open ${bm.title}", onPrimaryExecute, isPrimary = true)
                        if (bm.kind == BookmarkKind.FOLDER && bm.alias.isNotBlank()) {
                            AsciiSheetActionRow("ls", "Scope inside folder ($bPre ${bm.alias})", { onScopeFolder("$bPre ${bm.alias}") })
                        }
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("edit", "Edit bookmark", { onEditBookmark(bm) })
                        AsciiSheetActionRow("copy", "Copy target URL / path", { onCopyText(bm.target) })
                        AsciiSheetActionRow("delete", "Delete bookmark", { onDeleteBookmark(bm) }, isDestructive = true)
                    }

                    is com.sujan.pipe.domain.PaletteItem.FileAction -> {
                        val f = item.file
                        val fPre = prefixes.filesClean
                        val tag = if (f.isDirectory) "d/" else "$fPre."
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge(tag, if (f.isDirectory) c.warn else c.accent3)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(f.name, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(f.subtitleSummary, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("open", "Open ${f.name}", onPrimaryExecute, isPrimary = true)
                        if (f.isDirectory) {
                            AsciiSheetActionRow("ls", "Filter inside folder ($fPre ${f.name})", { onScopeFolder("$fPre ${f.name}") })
                        }
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("bookmark", "Save as bookmark", { onBookmarkFile(f) })
                        if (!f.isDirectory) {
                            AsciiSheetActionRow("share", "Share file", { onShareFile(f) })
                        }
                        if (f.isImageFile) {
                            AsciiSheetActionRow("preview", "Preview image", { onPreviewImage(f) })
                        }
                        AsciiSheetActionRow("copy", "Copy full path", { onCopyText(f.absolutePath) })
                    }

                    is com.sujan.pipe.domain.PaletteItem.EngineAction -> {
                        val eng = item.engine
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge("${prefixes.pipesClean}:${eng.keyword}", c.forRole(eng.colorRole))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(eng.name, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(eng.urlTemplate, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow(
                            tag = "open",
                            label = if (item.isHome) "Open ${eng.name} home" else "Pipe \"${item.query}\" to ${eng.name}",
                            onClick = onPrimaryExecute,
                            isPrimary = true,
                        )
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("edit", "Edit search pipe", { onEditEngine(eng) })
                        if (canDeleteEngine) {
                            AsciiSheetActionRow("delete", "Delete search pipe", { onDeleteEngine(eng) }, isDestructive = true)
                        }
                    }

                    is com.sujan.pipe.domain.PaletteItem.AppAction -> {
                        val app = item.app
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge(prefixes.appsClean, c.accent)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(app.label, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(app.packageName, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        AsciiSheetActionRow("open", "Launch ${app.label}", onPrimaryExecute, isPrimary = true)
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("info", "Open Android App Info", { onAppInfoInstalledApp(app) })
                        AsciiSheetActionRow("copy", "Copy package name", { onCopyText(app.packageName) })
                        AsciiSheetActionRow("uninstall", "Uninstall ${app.label}", { onUninstallInstalledApp(app) }, isDestructive = true)
                    }

                    is com.sujan.pipe.domain.PaletteItem.AppShortcutAction -> {
                        val sc = item.shortcut
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge("${prefixes.appsClean}:${sc.kind.badge}", c.accent2)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText("${sc.appLabel} - ${sc.shortLabel}", style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(sc.longLabel, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("open", "Launch ${sc.shortLabel}", onPrimaryExecute, isPrimary = true)
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("info", "Open ${sc.appLabel} App Info", {
                            onAppInfoInstalledApp(InstalledAppItem(sc.appLabel, sc.packageName))
                        })
                        AsciiSheetActionRow("copy", "Copy package (${sc.packageName})", { onCopyText(sc.packageName) })
                    }

                    is com.sujan.pipe.domain.PaletteItem.SystemSettingAction -> {
                        val sc = item.shortcut
                        val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge("${prefixes.systemSettingsClean}:${sc.alias}", if (sc.internalPipeSection != null) c.accent else c.accent2)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(sc.title, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(sc.subtitle, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("open", "Open ${sc.title}", onPrimaryExecute, isPrimary = true)
                        AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                        AsciiSheetActionRow("copy", "Copy command (${prefixes.systemSettingsClean} ${sc.alias})", {
                            onCopyText("${prefixes.systemSettingsClean} ${sc.alias}")
                        })
                    }

                    is com.sujan.pipe.domain.PaletteItem.HistoryAction -> {
                        val h = item.entry
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge(prefixes.historyClean, c.accent2)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(h.rawInput, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(h.resolvedUrl, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("open", "Re-run \"${h.rawInput}\"", onPrimaryExecute, isPrimary = true)
                        AsciiSheetActionRow("copy", "Copy query text", { onCopyText(h.rawInput) })
                        AsciiSheetActionRow("delete", "Delete from history", { onDeleteHistory(h) }, isDestructive = true)
                    }

                    is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction -> {
                        val w = item.entry
                        if (w != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge(prefixes.youtubeHistoryClean, c.accent2)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText(w.title, style = AsciiType.title, color = c.fg, maxLines = 2)
                                        AsciiText(w.subtitleSummary(), style = AsciiType.small, color = c.dim, maxLines = 1)
                                    }
                                }
                                AsciiButton("x", onDismiss)
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            if (w.hasResumePosition) {
                                AsciiSheetActionRow("res", "Resume at ${w.formattedPosition}", { onResumeYouTubeWatch(w) }, isPrimary = true)
                                AsciiSheetActionRow("play", "Play from start (0:00)", { onPlayFromStartYouTubeWatch(w) })
                            } else {
                                AsciiSheetActionRow("play", "Open video on YouTube", onPrimaryExecute, isPrimary = true)
                            }
                            if (w.channel.isNotBlank()) {
                                AsciiSheetActionRow("ch", "Search channel: ${w.channel}", { onSearchYouTubeChannel(w.channel) })
                            }
                            AsciiSheetActionRow("bm", "Save video as Pipe bookmark", { onBookmarkYouTubeWatch(w) })
                            val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                            AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                            AsciiSheetActionRow("copy", "Copy YouTube URL", { onCopyText(w.watchUrl) })
                            AsciiSheetActionRow("delete", "Remove from offline YT history", { onDeleteYouTubeWatch(w) }, isDestructive = true)
                        } else {
                            AsciiButton("close", onDismiss)
                        }
                    }

                    is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction -> {
                        val fb = item.bookmark
                        if (fb != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AsciiKindBadge(prefixes.floccusClean, c.accent3)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        AsciiText(fb.title, style = AsciiType.title, color = c.fg, maxLines = 2)
                                        AsciiText(fb.subtitleDisplay, style = AsciiType.small, color = c.dim, maxLines = 1)
                                    }
                                }
                                AsciiButton("x", onDismiss)
                            }
                            AsciiRule(glyph = "-", color = c.border)
                            AsciiSheetActionRow("open", "Open ${fb.title}", onPrimaryExecute, isPrimary = true)
                            AsciiSheetActionRow("bm", "Save as Pipe bookmark (with ${prefixes.bookmarksClean} alias)", { onBookmarkFloccusBookmark(fb) })
                            val aliasLabel = if (!currentAlias.isNullOrBlank()) "Edit alias (@$currentAlias)" else "Set quick alias (@...)"
                            AsciiSheetActionRow("alias", aliasLabel, onSetAliasClick)
                            AsciiSheetActionRow("copy", "Copy bookmark URL", { onCopyText(fb.url) })
                        } else {
                            AsciiButton("close", onDismiss)
                        }
                    }

                    is com.sujan.pipe.domain.PaletteItem.CalendarEventAction -> {
                        val ev = item.event
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsciiKindBadge("cal", c.good)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    AsciiText(ev.title, style = AsciiType.title, color = c.fg, maxLines = 1)
                                    AsciiText(ev.formattedWhen, style = AsciiType.small, color = c.dim, maxLines = 1)
                                }
                            }
                            AsciiButton("x", onDismiss)
                        }
                        AsciiRule(glyph = "-", color = c.border)
                        AsciiSheetActionRow("cal", "Create in Google Calendar", { onInsertCalendarEvent(ev, true) }, isPrimary = true)
                        AsciiSheetActionRow("open", "Create in Default Calendar", { onInsertCalendarEvent(ev, false) })
                        val toggled = ev.withAllDayToggled()
                        AsciiSheetActionRow(
                            "ui",
                            if (ev.isAllDay) "Create as Timed Event (9:00 AM)" else "Create as All-Day Event",
                            { onInsertCalendarEvent(toggled, true) },
                        )
                        AsciiSheetActionRow("copy", "Copy event summary", { onCopyText(ev.summaryLine()) })
                    }

                    else -> {
                        AsciiButton("close", onDismiss)
                    }
                }
            }
        }
    }
}
