// AI assistance was used for implementation support.
package com.swent.roamigo.model.destination

import com.swent.roamigo.model.TripLocation
import kotlin.math.abs

/**
 * The photo of the city a trip goes to, or `null` when there is none. A trip that stores its city's
 * id reads the photo kept for it; otherwise the city is searched by name, and only a result in the
 * same country and place counts, so that a namesake's photo is never shown.
 */
internal suspend fun DestinationRepository.findPhotoOf(location: TripLocation): DestinationPhoto? {
  location.destinationId
      ?.let { id -> findCachedPhoto(id) }
      ?.let {
        return it
      }
  val destination =
      searchDestinations(location.name)
          .filter {
            (location.countryCode == null || it.countryCode == location.countryCode) &&
                abs(it.latitude - location.latitude) < MATCH_TOLERANCE_DEGREES &&
                abs(it.longitude - location.longitude) < MATCH_TOLERANCE_DEGREES
          }
          .minByOrNull {
            abs(it.latitude - location.latitude) + abs(it.longitude - location.longitude)
          }
  return destination?.let { findPhoto(it) }
}

private const val MATCH_TOLERANCE_DEGREES = 0.02
