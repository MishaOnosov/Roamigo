// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "Sun 12 Oct", with the year only when [withYear] is set. */
internal fun tripDay(date: LocalDate, withYear: Boolean): String =
    date.format(formatter(if (withYear) "EEE d MMM yyyy" else "EEE d MMM"))

/** Whether the years of a trip must be written, because they are not all the current one. */
internal fun needsYear(start: LocalDate, end: LocalDate, today: LocalDate = LocalDate.now()) =
    start.year != today.year || end.year != today.year

/**
 * The shortest unambiguous range: "Sun 12 – Sun 19 Oct", "Thu 30 Oct – Sun 2 Nov", or "Wed 30 Dec
 * 2026 – Sat 2 Jan 2027". A one-day trip is a single date.
 */
internal fun tripDateRange(
    start: LocalDate,
    end: LocalDate,
    today: LocalDate = LocalDate.now(),
    withWeekday: Boolean = true,
): String {
  val day = if (withWeekday) "EEE d" else "d"
  val last =
      end.format(formatter(if (needsYear(start, end, today)) "$day MMM yyyy" else "$day MMM"))
  if (start == end) return last
  val firstPattern =
      when {
        start.year != end.year -> "$day MMM yyyy"
        start.month != end.month -> "$day MMM"
        else -> day
      }
  return "${start.format(formatter(firstPattern))} – $last"
}

private fun formatter(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
