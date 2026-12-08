package com.sujan.pipe.data

import android.content.Context
import com.sujan.pipe.domain.ParsedCalendarEvent
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.InstalledAppItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.SystemSettingShortcut

/**
 * Compatibility facade delegating device integrations to focused feature managers:
 * - [FileIndexManager] (storage crawl, MediaStore delta sync, thumbnails, file open/share)
 * - [AppLauncherManager] (apps, shortcuts, browsers, loop-safe URL dispatch)
 * - [ContactsManager] (contacts cache, Call/SMS/WhatsApp, direct contact save)
 * - [SystemActionsManager] (system settings, timers, alarms)
 */
object DeviceIntegrationManager {

    // --- Files & Storage Indexing ---
    fun hasAllFilesPermission(context: Context): Boolean = FileIndexManager.hasAllFilesPermission(context)
    fun peekMemoryStorageFiles(): List<LocalFileItem> = FileIndexManager.peekMemoryStorageFiles()
    fun getCachedStorageFiles(context: Context): List<LocalFileItem> = FileIndexManager.getCachedStorageFiles(context)
    internal fun mergeIncrementalDelta(
        base: List<LocalFileItem>,
        freshByPath: Map<String, LocalFileItem>,
        scannedDirPaths: Set<String> = emptySet(),
    ): FileIndexManager.DeltaMergeResult = FileIndexManager.mergeIncrementalDelta(base, freshByPath, scannedDirPaths)
    fun registerMediaStoreDeltaObserver(context: Context) = FileIndexManager.registerMediaStoreDeltaObserver(context)
    fun syncIncrementalMediaStoreDelta(context: Context, force: Boolean = false): List<LocalFileItem> =
        FileIndexManager.syncIncrementalMediaStoreDelta(context, force)
    fun refreshRecentStorageFiles(context: Context): List<LocalFileItem> = FileIndexManager.refreshRecentStorageFiles(context)
    fun pruneExcludedFromIndex(context: Context): List<LocalFileItem> = FileIndexManager.pruneExcludedFromIndex(context)
    fun resolveSafTreeUriToPath(uri: android.net.Uri): String? = FileIndexManager.resolveSafTreeUriToPath(uri)
    fun rebuildAndSaveStorageIndex(context: Context, bookmarks: List<PipeBookmark>): List<LocalFileItem> =
        FileIndexManager.rebuildAndSaveStorageIndex(context, bookmarks)
    fun isIndexStale(context: Context): Boolean = FileIndexManager.isIndexStale(context)
    fun syncHourlyIndexSchedule(context: Context, enabled: Boolean) = FileIndexManager.syncHourlyIndexSchedule(context, enabled)
    fun scanStorageFiles(
        context: Context,
        bookmarks: List<PipeBookmark>,
        scopedFolderPath: String? = null,
    ): List<LocalFileItem> = FileIndexManager.scanStorageFiles(context, bookmarks, scopedFolderPath)
    fun listDirectChildren(folderPath: String): List<LocalFileItem> = FileIndexManager.listDirectChildren(folderPath)
    fun loadImageThumbnail(path: String, targetPx: Int = 96): android.graphics.Bitmap? =
        FileIndexManager.loadImageThumbnail(path, targetPx)
    fun shareLocalFile(context: Context, path: String): Boolean = FileIndexManager.shareLocalFile(context, path)
    fun openLocalFileOrFolder(context: Context, path: String): Boolean = FileIndexManager.openLocalFileOrFolder(context, path)

    // --- Apps, Shortcuts & Browsers ---
    fun peekMemoryInstalledApps(): List<InstalledAppItem> = AppLauncherManager.peekMemoryInstalledApps()
    fun peekMemoryAppShortcuts(): List<AppShortcutItem> = AppLauncherManager.peekMemoryAppShortcuts()
    fun peekMemoryAppIcon(packageName: String): android.graphics.Bitmap? = AppLauncherManager.peekMemoryAppIcon(packageName)
    fun loadAppIconBitmap(context: Context, packageName: String, sizePx: Int = 96): android.graphics.Bitmap? =
        AppLauncherManager.loadAppIconBitmap(context, packageName, sizePx)
    fun loadInstalledApps(context: Context): List<InstalledAppItem> = AppLauncherManager.loadInstalledApps(context)
    fun loadAppShortcuts(context: Context): List<AppShortcutItem> = AppLauncherManager.loadAppShortcuts(context)
    fun launchAppShortcut(context: Context, item: AppShortcutItem): Boolean = AppLauncherManager.launchAppShortcut(context, item)
    fun launchInstalledApp(context: Context, packageName: String): Boolean = AppLauncherManager.launchInstalledApp(context, packageName)
    fun openAppInfoSettings(context: Context, packageName: String): Boolean = AppLauncherManager.openAppInfoSettings(context, packageName)
    fun uninstallInstalledApp(context: Context, packageName: String): Boolean = AppLauncherManager.uninstallInstalledApp(context, packageName)
    fun listInstalledBrowsers(context: Context): List<InstalledAppItem> = AppLauncherManager.listInstalledBrowsers(context)
    fun openUrlExcludingSelf(context: Context, url: String, recordInYtHistory: Boolean = true): Boolean =
        AppLauncherManager.openUrlExcludingSelf(context, url, recordInYtHistory)

    // --- Contacts ---
    fun hasContactsPermission(context: Context): Boolean = ContactsManager.hasContactsPermission(context)
    fun hasWriteContactsPermission(context: Context): Boolean = ContactsManager.hasWriteContactsPermission(context)
    fun peekMemoryContacts(): List<ContactItem> = ContactsManager.peekMemoryContacts()
    fun loadDeviceContacts(context: Context): List<ContactItem> = ContactsManager.loadDeviceContacts(context)
    fun getCachedOrLoadContacts(context: Context): List<ContactItem> = ContactsManager.getCachedOrLoadContacts(context)
    fun loadContactPhotoBitmap(context: Context, photoUriString: String?): android.graphics.Bitmap? =
        ContactsManager.loadContactPhotoBitmap(context, photoUriString)
    fun insertContactDirect(context: Context, displayName: String, phoneNumber: String): Boolean =
        ContactsManager.insertContactDirect(context, displayName, phoneNumber)
    fun dialContact(context: Context, phoneNumber: String): Boolean = ContactsManager.dialContact(context, phoneNumber)
    fun smsContact(context: Context, phoneNumber: String): Boolean = ContactsManager.smsContact(context, phoneNumber)
    fun whatsAppContact(
        context: Context,
        normalizedDigits: String,
        targetPackage: String? = null,
        prefillMessage: String = "",
    ): Boolean = ContactsManager.whatsAppContact(context, normalizedDigits, targetPackage, prefillMessage)

    // --- System Settings, Timers & Alarms ---
    fun peekMemoryDiscoveredSettings(): List<SystemSettingShortcut> =
        SystemActionsManager.peekMemoryDiscoveredSettings()
    fun loadDiscoveredSystemSettings(context: Context): List<SystemSettingShortcut> =
        SystemActionsManager.discoverExportedSettingsShortcuts(context)
    fun openSystemSettingShortcut(context: Context, shortcut: SystemSettingShortcut): Boolean =
        SystemActionsManager.openSystemSettingShortcut(context, shortcut)
    fun startCountdownTimer(context: Context, totalSeconds: Int, label: String = "", skipUi: Boolean = true): Boolean =
        SystemActionsManager.startCountdownTimer(context, totalSeconds, label, skipUi)
    fun setSystemAlarm(context: Context, hour24: Int, minute: Int, label: String = "", skipUi: Boolean = true): Boolean =
        SystemActionsManager.setSystemAlarm(context, hour24, minute, label, skipUi)
    fun openCalendarInsertIntent(
        context: Context,
        event: ParsedCalendarEvent,
        preferGoogleCalendar: Boolean = true,
    ): Boolean = SystemActionsManager.openCalendarInsertIntent(context, event, preferGoogleCalendar)
}