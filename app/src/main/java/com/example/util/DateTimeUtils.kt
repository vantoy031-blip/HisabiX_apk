package com.example.util

import java.util.Calendar
import java.util.Locale

enum class ReportPeriod(val labelBn: String) {
    DAILY("দৈনিক"),
    WEEKLY("সাপ্তাহিক"),
    MONTHLY("মাসিক"),
    YEARLY("বার্ষিক")
}

object DateTimeUtils {
    private val BENGALI_MONTHS = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val BENGALI_MONTHS_SHORT = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলাই", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val BENGALI_MONTHS_TINY = arrayOf(
        "জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ", "অক্টো", "নভে", "ডিসে"
    )
    private val BENGALI_DAYS = arrayOf(
        "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহস্পতি", "শুক্র", "শনি"
    )

    fun formatDateBn(timestamp: Long, useBengaliDigits: Boolean = true): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString()
        val month = BENGALI_MONTHS[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR).toString()
        val raw = "$day $month $year"
        return if (useBengaliDigits) MoneyFormatter.toBengaliDigits(raw) else raw
    }

    fun formatShortDateBn(timestamp: Long, useBengaliDigits: Boolean = true): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString()
        val month = BENGALI_MONTHS_SHORT[cal.get(Calendar.MONTH)]
        val raw = "$day $month"
        return if (useBengaliDigits) MoneyFormatter.toBengaliDigits(raw) else raw
    }

    fun formatDateHeaderBn(timestamp: Long, useBengaliDigits: Boolean = true): String {
        val today = startOfDay(System.currentTimeMillis())
        val target = startOfDay(timestamp)
        val yesterday = addDays(today, -1)
        return when (target) {
            today -> "আজ • ${formatShortDateBn(timestamp, useBengaliDigits)}"
            yesterday -> "গতকাল • ${formatShortDateBn(timestamp, useBengaliDigits)}"
            else -> formatDateBn(timestamp, useBengaliDigits)
        }
    }

    fun formatTimeBn(timestamp: Long, useBengaliDigits: Boolean = true): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val raw = "$period $hour12:$minute"
        return if (useBengaliDigits) MoneyFormatter.toBengaliDigits(raw) else raw
    }

    fun formatMonthYearBn(yearMonth: String, useBengaliDigits: Boolean = true): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val raw = "${BENGALI_MONTHS[monthIdx]} $year"
        return if (useBengaliDigits) MoneyFormatter.toBengaliDigits(raw) else raw
    }

    fun formatMonthShortBn(monthIndexZeroBased: Int): String {
        return BENGALI_MONTHS_SHORT[monthIndexZeroBased.coerceIn(0, 11)]
    }

    fun formatMonthTinyBn(monthIndexZeroBased: Int): String {
        return BENGALI_MONTHS_TINY[monthIndexZeroBased.coerceIn(0, 11)]
    }

    fun formatDayOfWeekShortBn(dayOfWeekCalendar: Int): String {
        return BENGALI_DAYS[(dayOfWeekCalendar - 1).coerceIn(0, 6)]
    }

    fun currentYearMonth(): String = toYearMonth(System.currentTimeMillis())

    fun toYearMonth(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val cal = yearMonthToCalendar(yearMonth)
        cal.add(Calendar.MONTH, deltaMonths)
        return toYearMonth(cal.timeInMillis)
    }

    fun yearMonthToRange(yearMonth: String): Pair<Long, Long> {
        val cal = yearMonthToCalendar(yearMonth)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis - 1L
        return start to end
    }

    private fun yearMonthToCalendar(yearMonth: String): Calendar {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month.coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun startOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun addDays(timestamp: Long, days: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis
    }

    fun getPeriodRange(anchorMillis: Long, period: ReportPeriod): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = anchorMillis }
        return when (period) {
            ReportPeriod.DAILY -> {
                startOfDay(anchorMillis) to endOfDay(anchorMillis)
            }
            ReportPeriod.WEEKLY -> {
                // Week starts Saturday in Bangladesh convention
                val startCal = Calendar.getInstance().apply {
                    timeInMillis = anchorMillis
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    val dow = get(Calendar.DAY_OF_WEEK)
                    val offsetToSaturday = if (dow == Calendar.SATURDAY) 0 else -dow
                    add(Calendar.DAY_OF_YEAR, offsetToSaturday)
                }
                val start = startCal.timeInMillis
                startCal.add(Calendar.DAY_OF_YEAR, 7)
                start to (startCal.timeInMillis - 1L)
            }
            ReportPeriod.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                start to (cal.timeInMillis - 1L)
            }
            ReportPeriod.YEARLY -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.add(Calendar.YEAR, 1)
                start to (cal.timeInMillis - 1L)
            }
        }
    }

    fun shiftAnchor(anchorMillis: Long, period: ReportPeriod, delta: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            when (period) {
                ReportPeriod.DAILY -> add(Calendar.DAY_OF_YEAR, delta)
                ReportPeriod.WEEKLY -> add(Calendar.WEEK_OF_YEAR, delta)
                ReportPeriod.MONTHLY -> add(Calendar.MONTH, delta)
                ReportPeriod.YEARLY -> add(Calendar.YEAR, delta)
            }
        }.timeInMillis
    }

    fun formatPeriodLabel(anchorMillis: Long, period: ReportPeriod, useBengaliDigits: Boolean = true): String {
        val (start, end) = getPeriodRange(anchorMillis, period)
        val cal = Calendar.getInstance().apply { timeInMillis = anchorMillis }
        val raw = when (period) {
            ReportPeriod.DAILY -> formatDateBn(anchorMillis, false)
            ReportPeriod.WEEKLY -> "${formatShortDateBn(start, false)} – ${formatShortDateBn(end, false)}"
            ReportPeriod.MONTHLY -> "${BENGALI_MONTHS[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"
            ReportPeriod.YEARLY -> "${cal.get(Calendar.YEAR)}"
        }
        return if (useBengaliDigits) MoneyFormatter.toBengaliDigits(raw) else raw
    }

    fun combineDateAndTime(dateMillis: Long, hourOfDay: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun getHourAndMinute(timestamp: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun isOverdue(dueDate: Long?): Boolean {
        if (dueDate == null) return false
        return endOfDay(dueDate) < System.currentTimeMillis()
    }
}
