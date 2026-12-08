package com.sujan.pipe.domain

import com.sujan.pipe.data.FloccusBookmarkManager
import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.ContactQuickAction
import com.sujan.pipe.model.DefaultEngines
import com.sujan.pipe.model.DefaultSystemShortcuts
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.FullBackupBundle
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

object QueryRouter {

    const val MAX_PALETTE_RESULTS = 10
    private val WHITESPACE_REGEX = Regex("\\s+")

    // --- Delegated feature modules (keeps public API & tests 100% compatible) ---

    fun detectDirectUrl(rawInput: String): String? =
        UrlAndClipboardTools.detectDirectUrl(rawInput)

    fun stripTrackingParams(rawUrl: String): String =
        UrlAndClipboardTools.stripTrackingParams(rawUrl)

    fun parseDirectPhoneInput(rawInput: String): Pair<String, String>? =
        UrlAndClipboardTools.parseDirectPhoneInput(rawInput)

    fun normalizePipeUrlTemplate(rawUrl: String): String =
        UrlAndClipboardTools.normalizePipeUrlTemplate(rawUrl)

    fun inferTitleFromTarget(alias: String, target: String): String =
        UrlAndClipboardTools.inferTitleFromTarget(alias, target)

    fun normalizeWhatsAppPhone(rawPhone: String, defaultCountryCode: String = "977"): String =
        UrlAndClipboardTools.normalizeWhatsAppPhone(rawPhone, defaultCountryCode)

    fun extractQueryFromSearchUri(rawUri: String?): String? =
        UrlAndClipboardTools.extractQueryFromSearchUri(rawUri)

    fun buildSearchUrl(urlTemplate: String, query: String): String =
        UrlAndClipboardTools.buildSearchUrl(urlTemplate, query)

    fun parseDurationTimer(rawArgs: String): Pair<Int, String>? =
        TimerAlarmParser.parseDurationTimer(rawArgs)

    fun formatDurationSummary(totalSeconds: Int): String =
        TimerAlarmParser.formatDurationSummary(totalSeconds)

    fun parseAlarmTime(rawArgs: String): Triple<Int, Int, String>? =
        TimerAlarmParser.parseAlarmTime(rawArgs)

    fun formatAlarmTime(hour24: Int, minute: Int): String =
        TimerAlarmParser.formatAlarmTime(hour24, minute)

    fun parseQuickAddContact(rawArgs: String): Pair<String, String>? =
        QuickAddRemoveBuilder.parseQuickAddContact(rawArgs)

    fun parseQuickAddBookmark(rawArgs: String, clipboardText: String = ""): Triple<String, String, Pair<String, BookmarkKind>>? =
        QuickAddRemoveBuilder.parseQuickAddBookmark(rawArgs, clipboardText)

    fun parseQuickAddPipe(rawArgs: String, clipboardText: String = ""): Triple<String, String, String>? =
        QuickAddRemoveBuilder.parseQuickAddPipe(rawArgs, clipboardText)

    private fun buildClipboardAndTextSuggestions(
        rawSub: String,
        clipboardText: String,
        whatsAppCountryCode: String = "977",
    ): List<PaletteItem> = UrlAndClipboardTools.buildClipboardAndTextSuggestions(rawSub, clipboardText, whatsAppCountryCode)

    private fun buildQuickAddSuggestions(
        rawSub: String,
        clipboardText: String,
        prefixes: PrefixConfig = PrefixConfig(),
    ): List<PaletteItem> = QuickAddRemoveBuilder.buildQuickAddSuggestions(rawSub, clipboardText, prefixes)

    private fun buildQuickRemoveSuggestions(
        rawSub: String,
        bookmarks: List<PipeBookmark>,
        engines: List<SearchEngine>,
        history: List<SearchHistoryEntry>,
        prefixes: PrefixConfig = PrefixConfig(),
    ): List<PaletteItem> = QuickAddRemoveBuilder.buildQuickRemoveSuggestions(rawSub, bookmarks, engines, history, prefixes)

    fun exportFullBackupToJson(bundle: FullBackupBundle): String =
        BackupSerializer.exportFullBackupToJson(bundle)

    fun importFullBackupFromJson(json: String): FullBackupBundle =
        BackupSerializer.importFullBackupFromJson(json)

    fun exportEnginesToJson(engines: List<SearchEngine>): String =
        BackupSerializer.exportEnginesToJson(engines)

    fun importEnginesFromJson(json: String): List<SearchEngine> =
        BackupSerializer.importEnginesFromJson(json)
    fun scoreSystemShortcut(rawQuery: String, shortcut: SystemSettingShortcut): Int {
        val clean = rawQuery.trim().lowercase()
        if (clean.isEmpty()) return 200
        val aliasScore = when {
            shortcut.aliasLower == clean -> 2400
            shortcut.aliasLower.startsWith(clean) -> 1100
            else -> FuzzyMatcher.scorePreLowered(clean, shortcut.aliasLower)
        }
        val titleScore = FuzzyMatcher.scorePreLowered(clean, shortcut.titleLower)
        val kwScore = FuzzyMatcher.scorePreLowered(clean, shortcut.keywordsLower)
        return maxOf(aliasScore, titleScore, kwScore)
    }

    fun scoreAppShortcut(rawQuery: String, item: AppShortcutItem): Int {
        val clean = rawQuery.trim().lowercase()
        if (clean.isEmpty()) return 120
        val shortcutScore = FuzzyMatcher.scorePreLowered(clean, item.shortcutLabelLower)
        val combinedScore = FuzzyMatcher.scorePreLowered(clean, item.combinedLower)
        val appScore = FuzzyMatcher.scorePreLowered(clean, item.appLabelLower)
        val effectiveAppScore = if (appScore >= 600) (appScore - 120).coerceAtLeast(150) else 0
        return maxOf(shortcutScore, combinedScore, effectiveAppScore)
    }

    fun parsePromptCommand(
        rawInput: String,
        bookmarks: List<PipeBookmark>,
        engines: List<SearchEngine> = DefaultEngines.LIST,
        prefixes: PrefixConfig = PrefixConfig(),
    ): ParsedPromptCommand {
        val trimmedStart = rawInput.trimStart()
        val trimmed = trimmedStart.trimEnd()
        if (trimmed.isEmpty()) {
            return ParsedPromptCommand(PromptIntentMode.ALL, "")
        }

        val firstToken = trimmedStart.takeWhile { !it.isWhitespace() }
        val firstLower = firstToken.lowercase()
        val hasSpaceAfterFirst = trimmedStart.length > firstToken.length
        val remainder = if (hasSpaceAfterFirst) trimmedStart.substring(firstToken.length).trim() else ""

        if (firstLower == "+" || firstLower == "add") {
            return ParsedPromptCommand(PromptIntentMode.ADD_COMMAND, remainder)
        }
        if (firstLower.startsWith("+") && firstLower.length > 1) {
            val inlineRem = (firstToken.drop(1) + (if (remainder.isNotEmpty()) " $remainder" else "")).trim()
            return ParsedPromptCommand(PromptIntentMode.ADD_COMMAND, inlineRem)
        }
        if (firstLower == "del" || firstLower == "rm" || firstLower == "remove" || (firstLower == "-" && hasSpaceAfterFirst)) {
            return ParsedPromptCommand(PromptIntentMode.RM_COMMAND, remainder)
        }

        // Separate Built-in T9 Calculator: explicit `=`, `=<expr>`, `calc`, or `calculator` only
        if (firstLower == "=" || firstLower == "calc" || firstLower == "calculator") {
            return ParsedPromptCommand(PromptIntentMode.CALCULATOR_ONLY, remainder)
        }
        if (firstLower.startsWith("=") && firstLower.length > 1) {
            val inlineExpr = (firstToken.drop(1) + (if (remainder.isNotEmpty()) " $remainder" else "")).trim()
            return ParsedPromptCommand(PromptIntentMode.CALCULATOR_ONLY, inlineExpr)
        }

        val bPrefix = prefixes.bookmarksClean
        val sPrefix = prefixes.pipesClean
        val cPrefix = prefixes.contactsClean
        val appPrefix = prefixes.appsClean
        val fPrefix = prefixes.filesClean
        val histPrefix = prefixes.historyClean
        val defPrefix = prefixes.dictionaryClean
        val clipPrefix = prefixes.clipboardClean
        val setPrefix = prefixes.systemSettingsClean
        val ythPrefix = prefixes.youtubeHistoryClean
        val flPrefix = prefixes.floccusClean

        // True Offline YouTube Watch History: `yth` / `yth <query>` / `ytwatch <query>`
        if (firstLower == ythPrefix || firstLower == "yth" || firstLower == "ytwatch" || firstLower == "watchhist") {
            return ParsedPromptCommand(PromptIntentMode.YOUTUBE_HISTORY_ONLY, remainder)
        }

        // Floccus Synced Bookmarks: `fl` / `fl <query>` / `floccus <query>`
        // Guard against user explicitly setting another category's prefix (e.g. files="fl") to the same token.
        val flCollidesWithOtherPrefix = flPrefix == fPrefix || flPrefix == bPrefix || flPrefix == sPrefix ||
            flPrefix == cPrefix || flPrefix == appPrefix || flPrefix == histPrefix ||
            flPrefix == defPrefix || flPrefix == clipPrefix || flPrefix == setPrefix || flPrefix == ythPrefix
        if (firstLower == "floccus" || (!flCollidesWithOtherPrefix && firstLower == flPrefix)) {
            return ParsedPromptCommand(PromptIntentMode.FLOCCUS_ONLY, remainder)
        }

        // On-Demand Offline Dictionary: `def <word>` or custom dictionary prefix
        if ((firstLower == defPrefix || firstLower == "def" || firstLower == "dict" || firstLower == "define") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.DICTIONARY_ONLY, remainder)
        }

        // Clipboard & Text Tools: `clip` (works immediately or with space) or `txt <text>`
        if (firstLower == clipPrefix || firstLower == "clip" || ((firstLower == "txt" || firstLower == "text") && hasSpaceAfterFirst)) {
            return ParsedPromptCommand(PromptIntentMode.CLIPBOARD_ONLY, remainder)
        }

        // Feature #1: Deep Android System Settings (`set <query>` or `sys <query>`)
        if ((firstLower == setPrefix || firstLower == "set" || firstLower == "sys" || firstLower == "settings") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.SYSTEM_SETTINGS_ONLY, remainder)
        }

        // Feature #10: Quick Countdown Timer & Alarm (`timer 12m`, `alarm 06:30`)
        if ((firstLower == "timer" || firstLower == "tmr") && (hasSpaceAfterFirst || trimmed.equals("timer", ignoreCase = true))) {
            return ParsedPromptCommand(PromptIntentMode.TIMER_ALARM_ONLY, remainder, isAlarmCommand = false)
        }
        if ((firstLower == "alarm" || firstLower == "alm") && (hasSpaceAfterFirst || trimmed.equals("alarm", ignoreCase = true))) {
            return ParsedPromptCommand(PromptIntentMode.TIMER_ALARM_ONLY, remainder, isAlarmCommand = true)
        }

        // Natural-language Google Calendar Event Entry (`cal <text>`, `ev <text>`, `event <text>`)
        if ((firstLower == "cal" || firstLower == "ev" || firstLower == "event") &&
            (hasSpaceAfterFirst || trimmed.equals("cal", ignoreCase = true))
        ) {
            return ParsedPromptCommand(PromptIntentMode.CALENDAR_ONLY, remainder)
        }

        // Feature #3: Direct WhatsApp (`wa <num>`) & WhatsApp Business (`wab <num>`) for unsaved numbers (or saved contacts)
        if ((firstLower == "wa" || firstLower == "whatsapp") && hasSpaceAfterFirst) {
            val parsedPhone = parseDirectPhoneInput(remainder)
            if (parsedPhone != null || remainder.isEmpty() || remainder.any { it.isDigit() }) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.DIRECT_NUMBER_ONLY,
                    filterQuery = remainder,
                    directNumberMode = DirectNumberPrimaryMode.WHATSAPP_PERSONAL,
                )
            } else {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.CONTACTS_ONLY,
                    filterQuery = remainder,
                    contactAction = ContactQuickAction.WHATSAPP,
                )
            }
        }
        if ((firstLower == "wab" || firstLower == "wb" || firstLower == "w4b") && hasSpaceAfterFirst) {
            val parsedPhone = parseDirectPhoneInput(remainder)
            if (parsedPhone != null || remainder.isEmpty() || remainder.any { it.isDigit() }) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.DIRECT_NUMBER_ONLY,
                    filterQuery = remainder,
                    directNumberMode = DirectNumberPrimaryMode.WHATSAPP_BUSINESS,
                )
            } else {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.CONTACTS_ONLY,
                    filterQuery = remainder,
                    contactAction = ContactQuickAction.WHATSAPP_BUSINESS,
                )
            }
        }

        // 1. Dedicated Bookmark Prefix: `<bPrefix> <query>` or `bm <query>`
        if ((firstLower == bPrefix || firstLower == "b" || firstLower == "bm") && hasSpaceAfterFirst) {
            if (remainder.isNotEmpty()) {
                val subTokens = remainder.split(WHITESPACE_REGEX, limit = 2)
                val subFirst = subTokens[0].lowercase()
                val subHasSpace = remainder.length > subTokens[0].length
                val subRem = if (subTokens.size > 1) subTokens[1].trim() else ""
                val folderBm = bookmarks.firstOrNull {
                    it.kind == BookmarkKind.FOLDER && it.alias.equals(subFirst, ignoreCase = true)
                }
                if (folderBm != null && (subHasSpace || subRem.isNotEmpty())) {
                    return ParsedPromptCommand(
                        mode = PromptIntentMode.SCOPED_FOLDER,
                        filterQuery = subRem,
                        exactBookmark = if (subRem.isEmpty()) folderBm else null,
                        scopedFolderBookmark = folderBm,
                    )
                }
                val exactBm = bookmarks.firstOrNull { it.alias.equals(remainder, ignoreCase = true) }
                return ParsedPromptCommand(
                    mode = PromptIntentMode.BOOKMARKS_ONLY,
                    filterQuery = remainder,
                    exactBookmark = exactBm,
                )
            }
            return ParsedPromptCommand(PromptIntentMode.BOOKMARKS_ONLY, "")
        }

        // 2. Dedicated Search Pipe Prefix: `<sPrefix> <keyword> [query]`
        if ((firstLower == sPrefix || firstLower == "s" || firstLower == "pipe" || firstLower == "pipes") && hasSpaceAfterFirst) {
            if (remainder.isEmpty()) {
                return ParsedPromptCommand(PromptIntentMode.PIPES_LIST, "")
            }
            val subTokens = remainder.split(WHITESPACE_REGEX, limit = 2)
            val subFirst = subTokens[0].lowercase()
            val subHasSpace = remainder.length > subTokens[0].length
            val subRem = if (subTokens.size > 1) subTokens[1].trim() else ""
            val matchedEng = engines.firstOrNull { it.keyword.equals(subFirst, ignoreCase = true) }
            if (matchedEng != null) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.ENGINE_ONLY,
                    filterQuery = subRem,
                    matchedEngine = matchedEng,
                )
            }
            if (!subHasSpace) {
                return ParsedPromptCommand(PromptIntentMode.PIPES_LIST, subFirst)
            }
            val fallbackEng = engines.firstOrNull {
                it.keyword.lowercase().startsWith(subFirst) || it.name.lowercase().startsWith(subFirst)
            }
            if (fallbackEng != null) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.ENGINE_ONLY,
                    filterQuery = subRem,
                    matchedEngine = fallbackEng,
                )
            }
            return ParsedPromptCommand(PromptIntentMode.PIPES_LIST, remainder)
        }

        // 3. Contact alias: `<cPrefix> <name>`
        if ((firstLower == cPrefix || firstLower == "c" || firstLower == "call" || firstLower == "contact") && hasSpaceAfterFirst) {
            val subTokens = remainder.trim().split(WHITESPACE_REGEX)
            if (subTokens.size >= 2) {
                val lastToken = subTokens.last().lowercase()
                val chainedAction = when (lastToken) {
                    "wab", "wb", "w4b" -> ContactQuickAction.WHATSAPP_BUSINESS
                    "wa", "whatsapp", "w" -> ContactQuickAction.WHATSAPP
                    "sms", "text", "msg", "s" -> ContactQuickAction.SMS
                    "call", "dial", "tel" -> ContactQuickAction.CALL
                    else -> null
                }
                if (chainedAction != null) {
                    val namePart = subTokens.dropLast(1).joinToString(" ")
                    return ParsedPromptCommand(
                        mode = PromptIntentMode.CONTACTS_ONLY,
                        filterQuery = namePart,
                        contactAction = chainedAction,
                    )
                }
            }
            return ParsedPromptCommand(PromptIntentMode.CONTACTS_ONLY, remainder, contactAction = ContactQuickAction.CALL)
        }

        // 4. Direct App Launcher alias: `<appPrefix> <query>`
        if ((firstLower == appPrefix || firstLower == "app" || firstLower == "apps" || firstLower == "ap") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.APPS_ONLY, remainder)
        }

        // 5. File + Folder search alias: `<fPrefix> <query>`
        if ((firstLower == fPrefix || firstLower == "f" || firstLower == "file" || firstLower == "files") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.FILES_ONLY, remainder)
        }

        // 6. History search alias: `<histPrefix> <query>`
        if ((firstLower == histPrefix || firstLower == "hist" || firstLower == "history") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.HISTORY_ONLY, remainder)
        }

        // 7. Directory-only alias: `d <query>`
        if ((firstLower == "d" || firstLower == "dir" || firstLower == "folder" || firstLower == "folders") && hasSpaceAfterFirst) {
            return ParsedPromptCommand(PromptIntentMode.DIRS_ONLY, remainder)
        }

        // 8. Direct Folder Bookmark or Engine Keyword when followed by a space
        if (hasSpaceAfterFirst) {
            val matchedBookmark = bookmarks.firstOrNull {
                it.alias.isNotBlank() && it.alias.equals(firstLower, ignoreCase = true)
            }
            val matchedEngine = engines.firstOrNull {
                it.keyword.equals(firstLower, ignoreCase = true)
            }

            if (matchedBookmark != null && matchedEngine != null) {
                return when {
                    remainder.isNotEmpty() && matchedBookmark.kind != BookmarkKind.FOLDER ->
                        ParsedPromptCommand(PromptIntentMode.ENGINE_ONLY, remainder, matchedEngine = matchedEngine)
                    remainder.isNotEmpty() && matchedBookmark.kind == BookmarkKind.FOLDER ->
                        ParsedPromptCommand(PromptIntentMode.SCOPED_FOLDER, remainder, scopedFolderBookmark = matchedBookmark)
                    else ->
                        ParsedPromptCommand(PromptIntentMode.ALL, firstLower)
                }
            }

            if (matchedBookmark != null && matchedBookmark.kind == BookmarkKind.FOLDER) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.SCOPED_FOLDER,
                    filterQuery = remainder,
                    exactBookmark = if (remainder.isEmpty()) matchedBookmark else null,
                    scopedFolderBookmark = matchedBookmark,
                )
            }

            if (matchedEngine != null) {
                return ParsedPromptCommand(
                    mode = PromptIntentMode.ENGINE_ONLY,
                    filterQuery = remainder,
                    matchedEngine = matchedEngine,
                )
            }
        }

        return ParsedPromptCommand(PromptIntentMode.ALL, trimmed)
    }

    fun buildPaletteResults(
        rawInput: String,
        engines: List<SearchEngine>,
        bookmarks: List<PipeBookmark>,
        contacts: List<ContactItem>,
        storageFiles: List<LocalFileItem>,
        scopedFolderFiles: List<LocalFileItem>,
        history: List<SearchHistoryEntry>,
        usageMap: Map<String, Int>,
        installedApps: List<InstalledAppItem> = emptyList(),
        appShortcuts: List<AppShortcutItem> = emptyList(),
        universalAliases: List<UniversalAlias> = emptyList(),
        clipboardText: String = "",
        prefixes: PrefixConfig = PrefixConfig(),
        dictionaryMatches: List<DictionaryEntry> = emptyList(),
        isDictionaryInstalled: Boolean = false,
        whatsAppFlavor: WhatsAppFlavor = WhatsAppFlavor.BOTH,
        whatsAppCountryCode: String = "977",
        youtubeHistoryMatches: List<YouTubeWatchEntry> = emptyList(),
        youtubeHistoryTotalCount: Int = 0,
        isYouTubeListenerEnabled: Boolean = false,
        floccusBookmarks: List<FloccusBookmarkItem> = emptyList(),
        includeFloccusInUnified: Boolean = true,
        hiddenItemKeys: Set<String> = emptySet(),
        discoveredSystemSettings: List<SystemSettingShortcut> = emptyList(),
    ): List<PaletteItem> {
        val effectiveBookmarks = if (hiddenItemKeys.isEmpty()) bookmarks else bookmarks.filterNot { "bm:${it.id}" in hiddenItemKeys }
        val effectiveContacts = if (hiddenItemKeys.isEmpty()) contacts else contacts.filterNot { "contact:${it.cleanPhone}" in hiddenItemKeys }
        val effectiveStorageFiles = if (hiddenItemKeys.isEmpty()) storageFiles else storageFiles.filterNot { "file:${it.absolutePath}" in hiddenItemKeys }
        val effectiveScopedFiles = if (hiddenItemKeys.isEmpty()) scopedFolderFiles else scopedFolderFiles.filterNot { "file:${it.absolutePath}" in hiddenItemKeys }
        val effectiveApps = if (hiddenItemKeys.isEmpty()) installedApps else installedApps.filterNot { "app:${it.packageName}" in hiddenItemKeys }
        val effectiveShortcuts = if (hiddenItemKeys.isEmpty()) appShortcuts else appShortcuts.filterNot { it.usageKey in hiddenItemKeys }
        val effectiveFloccus = if (hiddenItemKeys.isEmpty()) floccusBookmarks else floccusBookmarks.filterNot { it.usageKey in hiddenItemKeys }
        val effectiveHistory = if (hiddenItemKeys.isEmpty()) history else history.filterNot { "hist:${it.rawInput.lowercase()}" in hiddenItemKeys }
        val combinedSystemSettings = if (discoveredSystemSettings.isEmpty()) {
            DefaultSystemShortcuts.LIST
        } else {
            (DefaultSystemShortcuts.LIST + discoveredSystemSettings).distinctBy { it.id }
        }
        val effectiveSystemSettings = if (hiddenItemKeys.isEmpty()) combinedSystemSettings else combinedSystemSettings.filterNot { "sys:${it.id}" in hiddenItemKeys }
        val rawResults = buildPaletteResultsInternal(
            rawInput = rawInput,
            engines = engines,
            bookmarks = effectiveBookmarks,
            contacts = effectiveContacts,
            storageFiles = effectiveStorageFiles,
            scopedFolderFiles = effectiveScopedFiles,
            history = effectiveHistory,
            usageMap = usageMap,
            installedApps = effectiveApps,
            appShortcuts = effectiveShortcuts,
            universalAliases = universalAliases,
            clipboardText = clipboardText,
            prefixes = prefixes,
            dictionaryMatches = dictionaryMatches,
            isDictionaryInstalled = isDictionaryInstalled,
            whatsAppFlavor = whatsAppFlavor,
            whatsAppCountryCode = whatsAppCountryCode,
            youtubeHistoryMatches = youtubeHistoryMatches,
            youtubeHistoryTotalCount = youtubeHistoryTotalCount,
            isYouTubeListenerEnabled = isYouTubeListenerEnabled,
            floccusBookmarks = effectiveFloccus,
            includeFloccusInUnified = includeFloccusInUnified,
            systemSettings = effectiveSystemSettings,
        )
        return if (hiddenItemKeys.isEmpty()) rawResults else rawResults.filterNot { it.usageKey in hiddenItemKeys }
    }

    private fun buildPaletteResultsInternal(
        rawInput: String,
        engines: List<SearchEngine>,
        bookmarks: List<PipeBookmark>,
        contacts: List<ContactItem>,
        storageFiles: List<LocalFileItem>,
        scopedFolderFiles: List<LocalFileItem>,
        history: List<SearchHistoryEntry>,
        usageMap: Map<String, Int>,
        installedApps: List<InstalledAppItem> = emptyList(),
        appShortcuts: List<AppShortcutItem> = emptyList(),
        universalAliases: List<UniversalAlias> = emptyList(),
        clipboardText: String = "",
        prefixes: PrefixConfig = PrefixConfig(),
        dictionaryMatches: List<DictionaryEntry> = emptyList(),
        isDictionaryInstalled: Boolean = false,
        whatsAppFlavor: WhatsAppFlavor = WhatsAppFlavor.BOTH,
        whatsAppCountryCode: String = "977",
        youtubeHistoryMatches: List<YouTubeWatchEntry> = emptyList(),
        youtubeHistoryTotalCount: Int = 0,
        isYouTubeListenerEnabled: Boolean = false,
        floccusBookmarks: List<FloccusBookmarkItem> = emptyList(),
        includeFloccusInUnified: Boolean = true,
        systemSettings: List<SystemSettingShortcut> = DefaultSystemShortcuts.LIST,
    ): List<PaletteItem> {
        val cmd = parsePromptCommand(rawInput, bookmarks, engines, prefixes)
        val filterQueryLower = cmd.filterQuery.trim().lowercase()
        val filterQueryNorm = FuzzyMatcher.normalizeForSearch(filterQueryLower)
        val aliasByTargetKey = universalAliases.associate { it.targetKey to it.aliasLower }
        fun usageOf(key: String): Int = usageMap[key] ?: 0
        fun usageBonus(key: String): Int = (usageMap[key] ?: 0) * 35
        fun customAliasScore(targetKey: String, rawQuery: String): Int {
            val clean = rawQuery.trim().lowercase()
            if (clean.isEmpty()) return 0
            val alias = aliasByTargetKey[targetKey] ?: return 0
            return when {
                alias == clean -> 12_000
                alias.startsWith(clean) -> 1_600
                else -> FuzzyMatcher.scorePreLowered(clean, alias)
            }
        }

        return when (cmd.mode) {
            PromptIntentMode.ADD_COMMAND -> buildQuickAddSuggestions(cmd.filterQuery, clipboardText, prefixes)

            PromptIntentMode.RM_COMMAND -> buildQuickRemoveSuggestions(cmd.filterQuery, bookmarks, engines, history, prefixes)

            PromptIntentMode.CALCULATOR_ONLY -> {
                val expr = cmd.filterQuery.trim()
                val eval = PipeCalculator.evaluate(expr)
                listOf(
                    PaletteItem.CalculatorAction(
                        expression = expr,
                        plainValue = eval.plainValue,
                        formattedValue = eval.formattedValue,
                        isValid = eval.isValid,
                        errorMessage = eval.errorMessage,
                    )
                )
            }

            PromptIntentMode.YOUTUBE_HISTORY_ONLY -> {
                val q = cmd.filterQuery.trim()
                val out = mutableListOf<PaletteItem>()
                if (youtubeHistoryMatches.isEmpty() && youtubeHistoryTotalCount == 0) {
                    out.add(
                        PaletteItem.YouTubeWatchAction(
                            entry = null,
                            query = q,
                            isSetupPrompt = true,
                            setupTitle = if (isYouTubeListenerEnabled) {
                                "Offline YouTube History Ready (0 videos yet)"
                            } else {
                                "Enable Offline YouTube Watch History"
                            },
                            setupSubtitle = if (isYouTubeListenerEnabled) {
                                "play a YouTube video or tap to import Takeout watch-history.json"
                            } else {
                                "tap to grant Notification Access for auto-capture or import Takeout JSON"
                            },
                            usageKey = "ytw:setup",
                            rankScore = 100_000,
                        )
                    )
                } else {
                    youtubeHistoryMatches.forEachIndexed { idx, entry ->
                        val uKey = "ytw:${entry.id}"
                        out.add(
                            PaletteItem.YouTubeWatchAction(
                                entry = entry,
                                query = q,
                                isSetupPrompt = false,
                                usageKey = uKey,
                                rankScore = 50_000 - idx * 100 + usageBonus(uKey),
                                usageCount = usageOf(uKey).coerceAtLeast(entry.watchCount),
                            )
                        )
                    }
                }
                if (q.isNotEmpty()) {
                    val ytEng = engines.firstOrNull { it.keyword.equals("yt", ignoreCase = true) }
                        ?: engines.firstOrNull { it.isDefault }
                        ?: DefaultEngines.LIST.first()
                    out.add(
                        PaletteItem.EngineAction(
                            engine = ytEng,
                            query = q,
                            targetUrl = buildSearchUrl(ytEng.urlTemplate, q),
                            isHome = false,
                            usageKey = "eng:${ytEng.id}",
                            rankScore = 500,
                            usageCount = usageOf("eng:${ytEng.id}"),
                        )
                    )
                }
                out.take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.DICTIONARY_ONLY -> {
                val q = cmd.filterQuery.trim()
                val out = mutableListOf<PaletteItem>()
                if (!isDictionaryInstalled) {
                    out.add(
                        PaletteItem.DictionaryAction(
                            entry = null,
                            query = q,
                            isSetupPrompt = true,
                            usageKey = "dict:setup",
                            rankScore = 100_000,
                        )
                    )
                } else {
                    dictionaryMatches.forEachIndexed { idx, entry ->
                        out.add(
                            PaletteItem.DictionaryAction(
                                entry = entry,
                                query = q,
                                isSetupPrompt = false,
                                usageKey = "dict:${entry.wordLower}",
                                rankScore = 50_000 - idx * 100,
                            )
                        )
                    }
                }
                if (q.isNotEmpty()) {
                    val wikiEng = engines.firstOrNull { it.keyword.equals("w", ignoreCase = true) }
                        ?: engines.firstOrNull { it.isDefault }
                        ?: DefaultEngines.LIST.first()
                    out.add(
                        PaletteItem.EngineAction(
                            engine = wikiEng,
                            query = q,
                            targetUrl = buildSearchUrl(wikiEng.urlTemplate, q),
                            isHome = false,
                            usageKey = "eng:${wikiEng.id}",
                            rankScore = 500,
                            usageCount = usageOf("eng:${wikiEng.id}"),
                        )
                    )
                }
                out.take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.CLIPBOARD_ONLY -> buildClipboardAndTextSuggestions(cmd.filterQuery, clipboardText, whatsAppCountryCode)

            PromptIntentMode.SYSTEM_SETTINGS_ONLY -> {
                val q = cmd.filterQuery.trim()
                systemSettings.mapNotNull { sc ->
                    val uKey = "sys:${sc.id}"
                    val uCount = usageOf(uKey)
                    val s = maxOf(scoreSystemShortcut(q, sc), customAliasScore(uKey, q))
                    if (s > 0) {
                        val curatedBonus = if (sc.isDiscovered) 0 else 120
                        PaletteItem.SystemSettingAction(
                            shortcut = sc,
                            usageKey = uKey,
                            rankScore = s * 10 + curatedBonus + usageBonus(uKey),
                            usageCount = uCount,
                        )
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.SystemSettingAction> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem.SystemSettingAction> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.DIRECT_NUMBER_ONLY -> {
                val q = cmd.filterQuery.trim()
                val effectiveInput = q.ifEmpty { clipboardText.trim() }
                val parsed = parseDirectPhoneInput(effectiveInput)
                if (parsed != null) {
                    val (rawPhone, msg) = parsed
                    val normDigits = normalizeWhatsAppPhone(rawPhone, whatsAppCountryCode)
                    val preferBiz = cmd.directNumberMode == DirectNumberPrimaryMode.WHATSAPP_BUSINESS ||
                        (cmd.directNumberMode == DirectNumberPrimaryMode.WHATSAPP_PERSONAL && q.isEmpty() && whatsAppFlavor == WhatsAppFlavor.BUSINESS)
                    val firstWa = if (preferBiz) DirectNumberPrimaryMode.WHATSAPP_BUSINESS else DirectNumberPrimaryMode.WHATSAPP_PERSONAL
                    val secondWa = if (preferBiz) DirectNumberPrimaryMode.WHATSAPP_PERSONAL else DirectNumberPrimaryMode.WHATSAPP_BUSINESS
                    listOf(
                        PaletteItem.DirectNumberAction(
                            rawPhone = rawPhone,
                            normalizedWhatsAppDigits = normDigits,
                            messageText = msg,
                            primaryMode = firstWa,
                            rankScore = 99_000,
                        ),
                        PaletteItem.DirectNumberAction(
                            rawPhone = rawPhone,
                            normalizedWhatsAppDigits = normDigits,
                            messageText = msg,
                            primaryMode = secondWa,
                            rankScore = 98_000,
                        ),
                        PaletteItem.DirectNumberAction(
                            rawPhone = rawPhone,
                            normalizedWhatsAppDigits = normDigits,
                            messageText = msg,
                            primaryMode = DirectNumberPrimaryMode.CALL,
                            rankScore = 97_000,
                        ),
                        PaletteItem.DirectNumberAction(
                            rawPhone = rawPhone,
                            normalizedWhatsAppDigits = normDigits,
                            messageText = msg,
                            primaryMode = DirectNumberPrimaryMode.SMS,
                            rankScore = 96_000,
                        ),
                    )
                } else {
                    listOf(
                        PaletteItem.DirectNumberAction(
                            rawPhone = "9841234567",
                            normalizedWhatsAppDigits = "9779841234567",
                            messageText = "",
                            primaryMode = cmd.directNumberMode,
                            rankScore = 90_000,
                        )
                    )
                }
            }

            PromptIntentMode.TIMER_ALARM_ONLY -> {
                val q = cmd.filterQuery.trim()
                val out = mutableListOf<PaletteItem>()
                if (cmd.isAlarmCommand) {
                    val parsedAlarm = parseAlarmTime(q)
                    if (parsedAlarm != null) {
                        val (h, m, lbl) = parsedAlarm
                        val timeText = formatAlarmTime(h, m)
                        val title = if (lbl.isNotBlank()) "Set Alarm: $timeText \u00B7 \"$lbl\"" else "Set Alarm: $timeText"
                        out.add(
                            PaletteItem.TimerAlarmAction(
                                isAlarm = true,
                                hour24 = h,
                                minute = m,
                                label = lbl,
                                title = title,
                                subtitle = "sets system alarm immediately (skip UI)",
                                rankScore = 99_000,
                            )
                        )
                    }
                    val presets = listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0, 22 to 0)
                    presets.forEachIndexed { idx, (ph, pm) ->
                        if (parsedAlarm == null || parsedAlarm.first != ph || parsedAlarm.second != pm) {
                            val timeText = formatAlarmTime(ph, pm)
                            out.add(
                                PaletteItem.TimerAlarmAction(
                                    isAlarm = true,
                                    hour24 = ph,
                                    minute = pm,
                                    label = "",
                                    title = "Preset Alarm: $timeText",
                                    subtitle = "tap or press RET to set alarm",
                                    rankScore = 90_000 - idx * 100,
                                )
                            )
                        }
                    }
                } else {
                    val parsedTimer = parseDurationTimer(q)
                    if (parsedTimer != null) {
                        val (secs, lbl) = parsedTimer
                        val durText = formatDurationSummary(secs)
                        val title = if (lbl.isNotBlank()) "Start Timer: $durText \u00B7 \"$lbl\"" else "Start Timer: $durText"
                        out.add(
                            PaletteItem.TimerAlarmAction(
                                isAlarm = false,
                                totalSeconds = secs,
                                label = lbl,
                                title = title,
                                subtitle = "starts countdown timer immediately in background",
                                rankScore = 99_000,
                            )
                        )
                    }
                    val presetMins = listOf(5 to "5m Quick", 10 to "10m", 15 to "15m", 25 to "25m Pomodoro", 45 to "45m", 60 to "1h")
                    presetMins.forEachIndexed { idx, (mins, tag) ->
                        val pSecs = mins * 60
                        if (parsedTimer == null || parsedTimer.first != pSecs) {
                            out.add(
                                PaletteItem.TimerAlarmAction(
                                    isAlarm = false,
                                    totalSeconds = pSecs,
                                    label = tag,
                                    title = "Preset Timer: $tag",
                                    subtitle = "tap or press RET to start countdown",
                                    rankScore = 90_000 - idx * 100,
                                )
                            )
                        }
                    }
                }
                out.take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.CALENDAR_ONLY -> {
                val q = cmd.filterQuery.trim()
                if (q.isEmpty()) {
                    val sample = CalendarEventParser.parse("New event")!!
                    listOf(
                        PaletteItem.CalendarEventAction(
                            event = sample.copy(
                                title = "New Calendar Event",
                                formattedWhen = "type e.g. \"book club tomorrow at 9 am @ cafe\"",
                            ),
                            isHintPlaceholder = true,
                            usageKey = "cal:new",
                            rankScore = 99_000,
                        )
                    )
                } else {
                    val parsed = CalendarEventParser.parse(q)
                    if (parsed != null) {
                        listOf(
                            PaletteItem.CalendarEventAction(
                                event = parsed,
                                rankScore = 99_500,
                            )
                        )
                    } else {
                        emptyList()
                    }
                }
            }

            PromptIntentMode.CONTACTS_ONLY -> {
                val q = cmd.filterQuery.trim()
                contacts.mapNotNull { c ->
                    val uKey = "contact:${c.cleanPhone}"
                    val uCount = usageOf(uKey)
                    val fScore = maxOf(FuzzyMatcher.scoreContact(q, c, preNormQ = filterQueryNorm), customAliasScore(uKey, q))
                    if (fScore > 0) {
                        PaletteItem.ContactAction(
                            contact = c,
                            preferredAction = cmd.contactAction,
                            usageKey = uKey,
                            rankScore = fScore * 10 + usageBonus(uKey),
                            usageCount = uCount,
                        )
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.ContactAction> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem.ContactAction> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.APPS_ONLY -> {
                val q = cmd.filterQuery.trim().lowercase()
                val out = mutableListOf<PaletteItem>()
                installedApps.forEach { app ->
                    val uKey = "app:${app.packageName}"
                    val uCount = usageOf(uKey)
                    val baseScore = if (q.isEmpty()) 200 else maxOf(
                        FuzzyMatcher.scorePreLowered(q, app.labelLower),
                        FuzzyMatcher.scorePreLowered(q, app.pkgLower.substringAfterLast('.')),
                    )
                    val fScore = maxOf(baseScore, customAliasScore(uKey, q))
                    if (fScore > 0) {
                        out.add(PaletteItem.AppAction(app, uKey, fScore * 10 + 15 + usageBonus(uKey), uCount))
                    }
                }
                appShortcuts.forEach { sc ->
                    val uKey = sc.usageKey
                    val uCount = usageOf(uKey)
                    val baseScore = if (q.isEmpty()) {
                        if (uCount > 0 || sc.kind != com.sujan.pipe.model.AppShortcutKind.APP_SYSTEM_INFO) 120 else 0
                    } else {
                        scoreAppShortcut(q, sc)
                    }
                    val fScore = maxOf(baseScore, customAliasScore(uKey, q))
                    if (fScore > 0) {
                        out.add(PaletteItem.AppShortcutAction(sc, uKey, fScore * 10 + usageBonus(uKey), uCount))
                    }
                }
                out.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.FILES_ONLY -> {
                val q = cmd.filterQuery.trim().lowercase()
                val isRecentMode = q.isEmpty() || q == "recent" || q.startsWith("recent ")
                val effectiveQuery = when {
                    q == "recent" -> ""
                    q.startsWith("recent ") -> q.removePrefix("recent ").trim()
                    else -> q
                }
                val effectiveNorm = if (effectiveQuery == q) filterQueryNorm else FuzzyMatcher.normalizeForSearch(effectiveQuery)
                storageFiles.mapNotNull { f ->
                    val uKey = "file:${f.absolutePath}"
                    val uCount = usageOf(uKey)
                    if (effectiveQuery.isEmpty()) {
                        // Empty `f` or `f recent`: show newest files first (skip folders unless there are no files)
                        PaletteItem.FileAction(f, uKey, if (f.isDirectory) 10 else 100 + usageBonus(uKey), uCount)
                    } else {
                        val fScore = maxOf(
                            FuzzyMatcher.scoreFileItemPreLowered(effectiveQuery, f, preNormQ = effectiveNorm),
                            customAliasScore(uKey, effectiveQuery),
                        )
                        if (fScore > 0) {
                            PaletteItem.FileAction(f, uKey, fScore * 10 + usageBonus(uKey), uCount)
                        } else null
                    }
                }.sortedWith(
                    if (isRecentMode) {
                        compareBy<PaletteItem.FileAction> { it.file.isDirectory }
                            .thenByDescending { it.file.lastModifiedMs }
                            .thenByDescending { it.usageCount }
                            .thenByDescending { it.rankScore }
                    } else {
                        compareByDescending<PaletteItem.FileAction> { it.rankScore }
                            .thenByDescending { it.usageCount }
                            .thenByDescending { it.file.lastModifiedMs }
                    }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.DIRS_ONLY -> {
                val q = cmd.filterQuery.trim().lowercase()
                storageFiles.asSequence().filter { it.isDirectory }.mapNotNull { f ->
                    val uKey = "file:${f.absolutePath}"
                    val uCount = usageOf(uKey)
                    val fScore = if (q.isEmpty()) 200 else FuzzyMatcher.scoreFileItemPreLowered(q, f, preNormQ = filterQueryNorm)
                    if (fScore > 0) {
                        PaletteItem.FileAction(f, uKey, fScore * 10 + usageBonus(uKey), uCount)
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.FileAction> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem.FileAction> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS).toList()
            }

            PromptIntentMode.FLOCCUS_ONLY -> {
                val q = cmd.filterQuery.trim()
                val qLower = q.lowercase()
                if (floccusBookmarks.isEmpty()) {
                    listOf(
                        PaletteItem.FloccusBookmarkAction(
                            bookmark = null,
                            query = q,
                            isSetupPrompt = true,
                            usageKey = "floccus:setup",
                            rankScore = 100_000,
                        )
                    )
                } else {
                    floccusBookmarks.mapNotNull { fb ->
                        val uKey = fb.usageKey
                        val uCount = usageOf(uKey)
                        val fScore = maxOf(
                            FloccusBookmarkManager.scoreFloccusBookmark(q, fb),
                            customAliasScore(uKey, qLower),
                        )
                        if (fScore > 0) {
                            PaletteItem.FloccusBookmarkAction(
                                bookmark = fb,
                                query = q,
                                isSetupPrompt = false,
                                usageKey = uKey,
                                rankScore = fScore * 10 + usageBonus(uKey),
                                usageCount = uCount,
                            )
                        } else null
                    }.sortedWith(
                        if (q.isEmpty()) compareByDescending<PaletteItem.FloccusBookmarkAction> { it.usageCount }.thenByDescending { it.rankScore }
                        else compareByDescending<PaletteItem.FloccusBookmarkAction> { it.rankScore }.thenByDescending { it.usageCount }
                    ).take(MAX_PALETTE_RESULTS)
                }
            }

            PromptIntentMode.BOOKMARKS_ONLY -> {
                val q = cmd.filterQuery.trim()
                val qLower = q.lowercase()
                val out = mutableListOf<PaletteItem>()
                bookmarks.forEach { bm ->
                    val uKey = "bm:${bm.id}"
                    val uCount = usageOf(uKey)
                    val fScore = maxOf(FuzzyMatcher.scoreBookmark(q, bm), customAliasScore(uKey, qLower))
                    if (fScore > 0) {
                        out.add(PaletteItem.BookmarkAction(bm, uKey, fScore * 10 + 25 + usageBonus(uKey), uCount))
                    }
                }
                if (includeFloccusInUnified && floccusBookmarks.isNotEmpty()) {
                    floccusBookmarks.forEach { fb ->
                        val uKey = fb.usageKey
                        val uCount = usageOf(uKey)
                        val fScore = maxOf(
                            FloccusBookmarkManager.scoreFloccusBookmark(q, fb),
                            customAliasScore(uKey, qLower),
                        )
                        if (fScore > 0) {
                            out.add(
                                PaletteItem.FloccusBookmarkAction(
                                    bookmark = fb,
                                    query = q,
                                    isSetupPrompt = false,
                                    usageKey = uKey,
                                    rankScore = fScore * 10 + usageBonus(uKey),
                                    usageCount = uCount,
                                )
                            )
                        }
                    }
                }
                out.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.HISTORY_ONLY -> {
                val q = cmd.filterQuery.trim().lowercase()
                history.mapNotNull { h ->
                    val hKey = "hist:${h.rawInput.lowercase()}"
                    val uCount = usageOf(hKey).coerceAtLeast(1)
                    val fScore = if (q.isEmpty()) 200 else maxOf(
                        FuzzyMatcher.scorePreLowered(q, h.rawInput.lowercase()),
                        FuzzyMatcher.scorePreLowered(q, h.engineName.lowercase()),
                    )
                    if (fScore > 0) {
                        PaletteItem.HistoryAction(h, hKey, fScore * 10 + usageBonus(hKey), uCount)
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.HistoryAction> { it.entry.timestampEpochMs }
                    else compareByDescending<PaletteItem.HistoryAction> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.PIPES_LIST -> {
                val q = cmd.filterQuery.trim().lowercase()
                engines.mapNotNull { eng ->
                    val uKey = "eng:${eng.id}"
                    val uCount = usageOf(uKey)
                    val fScore = if (q.isEmpty()) {
                        if (eng.isDefault) 300 else 200
                    } else {
                        val kwScore = if (eng.keyword.equals(q, ignoreCase = true)) 2200 else FuzzyMatcher.scorePreLowered(q, eng.keyword.lowercase())
                        val nameScore = FuzzyMatcher.scorePreLowered(q, eng.name.lowercase())
                        maxOf(kwScore, nameScore)
                    }
                    if (fScore > 0) {
                        PaletteItem.EngineAction(
                            engine = eng,
                            query = "",
                            targetUrl = eng.homeUrl,
                            isHome = true,
                            usageKey = uKey,
                            rankScore = fScore * 10 + usageBonus(uKey),
                            usageCount = uCount,
                        )
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.EngineAction> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem.EngineAction> { it.rankScore }.thenByDescending { it.usageCount }
                ).take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.SCOPED_FOLDER -> {
                val folderBm = cmd.scopedFolderBookmark
                val q = cmd.filterQuery.trim().lowercase()
                val out = mutableListOf<PaletteItem>()
                if (folderBm != null && q.isEmpty()) {
                    val uKey = "bm:${folderBm.id}"
                    out.add(PaletteItem.BookmarkAction(folderBm, uKey, 50_000, usageOf(uKey)))
                }
                val fileMatches = scopedFolderFiles.mapNotNull { f ->
                    val uKey = "file:${f.absolutePath}"
                    val uCount = usageOf(uKey)
                    val fScore = if (q.isEmpty()) {
                        if (f.isDirectory) 220 else 100
                    } else {
                        FuzzyMatcher.scoreFileItemPreLowered(q, f, preNormQ = filterQueryNorm)
                    }
                    if (fScore > 0) {
                        PaletteItem.FileAction(f, uKey, fScore * 10 + usageBonus(uKey), uCount)
                    } else null
                }.sortedWith(
                    if (q.isEmpty()) compareByDescending<PaletteItem.FileAction> { it.usageCount }.thenByDescending { it.rankScore }
                    else compareByDescending<PaletteItem.FileAction> { it.rankScore }.thenByDescending { it.usageCount }
                )

                out.addAll(fileMatches.take(MAX_PALETTE_RESULTS - out.size))
                out.take(MAX_PALETTE_RESULTS)
            }

            PromptIntentMode.ENGINE_ONLY -> {
                val eng = cmd.matchedEngine ?: engines.firstOrNull { it.isDefault } ?: DefaultEngines.LIST.first()
                val q = cmd.filterQuery.trim()
                val uKey = "eng:${eng.id}"
                val uCount = usageOf(uKey)
                val targetUrl = if (q.isEmpty()) eng.homeUrl else buildSearchUrl(eng.urlTemplate, q)
                val primary = PaletteItem.EngineAction(
                    engine = eng,
                    query = q,
                    targetUrl = targetUrl,
                    isHome = q.isEmpty(),
                    usageKey = uKey,
                    rankScore = 100_000,
                    usageCount = uCount,
                )
                val isYtPipe = eng.keyword.lowercase() in setOf("yt", "ytt", "ytw", "ytm")
                val relatedWatched = if (isYtPipe && youtubeHistoryMatches.isNotEmpty()) {
                    youtubeHistoryMatches.take(3).mapIndexed { idx, entry ->
                        val uKey = "ytw:${entry.id}"
                        PaletteItem.YouTubeWatchAction(
                            entry = entry,
                            query = q,
                            isSetupPrompt = false,
                            usageKey = uKey,
                            rankScore = 40_000 - idx * 100 + usageBonus(uKey),
                            usageCount = usageOf(uKey).coerceAtLeast(entry.watchCount),
                        )
                    }
                } else emptyList()
                val relatedHistory = history
                    .filter { it.engineKeyword.equals(eng.keyword, ignoreCase = true) }
                    .mapNotNull { h ->
                        val hKey = "hist:${h.rawInput.lowercase()}"
                        val hScore = if (q.isEmpty()) 200 else FuzzyMatcher.score(q, h.queryText)
                        if (hScore > 0) {
                            PaletteItem.HistoryAction(h, hKey, hScore * 10 + usageBonus(hKey), usageOf(hKey))
                        } else null
                    }
                    .sortedByDescending { it.rankScore }
                    .take((MAX_PALETTE_RESULTS - 1 - relatedWatched.size).coerceAtLeast(0))
                listOf(primary) + relatedWatched + relatedHistory
            }

            PromptIntentMode.ALL -> {
                val q = cmd.filterQuery.trim()
                val pool = mutableListOf<PaletteItem>()
                val bookmarkedPaths = bookmarks
                    .filter { it.kind != BookmarkKind.LINK }
                    .map { it.target.trimEnd('/').lowercase() }
                    .toSet()

                if (q.isEmpty()) {
                    bookmarks.forEachIndexed { idx, bm ->
                        val uKey = "bm:${bm.id}"
                        val uCount = usageOf(uKey)
                        pool.add(PaletteItem.BookmarkAction(bm, uKey, 90 - idx + uCount * 180, uCount))
                    }
                    if (includeFloccusInUnified) {
                        floccusBookmarks.forEach { fb ->
                            val uKey = fb.usageKey
                            val uCount = usageOf(uKey)
                            if (uCount > 0) {
                                pool.add(
                                    PaletteItem.FloccusBookmarkAction(
                                        bookmark = fb,
                                        usageKey = uKey,
                                        rankScore = 78 + uCount * 180,
                                        usageCount = uCount,
                                    )
                                )
                            }
                        }
                    }
                    engines.forEachIndexed { idx, eng ->
                        val uKey = "eng:${eng.id}"
                        val uCount = usageOf(uKey)
                        pool.add(
                            PaletteItem.EngineAction(
                                engine = eng,
                                query = "",
                                targetUrl = eng.homeUrl,
                                isHome = true,
                                usageKey = uKey,
                                rankScore = (if (eng.isDefault) 95 else 80 - idx) + uCount * 180,
                                usageCount = uCount,
                            )
                        )
                    }
                    contacts.forEach { c ->
                        val uKey = "contact:${c.cleanPhone}"
                        val uCount = usageOf(uKey)
                        if (uCount > 0) {
                            pool.add(PaletteItem.ContactAction(c, ContactQuickAction.CALL, uKey, 70 + uCount * 180, uCount))
                        }
                    }
                    installedApps.forEach { app ->
                        val uKey = "app:${app.packageName}"
                        val uCount = usageOf(uKey)
                        if (uCount > 0) {
                            pool.add(PaletteItem.AppAction(app, uKey, 72 + uCount * 180, uCount))
                        }
                    }
                    storageFiles.forEach { f ->
                        if (f.pathLower.trimEnd('/') !in bookmarkedPaths) {
                            val uKey = "file:${f.absolutePath}"
                            val uCount = usageOf(uKey)
                            if (uCount > 0) {
                                pool.add(PaletteItem.FileAction(f, uKey, 75 + uCount * 180, uCount))
                            }
                        }
                    }
                    history.take(10).forEachIndexed { idx, h ->
                        val hKey = "hist:${h.rawInput.lowercase()}"
                        val uCount = usageOf(hKey).coerceAtLeast(1)
                        pool.add(PaletteItem.HistoryAction(h, hKey, 60 - idx + uCount * 180, uCount))
                    }

                    pool.sortedWith(
                        compareByDescending<PaletteItem> { it.usageCount }
                            .thenByDescending { it.rankScore }
                    ).take(MAX_PALETTE_RESULTS)
                } else {
                    val qLower = q.lowercase()

                    // Feature #3a: Direct URL & IP Auto-Open at #1 when input is a domain, URL, or IP
                    val directUrl = detectDirectUrl(q)
                    if (directUrl != null) {
                        pool.add(
                            PaletteItem.DirectUrlAction(
                                targetUrl = directUrl,
                                displayHost = q,
                                usageKey = "url:$directUrl",
                                rankScore = 95_000,
                                usageCount = usageOf("url:$directUrl"),
                            )
                        )
                    }

                    // Feature #3b: Direct Unsaved Phone Number -> WhatsApp & WhatsApp Business & Dial
                    val directPhone = if (directUrl == null) parseDirectPhoneInput(q) else null
                    if (directPhone != null) {
                        val (rawPhone, msg) = directPhone
                        val normDigits = normalizeWhatsAppPhone(rawPhone, whatsAppCountryCode)
                        val preferBiz = whatsAppFlavor == WhatsAppFlavor.BUSINESS
                        val primaryWa = if (preferBiz) DirectNumberPrimaryMode.WHATSAPP_BUSINESS else DirectNumberPrimaryMode.WHATSAPP_PERSONAL
                        val secondaryWa = if (preferBiz) DirectNumberPrimaryMode.WHATSAPP_PERSONAL else DirectNumberPrimaryMode.WHATSAPP_BUSINESS
                        pool.add(
                            PaletteItem.DirectNumberAction(
                                rawPhone = rawPhone,
                                normalizedWhatsAppDigits = normDigits,
                                messageText = msg,
                                primaryMode = primaryWa,
                                rankScore = 98_500,
                            )
                        )
                        pool.add(
                            PaletteItem.DirectNumberAction(
                                rawPhone = rawPhone,
                                normalizedWhatsAppDigits = normDigits,
                                messageText = msg,
                                primaryMode = secondaryWa,
                                rankScore = 98_000,
                            )
                        )
                        pool.add(
                            PaletteItem.DirectNumberAction(
                                rawPhone = rawPhone,
                                normalizedWhatsAppDigits = normDigits,
                                messageText = msg,
                                primaryMode = DirectNumberPrimaryMode.CALL,
                                rankScore = 97_500,
                            )
                        )
                    }

                    // Feature #3c: Smart natural-language calendar event auto-detection in ALL mode
                    if (directUrl == null && directPhone == null) {
                        val parsedEvent = CalendarEventParser.detectNaturalEventInAllMode(q)
                        if (parsedEvent != null) {
                            pool.add(
                                PaletteItem.CalendarEventAction(
                                    event = parsedEvent,
                                    rankScore = 97_200,
                                )
                            )
                        }
                    }

                    // Feature #1: Surface matching Android System Settings & Pipe Settings shortcuts (or custom alias match)
                    systemSettings.forEach { sc ->
                        val uKey = "sys:${sc.id}"
                        val aliasScore = customAliasScore(uKey, qLower)
                        val s = maxOf(scoreSystemShortcut(qLower, sc), aliasScore)
                        val threshold = if (sc.isDiscovered) 820 else 700
                        if (s >= threshold || aliasScore > 0) {
                            val curatedBonus = if (sc.isDiscovered) 0 else 20
                            pool.add(
                                PaletteItem.SystemSettingAction(
                                    shortcut = sc,
                                    usageKey = uKey,
                                    rankScore = s * 10 + curatedBonus + usageBonus(uKey),
                                    usageCount = usageOf(uKey),
                                )
                            )
                        }
                    }

                    bookmarks.forEach { bm ->
                        val uKey = "bm:${bm.id}"
                        val s = maxOf(FuzzyMatcher.scoreBookmark(q, bm), customAliasScore(uKey, qLower))
                        if (s > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(PaletteItem.BookmarkAction(bm, uKey, s * 10 + 40 + tieBonus, usageOf(uKey)))
                        }
                    }
                    floccusBookmarks.forEach { fb ->
                        val uKey = fb.usageKey
                        val aliasScore = customAliasScore(uKey, qLower)
                        val s = if (includeFloccusInUnified) {
                            maxOf(FloccusBookmarkManager.scoreFloccusBookmark(q, fb), aliasScore)
                        } else {
                            aliasScore
                        }
                        if (s > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(
                                PaletteItem.FloccusBookmarkAction(
                                    bookmark = fb,
                                    query = q,
                                    isSetupPrompt = false,
                                    usageKey = uKey,
                                    rankScore = s * 10 + 32 + tieBonus,
                                    usageCount = usageOf(uKey),
                                )
                            )
                        }
                    }
                    engines.forEach { eng ->
                        val uKey = "eng:${eng.id}"
                        val isExactKw = eng.keyword.equals(qLower, ignoreCase = true) || aliasByTargetKey[uKey] == qLower
                        val s = if (isExactKw) 2150 else maxOf(
                            FuzzyMatcher.scorePreLowered(qLower, eng.keyword.lowercase()),
                            FuzzyMatcher.scorePreLowered(qLower, eng.name.lowercase()),
                            customAliasScore(uKey, qLower),
                        )
                        if (s > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(
                                PaletteItem.EngineAction(
                                    engine = eng,
                                    query = if (isExactKw) "" else q,
                                    targetUrl = if (isExactKw) eng.homeUrl else buildSearchUrl(eng.urlTemplate, q),
                                    isHome = isExactKw,
                                    usageKey = uKey,
                                    rankScore = s * 10 + tieBonus,
                                    usageCount = usageOf(uKey),
                                )
                            )
                        }
                    }
                    contacts.forEach { c ->
                        val uKey = "contact:${c.cleanPhone}"
                        val s = maxOf(FuzzyMatcher.scoreContact(qLower, c, preNormQ = filterQueryNorm), customAliasScore(uKey, qLower))
                        if (s > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(PaletteItem.ContactAction(c, ContactQuickAction.CALL, uKey, s * 10 + 30 + tieBonus, usageOf(uKey)))
                        }
                    }
                    installedApps.forEach { app ->
                        val uKey = "app:${app.packageName}"
                        val s = maxOf(
                            FuzzyMatcher.scorePreLowered(qLower, app.labelLower),
                            FuzzyMatcher.scorePreLowered(qLower, app.pkgLower.substringAfterLast('.')),
                            customAliasScore(uKey, qLower),
                        )
                        if (s > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(PaletteItem.AppAction(app, uKey, s * 10 + 25 + tieBonus, usageOf(uKey)))
                        }
                    }
                    appShortcuts.forEach { sc ->
                        val uKey = sc.usageKey
                        val aliasScore = customAliasScore(uKey, qLower)
                        val s = maxOf(scoreAppShortcut(qLower, sc), aliasScore)
                        if (s >= 650 || aliasScore > 0) {
                            val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                            pool.add(PaletteItem.AppShortcutAction(sc, uKey, s * 10 + 18 + tieBonus, usageOf(uKey)))
                        }
                    }
                    storageFiles.forEach { f ->
                        if (f.pathLower.trimEnd('/') !in bookmarkedPaths) {
                            val uKey = "file:${f.absolutePath}"
                            val s = maxOf(FuzzyMatcher.scoreFileItemPreLowered(qLower, f, preNormQ = filterQueryNorm), customAliasScore(uKey, qLower))
                            if (s > 0) {
                                val tieBonus = if (s >= 500) usageBonus(uKey) else 0
                                pool.add(PaletteItem.FileAction(f, uKey, s * 10 + tieBonus, usageOf(uKey)))
                            }
                        }
                    }

                    val defEng = engines.firstOrNull { it.isDefault } ?: DefaultEngines.LIST.first()
                    if (pool.none { it is PaletteItem.EngineAction && it.engine.id == defEng.id }) {
                        val uKey = "eng:${defEng.id}"
                        pool.add(
                            PaletteItem.EngineAction(
                                engine = defEng,
                                query = q,
                                targetUrl = buildSearchUrl(defEng.urlTemplate, q),
                                isHome = false,
                                usageKey = uKey,
                                rankScore = 100,
                                usageCount = usageOf(uKey),
                            )
                        )
                    }

                    pool.sortedWith(
                        compareByDescending<PaletteItem> { it.rankScore }
                            .thenByDescending { it.usageCount }
                    ).take(MAX_PALETTE_RESULTS)
                }
            }
        }
    }


    fun resolve(
        rawInput: String,
        engines: List<SearchEngine> = DefaultEngines.LIST,
        prefixes: PrefixConfig = PrefixConfig(),
    ): RouteResolution {
        val activeEngines = engines.ifEmpty { DefaultEngines.LIST }
        val defaultEngine = activeEngines.firstOrNull { it.isDefault } ?: activeEngines.first()

        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return RouteResolution(defaultEngine, false, null, "", defaultEngine.homeUrl, true)
        }

        // Direct URL detection in resolve()
        val directUrl = detectDirectUrl(trimmed)
        if (directUrl != null) {
            return RouteResolution(
                engine = defaultEngine,
                matchedByKeyword = true,
                extractedKeyword = "url",
                query = trimmed,
                targetUrl = directUrl,
                isHomeLaunch = false,
            )
        }

        val tokens = trimmed.split(WHITESPACE_REGEX, limit = 2)
        val firstWord = tokens[0]
        val remainder = if (tokens.size > 1) tokens[1].trim().replace(WHITESPACE_REGEX, " ") else ""
        val sPre = prefixes.pipesClean

        if ((firstWord.equals(sPre, ignoreCase = true) || firstWord.equals("s", ignoreCase = true) || firstWord.equals("pipe", ignoreCase = true)) && remainder.isNotEmpty()) {
            val subTokens = remainder.split(WHITESPACE_REGEX, limit = 2)
            val subKw = subTokens[0]
            val subQuery = if (subTokens.size > 1) subTokens[1].trim().replace(WHITESPACE_REGEX, " ") else ""
            val subEng = activeEngines.firstOrNull { it.keyword.equals(subKw, ignoreCase = true) }
            if (subEng != null) {
                return if (subQuery.isEmpty()) {
                    RouteResolution(subEng, true, subEng.keyword.lowercase(), "", subEng.homeUrl, true)
                } else {
                    RouteResolution(
                        engine = subEng,
                        matchedByKeyword = true,
                        extractedKeyword = subEng.keyword.lowercase(),
                        query = subQuery,
                        targetUrl = buildSearchUrl(subEng.urlTemplate, subQuery),
                        isHomeLaunch = false,
                    )
                }
            }
        }

        val matchedEngine = activeEngines.firstOrNull { it.keyword.equals(firstWord, ignoreCase = true) }

        return if (matchedEngine != null) {
            if (remainder.isEmpty()) {
                RouteResolution(matchedEngine, true, matchedEngine.keyword.lowercase(), "", matchedEngine.homeUrl, true)
            } else {
                RouteResolution(
                    engine = matchedEngine,
                    matchedByKeyword = true,
                    extractedKeyword = matchedEngine.keyword.lowercase(),
                    query = remainder,
                    targetUrl = buildSearchUrl(matchedEngine.urlTemplate, remainder),
                    isHomeLaunch = false,
                )
            }
        } else {
            val normalizedFullQuery = trimmed.replace(WHITESPACE_REGEX, " ")
            RouteResolution(
                engine = defaultEngine,
                matchedByKeyword = false,
                extractedKeyword = null,
                query = normalizedFullQuery,
                targetUrl = buildSearchUrl(defaultEngine.urlTemplate, normalizedFullQuery),
                isHomeLaunch = false,
            )
        }
    }


    fun suggestEngines(rawInput: String, engines: List<SearchEngine>): List<SearchEngine> {
        val trimmedStart = rawInput.trimStart()
        if (trimmedStart.isEmpty()) return engines
        val firstToken = trimmedStart.takeWhile { !it.isWhitespace() }.lowercase()
        val hasSpaceAfterFirst = trimmedStart.length > firstToken.length
        if (hasSpaceAfterFirst) {
            val exact = engines.filter { it.keyword.equals(firstToken, ignoreCase = true) }
            if (exact.isNotEmpty()) return exact
        }
        val matches = engines.filter {
            it.keyword.lowercase().startsWith(firstToken) || it.name.lowercase().startsWith(firstToken)
        }
        return matches.ifEmpty { engines }
    }

    fun validateEngine(
        name: String,
        keyword: String,
        urlTemplate: String,
        existingEngines: List<SearchEngine>,
        editingEngineId: String? = null,
    ): EngineValidationErrors {
        val cleanName = name.trim()
        val cleanKeyword = keyword.trim()
        val cleanUrl = urlTemplate.trim()

        val nameErr = if (cleanName.isEmpty()) "! name is required" else null
        val keywordErr = when {
            cleanKeyword.isEmpty() -> "! keyword is required"
            cleanKeyword.any { it.isWhitespace() } -> "! keyword cannot contain spaces"
            else -> {
                val dup = existingEngines.firstOrNull {
                    it.id != editingEngineId && it.keyword.equals(cleanKeyword, ignoreCase = true)
                }
                if (dup != null) "! duplicate keyword (used by ${dup.name.lowercase()})" else null
            }
        }
        val urlErr = when {
            cleanUrl.isEmpty() -> "! url template is required"
            !cleanUrl.contains("{query}") -> "! url template must contain {query}"
            !UrlAndClipboardTools.isValidHttpUrlTemplate(cleanUrl) -> "! invalid url (use https://... with {query})"
            else -> null
        }
        return EngineValidationErrors(nameErr, keywordErr, urlErr)
    }

}
