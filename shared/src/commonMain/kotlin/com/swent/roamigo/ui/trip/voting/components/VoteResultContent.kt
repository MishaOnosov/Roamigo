// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_count
import com.swent.roamigo.shared.resources.vote_final_results
import com.swent.roamigo.shared.resources.vote_option_yours
import com.swent.roamigo.shared.resources.vote_owner_outcome
import com.swent.roamigo.shared.resources.vote_result_no_votes
import com.swent.roamigo.shared.resources.vote_result_pending_count
import com.swent.roamigo.shared.resources.vote_result_tied_option
import com.swent.roamigo.shared.resources.vote_result_winner
import com.swent.roamigo.shared.resources.vote_revote_round
import com.swent.roamigo.shared.resources.vote_tie_unresolved
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.Spacing

/** Read-only results, with text labels as well as color to identify leading options. */
@Composable
fun VoteResultContent(vote: Vote, result: VoteResult, modifier: Modifier = Modifier) {
  Column(
      modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(Spacing.large),
  ) {
    Text(vote.question, style = MaterialTheme.typography.headlineLarge)
    Text(
        stringResource(
            when {
              result.hasNoVotes -> Res.string.vote_result_no_votes
              result.isTie ->
                  if (vote.resolvedOptionId == null) Res.string.vote_tie_unresolved
                  else Res.string.vote_final_results
              else -> Res.string.vote_final_results
            }
        ),
        style = MaterialTheme.typography.titleMedium,
    )
    voteDecisionLabel(vote, result)?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
    vote.resolvedOptionId?.let { selected ->
      vote.options
          .firstOrNull { it.uid == selected }
          ?.let { option ->
            Text(
                stringResource(Res.string.vote_owner_outcome, option.name),
                style = MaterialTheme.typography.titleMedium,
            )
          }
    }
    if (vote.parentVoteId != null) Text(stringResource(Res.string.vote_revote_round, vote.round))
    vote.options.forEach { option ->
      val leading = option.uid in result.winningOptionIds
      OptionWithVoters(vote, option, result.optionByVoter) {
        Surface(
            modifier =
                Modifier.fillMaxWidth().testTag(C.Tag.voteResult(option.uid)).semantics(
                    mergeDescendants = true
                ) {},
            shape = MaterialTheme.shapes.small,
            color =
                if (leading) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          val count = result.counts[option.uid]
          Column(
              Modifier.padding(Spacing.medium),
              verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
              Column(Modifier.weight(1f)) {
                Text(
                    if (result.currentUserOptionId == option.uid)
                        stringResource(Res.string.vote_option_yours, option.name)
                    else option.name,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (leading)
                    Text(
                        stringResource(
                            if (result.isTie) Res.string.vote_result_tied_option
                            else Res.string.vote_result_winner
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
              }
              Text(
                  if (count == null) stringResource(Res.string.vote_result_pending_count)
                  else pluralStringResource(Res.plurals.vote_count, count, count),
                  style = MaterialTheme.typography.bodySmall,
              )
            }
            if (count != null) VoteBar(vote.uid, option.uid, count, result.castBallots)
          }
        }
      }
    }
  }
}
