// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.findPhotoOf
import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.isOrganizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil

/** What the trip-ready screen shows: loading, an error, or the new trip. */
sealed interface TripReadyState {
  /** The trip is being loaded. */
  data object Loading : TripReadyState

  /** The trip could not be loaded. */
  data object Error : TripReadyState

  /** The trip, with its dates, its length in [days] and whether the user may invite people. */
  data class Ready(
      val trip: Trip,
      val startDate: LocalDate,
      val endDate: LocalDate,
      val days: Long,
      val canInvite: Boolean = false,
  ) : TripReadyState
}

/** Loads the trip that was just created and whether the user may invite people to it. */
class TripReadyViewModel(
    private val repository: TripRepository,
    private val tripId: String,
    private val currentUserId: String? = null,
    private val destinationRepository: DestinationRepository? = null,
) : ViewModel() {
  private val mutableState = MutableStateFlow<TripReadyState>(TripReadyState.Loading)
  val state = mutableState.asStateFlow()

  private val mutablePhoto = MutableStateFlow<DestinationPhoto?>(null)

  /** The photo of the trip's first city, or `null` while it is unknown or when there is none. */
  val photo = mutablePhoto.asStateFlow()

  private var loadJob: Job? = null

  init {
    retry()
  }

  /** Loads the trip again. */
  fun retry() {
    loadJob?.cancel()
    mutableState.value = TripReadyState.Loading
    loadJob = viewModelScope.launch {
      try {
        val trip = repository.getTrip(tripId)
        val zone = TimeZone.currentSystemDefault()
        val start = trip?.startDate?.toLocalDate(zone)
        val end = trip?.endDate?.toLocalDate(zone)
        mutableState.value =
            if (
                trip == null ||
                    trip.uid != tripId ||
                    trip.destinations.isEmpty() ||
                    trip.destinations.any { it.name.isBlank() } ||
                    start == null ||
                    end == null ||
                    end.isBefore(start)
            ) {
              TripReadyState.Error
            } else {
              TripReadyState.Ready(
                  trip = trip,
                  startDate = start,
                  endDate = end,
                  days = start.daysUntil(end) + 1L,
                  canInvite = trip.isOrganizer(currentUserId),
              )
            }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        mutableState.value = TripReadyState.Error
      }
      (mutableState.value as? TripReadyState.Ready)?.let { loadPhoto(it.trip) }
    }
  }

  private suspend fun loadPhoto(trip: Trip) {
    if (destinationRepository == null || mutablePhoto.value != null) return
    try {
      mutablePhoto.value = destinationRepository.findPhotoOf(trip.destinations.first())
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (_: Exception) {
      // The photo is optional: the trip is shown on a plain background without it.
    }
  }
}
