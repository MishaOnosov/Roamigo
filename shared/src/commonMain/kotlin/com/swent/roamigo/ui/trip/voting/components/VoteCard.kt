// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.voting.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteOption
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.model.trip.voting.VoteStatus
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_close
import com.swent.roamigo.shared.resources.vote_count
import com.swent.roamigo.shared.resources.vote_decided_turnout
import com.swent.roamigo.shared.resources.vote_from_notification
import com.swent.roamigo.shared.resources.vote_option_yours
import com.swent.roamigo.shared.resources.vote_result_pending_count
import com.swent.roamigo.shared.resources.vote_revote_round
import com.swent.roamigo.shared.resources.vote_view
import com.swent.roamigo.shared.resources.votes_cast_vote
import com.swent.roamigo.shared.resources.votes_change_vote
import com.swent.roamigo.shared.resources.votes_live_vote
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.voting.LiveVoteSummary
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Renders the trip summary; ballot observation and interaction stay outside the card. */
@Composable
fun VoteCard(
    vote: Vote,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    summary: LiveVoteSummary? = null,
    onCloseVote: (() -> Unit)? = null,
    finalResult: VoteResult? = null,
    onRevote: (() -> Unit)? = null,
    onOwnerDecides: (() -> Unit)? = null,
    highlighted: Boolean = false,
    details: (@Composable () -> Unit)? = null,
    canVote: Boolean = true,
    memberIds: Set<String>? = null,
) {
  val cardModifier =
      if (highlighted) {
        val description = stringResource(Res.string.vote_from_notification)
        modifier.semantics { stateDescription = description }
      } else modifier
  when (vote.status) {
    VoteStatus.OPEN ->
        LiveVoteCard(
            vote,
            onClick,
            summary,
            cardModifier,
            onCloseVote,
            highlighted,
            details,
            canVote,
        )
    VoteStatus.CLOSED -> {
      val outlined =
          if (highlighted) {
            cardModifier
                .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                .padding(Spacing.small)
          } else cardModifier
      if (
          details == null &&
              finalResult != null &&
              (finalResult.hasUniqueWinner || vote.resolvedOptionId != null)
      )
          ClosedVoteRow(vote, finalResult, memberIds, onClick, outlined)
      else ClosedVoteCard(vote, finalResult, onClick, outlined, onRevote, onOwnerDecides, details)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveVoteCard(
    vote: Vote,
    onClick: (() -> Unit)?,
    summary: LiveVoteSummary?,
    modifier: Modifier,
    onCloseVote: (() -> Unit)?,
    highlighted: Boolean,
    details: (@Composable () -> Unit)?,
    canVote: Boolean,
) {
  val colors = MaterialTheme.colorScheme
  val foreground = if (highlighted) colors.onSurface else colors.onPrimary
  val heading =
      if (highlighted) {
        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
      } else MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 36.sp)
  val status =
      if (vote.parentVoteId != null) stringResource(Res.string.vote_revote_round, vote.round)
      else stringResource(Res.string.votes_live_vote)
  Surface(
      modifier = modifier.fillMaxWidth(),
      shape = if (highlighted) MaterialTheme.shapes.medium else RoundedCornerShape(22.dp),
      color = if (highlighted) colors.primaryContainer else colors.primary,
      contentColor = foreground,
      border = if (highlighted) BorderStroke(1.dp, colors.primary) else null,
  ) {
    Column(
        Modifier.padding(
            horizontal = if (highlighted) Spacing.cardPadding else Spacing.screenPadding,
            vertical = if (highlighted) Spacing.medium else 18.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (highlighted) {
        Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
          Text(
              status,
              modifier = Modifier.padding(horizontal = Spacing.small, vertical = 3.dp),
              style = MaterialTheme.typography.labelSmall,
          )
        }
      } else {
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
      }
      if (details == null) Text(vote.question, style = heading) else details()
      vote.options.forEach { option ->
        OptionWithVoters(vote, option, summary?.optionByVoter) {
          LiveVoteOption(vote.uid, option, summary)
        }
      }
      FlowRow(
          modifier = Modifier.padding(top = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(Spacing.small),
          verticalArrangement = Arrangement.spacedBy(Spacing.small),
      ) {
        if (onClick != null)
            VoteCardPrimaryButton(
                onClick = onClick,
                containerColor = if (highlighted) colors.primary else colors.onPrimary,
                contentColor = if (highlighted) colors.onPrimary else colors.primary,
                modifier = Modifier.testTag(C.Tag.voteAction(vote.uid)),
            ) {
              Text(
                  stringResource(
                      when {
                        !canVote -> Res.string.vote_view
                        summary?.hasPersistedBallot == true -> Res.string.votes_change_vote
                        else -> Res.string.votes_cast_vote
                      }
                  ),
                  style = VoteCardButtonText,
              )
            }
        if (summary?.isCreator == true && onCloseVote != null) {
          Button(
              onClick = onCloseVote,
              modifier = Modifier.heightIn(min = 48.dp).testTag(C.Tag.closeVote(vote.uid)),
              shape = CircleShape,
              contentPadding = VoteCardButtonPadding,
              colors =
                  ButtonDefaults.buttonColors(
                      containerColor = foreground.copy(alpha = VoteCardAccentAlpha),
                      contentColor = foreground,
                  ),
          ) {
            Text(stringResource(Res.string.vote_close), style = VoteCardButtonText)
          }
        }
      }
    }
  }
}

/** Shared primary action styling for live votes and unresolved tie cards. */
@Composable
fun VoteCardPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.onPrimary,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable RowScope.() -> Unit,
) {
  PrimaryButton(
      onClick = onClick,
      modifier = modifier.heightIn(min = 48.dp),
      shape = CircleShape,
      contentPadding = VoteCardButtonPadding,
      colors = ButtonDefaults.buttonColors(containerColor, contentColor),
  ) {
    CompositionLocalProvider(LocalTextStyle provides VoteCardButtonText) { content() }
  }
}

/**
 * How strongly a secondary button or a leading option is set off from the card. Slightly less than
 * Figma's 16%, which leaves the dark theme's text on it below 4.5:1.
 */
const val VoteCardAccentAlpha = 0.12f

/** Figma pill buttons on a vote card: 14dp by 8dp around 12sp semibold text. */
private val VoteCardButtonPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
val VoteCardButtonText
  @Composable get() = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)

/** An option with its live count and share. Until the ballots have loaded there is no count. */
@Composable
private fun LiveVoteOption(voteId: String, option: VoteOption, summary: LiveVoteSummary?) {
  val count = summary?.let { it.counts[option.uid] ?: 0 }
  Column(
      Modifier.padding(vertical = Spacing.extraSmall),
      verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
      Text(
          if (summary?.currentUserOptionId == option.uid)
              stringResource(Res.string.vote_option_yours, option.name)
          else option.name,
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.bodyMedium,
      )
      Text(
          if (count == null) stringResource(Res.string.vote_result_pending_count)
          else pluralStringResource(Res.plurals.vote_count, count, count),
          modifier = Modifier.testTag(C.Tag.voteCount(voteId, option.uid)),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
      )
    }
    if (count != null) VoteBar(voteId, option.uid, count, summary.counts.values.sum())
  }
}

/**
 * Compact S30 decided row: the winner, the question it answers and the turnout. Full option counts
 * remain available by opening the vote.
 */
@Composable
private fun ClosedVoteRow(
    vote: Vote,
    result: VoteResult,
    memberIds: Set<String>?,
    onClick: (() -> Unit)?,
    modifier: Modifier,
) {
  val winnerId = vote.resolvedOptionId ?: result.winningOptionIds.singleOrNull()
  val winner = vote.options.firstOrNull { it.uid == winnerId }
  val winnerName = winner?.let {
    if (result.currentUserOptionId == winnerId)
        stringResource(Res.string.vote_option_yours, it.name)
    else it.name
  }
  Surface(
      modifier =
          modifier
              .fillMaxWidth()
              .testTag(C.Tag.decidedVote(vote.uid))
              .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
      color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
        Modifier.heightIn(min = 48.dp).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
          modifier = Modifier.size(40.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
              TripIcons.FilledCheck,
              contentDescription = null,
              modifier = Modifier.size(20.dp).testTag(C.Tag.decidedCheck(vote.uid)),
          )
        }
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(winnerName ?: vote.question, style = MaterialTheme.typography.titleSmall)
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodySmall,
            LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
          if (winnerName != null) Text(vote.question)
          voteTurnout(result, memberIds)?.let {
            Text(stringResource(Res.string.vote_decided_turnout, it.voted, it.members))
          }
        }
      }
      val count = winner?.let { result.counts[it.uid] }
      Text(
          voteDecisionLabel(vote, result)
              ?: if (count == null) stringResource(Res.string.vote_result_pending_count)
              else pluralStringResource(Res.plurals.vote_count, count, count),
          modifier = Modifier.testTag(C.Tag.decidedVoteCount(vote.uid)),
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
