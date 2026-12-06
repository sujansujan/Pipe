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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.sujan.pipe.data.DeviceIntegrationManager
import com.sujan.pipe.data.FloccusBookmarkManager
import com.sujan.pipe.data.OfflineDictionaryManager
import com.sujan.pipe.data.OfflineYouTubeHistoryManager
import com.sujan.pipe.data.PipeRepository
import com.sujan.pipe.service.YouTubeWatchListenerService
import com.sujan.pipe.domain.ClipActionKind
import com.sujan.pipe.domain.DirectNumberPrimaryMode
import com.sujan.pipe.domain.PaletteItem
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
import com.sujan.pipe.ui.AsciiYouTubeThumbBadge
import com.sujan.pipe.ui.QuickAddInlineCard
import com.sujan.pipe.ui.ascii.AsciiButton
import com.sujan.pipe.ui.ascii.AsciiText
import com.sujan.pipe.ui.ascii.AsciiTextField
import com.sujan.pipe.ui.ascii.AsciiType
import com.sujan.pipe.ui.ascii.LocalAscii
import com.sujan.pipe.ui.ascii.PipeTheme
import com.sujan.pipe.ui.ascii.ThemeMode
import com.sujan.pipe.ui.buildFzfHighlightedText
import com.sujan.pipe.ui.extractAliasTargetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun SleekOverlayRow(
    item: PaletteItem,
    isTop: Boolean,
    highlightBg: Color,
    highlightQuery: String,
    prefixes: PrefixConfig,
    customAlias: String? = null,
    expandedFolderPath: String?,
    expandedFolderChildren: List<LocalFileItem>,
    onExecute: () -> Unit,
    onOpenAliasEditor: (() -> Unit)? = null,
    onSwipeRightSecondary: (() -> Unit)? = null,
    onToggleFolderPeek: (String) -> Unit,
    onOpenChildFile: (LocalFileItem) -> Unit,
    onShareFile: (LocalFileItem) -> Unit,
    onPreviewImage: (LocalFileItem) -> Unit,
    onBookmarkFile: (LocalFileItem) -> Unit,
    onEditBookmark: ((PipeBookmark) -> Unit)? = null,
    onEditEngine: ((SearchEngine) -> Unit)? = null,
    onDeleteBookmark: ((PipeBookmark) -> Unit)? = null,
    onDeleteEngine: ((SearchEngine) -> Unit)? = null,
    onAppInfo: (String) -> Unit = {},
    onUninstallApp: (String) -> Unit = {},
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit = {},
    onDirectWhatsAppPersonal: (String, String) -> Unit = { _, _ -> },
    onDirectWhatsAppBusiness: (String, String) -> Unit = { _, _ -> },
    onDirectDial: (String) -> Unit = {},
    onDirectSms: (String) -> Unit = {},
    onDirectSaveContact: (String) -> Unit = {},
    onOpenTimerAlarmClockUi: (PaletteItem.TimerAlarmAction) -> Unit = {},
    onResumeYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
    onDeleteYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val rowShape = RoundedCornerShape(8.dp)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 52.dp.toPx() } }
    val rowBg = when {
        pressed || isTop -> highlightBg
        else -> Color.Transparent
    }
    val ptr = if (isTop) ">" else " "
    val aliasSuffix = if (!customAlias.isNullOrBlank()) " (@$customAlias)" else ""
    val swipeMod = Modifier.pointerInput(item.usageKey, onOpenAliasEditor, onSwipeRightSecondary) {
        var accumX = 0f
        var triggered = false
        detectHorizontalDragGestures(
            onDragStart = { accumX = 0f; triggered = false },
            onDragEnd = { accumX = 0f; triggered = false },
            onDragCancel = { accumX = 0f; triggered = false },
            onHorizontalDrag = { change, dragAmount ->
                accumX += dragAmount
                if (!triggered && accumX <= -swipeThresholdPx && onOpenAliasEditor != null) {
                    triggered = true
                    change.consume()
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    onOpenAliasEditor()
                } else if (!triggered && accumX >= swipeThresholdPx && onSwipeRightSecondary != null) {
                    triggered = true
                    change.consume()
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    onSwipeRightSecondary()
                }
            },
        )
    }

    Box(modifier = Modifier.fillMaxWidth().then(swipeMod)) {
    when (item) {
        is PaletteItem.DirectUrlAction -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                AsciiFaviconBadge(url = item.targetUrl, fallbackText = item.displayHost.removePrefix("www."), fallbackColor = c.green)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText("Open ${item.displayHost}$aliasSuffix", style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(item.targetUrl, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
            }
        }

        is PaletteItem.SystemSettingAction -> {
            val sc = item.shortcut
            val dispTitle = "${sc.title}$aliasSuffix"
            val titleAnn = remember(dispTitle, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(dispTitle, highlightQuery, c.fg, c.yellow)
            }
            val badgeCol = if (sc.internalPipeSection != null) c.accent else c.accent2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${prefixes.systemSettingsClean}:${sc.alias}] ", style = AsciiType.small, color = badgeCol)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(sc.subtitle, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
            }
        }

        is PaletteItem.AppShortcutAction -> {
            val sc = item.shortcut
            val dispTitle = "${sc.appLabel} - ${sc.shortLabel}$aliasSuffix"
            val titleAnn = remember(dispTitle, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(dispTitle, highlightQuery, c.fg, c.yellow)
            }
            val badgeCol = when (sc.kind) {
                AppShortcutKind.APP_PREFERENCES, AppShortcutKind.APP_SYSTEM_INFO -> c.accent2
                else -> c.accent
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${prefixes.appsClean}:${sc.kind.badge}] ", style = AsciiType.small, color = badgeCol)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(sc.longLabel, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
            }
        }

        is PaletteItem.DirectNumberAction -> {
            val titleText = "${item.primaryMode.label}: +${item.normalizedWhatsAppDigits}"
            val subText = if (item.messageText.isNotBlank()) "msg: \"${item.messageText}\" - raw: ${item.rawPhone}" else "choose [wa], [wa.b], [call], [sms], or [+c]"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${item.primaryMode.badge}] ", style = AsciiType.small, color = c.good)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleText, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(subText, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                AsciiButton("wa", { onDirectWhatsAppPersonal(item.normalizedWhatsAppDigits, item.messageText) }, primary = isTop && item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL)
                AsciiButton("wa.b", { onDirectWhatsAppBusiness(item.normalizedWhatsAppDigits, item.messageText) }, primary = isTop && item.primaryMode == DirectNumberPrimaryMode.WHATSAPP_BUSINESS)
                AsciiButton("call", { onDirectDial(item.rawPhone) }, primary = isTop && item.primaryMode == DirectNumberPrimaryMode.CALL)
                AsciiButton("+c", { onDirectSaveContact(item.rawPhone) })
            }
        }

        is PaletteItem.TimerAlarmAction -> {
            val badge = if (item.isAlarm) "alm" else "tmr"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [$badge] ", style = AsciiType.small, color = c.warn)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(item.title, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(item.subtitle, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                AsciiButton("ui", { onOpenTimerAlarmClockUi(item) })
                AsciiButton("start", onExecute, primary = isTop)
            }
        }

        is PaletteItem.DictionaryAction -> {
            val d = item.entry
            val titleText = if (item.isSetupPrompt || d == null) {
                "Link Offline Dictionary (.tsv / .json / .gz)"
            } else {
                "${d.word} (${d.partOfSpeech})"
            }
            val subText = if (item.isSetupPrompt || d == null) {
                "tap to open Settings & select downloaded dictionary file"
            } else {
                d.definition
            }
            val titleAnn = remember(titleText, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(titleText, highlightQuery, c.fg, c.yellow)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${prefixes.dictionaryClean}] ", style = AsciiType.small, color = c.accent3)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(subText, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                if (d != null) {
                    AsciiButton("cp", { clipboard.setText(AnnotatedString("${d.word}: ${d.definition}")) })
                }
            }
        }

        is PaletteItem.ClipboardAction -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${prefixes.clipboardClean}] ", style = AsciiType.small, color = c.cyan)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(item.title, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(item.subtitle, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                AsciiButton("run", onExecute, primary = isTop)
            }
        }

        is PaletteItem.ContactAction -> {
            val contact = item.contact
            val pref = item.preferredAction
            val dispName = "${contact.displayName}$aliasSuffix"
            val titleAnn = remember(dispName, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(dispName, highlightQuery, c.fg, c.yellow)
            }
            val subAnn = remember(contact.phoneNumber, highlightQuery, pressed, c.dim, c.accent2, c.bg) {
                buildFzfHighlightedText(contact.phoneNumber, highlightQuery, c.dim, c.cyan)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = c.good)
                AsciiContactAvatar(contact = contact)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(subAnn, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                AsciiButton("call", { onCallContact(contact) }, primary = isTop && pref == ContactQuickAction.CALL)
                AsciiButton("sms", { onSmsContact(contact) }, primary = isTop && pref == ContactQuickAction.SMS)
                AsciiButton("wa", { onWhatsAppContact(contact) }, primary = isTop && pref == ContactQuickAction.WHATSAPP)
                AsciiButton("wa.b", { onWhatsAppBusinessContact(contact) }, primary = isTop && pref == ContactQuickAction.WHATSAPP_BUSINESS)
            }
        }

        is PaletteItem.FileAction -> {
            val f = item.file
            val isExpanded = f.isDirectory && expandedFolderPath == f.absolutePath
            val dispName = "${f.name}$aliasSuffix"
            val titleAnn = remember(dispName, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(dispName, highlightQuery, c.fg, c.yellow)
            }
            val subText = f.subtitleSummary
            val subAnn = remember(subText, highlightQuery, pressed, c.dim, c.accent2, c.bg) {
                buildFzfHighlightedText(subText, highlightQuery, c.dim, c.cyan)
            }
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .clip(rowShape)
                        .background(rowBg, rowShape)
                        .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsciiText(
                        text = "$ptr ",
                        style = AsciiType.small,
                        color = if (isTop) c.purple else c.dim,
                    )
                    AsciiFileTypeBadge(
                        name = f.name,
                        isDirectory = f.isDirectory,
                        filePath = f.absolutePath,
                        isImageFile = f.isImageFile,
                        onImageClick = { onPreviewImage(f) },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AsciiText(
                            text = titleAnn,
                            style = if (isTop) AsciiType.title else AsciiType.body,
                            color = c.fg,
                            maxLines = 1,
                        )
                        AsciiText(
                            text = subAnn,
                            style = AsciiType.small,
                            color = c.dim,
                            maxLines = 1,
                        )
                    }
                    if (f.isImageFile) {
                        AsciiButton("view", { onPreviewImage(f) })
                    }
                    if (!f.isDirectory) {
                        AsciiButton("shr", { onShareFile(f) })
                    }
                    AsciiButton("cp", { clipboard.setText(AnnotatedString(f.absolutePath)) })
                    AsciiButton("+bm", { onBookmarkFile(f) })
                    if (f.isDirectory) {
                        AsciiButton(
                            label = if (isExpanded) "-" else "+",
                            onClick = { onToggleFolderPeek(f.absolutePath) },
                            spokenLabel = "peek inside ${f.name}",
                        )
                    }
                }
                if (isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, top = 2.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (expandedFolderChildren.isEmpty()) {
                            AsciiText("`-- (empty folder)", style = AsciiType.small, color = c.dim)
                        } else {
                            expandedFolderChildren.take(8).forEach { child ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 36.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onOpenChildFile(child) },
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
                                        onImageClick = { onPreviewImage(child) },
                                    )
                                    AsciiText(
                                        text = "|-- ${child.name}",
                                        style = AsciiType.small,
                                        color = if (child.isDirectory) c.warn else c.fg,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!child.isDirectory) {
                                        AsciiButton("shr", { onShareFile(child) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        is PaletteItem.CalculatorAction -> {
            val titleText = when {
                item.isValid -> "= ${item.formattedValue}"
                item.expression.isBlank() -> "Open T9 Calculator"
                else -> "! ${item.errorMessage ?: "invalid expression"}"
            }
            val subText = if (item.expression.isBlank()) {
                "tap or press RET to switch keyboard to T9 keypad"
            } else {
                "${com.sujan.pipe.domain.PipeCalculator.prettifyExpression(item.expression)} â€¢ tap to open T9 pad"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                AsciiText("[=] ", style = AsciiType.small, color = c.accent)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleText, style = AsciiType.title, color = if (item.isValid) c.good else c.fg, maxLines = 1)
                    AsciiText(subText, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                if (item.isValid) {
                    AsciiButton("cp", { clipboard.setText(AnnotatedString(item.plainValue)) })
                }
                AsciiButton("t9", onExecute, primary = true)
            }
        }

        is PaletteItem.FloccusBookmarkAction -> {
            val fb = item.bookmark
            val titleText = if (item.isSetupPrompt || fb == null) item.setupTitle else "${fb.title}$aliasSuffix"
            val subText = if (item.isSetupPrompt || fb == null) item.setupSubtitle else fb.subtitleDisplay
            val titleAnn = remember(titleText, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(titleText, highlightQuery, c.fg, c.yellow)
            }
            val subAnn = remember(subText, highlightQuery, pressed, c.dim, c.cyan, c.bg) {
                buildFzfHighlightedText(subText, highlightQuery, c.dim, c.cyan)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                if (fb != null) {
                    AsciiFaviconBadge(url = fb.url, fallbackText = prefixes.floccusClean, fallbackColor = c.accent3)
                } else {
                    AsciiText("[${prefixes.floccusClean}] ", style = AsciiType.small, color = c.accent3)
                }
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(subAnn, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                if (fb != null) {
                    AsciiButton("cp", { clipboard.setText(AnnotatedString(fb.url)) })
                } else {
                    AsciiButton("set", onExecute, primary = true)
                }
            }
        }

        is PaletteItem.BookmarkAction -> {
            val bm = item.bookmark
            val isExpanded = bm.kind == BookmarkKind.FOLDER && expandedFolderPath == bm.target
            val baseTitle = if (bm.alias.isNotBlank()) "${bm.title} (${bm.alias})" else bm.title
            val rawTitle = "$baseTitle$aliasSuffix"
            val titleAnn = remember(rawTitle, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(rawTitle, highlightQuery, c.fg, c.yellow)
            }
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .clip(rowShape)
                        .background(rowBg, rowShape)
                        .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val bPre = prefixes.bookmarksClean
                    val badge = when (bm.kind) {
                        BookmarkKind.FOLDER -> "[$bPre:d/]"
                        BookmarkKind.FILE -> "[$bPre:f.]"
                        BookmarkKind.LINK -> "[$bPre:bm]"
                    }
                    AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                    if (bm.kind == BookmarkKind.LINK) {
                        AsciiFaviconBadge(url = bm.target, fallbackText = bm.alias.ifBlank { bm.title }, fallbackColor = c.cyan)
                    } else {
                        AsciiFileTypeBadge(
                            name = bm.target.substringAfterLast('/').ifBlank { bm.title },
                            isDirectory = bm.kind == BookmarkKind.FOLDER,
                            filePath = bm.target,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AsciiText(
                            text = titleAnn,
                            style = if (isTop) AsciiType.title else AsciiType.body,
                            color = c.fg,
                            maxLines = 1,
                        )
                        if (bm.tags.isNotBlank()) {
                            AsciiText(text = bm.tags, style = AsciiType.small, color = c.accent, maxLines = 1)
                        }
                    }
                    if (bm.kind == BookmarkKind.FOLDER) {
                        AsciiButton(
                            label = if (isExpanded) "-" else "+",
                            onClick = { onToggleFolderPeek(bm.target) },
                            spokenLabel = "peek inside ${bm.title}",
                        )
                    }
                    if (onEditBookmark != null) {
                        AsciiButton("edit", { onEditBookmark(bm) })
                    }
                    if (onDeleteBookmark != null) {
                        AsciiButton("x", { onDeleteBookmark(bm) })
                    }
                }
                if (isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, top = 2.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        expandedFolderChildren.take(8).forEach { child ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onOpenChildFile(child) },
                                    )
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiText(
                                    text = "|-- ${child.name}",
                                    style = AsciiType.small,
                                    color = if (child.isDirectory) c.warn else c.fg,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!child.isDirectory) {
                                    AsciiButton("shr", { onShareFile(child) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feature #7: App Management Actions (`[@+]`, `[info]`, and `[unin]`) directly on App rows in the simple overlay!
        is PaletteItem.AppAction -> {
            val app = item.app
            val dispLabel = "${app.label}$aliasSuffix"
            val titleAnn = remember(dispLabel, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(dispLabel, highlightQuery, c.fg, c.yellow)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${prefixes.appsClean}] ", style = AsciiType.small, color = c.accent)
                AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1, modifier = Modifier.weight(1f))
                AsciiButton("info", { onAppInfo(app.packageName) }, spokenLabel = "app info for ${app.label}")
                AsciiButton("unin", { onUninstallApp(app.packageName) }, spokenLabel = "uninstall ${app.label}")
            }
        }

        is PaletteItem.EngineAction -> {
            val eng = item.engine
            val desc = (if (item.isHome) "${eng.name} (open home)" else "${eng.name}: \"${item.query}\"") + aliasSuffix
            val titleAnn = remember(desc, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(desc, highlightQuery, c.fg, c.yellow)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                AsciiFaviconBadge(url = eng.homeUrl, fallbackText = eng.keyword, fallbackColor = c.forRole(eng.colorRole))
                AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1, modifier = Modifier.weight(1f))
                if (item.isHome) {
                    if (onEditEngine != null) {
                        AsciiButton("edit", { onEditEngine(eng) })
                    }
                    if (onDeleteEngine != null) {
                        AsciiButton("x", { onDeleteEngine(eng) })
                    }
                } else {
                    AsciiText("pipe", style = AsciiType.small, color = c.dim)
                }
            }
        }

        is PaletteItem.QuickAddAction -> {
            val badgeCol = when (item.kind) {
                QuickAddKind.CONTACT -> c.good
                QuickAddKind.BOOKMARK -> c.accent2
                QuickAddKind.PIPE -> c.accent
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [${item.kind.tag}] ", style = AsciiType.small, color = badgeCol)
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(item.title, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(item.subtitle, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                AsciiButton(
                    label = if (item.isReadyToCommit) "save" else "form",
                    onClick = onExecute,
                    primary = item.isReadyToCommit,
                )
            }
        }

        is PaletteItem.QuickRemoveAction -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr [-rm] ", style = AsciiType.small, color = c.error)
                AsciiText(item.displayTitle, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1, modifier = Modifier.weight(1f))
                AsciiButton("del", onExecute, primary = isTop)
            }
        }

        is PaletteItem.HistoryAction -> {
            val h = item.entry
            val rawDesc = "${h.rawInput} -> ${h.engineName.lowercase()}"
            val titleAnn = remember(rawDesc, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(rawDesc, highlightQuery, c.fg, c.yellow)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                AsciiFaviconBadge(url = h.resolvedUrl, fallbackText = h.engineKeyword.ifBlank { h.engineName }, fallbackColor = c.purple)
                AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1, modifier = Modifier.weight(1f))
            }
        }

        is PaletteItem.YouTubeWatchAction -> {
            val w = item.entry
            val titleText = if (item.isSetupPrompt || w == null) item.setupTitle else "${w.title}$aliasSuffix"
            val subText = if (item.isSetupPrompt || w == null) item.setupSubtitle else w.subtitleSummary()
            val titleAnn = remember(titleText, highlightQuery, pressed, c.fg, c.accent, c.bg) {
                buildFzfHighlightedText(titleText, highlightQuery, c.fg, c.yellow)
            }
            val subAnn = remember(subText, highlightQuery, pressed, c.dim, c.cyan, c.bg) {
                buildFzfHighlightedText(subText, highlightQuery, c.dim, c.cyan)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(rowShape)
                    .background(rowBg, rowShape)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onExecute)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText("$ptr ", style = AsciiType.small, color = if (isTop) c.purple else c.dim)
                AsciiYouTubeThumbBadge(thumbnailPath = w?.thumbnailPath.orEmpty())
                Column(modifier = Modifier.weight(1f)) {
                    AsciiText(titleAnn, style = if (isTop) AsciiType.title else AsciiType.body, color = c.fg, maxLines = 1)
                    AsciiText(subAnn, style = AsciiType.small, color = c.dim, maxLines = 1)
                }
                if (w != null) {
                    if (w.hasResumePosition) {
                        AsciiButton("res", { onResumeYouTubeWatch(w) }, primary = isTop)
                    }
                    AsciiButton("cp", { clipboard.setText(AnnotatedString(w.watchUrl)) })
                    AsciiButton("x", { onDeleteYouTubeWatch(w) })
                } else {
                    AsciiButton("set", onExecute, primary = true)
                }
            }
        }
    }    }
}
