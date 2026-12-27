package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure java.util.Calendar date utility (API 24+ safe without desugaring).
 * Uses ThreadLocal caches for both storage-key and localized SimpleDateFormat instances to
 * eliminate repeated allocations during scrolling, recomposition, and background flow mapping.
 * Storage keys ALWAYS use Locale.US so Arabic mode never corrupts keys with Eastern Arabic digits.
 */
object DateUtils {
    private val keyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val monthKeyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    }
    private val localizedFormatters = object : ThreadLocal<MutableMap<String, SimpleDateFormat>>() {
        override fun initialValue(): MutableMap<String, SimpleDateFormat> = mutableMapOf()
    }

    private fun keyFormat(): SimpleDateFormat = keyFormatter.get()!!
    private fun monthKeyFormat(): SimpleDateFormat = monthKeyFormatter.get()!!

    private fun localizedFormat(pattern: String, languageCode: String): SimpleDateFormat {
        val cache = localizedFormatters.get()!!
        val cacheKey = "$languageCode|$pattern"
        return cache.getOrPut(cacheKey) {
            SimpleDateFormat(pattern, Locale.forLanguageTag(languageCode))
        }
    }

    fun todayKey(): String = keyFormat().format(Date())

    fun currentMonthKey(): String = monthKeyFormat().format(Date())

    fun monthKeyFromDayKey(dayKey: String): String =
        if (dayKey.length >= 7) dayKey.substring(0, 7) else currentMonthKey()

    fun parseDayKey(dayKey: String): Calendar {
        val cal = Calendar.getInstance(Locale.US)
        val parsed = runCatching { keyFormat().parse(dayKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun formatKey(calendar: Calendar): String = keyFormat().format(calendar.time)

    fun shiftDay(dayKey: String, offsetDays: Int): String {
        val cal = parseDayKey(dayKey)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return formatKey(cal)
    }

    fun shiftMonth(monthKey: String, offsetMonths: Int): String {
        val cal = parseMonthKey(monthKey)
        cal.add(Calendar.MONTH, offsetMonths)
        return monthKeyFormat().format(cal.time)
    }

    fun monthBounds(monthKey: String): Pair<String, String> {
        val cal = parseMonthKey(monthKey)
        val keyFmt = keyFormat()
        val start = keyFmt.format(cal.time)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = keyFmt.format(cal.time)
        return start to end
    }

    fun parseMonthKey(monthKey: String): Calendar {
        val cal = Calendar.getInstance(Locale.US)
        val parsed = runCatching { monthKeyFormat().parse(monthKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun formatFullDate(dayKey: String, languageCode: String): String {
        val cal = parseDayKey(dayKey)
        val pattern = if (languageCode == "ar") "EEEE، d MMMM" else "EEEE, MMM d"
        return localizedFormat(pattern, languageCode).format(cal.time)
    }

    fun formatShortDate(dayKey: String, languageCode: String): String {
        val cal = parseDayKey(dayKey)
        return localizedFormat("d MMM", languageCode).format(cal.time)
    }

    fun formatMonthYear(monthKey: String, languageCode: String): String {
        val cal = parseMonthKey(monthKey)
        return localizedFormat("MMMM yyyy", languageCode).format(cal.time)
    }

    fun formatTime(timestampMillis: Long, languageCode: String): String {
        return localizedFormat("h:mm a", languageCode).format(Date(timestampMillis))
    }

    fun formatDayOfWeekShort(dayKey: String, languageCode: String): String {
        val cal = parseDayKey(dayKey)
        return localizedFormat("EEE", languageCode).format(cal.time)
    }

    fun weekdayHeaders(languageCode: String): List<String> {
        val cal = Calendar.getInstance(Locale.US)
        val startDay = if (languageCode == "ar") Calendar.SATURDAY else Calendar.SUNDAY
        cal.set(Calendar.DAY_OF_WEEK, startDay)
        val fmt = localizedFormat("EEEEE", languageCode)
        return List(7) {
            val raw = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_WEEK, 1)
            if (raw.length > 2 && languageCode == "en") raw.take(1) else raw
        }
    }

    fun buildMonthCalendar(
        monthKey: String,
        todayKey: String,
        languageCode: String,
        totalHabits: Int,
        completionsByDay: Map<String, Int>
    ): List<CalendarDayCell> {
        val monthCal = parseMonthKey(monthKey)
        val targetMonth = monthCal.get(Calendar.MONTH)
        val startDayOfWeek = if (languageCode == "ar") Calendar.SATURDAY else Calendar.SUNDAY
        val currentDow = monthCal.get(Calendar.DAY_OF_WEEK)
        val leadingOffset = (currentDow - startDayOfWeek + 7) % 7

        val gridCal = (monthCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingOffset)
        }
        val keyFmt = keyFormat()

        val cells = ArrayList<CalendarDayCell>(42)
        for (i in 0 until 42) {
            val cellKey = keyFmt.format(gridCal.time)
            val isCurrentMonth = gridCal.get(Calendar.MONTH) == targetMonth
            val completedCount = completionsByDay[cellKey] ?: 0
            val ratio = if (totalHabits > 0) (completedCount.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
            cells.add(
                CalendarDayCell(
                    dayKey = cellKey,
                    dayNumber = gridCal.get(Calendar.DAY_OF_MONTH),
                    isCurrentMonth = isCurrentMonth,
                    isToday = cellKey == todayKey,
                    isFuture = cellKey > todayKey,
                    completionRatio = ratio,
                    completedCount = completedCount,
                    totalHabits = totalHabits
                )
            )
            gridCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        return if (cells.subList(35, 42).none { it.isCurrentMonth }) {
            cells.subList(0, 35)
        } else {
            cells
        }
    }

    /**
     * Current streak counts consecutive days ending today (or yesterday if today isn't done yet).
     * Reuses a single Calendar instance for zero-overhead backwards walking.
     */
    fun calculateCurrentStreak(completedDays: Set<String>, todayKey: String): Int {
        if (completedDays.isEmpty()) return 0
        val cal = parseDayKey(todayKey)
        val keyFmt = keyFormat()
        val startKey = when {
            completedDays.contains(todayKey) -> todayKey
            else -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val yesterdayKey = keyFmt.format(cal.time)
                if (completedDays.contains(yesterdayKey)) yesterdayKey else return 0
            }
        }
        var streak = 0
        var cursor = startKey
        while (completedDays.contains(cursor)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursor = keyFmt.format(cal.time)
        }
        return streak
    }

    /**
     * Best streak across all logged days, reusing a single Calendar instance.
     */
    fun calculateBestStreak(completedDays: Set<String>): Int {
        if (completedDays.isEmpty()) return 0
        if (completedDays.size == 1) return 1
        val sorted = completedDays.sorted()
        val cal = parseDayKey(sorted[0])
        val keyFmt = keyFormat()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val expectedNext = keyFmt.format(cal.time)
            if (expectedNext == sorted[i]) {
                current++
                if (current > best) best = current
            } else {
                current = 1
                val parsed = runCatching { keyFmt.parse(sorted[i]) }.getOrNull()
                if (parsed != null) {
                    cal.time = parsed
                }
            }
        }
        return best
    }

    fun lastNDays(days: Int, endDayKey: String = todayKey()): List<String> {
        val cal = parseDayKey(endDayKey)
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val keyFmt = keyFormat()
        return List(days) {
            val key = keyFmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    fun greetingHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
