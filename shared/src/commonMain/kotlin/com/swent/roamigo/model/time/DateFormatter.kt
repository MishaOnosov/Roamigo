// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** The platform's locale: `java.util.Locale` on Android. */
expect class DateLocale

/** How long a localised date or time is written. */
enum class DateStyle {
  SHORT,
  MEDIUM,
  LONG,
  FULL,
}

/** Writes dates and times the way the platform does, since kotlinx-datetime has no locales. */
expect class DateFormatter {
  fun format(date: LocalDate): String

  fun format(time: LocalTime): String

  fun format(dateTime: LocalDateTime): String

  companion object {
    /** A Unicode date pattern such as "EEE d MMM". */
    fun ofPattern(pattern: String, locale: DateLocale): DateFormatter

    /** The locale's own way of writing a date. */
    fun ofLocalizedDate(style: DateStyle, locale: DateLocale): DateFormatter

    /** The locale's own way of writing a date with a time. */
    fun ofLocalizedDateTime(
        dateStyle: DateStyle,
        timeStyle: DateStyle,
        locale: DateLocale,
    ): DateFormatter
  }
}

/** The locale the device formats dates with. */
expect fun defaultDateLocale(): DateLocale

/** The day weeks start on in [locale]. */
expect fun firstDayOfWeek(locale: DateLocale): DayOfWeek

/** The shortest name of [day] in [locale], such as "M". */
expect fun narrowDayName(day: DayOfWeek, locale: DateLocale): String
