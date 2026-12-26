// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.model.trip.voting.VoteSummary
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_decided_after_revote
import com.swent.roamigo.shared.resources.vote_owner_decided
import com.swent.roamigo.shared.resources.vote_summary_agreed
import com.swent.roamigo.shared.resources.vote_summary_majority
import com.swent.roamigo.shared.resources.vote_summary_plurality
import org.jetbrains.compose.resources.stringResource

/** Says how the vote was decided, or returns `null` when it was not or the result is not clear. */
@Composable
fun voteDecisionLabel(vote: Vote, result: VoteResult?): String? {
  if (vote.resolvedOptionId != null) return stringResource(Res.string.vote_owner_decided)
  val winnerId = result?.winningOptionIds?.singleOrNull() ?: return null
  if (
      vote.options.none { it.uid == winnerId } ||
          result.counts[winnerId] == null ||
          result.summary == null
  )
      return null
  if (vote.parentVoteId != null) return stringResource(Res.string.vote_decided_after_revote)
  return stringResource(
      when (result.summary) {
        VoteSummary.UNANIMOUS -> Res.string.vote_summary_agreed
        VoteSummary.MAJORITY -> Res.string.vote_summary_majority
        else -> Res.string.vote_summary_plurality
      },
      result.winnerBallots,
      result.castBallots,
  )
}
