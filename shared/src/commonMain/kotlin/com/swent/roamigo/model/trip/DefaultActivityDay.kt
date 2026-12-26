// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate

/**
 * The day a new activity is offered on, for a trip from [start] to [end].
 *
 * The day the user [tapped] always wins. Otherwise it is [today] while the trip runs, so a day that
 * has passed is never offered, and before the trip the first day with nothing in [plannedDays].
 * When every day is planned, or the trip is over, it is the first day.
 */
fun defaultActivityDay(
    start: LocalDate,
    end: LocalDate,
    today: LocalDate,
    plannedDays: Set<LocalDate>,
    tapped: LocalDate? = null,
): LocalDate =
    when {
      tapped != null -> tapped
      today in start..end -> today
      today > end -> start
      else ->
          generateSequence(start) { it.plusDays(1) }
              .takeWhile { it <= end }
              .firstOrNull { it !in plannedDays } ?: start
    }
