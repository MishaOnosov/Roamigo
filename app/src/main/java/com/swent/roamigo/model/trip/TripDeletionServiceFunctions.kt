// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.swent.roamigo.model.FUNCTIONS_REGION
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * The [TripDeletionService] that calls the `deleteTrip` Cloud Function.
 *
 * @param functions the callable functions of the project; tests replace them to control the answer.
 */
class TripDeletionServiceFunctions(
    private val functions: () -> FirebaseFunctions = {
      FirebaseFunctions.getInstance(FUNCTIONS_REGION)
    },
) : TripDeletionService {

  override suspend fun deleteTrip(tripId: String) {
    // A malformed ID is reported like any other failure, so the screen explains it instead of the
    // app crashing.
    val id =
        try {
          validDocumentId(tripId)
        } catch (error: IllegalArgumentException) {
          throw TripDeletionException.Unavailable(error)
        }
    try {
      functions().getHttpsCallable("deleteTrip").call(mapOf("tripId" to id)).await()
    } catch (error: CancellationException) {
      throw error
    } catch (error: FirebaseFunctionsException) {
      throw tripDeletionExceptionFor(error.code, error)
    } catch (error: Exception) {
      throw TripDeletionException.Unavailable(error)
    }
  }
}

/** Maps a Cloud Functions error code to the failure the screen explains. */
internal fun tripDeletionExceptionFor(
    code: FirebaseFunctionsException.Code,
    cause: Throwable? = null,
): TripDeletionException =
    when (code) {
      FirebaseFunctionsException.Code.PERMISSION_DENIED,
      FirebaseFunctionsException.Code.UNAUTHENTICATED -> TripDeletionException.NotAllowed(cause)
      else -> TripDeletionException.Unavailable(cause)
    }
