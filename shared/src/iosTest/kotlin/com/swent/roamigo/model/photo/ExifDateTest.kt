// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExifDateTest {
  private val now = 2_000_000_000_000L

  @Test
  fun theOffsetTheCameraWroteDecidesTheInstant() {
    // 2026-01-02 09:00 in Tokyo is 2026-01-02T00:00:00Z.
    assertEquals(1_767_312_000_000L, exifTakenAtMillis("2026:01:02 09:00:00", "+09:00", now))
  }

  @Test
  fun datesNoCameraWithASetClockWritesAreUnknown() {
    assertNull(exifTakenAtMillis("1980:01:01 00:00:00", "+00:00", now))
    assertNull(exifTakenAtMillis("2099:01:01 00:00:00", "+00:00", now))
    assertNull(exifTakenAtMillis("not a date", null, now))
    assertNull(exifTakenAtMillis(null, null, now))
  }
}
