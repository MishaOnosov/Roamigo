// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.votes_heading_description
import com.swent.roamigo.shared.resources.votes_hint_show
import com.swent.roamigo.shared.resources.votes_open_count
import com.swent.roamigo.shared.resources.votes_title
import com.swent.roamigo.ui.trip.TripIcons
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Names the tab and counts its open votes.
 *
 * @param openCount the number of open votes, or null while it is not known.
 * @param onShowHint reopens the explanation of how voting works; null hides the button.
 */
@Composable
fun VotesHeading(
    openCount: Int?,
    onShowHint: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
  val count = openCount?.let { pluralStringResource(Res.plurals.votes_open_count, it, it) }
  val description =
      if (count == null) stringResource(Res.string.votes_title)
      else stringResource(Res.string.votes_heading_description, count)
  Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    // One description for both lines, which also sets the heading apart from the tab named Votes.
    Column(
        Modifier.weight(1f).testTag(C.Tag.votes_heading).clearAndSetSemantics {
          heading()
          contentDescription = description
        }
    ) {
      // Smaller than Figma's 28sp: the trip's own name already stands above the tabs at that size.
      Text(stringResource(Res.string.votes_title), style = MaterialTheme.typography.headlineSmall)
      if (count != null)
          Text(
              count,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
    }
    if (onShowHint != null) {
      // Anyone who dismissed the hint can read it again.
      IconButton(onClick = onShowHint, modifier = Modifier.testTag(C.Tag.votes_hint_show)) {
        Icon(
            TripIcons.AutoMirroredOutlinedHelpOutline,
            contentDescription = stringResource(Res.string.votes_hint_show),
        )
      }
    }
  }
}
