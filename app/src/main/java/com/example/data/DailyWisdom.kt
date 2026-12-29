package com.example.data

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.example.R
import java.util.Calendar

data class DailyWisdom(
    val dayOfYear: Int,   // 1..365
    val month: Int,       // 1..12
    val dayOfMonth: Int,  // 1..31
    val quote: String,
    val author: String,
    val tip: String,
    val goal: String,
    val category: String
) {
    fun formattedArabicDate(includeYear: Boolean = true): String {
        val monthName = ArabicCalendar2027.monthName(month)
        return if (includeYear) "$dayOfMonth $monthName 2027" else "$dayOfMonth $monthName"
    }

    fun weekdayName2027(): String = ArabicCalendar2027.weekdayNameFor2027(month, dayOfMonth)
}

enum class ChimeTone(
    val id: String,
    val channelId: String,
    @param:RawRes val rawResId: Int,
    @param:StringRes val titleResId: Int,
    @param:StringRes val descResId: Int,
    @param:StringRes val channelNameResId: Int,
    @param:StringRes val channelDescResId: Int,
    val rawFileName: String
) {
    DAWN(
        id = "dawn",
        channelId = "daily_2027_dawn",
        rawResId = R.raw.chime_dawn,
        titleResId = R.string.chime_dawn_name,
        descResId = R.string.chime_dawn_desc,
        channelNameResId = R.string.channel_dawn_name,
        channelDescResId = R.string.channel_dawn_desc,
        rawFileName = "chime_dawn"
    ),
    SWALLOW(
        id = "swallow",
        channelId = "daily_2027_swallow",
        rawResId = R.raw.chime_swallow,
        titleResId = R.string.chime_swallow_name,
        descResId = R.string.chime_swallow_desc,
        channelNameResId = R.string.channel_swallow_name,
        channelDescResId = R.string.channel_swallow_desc,
        rawFileName = "chime_swallow"
    ),
    SERENITY(
        id = "serenity",
        channelId = "daily_2027_serenity",
        rawResId = R.raw.chime_serenity,
        titleResId = R.string.chime_serenity_name,
        descResId = R.string.chime_serenity_desc,
        channelNameResId = R.string.channel_serenity_name,
        channelDescResId = R.string.channel_serenity_desc,
        rawFileName = "chime_serenity"
    );

    companion object {
        fun fromId(id: String?): ChimeTone =
            entries.firstOrNull { it.id == id } ?: DAWN
    }
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AppTab(@param:StringRes val labelResId: Int) {
    TODAY(R.string.nav_today),
    CALENDAR(R.string.nav_calendar),
    SAVED(R.string.nav_saved),
    SETTINGS(R.string.nav_settings)
}

object ArabicCalendar2027 {
    const val YEAR = 2027

    val monthNames = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val monthLengths = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    // Standard Arabic week order starting Saturday
    val weekdayShortNames = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")

    val allCategories = listOf(
        "الكل", "ثقة", "شجاعة", "امتنان", "علاقات", "سلام", "أحلام", "نمو", "إلهام"
    )

    fun monthName(month: Int): String =
        monthNames.getOrElse(month - 1) { monthNames.first() }

    fun daysInMonth(month: Int): Int =
        monthLengths.getOrElse(month - 1) { 30 }

    /** Offset (0..6) inside a Saturday-first week for the 1st day of the given month in 2027. */
    fun firstDayOffsetSatStart(month: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(YEAR, (month - 1).coerceIn(0, 11), 1)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun weekdayNameFor2027(month: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(YEAR, (month - 1).coerceIn(0, 11), dayOfMonth.coerceIn(1, daysInMonth(month)))
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الإثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            Calendar.FRIDAY -> "الجمعة"
            else -> ""
        }
    }

    /** Map any calendar month (1..12) and day (1..31) to non-leap day index (1..365). */
    fun toDayOfYear(month: Int, dayOfMonth: Int): Int {
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = dayOfMonth.coerceIn(1, daysInMonth(safeMonth))
        var sum = 0
        for (i in 0 until safeMonth - 1) {
            sum += monthLengths[i]
        }
        return (sum + safeDay).coerceIn(1, 365)
    }

    /** Today's mapped day index (1..365) so the app works naturally in any year including 2027. */
    fun currentDayOfYear(calendar: Calendar = Calendar.getInstance()): Int {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return toDayOfYear(month, day)
    }

    fun formatTimeArabic(hour24: Int, minute: Int): String {
        val isPm = hour24 >= 12
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (isPm) "م" else "ص"
        return String.format(java.util.Locale.US, "%02d:%02d %s", hour12, minute, period)
    }
}
