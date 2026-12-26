// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.voting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_ballots_error
import com.swent.roamigo.shared.resources.vote_close
import com.swent.roamigo.shared.resources.vote_close_confirmation
import com.swent.roamigo.shared.resources.vote_close_error
import com.swent.roamigo.shared.resources.vote_close_keep_open
import com.swent.roamigo.shared.resources.vote_close_title
import com.swent.roamigo.shared.resources.vote_close_title_named
import com.swent.roamigo.shared.resources.vote_close_unavailable
import com.swent.roamigo.shared.resources.vote_closed
import com.swent.roamigo.shared.resources.vote_closing
import com.swent.roamigo.shared.resources.vote_load_error
import com.swent.roamigo.shared.resources.vote_loading
import com.swent.roamigo.shared.resources.vote_missing_voters
import com.swent.roamigo.shared.resources.vote_not_found
import com.swent.roamigo.shared.resources.vote_syncing
import com.swent.roamigo.ui.components.DestructiveTextButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A fresh ballot interaction scope per opening. Dismissal discards the draft. [onVoteSaved] is
 * called once the ballot is saved; a failed save keeps the dialog open with its error.
 */
@Composable
fun VoteDialog(
    voteId: String,
    createViewModel: (String) -> VoteViewModel,
    onDismiss: () -> Unit,
    onVoteSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val viewModel = rememberVoteViewModel(voteId, createViewModel)
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val currentOnVoteSaved by rememberUpdatedState(onVoteSaved)
  // Keyed on the flag, not the whole state, so later ballot snapshots do not call it again.
  val saved = (state as? VoteUiState.Ready)?.submissionState == VoteSubmissionState.Saved
  LaunchedEffect(saved) { if (saved) currentOnVoteSaved() }
  VoteDialogContent(
      state,
      viewModel::selectOption,
      viewModel::submitVote,
      viewModel::retryLoad,
      onDismiss,
      modifier,
  )
}

/** The card opens only this confirmation over the Votes list. */
@Composable
fun VoteCloseDialog(
    voteId: String,
    createViewModel: (String) -> VoteViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val viewModel = rememberVoteViewModel(voteId, createViewModel)
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  VoteCloseDialogContent(state, viewModel::closeVote, viewModel::retryLoad, onDismiss, modifier)
}

@Composable
private fun rememberVoteViewModel(
    voteId: String,
    createViewModel: (String) -> VoteViewModel,
): VoteViewModel {
  val owner =
      remember(voteId) {
        object : ViewModelStoreOwner {
          override val viewModelStore = ViewModelStore()
        }
      }
  DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
  return viewModel(viewModelStoreOwner = owner) { createViewModel(voteId) }
}

/** The content of the dialog in which the user casts a ballot. */
@Composable
fun VoteDialogContent(
    state: VoteUiState,
    onSelectOption: (String) -> Unit,
    onSubmit: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val locked = (state as? VoteUiState.Ready)?.isSubmitting == true
  val dismiss = { if (!locked) onDismiss() }
  Dialog(onDismissRequest = dismiss) {
    Surface(
        modifier.fillMaxWidth().heightIn(max = 600.dp).testTag(C.Tag.vote_dialog),
        shape = MaterialTheme.shapes.large,
    ) {
      VoteScreen(state, onSelectOption, onSubmit, onRetry, dismiss)
    }
  }
}

/** The content of the dialog that asks to close a vote. */
@Composable
fun VoteCloseDialogContent(
    state: VoteUiState,
    onConfirm: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val closed = state is VoteUiState.Final
  LaunchedEffect(closed) { if (closed) onDismiss() }
  if (closed) return
  VoteCloseConfirmation(state, onConfirm, onRetry, onDismiss, modifier)
}

/** Card-only confirmation presentation, including transaction recovery. */
@Composable
fun VoteCloseConfirmation(
    state: VoteUiState,
    onConfirm: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val ready = state as? VoteUiState.Ready
  val locked = ready?.let { it.isSubmitting || it.isClosing } == true
  val cancel = { if (!locked) onCancel() }
  AlertDialog(
      modifier = modifier.testTag(C.Tag.vote_close_dialog),
      onDismissRequest = cancel,
      title = {
        Text(
            if (ready != null)
                stringResource(Res.string.vote_close_title_named, ready.vote.question)
            else stringResource(Res.string.vote_close_title)
        )
      },
      text = {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
          when (state) {
            VoteUiState.Loading -> {
              CircularProgressIndicator()
              Text(stringResource(Res.string.vote_loading))
            }
            is VoteUiState.Final -> Text(stringResource(Res.string.vote_closed))
            is VoteUiState.LoadError ->
                VoteErrorContent(
                    if (state.reason == VoteLoadError.NOT_FOUND)
                        stringResource(Res.string.vote_not_found)
                    else stringResource(Res.string.vote_load_error),
                    onRetry = if (state.canRetry) onRetry else null,
                )
            is VoteUiState.Ready -> {
              when {
                state.isClosing -> Text(stringResource(Res.string.vote_closing))
                !state.isCreator -> Text(stringResource(Res.string.vote_close_unavailable))
                else -> {
                  state.missingVoters?.let {
                    Text(pluralStringResource(Res.plurals.vote_missing_voters, it, it))
                  }
                  Text(stringResource(Res.string.vote_close_confirmation))
                  if (state.closingState == VoteSubmissionState.Failed) {
                    VoteErrorContent(stringResource(Res.string.vote_close_error))
                  }
                  when (state.syncState) {
                    VoteSyncState.Synced -> Unit
                    VoteSyncState.Retrying -> Text(stringResource(Res.string.vote_syncing))
                    VoteSyncState.Failed ->
                        VoteErrorContent(
                            stringResource(Res.string.vote_ballots_error),
                            onRetry,
                            retryEnabled = !locked,
                        )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        if (ready?.isCreator == true && !ready.isClosing) {
          DestructiveTextButton(
              label = stringResource(Res.string.vote_close),
              onClick = onConfirm,
              modifier = Modifier.testTag(C.Tag.vote_close_confirm),
              enabled = ready.canClose,
          )
        }
      },
      dismissButton = {
        TextButton(enabled = !locked, onClick = cancel) {
          Text(stringResource(Res.string.vote_close_keep_open))
        }
      },
  )
}
