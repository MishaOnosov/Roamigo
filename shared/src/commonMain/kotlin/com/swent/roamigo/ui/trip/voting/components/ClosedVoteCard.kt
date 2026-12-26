// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteOption
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_closed_decided
import com.swent.roamigo.shared.resources.vote_closed_no_votes
import com.swent.roamigo.shared.resources.vote_count
import com.swent.roamigo.shared.resources.vote_option_yours
import com.swent.roamigo.shared.resources.vote_owner_decided
import com.swent.roamigo.shared.resources.vote_owner_decides
import com.swent.roamigo.shared.resources.vote_result_pending_count
import com.swent.roamigo.shared.resources.vote_result_tied_option
import com.swent.roamigo.shared.resources.vote_result_winner
import com.swent.roamigo.shared.resources.vote_results_loading
import com.swent.roamigo.shared.resources.vote_revote
import com.swent.roamigo.shared.resources.vote_tie_description
import com.swent.roamigo.shared.resources.vote_tie_title
import com.swent.roamigo.shared.resources.vote_tie_unresolved
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** S30 result card. Missing results mean loading, never an inferred zero-ballot outcome. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClosedVoteCard(
    vote: Vote,
    result: VoteResult?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onRevote: (() -> Unit)? = null,
    onOwnerDecides: (() -> Unit)? = null,
    details: (@Composable () -> Unit)? = null,
) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
    Surface(
        modifier =
            Modifier.fillMaxWidth()
                .testTag(C.Tag.closedVote(vote.uid))
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
      Column(
          Modifier.padding(horizontal = Spacing.screenPadding, vertical = 18.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
            stringResource(
                when {
                  vote.resolvedOptionId != null -> Res.string.vote_owner_decided
                  result == null -> Res.string.vote_results_loading
                  result.hasNoVotes -> Res.string.vote_closed_no_votes
                  result.isTie -> Res.string.vote_tie_unresolved
                  else -> Res.string.vote_closed_decided
                }
            ),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
        if (details == null) Text(vote.question, style = MaterialTheme.typography.headlineLarge)
        else details()
        vote.options.forEach { option ->
          OptionWithVoters(vote, option, result?.optionByVoter) {
            ClosedVoteOption(vote.uid, option, result)
          }
        }
        if (onRevote != null || onOwnerDecides != null) {
          FlowRow(
              Modifier.padding(top = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(Spacing.small),
          ) {
            onRevote?.let { action ->
              VoteCardPrimaryButton(onClick = action) {
                Text(stringResource(Res.string.vote_revote))
              }
            }
            onOwnerDecides?.let { action ->
              Button(
                  onClick = action,
                  modifier = Modifier.heightIn(min = 48.dp),
                  shape = CircleShape,
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                  colors =
                      ButtonDefaults.buttonColors(
                          containerColor =
                              MaterialTheme.colorScheme.onPrimary.copy(alpha = VoteCardAccentAlpha),
                          contentColor = MaterialTheme.colorScheme.onPrimary,
                      ),
              ) {
                Text(stringResource(Res.string.vote_owner_decides), style = VoteCardButtonText)
              }
            }
          }
        }
      }
    }
    if (result?.isTie == true && vote.resolvedOptionId == null && vote.nextRoundVoteId == null) {
      Surface(
          modifier =
              Modifier.fillMaxWidth().testTag(C.Tag.voteTie(vote.uid)).semantics(
                  mergeDescendants = true
              ) {},
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
      ) {
        Column(
            Modifier.padding(horizontal = Spacing.medium, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        ) {
          Text(
              stringResource(Res.string.vote_tie_title),
              style = MaterialTheme.typography.titleSmall,
          )
          Text(
              stringResource(Res.string.vote_tie_description),
              style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    }
  }
}

/** Ballot counts and leading-option styling stay independent of management actions. */
@Composable
private fun ClosedVoteOption(voteId: String, option: VoteOption, result: VoteResult?) {
  val leading = result?.winningOptionIds?.contains(option.uid) == true
  Surface(
      modifier =
          Modifier.fillMaxWidth().testTag(C.Tag.closedOption(voteId, option.uid)).semantics(
              mergeDescendants = true
          ) {},
      shape = MaterialTheme.shapes.small,
      color =
          MaterialTheme.colorScheme.onPrimary.copy(
              alpha = if (leading) VoteCardAccentAlpha else 0f
          ),
      contentColor = MaterialTheme.colorScheme.onPrimary,
  ) {
    val count = result?.counts?.get(option.uid)
    Column(
        Modifier.padding(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.small),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(Modifier.weight(1f)) {
          Text(
              if (result?.currentUserOptionId == option.uid)
                  stringResource(Res.string.vote_option_yours, option.name)
              else option.name,
              style = MaterialTheme.typography.bodyMedium,
          )
          if (leading)
              Text(
                  stringResource(
                      if (result.isTie) Res.string.vote_result_tied_option
                      else Res.string.vote_result_winner
                  ),
                  style = MaterialTheme.typography.labelSmall,
              )
        }
        Text(
            if (count == null) stringResource(Res.string.vote_result_pending_count)
            else pluralStringResource(Res.plurals.vote_count, count, count),
            modifier = Modifier.testTag(C.Tag.voteCount(voteId, option.uid)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
      }
      if (count != null) VoteBar(voteId, option.uid, count, result.castBallots)
    }
  }
}
