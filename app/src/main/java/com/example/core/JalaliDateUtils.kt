package com.example.core

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<JalaliDate> {

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    fun toIsoKey(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toPersianDisplay(withYear: Boolean = true): String {
        val monthName = JalaliDateUtils.monthNames.getOrElse(month - 1) { "" }
        return if (withYear) {
            "${day.toPersianDigits()} $monthName ${year.toPersianDigits()}"
        } else {
            "${day.toPersianDigits()} $monthName"
        }
    }

    fun toSlashFormat(): String =
        "%04d/%02d/%02d".format(year, month, day).toPersianDigits()

    fun toEpochMillis(hour: Int = 12, minute: Int = 0): Long =
        JalaliDateUtils.jalaliToEpochMillis(year, month, day, hour, minute)

    companion object {
        fun fromSlashOrIso(raw: String): JalaliDate? {
            val normalized = raw.toEnglishDigits()
                .replace("-", "/")
                .trim()
            val parts = normalized.split("/").mapNotNull { it.trim().toIntOrNull() }
            if (parts.size != 3) return null
            val (y, m, d) = parts
            if (y !in 1300..1500 || m !in 1..12 || d !in 1..31) return null
            return JalaliDate(y, m, d)
        }
    }
}

object JalaliDateUtils {
    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند",
    )

    val weekdayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    val weekdayNames = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه",
    )

    private val tehranTz = TimeZone.getTimeZone("Asia/Tehran")

    fun today(): JalaliDate = epochMillisToJalali(System.currentTimeMillis())

    fun nowTimeFormatted(): String {
        val cal = Calendar.getInstance(tehranTz)
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return "%02d:%02d".format(h, m).toPersianDigits()
    }

    fun todayWithWeekday(): String {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance(tehranTz).apply { timeInMillis = now }
        val dow = persianDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
        return "${weekdayNames[dow]}، ${epochMillisToJalali(now).toPersianDisplay()}"
    }

    // Returns 0 for Saturday (شنبه) .. 6 for Friday (جمعه)
    fun persianDayOfWeek(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        else -> 0
    }

    fun firstWeekdayOfMonth(year: Int, month: Int): Int {
        val millis = jalaliToEpochMillis(year, month, 1, 12, 0)
        val cal = Calendar.getInstance(tehranTz).apply { timeInMillis = millis }
        return persianDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun isLeapJalaliYear(year: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (year < jm) break
            jp = jm
        }
        var n = year - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        val leap = (((n + 1) % 33) - 1) % 4
        return if (leap == -1) false else leap == 0
    }

    fun daysInJalaliMonth(year: Int, month: Int): Int = when (month) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapJalaliYear(year)) 30 else 29
        else -> 30
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) +
            jd + (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun epochMillisToJalali(millis: Long): JalaliDate {
        val cal = Calendar.getInstance(tehranTz).apply { timeInMillis = millis }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun jalaliToEpochMillis(jy: Int, jm: Int, jd: Int, hour: Int = 12, minute: Int = 0): Long {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        val cal = Calendar.getInstance(tehranTz).apply {
            set(Calendar.YEAR, gy)
            set(Calendar.MONTH, gm - 1)
            set(Calendar.DAY_OF_MONTH, gd)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun addDays(date: JalaliDate, offsetDays: Int): JalaliDate {
        val millis = date.toEpochMillis() + offsetDays * 86_400_000L
        return epochMillisToJalali(millis)
    }

    fun addMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = (year * 12 + (month - 1)) + delta
        val newYear = total / 12
        val newMonth = (total % 12) + 1
        return newYear to newMonth
    }

    fun daysUntil(jalaliSlashOrIso: String): Int? {
        val target = JalaliDate.fromSlashOrIso(jalaliSlashOrIso) ?: return null
        val todayMillis = today().toEpochMillis()
        val targetMillis = target.toEpochMillis()
        return ((targetMillis - todayMillis) / 86_400_000L).toInt()
    }

    fun formatRelativeDeadline(jalaliSlashOrIso: String): String {
        val diff = daysUntil(jalaliSlashOrIso) ?: return jalaliSlashOrIso.toPersianDigits()
        return when {
            diff < 0 -> "${(-diff).toPersianDigits()} روز تأخیر"
            diff == 0 -> "موعد امروز"
            diff == 1 -> "فردا"
            diff <= 7 -> "${diff.toPersianDigits()} روز مانده"
            else -> JalaliDate.fromSlashOrIso(jalaliSlashOrIso)?.toPersianDisplay(false)
                ?: jalaliSlashOrIso.toPersianDigits()
        }
    }
}

fun String.toPersianDigits(): String = buildString(length) {
    for (ch in this@toPersianDigits) {
        append(
            when (ch) {
                in '0'..'9' -> ('۰' + (ch - '0'))
                else -> ch
            }
        )
    }
}

fun Int.toPersianDigits(): String = toString().toPersianDigits()
fun Long.toPersianDigits(): String = toString().toPersianDigits()

fun String.toEnglishDigits(): String = buildString(length) {
    for (ch in this@toEnglishDigits) {
        append(
            when (ch) {
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                else -> ch
            }
        )
    }
}
