// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.resources.C

/**
 * An option's share of the ballots cast so far. The count next to it says the same in words, so the
 * bar adds nothing to the semantics.
 *
 * The bar moves only when a ballot changes it. Compose scales the animation by the system's
 * animator duration, so it jumps to its place when the user has turned animations off.
 */
@Composable
internal fun VoteBar(
    voteId: String,
    optionId: String,
    count: Int,
    total: Int,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
  val share by animateFloatAsState(voteShare(count, total), label = "vote share")
  Box(
      modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape)
          .background(color.copy(alpha = 0.24f))
          .testTag(C.Tag.voteBar(voteId, optionId))
  ) {
    Box(
        Modifier.fillMaxWidth(share)
            .fillMaxHeight()
            .background(color, CircleShape)
            .testTag(C.Tag.voteBarFill(voteId, optionId))
    )
  }
}

/** The part of the [total] ballots that went to an option, or 0 while nobody has voted. */
internal fun voteShare(count: Int, total: Int): Float =
    if (total <= 0) 0f else (count.toFloat() / total).coerceIn(0f, 1f)

/** How many of a trip's members took part in a vote. */
internal data class VoteTurnout(val voted: Int, val members: Int)

/**
 * The turnout of a closed vote, or `null` when it cannot be told: the ballots or the members are
 * not confirmed, or somebody who voted has since left, so the members are not those who were asked.
 */
internal fun voteTurnout(result: VoteResult, memberIds: Set<String>?): VoteTurnout? {
  val voters = result.optionByVoter?.keys ?: return null
  if (memberIds.isNullOrEmpty() || !memberIds.containsAll(voters)) return null
  return VoteTurnout(voters.size, memberIds.size)
}
