// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.findPhotoOf
import com.swent.roamigo.model.hasValidCoordinates
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.sortedByStartDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel responsible for loading trips and exposing [TripOverviewMapUiState].
 *
 * With a [destinationRepository] each trip also gets a photo of its first destination. The trips
 * are shown before any photo arrives, and a photo that cannot be found leaves the trip without one.
 */
class TripOverviewMapViewModel(
    private val tripRepository: TripRepository,
    private val destinationRepository: DestinationRepository? = null,
    connectivityRepository: ConnectivityRepository? = null,
) : ViewModel() {
  private val _uiState = MutableStateFlow(TripOverviewMapUiState(isLoading = true))
  val uiState: StateFlow<TripOverviewMapUiState> = _uiState.asStateFlow()

  private var loadTripsJob: Job? = null
  private var photosJob: Job? = null
  private var trips: List<Trip> = emptyList()

  // What was found for each city, misses included, so a reload does not ask again.
  private val photosByLocation = mutableMapOf<TripLocation, DestinationPhoto?>()

  init {
    loadTrips()
    connectivityRepository?.let { connectivity ->
      viewModelScope.launch {
        // Without an answer the map keeps working and simply does not claim to be offline.
        connectivity.isOnline
            .catch {}
            .collect { online ->
              val wasOffline = _uiState.value.isOffline
              _uiState.update { it.copy(isOffline = !online) }
              if (online && wasOffline) {
                // A photo that was not found offline may well be found now.
                photosByLocation.values.removeAll { it == null }
                loadPhotos()
              }
            }
      }
    }
  }

  /** Loads trip markers, cancelling any previous load so only the latest request updates the UI. */
  fun loadTrips() {
    loadTripsJob?.cancel()
    photosJob?.cancel()
    loadTripsJob = viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val result = runCatching { tripRepository.getTrips() }
      result.fold(
          onSuccess = { loaded ->
            // One pin per trip, at its first destination: the trip's own Map tab shows the rest.
            // The trip list follows the marker order, and the repository returns trips unordered.
            // A destination that is not on the globe has no pin rather than a wrong one.
            trips =
                loaded.sortedByStartDate().filter {
                  it.destinations.firstOrNull()?.hasValidCoordinates() == true
                }
            val markers = trips.map { it.toTripMarkerUiStates().first() }
            _uiState.update { state ->
              TripOverviewMapUiState(
                  markers = markers,
                  countryCount = countryCountOf(trips),
                  selectedTripId =
                      state.selectedTripId?.takeIf { id -> markers.any { it.tripId == id } },
                  isOffline = state.isOffline,
              )
            }
            loadPhotos()
          },
          onFailure = { error ->
            if (error is CancellationException) throw error
            trips = emptyList()
            _uiState.update {
              TripOverviewMapUiState(
                  errorMessage = error.localizedMessage.orEmpty(),
                  isOffline = it.isOffline,
              )
            }
          },
      )
    }
  }

  /** Opens the card of the trip [tripId]; an unknown trip is ignored. */
  fun selectTrip(tripId: String) {
    _uiState.update { state ->
      if (state.markers.none { it.tripId == tripId }) state else state.copy(selectedTripId = tripId)
    }
  }

  /** Closes the open trip card. */
  fun closeTrip() {
    _uiState.update { it.copy(selectedTripId = null) }
  }

  private fun loadPhotos() {
    val repository = destinationRepository ?: return
    photosJob?.cancel()
    // The pin names the first destination, so that is the city whose photo it shows.
    val locations = trips.map { it.uid to it.destinations.first() }
    photosJob = viewModelScope.launch {
      showPhotos(locations)
      for ((_, location) in locations) {
        if (location in photosByLocation) continue
        photosByLocation[location] =
            try {
              repository.findPhotoOf(location)
            } catch (cancelled: CancellationException) {
              throw cancelled
            } catch (_: Exception) {
              // A photo is only decoration: the trip stays usable without one. The failure is not
              // remembered, so a reload can recover; only answers, including "none", are kept.
              continue
            }
        showPhotos(locations)
      }
    }
  }

  private fun showPhotos(locations: List<Pair<String, TripLocation>>) {
    val photos = buildMap {
      locations.forEach { (tripId, location) ->
        photosByLocation[location]?.let { put(tripId, it) }
      }
    }
    _uiState.update { it.copy(photos = photos) }
  }
}
