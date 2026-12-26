// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.votes_suggest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing

/** The width both labels need on one line at the default font size. */
private val SideBySideWidth = 280.dp

/**
 * Starts a vote, or suggests a place when [onSuggestPlace] is given. The buttons are stacked when
 * their labels would not fit beside each other.
 */
@Composable
fun VotesActions(
    onCreateVote: () -> Unit,
    onSuggestPlace: (() -> Unit)?,
    modifier: Modifier = Modifier,
    createLabel: @Composable RowScope.() -> Unit,
) {
  if (onSuggestPlace == null) {
    TripActionButton(onClick = onCreateVote, modifier = modifier, content = createLabel)
    return
  }
  val suggest: @Composable (Modifier) -> Unit = { suggestModifier ->
    TripActionButton(
        onClick = onSuggestPlace,
        modifier = suggestModifier.testTag(C.Tag.votes_suggest),
        outlined = true,
    ) {
      Text(stringResource(Res.string.votes_suggest))
    }
  }
  BoxWithConstraints(modifier) {
    if (maxWidth >= SideBySideWidth * LocalDensity.current.fontScale) {
      Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        TripActionButton(onCreateVote, Modifier.weight(1f), content = createLabel)
        suggest(Modifier.width(IntrinsicSize.Max))
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        TripActionButton(onCreateVote, content = createLabel)
        suggest(Modifier)
      }
    }
  }
}
