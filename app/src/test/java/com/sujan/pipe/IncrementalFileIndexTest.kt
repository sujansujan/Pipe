package com.sujan.pipe

import com.sujan.pipe.data.DeviceIntegrationManager
import com.sujan.pipe.data.FileIndexManager
import com.sujan.pipe.data.SystemActionsManager
import com.sujan.pipe.domain.BackupSerializer
import com.sujan.pipe.domain.PaletteItem
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.model.BackupAppSettings
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.DefaultEngines
import com.sujan.pipe.model.DefaultSystemShortcuts
import com.sujan.pipe.model.FullBackupBundle
import com.sujan.pipe.model.InstalledAppItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SystemSettingShortcut
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.ui.PipeActionGlyph
import com.sujan.pipe.ui.ascii.NerdGlyph
import com.sujan.pipe.ui.ascii.inferButtonIconSpec
import com.sujan.pipe.ui.compactScopeLabel
import com.sujan.pipe.ui.extractFileExtensionForExclude
import com.sujan.pipe.ui.glyphForSystemSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncrementalFileIndexTest {

    @Test
    fun `mergeIncrementalDelta adds new files, updates modified files, and prunes deletions only in scanned folders`() {
        val base = listOf(
            LocalFileItem("keep_old.pdf", "/storage/emulated/0/Archive/keep_old.pdf", false, "Archive", 1000L, 1_000_000L),
            LocalFileItem("draft.pdf", "/storage/emulated/0/Download/draft.pdf", false, "Download", 2000L, 2_000_000L),
            LocalFileItem("deleted.apk", "/storage/emulated/0/Download/deleted.apk", false, "Download", 5000L, 3_000_000L),
        )
        val freshByPath = linkedMapOf(
            "/storage/emulated/0/Download/draft.pdf" to LocalFileItem(
                "draft.pdf", "/storage/emulated/0/Download/draft.pdf", false, "Download", 4500L, 6_000_000L
            ),
            "/storage/emulated/0/Download/new_invoice.pdf" to LocalFileItem(
                "new_invoice.pdf", "/storage/emulated/0/Download/new_invoice.pdf", false, "Download", 8192L, 9_000_000L
            ),
            "/storage/emulated/0/DCIM/Screenshots/shot.png" to LocalFileItem(
                "shot.png", "/storage/emulated/0/DCIM/Screenshots/shot.png", false, "DCIM/Screenshots", 12000L, 9_500_000L
            ),
        )
        val result = DeviceIntegrationManager.mergeIncrementalDelta(
            base = base,
            freshByPath = freshByPath,
            scannedDirPaths = setOf("/storage/emulated/0/Download"),
        )

        assertTrue(result.hasChanges)
        assertEquals(2, result.addedCount)
        assertEquals(1, result.updatedCount)
        assertEquals(1, result.deletedCount)
        assertEquals(4, result.items.size)

        val byPath = result.items.associateBy { it.absolutePath }
        // Archive file untouched because Archive wasn't in scannedDirPaths
        assertTrue("/storage/emulated/0/Archive/keep_old.pdf" in byPath)
        // Deleted Download file pruned because Download was scanned
        assertFalse("/storage/emulated/0/Download/deleted.apk" in byPath)
        // Updated file reflects new size & mtime
        assertEquals(4500L, byPath["/storage/emulated/0/Download/draft.pdf"]?.sizeBytes)
        assertEquals(6_000_000L, byPath["/storage/emulated/0/Download/draft.pdf"]?.lastModifiedMs)
        // New files added
        assertTrue("/storage/emulated/0/Download/new_invoice.pdf" in byPath)
        assertTrue("/storage/emulated/0/DCIM/Screenshots/shot.png" in byPath)
    }

    @Test
    fun `mergeIncrementalDelta reports no changes when identical entries are merged`() {
        val existing = LocalFileItem("doc.pdf", "/storage/emulated/0/Documents/doc.pdf", false, "Documents", 1024L, 5_000_000L)
        val result = DeviceIntegrationManager.mergeIncrementalDelta(
            base = listOf(existing),
            freshByPath = mapOf(existing.absolutePath to existing.copy()),
            scannedDirPaths = setOf("/storage/emulated/0/Documents"),
        )
        assertFalse(result.hasChanges)
        assertEquals(0, result.addedCount)
        assertEquals(0, result.updatedCount)
        assertEquals(0, result.deletedCount)
        assertEquals(1, result.items.size)
    }

    @Test
    fun `isEntryExcluded matches exact folder path without colliding with same-name folders elsewhere`() {
        val excludedFolders = listOf("/storage/emulated/0/Audiobooks/Temp", "Audiobooks/!Smart")
        // Exact folder and nested children are excluded
        assertTrue(
            FileIndexManager.isEntryExcluded(
                name = "Temp",
                absPath = "/storage/emulated/0/Audiobooks/Temp",
                isDirectory = true,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
        assertTrue(
            FileIndexManager.isEntryExcluded(
                name = "clip.mp3",
                absPath = "/storage/emulated/0/Audiobooks/Temp/clip.mp3",
                isDirectory = false,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
        assertTrue(
            FileIndexManager.isEntryExcluded(
                name = "state.json",
                absPath = "/storage/emulated/0/Audiobooks/!Smart/state.json",
                isDirectory = false,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
        // Same leaf folder name in another parent MUST NOT be excluded!
        assertFalse(
            FileIndexManager.isEntryExcluded(
                name = "Temp",
                absPath = "/storage/emulated/0/Documents/Temp",
                isDirectory = true,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
        assertFalse(
            FileIndexManager.isEntryExcluded(
                name = "notes.txt",
                absPath = "/storage/emulated/0/Documents/Temp/notes.txt",
                isDirectory = false,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
        // Prefix-similar folder name MUST NOT collide (`Temp2` vs `Temp`)
        assertFalse(
            FileIndexManager.isEntryExcluded(
                name = "notes.txt",
                absPath = "/storage/emulated/0/Audiobooks/Temp2/notes.txt",
                isDirectory = false,
                excludedFolders = excludedFolders,
                excludedExtensions = emptyList(),
            )
        )
    }

    @Test
    fun `isEntryExcluded filters file extensions case-insensitively and never excludes directories by extension`() {
        val exts = listOf("dat", ".TMP", "sabp.dat")
        assertTrue(
            FileIndexManager.isEntryExcluded(
                name = "position.sabp.dat",
                absPath = "/storage/emulated/0/Audiobooks/Book1/position.sabp.dat",
                isDirectory = false,
                excludedFolders = emptyList(),
                excludedExtensions = exts,
            )
        )
        assertTrue(
            FileIndexManager.isEntryExcluded(
                name = "CACHE.tmp",
                absPath = "/storage/emulated/0/Download/CACHE.tmp",
                isDirectory = false,
                excludedFolders = emptyList(),
                excludedExtensions = exts,
            )
        )
        assertFalse(
            FileIndexManager.isEntryExcluded(
                name = "audiobook.mp3",
                absPath = "/storage/emulated/0/Audiobooks/Book1/audiobook.mp3",
                isDirectory = false,
                excludedFolders = emptyList(),
                excludedExtensions = exts,
            )
        )
        // Directories are not matched by file extension filter
        assertFalse(
            FileIndexManager.isEntryExcluded(
                name = "folder.dat",
                absPath = "/storage/emulated/0/Download/folder.dat",
                isDirectory = true,
                excludedFolders = emptyList(),
                excludedExtensions = exts,
            )
        )
    }

    @Test
    fun `QueryRouter hides specific files, apps, contacts, and bookmarks listed in hiddenItemKeys`() {
        val fileKeep = LocalFileItem("resume.pdf", "/storage/emulated/0/Documents/resume.pdf", false, "Documents", 2048L, 10_000L)
        val fileHide = LocalFileItem("position.sabp.dat", "/storage/emulated/0/Audiobooks/position.sabp.dat", false, "Audiobooks", 512L, 20_000L)
        val appKeep = InstalledAppItem("Firefox", "org.mozilla.firefox")
        val appHide = InstalledAppItem("Files Junk", "com.example.junk")
        val contactHide = ContactItem("1", "Spam Caller", "+9779800000000")
        val bmHide = PipeBookmark("bm1", "secret", "Secret Note", "https://example.com", BookmarkKind.LINK)

        val hidden = setOf(
            "file:${fileHide.absolutePath}",
            "app:${appHide.packageName}",
            "contact:${contactHide.cleanPhone}",
            "bm:${bmHide.id}",
        )

        val fileResults = QueryRouter.buildPaletteResults(
            rawInput = "f ",
            engines = DefaultEngines.LIST,
            bookmarks = listOf(bmHide),
            contacts = listOf(contactHide),
            storageFiles = listOf(fileKeep, fileHide),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            installedApps = listOf(appKeep, appHide),
            hiddenItemKeys = hidden,
        )
        val filePaths = fileResults.filterIsInstance<PaletteItem.FileAction>().map { it.file.absolutePath }
        assertTrue(fileKeep.absolutePath in filePaths)
        assertFalse(fileHide.absolutePath in filePaths)

        val appResults = QueryRouter.buildPaletteResults(
            rawInput = "app ",
            engines = DefaultEngines.LIST,
            bookmarks = listOf(bmHide),
            contacts = listOf(contactHide),
            storageFiles = listOf(fileKeep, fileHide),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            installedApps = listOf(appKeep, appHide),
            hiddenItemKeys = hidden,
        )
        val appPkgs = appResults.filterIsInstance<PaletteItem.AppAction>().map { it.app.packageName }
        assertTrue(appKeep.packageName in appPkgs)
        assertFalse(appHide.packageName in appPkgs)

        val contactResults = QueryRouter.buildPaletteResults(
            rawInput = "c spam",
            engines = DefaultEngines.LIST,
            bookmarks = listOf(bmHide),
            contacts = listOf(contactHide),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            installedApps = emptyList(),
            hiddenItemKeys = hidden,
        )
        assertTrue(contactResults.filterIsInstance<PaletteItem.ContactAction>().isEmpty())
    }

    @Test
    fun `BackupSerializer v3 round-trips excludedExtensions and hiddenItemKeys`() {
        val original = FullBackupBundle(
            engines = DefaultEngines.LIST,
            excludedFolders = listOf("/storage/emulated/0/Audiobooks/!Smart", ".thumbnails"),
            appSettings = BackupAppSettings(
                excludedExtensions = listOf("dat", "tmp", "sabp.dat"),
                hiddenItemKeys = listOf("file:/storage/emulated/0/Download/junk.dat", "app:com.example.bloat"),
                monochromeAppIcons = true,
            ),
        )
        val json = BackupSerializer.exportFullBackupToJson(original)
        val restored = BackupSerializer.importFullBackupFromJson(json)
        assertEquals(listOf("/storage/emulated/0/Audiobooks/!Smart", ".thumbnails"), restored.excludedFolders)
        assertEquals(listOf("dat", "tmp", "sabp.dat"), restored.appSettings?.excludedExtensions)
        assertEquals(
            listOf("file:/storage/emulated/0/Download/junk.dat", "app:com.example.bloat"),
            restored.appSettings?.hiddenItemKeys,
        )
        assertEquals(true, restored.appSettings?.monochromeAppIcons)
    }

    @Test
    fun `extractFileExtensionForExclude extracts clean lowercase extension or null`() {
        assertEquals("dat", extractFileExtensionForExclude("position.sabp.dat", isDirectory = false))
        assertEquals("pdf", extractFileExtensionForExclude("Invoice_2026.PDF", isDirectory = false))
        assertNull(extractFileExtensionForExclude("Audiobooks", isDirectory = true))
        assertNull(extractFileExtensionForExclude("README", isDirectory = false))
        assertNull(extractFileExtensionForExclude(".gitignore", isDirectory = false))
    }

    @Test
    fun `deep system settings surface curated Wireless Debugging, direct Private DNS, and discovered OEM activities`() {
        val discovered = listOf(
            SystemSettingShortcut(
                id = "disc_settings_miui_fps",
                alias = "refreshrate",
                title = "Refresh rate",
                subtitle = "Settings \u00B7 ScreenFps",
                intentAction = "android.settings.SETTINGS",
                targetPackage = "com.android.settings",
                targetClass = "com.android.settings.display.ScreenFpsActivity",
                keywords = "refresh rate hz screenfps deep setting",
                isDiscovered = true,
            )
        )

        val wadbResults = QueryRouter.buildPaletteResults(
            rawInput = "set wadb",
            engines = DefaultEngines.LIST,
            bookmarks = emptyList(),
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            discoveredSystemSettings = discovered,
        )
        val topWadb = wadbResults.firstOrNull() as? PaletteItem.SystemSettingAction
        assertEquals("sys_wadb", topWadb?.shortcut?.id)
        assertEquals("toggle_adb_wireless", topWadb?.shortcut?.highlightKey)

        val dnsResults = QueryRouter.buildPaletteResults(
            rawInput = "set dns",
            engines = DefaultEngines.LIST,
            bookmarks = emptyList(),
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            discoveredSystemSettings = discovered,
        )
        val topDns = dnsResults.firstOrNull() as? PaletteItem.SystemSettingAction
        assertEquals("sys_dns", topDns?.shortcut?.id)
        assertEquals("com.android.settings.network.PrivateDnsSettingsActivity", topDns?.shortcut?.targetClass)

        val discResults = QueryRouter.buildPaletteResults(
            rawInput = "set refresh",
            engines = DefaultEngines.LIST,
            bookmarks = emptyList(),
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            discoveredSystemSettings = discovered,
        )
        assertTrue(discResults.filterIsInstance<PaletteItem.SystemSettingAction>().any { it.shortcut.id == "disc_settings_miui_fps" })

        assertEquals("PrivateDns", SystemActionsManager.shortActivityName("com.android.settings.network.PrivateDnsSettingsActivity"))
        assertTrue(SystemActionsManager.shouldSkipDiscoveredActivity("com.android.settings.SubSettings", "Settings"))
        assertFalse(SystemActionsManager.shouldSkipDiscoveredActivity("com.android.settings.display.DarkModeActivity", "Dark mode"))
    }

    @Test
    fun `glyphForSystemSetting maps categories to distinct terminal icons and compactScopeLabel stays short`() {
        val byId = DefaultSystemShortcuts.LIST.associateBy { it.id }
        assertEquals(PipeActionGlyph.SYS_ADB, glyphForSystemSetting(byId.getValue("sys_wadb")))
        assertEquals(PipeActionGlyph.SYS_WIFI, glyphForSystemSetting(byId.getValue("sys_dns")))
        assertEquals(PipeActionGlyph.SYS_BLUETOOTH, glyphForSystemSetting(byId.getValue("sys_bt")))
        assertEquals(PipeActionGlyph.SYS_BATTERY, glyphForSystemSetting(byId.getValue("sys_bat")))
        assertEquals(PipeActionGlyph.SYS_DISPLAY, glyphForSystemSetting(byId.getValue("sys_dark")))
        assertEquals(PipeActionGlyph.SYS_SOUND, glyphForSystemSetting(byId.getValue("sys_snd")))
        assertEquals(PipeActionGlyph.SYS_STORAGE, glyphForSystemSetting(byId.getValue("sys_store")))
        assertEquals(PipeActionGlyph.SYS_SECURITY, glyphForSystemSetting(byId.getValue("sys_sec")))
        assertEquals(PipeActionGlyph.SYS_NOTIF, glyphForSystemSetting(byId.getValue("sys_notif")))
        assertEquals(PipeActionGlyph.SEARCH_PIPE, glyphForSystemSetting(byId.getValue("pipe_set_overlay")))

        val p = PrefixConfig()
        assertEquals("all", compactScopeLabel(PromptIntentMode.ALL, p))
        assertEquals("f", compactScopeLabel(PromptIntentMode.FILES_ONLY, p))
        assertEquals("set", compactScopeLabel(PromptIntentMode.SYSTEM_SETTINGS_ONLY, p))
        assertEquals("yth", compactScopeLabel(PromptIntentMode.YOUTUBE_HISTORY_ONLY, p))
    }

    @Test
    fun `inferButtonIconSpec maps Nerd Font outline glyphs and strips redundant ASCII symbols`() {
        val back = inferButtonIconSpec("< back")
        assertEquals(NerdGlyph.BACK, back.leadingIcon)
        assertEquals("back", back.displayText)

        val addPipe = inferButtonIconSpec("+ add pipe")
        assertEquals(NerdGlyph.QUICK_ADD, addPipe.leadingIcon)
        assertEquals("add pipe", addPipe.displayText)

        val pickFolder = inferButtonIconSpec("+ pick specific folder (exact path)")
        assertEquals(NerdGlyph.PICK_FOLDER, pickFolder.leadingIcon)
        assertEquals("pick specific folder (exact path)", pickFolder.displayText)

        val chipRemove = inferButtonIconSpec("*.dat x")
        assertNull(chipRemove.leadingIcon)
        assertEquals(NerdGlyph.CLEAR, chipRemove.trailingIcon)
        assertEquals("*.dat", chipRemove.displayText)

        val iconOnlyX = inferButtonIconSpec("x")
        assertEquals(NerdGlyph.CLEAR, iconOnlyX.leadingIcon)
        assertEquals("", iconOnlyX.displayText)

        val grantStorage = inferButtonIconSpec("! grant storage")
        assertEquals(NerdGlyph.SYS_STORAGE, grantStorage.leadingIcon)
        assertEquals("grant storage", grantStorage.displayText)

        // Every PipeActionGlyph maps to a non-blank Nerd Font codepoint
        assertTrue(PipeActionGlyph.entries.all { it.nerdChar.isNotBlank() })
    }
}
