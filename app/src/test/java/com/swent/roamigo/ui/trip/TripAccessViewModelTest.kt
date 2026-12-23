// AI assistance was used for test development.
package com.swent.roamigo.ui.trip

import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TripAccessViewModelTest {
  private var reads = 0

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  private fun model(read: suspend () -> TripReadResult<Trip?>) =
      TripAccessViewModel(
          "trip",
          object : TripRepository by FakeTripRepository() {
            override suspend fun readTrip(tripId: String): TripReadResult<Trip?> {
              assertEquals("trip", tripId)
              reads++
              return read()
            }
          },
      )

  @Test
  fun aTripThatLoadsIsNotReadAgain() {
    val model = model { error("not expected") }

    model.onTripLoad(notFound = false)

    assertEquals(0, reads)
    assertEquals(TripAccess.UNKNOWN, model.access.value)
  }

  @Test
  fun onlyADeniedReadMakesTheTripPrivateAndItIsAskedOnce() {
    val answer = CompletableDeferred<TripReadResult<Trip?>>()
    val model = model { answer.await() }

    model.onTripLoad(notFound = true)
    model.onTripLoad(notFound = true)
    assertEquals(TripAccess.UNKNOWN, model.access.value)
    answer.complete(TripReadResult.PermissionDenied)

    assertEquals(1, reads)
    assertEquals(TripAccess.PRIVATE, model.access.value)
  }

  @Test
  fun aMissingTripAnEndedSessionOrAFailedReadIsNotPrivate() {
    val outcomes =
        listOf<() -> TripReadResult<Trip?>>(
            { TripReadResult.ServerConfirmed(null) },
            { TripReadResult.SignedOut },
            { throw IOException("Network unavailable") },
        )

    outcomes.forEach { outcome ->
      val model = model { outcome() }
      model.onTripLoad(notFound = true)
      assertEquals(TripAccess.NOT_PRIVATE, model.access.value)
    }
  }

  @Test
  fun loadingTheTripAgainAsksAgain() {
    val model = model { TripReadResult.PermissionDenied }

    model.onTripLoad(notFound = true)
    model.onTripLoad(notFound = false)
    assertEquals(TripAccess.UNKNOWN, model.access.value)
    model.onTripLoad(notFound = true)

    assertEquals(2, reads)
    assertEquals(TripAccess.PRIVATE, model.access.value)
  }
}
