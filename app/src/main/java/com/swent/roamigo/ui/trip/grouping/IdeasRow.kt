// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.ui.theme.Spacing

/**
 * The places suggested for the trip and on no day yet, as a row of squares that scrolls sideways.
 * Shows nothing when there is none.
 */
@Composable
fun IdeasRow(
    ideas: List<PlaceSquareItem>,
    onIdeaClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onPhotoCredit: ((String) -> Unit)? = null,
) {
  if (ideas.isEmpty()) return
  val largeText = LocalDensity.current.fontScale > LARGE_FONT_SCALE
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
    FlowRow(
        Modifier.padding(horizontal = Spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      Text(
          stringResource(R.string.ideas_title),
          Modifier.align(Alignment.CenterVertically).semantics { heading() },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
      )
      Text(
          pluralStringResource(R.plurals.ideas_count, ideas.size, ideas.size),
          Modifier.align(Alignment.CenterVertically),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall,
      )
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      items(ideas, key = { it.id }) { idea ->
        PlaceSquare(
            idea,
            onClick = { onIdeaClick(idea.id) },
            modifier = Modifier.width(if (largeText) LARGE_IDEA_SIZE else IDEA_SIZE),
            onPhotoCredit = onPhotoCredit?.let { credit -> { credit(idea.id) } },
        )
      }
    }
  }
}

private const val LARGE_FONT_SCALE = 1.5f
private val IDEA_SIZE = 150.dp
private val LARGE_IDEA_SIZE = 240.dp
