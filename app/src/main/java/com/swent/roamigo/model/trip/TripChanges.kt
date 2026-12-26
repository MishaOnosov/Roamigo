// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.swent.roamigo.model.TripLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Calls the Cloud Functions that change a stored trip, and tells their refusals apart. */
internal class TripChangeFunctions(private val functions: () -> FirebaseFunctions) {

  /** Implements [TripRepository.updateTrip]. */
  suspend fun updateTrip(edit: TripEdit) =
      call("updateTrip", edit.tripId, ::tripEditExceptionFor) { id ->
        mapOf(
            "tripId" to id,
            "expectedVersion" to edit.expectedVersion,
            "name" to edit.name,
            "destinations" to edit.destinations.map { it.toCallableData() },
            "startDate" to edit.startDate.toEpochMilliseconds(),
            "endDate" to edit.endDate.toEpochMilliseconds(),
        )
      }

  /** Implements [TripRepository.leaveTrip]. */
  suspend fun leaveTrip(tripId: String) =
      call("leaveTrip", tripId, ::tripLeaveExceptionFor) { id -> mapOf("tripId" to id) }

  private suspend fun call(
      name: String,
      tripId: String,
      exceptionFor: (FirebaseFunctionsException.Code, Throwable) -> TripChangeException,
      data: (tripId: String) -> Map<String, Any>,
  ) {
    try {
      functions().getHttpsCallable(name).call(data(validDocumentId(tripId))).await()
    } catch (error: CancellationException) {
      throw error
    } catch (error: FirebaseFunctionsException) {
      throw exceptionFor(error.code, error)
    } catch (error: Exception) {
      // A malformed ID is reported too, so the screen explains it instead of the app crashing.
      throw TripChangeException.Unavailable(error)
    }
  }
}

private fun TripLocation.toCallableData(): Map<String, Any> = buildMap {
  put("name", name)
  put("latitude", latitude)
  put("longitude", longitude)
  countryCode?.let { put("countryCode", it) }
  destinationId?.let { put("destinationId", it) }
}

/** Maps the code of a refused `updateTrip` to the failure the screen explains. */
internal fun tripEditExceptionFor(
    code: FirebaseFunctionsException.Code,
    cause: Throwable? = null,
): TripChangeException =
    when (code) {
      FirebaseFunctionsException.Code.PERMISSION_DENIED,
      FirebaseFunctionsException.Code.UNAUTHENTICATED -> TripChangeException.NotAllowed(cause)
      FirebaseFunctionsException.Code.ABORTED -> TripChangeException.Conflict(cause)
      FirebaseFunctionsException.Code.FAILED_PRECONDITION -> TripChangeException.Closed(cause)
      FirebaseFunctionsException.Code.INVALID_ARGUMENT -> TripChangeException.Invalid(cause)
      // NOT_FOUND means the function is not deployed: it reports a missing trip as closed.
      else -> TripChangeException.Unavailable(cause)
    }

/** Maps the code of a refused `leaveTrip` to the failure the screen explains. */
internal fun tripLeaveExceptionFor(
    code: FirebaseFunctionsException.Code,
    cause: Throwable? = null,
): TripChangeException =
    when (code) {
      FirebaseFunctionsException.Code.PERMISSION_DENIED,
      FirebaseFunctionsException.Code.UNAUTHENTICATED,
      // The organiser cannot leave.
      FirebaseFunctionsException.Code.FAILED_PRECONDITION -> TripChangeException.NotAllowed(cause)
      else -> TripChangeException.Unavailable(cause)
    }
