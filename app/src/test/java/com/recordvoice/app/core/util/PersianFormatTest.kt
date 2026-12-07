package com.recordvoice.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianFormatTest {

    @Test
    fun `converts latin digits to persian`() {
        assertEquals("۱۴۰۳", PersianFormat.toPersianDigits("1403"))
        assertEquals("۲۴/۰۹/۱۴۰۳", PersianFormat.toPersianDigits("24/09/1403"))
        assertEquals("abc", PersianFormat.toPersianDigits("abc"))
    }

    @Test
    fun `formats duration`() {
        assertEquals("00:05", PersianFormat.formatDurationMs(5_000))
        assertEquals("01:23", PersianFormat.formatDurationMs(83_000))
        assertEquals("1:02:03", PersianFormat.formatDurationMs(3_723_000))
    }

    @Test
    fun `formats human duration`() {
        assertEquals("۵ دقیقه", PersianFormat.formatDurationHuman(300_000))
        assertEquals("۲ ساعت، ۳ دقیقه", PersianFormat.formatDurationHuman(7_380_000))
    }

    @Test
    fun `formats size`() {
        assertEquals("۵۱۲ بایت", PersianFormat.formatSize(512))
        assertEquals("۱.۰ کیلوبایت", PersianFormat.formatSize(1024))
        assertEquals("۲.۵ مگابایت", PersianFormat.formatSize(2_621_440))
    }

    @Test
    fun `formats jalali dates`() {
        assertEquals("۱۴۰۳/۰۹/۱۷", PersianFormat.formatJalaliDate(1733529600000L))
        assertEquals("۱۷ آذر ۱۴۰۳", PersianFormat.formatJalaliLong(1733529600000L))
    }

    @Test
    fun `persian digits flag disables conversion`() {
        assertEquals("1403/09/17", PersianFormat.formatJalaliDate(1733529600000L, persianDigits = false))
    }
}
