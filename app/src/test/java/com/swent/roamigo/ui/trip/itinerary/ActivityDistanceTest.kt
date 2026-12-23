// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.itinerary

import com.swent.roamigo.model.TripLocation
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityDistanceTest {
  private fun at(latitude: Double, longitude: Double) = TripLocation(latitude, longitude, "Place")

  private val belem = at(38.6916, -9.2160)

  /** A place [meters] north of Belém: one degree of latitude is about 111,195 m. */
  private fun north(meters: Double) = at(belem.latitude + meters / 111_194.93, belem.longitude)

  private fun distance(meters: Double, locale: Locale = Locale.US) =
      approximateDistance(belem, north(meters), locale)

  @Test
  fun measuresAKnownDistanceTheSameWayInBothDirections() {
    val lisbon = at(38.7223, -9.1393)
    val porto = at(41.1579, -8.6291)

    assertEquals(274_000.0, straightLineMeters(lisbon, porto)!!, 1_000.0)
    assertEquals(
        straightLineMeters(lisbon, porto)!!,
        straightLineMeters(porto, lisbon)!!,
        0.001,
    )
  }

  @Test
  fun theSamePlaceHasNoDistanceToShow() {
    assertEquals(0.0, straightLineMeters(belem, belem)!!, 0.0)
    assertNull(approximateDistance(belem, belem, Locale.US))
    assertNull(distance(4.0))
  }

  @Test
  fun crossingTheAntimeridianTakesTheShortWay() {
    assertEquals(22_239.0, straightLineMeters(at(0.0, 179.9), at(0.0, -179.9))!!, 1.0)
  }

  @Test
  fun oppositePointsAreHalfTheEarthApart() {
    assertEquals(20_015_087.0, straightLineMeters(at(0.0, 0.0), at(0.0, 180.0))!!, 1.0)
  }

  @Test
  fun aPlaceWithoutValidCoordinatesHasNoDistance() {
    for (invalid in listOf(at(Double.NaN, 0.0), at(91.0, 0.0), at(0.0, 181.0))) {
      assertNull(approximateDistance(belem, invalid, Locale.US))
      assertNull(approximateDistance(invalid, belem, Locale.US))
    }
  }

  @Test
  fun shortDistancesAreInTensOfMetersAndLongerOnesInKilometers() {
    assertEquals(ApproximateDistance.Meters(650), distance(652.0))
    assertEquals(ApproximateDistance.Meters(990), distance(994.0))
    assertEquals(ApproximateDistance.Kilometers("1.0"), distance(996.0))
    assertEquals(ApproximateDistance.Kilometers("3.1"), distance(3_120.0))
  }

  @Test
  fun kilometersFollowTheLocale() {
    assertEquals(ApproximateDistance.Kilometers("3,1"), distance(3_120.0, Locale.GERMANY))
    assertEquals(ApproximateDistance.Kilometers("1,234.0"), distance(1_234_000.0))
  }
}
