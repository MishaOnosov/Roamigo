// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.placepicker

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceProximity
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PopularPlaceRepository

/**
 * Full-screen search and manual map picker. Supply RoamigoApplication.placeRepository through the
 * owning Route; keep the caller's draft in its own ViewModel and update only its location in
 * [onPlacePicked]. Cancel leaves that draft untouched. No navigation controller or persistence is
 * required.
 *
 * [placePhotos] adds a photo to the results that have one, once they are shown; it needs
 * [proximity] to know where to look.
 *
 * A composition-scoped owner isolates each opening and clears its ViewModels on removal. AndroidX
 * retains the owner across configuration changes and restores its saved state.
 */
@Composable
fun PlacePickerRoute(
    placeRepository: PlaceRepository,
    onPlacePicked: (TripLocation) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialLocation: TripLocation? = null,
    proximity: PlaceProximity? = null,
    countryCodes: Set<String> = emptySet(),
    initialQuery: String = "",
    placePhotos: PlacePhotoRepository? = null,
    popularPlaces: PopularPlaceRepository? = null,
    city: String? = null,
    countryCode: String? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
  PlacePickerFlow(
      placeRepository = placeRepository,
      onPlacePicked = onPlacePicked,
      onCancel = onCancel,
      modifier = modifier,
      initialLocation = initialLocation,
      proximity = proximity,
      countryCodes = countryCodes,
      initialQuery = initialQuery,
      placePhotos = placePhotos,
      popularPlaces = popularPlaces,
      city = city,
      countryCode = countryCode,
      viewModelFactory = viewModelFactory,
  ) { state, onPointSelected, onLoadingFailed, onLoaded, mapModifier ->
    PlacePickerMap(state, onPointSelected, onLoadingFailed, onLoaded, mapModifier)
  }
}
