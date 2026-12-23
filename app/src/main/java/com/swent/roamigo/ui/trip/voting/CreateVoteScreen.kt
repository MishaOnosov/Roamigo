// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.voting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.R
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.DiscardChangesDialog
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.activity.LabeledField
import com.swent.roamigo.ui.trip.activity.formFieldColors

/** Connects [voteRepository] to [CreateVoteScreen] for the current trip and member. */
@Composable
fun CreateVoteRoute(
    voteRepository: VoteRepository,
    tripId: String,
    currentUserId: String,
    onBack: () -> Unit,
    onVoteCreated: (String) -> Unit,
    revoteSource: Vote? = null,
    eligibility: ResolutionEligibility? = null,
    onRetryEligibility: () -> Unit = {},
    beforeSubmit: suspend (String?) -> RevoteCheck = { RevoteCheck.ALLOWED },
) {
  val viewModelKey =
      if (revoteSource == null) CreateVoteViewModel.newVoteKey(tripId, currentUserId)
      else "create-${revoteSource.uid}"
  val viewModel =
      viewModel(key = viewModelKey) {
        CreateVoteViewModel(
            voteRepository,
            tripId,
            currentUserId,
            revoteSource = revoteSource,
            // A revote uses a temporary owner and reads its draft from the source vote.
            savedStateHandle = if (revoteSource == null) createSavedStateHandle() else null,
            beforeSubmit = beforeSubmit,
        )
      }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var confirmingDiscard by rememberSaveable(tripId, currentUserId) { mutableStateOf(false) }
  val close = { if (state.hasUnsavedDraft) confirmingDiscard = true else onBack() }
  BackHandler(enabled = state.isSubmitting || revoteSource != null || state.hasUnsavedDraft) {
    if (!state.isSubmitting) close()
  }
  if (confirmingDiscard && state.hasUnsavedDraft) {
    DiscardChangesDialog(
        title = R.string.vote_discard_title,
        message = R.string.vote_discard_message,
        onDiscard = {
          confirmingDiscard = false
          viewModel.discardDraft()
          onBack()
        },
        onKeepEditing = { confirmingDiscard = false },
        discardTestTag = C.Tag.vote_discard_confirm,
    )
  }
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  val currentOnVoteCreated by rememberUpdatedState(onVoteCreated)
  LaunchedEffect(state.pendingVoteCreatedId, lifecycle) {
    if (state.pendingVoteCreatedId != null) {
      lifecycle.withResumed { viewModel.consumeVoteCreated()?.let(currentOnVoteCreated) }
    }
  }
  CreateVoteScreen(
      state = state,
      onQuestionChange = viewModel::updateQuestion,
      onAddOption = viewModel::addOption,
      onOptionChange = viewModel::updateOption,
      onRemoveOption = viewModel::removeOption,
      onSubmit = viewModel::submitVote,
      onBack = close,
      eligibility = eligibility,
      onRetryEligibility = onRetryEligibility,
  )
}

/** Renders the vote draft from [state] and forwards editing and submission actions. */
@Composable
fun CreateVoteScreen(
    state: CreateVoteUiState,
    onQuestionChange: (String) -> Unit,
    onAddOption: () -> Unit,
    onOptionChange: (Int, String) -> Unit,
    onRemoveOption: (Int) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    eligibility: ResolutionEligibility? = null,
    onRetryEligibility: () -> Unit = {},
) {
  val editable = !state.isRevote && !state.isSubmitting && state.createdVoteId == null
  Column(
      Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .imePadding()
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(
            stringResource(if (state.isRevote) R.string.vote_revote else R.string.vote_new),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            stringResource(R.string.vote_new_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onBack, enabled = !state.isSubmitting) {
        Icon(Icons.Default.Close, stringResource(R.string.close))
      }
    }
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      VoteTextField(
          value = state.question,
          onValueChange = onQuestionChange,
          label = stringResource(R.string.vote_question),
          enabled = editable,
          characterLimit =
              CreateVoteViewModel.MAX_NEW_VOTE_QUESTION_LENGTH.takeUnless { state.isRevote },
          modifier = Modifier.testTag(C.Tag.vote_question),
      )
      state.options.forEachIndexed { index, option ->
        VoteTextField(
            value = option,
            onValueChange = { onOptionChange(index, it) },
            label = stringResource(R.string.vote_option, index + 1),
            enabled = editable,
            characterLimit =
                CreateVoteViewModel.MAX_NEW_VOTE_OPTION_LENGTH.takeUnless { state.isRevote },
            modifier = Modifier.testTag(C.Tag.voteOption(index)),
            trailingIcon = {
              IconButton(onClick = { onRemoveOption(index) }, enabled = editable) {
                Icon(Icons.Default.Close, stringResource(R.string.vote_remove_option, index + 1))
              }
            },
        )
      }
      Surface(
          onClick = onAddOption,
          enabled = state.canAddOption,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Text(
            stringResource(R.string.vote_add_option),
            modifier = Modifier.padding(horizontal = Spacing.cardPadding, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.sp,
        )
      }
    }
    state.error?.let { error ->
      Text(
          stringResource(
              when (error) {
                CreateVoteError.INVALID_INPUT -> R.string.vote_invalid
                CreateVoteError.SUBMISSION_FAILED -> R.string.vote_submission_error
                CreateVoteError.REVOTE_RESULT_UNCONFIRMED -> R.string.vote_revote_result_unconfirmed
                CreateVoteError.REVOTE_RESULT_CHANGED -> R.string.vote_revote_result_changed
              }
          ),
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
      )
    }
    eligibility?.let { ResolutionEligibilityContent(it, onRetryEligibility) }
    PrimaryButton(
        onClick = onSubmit,
        enabled = state.canSubmit && (eligibility == null || eligibility.canResolve),
        shape = MaterialTheme.shapes.small,
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = TripActionButtonMinHeight)
                .testTag(C.Tag.vote_submit),
    ) {
      if (state.isSubmitting) {
        CircularProgressIndicator(Modifier.size(Spacing.extraLarge), strokeWidth = 2.dp)
        Spacer(Modifier.width(Spacing.small))
      }
      Text(stringResource(if (state.isSubmitting) R.string.vote_creating else R.string.vote_start))
    }
    TripActionButton(onClick = onBack, outlined = true, loading = state.isSubmitting) {
      Text(stringResource(R.string.vote_cancel))
    }
  }
}

@Composable
private fun VoteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    characterLimit: Int?,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
  LabeledField(label, error = null, announceLabel = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyLarge,
        trailingIcon = trailingIcon,
        supportingText =
            if (characterLimit == null) null
            else {
              { Text(stringResource(R.string.vote_text_count, value.length, characterLimit)) }
            },
        colors = formFieldColors(),
    )
  }
}
