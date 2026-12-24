// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.inviting

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.R
import com.swent.roamigo.model.trip.inviting.InvitationPreview
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.IconTile
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing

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
          Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.join_back),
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
        Message(R.string.join_loading)
      }
      // The route leaves this screen as soon as the trip is joined.
      is JoinTripUiState.Joined -> CircularProgressIndicator(Modifier.testTag(C.Tag.join_loading))
      JoinTripUiState.Invalid -> {
        Message(R.string.join_invalid, title = true)
        Message(R.string.join_invalid_description)
        TripActionButton(onClick = onClose) { Text(stringResource(R.string.join_back_to_trips)) }
      }
      JoinTripUiState.NotAllowed -> Message(R.string.join_not_allowed, title = true)
      JoinTripUiState.Failed -> {
        Message(R.string.join_check_failed)
        TripActionButton(onClick = onRetry, modifier = Modifier.testTag(C.Tag.join_retry)) {
          Text(stringResource(R.string.invite_retry))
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
            Icons.Filled.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
      }
      Text(
          text =
              preview.inviterName?.let { stringResource(R.string.join_invited_by, it) }
                  ?: stringResource(R.string.join_invited),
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
          Icons.Filled.Check,
          R.string.join_summary_shared,
          R.string.join_summary_shared_detail,
      )
      SummaryRow(
          Icons.Filled.Lock,
          R.string.join_summary_private,
          R.string.join_summary_private_detail,
      )
      if (preview.alreadyMember) Message(R.string.join_already_member)
      when {
        state is JoinTripUiState.Full -> Message(R.string.join_full)
        state is JoinTripUiState.Ready && state.joinFailed -> Message(R.string.join_failed)
      }
      if (state !is JoinTripUiState.Full) {
        val joining = state is JoinTripUiState.Joining
        JoinButton(
            when {
              joining -> R.string.join_joining
              preview.alreadyMember -> R.string.join_open_trip
              else -> R.string.join_button
            },
            loading = joining,
            onClick = if (joining) ({}) else onJoin,
        )
        if (!preview.alreadyMember) {
          TripActionButton(onClick = onClose, outlined = true, loading = joining) {
            Text(stringResource(R.string.join_decline))
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(icon: ImageVector, @StringRes title: Int, @StringRes detail: Int) {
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
private fun Message(messageRes: Int, title: Boolean = false) {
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
private fun JoinButton(labelRes: Int, loading: Boolean, onClick: () -> Unit) {
  TripActionButton(
      onClick = onClick,
      modifier = Modifier.testTag(C.Tag.join_button),
      loading = loading,
  ) {
    Text(stringResource(labelRes))
  }
}
