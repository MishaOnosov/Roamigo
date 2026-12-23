// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.findPhotoOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The photo of the city a trip goes to, for the header of the trip screen. */
internal class TripPhotoViewModel(private val destinations: DestinationRepository) : ViewModel() {
  private val mutablePhoto = MutableStateFlow<DestinationPhoto?>(null)
  val photo = mutablePhoto.asStateFlow()

  private var location: TripLocation? = null
  private var search: Job? = null

  /** Looks for the photo of [destination], unless it was already found or is being looked for. */
  fun load(destination: TripLocation) {
    val pending = search?.isActive == true
    if (destination == location && (pending || mutablePhoto.value != null)) return
    if (destination != location) mutablePhoto.value = null
    location = destination
    search?.cancel()
    search = viewModelScope.launch {
      try {
        mutablePhoto.value = destinations.findPhotoOf(destination)
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        // The photo is decoration: the header keeps its plain colour without it.
      }
    }
  }

  companion object {
    fun factory(destinations: DestinationRepository) = viewModelFactory {
      initializer { TripPhotoViewModel(destinations) }
    }
  }
}
