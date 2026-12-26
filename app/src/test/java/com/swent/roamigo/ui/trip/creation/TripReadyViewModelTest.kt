package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationKind
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripDraft
import com.swent.roamigo.model.trip.TripRepository
import java.io.IOException
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripReadyViewModelTest {
  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun cleanup() {
    Dispatchers.resetMain()
  }

  private val munich =
      Destination("munich", DestinationKind.CITY, "Munich", "Germany", "DE", 48.14, 11.58, 1)

  /** Finds [results] by name and has a photo named after each destination's id. */
  private class Destinations(
      private val results: List<Destination>,
      private val failure: Exception? = null,
  ) : DestinationRepository {
    override suspend fun searchDestinations(query: String): List<Destination> {
      failure?.let { throw it }
      return results
    }

    override suspend fun findPhoto(destination: Destination) =
        DestinationPhoto(destination.stableId, null, "source", "CC0", null)
  }

  private suspend fun munichTrip(): FakeTripRepository {
    val start = LocalDate(2027, 1, 10).atStartOfDayIn(TimeZone.currentSystemDefault())
    val city = TripLocation(48.14, 11.58, "Munich", "DE")
    return FakeTripRepository().apply {
      createTrip(
          "trip",
          TripDraft("Munich", listOf(city), start, start, false, TravelMode.SOLO, 1),
      )
    }
  }

  @Test
  fun showsThePhotoOfTheTripsOwnCityAndNotOfANamesake() =
      runTest(dispatcher) {
        val namesake = munich.copy(stableId = "us", countryCode = "US", latitude = 48.67)
        val vm =
            TripReadyViewModel(munichTrip(), "trip", null, Destinations(listOf(namesake, munich)))
        advanceUntilIdle()
        assertEquals("munich", vm.photo.value?.imageUrl)

        val onlyNamesake =
            TripReadyViewModel(munichTrip(), "trip", null, Destinations(listOf(namesake)))
        advanceUntilIdle()
        assertNull(onlyNamesake.photo.value)
      }

  @Test
  fun aFailedPhotoLookupStillShowsTheTrip() =
      runTest(dispatcher) {
        val offline = Destinations(emptyList(), IOException("offline"))
        val vm = TripReadyViewModel(munichTrip(), "trip", null, offline)
        advanceUntilIdle()
        assertNull(vm.photo.value)
        assertTrue(vm.state.value is TripReadyState.Ready)
      }

  @Test
  fun loadsTheRequestedTripWithItsOrderedRouteAndDateRange() =
      runTest(dispatcher) {
        val repo = FakeTripRepository()
        val zone = TimeZone.currentSystemDefault()
        val date = LocalDate(2027, 1, 10)
        val draft =
            TripDraft(
                "Route",
                listOf(TripLocation(1.0, 2.0, "Lisbon"), TripLocation(3.0, 4.0, "Porto")),
                date.atStartOfDayIn(zone),
                date.plusDays(7).atStartOfDayIn(zone),
                false,
                TravelMode.SOLO,
                1,
            )
        val created = repo.createTrip("trip", draft)
        val vm = TripReadyViewModel(repo, "trip", created.ownerId)
        assertEquals(TripReadyState.Loading, vm.state.value)
        advanceUntilIdle()
        val ready = vm.state.value as TripReadyState.Ready
        assertTrue(ready.canInvite)
        assertEquals("trip", ready.trip.uid)
        assertEquals(listOf("Lisbon", "Porto"), ready.trip.destinations.map { it.name })
        assertEquals(date, ready.startDate)
        assertEquals(8L, ready.days)
        assertEquals(
            date.plusDays(7),
            ready.endDate,
        )
        for (userId in listOf(null, "", "another-user")) {
          val otherVm = TripReadyViewModel(repo, "trip", userId)
          advanceUntilIdle()
          assertFalse((otherVm.state.value as TripReadyState.Ready).canInvite)
        }
      }

  @Test
  fun missingTripProducesErrorAndCanRetry() =
      runTest(dispatcher) {
        val vm = TripReadyViewModel(FakeTripRepository(), "missing")
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        vm.retry()
        assertEquals(TripReadyState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
      }

  @Test
  fun invalidDataAndReadFailureDisplayErrorThenRetrySucceeds() =
      runTest(dispatcher) {
        val repo = FakeTripRepository()
        val date = LocalDate(2027, 1, 10).atStartOfDayIn(TimeZone.currentSystemDefault())
        val original =
            repo.createTrip(
                "trip",
                TripDraft(
                    "Route",
                    listOf(TripLocation(1.0, 2.0, "Lisbon")),
                    date,
                    date,
                    false,
                    TravelMode.SOLO,
                    1,
                ),
            )
        var result: Trip? = original.copy(destinations = emptyList())
        var fails = false
        val source =
            object : TripRepository by repo {
              override suspend fun getTrip(tripId: String): Trip? {
                if (fails) throw IllegalStateException("offline")
                return result
              }
            }
        val vm = TripReadyViewModel(source, "trip", original.ownerId)
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        result = original.copy(uid = "other")
        vm.retry()
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        result = original.copy(destinations = listOf(TripLocation(1.0, 2.0, " ")))
        vm.retry()
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        result =
            original.copy(endDate = com.google.firebase.Timestamp(date.epochSeconds - 86400, 0))
        vm.retry()
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        fails = true
        vm.retry()
        advanceUntilIdle()
        assertEquals(TripReadyState.Error, vm.state.value)
        fails = false
        result = original
        vm.retry()
        advanceUntilIdle()
        assertEquals(original.endDate, (vm.state.value as TripReadyState.Ready).trip.endDate)
        assertTrue((vm.state.value as TripReadyState.Ready).canInvite)

        result = original.copy(memberIds = emptyList())
        vm.retry()
        advanceUntilIdle()
        assertFalse((vm.state.value as TripReadyState.Ready).canInvite)

        result = original.copy(ownerId = "another-owner")
        vm.retry()
        advanceUntilIdle()
        assertFalse((vm.state.value as TripReadyState.Ready).canInvite)

        result = original
        vm.retry()
        advanceUntilIdle()
        assertTrue((vm.state.value as TripReadyState.Ready).canInvite)
      }

  @Test
  fun retryCancelsEarlierLoadAndUsesNewestResult() =
      runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val repo = FakeTripRepository()
        val source =
            object : TripRepository by repo {
              override suspend fun getTrip(tripId: String): Trip? {
                calls++
                if (calls == 1) gate.await()
                return null
              }
            }
        val vm = TripReadyViewModel(source, "trip")
        runCurrent()
        vm.retry()
        advanceUntilIdle()
        assertEquals(2, calls)
        assertEquals(TripReadyState.Error, vm.state.value)
      }
}
