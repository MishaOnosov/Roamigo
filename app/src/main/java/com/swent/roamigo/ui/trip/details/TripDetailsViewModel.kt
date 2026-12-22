// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteStatus
import com.swent.roamigo.ui.trip.TripActivityObservation
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The counts of the Details tab. A count is null while unknown or when it cannot be read. */
data class TripDetailsUiState(
    val suggestedPlaces: Int? = null,
    val placesAwaitingVotes: Int? = null,
    val openVotes: Int? = null,
    val voteClosesToday: Boolean = false,
    val loadFailed: Boolean = false,
)

/** Summarises a trip's places and votes for its Details tab. */
class TripDetailsViewModel(
    tripId: String,
    activityObservation: TripActivityObservation,
    voteRepository: VoteRepository,
    private val clock: Clock,
) : ViewModel() {
  private val votes: Flow<Result<List<Vote>>> =
      voteRepository
          .observeVotes(tripId)
          .map { Result.success(it) }
          .catch { emit(Result.failure(it)) }

  val uiState: StateFlow<TripDetailsUiState> =
      combine(activityObservation.activityState, votes) { activity, result ->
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
            )
          }
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), TripDetailsUiState())

  private fun Vote.isLive(): Boolean =
      status == VoteStatus.OPEN &&
          (closingTime == null || closingTime.toDate().toInstant().isAfter(clock.instant()))

  private fun Vote.closesToday(): Boolean =
      closingTime?.toDate()?.toInstant()?.atZone(clock.zone)?.toLocalDate() == LocalDate.now(clock)

  companion object {
    fun factory(
        tripId: String,
        activityObservation: TripActivityObservation,
        voteRepository: VoteRepository,
        clock: Clock,
    ) = viewModelFactory {
      initializer { TripDetailsViewModel(tripId, activityObservation, voteRepository, clock) }
    }
  }
}
