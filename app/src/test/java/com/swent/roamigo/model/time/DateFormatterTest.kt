// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toKotlinDayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Android formatter must write exactly what java.time wrote. */
class DateFormatterTest {
  private val locales =
      listOf("en-US", "en-GB", "fr-CH", "de-CH", "ja-JP", "ar-EG", "ru-RU").map {
        Locale.forLanguageTag(it)
      }
  private val moment = LocalDateTime(2027, 1, 3, 9, 5, 7)
  private val javaMoment = moment.toJavaLocalDateTime()

  @Test
  fun patternsMatchJavaTime() {
    val patterns =
        listOf(
            "d MMM",
            "d MMM yyyy",
            "EEE d",
            "EEE d MMM",
            "EEE d MMM yyyy",
            "EEE d MMM, HH:mm",
            "EEEE, d MMMM",
            "LLLL yyyy",
            "HH:mm",
        )
    for (locale in locales) {
      for (pattern in patterns) {
        val java = DateTimeFormatter.ofPattern(pattern, locale)
        val formatter = DateFormatter.ofPattern(pattern, locale)

        assertEquals(java.format(javaMoment), formatter.format(moment))
      }
    }
  }

  @Test
  fun localisedStylesMatchJavaTime() {
    for (locale in locales) {
      for (style in listOf(DateStyle.MEDIUM, DateStyle.FULL)) {
        val java =
            DateTimeFormatter.ofLocalizedDate(FormatStyle.valueOf(style.name)).withLocale(locale)

        assertEquals(
            java.format(javaMoment.toLocalDate()),
            DateFormatter.ofLocalizedDate(style, locale).format(moment.date),
        )
      }
      val java =
          DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
              .withLocale(locale)

      assertEquals(
          java.format(javaMoment),
          DateFormatter.ofLocalizedDateTime(DateStyle.MEDIUM, DateStyle.SHORT, locale)
              .format(moment),
      )
    }
  }

  @Test
  fun weekNamesMatchJavaTime() {
    for (locale in locales) {
      assertEquals(
          WeekFields.of(locale).firstDayOfWeek.toKotlinDayOfWeek(),
          firstDayOfWeek(locale),
      )
      for (day in DayOfWeek.entries) {
        assertEquals(
            day.toJavaDayOfWeek().getDisplayName(TextStyle.NARROW, locale),
            narrowDayName(day, locale),
        )
      }
    }
  }
}
