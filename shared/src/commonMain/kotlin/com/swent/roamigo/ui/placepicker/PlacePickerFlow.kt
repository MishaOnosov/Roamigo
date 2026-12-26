// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.placepicker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceProximity
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.ui.trip.TripBackHandler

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
fun PlacePickerFlow(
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
    map:
        @Composable
        (
            state: PlacePickerUiState,
            onPointSelected: (Double, Double) -> Unit,
            onLoadingFailed: () -> Unit,
            onLoaded: () -> Unit,
            modifier: Modifier,
        ) -> Unit,
) {
  val owner = rememberViewModelStoreOwner()
  val factory =
      remember(
          placeRepository,
          initialLocation,
          proximity,
          countryCodes,
          initialQuery,
          placePhotos,
          popularPlaces,
          city,
          countryCode,
      ) {
        PlacePickerViewModel.factory(
            placeRepository,
            initialLocation,
            proximity,
            countryCodes,
            initialQuery,
            placePhotos,
            PopularPlacesSource(popularPlaces, city, countryCode),
        )
      }
  val picker: PlacePickerViewModel =
      viewModel(viewModelStoreOwner = owner, factory = viewModelFactory ?: factory)
  val state by picker.uiState.collectAsStateWithLifecycle()
  val currentOnPlacePicked by rememberUpdatedState(onPlacePicked)
  LaunchedEffect(state.finished) { picker.consumeResult()?.let { currentOnPlacePicked(it) } }
  val preview = state.preview.takeUnless { state.finished }
  val cancel = {
    when {
      state.isMapMode -> picker.backToSearch()
      preview != null -> picker.closePreview()
      picker.cancel() -> onCancel()
    }
  }
  TripBackHandler(onBack = cancel)
  if (state.isMapMode) {
    PlacePickerMapScreen(
        state,
        picker::updateMapName,
        cancel,
        picker::confirm,
        picker::retryMap,
        modifier,
    ) { mapModifier ->
      map(
          state,
          picker::selectMapPoint,
          picker::mapLoadingFailed,
          picker::mapLoaded,
          mapModifier,
      )
    }
  } else if (preview != null && state.selectedLocation != null) {
    PlacePreviewScreen(state, preview, picker::confirm, cancel, picker::enterMap, modifier)
  } else
      PlacePickerScreen(
          state,
          picker::updateQuery,
          picker::selectCandidate,
          picker::retry,
          picker::confirm,
          cancel,
          modifier,
          onChooseOnMap = picker::enterMap,
          onSearchEverywhere = picker::searchEverywhere,
          onPopularPlaceClick = { picker.selectPopularPlace(it.place, it.photo, it.description) },
      )
}
