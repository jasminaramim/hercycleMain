package com.example.core.l10n

import com.example.core.model.AppLanguage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object LocaleFormatter {

  private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

  private val banglaMonths = listOf(
    "জানুয়ারি",
    "ফেব্রুয়ারি",
    "মার্চ",
    "এপ্রিল",
    "মে",
    "জুন",
    "জুলাই",
    "আগস্ট",
    "সেপ্টেম্বর",
    "অক্টোবর",
    "নভেম্বর",
    "ডিসেম্বর",
  )

  private val englishMonths = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
  )

  fun formatNumber(value: Int, language: AppLanguage): String {
    val raw = value.toString()
    return if (language == AppLanguage.BN) toBanglaDigits(raw) else raw
  }

  fun formatDecimal(value: Float, language: AppLanguage): String {
    val raw = String.format(Locale.US, "%.1f", value)
    return if (language == AppLanguage.BN) toBanglaDigits(raw) else raw
  }

  fun toBanglaDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
      if (ch in '0'..'9') {
        append(banglaDigits[ch - '0'])
      } else {
        append(ch)
      }
    }
  }

  /**
   * Formats full date:
   * - English: "December 8, 2026"
   * - Bangla: "৮ ডিসেম্বর ২০২৬"
   */
  fun formatFullDate(date: LocalDate, language: AppLanguage): String {
    return when (language) {
      AppLanguage.EN -> {
        val month = englishMonths[date.monthValue - 1]
        "$month ${date.dayOfMonth}, ${date.year}"
      }
      AppLanguage.BN -> {
        val day = toBanglaDigits(date.dayOfMonth.toString())
        val month = banglaMonths[date.monthValue - 1]
        val year = toBanglaDigits(date.year.toString())
        "$day $month $year"
      }
    }
  }

  fun formatShortDate(date: LocalDate, language: AppLanguage): String {
    return when (language) {
      AppLanguage.EN -> date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
      AppLanguage.BN -> {
        val day = toBanglaDigits(date.dayOfMonth.toString())
        val month = banglaMonths[date.monthValue - 1]
        "$day $month"
      }
    }
  }

  fun formatMonthYear(yearMonth: YearMonth, language: AppLanguage): String {
    return when (language) {
      AppLanguage.EN -> "${englishMonths[yearMonth.monthValue - 1]} ${yearMonth.year}"
      AppLanguage.BN -> "${banglaMonths[yearMonth.monthValue - 1]} ${toBanglaDigits(yearMonth.year.toString())}"
    }
  }

  fun formatWeekdayShort(dayOfWeek: DayOfWeek, language: AppLanguage): String {
    return when (language) {
      AppLanguage.EN -> when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
      }
      AppLanguage.BN -> when (dayOfWeek) {
        DayOfWeek.MONDAY -> "সোম"
        DayOfWeek.TUESDAY -> "মঙ্গল"
        DayOfWeek.WEDNESDAY -> "বুধ"
        DayOfWeek.THURSDAY -> "বৃহ"
        DayOfWeek.FRIDAY -> "শুক্র"
        DayOfWeek.SATURDAY -> "শনি"
        DayOfWeek.SUNDAY -> "রবি"
      }
    }
  }

  fun formatTime(hour: Int, minute: Int, language: AppLanguage): String {
    val h = hour.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    val period = if (h < 12) {
      if (language == AppLanguage.BN) "সকাল" else "AM"
    } else if (h < 17) {
      if (language == AppLanguage.BN) "দুপুর" else "PM"
    } else {
      if (language == AppLanguage.BN) "রাত" else "PM"
    }
    val hour12 = when {
      h == 0 -> 12
      h > 12 -> h - 12
      else -> h
    }
    val formatted = String.format(Locale.US, "%d:%02d", hour12, m)
    return if (language == AppLanguage.BN) {
      "$period ${toBanglaDigits(formatted)}"
    } else {
      "$formatted $period"
    }
  }
}
