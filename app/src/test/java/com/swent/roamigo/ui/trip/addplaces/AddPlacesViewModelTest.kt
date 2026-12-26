// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.addplaces

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.place.Place
import com.swent.roamigo.model.place.PlaceCandidate
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.place.PlaceProximity
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PlaceSearchException
import com.swent.roamigo.model.place.PopularPlace
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.time.toLocalTime
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.TripDraft
import com.swent.roamigo.model.trip.activity.ActivityCreationException
import com.swent.roamigo.model.trip.activity.ActivityDraft
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.FakeActivityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AddPlacesViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val zone: TimeZone = TimeZone.UTC
  private val monday = LocalDate(2027, 3, 1)
  private val days = listOf(monday, monday.plusDays(1), monday.plusDays(2))

  @Before fun setUp() = Dispatchers.setMain(dispatcher)

  @After fun tearDown() = Dispatchers.resetMain()

  /** Refuses the places named in [refused] until they are taken out of it. */
  private class Refusing(private val delegate: FakeActivityRepository = FakeActivityRepository()) :
      ActivityRepository by delegate {
    val refused = mutableSetOf<String>()
    val ids = mutableListOf<String>()
    /** Stores the next activity but loses the answer. */
    var loseAnswer = false

    override suspend fun createActivity(
        tripId: String,
        activityId: String,
        draft: ActivityDraft,
    ): Activity {
      ids += activityId
      if (draft.name in refused) throw ActivityCreationException.PermissionDenied()
      val stored = delegate.createActivity(tripId, activityId, draft)
      if (loseAnswer) {
        loseAnswer = false
        throw ActivityCreationException.Unknown(null)
      }
      return stored
    }

    suspend fun stored() = delegate.observeActivities("trip").first()
  }

  private val trips =
      FakeTripRepository(currentUserId = "owner").also {
        runBlocking {
          it.createTrip(
              "trip",
              TripDraft(
                  "Paris",
                  listOf(TripLocation(48.85, 2.35, "Paris", "FR")),
                  monday.atStartOfDayIn(zone),
                  monday.plusDays(2).atStartOfDayIn(zone),
                  false,
                  TravelMode.GROUP,
                  3,
              ),
          )
        }
      }

  private val popular =
      object : PopularPlaceRepository {
        var places = listOf("Louvre", "Eiffel Tower", "Orsay").map(::popularPlace)

        override suspend fun popularPlaces(
            city: String,
            countryCode: String?,
            near: PlaceProximity?,
        ) = places
      }

  private val search =
      object : PlaceRepository {
        var failResolve = false

        override suspend fun searchPlaces(
            query: String,
            proximity: PlaceProximity?,
            countryCodes: Set<String>,
        ) = listOf(PlaceCandidate("cafe", "Café", "1 Rue"))

        override suspend fun resolvePlace(candidate: PlaceCandidate): Place {
          if (failResolve) throw PlaceSearchException.Unavailable("offline")
          return Place(candidate.name, candidate.address, 48.86, 2.34)
        }
      }

  private fun popularPlace(name: String) =
      PopularPlace(
          Place(name, null, 48.86, 2.33),
          PlacePhoto("https://upload.wikimedia.org/$name.jpg", "https://en.wikipedia.org/$name"),
      )

  private fun TestScope.model(
      activities: ActivityRepository,
      savedState: SavedStateHandle = SavedStateHandle(),
      online: Boolean = true,
  ): AddPlacesViewModel {
    val model =
        AddPlacesViewModel(
            "trip",
            days,
            monday,
            activities,
            trips,
            search,
            savedState,
            popular,
            connectivity = FakeConnectivityRepository(online),
            zone = zone,
        )
    advanceUntilIdle()
    return model
  }

  private fun AddPlacesViewModel.tick(name: String) =
      toggle(uiState.value.tiles.first { it.name == name })

  private fun Activity.day() = startTime!!.toDomainInstant().toLocalDate(zone)

  private fun Activity.time() = startTime!!.toDomainInstant().toLocalTime(zone)

  @Test
  fun ticksGetFreeTimesOnTheirDayAndAreAllAddedAtOnce() = runTest {
    val repository = Refusing()
    val model = model(repository)

    model.tick("Louvre")
    model.tick("Eiffel Tower")
    model.selectDay(days[1])
    model.tick("Orsay")
    model.addAll()
    advanceUntilIdle()

    val stored = repository.stored().sortedBy { it.startTime }
    assertEquals(listOf("Louvre", "Eiffel Tower", "Orsay"), stored.map { it.name })
    assertEquals(listOf(monday, monday, days[1]), stored.map { it.day() })
    assertEquals(
        listOf("09:00", "11:30", "09:00").map(LocalTime::parse),
        stored.map { it.time() },
    )
    assertTrue(model.uiState.value.done)
  }

  @Test
  fun aRefusedPlaceStaysTickedAndRetryingAddsNothingTwice() = runTest {
    val repository = Refusing().apply { refused += "Eiffel Tower" }
    val model = model(repository)
    listOf("Louvre", "Eiffel Tower", "Orsay").forEach { model.tick(it) }

    model.addAll()
    advanceUntilIdle()

    assertTrue(model.uiState.value.addFailed)
    assertFalse(model.uiState.value.done)
    assertEquals(listOf("Eiffel Tower"), model.uiState.value.pending.map { it.location.name })
    assertEquals(2, repository.stored().size)

    repository.refused.clear()
    model.addAll()
    advanceUntilIdle()

    assertEquals(3, repository.stored().size)
    // The retry only sends the refused place, with the ID it already had.
    assertEquals(4, repository.ids.size)
    assertEquals(repository.ids[1], repository.ids[3])
    assertTrue(model.uiState.value.done)
  }

  @Test
  fun aLostAnswerThenANewTimeAfterProcessDeathStillGivesOneActivity() = runTest {
    val repository = Refusing().apply { loseAnswer = true }
    val saved = SavedStateHandle()
    val first = model(repository, saved)
    first.tick("Louvre")
    first.addAll()
    advanceUntilIdle()
    assertEquals(PickStatus.FAILED, first.uiState.value.picks.single().status)

    val restored = model(repository, saved)
    val pick = restored.uiState.value.picks.single()
    restored.updateTime(pick.tileId, LocalTime(16, 0))
    restored.addAll()
    advanceUntilIdle()

    val stored = repository.stored().single()
    assertEquals(LocalTime(16, 0), stored.time())
    assertTrue(restored.uiState.value.done)
  }

  @Test
  fun unticking() = runTest {
    val model = model(Refusing())

    model.tick("Louvre")
    model.tick("Louvre")

    assertTrue(model.uiState.value.picks.isEmpty())
  }

  @Test
  fun aSearchResultIsLookedUpWhenTickedAndAFailureSaysSo() = runTest {
    val model = model(Refusing())
    model.updateQuery("caf")
    advanceUntilIdle()
    search.failResolve = true
    model.tick("Café")
    advanceUntilIdle()
    assertTrue(model.uiState.value.resolveFailed)
    assertTrue(model.uiState.value.picks.isEmpty())

    search.failResolve = false
    model.tick("Café")
    advanceUntilIdle()
    model.updateQuery("")

    assertEquals("Café", model.uiState.value.picks.single().location.name)
    // The ticked result stays on screen among the suggestions.
    assertEquals("Café", model.uiState.value.tiles.first().name)
  }

  @Test
  fun offlineWithoutSuggestionsOffersTheTripsOwnPlaces() = runTest {
    popular.places = emptyList()

    val model = model(Refusing(), online = false)

    assertFalse(model.uiState.value.online)
    assertEquals(listOf("Paris"), model.uiState.value.tiles.map { it.name })
  }
}
