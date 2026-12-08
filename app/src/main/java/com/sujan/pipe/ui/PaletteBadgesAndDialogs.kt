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
import androidx.compose.ui.unit.sp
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
import com.sujan.pipe.ui.ascii.NerdGlyph
import com.sujan.pipe.ui.ascii.NerdIcon
import com.sujan.pipe.ui.ascii.UNIFIED_THUMB_COLS
import com.sujan.pipe.ui.ascii.UNIFIED_THUMB_ROWS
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
 * Builds an [AnnotatedString] with fzf-style matched character spans highlighted in bold + underline
 * using [highlightColor], while unmatched characters use [baseColor].
 */
fun buildFzfHighlightedText(
    text: String,
    highlightQuery: String,
    baseColor: Color,
    highlightColor: Color,
): AnnotatedString {
    if (text.isEmpty() || highlightQuery.isBlank()) {
        return AnnotatedString(text)
    }
    val mask = FuzzyMatcher.findMatchedIndices(text, highlightQuery)
    var anyHit = false
    for (b in mask) {
        if (b) {
            anyHit = true
            break
        }
    }
    if (!anyHit) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            val isHit = mask[i]
            var j = i + 1
            while (j < text.length && mask[j] == isHit) {
                j++
            }
            withStyle(
                if (isHit) {
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    )
                } else {
                    SpanStyle(color = baseColor)
                }
            ) {
                append(text.substring(i, j))
            }
            i = j
        }
    }
}

/**
 * Extracts a [UniversalAlias] descriptor for any searchable [ com.sujan.pipe.domain.PaletteItem ] so the user can assign
 * a custom quick alias to system settings, pipe settings, apps, app shortcuts, app settings, files, folders, contacts, bookmarks, or pipes.
 */
fun extractAliasTargetInfo(
    item: com.sujan.pipe.domain.PaletteItem,
    existingAliases: List<UniversalAlias>,
): UniversalAlias? {
    val current = existingAliases.firstOrNull { it.targetKey == item.usageKey }?.alias.orEmpty()
    return when (item) {
        is com.sujan.pipe.domain.PaletteItem.SystemSettingAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.shortcut.title,
            category = if (item.shortcut.internalPipeSection != null) "pipe:set" else "sys:${item.shortcut.alias}",
            subtitle = item.shortcut.subtitle,
        )
        is com.sujan.pipe.domain.PaletteItem.AppShortcutAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = "${item.shortcut.appLabel} - ${item.shortcut.shortLabel}",
            category = "app:${item.shortcut.kind.badge}",
            subtitle = item.shortcut.longLabel,
        )
        is com.sujan.pipe.domain.PaletteItem.AppAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.app.label,
            category = "app",
            subtitle = item.app.packageName,
        )
        is com.sujan.pipe.domain.PaletteItem.FileAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.file.name,
            category = if (item.file.isDirectory) "dir" else "file",
            subtitle = item.file.absolutePath,
        )
        is com.sujan.pipe.domain.PaletteItem.ContactAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.contact.displayName,
            category = "contact",
            subtitle = item.contact.phoneNumber,
        )
        is com.sujan.pipe.domain.PaletteItem.BookmarkAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.bookmark.title,
            category = "bookmark",
            subtitle = item.bookmark.target,
        )
        is com.sujan.pipe.domain.PaletteItem.EngineAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.engine.name,
            category = "pipe:${item.engine.keyword}",
            subtitle = item.engine.urlTemplate,
        )
        is com.sujan.pipe.domain.PaletteItem.DirectUrlAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.displayHost,
            category = "url",
            subtitle = item.targetUrl,
        )
        is com.sujan.pipe.domain.PaletteItem.HistoryAction -> UniversalAlias(
            targetKey = item.usageKey,
            alias = current,
            label = item.entry.rawInput,
            category = "hist",
            subtitle = item.entry.resolvedUrl,
        )
        is com.sujan.pipe.domain.PaletteItem.YouTubeWatchAction -> item.entry?.let { w ->
            UniversalAlias(
                targetKey = item.usageKey,
                alias = current,
                label = w.title,
                category = "yth",
                subtitle = w.watchUrl,
            )
        }
        is com.sujan.pipe.domain.PaletteItem.FloccusBookmarkAction -> item.bookmark?.let { fb ->
            UniversalAlias(
                targetKey = item.usageKey,
                alias = current,
                label = fb.title,
                category = "fl",
                subtitle = fb.url,
            )
        }
        else -> null
    }
}

@Composable
fun AsciiSetAliasDialog(
    target: UniversalAlias,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalAscii.current
    var aliasField by remember(target) {
        mutableStateOf(TextFieldValue(target.alias, TextRange(target.alias.length)))
    }
    val clean = aliasField.text.trim().lowercase()
    val hasSpace = clean.any { it.isWhitespace() }
    val err = if (hasSpace) "! alias cannot contain spaces" else null

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.bg)
                .padding(12.dp)
                .imePadding(),
        ) {
            AsciiBox(title = "set universal alias?", isModal = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsciiText(
                        text = "[${target.category}] ${target.label}",
                        style = AsciiType.title,
                        color = c.accent,
                        maxLines = 1,
                    )
                    if (target.subtitle.isNotBlank()) {
                        AsciiText(
                            text = target.subtitle,
                            style = AsciiType.small,
                            color = c.dim,
                            maxLines = 1,
                        )
                    }
                    AsciiTextField(
                        label = "quick alias (type in prompt or overlay to rank #1)",
                        promptPrefix = "@",
                        value = aliasField,
                        onValueChange = { aliasField = it },
                        placeholder = "e.g. wcfg, mix, citi, dev",
                        errorText = err,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!hasSpace) onSave(clean)
                            }
                        ),
                    )
                    AsciiLivePreviewLine(
                        previewText = if (clean.isNotEmpty()) "$clean -> ${target.label} (#1 top match)" else "empty alias removes custom shortcut",
                        isValid = clean.isNotEmpty() && !hasSpace,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsciiButton("cancel", onDismiss)
                        if (target.alias.isNotBlank()) {
                            AsciiButton("remove @${target.alias}", onRemove)
                        }
                        AsciiButton(
                            label = "save @alias",
                            enabled = !hasSpace,
                            primary = true,
                            onClick = { onSave(clean) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AsciiDictionaryDetailDialog(
    entry: DictionaryEntry,
    onCopy: () -> Unit,
    onPipeToWiki: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalAscii.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.bg)
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsciiText(
                        text = entry.word,
                        style = AsciiType.title,
                        color = c.accent,
                    )
                    if (entry.partOfSpeech.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        AsciiText(
                            text = "[${entry.partOfSpeech}]",
                            style = AsciiType.small,
                            color = c.accent2,
                        )
                    }
                }
                AsciiButton("x", onDismiss)
            }

            AsciiRule(glyph = "-", color = c.border)

            AsciiText(
                text = entry.definition,
                style = AsciiType.body,
                color = c.fg,
            )

            if (entry.synonyms.isNotBlank()) {
                AsciiText(
                    text = "syn: ${entry.synonyms}",
                    style = AsciiType.small,
                    color = c.good,
                )
            }
            if (entry.example.isNotBlank()) {
                AsciiText(
                    text = "ex: \"${entry.example}\"",
                    style = AsciiType.small,
                    color = c.dim,
                )
            }

            AsciiRule(glyph = "-", color = c.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiButton("close", onDismiss)
                AsciiButton("pipe to w", onPipeToWiki)
                AsciiButton("copy", onCopy, primary = true)
            }
        }
    }
}

/**
 * Grid-snapped Contact Avatar (`4x2` cells) using `CellBitmapImage` per `ascii-app` Section 5.
 * Displays the contact's photo bitmap when available, or their 2-letter monogram in `green` inside the cell box.
 */
@Composable
fun AsciiContactAvatar(
    contact: ContactItem,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    val context = LocalContext.current
    var bitmap by remember(contact.photoUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(contact.photoUri) {
        bitmap = if (!contact.photoUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                com.sujan.pipe.data.DeviceIntegrationManager.loadContactPhotoBitmap(context, contact.photoUri)
            }
        } else {
            null
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    CellBitmapImage(
        bitmap = imageBitmap,
        contentDescription = "photo of ${contact.displayName}",
        cellCols = 4,
        cellRows = 2,
        placeholderText = contact.monogram.take(2),
        placeholderColor = c.green,
        modifier = modifier.padding(end = 6.dp),
    )
}

/**
 * Grid-snapped Domain Favicon (`3x2` cells) using `CellBitmapImage` + `FaviconManager` RAM/disk cache.
 * Shows a 2-char domain/keyword monogram fallback while loading or when offline.
 */
@Composable
fun AsciiFaviconBadge(
    url: String,
    fallbackText: String,
    fallbackColor: Color = LocalAscii.current.cyan,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(url) { mutableStateOf(com.sujan.pipe.data.FaviconManager.peekMemory(url)) }
    LaunchedEffect(url) {
        if (bitmap == null) {
            bitmap = com.sujan.pipe.data.FaviconManager.loadFavicon(context, url)
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    CellBitmapImage(
        bitmap = imageBitmap,
        contentDescription = "icon for $fallbackText",
        cellCols = com.sujan.pipe.ui.ascii.UNIFIED_THUMB_COLS,
        cellRows = com.sujan.pipe.ui.ascii.UNIFIED_THUMB_ROWS,
        placeholderText = fallbackText.trim().uppercase().take(3),
        placeholderColor = fallbackColor,
        fitInside = true,
        modifier = modifier.padding(end = 6.dp),
    )
}

/**
 * 100% offline YouTube watch history thumbnail badge.
 * Loads locally saved `MediaMetadata` JPEG from `filesDir/yt_thumbs/` (zero network calls)
 * or renders an ASCII `YT` placeholder tile when no local thumbnail exists (e.g. Takeout import).
 */
@Composable
fun AsciiYouTubeThumbBadge(
    thumbnailPath: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    var bitmap by remember(thumbnailPath) {
        mutableStateOf(
            if (thumbnailPath.isNotBlank()) {
                com.sujan.pipe.data.OfflineYouTubeHistoryManager.peekLocalThumbnail(thumbnailPath)
            } else null
        )
    }
    LaunchedEffect(thumbnailPath) {
        if (bitmap == null && thumbnailPath.isNotBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                com.sujan.pipe.data.OfflineYouTubeHistoryManager.loadLocalThumbnail(thumbnailPath)
            }
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    CellBitmapImage(
        bitmap = imageBitmap,
        contentDescription = "youtube watch thumbnail",
        cellCols = com.sujan.pipe.ui.ascii.UNIFIED_THUMB_COLS,
        cellRows = com.sujan.pipe.ui.ascii.UNIFIED_THUMB_ROWS,
        placeholderText = "YT",
        placeholderColor = c.accent2,
        fitInside = false,
        modifier = modifier.padding(end = 6.dp),
    )
}

/**
 * Unified `4x2` cell-snapped thumbnail tile for ANY file or folder:
 * - Image files: real downsampled bitmap thumbnail (tap to preview)
 * - Folders: `DIR` in `orange`
 * - PDFs: `PDF` in `red`
 * - Documents (`.doc`, `.docx`, `.odt`, `.rtf`): `DOC` in `cyan`
 * - Spreadsheets (`.xls`, `.xlsx`, `.csv`, `.tsv`): `XLS` in `green`
 * - Presentations (`.ppt`, `.pptx`): `PPT` in `orange`
 * - Text / Markdown / Data (`.txt`, `.md`, `.json`, `.xml`, `.log`): `TXT`/`MD`/`JSN` in `purple`
 * - Archives (`.zip`, `.tar`, `.gz`, `.7z`, `.rar`): `ZIP` in `yellow`
 * - APKs (`.apk`): `APK` in `green`
 * - Audio / Video: `AUD` (`pink`) / `VID` (`purple`)
 * - Source Code: `SRC` (`cyan`)
 */
@Composable
fun AsciiFileTypeBadge(
    name: String,
    isDirectory: Boolean,
    filePath: String = "",
    isImageFile: Boolean = false,
    onImageClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    if (!isDirectory && isImageFile && filePath.isNotBlank()) {
        AsciiThumbnailBadge(
            filePath = filePath,
            onClick = { onImageClick?.invoke() },
        )
        return
    }
    val ext = name.substringAfterLast('.', "").lowercase()
    val (glyph, tint) = when {
        isDirectory -> NerdGlyph.FOLDER to c.orange
        ext == "pdf" -> NerdGlyph.FILE_PDF to c.red
        ext in setOf("doc", "docx", "odt", "rtf", "txt", "log") -> NerdGlyph.FILE_DOC to c.cyan
        ext in setOf("xls", "xlsx", "ods", "csv", "tsv") -> NerdGlyph.FILE_SHEET to c.green
        ext in setOf("ppt", "pptx", "odp") -> NerdGlyph.FILE_SLIDES to c.orange
        ext == "md" -> NerdGlyph.FILE_MARKDOWN to c.purple
        ext in setOf("json", "jsonl", "xml", "yaml", "yml", "toml") -> NerdGlyph.FILE_JSON to c.purple
        ext in setOf("zip", "tar", "gz", "tgz", "7z", "rar", "xz") -> NerdGlyph.FILE_ARCHIVE to c.yellow
        ext == "apk" -> NerdGlyph.FILE_APK to c.green
        ext in setOf("mp3", "wav", "flac", "ogg", "m4a", "opus", "aac") -> NerdGlyph.FILE_AUDIO to c.pink
        ext in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp") -> NerdGlyph.FILE_VIDEO to c.purple
        ext in setOf("kt", "java", "py", "js", "ts", "tsx", "rs", "c", "cpp", "h", "sh", "html", "css", "ahk") -> NerdGlyph.FILE_CODE to c.cyan
        else -> NerdGlyph.FILE_GENERIC to c.dim
    }
    val grid = LocalGridMetrics.current
    val density = LocalDensity.current
    val widthDp = with(density) { (UNIFIED_THUMB_COLS * grid.cellWidthPx).toDp() }
    val heightDp = with(density) { (UNIFIED_THUMB_ROWS * grid.lineHeightPx).toDp() }
    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .size(width = widthDp, height = heightDp)
            .background(c.surface)
            .border(1.dp, tint.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        NerdIcon(
            glyph = glyph,
            tint = tint,
            size = 17.sp,
        )
    }
}

@Composable
fun AsciiLivePreviewLine(
    previewText: String,
    isValid: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsciiText(
            text = "--> $previewText",
            style = AsciiType.small,
            color = if (isValid) c.accent else c.dim,
            maxLines = 1,
        )
    }
}

/**
 * Grid-snapped Image Thumbnail Badge (`4x2` cells) using `CellBitmapImage` per `ascii-app` Section 5.
 * Tapping opens `AsciiImagePreviewDialog`.
 */
@Composable
fun AsciiThumbnailBadge(
    filePath: String,
    onClick: () -> Unit,
) {
    val c = LocalAscii.current
    var bitmap by remember(filePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(filePath) {
        bitmap = withContext(Dispatchers.IO) {
            com.sujan.pipe.data.DeviceIntegrationManager.loadImageThumbnail(filePath, 128)
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    CellBitmapImage(
        bitmap = imageBitmap,
        contentDescription = "image preview thumbnail",
        cellCols = 4,
        cellRows = 2,
        placeholderText = "img",
        placeholderColor = c.cyan,
        modifier = Modifier
            .padding(end = 6.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    )
}

/**
 * Grid-snapped Image Preview Modal (`AsciiModalBox` + `CellBitmapImage`) per `ascii-app` Sections 5 & 6.
 */
@Composable
fun AsciiImagePreviewDialog(
    file: LocalFileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalAscii.current
    val grid = LocalGridMetrics.current
    var bitmap by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var loadFailed by remember(file.absolutePath) { mutableStateOf(false) }
    LaunchedEffect(file.absolutePath) {
        val loaded = withContext(Dispatchers.IO) {
            com.sujan.pipe.data.DeviceIntegrationManager.loadImageThumbnail(file.absolutePath, 512)
        }
        bitmap = loaded
        loadFailed = (loaded == null)
    }
    Dialog(onDismissRequest = onDismiss) {
        AsciiModalBox(
            title = "preview?",
            onDismiss = onDismiss,
        ) {
            AsciiText(
                text = file.subtitleSummary,
                style = AsciiType.body,
                color = c.orange,
                maxLines = 1,
            )
            val previewCols = (grid.cols - 6).coerceIn(16, 32)
            val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
            CellBitmapImage(
                bitmap = imageBitmap,
                contentDescription = file.name,
                grid = grid,
                cellCols = previewCols,
                cellRows = 10,
                caption = file.name,
                placeholderText = if (loadFailed) "[ !img err ]" else "[ loading... ]",
                placeholderColor = if (loadFailed) c.red else c.cyan,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiButton("close", onDismiss, secondary = true)
                AsciiButton("shr", onShare)
                AsciiButton("open", onOpen, primary = true)
            }
        }
    }
}

/**
 * Fixed-width 1dp-bordered square-cornered kind tag (`app`, `c`, `f.`, `d/`, `b:bm`, `b:d/`, `b:f.`, `s:yt`, `def`, `url`, `clip`).
 */
@Composable
fun AsciiKindBadge(
    tag: String,
    color: Color,
    inverted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    val bracketed = "[${tag.take(6)}]".padEnd(8, ' ')
    Box(
        modifier = modifier.width(64.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        AsciiText(
            text = bracketed,
            style = AsciiType.small,
            color = if (inverted) c.bg else color,
            maxLines = 1,
            softWrap = false,
        )
    }
}
