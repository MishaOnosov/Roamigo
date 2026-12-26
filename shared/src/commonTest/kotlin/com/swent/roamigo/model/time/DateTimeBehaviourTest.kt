// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant

/** The behaviour the app had with java.time, checked on every platform. */
class DateTimeBehaviourTest {
  private val zurich = TimeZone.of("Europe/Zurich")

  @Test
  fun aTimeInTheSpringGapMovesForwardByTheGap() {
    assertEquals(
        Instant.parse("2026-03-29T01:30:00Z"),
        LocalDateTime(2026, 3, 29, 2, 30).toInstant(zurich),
    )
  }

  @Test
  fun aRepeatedAutumnTimeTakesTheEarlierOffset() {
    assertEquals(
        Instant.parse("2026-10-25T00:30:00Z"),
        LocalDateTime(2026, 10, 25, 2, 30).toInstant(zurich),
    )
  }

  @Test
  fun aDayWithoutMidnightStartsAtItsFirstTime() {
    val santiago = TimeZone.of("America/Santiago")

    assertEquals(
        Instant.parse("2026-09-06T04:00:00Z"),
        LocalDate(2026, 9, 6).atStartOfDayIn(santiago),
    )
  }

  @Test
  fun addingMonthsStopsAtTheEndOfAShorterMonth() {
    assertEquals(LocalDate(2026, 2, 28), LocalDate(2026, 1, 31).plusMonths(1))
    assertEquals(LocalDate(2028, 2, 29), LocalDate(2028, 3, 31).minusMonths(1))
    assertEquals(YearMonth(2027, 1), YearMonth(2026, 12).plusMonths(1))
  }

  @Test
  fun storedTextKeepsItsForm() {
    assertEquals("2026-01-05", LocalDate(2026, 1, 5).toString())
    assertEquals("09:00", LocalTime(9, 0).toString())
    assertEquals("09:00:05", LocalTime(9, 0, 5).toString())
    assertEquals("2026-01-05T09:00", LocalDateTime(2026, 1, 5, 9, 0).toString())
    assertEquals("1970-01-01T00:00:05Z", Instant.fromEpochSeconds(5).toString())
    assertEquals("1970-01-01T00:00:05.120Z", Instant.fromEpochSeconds(5, 120_000_000).toString())
    assertEquals("1970-01-01T00:00:05.000001Z", Instant.fromEpochSeconds(5, 1_000).toString())
  }

  // Every parsing failure is an IllegalArgumentException, not java.time's DateTimeException.
  @Test
  fun badTextIsRejected() {
    assertFailsWith<IllegalArgumentException> { LocalDate.parse("2026-1-1") }
    assertFailsWith<IllegalArgumentException> { LocalDate.parse("2026-02-30") }
    assertFailsWith<IllegalArgumentException> { LocalTime.parse("9:00") }
    assertFailsWith<IllegalArgumentException> { TimeZone.of("Mars/Olympus") }
    assertFailsWith<IllegalArgumentException> { Instant.parse("2026-01-01T00:00Z") }
  }

  // java.time accepted both; the app only ever writes what Instant.toString produces.
  @Test
  fun midnightAsHour24AndLeapSecondsAreNoLongerAccepted() {
    assertFailsWith<IllegalArgumentException> { Instant.parse("2026-01-01T24:00:00Z") }
    assertFailsWith<IllegalArgumentException> { Instant.parse("2026-12-31T23:59:60Z") }
  }

  // java.time threw when a value left its range.
  @Test
  fun instantsOutOfRangeAreClamped() {
    val far = Instant.fromEpochSeconds(Long.MAX_VALUE)

    assertEquals(Long.MAX_VALUE, far.toEpochMilliseconds())
  }

  @Test
  fun truncatingToMicrosecondsDropsTheRest() {
    assertEquals(
        Instant.fromEpochSeconds(-1, 999_999_000),
        Instant.fromEpochSeconds(-1, 999_999_999).truncatedToMicros(),
    )
  }

  @Test
  fun addingMinutesToATimeGoesRoundMidnight() {
    assertEquals(LocalTime(0, 29), LocalTime(23, 59).plusMinutes(30))
    assertEquals(LocalTime(23, 30), LocalTime(0, 0).minusMinutes(30))
    assertEquals(LocalTime(9, 0, 5, 1), LocalTime(9, 0, 5, 1).plusMinutes(1_440))
  }

  @Test
  fun aFixedClockReadsItsDayInItsZone() {
    val instant = Instant.parse("2026-01-01T23:30:00Z")

    assertEquals(LocalDate(2026, 1, 2), ZonedClock.fixed(instant, zurich).today())
    assertEquals(LocalDate(2026, 1, 1), ZonedClock.fixed(instant, TimeZone.UTC).today())
  }

  @Test
  fun formattersWriteDatesAndTimes() {
    val english = defaultDateLocale()
    val date = LocalDate(2026, 3, 29)

    assertEquals("29/03/2026", DateFormatter.ofPattern("dd/MM/yyyy", english).format(date))
    assertEquals("02:30", DateFormatter.ofPattern("HH:mm", english).format(LocalTime(2, 30)))
  }

  // The device's locale differs between machines, so only what holds in every locale is checked.
  @Test
  fun theDeviceLocaleNamesItsWeekAndWritesItsStyles() {
    val locale = defaultDateLocale()

    firstDayOfWeek(locale)
    assertTrue(DayOfWeek.entries.all { narrowDayName(it, locale).isNotBlank() })
    assertTrue(
        DateFormatter.ofLocalizedDateTime(DateStyle.MEDIUM, DateStyle.SHORT, locale)
            .format(LocalDateTime(2026, 3, 29, 2, 30))
            .contains("2026")
    )
  }
}
