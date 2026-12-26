// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.trip.inviting.InvitationPreview
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.invite_retry
import com.swent.roamigo.shared.resources.join_already_member
import com.swent.roamigo.shared.resources.join_back
import com.swent.roamigo.shared.resources.join_back_to_trips
import com.swent.roamigo.shared.resources.join_button
import com.swent.roamigo.shared.resources.join_check_failed
import com.swent.roamigo.shared.resources.join_decline
import com.swent.roamigo.shared.resources.join_failed
import com.swent.roamigo.shared.resources.join_full
import com.swent.roamigo.shared.resources.join_invalid
import com.swent.roamigo.shared.resources.join_invalid_description
import com.swent.roamigo.shared.resources.join_invited
import com.swent.roamigo.shared.resources.join_invited_by
import com.swent.roamigo.shared.resources.join_joining
import com.swent.roamigo.shared.resources.join_loading
import com.swent.roamigo.shared.resources.join_not_allowed
import com.swent.roamigo.shared.resources.join_open_trip
import com.swent.roamigo.shared.resources.join_summary_private
import com.swent.roamigo.shared.resources.join_summary_private_detail
import com.swent.roamigo.shared.resources.join_summary_shared
import com.swent.roamigo.shared.resources.join_summary_shared_detail
import com.swent.roamigo.ui.components.IconTile
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Checks the invitation [token] and joins the trip when the user accepts. */
@Composable
fun JoinTripRoute(
    token: String,
    service: TripInvitationService,
    onJoined: (tripId: String) -> Unit,
    onClose: () -> Unit,
) {
  val viewModel: JoinTripViewModel =
      viewModel(
          key = "join_$token",
          factory = JoinTripViewModel.factory(token, service),
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  (state as? JoinTripUiState.Joined)?.let { joined ->
    LaunchedEffect(joined.tripId) { onJoined(joined.tripId) }
  }
  JoinTripScreen(state, onJoin = viewModel::join, onRetry = viewModel::load, onClose = onClose)
}

/** Says which trip the user is invited to, or why the invitation cannot be used. */
@Composable
fun JoinTripScreen(
    state: JoinTripUiState,
    onJoin: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Box(
      modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .testTag(C.Tag.join_screen)
  ) {
    val preview =
        when (state) {
          is JoinTripUiState.Ready -> state.preview
          is JoinTripUiState.Joining -> state.preview
          is JoinTripUiState.Full -> state.preview
          else -> null
        }
    if (preview != null) {
      InvitationBody(state, preview, onJoin, onClose)
    } else {
      PlainBody(state, onRetry, onClose)
    }
    IconButton(
        onClick = onClose,
        modifier = Modifier.align(Alignment.TopStart).testTag(C.Tag.join_back),
    ) {
      Icon(
          TripIcons.AutoMirroredFilledArrowBack,
          contentDescription = stringResource(Res.string.join_back),
          tint =
              if (preview != null) MaterialTheme.colorScheme.onPrimary
              else LocalContentColor.current,
      )
    }
  }
}

/** The loading, failure and unusable-invitation states, centred on a plain background. */
@Composable
private fun BoxScope.PlainBody(state: JoinTripUiState, onRetry: () -> Unit, onClose: () -> Unit) {
  Column(
      Modifier.align(Alignment.Center)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.extraLarge),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
  ) {
    when (state) {
      JoinTripUiState.Loading -> {
        CircularProgressIndicator(Modifier.testTag(C.Tag.join_loading))
        Message(Res.string.join_loading)
      }
      // The route leaves this screen as soon as the trip is joined.
      is JoinTripUiState.Joined -> CircularProgressIndicator(Modifier.testTag(C.Tag.join_loading))
      JoinTripUiState.Invalid -> {
        Message(Res.string.join_invalid, title = true)
        Message(Res.string.join_invalid_description)
        TripActionButton(onClick = onClose) { Text(stringResource(Res.string.join_back_to_trips)) }
      }
      JoinTripUiState.NotAllowed -> Message(Res.string.join_not_allowed, title = true)
      JoinTripUiState.Failed -> {
        Message(Res.string.join_check_failed)
        TripActionButton(onClick = onRetry, modifier = Modifier.testTag(C.Tag.join_retry)) {
          Text(stringResource(Res.string.invite_retry))
        }
      }
      else -> Unit
    }
  }
}

/** The invitation: a hero with the inviter and trip, what joining means, and the two actions. */
@Composable
private fun InvitationBody(
    state: JoinTripUiState,
    preview: InvitationPreview,
    onJoin: () -> Unit,
    onClose: () -> Unit,
) {
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = Spacing.extraLarge)
            .padding(top = 64.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      Box(
          Modifier.size(52.dp)
              .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f), CircleShape),
          contentAlignment = Alignment.Center,
      ) {
        Icon(
            TripIcons.FilledCheck,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
      }
      Text(
          text =
              preview.inviterName?.let { stringResource(Res.string.join_invited_by, it) }
                  ?: stringResource(Res.string.join_invited),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimary,
      )
      Text(
          text = preview.tripName,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onPrimary,
      )
    }
    Column(
        Modifier.fillMaxWidth().padding(Spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      SummaryRow(
          TripIcons.FilledCheck,
          Res.string.join_summary_shared,
          Res.string.join_summary_shared_detail,
      )
      SummaryRow(
          InvitingIcons.FilledLock,
          Res.string.join_summary_private,
          Res.string.join_summary_private_detail,
      )
      if (preview.alreadyMember) Message(Res.string.join_already_member)
      when {
        state is JoinTripUiState.Full -> Message(Res.string.join_full)
        state is JoinTripUiState.Ready && state.joinFailed -> Message(Res.string.join_failed)
      }
      if (state !is JoinTripUiState.Full) {
        val joining = state is JoinTripUiState.Joining
        JoinButton(
            when {
              joining -> Res.string.join_joining
              preview.alreadyMember -> Res.string.join_open_trip
              else -> Res.string.join_button
            },
            loading = joining,
            onClick = if (joining) ({}) else onJoin,
        )
        if (!preview.alreadyMember) {
          TripActionButton(onClick = onClose, outlined = true, loading = joining) {
            Text(stringResource(Res.string.join_decline))
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(icon: ImageVector, title: StringResource, detail: StringResource) {
  Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
        Modifier.padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      IconTile(icon)
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            stringResource(detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun Message(messageRes: StringResource, title: Boolean = false) {
  Text(
      text = stringResource(messageRes),
      modifier = Modifier.testTag(C.Tag.join_message),
      style =
          if (title) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
      color =
          if (title) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
  )
}

@Composable
private fun JoinButton(labelRes: StringResource, loading: Boolean, onClick: () -> Unit) {
  TripActionButton(
      onClick = onClick,
      modifier = Modifier.testTag(C.Tag.join_button),
      loading = loading,
  ) {
    Text(stringResource(labelRes))
  }
}
