// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The expected values are what `DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")` read. */
class ExifDateTimeTest {
  @Test
  fun readsAnExifDateAndTime() {
    assertEquals(LocalDateTime(2024, 2, 29, 10, 5, 7), parseExifDateTime("2024:02:29 10:05:07"))
  }

  @Test
  fun aDayPastTheEndOfItsMonthBecomesTheLastDay() {
    assertEquals(LocalDateTime(2023, 2, 28, 10, 0), parseExifDateTime("2023:02:31 10:00:00"))
    assertEquals(LocalDateTime(2023, 4, 30, 10, 0), parseExifDateTime("2023:04:31 10:00:00"))
  }

  @Test
  fun hourTwentyFourIsTheStartOfTheNextDay() {
    assertEquals(LocalDateTime(2024, 1, 1, 0, 0), parseExifDateTime("2023:12:31 24:00:00"))
  }

  @Test
  fun rejectsWhatIsNotAnExifDate() {
    listOf(
            "",
            "    :  :     :  :  ",
            "0000:00:00 00:00:00",
            "0000:01:01 10:00:00",
            "2023:02:32 10:00:00",
            "2023:13:01 10:00:00",
            "2023:01:01 24:00:01",
            "2023:01:01 23:59:60",
            "2023:1:01 10:00:00",
            "2023-01-01 10:00:00",
        )
        .forEach { text ->
          assertThrows(text, IllegalArgumentException::class.java) { parseExifDateTime(text) }
        }
  }

  @Test
  fun readsOffsetsButNotZoneNames() {
    assertEquals("+02:00", exifOffset("+02:00").id)
    assertEquals("Z", exifOffset("Z").id)
    assertThrows(IllegalArgumentException::class.java) { exifOffset("Europe/Zurich") }
    assertThrows(IllegalArgumentException::class.java) { exifOffset("+25:00") }
  }
}
