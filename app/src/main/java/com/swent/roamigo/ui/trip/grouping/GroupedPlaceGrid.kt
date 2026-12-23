// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.ui.theme.Spacing

/**
 * The [items] as tickable squares under a heading per category, or only the group of [selected].
 * Two columns on a phone held upright, more in landscape, and one with very large text.
 *
 * It scrolls by itself, so it needs a bounded height and must not be put in a vertical scroll.
 * [contentPadding] leaves room under a button that floats over the grid.
 */
@Composable
fun GroupedPlaceGrid(
    items: List<PlaceSquareItem>,
    selected: ActivityCategory?,
    tickedIds: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    onPhotoCredit: ((String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.screenPadding),
) {
  val largeText = LocalDensity.current.fontScale > LARGE_FONT_SCALE
  LazyVerticalGrid(
      columns = GridCells.Adaptive(if (largeText) MIN_LARGE_SQUARE else MIN_SQUARE),
      modifier = modifier,
      contentPadding = contentPadding,
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
      verticalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    for ((category, places) in groupByCategory(items, selected)) {
      item(key = "heading-${category.name}", span = { GridItemSpan(maxLineSpan) }) {
        Text(
            stringResource(category.labelRes),
            Modifier.padding(top = Spacing.small).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
        )
      }
      items(places, key = { "place-${it.id}" }) { place ->
        PlaceSquare(
            place,
            onClick = { onToggle(place.id) },
            ticked = place.id in tickedIds,
            onPhotoCredit = onPhotoCredit?.let { credit -> { credit(place.id) } },
        )
      }
    }
  }
}

private const val LARGE_FONT_SCALE = 1.5f
private val MIN_SQUARE = 140.dp
private val MIN_LARGE_SQUARE = 240.dp
