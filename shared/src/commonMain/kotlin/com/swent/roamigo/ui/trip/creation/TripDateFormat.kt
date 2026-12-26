// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.ui.trip.englishDateLocale
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.currentDay
import kotlinx.datetime.LocalDate

/** "Sun 12 Oct", with the year only when [withYear] is set. */
fun tripDay(date: LocalDate, withYear: Boolean): String =
    formatter(if (withYear) "EEE d MMM yyyy" else "EEE d MMM").format(date)

/** Whether the years of a trip must be written, because they are not all the current one. */
fun needsYear(start: LocalDate, end: LocalDate, today: LocalDate = currentDay()) =
    start.year != today.year || end.year != today.year

/**
 * The shortest unambiguous range: "Sun 12 – Sun 19 Oct", "Thu 30 Oct – Sun 2 Nov", or "Wed 30 Dec
 * 2026 – Sat 2 Jan 2027". A one-day trip is a single date.
 */
fun tripDateRange(
    start: LocalDate,
    end: LocalDate,
    today: LocalDate = currentDay(),
    withWeekday: Boolean = true,
): String {
  val day = if (withWeekday) "EEE d" else "d"
  val last =
      formatter(if (needsYear(start, end, today)) "$day MMM yyyy" else "$day MMM").format(end)
  if (start == end) return last
  val firstPattern =
      when {
        start.year != end.year -> "$day MMM yyyy"
        start.month != end.month -> "$day MMM"
        else -> day
      }
  return "${formatter(firstPattern).format(start)} – $last"
}

private fun formatter(pattern: String) = DateFormatter.ofPattern(pattern, englishDateLocale)
