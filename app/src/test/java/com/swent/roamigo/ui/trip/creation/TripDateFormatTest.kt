// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TripDateFormatTest {
  private val today = LocalDate(2026, 9, 1)

  private fun range(start: String, end: String, withWeekday: Boolean = true) =
      tripDateRange(LocalDate.parse(start), LocalDate.parse(end), today, withWeekday)

  @Test
  fun rangeRepeatsOnlyWhatDiffers() {
    assertEquals("Mon 12 – Mon 19 Oct", range("2026-10-12", "2026-10-19"))
    assertEquals("Fri 30 Oct – Mon 2 Nov", range("2026-10-30", "2026-11-02"))
    assertEquals("Wed 30 Dec 2026 – Sat 2 Jan 2027", range("2026-12-30", "2027-01-02"))
    assertEquals("12 – 19 Oct", range("2026-10-12", "2026-10-19", withWeekday = false))
  }

  @Test
  fun anotherYearIsWrittenOnceAndOneDayIsASingleDate() {
    assertEquals("Sun 10 – Sun 17 Jan 2027", range("2027-01-10", "2027-01-17"))
    assertEquals("Mon 12 Oct", range("2026-10-12", "2026-10-12"))
  }

  @Test
  fun sameMonthOfDifferentYearsKeepsBothMonths() {
    assertEquals("Fri 1 Jan 2027 – Sat 1 Jan 2028", range("2027-01-01", "2028-01-01"))
  }
}
