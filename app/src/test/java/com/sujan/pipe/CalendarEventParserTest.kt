package com.sujan.pipe

import com.sujan.pipe.domain.BackupSerializer
import com.sujan.pipe.domain.CalendarEventParser
import com.sujan.pipe.domain.PaletteItem
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.domain.QueryRouter
import com.sujan.pipe.model.BackupAppSettings
import com.sujan.pipe.model.DefaultEngines
import com.sujan.pipe.model.FullBackupBundle
import com.sujan.pipe.ui.PipeActionGlyph
import com.sujan.pipe.ui.compactScopeLabel
import com.sujan.pipe.ui.glyphForScopeMode
import com.sujan.pipe.ui.ascii.NerdGlyph
import com.sujan.pipe.ui.ascii.inferButtonIconSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CalendarEventParserTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    // Fixed anchor: Tuesday, Dec 8, 2026 at 10:00:00 UTC
    private fun fixedNowMs(): Long = Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 8, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun calOf(ms: Long): Calendar = Calendar.getInstance(utc).apply { timeInMillis = ms }

    @Test
    fun parsesBookClubTomorrowAt9Am() {
        val ev = CalendarEventParser.parse("book club tomorrow at 9 am", fixedNowMs(), utc)
        assertNotNull(ev)
        ev!!
        assertEquals("book club", ev.title)
        assertFalse(ev.isAllDay)
        val start = calOf(ev.startMillis)
        val end = calOf(ev.endMillis)
        assertEquals(2026, start.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, start.get(Calendar.MONTH))
        assertEquals(9, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, start.get(Calendar.MINUTE))
        assertEquals(10, end.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, end.get(Calendar.MINUTE))
        assertTrue(ev.formattedWhen.startsWith("Tomorrow"))
    }

    @Test
    fun parsesWeekdayTimeAndDuration() {
        // Dec 8, 2026 is Tuesday -> upcoming Friday is Dec 11, 2026
        val ev = CalendarEventParser.parse("dentist fri 2:30pm for 45m", fixedNowMs(), utc)
        assertNotNull(ev)
        ev!!
        assertEquals("dentist", ev.title)
        assertFalse(ev.isAllDay)
        val start = calOf(ev.startMillis)
        val end = calOf(ev.endMillis)
        assertEquals(11, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, start.get(Calendar.MINUTE))
        assertEquals(15, end.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, end.get(Calendar.MINUTE))
    }

    @Test
    fun parsesTimeRangesAndInferredAmPm() {
        val ev1 = CalendarEventParser.parse("sprint review 10am-11:30am", fixedNowMs(), utc)
        assertNotNull(ev1)
        assertEquals("sprint review", ev1!!.title)
        assertEquals(10, calOf(ev1.startMillis).get(Calendar.HOUR_OF_DAY))
        assertEquals(11, calOf(ev1.endMillis).get(Calendar.HOUR_OF_DAY))
        assertEquals(30, calOf(ev1.endMillis).get(Calendar.MINUTE))

        val ev2 = CalendarEventParser.parse("lunch prep 11 to 12pm", fixedNowMs(), utc)
        assertNotNull(ev2)
        assertEquals(11, calOf(ev2!!.startMillis).get(Calendar.HOUR_OF_DAY))
        assertEquals(12, calOf(ev2.endMillis).get(Calendar.HOUR_OF_DAY))

        val ev3 = CalendarEventParser.parse("coffee 2 to 3:30pm", fixedNowMs(), utc)
        assertNotNull(ev3)
        assertEquals(14, calOf(ev3!!.startMillis).get(Calendar.HOUR_OF_DAY))
        assertEquals(15, calOf(ev3.endMillis).get(Calendar.HOUR_OF_DAY))
        assertEquals(30, calOf(ev3.endMillis).get(Calendar.MINUTE))
    }

    @Test
    fun parsesLocationAndRelativeOffset() {
        val ev = CalendarEventParser.parse("flight in 3 days at 6:15am @ TIA", fixedNowMs(), utc)
        assertNotNull(ev)
        ev!!
        assertEquals("flight", ev.title)
        assertEquals("TIA", ev.location)
        val start = calOf(ev.startMillis)
        assertEquals(11, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, start.get(Calendar.MINUTE))
    }

    @Test
    fun parsesAllDayCalendarDatesAndToggle() {
        val ev = CalendarEventParser.parse("mom's birthday dec 25", fixedNowMs(), utc)
        assertNotNull(ev)
        ev!!
        assertEquals("mom's birthday", ev.title)
        assertTrue(ev.isAllDay)
        val start = calOf(ev.startMillis)
        assertEquals(Calendar.DECEMBER, start.get(Calendar.MONTH))
        assertEquals(25, start.get(Calendar.DAY_OF_MONTH))
        assertTrue(ev.formattedWhen.contains("All day"))

        val timed = ev.withAllDayToggled(fixedNowMs(), utc)
        assertFalse(timed.isAllDay)
        assertEquals(9, calOf(timed.startMillis).get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun parses24HourAndIsoDate() {
        val ev = CalendarEventParser.parse("release 2026-12-20 14:30", fixedNowMs(), utc)
        assertNotNull(ev)
        ev!!
        assertEquals("release", ev.title)
        assertFalse(ev.isAllDay)
        val start = calOf(ev.startMillis)
        assertEquals(20, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, start.get(Calendar.MINUTE))
    }

    @Test
    fun allModeAutoDetectionIsStrictAndAccurate() {
        // Strong natural-language phrases should auto-detect
        val hit1 = CalendarEventParser.detectNaturalEventInAllMode("book club tomorrow at 9 am", fixedNowMs(), utc)
        assertNotNull(hit1)
        assertEquals("book club", hit1!!.title)

        val hit2 = CalendarEventParser.detectNaturalEventInAllMode("dentist fri 2:30pm", fixedNowMs(), utc)
        assertNotNull(hit2)
        assertEquals("dentist", hit2!!.title)

        val hit3 = CalendarEventParser.detectNaturalEventInAllMode("mom birthday dec 25", fixedNowMs(), utc)
        assertNotNull(hit3)
        assertTrue(hit3!!.isAllDay)

        // Normal search queries must NOT false-trigger
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("chrome", fixedNowMs(), utc))
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("friday report", fixedNowMs(), utc))
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("notes tomorrow.pdf", fixedNowMs(), utc))
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("https://example.com/tomorrow", fixedNowMs(), utc))
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("chapter 2 to 3", fixedNowMs(), utc))
        assertNull(CalendarEventParser.detectNaturalEventInAllMode("tomorrow", fixedNowMs(), utc))
    }

    @Test
    fun queryRouterHandlesExplicitCalAndAllModeCalendarDetection() {
        val cmd = QueryRouter.parsePromptCommand(
            rawInput = "cal book club tomorrow at 9 am",
            bookmarks = emptyList(),
            engines = DefaultEngines.LIST,
        )
        assertEquals(PromptIntentMode.CALENDAR_ONLY, cmd.mode)
        assertEquals("book club tomorrow at 9 am", cmd.filterQuery)
        assertEquals(PipeActionGlyph.CALENDAR, glyphForScopeMode(cmd.mode))
        assertEquals("cal", compactScopeLabel(cmd.mode, com.sujan.pipe.model.PrefixConfig()))

        val explicitResults = QueryRouter.buildPaletteResults(
            rawInput = "cal book club tomorrow at 9 am",
            engines = DefaultEngines.LIST,
            bookmarks = emptyList(),
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(explicitResults.firstOrNull() is PaletteItem.CalendarEventAction)
        assertEquals("book club", (explicitResults.first() as PaletteItem.CalendarEventAction).event.title)

        val autoResults = QueryRouter.buildPaletteResults(
            rawInput = "book club tomorrow at 9 am",
            engines = DefaultEngines.LIST,
            bookmarks = emptyList(),
            contacts = emptyList(),
            storageFiles = emptyList(),
            scopedFolderFiles = emptyList(),
            history = emptyList(),
            usageMap = emptyMap(),
        )
        assertTrue(autoResults.firstOrNull() is PaletteItem.CalendarEventAction)
    }

    @Test
    fun backupRoundTripPreservesOverlayBlurAndNerdGlyphsExist() {
        val bundle = FullBackupBundle(
            version = 3,
            engines = DefaultEngines.LIST,
            appSettings = BackupAppSettings(overlayBlurRadiusDp = 24),
        )
        val json = BackupSerializer.exportFullBackupToJson(bundle)
        val restored = BackupSerializer.importFullBackupFromJson(json)
        assertEquals(24, restored.appSettings?.overlayBlurRadiusDp)

        assertTrue(NerdGlyph.CALENDAR.isNotBlank())
        assertTrue(NerdGlyph.UNDO.isNotBlank())
        assertTrue(NerdGlyph.ALERT.isNotBlank())
        assertEquals(NerdGlyph.UNDO, inferButtonIconSpec("undo").leadingIcon)
        assertEquals(NerdGlyph.CALENDAR, inferButtonIconSpec("Create in Google Calendar").leadingIcon)
    }
}
