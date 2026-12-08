package com.sujan.pipe

import android.app.SearchManager
import android.content.Intent
import android.os.Build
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

class PipeOverlayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_CALC_MODE = "com.sujan.pipe.EXTRA_OPEN_CALC_MODE"
        const val EXTRA_OPEN_QUICK_ADD = "com.sujan.pipe.EXTRA_OPEN_QUICK_ADD"
    }

    private data class OverlayLaunchSpec(
        val query: String,
        val openCalcMode: Boolean,
        val openQuickAdd: Boolean,
        val nonce: Long = System.nanoTime(),
    )

    private val repository by lazy { PipeRepository(applicationContext) }
    private var launchSpec by mutableStateOf(OverlayLaunchSpec("", false, false, 0L))

    override fun onCreate(savedInstanceState: Bundle?) {
        overridePendingTransition(0, 0)
        super.onCreate(savedInstanceState)

        val initialOpenCalc = intent?.getBooleanExtra(EXTRA_OPEN_CALC_MODE, false) == true
        val initialOpenQuickAdd = intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true
        val initialText = extractPrefill(intent)
        launchSpec = OverlayLaunchSpec(
            query = initialText,
            openCalcMode = initialOpenCalc,
            openQuickAdd = initialOpenQuickAdd,
        )

        val dimAmount = repository.loadOverlayDimAmount()
        val blurRadiusDp = repository.loadOverlayBlurRadiusDp()
        window?.let { w ->
            WindowCompat.setDecorFitsSystemWindows(w, false)
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusDp > 0) {
                w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            }
            if (initialOpenCalc) {
                w.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
            }
            w.attributes = w.attributes.apply {
                this.dimAmount = dimAmount
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusDp > 0) {
                    this.blurBehindRadius = (blurRadiusDp * resources.displayMetrics.density)
                        .toInt()
                        .coerceIn(0, 120)
                }
            }
        }

        val engines = repository.loadEngines()
        val bookmarks = repository.loadBookmarks()
        val prefixes = repository.loadPrefixConfig()
        val history = repository.loadHistory()
        val initialUsage = repository.loadUsageCounts()
        val initialUniversalAliases = repository.loadUniversalAliases()
        val initialHiddenItemKeys = repository.loadHiddenItemKeys()

        val forceDark = repository.loadOverlayForceDark()
        val resolvedMode = if (forceDark) ThemeMode.Dark else repository.loadThemeMode()
        val palette = repository.loadPaletteChoice().palette
        val cardOpacity = repository.loadOverlayOpacity()
        val cornerRadiusDp = repository.loadOverlayCornerRadiusDp()
        val bottomAnchored = repository.loadOverlayBottomAnchored()
        val showIdleSuggestions = repository.loadOverlayShowIdleSuggestions()
        val promptPrefix = repository.loadSearchBoxPrefix()
        val placeholderText = repository.loadSearchBoxPlaceholder()
        val showScopeBadge = repository.loadShowSearchBoxScopeBadge()
        val showMenuBtn = repository.loadShowSearchBoxMenuBtn()
        val whatsAppFlavor = repository.loadWhatsAppFlavor()
        val whatsAppCountryCode = repository.loadWhatsAppCountryCode()
        val autoLaunchExactAlias = repository.loadAutoLaunchExactAlias()
        val floccusUnifiedSearch = repository.loadFloccusUnifiedSearch()
        val monochromeAppIcons = repository.loadMonochromeAppIcons()

        setContent {
            val spec = launchSpec
            PipeTheme(
                mode = resolvedMode,
                palette = palette,
                configureSystemBars = false,
            ) {
                SleekRaycastOverlay(
                    launchNonce = spec.nonce,
                    initialQuery = spec.query,
                    initialOpenCalcMode = spec.openCalcMode,
                    initialOpenQuickAdd = spec.openQuickAdd,
                    engines = engines,
                    bookmarks = bookmarks,
                    prefixes = prefixes,
                    history = history,
                    initialUsage = initialUsage,
                    initialUniversalAliases = initialUniversalAliases,
                    initialHiddenItemKeys = initialHiddenItemKeys,
                    cardOpacity = cardOpacity,
                    cornerRadiusDp = cornerRadiusDp,
                    bottomAnchored = bottomAnchored,
                    showIdleSuggestions = showIdleSuggestions,
                    promptPrefix = promptPrefix,
                    placeholderText = placeholderText,
                    showScopeBadge = showScopeBadge,
                    showMenuBtn = showMenuBtn,
                    whatsAppFlavor = whatsAppFlavor,
                    whatsAppCountryCode = whatsAppCountryCode,
                    autoLaunchExactAlias = autoLaunchExactAlias,
                    monochromeAppIcons = monochromeAppIcons,
                    initialCachedContacts = DeviceIntegrationManager.peekMemoryContacts(),
                    initialCachedFiles = DeviceIntegrationManager.peekMemoryStorageFiles(),
                    initialCachedApps = DeviceIntegrationManager.peekMemoryInstalledApps(),
                    initialCachedShortcuts = DeviceIntegrationManager.peekMemoryAppShortcuts(),
                    initialCachedFloccus = FloccusBookmarkManager.peekMemoryBookmarks(),
                    initialCachedDiscoveredSettings = DeviceIntegrationManager.peekMemoryDiscoveredSettings(),
                    floccusUnifiedSearch = floccusUnifiedSearch,
                    initialDictInstalled = OfflineDictionaryManager.isDictionaryInstalled(applicationContext),
                    initialYtListenerEnabled = OfflineYouTubeHistoryManager.isNotificationListenerEnabled(applicationContext),
                    initialYtHistoryCount = OfflineYouTubeHistoryManager.peekMemoryHistory().size,
                    searchDictionaryOnDemand = { q ->
                        withContext(Dispatchers.IO) {
                            OfflineDictionaryManager.searchOnDemand(applicationContext, q, limit = 10)
                        }
                    },
                    searchYouTubeHistoryOnDemand = { q, limit ->
                        withContext(Dispatchers.IO) {
                            if (q.isBlank()) {
                                YouTubeWatchListenerService.ensureBoundAndCaptureActive(applicationContext)
                            }
                            val all = OfflineYouTubeHistoryManager.getCachedOrLoadHistory(applicationContext)
                            val matches = OfflineYouTubeHistoryManager.searchEntries(all, q, limit = limit)
                            matches to all.size
                        }
                    },
                    onDeleteYouTubeWatch = { entry ->
                        withContext(Dispatchers.IO) {
                            OfflineYouTubeHistoryManager.deleteEntry(applicationContext, entry.id).size
                        }
                    },
                    onOpenYouTubeWatch = { entry, resume ->
                        if (entry.hasDirectVideoId) {
                            val targetUrl = if (resume) entry.resumeUrl else entry.watchUrl
                            if (DeviceIntegrationManager.openUrlExcludingSelf(this, targetUrl, recordInYtHistory = false)) finish()
                        } else {
                            lifecycleScope.launch(Dispatchers.IO) {
                                val resolved = OfflineYouTubeHistoryManager.resolveAndAttachVideoId(
                                    context = applicationContext,
                                    entry = entry,
                                    forceRetry = true,
                                )
                                val targetUrl = if (resume) resolved.resumeUrl else resolved.watchUrl
                                withContext(Dispatchers.Main) {
                                    if (DeviceIntegrationManager.openUrlExcludingSelf(this@PipeOverlayActivity, targetUrl, recordInYtHistory = false)) {
                                        finish()
                                    }
                                }
                            }
                        }
                    },
                    onOpenYouTubeSettings = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_SETTINGS_SECTION, "INDEX")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                        )
                        finish()
                    },
                    loadContacts = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.getCachedOrLoadContacts(applicationContext)
                        }
                    },
                    loadApps = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.loadInstalledApps(applicationContext)
                        }
                    },
                    loadShortcuts = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.loadAppShortcuts(applicationContext)
                        }
                    },
                    loadDiscoveredSettings = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.loadDiscoveredSystemSettings(applicationContext)
                        }
                    },
                    loadFloccus = {
                        withContext(Dispatchers.IO) {
                            FloccusBookmarkManager.syncIfNeeded(applicationContext, forceReload = false)
                        }
                    },
                    loadFiles = { scopedPath ->
                        withContext(Dispatchers.IO) {
                            if (scopedPath != null) {
                                DeviceIntegrationManager.scanStorageFiles(applicationContext, bookmarks, scopedPath)
                            } else {
                                DeviceIntegrationManager.getCachedStorageFiles(applicationContext)
                            }
                        }
                    },
                    refreshRecentFiles = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.syncIncrementalMediaStoreDelta(applicationContext, force = true)
                        }
                    },
                    syncDeltaFiles = {
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.syncIncrementalMediaStoreDelta(applicationContext, force = false)
                        }
                    },
                    onRecordUsage = { key -> repository.incrementUsage(key) },
                    onSaveUniversalAliases = { updated -> repository.saveUniversalAliases(updated) },
                    onHideItemKey = { key -> repository.hideItemKey(key) },
                    onUnhideItemKey = { key -> repository.unhideItemKey(key) },
                    onExcludeFolderPath = { exactPath ->
                        val cur = repository.loadExcludedFolders()
                        if (cur.none { it.equals(exactPath, ignoreCase = true) }) {
                            repository.saveExcludedFolders(cur + exactPath)
                        }
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.pruneExcludedFromIndex(applicationContext)
                        }
                    },
                    onRemoveExcludedFolderPath = { exactPath ->
                        val cur = repository.loadExcludedFolders()
                        repository.saveExcludedFolders(cur.filterNot { it.equals(exactPath, ignoreCase = true) })
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.rebuildAndSaveStorageIndex(applicationContext, repository.loadBookmarks())
                        }
                    },
                    onExcludeFileExtension = { rawExt ->
                        val clean = rawExt.trim().lowercase().removePrefix(".")
                        if (clean.isNotEmpty()) {
                            val cur = repository.loadExcludedExtensions()
                            if (clean !in cur) {
                                repository.saveExcludedExtensions(cur + clean)
                            }
                        }
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.pruneExcludedFromIndex(applicationContext)
                        }
                    },
                    onRemoveExcludedFileExtension = { rawExt ->
                        val clean = rawExt.trim().lowercase().removePrefix(".")
                        val cur = repository.loadExcludedExtensions()
                        repository.saveExcludedExtensions(cur.filterNot { it.equals(clean, ignoreCase = true) })
                        withContext(Dispatchers.IO) {
                            DeviceIntegrationManager.rebuildAndSaveStorageIndex(applicationContext, repository.loadBookmarks())
                        }
                    },
                    onOpenContainingFolder = { filePath ->
                        val parent = java.io.File(filePath).parent
                        val ok = !parent.isNullOrBlank() && DeviceIntegrationManager.openLocalFileOrFolder(this, parent)
                        if (ok) finish()
                        ok
                    },
                    onDispatchUrl = { rawInput, url ->
                        val ok = DeviceIntegrationManager.openUrlExcludingSelf(this, url)
                        if (ok) {
                            repository.recordResolutionInHistory(rawInput, QueryRouter.resolve(rawInput, engines, prefixes))
                            finish()
                        }
                        ok
                    },
                    onOpenPath = { path ->
                        val ok = DeviceIntegrationManager.openLocalFileOrFolder(this, path)
                        if (ok) finish()
                        ok
                    },
                    onShareFile = { path ->
                        if (DeviceIntegrationManager.shareLocalFile(this, path)) finish()
                    },
                    onLaunchApp = { pkg ->
                        if (DeviceIntegrationManager.launchInstalledApp(this, pkg)) finish()
                    },
                    onLaunchAppShortcut = { sc ->
                        if (DeviceIntegrationManager.launchAppShortcut(this, sc)) finish()
                    },
                    onAppInfoApp = { pkg ->
                        if (DeviceIntegrationManager.openAppInfoSettings(this, pkg)) finish()
                    },
                    onUninstallApp = { pkg ->
                        if (DeviceIntegrationManager.uninstallInstalledApp(this, pkg)) finish()
                    },
                    onCallContact = { contact ->
                        repository.incrementUsage("contact:${contact.cleanPhone}")
                        if (DeviceIntegrationManager.dialContact(this, contact.phoneNumber)) finish()
                    },
                    onSmsContact = { contact ->
                        repository.incrementUsage("contact:${contact.cleanPhone}")
                        if (DeviceIntegrationManager.smsContact(this, contact.phoneNumber)) finish()
                    },
                    onWhatsAppContact = { contact ->
                        repository.incrementUsage("contact:${contact.cleanPhone}")
                        val digits = QueryRouter.normalizeWhatsAppPhone(contact.phoneNumber, whatsAppCountryCode)
                        if (DeviceIntegrationManager.whatsAppContact(this, digits, "com.whatsapp")) finish()
                    },
                    onWhatsAppBusinessContact = { contact ->
                        repository.incrementUsage("contact:${contact.cleanPhone}")
                        val digits = QueryRouter.normalizeWhatsAppPhone(contact.phoneNumber, whatsAppCountryCode)
                        if (DeviceIntegrationManager.whatsAppContact(this, digits, "com.whatsapp.w4b")) finish()
                    },
                    onDialNumber = { phone ->
                        if (DeviceIntegrationManager.dialContact(this, phone)) finish()
                    },
                    onSmsNumber = { phone ->
                        if (DeviceIntegrationManager.smsContact(this, phone)) finish()
                    },
                    onWhatsAppNumber = { phone ->
                        val digits = QueryRouter.normalizeWhatsAppPhone(phone, whatsAppCountryCode)
                        if (DeviceIntegrationManager.whatsAppContact(this, digits, "com.whatsapp")) finish()
                    },
                    onWhatsAppBusinessNumber = { phone ->
                        val digits = QueryRouter.normalizeWhatsAppPhone(phone, whatsAppCountryCode)
                        if (DeviceIntegrationManager.whatsAppContact(this, digits, "com.whatsapp.w4b")) finish()
                    },
                    onWhatsAppDirectWithMsg = { digits, pkg, msg ->
                        if (DeviceIntegrationManager.whatsAppContact(this, digits, pkg, msg)) finish()
                    },
                    onOpenSystemSetting = { shortcut ->
                        val internalSec = shortcut.internalPipeSection
                        if (internalSec != null) {
                            if (internalSec == "APP_INFO") {
                                if (DeviceIntegrationManager.openAppInfoSettings(this, packageName)) finish()
                            } else {
                                startActivity(
                                    Intent(this, MainActivity::class.java).apply {
                                        putExtra(MainActivity.EXTRA_OPEN_SETTINGS_SECTION, internalSec)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                )
                                finish()
                            }
                        } else {
                            if (DeviceIntegrationManager.openSystemSettingShortcut(this, shortcut)) finish()
                        }
                    },
                    onStartTimer = { secs, lbl, skipUi ->
                        if (DeviceIntegrationManager.startCountdownTimer(this, secs, lbl, skipUi)) finish()
                    },
                    onSetAlarm = { h, m, lbl, skipUi ->
                        if (DeviceIntegrationManager.setSystemAlarm(this, h, m, lbl, skipUi)) finish()
                    },
                    onInsertCalendarEvent = { event, preferGoogle ->
                        val ok = DeviceIntegrationManager.openCalendarInsertIntent(this, event, preferGoogle)
                        if (ok) finish()
                        ok
                    },
                    onSaveNewContact = { name, phone ->
                        DeviceIntegrationManager.insertContactDirect(this, name, phone)
                    },
                    onSaveBookmarksList = { updated ->
                        repository.saveBookmarks(updated)
                    },
                    onSaveEnginesList = { updated ->
                        repository.saveEngines(updated)
                    },
                    onSaveHistoryList = { updated ->
                        repository.saveHistory(updated)
                    },
                    onOpenFullApp = { currentText ->
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_PREFILL_QUERY, currentText)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                        )
                        finish()
                    },
                    onDismiss = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openCalc = intent.getBooleanExtra(EXTRA_OPEN_CALC_MODE, false)
        val openQuickAdd = intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)
        window?.setSoftInputMode(
            if (openCalc) {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            } else {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            }
        )
        launchSpec = OverlayLaunchSpec(
            query = extractPrefill(intent),
            openCalcMode = openCalc,
            openQuickAdd = openQuickAdd,
        )
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !isFinishing) {
            finish()
        }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(0, 0)
    }

    private fun extractPrefill(intent: Intent?): String {
        if (intent == null) return ""
        return intent.getStringExtra(MainActivity.EXTRA_PREFILL_QUERY)
            ?: intent.getStringExtra(SearchManager.QUERY)
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: ""
    }
}
