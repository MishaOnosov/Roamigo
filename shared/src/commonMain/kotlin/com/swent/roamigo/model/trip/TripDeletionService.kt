// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

/** Why a trip could not be deleted, in terms the screen can explain. */
sealed class TripDeletionException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

  /** The signed-in user is not the trip owner, or is signed out. */
  class NotAllowed(cause: Throwable? = null) :
      TripDeletionException("Only the trip owner can delete the trip", cause)

  /** The request got no answer, or failed for a reason the user cannot fix. Retrying is safe. */
  class Unavailable(cause: Throwable? = null) :
      TripDeletionException("Trip deletion is unavailable", cause)
}

/**
 * Deletes trips. Clients can never delete a trip themselves, so this goes through a trusted
 * function.
 */
fun interface TripDeletionService {

  /**
   * Deletes [tripId] for every member, with its itinerary, votes, photos and pending invitations.
   *
   * Only the trip owner may do it. Deleting a trip that no longer exists succeeds, so a retry after
   * a lost answer is safe.
   *
   * @throws TripDeletionException.NotAllowed if the signed-in user is not the owner.
   * @throws TripDeletionException.Unavailable for any other failure.
   */
  suspend fun deleteTrip(tripId: String)
}
