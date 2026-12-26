// AI assistance was used for test development.
package com.swent.roamigo.ui.trip.details

import com.google.firebase.Timestamp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.minusSeconds
import com.swent.roamigo.model.time.plusMillis
import com.swent.roamigo.model.time.plusSeconds
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.activity.ActivityDraft
import com.swent.roamigo.model.trip.activity.ActivitySnapshot
import com.swent.roamigo.model.trip.activity.ActivitySnapshotSource
import com.swent.roamigo.model.trip.activity.toActivity
import com.swent.roamigo.model.trip.voting.InMemoryVoteRepository
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteStatus
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.TripActivityState
import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripDetailsViewModelTest {
  private val now = Instant.parse("2026-05-10T10:00:00Z")
  private val clock = ZonedClock.fixed(now, TimeZone.UTC)

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  private fun vote(id: String, status: VoteStatus = VoteStatus.OPEN, closes: Instant? = null) =
      Vote(
          uid = id,
          tripId = "trip",
          question = "Question",
          options = emptyList(),
          createdByUserId = "member",
          status = status,
          creationTime = Timestamp(1, 0),
          closingTime = closes?.let { Timestamp(it.epochSeconds, 0) },
          winningOptionId = null,
      )

  private fun place(id: String, type: ActivityType, voteId: String?) =
      ActivityDraft("Place", null, TripLocation(1.0, 2.0, "Here"), null, null)
          .toActivity(id, "trip", "member", Timestamp(1, 0))
          .copy(activityType = type, linkedVoteId = voteId)

  private fun observation(state: TripActivityState) =
      object : TripActivityObservation {
        override val activityState = MutableStateFlow(state)

        override fun retryActivities() = Unit
      }

  private fun current(vararg places: com.swent.roamigo.model.trip.Activity) =
      TripActivityState.Current(
          ActivitySnapshot(places.toList(), ActivitySnapshotSource.SERVER_CONFIRMED)
      )

  private fun viewModel(activities: TripActivityState, votes: VoteRepository) =
      TripDetailsViewModel("trip", observation(activities), votes, clock)

  @Test
  fun countsSuggestionsAndTheVotesStillOpen() = runTest {
    val votes =
        InMemoryVoteRepository(
            listOf(
                vote("today", closes = now.plusSeconds(3600)),
                vote("later", closes = now.plusSeconds(200_000)),
                vote("expired", closes = now.minusSeconds(1)),
                vote("closed", status = VoteStatus.CLOSED),
            )
        )
    val activities =
        current(
            place("a", ActivityType.SUGGESTION, "today"),
            place("b", ActivityType.SUGGESTION, "closed"),
            place("c", ActivityType.ACCEPTED, null),
        )

    val state = viewModel(activities, votes).uiState.first { it.openVotes != null }

    assertEquals(
        TripDetailsUiState(
            suggestedPlaces = 2,
            placesAwaitingVotes = 1,
            openVotes = 2,
            voteClosesToday = true,
        ),
        state,
    )
  }

  @Test
  fun leavesVoteCountsUnknownWhenVotesCannotBeRead() = runTest {
    val failing =
        object : VoteRepository by InMemoryVoteRepository() {
          override fun observeVotes(tripId: String): Flow<List<Vote>> = flow {
            throw IOException("offline")
          }
        }

    val state =
        viewModel(current(place("a", ActivityType.SUGGESTION, "v")), failing).uiState.first {
          it.loadFailed
        }

    assertEquals(
        TripDetailsUiState(suggestedPlaces = 1, loadFailed = true, nothingAhead = true),
        state,
    )
  }

  @Test
  fun theNextStopIsTheEarliestPlannedPlaceStillToCome() = runTest {
    val past = timed("past", now.minusSeconds(60))
    val later = timed("later", now.plusSeconds(7200))
    val next = timed("next", now.plusSeconds(3600))
    val untimed = place("untimed", ActivityType.ACCEPTED, null)

    val state =
        viewModel(current(past, later, next, untimed), InMemoryVoteRepository()).uiState.first {
          it.openVotes != null
        }

    assertEquals("next", state.nextStop?.id)
    assertEquals(false, state.nothingAhead)
  }

  private fun timed(id: String, start: Instant) =
      place(id, ActivityType.ACCEPTED, null).copy(startTime = Timestamp(start.epochSeconds, 0))

  @Test
  fun aVoteStopsCountingOnceItsClosingTimePasses() = runTest {
    val dispatcher = UnconfinedTestDispatcher(testScheduler)
    Dispatchers.setMain(dispatcher)
    // A clock that follows the virtual time of the test.
    val ticking =
        object : ZonedClock {
          override val zone = TimeZone.UTC

          override fun now(): Instant = now.plusMillis(testScheduler.currentTime)
        }
    val votes =
        InMemoryVoteRepository(
            listOf(
                vote("soon", closes = now.plusSeconds(60)),
                vote("later", closes = now.plusSeconds(120)),
                vote("untimed"),
            )
        )
    val model =
        TripDetailsViewModel(
            "trip",
            observation(current(place("a", ActivityType.SUGGESTION, "soon"))),
            votes,
            ticking,
        )
    backgroundScope.launch(dispatcher) { model.uiState.collect {} }
    assertEquals(3, model.uiState.value.openVotes)
    assertEquals(1, model.uiState.value.placesAwaitingVotes)

    advanceTimeBy(60_002)
    assertEquals(2, model.uiState.value.openVotes)
    assertEquals(0, model.uiState.value.placesAwaitingVotes)

    advanceTimeBy(60_000)
    assertEquals(1, model.uiState.value.openVotes)
    assertEquals(false, model.uiState.value.voteClosesToday)
  }
}
