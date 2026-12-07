package com.sujan.pipe.domain

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object UrlAndClipboardTools {

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val IPV4_PORT_REGEX = Regex("^(\\d{1,3}\\.){3}\\d{1,3}(:\\d{1,5})?(/.*)?$")
    private val LOCALHOST_REGEX = Regex("^localhost(:\\d{1,5})?(/.*)?$", RegexOption.IGNORE_CASE)
    private val LOCAL_FILE_EXTS = setOf(
        "pdf", "jpg", "jpeg", "png", "webp", "gif", "bmp", "mp3", "mp4", "mkv", "wav",
        "flac", "ogg", "apk", "zip", "tar", "gz", "7z", "rar", "txt", "md", "csv",
        "tsv", "json", "xml", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "kt", "java", "py",
    )
    private val TRACKING_PARAMS = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "gclid", "igsh", "si", "mc_cid", "mc_eid", "_hsenc", "rb_clickid", "ref_src",
    )

    /**
     * Feature #3: Auto-detects bare domains (`audiobookbay.lu`, `github.com/user/repo`),
     * full `http(s)://` URLs, and local IPs/ports (`192.168.1.1:8080`, `localhost:3000`).
     */
    fun detectDirectUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            val afterScheme = trimmed.substringAfter("://")
            if (afterScheme.isNotEmpty() && (afterScheme.contains('.') || afterScheme.startsWith("localhost", ignoreCase = true))) {
                return trimmed
            }
            return null
        }
        if (IPV4_PORT_REGEX.matches(trimmed) || LOCALHOST_REGEX.matches(trimmed)) {
            return "http://$trimmed"
        }
        val hostPart = trimmed.substringBefore('/').substringBefore('?').substringBefore(':')
        if (!hostPart.contains('.') || hostPart.startsWith('.') || hostPart.endsWith('.')) return null
        val tld = hostPart.substringAfterLast('.').lowercase()
        if (tld.length !in 2..12 || !tld.all { it in 'a'..'z' }) return null
        val hasPathOrQuery = trimmed.contains('/') || trimmed.contains('?')
        if (!hasPathOrQuery && tld in LOCAL_FILE_EXTS) return null
        return "https://$trimmed"
    }

    /**
     * Feature #6: Strips tracking query parameters (`?utm_source=...`, `fbclid`, `igsh`, `si`, etc.) from a URL.
     */
    fun stripTrackingParams(rawUrl: String): String {
        val qIdx = rawUrl.indexOf('?')
        if (qIdx < 0) return rawUrl
        val base = rawUrl.substring(0, qIdx)
        val afterQ = rawUrl.substring(qIdx + 1)
        val hashIdx = afterQ.indexOf('#')
        val queryPart = if (hashIdx >= 0) afterQ.substring(0, hashIdx) else afterQ
        val fragment = if (hashIdx >= 0) afterQ.substring(hashIdx) else ""

        val keptParams = queryPart.split('&').filter { pair ->
            val key = pair.substringBefore('=').lowercase()
            key.isNotEmpty() && key !in TRACKING_PARAMS && !key.startsWith("utm_")
        }
        return if (keptParams.isEmpty()) {
            "$base$fragment"
        } else {
            "$base?${keptParams.joinToString("&")}$fragment"
        }
    }

    /**
     * Feature #3: Detects an unsaved phone number (7..15 digits) with optional trailing message text.
     */
    fun parseDirectPhoneInput(rawInput: String): Pair<String, String>? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (IPV4_PORT_REGEX.matches(trimmed)) return null

        val tokens = trimmed.split(WHITESPACE_REGEX)
        val phoneTokens = mutableListOf<String>()
        var msgStartIndex = tokens.size

        for ((idx, tok) in tokens.withIndex()) {
            val isPhonePiece = tok.all { it.isDigit() || it == '+' || it == '-' || it == '(' || it == ')' || it == '.' } &&
                tok.any { it.isDigit() }
            if (isPhonePiece && phoneTokens.size < 3) {
                phoneTokens.add(tok)
            } else {
                msgStartIndex = idx
                break
            }
        }

        if (phoneTokens.isEmpty()) return null
        val combinedPhone = phoneTokens.joinToString("")
        val digits = combinedPhone.filter { it.isDigit() }
        if (digits.length !in 7..15) return null
        val message = if (msgStartIndex < tokens.size) tokens.subList(msgStartIndex, tokens.size).joinToString(" ").trim() else ""
        return combinedPhone to message
    }

    /**
     * Feature #10: Parses countdown timer input such as `12m`, `1h 30m`, `45s`, `90s`, or `15` (minutes) + optional label.
     */

    /**
     * Feature #6: Clipboard Router & Text Tools (`clip` / `txt`).
     */
    fun buildClipboardAndTextSuggestions(
        rawSub: String,
        clipboardText: String,
        whatsAppCountryCode: String = "977",
    ): List<PaletteItem> {
        val out = mutableListOf<PaletteItem>()
        val clip = clipboardText.trim()
        val sub = rawSub.trim()
        val effectiveText = sub.ifEmpty { clip }

        if (effectiveText.isEmpty()) {
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.COPY_TEXT,
                    title = "Clipboard is empty",
                    subtitle = "copy a URL, phone number, or text, or type `clip <text>`",
                    payloadText = "",
                    rankScore = 9000,
                )
            )
            return out
        }

        val detectedUrl = detectDirectUrl(effectiveText)
        if (detectedUrl != null) {
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.OPEN_URL,
                    title = "Open URL: $detectedUrl",
                    subtitle = "launch directly in browser",
                    payloadText = detectedUrl,
                    rankScore = 9800,
                )
            )
            val cleanedUrl = stripTrackingParams(detectedUrl)
            if (cleanedUrl != detectedUrl) {
                out.add(
                    PaletteItem.ClipboardAction(
                        kind = ClipActionKind.COPY_CLEAN_URL,
                        title = "Copy Clean URL (strip tracking params)",
                        subtitle = cleanedUrl,
                        payloadText = cleanedUrl,
                        rankScore = 9700,
                    )
                )
            }
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.SAVE_BOOKMARK,
                    title = "Save URL as Bookmark (+b)",
                    subtitle = detectedUrl,
                    payloadText = detectedUrl,
                    rankScore = 9600,
                )
            )
        }

        val digits = effectiveText.filter { it.isDigit() }
        if (digits.length in 7..15 && detectedUrl == null) {
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.CALL_NUMBER,
                    title = "Dial $effectiveText",
                    subtitle = "open phone dialer",
                    payloadText = effectiveText,
                    rankScore = 9750,
                )
            )
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.WA_NUMBER,
                    title = "Message $effectiveText on WhatsApp",
                    subtitle = "WhatsApp (Personal) -> +${normalizeWhatsAppPhone(effectiveText, whatsAppCountryCode)}",
                    payloadText = effectiveText,
                    rankScore = 9720,
                )
            )
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.WAB_NUMBER,
                    title = "Message $effectiveText on WhatsApp Business",
                    subtitle = "WhatsApp Business -> +${normalizeWhatsAppPhone(effectiveText, whatsAppCountryCode)}",
                    payloadText = effectiveText,
                    rankScore = 9700,
                )
            )
            out.add(
                PaletteItem.ClipboardAction(
                    kind = ClipActionKind.SAVE_CONTACT,
                    title = "Save $effectiveText as Contact (+c)",
                    subtitle = "open Quick Add Contact form",
                    payloadText = effectiveText,
                    rankScore = 9650,
                )
            )
        }

        val words = effectiveText.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        val lines = effectiveText.lines()
        val statsSummary = "${words.size} words \u00B7 ${effectiveText.length} chars \u00B7 ${lines.size} lines"
        out.add(
            PaletteItem.ClipboardAction(
                kind = ClipActionKind.COPY_TEXT,
                title = "wc: $statsSummary",
                subtitle = "tap or RET to copy count summary",
                payloadText = statsSummary,
                rankScore = 9400,
            )
        )

        val upper = effectiveText.uppercase()
        out.add(
            PaletteItem.ClipboardAction(
                kind = ClipActionKind.COPY_TEXT,
                title = "UPPERCASE -> ${upper.take(36)}",
                subtitle = "tap to copy uppercase text",
                payloadText = upper,
                rankScore = 9300,
            )
        )

        val lower = effectiveText.lowercase()
        out.add(
            PaletteItem.ClipboardAction(
                kind = ClipActionKind.COPY_TEXT,
                title = "lowercase -> ${lower.take(36)}",
                subtitle = "tap to copy lowercase text",
                payloadText = lower,
                rankScore = 9200,
            )
        )

        val titleCased = words.joinToString(" ") { w ->
            w.lowercase().replaceFirstChar { it.uppercaseChar() }
        }
        out.add(
            PaletteItem.ClipboardAction(
                kind = ClipActionKind.COPY_TEXT,
                title = "Title Case -> ${titleCased.take(36)}",
                subtitle = "tap to copy title-cased text",
                payloadText = titleCased,
                rankScore = 9100,
            )
        )

        val urlEncoded = URLEncoder.encode(effectiveText, StandardCharsets.UTF_8.name())
        out.add(
            PaletteItem.ClipboardAction(
                kind = ClipActionKind.COPY_TEXT,
                title = "urlencode -> ${urlEncoded.take(36)}",
                subtitle = "tap to copy URL-encoded string",
                payloadText = urlEncoded,
                rankScore = 9000,
            )
        )

        return out.take(QueryRouter.MAX_PALETTE_RESULTS)
    }

    fun normalizePipeUrlTemplate(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else {
            trimmed
        }
        if (withScheme.contains("{query}")) return withScheme
        val paramRegex = Regex("([?&](?:q|query|search_query|search|s|k|p)=)([^&#]+)", RegexOption.IGNORE_CASE)
        if (paramRegex.containsMatchIn(withScheme)) {
            return paramRegex.replaceFirst(withScheme, "$1{query}")
        }
        return if (withScheme.contains("?")) "$withScheme&q={query}" else "$withScheme?q={query}"
    }

    fun inferTitleFromTarget(alias: String, target: String): String {
        val cleanTarget = target.trim().trimEnd('/')
        if (cleanTarget.startsWith("/")) {
            return cleanTarget.substringAfterLast('/').ifEmpty { alias.uppercase() }
        }
        val host = cleanTarget
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore('/')
            .substringBefore('?')
        val domainMain = host.substringBefore('.')
        return if (domainMain.length >= 2) {
            domainMain.replaceFirstChar { it.uppercaseChar() }
        } else {
            alias.uppercase()
        }
    }


    fun normalizeWhatsAppPhone(rawPhone: String, defaultCountryCode: String = "977"): String {
        val digits = rawPhone.filter { it.isDigit() }
        val cc = defaultCountryCode.filter { it.isDigit() }
        if (cc.isEmpty()) return digits
        if (cc == "977") {
            if (digits.length == 10 && (digits.startsWith("98") || digits.startsWith("97"))) {
                return "$cc$digits"
            }
            if (digits.length == 11 && digits.startsWith("09")) {
                return "$cc${digits.drop(1)}"
            }
            return digits
        }
        if (digits.length == 10 && !digits.startsWith(cc)) {
            return "$cc$digits"
        }
        if (digits.length == 11 && digits.startsWith("0")) {
            return "$cc${digits.drop(1)}"
        }
        return digits
    }


    fun extractQueryFromSearchUri(rawUri: String?): String? {
        if (rawUri.isNullOrBlank()) return null
        return try {
            val uri = URI(rawUri.trim())
            val scheme = uri.scheme?.lowercase() ?: return null
            val host = uri.host?.lowercase().orEmpty()
            val path = uri.path?.lowercase().orEmpty()
            val rawQuery = uri.rawQuery ?: return null

            val isKnownSearchUrl = scheme == "pipe" ||
                host == "pipe.local" ||
                host.contains("google.") && (path.startsWith("/search") || path.startsWith("/m") || path.isEmpty() || path == "/") ||
                host.contains("duckduckgo.com") ||
                host.contains("bing.com") && path.startsWith("/search") ||
                host.contains("search.yahoo.com") ||
                host.contains("ecosia.org") && path.startsWith("/search") ||
                host.contains("startpage.com") ||
                host.contains("brave.com") && path.startsWith("/search")

            if (!isKnownSearchUrl) return null

            for (pair in rawQuery.split('&')) {
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val key = pair.substring(0, eq).lowercase()
                    val value = pair.substring(eq + 1)
                    if (key == "q" || key == "query" || key == "s" || key == "text" || key == "p") {
                        return URLDecoder.decode(value, StandardCharsets.UTF_8.name()).trim()
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun buildSearchUrl(urlTemplate: String, query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return urlTemplate.trim().replace("{query}", encoded)
    }

    fun isValidHttpUrlTemplate(template: String): Boolean {
        val probeUrl = template.replace("{query}", "test")
        return try {
            val uri = URI(probeUrl)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            (scheme == "http" || scheme == "https") && !host.isNullOrBlank() && host.contains('.')
        } catch (_: Exception) {
            false
        }
    }
}
