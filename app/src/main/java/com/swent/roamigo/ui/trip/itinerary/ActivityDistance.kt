// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.itinerary

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.hasValidCoordinates
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A straight-line distance rounded for display, since the real way between two places is longer.
 */
internal sealed interface ApproximateDistance {
  /** Less than a kilometre, to the nearest ten metres. */
  data class Meters(val value: Int) : ApproximateDistance

  /** A kilometre or more, with one decimal written for the user's locale. */
  data class Kilometers(val value: String) : ApproximateDistance
}

/**
 * The rounded great-circle distance between two places, or `null` when either has no valid
 * coordinates or when both are the same place once rounded.
 */
internal fun approximateDistance(
    from: TripLocation,
    to: TripLocation,
    locale: Locale,
): ApproximateDistance? {
  val meters = straightLineMeters(from, to) ?: return null
  val rounded = (meters / ROUNDING_METERS).roundToInt() * ROUNDING_METERS
  return when {
    rounded == 0 -> null
    rounded < METERS_PER_KILOMETER -> ApproximateDistance.Meters(rounded)
    else -> {
      val format =
          NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
          }
      ApproximateDistance.Kilometers(format.format(meters / METERS_PER_KILOMETER))
    }
  }
}

/** The great-circle distance in metres (haversine), or `null` without valid coordinates. */
internal fun straightLineMeters(from: TripLocation, to: TripLocation): Double? {
  if (!from.hasValidCoordinates() || !to.hasValidCoordinates()) return null
  val latitudeDelta = Math.toRadians(to.latitude - from.latitude)
  val longitudeDelta = Math.toRadians(to.longitude - from.longitude)
  val haversine =
      sin(latitudeDelta / 2).pow(2) +
          cos(Math.toRadians(from.latitude)) *
              cos(Math.toRadians(to.latitude)) *
              sin(longitudeDelta / 2).pow(2)
  // Rounding can push opposite points just above 1, where asin has no value.
  return 2 * EARTH_RADIUS_METERS * asin(sqrt(min(1.0, haversine)))
}

private const val EARTH_RADIUS_METERS = 6_371_000.0
private const val METERS_PER_KILOMETER = 1_000
private const val ROUNDING_METERS = 10
