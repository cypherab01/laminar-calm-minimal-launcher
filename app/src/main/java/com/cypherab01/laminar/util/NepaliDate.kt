package com.cypherab01.laminar.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Gregorian → Bikram Sambat conversion for BS 2070–2090.
 * Month lengths come from the `nepali-date-converter` npm package (v3.4.2) data table.
 */
object NepaliDate {
    data class Bs(val year: Int, val month: Int, val day: Int)

    private const val FIRST_YEAR = 2070
    /** Gregorian date of BS 2070-01-01. */
    private val ANCHOR: LocalDate = LocalDate.of(2013, 4, 14)

    private val MONTH_DAYS = arrayOf(
        intArrayOf(31, 31, 31, 32, 31, 31, 29, 30, 30, 29, 30, 30), // 2070
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 2071
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30), // 2072
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31), // 2073
        intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30), // 2074
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 2075
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30), // 2076
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31), // 2077
        intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30), // 2078
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 2079
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30), // 2080
        intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31), // 2081
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 2082
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 2083
        intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30), // 2084
        intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 30, 30), // 2085
        intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30), // 2086
        intArrayOf(31, 31, 32, 31, 31, 31, 30, 30, 29, 30, 30, 30), // 2087
        intArrayOf(30, 31, 32, 32, 30, 31, 30, 30, 29, 30, 30, 30), // 2088
        intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30), // 2089
        intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30), // 2090
    )

    private val MONTHS = arrayOf(
        "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कात्तिक", "मङ्सिर", "पुस", "माघ", "फागुन", "चैत",
    )

    private val MONTHS_LATIN = arrayOf(
        "Baisakh", "Jestha", "Asar", "Shrawan", "Bhadra", "Asoj",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra",
    )

    fun fromGregorian(date: LocalDate): Bs? {
        var days = ChronoUnit.DAYS.between(ANCHOR, date)
        if (days < 0) return null
        for ((yi, months) in MONTH_DAYS.withIndex()) {
            val yearDays = months.sum()
            if (days >= yearDays) {
                days -= yearDays
                continue
            }
            for ((mi, len) in months.withIndex()) {
                if (days < len) return Bs(FIRST_YEAR + yi, mi + 1, days.toInt() + 1)
                days -= len
            }
        }
        return null
    }

    /** Days in a BS month; the year must be in the table. */
    fun monthLength(year: Int, month: Int): Int = MONTH_DAYS[year - FIRST_YEAR][month - 1]

    fun devanagari(n: Int, pad: Int = 0): String =
        n.toString().padStart(pad, '0').map { if (it.isDigit()) '०' + (it - '0') else it }.joinToString("")

    /** 1 → "Baisakh" … 12 → "Chaitra". */
    fun monthLatin(month: Int): String = MONTHS_LATIN[month - 1]

    /** e.g. "Mangsir 07"; null outside the supported range. */
    fun latinLabel(date: LocalDate = LocalDate.now()): String? =
        fromGregorian(date)?.let { "${MONTHS_LATIN[it.month - 1]} ${it.day.toString().padStart(2, '0')}" }

    /** e.g. "मङ्सिर २१"; null outside the supported range. */
    fun shortLabel(date: LocalDate = LocalDate.now()): String? =
        fromGregorian(date)?.let { "${MONTHS[it.month - 1]} ${devanagari(it.day, 2)}" }
}
