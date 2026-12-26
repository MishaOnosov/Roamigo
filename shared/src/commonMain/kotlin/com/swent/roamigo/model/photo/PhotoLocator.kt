// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException

/**
 * How long reading the position of a photo may take before the photo is saved without one. A slow
 * fix must not make the user wait, and a photo is worth more than its position.
 */
val PHOTO_LOCATION_TIMEOUT: Duration = 5.seconds

/**
 * How old a known position may be to locate a photo when no new fix arrives in time. On foot, the
 * user is still within a few hundred metres of a 2-minute-old position, which is close enough to
 * place a trip memory on the map and better than no position. An older one may predate a ride to a
 * different place.
 */
val PHOTO_LAST_KNOWN_MAX_AGE: Duration = 2.minutes

/** Outcome of [PhotoLocator.locate]. */
sealed interface PhotoLocationResult {
  /** The photo's position was found at [coordinates]. */
  data class Found(val coordinates: PhotoCoordinates) : PhotoLocationResult

  /** The location permission is not granted. */
  data object PermissionOff : PhotoLocationResult

  /** The permission is granted, but no usable position could be read. */
  data object Unavailable : PhotoLocationResult

  /** No position arrived within the allowed time, and no recent one was known. */
  data object TimedOut : PhotoLocationResult
}

/** Reads where a photo is taken. */
interface PhotoLocator {
  /**
   * Reads the current position of this device. It never requests the location permission: it only
   * uses one that is already granted, e.g. on the trip map. The call is cancellable, and a
   * cancelled read does not return a result.
   *
   * A new fix is preferred. If none with valid coordinates arrives within [timeout], the most
   * recent known position no older than [PHOTO_LAST_KNOWN_MAX_AGE] is used instead, e.g. the one
   * the trip map shows. Reading it does not wait, so the call never takes longer than [timeout].
   *
   * It never throws, except [CancellationException]: a failure is reported as
   * [PhotoLocationResult.PermissionOff], [PhotoLocationResult.Unavailable] or
   * [PhotoLocationResult.TimedOut]. The last two are only returned when no recent known position is
   * usable either, and tell whether the new fix timed out or failed.
   *
   * @param timeout how long to wait for a new fix. A zero or negative value does not wait for one
   *   and only uses a recent known position.
   */
  suspend fun locate(timeout: Duration = PHOTO_LOCATION_TIMEOUT): PhotoLocationResult
}
