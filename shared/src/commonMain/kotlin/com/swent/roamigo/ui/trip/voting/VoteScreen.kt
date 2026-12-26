// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.voting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteSnapshotSource
import com.swent.roamigo.model.users.UserRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_ballot_submission_error
import com.swent.roamigo.shared.resources.vote_ballots_error
import com.swent.roamigo.shared.resources.vote_final_results_cached
import com.swent.roamigo.shared.resources.vote_final_results_unconfirmed
import com.swent.roamigo.shared.resources.vote_load_error
import com.swent.roamigo.shared.resources.vote_loading
import com.swent.roamigo.shared.resources.vote_not_found
import com.swent.roamigo.shared.resources.vote_result_inconsistent
import com.swent.roamigo.shared.resources.vote_syncing
import com.swent.roamigo.shared.resources.vote_visibility
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.voting.components.OptionWithVoters
import com.swent.roamigo.ui.trip.voting.components.VoteActions
import com.swent.roamigo.ui.trip.voting.components.VoteBar
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent
import com.swent.roamigo.ui.trip.voting.components.VoteOptionRow
import com.swent.roamigo.ui.trip.voting.components.VoteResultContent
import org.jetbrains.compose.resources.stringResource

/** Connects [voteRepository] to [VoteScreen] for the selected trip, vote, and member. */
@Composable
fun VoteRoute(
    voteRepository: VoteRepository,
    tripId: String,
    voteId: String,
    currentUserId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    userRepository: UserRepository,
) {
  key(tripId, voteId, currentUserId) {
    val scope = "$tripId/$voteId/$currentUserId"
    val voters =
        viewModel(key = "profiles-$scope") {
          VoterProfilesViewModel(
              voteRepository,
              tripId,
              currentUserId,
              VoterProfileSource.Detail(userRepository),
          )
        }
    val access by voters.access.collectAsStateWithLifecycle()
    val viewModel =
        viewModel(key = "vote-$scope") {
          VoteViewModel(voteRepository, tripId, voteId, currentUserId)
        }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalVoterProfiles provides access?.profiles) {
      VoteScreen(
          state,
          viewModel::selectOption,
          viewModel::submitVote,
          viewModel::retryLoad,
          onBack,
          modifier,
          readOnly,
      )
    }
  }
}

/** Renders [state] and forwards selection, submission, retry, and back actions. */
@Composable
fun VoteScreen(
    state: VoteUiState,
    onSelectOption: (String) -> Unit,
    onSubmit: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
  Column(
      modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
  ) {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
      when (state) {
        VoteUiState.Loading -> VoteLoadingContent()
        is VoteUiState.AwaitingFinal ->
            Text(
                stringResource(
                    if (state.source == VoteSnapshotSource.CACHED)
                        Res.string.vote_final_results_cached
                    else Res.string.vote_final_results_unconfirmed
                ),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        is VoteUiState.Closed ->
            if (state.result.isConsistentWith(state.vote)) {
              VoteResultContent(state.vote, state.result)
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                Text(state.vote.question, style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(Res.string.vote_result_inconsistent))
              }
            }
        is VoteUiState.LoadError ->
            VoteErrorContent(
                message =
                    if (state.reason == VoteLoadError.NOT_FOUND)
                        stringResource(Res.string.vote_not_found)
                    else stringResource(Res.string.vote_load_error),
                onRetry = if (state.canRetry) onRetry else null,
            )
        is VoteUiState.Ready ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
            ) {
              Text(state.vote.question, style = MaterialTheme.typography.headlineLarge)
              if (!readOnly)
                  Text(
                      stringResource(Res.string.vote_visibility),
                      style = MaterialTheme.typography.bodyMedium,
                  )
              Column(
                  Modifier.selectableGroup(),
                  verticalArrangement = Arrangement.spacedBy(Spacing.small),
              ) {
                state.vote.options.forEach { option ->
                  OptionWithVoters(state.vote, option, state.optionByVoter) {
                    VoteOptionRow(
                        option.name,
                        state.selectedOptionId == option.uid,
                        state.canSelect && !readOnly,
                        voteCount = state.voteCounts[option.uid] ?: 0,
                        onClick = { onSelectOption(option.uid) },
                        bar = {
                          VoteBar(
                              state.vote.uid,
                              option.uid,
                              count = state.voteCounts[option.uid] ?: 0,
                              total = state.voteCounts.values.sum(),
                          )
                        },
                    )
                  }
                }
              }
            }
      }
    }
    if (state is VoteUiState.Ready) {
      when (state.syncState) {
        VoteSyncState.Synced -> Unit
        VoteSyncState.Retrying ->
            Text(
                stringResource(Res.string.vote_syncing),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        VoteSyncState.Failed ->
            VoteErrorContent(
                stringResource(Res.string.vote_ballots_error),
                onRetry,
                retryEnabled = !state.isSubmitting,
            )
      }
      if (state.submissionState == VoteSubmissionState.Failed) {
        VoteErrorContent(stringResource(Res.string.vote_ballot_submission_error))
      }
    }
    val ready = state as? VoteUiState.Ready
    VoteActions(
        canSubmit = ready?.canSubmit == true,
        isSubmitting = ready?.isSubmitting == true,
        hasPersistedBallot = ready?.hasPersistedBallot == true,
        onSubmit = onSubmit,
        onBack = onBack,
        showSubmit = ready != null && !readOnly,
    )
  }
}

@Composable
private fun VoteLoadingContent() {
  Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    CircularProgressIndicator()
    Text(stringResource(Res.string.vote_loading))
  }
}
