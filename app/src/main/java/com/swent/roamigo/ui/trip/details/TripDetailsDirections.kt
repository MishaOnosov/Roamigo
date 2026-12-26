// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.swent.roamigo.ui.map.TripMarkerUiState
import com.swent.roamigo.ui.map.UriNavigator
import com.swent.roamigo.ui.map.openDirectionsOrTellUser
import com.swent.roamigo.ui.map.rememberUriNavigator
import com.swent.roamigo.ui.trip.itinerary.TripLoadError

/** Opens the way to a stop in a maps app, and tells the user when no app can. */
@Composable
internal fun rememberStopDirections(
    uriNavigator: UriNavigator = rememberUriNavigator()
): (NextStop) -> Unit {
  val context = LocalContext.current
  return remember(context, uriNavigator) {
    { stop: NextStop ->
      openDirectionsOrTellUser(
          context,
          uriNavigator,
          TripMarkerUiState(
              id = stop.id,
              tripId = stop.tripId,
              title = stop.name,
              locationName = stop.placeName,
              latitude = stop.latitude,
              longitude = stop.longitude,
          ),
      )
    }
  }
}

/** [TripDetailsScreen] whose directions open through [uriNavigator]. */
@Composable
internal fun TripDetailsScreen(
    state: TripDetailsUiState,
    memberCount: Int?,
    tripError: TripLoadError?,
    onRetryTrip: () -> Unit,
    isSharing: Boolean,
    onMembersClick: () -> Unit,
    onInviteClick: (() -> Unit)?,
    onPlacesClick: () -> Unit,
    onVotesClick: () -> Unit,
    onPhotosClick: () -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
    uriNavigator: UriNavigator = rememberUriNavigator(),
    canPlan: Boolean = true,
) {
  TripDetailsScreen(
      state = state,
      memberCount = memberCount,
      tripError = tripError,
      onRetryTrip = onRetryTrip,
      isSharing = isSharing,
      onMembersClick = onMembersClick,
      onInviteClick = onInviteClick,
      onPlacesClick = onPlacesClick,
      onVotesClick = onVotesClick,
      onPhotosClick = onPhotosClick,
      onMapClick = onMapClick,
      modifier = modifier,
      canPlan = canPlan,
      onOpenDirections = rememberStopDirections(uriNavigator),
  )
}
