// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldMapModelTest {
  private val today = LocalDate(2026, 12, 6)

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

  private val paris = marker("paris")
  private val tokyo = marker("tokyo", 35.6, 139.6)
  private val london = marker("london", 51.5, -0.12)

  private fun ids(cluster: PinCluster) = cluster.markers.map { it.tripId }

  @Test
  fun theCameraShowsEveryTripUntilOneIsSelected() {
    val markers = listOf(paris, tokyo)

    val all = worldCameraOf(markers, null)

    assertEquals(WORLD_MAX_ZOOM, (all as WorldCamera.Fit).maxZoom, 0.0)
    assertTrue(all.viewport is TripMapViewport.FitAll)
    assertEquals(all, worldCameraOf(markers, "unknown"))
    assertEquals(WorldCamera.Trip(MapCoordinate(35.6, 139.6)), worldCameraOf(markers, "tokyo"))
  }

  @Test
  fun anOpenedPinIsZoomedIntoOrCentredWhenItsTripsShareACity() {
    val apart = worldCameraOf(listOf(paris, london, tokyo), null, listOf("paris", "london"))

    assertEquals(CLUSTER_MAX_ZOOM, (apart as WorldCamera.Fit).maxZoom, 0.0)
    assertEquals(2, (apart.viewport as TripMapViewport.FitAll).coordinates.size)

    val together = worldCameraOf(listOf(paris, marker("again")), null, listOf("paris", "again"))

    assertEquals(WorldCamera.Trip(MapCoordinate(48.85, 2.35)), together)
  }

  @Test
  fun pinsFarApartStayOnTheirOwn() {
    val clusters = clusterPins(listOf(paris, tokyo), zoom = 2.0)

    assertEquals(listOf(listOf("paris"), listOf("tokyo")), clusters.map(::ids))
  }

  @Test
  fun overlappingPinsBecomeOneAtARealCityAndPartWhenZoomedIn() {
    val markers = listOf(paris, london)

    assertEquals(listOf(listOf("paris", "london")), clusterPins(markers, 1.0).map(::ids))
    assertEquals(listOf(listOf("london", "paris")), clusterPins(markers, 1.0, "london").map(::ids))
    assertEquals(2, clusterPins(markers, 8.0).size)
    assertTrue(canSeparate(markers))
  }

  @Test
  fun tripsToTheSameCityNeverPart() {
    val markers = (1..12).map { marker("trip-$it") }

    for (zoom in listOf(0.0, 3.0, CLUSTER_MAX_ZOOM)) {
      assertEquals(12, clusterPins(markers, zoom).single().markers.size)
    }
    assertFalse(canSeparate(markers))
  }

  @Test
  fun pinsEitherSideOfTheDateLineAreGrouped() {
    val markers = listOf(marker("east", 0.0, 179.9), marker("west", 0.0, -179.9))

    assertEquals(1, clusterPins(markers, zoom = 3.0).size)
  }

  @Test
  fun aPoleDoesNotBreakTheGrouping() {
    assertEquals(1, clusterPins(listOf(marker("a", 90.0, 0.0), marker("b", 90.0, 0.0)), 3.0).size)
  }
}
