package com.sujan.pipe.domain

import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
object FuzzyMatcher {

    fun normalizeForSearch(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        var lastWasSpace = true
        for (ch in raw) {
            val lower = ch.lowercaseChar()
            when {
                lower in 'a'..'z' || lower in '0'..'9' || ch.isLetterOrDigit() -> {
                    sb.append(lower)
                    lastWasSpace = false
                }
                ch == ' ' || ch == '-' || ch == '_' || ch == '.' || ch == '/' ||
                    ch == '(' || ch == ')' || ch == '[' || ch == ']' || ch == ':' -> {
                    if (!lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    fun scorePreLowered(
        q: String,
        c: String,
        preNormQ: String? = null,
        preNormC: String? = null,
    ): Int {
        if (q.isEmpty()) return 1
        if (c.isEmpty()) return 0

        if (c == q) return 1000
        if (c.startsWith(q)) return 900 - (c.length - q.length).coerceAtMost(80)

        val wordMatch = checkWordBoundaryMatch(q, c)
        if (wordMatch > 0) return wordMatch

        val subIdx = c.indexOf(q)
        if (subIdx >= 0) return 680 - subIdx.coerceAtMost(60)

        val normQ = preNormQ ?: normalizeForSearch(q)
        val normC = preNormC ?: normalizeForSearch(c)
        if (normQ.isNotEmpty() && normC.isNotEmpty()) {
            if (normC == normQ) return 960
            if (normC.startsWith(normQ)) return 870 - (normC.length - normQ.length).coerceAtMost(70)
            val normWord = checkWordBoundaryMatch(normQ, normC)
            if (normWord > 0) return normWord
            val normSub = normC.indexOf(normQ)
            if (normSub >= 0) return 650 - normSub.coerceAtMost(50)

            if (normQ.indexOf(' ') >= 0) {
                val multiScore = scoreMultiWordTokens(normQ, normC)
                if (multiScore > 0) return multiScore
            }
        }

        val hasSpace = q.indexOf(' ') >= 0
        if (hasSpace) {
            return scoreMultiWordTokens(q, c)
        }

        return scoreSingleTokenSubsequence(q, c)
    }

    fun score(query: String, candidate: String): Int {
        val q = query.trim().lowercase()
        val c = candidate.trim().lowercase()
        return scorePreLowered(q, c)
    }

    fun findMatchedIndices(text: String, rawFilterQuery: String): BooleanArray {
        val mask = BooleanArray(text.length)
        if (text.isEmpty()) return mask
        val cleanQuery = rawFilterQuery.trim().removePrefix("#").lowercase()
        if (cleanQuery.isEmpty()) return mask

        val lowerText = text.lowercase()
        val tokens = cleanQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return mask

        for (token in tokens) {
            val tLen = token.length
            if (tLen > lowerText.length) continue

            var wbStart = -1
            var i = 0
            while (i <= lowerText.length - tLen) {
                if (i == 0 || isWordSep(lowerText[i - 1])) {
                    if (lowerText.regionMatches(i, token, 0, tLen, ignoreCase = false)) {
                        wbStart = i
                        break
                    }
                }
                i++
            }
            if (wbStart >= 0) {
                for (k in wbStart until (wbStart + tLen)) {
                    mask[k] = true
                }
                continue
            }

            val subIdx = lowerText.indexOf(token)
            if (subIdx >= 0) {
                for (k in subIdx until (subIdx + tLen)) {
                    mask[k] = true
                }
                continue
            }

            if (tLen >= 2 && scoreSingleTokenSubsequence(token, lowerText) > 0) {
                var qIdx = 0
                for (cIdx in lowerText.indices) {
                    if (qIdx < tLen && lowerText[cIdx] == token[qIdx]) {
                        mask[cIdx] = true
                        qIdx++
                        if (qIdx == tLen) break
                    }
                }
            }
        }
        return mask
    }

    private fun isWordSep(ch: Char): Boolean =
        ch == ' ' || ch == '_' || ch == '-' || ch == '.' || ch == '/' || ch == '(' || ch == ')' || ch == ':'

    private fun checkWordBoundaryMatch(q: String, c: String): Int {
        val qLen = q.length
        val cLen = c.length
        if (qLen > cLen) return 0
        var i = 0
        while (i <= cLen - qLen) {
            if (i == 0 || isWordSep(c[i - 1])) {
                if (c.regionMatches(i, q, 0, qLen, ignoreCase = false)) {
                    val endIdx = i + qLen
                    return if (endIdx == cLen || isWordSep(c[endIdx])) 820 else 750
                }
            }
            i++
        }
        return 0
    }

    private fun scoreMultiWordTokens(q: String, c: String): Int {
        var total = 0
        var count = 0
        var start = 0
        val len = q.length
        while (start < len) {
            while (start < len && q[start] == ' ') start++
            if (start >= len) break
            var end = start
            while (end < len && q[end] != ' ') end++
            val token = q.substring(start, end)
            val s = scoreSingleWordInMulti(token, c)
            if (s <= 0) return 0
            total += s
            count++
            start = end
        }
        return if (count > 0) total / count else 0
    }

    private fun scoreSingleWordInMulti(token: String, c: String): Int {
        if (c == token) return 950
        if (c.startsWith(token)) return 860
        val wb = checkWordBoundaryMatch(token, c)
        if (wb > 0) return wb
        val sub = c.indexOf(token)
        if (sub >= 0) return 640 - sub.coerceAtMost(50)
        return scoreSingleTokenSubsequence(token, c)
    }

    private fun scoreSingleTokenSubsequence(q: String, c: String): Int {
        val qLen = q.length
        val cLen = c.length
        if (qLen < 2 || qLen > cLen) return 0
        val firstPos = c.indexOf(q[0])
        if (firstPos < 0 || cLen - firstPos < qLen) return 0

        var qIdx = 0
        var consecutive = 0
        var maxConsecutive = 0
        var boundaryHits = 0
        var bonus = 0
        var lastMatchIdx = -1

        for (cIdx in firstPos until cLen) {
            if (qIdx < qLen && c[cIdx] == q[qIdx]) {
                consecutive++
                if (consecutive > maxConsecutive) maxConsecutive = consecutive
                bonus += consecutive * 18
                if (cIdx == 0 || isWordSep(c[cIdx - 1])) {
                    boundaryHits++
                    bonus += 30
                }
                lastMatchIdx = cIdx
                qIdx++
                if (qIdx == qLen) break
            } else {
                consecutive = 0
            }
        }
        if (qIdx < qLen) return 0
        val span = (lastMatchIdx - firstPos + 1).coerceAtLeast(qLen)
        if (maxConsecutive < 2 && boundaryHits < qLen) return 0
        if (span > qLen * 3 + 4 && boundaryHits < 2) return 0

        val compactness = (160 - (span - qLen) * 12).coerceIn(10, 160)
        val startPenalty = (firstPos * 4).coerceAtMost(60)
        return (140 + bonus + compactness - startPenalty).coerceAtLeast(1)
    }

    fun scoreContact(rawQuery: String, item: ContactItem, preNormQ: String? = null): Int {
        val clean = rawQuery.trim().lowercase()
        if (clean.isEmpty()) return 100
        val nameScore = scorePreLowered(clean, item.nameLower, preNormQ = preNormQ, preNormC = item.nameNormalized)
        val qDigits = clean.filter { it.isDigit() }
        val phoneScore = if (qDigits.isNotEmpty()) {
            maxOf(
                scorePreLowered(qDigits, item.cleanPhone, preNormQ = qDigits, preNormC = item.cleanPhone),
                scorePreLowered(clean, item.phoneNumber.lowercase(), preNormQ = preNormQ),
            )
        } else 0
        return maxOf(nameScore, phoneScore)
    }

    fun filterContacts(query: String, contacts: List<ContactItem>, limit: Int = 10): List<ContactItem> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return contacts.take(limit)
        return contacts
            .mapNotNull { item ->
                val best = scoreContact(clean, item)
                if (best > 0) item to best else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun scoreBookmark(rawQuery: String, bm: PipeBookmark): Int {
        val clean = rawQuery.trim().lowercase().removePrefix("#")
        if (clean.isEmpty()) return 200
        val aliasLower = bm.alias.lowercase()
        val titleLower = bm.title.lowercase()
        val combinedDisplay = if (aliasLower.isNotEmpty()) "$titleLower ($aliasLower)" else titleLower
        val aliasScore = when {
            aliasLower == clean -> 2200
            aliasLower.startsWith(clean) -> 950
            else -> scorePreLowered(clean, aliasLower)
        }
        val titleScore = scorePreLowered(clean, titleLower)
        val displayScore = scorePreLowered(clean, combinedDisplay)
        val pathScore = scorePreLowered(clean, bm.target.substringAfterLast('/').lowercase())
        val tagScore = if (bm.tagsLower.isNotEmpty()) scorePreLowered(clean, bm.tagsLower) + 80 else 0
        return maxOf(aliasScore, titleScore, displayScore, pathScore, tagScore)
    }

    fun filterBookmarks(query: String, bookmarks: List<PipeBookmark>, limit: Int = 10): List<PipeBookmark> {
        val clean = query.trim()
        if (clean.isEmpty()) return bookmarks.take(limit)
        return bookmarks
            .mapNotNull { bm ->
                val best = scoreBookmark(clean, bm)
                if (best > 0) bm to best else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun scoreFileItemPreLowered(
        cleanLowerQuery: String,
        item: LocalFileItem,
        preNormQ: String? = null,
    ): Int {
        if (cleanLowerQuery.isEmpty()) return if (item.isDirectory) 220 else 100
        val normQ = preNormQ ?: normalizeForSearch(cleanLowerQuery)
        val nameScore = scorePreLowered(cleanLowerQuery, item.nameLower, preNormQ = normQ, preNormC = item.nameNormalized)
        val parentScore = scorePreLowered(cleanLowerQuery, item.parentLower, preNormQ = normQ, preNormC = item.parentNormalized)
        val effectiveParentScore = if (parentScore >= 600) (parentScore - 80).coerceAtLeast(150) else 0
        val combinedScore = if (cleanLowerQuery.indexOf(' ') >= 0 || cleanLowerQuery.indexOf('/') >= 0) {
            scorePreLowered(
                cleanLowerQuery,
                "${item.parentLower}/${item.nameLower}",
                preNormQ = normQ,
                preNormC = "${item.parentNormalized} ${item.nameNormalized}".trim(),
            )
        } else 0
        val best = maxOf(nameScore, effectiveParentScore, combinedScore)
        if (best <= 0) return 0
        val dirBonus = if (item.isDirectory && nameScore > 0) 90 else 0
        return best + dirBonus
    }

    fun scoreFileItem(query: String, item: LocalFileItem): Int =
        scoreFileItemPreLowered(query.trim().lowercase(), item)

    fun filterFiles(query: String, files: List<LocalFileItem>, limit: Int = 10): List<LocalFileItem> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) {
            return files.sortedByDescending { it.isDirectory }.take(limit)
        }
        return files
            .mapNotNull { f ->
                val s = scoreFileItemPreLowered(clean, f)
                if (s > 0) f to s else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}

