// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.connectivity.DefaultConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.DestructiveConfirmationDialog
import com.swent.roamigo.ui.theme.Spacing
import kotlinx.coroutines.flow.collectLatest

/**
 * Connects account deletion to [DeleteAccountScreen].
 *
 * @param connectivityRepository The device's own connectivity when it is null.
 * @param credentialManager Asks for the Google account again; the system's own when it is null.
 * @param endSession Ends this device's session once the account is deleted, like a sign-out.
 * @param onBack Leaves without deleting anything.
 * @param onDeleted Called once the account is deleted and this device is signed out.
 */
@Composable
fun DeleteAccountRoute(
    authRepository: AuthRepository,
    deletionService: AccountDeletionService,
    locationRepository: LocationRepository,
    connectivityRepository: ConnectivityRepository?,
    credentialManager: CredentialManager?,
    endSession: suspend () -> Result<Unit>,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val connectivity =
      remember(context, connectivityRepository) {
        connectivityRepository ?: DefaultConnectivityRepository(context)
      }
  val webClientId = stringResource(R.string.default_web_client_id)
  val manager = credentialManager ?: remember(context) { CredentialManager.create(context) }
  val viewModel: DeleteAccountViewModel =
      viewModel(
          factory =
              DeleteAccountViewModel.factory(
                  authRepository,
                  deletionService,
                  connectivity,
                  locationRepository,
                  endSession,
              )
      )
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  LaunchedEffect(state.signedOut) { if (state.signedOut) onDeleted() }
  DeleteAccountScreen(
      state = state,
      onDeleteConfirmed = {
        viewModel.deleteAccount {
          val option = GetSignInWithGoogleOption.Builder(webClientId).build()
          val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
          manager.getCredential(context, request).credential
        }
      },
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
  BackHandler(enabled = !canLeave) {}
  val scroll = rememberScrollState()
  // The message is the last thing above the buttons, which may be below the visible part.
  LaunchedEffect(state.errorMessageRes) {
    // The end moves once the message is laid out, so it is followed instead of read once.
    if (state.errorMessageRes != null)
        snapshotFlow { scroll.maxValue }.collectLatest { scroll.animateScrollTo(it) }
  }
  Scaffold(modifier = modifier.testTag(C.Tag.delete_account_screen)) { padding ->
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
            stringResource(R.string.delete_account_heading),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        DeletionEffect(R.string.delete_account_trips, R.string.delete_account_trips_description)
        DeletionEffect(R.string.delete_account_photos, R.string.delete_account_photos_description)
        DeletionEffect(R.string.delete_account_votes, R.string.delete_account_votes_description)
        DeletionEffect(
            R.string.delete_account_solo_trips,
            R.string.delete_account_solo_trips_description,
        )
        DeletionEffect(R.string.delete_account_profile, R.string.delete_account_profile_description)
        Text(
            stringResource(R.string.delete_account_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.errorMessageRes?.let {
          Text(
              stringResource(it),
              modifier =
                  Modifier.testTag(C.Tag.delete_account_error).semantics {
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
                  Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(C.Tag.delete_account_keep),
          ) {
            Text(stringResource(R.string.delete_account_keep))
          }
        }
      }
    }
  }

  if (confirming) {
    DestructiveConfirmationDialog(
        title = stringResource(R.string.delete_account_confirm_title),
        message = stringResource(R.string.delete_account_confirm_message),
        confirmLabel = stringResource(R.string.delete_account_action),
        dismissLabel = stringResource(R.string.delete_account_keep),
        onConfirm = {
          confirming = false
          onDeleteConfirmed()
        },
        onDismiss = { confirming = false },
        confirmTestTag = C.Tag.delete_account_confirm,
    )
  }
}

@Composable
private fun DeleteAccountHeader(email: String?, canLeave: Boolean, onClose: () -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(
        onClick = onClose,
        enabled = canLeave,
        modifier = Modifier.testTag(C.Tag.delete_account_close),
    ) {
      Icon(
          Icons.Default.Close,
          contentDescription = stringResource(R.string.delete_account_close),
      )
    }
    Column {
      Text(
          stringResource(R.string.delete_account_title),
          modifier = Modifier.semantics { heading() },
          style = MaterialTheme.typography.headlineMedium,
      )
      email?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
  }
}

/** One thing the deletion does, on an outlined card. */
@Composable
private fun DeletionEffect(@StringRes title: Int, @StringRes description: Int) {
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
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(C.Tag.delete_account_delete),
  ) {
    if (state.working) {
      CircularProgressIndicator(
          modifier = Modifier.size(18.dp).testTag(C.Tag.delete_account_progress),
          strokeWidth = 2.dp,
      )
      Spacer(Modifier.width(Spacing.small))
    }
    Text(
        stringResource(
            when {
              state.accountDeleted && state.working -> R.string.profile_signing_out
              state.working -> R.string.delete_account_in_progress
              state.accountDeleted -> R.string.delete_account_finish
              else -> R.string.delete_account_action
            }
        )
    )
  }
}
