package org.fossify.gallery.oneui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Section labels for the date-grouped timeline. Pure JVM code so it can be unit-tested. */
object TimelineLabels {
    /**
     * Label for the day containing [dayMillis]: [today] / [yesterday] for those days, otherwise a
     * localized date, with the year only when it differs from the current one.
     */
    fun dayLabel(
        dayMillis: Long,
        nowMillis: Long,
        today: String,
        yesterday: String,
        sameYearPattern: String,
        otherYearPattern: String,
        locale: Locale = Locale.getDefault(),
        zone: TimeZone = TimeZone.getDefault(),
    ): String {
        val day = calendar(dayMillis, zone)
        val now = calendar(nowMillis, zone)
        val yesterdayCal = calendar(nowMillis, zone).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return when {
            isSameDay(day, now) -> today
            isSameDay(day, yesterdayCal) -> yesterday
            day.get(Calendar.YEAR) == now.get(Calendar.YEAR) -> format(dayMillis, sameYearPattern, locale, zone)
            else -> format(dayMillis, otherYearPattern, locale, zone)
        }
    }

    fun monthLabel(
        monthMillis: Long,
        monthPattern: String,
        locale: Locale = Locale.getDefault(),
        zone: TimeZone = TimeZone.getDefault(),
    ): String = format(monthMillis, monthPattern, locale, zone)

    private fun calendar(millis: Long, zone: TimeZone) = Calendar.getInstance(zone).apply { timeInMillis = millis }

    private fun isSameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun format(millis: Long, pattern: String, locale: Locale, zone: TimeZone) =
        SimpleDateFormat(pattern, locale).apply { timeZone = zone }.format(millis)
}

/**
 * The Photos tab zoom levels: a fixed ladder of column counts per orientation. Levels at or below
 * the threshold column count group by day, above it by month.
 */
object ZoomLadder {
    // tuning data: column counts per zoom level
    @Suppress("MagicNumber")
    val PORTRAIT = intArrayOf(3, 4, 6, 8, 12)

    @Suppress("MagicNumber")
    val LANDSCAPE = intArrayOf(5, 7, 10, 14, 20)
    private const val PORTRAIT_DAILY_MAX_COLUMNS = 4
    private const val LANDSCAPE_DAILY_MAX_COLUMNS = 7
    const val DEFAULT_LEVEL = 0

    fun ladder(landscape: Boolean) = if (landscape) LANDSCAPE else PORTRAIT

    fun clampLevel(level: Int) = level.coerceIn(0, PORTRAIT.lastIndex)

    fun columns(level: Int, landscape: Boolean) = ladder(landscape)[clampLevel(level)]

    fun isMonthly(level: Int, landscape: Boolean): Boolean {
        val threshold = if (landscape) LANDSCAPE_DAILY_MAX_COLUMNS else PORTRAIT_DAILY_MAX_COLUMNS
        return columns(level, landscape) > threshold
    }

    /** Pinching fingers together shows more, smaller items. */
    fun pinchIn(level: Int) = clampLevel(level + 1)

    /** Spreading fingers shows fewer, bigger items. */
    fun spreadOut(level: Int) = clampLevel(level - 1)
}

private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3600

/** Short video length for thumbnails, like "0:08", "12:34" or "1:02:03". */
fun formatShortDuration(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val secs = seconds % SECONDS_PER_MINUTE
    return if (hours > 0) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", minutes, secs)
    }
}
