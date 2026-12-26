// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.FirebaseFunctionsException.Code
import com.google.firebase.functions.HttpsCallableReference
import com.google.firebase.functions.HttpsCallableResult
import com.swent.roamigo.model.TripLocation
import java.io.IOException
import kotlin.reflect.KClass
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/** Editing and leaving a trip through the Cloud Functions, as [TripRepositoryFirestore] does it. */
class TripChangesTest {
  private val callable = mock(HttpsCallableReference::class.java)
  private val functions =
      mock(FirebaseFunctions::class.java).also {
        `when`(it.getHttpsCallable("updateTrip")).thenReturn(callable)
        `when`(it.getHttpsCallable("leaveTrip")).thenReturn(callable)
      }
  private val repository: TripRepository =
      TripRepositoryFirestore(mock(FirebaseFirestore::class.java), functions = { functions }) {
        "alex"
      }

  private val edit =
      TripEdit(
          tripId = "trip",
          expectedVersion = 3,
          name = "Lisbon & Porto",
          destinations =
              listOf(
                  TripLocation(38.7, -9.1, "Lisbon", "PT", "geonames:2267057"),
                  TripLocation(41.1, -8.6, "Porto"),
              ),
          startDate = Instant.fromEpochMilliseconds(1_000),
          endDate = Instant.fromEpochMilliseconds(2_000),
      )

  private fun refusal(code: Code): FirebaseFunctionsException =
      mock(FirebaseFunctionsException::class.java).also { `when`(it.code).thenReturn(code) }

  private suspend fun failureOf(cause: Exception, change: suspend () -> Unit): Throwable? {
    `when`(callable.call(any())).thenReturn(Tasks.forException(cause))
    return runCatching { change() }.exceptionOrNull()
  }

  @Test
  fun `an edit sends the details and the version it is based on`() = runTest {
    val arguments =
        mapOf(
            "tripId" to "trip",
            "expectedVersion" to 3L,
            "name" to "Lisbon & Porto",
            "destinations" to
                listOf(
                    mapOf(
                        "name" to "Lisbon",
                        "latitude" to 38.7,
                        "longitude" to -9.1,
                        "countryCode" to "PT",
                        "destinationId" to "geonames:2267057",
                    ),
                    mapOf("name" to "Porto", "latitude" to 41.1, "longitude" to -8.6),
                ),
            "startDate" to 1_000L,
            "endDate" to 2_000L,
        )
    `when`(callable.call(arguments))
        .thenReturn(Tasks.forResult(mock(HttpsCallableResult::class.java)))

    repository.updateTrip(edit)

    verify(functions).getHttpsCallable("updateTrip")
    verify(callable).call(arguments)
  }

  @Test
  fun `leaving sends only the trip`() = runTest {
    `when`(callable.call(mapOf("tripId" to "trip")))
        .thenReturn(Tasks.forResult(mock(HttpsCallableResult::class.java)))

    repository.leaveTrip("trip")

    verify(functions).getHttpsCallable("leaveTrip")
  }

  private suspend fun assertFailures(
      expected: Map<Code, KClass<out TripChangeException>>,
      change: suspend () -> Unit,
  ) {
    expected.forEach { (code, type) ->
      val cause = refusal(code)
      val error = failureOf(cause, change)
      assertTrue("$code became $error", type.isInstance(error))
      assertSame(cause, error?.cause)
    }
  }

  @Test
  fun `each refusal of an edit is told apart, and a missing function can be retried`() = runTest {
    assertFailures(
        mapOf(
            Code.PERMISSION_DENIED to TripChangeException.NotAllowed::class,
            Code.UNAUTHENTICATED to TripChangeException.NotAllowed::class,
            Code.ABORTED to TripChangeException.Conflict::class,
            Code.FAILED_PRECONDITION to TripChangeException.Closed::class,
            Code.INVALID_ARGUMENT to TripChangeException.Invalid::class,
            Code.NOT_FOUND to TripChangeException.Unavailable::class,
            Code.INTERNAL to TripChangeException.Unavailable::class,
        )
    ) {
      repository.updateTrip(edit)
    }
  }

  @Test
  fun `the organiser is refused to leave, and other failures can be retried`() = runTest {
    assertFailures(
        mapOf(
            Code.FAILED_PRECONDITION to TripChangeException.NotAllowed::class,
            Code.UNAUTHENTICATED to TripChangeException.NotAllowed::class,
            Code.PERMISSION_DENIED to TripChangeException.NotAllowed::class,
            Code.NOT_FOUND to TripChangeException.Unavailable::class,
            Code.UNAVAILABLE to TripChangeException.Unavailable::class,
        )
    ) {
      repository.leaveTrip("trip")
    }
  }

  @Test
  fun `an unexpected failure is unavailable, and a malformed ID is never sent`() = runTest {
    val cause = IOException("offline")
    assertSame(cause, failureOf(cause) { repository.leaveTrip("trip") }?.cause)

    val error = runCatching { repository.leaveTrip("a/b") }.exceptionOrNull()
    assertTrue(error is TripChangeException.Unavailable)
    verify(callable, never()).call(mapOf("tripId" to "a/b"))
  }

  @Test
  fun `a cancelled call stays a cancellation`() = runTest {
    `when`(callable.call(any())).thenReturn(Tasks.forCanceled())
    assertTrue(
        runCatching { repository.leaveTrip("trip") }.exceptionOrNull() is CancellationException
    )
  }

  @Test
  fun `a repository that cannot change trips says so`() = runTest {
    val fake = FakeTripRepository()
    val readOnly =
        object : TripRepository {
          override suspend fun getCurrentTrip(tripId: String) = fake.getCurrentTrip(tripId)

          override suspend fun getTrips() = fake.getTrips()

          override suspend fun getActivitiesForTrip(tripId: String) =
              fake.getActivitiesForTrip(tripId)

          override suspend fun getMembersForTrip(tripId: String) = fake.getMembersForTrip(tripId)

          override suspend fun readTrips() = fake.readTrips()

          override suspend fun readTrip(tripId: String) = fake.readTrip(tripId)

          override suspend fun readActivitiesForTrip(tripId: String) =
              fake.readActivitiesForTrip(tripId)

          override suspend fun readMembersForTrip(tripId: String) = fake.readMembersForTrip(tripId)

          override suspend fun readTripPlan(tripId: String) = fake.readTripPlan(tripId)

          override suspend fun createTrip(tripId: String, draft: TripDraft) =
              fake.createTrip(tripId, draft)
        }

    listOf<suspend () -> Unit>({ readOnly.updateTrip(edit) }, { readOnly.leaveTrip("trip") })
        .forEach {
          assertTrue(runCatching { it() }.exceptionOrNull() is TripChangeException.Unavailable)
        }
  }

  @Test
  fun `a stored trip has version 0 until it is edited, and never sends one itself`() {
    val trip =
        Trip(
            uid = "trip",
            name = "Lisbon",
            description = null,
            destinations = listOf(TripLocation(38.7, -9.1, "Lisbon")),
            startDate = Timestamp(1, 0),
            endDate = Timestamp(2, 0),
            flexibleDates = false,
            travelMode = TravelMode.GROUP,
            travelerCount = 3,
            ownerId = "alex",
            memberIds = listOf("alex"),
            status = TripStatus.PLANNED,
            createdAt = Timestamp(1, 0),
            detailsVersion = 4,
        )
    val stored = trip.toFirestoreData()

    assertTrue("detailsVersion" !in stored)
    assertEquals(0, tripFromFirestore("trip", stored).detailsVersion)
    assertEquals(4, tripFromFirestore("trip", stored + ("detailsVersion" to 4L)).detailsVersion)
  }
}
