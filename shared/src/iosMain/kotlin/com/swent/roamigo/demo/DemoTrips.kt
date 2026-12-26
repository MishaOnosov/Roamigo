// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toFirebaseTimestamp
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripChangeException
import com.swent.roamigo.model.trip.TripCreationException
import com.swent.roamigo.model.trip.TripDraft
import com.swent.roamigo.model.trip.TripEdit
import com.swent.roamigo.model.trip.TripMember
import com.swent.roamigo.model.trip.TripMemberRole
import com.swent.roamigo.model.trip.TripPlanRead
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.model.trip.activity.ActivityChangeException
import com.swent.roamigo.model.trip.activity.ActivityDraft
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.patch
import com.swent.roamigo.model.trip.activity.toActivity
import com.swent.roamigo.model.trip.activity.toDraft
import com.swent.roamigo.model.trip.activity.withDetailsOf
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private val Lisbon = TripLocation(38.7223, -9.1393, "Lisbon", "PT")
private val Prague = TripLocation(50.0755, 14.4378, "Prague", "CZ")
private val Rome = TripLocation(41.9028, 12.4964, "Rome", "IT")

/**
 * The trips, members and activities of the demo, held in memory and dated around [now] so that one
 * trip is always coming up and one is over. [DemoTripRepository] and [DemoActivityRepository] share
 * it so that they agree.
 */
class DemoTripStore(private val now: Instant = Clock.System.now()) {
  val trips =
      MutableStateFlow(
          listOf(
              trip(DEMO_TRIP_ID, "Lisbon getaway", Lisbon, now + 3.days, now + 7.days),
              trip("demo-prague", "Prague weekend", Prague, now + 40.days, now + 42.days),
              trip("demo-rome", "Rome in spring", Rome, now - 60.days, now - 55.days),
          )
      )

  val activities =
      MutableStateFlow(
          listOf(
              activity("demo-tram", "Tram 28 ride", now + 3.days + 2.hours),
              activity("demo-belem", "Belem Tower", now + 4.days),
          )
      )

  /** The members of [trip]: the first of them organises it. */
  fun members(trip: Trip): List<TripMember> =
      trip.memberIds.map {
        val role = if (it == trip.ownerId) TripMemberRole.OWNER else TripMemberRole.EDITOR
        TripMember(it, role, trip.createdAt)
      }

  private fun trip(id: String, name: String, city: TripLocation, start: Instant, end: Instant) =
      Trip(
          uid = id,
          name = name,
          description = null,
          destinations = listOf(city),
          startDate = start.toFirebaseTimestamp(),
          endDate = end.toFirebaseTimestamp(),
          flexibleDates = false,
          travelMode = TravelMode.GROUP,
          travelerCount = 3,
          ownerId = DemoUser.uid,
          memberIds = listOf(DemoUser.uid, "demo-friend", "demo-friend-2"),
          status = TripStatus.PLANNED,
          createdAt = (now - 90.days).toFirebaseTimestamp(),
      )

  private fun activity(id: String, name: String, start: Instant) =
      Activity(
          uid = id,
          tripId = DEMO_TRIP_ID,
          activityType = ActivityType.ACCEPTED,
          name = name,
          description = null,
          location = Lisbon,
          startTime = start.toFirebaseTimestamp(),
          endTime = null,
          createdByUserId = DemoUser.uid,
          creationTime = (now - 1.days).toFirebaseTimestamp(),
      )
}

/** The trips of [store]. Everything counts as server-confirmed. */
class DemoTripRepository(private val store: DemoTripStore) : TripRepository {
  override suspend fun getTrips(): List<Trip> = store.trips.value

  override suspend fun getCurrentTrip(tripId: String): Trip? = getTrip(tripId)

  override suspend fun getActivitiesForTrip(tripId: String): List<Activity> =
      store.activities.value.filter { it.tripId == tripId }

  override suspend fun getMembersForTrip(tripId: String): List<TripMember> =
      getTrip(tripId)?.let(store::members).orEmpty()

  override suspend fun readTrips() = TripReadResult.ServerConfirmed(getTrips())

  override suspend fun readTrip(tripId: String) = TripReadResult.ServerConfirmed(getTrip(tripId))

  override suspend fun readActivitiesForTrip(tripId: String) =
      TripReadResult.ServerConfirmed(getActivitiesForTrip(tripId))

  override suspend fun readMembersForTrip(tripId: String) =
      TripReadResult.ServerConfirmed(getMembersForTrip(tripId))

  override suspend fun readTripPlan(tripId: String): TripPlanRead {
    val trip = readTrip(tripId)
    if (trip.value == null) return TripPlanRead(trip)
    return TripPlanRead(trip, readActivitiesForTrip(tripId), Clock.System.now())
  }

  override suspend fun createTrip(tripId: String, draft: TripDraft): Trip {
    val errors = draft.validate()
    if (errors.isNotEmpty()) throw TripCreationException.Validation(errors)
    getTrip(tripId)?.let {
      return it
    }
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
            ownerId = DemoUser.uid,
            memberIds = listOf(DemoUser.uid),
            status = TripStatus.PLANNED,
            createdAt = Clock.System.now().toFirebaseTimestamp(),
        )
    store.trips.update { it + trip }
    return trip
  }

  override suspend fun updateTrip(edit: TripEdit) {
    val trip = getTrip(edit.tripId) ?: throw TripChangeException.Closed()
    val changed =
        trip.copy(
            name = edit.name,
            destinations = edit.destinations,
            startDate = edit.startDate.toFirebaseTimestamp(),
            endDate = edit.endDate.toFirebaseTimestamp(),
            detailsVersion = edit.expectedVersion + 1,
        )
    // Repeating an edit whose answer was lost succeeds.
    if (trip == changed) return
    if (trip.detailsVersion != edit.expectedVersion) throw TripChangeException.Conflict()
    store.trips.update { all -> all.map { if (it.uid == changed.uid) changed else it } }
  }

  override suspend fun leaveTrip(tripId: String) {
    if (getTrip(tripId)?.ownerId == DemoUser.uid) throw TripChangeException.NotAllowed()
    store.trips.update { all -> all.filterNot { it.uid == tripId } }
  }
}

/** The activities of [store]. It saves no held removal and has nothing to synchronise. */
class DemoActivityRepository(private val store: DemoTripStore) : ActivityRepository {
  override suspend fun createActivity(
      tripId: String,
      activityId: String,
      draft: ActivityDraft,
  ): Activity {
    find(tripId, activityId)?.let {
      return it
    }
    val activity =
        draft.toActivity(
            activityId,
            tripId,
            DemoUser.uid,
            Clock.System.now().toFirebaseTimestamp(),
        )
    store.activities.update { it + activity }
    return activity
  }

  override suspend fun updateActivity(
      tripId: String,
      activityId: String,
      draft: ActivityDraft,
      original: ActivityDraft?,
      operationId: String?,
  ): Activity {
    val current = find(tripId, activityId) ?: throw ActivityChangeException.NotFound()
    val changed = current.withDetailsOf(patch(current.toDraft(), draft, original))
    store.activities.update { all -> all.map { if (it == current) changed else it } }
    return changed
  }

  override suspend fun deleteActivity(tripId: String, activityId: String) {
    store.activities.update { all -> all.filterNot { it.tripId == tripId && it.uid == activityId } }
  }

  override suspend fun getAcceptedActivity(tripId: String, activityId: String): Activity? =
      find(tripId, activityId)?.takeIf { it.activityType == ActivityType.ACCEPTED }

  override fun observeActivities(tripId: String): Flow<List<Activity>> =
      store.activities
          .map { all ->
            all.filter { it.tripId == tripId }.sortedBy { it.startTime?.toDomainInstant() }
          }
          .distinctUntilChanged()

  private fun find(tripId: String, activityId: String): Activity? =
      store.activities.value.firstOrNull { it.tripId == tripId && it.uid == activityId }
}
