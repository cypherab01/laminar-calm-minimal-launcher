package com.cypherab01.laminar.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** One month of a date picker, in AD or BS. Days are always real (AD) dates, so nothing needs converting back. */
data class MonthPage(val first: LocalDate, val length: Int, val label: String) {
    val last: LocalDate get() = first.plusDays(length - 1L)

    fun day(number: Int): LocalDate = first.plusDays(number - 1L)

    /** Empty cells before day 1 when weeks start on [weekStart]. */
    fun lead(weekStart: DayOfWeek): Int = (first.dayOfWeek.value - weekStart.value + 7) % 7

    companion object {
        /** The month [date] is in; null for BS outside the conversion table. */
        fun of(date: LocalDate, bs: Boolean): MonthPage? {
            if (!bs) {
                val month = YearMonth.from(date)
                return MonthPage(month.atDay(1), month.lengthOfMonth(),
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}")
            }
            val n = NepaliDate.fromGregorian(date) ?: return null
            return MonthPage(date.minusDays(n.day - 1L), NepaliDate.monthLength(n.year, n.month),
                "${NepaliDate.monthLatin(n.month)} ${n.year}")
        }
    }
}
