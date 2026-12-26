// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultActivityDayTest {
  private val start = LocalDate(2026, 12, 30)
  private val end = LocalDate(2027, 1, 3)

  private fun day(today: LocalDate, vararg planned: LocalDate, tapped: LocalDate? = null) =
      defaultActivityDay(start, end, today, planned.toSet(), tapped)

  @Test
  fun theTappedDayWinsEvenOverToday() {
    assertEquals(end, day(today = start, tapped = end))
    assertEquals(start, day(today = end, tapped = start))
  }

  @Test
  fun aRunningTripOffersTodayAndNeverAPastDay() {
    val today = start.plusDays(2)

    assertEquals(today, day(today))
    assertEquals(today, day(today, today))
    assertEquals(start, day(start))
    assertEquals(end, day(end, end))
  }

  @Test
  fun anUpcomingTripOffersTheNextDayWithNothingPlanned() {
    val before = start.minusDays(10)

    assertEquals(start, day(before))
    assertEquals(start.plusDays(2), day(before, start, start.plusDays(1)))
  }

  @Test
  fun aFullyPlannedOrFinishedTripFallsBackToTheFirstDay() {
    val everyDay = (0L..4L).map { start.plusDays(it) }.toTypedArray()

    assertEquals(start, day(start.minusDays(1), *everyDay))
    assertEquals(start, day(end.plusDays(1)))
  }
}
