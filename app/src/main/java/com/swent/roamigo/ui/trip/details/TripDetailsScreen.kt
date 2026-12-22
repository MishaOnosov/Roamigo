// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.R
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.itinerary.TripLoadError
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent
import java.time.Clock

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
) {
  val unavailable =
      if (state.loadFailed) stringResource(R.string.trip_overview_unavailable) else null
  Column(
      modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.screenPadding),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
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
    SummaryCard(
        icon = R.drawable.ic_users,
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
        ) {
          Text(stringResource(R.string.trip_overview_invite))
        }
      }
    }
    SummaryCard(
        icon = R.drawable.ic_pin,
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
        icon = R.drawable.ic_bell,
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
      Count(state.openVotes)
    }
    SummaryCard(
        icon = R.drawable.ic_camera,
        title = R.string.trip_overview_photos,
        detail = stringResource(R.string.trip_overview_photos_detail),
        tag = C.Tag.trip_overview_photos,
        onClick = onPhotosClick,
    )
    OutlinedButton(
        onClick = onMapClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(C.Tag.trip_overview_map),
        shape = RoundedCornerShape(14.dp),
    ) {
      Text(stringResource(R.string.trip_overview_open_map))
    }
  }
}

@Composable
private fun Count(count: Int?) {
  if (count == null) return
  Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      shape = RoundedCornerShape(6.dp),
  ) {
    Text(
        count.toString(),
        modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
        style = MaterialTheme.typography.labelSmall,
    )
  }
}

@Composable
private fun SummaryCard(
    @DrawableRes icon: Int,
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
      shape = RoundedCornerShape(14.dp),
  ) {
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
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
