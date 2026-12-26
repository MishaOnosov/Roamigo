// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.details

import org.jetbrains.compose.resources.StringResource
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.ui.trip.PhotoTextColor
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.itinerary_trip_not_found
import com.swent.roamigo.shared.resources.trip_map_activity_directions
import com.swent.roamigo.shared.resources.trip_map_trip_load_error
import com.swent.roamigo.shared.resources.trip_overview_add_place
import com.swent.roamigo.shared.resources.trip_overview_invite
import com.swent.roamigo.shared.resources.trip_overview_members
import com.swent.roamigo.shared.resources.trip_overview_next_stop
import com.swent.roamigo.shared.resources.trip_overview_nothing_ahead
import com.swent.roamigo.shared.resources.trip_overview_nothing_ahead_detail
import com.swent.roamigo.shared.resources.trip_overview_open_map
import com.swent.roamigo.shared.resources.trip_overview_photos
import com.swent.roamigo.shared.resources.trip_overview_photos_detail
import com.swent.roamigo.shared.resources.trip_overview_places
import com.swent.roamigo.shared.resources.trip_overview_places_detail
import com.swent.roamigo.shared.resources.trip_overview_travelers
import com.swent.roamigo.shared.resources.trip_overview_unavailable
import com.swent.roamigo.shared.resources.trip_overview_vote_action
import com.swent.roamigo.shared.resources.trip_overview_votes
import com.swent.roamigo.shared.resources.trip_overview_votes_closing
import com.swent.roamigo.shared.resources.trip_overview_votes_open
import com.swent.roamigo.shared.resources.trip_overview_you_share
import com.swent.roamigo.shared.resources.trip_unavailable_offline
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.LocalTripOnPhoto
import com.swent.roamigo.ui.trip.TripActivityObservation
import com.swent.roamigo.ui.trip.creation.components.TripButton
import com.swent.roamigo.ui.trip.itinerary.TripLoadError
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent

@Composable
fun TripDetailsRoute(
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
    clock: ZonedClock,
    modifier: Modifier = Modifier,
    canPlan: Boolean = true,
    onOpenDirections: (NextStop) -> Unit,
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
      canPlan = canPlan,
      onOpenDirections = onOpenDirections,
  )
}

/** The trip at a glance: a card for each part of it, and the way to its map. */
@Composable
fun TripDetailsScreen(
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
    onOpenDirections: (NextStop) -> Unit,
    canPlan: Boolean = true,
) {
  val unavailable =
      if (state.loadFailed) stringResource(Res.string.trip_overview_unavailable) else null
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
          Surface(shape = MaterialTheme.shapes.medium) {
            VoteErrorContent(
                stringResource(
                    when (tripError) {
                      TripLoadError.NOT_FOUND -> Res.string.itinerary_trip_not_found
                      TripLoadError.UNAVAILABLE_OFFLINE -> Res.string.trip_unavailable_offline
                      TripLoadError.FAILED -> Res.string.trip_map_trip_load_error
                    }
                ),
                onRetryTrip,
            )
          }
        }
        val travelers = memberCount?.let {
          pluralStringResource(Res.plurals.trip_overview_travelers, it, it)
        }
        state.nextStop?.let { NextStopCard(it, onOpenDirections) }
        // A trip that is over or read-only has nothing left to plan.
        if (canPlan && state.nothingAhead && tripError == null) NothingAheadCard(onPlacesClick)
        TileRow {
          SummaryCard(
              icon = TripIcons.OutlinedGroup,
              title = Res.string.trip_overview_members,
              detail =
                  if (isSharing && travelers != null) {
                    stringResource(Res.string.trip_overview_you_share, travelers)
                  } else travelers,
              tag = C.Tag.trip_overview_members,
              onClick = onMembersClick,
              modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            if (onInviteClick != null) {
              TextButton(
                  onClick = onInviteClick,
                  modifier = Modifier.testTag(C.Tag.trip_overview_invite),
                  contentPadding = PaddingValues(0.dp),
              ) {
                Pill(stringResource(Res.string.trip_overview_invite))
              }
            }
          }
          SummaryCard(
              icon = TripIcons.OutlinedCheck,
              title = Res.string.trip_overview_votes,
              detail =
                  state.openVotes?.let {
                    stringResource(
                        if (state.voteClosesToday) Res.string.trip_overview_votes_closing
                        else Res.string.trip_overview_votes_open,
                        it,
                    )
                  } ?: unavailable,
              tag = C.Tag.trip_overview_votes,
              onClick = onVotesClick,
              modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            // An open vote asks to be acted on, not only counted.
            state.openVotes?.let { if (it > 0) VotePill(it) }
          }
        }
        TileRow {
          SummaryCard(
              icon = TripIcons.OutlinedLocationOn,
              title = Res.string.trip_overview_places,
              detail =
                  state.suggestedPlaces?.let { suggested ->
                    state.placesAwaitingVotes?.let {
                      stringResource(Res.string.trip_overview_places_detail, suggested, it)
                    }
                  } ?: unavailable,
              tag = C.Tag.trip_overview_places,
              onClick = onPlacesClick,
              modifier = Modifier.weight(1f).fillMaxHeight(),
          )
          SummaryCard(
              icon = TripIcons.OutlinedPhotoCamera,
              title = Res.string.trip_overview_photos,
              detail = stringResource(Res.string.trip_overview_photos_detail),
              tag = C.Tag.trip_overview_photos,
              onClick = onPhotosClick,
              modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      }
      if (LocalTripOnPhoto.current) {
        TripButton(
            text = stringResource(Res.string.trip_overview_open_map),
            onClick = onMapClick,
            container = GlassColor,
            content = PhotoTextColor,
            modifier = Modifier.testTag(C.Tag.trip_overview_map),
        )
      } else {
        TripActionButton(
            onClick = onMapClick,
            modifier = Modifier.testTag(C.Tag.trip_overview_map),
            outlined = true,
        ) {
          Text(stringResource(Res.string.trip_overview_open_map))
        }
      }
    }
  }
}

/** The next stop of the trip, with the way to get there in a maps app. */
@Composable
private fun NextStopCard(stop: NextStop, onOpenDirections: (NextStop) -> Unit) {
  val locale = currentDateLocale()
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(C.Tag.trip_overview_next_stop),
        color = cardColor(MaterialTheme.colorScheme.inverseSurface),
        contentColor = cardContentColor(MaterialTheme.colorScheme.inverseOnSurface),
        shape = MaterialTheme.shapes.medium,
    ) {
      Column(Modifier.padding(20.dp)) {
        Text(
            stringResource(
                Res.string.trip_overview_next_stop,
                DateFormatter.ofPattern("EEE d MMM", locale).format(stop.start),
            ),
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            DateFormatter.ofPattern("HH:mm", locale).format(stop.start),
            style = MaterialTheme.typography.displayMedium,
        )
        Text(stop.name, style = MaterialTheme.typography.headlineSmall)
        if (stop.placeName != stop.name) {
          Text(stop.placeName, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
    TripButton(
        text = stringResource(Res.string.trip_map_activity_directions),
        onClick = { onOpenDirections(stop) },
        container = MaterialTheme.colorScheme.secondary,
        content = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.testTag(C.Tag.trip_overview_directions),
    )
  }
}

/** Says that the plan has nothing left, and leads to it. */
@Composable
private fun NothingAheadCard(onPlacesClick: () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    Surface(
        onClick = onPlacesClick,
        modifier = Modifier.fillMaxWidth().testTag(C.Tag.trip_overview_nothing_ahead),
        color = cardColor(MaterialTheme.colorScheme.secondaryContainer),
        contentColor = cardContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
        shape = MaterialTheme.shapes.large,
    ) {
      Column(Modifier.padding(20.dp)) {
        Text(
            stringResource(Res.string.trip_overview_nothing_ahead),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            stringResource(Res.string.trip_overview_nothing_ahead_detail),
            style = MaterialTheme.typography.bodyMedium,
        )
      }
    }
    TripButton(
        text = stringResource(Res.string.trip_overview_add_place),
        onClick = onPlacesClick,
        container = MaterialTheme.colorScheme.secondary,
        content = MaterialTheme.colorScheme.onSecondary,
    )
  }
}

@Composable
private fun VotePill(open: Int) {
  Surface(
      color = MaterialTheme.colorScheme.secondary,
      contentColor = MaterialTheme.colorScheme.onSecondary,
      shape = CircleShape,
  ) {
    Text(
        stringResource(Res.string.trip_overview_vote_action, open),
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

/** Two tiles of equal height side by side. */
@Composable
private fun TileRow(content: @Composable RowScope.() -> Unit) {
  Row(
      Modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
      content = content,
  )
}

/** The fill of a card: dark glass over the trip's photo, [plain] elsewhere. */
@Composable
private fun cardColor(plain: Color) = if (LocalTripOnPhoto.current) GlassColor else plain

@Composable
private fun cardContentColor(plain: Color) = if (LocalTripOnPhoto.current) PhotoTextColor else plain

/** Dark enough for white text to stay readable over a white photo. */
private val GlassColor = Color(0x99101C24)

@Composable
private fun SummaryCard(
    icon: ImageVector,
    title: StringResource,
    detail: String?,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
  Surface(
      onClick = onClick,
      modifier = modifier.testTag(tag),
      color = cardColor(MaterialTheme.colorScheme.surfaceVariant),
      contentColor = cardContentColor(MaterialTheme.colorScheme.onSurface),
      shape = MaterialTheme.shapes.medium,
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
      Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
      if (detail != null) {
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = cardContentColor(MaterialTheme.colorScheme.onSurfaceVariant),
        )
      }
      trailing()
    }
  }
}
