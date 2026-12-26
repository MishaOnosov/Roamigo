// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.ZonedMoment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.isAfter
import com.swent.roamigo.model.time.moment
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteStatus
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.TripActivityState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime

/** The counts of the Details tab. A count is null while unknown or when it cannot be read. */
data class TripDetailsUiState(
    val suggestedPlaces: Int? = null,
    val placesAwaitingVotes: Int? = null,
    val openVotes: Int? = null,
    val voteClosesToday: Boolean = false,
    val loadFailed: Boolean = false,
    /** The next accepted activity with a time still to come. */
    val nextStop: NextStop? = null,
    /** True once the activities are known and none of them is still to come. */
    val nothingAhead: Boolean = false,
)

/** Where the group goes next, and when. */
data class NextStop(
    val id: String,
    val tripId: String,
    val name: String,
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
    val start: LocalDateTime,
)

/** Summarises a trip's places and votes for its Details tab. */
class TripDetailsViewModel(
    tripId: String,
    activityObservation: TripActivityObservation,
    voteRepository: VoteRepository,
    private val clock: ZonedClock,
) : ViewModel() {
  @OptIn(ExperimentalCoroutinesApi::class)
  private val votes: Flow<Result<List<Vote>>> =
      voteRepository
          .observeVotes(tripId)
          .map { Result.success(it) }
          .catch { emit(Result.failure(it)) }
          .transformLatest { result ->
            emit(result)
            // A closing time passing changes the counts without any change to the stored votes.
            while (true) {
              val now = clock.now()
              val next =
                  result
                      .getOrNull()
                      .orEmpty()
                      .filter { it.status == VoteStatus.OPEN }
                      .mapNotNull { it.closingTime?.toDomainInstant() }
                      .filter { it.isAfter(now) }
                      .minOrNull() ?: break
              // Rounded up, so that the closing time has passed when the delay ends.
              delay((next - now).inWholeMilliseconds + 1)
              emit(result)
            }
          }

  // A stop that has started is no longer next, without any change to the stored activities.
  @OptIn(ExperimentalCoroutinesApi::class)
  private val activities: Flow<TripActivityState> =
      activityObservation.activityState.transformLatest { state ->
        emit(state)
        while (true) {
          val start = nextAccepted(state)?.startTime?.toDomainInstant() ?: break
          delay((start - clock.now()).inWholeMilliseconds + 1)
          emit(state)
        }
      }

  private fun nextAccepted(state: TripActivityState): Activity? =
      state.snapshot?.let { selectNextActivity(it.activities, clock.moment()) }

  private fun Activity.toNextStop(): NextStop? {
    val start = startTime?.toDomainInstant() ?: return null
    return NextStop(
        id = uid,
        tripId = tripId,
        name = name,
        placeName = location.name,
        latitude = location.latitude,
        longitude = location.longitude,
        start = start.toLocalDateTime(clock.zone),
    )
  }

  val uiState: StateFlow<TripDetailsUiState> =
      combine(activities, votes) { activity, result ->
            val suggestions =
                activity.snapshot?.activities?.filter { it.activityType == ActivityType.SUGGESTION }
            val open = result.getOrNull()?.filter { it.isLive() }
            val openIds = open?.map { it.uid }?.toSet()
            TripDetailsUiState(
                suggestedPlaces = suggestions?.size,
                placesAwaitingVotes =
                    openIds?.let { ids -> suggestions?.count { it.linkedVoteId in ids } },
                openVotes = open?.size,
                voteClosesToday = open.orEmpty().any { it.closesToday() },
                loadFailed = result.isFailure,
                nextStop = nextAccepted(activity)?.toNextStop(),
                // A place without a time is still planned, so it does not count as nothing.
                nothingAhead =
                    activity.snapshot?.activities?.none {
                      it.activityType == ActivityType.ACCEPTED && it.startTime == null
                    } == true && nextAccepted(activity) == null,
            )
          }
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), TripDetailsUiState())

  private fun Vote.isLive(): Boolean =
      status == VoteStatus.OPEN && (closingTime?.toDomainInstant()?.isAfter(clock.now()) ?: true)

  private fun Vote.closesToday(): Boolean = closingTime?.toLocalDate(clock.zone) == clock.today()

  companion object {
    fun factory(
        tripId: String,
        activityObservation: TripActivityObservation,
        voteRepository: VoteRepository,
        clock: ZonedClock,
    ) = viewModelFactory {
      initializer { TripDetailsViewModel(tripId, activityObservation, voteRepository, clock) }
    }
  }
}

// The trips home picks the next activity the same way; it stays in the Android app for now.
private fun selectNextActivity(activities: List<Activity>, now: ZonedMoment): Activity? =
    activities
        .mapNotNull { activity -> activity.startTime?.let { start -> activity to start } }
        .filter { (activity, start) ->
          activity.activityType == ActivityType.ACCEPTED &&
              !start.toDomainInstant().isBefore(now.instant)
        }
        .minByOrNull { (_, start) -> start }
        ?.first
