// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldMapModelTest {
  private val today = LocalDate.of(2026, 12, 6)

  private fun marker(id: String, latitude: Double = 48.85, longitude: Double = 2.35) =
      TripMarkerUiState(
          id = id,
          tripId = id,
          title = id,
          locationName = id,
          latitude = latitude,
          longitude = longitude,
      )

  @Test
  fun aTripIsUpcomingInProgressOrPast() {
    assertEquals(TripStage.UPCOMING, tripStageOf(today.plusDays(1), today.plusDays(2), today))
    assertEquals(TripStage.UPCOMING, tripStageOf(today.plusDays(90), today.plusDays(95), today))
    assertEquals(TripStage.IN_PROGRESS, tripStageOf(today, today, today))
    assertEquals(TripStage.PAST, tripStageOf(today.minusDays(3), today.minusDays(1), today))
    assertNull(tripStageOf(today, null, today))
    assertNull(tripStageOf(null, today, today))
  }

  @Test
  fun theCameraShowsEveryTripUntilOneIsSelected() {
    val markers = listOf(marker("paris"), marker("tokyo", 35.6, 139.6))

    val all = worldCameraOf(markers, null)

    assertTrue((all as WorldCamera.Overview).viewport is TripMapViewport.FitAll)
    assertEquals(all, worldCameraOf(markers, "unknown"))
    assertEquals(
        WorldCamera.Trip(MapCoordinate(35.6, 139.6)),
        worldCameraOf(markers, "tokyo"),
    )
  }

  @Test
  fun pinsFarApartStayOnTheirCities() {
    val places = spreadPins(listOf(marker("paris"), marker("tokyo", 35.6, 139.6)), zoom = 2.0)

    assertEquals(MapCoordinate(48.85, 2.35), places["paris"])
    assertEquals(MapCoordinate(35.6, 139.6), places["tokyo"])
  }

  @Test
  fun tripsToTheSameCityAreAllDrawnApartAndTheSelectedOneStays() {
    val markers = (1..12).map { marker("trip-$it") }

    for (zoom in listOf(0.0, 3.0, 10.0)) {
      val places = spreadPins(markers, zoom, firstId = "trip-5")

      assertEquals(12, places.values.distinct().size)
      assertEquals(MapCoordinate(48.85, 2.35), places["trip-5"])
    }
  }

  @Test
  fun pinsEitherSideOfTheDateLineAreSpreadToo() {
    val places =
        spreadPins(listOf(marker("east", 0.0, 179.9), marker("west", 0.0, -179.9)), zoom = 3.0)

    assertEquals(MapCoordinate(0.0, 179.9), places["east"])
    assertTrue(abs(places.getValue("west").longitude - -179.9) > 1.0)
  }

  @Test
  fun aPoleDoesNotBreakTheSpread() {
    val places = spreadPins(listOf(marker("a", 90.0, 0.0), marker("b", 90.0, 0.0)), zoom = 3.0)

    assertTrue(places.values.all { it.latitude.isFinite() && it.longitude.isFinite() })
  }
}
