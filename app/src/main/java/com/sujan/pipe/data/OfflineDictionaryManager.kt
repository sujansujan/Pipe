package com.sujan.pipe.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import com.sujan.pipe.model.DictionaryEntry
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream

/**
 * On-demand external offline dictionary engine with **0 MB idle RAM**.
 *
 * Architecture:
 * - Converts any user-supplied dictionary file (`.tsv`, `.csv`, `.txt`, Webster `{ "word": "def" }` `.json`,
 *   OPTED `[ { "word": ..., "type": ..., "description": ... } ]` `.json`, or Wordset `allwords_wordset.json.gz`)
 *   into a sorted, line-oriented local file (`filesDir/pipe_dict.tsv`) plus a tiny 2-character prefix byte-offset
 *   index (`filesDir/pipe_dict.idx`, ~4-8 KB).
 * - Never loads the dictionary into memory during normal `pipe` operation.
 * - Only when the user invokes `def <word>` (or custom dictionary prefix), opens a `RandomAccessFile`,
 *   seeks directly to the 2-letter prefix byte offset on disk, and streams up to 10 matches in <3ms!
 */
object OfflineDictionaryManager {

    private const val DICT_TSV_FILENAME = "pipe_dict.tsv"
    private const val DICT_IDX_FILENAME = "pipe_dict.idx"
    private const val MAX_SCAN_LINES_PER_QUERY = 2500

    @Volatile
    private var cachedPrefixOffsets: Map<String, Long>? = null

    fun getDictFile(context: Context): File = File(context.filesDir, DICT_TSV_FILENAME)
    fun getIdxFile(context: Context): File = File(context.filesDir, DICT_IDX_FILENAME)

    fun isDictionaryInstalled(context: Context): Boolean {
        val f = getDictFile(context)
        return f.exists() && f.length() > 32L
    }

    /**
     * Auto-discovers a dictionary file in `/storage/emulated/0/Download/` if the user dropped one there
     * (`pipe-dict.tsv`, `dictionary_compact.json`, `dictionary.json`, `allwords_wordset.json.gz`, `dict.tsv`, `dict.csv`).
     */
    fun findCandidateInDownloads(): File? {
        val dlDir = File("/storage/emulated/0/Download")
        if (!dlDir.exists() || !dlDir.isDirectory) return null
        val candidates = listOf(
            "pipe-dict.tsv",
            "pipe_dict.tsv",
            "dict.tsv",
            "dictionary_compact.json",
            "dictionary.json",
            "allwords_wordset.json.gz",
            "EDMTDictionary.json",
            "dict.csv",
            "dictionary.csv",
        )
        for (name in candidates) {
            val f = File(dlDir, name)
            if (f.exists() && f.isFile && f.length() > 100L) return f
        }
        return null
    }

    /**
     * Imports a dictionary from a SAF [Uri] and builds the sorted `pipe_dict.tsv` + `pipe_dict.idx`.
     * Returns the number of indexed words.
     */
    fun importDictionaryFromUri(context: Context, uri: Uri, displayNameHint: String = ""): Int {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("! could not open selected file")
        stream.use { rawIn ->
            return importFromStream(context, rawIn, displayNameHint.ifEmpty { uri.lastPathSegment.orEmpty() })
        }
    }

    /**
     * Imports a dictionary from a local storage [File] and builds `pipe_dict.tsv` + `pipe_dict.idx`.
     */
    fun importDictionaryFromFile(context: Context, file: File): Int {
        if (!file.exists() || !file.canRead()) {
            throw IllegalArgumentException("! cannot read ${file.name}")
        }
        FileInputStream(file).use { rawIn ->
            return importFromStream(context, rawIn, file.name)
        }
    }

    fun removeDictionary(context: Context) {
        cachedPrefixOffsets = null
        runCatching { getDictFile(context).delete() }
        runCatching { getIdxFile(context).delete() }
    }

    /**
     * Performs an on-demand disk seek lookup for [rawQuery] using `RandomAccessFile`.
     * Uses 0 MB of heap when idle and reads only the matching prefix slice on disk.
     */
    fun searchOnDemand(context: Context, rawQuery: String, limit: Int = 10): List<DictionaryEntry> {
        val dictFile = getDictFile(context)
        if (!dictFile.exists() || dictFile.length() == 0L) return emptyList()

        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) {
            return readSliceFromOffset(dictFile, 0L, "", limit)
        }

        val offsets = loadOrBuildIndexMap(context, dictFile)
        val prefix2 = q.take(2)
        val prefix1 = q.take(1)
        val startOffset = offsets[prefix2]
            ?: offsets[prefix1]
            ?: 0L

        return readSliceFromOffset(dictFile, startOffset, q, limit)
    }

    internal fun readSliceFromOffset(
        dictFile: File,
        startOffset: Long,
        queryLower: String,
        limit: Int,
    ): List<DictionaryEntry> {
        val exactAndPrefix = mutableListOf<Pair<DictionaryEntry, Int>>()
        val prefix1 = queryLower.take(1)
        try {
            RandomAccessFile(dictFile, "r").use { raf ->
                val safeOffset = startOffset.coerceIn(0L, raf.length())
                raf.seek(safeOffset)
                var scanned = 0
                while (scanned < MAX_SCAN_LINES_PER_QUERY) {
                    val rawLine = raf.readLine() ?: break
                    scanned++
                    val line = String(rawLine.toByteArray(Charsets.ISO_8859_1), StandardCharsets.UTF_8)
                    val entry = parseTsvLine(line) ?: continue
                    val w = entry.wordLower

                    if (queryLower.isEmpty()) {
                        exactAndPrefix.add(entry to (100 - scanned))
                        if (exactAndPrefix.size >= limit) break
                        continue
                    }

                    if (prefix1.isNotEmpty() && w.isNotEmpty() && w.take(1) > prefix1 && scanned > 60) {
                        break
                    }

                    val score = when {
                        w == queryLower -> 5000
                        w.startsWith(queryLower) -> 2500 - (w.length - queryLower.length).coerceIn(0, 200)
                        w.contains(queryLower) -> 900 - w.indexOf(queryLower).coerceIn(0, 100)
                        else -> 0
                    }
                    if (score > 0) {
                        exactAndPrefix.add(entry to score)
                        if (exactAndPrefix.count { it.second >= 2300 } >= limit * 2) {
                            break
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return exactAndPrefix
            .sortedWith(compareByDescending<Pair<DictionaryEntry, Int>> { it.second }.thenBy { it.first.wordLower.length })
            .take(limit)
            .map { it.first }
    }

    private fun parseTsvLine(line: String): DictionaryEntry? {
        if (line.isBlank()) return null
        val parts = line.split('\t')
        return when {
            parts.size >= 3 -> DictionaryEntry(
                word = parts[0].trim(),
                partOfSpeech = parts[1].trim().ifEmpty { "def" },
                definition = parts[2].trim(),
                synonyms = parts.getOrNull(3)?.trim().orEmpty(),
                example = parts.getOrNull(4)?.trim().orEmpty(),
            )
            parts.size == 2 -> DictionaryEntry(
                word = parts[0].trim(),
                partOfSpeech = "def",
                definition = parts[1].trim(),
            )
            else -> null
        }
    }

    private fun loadOrBuildIndexMap(context: Context, dictFile: File): Map<String, Long> {
        cachedPrefixOffsets?.let { return it }
        val idxFile = getIdxFile(context)
        if (idxFile.exists() && idxFile.length() > 0L) {
            val map = mutableMapOf<String, Long>()
            runCatching {
                idxFile.forEachLine(StandardCharsets.UTF_8) { line ->
                    val sep = line.indexOf('\t')
                    if (sep > 0) {
                        val key = line.substring(0, sep)
                        val offset = line.substring(sep + 1).toLongOrNull()
                        if (offset != null) map[key] = offset
                    }
                }
            }
            if (map.isNotEmpty()) {
                cachedPrefixOffsets = map
                return map
            }
        }
        val rebuilt = buildByteOffsetIndex(dictFile, idxFile)
        cachedPrefixOffsets = rebuilt
        return rebuilt
    }

    internal fun buildByteOffsetIndex(dictFile: File, idxFile: File): Map<String, Long> {
        val offsets = LinkedHashMap<String, Long>()
        try {
            RandomAccessFile(dictFile, "r").use { raf ->
                var lineStartOffset = 0L
                while (true) {
                    val rawLine = raf.readLine() ?: break
                    val nextOffset = raf.filePointer
                    val line = String(rawLine.toByteArray(Charsets.ISO_8859_1), StandardCharsets.UTF_8)
                    val tabIdx = line.indexOf('\t')
                    if (tabIdx > 0) {
                        val word = line.substring(0, tabIdx).trim().lowercase()
                        if (word.isNotEmpty()) {
                            val p1 = word.take(1)
                            if (p1 !in offsets) offsets[p1] = lineStartOffset
                            if (word.length >= 2) {
                                val p2 = word.take(2)
                                if (p2 !in offsets) offsets[p2] = lineStartOffset
                            }
                        }
                    }
                    lineStartOffset = nextOffset
                }
            }
            val tmpIdx = File(idxFile.parentFile, "${idxFile.name}.tmp")
            BufferedWriter(OutputStreamWriter(FileOutputStream(tmpIdx), StandardCharsets.UTF_8)).use { out ->
                for ((k, v) in offsets) {
                    out.write("$k\t$v\n")
                }
            }
            if (!tmpIdx.renameTo(idxFile)) {
                tmpIdx.copyTo(idxFile, overwrite = true)
                tmpIdx.delete()
            }
        } catch (_: Exception) {
        }
        return offsets
    }

    private fun importFromStream(context: Context, rawStream: InputStream, nameHint: String): Int {
        val buffered = BufferedInputStream(rawStream)
        buffered.mark(4)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()

        val isGzip = (b0 == 0x1f && b1 == 0x8b) || nameHint.lowercase().endsWith(".gz")
        val effectiveStream = if (isGzip) GZIPInputStream(buffered) else buffered
        val reader = BufferedReader(InputStreamReader(effectiveStream, StandardCharsets.UTF_8))

        reader.mark(2048)
        val previewChars = CharArray(1024)
        val readCount = reader.read(previewChars)
        reader.reset()
        val head = if (readCount > 0) String(previewChars, 0, readCount).trimStart() else ""

        val parsedEntries = when {
            head.startsWith("{") || head.startsWith("[") -> parseJsonDictionaryStreaming(reader)
            else -> parseDelimitedDictionary(reader)
        }

        if (parsedEntries.isEmpty()) {
            throw IllegalArgumentException("! no valid dictionary definitions found in file")
        }

        val sorted = parsedEntries
            .distinctBy { "${it.wordLower}\t${it.partOfSpeech}\t${it.definition.take(40)}" }
            .sortedBy { it.wordLower }

        val dictFile = getDictFile(context)
        val idxFile = getIdxFile(context)
        val tmpDict = File(dictFile.parentFile, "${dictFile.name}.tmp")
        var writtenCount = 0
        BufferedWriter(OutputStreamWriter(FileOutputStream(tmpDict), StandardCharsets.UTF_8)).use { writer ->
            for (item in sorted) {
                val cleanWord = item.word.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
                val cleanPos = item.partOfSpeech.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim().ifEmpty { "def" }
                val cleanDef = item.definition.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
                val cleanSyn = item.synonyms.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
                val cleanEx = item.example.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
                if (cleanWord.isNotEmpty() && cleanDef.isNotEmpty()) {
                    writer.write("$cleanWord\t$cleanPos\t$cleanDef\t$cleanSyn\t$cleanEx\n")
                    writtenCount++
                }
            }
        }
        if (!tmpDict.renameTo(dictFile)) {
            tmpDict.copyTo(dictFile, overwrite = true)
            tmpDict.delete()
        }
        cachedPrefixOffsets = buildByteOffsetIndex(dictFile, idxFile)
        return writtenCount
    }

    private fun parseDelimitedDictionary(reader: BufferedReader): List<DictionaryEntry> {
        val out = mutableListOf<DictionaryEntry>()
        reader.forEachLine { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachLine

            if (line.contains('\t')) {
                val parts = line.split('\t')
                if (parts.size >= 3) {
                    val w = parts[0].trim().trim('"')
                    val pos = parts[1].trim().trim('"').ifEmpty { "def" }
                    val def = parts[2].trim().trim('"')
                    val syn = parts.getOrNull(3)?.trim()?.trim('"').orEmpty()
                    val ex = parts.getOrNull(4)?.trim()?.trim('"').orEmpty()
                    if (w.isNotEmpty() && def.isNotEmpty() && !w.equals("word", ignoreCase = true)) {
                        out.add(DictionaryEntry(w, pos, def, syn, ex))
                    }
                } else if (parts.size == 2) {
                    val w = parts[0].trim().trim('"')
                    val def = parts[1].trim().trim('"')
                    if (w.isNotEmpty() && def.isNotEmpty() && !w.equals("word", ignoreCase = true)) {
                        out.add(DictionaryEntry(w, "def", def))
                    }
                }
            } else if (line.contains(',')) {
                val cols = parseCsvRow(line)
                if (cols.size >= 3) {
                    val w = cols[0].trim()
                    val pos = cols[1].trim().ifEmpty { "def" }
                    val def = cols.drop(2).joinToString(", ").trim()
                    if (w.isNotEmpty() && def.isNotEmpty() && !w.equals("word", ignoreCase = true)) {
                        out.add(DictionaryEntry(w, pos, def))
                    }
                } else if (cols.size == 2) {
                    val w = cols[0].trim()
                    val def = cols[1].trim()
                    if (w.isNotEmpty() && def.isNotEmpty() && !w.equals("word", ignoreCase = true)) {
                        out.add(DictionaryEntry(w, "def", def))
                    }
                }
            }
        }
        return out
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    private fun JsonReader.nextSafeString(): String = when (peek()) {
        JsonToken.STRING, JsonToken.NUMBER -> nextString().trim()
        JsonToken.BOOLEAN -> nextBoolean().toString()
        else -> {
            skipValue()
            ""
        }
    }

    private fun parseJsonDictionaryStreaming(reader: BufferedReader): List<DictionaryEntry> {
        val out = mutableListOf<DictionaryEntry>()
        try {
            val jr = JsonReader(reader).apply { isLenient = true }
            when (jr.peek()) {
                JsonToken.BEGIN_ARRAY -> {
                    jr.beginArray()
                    while (jr.hasNext()) {
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
                            jr.skipValue()
                            continue
                        }
                        var w = ""
                        var pos = "def"
                        var def = ""
                        jr.beginObject()
                        while (jr.hasNext()) {
                            when (jr.nextName()) {
                                "word" -> w = jr.nextSafeString()
                                "type", "pos" -> {
                                    val v = jr.nextSafeString()
                                    if (v.isNotEmpty()) pos = v
                                }
                                "description", "definition", "meaning" -> {
                                    val v = jr.nextSafeString()
                                    if (def.isEmpty() && v.isNotEmpty()) def = v
                                }
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()
                        if (w.isNotEmpty() && def.isNotEmpty()) {
                            out.add(DictionaryEntry(w, pos, def))
                        }
                    }
                    jr.endArray()
                }
                JsonToken.BEGIN_OBJECT -> {
                    jr.beginObject()
                    while (jr.hasNext()) {
                        val key = jr.nextName()
                        when (jr.peek()) {
                            JsonToken.STRING -> {
                                val cleanDef = jr.nextString().trim()
                                if (key.isNotBlank() && cleanDef.isNotEmpty()) {
                                    out.add(DictionaryEntry(key.trim(), "def", cleanDef.take(500)))
                                }
                            }
                            JsonToken.BEGIN_OBJECT -> {
                                var word = key.trim()
                                var fallbackDef = ""
                                val meaningsCollected = mutableListOf<DictionaryEntry>()
                                jr.beginObject()
                                while (jr.hasNext()) {
                                    when (jr.nextName()) {
                                        "word" -> {
                                            val v = jr.nextSafeString()
                                            if (v.isNotEmpty()) word = v
                                        }
                                        "definition", "meaning" -> {
                                            val v = jr.nextSafeString()
                                            if (fallbackDef.isEmpty() && v.isNotEmpty()) fallbackDef = v
                                        }
                                        "meanings" -> {
                                            if (jr.peek() == JsonToken.BEGIN_ARRAY) {
                                                jr.beginArray()
                                                while (jr.hasNext()) {
                                                    if (jr.peek() != JsonToken.BEGIN_OBJECT || meaningsCollected.size >= 3) {
                                                        jr.skipValue()
                                                        continue
                                                    }
                                                    var pos = "def"
                                                    var mDef = ""
                                                    var ex = ""
                                                    val syns = mutableListOf<String>()
                                                    jr.beginObject()
                                                    while (jr.hasNext()) {
                                                        when (jr.nextName()) {
                                                            "speech_part" -> {
                                                                val v = jr.nextSafeString()
                                                                if (v.isNotEmpty()) pos = v
                                                            }
                                                            "def" -> mDef = jr.nextSafeString()
                                                            "example" -> ex = jr.nextSafeString()
                                                            "synonyms" -> {
                                                                if (jr.peek() == JsonToken.BEGIN_ARRAY) {
                                                                    jr.beginArray()
                                                                    while (jr.hasNext()) {
                                                                        if (syns.size < 5) {
                                                                            val s = jr.nextSafeString()
                                                                            if (s.isNotEmpty()) syns.add(s)
                                                                        } else {
                                                                            jr.skipValue()
                                                                        }
                                                                    }
                                                                    jr.endArray()
                                                                } else {
                                                                    jr.skipValue()
                                                                }
                                                            }
                                                            else -> jr.skipValue()
                                                        }
                                                    }
                                                    jr.endObject()
                                                    if (mDef.isNotEmpty()) {
                                                        meaningsCollected.add(
                                                            DictionaryEntry(word, pos, mDef, syns.joinToString(", "), ex)
                                                        )
                                                    }
                                                }
                                                jr.endArray()
                                            } else {
                                                jr.skipValue()
                                            }
                                        }
                                        else -> jr.skipValue()
                                    }
                                }
                                jr.endObject()
                                if (meaningsCollected.isNotEmpty()) {
                                    meaningsCollected.forEach { m ->
                                        if (word.isNotEmpty()) out.add(m.copy(word = word))
                                    }
                                } else if (word.isNotEmpty() && fallbackDef.isNotEmpty()) {
                                    out.add(DictionaryEntry(word, "def", fallbackDef))
                                }
                            }
                            else -> jr.skipValue()
                        }
                    }
                    jr.endObject()
                }
                else -> Unit
            }
        } catch (_: Exception) {
        }
        return out
    }
}
