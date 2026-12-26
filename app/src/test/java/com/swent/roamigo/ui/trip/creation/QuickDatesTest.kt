// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickDatesTest {
  // 24 December 2026 is a Thursday.
  private val thursday = LocalDate(2026, 12, 24)
  private val saturday = thursday.plusDays(2)
  private val sunday = thursday.plusDays(3)

  @Test
  fun thisWeekendIsTheComingSaturdayAndSunday() {
    assertEquals(saturday to sunday, QuickDates.THIS_WEEKEND.range(thursday, null))
    assertEquals(saturday to sunday, QuickDates.THIS_WEEKEND.range(saturday, null))
  }

  @Test
  fun onASundayThisWeekendIsOnlyThatDay() {
    assertEquals(sunday to sunday, QuickDates.THIS_WEEKEND.range(sunday, null))
  }

  @Test
  fun nextWeekendIsAWeekAfterThisOneAndCrossesTheYear() {
    assertEquals(
        LocalDate(2027, 1, 2) to LocalDate(2027, 1, 3),
        QuickDates.NEXT_WEEKEND.range(thursday, null),
    )
  }

  @Test
  fun aWeekStartsOnTheChosenDayUnlessItIsPast() {
    val chosen = LocalDate(2026, 12, 28)
    assertEquals(chosen to chosen.plusDays(6), QuickDates.ONE_WEEK.range(thursday, chosen))
    assertEquals(
        thursday to thursday.plusDays(6),
        QuickDates.ONE_WEEK.range(thursday, thursday.minusDays(1)),
    )
    assertEquals(thursday to thursday.plusDays(6), QuickDates.ONE_WEEK.range(thursday, null))
  }
}
