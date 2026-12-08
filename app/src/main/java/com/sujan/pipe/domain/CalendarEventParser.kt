package com.sujan.pipe.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ParsedCalendarEvent(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val location: String = "",
    val formattedWhen: String,
    val rawInput: String,
    val hasExplicitDate: Boolean = true,
    val hasExplicitTime: Boolean = true,
) {
    fun summaryLine(): String {
        val loc = if (location.isNotBlank()) " @ $location" else ""
        return "$title — $formattedWhen$loc"
    }

    fun withAllDayToggled(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ParsedCalendarEvent {
        val nextAllDay = !isAllDay
        val startCal = Calendar.getInstance(timeZone).apply { timeInMillis = startMillis }
        val endCal = Calendar.getInstance(timeZone).apply { timeInMillis = endMillis }
        if (nextAllDay) {
            startCal.set(Calendar.HOUR_OF_DAY, 0)
            startCal.set(Calendar.MINUTE, 0)
            startCal.set(Calendar.SECOND, 0)
            startCal.set(Calendar.MILLISECOND, 0)
            endCal.timeInMillis = startCal.timeInMillis
            endCal.add(Calendar.DAY_OF_YEAR, 1)
        } else {
            startCal.set(Calendar.HOUR_OF_DAY, 9)
            startCal.set(Calendar.MINUTE, 0)
            startCal.set(Calendar.SECOND, 0)
            startCal.set(Calendar.MILLISECOND, 0)
            endCal.timeInMillis = startCal.timeInMillis + 60L * 60_000L
        }
        return copy(
            startMillis = startCal.timeInMillis,
            endMillis = endCal.timeInMillis,
            isAllDay = nextAllDay,
            formattedWhen = CalendarEventParser.formatWhen(
                startMillis = startCal.timeInMillis,
                endMillis = endCal.timeInMillis,
                isAllDay = nextAllDay,
                nowMs = nowMs,
                timeZone = timeZone,
            ),
        )
    }
}

/**
 * Zero-bloat, fully offline natural-language calendar event parser.
 *
 * Supports:
 * - Relative dates: today, tomorrow/tmr/tmrw, day after tomorrow, next week, in N days/weeks
 * - Weekdays: mon..sun, monday..sunday, this <day>, next <day>
 * - Calendar dates: dec 25, 25 dec, december 25th, 2026-12-25, 12/25
 * - Times & ranges: 9 am, 9am, 9:30pm, 14:30, noon, midnight, at 9, 9am-11am, 2 to 3:30pm
 * - Durations: for 30m, for 2h, for 1h30m, for 45 min (default 60 min)
 * - Location: `@ <place>`
 */
object CalendarEventParser {

    private data class ParsedTime(val hour24: Int, val minute: Int)
    private data class ParsedDate(
        val year: Int,
        val month0: Int, // Calendar.JANUARY..DECEMBER
        val dayOfMonth: Int,
        val isBareWeekday: Boolean = false,
    )

    private val MONTH_MAP: Map<String, Int> = mapOf(
        "jan" to Calendar.JANUARY, "january" to Calendar.JANUARY,
        "feb" to Calendar.FEBRUARY, "february" to Calendar.FEBRUARY,
        "mar" to Calendar.MARCH, "march" to Calendar.MARCH,
        "apr" to Calendar.APRIL, "april" to Calendar.APRIL,
        "may" to Calendar.MAY,
        "jun" to Calendar.JUNE, "june" to Calendar.JUNE,
        "jul" to Calendar.JULY, "july" to Calendar.JULY,
        "aug" to Calendar.AUGUST, "august" to Calendar.AUGUST,
        "sep" to Calendar.SEPTEMBER, "sept" to Calendar.SEPTEMBER, "september" to Calendar.SEPTEMBER,
        "oct" to Calendar.OCTOBER, "october" to Calendar.OCTOBER,
        "nov" to Calendar.NOVEMBER, "november" to Calendar.NOVEMBER,
        "dec" to Calendar.DECEMBER, "december" to Calendar.DECEMBER,
    )

    private val WEEKDAY_MAP: Map<String, Int> = mapOf(
        "sun" to Calendar.SUNDAY, "sunday" to Calendar.SUNDAY,
        "mon" to Calendar.MONDAY, "monday" to Calendar.MONDAY,
        "tue" to Calendar.TUESDAY, "tues" to Calendar.TUESDAY, "tuesday" to Calendar.TUESDAY,
        "wed" to Calendar.WEDNESDAY, "weds" to Calendar.WEDNESDAY, "wednesday" to Calendar.WEDNESDAY,
        "thu" to Calendar.THURSDAY, "thur" to Calendar.THURSDAY, "thurs" to Calendar.THURSDAY, "thursday" to Calendar.THURSDAY,
        "fri" to Calendar.FRIDAY, "friday" to Calendar.FRIDAY,
        "sat" to Calendar.SATURDAY, "saturday" to Calendar.SATURDAY,
    )

    private val MONTH_NAMES_PATTERN = MONTH_MAP.keys.sortedByDescending { it.length }.joinToString("|")
    private val WEEKDAY_NAMES_PATTERN = WEEKDAY_MAP.keys.sortedByDescending { it.length }.joinToString("|")

    // Location: `@ <location>` near end (must not be email like user@host)
    private val LOCATION_REGEX = Regex("""(?:^|\s)@\s+(.+?)$""")

    // Duration: `for 1h30m`, `for 45m`, `for 2 hours`, `for 30 mins`
    private val DURATION_REGEX = Regex(
        """(?i)(?:^|\s)for\s+(?:(\d{1,2})\s*(?:h|hr|hrs|hour|hours)(?:\s*(\d{1,2})\s*(?:m|min|mins|minute|minutes))?|(\d{1,3})\s*(?:m|min|mins|minute|minutes))(?=\s|$|[,.])"""
    )

    // Time range: `9am-11am`, `9:30 am - 11:00 am`, `2 to 3:30pm`, `14:00-15:30`, `from 9am to 11am`
    private val TIME_RANGE_REGEX = Regex(
        """(?i)(?:^|\s)(?:(?:from|at)\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?\s*(?:-|–|—|to)\s*(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?(?=\s|$|[,.])"""
    )

    // Single time with am/pm: `9 am`, `9:30pm`, `at 9am`
    private val TIME_AMPM_REGEX = Regex(
        """(?i)(?:^|\s)(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)(?=\s|$|[,.])"""
    )

    // 24-hour time with colon: `14:30`, `at 09:15`
    private val TIME_24H_REGEX = Regex(
        """(?i)(?:^|\s)(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)(?=\s|$|[,.])"""
    )

    // Named times: `at noon`, `noon`, `midnight`
    private val TIME_NAMED_REGEX = Regex(
        """(?i)(?:^|\s)(?:at\s+)?(noon|midnight)(?=\s|$|[,.])"""
    )

    // Bare `at <hour>` without am/pm: `at 9`, `at 14`
    private val TIME_AT_HOUR_REGEX = Regex(
        """(?i)(?:^|\s)at\s+(\d{1,2})(?=\s|$|[,.])"""
    )

    // Relative dates
    private val DATE_DAY_AFTER_TOMORROW = Regex("""(?i)(?:^|\s)(?:on\s+)?day\s+after\s+tomorrow(?=\s|$|[,.])""")
    private val DATE_TODAY_TOMORROW = Regex("""(?i)(?:^|\s)(?:on\s+)?(today|tonight|tomorrow|tmrw|tmr)(?=\s|$|[,.])""")
    private val DATE_NEXT_WEEK = Regex("""(?i)(?:^|\s)(?:on\s+)?next\s+week(?=\s|$|[,.])""")
    private val DATE_IN_OFFSET = Regex("""(?i)(?:^|\s)in\s+(\d{1,3})\s+(day|days|week|weeks)(?=\s|$|[,.])""")

    // ISO date `2026-12-25`
    private val DATE_ISO_REGEX = Regex("""(?i)(?:^|\s)(?:on\s+)?(20\d{2})-(\d{1,2})-(\d{1,2})(?=\s|$|[,.])""")

    // Numeric slash date `12/25` or `12/25/2026`
    private val DATE_SLASH_REGEX = Regex("""(?i)(?:^|\s)(?:on\s+)?(\d{1,2})/(\d{1,2})(?:/(20\d{2}))?(?=\s|$|[,.])""")

    // Month + Day: `dec 25`, `december 25th`, `on mar 3`
    private val DATE_MONTH_DAY_REGEX = Regex(
        """(?i)(?:^|\s)(?:on\s+)?($MONTH_NAMES_PATTERN)\s+(\d{1,2})(?:st|nd|rd|th)?(?:,?\s*(20\d{2}))?(?=\s|$|[,.])"""
    )

    // Day + Month: `25 dec`, `25th december`
    private val DATE_DAY_MONTH_REGEX = Regex(
        """(?i)(?:^|\s)(?:on\s+)?(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?($MONTH_NAMES_PATTERN)(?:,?\s*(20\d{2}))?(?=\s|$|[,.])"""
    )

    // Weekday: `next fri`, `this saturday`, `on monday`, `fri`
    private val DATE_WEEKDAY_REGEX = Regex(
        """(?i)(?:^|\s)(?:on\s+)?(next|this)?\s*($WEEKDAY_NAMES_PATTERN)(?=\s|$|[,.])"""
    )

    private val FILLER_TITLE_WORDS = setOf(
        "at", "on", "for", "in", "to", "from", "the", "a", "an", "my", "this", "next", "by",
    )

    /**
     * Explicit `cal <text>` / `ev <text>` / `event <text>` parser.
     * Even if no date/time is written yet (e.g., `cal dentist`), still returns an actionable
     * event scheduled for the next top-of-the-hour so the user can open Calendar right away.
     */
    fun parse(
        rawArgs: String,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ParsedCalendarEvent? {
        val trimmed = rawArgs.trim()
        if (trimmed.isEmpty()) return null
        return parseInternal(
            rawInput = trimmed,
            nowMs = nowMs,
            timeZone = timeZone,
            requireStrongNaturalSignal = false,
        )
    }

    /**
     * Strict auto-detection for `ALL` search mode (no `cal` prefix).
     * Returns a [ParsedCalendarEvent] only when the query unambiguously combines
     * a real event title AND a date/time phrase (e.g. "book club tomorrow at 9 am").
     */
    fun detectNaturalEventInAllMode(
        rawInput: String,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ParsedCalendarEvent? {
        val trimmed = rawInput.trim()
        if (trimmed.length < 6 || !trimmed.contains(' ')) return null
        // Exclude file paths, URLs, file extensions (allow numeric slash date like 12/25 only when no letters around `/`)
        if (trimmed.contains("://") || trimmed.contains('\\')) return null
        if (Regex("""(?i)\.(pdf|txt|doc|docx|xls|xlsx|ppt|pptx|jpg|jpeg|png|mp3|mp4|mkv|zip|apk|json|xml|md|kt|py|js|com|org|net)\b""").containsMatchIn(trimmed)) {
            return null
        }
        return parseInternal(
            rawInput = trimmed,
            nowMs = nowMs,
            timeZone = timeZone,
            requireStrongNaturalSignal = true,
        )
    }

    private fun parseInternal(
        rawInput: String,
        nowMs: Long,
        timeZone: TimeZone,
        requireStrongNaturalSignal: Boolean,
    ): ParsedCalendarEvent? {
        var working = rawInput.trim()

        // 1. Extract `@ location` first (if present)
        var location = ""
        val locMatch = LOCATION_REGEX.find(working)
        if (locMatch != null) {
            val candidateLoc = locMatch.groupValues[1].trim()
            if (candidateLoc.isNotEmpty()) {
                location = candidateLoc
                working = working.removeRange(locMatch.range).trim()
            }
        }

        // 2. Extract duration (`for 45m`, `for 1h30m`, `for 2 hours`)
        var durationMinutes: Int? = null
        val durMatch = DURATION_REGEX.find(working)
        if (durMatch != null) {
            val hours = durMatch.groupValues[1].toIntOrNull()
            val minsAfterHours = durMatch.groupValues[2].toIntOrNull()
            val minsOnly = durMatch.groupValues[3].toIntOrNull()
            val total = when {
                hours != null -> hours * 60 + (minsAfterHours ?: 0)
                minsOnly != null -> minsOnly
                else -> null
            }
            if (total != null && total in 5..1440) {
                durationMinutes = total
                working = removeSpan(working, durMatch.range)
            }
        }

        // 3. Extract time or time range
        var startTime: ParsedTime? = null
        var endTime: ParsedTime? = null
        var hasExplicitTime = false

        val rangeMatch = TIME_RANGE_REGEX.find(working)
        if (rangeMatch != null) {
            val h1Raw = rangeMatch.groupValues[1].toIntOrNull()
            val m1Raw = rangeMatch.groupValues[2].toIntOrNull() ?: 0
            val ap1Raw = normalizeAmPm(rangeMatch.groupValues[3])
            val h2Raw = rangeMatch.groupValues[4].toIntOrNull()
            val m2Raw = rangeMatch.groupValues[5].toIntOrNull() ?: 0
            val ap2Raw = normalizeAmPm(rangeMatch.groupValues[6])
            val hasColon1 = rangeMatch.groupValues[2].isNotEmpty()
            val hasColon2 = rangeMatch.groupValues[5].isNotEmpty()

            // Require at least one am/pm OR colon so "chapter 2 to 3" doesn't match as a time range
            val hasTimeMarker = ap1Raw != null || ap2Raw != null || hasColon1 || hasColon2
            if (hasTimeMarker && h1Raw != null && h2Raw != null && m1Raw in 0..59 && m2Raw in 0..59) {
                val inferredAp1 = ap1Raw ?: inferStartAmPmFromEnd(h1Raw, h2Raw, ap2Raw)
                val t1 = to24Hour(h1Raw, m1Raw, inferredAp1)
                val t2 = to24Hour(h2Raw, m2Raw, ap2Raw)
                if (t1 != null && t2 != null) {
                    startTime = t1
                    endTime = t2
                    hasExplicitTime = true
                    working = removeSpan(working, rangeMatch.range)
                }
            }
        }

        if (!hasExplicitTime) {
            val ampmMatch = TIME_AMPM_REGEX.find(working)
            if (ampmMatch != null) {
                val h = ampmMatch.groupValues[1].toIntOrNull()
                val m = ampmMatch.groupValues[2].toIntOrNull() ?: 0
                val ap = normalizeAmPm(ampmMatch.groupValues[3])
                val parsed = if (h != null && m in 0..59) to24Hour(h, m, ap) else null
                if (parsed != null) {
                    startTime = parsed
                    hasExplicitTime = true
                    working = removeSpan(working, ampmMatch.range)
                }
            }
        }

        if (!hasExplicitTime) {
            val t24Match = TIME_24H_REGEX.find(working)
            if (t24Match != null) {
                val h = t24Match.groupValues[1].toIntOrNull()
                val m = t24Match.groupValues[2].toIntOrNull()
                if (h != null && m != null && h in 0..23 && m in 0..59) {
                    startTime = ParsedTime(h, m)
                    hasExplicitTime = true
                    working = removeSpan(working, t24Match.range)
                }
            }
        }

        if (!hasExplicitTime) {
            val namedMatch = TIME_NAMED_REGEX.find(working)
            if (namedMatch != null) {
                val word = namedMatch.groupValues[1].lowercase(Locale.US)
                startTime = if (word == "noon") ParsedTime(12, 0) else ParsedTime(0, 0)
                hasExplicitTime = true
                working = removeSpan(working, namedMatch.range)
            }
        }

        if (!hasExplicitTime) {
            val atHourMatch = TIME_AT_HOUR_REGEX.find(working)
            if (atHourMatch != null) {
                val h = atHourMatch.groupValues[1].toIntOrNull()
                if (h != null && h in 0..23) {
                    // Heuristic: `at 1..6` without am/pm usually means PM unless 7..23
                    val normalizedH = if (h in 1..6) h + 12 else h
                    startTime = ParsedTime(normalizedH, 0)
                    hasExplicitTime = true
                    working = removeSpan(working, atHourMatch.range)
                }
            }
        }

        // 4. Extract date
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        var parsedDate: ParsedDate? = null
        var hasExplicitDate = false

        // 4a. "day after tomorrow"
        DATE_DAY_AFTER_TOMORROW.find(working)?.let { m ->
            val cal = cloneDate(nowCal).apply { add(Calendar.DAY_OF_YEAR, 2) }
            parsedDate = cal.toParsedDate()
            hasExplicitDate = true
            working = removeSpan(working, m.range)
        }

        // 4b. "today" / "tonight" / "tomorrow" / "tmr" / "tmrw"
        if (!hasExplicitDate) {
            DATE_TODAY_TOMORROW.find(working)?.let { m ->
                val token = m.groupValues[1].lowercase(Locale.US)
                val cal = cloneDate(nowCal)
                when (token) {
                    "tomorrow", "tmr", "tmrw" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                    "tonight" -> {
                        if (!hasExplicitTime) {
                            startTime = ParsedTime(20, 0)
                            hasExplicitTime = true
                        }
                    }
                }
                parsedDate = cal.toParsedDate()
                hasExplicitDate = true
                working = removeSpan(working, m.range)
            }
        }

        // 4c. "next week"
        if (!hasExplicitDate) {
            DATE_NEXT_WEEK.find(working)?.let { m ->
                val cal = cloneDate(nowCal).apply { add(Calendar.DAY_OF_YEAR, 7) }
                parsedDate = cal.toParsedDate()
                hasExplicitDate = true
                working = removeSpan(working, m.range)
            }
        }

        // 4d. "in N days/weeks"
        if (!hasExplicitDate) {
            DATE_IN_OFFSET.find(working)?.let { m ->
                val n = m.groupValues[1].toIntOrNull()
                val unit = m.groupValues[2].lowercase(Locale.US)
                if (n != null && n in 1..365) {
                    val days = if (unit.startsWith("week")) n * 7 else n
                    val cal = cloneDate(nowCal).apply { add(Calendar.DAY_OF_YEAR, days) }
                    parsedDate = cal.toParsedDate()
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 4e. ISO date YYYY-MM-DD
        if (!hasExplicitDate) {
            DATE_ISO_REGEX.find(working)?.let { m ->
                val y = m.groupValues[1].toIntOrNull()
                val mo = m.groupValues[2].toIntOrNull()
                val d = m.groupValues[3].toIntOrNull()
                if (y != null && mo != null && d != null && mo in 1..12 && d in 1..31) {
                    parsedDate = ParsedDate(y, mo - 1, d)
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 4f. Month + Day (`dec 25`, `december 25th`)
        if (!hasExplicitDate) {
            DATE_MONTH_DAY_REGEX.find(working)?.let { m ->
                val mo = MONTH_MAP[m.groupValues[1].lowercase(Locale.US)]
                val d = m.groupValues[2].toIntOrNull()
                val explicitYear = m.groupValues[3].toIntOrNull()
                if (mo != null && d != null && d in 1..31) {
                    parsedDate = resolveMonthDay(nowCal, mo, d, explicitYear)
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 4g. Day + Month (`25 dec`, `25th december`)
        if (!hasExplicitDate) {
            DATE_DAY_MONTH_REGEX.find(working)?.let { m ->
                val d = m.groupValues[1].toIntOrNull()
                val mo = MONTH_MAP[m.groupValues[2].lowercase(Locale.US)]
                val explicitYear = m.groupValues[3].toIntOrNull()
                if (mo != null && d != null && d in 1..31) {
                    parsedDate = resolveMonthDay(nowCal, mo, d, explicitYear)
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 4h. Slash date (`12/25` or `12/25/2026`)
        if (!hasExplicitDate) {
            DATE_SLASH_REGEX.find(working)?.let { m ->
                val mo = m.groupValues[1].toIntOrNull()
                val d = m.groupValues[2].toIntOrNull()
                val explicitYear = m.groupValues[3].toIntOrNull()
                if (mo != null && d != null && mo in 1..12 && d in 1..31) {
                    parsedDate = resolveMonthDay(nowCal, mo - 1, d, explicitYear)
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 4i. Weekday (`next fri`, `this sat`, `fri`, `monday`)
        if (!hasExplicitDate) {
            DATE_WEEKDAY_REGEX.find(working)?.let { m ->
                val modifier = m.groupValues[1].lowercase(Locale.US)
                val wd = WEEKDAY_MAP[m.groupValues[2].lowercase(Locale.US)]
                if (wd != null) {
                    val isBare = modifier.isEmpty()
                    val cal = resolveWeekday(nowCal, wd, forceNextWeek = modifier == "next")
                    parsedDate = cal.toParsedDate(isBareWeekday = isBare)
                    hasExplicitDate = true
                    working = removeSpan(working, m.range)
                }
            }
        }

        // 5. Clean up extracted title
        val cleanTitle = cleanTitle(working)

        // Strict guard for ALL mode auto-detection
        if (requireStrongNaturalSignal) {
            // Must have a meaningful title (not empty, not pure filler, >= 2 letters)
            if (cleanTitle.count { it.isLetter() } < 2) return null
            val titleTokens = cleanTitle.lowercase(Locale.US).split(Regex("\\s+")).filter { it.isNotBlank() }
            if (titleTokens.isEmpty() || titleTokens.all { it in FILLER_TITLE_WORDS }) return null

            // Must have a strong temporal signal:
            // - Either explicit time, OR
            // - Explicit non-bare-weekday date (today, tomorrow, dec 25, next fri, in 3 days, etc.)
            val hasStrongDate = hasExplicitDate && parsedDate?.isBareWeekday == false
            if (!hasExplicitTime && !hasStrongDate) return null

            // If only a bare time without date and without "at"/am/pm/colon, reject (already enforced above)
        }

        val finalTitle = cleanTitle.ifBlank { "New event" }

        // 6. Compute startMillis, endMillis, isAllDay
        val isAllDay = hasExplicitDate && !hasExplicitTime
        val startCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (parsedDate != null) {
            startCal.set(Calendar.YEAR, parsedDate!!.year)
            startCal.set(Calendar.MONTH, parsedDate!!.month0)
            startCal.set(Calendar.DAY_OF_MONTH, parsedDate!!.dayOfMonth)
        }

        val endCal = Calendar.getInstance(timeZone)

        if (isAllDay) {
            startCal.set(Calendar.HOUR_OF_DAY, 0)
            startCal.set(Calendar.MINUTE, 0)
            endCal.timeInMillis = startCal.timeInMillis
            endCal.add(Calendar.DAY_OF_YEAR, 1)
        } else if (startTime != null) {
            startCal.set(Calendar.HOUR_OF_DAY, startTime!!.hour24)
            startCal.set(Calendar.MINUTE, startTime!!.minute)
            // If user gave only a time (no explicit date) and it already passed today, roll forward to tomorrow
            if (!hasExplicitDate && startCal.timeInMillis < nowMs - 5L * 60_000L) {
                startCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            if (endTime != null) {
                endCal.timeInMillis = startCal.timeInMillis
                endCal.set(Calendar.HOUR_OF_DAY, endTime!!.hour24)
                endCal.set(Calendar.MINUTE, endTime!!.minute)
                if (endCal.timeInMillis <= startCal.timeInMillis) {
                    endCal.add(Calendar.DAY_OF_YEAR, 1)
                }
            } else {
                val mins = durationMinutes ?: 60
                endCal.timeInMillis = startCal.timeInMillis + mins * 60_000L
            }
        } else {
            // Explicit `cal <title>` with no date/time: default to next top of hour, 60 min
            startCal.set(Calendar.MINUTE, 0)
            startCal.add(Calendar.HOUR_OF_DAY, 1)
            val mins = durationMinutes ?: 60
            endCal.timeInMillis = startCal.timeInMillis + mins * 60_000L
        }

        val formatted = formatWhen(
            startMillis = startCal.timeInMillis,
            endMillis = endCal.timeInMillis,
            isAllDay = isAllDay,
            nowMs = nowMs,
            timeZone = timeZone,
        )

        return ParsedCalendarEvent(
            title = finalTitle,
            startMillis = startCal.timeInMillis,
            endMillis = endCal.timeInMillis,
            isAllDay = isAllDay,
            location = location,
            formattedWhen = formatted,
            rawInput = rawInput,
            hasExplicitDate = hasExplicitDate,
            hasExplicitTime = hasExplicitTime,
        )
    }

    fun formatWhen(
        startMillis: Long,
        endMillis: Long,
        isAllDay: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val startCal = Calendar.getInstance(timeZone).apply { timeInMillis = startMillis }

        val datePart = when (daysBetween(nowCal, startCal)) {
            0 -> "Today"
            1 -> "Tomorrow"
            -1 -> "Yesterday"
            else -> {
                val pattern = if (startCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)) {
                    "EEE, MMM d"
                } else {
                    "EEE, MMM d, yyyy"
                }
                SimpleDateFormat(pattern, Locale.US).apply {
                    this.timeZone = timeZone
                }.format(Date(startMillis))
            }
        }

        if (isAllDay) return "$datePart · All day"

        val timeFmt = SimpleDateFormat("h:mm a", Locale.US).apply {
            this.timeZone = timeZone
        }
        val startStr = timeFmt.format(Date(startMillis))
        val endStr = timeFmt.format(Date(endMillis))
        return "$datePart · $startStr – $endStr"
    }

    private fun daysBetween(a: Calendar, b: Calendar): Int {
        val aMid = Calendar.getInstance(a.timeZone).apply {
            set(a.get(Calendar.YEAR), a.get(Calendar.MONTH), a.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bMid = Calendar.getInstance(b.timeZone).apply {
            set(b.get(Calendar.YEAR), b.get(Calendar.MONTH), b.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((bMid.timeInMillis - aMid.timeInMillis) / 86_400_000L).toInt()
    }

    private fun normalizeAmPm(raw: String): String? {
        val cleaned = raw.lowercase(Locale.US).replace(".", "").trim()
        return when (cleaned) {
            "am" -> "am"
            "pm" -> "pm"
            else -> null
        }
    }

    private fun inferStartAmPmFromEnd(h1: Int, h2: Int, endAmPm: String?): String? {
        if (endAmPm == null) return null
        if (h1 in 1..12 && h2 in 1..12) {
            if (endAmPm == "pm") {
                return when {
                    h2 == 12 -> "am"          // e.g. 11 to 12pm -> 11 AM - 12 PM
                    h1 == 12 -> "pm"          // e.g. 12 to 2pm -> 12 PM - 2 PM
                    h1 < h2 -> "pm"           // e.g. 2 to 3:30pm -> 2 PM - 3:30 PM
                    else -> "am"              // e.g. 11 to 1pm -> 11 AM - 1 PM
                }
            }
            return "am"
        }
        return null
    }

    private fun to24Hour(hour: Int, minute: Int, amPm: String?): ParsedTime? {
        if (minute !in 0..59) return null
        return if (amPm != null) {
            if (hour !in 1..12) return null
            val h24 = when {
                amPm == "am" && hour == 12 -> 0
                amPm == "pm" && hour != 12 -> hour + 12
                else -> hour
            }
            ParsedTime(h24, minute)
        } else {
            if (hour !in 0..23) return null
            ParsedTime(hour, minute)
        }
    }

    private fun resolveMonthDay(
        nowCal: Calendar,
        month0: Int,
        day: Int,
        explicitYear: Int?,
    ): ParsedDate {
        val year = explicitYear ?: run {
            val candidate = cloneDate(nowCal).apply {
                set(Calendar.MONTH, month0)
                set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
            val todayStart = cloneDate(nowCal)
            if (candidate.timeInMillis < todayStart.timeInMillis) {
                nowCal.get(Calendar.YEAR) + 1
            } else {
                nowCal.get(Calendar.YEAR)
            }
        }
        val cal = Calendar.getInstance(nowCal.timeZone).apply {
            set(year, month0, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
        return cal.toParsedDate()
    }

    private fun resolveWeekday(
        nowCal: Calendar,
        targetDayOfWeek: Int,
        forceNextWeek: Boolean,
    ): Calendar {
        val cal = cloneDate(nowCal)
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        var diff = (targetDayOfWeek - currentDow + 7) % 7
        if (diff == 0) {
            diff = 7
        } else if (forceNextWeek && diff < 7) {
            // "next fri" when today is mon -> upcoming friday or +7 if user meant next week?
            // Keep intuitive behavior: if diff <= 2 ("next wed" on mon) add 7, else upcoming occurrence.
            if (diff <= 2) diff += 7
        }
        cal.add(Calendar.DAY_OF_YEAR, diff)
        return cal
    }

    private fun cloneDate(src: Calendar): Calendar = Calendar.getInstance(src.timeZone).apply {
        set(src.get(Calendar.YEAR), src.get(Calendar.MONTH), src.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun Calendar.toParsedDate(isBareWeekday: Boolean = false): ParsedDate = ParsedDate(
        year = get(Calendar.YEAR),
        month0 = get(Calendar.MONTH),
        dayOfMonth = get(Calendar.DAY_OF_MONTH),
        isBareWeekday = isBareWeekday,
    )

    private fun removeSpan(text: String, range: IntRange): String {
        val before = text.substring(0, range.first)
        val after = text.substring((range.last + 1).coerceAtMost(text.length))
        return "$before $after".replace(Regex("\\s+"), " ").trim()
    }

    private fun cleanTitle(raw: String): String {
        var s = raw
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(',', '-', '–', '—', ':', ';')
            .trim()
        // Strip dangling prepositions left behind after removing date/time tokens
        var prev: String
        do {
            prev = s
            s = s.replace(Regex("(?i)\\s+(?:at|on|for|from|by)$"), "").trim()
            s = s.replace(Regex("(?i)^(?:on|at)\\s+"), "").trim()
            s = s.trim(',', '-', '–', '—', ':', ';').trim()
        } while (s != prev)
        return s
    }
}
