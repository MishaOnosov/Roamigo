// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip

import com.swent.roamigo.model.time.DateFormatter
import java.util.Locale
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TripDateRangeTest {
  @Test
  fun sameMonthUsesTheCompactFigmaRange() {
    assertEquals(
        "12 – 19 Oct",
        formatTripDateRange(
            LocalDate(2026, 10, 12),
            LocalDate(2026, 10, 19),
            Locale.ENGLISH,
        ),
    )
  }

  @Test
  fun crossingMonthsRetainsBothMonthNames() {
    assertEquals(
        "30 Oct – 2 Nov",
        formatTripDateRange(
            LocalDate(2026, 10, 30),
            LocalDate(2026, 11, 2),
            Locale.ENGLISH,
        ),
    )
  }

  @Test
  fun crossingYearsRetainsBothYears() {
    assertEquals(
        "30 Dec 2026 – 2 Jan 2027",
        formatTripDateRange(
            LocalDate(2026, 12, 30),
            LocalDate(2027, 1, 2),
            Locale.ENGLISH,
        ),
    )
  }

  @Test
  fun monthNamesFollowTheDisplayLocale() {
    val start = LocalDate(2026, 10, 12)
    val end = LocalDate(2026, 10, 19)
    val month = DateFormatter.ofPattern("MMM", Locale.FRENCH).format(end)
    assertEquals("12 – 19 $month", formatTripDateRange(start, end, Locale.FRENCH))
  }
}
