// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterFullStyle
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSDateFormatterStyle
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.Foundation.timeZoneForSecondsFromGMT

actual class DateLocale(val platform: NSLocale) {
  constructor(identifier: String) : this(NSLocale(localeIdentifier = identifier))

  // By identifier, so that what is remembered per locale is not rebuilt on every recomposition.
  override fun equals(other: Any?) =
      other is DateLocale && other.platform.localeIdentifier == platform.localeIdentifier

  override fun hashCode() = platform.localeIdentifier.hashCode()
}

// A date without a zone is written as if it were in UTC, so no daylight saving change can move it.
private fun utc() = NSTimeZone.timeZoneForSecondsFromGMT(0)

private fun gregorian(locale: NSLocale): NSCalendar =
    NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).also {
      it.locale = locale
      it.timeZone = utc()
    }

private fun formatterFor(locale: DateLocale): NSDateFormatter =
    NSDateFormatter().also {
      it.locale = locale.platform
      it.calendar = gregorian(locale.platform)
      it.timeZone = utc()
    }

actual class DateFormatter private constructor(private val formatter: NSDateFormatter) {
  actual fun format(date: LocalDate): String = format(date.atTime(12, 0))

  actual fun format(time: LocalTime): String = format(LocalDate(2000, 1, 1).atTime(time))

  actual fun format(dateTime: LocalDateTime): String {
    val components = NSDateComponents()
    components.year = dateTime.year.toLong()
    components.month = (dateTime.month.ordinal + 1).toLong()
    components.day = dateTime.day.toLong()
    components.hour = dateTime.hour.toLong()
    components.minute = dateTime.minute.toLong()
    components.second = dateTime.second.toLong()
    val date = checkNotNull(gregorian(formatter.locale).dateFromComponents(components))
    return formatter.stringFromDate(date)
  }

  actual companion object {
    actual fun ofPattern(pattern: String, locale: DateLocale): DateFormatter =
        DateFormatter(formatterFor(locale).also { it.dateFormat = pattern })

    actual fun ofLocalizedDate(style: DateStyle, locale: DateLocale): DateFormatter =
        DateFormatter(
            formatterFor(locale).also {
              it.dateStyle = style.toPlatform()
              it.timeStyle = NSDateFormatterNoStyle
            }
        )

    actual fun ofLocalizedDateTime(
        dateStyle: DateStyle,
        timeStyle: DateStyle,
        locale: DateLocale,
    ): DateFormatter =
        DateFormatter(
            formatterFor(locale).also {
              it.dateStyle = dateStyle.toPlatform()
              it.timeStyle = timeStyle.toPlatform()
            }
        )
  }
}

private fun DateStyle.toPlatform(): NSDateFormatterStyle =
    when (this) {
      DateStyle.SHORT -> NSDateFormatterShortStyle
      DateStyle.MEDIUM -> NSDateFormatterMediumStyle
      DateStyle.LONG -> NSDateFormatterLongStyle
      DateStyle.FULL -> NSDateFormatterFullStyle
    }

actual fun defaultDateLocale(): DateLocale = DateLocale(NSLocale.currentLocale)

// NSCalendar counts the days of the week from Sunday, which is 1.
actual fun firstDayOfWeek(locale: DateLocale): DayOfWeek {
  val fromSunday = gregorianWeek(locale.platform).firstWeekday.toInt()
  return DayOfWeek.entries.first { it.isoDayNumber % 7 + 1 == fromSunday }
}

private fun gregorianWeek(locale: NSLocale): NSCalendar =
    (locale.objectForKey(platform.Foundation.NSLocaleCalendar) as NSCalendar).also {
      it.locale = locale
    }

actual fun narrowDayName(day: DayOfWeek, locale: DateLocale): String =
    formatterFor(locale).veryShortStandaloneWeekdaySymbols[day.isoDayNumber % 7] as String
