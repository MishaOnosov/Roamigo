// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateLocale
import kotlinx.datetime.LocalDate

/**
 * Formats a trip's first and last days as the compact Figma range, such as "12 – 19 Oct". Both
 * months, or both years, are kept when the trip crosses that boundary.
 *
 * @param start the first calendar day of the trip.
 * @param end the last calendar day of the trip.
 * @param locale the locale of the month names.
 */
fun formatTripDateRange(start: LocalDate, end: LocalDate, locale: DateLocale): String {
  val pattern = if (start.year == end.year) "d MMM" else "d MMM yyyy"
  val formatter = DateFormatter.ofPattern(pattern, locale)
  val startText =
      if (start.year == end.year && start.month == end.month) start.day.toString()
      else formatter.format(start)
  return "$startText – ${formatter.format(end)}"
}
