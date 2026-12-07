package com.recordvoice.app.core.util

/**
 * Display helpers: Persian digit conversion, duration / size / date formatting.
 * All pure functions so they can be unit-tested on the JVM.
 */
object PersianFormat {

    private const val ARABIC_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val LATIN_DIGITS = "0123456789"

    /** Replace Latin digits 0-9 with Persian digits ۰-۹. */
    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            val idx = LATIN_DIGITS.indexOf(c)
            sb.append(if (idx >= 0) ARABIC_DIGITS[idx] else c)
        }
        return sb.toString()
    }

    /** Format milliseconds as mm:ss or h:mm:ss (Latin digits, for timers). */
    fun formatDurationMs(ms: Long): String {
        if (ms < 0) return "۰۰:۰۰"
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    /** Human readable duration in Persian, e.g. "۲ ساعت، ۳ دقیقه". */
    fun formatDurationHuman(ms: Long, persianDigits: Boolean = true): String {
        if (ms <= 0) return if (persianDigits) "۰ ثانیه" else "0 s"
        val totalSeconds = ms / 1000
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val parts = mutableListOf<String>()
        if (days > 0) parts.add("${num(days)} روز")
        if (hours > 0) parts.add("${num(hours)} ساعت")
        if (minutes > 0) parts.add("${num(minutes)} دقیقه")
        if (seconds > 0 && days == 0 && hours == 0) parts.add("${num(seconds)} ثانیه")
        return parts.joinToString("، ")

        private fun num(v: Long): String =
            if (persianDigits) toPersianDigits(v.toString()) else v.toString()
    }

    /** Human readable byte size in Persian, e.g. "۲.۵ مگابایت". */
    fun formatSize(bytes: Long, persianDigits: Boolean = true): String {
        if (bytes < 0) return "—"
        val units = arrayOf("بایت", "کیلوبایت", "مگابایت", "گیگابایت")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        val text = if (unit == 0) value.toLong().toString() else "%.1f".format(value)
        return if (persianDigits) toPersianDigits(text) + " " + units[unit]
        else text + " " + units[unit]
    }

    /** Format a Jalali date as "1403/01/17" (with Persian digits optionally). */
    fun formatJalaliDate(
        epochMillis: Long,
        persianDigits: Boolean = true
    ): String {
        val j = JalaliCalendar.fromEpochMillis(epochMillis)
        val raw = "%04d/%02d/%02d".format(j.year, j.month, j.day)
        return if (persianDigits) toPersianDigits(raw) else raw
    }

    /** Format a Jalali date with month name, e.g. "۱۷ مهر ۱۴۰۳". */
    fun formatJalaliLong(
        epochMillis: Long,
        persianDigits: Boolean = true
    ): String {
        val j = JalaliCalendar.fromEpochMillis(epochMillis)
        val day = if (persianDigits) toPersianDigits(j.day.toString()) else j.day.toString()
        val year = if (persianDigits) toPersianDigits(j.year.toString()) else j.year.toString()
        return "$day ${JalaliCalendar.MONTH_NAMES[j.month - 1]} $year"
    }

    /** Jalali date for today, e.g. "۱۴۰۳/۰۹/۱۷". */
    fun todayJalali(persianDigits: Boolean = true): String =
        formatJalaliDate(System.currentTimeMillis(), persianDigits)
}
