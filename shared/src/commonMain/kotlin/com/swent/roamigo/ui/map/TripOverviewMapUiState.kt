// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.map

import com.swent.roamigo.model.destination.DestinationPhoto

/**
 * Represents the UI state for the world map of all trips.
 *
 * @property markers One [TripMarkerUiState] per trip, at its first destination.
 * @property isLoading Whether trip destinations are currently loading from the repository.
 * @property errorMessage Optional error message if loading trip destinations failed.
 * @property photos The photo of each trip's first destination, by trip ID. A trip without an entry
 *   has no photo yet, or none was found for its city.
 * @property countryCount Countries the trips go to, or null when it is not known for all of them.
 * @property selectedTripId The trip whose card is open, or null.
 * @property groupTripIds The trips of the opened pin of several trips, or empty.
 * @property isOffline Whether the device is offline, so the trips shown are the saved ones.
 */
data class TripOverviewMapUiState(
    val markers: List<TripMarkerUiState> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val photos: Map<String, DestinationPhoto> = emptyMap(),
    val countryCount: Int? = null,
    val selectedTripId: String? = null,
    val groupTripIds: List<String> = emptyList(),
    val isOffline: Boolean = false,
)
