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
fun PipeApp(
    state: PipeUiState,
    onNavigate: (PipeView) -> Unit,
    onSearchInputChange: (TextFieldValue) -> Unit,
    onChipClick: (SearchEngine) -> Unit,
    onAliasPillClick: (String) -> Unit,
    onSubmitPrimaryAction: () -> Unit,
    onSubmitEngineAction: (com.sujan.pipe.domain.PaletteItem.EngineAction) -> Unit = {},
    onOpenDirectUrl: (String) -> Unit = {},
    onOpenSystemSetting: (SystemSettingShortcut) -> Unit = {},
    onLaunchAppShortcut: (AppShortcutItem) -> Unit = {},
    onSaveUniversalAlias: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveUniversalAlias: (String) -> Unit = {},
    onExecuteDirectNumber: (com.sujan.pipe.domain.PaletteItem.DirectNumberAction, DirectNumberPrimaryMode) -> Unit = { _, _ -> },
    onExecuteTimerAlarm: (com.sujan.pipe.domain.PaletteItem.TimerAlarmAction, Boolean) -> Unit = { _, _ -> },
    onInsertCalendarEvent: (com.sujan.pipe.domain.ParsedCalendarEvent, Boolean) -> Unit = { _, _ -> },
    onSelectDictionaryItem: (com.sujan.pipe.domain.PaletteItem.DictionaryAction) -> Unit = {},
    onDismissDictionaryDialog: () -> Unit = {},
    onImportDictionaryFileClick: () -> Unit = {},
    onAutoDetectDownloadsDictionary: () -> Unit = {},
    onRemoveDictionaryClick: () -> Unit = {},
    onOpenYouTubeWatch: (YouTubeWatchEntry, Boolean) -> Unit = { _, _ -> },
    onSetupYouTubeHistoryClick: () -> Unit = {},
    onDeleteYouTubeWatch: (YouTubeWatchEntry) -> Unit = {},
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
    onOpenFloccusBookmark: (FloccusBookmarkItem) -> Unit = {},
    onSetupFloccusClick: () -> Unit = {},
    onFloccusUnifiedSearchChange: (Boolean) -> Unit = {},
    onPickFloccusFileClick: () -> Unit = {},
    onAutoDetectFloccusClick: () -> Unit = {},
    onSyncFloccusNowClick: () -> Unit = {},
    onUnlinkFloccusClick: () -> Unit = {},
    onExecuteClipboardAction: (com.sujan.pipe.domain.PaletteItem.ClipboardAction) -> Unit = {},
    onOpenBookmark: (PipeBookmark) -> Unit,
    onOpenLocalFile: (LocalFileItem) -> Unit,
    onShareLocalFile: (LocalFileItem) -> Unit = {},
    onPreviewImageFile: (LocalFileItem?) -> Unit = {},
    onLaunchInstalledApp: (InstalledAppItem) -> Unit = {},
    onAppInfoInstalledApp: (InstalledAppItem) -> Unit = {},
    onUninstallInstalledApp: (InstalledAppItem) -> Unit = {},
    onBookmarkLocalFile: (LocalFileItem) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit = {},
    onQuickSaveContact: (String, String) -> Unit = { _, _ -> },
    onQuickSaveBookmark: (String, String, String, BookmarkKind, String, String?) -> Unit = { _, _, _, _, _, _ -> },
    onQuickSavePipe: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    onQuickRemoveItem: (Boolean, String, Boolean) -> Unit = { _, _, _ -> },
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onRerunHistory: (SearchHistoryEntry) -> Unit,
    onFillHistory: (SearchHistoryEntry) -> Unit,
    onDeleteHistory: (SearchHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onAddBookmarkClick: () -> Unit,
    onEditBookmarkClick: (PipeBookmark) -> Unit,
    onDeleteBookmarkClick: (PipeBookmark) -> Unit,
    onBookmarkFormAliasChange: (TextFieldValue) -> Unit,
    onBookmarkFormTitleChange: (TextFieldValue) -> Unit,
    onBookmarkFormTargetChange: (TextFieldValue) -> Unit,
    onBookmarkFormTagsChange: (TextFieldValue) -> Unit = {},
    onBookmarkFormKindChange: (BookmarkKind) -> Unit,
    onBookmarkFormSave: () -> Unit,
    onBookmarkFormCancel: () -> Unit,
    onAddEngineClick: () -> Unit,
    onEditEngineClick: (SearchEngine) -> Unit,
    onDeleteEngineClick: (SearchEngine) -> Unit,
    onMoveEngineUp: (Int) -> Unit,
    onMoveEngineDown: (Int) -> Unit,
    onSetDefaultEngine: (String) -> Unit,
    onFormNameChange: (TextFieldValue) -> Unit,
    onFormKeywordChange: (TextFieldValue) -> Unit,
    onFormUrlChange: (TextFieldValue) -> Unit,
    onFormColorChange: (EngineColorRole) -> Unit,
    onFormDefaultChange: (Boolean) -> Unit,
    onFormSave: () -> Unit,
    onFormCancel: () -> Unit,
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
    onOverlayOpacityChange: (Float) -> Unit = {},
    onOverlayDimChange: (Float) -> Unit = {},
    onOverlayBlurChange: (Int) -> Unit = {},
    onOverlayCornerChange: (Int) -> Unit = {},
    onOverlayBottomChange: (Boolean) -> Unit = {},
    onOverlayForceDarkChange: (Boolean) -> Unit = {},
    onOverlayIdleChange: (Boolean) -> Unit = {},
    onSelectSettingsSection: (SettingsSection) -> Unit = {},
    onHourlyAutoIndexChange: (Boolean) -> Unit = {},
    onRebuildIndexNow: () -> Unit = {},
    onPreferredBrowserChange: (String) -> Unit = {},
    onWhatsAppFlavorChange: (WhatsAppFlavor) -> Unit = {},
    onWhatsAppCountryCodeChange: (String) -> Unit = {},
    onAddExcludedFolder: (String) -> Unit = {},
    onRemoveExcludedFolder: (String) -> Unit = {},
    onPickExcludedFolder: () -> Unit = {},
    onAddExcludedExtension: (String) -> Unit = {},
    onRemoveExcludedExtension: (String) -> Unit = {},
    onUnhideItemKey: (String) -> Unit = {},
    onClearHiddenItems: () -> Unit = {},
    onSearchBoxPrefixChange: (String) -> Unit = {},
    onSearchBoxPlaceholderChange: (String) -> Unit = {},
    onShowScopeBadgeChange: (Boolean) -> Unit = {},
    onShowMenuBtnChange: (Boolean) -> Unit = {},
    onAutoLaunchExactAliasChange: (Boolean) -> Unit = {},
    onPrefixConfigChange: (PrefixConfig) -> Unit = {},
    onResetPrefixConfig: () -> Unit = {},
    onLaunchOverlayPreview: () -> Unit,
    onPinOverlayShortcut: () -> Unit,
    onOpenDefaultAppsSettings: () -> Unit,
    onUndo: () -> Unit,
    onDismissUndo: () -> Unit,
) {
    PipeTheme(mode = state.themeMode, palette = state.paletteChoice.palette) {
        val c = LocalAscii.current
        val clipboard = LocalClipboardManager.current
        CellGrid(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .safeDrawingPadding()
                .imePadding(),
        ) { _ ->
            Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when (state.activeView) {
                    PipeView.PROMPT -> PipePromptScreen(
                        state = state,
                        onNavigate = onNavigate,
                        onSearchInputChange = onSearchInputChange,
                        onChipClick = onChipClick,
                        onAliasPillClick = onAliasPillClick,
                        onSubmitPrimaryAction = onSubmitPrimaryAction,
                        onSubmitEngineAction = onSubmitEngineAction,
                        onOpenDirectUrl = onOpenDirectUrl,
                        onOpenSystemSetting = onOpenSystemSetting,
                        onLaunchAppShortcut = onLaunchAppShortcut,
                        onSaveUniversalAlias = onSaveUniversalAlias,
                        onRemoveUniversalAlias = onRemoveUniversalAlias,
                        onExecuteDirectNumber = onExecuteDirectNumber,
                        onExecuteTimerAlarm = onExecuteTimerAlarm,
                        onInsertCalendarEvent = onInsertCalendarEvent,
                        onSelectDictionaryItem = onSelectDictionaryItem,
                        onOpenYouTubeWatch = onOpenYouTubeWatch,
                        onSetupYouTubeHistoryClick = onSetupYouTubeHistoryClick,
                        onDeleteYouTubeWatch = onDeleteYouTubeWatch,
                        onRequestYouTubeListenerAccess = onRequestYouTubeListenerAccess,
                        onOpenFloccusBookmark = onOpenFloccusBookmark,
                        onSetupFloccusClick = onSetupFloccusClick,
                        onExecuteClipboardAction = onExecuteClipboardAction,
                        onOpenBookmark = onOpenBookmark,
                        onOpenLocalFile = onOpenLocalFile,
                        onShareLocalFile = onShareLocalFile,
                        onPreviewImageFile = onPreviewImageFile,
                        onLaunchInstalledApp = onLaunchInstalledApp,
                        onAppInfoInstalledApp = onAppInfoInstalledApp,
                        onUninstallInstalledApp = onUninstallInstalledApp,
                        onBookmarkLocalFile = onBookmarkLocalFile,
                        onCallContact = onCallContact,
                        onSmsContact = onSmsContact,
                        onWhatsAppContact = onWhatsAppContact,
                        onWhatsAppBusinessContact = onWhatsAppBusinessContact,
                        onQuickSaveContact = onQuickSaveContact,
                        onQuickSaveBookmark = onQuickSaveBookmark,
                        onQuickSavePipe = onQuickSavePipe,
                        onQuickRemoveItem = onQuickRemoveItem,
                        onRequestContactsPermission = onRequestContactsPermission,
                        onRequestFilesPermission = onRequestFilesPermission,
                        onRerunHistory = onRerunHistory,
                        onFillHistory = onFillHistory,
                        onDeleteHistory = onDeleteHistory,
                        onClearHistory = onClearHistory,
                        onLaunchOverlay = onLaunchOverlayPreview,
                    )
                    PipeView.BOOKMARKS, PipeView.ENGINES -> PipeLibraryScreen(
                        initialTab = if (state.bookmarkForm.isOpen) LibraryTab.BOOKMARKS else LibraryTab.PIPES,
                        engines = state.engines,
                        bookmarks = state.bookmarks,
                        history = state.history,
                        universalAliases = state.universalAliases,
                        prefixes = state.prefixConfig,
                        onSaveUniversalAlias = onSaveUniversalAlias,
                        onRemoveUniversalAlias = onRemoveUniversalAlias,
                        onOpenSystemSetting = onOpenSystemSetting,
                        engineForm = state.engineForm,
                        bookmarkForm = state.bookmarkForm,
                        onBack = { onNavigate(PipeView.PROMPT) },
                        onOpenBookmark = onOpenBookmark,
                        onAddBookmarkClick = onAddBookmarkClick,
                        onEditBookmarkClick = onEditBookmarkClick,
                        onDeleteBookmarkClick = onDeleteBookmarkClick,
                        onBookmarkAliasChange = onBookmarkFormAliasChange,
                        onBookmarkTitleChange = onBookmarkFormTitleChange,
                        onBookmarkTargetChange = onBookmarkFormTargetChange,
                        onBookmarkTagsChange = onBookmarkFormTagsChange,
                        onBookmarkKindChange = onBookmarkFormKindChange,
                        onBookmarkSave = onBookmarkFormSave,
                        onBookmarkCancel = onBookmarkFormCancel,
                        onAddEngineClick = onAddEngineClick,
                        onEditEngineClick = onEditEngineClick,
                        onDeleteEngineClick = onDeleteEngineClick,
                        onMoveEngineUp = onMoveEngineUp,
                        onMoveEngineDown = onMoveEngineDown,
                        onSetDefaultEngine = onSetDefaultEngine,
                        onEngineNameChange = onFormNameChange,
                        onEngineKeywordChange = onFormKeywordChange,
                        onEngineUrlChange = onFormUrlChange,
                        onEngineColorChange = onFormColorChange,
                        onEngineDefaultChange = onFormDefaultChange,
                        onEngineSave = onFormSave,
                        onEngineCancel = onFormCancel,
                        onRerunHistory = onRerunHistory,
                        onFillHistory = { entry ->
                            onFillHistory(entry)
                            onNavigate(PipeView.PROMPT)
                        },
                        onDeleteHistory = onDeleteHistory,
                        onClearHistory = onClearHistory,
                    )
                    PipeView.SETTINGS -> PipeSettingsScreen(
                        state = state,
                        onBack = { onNavigate(PipeView.PROMPT) },
                        onThemeModeChange = onThemeModeChange,
                        onPaletteChoiceChange = onPaletteChoiceChange,
                        onMonochromeAppIconsChange = onMonochromeAppIconsChange,
                        onHistoryEnabledChange = onHistoryEnabledChange,
                        onExternalTextModeChange = onExternalTextModeChange,
                        onResetDefaults = onResetDefaults,
                        onOpenJsonExportDialog = onOpenJsonExportDialog,
                        onOpenJsonImportDialog = onOpenJsonImportDialog,
                        onExportJsonToFile = onExportJsonToFile,
                        onImportJsonFromFile = onImportJsonFromFile,
                        onCloseJsonDialog = onCloseJsonDialog,
                        onExportJsonString = onExportJsonString,
                        onImportJsonString = onImportJsonString,
                        onSetJsonStatus = onSetJsonStatus,
                        onOverlayOpacityChange = onOverlayOpacityChange,
                        onOverlayDimChange = onOverlayDimChange,
                        onOverlayBlurChange = onOverlayBlurChange,
                        onOverlayCornerChange = onOverlayCornerChange,
                        onOverlayBottomChange = onOverlayBottomChange,
                        onOverlayForceDarkChange = onOverlayForceDarkChange,
                        onOverlayIdleChange = onOverlayIdleChange,
                        onSelectSettingsSection = onSelectSettingsSection,
                        onHourlyAutoIndexChange = onHourlyAutoIndexChange,
                        onRebuildIndexNow = onRebuildIndexNow,
                        onPreferredBrowserChange = onPreferredBrowserChange,
                        onWhatsAppFlavorChange = onWhatsAppFlavorChange,
                        onWhatsAppCountryCodeChange = onWhatsAppCountryCodeChange,
                        onAddExcludedFolder = onAddExcludedFolder,
                        onRemoveExcludedFolder = onRemoveExcludedFolder,
                        onPickExcludedFolder = onPickExcludedFolder,
                        onAddExcludedExtension = onAddExcludedExtension,
                        onRemoveExcludedExtension = onRemoveExcludedExtension,
                        onUnhideItemKey = onUnhideItemKey,
                        onClearHiddenItems = onClearHiddenItems,
                        onSearchBoxPrefixChange = onSearchBoxPrefixChange,
                        onSearchBoxPlaceholderChange = onSearchBoxPlaceholderChange,
                        onShowScopeBadgeChange = onShowScopeBadgeChange,
                        onShowMenuBtnChange = onShowMenuBtnChange,
                        onAutoLaunchExactAliasChange = onAutoLaunchExactAliasChange,
                        onPrefixConfigChange = onPrefixConfigChange,
                        onResetPrefixConfig = onResetPrefixConfig,
                        onImportDictionaryFileClick = onImportDictionaryFileClick,
                        onAutoDetectDownloadsDictionary = onAutoDetectDownloadsDictionary,
                        onRemoveDictionaryClick = onRemoveDictionaryClick,
                        onYouTubeHistoryEnabledChange = onYouTubeHistoryEnabledChange,
                        onYouTubeSaveThumbnailsChange = onYouTubeSaveThumbnailsChange,
                        onYouTubeResolveVideoIdChange = onYouTubeResolveVideoIdChange,
                        onYouTubeKeepAliveEnabledChange = onYouTubeKeepAliveEnabledChange,
                        onToggleYouTubeMonitoredPackage = onToggleYouTubeMonitoredPackage,
                        onResetYouTubeMonitoredPackages = onResetYouTubeMonitoredPackages,
                        onClearYouTubeMonitoredPackages = onClearYouTubeMonitoredPackages,
                        onRequestBatteryUnrestricted = onRequestBatteryUnrestricted,
                        onRequestYouTubeListenerAccess = onRequestYouTubeListenerAccess,
                        onImportYouTubeHistoryClick = onImportYouTubeHistoryClick,
                        onScanDownloadsYouTubeHistory = onScanDownloadsYouTubeHistory,
                        onExportYouTubeHistoryClick = onExportYouTubeHistoryClick,
                        onClearYouTubeHistoryClick = onClearYouTubeHistoryClick,
                        onFloccusUnifiedSearchChange = onFloccusUnifiedSearchChange,
                        onPickFloccusFileClick = onPickFloccusFileClick,
                        onAutoDetectFloccusClick = onAutoDetectFloccusClick,
                        onSyncFloccusNowClick = onSyncFloccusNowClick,
                        onUnlinkFloccusClick = onUnlinkFloccusClick,
                        onLaunchOverlayPreview = onLaunchOverlayPreview,
                        onPinOverlayShortcut = onPinOverlayShortcut,
                        onOpenDefaultAppsSettings = onOpenDefaultAppsSettings,
                        onRequestContactsPermission = onRequestContactsPermission,
                        onRequestFilesPermission = onRequestFilesPermission,
                        onOpenSystemSetting = onOpenSystemSetting,
                        onSaveUniversalAlias = onSaveUniversalAlias,
                        onRemoveUniversalAlias = onRemoveUniversalAlias,
                    )
                }
            }

            if (state.activeDictionaryEntry != null) {
                val entry = state.activeDictionaryEntry
                AsciiDictionaryDetailDialog(
                    entry = entry,
                    onCopy = {
                        clipboard.setText(AnnotatedString("${entry.word} (${entry.partOfSpeech}): ${entry.definition}"))
                        onSetJsonStatus("ok: copied definition for ${entry.word}")
                        onDismissDictionaryDialog()
                    },
                    onPipeToWiki = {
                        onDismissDictionaryDialog()
                        val url = "https://en.wikipedia.org/w/index.php?search=${java.net.URLEncoder.encode(entry.word, "UTF-8")}"
                        onOpenDirectUrl(url)
                    },
                    onDismiss = onDismissDictionaryDialog,
                )
            }

            if (state.previewImageFile != null) {
                AsciiImagePreviewDialog(
                    file = state.previewImageFile,
                    onOpen = {
                        onOpenLocalFile(state.previewImageFile)
                        onPreviewImageFile(null)
                    },
                    onShare = {
                        onShareLocalFile(state.previewImageFile)
                        onPreviewImageFile(null)
                    },
                    onDismiss = { onPreviewImageFile(null) },
                )
            }

            if (state.undoBanner != null) {
                AsciiUndoBanner(
                    message = state.undoBanner.message,
                    onUndo = onUndo,
                    onDismiss = onDismissUndo,
                )
            }
            }
        }
    }
}

@Composable
fun PipePromptStep1Preview() {
    val sampleEngine = com.sujan.pipe.model.DefaultEngines.LIST.first { it.keyword == "gh" }
    val sampleBookmark = com.sujan.pipe.model.PipeBookmark(
        id = "bm_dl",
        alias = "dl",
        title = "Downloads",
        target = "/storage/emulated/0/Download",
        kind = BookmarkKind.FOLDER,
    )
    val sampleContact = ContactItem(
        id = "c_1",
        displayName = "Kalika Prasad",
        phoneNumber = "9841234567",
    )
    val sampleFile = LocalFileItem(
        name = "citizenship_scan.pdf",
        absolutePath = "/storage/emulated/0/Documents/Legal/citizenship_scan.pdf",
        isDirectory = false,
        parentName = "Documents/Legal",
        sizeBytes = 840_000L,
    )
    val sampleApp = InstalledAppItem(
        label = "MiXplorer Silver",
        packageName = "com.mixplorer.silver",
    )
    val sampleResults = listOf(
        com.sujan.pipe.domain.PaletteItem.AppAction(sampleApp, "app:com.mixplorer.silver", 9500, 12),
        com.sujan.pipe.domain.PaletteItem.ContactAction(sampleContact, com.sujan.pipe.model.ContactQuickAction.CALL, "contact:9841234567", 8800, 8),
        com.sujan.pipe.domain.PaletteItem.BookmarkAction(sampleBookmark, "bm:bm_dl", 8200, 6),
        com.sujan.pipe.domain.PaletteItem.FileAction(sampleFile, "file:/storage/emulated/0/Documents/Legal/citizenship_scan.pdf", 7600, 3),
        com.sujan.pipe.domain.PaletteItem.EngineAction(sampleEngine, "compose", "https://github.com/search?q=compose", false, "eng:eng_github", 7000, 2),
    )

    PipeTheme(mode = ThemeMode.Dark, palette = PaletteChoice.MOSS.palette) {
        AsciiRaycastPaletteWindow(
            titlePath = "~/pipe",
            searchInput = TextFieldValue("kal"),
            onSearchInputChange = {},
            parsedCommand = com.sujan.pipe.domain.ParsedPromptCommand(PromptIntentMode.ALL, "kal"),
            results = sampleResults,
            hasContactsPermission = true,
            hasFilesPermission = true,
            launchError = null,
            focusRequester = remember { FocusRequester() },
            headerRightActions = {
                AsciiButton("=", {})
                AsciiButton("+", {})
                AsciiButton("lib", {})
                AsciiButton("set", {})
            },
            onAliasPillClick = {},
            onSubmitPrimary = {},
            onExecuteItem = {},
            onCallContact = {},
            onSmsContact = {},
            onWhatsAppContact = {},
            onScopeIntoFolder = {},
        )
    }
}
