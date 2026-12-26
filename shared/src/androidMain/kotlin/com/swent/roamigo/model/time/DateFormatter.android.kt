// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toKotlinDayOfWeek

actual typealias DateLocale = Locale

actual class DateFormatter private constructor(private val formatter: DateTimeFormatter) {
  actual fun format(date: LocalDate): String = formatter.format(date.toJavaLocalDate())

  actual fun format(time: LocalTime): String = formatter.format(time.toJavaLocalTime())

  actual fun format(dateTime: LocalDateTime): String =
      formatter.format(dateTime.toJavaLocalDateTime())

  actual companion object {
    actual fun ofPattern(pattern: String, locale: DateLocale): DateFormatter =
        DateFormatter(DateTimeFormatter.ofPattern(pattern, locale))

    actual fun ofLocalizedDate(style: DateStyle, locale: DateLocale): DateFormatter =
        DateFormatter(DateTimeFormatter.ofLocalizedDate(style.toJava()).withLocale(locale))

    actual fun ofLocalizedDateTime(
        dateStyle: DateStyle,
        timeStyle: DateStyle,
        locale: DateLocale,
    ): DateFormatter =
        DateFormatter(
            DateTimeFormatter.ofLocalizedDateTime(dateStyle.toJava(), timeStyle.toJava())
                .withLocale(locale)
        )
  }
}

private fun DateStyle.toJava(): FormatStyle = FormatStyle.valueOf(name)

actual fun defaultDateLocale(): DateLocale = Locale.getDefault(Locale.Category.FORMAT)

actual fun firstDayOfWeek(locale: DateLocale): DayOfWeek =
    WeekFields.of(locale).firstDayOfWeek.toKotlinDayOfWeek()

actual fun narrowDayName(day: DayOfWeek, locale: DateLocale): String =
    day.toJavaDayOfWeek().getDisplayName(TextStyle.NARROW, locale)
