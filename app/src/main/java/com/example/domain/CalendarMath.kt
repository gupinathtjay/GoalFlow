package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object CalendarMath {

    private val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val SHORT_MONTH_NAMES = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val SHORT_DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun monthName(month1To12: Int): String =
        MONTH_NAMES.getOrElse((month1To12 - 1).coerceIn(0, 11)) { "January" }

    fun shortMonthName(month1To12: Int): String =
        SHORT_MONTH_NAMES.getOrElse((month1To12 - 1).coerceIn(0, 11)) { "Jan" }

    fun shortDayName(isoDay1To7: Int): String =
        SHORT_DAY_NAMES.getOrElse((isoDay1To7 - 1).coerceIn(0, 6)) { "Mon" }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month1To12: Int): Int = when (month1To12) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun formatDate(year: Int, month1To12: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1To12, day)

    fun parseYearMonthDay(dateStr: String): Triple<Int, Int, Int>? {
        val parts = dateStr.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Triple(y, m, d)
    }

    fun todayDateString(timezoneId: String = TimeZone.getDefault().id): String {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { TimeZone.getDefault().id })
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = tz
        return sdf.format(Date())
    }

    fun prettyDate(dateStr: String): String {
        val (y, m, d) = parseYearMonthDay(dateStr) ?: return dateStr
        val dow = shortDayName(isoDayOfWeek(dateStr))
        return "$dow, ${shortMonthName(m)} $d, $y"
    }

    fun addDays(dateStr: String, deltaDays: Int): String {
        val (y, m, d) = parseYearMonthDay(dateStr) ?: return dateStr
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return formatDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Returns ISO day of week: 1 = Monday .. 7 = Sunday */
    fun isoDayOfWeek(dateStr: String): Int {
        val (y, m, d) = parseYearMonthDay(dateStr) ?: return 1
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun datesInMonth(year: Int, month1To12: Int): List<String> {
        val count = daysInMonth(year, month1To12)
        return (1..count).map { day -> formatDate(year, month1To12, day) }
    }

    fun startOfWeekMonday(dateStr: String): String {
        val dow = isoDayOfWeek(dateStr)
        return addDays(dateStr, -(dow - 1))
    }

    fun weekDatesMondayToSunday(anchorDate: String): List<String> {
        val monday = startOfWeekMonday(anchorDate)
        return (0..6).map { offset -> addDays(monday, offset) }
    }

    fun weekKey(dateStr: String): String {
        val (y, m, d) = parseYearMonthDay(dateStr) ?: return "2026-W01"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            set(y, m - 1, d, 12, 0, 0)
        }
        val weekYear = cal.weekYear
        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", weekYear, weekOfYear)
    }

    fun isFutureDate(dateStr: String, todayStr: String): Boolean = dateStr > todayStr

    fun isPastOrToday(dateStr: String, todayStr: String): Boolean = dateStr <= todayStr

    fun dateRange(startDate: String, endDate: String): List<String> {
        if (startDate > endDate) return emptyList()
        val result = mutableListOf<String>()
        var cursor = startDate
        var guard = 0
        while (cursor <= endDate && guard < 1500) {
            result.add(cursor)
            cursor = addDays(cursor, 1)
            guard++
        }
        return result
    }
}
