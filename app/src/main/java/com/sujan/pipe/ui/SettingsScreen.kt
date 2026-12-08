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


@Composable
fun AsciiSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueLabel: String? = null,
) {
    val c = LocalAscii.current
    val pct = (value * 100f).toInt()
    val rightText = valueLabel ?: "$pct%"
    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.01f)
    val fraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = rememberCols(AsciiType.small)
            AsciiText(
                text = leader(label, rightText, cols),
                style = AsciiType.body,
                color = c.fg,
                softWrap = false,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(2.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .pointerInput(valueRange.start, valueRange.endInclusive) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val newFrac = (offset.x / w).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + newFrac * rangeSpan)
                    }
                }
                .pointerInput(valueRange.start, valueRange.endInclusive) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val newFrac = (change.position.x / w).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + newFrac * rangeSpan)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val totalCells = rememberCols(AsciiType.body).coerceIn(12, 40)
            val barStr = bar(fraction, totalCells)
            AsciiText(
                text = barStr,
                style = AsciiType.title,
                color = if (fraction > 0.85f) c.yellow else c.green,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
fun AsciiDangerBox(
    title: String = "danger zone",
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = LocalAscii.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = rememberCols(AsciiType.small)
            val prefix = "+- ! $title "
            val dashCount = (cols - prefix.length - 1).coerceAtLeast(2)
            AsciiText(
                text = prefix + "-".repeat(dashCount) + "+",
                style = AsciiType.title,
                color = c.error,
                softWrap = false,
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            content = content,
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = rememberCols(AsciiType.small)
            AsciiText(
                text = "+" + "-".repeat((cols - 2).coerceAtLeast(6)) + "+",
                style = AsciiType.small,
                color = c.error,
                softWrap = false,
                maxLines = 1,
            )
        }
    }
}

/**
 * Settings Screen (`~/pipe/set/<section>`):
 * - Full-name tabs (`overlay`, `index`, `theme`, `routing`, `backup`) in a flush-aligned 2-row grid (`Modifier.weight(1f)`).
 * - Tapping any tab switches directly to that section's view and highlights the active tab.
 * - All permissions (`storage`, `contacts`, `default apps`) are grouped in one unified box inside `index`.
 * - External on-demand offline dictionary file management (`load`, `scan Download/`, `unlink`) is inside `index`.
 * - Custom command prefixes (`f`, `s`, `b`, `app`, `hist`, `c`, `def`, `clip`) are editable inside `routing`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PipeSettingsScreen(
    state: PipeUiState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPaletteChoiceChange: (PaletteChoice) -> Unit,
    onMonochromeAppIconsChange: (Boolean) -> Unit = {},
    onHistoryEnabledChange: (Boolean) -> Unit,
    onExternalTextModeChange: (ExternalTextMode) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenJsonExportDialog: () -> Unit,
    onOpenJsonImportDialog: () -> Unit,
    onExportJsonToFile: () -> Unit,
    onImportJsonFromFile: () -> Unit,
    onCloseJsonDialog: () -> Unit,
    onExportJsonString: () -> String,
    onImportJsonString: (String) -> String?,
    onSetJsonStatus: (String) -> Unit,
    onOverlayOpacityChange: (Float) -> Unit,
    onOverlayDimChange: (Float) -> Unit,
    onOverlayBlurChange: (Int) -> Unit = {},
    onOverlayCornerChange: (Int) -> Unit,
    onOverlayBottomChange: (Boolean) -> Unit,
    onOverlayForceDarkChange: (Boolean) -> Unit,
    onOverlayIdleChange: (Boolean) -> Unit,
    onSelectSettingsSection: (SettingsSection) -> Unit,
    onHourlyAutoIndexChange: (Boolean) -> Unit,
    onRebuildIndexNow: () -> Unit,
    onPreferredBrowserChange: (String) -> Unit,
    onWhatsAppFlavorChange: (WhatsAppFlavor) -> Unit = {},
    onWhatsAppCountryCodeChange: (String) -> Unit = {},
    onAddExcludedFolder: (String) -> Unit,
    onRemoveExcludedFolder: (String) -> Unit,
    onPickExcludedFolder: () -> Unit = {},
    onAddExcludedExtension: (String) -> Unit = {},
    onRemoveExcludedExtension: (String) -> Unit = {},
    onUnhideItemKey: (String) -> Unit = {},
    onClearHiddenItems: () -> Unit = {},
    onSearchBoxPrefixChange: (String) -> Unit,
    onSearchBoxPlaceholderChange: (String) -> Unit,
    onShowScopeBadgeChange: (Boolean) -> Unit,
    onShowMenuBtnChange: (Boolean) -> Unit,
    onAutoLaunchExactAliasChange: (Boolean) -> Unit = {},
    onPrefixConfigChange: (PrefixConfig) -> Unit,
    onResetPrefixConfig: () -> Unit,
    onImportDictionaryFileClick: () -> Unit = {},
    onAutoDetectDownloadsDictionary: () -> Unit = {},
    onRemoveDictionaryClick: () -> Unit = {},
    onYouTubeHistoryEnabledChange: (Boolean) -> Unit = {},
    onYouTubeSaveThumbnailsChange: (Boolean) -> Unit = {},
    onYouTubeResolveVideoIdChange: (Boolean) -> Unit = {},
    onYouTubeKeepAliveEnabledChange: (Boolean) -> Unit = {},
    onToggleYouTubeMonitoredPackage: (String) -> Unit = {},
    onResetYouTubeMonitoredPackages: () -> Unit = {},
    onClearYouTubeMonitoredPackages: () -> Unit = {},
    onRequestBatteryUnrestricted: () -> Unit = {},
    onRequestYouTubeListenerAccess: () -> Unit = {},
    onImportYouTubeHistoryClick: () -> Unit = {},
    onScanDownloadsYouTubeHistory: () -> Unit = {},
    onExportYouTubeHistoryClick: () -> Unit = {},
    onClearYouTubeHistoryClick: () -> Unit = {},
    onFloccusUnifiedSearchChange: (Boolean) -> Unit = {},
    onPickFloccusFileClick: () -> Unit = {},
    onAutoDetectFloccusClick: () -> Unit = {},
    onSyncFloccusNowClick: () -> Unit = {},
    onUnlinkFloccusClick: () -> Unit = {},
    onLaunchOverlayPreview: () -> Unit,
    onPinOverlayShortcut: () -> Unit,
    onOpenDefaultAppsSettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onOpenSystemSetting: (SystemSettingShortcut) -> Unit = {},
    onSaveUniversalAlias: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveUniversalAlias: (String) -> Unit = {},
) {
    val c = LocalAscii.current
    val clipboard = LocalClipboardManager.current
    val activeSection = state.settingsSection
    var settingsAliasTarget by remember { mutableStateOf<UniversalAlias?>(null) }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        AsciiTopHeader(
            path = "~/pipe/set/${activeSection.label}",
            actions = {
                AsciiButton(label = "< back", onClick = onBack, spokenLabel = "back to search prompt")
            },
        )



        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeSection) {
                SettingsSection.OVERLAY -> {
                    AsciiBox(title = "overlay - floating window") {
                        AsciiSliderRow(
                            label = "card opacity",
                            value = state.overlayOpacity,
                            valueRange = 0.15f..1.0f,
                            onValueChange = onOverlayOpacityChange,
                        )
                        AsciiSliderRow(
                            label = "background dim",
                            value = state.overlayDimAmount,
                            valueRange = 0.0f..0.85f,
                            onValueChange = onOverlayDimChange,
                        )
                        AsciiSliderRow(
                            label = "background blur (android 12+)",
                            value = state.overlayBlurRadiusDp.toFloat(),
                            valueRange = 0f..40f,
                            valueLabel = if (state.overlayBlurRadiusDp <= 0) "off" else "${state.overlayBlurRadiusDp}dp",
                            onValueChange = { onOverlayBlurChange(it.toInt().coerceIn(0, 40)) },
                        )

                        AsciiInlineSegmentedRow(
                            label = "search bar anchor (thumb-first)",
                            selectedValue = state.overlayBottomAnchored,
                            options = listOf(
                                true to "bottom (grow up)",
                                false to "top (grow down)",
                            ),
                            onSelect = onOverlayBottomChange,
                        )
                        AsciiText(
                            text = if (state.overlayBottomAnchored) {
                                "bottom: docks search bar above keyboard, results grow upward with #1 closest to thumb"
                            } else {
                                "top: anchors search bar at top of screen, results grow downward"
                            },
                            style = AsciiType.small,
                            color = c.dim,
                        )

                        AsciiInlineSegmentedRow(
                            label = "corner radius",
                            selectedValue = state.overlayCornerRadiusDp,
                            options = listOf(
                                0 to "0dp",
                                10 to "10dp",
                                16 to "16dp",
                                24 to "24dp",
                            ),
                            onSelect = onOverlayCornerChange,
                        )

                        AsciiToggleRow(
                            label = "force dark glass (override app theme)",
                            checked = state.overlayForceDark,
                            onCheckedChange = onOverlayForceDarkChange,
                        )
                        AsciiToggleRow(
                            label = "show most-used items when idle",
                            checked = state.overlayShowIdleSuggestions,
                            onCheckedChange = onOverlayIdleChange,
                        )

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = "launch overlay",
                                onClick = onLaunchOverlayPreview,
                                primary = true,
                                modifier = Modifier.weight(1f),
                            )
                            AsciiButton(
                                label = "+ pin shortcut",
                                onClick = onPinOverlayShortcut,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    AsciiBox(title = "overlay - search box") {
                        var placeholderField by remember(state.searchBoxPlaceholder) {
                            mutableStateOf(TextFieldValue(state.searchBoxPlaceholder, TextRange(state.searchBoxPlaceholder.length)))
                        }
                        AsciiTextField(
                            label = "placeholder text (empty for blank prompt)",
                            promptPrefix = "> ",
                            value = placeholderField,
                            onValueChange = {
                                placeholderField = it
                                onSearchBoxPlaceholderChange(it.text)
                            },
                            placeholder = "pipe for???",
                        )
                        Spacer(Modifier.height(4.dp))
                        AsciiInlineSegmentedRow(
                            label = "prompt prefix",
                            selectedValue = state.searchBoxPrefix,
                            options = listOf(
                                "> " to ">",
                                "$ " to "$",
                                "| " to "|",
                                "" to "none",
                            ),
                            onSelect = onSearchBoxPrefixChange,
                        )
                        AsciiToggleRow(
                            label = "show [scope] badge in search box",
                            checked = state.showSearchBoxScopeBadge,
                            onCheckedChange = onShowScopeBadgeChange,
                        )
                        Spacer(Modifier.height(4.dp))
                        AsciiText(
                            text = "overlay bar shows [=] calculator & Actions menu; Quick Add & Open Pipe App are inside every Actions menu (tap Actions or long-press any row)",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                    }
                }

                SettingsSection.INDEX -> {
                    // Unified Permissions & System Access Box
                    AsciiBox(title = "permissions & system access") {
                        AsciiText(
                            text = "manage all app permissions and default system handler settings in one place:",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = if (state.hasFilesPermission) "storage: ok" else "! grant storage",
                                onClick = onRequestFilesPermission,
                                primary = !state.hasFilesPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                            AsciiButton(
                                label = if (state.hasContactsPermission) "contacts: ok" else "! grant contacts",
                                onClick = onRequestContactsPermission,
                                primary = !state.hasContactsPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = if (state.isYouTubeListenerEnabled) "yt listener: ok" else "! grant yt listener",
                                onClick = onRequestYouTubeListenerAccess,
                                primary = !state.isYouTubeListenerEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                            AsciiButton(
                                label = "default apps",
                                onClick = onOpenDefaultAppsSettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                        }
                    }

                    // True Offline YouTube Watch History Box
                    AsciiBox(title = "index - offline youtube watch history (${state.prefixConfig.youtubeHistoryClean})") {
                        val listenerLabel = when {
                            state.isYouTubeTrackerLive -> "LIVE"
                            state.isYouTubeListenerEnabled -> "enabled"
                            else -> "off"
                        }
                        AsciiText(
                            text = "stored: ${state.youtubeHistoryCount} videos  |  tracker: $listenerLabel  |  battery: ${if (state.isBatteryUnrestricted) "ok" else "restricted"}",
                            style = AsciiType.body,
                            color = if (state.isYouTubeTrackerLive) c.good else c.accent2,
                        )
                        AsciiText(
                            text = if (state.isYouTubeHistoryImporting) {
                                "importing offline YouTube watch history..."
                            } else {
                                "captures YouTube, Morphe, ReVanced, YT Music, NewPipe, LibreTube & browser tabs locally; search via `${state.prefixConfig.youtubeHistoryClean} <query>`"
                            },
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        AsciiToggleRow(
                            label = "auto-capture YouTube playback (offline)",
                            checked = state.youtubeHistoryEnabled,
                            onCheckedChange = onYouTubeHistoryEnabledChange,
                        )
                        AsciiToggleRow(
                            label = "keep monitor alive (anti-freeze for HyperOS/MIUI)",
                            checked = state.youtubeKeepAliveEnabled,
                            onCheckedChange = onYouTubeKeepAliveEnabledChange,
                        )
                        AsciiToggleRow(
                            label = "cache offline video thumbnails locally",
                            checked = state.youtubeSaveThumbnails,
                            onCheckedChange = onYouTubeSaveThumbnailsChange,
                        )
                        AsciiToggleRow(
                            label = "resolve exact video ID for direct resume (&t=)",
                            checked = state.youtubeResolveVideoId,
                            onCheckedChange = onYouTubeResolveVideoIdChange,
                        )

                        Spacer(Modifier.height(6.dp))
                        var showYtAppPicker by remember { mutableStateOf(false) }
                        var ytAppFilter by remember { mutableStateOf(TextFieldValue("")) }
                        val effectiveMonitoredSet = remember(
                            state.youtubeMonitoredPackagesCustom,
                            state.youtubeMonitoredPackages,
                            state.installedApps,
                        ) {
                            if (state.youtubeMonitoredPackagesCustom) {
                                state.youtubeMonitoredPackages
                            } else {
                                state.installedApps
                                    .map { it.packageName }
                                    .filter { com.sujan.pipe.service.YouTubeWatchListenerService.isKnownYouTubePackage(it) }
                                    .toSet()
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsciiText(
                                text = if (state.youtubeMonitoredPackagesCustom) {
                                    "monitored apps: ${effectiveMonitoredSet.size} selected (strict)"
                                } else {
                                    "monitored apps: yt defaults (${effectiveMonitoredSet.size} installed)"
                                },
                                style = AsciiType.small,
                                color = c.accent3,
                                modifier = Modifier.weight(1f),
                            )
                            AsciiButton(
                                label = if (showYtAppPicker) "done" else "choose apps",
                                onClick = { showYtAppPicker = !showYtAppPicker },
                                primary = showYtAppPicker,
                            )
                        }
                        if (showYtAppPicker) {
                            Spacer(Modifier.height(6.dp))
                            AsciiText(
                                text = "android grants notification access app-wide; pipe strictly filters in-app to only the apps checked below (non-media notifications are always ignored):",
                                style = AsciiType.small,
                                color = c.dim,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AsciiButton(
                                    label = "yt defaults",
                                    onClick = onResetYouTubeMonitoredPackages,
                                    modifier = Modifier.weight(1f),
                                )
                                AsciiButton(
                                    label = "clear all",
                                    onClick = onClearYouTubeMonitoredPackages,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            AsciiTextField(
                                label = "filter installed apps",
                                promptPrefix = "/ ",
                                value = ytAppFilter,
                                onValueChange = { ytAppFilter = it },
                                placeholder = "youtube, morphe, revanced, brave...",
                            )
                            Spacer(Modifier.height(4.dp))
                            val filterLower = ytAppFilter.text.trim().lowercase()
                            val sortedApps = remember(state.installedApps, effectiveMonitoredSet, filterLower) {
                                state.installedApps
                                    .filter { app ->
                                        filterLower.isEmpty() ||
                                            app.labelLower.contains(filterLower) ||
                                            app.pkgLower.contains(filterLower)
                                    }
                                    .sortedWith(
                                        compareByDescending<InstalledAppItem> { it.packageName in effectiveMonitoredSet }
                                            .thenByDescending {
                                                com.sujan.pipe.service.YouTubeWatchListenerService.isKnownYouTubePackage(it.packageName)
                                            }
                                            .thenByDescending {
                                                com.sujan.pipe.service.YouTubeWatchListenerService.isKnownBrowserPackage(it.packageName)
                                            }
                                            .thenBy { it.labelLower }
                                    )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState())
                                    .background(c.surface)
                                    .border(1.dp, c.border)
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (sortedApps.isEmpty()) {
                                    AsciiText("no matching installed apps", style = AsciiType.small, color = c.dim)
                                } else {
                                    sortedApps.forEach { app ->
                                        val isChecked = app.packageName in effectiveMonitoredSet
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleYouTubeMonitoredPackage(app.packageName) }
                                                .padding(vertical = 4.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AsciiText(
                                                text = if (isChecked) "[x] " else "[ ] ",
                                                style = AsciiType.body,
                                                color = if (isChecked) c.good else c.dim,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                AsciiText(
                                                    text = app.label,
                                                    style = AsciiType.body,
                                                    color = if (isChecked) c.fg else c.dim,
                                                    maxLines = 1,
                                                )
                                                AsciiText(
                                                    text = app.packageName,
                                                    style = AsciiType.small,
                                                    color = c.dim,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (!state.isBatteryUnrestricted) {
                            Spacer(Modifier.height(6.dp))
                            AsciiButton(
                                label = "! unrestrict battery (prevents HyperOS freeze)",
                                onClick = onRequestBatteryUnrestricted,
                                primary = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = if (state.isYouTubeHistoryImporting) "importing..." else "import takeout/json",
                                onClick = onImportYouTubeHistoryClick,
                                enabled = !state.isYouTubeHistoryImporting,
                                primary = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                            AsciiButton(
                                label = "scan Download/",
                                onClick = onScanDownloadsYouTubeHistory,
                                enabled = !state.isYouTubeHistoryImporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                        }
                        if (state.youtubeHistoryCount > 0) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AsciiButton(
                                    label = "export json",
                                    onClick = onExportYouTubeHistoryClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp),
                                )
                                AsciiButton(
                                    label = "clear history",
                                    onClick = onClearYouTubeHistoryClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp),
                                )
                            }
                        }
                    }

                    // Live-linked Floccus Bookmarks (.xbel / .html) Box
                    AsciiBox(title = "index - floccus bookmarks (${state.prefixConfig.floccusClean})") {
                        val floccusLinked = state.floccusSourceLabel != "not linked" || state.floccusBookmarks.isNotEmpty()
                        val syncAge = if (state.floccusLastSyncedMs <= 0L) {
                            "never"
                        } else {
                            val mins = ((System.currentTimeMillis() - state.floccusLastSyncedMs) / 60_000L).coerceAtLeast(0L)
                            if (mins == 0L) "just now" else "${mins}m ago"
                        }
                        AsciiText(
                            text = if (floccusLinked) {
                                "synced: ${state.floccusBookmarks.size} bookmarks  |  last check: $syncAge"
                            } else {
                                "status: not linked  |  auto-detects Google Drive/bookmarks.xbel"
                            },
                            style = AsciiType.body,
                            color = if (floccusLinked) c.good else c.accent3,
                        )
                        AsciiText(
                            text = if (state.isFloccusSyncing) {
                                "reading & parsing Floccus bookmarks file..."
                            } else {
                                "source: ${state.floccusSourceLabel} (live auto-reload on file change; folder paths searchable)"
                            },
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        AsciiToggleRow(
                            label = "include Floccus in unified & ${state.prefixConfig.bookmarksClean} search",
                            subtitle = if (state.floccusUnifiedSearch) {
                                "unified ON: appears in ALL, `${state.prefixConfig.bookmarksClean}`, and `${state.prefixConfig.floccusClean}`"
                            } else {
                                "separated: only appears under `${state.prefixConfig.floccusClean} <query>` (and @alias)"
                            },
                            checked = state.floccusUnifiedSearch,
                            onCheckedChange = onFloccusUnifiedSearchChange,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = if (state.isFloccusSyncing) "syncing..." else "pick .xbel / .html",
                                onClick = onPickFloccusFileClick,
                                enabled = !state.isFloccusSyncing,
                                primary = !floccusLinked,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                            AsciiButton(
                                label = "auto-detect",
                                onClick = onAutoDetectFloccusClick,
                                enabled = !state.isFloccusSyncing,
                                primary = floccusLinked,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                        }
                        if (floccusLinked) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AsciiButton(
                                    label = "sync now",
                                    onClick = onSyncFloccusNowClick,
                                    enabled = !state.isFloccusSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp),
                                )
                                AsciiButton(
                                    label = "unlink",
                                    onClick = onUnlinkFloccusClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp),
                                )
                            }
                        }
                    }

                    // On-Demand External Offline Dictionary Box
                    AsciiBox(title = "index - offline dictionary (on-demand)") {
                        AsciiText(
                            text = if (state.isDictionaryInstalled) {
                                "status: linked (${state.dictionaryWordCount} words)  |  idle RAM: 0 MB"
                            } else {
                                "status: not linked  |  tapped into only when you type `${state.prefixConfig.dictionaryClean} <word>`"
                            },
                            style = AsciiType.body,
                            color = if (state.isDictionaryInstalled) c.good else c.accent2,
                        )
                        AsciiText(
                            text = if (state.isDictionaryIndexing) {
                                "building 2-letter byte-offset index..."
                            } else {
                                "source: ${state.dictionarySourceName} (supports .tsv, .csv, .json, .json.gz)"
                            },
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsciiButton(
                                label = if (state.isDictionaryIndexing) "indexing..." else "load dictionary file",
                                onClick = onImportDictionaryFileClick,
                                enabled = !state.isDictionaryIndexing,
                                primary = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                            AsciiButton(
                                label = "scan Download/",
                                onClick = onAutoDetectDownloadsDictionary,
                                enabled = !state.isDictionaryIndexing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                            )
                        }
                        if (state.isDictionaryInstalled) {
                            Spacer(Modifier.height(6.dp))
                            AsciiButton(
                                label = "unlink dictionary file",
                                onClick = onRemoveDictionaryClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp),
                            )
                        }
                        if (state.jsonStatusMessage != null) {
                            Spacer(Modifier.height(4.dp))
                            AsciiText(
                                text = state.jsonStatusMessage,
                                style = AsciiType.small,
                                color = if (state.jsonStatusMessage.startsWith("!")) c.error else c.good,
                            )
                        }
                    }

                    AsciiBox(title = "index - local storage index") {
                        val ageText = if (state.lastIndexedTimestampMs <= 0L) {
                            "never indexed"
                        } else {
                            val mins = ((System.currentTimeMillis() - state.lastIndexedTimestampMs) / 60_000L).coerceAtLeast(0L)
                            if (mins == 0L) "just now" else "${mins}m ago"
                        }
                        AsciiText(
                            text = "folders: ${state.indexedFolderCount}  |  files: ${state.indexedFileCount}  |  contacts: ${state.contacts.size}",
                            style = AsciiType.body,
                            color = c.accent,
                        )
                        AsciiText(
                            text = "last sync: ${if (state.isIndexingInProgress) "indexing now..." else ageText}",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        AsciiToggleRow(
                            label = "auto-index storage every 1 hour",
                            checked = state.hourlyAutoIndexEnabled,
                            onCheckedChange = onHourlyAutoIndexChange,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiButton(
                            label = if (state.isIndexingInProgress) "indexing..." else "re-index storage now",
                            onClick = onRebuildIndexNow,
                            enabled = !state.isIndexingInProgress,
                            primary = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                        )
                    }

                    AsciiBox(title = "index - excluded folders (${state.excludedFolders.size})") {
                        var newFolderInput by remember { mutableStateOf(TextFieldValue("")) }
                        AsciiText(
                            text = "pick an exact folder path (safe when multiple folders share the same name) or type a path / folder name:",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiButton(
                            label = "+ pick specific folder (exact path)",
                            primary = true,
                            onClick = onPickExcludedFolder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        AsciiTextField(
                            label = "or add exact path / folder name manually",
                            promptPrefix = "- ",
                            value = newFolderInput,
                            onValueChange = { newFolderInput = it },
                            placeholder = "Audiobooks/!Smart, .Statuses, Backups",
                            trailingControl = {
                                AsciiButton(
                                    label = "+ add",
                                    primary = true,
                                    onClick = {
                                        if (newFolderInput.text.isNotBlank()) {
                                            onAddExcludedFolder(newFolderInput.text)
                                            newFolderInput = TextFieldValue("")
                                        }
                                    },
                                )
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.excludedFolders.forEach { folderPattern ->
                                val displayLabel = folderPattern.removePrefix("/storage/emulated/0/")
                                AsciiButton(
                                    label = "$displayLabel x",
                                    onClick = { onRemoveExcludedFolder(folderPattern) },
                                    modifier = Modifier,
                                )
                            }
                        }
                    }

                    AsciiBox(title = "index - excluded file types (${state.excludedExtensions.size})") {
                        var newExtInput by remember { mutableStateOf(TextFieldValue("")) }
                        AsciiText(
                            text = "skip files with these extensions during indexing (e.g. .dat, .tmp, .log, .sabp.dat):",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiTextField(
                            label = "add file extension(s) to ignore",
                            promptPrefix = "*.",
                            value = newExtInput,
                            onValueChange = { newExtInput = it },
                            placeholder = "dat, tmp, log, bak",
                            trailingControl = {
                                AsciiButton(
                                    label = "+ add",
                                    primary = true,
                                    onClick = {
                                        if (newExtInput.text.isNotBlank()) {
                                            onAddExcludedExtension(newExtInput.text)
                                            newExtInput = TextFieldValue("")
                                        }
                                    },
                                )
                            },
                        )
                        val commonJunkExts = remember { listOf("dat", "tmp", "log", "bak", "cache", "exo") }
                        val remainingSuggestions = commonJunkExts.filter { it !in state.excludedExtensions }
                        if (remainingSuggestions.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            AsciiText(
                                text = "quick add common junk types:",
                                style = AsciiType.small,
                                color = c.dim,
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                remainingSuggestions.forEach { ext ->
                                    AsciiButton(
                                        label = "+ .$ext",
                                        onClick = { onAddExcludedExtension(ext) },
                                    )
                                }
                            }
                        }
                        if (state.excludedExtensions.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.excludedExtensions.forEach { ext ->
                                    AsciiButton(
                                        label = "*.$ext x",
                                        onClick = { onRemoveExcludedExtension(ext) },
                                    )
                                }
                            }
                        }
                    }

                    AsciiBox(title = "index - hidden search results (${state.hiddenItemKeys.size})") {
                        if (state.hiddenItemKeys.isEmpty()) {
                            AsciiText(
                                text = "no hidden items yet. Long-press any result or open Actions -> Hide from results to hide specific files, apps, contacts, or bookmarks.",
                                style = AsciiType.small,
                                color = c.dim,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsciiText(
                                    text = "tap [show] to restore an item to search results:",
                                    style = AsciiType.small,
                                    color = c.dim,
                                    modifier = Modifier.weight(1f),
                                )
                                AsciiButton(
                                    label = "unhide all",
                                    onClick = onClearHiddenItems,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                state.hiddenItemKeys.sorted().forEach { key ->
                                    val readable = key
                                        .replace("file:/storage/emulated/0/", "[file] ")
                                        .replace("file:", "[file] ")
                                        .replace("app:", "[app] ")
                                        .replace("shortcut:", "[cut] ")
                                        .replace("contact:", "[contact] ")
                                        .replace("bm:", "[bm] ")
                                        .replace("floccus:", "[fl] ")
                                        .replace("sys:", "[sys] ")
                                        .replace("hist:", "[hist] ")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AsciiText(
                                            text = readable,
                                            style = AsciiType.small,
                                            color = c.fg,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f),
                                        )
                                        AsciiButton(
                                            label = "show",
                                            onClick = { onUnhideItemKey(key) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.THEME -> {
                    AsciiBox(title = "theme - mode & color palette") {
                        AsciiText(
                            text = "overlay and main app share this theme automatically unless 'force dark glass' is enabled in overlay settings.",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiInlineSegmentedRow(
                            label = "theme mode",
                            selectedValue = state.themeMode,
                            options = listOf(
                                ThemeMode.System to "sys",
                                ThemeMode.Dark to "dark",
                                ThemeMode.Light to "light",
                            ),
                            onSelect = onThemeModeChange,
                        )
                        AsciiInlineSegmentedRow(
                            label = "color palette",
                            selectedValue = state.paletteChoice,
                            options = listOf(
                                PaletteChoice.DRACULA to "dracula",
                                PaletteChoice.MOSS to "moss",
                                PaletteChoice.EMBER to "ember",
                                PaletteChoice.LAGOON to "lagoon",
                            ),
                            onSelect = onPaletteChoiceChange,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiToggleRow(
                            label = "monochrome terminal tint on app icons",
                            checked = state.monochromeAppIcons,
                            onCheckedChange = onMonochromeAppIconsChange,
                        )
                        AsciiText(
                            text = "desaturates launcher icons inside the 4x2 terminal frame so they blend with your palette",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                    }
                }

                SettingsSection.ROUTING -> {
                    val p = state.prefixConfig
                    var filesField by remember(p.files) { mutableStateOf(TextFieldValue(p.files, TextRange(p.files.length))) }
                    var pipesField by remember(p.pipes) { mutableStateOf(TextFieldValue(p.pipes, TextRange(p.pipes.length))) }
                    var bookmarksField by remember(p.bookmarks) { mutableStateOf(TextFieldValue(p.bookmarks, TextRange(p.bookmarks.length))) }
                    var appsField by remember(p.apps) { mutableStateOf(TextFieldValue(p.apps, TextRange(p.apps.length))) }
                    var histField by remember(p.history) { mutableStateOf(TextFieldValue(p.history, TextRange(p.history.length))) }
                    var contactsField by remember(p.contacts) { mutableStateOf(TextFieldValue(p.contacts, TextRange(p.contacts.length))) }
                    var dictField by remember(p.dictionary) { mutableStateOf(TextFieldValue(p.dictionary, TextRange(p.dictionary.length))) }
                    var clipField by remember(p.clipboard) { mutableStateOf(TextFieldValue(p.clipboard, TextRange(p.clipboard.length))) }
                    var setField by remember(p.systemSettings) { mutableStateOf(TextFieldValue(p.systemSettings, TextRange(p.systemSettings.length))) }
                    var ythField by remember(p.youtubeHistory) { mutableStateOf(TextFieldValue(p.youtubeHistory, TextRange(p.youtubeHistory.length))) }
                    var floccusField by remember(p.floccus) { mutableStateOf(TextFieldValue(p.floccus, TextRange(p.floccus.length))) }

                    val pushPrefixUpdate: (String, String, String, String, String, String, String, String) -> Unit = { fVal, sVal, bVal, appVal, hVal, cVal, dVal, clVal ->
                        onPrefixConfigChange(
                            PrefixConfig(
                                files = fVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "f" },
                                pipes = sVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "s" },
                                bookmarks = bVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "b" },
                                apps = appVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "app" },
                                history = hVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "hist" },
                                contacts = cVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "c" },
                                dictionary = dVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "def" },
                                clipboard = clVal.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "clip" },
                                systemSettings = setField.text.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "set" },
                                youtubeHistory = ythField.text.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "yth" },
                                floccus = floccusField.text.trim().lowercase().filter { !it.isWhitespace() }.ifEmpty { "fl" },
                            )
                        )
                    }

                    AsciiBox(title = "routing - custom prefixes (f, s, b, fl, app, hist, c, def, clip)") {
                        AsciiText(
                            text = "change the command prefixes and row tags used to filter each category:",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "files prefix",
                                    promptPrefix = "> ",
                                    value = filesField,
                                    onValueChange = {
                                        filesField = it
                                        pushPrefixUpdate(it.text, pipesField.text, bookmarksField.text, appsField.text, histField.text, contactsField.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "f",
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "search pipes prefix",
                                    promptPrefix = "> ",
                                    value = pipesField,
                                    onValueChange = {
                                        pipesField = it
                                        pushPrefixUpdate(filesField.text, it.text, bookmarksField.text, appsField.text, histField.text, contactsField.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "s",
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "bookmarks prefix",
                                    promptPrefix = "> ",
                                    value = bookmarksField,
                                    onValueChange = {
                                        bookmarksField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, it.text, appsField.text, histField.text, contactsField.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "b",
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "apps prefix",
                                    promptPrefix = "> ",
                                    value = appsField,
                                    onValueChange = {
                                        appsField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, bookmarksField.text, it.text, histField.text, contactsField.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "app",
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "history prefix",
                                    promptPrefix = "> ",
                                    value = histField,
                                    onValueChange = {
                                        histField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, bookmarksField.text, appsField.text, it.text, contactsField.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "hist",
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "contacts prefix",
                                    promptPrefix = "> ",
                                    value = contactsField,
                                    onValueChange = {
                                        contactsField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, bookmarksField.text, appsField.text, histField.text, it.text, dictField.text, clipField.text)
                                    },
                                    placeholder = "c",
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "dictionary prefix",
                                    promptPrefix = "> ",
                                    value = dictField,
                                    onValueChange = {
                                        dictField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, bookmarksField.text, appsField.text, histField.text, contactsField.text, it.text, clipField.text)
                                    },
                                    placeholder = "def",
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "clipboard prefix",
                                    promptPrefix = "> ",
                                    value = clipField,
                                    onValueChange = {
                                        clipField = it
                                        pushPrefixUpdate(filesField.text, pipesField.text, bookmarksField.text, appsField.text, histField.text, contactsField.text, dictField.text, it.text)
                                    },
                                    placeholder = "clip",
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "settings prefix",
                                    promptPrefix = "> ",
                                    value = setField,
                                    onValueChange = {
                                        setField = it
                                        onPrefixConfigChange(
                                            PrefixConfig(
                                                files = filesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "f" },
                                                pipes = pipesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "s" },
                                                bookmarks = bookmarksField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "b" },
                                                apps = appsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "app" },
                                                history = histField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "hist" },
                                                contacts = contactsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "c" },
                                                dictionary = dictField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "def" },
                                                clipboard = clipField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "clip" },
                                                systemSettings = it.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "set" },
                                                youtubeHistory = ythField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "yth" },
                                                floccus = floccusField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "fl" },
                                            )
                                        )
                                    },
                                    placeholder = "set",
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "yt history prefix",
                                    promptPrefix = "> ",
                                    value = ythField,
                                    onValueChange = {
                                        ythField = it
                                        onPrefixConfigChange(
                                            PrefixConfig(
                                                files = filesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "f" },
                                                pipes = pipesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "s" },
                                                bookmarks = bookmarksField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "b" },
                                                apps = appsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "app" },
                                                history = histField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "hist" },
                                                contacts = contactsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "c" },
                                                dictionary = dictField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "def" },
                                                clipboard = clipField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "clip" },
                                                systemSettings = setField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "set" },
                                                youtubeHistory = it.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "yth" },
                                                floccus = floccusField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "fl" },
                                            )
                                        )
                                    },
                                    placeholder = "yth",
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.weight(1f)) {
                                AsciiTextField(
                                    label = "floccus prefix",
                                    promptPrefix = "> ",
                                    value = floccusField,
                                    onValueChange = {
                                        floccusField = it
                                        onPrefixConfigChange(
                                            PrefixConfig(
                                                files = filesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "f" },
                                                pipes = pipesField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "s" },
                                                bookmarks = bookmarksField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "b" },
                                                apps = appsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "app" },
                                                history = histField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "hist" },
                                                contacts = contactsField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "c" },
                                                dictionary = dictField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "def" },
                                                clipboard = clipField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "clip" },
                                                systemSettings = setField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "set" },
                                                youtubeHistory = ythField.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "yth" },
                                                floccus = it.text.trim().lowercase().filter { ch -> !ch.isWhitespace() }.ifEmpty { "fl" },
                                            )
                                        )
                                    },
                                    placeholder = "fl",
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        AsciiButton(
                            label = "reset default prefixes (f, s, b, fl, app, hist, c, def, clip, set, yth)",
                            onClick = onResetPrefixConfig,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp),
                        )
                    }

                    AsciiBox(title = "routing - browser & external text") {
                        val browserOptions = remember(state.installedBrowsers) {
                            listOf("auto" to "System Default (Auto)") +
                                state.installedBrowsers.map { it.packageName to it.label }
                        }
                        AsciiDropdownRow(
                            label = "default browser",
                            subtitle = "opens web links & search pipes",
                            selectedValue = state.preferredBrowserPackage,
                            options = browserOptions,
                            onSelect = onPreferredBrowserChange,
                        )
                        AsciiInlineSegmentedRow(
                            label = "whatsapp target (wa / wab)",
                            subtitle = "default for unsaved numbers & contacts",
                            selectedValue = state.whatsAppFlavor,
                            options = listOf(
                                WhatsAppFlavor.BOTH to "both",
                                WhatsAppFlavor.PERSONAL to "wa",
                                WhatsAppFlavor.BUSINESS to "wa.b",
                            ),
                            onSelect = onWhatsAppFlavorChange,
                        )
                        var countryCodeField by remember(state.whatsAppCountryCode) {
                            mutableStateOf(
                                TextFieldValue(
                                    state.whatsAppCountryCode,
                                    TextRange(state.whatsAppCountryCode.length),
                                )
                            )
                        }
                        AsciiTextField(
                            label = "whatsapp default country code (empty = raw digits)",
                            promptPrefix = "+",
                            value = countryCodeField,
                            onValueChange = { next ->
                                val filtered = next.text.filter { it.isDigit() }.take(4)
                                countryCodeField = TextFieldValue(filtered, TextRange(filtered.length))
                                onWhatsAppCountryCodeChange(filtered)
                            },
                            placeholder = "977",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        AsciiInlineSegmentedRow(
                            label = "share text action",
                            subtitle = "when sharing or selecting text",
                            selectedValue = state.externalTextMode,
                            options = listOf(
                                ExternalTextMode.OPEN_OVERLAY to "overlay",
                                ExternalTextMode.OPEN_PROMPT to "prompt",
                                ExternalTextMode.DIRECT_PIPE to "pipe",
                            ),
                            onSelect = onExternalTextModeChange,
                        )
                        AsciiToggleRow(
                            label = "auto-launch on exact @alias",
                            subtitle = "runs #1 match immediately when you type an exact custom alias",
                            checked = state.autoLaunchExactAlias,
                            onCheckedChange = onAutoLaunchExactAliasChange,
                        )
                        AsciiToggleRow(
                            label = "record local command history",
                            checked = state.historyEnabled,
                            onCheckedChange = onHistoryEnabledChange,
                        )
                        Spacer(Modifier.height(6.dp))
                        AsciiButton(
                            label = "copy pipe://search?q=%s url",
                            onClick = {
                                clipboard.setText(AnnotatedString("pipe://search?q=%s"))
                                onSetJsonStatus("ok: copied pipe://search?q=%s")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                        )
                        if (state.jsonStatusMessage != null) {
                            Spacer(Modifier.height(4.dp))
                            AsciiText(
                                text = state.jsonStatusMessage,
                                style = AsciiType.small,
                                color = c.good,
                            )
                        }
                    }

                }

                SettingsSection.BACKUP -> {
                    AsciiBox(title = "backup - full state v3 json (2x2)") {
                        AsciiText(
                            text = "exports & restores full app state: pipes, bookmarks, youtube watch history, floccus bookmarks, aliases, dictionary link, overlay, theme & tracker settings:",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AsciiButton(
                                    label = "export file",
                                    onClick = onExportJsonToFile,
                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                )
                                AsciiButton(
                                    label = "import file",
                                    onClick = onImportJsonFromFile,
                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AsciiButton(
                                    label = "copy json",
                                    onClick = onOpenJsonExportDialog,
                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                )
                                AsciiButton(
                                    label = "paste json",
                                    onClick = onOpenJsonImportDialog,
                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                )
                            }
                        }
                        if (state.jsonStatusMessage != null) {
                            Spacer(Modifier.height(6.dp))
                            AsciiText(
                                text = state.jsonStatusMessage,
                                style = AsciiType.small,
                                color = if (state.jsonStatusMessage.startsWith("!")) c.error else c.good,
                            )
                        }
                    }

                    AsciiDangerBox(title = "danger zone") {
                        AsciiText(
                            text = "restores the ${com.sujan.pipe.model.DefaultEngines.LIST.size} default search pipes including ytt, ytw, ytm (undo within 6s):",
                            style = AsciiType.small,
                            color = c.dim,
                        )
                        Spacer(Modifier.height(8.dp))
                        val src = remember { MutableInteractionSource() }
                        val pressed by src.collectIsPressedAsState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(if (pressed) c.error else c.surface)
                                .clickable(
                                    interactionSource = src,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onResetDefaults,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsciiText(
                                text = "[reset pipes]",
                                style = AsciiType.title,
                                color = if (pressed) c.bg else c.error,
                            )
                        }
                    }

                    AsciiBox(title = "about") {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val cols = rememberCols(AsciiType.small)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AsciiText("pipe v2.10.0 (release)", style = AsciiType.title, color = c.purple)
                                AsciiText(leader("package", "com.sujan.pipe", cols), style = AsciiType.small, color = c.dim, softWrap = false)
                                AsciiText(leader("yt watch history", "${state.prefixConfig.youtubeHistoryClean} <query> (100% offline)", cols), style = AsciiType.small, color = c.accent2, softWrap = false)
                                AsciiText(leader("floccus bookmarks", "${state.prefixConfig.floccusClean} <query> (live .xbel)", cols), style = AsciiType.small, color = c.accent3, softWrap = false)
                                AsciiText(leader("t9 calculator", "= / calc (built-in T9 pad)", cols), style = AsciiType.small, color = c.accent, softWrap = false)
                                AsciiText(leader("system settings", "${state.prefixConfig.systemSettingsClean} <dev|spot|dns|notif>", cols), style = AsciiType.small, color = c.accent2, softWrap = false)
                                AsciiText(leader("whatsapp / biz", "wa <num> / wab <num>", cols), style = AsciiType.small, color = c.good, softWrap = false)
                                AsciiText(leader("timer & alarm", "timer 12m / alarm 06:30", cols), style = AsciiType.small, color = c.warn, softWrap = false)
                                AsciiText(leader("dictionary", "${state.prefixConfig.dictionaryClean} <word> (0 MB idle)", cols), style = AsciiType.small, color = c.accent2, softWrap = false)
                                AsciiText(leader("clipboard", "${state.prefixConfig.clipboardClean} (url / phone / text)", cols), style = AsciiType.small, color = c.accent3, softWrap = false)
                                AsciiText(leader("bookmarks", "${state.prefixConfig.bookmarksClean} <alias>", cols), style = AsciiType.small, color = c.accent2, softWrap = false)
                                AsciiText(leader("search pipes", "${state.prefixConfig.pipesClean} <keyword> <query>", cols), style = AsciiType.small, color = c.accent, softWrap = false)
                                AsciiText(leader("youtube time", "ytt / ytw / ytm <query>", cols), style = AsciiType.small, color = c.good, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Thumb-zone bottom Settings tabs with FULL NAMES (2 rows)
        Column(modifier = Modifier.fillMaxWidth().background(c.bg)) {
            val tabRow1 = listOf(
                Triple("overlay", PipeActionGlyph.OVERLAY, SettingsSection.OVERLAY),
                Triple("index", PipeActionGlyph.SYS_STORAGE, SettingsSection.INDEX),
                Triple("theme", PipeActionGlyph.THEME, SettingsSection.THEME),
            )
            val tabRow2 = listOf(
                Triple("routing", PipeActionGlyph.ROUTING, SettingsSection.ROUTING),
                Triple("backup", PipeActionGlyph.SAVE, SettingsSection.BACKUP),
            )
            listOf(tabRow1, tabRow2).forEach { tabRow ->
                AsciiRule(glyph = "-", color = c.dim)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .background(c.bg)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabRow.forEach { (lbl, glyph, sec) ->
                        val active = activeSection == sec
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
                                    onClick = { onSelectSettingsSection(sec) },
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

    if (settingsAliasTarget != null) {
        val t = settingsAliasTarget!!
        AsciiSetAliasDialog(
            target = t,
            onSave = { newAlias ->
                onSaveUniversalAlias(t.targetKey, newAlias, t.label, t.category, t.subtitle)
                settingsAliasTarget = null
            },
            onRemove = {
                onRemoveUniversalAlias(t.targetKey)
                settingsAliasTarget = null
            },
            onDismiss = { settingsAliasTarget = null },
        )
    }

    if (state.jsonDialogMode != null) {
        val initial = if (state.jsonDialogMode == JsonDialogMode.EXPORT) onExportJsonString() else ""
        var textVal by remember(state.jsonDialogMode, initial) {
            mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
        }
        var err by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = onCloseJsonDialog) {
            Column(
                modifier = Modifier.fillMaxWidth().background(c.bg).padding(12.dp).imePadding(),
            ) {
                AsciiBox(title = if (state.jsonDialogMode == JsonDialogMode.EXPORT) "export json?" else "import json?", isModal = true) {
                    AsciiTextField(
                        label = "full v2 backup json (pipes, bookmarks, prefixes, folders)",
                        promptPrefix = "> ",
                        value = textVal,
                        onValueChange = { textVal = it; err = null },
                        errorText = err,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        AsciiButton("close", onCloseJsonDialog)
                        if (state.jsonDialogMode == JsonDialogMode.EXPORT) {
                            AsciiButton("copy", {
                                clipboard.setText(AnnotatedString(textVal.text))
                                onSetJsonStatus("ok: copied full v2 json to clipboard")
                                onCloseJsonDialog()
                            }, primary = true)
                        } else {
                            AsciiButton("import", { err = onImportJsonString(textVal.text) }, primary = true)
                        }
                    }
                }
            }
        }
    }
}
