package com.sujan.pipe.data

import com.sujan.pipe.model.YouTubeWatchEntry
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Multi-format offline YouTube watch history parser & JSON exporter supporting:
 * Google Takeout JSON/HTML, NewPipe, PipePipe, LibreTube, Grayjay, FreeTube NDJSON, Pipe JSON/TSV, and CSV.
 */
object YouTubeHistoryParser {
    private val HTML_ANCHOR_REGEX = Regex(
        "<a\\s+[^>]*href=\"(https?://(?:www\\.|m\\.)?(?:youtube\\.com|youtu\\.be)[^\"]+)\"[^>]*>(.*?)</a>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val HTML_TAG_REGEX = Regex("<[^>]+>")

    private val IGNORED_TITLES = setOf(
        "advertisement",
        "ad",
        "youtube",
        "youtube music",
        "loading",
        "loading...",
        "watched a video that has been removed",
        "a video that has been removed",
        "watched a story that is no longer available",
        "a story that is no longer available",
        "watched a video that is no longer available",
        "a video that is no longer available",
        "a video that is private",
        "deleted video",
        "private video",
    )

    fun inferSourceLabel(nameHint: String): String {
        val lower = nameHint.lowercase()
        return when {
            lower.contains("takeout") || lower.contains("watch-history") -> "Takeout"
            lower.contains("newpipe") -> "NewPipe"
            lower.contains("pipepipe") -> "PipePipe"
            lower.contains("libretube") -> "LibreTube"
            lower.contains("freetube") || lower.endsWith(".db") -> "FreeTube"
            lower.contains("grayjay") -> "Grayjay"
            else -> "Import"
        }
    }

    /**
     * Multi-format offline parser supporting:
     * 1. Google Takeout `watch-history.json` (`[{"header":"YouTube","title":"Watched ...","titleUrl":"...","subtitles":[{"name":"..."}],"time":"..."}]`)
     * 2. Pipe JSON export (`[{"videoId":...,"title":...,"channel":...,"watchedAtMs":...}]` or `{"watchHistory":[...]}`)
     * 3. NewPipe / LibreTube / Grayjay JSON exports (`{"history":[...]}` or `{"watchHistory":[...]}`)
     * 4. FreeTube `history.db` (newline-delimited JSON objects)
     * 5. Google Takeout `watch-history.html`
     * 6. Pipe TSV / generic TSV & CSV
     */
    fun parseYouTubeHistoryContent(
        rawText: String,
        sourceHint: String = "Import",
    ): List<YouTubeWatchEntry> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // 1. HTML (Google Takeout watch-history.html)
        if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
            trimmed.startsWith("<html", ignoreCase = true) ||
            trimmed.contains("content-cell", ignoreCase = true)
        ) {
            return parseTakeoutHtml(trimmed, sourceHint = "Takeout")
        }

        // 2. JSON array or object (Google Takeout, Pipe JSON, NewPipe, LibreTube)
        if (trimmed.startsWith("[")) {
            val arrParsed = parseJsonArrayHistory(trimmed, sourceHint)
            if (arrParsed.isNotEmpty()) return arrParsed
        }
        if (trimmed.startsWith("{")) {
            // Check if NDJSON (FreeTube history.db has one JSON object per line)
            val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size > 1 && lines.all { it.startsWith("{") && it.endsWith("}") }) {
                val ndjsonParsed = parseNdjsonHistory(lines, sourceHint = if (sourceHint == "Import") "FreeTube" else sourceHint)
                if (ndjsonParsed.isNotEmpty()) return ndjsonParsed
            }
            val objParsed = parseJsonObjectWrapperHistory(trimmed, sourceHint)
            if (objParsed.isNotEmpty()) return objParsed
            // Single JSON object line
            val single = parseSingleJsonEntry(runCatching { JSONObject(trimmed) }.getOrNull(), sourceHint)
            if (single != null) return listOf(single)
        }

        // 3. TSV / CSV
        return parseDelimitedHistory(trimmed, sourceHint)
    }

    private fun parseJsonArrayHistory(rawJson: String, sourceHint: String): List<YouTubeWatchEntry> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val out = ArrayList<YouTubeWatchEntry>(arr.length().coerceAtMost(MAX_STORED_ENTRIES))
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val entry = parseSingleJsonEntry(obj, sourceHint)
            if (entry != null) out.add(entry)
        }
        return out
    }

    private fun parseJsonObjectWrapperHistory(rawJson: String, sourceHint: String): List<YouTubeWatchEntry> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val arrayKeys = listOf("watchHistory", "history", "videos", "streams", "entries", "items")
        for (key in arrayKeys) {
            val arr = root.optJSONArray(key)
            if (arr != null && arr.length() > 0) {
                val out = ArrayList<YouTubeWatchEntry>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val entry = parseSingleJsonEntry(obj, sourceHint)
                    if (entry != null) out.add(entry)
                }
                if (out.isNotEmpty()) return out
            }
        }
        return emptyList()
    }

    private fun parseNdjsonHistory(lines: List<String>, sourceHint: String): List<YouTubeWatchEntry> {
        val out = ArrayList<YouTubeWatchEntry>(lines.size)
        for (line in lines) {
            val obj = runCatching { JSONObject(line) }.getOrNull() ?: continue
            val entry = parseSingleJsonEntry(obj, sourceHint)
            if (entry != null) out.add(entry)
        }
        return out
    }

    private fun parseSingleJsonEntry(obj: JSONObject?, sourceHint: String): YouTubeWatchEntry? {
        if (obj == null) return null

        // Skip non-watch Google Takeout search entries if present in mixed exports
        val rawTitle = obj.optString("title", "").trim()
        if (rawTitle.startsWith("Searched for ", ignoreCase = true) ||
            rawTitle.startsWith("Visited ", ignoreCase = true)
        ) {
            return null
        }

        val urlCandidate = obj.optString("titleUrl", "")
            .ifBlank { obj.optString("url", "") }
            .ifBlank { obj.optString("videoUrl", "") }
            .trim()
        val explicitVideoId = obj.optString("videoId", "")
            .ifBlank { obj.optString("video_id", "") }
            .ifBlank { obj.optString("id", "") }
            .trim()

        val videoId = OfflineYouTubeHistoryManager.extractYouTubeVideoId(explicitVideoId, allowBareId = true)
            ?: OfflineYouTubeHistoryManager.extractYouTubeVideoId(urlCandidate)
            ?: ""

        val cleanTitle = cleanVideoTitle(rawTitle)
        if (cleanTitle.isBlank() || cleanTitle.lowercase() in IGNORED_TITLES) return null
        if (videoId.isBlank() && urlCandidate.isBlank() && !obj.has("watchedAtMs") && !obj.has("time")) {
            return null
        }

        // Channel extraction (Google Takeout subtitles[], FreeTube author, NewPipe uploader, Pipe channel)
        var channel = obj.optString("channel", "")
            .ifBlank { obj.optString("author", "") }
            .ifBlank { obj.optString("uploader", "") }
            .ifBlank { obj.optString("uploaderName", "") }
            .ifBlank { obj.optString("channelName", "") }
            .trim()
        if (channel.isBlank()) {
            val subs = obj.optJSONArray("subtitles")
            if (subs != null && subs.length() > 0) {
                channel = subs.optJSONObject(0)?.optString("name", "")?.trim().orEmpty()
            }
        }

        // Timestamp extraction (epoch ms, epoch sec, or ISO-8601 string)
        val watchedAtMs = when {
            obj.has("watchedAtMs") -> obj.optLong("watchedAtMs", 0L)
            obj.has("timeWatched") -> normalizeEpochMs(obj.optLong("timeWatched", 0L))
            obj.has("lastViewedAt") -> normalizeEpochMs(obj.optLong("lastViewedAt", 0L))
            obj.has("access_date") -> normalizeEpochMs(obj.optLong("access_date", 0L))
            obj.has("timestamp") -> normalizeEpochMs(obj.optLong("timestamp", 0L))
            obj.has("time") -> parseIsoTimestampMs(obj.optString("time", ""))
            else -> System.currentTimeMillis()
        }.let { if (it <= 0L) System.currentTimeMillis() else it }

        val durationMs = when {
            obj.has("durationMs") -> obj.optLong("durationMs", 0L)
            obj.has("lengthSeconds") -> obj.optLong("lengthSeconds", 0L) * 1000L
            obj.has("duration") -> {
                val d = obj.optLong("duration", 0L)
                if (d in 1L..86_400L) d * 1000L else d
            }
            else -> 0L
        }.coerceAtLeast(0L)

        val positionMs = when {
            obj.has("positionMs") -> obj.optLong("positionMs", 0L)
            obj.has("watchProgress") -> obj.optLong("watchProgress", 0L) * 1000L
            obj.has("progress") -> obj.optLong("progress", 0L) * 1000L
            else -> OfflineYouTubeHistoryManager.extractTimestampSeconds(urlCandidate) * 1000L
        }.coerceAtLeast(0L)

        val watchCount = obj.optInt("watchCount", obj.optInt("repeat_count", 1)).coerceAtLeast(1)
        val effectiveSource = obj.optString("sourceApp", "").trim().ifBlank {
            if (obj.has("titleUrl") && obj.has("header")) "Takeout" else sourceHint
        }
        val finalUrl = if (videoId.isNotBlank()) "https://www.youtube.com/watch?v=$videoId" else urlCandidate

        return YouTubeWatchEntry(
            id = OfflineYouTubeHistoryManager.buildStableId(videoId, cleanTitle, channel),
            videoId = videoId,
            title = cleanTitle,
            channel = channel,
            url = finalUrl,
            watchedAtMs = watchedAtMs,
            durationMs = durationMs,
            positionMs = positionMs,
            watchCount = watchCount,
            sourceApp = effectiveSource,
        )
    }

    private val TAKEOUT_HTML_DATE_REGEX = Regex(
        "([A-Z][a-z]{2}\\s+\\d{1,2},\\s+\\d{4}(?:,\\s*\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM)?(?:\\s*[A-Z]{2,5})?)?|" +
            "\\d{1,2}\\s+[A-Z][a-z]{2}\\s+\\d{4}(?:,\\s*\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s*[A-Z]{2,5})?)?)"
    )

    private fun parseTakeoutHtmlDateMs(snippet: String): Long {
        val m = TAKEOUT_HTML_DATE_REGEX.find(snippet) ?: return 0L
        val raw = m.groupValues[1].replace('\u202F', ' ').replace('\u00A0', ' ').trim()
        // Strip trailing timezone abbreviations like "NPT" or "UTC" that SimpleDateFormat may reject
        val withoutTz = raw.replace(Regex("\\s+[A-Z]{2,5}$"), "").trim()
        val formats = listOf(
            "MMM d, yyyy, h:mm:ss a",
            "MMM d, yyyy, h:mm a",
            "MMM d, yyyy, HH:mm:ss",
            "MMM d, yyyy",
            "d MMM yyyy, HH:mm:ss",
            "d MMM yyyy, HH:mm",
            "d MMM yyyy",
        )
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(withoutTz)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    private fun parseTakeoutHtml(html: String, sourceHint: String): List<YouTubeWatchEntry> {
        val out = ArrayList<YouTubeWatchEntry>()
        val anchors = HTML_ANCHOR_REGEX.findAll(html).toList()
        var idx = 0
        while (idx < anchors.size && out.size < MAX_STORED_ENTRIES) {
            val m = anchors[idx]
            val href = decodeHtmlEntities(m.groupValues[1])
            val vid = OfflineYouTubeHistoryManager.extractYouTubeVideoId(href)
            if (vid != null) {
                val title = cleanVideoTitle(decodeHtmlEntities(HTML_TAG_REGEX.replace(m.groupValues[2], "")))
                var channel = ""
                var tailStart = m.range.last + 1
                if (idx + 1 < anchors.size) {
                    val nextHref = anchors[idx + 1].groupValues[1]
                    if (nextHref.contains("/channel/", ignoreCase = true) ||
                        nextHref.contains("/@", ignoreCase = true) ||
                        nextHref.contains("/c/", ignoreCase = true) ||
                        nextHref.contains("/user/", ignoreCase = true)
                    ) {
                        channel = decodeHtmlEntities(HTML_TAG_REGEX.replace(anchors[idx + 1].groupValues[2], "")).trim()
                        tailStart = anchors[idx + 1].range.last + 1
                        idx++
                    }
                }
                val nextAnchorStart = if (idx + 1 < anchors.size) anchors[idx + 1].range.first else html.length
                val divEnd = html.indexOf("</div>", tailStart, ignoreCase = true).takeIf { it in tailStart..nextAnchorStart } ?: nextAnchorStart
                val trailingText = decodeHtmlEntities(HTML_TAG_REGEX.replace(html.substring(tailStart, divEnd.coerceAtMost(tailStart + 180)), " "))
                val parsedDateMs = parseTakeoutHtmlDateMs(trailingText)
                if (title.isNotBlank() && title.lowercase() !in IGNORED_TITLES) {
                    out.add(
                        YouTubeWatchEntry(
                            id = OfflineYouTubeHistoryManager.buildStableId(vid, title, channel),
                            videoId = vid,
                            title = title,
                            channel = channel,
                            url = "https://www.youtube.com/watch?v=$vid",
                            watchedAtMs = parsedDateMs,
                            sourceApp = sourceHint,
                        )
                    )
                }
            }
            idx++
        }
        return out
    }

    private fun parseDelimitedHistory(rawText: String, sourceHint: String): List<YouTubeWatchEntry> {
        val out = ArrayList<YouTubeWatchEntry>()
        val now = System.currentTimeMillis()
        for (rawLine in rawText.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.contains('\t')) {
                val parts = line.split('\t')
                // Pipe native 11-column TSV format
                if (parts.size >= 10 && parts[5].toLongOrNull() != null) {
                    parseTsvLine(line)?.let { out.add(it) }
                    continue
                }
                // Generic TSV: url \t title [\t channel] OR title \t url [\t channel]
                if (parts.size >= 2) {
                    val p0 = parts[0].trim().trim('"')
                    val p1 = parts[1].trim().trim('"')
                    val p2 = parts.getOrNull(2)?.trim()?.trim('"').orEmpty()
                    if (p0.equals("id", ignoreCase = true) || p0.equals("title", ignoreCase = true)) continue
                    val vid0 = OfflineYouTubeHistoryManager.extractYouTubeVideoId(p0, allowBareId = true)
                    val vid1 = OfflineYouTubeHistoryManager.extractYouTubeVideoId(p1, allowBareId = true)
                    val (vid, title, channel) = when {
                        vid0 != null -> Triple(vid0, cleanVideoTitle(p1), p2)
                        vid1 != null -> Triple(vid1, cleanVideoTitle(p0), p2)
                        else -> Triple("", cleanVideoTitle(p0), p1)
                    }
                    if (title.isNotBlank()) {
                        out.add(
                            YouTubeWatchEntry(
                                id = OfflineYouTubeHistoryManager.buildStableId(vid, title, channel),
                                videoId = vid,
                                title = title,
                                channel = channel,
                                url = if (vid.isNotBlank()) "https://www.youtube.com/watch?v=$vid" else "",
                                watchedAtMs = now - out.size * 1000L,
                                sourceApp = sourceHint,
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    /**
     * Exports offline YouTube watch history to clean portable JSON.
     */
    fun exportHistoryToJson(entries: List<YouTubeWatchEntry>): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMs", System.currentTimeMillis())
        root.put("count", entries.size)
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("videoId", e.videoId)
                    put("title", e.title)
                    put("channel", e.channel)
                    put("url", e.watchUrl)
                    put("watchedAtMs", e.watchedAtMs)
                    put("durationMs", e.durationMs)
                    put("positionMs", e.positionMs)
                    put("watchCount", e.watchCount)
                    put("sourceApp", e.sourceApp)
                }
            )
        }
        root.put("watchHistory", arr)
        return root.toString(2)
    }

    /**
     * Peeks an already-decoded thumbnail in RAM without touching disk (safe on the UI thread).

    fun cleanVideoTitle(raw: String): String {
        var t = raw.trim()
        if (t.startsWith("Watched ", ignoreCase = false)) {
            t = t.removePrefix("Watched ").trim()
        }
        // Strip browser suffix like " - YouTube"
        if (t.endsWith(" - YouTube", ignoreCase = true) && t.length > 10) {
            t = t.dropLast(10).trim()
        }
        return t
    }

    fun normalizeEpochMs(raw: Long): Long {
        if (raw <= 0L) return 0L
        // Seconds (< 10^11) -> convert to ms
        return if (raw < 100_000_000_000L) raw * 1000L else raw
    }

    fun parseIsoTimestampMs(raw: String): Long {
        val s = raw.trim()
        if (s.isEmpty()) return 0L
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
        )
        // Truncate fractional microseconds (Google Takeout sometimes has 6 digits) to 3 digits
        val normalized = s.replace(Regex("\\.(\\d{3})\\d+(Z|[+-]\\d\\d:?\\d\\d)$"), ".$1$2")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(normalized)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .trim()
}
