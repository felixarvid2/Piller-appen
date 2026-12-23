package se.pillerappen

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Format {
    private val clock = DateTimeFormatter.ofPattern("HH:mm")
    private val date = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("sv"))
    private val dateClock = DateTimeFormatter.ofPattern("d MMM 'kl' HH:mm", Locale.forLanguageTag("sv"))

    /** "2 h 14 min", "45 min", "under 1 min". Rundar uppåt till hel minut. */
    fun duration(ms: Long): String {
        val minutes = (ms + DoseLogic.MINUTE_MS - 1) / DoseLogic.MINUTE_MS
        if (minutes < 1) return "under 1 min"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }

    /** "4 h", "1 h 30 min", "45 min". */
    fun interval(minutes: Int): String = duration(minutes * DoseLogic.MINUTE_MS)

    /** "kl 15:42", "i morgon kl 08:10", "i går kl 22:00" eller "3 dec kl 09:00". */
    fun clock(time: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(time).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val day: LocalDate = t.toLocalDate()
        val hm = t.format(clock)
        return when (day) {
            today -> "kl $hm"
            today.plusDays(1) -> "i morgon kl $hm"
            today.minusDays(1) -> "i går kl $hm"
            else -> t.format(dateClock)
        }
    }

    /** "15:42". */
    fun time(time: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(time).atZone(zone).format(clock)

    /** "I dag", "I går" eller "3 december". */
    fun day(time: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val day = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when (day) {
            today -> "I dag"
            today.minusDays(1) -> "I går"
            else -> day.format(date)
        }
    }
}
