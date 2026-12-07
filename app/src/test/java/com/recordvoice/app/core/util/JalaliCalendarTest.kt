package com.recordvoice.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Jalali conversion tests validated against the reference `jalaali-js`
 * library outputs and official Solar Hijri new-year dates.
 */
class JalaliCalendarTest {

    @Test
    fun `gregorian to jalali known new years`() {
        assertEquals(JalaliCalendar.JalaliDate(1403, 1, 1), JalaliCalendar.fromGregorian(2024, 3, 20))
        assertEquals(JalaliCalendar.JalaliDate(1404, 1, 1), JalaliCalendar.fromGregorian(2025, 3, 21))
        assertEquals(JalaliCalendar.JalaliDate(1402, 1, 1), JalaliCalendar.fromGregorian(2023, 3, 21))
        assertEquals(JalaliCalendar.JalaliDate(1400, 1, 1), JalaliCalendar.fromGregorian(2021, 3, 21))
        assertEquals(JalaliCalendar.JalaliDate(1398, 1, 1), JalaliCalendar.fromGregorian(2019, 3, 21))
        assertEquals(JalaliCalendar.JalaliDate(1395, 1, 1), JalaliCalendar.fromGregorian(2016, 3, 20))
    }

    @Test
    fun `matches jalaali-js reference cases`() {
        assertEquals(JalaliCalendar.JalaliDate(1402, 10, 11), JalaliCalendar.fromGregorian(2024, 1, 1))
        assertEquals(JalaliCalendar.JalaliDate(1402, 12, 29), JalaliCalendar.fromGregorian(2024, 3, 19))
        assertEquals(JalaliCalendar.JalaliDate(1403, 12, 29), JalaliCalendar.fromGregorian(2025, 3, 19))
        assertEquals(JalaliCalendar.JalaliDate(1403, 9, 17), JalaliCalendar.fromGregorian(2024, 12, 7))
        assertEquals(JalaliCalendar.JalaliDate(1405, 9, 16), JalaliCalendar.fromGregorian(2026, 12, 7))
        assertEquals(JalaliCalendar.JalaliDate(1378, 10, 11), JalaliCalendar.fromGregorian(2000, 1, 1))
        assertEquals(JalaliCalendar.JalaliDate(1349, 1, 1), JalaliCalendar.fromGregorian(1970, 3, 21))
    }

    @Test
    fun `epoch millis conversion`() {
        // 2024-12-07T00:00Z -> 1403-09-17
        val epoch = 1733529600000L // 2024-12-07 00:00:00 UTC
        val midday = 1733572800000L // 2024-12-07 12:00:00 UTC
        assertEquals(JalaliCalendar.JalaliDate(1403, 9, 17), JalaliCalendar.fromEpochMillis(epoch))
        assertEquals(JalaliCalendar.JalaliDate(1403, 9, 17), JalaliCalendar.fromEpochMillis(midday))
    }

    @Test
    fun `epoch millis uses device local date boundary`() {
        val originalTimeZone = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Tehran"))
            // 2024-12-06 21:00 UTC is 2024-12-07 00:30 in Tehran.
            assertEquals(
                JalaliCalendar.JalaliDate(1403, 9, 17),
                JalaliCalendar.fromEpochMillis(1733518800000L)
            )
        } finally {
            java.util.TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun `roundtrip jalali to gregorian and back`() {
        for (jy in 1390..1420) {
            val leap = JalaliCalendar.isLeapYear(jy)
            for (jm in 1..12) {
                val maxDay = JalaliCalendar.monthLength(jy, jm)
                for (jd in 1..maxDay) {
                    val (gy, gm, gd) = JalaliCalendar.toGregorian(jy, jm, jd)
                    val back = JalaliCalendar.fromGregorian(gy, gm, gd)
                    assertEquals("roundtrip $jy-$jm-$jd", JalaliCalendar.JalaliDate(jy, jm, jd), back)
                }
            }
        }
    }

    @Test
    fun `leap years match known pattern`() {
        // 33-year cycle: 1403 and 1408 are leap in this range (per jalaali-js)
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertFalse(JalaliCalendar.isLeapYear(1404))
        assertFalse(JalaliCalendar.isLeapYear(1407))
        assertTrue(JalaliCalendar.isLeapYear(1408))
    }
}
