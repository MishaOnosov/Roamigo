// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_next_weekend
import com.swent.roamigo.shared.resources.c2_one_week
import com.swent.roamigo.shared.resources.c2_this_weekend
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.nextOrSame
import org.jetbrains.compose.resources.StringResource

/** The date ranges that can be chosen with one tap. */
enum class QuickDates(val label: StringResource) {
  THIS_WEEKEND(Res.string.c2_this_weekend),
  NEXT_WEEKEND(Res.string.c2_next_weekend),
  ONE_WEEK(Res.string.c2_one_week);

  /**
   * The first and last day of this choice, seen from [today]. A week starts on [chosenStart] when
   * that day is not already past. On a Sunday, this weekend is only that day.
   */
  fun range(today: LocalDate, chosenStart: LocalDate?): Pair<LocalDate, LocalDate> {
    val sunday = today.nextOrSame(DayOfWeek.SUNDAY)
    return when (this) {
      THIS_WEEKEND -> maxOf(today, sunday.minusDays(1)) to sunday
      NEXT_WEEKEND -> sunday.plusDays(6) to sunday.plusDays(7)
      ONE_WEEK -> {
        val start = chosenStart?.takeUnless { it.isBefore(today) } ?: today
        start to start.plusDays(6)
      }
    }
  }
}
