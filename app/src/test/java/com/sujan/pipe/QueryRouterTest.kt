package com.sujan.pipe

import com.sujan.pipe.domain.DirectNumberPrimaryMode
import com.sujan.pipe.domain.FuzzyMatcher
import com.sujan.pipe.domain.PaletteItem
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.AppShortcutKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.DefaultBookmarks
import com.sujan.pipe.model.DefaultEngines
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.FullBackupBundle
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.UniversalAlias
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryRouterTest {

    private val engines = DefaultEngines.LIST
    private val bookmarks = DefaultBookmarks.LIST

    @Test
    fun `matches standard lowercase keyword and builds encoded search URL`() {
        val res = QueryRouter.resolve("yt lofi music", engines)
        assertTrue(res.matchedByKeyword)
        assertEquals("yt", res.extractedKeyword)
        assertEquals("YouTube", res.engine.name)
        assertEquals("lofi music", res.query)
        assertFalse(res.isHomeLaunch)
        assertEquals("https://www.youtube.com/results?search_query=lofi+music", res.targetUrl)
    }

    @Test
    fun `matches youtube time-filtered search pipes ytt, ytw, and ytm by default`() {
        val resToday = QueryRouter.resolve("ytt kotlin compose", engines)
        assertTrue(resToday.matchedByKeyword)
        assertEquals("ytt", resToday.extractedKeyword)
        assertEquals("YouTube Today", resToday.engine.name)
        assertEquals("https://www.youtube.com/results?search_query=kotlin+compose&sp=EgIIAg%3D%3D", resToday.targetUrl)

        val resWeek = QueryRouter.resolve("ytw android dev", engines)
        assertTrue(resWeek.matchedByKeyword)
        assertEquals("ytw", resWeek.extractedKeyword)
        assertEquals("YouTube Last Week", resWeek.engine.name)
        assertEquals("https://www.youtube.com/results?search_query=android+dev&sp=EgIIAw%3D%3D", resWeek.targetUrl)

        val resMonth = QueryRouter.resolve("ytm linux terminal", engines)
        assertTrue(resMonth.matchedByKeyword)
        assertEquals("ytm", resMonth.extractedKeyword)
        assertEquals("YouTube This Month", resMonth.engine.name)
        assertEquals("https://www.youtube.com/results?search_query=linux+terminal&sp=EgIIBA%3D%3D", resMonth.targetUrl)
    }

    @Test
    fun `custom PrefixConfig routes custom files, pipes, bookmarks, apps, history, dictionary, and clipboard prefixes`() {
        val customPrefixes = PrefixConfig(
            files = "fl",
            pipes = "sp",
            bookmarks = "bk",
            apps = "la",
            history = "hs",
            contacts = "ct",
            dictionary = "dict",
            clipboard = "cp",
        )
        assertEquals(PromptIntentMode.FILES_ONLY, QueryRouter.parsePromptCommand("fl report", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.ENGINE_ONLY, QueryRouter.parsePromptCommand("sp yt music", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.BOOKMARKS_ONLY, QueryRouter.parsePromptCommand("bk docs", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.APPS_ONLY, QueryRouter.parsePromptCommand("la mix", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.HISTORY_ONLY, QueryRouter.parsePromptCommand("hs compose", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.CONTACTS_ONLY, QueryRouter.parsePromptCommand("ct kalika", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.DICTIONARY_ONLY, QueryRouter.parsePromptCommand("dict serendipity", bookmarks, engines, customPrefixes).mode)
        assertEquals(PromptIntentMode.CLIPBOARD_ONLY, QueryRouter.parsePromptCommand("cp", bookmarks, engines, customPrefixes).mode)
    }

    @Test
    fun `system settings jumper routes both Android settings and internal pipe settings`() {
        val cmdDev = QueryRouter.parsePromptCommand("set dev", bookmarks, engines)
        assertEquals(PromptIntentMode.SYSTEM_SETTINGS_ONLY, cmdDev.mode)
        assertEquals("dev", cmdDev.filterQuery)

        val devResults = QueryRouter.buildPaletteResults(
            rawInput = "set dev",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(devResults.first() is PaletteItem.SystemSettingAction)
        val topSys = devResults.first() as PaletteItem.SystemSettingAction
        assertEquals("dev", topSys.shortcut.alias)
        assertEquals("android.settings.APPLICATION_DEVELOPMENT_SETTINGS", topSys.shortcut.intentAction)

        val pipeThmResults = QueryRouter.buildPaletteResults(
            rawInput = "set thm",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(pipeThmResults.first() is PaletteItem.SystemSettingAction)
        val topPipeSet = pipeThmResults.first() as PaletteItem.SystemSettingAction
        assertEquals("thm", topPipeSet.shortcut.alias)
        assertEquals("THEME", topPipeSet.shortcut.internalPipeSection)
    }

    @Test
    fun `app search includes app shortcuts and per-app settings alongside installed apps`() {
        val sampleShortcuts = listOf(
            AppShortcutItem(
                id = "static:com.whatsapp:new_chat",
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                shortLabel = "New Chat",
                longLabel = "WhatsApp · Start a new conversation",
                kind = AppShortcutKind.STATIC_SHORTCUT,
                targetAction = "android.intent.action.MAIN",
            ),
            AppShortcutItem(
                id = "prefs:org.telegram.messenger:org.telegram.ui.LaunchActivity",
                packageName = "org.telegram.messenger",
                appLabel = "Telegram",
                shortLabel = "Telegram Preferences",
                longLabel = "Open in-app settings for Telegram",
                kind = AppShortcutKind.APP_PREFERENCES,
            ),
        )

        val appScoped = QueryRouter.buildPaletteResults(
            rawInput = "app new chat",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            appShortcuts = sampleShortcuts,
        )
        assertTrue(appScoped.first() is PaletteItem.AppShortcutAction)
        val topSc = appScoped.first() as PaletteItem.AppShortcutAction
        assertEquals("New Chat", topSc.shortcut.shortLabel)

        val rootPrefs = QueryRouter.buildPaletteResults(
            rawInput = "telegram preferences",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            appShortcuts = sampleShortcuts,
        )
        assertTrue(rootPrefs.any { it is PaletteItem.AppShortcutAction })
    }

    @Test
    fun `universalAliases boost any aliased item to rank 1 across files, app shortcuts, settings, and contacts`() {
        val sampleFile = com.sujan.pipe.model.LocalFileItem(
            name = "citizenship_scan.pdf",
            absolutePath = "/storage/emulated/0/Documents/citizenship_scan.pdf",
            isDirectory = false,
            parentName = "Documents",
        )
        val sampleShortcut = AppShortcutItem(
            id = "appinfo:com.whatsapp",
            packageName = "com.whatsapp",
            appLabel = "WhatsApp",
            shortLabel = "App Settings & Permissions",
            longLabel = "WhatsApp · Storage, permissions, battery & force stop",
            kind = AppShortcutKind.APP_SYSTEM_INFO,
        )
        val aliases = listOf(
            UniversalAlias(
                targetKey = "file:/storage/emulated/0/Documents/citizenship_scan.pdf",
                alias = "myid",
                label = "citizenship_scan.pdf",
                category = "file",
            ),
            UniversalAlias(
                targetKey = sampleShortcut.usageKey,
                alias = "waset",
                label = "WhatsApp · App Settings & Permissions",
                category = "app:cfg",
            ),
        )

        val fileHit = QueryRouter.buildPaletteResults(
            rawInput = "myid",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = listOf(sampleFile),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            appShortcuts = listOf(sampleShortcut),
            universalAliases = aliases,
        )
        assertTrue(fileHit.first() is PaletteItem.FileAction)
        assertEquals("citizenship_scan.pdf", (fileHit.first() as PaletteItem.FileAction).file.name)

        val scHit = QueryRouter.buildPaletteResults(
            rawInput = "waset",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = listOf(sampleFile),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            appShortcuts = listOf(sampleShortcut),
            universalAliases = aliases,
        )
        assertTrue(scHit.first() is PaletteItem.AppShortcutAction)
        assertEquals("appinfo:com.whatsapp", (scHit.first() as PaletteItem.AppShortcutAction).shortcut.id)
    }

    @Test
    fun `direct unsaved number routes wa to WhatsApp Personal and wab to WhatsApp Business`() {
        val waResults = QueryRouter.buildPaletteResults(
            rawInput = "wa 9841234567 hello there",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(waResults.first() is PaletteItem.DirectNumberAction)
        val firstWa = waResults[0] as PaletteItem.DirectNumberAction
        val secondWa = waResults[1] as PaletteItem.DirectNumberAction
        assertEquals(DirectNumberPrimaryMode.WHATSAPP_PERSONAL, firstWa.primaryMode)
        assertEquals(DirectNumberPrimaryMode.WHATSAPP_BUSINESS, secondWa.primaryMode)
        assertEquals("9779841234567", firstWa.normalizedWhatsAppDigits)
        assertEquals("hello there", firstWa.messageText)

        val wabResults = QueryRouter.buildPaletteResults(
            rawInput = "wab 9841234567 invoice",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        val firstWab = wabResults[0] as PaletteItem.DirectNumberAction
        assertEquals(DirectNumberPrimaryMode.WHATSAPP_BUSINESS, firstWab.primaryMode)
        assertEquals("9779841234567", firstWab.normalizedWhatsAppDigits)
        assertEquals("invoice", firstWab.messageText)

        val rawPhoneResults = QueryRouter.buildPaletteResults(
            rawInput = "9841234567",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(rawPhoneResults.first() is PaletteItem.DirectNumberAction)
    }

    @Test
    fun `timer and alarm commands parse durations and 24-hour times accurately`() {
        val timerParsed = QueryRouter.parseDurationTimer("1h 30m baking")
        assertNotNull(timerParsed)
        assertEquals(5400, timerParsed!!.first)
        assertEquals("baking", timerParsed.second)

        val alarmParsed = QueryRouter.parseAlarmTime("6:30am workout")
        assertNotNull(alarmParsed)
        assertEquals(6, alarmParsed!!.first)
        assertEquals(30, alarmParsed.second)
        assertEquals("workout", alarmParsed.third)

        val timerResults = QueryRouter.buildPaletteResults(
            rawInput = "timer 12m tea",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(timerResults.first() is PaletteItem.TimerAlarmAction)
        val topTimer = timerResults.first() as PaletteItem.TimerAlarmAction
        assertFalse(topTimer.isAlarm)
        assertEquals(720, topTimer.totalSeconds)
        assertEquals("tea", topTimer.label)
    }

    @Test
    fun `detectDirectUrl recognizes bare domains, http URLs, localhost, and local IPs with ports`() {
        assertEquals("https://audiobookbay.lu", QueryRouter.detectDirectUrl("audiobookbay.lu"))
        assertEquals("https://github.com/sujansujan/Pipe", QueryRouter.detectDirectUrl("github.com/sujansujan/Pipe"))
        assertEquals("http://192.168.1.1:8080/admin", QueryRouter.detectDirectUrl("192.168.1.1:8080/admin"))
        assertEquals("http://localhost:3000", QueryRouter.detectDirectUrl("localhost:3000"))
        assertNull(QueryRouter.detectDirectUrl("yt lofi music"))
        assertNull(QueryRouter.detectDirectUrl("citizenship.pdf"))
    }

    @Test
    fun `stripTrackingParams removes utm, fbclid, igsh, and si query parameters`() {
        val dirty = "https://example.com/article?id=42&utm_source=twitter&utm_medium=social&fbclid=IwAR123"
        val clean = QueryRouter.stripTrackingParams(dirty)
        assertEquals("https://example.com/article?id=42", clean)

        val allDirty = "https://youtu.be/dQw4w9WgXcQ?si=abc123xyz&utm_campaign=share"
        assertEquals("https://youtu.be/dQw4w9WgXcQ", QueryRouter.stripTrackingParams(allDirty))
    }

    @Test
    fun `on-demand dictionary results only surface in DICTIONARY_ONLY mode`() {
        val sampleDict = listOf(
            DictionaryEntry(
                word = "serendipity",
                partOfSpeech = "noun",
                definition = "The occurrence and development of events by chance in a happy or beneficial way.",
                synonyms = "chance, fluke",
            )
        )
        val normalAll = QueryRouter.buildPaletteResults(
            rawInput = "serendipity",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            dictionaryMatches = sampleDict,
            isDictionaryInstalled = true,
        )
        assertFalse(normalAll.any { it is PaletteItem.DictionaryAction })

        val dictScoped = QueryRouter.buildPaletteResults(
            rawInput = "def serendipity",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
            dictionaryMatches = sampleDict,
            isDictionaryInstalled = true,
        )
        assertTrue(dictScoped.first() is PaletteItem.DictionaryAction)
        val firstDict = dictScoped.first() as PaletteItem.DictionaryAction
        assertEquals("serendipity", firstDict.entry?.word)
    }

    @Test
    fun `full v2 backup export and import round-trip preserves engines, bookmarks, prefixes, universalAliases, and excluded folders`() {
        val customPrefixes = PrefixConfig(files = "fl", dictionary = "d", clipboard = "cl")
        val customAliases = listOf(UniversalAlias("sys:sys_dev", "dv", "Developer Options", "sys"))
        val bundle = FullBackupBundle(
            version = 2,
            engines = engines,
            bookmarks = bookmarks,
            prefixes = customPrefixes,
            excludedFolders = listOf("Telegram", "WhatsApp"),
            usageCounts = mapOf("bm:bm_dl" to 9),
            universalAliases = customAliases,
        )
        val json = QueryRouter.exportFullBackupToJson(bundle)
        val restored = QueryRouter.importFullBackupFromJson(json)
        assertEquals(2, restored.version)
        assertEquals(engines.size, restored.engines.size)
        assertEquals(bookmarks.size, restored.bookmarks.size)
        assertEquals("fl", restored.prefixes?.files)
        assertEquals("d", restored.prefixes?.dictionary)
        assertEquals("cl", restored.prefixes?.clipboard)
        assertEquals(listOf("Telegram", "WhatsApp"), restored.excludedFolders)
        assertEquals(9, restored.usageCounts["bm:bm_dl"])
        assertEquals(1, restored.universalAliases.size)
        assertEquals("dv", restored.universalAliases.first().alias)
    }

    @Test
    fun `no keyword match falls back to default engine with full input as query`() {
        val res = QueryRouter.resolve("best mechanical keyboards 2026", engines)
        assertFalse(res.matchedByKeyword)
        assertNull(res.extractedKeyword)
        assertEquals("Google", res.engine.name)
        assertEquals("best mechanical keyboards 2026", res.query)
        assertFalse(res.isHomeLaunch)
        assertEquals("https://www.google.com/search?q=best+mechanical+keyboards+2026", res.targetUrl)
    }

    @Test
    fun `keyword with empty query opens engine home URL`() {
        val resYt = QueryRouter.resolve("yt", engines)
        assertTrue(resYt.matchedByKeyword)
        assertTrue(resYt.isHomeLaunch)
        assertEquals("", resYt.query)
        assertEquals("https://www.youtube.com", resYt.targetUrl)

        val resMaps = QueryRouter.resolve("maps   ", engines)
        assertTrue(resMaps.matchedByKeyword)
        assertTrue(resMaps.isHomeLaunch)
        assertEquals("", resMaps.query)
        assertEquals("https://www.google.com/maps", resMaps.targetUrl)
    }

    @Test
    fun `special characters in query are properly URL-encoded`() {
        val res = QueryRouter.resolve("g c++ & rust #1 100%?", engines)
        assertTrue(res.matchedByKeyword)
        assertEquals("g", res.extractedKeyword)
        assertEquals("c++ & rust #1 100%?", res.query)
        assertEquals("https://www.google.com/search?q=c%2B%2B+%26+rust+%231+100%25%3F", res.targetUrl)
    }

    @Test
    fun `multiple leading trailing and internal spaces are normalized cleanly`() {
        val res = QueryRouter.resolve("   gh     jetpack    compose   ascii   ", engines)
        assertTrue(res.matchedByKeyword)
        assertEquals("gh", res.extractedKeyword)
        assertEquals("jetpack compose ascii", res.query)
        assertEquals("https://github.com/search?q=jetpack+compose+ascii", res.targetUrl)
    }

    @Test
    fun `uppercase and mixed-case keywords match case-insensitively`() {
        val upperYt = QueryRouter.resolve("YT synthwave mix", engines)
        assertTrue(upperYt.matchedByKeyword)
        assertEquals("yt", upperYt.extractedKeyword)
        assertEquals("synthwave mix", upperYt.query)
        assertEquals("https://www.youtube.com/results?search_query=synthwave+mix", upperYt.targetUrl)

        val mixedWiki = QueryRouter.resolve("W Nepal Rastra Bank", engines)
        assertTrue(mixedWiki.matchedByKeyword)
        assertEquals("w", mixedWiki.extractedKeyword)
        assertEquals("https://en.wikipedia.org/w/index.php?search=Nepal+Rastra+Bank", mixedWiki.targetUrl)
    }

    @Test
    fun `inline validation catches duplicate keyword, spaces in keyword, missing query placeholder, and invalid URL`() {
        val dup = QueryRouter.validateEngine("Second YT", "YT", "https://youtube.com/results?q={query}", engines)
        assertFalse(dup.isValid)
        assertNotNull(dup.keywordError)

        val space = QueryRouter.validateEngine("My Search", "my key", "https://example.com/?q={query}", engines)
        assertFalse(space.isValid)
        assertEquals("! keyword cannot contain spaces", space.keywordError)

        val missing = QueryRouter.validateEngine("Example", "ex", "https://example.com/search", engines)
        assertFalse(missing.isValid)
        assertEquals("! url template must contain {query}", missing.urlTemplateError)

        val badUrl = QueryRouter.validateEngine("Bad", "bad", "ftp://not-http/{query}", engines)
        assertFalse(badUrl.isValid)
        assertNotNull(badUrl.urlTemplateError)
    }

    @Test
    fun `json export and import round-trip preserves all engines`() {
        val json = QueryRouter.exportEnginesToJson(engines)
        val roundTripped = QueryRouter.importEnginesFromJson(json)
        assertEquals(engines.size, roundTripped.size)
        assertEquals(engines.map { it.keyword }, roundTripped.map { it.keyword })
        assertEquals(1, roundTripped.count { it.isDefault })
    }

    @Test
    fun `extractQueryFromSearchUri decodes default browser search URLs and ignores normal websites`() {
        val qGoogle = QueryRouter.extractQueryFromSearchUri("https://www.google.com/search?q=yt+lofi+music&ie=UTF-8")
        assertEquals("yt lofi music", qGoogle)

        val qPipe = QueryRouter.extractQueryFromSearchUri("pipe://search?q=gh+compose")
        assertEquals("gh compose", qPipe)

        val normalSite = QueryRouter.extractQueryFromSearchUri("https://github.com/sujansujan/Pipe")
        assertNull(normalSite)
    }

    @Test
    fun `findMatchedIndices marks word-boundary, multi-token, and subsequence spans accurately`() {
        val mask1 = FuzzyMatcher.findMatchedIndices("Kalika Prasad", "kal")
        assertTrue(mask1[0] && mask1[1] && mask1[2])
        assertFalse(mask1[3])

        val mask2 = FuzzyMatcher.findMatchedIndices("citizenship_scan.pdf", "citi pdf")
        assertTrue(mask2[0] && mask2[1] && mask2[2] && mask2[3])
        assertFalse(mask2[4])
        val len = "citizenship_scan.pdf".length
        assertTrue(mask2[len - 3] && mask2[len - 2] && mask2[len - 1])
    }

    @Test
    fun `contact fuzzy search and folder bookmark aliases parse and rank accurately`() {
        val cmdContact = QueryRouter.parsePromptCommand("c kali", bookmarks)
        assertEquals(PromptIntentMode.CONTACTS_ONLY, cmdContact.mode)
        assertEquals("kali", cmdContact.filterQuery)

        val contacts = listOf(
            ContactItem("1", "Sujan Devkota", "9841000000"),
            ContactItem("2", "Kalika Prasad", "9841234567"),
            ContactItem("3", "Ramesh Kali", "9801112223"),
        )
        val matched = FuzzyMatcher.filterContacts("kali", contacts)
        assertEquals(2, matched.size)
        assertEquals("Kalika Prasad", matched.first().displayName)
        assertEquals("9779841234567", QueryRouter.normalizeWhatsAppPhone(matched.first().phoneNumber))

        val cmdDl = QueryRouter.parsePromptCommand("dl invoice", bookmarks)
        assertEquals(PromptIntentMode.SCOPED_FOLDER, cmdDl.mode)
        assertEquals("invoice", cmdDl.filterQuery)
        assertEquals("/storage/emulated/0/Download", cmdDl.scopedFolderBookmark?.target)

        val cmdFiles = QueryRouter.parsePromptCommand("f doc", bookmarks)
        assertEquals(PromptIntentMode.FILES_ONLY, cmdFiles.mode)
        val sampleItems = listOf(
            com.sujan.pipe.model.LocalFileItem("doc_notes.txt", "/storage/emulated/0/Download/doc_notes.txt", isDirectory = false, parentName = "Download"),
            com.sujan.pipe.model.LocalFileItem("Documents", "/storage/emulated/0/Documents", isDirectory = true, parentName = "storage"),
        )
        val fileMatches = FuzzyMatcher.filterFiles("doc", sampleItems)
        assertEquals(2, fileMatches.size)
        assertTrue(fileMatches.first().isDirectory)
        assertEquals("Documents", fileMatches.first().name)

        val usage = mapOf("file:/storage/emulated/0/Documents" to 5, "bm:bm_dl" to 12)
        val fOnly = QueryRouter.buildPaletteResults(
            rawInput = "f doc",
            engines = engines,
            bookmarks = bookmarks,
            contacts = contacts,
            storageFiles = sampleItems,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = usage,
        )
        assertTrue(fOnly.all { it is com.sujan.pipe.domain.PaletteItem.FileAction })

        val cOnly = QueryRouter.buildPaletteResults(
            rawInput = "c kali",
            engines = engines,
            bookmarks = bookmarks,
            contacts = contacts,
            storageFiles = sampleItems,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = usage,
        )
        assertTrue(cOnly.all { it is com.sujan.pipe.domain.PaletteItem.ContactAction })

        val allMostUsed = QueryRouter.buildPaletteResults(
            rawInput = "",
            engines = engines,
            bookmarks = bookmarks,
            contacts = contacts,
            storageFiles = sampleItems,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = usage,
        )
        assertTrue(allMostUsed.size <= 10)
        assertEquals("bm:bm_dl", allMostUsed.first().usageKey)
    }

    @Test
    fun `normalizeWhatsAppPhone respects configurable country code and empty raw mode`() {
        assertEquals("9779841234567", QueryRouter.normalizeWhatsAppPhone("9841234567", "977"))
        assertEquals("14155552671", QueryRouter.normalizeWhatsAppPhone("415-555-2671", "1"))
        assertEquals("919876543210", QueryRouter.normalizeWhatsAppPhone("09876543210", "91"))
        assertEquals("9841234567", QueryRouter.normalizeWhatsAppPhone("9841234567", ""))
    }

    @Test
    fun `v2 JSON backup round-trips escaped quotes, backslashes, and whatsAppCountryCode cleanly`() {
        val trickyBm = com.sujan.pipe.model.PipeBookmark(
            id = "bm_tricky",
            alias = "tricky",
            title = "Docs \"Quoted\" \\ Path",
            target = "https://example.com/a?x=1&y=2",
            kind = com.sujan.pipe.model.BookmarkKind.LINK,
            tags = "work\\dev",
        )
        val bundle = FullBackupBundle(
            version = 2,
            engines = engines,
            bookmarks = bookmarks + trickyBm,
            whatsAppCountryCode = "1",
        )
        val json = QueryRouter.exportFullBackupToJson(bundle)
        val restored = QueryRouter.importFullBackupFromJson(json)
        val restoredTricky = restored.bookmarks.first { it.id == "bm_tricky" }
        assertEquals("Docs \"Quoted\" \\ Path", restoredTricky.title)
        assertEquals("work\\dev", restoredTricky.tags)
        assertEquals("1", restored.whatsAppCountryCode)
    }

    @Test
    fun `quick remove history label does not double-escape quotes`() {
        val sampleHist = listOf(
            com.sujan.pipe.model.SearchHistoryEntry(
                id = 42L,
                rawInput = "yt rust",
                engineName = "YouTube",
                engineKeyword = "yt",
                queryText = "rust",
                resolvedUrl = "https://www.youtube.com/results?search_query=rust",
                timestampEpochMs = 1_700_000_000_000L,
            )
        )
        val rmResults = QueryRouter.buildPaletteResults(
            rawInput = "rm yt",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = sampleHist,
            usageMap = emptyMap(),
        )
        val histRm = rmResults.filterIsInstance<PaletteItem.QuickRemoveAction>().first { it.isHistory }
        assertEquals("Delete History: \"yt rust\"", histRm.displayTitle)
    }

    @Test
    fun `empty f and f recent sort files by lastModifiedMs descending ahead of directories`() {
        val sampleFiles = listOf(
            LocalFileItem("OldFolder", "/storage/emulated/0/OldFolder", isDirectory = true, parentName = "storage", lastModifiedMs = 9_000_000L),
            LocalFileItem("old_doc.pdf", "/storage/emulated/0/Download/old_doc.pdf", isDirectory = false, parentName = "Download", sizeBytes = 2048L, lastModifiedMs = 1_000_000L),
            LocalFileItem("fresh_receipt.pdf", "/storage/emulated/0/Download/fresh_receipt.pdf", isDirectory = false, parentName = "Download", sizeBytes = 4096L, lastModifiedMs = 5_000_000L),
            LocalFileItem("newest_shot.png", "/storage/emulated/0/Pictures/Screenshots/newest_shot.png", isDirectory = false, parentName = "Pictures/Screenshots", sizeBytes = 8192L, lastModifiedMs = 8_000_000L),
        )
        val bareF = QueryRouter.buildPaletteResults(
            rawInput = "f ",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = sampleFiles,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = mapOf("file:/storage/emulated/0/Download/old_doc.pdf" to 50),
        ).filterIsInstance<PaletteItem.FileAction>()
        assertEquals("newest_shot.png", bareF[0].file.name)
        assertEquals("fresh_receipt.pdf", bareF[1].file.name)
        assertEquals("old_doc.pdf", bareF[2].file.name)
        assertEquals("OldFolder", bareF[3].file.name)

        val recentAll = QueryRouter.buildPaletteResults(
            rawInput = "f recent",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = sampleFiles,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        ).filterIsInstance<PaletteItem.FileAction>()
        assertEquals("newest_shot.png", recentAll[0].file.name)
        assertEquals("fresh_receipt.pdf", recentAll[1].file.name)

        val recentPdf = QueryRouter.buildPaletteResults(
            rawInput = "f recent pdf",
            engines = engines,
            bookmarks = bookmarks,
            contacts = emptyList(),
            storageFiles = sampleFiles,
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        ).filterIsInstance<PaletteItem.FileAction>()
        assertEquals(2, recentPdf.size)
        assertEquals("fresh_receipt.pdf", recentPdf[0].file.name)
        assertEquals("old_doc.pdf", recentPdf[1].file.name)
    }

    @Test
    fun `v3 full backup round-trips youtube history, floccus bookmarks, search history, and app settings`() {
        val sampleYt = listOf(
            com.sujan.pipe.model.YouTubeWatchEntry(
                id = "dQw4w9WgXcQ",
                videoId = "dQw4w9WgXcQ",
                title = "Kotlin Coroutines Deep Dive",
                channel = "KotlinConf",
                url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                watchedAtMs = 1_733_000_000_000L,
                durationMs = 1_800_000L,
                positionMs = 420_000L,
                watchCount = 2,
                sourceApp = "Morphe",
            )
        )
        val sampleFloccus = listOf(
            com.sujan.pipe.model.FloccusBookmarkItem(
                id = "fl_1",
                title = "Pipe Repo",
                url = "https://github.com/sujansujan/Pipe",
                folderPath = "Dev / Android",
            )
        )
        val sampleHist = listOf(
            com.sujan.pipe.model.SearchHistoryEntry(
                id = 99L,
                rawInput = "g android",
                engineName = "Google",
                engineKeyword = "g",
                queryText = "android",
                resolvedUrl = "https://www.google.com/search?q=android",
                timestampEpochMs = 1_733_000_001_000L,
            )
        )
        val sampleSettings = com.sujan.pipe.model.BackupAppSettings(
            themeMode = "Dark",
            paletteChoice = "MOSS",
            overlayBottomAnchored = true,
            overlayOpacity = 0.92f,
            youtubeMonitoredPackagesCustom = true,
            youtubeMonitoredPackages = listOf("app.morphe.android.youtube", "com.google.android.youtube"),
            floccusSourcePath = "/storage/emulated/0/Google Drive/bookmarks.xbel",
            floccusSourceLabel = "bookmarks.xbel",
            floccusUnifiedSearch = false,
            dictionaryInstalled = true,
            dictionarySourceName = "pipe-dict.tsv",
            dictionarySourcePath = "/storage/emulated/0/Download/pipe-dict.tsv",
        )
        val bundle = FullBackupBundle(
            version = 3,
            engines = engines,
            bookmarks = bookmarks,
            searchHistory = sampleHist,
            youtubeHistory = sampleYt,
            floccusBookmarks = sampleFloccus,
            appSettings = sampleSettings,
        )
        val json = QueryRouter.exportFullBackupToJson(bundle)
        val restored = QueryRouter.importFullBackupFromJson(json)
        assertEquals(3, restored.version)
        assertEquals(1, restored.youtubeHistory.size)
        assertEquals("Kotlin Coroutines Deep Dive", restored.youtubeHistory[0].title)
        assertEquals(420_000L, restored.youtubeHistory[0].positionMs)
        assertEquals(1, restored.floccusBookmarks.size)
        assertEquals("Dev / Android", restored.floccusBookmarks[0].folderPath)
        assertEquals(1, restored.searchHistory.size)
        assertEquals("g android", restored.searchHistory[0].rawInput)
        assertNotNull(restored.appSettings)
        assertEquals("Dark", restored.appSettings!!.themeMode)
        assertEquals(true, restored.appSettings!!.overlayBottomAnchored)
        assertEquals(true, restored.appSettings!!.youtubeMonitoredPackagesCustom)
        assertEquals(listOf("app.morphe.android.youtube", "com.google.android.youtube"), restored.appSettings!!.youtubeMonitoredPackages)
        assertEquals("/storage/emulated/0/Download/pipe-dict.tsv", restored.appSettings!!.dictionarySourcePath)
        assertEquals(true, restored.appSettings!!.dictionaryInstalled)
        assertEquals(false, restored.appSettings!!.floccusUnifiedSearch)
    }
}
