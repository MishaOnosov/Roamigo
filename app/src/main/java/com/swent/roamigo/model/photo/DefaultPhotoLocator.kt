// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

import com.swent.roamigo.model.location.DeviceLocation
import com.swent.roamigo.model.location.LocationRepository
import kotlin.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** [PhotoLocator] backed by a [LocationRepository]. */
class DefaultPhotoLocator(private val locationRepository: LocationRepository) : PhotoLocator {

  override suspend fun locate(timeout: Duration): PhotoLocationResult {
    if (!locationRepository.hasLocationPermission()) return PhotoLocationResult.PermissionOff
    val fresh = readFreshFix(timeout)
    if (fresh !is PhotoLocationResult.TimedOut && fresh !is PhotoLocationResult.Unavailable) {
      return fresh
    }
    // A recent position is better than none when GPS is slow, e.g. indoors, while the trip map
    // already shows where the user is.
    return readLastKnownFix() ?: fresh
  }

  private suspend fun readFreshFix(timeout: Duration): PhotoLocationResult {
    if (timeout <= Duration.ZERO) return PhotoLocationResult.TimedOut
    val read =
        try {
          // Wrapped, since a null fix and a timeout would both look like null otherwise.
          withTimeoutOrNull(timeout) { Read(locationRepository.getCurrentLocation()) }
        } catch (e: SecurityException) {
          // The permission was revoked between the check and the read.
          return PhotoLocationResult.PermissionOff
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          // The platform read can fail in ways the repository does not report as no position.
          return PhotoLocationResult.Unavailable
        }
    if (read == null) return PhotoLocationResult.TimedOut
    val coordinates = read.location?.toValidCoordinates()
    return if (coordinates == null) PhotoLocationResult.Unavailable
    else PhotoLocationResult.Found(coordinates)
  }

  /** The recent known position, [PhotoLocationResult.PermissionOff], or null if none is usable. */
  private fun readLastKnownFix(): PhotoLocationResult? =
      try {
        locationRepository.lastKnownLocation(PHOTO_LAST_KNOWN_MAX_AGE)?.toValidCoordinates()?.let {
          PhotoLocationResult.Found(it)
        }
      } catch (e: SecurityException) {
        PhotoLocationResult.PermissionOff
      } catch (_: Exception) {
        null
      }

  private class Read(val location: DeviceLocation?)

  private fun DeviceLocation.toValidCoordinates(): PhotoCoordinates? =
      PhotoCoordinates.orNull(latitude, longitude)
}
