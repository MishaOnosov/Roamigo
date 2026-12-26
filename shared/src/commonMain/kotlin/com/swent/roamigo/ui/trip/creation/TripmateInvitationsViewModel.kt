// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.trip.inviting.InvitationException
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/** Who was [invited] to the new trip, and who is [waiting]: being invited, or not invited. */
data class TripmateInvitationsUiState(
    val waiting: List<Tripmate> = emptyList(),
    val invited: List<Tripmate> = emptyList(),
    val isSending: Boolean = false,
)

/**
 * Invites the friends chosen while planning to the trip that now exists.
 *
 * The trip is already saved, so a failure here only leaves the friend in
 * [TripmateInvitationsUiState.waiting]. [savedStateHandle] holds the friends still to invite: after
 * process death only those are invited again, and the service returns an existing invitation
 * instead of sending a second one.
 */
class TripmateInvitationsViewModel(
    private val tripId: String,
    private val service: TripInvitationService,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
  private val mutableState =
      MutableStateFlow(TripmateInvitationsUiState(waiting = savedStateHandle.readTripmates()))
  val uiState = mutableState.asStateFlow()

  init {
    send()
  }

  /** Invites everyone who is still waiting. */
  fun send() {
    val waiting = uiState.value.waiting
    if (uiState.value.isSending || waiting.isEmpty()) return
    mutableState.update { it.copy(isSending = true) }
    viewModelScope.launch {
      // Requests start together, so leaving the screen early does not drop the later ones.
      coroutineScope {
        waiting.forEach { tripmate -> launch { if (invite(tripmate)) markInvited(tripmate) } }
      }
      mutableState.update { it.copy(isSending = false) }
    }
  }

  private suspend fun invite(tripmate: Tripmate): Boolean =
      try {
        service.sendDirectInvitation(tripId, tripmate.userId)
        true
      } catch (_: InvitationException.Conflict) {
        // They already joined the trip, for example through a link.
        true
      } catch (_: CancellationException) {
        currentCoroutineContext().ensureActive()
        false
      } catch (_: Exception) {
        false
      }

  private fun markInvited(tripmate: Tripmate) {
    val state = mutableState.updateAndGet {
      it.copy(waiting = it.waiting - tripmate, invited = it.invited + tripmate)
    }
    savedStateHandle.saveTripmates(state.waiting)
  }
}
