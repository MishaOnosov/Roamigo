// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.location.FakeLocationRepository
import com.swent.roamigo.model.location.LocationSharingException
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TripChangeException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LeaveTripViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val trips = FakeTripRepository(currentUserId = "sam")
  private val connectivity = FakeConnectivityRepository()
  private val location = FakeLocationRepository(hasPermission = true)
  private val model by lazy {
    LeaveTripViewModel("trip", trips, connectivity) { location }
        .also { it.request("Lisbon & Porto") }
  }

  @Before fun setUp() = Dispatchers.setMain(dispatcher)

  @After fun tearDown() = Dispatchers.resetMain()

  private fun failure() = (model.uiState.value as LeaveTripUiState.Asking).failure

  @Test
  fun leavingStopsTheSharingOnTheDeviceBeforeItTellsTheServer() =
      runTest(dispatcher) {
        location.startSharing("trip")
        trips.changeGate = CompletableDeferred()

        model.confirm()
        model.confirm()
        model.dismiss()
        advanceUntilIdle()

        assertTrue(location.sharedTripIds.isEmpty())
        // The second tap and the dismissal are ignored while the request runs.
        assertEquals(listOf("trip"), trips.leaveCalls)
        assertEquals(
            LeaveTripUiState.Asking("Lisbon & Porto", isLeaving = true),
            model.uiState.value,
        )

        trips.changeGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(LeaveTripUiState.Left, model.uiState.value)
      }

  @Test
  fun offlineNothingIsSentOrStopped() =
      runTest(dispatcher) {
        connectivity.online.value = false

        var mapSessionStopped = false
        model.confirm { mapSessionStopped = true }
        advanceUntilIdle()

        assertEquals(LeaveTripFailure.OFFLINE, failure())
        assertTrue(trips.leaveCalls.isEmpty() && location.stopSharingCalls.isEmpty())
        assertFalse(mapSessionStopped)
      }

  @Test
  fun aLostAnswerCanBeRetried() =
      runTest(dispatcher) {
        trips.changeFailure = TripChangeException.Unavailable()
        model.confirm()
        advanceUntilIdle()
        assertEquals(LeaveTripFailure.UNCONFIRMED, failure())

        trips.changeFailure = null
        model.confirm()
        advanceUntilIdle()
        assertEquals(LeaveTripUiState.Left, model.uiState.value)
      }

  @Test
  fun aRefusedOrganiserCannotRetryButCanClose() =
      runTest(dispatcher) {
        trips.changeFailure = TripChangeException.NotAllowed()
        model.confirm()
        advanceUntilIdle()
        assertEquals(LeaveTripFailure.NOT_ALLOWED, failure())

        model.confirm()
        advanceUntilIdle()
        assertEquals(1, trips.leaveCalls.size)

        model.dismiss()
        assertEquals(LeaveTripUiState.Idle, model.uiState.value)
        // Nothing is asked any more, so there is nothing to confirm or close.
        model.confirm()
        model.dismiss()
        advanceUntilIdle()
        assertEquals(1, trips.leaveCalls.size)
      }

  @Test
  fun aPositionThatCouldNotBeRemovedDoesNotKeepTheUserInTheTrip() =
      runTest(dispatcher) {
        location.stopSharingError = LocationSharingException("timeout")

        model.confirm()
        advanceUntilIdle()

        assertEquals(LeaveTripUiState.Left, model.uiState.value)
      }
}
