// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.inviting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.model.trip.inviting.DirectInvitationKey
import com.swent.roamigo.model.trip.inviting.IncomingTripInvitation
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.direct_invite_working
import com.swent.roamigo.shared.resources.incoming_invites_accept
import com.swent.roamigo.shared.resources.incoming_invites_accept_for
import com.swent.roamigo.shared.resources.incoming_invites_decline
import com.swent.roamigo.shared.resources.incoming_invites_decline_for
import com.swent.roamigo.shared.resources.incoming_invites_declined
import com.swent.roamigo.shared.resources.incoming_invites_description
import com.swent.roamigo.shared.resources.incoming_invites_dismiss_explanation
import com.swent.roamigo.shared.resources.incoming_invites_dismiss_response
import com.swent.roamigo.shared.resources.incoming_invites_empty
import com.swent.roamigo.shared.resources.incoming_invites_expires
import com.swent.roamigo.shared.resources.incoming_invites_retry_response
import com.swent.roamigo.shared.resources.incoming_invites_title
import com.swent.roamigo.shared.resources.incoming_invites_unconfirmed
import com.swent.roamigo.shared.resources.notifications_back
import com.swent.roamigo.shared.resources.notifications_trip_invited_by
import com.swent.roamigo.shared.resources.notifications_trip_inviter_unknown
import com.swent.roamigo.ui.social.currentScreenLocale
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripIcons
import kotlin.random.Random
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

private val invitationCardGap = 10.dp

/** Binds the screen to the account that originally opened the destination. */
@Composable
fun IncomingInvitationsRoute(
    service: TripInvitationService,
    authRepository: AuthRepository,
    currentUserId: String,
    onBack: () -> Unit,
    onSessionEnded: () -> Unit,
    onAccepted: (String) -> Unit,
    sharedModel: IncomingInvitationsViewModel? = null,
) {
  val originUserId =
      rememberInvitationAccount(
          authRepository = authRepository,
          currentUserId = currentUserId,
          onEnded = onSessionEnded,
      ) ?: return

  val accepted by rememberUpdatedState(onAccepted)
  // Survives configuration changes, but a newly opened destination gets a different identity.
  val responseOrigin = rememberSaveable { Random.nextLong().toString() }

  val model: IncomingInvitationsViewModel =
      sharedModel
          ?: viewModel(
              key = "incoming_invitations_$originUserId",
              factory =
                  IncomingInvitationsViewModel.factory(
                      originUserId,
                      service,
                      authRepository,
                  ),
          )

  val state by model.uiState.collectAsStateWithLifecycle()
  val snackbar = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val declinedMessage = stringResource(Res.string.incoming_invites_declined)

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refreshOnResume() }

  InvitationSessionEndEffect(
      state = model.uiState,
      onEnded = onSessionEnded,
  ) {
    it.loadState
  }

  LaunchedEffect(state.response) {
    val response = state.response ?: return@LaunchedEffect
    if (!model.isSessionActive()) return@LaunchedEffect
    if (state.responseOrigin != responseOrigin) {
      // The previous screen was left. Its result has already invalidated Trips; do not
      // navigate or show a snackbar as though the newly opened screen sent the response.
      model.acknowledgeResponse(response)
      return@LaunchedEffect
    }

    when (response) {
      is IncomingInvitationResponse.Accepted -> {
        model.acknowledgeResponse(response)
        accepted(response.tripId)
      }
      is IncomingInvitationResponse.Declined -> {
        model.acknowledgeResponse(response)
        scope.launch { snackbar.showSnackbar(declinedMessage) }
      }
    }
  }

  IncomingInvitationsScreen(
      state = state,
      onBack = onBack,
      onRefresh = model::refresh,
      onAccept = { model.accept(it, responseOrigin) },
      onDecline = { model.decline(it, responseOrigin) },
      onRetryResponse = { model.retryResponse(it, responseOrigin) },
      onDismissResponse = model::dismissUnconfirmedResponse,
      snackbar = snackbar,
  )
}

/** Renders invitation state without accessing repositories or changing membership directly. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomingInvitationsScreen(
    state: IncomingInvitationsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAccept: (DirectInvitationKey) -> Unit,
    onDecline: (DirectInvitationKey) -> Unit,
    onRetryResponse: (UnconfirmedInvitationResponse) -> Unit,
    onDismissResponse: (UnconfirmedInvitationResponse) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    zoneId: TimeZone = TimeZone.currentSystemDefault(),
) {
  val locale = currentScreenLocale()
  val formatter =
      remember(locale, zoneId) {
        DateFormatter.ofLocalizedDateTime(DateStyle.MEDIUM, DateStyle.SHORT, locale)
      }

  Scaffold(
      modifier = modifier.fillMaxSize().testTag(C.Tag.incoming_invites_screen),
      topBar = {
        TopAppBar(
            title = {
              Text(
                  stringResource(Res.string.incoming_invites_title),
                  style = MaterialTheme.typography.headlineMedium,
              )
            },
            navigationIcon = {
              IconButton(onClick = onBack) {
                Icon(
                    TripIcons.AutoMirroredFilledArrowBack,
                    contentDescription = stringResource(Res.string.notifications_back),
                )
              }
            },
        )
      },
      snackbarHost = { SnackbarHost(snackbar) },
  ) { padding ->
    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .testTag(C.Tag.incoming_invites_list),
        contentPadding = PaddingValues(Spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      if (state.loadState == InvitationLoadState.SESSION_ENDED) {
        return@LazyColumn
      }

      item {
        Text(
            stringResource(Res.string.incoming_invites_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      invitationStateItems(
          loadState = state.loadState,
          isEmpty = state.invitations.isEmpty(),
          emptyText = Res.string.incoming_invites_empty,
      )

      invitationActionErrorItem(state.actionError)

      state.unconfirmedResponse?.let { request ->
        item {
          IncomingResponseRecovery(
              enabled = state.canRetryResponse,
              onRetry = { onRetryResponse(request) },
              onDismiss = { onDismissResponse(request) },
          )
        }
      }

      invitationRefreshItem(
          loadState = state.loadState,
          isProcessing = state.processingKey != null,
          onRefresh = onRefresh,
      )

      items(
          state.invitations,
          key = { "incoming/${it.key.invitationId}" },
      ) { invitation ->
        IncomingInvitationCard(
            invitation = invitation,
            expiresAt = formatter.format(invitation.expiresAt.toLocalDateTime(zoneId)),
            enabled = state.canAct,
            processing = state.processingKey == invitation.key,
            onAccept = { onAccept(invitation.key) },
            onDecline = { onDecline(invitation.key) },
        )
      }
    }
  }
}

@Composable
private fun IncomingInvitationCard(
    invitation: IncomingTripInvitation,
    expiresAt: String,
    enabled: Boolean,
    processing: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
  val tripName = invitation.tripName
  val id = invitation.key.invitationId
  val inviter = invitation.inviterName?.takeIf { it.isNotBlank() }
  val acceptLabel = stringResource(Res.string.incoming_invites_accept_for, tripName)
  val declineLabel = stringResource(Res.string.incoming_invites_decline_for, tripName)

  Card(
      Modifier.fillMaxWidth().testTag(C.Tag.incoming_invites_row_prefix + id),
      shape = MaterialTheme.shapes.small,
      colors =
          CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurface,
          ),
  ) {
    Column(
        Modifier.padding(horizontal = Spacing.cardPadding, vertical = Spacing.large),
        verticalArrangement = Arrangement.spacedBy(invitationCardGap),
    ) {
      Text(tripName, style = MaterialTheme.typography.titleMedium)
      Text(
          if (inviter == null) stringResource(Res.string.notifications_trip_inviter_unknown)
          else stringResource(Res.string.notifications_trip_invited_by, inviter),
          style = MaterialTheme.typography.bodyMedium,
      )
      Text(
          stringResource(Res.string.incoming_invites_expires, expiresAt),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (processing) Text(stringResource(Res.string.direct_invite_working))

      InvitationButton(
          onClick = onAccept,
          enabled = enabled,
          modifier =
              Modifier.testTag(C.Tag.incoming_invites_accept_prefix + id).semantics {
                contentDescription = acceptLabel
              },
      ) {
        Text(stringResource(Res.string.incoming_invites_accept))
      }

      InvitationButton(
          onClick = onDecline,
          enabled = enabled,
          outlined = true,
          modifier =
              Modifier.testTag(C.Tag.incoming_invites_decline_prefix + id).semantics {
                contentDescription = declineLabel
              },
      ) {
        Text(stringResource(Res.string.incoming_invites_decline))
      }
    }
  }
}

@Composable
private fun IncomingResponseRecovery(
    enabled: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
  Card(Modifier.fillMaxWidth().testTag(C.Tag.incoming_invites_recovery)) {
    Column(
        Modifier.padding(Spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      Text(stringResource(Res.string.incoming_invites_unconfirmed))

      InvitationButton(
          onClick = onRetry,
          enabled = enabled,
          modifier = Modifier.testTag(C.Tag.incoming_invites_retry),
      ) {
        Text(stringResource(Res.string.incoming_invites_retry_response))
      }

      Text(stringResource(Res.string.incoming_invites_dismiss_explanation))

      InvitationButton(
          onClick = onDismiss,
          enabled = enabled,
          outlined = true,
          modifier = Modifier.testTag(C.Tag.incoming_invites_dismiss),
      ) {
        Text(stringResource(Res.string.incoming_invites_dismiss_response))
      }
    }
  }
}
