// AI assistance was used for implementation support.
package com.swent.roamigo.model

import com.google.firebase.Timestamp
import com.swent.roamigo.model.time.toLocalDate
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class TimestampMappingTest {
  @Test
  fun conversionPreservesSecondsAndNanoseconds() {
    val instant = Instant.fromEpochSeconds(1_900_000_000, 123_456_789)

    assertEquals(Timestamp(1_900_000_000, 123_456_789), instant.toFirebaseTimestamp())
  }

  @Test
  fun conversionPreservesDatesBeforeEpoch() {
    val instant = Instant.fromEpochSeconds(-1, 500_000_000)

    assertEquals(Timestamp(-1, 500_000_000), instant.toFirebaseTimestamp())
  }

  @Test
  fun timestampConversionPreservesSecondsAndNanoseconds() {
    val timestamp = Timestamp(1_900_000_000, 123_456_789)

    assertEquals(Instant.fromEpochSeconds(1_900_000_000, 123_456_789), timestamp.toDomainInstant())
  }

  @Test
  fun localDateFollowsTheZoneNotUtc() {
    // 23:30 UTC on 31 December is already 1 January in Zurich.
    val timestamp = Instant.parse("2026-12-31T23:30:00Z").toFirebaseTimestamp()

    assertEquals(LocalDate(2027, 1, 1), timestamp.toLocalDate(ZURICH))
    assertEquals(LocalDate(2026, 12, 31), timestamp.toLocalDate(TimeZone.of("UTC")))
  }

  @Test
  fun localDateTimeKeepsSubMillisecondPrecision() {
    val timestamp = Timestamp(1_900_000_000, 123_456_789)

    assertEquals(
        LocalDateTime(2030, 3, 17, 18, 46, 40, 123_456_789),
        timestamp.toLocalDateTime(ZURICH),
    )
  }

  private companion object {
    val ZURICH: TimeZone = TimeZone.of("Europe/Zurich")
  }
}
