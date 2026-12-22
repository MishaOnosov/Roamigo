// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Why a trip that could not be found is missing. */
internal enum class TripAccess {
  /** Not asked, or not answered yet. */
  UNKNOWN,

  /** The trip exists, and the user is not one of its members. */
  PRIVATE,

  /** The trip is missing for another reason, or the reason could not be read. */
  NOT_PRIVATE,
}

/**
 * Tells a trip the user may not open from one that does not exist. The trip's own load reports both
 * as not found, so this reads the trip once more, and only then.
 */
internal class TripAccessViewModel(
    private val tripId: String,
    private val repository: TripRepository,
) : ViewModel() {
  private val _access = MutableStateFlow(TripAccess.UNKNOWN)
  val access: StateFlow<TripAccess> = _access.asStateFlow()
  private var check: Job? = null

  /** Follows the trip's load: asks once it is [notFound], and forgets the answer otherwise. */
  fun onTripLoad(notFound: Boolean) {
    if (!notFound) {
      check?.cancel()
      check = null
      _access.value = TripAccess.UNKNOWN
      return
    }
    // The screen reports the same load again after a rotation.
    if (check != null) return
    check = viewModelScope.launch {
      _access.value =
          try {
            if (repository.readTrip(tripId) == TripReadResult.PermissionDenied) TripAccess.PRIVATE
            else TripAccess.NOT_PRIVATE
          } catch (error: CancellationException) {
            throw error
          } catch (error: Exception) {
            Log.w("TripAccessViewModel", "Could not read why the trip is missing", error)
            TripAccess.NOT_PRIVATE
          }
    }
  }

  companion object {
    fun factory(tripId: String, repository: TripRepository) = viewModelFactory {
      initializer { TripAccessViewModel(tripId, repository) }
    }
  }
}
