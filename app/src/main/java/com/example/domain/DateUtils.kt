package com.example.domain

import com.example.data.AppLanguage
import java.util.Calendar
import java.util.TimeZone

object DateUtils {

    private val EN_MONTHS = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    private val SW_MONTHS = arrayOf(
        "Jan", "Feb", "Mac", "Apr", "Mei", "Jun",
        "Jul", "Ago", "Sep", "Okt", "Nov", "Des",
    )

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        return epochDayFromYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun epochDayFromYmd(year: Int, month1to12: Int, day1to31: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(year, month1to12 - 1, day1to31, 0, 0, 0)
        return Math.floorDiv(utc.timeInMillis, MILLIS_PER_DAY)
    }

    fun ymdFromEpochDay(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = epochDay * MILLIS_PER_DAY
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH) + 1,
            utc.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long = Math.floorDiv(utcMillis, MILLIS_PER_DAY)

    /**
     * Returns Monday of the current week for the given reference epoch day.
     */
    fun startOfWeekEpochDay(today: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = today * MILLIS_PER_DAY
        val dow = utc.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
        val daysSinceMonday = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        return today - daysSinceMonday
    }

    fun startOfMonthEpochDay(today: Long): Long {
        val (year, month, _) = ymdFromEpochDay(today)
        return epochDayFromYmd(year, month, 1)
    }

    fun formatShortDate(epochDay: Long, language: AppLanguage): String {
        val (year, month, day) = ymdFromEpochDay(epochDay)
        val months = if (language == AppLanguage.SW) SW_MONTHS else EN_MONTHS
        val monthLabel = months[(month - 1).coerceIn(0, 11)]
        return "$day $monthLabel $year"
    }

    fun formatRelativeDate(
        epochDay: Long,
        today: Long,
        language: AppLanguage,
    ): String {
        return when (epochDay - today) {
            0L -> if (language == AppLanguage.SW) "Leo" else "Today"
            -1L -> if (language == AppLanguage.SW) "Jana" else "Yesterday"
            1L -> if (language == AppLanguage.SW) "Kesho" else "Tomorrow"
            else -> formatShortDate(epochDay, language)
        }
    }

    fun formatBackupTimestamp(millis: Long, language: AppLanguage): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val day = epochDayFromYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
        val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "${formatShortDate(day, language)}, $hour:$min"
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}
