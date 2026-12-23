// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import androidx.lifecycle.ViewModelStore
import com.google.firebase.Timestamp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.FakeDestinationRepository
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.TripStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripOverviewMapViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val store = ViewModelStore()
  private val paris = TripLocation(latitude = 48.8566, longitude = 2.3522, name = "Paris")

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    store.clear()
    dispatcher.scheduler.runCurrent()
    Dispatchers.resetMain()
  }

  @Test
  fun initialLoadShowsLoadingUntilRepositoryReturns() = runTest {
    val pendingTrips = CompletableDeferred<List<Trip>>()
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              pendingTrips.await()
            }
        )

    assertEquals(TripOverviewMapUiState(isLoading = true), viewModel.uiState.value)
    runCurrent()
    assertEquals(1, requests)
    assertEquals(TripOverviewMapUiState(isLoading = true), viewModel.uiState.value)

    pendingTrips.complete(emptyList())
    advanceUntilIdle()

    assertEquals(TripOverviewMapUiState(), viewModel.uiState.value)
  }

  @Test
  fun successfulLoadHasOnePinPerTripAtItsFirstDestination() = runTest {
    val barcelona = TripLocation(latitude = 41.3851, longitude = 2.1734, name = "Barcelona")
    val london = TripLocation(latitude = 51.5074, longitude = -0.1278, name = "London")
    val viewModel =
        createViewModel(
            FakeTripRepository(
                trips =
                    listOf(
                        trip("first", listOf(paris, barcelona)),
                        trip("without-destinations", emptyList()),
                        trip("second", listOf(london)),
                    )
            )
        )

    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertFalse(state.isLoading)
    assertNull(state.errorMessage)
    // A trip with two cities still has one pin, and a trip without destinations has none.
    assertEquals(listOf("Paris", "London"), state.markers.map { it.locationName })
    assertEquals(listOf("first", "second"), state.markers.map { it.tripId })
    assertEquals(listOf("first trip", "second trip"), state.markers.map { it.title })
    assertEquals("first_Paris_48.8566_2.3522", state.markers.first().id)
    assertEquals(paris.latitude, state.markers.first().latitude, 0.0)
    assertEquals(paris.longitude, state.markers.first().longitude, 0.0)
  }

  @Test
  fun tripsReturnedOutOfOrderAreListedByStartDate() = runTest {
    val london = TripLocation(latitude = 51.5074, longitude = -0.1278, name = "London")
    val viewModel =
        createViewModel(
            FakeTripRepository(
                trips =
                    listOf(
                        trip("summer", startSeconds = 300),
                        trip("spring", listOf(paris, london), startSeconds = 200),
                        // A newly created trip comes last from the repository.
                        trip("winter", startSeconds = 100),
                    )
            )
        )

    advanceUntilIdle()

    assertEquals(
        listOf("winter", "spring", "summer"),
        viewModel.uiState.value.markers.map { it.tripId },
    )
    assertEquals(
        listOf("Paris", "Paris", "Paris"),
        viewModel.uiState.value.markers.map { it.locationName },
    )
  }

  @Test
  fun failedInitialLoadStopsLoadingAndExposesTheError() = runTest {
    val viewModel =
        createViewModel(FakeTripRepository(failure = IllegalStateException("Load failed")))

    advanceUntilIdle()

    assertEquals(TripOverviewMapUiState(errorMessage = "Load failed"), viewModel.uiState.value)
  }

  @Test
  fun retryClearsTheErrorAndLoadsFreshMarkers() = runTest {
    val retryResult = CompletableDeferred<List<Trip>>()
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              if (requests == 1) throw IllegalStateException("Load failed")
              retryResult.await()
            }
        )
    advanceUntilIdle()
    assertEquals("Load failed", viewModel.uiState.value.errorMessage)

    viewModel.loadTrips()
    runCurrent()

    assertEquals(2, requests)
    assertEquals(TripOverviewMapUiState(isLoading = true), viewModel.uiState.value)

    retryResult.complete(listOf(trip("retry")))
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isLoading)
    assertNull(viewModel.uiState.value.errorMessage)
    assertEquals(listOf("retry"), viewModel.uiState.value.markers.map { it.tripId })
  }

  @Test
  fun refreshKeepsMarkersWhileLoadingAndReplacesThemOnSuccess() = runTest {
    val refreshedTrips = CompletableDeferred<List<Trip>>()
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              if (requests == 1) listOf(trip("original")) else refreshedTrips.await()
            }
        )
    advanceUntilIdle()
    val originalState = viewModel.uiState.value

    viewModel.loadTrips()
    runCurrent()

    assertEquals(originalState.copy(isLoading = true), viewModel.uiState.value)

    refreshedTrips.complete(listOf(trip("replacement")))
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isLoading)
    assertNull(viewModel.uiState.value.errorMessage)
    assertEquals(listOf("replacement"), viewModel.uiState.value.markers.map { it.tripId })
  }

  @Test
  fun failedRefreshRemovesStaleMarkers() = runTest {
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              if (requests == 1) listOf(trip("original"))
              else throw IllegalStateException("Refresh failed")
            }
        )
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.markers.isNotEmpty())

    viewModel.loadTrips()
    advanceUntilIdle()

    assertEquals(TripOverviewMapUiState(errorMessage = "Refresh failed"), viewModel.uiState.value)
  }

  @Test
  fun returningToAFailedMapLeavesTheRetryToTheUser() = runTest {
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              throw IllegalStateException("Load failed")
            }
        )
    advanceUntilIdle()

    viewModel.refresh()
    advanceUntilIdle()

    assertEquals(1, requests)
    assertEquals("Load failed", viewModel.uiState.value.errorMessage)
  }

  @Test
  fun newLoadCancelsThePreviousRequestAndIgnoresItsResult() = runTest {
    val firstResult = CompletableDeferred<List<Trip>>()
    val latestResult = CompletableDeferred<List<Trip>>()
    var firstRequestCancelled = false
    var requests = 0
    val viewModel =
        createViewModel(
            repository {
              requests++
              if (requests == 1) {
                try {
                  firstResult.await()
                } finally {
                  firstRequestCancelled = true
                }
              } else {
                latestResult.await()
              }
            }
        )
    runCurrent()

    viewModel.loadTrips()
    runCurrent()

    assertTrue(firstRequestCancelled)
    assertEquals(2, requests)
    firstResult.complete(listOf(trip("outdated")))
    runCurrent()
    assertEquals(TripOverviewMapUiState(isLoading = true), viewModel.uiState.value)

    latestResult.complete(listOf(trip("latest")))
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isLoading)
    assertNull(viewModel.uiState.value.errorMessage)
    assertEquals(listOf("latest"), viewModel.uiState.value.markers.map { it.tripId })
  }

  @Test
  fun clearingViewModelCancelsTheRequestWithoutShowingAnError() = runTest {
    val requestCancelled = CompletableDeferred<Unit>()
    val viewModel =
        createViewModel(
            repository {
              try {
                awaitCancellation()
              } finally {
                requestCancelled.complete(Unit)
              }
            }
        )
    runCurrent()

    store.clear()
    runCurrent()

    assertTrue(requestCancelled.isCompleted)
    assertEquals(TripOverviewMapUiState(isLoading = true), viewModel.uiState.value)
  }

  private fun createViewModel(
      repository: TripRepository,
      destinations: FakeDestinationRepository? = null,
      connectivity: ConnectivityRepository? = null,
  ): TripOverviewMapViewModel =
      TripOverviewMapViewModel(repository, destinations, connectivity).also { store.put("map", it) }

  @Test
  fun countsTheDifferentCountriesOfAllDestinations() = runTest {
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon, porto))) })

    advanceUntilIdle()

    assertEquals(1, viewModel.uiState.value.countryCount)
  }

  @Test
  fun doesNotCountCountriesWhenOneIsUnknown() = runTest {
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon, paris))) })

    advanceUntilIdle()

    assertNull(viewModel.uiState.value.countryCount)
  }

  @Test
  fun aDestinationOffTheGlobeHasNoPin() = runTest {
    val nowhere = TripLocation(latitude = 120.0, longitude = 0.0, name = "Nowhere")
    val viewModel =
        createViewModel(repository { listOf(trip("bad", listOf(nowhere)), trip("good")) })

    advanceUntilIdle()

    assertEquals(listOf("good"), viewModel.uiState.value.markers.map { it.tripId })
  }

  @Test
  fun selectsAndClosesAKnownTripOnly() = runTest {
    val viewModel = createViewModel(repository { listOf(trip("a")) })
    advanceUntilIdle()

    viewModel.selectTrip("unknown")
    assertNull(viewModel.uiState.value.selectedTripId)
    viewModel.selectTrip("a")
    assertEquals("a", viewModel.uiState.value.selectedTripId)
    viewModel.closeTrip()
    assertNull(viewModel.uiState.value.selectedTripId)
  }

  @Test
  fun aReloadKeepsTheSelectionOnlyWhileTheTripExists() = runTest {
    var trips = listOf(trip("a"), trip("b"))
    val viewModel = createViewModel(repository { trips })
    advanceUntilIdle()
    viewModel.selectTrip("a")

    viewModel.loadTrips()
    advanceUntilIdle()
    assertEquals("a", viewModel.uiState.value.selectedTripId)

    trips = listOf(trip("b"))
    viewModel.loadTrips()
    advanceUntilIdle()
    assertNull(viewModel.uiState.value.selectedTripId)
  }

  @Test
  fun aSlowPhotoDoesNotHoldUpTheOthersAndOnlyAFewAreAskedAtOnce() = runTest {
    val release = CompletableDeferred<Unit>()
    val destinations =
        FakeDestinationRepository(
            cachedPhoto = { id ->
              if (id != "geonames:6") release.await()
              photoOf(id)
            }
        )
    val trips = (1..6).map { trip("t$it", listOf(lisbon.copy(destinationId = "geonames:$it"))) }
    val viewModel = createViewModel(repository { trips }, destinations)

    runCurrent()
    assertEquals(4, destinations.cachedPhotoRequests.size)

    release.complete(Unit)
    advanceUntilIdle()
    assertEquals(6, viewModel.uiState.value.photos.size)
  }

  @Test
  fun tripsSharingACityAreLookedUpOnce() = runTest {
    val destinations = FakeDestinationRepository(cachedPhoto = { photoOf("l") })
    val viewModel =
        createViewModel(
            repository { listOf(trip("a", listOf(lisbon)), trip("b", listOf(lisbon))) },
            destinations,
        )

    advanceUntilIdle()

    assertEquals(listOf("geonames:1"), destinations.cachedPhotoRequests)
    assertEquals(setOf("a", "b"), viewModel.uiState.value.photos.keys)
  }

  @Test
  fun closingGoesFromTheCardToTheOpenedPinAndThenToAllTrips() = runTest {
    val viewModel = createViewModel(repository { listOf(trip("a"), trip("b"), trip("c")) })
    advanceUntilIdle()

    viewModel.openGroup(listOf("a"))
    assertTrue(viewModel.uiState.value.groupTripIds.isEmpty())
    viewModel.openGroup(listOf("a", "b"))
    viewModel.selectTrip("b")
    viewModel.closeTrip()
    assertEquals(listOf("a", "b"), viewModel.uiState.value.groupTripIds)
    viewModel.closeTrip()
    assertTrue(viewModel.uiState.value.groupTripIds.isEmpty())

    viewModel.openGroup(listOf("a", "b"))
    viewModel.selectTrip("c")
    assertTrue(viewModel.uiState.value.groupTripIds.isEmpty())
    viewModel.showAll()
    assertNull(viewModel.uiState.value.selectedTripId)
  }

  @Test
  fun aPhotoNotFoundOfflineIsLookedUpAgainWhenBackOnline() = runTest {
    val connectivity = FakeConnectivityRepository(isOnlineInitially = false)
    var found: DestinationPhoto? = null
    val destinations = FakeDestinationRepository(cachedPhoto = { found })
    val viewModel =
        createViewModel(
            repository { listOf(trip("a", listOf(lisbon))) },
            destinations,
            connectivity,
        )
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.isOffline)
    assertTrue(viewModel.uiState.value.photos.isEmpty())

    found = photoOf("l")
    connectivity.online.value = true
    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isOffline)
    assertEquals(mapOf("a" to photoOf("l")), viewModel.uiState.value.photos)
  }

  @Test
  fun aFailingConnectivityCheckDoesNotStopTheTripsFromLoading() = runTest {
    val broken =
        object : ConnectivityRepository {
          override val isOnline = flow<Boolean> { error("no network service") }
        }
    val viewModel = createViewModel(repository { listOf(trip("a")) }, connectivity = broken)

    advanceUntilIdle()

    assertFalse(viewModel.uiState.value.isOffline)
    assertEquals(listOf("a"), viewModel.uiState.value.markers.map { it.tripId })
  }

  private val lisbon = TripLocation(38.7, -9.1, "Lisbon", "PT", destinationId = "geonames:1")
  private val porto = TripLocation(41.1, -8.6, "Porto", "PT", destinationId = "geonames:2")

  private fun photoOf(name: String) =
      DestinationPhoto("https://img/$name.jpg", "Ann", "https://src/$name", "CC BY", null)

  @Test
  fun eachTripGetsThePhotoKeptForItsFirstDestinationAndTheListDoesNotWaitForIt() = runTest {
    val pending = CompletableDeferred<DestinationPhoto?>()
    val destinations =
        FakeDestinationRepository(
            cachedPhoto = { id -> if (id == "geonames:1") pending.await() else photoOf("none") }
        )
    val viewModel =
        createViewModel(
            repository { listOf(trip("a", listOf(lisbon, porto)), trip("b", listOf(paris))) },
            destinations,
        )

    runCurrent()
    // The rows are listed while the photo is still being looked up.
    assertEquals(listOf("a", "b"), viewModel.uiState.value.markers.map { it.tripId })
    assertTrue(viewModel.uiState.value.photos.isEmpty())

    pending.complete(photoOf("lisbon"))
    advanceUntilIdle()

    assertEquals(mapOf("a" to photoOf("lisbon")), viewModel.uiState.value.photos)
    // Only the first destination is asked for; a trip without a city id is searched by name.
    assertEquals(listOf("geonames:1"), destinations.cachedPhotoRequests)
    assertEquals(listOf("Paris"), destinations.searchQueries)
  }

  @Test
  fun aCityWithoutAKeptPhotoLeavesTheRowWithoutOne() = runTest {
    val destinations = FakeDestinationRepository(cachedPhoto = { null })
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon))) }, destinations)

    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.photos.isEmpty())
    assertNull(viewModel.uiState.value.errorMessage)
  }

  @Test
  fun reloadingAsksAgainOnlyForCitiesStillWithoutAPhoto() = runTest {
    val destinations =
        FakeDestinationRepository(
            cachedPhoto = { id -> if (id == "geonames:1") photoOf("l") else null }
        )
    val viewModel =
        createViewModel(
            repository { listOf(trip("a", listOf(lisbon)), trip("b", listOf(porto))) },
            destinations,
        )
    advanceUntilIdle()

    viewModel.loadTrips()
    advanceUntilIdle()

    assertEquals(
        listOf("geonames:1", "geonames:2", "geonames:2"),
        destinations.cachedPhotoRequests,
    )
    assertEquals(mapOf("a" to photoOf("l")), viewModel.uiState.value.photos)
  }

  @Test
  fun aFailedPhotoLookupDoesNotHideTheTrips() = runTest {
    val destinations = FakeDestinationRepository(cachedPhoto = { error("disk unavailable") })
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon))) }, destinations)

    advanceUntilIdle()

    assertEquals(listOf("a"), viewModel.uiState.value.markers.map { it.tripId })
    assertNull(viewModel.uiState.value.errorMessage)
    assertTrue(viewModel.uiState.value.photos.isEmpty())
  }

  @Test
  fun aPhotoLookupThatFailedIsTriedAgainOnReload() = runTest {
    var calls = 0
    val destinations =
        FakeDestinationRepository(
            cachedPhoto = { if (calls++ == 0) error("disk unavailable") else photoOf("l") }
        )
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon))) }, destinations)
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.photos.isEmpty())

    viewModel.loadTrips()
    advanceUntilIdle()

    assertEquals(mapOf("a" to photoOf("l")), viewModel.uiState.value.photos)
    assertEquals(listOf("geonames:1", "geonames:1"), destinations.cachedPhotoRequests)
  }

  @Test
  fun leavingTheScreenStopsAPhotoLookupThatIsStillRunning() = runTest {
    val cancelled = CompletableDeferred<Unit>()
    val destinations =
        FakeDestinationRepository(
            cachedPhoto = {
              try {
                awaitCancellation()
              } finally {
                cancelled.complete(Unit)
              }
            }
        )
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon))) }, destinations)
    runCurrent()

    // The lookup started and is still suspended.
    assertEquals(listOf("geonames:1"), destinations.cachedPhotoRequests)
    assertFalse(cancelled.isCompleted)

    store.clear()
    advanceUntilIdle()

    assertTrue(cancelled.isCompleted)
    assertTrue(viewModel.uiState.value.photos.isEmpty())
  }

  @Test
  fun withoutADestinationRepositoryNoPhotosAreLookedUp() = runTest {
    val viewModel = createViewModel(repository { listOf(trip("a", listOf(lisbon))) })

    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.photos.isEmpty())
  }

  private fun repository(load: suspend () -> List<Trip>): TripRepository =
      object : TripRepository by FakeTripRepository() {
        override suspend fun getTrips(): List<Trip> = load()
      }

  private fun trip(
      id: String,
      destinations: List<TripLocation> = listOf(paris),
      startSeconds: Long = 0,
  ): Trip =
      Trip(
          uid = id,
          name = "$id trip",
          description = null,
          destinations = destinations,
          startDate = Timestamp(startSeconds, 0),
          endDate = Timestamp(0, 0),
          flexibleDates = false,
          travelMode = TravelMode.SOLO,
          travelerCount = 1,
          ownerId = "user",
          memberIds = listOf("user"),
          status = TripStatus.PLANNED,
          createdAt = Timestamp(0, 0),
      )
}
