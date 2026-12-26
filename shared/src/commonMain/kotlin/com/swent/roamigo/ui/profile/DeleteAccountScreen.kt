// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.authentication.SignInCredential
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.delete_account_action
import com.swent.roamigo.shared.resources.delete_account_close
import com.swent.roamigo.shared.resources.delete_account_confirm_message
import com.swent.roamigo.shared.resources.delete_account_confirm_title
import com.swent.roamigo.shared.resources.delete_account_failed
import com.swent.roamigo.shared.resources.delete_account_finish
import com.swent.roamigo.shared.resources.delete_account_heading
import com.swent.roamigo.shared.resources.delete_account_in_progress
import com.swent.roamigo.shared.resources.delete_account_keep
import com.swent.roamigo.shared.resources.delete_account_not_available
import com.swent.roamigo.shared.resources.delete_account_offline
import com.swent.roamigo.shared.resources.delete_account_photos
import com.swent.roamigo.shared.resources.delete_account_photos_description
import com.swent.roamigo.shared.resources.delete_account_profile
import com.swent.roamigo.shared.resources.delete_account_profile_description
import com.swent.roamigo.shared.resources.delete_account_session_changed
import com.swent.roamigo.shared.resources.delete_account_sign_in_cancelled
import com.swent.roamigo.shared.resources.delete_account_sign_in_failed
import com.swent.roamigo.shared.resources.delete_account_sign_out_failed
import com.swent.roamigo.shared.resources.delete_account_solo_trips
import com.swent.roamigo.shared.resources.delete_account_solo_trips_description
import com.swent.roamigo.shared.resources.delete_account_title
import com.swent.roamigo.shared.resources.delete_account_trips
import com.swent.roamigo.shared.resources.delete_account_trips_description
import com.swent.roamigo.shared.resources.delete_account_votes
import com.swent.roamigo.shared.resources.delete_account_votes_description
import com.swent.roamigo.shared.resources.delete_account_warning
import com.swent.roamigo.shared.resources.delete_account_wrong_account
import com.swent.roamigo.shared.resources.ic_social_close
import com.swent.roamigo.shared.resources.profile_signing_out
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import com.swent.roamigo.ui.social.SocialBackHandler
import com.swent.roamigo.ui.theme.Spacing
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Connects account deletion to [DeleteAccountScreen].
 *
 * @param requestCredential Asks the user to prove who they are again.
 * @param endSession Ends this device's session once the account is deleted, like a sign-out.
 * @param onBack Leaves without deleting anything.
 * @param onDeleted Called once the account is deleted and this device is signed out.
 */
@Composable
fun DeleteAccountRoute(
    authRepository: AuthRepository,
    deletionService: AccountDeletionService,
    locationRepository: LocationRepository,
    connectivityRepository: ConnectivityRepository,
    requestCredential: suspend () -> SignInCredential,
    endSession: suspend () -> Result<Unit>,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val viewModel: DeleteAccountViewModel =
      viewModel(
          factory =
              DeleteAccountViewModel.factory(
                  authRepository,
                  deletionService,
                  connectivityRepository,
                  locationRepository,
                  endSession,
              )
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  LaunchedEffect(state.signedOut) { if (state.signedOut) onDeleted() }
  DeleteAccountScreen(
      state = state,
      onDeleteConfirmed = { viewModel.deleteAccount(requestCredential) },
      onKeepClick = onBack,
      modifier = modifier,
  )
}

/**
 * Says what deleting the account does and asks twice before [onDeleteConfirmed].
 *
 * Once a deletion runs, or the account is gone, the user cannot leave: there is no account left to
 * go back to. If only signing out failed, the main button finishes that without asking again.
 */
@Composable
fun DeleteAccountScreen(
    state: DeleteAccountUiState,
    onDeleteConfirmed: () -> Unit,
    onKeepClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  var confirming by rememberSaveable { mutableStateOf(false) }
  val canLeave = !state.working && !state.accountDeleted
  SocialBackHandler(enabled = !canLeave) {}
  val scroll = rememberScrollState()
  // The message is the last thing above the buttons, which may be below the visible part.
  LaunchedEffect(state.error) {
    // The end moves once the message is laid out, so it is followed instead of read once.
    if (state.error != null)
        snapshotFlow { scroll.maxValue }.collectLatest { scroll.animateScrollTo(it) }
  }
  Scaffold(modifier = modifier.testTag(ProfileTestTags.delete_account_screen)) { padding ->
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(Spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      // Only the content scrolls, so both buttons stay reachable with large fonts or small screens.
      Column(
          modifier = Modifier.weight(1f).verticalScroll(scroll),
          verticalArrangement = Arrangement.spacedBy(Spacing.cardPadding),
      ) {
        DeleteAccountHeader(state.email, canLeave, onKeepClick)
        Text(
            stringResource(Res.string.delete_account_heading),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        DeletionEffect(Res.string.delete_account_trips, Res.string.delete_account_trips_description)
        DeletionEffect(
            Res.string.delete_account_photos,
            Res.string.delete_account_photos_description,
        )
        DeletionEffect(Res.string.delete_account_votes, Res.string.delete_account_votes_description)
        DeletionEffect(
            Res.string.delete_account_solo_trips,
            Res.string.delete_account_solo_trips_description,
        )
        DeletionEffect(
            Res.string.delete_account_profile,
            Res.string.delete_account_profile_description,
        )
        Text(
            stringResource(Res.string.delete_account_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.error?.let {
          Text(
              stringResource(it.message()),
              modifier =
                  Modifier.testTag(ProfileTestTags.delete_account_error).semantics {
                    liveRegion = LiveRegionMode.Polite
                  },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
          )
        }
      }
      Column {
        DeleteButton(
            state,
            onClick = { if (state.accountDeleted) onDeleteConfirmed() else confirming = true },
        )
        if (!state.accountDeleted) {
          TextButton(
              onClick = onKeepClick,
              enabled = canLeave,
              colors =
                  ButtonDefaults.textButtonColors(
                      contentColor = MaterialTheme.colorScheme.onSurface
                  ),
              modifier =
                  Modifier.fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag(ProfileTestTags.delete_account_keep),
          ) {
            Text(stringResource(Res.string.delete_account_keep))
          }
        }
      }
    }
  }

  if (confirming) {
    DestructiveConfirmationDialog(
        title = stringResource(Res.string.delete_account_confirm_title),
        message = stringResource(Res.string.delete_account_confirm_message),
        confirmLabel = stringResource(Res.string.delete_account_action),
        dismissLabel = stringResource(Res.string.delete_account_keep),
        onConfirm = {
          confirming = false
          onDeleteConfirmed()
        },
        onDismiss = { confirming = false },
        confirmTestTag = ProfileTestTags.delete_account_confirm,
    )
  }
}

@Composable
private fun DeleteAccountHeader(email: String?, canLeave: Boolean, onClose: () -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(
        onClick = onClose,
        enabled = canLeave,
        modifier = Modifier.testTag(ProfileTestTags.delete_account_close),
    ) {
      Icon(
          vectorResource(Res.drawable.ic_social_close),
          contentDescription = stringResource(Res.string.delete_account_close),
      )
    }
    Column {
      Text(
          stringResource(Res.string.delete_account_title),
          modifier = Modifier.semantics { heading() },
          style = MaterialTheme.typography.headlineMedium,
      )
      email?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
  }
}

/** One thing the deletion does, on an outlined card. */
@Composable
private fun DeletionEffect(title: StringResource, description: StringResource) {
  Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
        Modifier.padding(horizontal = Spacing.cardPadding, vertical = Spacing.medium).semantics(
            mergeDescendants = true
        ) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
    ) {
      Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
      Text(
          stringResource(description),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DeleteButton(state: DeleteAccountUiState, onClick: () -> Unit) {
  Button(
      onClick = onClick,
      enabled = !state.working && !state.signedOut,
      colors =
          ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
          ),
      modifier =
          Modifier.fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag(ProfileTestTags.delete_account_delete),
  ) {
    if (state.working) {
      CircularProgressIndicator(
          modifier = Modifier.size(18.dp).testTag(ProfileTestTags.delete_account_progress),
          strokeWidth = 2.dp,
      )
      Spacer(Modifier.width(Spacing.small))
    }
    Text(
        stringResource(
            when {
              state.accountDeleted && state.working -> Res.string.profile_signing_out
              state.working -> Res.string.delete_account_in_progress
              state.accountDeleted -> Res.string.delete_account_finish
              else -> Res.string.delete_account_action
            }
        )
    )
  }
}

private fun DeleteAccountError.message(): StringResource =
    when (this) {
      DeleteAccountError.OFFLINE -> Res.string.delete_account_offline
      DeleteAccountError.SESSION_CHANGED -> Res.string.delete_account_session_changed
      DeleteAccountError.NOT_AVAILABLE -> Res.string.delete_account_not_available
      DeleteAccountError.SIGN_IN_FAILED -> Res.string.delete_account_sign_in_failed
      DeleteAccountError.FAILED -> Res.string.delete_account_failed
      DeleteAccountError.SIGN_IN_CANCELLED -> Res.string.delete_account_sign_in_cancelled
      DeleteAccountError.WRONG_ACCOUNT -> Res.string.delete_account_wrong_account
      DeleteAccountError.SIGN_OUT_FAILED -> Res.string.delete_account_sign_out_failed
    }
