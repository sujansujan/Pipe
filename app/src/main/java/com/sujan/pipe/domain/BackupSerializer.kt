package com.sujan.pipe.domain

import com.sujan.pipe.model.BackupAppSettings
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.EngineColorRole
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.FullBackupBundle
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.UniversalAlias
import com.sujan.pipe.model.YouTubeWatchEntry
import org.json.JSONArray
import org.json.JSONObject

object BackupSerializer {
    /**
     * Full v3 JSON Backup Exporter (bundles `engines`, `bookmarks`, `prefixes`, `excludedFolders`,
     * `usageCounts`, `universalAliases`, `whatsAppCountryCode`, `searchHistory`, `youtubeHistory`,
     * `floccusBookmarks`, and `appSettings`).
     */
    fun exportFullBackupToJson(bundle: FullBackupBundle): String {
        val root = JSONObject()
        root.put("version", bundle.version)

        val enginesArr = JSONArray()
        bundle.engines.forEach { e ->
            enginesArr.put(engineToJsonObject(e))
        }
        root.put("engines", enginesArr)

        val bookmarksArr = JSONArray()
        bundle.bookmarks.forEach { bm ->
            bookmarksArr.put(
                JSONObject().apply {
                    put("id", bm.id)
                    put("alias", bm.alias)
                    put("title", bm.title)
                    put("target", bm.target)
                    put("kind", bm.kind.name)
                    put("tags", bm.tags)
                }
            )
        }
        root.put("bookmarks", bookmarksArr)

        val p = bundle.prefixes ?: PrefixConfig()
        root.put(
            "prefixes",
            JSONObject().apply {
                put("files", p.filesClean)
                put("pipes", p.pipesClean)
                put("bookmarks", p.bookmarksClean)
                put("apps", p.appsClean)
                put("history", p.historyClean)
                put("contacts", p.contactsClean)
                put("dictionary", p.dictionaryClean)
                put("clipboard", p.clipboardClean)
                put("systemSettings", p.systemSettingsClean)
                put("youtubeHistory", p.youtubeHistoryClean)
                put("floccus", p.floccusClean)
            }
        )

        val excludedArr = JSONArray()
        bundle.excludedFolders.forEach { excludedArr.put(it) }
        root.put("excludedFolders", excludedArr)

        val usageObj = JSONObject()
        bundle.usageCounts.forEach { (k, v) -> usageObj.put(k, v) }
        root.put("usageCounts", usageObj)

        val aliasesArr = JSONArray()
        bundle.universalAliases.forEach { ua ->
            aliasesArr.put(
                JSONObject().apply {
                    put("targetKey", ua.targetKey)
                    put("alias", ua.aliasLower)
                    put("label", ua.label)
                    put("category", ua.category)
                    put("subtitle", ua.subtitle)
                }
            )
        }
        root.put("universalAliases", aliasesArr)

        bundle.whatsAppCountryCode?.let { root.put("whatsAppCountryCode", it) }

        val historyArr = JSONArray()
        bundle.searchHistory.forEach { h ->
            historyArr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("rawInput", h.rawInput)
                    put("engineName", h.engineName)
                    put("engineKeyword", h.engineKeyword)
                    put("queryText", h.queryText)
                    put("resolvedUrl", h.resolvedUrl)
                    put("timestampEpochMs", h.timestampEpochMs)
                }
            )
        }
        root.put("searchHistory", historyArr)

        val ytArr = JSONArray()
        bundle.youtubeHistory.forEach { y ->
            ytArr.put(
                JSONObject().apply {
                    put("id", y.id)
                    put("videoId", y.videoId)
                    put("title", y.title)
                    put("channel", y.channel)
                    put("url", y.url)
                    put("watchedAtMs", y.watchedAtMs)
                    put("durationMs", y.durationMs)
                    put("positionMs", y.positionMs)
                    put("watchCount", y.watchCount)
                    put("sourceApp", y.sourceApp)
                }
            )
        }
        root.put("youtubeHistory", ytArr)

        val floccusArr = JSONArray()
        bundle.floccusBookmarks.forEach { fb ->
            floccusArr.put(
                JSONObject().apply {
                    put("id", fb.id)
                    put("title", fb.title)
                    put("url", fb.url)
                    put("folderPath", fb.folderPath)
                }
            )
        }
        root.put("floccusBookmarks", floccusArr)

        bundle.appSettings?.let { s ->
            val sObj = JSONObject()
            s.themeMode?.let { sObj.put("themeMode", it) }
            s.paletteChoice?.let { sObj.put("paletteChoice", it) }
            s.historyEnabled?.let { sObj.put("historyEnabled", it) }
            s.whatsAppFlavor?.let { sObj.put("whatsAppFlavor", it) }
            s.preferredBrowserPackage?.let { sObj.put("preferredBrowserPackage", it) }
            s.externalTextMode?.let { sObj.put("externalTextMode", it) }
            s.hourlyAutoIndexEnabled?.let { sObj.put("hourlyAutoIndexEnabled", it) }
            s.autoLaunchExactAlias?.let { sObj.put("autoLaunchExactAlias", it) }
            s.overlayOpacity?.let { sObj.put("overlayOpacity", it.toDouble()) }
            s.overlayDimAmount?.let { sObj.put("overlayDimAmount", it.toDouble()) }
            s.overlayBlurRadiusDp?.let { sObj.put("overlayBlurRadiusDp", it) }
            s.overlayCornerRadiusDp?.let { sObj.put("overlayCornerRadiusDp", it) }
            s.overlayBottomAnchored?.let { sObj.put("overlayBottomAnchored", it) }
            s.overlayForceDark?.let { sObj.put("overlayForceDark", it) }
            s.overlayShowIdleSuggestions?.let { sObj.put("overlayShowIdleSuggestions", it) }
            s.searchBoxPrefix?.let { sObj.put("searchBoxPrefix", it) }
            s.searchBoxPlaceholder?.let { sObj.put("searchBoxPlaceholder", it) }
            s.showSearchBoxScopeBadge?.let { sObj.put("showSearchBoxScopeBadge", it) }
            s.showSearchBoxMenuBtn?.let { sObj.put("showSearchBoxMenuBtn", it) }
            s.youtubeHistoryEnabled?.let { sObj.put("youtubeHistoryEnabled", it) }
            s.youtubeSaveThumbnails?.let { sObj.put("youtubeSaveThumbnails", it) }
            s.youtubeResolveVideoId?.let { sObj.put("youtubeResolveVideoId", it) }
            s.youtubeKeepAliveEnabled?.let { sObj.put("youtubeKeepAliveEnabled", it) }
            s.youtubeMonitoredPackagesCustom?.let { sObj.put("youtubeMonitoredPackagesCustom", it) }
            val ytPkgsArr = JSONArray()
            s.youtubeMonitoredPackages.forEach { ytPkgsArr.put(it) }
            sObj.put("youtubeMonitoredPackages", ytPkgsArr)
            s.floccusSourcePath?.let { sObj.put("floccusSourcePath", it) }
            s.floccusSourceLabel?.let { sObj.put("floccusSourceLabel", it) }
            s.floccusUnifiedSearch?.let { sObj.put("floccusUnifiedSearch", it) }
            s.dictionaryInstalled?.let { sObj.put("dictionaryInstalled", it) }
            s.dictionarySourceName?.let { sObj.put("dictionarySourceName", it) }
            s.dictionarySourcePath?.let { sObj.put("dictionarySourcePath", it) }
            val extArr = JSONArray()
            s.excludedExtensions.forEach { extArr.put(it) }
            sObj.put("excludedExtensions", extArr)
            val hiddenArr = JSONArray()
            s.hiddenItemKeys.forEach { hiddenArr.put(it) }
            sObj.put("hiddenItemKeys", hiddenArr)
            s.monochromeAppIcons?.let { sObj.put("monochromeAppIcons", it) }
            root.put("appSettings", sObj)
        }

        return root.toString(2)
    }

    /**
     * Full v3 JSON Backup Importer (backward-compatible with v2 objects and v1 `[...]` pipe arrays).
     */
    fun importFullBackupFromJson(json: String): FullBackupBundle {
        val trimmed = json.trim()
        if (trimmed.startsWith("[")) {
            return FullBackupBundle(version = 1, engines = importEnginesFromJson(trimmed))
        }
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw IllegalArgumentException("! json must be a backup object { ... } or v1 array [ ... ]")
        }

        val root = try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            throw IllegalArgumentException("! invalid json syntax")
        }

        val enginesArr = root.optJSONArray("engines")
            ?: throw IllegalArgumentException("! backup json missing \"engines\" array")
        val parsedEngines = parseEnginesJsonArray(enginesArr)

        val parsedBookmarks = buildList {
            val arr = root.optJSONArray("bookmarks")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    val target = o.optString("target", "").trim()
                    if (title.isNotEmpty() && target.isNotEmpty()) {
                        add(
                            PipeBookmark(
                                id = o.optString("id", "").trim().ifEmpty { "bm_$i" },
                                alias = o.optString("alias", "").trim().lowercase(),
                                title = title,
                                target = target,
                                kind = BookmarkKind.fromString(o.optString("kind", "LINK")),
                                tags = o.optString("tags", "").trim(),
                            )
                        )
                    }
                }
            }
        }

        val prefixesObj = root.optJSONObject("prefixes")
        val parsedPrefixes = if (prefixesObj != null) {
            PrefixConfig(
                files = prefixesObj.optString("files", "f").ifBlank { "f" },
                pipes = prefixesObj.optString("pipes", "s").ifBlank { "s" },
                bookmarks = prefixesObj.optString("bookmarks", "b").ifBlank { "b" },
                apps = prefixesObj.optString("apps", "app").ifBlank { "app" },
                history = prefixesObj.optString("history", "hist").ifBlank { "hist" },
                contacts = prefixesObj.optString("contacts", "c").ifBlank { "c" },
                dictionary = prefixesObj.optString("dictionary", "def").ifBlank { "def" },
                clipboard = prefixesObj.optString("clipboard", "clip").ifBlank { "clip" },
                systemSettings = prefixesObj.optString("systemSettings", "set").ifBlank { "set" },
                youtubeHistory = prefixesObj.optString("youtubeHistory", "yth").ifBlank { "yth" },
                floccus = prefixesObj.optString("floccus", "fl").ifBlank { "fl" },
            )
        } else null

        val parsedExcluded = buildList {
            val arr = root.optJSONArray("excludedFolders")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "").trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }

        val parsedUsage = LinkedHashMap<String, Int>()
        val usageObj = root.optJSONObject("usageCounts")
        if (usageObj != null) {
            val keys = usageObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = usageObj.optInt(k, -1)
                if (k.isNotEmpty() && v >= 0) {
                    parsedUsage[k] = v
                }
            }
        }

        val parsedVersion = root.optInt("version", 2)

        val parsedAliases = buildList {
            val arr = root.optJSONArray("universalAliases")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tKey = o.optString("targetKey", "").trim()
                    val al = o.optString("alias", "").trim().lowercase()
                    if (tKey.isNotEmpty() && al.isNotEmpty()) {
                        add(
                            UniversalAlias(
                                targetKey = tKey,
                                alias = al,
                                label = o.optString("label", "").trim(),
                                category = o.optString("category", "item").trim().ifEmpty { "item" },
                                subtitle = o.optString("subtitle", "").trim(),
                            )
                        )
                    }
                }
            }
        }

        val parsedCountryCode = if (root.has("whatsAppCountryCode") && !root.isNull("whatsAppCountryCode")) {
            root.optString("whatsAppCountryCode", "").filter { it.isDigit() }
        } else null

        val parsedSearchHistory = buildList {
            val arr = root.optJSONArray("searchHistory")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val rawIn = o.optString("rawInput", "").trim()
                    if (rawIn.isNotEmpty()) {
                        add(
                            SearchHistoryEntry(
                                id = o.optLong("id", i.toLong()),
                                rawInput = rawIn,
                                engineName = o.optString("engineName", ""),
                                engineKeyword = o.optString("engineKeyword", ""),
                                queryText = o.optString("queryText", ""),
                                resolvedUrl = o.optString("resolvedUrl", ""),
                                timestampEpochMs = o.optLong("timestampEpochMs", 0L),
                            )
                        )
                    }
                }
            }
        }

        val parsedYouTubeHistory = buildList {
            val arr = root.optJSONArray("youtubeHistory")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    val vid = o.optString("videoId", "").trim()
                    val url = o.optString("url", "").trim()
                    if (title.isNotEmpty() || vid.isNotEmpty()) {
                        val channel = o.optString("channel", "").trim()
                        val id = o.optString("id", "").trim().ifEmpty {
                            if (vid.isNotEmpty()) vid else "yt_bk_$i"
                        }
                        add(
                            YouTubeWatchEntry(
                                id = id,
                                videoId = vid,
                                title = title.ifEmpty { "YouTube Video ($vid)" },
                                channel = channel,
                                url = url.ifEmpty { if (vid.isNotEmpty()) "https://www.youtube.com/watch?v=$vid" else "" },
                                watchedAtMs = o.optLong("watchedAtMs", 0L).coerceAtLeast(0L),
                                durationMs = o.optLong("durationMs", 0L).coerceAtLeast(0L),
                                positionMs = o.optLong("positionMs", 0L).coerceAtLeast(0L),
                                watchCount = o.optInt("watchCount", 1).coerceAtLeast(1),
                                sourceApp = o.optString("sourceApp", "YouTube").ifBlank { "YouTube" },
                            )
                        )
                    }
                }
            }
        }

        val parsedFloccus = buildList {
            val arr = root.optJSONArray("floccusBookmarks")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val url = o.optString("url", "").trim()
                    if (url.isNotEmpty()) {
                        val title = o.optString("title", "").trim().ifEmpty { url }
                        add(
                            FloccusBookmarkItem(
                                id = o.optString("id", "").trim().ifEmpty { "fl_bk_$i" },
                                title = title,
                                url = url,
                                folderPath = o.optString("folderPath", "").trim(),
                            )
                        )
                    }
                }
            }
        }

        val settingsObj = root.optJSONObject("appSettings")
        val parsedSettings = if (settingsObj != null) {
            fun optStr(key: String): String? =
                if (settingsObj.has(key) && !settingsObj.isNull(key)) settingsObj.optString(key) else null
            fun optBool(key: String): Boolean? =
                if (settingsObj.has(key) && !settingsObj.isNull(key)) settingsObj.optBoolean(key) else null
            fun optFloat(key: String): Float? =
                if (settingsObj.has(key) && !settingsObj.isNull(key)) settingsObj.optDouble(key).toFloat() else null
            fun optIntVal(key: String): Int? =
                if (settingsObj.has(key) && !settingsObj.isNull(key)) settingsObj.optInt(key) else null

            val monitoredPkgs = buildList {
                val arr = settingsObj.optJSONArray("youtubeMonitoredPackages")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i, "").trim()
                        if (pkg.isNotEmpty()) add(pkg)
                    }
                }
            }
            val parsedExcludedExts = buildList {
                val arr = settingsObj.optJSONArray("excludedExtensions")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val ext = arr.optString(i, "").trim().lowercase().removePrefix(".")
                        if (ext.isNotEmpty()) add(ext)
                    }
                }
            }
            val parsedHiddenKeys = buildList {
                val arr = settingsObj.optJSONArray("hiddenItemKeys")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val key = arr.optString(i, "").trim()
                        if (key.isNotEmpty()) add(key)
                    }
                }
            }

            BackupAppSettings(
                themeMode = optStr("themeMode"),
                paletteChoice = optStr("paletteChoice"),
                historyEnabled = optBool("historyEnabled"),
                whatsAppFlavor = optStr("whatsAppFlavor"),
                preferredBrowserPackage = optStr("preferredBrowserPackage"),
                externalTextMode = optStr("externalTextMode"),
                hourlyAutoIndexEnabled = optBool("hourlyAutoIndexEnabled"),
                autoLaunchExactAlias = optBool("autoLaunchExactAlias"),
                overlayOpacity = optFloat("overlayOpacity"),
                overlayDimAmount = optFloat("overlayDimAmount"),
                overlayBlurRadiusDp = optIntVal("overlayBlurRadiusDp"),
                overlayCornerRadiusDp = optIntVal("overlayCornerRadiusDp"),
                overlayBottomAnchored = optBool("overlayBottomAnchored"),
                overlayForceDark = optBool("overlayForceDark"),
                overlayShowIdleSuggestions = optBool("overlayShowIdleSuggestions"),
                searchBoxPrefix = optStr("searchBoxPrefix"),
                searchBoxPlaceholder = optStr("searchBoxPlaceholder"),
                showSearchBoxScopeBadge = optBool("showSearchBoxScopeBadge"),
                showSearchBoxMenuBtn = optBool("showSearchBoxMenuBtn"),
                youtubeHistoryEnabled = optBool("youtubeHistoryEnabled"),
                youtubeSaveThumbnails = optBool("youtubeSaveThumbnails"),
                youtubeResolveVideoId = optBool("youtubeResolveVideoId"),
                youtubeKeepAliveEnabled = optBool("youtubeKeepAliveEnabled"),
                youtubeMonitoredPackagesCustom = optBool("youtubeMonitoredPackagesCustom"),
                youtubeMonitoredPackages = monitoredPkgs,
                floccusSourcePath = optStr("floccusSourcePath"),
                floccusSourceLabel = optStr("floccusSourceLabel"),
                floccusUnifiedSearch = optBool("floccusUnifiedSearch"),
                dictionaryInstalled = optBool("dictionaryInstalled"),
                dictionarySourceName = optStr("dictionarySourceName"),
                dictionarySourcePath = optStr("dictionarySourcePath"),
                excludedExtensions = parsedExcludedExts,
                hiddenItemKeys = parsedHiddenKeys,
                monochromeAppIcons = optBool("monochromeAppIcons"),
            )
        } else null

        return FullBackupBundle(
            version = parsedVersion,
            engines = parsedEngines,
            bookmarks = parsedBookmarks,
            prefixes = parsedPrefixes,
            excludedFolders = parsedExcluded,
            usageCounts = parsedUsage,
            universalAliases = parsedAliases,
            whatsAppCountryCode = parsedCountryCode,
            searchHistory = parsedSearchHistory,
            youtubeHistory = parsedYouTubeHistory,
            floccusBookmarks = parsedFloccus,
            appSettings = parsedSettings,
        )
    }

    fun exportEnginesToJson(engines: List<SearchEngine>): String {
        val arr = JSONArray()
        engines.forEach { arr.put(engineToJsonObject(it)) }
        return arr.toString(2)
    }

    fun importEnginesFromJson(json: String): List<SearchEngine> {
        val trimmed = json.trim()
        if (trimmed.startsWith("{")) {
            return importFullBackupFromJson(trimmed).engines
        }
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw IllegalArgumentException("! json must be a top-level array [ ... ] or v2 backup object { ... }")
        }
        val arr = try {
            JSONArray(trimmed)
        } catch (_: Exception) {
            throw IllegalArgumentException("! invalid json array syntax")
        }
        return parseEnginesJsonArray(arr)
    }

    private fun engineToJsonObject(e: SearchEngine): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("name", e.name)
        put("keyword", e.keyword.lowercase())
        put("urlTemplate", e.urlTemplate)
        put("glyph", e.glyph)
        put("colorRole", e.colorRole.name)
        put("isDefault", e.isDefault)
    }

    private fun parseEnginesJsonArray(arr: JSONArray): List<SearchEngine> {
        if (arr.length() == 0) throw IllegalArgumentException("! no engine objects found in json")
        val parsed = mutableListOf<SearchEngine>()
        for (idx in 0 until arr.length()) {
            val obj = arr.optJSONObject(idx)
                ?: throw IllegalArgumentException("! item #${idx + 1} is not a json object")
            if (!obj.has("name") || obj.isNull("name")) {
                throw IllegalArgumentException("! item #${idx + 1} missing \"name\"")
            }
            if (!obj.has("keyword") || obj.isNull("keyword")) {
                throw IllegalArgumentException("! item #${idx + 1} missing \"keyword\"")
            }
            if (!obj.has("urlTemplate") || obj.isNull("urlTemplate")) {
                throw IllegalArgumentException("! item #${idx + 1} missing \"urlTemplate\"")
            }
            val name = obj.optString("name", "").trim()
            val keyword = obj.optString("keyword", "").trim().lowercase()
            val urlTemplate = obj.optString("urlTemplate", "").trim()
            val id = obj.optString("id", "").trim().takeIf { it.isNotEmpty() } ?: "eng_${keyword}_${idx}"
            val glyph = obj.optString("glyph", "").trim().takeIf { it.isNotEmpty() } ?: "|"
            val colorRole = EngineColorRole.fromString(obj.optString("colorRole", ""))
            val isDefault = obj.optBoolean("isDefault", false)

            val errors = QueryRouter.validateEngine(name, keyword, urlTemplate, parsed)
            if (!errors.isValid) {
                val msg = errors.nameError ?: errors.keywordError ?: errors.urlTemplateError ?: "! invalid item"
                throw IllegalArgumentException("$msg (item #${idx + 1})")
            }
            parsed.add(SearchEngine(id, name, keyword, urlTemplate, glyph.take(1), colorRole, isDefault))
        }
        val defaultIdx = parsed.indexOfFirst { it.isDefault }.let { if (it >= 0) it else 0 }
        return parsed.mapIndexed { idx, eng -> eng.copy(isDefault = idx == defaultIdx) }
    }
}
