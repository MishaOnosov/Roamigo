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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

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

  // The photos found so far, so a reload does not ask for them again.
  private val photosByLocation = mutableMapOf<TripLocation, DestinationPhoto>()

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
                loadPhotos()
              }
            }
      }
    }
  }

  /** Loads trip markers, cancelling any previous load so only the latest request updates the UI. */
  fun loadTrips() = load(quiet = false)

  /**
   * Reads the trips again behind the map already shown, as when it is returned to. Without an
   * answer what is shown stays. A failed load is left for the user to retry.
   */
  fun refresh() {
    if (loadTripsJob?.isActive == true || _uiState.value.errorMessage != null) return
    load(quiet = _uiState.value.markers.isNotEmpty())
  }

  private fun load(quiet: Boolean) {
    loadTripsJob?.cancel()
    photosJob?.cancel()
    loadTripsJob = viewModelScope.launch {
      if (!quiet) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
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
                  groupTripIds =
                      groupOf(state.groupTripIds.filter { id -> markers.any { it.tripId == id } }),
                  isOffline = state.isOffline,
              )
            }
            loadPhotos()
          },
          onFailure = { error ->
            if (error is CancellationException) throw error
            if (quiet) return@fold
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
      if (state.markers.none { it.tripId == tripId }) state
      else
          state.copy(
              selectedTripId = tripId,
              // Closing the card goes back to the opened pin only for one of its trips.
              groupTripIds = state.groupTripIds.takeIf { tripId in it }.orEmpty(),
          )
    }
  }

  /** Opens the pin that stands for the trips [tripIds]. */
  fun openGroup(tripIds: List<String>) {
    _uiState.update { state ->
      val group = groupOf(tripIds.filter { id -> state.markers.any { it.tripId == id } })
      if (group.isEmpty()) state else state.copy(selectedTripId = null, groupTripIds = group)
    }
  }

  /** Closes the open trip card, or without one the opened pin of several trips. */
  fun closeTrip() {
    _uiState.update {
      if (it.selectedTripId != null) it.copy(selectedTripId = null)
      else it.copy(groupTripIds = emptyList())
    }
  }

  /** Goes back to all trips. */
  fun showAll() {
    _uiState.update { it.copy(selectedTripId = null, groupTripIds = emptyList()) }
  }

  private fun groupOf(tripIds: List<String>) = tripIds.takeIf { it.size > 1 }.orEmpty()

  private fun loadPhotos() {
    val repository = destinationRepository ?: return
    photosJob?.cancel()
    // The pin names the first destination, so that is the city whose photo it shows.
    val locations = trips.map { it.uid to it.destinations.first() }
    photosJob = viewModelScope.launch {
      showPhotos(locations)
      // A few at a time: one by one, many trips would wait minutes for the last photo, and all at
      // once would run into the providers' limits.
      val limiter = Semaphore(MAX_CONCURRENT_PHOTO_LOOKUPS)
      locations
          .map { it.second }
          .distinct()
          .filterNot { it in photosByLocation }
          .forEach { location ->
            launch {
              val photo =
                  try {
                    limiter.withPermit { repository.findPhotoOf(location) }
                  } catch (cancelled: CancellationException) {
                    throw cancelled
                  } catch (_: Exception) {
                    // A photo is only decoration: the trip stays usable without one.
                    null
                  }
              // "None" is not remembered here, since a lookup that failed answers the same; the
              // repository decides how long a miss lasts.
              if (photo != null) {
                photosByLocation[location] = photo
                showPhotos(locations)
              }
            }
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

private const val MAX_CONCURRENT_PHOTO_LOOKUPS = 4
