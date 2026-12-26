// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip.suggestion

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.trip.activity.SuggestionVoteRepository
import com.swent.roamigo.ui.placepicker.PlacePickerRoute
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip

/** [SuggestionFormHost] with the Android place picker. */
@Composable
internal fun SuggestionFormRoute(
    repository: SuggestionVoteRepository,
    placeRepository: PlaceRepository,
    tripId: String,
    trip: ActivityFormTrip,
    onClose: () -> Unit,
    isCurrent: () -> Boolean,
    onSaved: () -> Unit,
    session: SuggestionFormSession,
    onAccountInvalidated: () -> Unit,
) {
  SuggestionFormHost(
      repository = repository,
      tripId = tripId,
      trip = trip,
      onClose = onClose,
      isCurrent = isCurrent,
      onSaved = onSaved,
      session = session,
      onAccountInvalidated = onAccountInvalidated,
      placePicker = { request, onPlacePicked, onCancel ->
        PlacePickerRoute(
            placeRepository = placeRepository,
            initialLocation = request.initialLocation,
            onPlacePicked = onPlacePicked,
            onCancel = onCancel,
        )
      },
  )
}
