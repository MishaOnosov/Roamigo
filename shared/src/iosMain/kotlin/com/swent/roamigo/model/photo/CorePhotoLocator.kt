// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import com.swent.roamigo.model.location.LocationRepository
import kotlin.time.Duration
import kotlinx.coroutines.withTimeoutOrNull

/** Tags a new photo with the phone's position. It never asks for the permission. */
class CorePhotoLocator(private val locationRepository: LocationRepository) : PhotoLocator {
  override suspend fun locate(timeout: Duration): PhotoLocationResult {
    if (!locationRepository.hasLocationPermission()) return PhotoLocationResult.PermissionOff
    val location =
        withTimeoutOrNull(timeout) { locationRepository.getCurrentLocation() }
            ?: locationRepository.lastKnownLocation(PHOTO_LAST_KNOWN_MAX_AGE)
    val coordinates = location?.let { PhotoCoordinates.orNull(it.latitude, it.longitude) }
    return coordinates?.let { PhotoLocationResult.Found(it) } ?: PhotoLocationResult.Unavailable
  }
}
