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


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddInlineCard(
    initialAction: com.sujan.pipe.domain.PaletteItem.QuickAddAction,
    onSaveContact: (String, String) -> Unit,
    onSaveBookmark: (String, String, String, BookmarkKind, String, String?) -> Unit,
    onSavePipe: (String, String, String, String?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    existingBookmarks: List<PipeBookmark> = emptyList(),
    existingEngines: List<SearchEngine> = emptyList(),
    onDeleteBookmark: ((PipeBookmark) -> Unit)? = null,
    onDeleteEngine: ((SearchEngine) -> Unit)? = null,
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    val clipText = remember { clipboard.getText()?.text?.trim().orEmpty() }

    val autoContact = remember(initialAction.arg1) {
        if (initialAction.editingId == null) QueryRouter.parseQuickAddContact(initialAction.arg1) else null
    }
    var activeKind by remember(initialAction) {
        mutableStateOf(if (autoContact != null) QuickAddKind.CONTACT else initialAction.kind)
    }
    var editingId by remember(initialAction) { mutableStateOf(initialAction.editingId) }

    val initName = autoContact?.first ?: initialAction.arg1
    val initPhone = autoContact?.second ?: initialAction.arg2.ifEmpty {
        if (clipText.any { it.isDigit() } && clipText.length in 7..16 && !clipText.startsWith("http")) clipText else ""
    }
    var contactName by remember(initialAction) {
        mutableStateOf(TextFieldValue(initName, TextRange(initName.length)))
    }
    var contactPhone by remember(initialAction) {
        mutableStateOf(TextFieldValue(initPhone, TextRange(initPhone.length)))
    }

    val initialBmTarget = initialAction.arg3.ifEmpty {
        if (clipText.startsWith("http://") || clipText.startsWith("https://") || clipText.startsWith("/")) clipText else ""
    }
    val initialBmAlias = initialAction.arg1.takeIf { !it.contains(' ') }.orEmpty()
    val initialBmTitle = initialAction.arg2.ifEmpty {
        if (initialBmTarget.isNotEmpty()) QueryRouter.inferTitleFromTarget(initialBmAlias, initialBmTarget) else ""
    }
    var bmAlias by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialBmAlias, TextRange(initialBmAlias.length)))
    }
    var bmTitle by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialBmTitle, TextRange(initialBmTitle.length)))
    }
    var bmTarget by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialBmTarget, TextRange(initialBmTarget.length)))
    }

    val initialPipeUrl = initialAction.arg3.ifEmpty {
        if (clipText.startsWith("http://") || clipText.startsWith("https://")) {
            QueryRouter.normalizePipeUrlTemplate(clipText)
        } else {
            ""
        }
    }
    val initialPipeTitle = initialAction.arg2.ifEmpty {
        if (initialPipeUrl.isNotEmpty()) QueryRouter.inferTitleFromTarget(initialBmAlias, initialPipeUrl) else ""
    }
    var pipeKeyword by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialBmAlias, TextRange(initialBmAlias.length)))
    }
    var pipeName by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialPipeTitle, TextRange(initialPipeTitle.length)))
    }
    var pipeUrl by remember(initialAction) {
        mutableStateOf(TextFieldValue(initialPipeUrl, TextRange(initialPipeUrl.length)))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuickAddKind.entries.forEach { k ->
                    AsciiButton(
                        label = "${k.tag} ${k.label.lowercase()}",
                        onClick = {
                            activeKind = k
                            editingId = null
                        },
                        primary = activeKind == k,
                    )
                }
            }
            AsciiButton("x", onCancel)
        }

        if (editingId != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsciiText(
                    text = ":: editing existing ${activeKind.label.lowercase()}",
                    style = AsciiType.small,
                    color = c.accent2,
                )
                AsciiButton("new instead", {
                    editingId = null
                    bmAlias = TextFieldValue("")
                    bmTitle = TextFieldValue("")
                    bmTarget = TextFieldValue("")
                    pipeKeyword = TextFieldValue("")
                    pipeName = TextFieldValue("")
                    pipeUrl = TextFieldValue("")
                })
            }
        }

        AsciiRule(glyph = "-", color = c.border)

        when (activeKind) {
            QuickAddKind.CONTACT -> {
                val cleanName = contactName.text.trim()
                val cleanPhone = contactPhone.text.trim()
                val phoneDigits = cleanPhone.filter { it.isDigit() }
                val nameError = if (cleanPhone.isNotEmpty() && cleanName.isEmpty()) "! name is required" else null
                val phoneError = when {
                    cleanPhone.isNotEmpty() && phoneDigits.length < 3 -> "! phone needs at least 3 digits"
                    cleanName.isNotEmpty() && cleanPhone.isEmpty() -> "! phone number is required"
                    else -> null
                }
                val isContactValid = cleanName.isNotEmpty() && phoneDigits.length >= 3
                val previewContactLine = if (isContactValid) {
                    "c $cleanName -> tel:$cleanPhone (wa: ${QueryRouter.normalizeWhatsAppPhone(cleanPhone)})"
                } else {
                    "c Kalika Prasad -> tel:9841234567"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.weight(0.52f)) {
                        AsciiTextField(
                            label = "name",
                            promptPrefix = "@ ",
                            value = contactName,
                            onValueChange = { contactName = it },
                            placeholder = "Kalika Prasad",
                            errorText = nameError,
                        )
                    }
                    Box(Modifier.weight(0.48f)) {
                        AsciiTextField(
                            label = "phone",
                            promptPrefix = "# ",
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            placeholder = "9841234567",
                            errorText = phoneError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                        )
                    }
                }

                AsciiLivePreviewLine(
                    previewText = previewContactLine,
                    isValid = isContactValid,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsciiButton("cancel", onCancel)
                    AsciiButton(
                        label = "+ save contact",
                        enabled = isContactValid,
                        primary = isContactValid,
                        onClick = { onSaveContact(cleanName, cleanPhone) },
                    )
                }
            }

            QuickAddKind.BOOKMARK -> {
                val rawAlias = bmAlias.text.trim()
                val cleanAlias = rawAlias.lowercase()
                val rawTarget = bmTarget.text.trim()
                val normalizedTarget = if (!rawTarget.startsWith("/") && !rawTarget.startsWith("http://") && !rawTarget.startsWith("https://") && rawTarget.contains('.')) {
                    "https://$rawTarget"
                } else rawTarget
                val effectiveTitle = bmTitle.text.trim().ifEmpty {
                    if (normalizedTarget.isNotEmpty()) QueryRouter.inferTitleFromTarget(cleanAlias.ifEmpty { "bm" }, normalizedTarget) else ""
                }

                val dupBm = existingBookmarks.firstOrNull {
                    it.id != editingId && cleanAlias.isNotEmpty() && it.alias.equals(cleanAlias, ignoreCase = true)
                }
                val aliasError = when {
                    rawAlias.any { it.isWhitespace() } -> "! alias cannot contain spaces"
                    dupBm != null -> "! duplicate alias (used by ${dupBm.title.lowercase()})"
                    normalizedTarget.isNotEmpty() && cleanAlias.isEmpty() -> "! alias is required"
                    else -> null
                }
                val titleError = if (cleanAlias.isNotEmpty() && normalizedTarget.isNotEmpty() && effectiveTitle.isEmpty()) {
                    "! title is required"
                } else null
                val targetLooksValid = normalizedTarget.startsWith("/storage/") ||
                    normalizedTarget.startsWith("/sdcard/") ||
                    ((normalizedTarget.startsWith("http://") || normalizedTarget.startsWith("https://")) && normalizedTarget.substringAfter("://").contains('.'))
                val targetError = when {
                    rawTarget.isNotEmpty() && !targetLooksValid -> "! enter https://domain.com or /storage/... path"
                    cleanAlias.isNotEmpty() && rawTarget.isEmpty() -> "! url or folder path is required"
                    else -> null
                }

                val isBookmarkValid = cleanAlias.isNotEmpty() && aliasError == null && titleError == null && targetLooksValid
                val detectedKind = when {
                    normalizedTarget.startsWith("http://") || normalizedTarget.startsWith("https://") -> BookmarkKind.LINK
                    normalizedTarget.substringAfterLast('/').contains('.') -> BookmarkKind.FILE
                    else -> BookmarkKind.FOLDER
                }
                val shortTargetPreview = normalizedTarget
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .removePrefix("www.")
                    .ifEmpty { "/storage/emulated/0/Download" }
                val previewBmLine = "b ${cleanAlias.ifEmpty { "dl" }} -> $shortTargetPreview"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.weight(0.38f)) {
                        AsciiTextField(
                            label = "b alias",
                            promptPrefix = "b ",
                            value = bmAlias,
                            onValueChange = { bmAlias = it },
                            placeholder = "dl",
                            errorText = aliasError,
                        )
                    }
                    Box(Modifier.weight(0.62f)) {
                        AsciiTextField(
                            label = "title",
                            promptPrefix = "> ",
                            value = bmTitle,
                            onValueChange = { bmTitle = it },
                            placeholder = "Downloads",
                            errorText = titleError,
                        )
                    }
                }
                AsciiTextField(
                    label = "url or folder/file path",
                    promptPrefix = "> ",
                    value = bmTarget,
                    onValueChange = {
                        bmTarget = it
                        if (bmTitle.text.isBlank() && it.text.length > 4) {
                            val inferred = QueryRouter.inferTitleFromTarget(bmAlias.text, it.text)
                            bmTitle = TextFieldValue(inferred, TextRange(inferred.length))
                        }
                    },
                    placeholder = "https://... or /storage/emulated/0/...",
                    errorText = targetError,
                    trailingControl = if (clipText.isNotEmpty()) {
                        {
                            AsciiButton("paste", {
                                bmTarget = TextFieldValue(clipText, TextRange(clipText.length))
                                if (bmTitle.text.isBlank()) {
                                    val inf = QueryRouter.inferTitleFromTarget(bmAlias.text, clipText)
                                    bmTitle = TextFieldValue(inf, TextRange(inf.length))
                                }
                            })
                        }
                    } else null,
                )

                AsciiLivePreviewLine(
                    previewText = previewBmLine,
                    isValid = isBookmarkValid,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsciiButton("cancel", onCancel)
                    AsciiButton(
                        label = if (editingId != null) "update b" else "+ save b",
                        enabled = isBookmarkValid,
                        primary = isBookmarkValid,
                        onClick = {
                            onSaveBookmark(cleanAlias, effectiveTitle, normalizedTarget, detectedKind, "", editingId)
                        },
                    )
                }

                if (existingBookmarks.isNotEmpty()) {
                    AsciiRule(glyph = "-", color = c.border)
                    AsciiText("saved bookmarks ([edit] or [x] delete):", style = AsciiType.small, color = c.dim)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 110.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        existingBookmarks.forEach { bm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiText(
                                    text = "[b ${bm.alias}] ${bm.title}",
                                    style = AsciiType.small,
                                    color = if (editingId == bm.id) c.accent else c.fg,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                AsciiButton("edit", {
                                    editingId = bm.id
                                    bmAlias = TextFieldValue(bm.alias, TextRange(bm.alias.length))
                                    bmTitle = TextFieldValue(bm.title, TextRange(bm.title.length))
                                    bmTarget = TextFieldValue(bm.target, TextRange(bm.target.length))
                                })
                                if (onDeleteBookmark != null) {
                                    AsciiButton("x", { onDeleteBookmark(bm) })
                                }
                            }
                        }
                    }
                }
            }

            QuickAddKind.PIPE -> {
                val rawKw = pipeKeyword.text.trim()
                val cleanKw = rawKw.lowercase()
                val rawUrl = pipeUrl.text.trim()
                val normalizedTemplate = if (rawUrl.isNotEmpty()) QueryRouter.normalizePipeUrlTemplate(rawUrl) else ""
                val effectiveName = pipeName.text.trim().ifEmpty {
                    if (normalizedTemplate.isNotEmpty()) QueryRouter.inferTitleFromTarget(cleanKw.ifEmpty { "pipe" }, normalizedTemplate) else ""
                }

                val validation = QueryRouter.validateEngine(
                    name = effectiveName,
                    keyword = rawKw,
                    urlTemplate = normalizedTemplate,
                    existingEngines = existingEngines,
                    editingEngineId = editingId,
                )
                val kwError = if (rawKw.isNotEmpty() || rawUrl.isNotEmpty()) validation.keywordError else null
                val nameError = if (rawKw.isNotEmpty() && rawUrl.isNotEmpty()) validation.nameError else null
                val urlError = if (rawUrl.isNotEmpty() || rawKw.isNotEmpty()) validation.urlTemplateError else null
                val isPipeValid = validation.isValid

                val sampleQuery = "compose"
                val builtSampleUrl = if (normalizedTemplate.contains("{query}")) {
                    QueryRouter.buildSearchUrl(normalizedTemplate, sampleQuery)
                        .removePrefix("https://")
                        .removePrefix("http://")
                        .removePrefix("www.")
                } else {
                    "github.com/search?q=compose"
                }
                val previewPipeLine = "${cleanKw.ifEmpty { "gh" }} $sampleQuery -> $builtSampleUrl"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.weight(0.38f)) {
                        AsciiTextField(
                            label = "s keyword",
                            promptPrefix = "s ",
                            value = pipeKeyword,
                            onValueChange = { pipeKeyword = it },
                            placeholder = "gh",
                            errorText = kwError,
                        )
                    }
                    Box(Modifier.weight(0.62f)) {
                        AsciiTextField(
                            label = "pipe name",
                            promptPrefix = "> ",
                            value = pipeName,
                            onValueChange = { pipeName = it },
                            placeholder = "GitHub",
                            errorText = nameError,
                        )
                    }
                }
                AsciiTextField(
                    label = "search url (must contain {query} or ?q=...)",
                    promptPrefix = "> ",
                    value = pipeUrl,
                    onValueChange = {
                        pipeUrl = it
                        if (pipeName.text.isBlank() && it.text.length > 4) {
                            val inf = QueryRouter.inferTitleFromTarget(pipeKeyword.text, it.text)
                            pipeName = TextFieldValue(inf, TextRange(inf.length))
                        }
                    },
                    placeholder = "https://github.com/search?q={query}",
                    errorText = urlError,
                    trailingControl = if (clipText.isNotEmpty()) {
                        {
                            AsciiButton("paste", {
                                val norm = QueryRouter.normalizePipeUrlTemplate(clipText)
                                pipeUrl = TextFieldValue(norm, TextRange(norm.length))
                                if (pipeName.text.isBlank()) {
                                    val inf = QueryRouter.inferTitleFromTarget(pipeKeyword.text, norm)
                                    pipeName = TextFieldValue(inf, TextRange(inf.length))
                                }
                            })
                        }
                    } else null,
                )

                AsciiLivePreviewLine(
                    previewText = previewPipeLine,
                    isValid = isPipeValid,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsciiButton("cancel", onCancel)
                    AsciiButton(
                        label = if (editingId != null) "update s" else "+ save s",
                        enabled = isPipeValid,
                        primary = isPipeValid,
                        onClick = {
                            onSavePipe(cleanKw, effectiveName, normalizedTemplate, editingId)
                        },
                    )
                }

                if (existingEngines.isNotEmpty()) {
                    AsciiRule(glyph = "-", color = c.border)
                    AsciiText("saved search pipes ([edit] or [x] delete):", style = AsciiType.small, color = c.dim)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 110.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        existingEngines.forEach { eng ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiText(
                                    text = "[s ${eng.keyword}] ${eng.name}",
                                    style = AsciiType.small,
                                    color = if (editingId == eng.id || eng.isDefault) c.accent else c.fg,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                AsciiButton("edit", {
                                    editingId = eng.id
                                    pipeKeyword = TextFieldValue(eng.keyword, TextRange(eng.keyword.length))
                                    pipeName = TextFieldValue(eng.name, TextRange(eng.name.length))
                                    pipeUrl = TextFieldValue(eng.urlTemplate, TextRange(eng.urlTemplate.length))
                                })
                                if (existingEngines.size > 1 && onDeleteEngine != null) {
                                    AsciiButton("x", { onDeleteEngine(eng) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

