// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atTime

private val EXIF_DATE_TIME = Regex("""(\d{4}):(\d{2}):(\d{2}) (\d{2}):(\d{2}):(\d{2})""")

/**
 * Reads EXIF's "yyyy:MM:dd HH:mm:ss" as leniently as the app always has: a day past the end of its
 * month becomes the month's last day, and 24:00:00 is the start of the next day.
 *
 * @throws IllegalArgumentException if [text] is not such a date and time.
 */
internal fun parseExifDateTime(text: String): LocalDateTime {
  val match = requireNotNull(EXIF_DATE_TIME.matchEntire(text)) { "Not an EXIF date: $text" }
  val (year, month, day, hour, minute, second) =
      match.destructured.toList().map { it.toInt() }.let(::ExifFields)
  require(year >= 1 && day in 1..31) { "Not an EXIF date: $text" }
  val date = LocalDate(year, month, minOf(day, YearMonth(year, month).numberOfDays))
  return if (hour == 24 && minute == 0 && second == 0) date.plusDays(1).atTime(0, 0)
  else date.atTime(hour, minute, second)
}

/** Reads an EXIF UTC offset such as "+02:00"; a zone name is not an offset. */
internal fun exifOffset(text: String): TimeZone {
  require(text.startsWith('+') || text.startsWith('-') || text == "Z") { "Not an offset: $text" }
  return TimeZone.of(text)
}

private class ExifFields(private val values: List<Int>) {
  operator fun component1() = values[0]

  operator fun component2() = values[1]

  operator fun component3() = values[2]

  operator fun component4() = values[3]

  operator fun component5() = values[4]

  operator fun component6() = values[5]
}
