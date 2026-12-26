// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.create_trip_retry
import com.swent.roamigo.shared.resources.trip_ready_invite_failed
import com.swent.roamigo.shared.resources.trip_ready_invite_failed_detail
import com.swent.roamigo.shared.resources.trip_ready_invite_failed_retry_only
import com.swent.roamigo.shared.resources.trip_ready_invite_other_way
import com.swent.roamigo.shared.resources.trip_ready_invited
import com.swent.roamigo.shared.resources.trip_ready_invited_detail
import com.swent.roamigo.shared.resources.trip_ready_inviting
import com.swent.roamigo.shared.resources.trip_ready_inviting_detail
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.ui.trip.creation.Tripmate
import com.swent.roamigo.ui.trip.creation.TripmateInvitationsUiState

/** Test tags of [TripmateInvitationsCard]. */
object TripmateInvitationsTestTags {
  const val SENDING = "trip_ready_inviting"
  const val FAILED = "trip_ready_invite_failed"
  const val RETRY = "trip_ready_invite_retry"
  const val OTHER_WAY = "trip_ready_invite_other_way"
}

/**
 * What became of the invitations chosen before the trip existed: who is being invited, who was, and
 * who was not. [onInviteClick] opens the invitation sheet; it is not offered while null.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripmateInvitationsCard(
    state: TripmateInvitationsUiState,
    onRetry: () -> Unit,
    onInviteClick: (() -> Unit)?,
) {
  val colors = MaterialTheme.colorScheme
  if (state.waiting.isNotEmpty() && state.isSending) {
    Row(
        Modifier.fillMaxWidth()
            .background(colors.surfaceVariant, MaterialTheme.shapes.medium)
            .padding(14.dp)
            .testTag(TripmateInvitationsTestTags.SENDING)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(Res.string.trip_ready_inviting, state.waiting.names()),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface,
        )
        Text(
            stringResource(Res.string.trip_ready_inviting_detail),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
      }
    }
  } else if (state.waiting.isNotEmpty()) {
    Column(
        Modifier.fillMaxWidth()
            .background(colors.errorContainer, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(
          Modifier.testTag(TripmateInvitationsTestTags.FAILED).semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
          },
          verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
            stringResource(Res.string.trip_ready_invite_failed, state.waiting.names()),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onErrorContainer,
        )
        Text(
            stringResource(
                if (onInviteClick != null) Res.string.trip_ready_invite_failed_detail
                else Res.string.trip_ready_invite_failed_retry_only
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onErrorContainer,
        )
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onRetry,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.testTag(TripmateInvitationsTestTags.RETRY),
        ) {
          Text(stringResource(Res.string.create_trip_retry))
        }
        if (onInviteClick != null) {
          TextButton(
              onClick = onInviteClick,
              colors = ButtonDefaults.textButtonColors(contentColor = colors.onErrorContainer),
              modifier = Modifier.testTag(TripmateInvitationsTestTags.OTHER_WAY),
          ) {
            Text(stringResource(Res.string.trip_ready_invite_other_way))
          }
        }
      }
    }
  }
  if (state.invited.isNotEmpty()) {
    TripReadyCard(
        title = stringResource(Res.string.trip_ready_invited, state.invited.names()),
        detail = stringResource(Res.string.trip_ready_invited_detail),
        tag = "invited",
        icon = TripIcons.OutlinedGroup,
        onClick = null,
    )
  }
}

/** "Sam and Mia", joined for the English sentences of the app. */
private fun List<Tripmate>.names(): String {
  val names = map { it.name }
  return when (names.size) {
    0 -> ""
    1 -> names.single()
    2 -> "${names[0]} and ${names[1]}"
    else -> names.dropLast(1).joinToString(", ") + ", and ${names.last()}"
  }
}
