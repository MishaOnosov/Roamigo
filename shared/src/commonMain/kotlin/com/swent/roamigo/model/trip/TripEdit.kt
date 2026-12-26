// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.TripLocation
import kotlin.time.Instant

/**
 * The longest name the organiser may type for a trip. A name made from many cities at creation can
 * be longer, and is kept while it is not changed. Mirrored in `functions/src/tripChanges.ts`.
 */
const val MAX_TRIP_NAME_LENGTH = 100

/**
 * The details of a stored trip as the organiser wants them.
 *
 * @property tripId the trip to change.
 * @property expectedVersion the [Trip.detailsVersion] the organiser was looking at.
 * @property name the name of the trip, without surrounding spaces.
 * @property destinations the destinations of the trip, in visiting order.
 * @property startDate the start of the first day in the timezone chosen by the caller.
 * @property endDate the start of the last day in the timezone chosen by the caller.
 */
data class TripEdit(
    val tripId: String,
    val expectedVersion: Long,
    val name: String,
    val destinations: List<TripLocation>,
    val startDate: Instant,
    val endDate: Instant,
)

/** Why a stored trip could not be edited or left, in terms the screen can explain. */
sealed class TripChangeException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

  /** The signed-in user may not do this: only the organiser edits, and only the others leave. */
  class NotAllowed(cause: Throwable? = null) :
      TripChangeException("The user may not change this trip", cause)

  /** The trip was edited since the version the edit is based on. Nothing was overwritten. */
  class Conflict(cause: Throwable? = null) :
      TripChangeException("The trip was edited in the meantime", cause)

  /** The trip has ended or was deleted, so it can no longer be edited. */
  class Closed(cause: Throwable? = null) :
      TripChangeException("The trip can no longer be edited", cause)

  /** The details were refused as invalid. */
  class Invalid(cause: Throwable? = null) : TripChangeException("Invalid trip details", cause)

  /** The request got no answer, or failed for a reason the user cannot fix. Retrying is safe. */
  class Unavailable(cause: Throwable? = null) :
      TripChangeException("Changing the trip is unavailable", cause)
}
