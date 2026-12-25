// AI assistance was used for code review and implementation support.
package com.swent.roamigo.model.trip

import com.google.firebase.Timestamp
import com.swent.roamigo.model.toFirebaseTimestamp
import kotlinx.coroutines.CompletableDeferred

/**
 * Configurable in-memory implementation of [TripRepository].
 *
 * Tests and previews can provide exactly the trips, activities, and members required by a scenario
 * without depending on Firebase. Trips created through [createTrip] are kept in memory and returned
 * by later reads.
 *
 * @param currentUserId the signed-in user who owns created trips, or `null` when signed out.
 */
class FakeTripRepository(
    trips: List<Trip> = emptyList(),
    private val activitiesByTripId: Map<String, List<Activity>> = emptyMap(),
    membersByTripId: Map<String, List<TripMember>> = emptyMap(),
    private val failure: Exception? = null,
    private val currentUserId: String? = "fake-user",
) : TripRepository {

  private val trips = trips.toMutableList()
  private val membersByTripId = membersByTripId.toMutableMap()

  override suspend fun getCurrentTrip(tripId: String): Trip? {
    val userId = currentUserId ?: return null
    return getTrip(tripId)?.takeIf { userId in it.memberIds }
  }

  override suspend fun getTrips(): List<Trip> {
    throwIfNeeded()
    return trips.toList()
  }

  override suspend fun getActivitiesForTrip(tripId: String): List<Activity> {
    throwIfNeeded()
    return activitiesByTripId[tripId].orEmpty()
  }

  override suspend fun getMembersForTrip(tripId: String): List<TripMember> {
    throwIfNeeded()
    return membersByTripId[tripId].orEmpty()
  }

  override suspend fun readTrips() = confirmedRead { getTrips() }

  override suspend fun readTrip(tripId: String) = confirmedRead { getTrip(tripId) }

  override suspend fun readActivitiesForTrip(tripId: String) = confirmedRead {
    getActivitiesForTrip(tripId)
  }

  override suspend fun readMembersForTrip(tripId: String) = confirmedRead {
    getMembersForTrip(tripId)
  }

  override suspend fun readTripPlan(tripId: String): TripPlanRead {
    val trip = readTrip(tripId)
    return TripPlanRead(trip, if (trip.hasTrip()) readActivitiesForTrip(tripId) else null)
  }

  override suspend fun createTrip(tripId: String, draft: TripDraft): Trip {
    throwIfNeeded()
    val ownerId = currentUserId ?: throw TripCreationException.NotAuthenticated()
    val errors = draft.validate()
    if (errors.isNotEmpty()) throw TripCreationException.Validation(errors)

    trips
        .find { it.uid == tripId }
        ?.let { existing ->
          if (existing.ownerId == ownerId) return existing
          throw TripCreationException.PermissionDenied()
        }

    val now = Timestamp.now()
    val trip =
        Trip(
            uid = tripId,
            name = draft.name,
            description = null,
            destinations = draft.destinations,
            startDate = draft.startDate.toFirebaseTimestamp(),
            endDate = draft.endDate.toFirebaseTimestamp(),
            flexibleDates = draft.flexibleDates,
            travelMode = draft.travelMode,
            travelerCount = draft.travelerCount,
            ownerId = ownerId,
            memberIds = listOf(ownerId),
            status = TripStatus.PLANNED,
            createdAt = now,
        )
    trips += trip
    membersByTripId[tripId] = listOf(TripMember(ownerId, TripMemberRole.OWNER, now))
    return trip
  }

  /** The edits received by [updateTrip], including the refused ones. */
  val edits = mutableListOf<TripEdit>()

  /** The trips [leaveTrip] was asked to leave, including the refused calls. */
  val leaveCalls = mutableListOf<String>()

  /** Thrown by [updateTrip] and [leaveTrip] instead of changing anything, when set. */
  var changeFailure: Exception? = null

  /** Awaited by [updateTrip] and [leaveTrip], when set, to observe the state while they run. */
  var changeGate: CompletableDeferred<Unit>? = null

  /** Applies the edit like the server, with its owner and version checks. */
  override suspend fun updateTrip(edit: TripEdit) {
    edits += edit
    changeGate?.await()
    changeFailure?.let { throw it }
    val index = trips.indexOfFirst { it.uid == edit.tripId }
    if (index < 0) throw TripChangeException.Closed()
    val trip = trips[index]
    if (!trip.isOrganizer(currentUserId)) throw TripChangeException.NotAllowed()
    if (trip.detailsVersion != edit.expectedVersion) throw TripChangeException.Conflict()
    trips[index] =
        trip.copy(
            name = edit.name,
            destinations = edit.destinations,
            startDate = edit.startDate.toFirebaseTimestamp(),
            endDate = edit.endDate.toFirebaseTimestamp(),
            detailsVersion = trip.detailsVersion + 1,
        )
  }

  /** Forgets the trip, which the user can no longer read, unless they are its organiser. */
  override suspend fun leaveTrip(tripId: String) {
    leaveCalls += tripId
    changeGate?.await()
    changeFailure?.let { throw it }
    if (trips.any { it.uid == tripId && it.ownerId == currentUserId }) {
      throw TripChangeException.NotAllowed()
    }
    removeTrip(tripId)
  }

  /** Forgets [tripId] and its members, as a deletion on the server would. */
  fun removeTrip(tripId: String) {
    trips.removeAll { it.uid == tripId }
    membersByTripId.remove(tripId)
  }

  private fun throwIfNeeded() {
    failure?.let { throw it }
  }

  private inline fun <T> confirmedRead(read: () -> T): TripReadResult<T> =
      if (currentUserId == null) TripReadResult.SignedOut
      else TripReadResult.ServerConfirmed(read())
}
