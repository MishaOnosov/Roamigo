// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.friends.otherUserId
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.ui.trip.inviting.inviteRows
import com.swent.roamigo.ui.trip.inviting.loadInviteProfiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The user's friends, as offered while planning a trip. */
sealed interface TripmatesUiState {
  /** The friends are being loaded. */
  data object Loading : TripmatesUiState

  /** The friends could not be loaded; the trip can still be created. */
  data object Failed : TripmatesUiState

  /**
   * The [friends] who can be invited. [someUnavailable] is true when others exist whose profile
   * could not be read, so they cannot be told apart.
   */
  data class Ready(val friends: List<Tripmate>, val someUnavailable: Boolean = false) :
      TripmatesUiState
}

/** Loads the friends the user can choose as tripmates before the trip exists. */
class TripmatesViewModel(
    private val friendRepository: FriendRepository,
    private val userRepository: UserRepository,
    private val currentUserId: String,
) : ViewModel() {
  private val mutableState = MutableStateFlow<TripmatesUiState>(TripmatesUiState.Loading)
  val uiState = mutableState.asStateFlow()
  private var loadJob: Job? = null

  /** Loads the friends, unless they are already loaded or loading. */
  fun load() {
    val current = uiState.value
    val complete = current is TripmatesUiState.Ready && !current.someUnavailable
    if (complete || loadJob?.isActive == true) return
    mutableState.value = TripmatesUiState.Loading
    loadJob = viewModelScope.launch { mutableState.value = readFriends() }
  }

  private suspend fun readFriends(): TripmatesUiState {
    // Without an account the friends are unknown, which is not the same as having none.
    if (currentUserId.isBlank()) return TripmatesUiState.Failed
    return try {
      val ids = friendRepository.getFriends().mapNotNull { it.otherUserId(currentUserId) }.toSet()
      val rows = inviteRows(ids, emptySet(), emptyMap(), loadInviteProfiles(userRepository, ids))
      val friends = rows.mapNotNull { row ->
        row.name?.let { Tripmate(row.userId, it, row.photoUrl) }
      }
      if (friends.isEmpty() && rows.isNotEmpty()) TripmatesUiState.Failed
      else TripmatesUiState.Ready(friends, someUnavailable = friends.size < rows.size)
    } catch (_: CancellationException) {
      // A cancelled Firebase task must not look like endless loading while the screen is open.
      currentCoroutineContext().ensureActive()
      TripmatesUiState.Failed
    } catch (_: Exception) {
      TripmatesUiState.Failed
    }
  }
}
