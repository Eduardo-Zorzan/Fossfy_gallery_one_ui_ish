package org.fossify.gallery.oneui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class TimelineTest {
    private val zone = TimeZone.getTimeZone("America/Sao_Paulo")
    private val locale = Locale.UK

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) = Calendar.getInstance(zone).apply {
        clear()
        set(year, month - 1, day, hour, 0)
    }.timeInMillis

    private fun label(day: Long, now: Long) = TimelineLabels.dayLabel(
        day, now, "Today", "Yesterday", "d MMM", "d MMM yyyy", locale, zone
    )

    @Test
    fun todayAndYesterday() {
        val now = at(2026, 11, 27, 19)
        assertEquals("Today", label(at(2026, 11, 27, 0), now))
        assertEquals("Yesterday", label(at(2026, 11, 26, 23), now))
        assertEquals("25 Nov", label(at(2026, 11, 25), now))
    }

    @Test
    fun yesterdayAcrossYearBoundary() {
        val now = at(2027, 1, 1, 8)
        assertEquals("Yesterday", label(at(2026, 12, 31), now))
        assertEquals("30 Dec 2026", label(at(2026, 12, 30), now))
    }

    @Test
    fun otherYearShowsYear() {
        assertEquals("3 Mar 2024", label(at(2024, 3, 3), at(2026, 11, 27)))
    }

    @Test
    fun monthLabel() {
        assertEquals("Nov 2026", TimelineLabels.monthLabel(at(2026, 11, 1), "MMM yyyy", locale, zone))
    }

    @Test
    fun ladderStepsAndThreshold() {
        assertEquals(3, ZoomLadder.columns(0, landscape = false))
        assertFalse(ZoomLadder.isMonthly(0, false))
        assertFalse(ZoomLadder.isMonthly(1, false)) // 4 columns is still daily
        assertTrue(ZoomLadder.isMonthly(2, false)) // 6 columns switches to months
        assertEquals(12, ZoomLadder.columns(4, false))
        assertFalse(ZoomLadder.isMonthly(1, true))
        assertTrue(ZoomLadder.isMonthly(2, true))
    }

    @Test
    fun pinchStepsAreClamped() {
        assertEquals(1, ZoomLadder.pinchIn(0))
        assertEquals(4, ZoomLadder.pinchIn(4))
        assertEquals(0, ZoomLadder.spreadOut(0))
        assertEquals(2, ZoomLadder.spreadOut(3))
        assertEquals(4, ZoomLadder.clampLevel(99))
    }

    @Test
    fun shortDuration() {
        assertEquals("0:08", formatShortDuration(8))
        assertEquals("12:34", formatShortDuration(754))
        assertEquals("1:02:03", formatShortDuration(3723))
        assertEquals("0:00", formatShortDuration(-5))
    }
}
