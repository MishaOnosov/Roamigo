// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip.voting.components

import org.jetbrains.compose.resources.StringResource
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.suggestions_approved
import com.swent.roamigo.shared.resources.suggestions_author
import com.swent.roamigo.shared.resources.suggestions_author_unknown
import com.swent.roamigo.shared.resources.suggestions_converted
import com.swent.roamigo.shared.resources.suggestions_link_invalid
import com.swent.roamigo.shared.resources.suggestions_proposed
import com.swent.roamigo.shared.resources.suggestions_proposed_range
import com.swent.roamigo.shared.resources.suggestions_rejected
import com.swent.roamigo.shared.resources.suggestions_result_invalid
import com.swent.roamigo.shared.resources.suggestions_unavailable
import com.swent.roamigo.shared.resources.vote_closed_no_votes
import com.swent.roamigo.shared.resources.vote_final_results_cached
import com.swent.roamigo.shared.resources.vote_final_results_unconfirmed
import com.swent.roamigo.shared.resources.vote_from_notification
import com.swent.roamigo.shared.resources.vote_tie_unresolved
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.model.toLocalDateTime
import com.swent.roamigo.model.trip.voting.VoteSnapshotSource
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripActivityState
import com.swent.roamigo.ui.trip.voting.SuggestionOutcome
import com.swent.roamigo.ui.trip.voting.SuggestionVoting
import com.swent.roamigo.ui.trip.voting.VoteUiState
import com.swent.roamigo.ui.trip.voting.VotesUiState
import com.swent.roamigo.ui.trip.voting.allowsVoteAction
import com.swent.roamigo.ui.trip.voting.confirmedTie
import kotlinx.datetime.TimeZone

/** A suggestion with its vote and the actions the user may take on it. */
@Composable
fun SuggestionCard(
    suggestion: SuggestionVoting,
    state: VotesUiState.Ready,
    authorName: String?,
    zone: TimeZone,
    readOnly: Boolean,
    onOpenVote: (String) -> Unit,
    onCloseVote: ((String) -> Unit)?,
    onRevote: ((VoteUiState.Closed) -> Unit)?,
    onOwnerDecides: ((VoteUiState.Closed) -> Unit)?,
    highlighted: Boolean,
) {
  val vote = suggestion.currentRound
  val outcome = suggestion.outcome
  val details: @Composable () -> Unit = {
    SuggestionDetails(suggestion, authorName, zone, state.finalBallotSources[vote?.uid])
  }
  val result =
      state.finalSummaries[vote?.uid].takeIf {
        suggestion.hasVerifiedOutcome ||
            outcome == SuggestionOutcome.UNRESOLVED_TIE ||
            outcome == SuggestionOutcome.NO_BALLOTS
      }
  val openDetails =
      vote
          ?.takeUnless { state.activityState is TripActivityState.Invalidated }
          ?.let { displayed -> { onOpenVote(displayed.uid) } }
  if (vote == null || (outcome != SuggestionOutcome.OPEN && result == null)) {
    val description = stringResource(Res.string.vote_from_notification)
    val modifier =
        if (highlighted) Modifier.semantics { stateDescription = description } else Modifier
    val border = if (highlighted) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    Surface(modifier, shape = MaterialTheme.shapes.medium, border = border) {
      Column(
          (if (openDetails == null) Modifier else Modifier.clickable(onClick = openDetails))
              .padding(Spacing.medium)
      ) {
        details()
      }
    }
    return
  }
  val canVote = !readOnly && state.allowsVoteAction(vote.uid, SuggestionOutcome.OPEN)
  val tie = state.confirmedTie(vote.uid).takeUnless { readOnly }
  VoteCard(
      vote,
      onClick = openDetails,
      summary = state.liveSummaries[vote.uid],
      onCloseVote = onCloseVote?.takeIf { canVote }?.let { close -> { close(vote.uid) } },
      finalResult = result,
      onRevote = tie?.let { onRevote?.let { action -> { action(tie) } } },
      onOwnerDecides = tie?.let { onOwnerDecides?.let { action -> { action(tie) } } },
      highlighted = highlighted,
      details = details,
      canVote = canVote,
  )
}

@Composable
private fun SuggestionDetails(
    suggestion: SuggestionVoting,
    authorName: String?,
    zone: TimeZone,
    source: VoteSnapshotSource?,
) {
  val activity = suggestion.activity
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
    Text(activity.name, style = MaterialTheme.typography.titleMedium)
    Text(activity.location.name, style = MaterialTheme.typography.bodyMedium)
    Text(
        authorName
            ?.takeIf { it.isNotBlank() }
            ?.let { stringResource(Res.string.suggestions_author, it) }
            ?: stringResource(Res.string.suggestions_author_unknown),
        style = MaterialTheme.typography.bodySmall,
    )
    activity.description?.takeIf { it.isNotBlank() }?.let { Text(it) }
    activity.startTime?.let { start ->
      val format =
          DateFormatter.ofLocalizedDateTime(
              DateStyle.MEDIUM,
              DateStyle.SHORT,
              currentDateLocale(),
          )
      val from = format.format(start.toLocalDateTime(zone))
      val end = activity.endTime?.let { format.format(it.toLocalDateTime(zone)) }
      Text(
          if (end == null) stringResource(Res.string.suggestions_proposed, from)
          else stringResource(Res.string.suggestions_proposed_range, from, end)
      )
    }
    outcomeLabel(suggestion.outcome, source)?.let { label ->
      Text(
          stringResource(label),
          style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

private fun outcomeLabel(
    outcome: SuggestionOutcome,
    source: VoteSnapshotSource?,
): StringResource? =
    when (outcome) {
      SuggestionOutcome.OPEN -> null
      SuggestionOutcome.AWAITING_DATA ->
          when (source) {
            VoteSnapshotSource.CACHED -> Res.string.vote_final_results_cached
            VoteSnapshotSource.PENDING_WRITES -> Res.string.vote_final_results_unconfirmed
            else -> Res.string.suggestions_unavailable
          }
      SuggestionOutcome.UNRESOLVED_TIE -> Res.string.vote_tie_unresolved
      SuggestionOutcome.APPROVED -> Res.string.suggestions_approved
      SuggestionOutcome.REJECTED -> Res.string.suggestions_rejected
      SuggestionOutcome.NO_BALLOTS -> Res.string.vote_closed_no_votes
      SuggestionOutcome.INVALID_LINEAGE -> Res.string.suggestions_link_invalid
      SuggestionOutcome.INVALID_RESULT -> Res.string.suggestions_result_invalid
      SuggestionOutcome.CONVERTED -> Res.string.suggestions_converted
    }
