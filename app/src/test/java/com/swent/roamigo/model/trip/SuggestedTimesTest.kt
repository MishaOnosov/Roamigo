// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestedTimesTest {
  private fun time(text: String) = LocalTime.parse(text)

  @Test
  fun anEmptyDayFillsTheUsualTimesInOrder() {
    val busy = mutableListOf<BusyTime>()
    val times = List(3) { suggestTime(busy).also { busy += BusyTime(it) } }

    assertEquals(listOf(time("09:00"), time("11:30"), time("15:00")), times)
  }

  @Test
  fun nothingIsSuggestedDuringOrRightNextToAnActivity() {
    val tour = BusyTime(time("08:30"), time("14:00"))

    assertEquals(time("15:00"), suggestTime(listOf(tour)))
    assertEquals(time("11:30"), suggestTime(listOf(BusyTime(time("10:00")))))
  }

  @Test
  fun aCrowdedDayStillGetsItsOwnTimeAndAFullOneNoon() {
    val crowded = (8..21).map { BusyTime(LocalTime(it, 0)) }
    val free = suggestTime(crowded)

    assertTrue(crowded.none { it.start == free })
    assertEquals(time("12:00"), suggestTime(listOf(BusyTime(time("00:00"), time("23:59")))))
  }
}
