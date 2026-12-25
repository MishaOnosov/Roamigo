// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.location.LocationSharingException
import com.swent.roamigo.model.trip.TripChangeException
import com.swent.roamigo.model.trip.TripRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Why the user is still in the trip, as far as the app knows. */
internal enum class LeaveTripFailure {
  /** The device is offline, so nothing was sent. */
  OFFLINE,

  /** The server refused: the organiser cannot leave. */
  NOT_ALLOWED,

  /** The server did not confirm. The user may have left already, and trying again is safe. */
  UNCONFIRMED,
}

/** Where leaving a trip stands. */
internal sealed interface LeaveTripUiState {
  /** Nothing is asked or running. */
  data object Idle : LeaveTripUiState

  /** The user is asked to confirm, or told why the last attempt failed. */
  data class Asking(
      val tripName: String,
      val isLeaving: Boolean = false,
      val failure: LeaveTripFailure? = null,
  ) : LeaveTripUiState

  /** The user is no longer in the trip; the screen leaves. */
  data object Left : LeaveTripUiState
}

/**
 * Takes the user off [tripId] once they confirm. The location sharing stops on the device first, so
 * that it never publishes a position to a trip the user left.
 */
internal class LeaveTripViewModel(
    private val tripId: String,
    private val tripRepository: TripRepository,
    private val connectivityRepository: ConnectivityRepository,
    private val locationRepository: () -> LocationRepository,
) : ViewModel() {
  private val _uiState = MutableStateFlow<LeaveTripUiState>(LeaveTripUiState.Idle)
  val uiState: StateFlow<LeaveTripUiState> = _uiState.asStateFlow()

  /** Asks to confirm leaving the trip, named [tripName]. */
  fun request(tripName: String) {
    if (_uiState.value == LeaveTripUiState.Idle) {
      _uiState.value = LeaveTripUiState.Asking(tripName)
    }
  }

  /** Closes the question, unless a request that cannot be called back is running. */
  fun dismiss() {
    val current = _uiState.value as? LeaveTripUiState.Asking ?: return
    if (!current.isLeaving) _uiState.value = LeaveTripUiState.Idle
  }

  /** Leaves the trip once confirmed, or tries again after a failure the server did not refuse. */
  fun confirm(beforeLeaving: () -> Unit = {}) {
    val current = _uiState.value as? LeaveTripUiState.Asking ?: return
    if (current.isLeaving || current.failure == LeaveTripFailure.NOT_ALLOWED) return
    _uiState.value = current.copy(isLeaving = true, failure = null)
    viewModelScope.launch {
      val failure = leave(beforeLeaving)
      _uiState.value =
          if (failure == null) LeaveTripUiState.Left
          else current.copy(isLeaving = false, failure = failure)
    }
  }

  private suspend fun leave(beforeLeaving: () -> Unit): LeaveTripFailure? {
    if (!connectivityRepository.isOnline.first()) return LeaveTripFailure.OFFLINE
    try {
      beforeLeaving()
      locationRepository().stopSharing(tripId)
    } catch (error: LocationSharingException) {
      // The device no longer publishes; only removing the last position failed, which leaving does.
      Log.w(TAG, "Could not remove the shared location before leaving", error)
    }
    return try {
      tripRepository.leaveTrip(tripId)
      null
    } catch (error: TripChangeException) {
      if (error is TripChangeException.NotAllowed) LeaveTripFailure.NOT_ALLOWED
      else LeaveTripFailure.UNCONFIRMED
    }
  }

  companion object {
    private const val TAG = "LeaveTripViewModel"

    /** Builds the ViewModel; [locationRepository] is only asked for once the user confirms. */
    fun factory(
        tripId: String,
        tripRepository: TripRepository,
        connectivityRepository: ConnectivityRepository,
        locationRepository: () -> LocationRepository,
    ) = viewModelFactory {
      initializer {
        LeaveTripViewModel(tripId, tripRepository, connectivityRepository, locationRepository)
      }
    }
  }
}
