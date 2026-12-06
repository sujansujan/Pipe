package com.sujan.pipe.domain

object TimerAlarmParser {

    private val WHITESPACE_REGEX = Regex("\\s+")
    fun parseDurationTimer(rawArgs: String): Pair<Int, String>? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null

        val unitRegex = Regex("^(?:(\\d+(?:\\.\\d+)?)\\s*(?:h|hr|hrs|hour|hours))?\\s*(?:(\\d+(?:\\.\\d+)?)\\s*(?:m|min|mins|minute|minutes))?\\s*(?:(\\d+)\\s*(?:s|sec|secs|second|seconds))?(?:\\s+(.*))?$", RegexOption.IGNORE_CASE)
        val m = unitRegex.find(trimmed)
        if (m != null) {
            val hStr = m.groupValues[1]
            val mStr = m.groupValues[2]
            val sStr = m.groupValues[3]
            val label = m.groupValues[4].trim()
            if (hStr.isNotEmpty() || mStr.isNotEmpty() || sStr.isNotEmpty()) {
                val hours = hStr.toDoubleOrNull() ?: 0.0
                val mins = mStr.toDoubleOrNull() ?: 0.0
                val secs = sStr.toIntOrNull() ?: 0
                val totalSecs = (hours * 3600.0 + mins * 60.0 + secs).toInt()
                if (totalSecs > 0) return totalSecs to label
            }
        }

        val tokens = trimmed.split(WHITESPACE_REGEX, limit = 2)
        val firstNum = tokens[0].toDoubleOrNull()
        if (firstNum != null && firstNum > 0) {
            val totalSecs = (firstNum * 60.0).toInt().coerceAtLeast(1)
            val label = if (tokens.size > 1) tokens[1].trim() else ""
            return totalSecs to label
        }
        return null
    }

    fun formatDurationSummary(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return buildList {
            if (h > 0) add("${h}h")
            if (m > 0) add("${m}m")
            if (s > 0 || isEmpty()) add("${s}s")
        }.joinToString(" ")
    }

    /**
     * Feature #10: Parses alarm time input such as `06:30`, `6:30am`, `6:30 pm`, `18:45`, `7am` + optional label.
     */
    fun parseAlarmTime(rawArgs: String): Triple<Int, Int, String>? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null
        val regex = Regex("^(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?(?:\\s+(.*))?$", RegexOption.IGNORE_CASE)
        val match = regex.find(trimmed) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val rawMin = if (match.groupValues[2].isNotEmpty()) match.groupValues[2].toIntOrNull() ?: return null else 0
        val amPm = match.groupValues[3].lowercase()
        val label = match.groupValues[4].trim()

        if (rawMin !in 0..59) return null
        val hour24 = when (amPm) {
            "am" -> {
                if (rawHour !in 1..12) return null
                if (rawHour == 12) 0 else rawHour
            }
            "pm" -> {
                if (rawHour !in 1..12) return null
                if (rawHour == 12) 12 else rawHour + 12
            }
            else -> {
                if (rawHour !in 0..23) return null
                rawHour
            }
        }
        return Triple(hour24, rawMin, label)
    }

    fun formatAlarmTime(hour24: Int, minute: Int): String {
        val h24 = String.format(java.util.Locale.US, "%02d:%02d", hour24, minute)
        val period = if (hour24 < 12) "AM" else "PM"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val mStr = String.format(java.util.Locale.US, "%02d", minute)
        return "$h24 ($h12:$mStr $period)"
    }

}
