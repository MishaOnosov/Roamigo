// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.TripLocation
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class WalkingDaySorterTest {
  private val sorter = WalkingDaySorter()

  // Places on one line, about 1.1 km per step.
  private fun stop(name: String, step: Int, time: String) =
      DayStop(name, name, TripLocation(48.0 + step * 0.01, 2.0, name), LocalTime.parse(time))

  private fun List<DayStop>.plan() = map { "${it.start} ${it.name}" }

  @Test
  fun nearbyPlacesAreVisitedTogetherInTheSameSlotsWithTheFirstStayingFirst() {
    val day =
        listOf(
            stop("Sacré-Cœur", 0, "09:00"),
            stop("Orsay", 5, "11:30"),
            stop("Notre-Dame", 1, "15:00"),
        )

    assertEquals(
        listOf("09:00 Sacré-Cœur", "11:30 Notre-Dame", "15:00 Orsay"),
        sorter.sort(day.reversed()).plan(),
    )
  }

  @Test
  fun aMealKeepsItsMealTime() {
    val day =
        listOf(
            stop("Museum", 0, "09:00"),
            stop("Lunch at the market", 9, "12:30"),
            stop("Park", 1, "15:00"),
        )

    assertEquals(day.plan(), sorter.sort(day).plan())
  }

  @Test
  fun aMealAtNoMealTimeMovesToOne() {
    val day =
        listOf(
            stop("Museum", 0, "09:00"),
            stop("Park", 1, "12:00"),
            stop("Dinner", 2, "16:00"),
            stop("Tower", 3, "19:00"),
        )

    assertEquals("19:00 Dinner", sorter.sort(day).plan().last())
  }

  @Test
  fun anOrderThatSavesNothingWorthItIsKept() {
    val day = listOf(stop("A", 0, "09:00"), stop("B", 1, "11:00"), stop("C", 2, "14:00"))

    assertEquals(day.plan(), sorter.sort(day).plan())
    assertEquals(emptyList<DayStop>(), sorter.sort(emptyList()))
  }

  @Test
  fun aPlaceWithoutCoordinatesDoesNotMove() {
    val unknown = DayStop("x", "x", TripLocation(Double.NaN, 2.0, "x"), LocalTime(11, 0))
    val day = listOf(stop("A", 0, "09:00"), unknown, stop("B", 5, "13:00"), stop("C", 1, "15:00"))

    assertEquals("11:00 x", sorter.sort(day).plan()[1])
  }

  @Test
  fun aLongDayIsStillImprovedAndKeepsItsSlots() {
    val day =
        (0..11).map { stop("s$it", if (it % 2 == 0) it else 20 - it, "%02d:00".format(8 + it)) }

    val sorted = sorter.sort(day)

    assertEquals(day.map { it.start }, sorted.map { it.start })
    assertEquals(day.map { it.id }.toSet(), sorted.map { it.id }.toSet())
    assertEquals("s0", sorted.first().id)
  }
}
