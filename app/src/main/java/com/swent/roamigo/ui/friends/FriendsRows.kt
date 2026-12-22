// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.friends

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.theme.Spacing

private val friendRowMinimumHeight = 66.dp
private val relationshipBorderWidth = 1.dp
private val removeIconSize = 20.dp
private val removeProgressStrokeWidth = 2.dp

internal val compactIconSize = 18.dp

@Composable
internal fun IncomingRequestRow(
    request: IncomingFriendRequestUiModel,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
  Surface(
      modifier =
          Modifier.fillMaxWidth()
              .testTag(C.Tag.friends_incoming_request_prefix + request.requestId),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(relationshipBorderWidth, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(Modifier.padding(Spacing.cardPadding)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        InitialAvatar(
            request.displayName,
            request.userId,
            request.profilePictureUrl,
            compact = true,
        )
        Spacer(Modifier.width(Spacing.medium))
        Text(
            request.displayName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
        )
      }
      if (request.isProcessing) {
        Text(
            stringResource(R.string.friends_updating),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
      }
      val acceptDescription =
          stringResource(R.string.friends_accept_accessibility, request.displayName)
      val declineDescription =
          stringResource(R.string.friends_decline_accessibility, request.displayName)
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Button(
            onClick = onAccept,
            enabled = !request.isProcessing,
            modifier =
                Modifier.weight(1f)
                    .testTag(C.Tag.friends_accept_prefix + request.requestId)
                    .markNotImplemented(onAccept)
                    .semantics { contentDescription = acceptDescription },
            shape = MaterialTheme.shapes.small,
        ) {
          Text(stringResource(R.string.friends_accept))
        }
        OutlinedButton(
            onClick = onDecline,
            enabled = !request.isProcessing,
            modifier =
                Modifier.weight(1f)
                    .testTag(C.Tag.friends_decline_prefix + request.requestId)
                    .markNotImplemented(onDecline)
                    .semantics { contentDescription = declineDescription },
            shape = MaterialTheme.shapes.small,
        ) {
          Text(stringResource(R.string.friends_decline))
        }
      }
    }
  }
}

@Composable
internal fun FriendRow(
    friend: FriendUiModel,
    onViewMapClick: () -> Unit,
    onRemove: () -> Unit,
) {
  val viewMapDescription =
      stringResource(R.string.friends_view_map_accessibility, friend.displayName)
  val updatingDescription = stringResource(R.string.friends_updating)
  Surface(
      modifier = Modifier.fillMaxWidth().testTag(C.Tag.friends_friend_row),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(relationshipBorderWidth, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = friendRowMinimumHeight)
                .testTag(C.Tag.friends_view_map_prefix + friend.userId)
                .clickable(
                    enabled = !friend.isProcessing,
                    role = Role.Button,
                    onClickLabel = viewMapDescription,
                    onClick = onViewMapClick,
                )
                .markNotImplemented(onViewMapClick)
                .semantics { if (friend.isProcessing) stateDescription = updatingDescription }
                .padding(horizontal = Spacing.cardPadding, vertical = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      InitialAvatar(friend.displayName, friend.userId, friend.profilePictureUrl, compact = true)
      Spacer(Modifier.width(Spacing.medium))
      Column(Modifier.weight(1f)) {
        Text(friend.displayName, style = MaterialTheme.typography.titleSmall)
        friendMetadata(friend.countriesVisited, friend.tripsTogether)?.let { metadata ->
          Text(
              metadata,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        friend.sharedTrip?.let { trip ->
          Text(
              stringResource(
                  when (trip.timing) {
                    SharedTripTiming.NOW -> R.string.friends_shared_trip_now
                    SharedTripTiming.LAST -> R.string.friends_shared_trip_last
                    SharedTripTiming.NEXT -> R.string.friends_shared_trip_next
                  },
                  trip.name,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag(C.Tag.friends_shared_trip_prefix + friend.userId),
          )
        }
      }
      if (friend.friendshipId != null) {
        val removeDescription =
            stringResource(R.string.friends_remove_accessibility, friend.displayName)
        IconButton(
            onClick = onRemove,
            enabled = !friend.isProcessing,
            modifier =
                Modifier.testTag(C.Tag.friends_remove_prefix + friend.friendshipId)
                    .markNotImplemented(onRemove)
                    .semantics {
                      contentDescription = removeDescription
                      if (friend.isProcessing) stateDescription = updatingDescription
                    },
        ) {
          if (friend.isProcessing) {
            CircularProgressIndicator(
                Modifier.size(compactIconSize),
                strokeWidth = removeProgressStrokeWidth,
            )
          } else {
            Icon(
                Icons.Outlined.PersonRemove,
                contentDescription = null,
                modifier = Modifier.size(removeIconSize),
            )
          }
        }
      }
      Icon(
          painter = painterResource(R.drawable.ic_c2_chevron_right),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(compactIconSize),
      )
    }
  }
}

@Composable
internal fun OutgoingRequestRow(
    request: OutgoingFriendRequestUiModel,
    onCancel: (() -> Unit)?,
) {
  Surface(
      modifier = Modifier.fillMaxWidth().testTag(C.Tag.friends_pending_request_row),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(relationshipBorderWidth, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(Spacing.cardPadding)) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
      ) {
        InitialAvatar(
            displayName = request.displayName,
            userId = request.userId,
            profilePictureUrl = request.profilePictureUrl,
            compact = true,
        )

        Spacer(modifier = Modifier.width(Spacing.medium))

        Column(modifier = Modifier.weight(1f)) {
          Text(
              text = request.displayName,
              style = MaterialTheme.typography.titleSmall,
          )

          Text(
              text = outgoingRequestMetadata(request.countriesVisited),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
              text = stringResource(R.string.friends_pending),
              modifier =
                  Modifier.padding(
                      horizontal = Spacing.medium,
                      vertical = Spacing.small,
                  ),
              style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      if (request.requestId != null && onCancel != null) {
        val cancelDescription =
            stringResource(
                R.string.friends_cancel_request_accessibility,
                request.displayName,
            )
        val updatingDescription = stringResource(R.string.friends_updating)

        TextButton(
            onClick = onCancel,
            enabled = !request.isProcessing,
            modifier =
                Modifier.align(Alignment.End)
                    .testTag(C.Tag.friends_cancel_request_prefix + request.requestId)
                    .clearAndSetSemantics {
                      contentDescription =
                          if (request.isProcessing) updatingDescription else cancelDescription
                      role = Role.Button

                      if (request.isProcessing) {
                        disabled()
                      } else {
                        onClick {
                          onCancel()
                          true
                        }
                      }
                    },
        ) {
          Text(
              stringResource(
                  if (request.isProcessing) R.string.friends_updating
                  else R.string.friends_cancel_request
              )
          )
        }
      }
    }
  }
}

@Composable
private fun friendMetadata(
    countriesVisited: Int?,
    tripsTogether: Int?,
): String? {
  if (countriesVisited == null && tripsTogether == null) return null
  val countries = countriesVisited?.let {
    pluralStringResource(
        R.plurals.friends_country_count,
        countriesVisited,
        countriesVisited,
    )
  }

  val trips = tripsTogether?.let {
    pluralStringResource(
        R.plurals.friends_trip_together_count,
        tripsTogether,
        tripsTogether,
    )
  }

  if (countries == null) return trips
  if (trips == null) return countries

  return stringResource(
      R.string.friends_metadata,
      countries,
      trips,
  )
}

@Composable
private fun outgoingRequestMetadata(countriesVisited: Int?): String {
  if (countriesVisited == null) return stringResource(R.string.friends_request_sent)
  val countries =
      pluralStringResource(
          R.plurals.friends_country_count,
          countriesVisited,
          countriesVisited,
      )

  return stringResource(
      R.string.friends_request_metadata,
      countries,
      stringResource(R.string.friends_request_sent),
  )
}
