package com.recordvoice.app.core.util

/**
 * Gregorian <-> Jalali (Solar Hijri / Persian) calendar conversion.
 *
 * Implements the widely published tabular algorithm (Borkowski's
 * approximation of the Jalali leap-year rule with the 33-year break-point
 * table), the same algorithm used by reference libraries such as
 * `jalaali-js`. Validated against jalaali-js outputs, e.g.:
 *   2024-03-20 -> 1403-01-01   2025-03-21 -> 1404-01-01
 *   2024-01-01 -> 1402-10-11   2026-12-07 -> 1405-09-16
 */
object JalaliCalendar {

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    /** Month names in Persian (1-based index: 1 = فروردین). */
    val MONTH_NAMES = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    /** Days of week in Persian, starting with Saturday (Jalali week start). */
    val WEEKDAY_NAMES = arrayOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    data class JalaliDate(val year: Int, val month: Int, val day: Int)

    private fun div(a: Int, b: Int): Int = a / b

    private fun mod(a: Int, b: Int): Int = a - div(a, b) * b

    /** Gregorian date -> Julian Day Number (Fliegel & Van Flandern). */
    fun g2d(gy: Int, gm: Int, gd: Int): Int {
        val a = div(14 - gm, 12)
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        return gd + div(153 * m + 2, 5) + 365 * y +
            div(y, 4) - div(y, 100) + div(y, 400) - 32045
    }

    /** Julian Day Number -> Gregorian date (Fliegel & Van Flandern). */
    fun d2g(jdn: Int): Triple<Int, Int, Int> {
        val a = jdn + 32044
        val b = div(4 * a + 3, 146097)
        val c = a - div(146097 * b, 4)
        val d = div(4 * c + 3, 1461)
        val e = c - div(1461 * d, 4)
        val m = div(5 * e + 2, 153)
        val gd = e - div(153 * m + 2, 5) + 1
        val gm = m + 3 - 12 * div(m, 10)
        val gy = 100 * b + d - 4800 + div(m, 10)
        return Triple(gy, gm, gd)
    }

    /** Calendar metadata for a Jalali year (leap flag, March day of new year). */
    fun jalCal(jy: Int): Pair<Int, Int> {
        val bl = BREAKS.size
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        require(jy >= jp && jy < BREAKS[bl - 1]) { "Invalid Jalali year $jy" }
        var jump = 0
        var jm = 0
        for (i in 1 until bl) {
            jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
        }
        var n = jy - jp
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1
        val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        val march = 20 + leapJ - leapG
        if (jump - n < 6) {
            n = n - jump + div(jump, 33) * 33
        }
        var leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4
        return Pair(leap, march)
    }

    /** True if [jy] is a leap year (espand-espand year, 29-day Esfand). */
    fun isLeapYear(jy: Int): Boolean = jalCal(jy).first == 0

    /** Number of days in month [jm] (1-12) of Jalali year [jy]. */
    fun monthLength(jy: Int, jm: Int): Int = when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapYear(jy)) 30 else 29
        else -> throw IllegalArgumentException("Invalid month $jm")
    }

    /** Gregorian (year, month, day) -> Jalali. */
    fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate {
        val jdn = g2d(gy, gm, gd)
        var jy = gy - 621
        var march = jalCal(jy).second
        var jdn1f = g2d(gy, 3, march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                return JalaliDate(jy, 1 + div(k, 31), mod(k, 31) + 1)
            }
            k -= 186
        } else {
            jy -= 1
            march = jalCal(jy).second
            jdn1f = g2d(gy - 1, 3, march)
            k = jdn - jdn1f
            if (k <= 185) {
                return JalaliDate(jy, 1 + div(k, 31), mod(k, 31) + 1)
            }
            k -= 186
        }
        return JalaliDate(jy, 7 + div(k, 30), mod(k, 30) + 1)
    }

    /** Jalali -> Gregorian (year, month, day). */
    fun toGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val march = jalCal(jy).second
        val jdn = g2d(jy + 621, 3, march) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
        return d2g(jdn)
    }

    /** Jalali date for an instant, using the device's local time zone. */
    fun fromEpochMillis(epochMillis: Long): JalaliDate {
        val calendar = java.util.Calendar.getInstance().apply {
            timeInMillis = epochMillis
        }
        return fromGregorian(
            calendar.get(java.util.Calendar.YEAR),
            calendar.get(java.util.Calendar.MONTH) + 1,
            calendar.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    private fun jalaliFromJdn(jdn: Int): JalaliDate {
        val (gy, _, _) = d2g(jdn)
        var jy = gy - 621
        var march = jalCal(jy).second
        var ny = g2d(gy, 3, march)
        if (jdn < ny) {
            jy -= 1
            march = jalCal(jy).second
            ny = g2d(gy - 1, 3, march)
        }
        val doy = jdn - ny
        return if (doy < 186) {
            JalaliDate(jy, doy / 31 + 1, doy % 31 + 1)
        } else {
            val rest = doy - 186
            JalaliDate(jy, 6 + rest / 30 + 1, rest % 30 + 1)
        }
    }
}
