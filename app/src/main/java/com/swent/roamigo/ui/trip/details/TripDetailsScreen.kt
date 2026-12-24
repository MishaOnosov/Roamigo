// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.R
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.map.TripMarkerUiState
import com.swent.roamigo.ui.map.UriNavigator
import com.swent.roamigo.ui.map.openDirectionsOrTellUser
import com.swent.roamigo.ui.map.rememberUriNavigator
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.creation.components.TripButton
import com.swent.roamigo.ui.trip.itinerary.TripLoadError
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent
import java.time.Clock
import java.time.format.DateTimeFormatter

@Composable
internal fun TripDetailsRoute(
    tripId: String,
    activityObservation: TripActivityObservation,
    voteRepository: VoteRepository,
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
    clock: Clock,
    modifier: Modifier = Modifier,
) {
  val viewModel: TripDetailsViewModel =
      viewModel(
          key = "trip_details_$tripId",
          factory =
              TripDetailsViewModel.factory(tripId, activityObservation, voteRepository, clock),
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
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
  )
}

/** The trip at a glance: a card for each part of it, and the way to its map. */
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
) {
  val unavailable =
      if (state.loadFailed) stringResource(R.string.trip_overview_unavailable) else null
  BoxWithConstraints(modifier.fillMaxSize()) {
    // The map button sits at the bottom, and scrolls with the cards when they do not all fit.
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .heightIn(min = maxHeight)
            .padding(horizontal = Spacing.screenPadding)
            .padding(top = Spacing.medium, bottom = Spacing.large),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
          Modifier.padding(bottom = Spacing.large),
          verticalArrangement = Arrangement.spacedBy(Spacing.large),
      ) {
        // The cards stay when the trip cannot be read: photos and the map still work offline.
        if (tripError != null) {
          VoteErrorContent(
              when (tripError) {
                TripLoadError.NOT_FOUND -> R.string.itinerary_trip_not_found
                TripLoadError.UNAVAILABLE_OFFLINE -> R.string.trip_unavailable_offline
                TripLoadError.FAILED -> R.string.trip_map_trip_load_error
              },
              onRetryTrip,
          )
        }
        val travelers = memberCount?.let {
          pluralStringResource(R.plurals.trip_overview_travelers, it, it)
        }
        state.nextStop?.let { NextStopCard(it, uriNavigator) }
        if (state.nothingAhead && tripError == null) NothingAheadCard(onPlacesClick)
        SummaryCard(
            icon = Icons.Outlined.Group,
            title = R.string.trip_overview_members,
            detail =
                if (isSharing && travelers != null) {
                  stringResource(R.string.trip_overview_you_share, travelers)
                } else travelers,
            tag = C.Tag.trip_overview_members,
            onClick = onMembersClick,
        ) {
          if (onInviteClick != null) {
            TextButton(
                onClick = onInviteClick,
                modifier = Modifier.testTag(C.Tag.trip_overview_invite),
                contentPadding = PaddingValues(0.dp),
            ) {
              Pill(stringResource(R.string.trip_overview_invite))
            }
          }
        }
        SummaryCard(
            icon = Icons.Outlined.LocationOn,
            title = R.string.trip_overview_places,
            detail =
                state.suggestedPlaces?.let { suggested ->
                  state.placesAwaitingVotes?.let {
                    stringResource(R.string.trip_overview_places_detail, suggested, it)
                  }
                } ?: unavailable,
            tag = C.Tag.trip_overview_places,
            onClick = onPlacesClick,
        ) {
          Count(state.suggestedPlaces)
        }
        SummaryCard(
            icon = Icons.Outlined.Check,
            title = R.string.trip_overview_votes,
            detail =
                state.openVotes?.let {
                  stringResource(
                      if (state.voteClosesToday) R.string.trip_overview_votes_closing
                      else R.string.trip_overview_votes_open,
                      it,
                  )
                } ?: unavailable,
            tag = C.Tag.trip_overview_votes,
            onClick = onVotesClick,
        ) {
          // An open vote asks to be acted on, not only counted.
          state.openVotes?.let { if (it > 0) VotePill(it) else Count(it) }
        }
        SummaryCard(
            icon = Icons.Outlined.PhotoCamera,
            title = R.string.trip_overview_photos,
            detail = stringResource(R.string.trip_overview_photos_detail),
            tag = C.Tag.trip_overview_photos,
            onClick = onPhotosClick,
        )
      }
      TripActionButton(
          onClick = onMapClick,
          modifier = Modifier.testTag(C.Tag.trip_overview_map),
          outlined = true,
      ) {
        Text(stringResource(R.string.trip_overview_open_map))
      }
    }
  }
}

/** The next stop of the trip, with the way to get there in a maps app. */
@Composable
private fun NextStopCard(stop: NextStop, uriNavigator: UriNavigator) {
  val context = LocalContext.current
  val locale = LocalConfiguration.current.locales[0]
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(C.Tag.trip_overview_next_stop),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shape = MaterialTheme.shapes.medium,
    ) {
      Column(Modifier.padding(20.dp)) {
        Text(
            stringResource(
                R.string.trip_overview_next_stop,
                DateTimeFormatter.ofPattern("EEE d MMM", locale).format(stop.start),
            ),
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            DateTimeFormatter.ofPattern("HH:mm", locale).format(stop.start),
            style = MaterialTheme.typography.displayMedium,
        )
        Text(stop.name, style = MaterialTheme.typography.headlineSmall)
        if (stop.placeName != stop.name) {
          Text(stop.placeName, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
    TripButton(
        text = stringResource(R.string.trip_map_activity_directions),
        onClick = {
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
        },
        container = MaterialTheme.colorScheme.secondary,
        content = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.testTag(C.Tag.trip_overview_directions),
    )
  }
}

/** Says that the plan has nothing left, and leads to it. */
@Composable
private fun NothingAheadCard(onPlacesClick: () -> Unit) {
  Surface(
      onClick = onPlacesClick,
      modifier = Modifier.fillMaxWidth().testTag(C.Tag.trip_overview_nothing_ahead),
      color = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      shape = MaterialTheme.shapes.medium,
  ) {
    Column(Modifier.padding(20.dp)) {
      Text(
          stringResource(R.string.trip_overview_nothing_ahead),
          style = MaterialTheme.typography.headlineSmall,
      )
      Text(
          stringResource(R.string.trip_overview_nothing_ahead_detail),
          style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
private fun Count(count: Int?) {
  if (count != null) Pill(count.toString())
}

@Composable
private fun VotePill(open: Int) {
  Surface(
      color = MaterialTheme.colorScheme.secondary,
      contentColor = MaterialTheme.colorScheme.onSecondary,
      shape = CircleShape,
  ) {
    Text(
        stringResource(R.string.trip_overview_vote_action, open),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
private fun Pill(text: String) {
  Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      shape = RoundedCornerShape(6.dp),
  ) {
    Text(
        text,
        modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
        style = MaterialTheme.typography.labelSmall,
    )
  }
}

@Composable
private fun SummaryCard(
    icon: ImageVector,
    @StringRes title: Int,
    detail: String?,
    tag: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
  Surface(
      onClick = onClick,
      modifier = Modifier.fillMaxWidth().testTag(tag),
      color = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurface,
      shape = MaterialTheme.shapes.medium,
  ) {
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
      }
      Column(Modifier.weight(1f)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        if (detail != null) {
          Text(
              detail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      trailing()
    }
  }
}
