package com.sujan.pipe.domain

import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry

object QuickAddRemoveBuilder {

    private val WHITESPACE_REGEX = Regex("\\s+")
    fun buildQuickAddSuggestions(rawSub: String, clipboardText: String, prefixes: PrefixConfig = PrefixConfig()): List<PaletteItem> {
        val sub = rawSub.trim()
        val bPre = prefixes.bookmarksClean
        val sPre = prefixes.pipesClean
        val cPre = prefixes.contactsClean
        if (sub.isEmpty()) {
            return listOf(
                PaletteItem.QuickAddAction(
                    kind = QuickAddKind.CONTACT,
                    title = "Add Contact ($cPre)",
                    subtitle = "tap for form  |  + Name Phone",
                    isReadyToCommit = false,
                ),
                PaletteItem.QuickAddAction(
                    kind = QuickAddKind.BOOKMARK,
                    title = "Add Bookmark ($bPre)",
                    subtitle = "tap for form  |  + $bPre <alias> <url/path>",
                    isReadyToCommit = false,
                    arg3 = clipboardText,
                ),
                PaletteItem.QuickAddAction(
                    kind = QuickAddKind.PIPE,
                    title = "Add Search Pipe ($sPre)",
                    subtitle = "tap for form  |  + $sPre <keyword> <search-url>",
                    isReadyToCommit = false,
                    arg3 = clipboardText,
                ),
            )
        }

        val subTokens = sub.split(WHITESPACE_REGEX, limit = 2)
        val subType = subTokens[0].lowercase()
        val subArgs = if (subTokens.size > 1) subTokens[1].trim() else ""

        return when (subType) {
            cPre, "c", "contact", "call" -> {
                val parsed = parseQuickAddContact(subArgs)
                if (parsed != null) {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.CONTACT,
                            title = "Save Contact: \"${parsed.first}\"",
                            subtitle = "phone: ${parsed.second} (tap or press RET)",
                            isReadyToCommit = true,
                            arg1 = parsed.first,
                            arg2 = parsed.second,
                        )
                    )
                } else {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.CONTACT,
                            title = "Add Contact (tap for form)",
                            subtitle = "+ $cPre <Name> <Phone>",
                            isReadyToCommit = false,
                            arg1 = subArgs,
                        )
                    )
                }
            }
            bPre, "b", "bm", "bookmark" -> {
                val parsed = parseQuickAddBookmark(subArgs, clipboardText)
                if (parsed != null) {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.BOOKMARK,
                            title = "Save Bookmark [$bPre ${parsed.first}]: \"${parsed.second}\"",
                            subtitle = "${parsed.third.second.badge} -> ${parsed.third.first}",
                            isReadyToCommit = true,
                            arg1 = parsed.first,
                            arg2 = parsed.second,
                            arg3 = parsed.third.first,
                            bookmarkKind = parsed.third.second,
                        )
                    )
                } else {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.BOOKMARK,
                            title = "Add Bookmark (tap for form)",
                            subtitle = "+ $bPre <alias> [Title] <url/path>",
                            isReadyToCommit = false,
                            arg1 = subArgs,
                            arg3 = clipboardText,
                        )
                    )
                }
            }
            sPre, "s", "p", "pipe", "eng", "engine" -> {
                val parsed = parseQuickAddPipe(subArgs, clipboardText)
                if (parsed != null) {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.PIPE,
                            title = "Save Search Pipe [$sPre ${parsed.first}]: \"${parsed.second}\"",
                            subtitle = "template: ${parsed.third}",
                            isReadyToCommit = true,
                            arg1 = parsed.first,
                            arg2 = parsed.second,
                            arg3 = parsed.third,
                        )
                    )
                } else {
                    listOf(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.PIPE,
                            title = "Add Search Pipe (tap for form)",
                            subtitle = "+ $sPre <keyword> [Name] <search-url>",
                            isReadyToCommit = false,
                            arg1 = subArgs,
                            arg3 = clipboardText,
                        )
                    )
                }
            }
            else -> {
                val out = mutableListOf<PaletteItem>()
                val autoContact = parseQuickAddContact(sub)
                if (autoContact != null && !sub.contains("http") && !sub.contains('/') && !sub.contains('.')) {
                    out.add(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.CONTACT,
                            title = "Save Contact: \"${autoContact.first}\"",
                            subtitle = "phone: ${autoContact.second} (tap or press RET)",
                            isReadyToCommit = true,
                            arg1 = autoContact.first,
                            arg2 = autoContact.second,
                        )
                    )
                }
                val autoPipe = parseQuickAddPipe(sub, clipboardText)
                val autoBm = parseQuickAddBookmark(sub, clipboardText)
                val looksLikeSearchUrl = sub.contains("{query}") || sub.contains("?") || sub.contains("=")
                if (looksLikeSearchUrl && autoPipe != null) {
                    out.add(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.PIPE,
                            title = "Save Search Pipe [$sPre ${autoPipe.first}]: \"${autoPipe.second}\"",
                            subtitle = "template: ${autoPipe.third}",
                            isReadyToCommit = true,
                            arg1 = autoPipe.first,
                            arg2 = autoPipe.second,
                            arg3 = autoPipe.third,
                        )
                    )
                }
                if (autoBm != null) {
                    out.add(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.BOOKMARK,
                            title = "Save Bookmark [$bPre ${autoBm.first}]: \"${autoBm.second}\"",
                            subtitle = "${autoBm.third.second.badge} -> ${autoBm.third.first}",
                            isReadyToCommit = true,
                            arg1 = autoBm.first,
                            arg2 = autoBm.second,
                            arg3 = autoBm.third.first,
                            bookmarkKind = autoBm.third.second,
                        )
                    )
                }
                if (!looksLikeSearchUrl && autoPipe != null) {
                    out.add(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.PIPE,
                            title = "Save Search Pipe [$sPre ${autoPipe.first}]: \"${autoPipe.second}\"",
                            subtitle = "template: ${autoPipe.third}",
                            isReadyToCommit = true,
                            arg1 = autoPipe.first,
                            arg2 = autoPipe.second,
                            arg3 = autoPipe.third,
                        )
                    )
                }
                if (out.isEmpty()) {
                    out.add(
                        PaletteItem.QuickAddAction(
                            kind = QuickAddKind.CONTACT,
                            title = "Open Quick Add Form for \"$sub\"",
                            subtitle = "tap to choose Contact ($cPre), Bookmark ($bPre), or Pipe ($sPre)",
                            isReadyToCommit = false,
                            arg1 = sub,
                            arg3 = clipboardText,
                        )
                    )
                }
                out
            }
        }
    }

    fun buildQuickRemoveSuggestions(
        rawSub: String,
        bookmarks: List<PipeBookmark>,
        engines: List<SearchEngine>,
        history: List<SearchHistoryEntry>,
        prefixes: PrefixConfig = PrefixConfig(),
    ): List<PaletteItem> {
        val sub = rawSub.trim().lowercase()
        val tokens = sub.split(WHITESPACE_REGEX, limit = 2)
        val first = tokens.firstOrNull().orEmpty()
        val bPre = prefixes.bookmarksClean
        val sPre = prefixes.pipesClean
        val onlyBookmarks = first == bPre || first == "b" || first == "bm"
        val onlyPipes = first == sPre || first == "s" || first == "p" || first == "pipe"
        val targetToken = if ((onlyBookmarks || onlyPipes) && tokens.size > 1) tokens[1].trim() else if (onlyBookmarks || onlyPipes) "" else sub

        val out = mutableListOf<PaletteItem>()
        if (!onlyPipes) {
            bookmarks.filter {
                targetToken.isEmpty() || it.alias.lowercase().contains(targetToken) || it.title.lowercase().contains(targetToken)
            }.forEach { bm ->
                out.add(
                    PaletteItem.QuickRemoveAction(
                        isBookmark = true,
                        targetId = bm.id,
                        aliasOrKeyword = bm.alias,
                        displayTitle = "Delete Bookmark [$bPre ${bm.alias}] ${bm.title}",
                    )
                )
            }
        }
        if (!onlyBookmarks && engines.size > 1) {
            engines.filter {
                targetToken.isEmpty() || it.keyword.lowercase().contains(targetToken) || it.name.lowercase().contains(targetToken)
            }.forEach { eng ->
                out.add(
                    PaletteItem.QuickRemoveAction(
                        isBookmark = false,
                        targetId = eng.id,
                        aliasOrKeyword = eng.keyword,
                        displayTitle = "Delete Search Pipe [$sPre ${eng.keyword}] ${eng.name}",
                    )
                )
            }
        }
        if (!onlyBookmarks && !onlyPipes) {
            history.filter {
                targetToken.isEmpty() || it.rawInput.lowercase().contains(targetToken)
            }.take(4).forEach { h ->
                out.add(
                    PaletteItem.QuickRemoveAction(
                        isBookmark = false,
                        targetId = h.id.toString(),
                        aliasOrKeyword = h.rawInput,
                        displayTitle = "Delete History: \"${h.rawInput}\"",
                        isHistory = true,
                    )
                )
            }
        }
        return out.take(QueryRouter.MAX_PALETTE_RESULTS)
    }

    fun parseQuickAddContact(rawArgs: String): Pair<String, String>? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null
        val tokens = trimmed.split(WHITESPACE_REGEX)
        if (tokens.size < 2) return null
        val last = tokens.last()
        val digits = last.filter { it.isDigit() }
        if (digits.length < 3) return null
        val name = tokens.dropLast(1).joinToString(" ").trim()
        if (name.isEmpty()) return null
        return name to last
    }

    fun parseQuickAddBookmark(rawArgs: String, clipboardText: String = ""): Triple<String, String, Pair<String, BookmarkKind>>? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null
        val tokens = trimmed.split(WHITESPACE_REGEX)
        val alias = tokens[0].lowercase()
        val lastToken = if (tokens.size >= 2) tokens.last() else ""
        val lastLooksLikeTarget = lastToken.startsWith("http://") ||
            lastToken.startsWith("https://") ||
            lastToken.startsWith("/storage/") ||
            lastToken.startsWith("/sdcard/") ||
            (lastToken.contains('.') && !lastToken.startsWith("."))

        val rawTarget = when {
            lastLooksLikeTarget -> lastToken
            clipboardText.trim().let { it.startsWith("http://") || it.startsWith("https://") || it.startsWith("/") } ->
                clipboardText.trim()
            else -> ""
        }
        if (rawTarget.isEmpty()) return null
        val target = if (!rawTarget.startsWith("/") && !rawTarget.startsWith("http://") && !rawTarget.startsWith("https://")) {
            "https://$rawTarget"
        } else {
            rawTarget
        }

        val titleTokens = if (lastLooksLikeTarget && tokens.size >= 3) tokens.drop(1).dropLast(1) else if (!lastLooksLikeTarget) tokens.drop(1) else emptyList()
        val title = titleTokens.joinToString(" ").trim().ifEmpty { UrlAndClipboardTools.inferTitleFromTarget(alias, target) }
        val kind = when {
            target.startsWith("http://") || target.startsWith("https://") -> BookmarkKind.LINK
            target.substringAfterLast('/').contains('.') -> BookmarkKind.FILE
            else -> BookmarkKind.FOLDER
        }
        return Triple(alias, title, target to kind)
    }

    fun parseQuickAddPipe(rawArgs: String, clipboardText: String = ""): Triple<String, String, String>? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null
        val tokens = trimmed.split(WHITESPACE_REGEX)
        val keyword = tokens[0].lowercase()
        val lastToken = if (tokens.size >= 2) tokens.last() else ""
        val lastLooksLikeUrl = lastToken.startsWith("http://") || lastToken.startsWith("https://") || lastToken.contains('.')

        val rawUrl = when {
            lastLooksLikeUrl && tokens.size >= 2 -> lastToken
            clipboardText.trim().let { it.startsWith("http://") || it.startsWith("https://") } -> clipboardText.trim()
            else -> ""
        }
        if (rawUrl.isEmpty()) return null
        val urlTemplate = UrlAndClipboardTools.normalizePipeUrlTemplate(rawUrl)
        val nameTokens = if (lastLooksLikeUrl && tokens.size >= 3) tokens.drop(1).dropLast(1) else if (!lastLooksLikeUrl) tokens.drop(1) else emptyList()
        val name = nameTokens.joinToString(" ").trim().ifEmpty { UrlAndClipboardTools.inferTitleFromTarget(keyword, urlTemplate) }
        return Triple(keyword, name, urlTemplate)
    }
}
