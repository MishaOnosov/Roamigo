// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.ui.placepicker.PlacePickerRoute

/**
 * [ActivityFormHost] with the Android place picker. The place is chosen with the full screen place
 * picker, which leaves the rest of the form untouched.
 *
 * In Edit mode, "Delete activity" asks for confirmation, then leaves the form through [onDelete],
 * which removes the activity with a short Undo. Without [onDelete], it gives the unfinished-action
 * feedback.
 *
 * @param tripRepository where the form reads the trip's destinations, which the place search looks
 *   around. The picker reads its area once, so it is not opened until they are known.
 * @param trip the trip shown in the header, whose dates decide the outside-trip warning.
 * @param onClose called when the user leaves, after confirming if they changed something.
 * @param onActivitySaved called once with the ID of the created or changed activity, when the
 *   screen is resumed.
 * @param onDelete called once the user confirmed deleting the edited activity, or `null` when the
 *   form cannot delete.
 * @param placePhotos adds photos to the place search results; `null` shows none.
 * @param popularPlaces suggests the best-known places of the trip's city before anything is typed;
 *   `null` suggests none.
 * @param viewModelFactory replaces the default factory, for tests.
 */
@Composable
fun ActivityFormRoute(
    activityRepository: ActivityRepository,
    tripRepository: TripRepository,
    placeRepository: PlaceRepository,
    mode: ActivityFormMode,
    trip: ActivityFormTrip,
    onClose: () -> Unit,
    onActivitySaved: (String) -> Unit,
    modifier: Modifier = Modifier,
    placePhotos: PlacePhotoRepository? = null,
    popularPlaces: PopularPlaceRepository? = null,
    onDelete: (() -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
    connectivityRepository: ConnectivityRepository? = null,
) {
  ActivityFormHost(
      activityRepository = activityRepository,
      tripRepository = tripRepository,
      mode = mode,
      trip = trip,
      onClose = onClose,
      onActivitySaved = onActivitySaved,
      placePicker = { request, onPlacePicked, onCancel ->
        PlacePickerRoute(
            placeRepository = placeRepository,
            onPlacePicked = onPlacePicked,
            onCancel = onCancel,
            modifier = modifier,
            initialLocation = request.initialLocation,
            proximity = request.searchArea?.proximity,
            countryCodes = request.searchArea?.countryCodes.orEmpty(),
            initialQuery = request.initialQuery,
            placePhotos = placePhotos,
            popularPlaces = popularPlaces,
            city = request.searchArea?.city,
            countryCode = request.searchArea?.cityCountryCode,
        )
      },
      modifier = modifier,
      onDelete = onDelete,
      viewModelFactory = viewModelFactory,
      connectivityRepository = connectivityRepository,
  )
}
