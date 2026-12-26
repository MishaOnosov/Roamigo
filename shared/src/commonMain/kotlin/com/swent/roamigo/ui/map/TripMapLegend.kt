// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Names the two pins of a map: [filled] for the filled one and [outlined] for the outlined one,
 * drawn with the same [TripPin] as the markers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripMapLegend(
    filled: StringResource,
    outlined: StringResource,
    modifier: Modifier = Modifier,
) {
  Surface(
      modifier = modifier.testTag(C.Tag.trip_map_legend).semantics(mergeDescendants = true) {},
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = Spacing.extraSmall,
  ) {
    FlowRow(
        modifier = Modifier.padding(horizontal = Spacing.medium, vertical = LEGEND_PADDING),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      LegendEntry(filled, isOutlined = false)
      LegendEntry(outlined, isOutlined = true)
    }
  }
}

@Composable
private fun LegendEntry(label: StringResource, isOutlined: Boolean) {
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(LEGEND_PIN_GAP),
  ) {
    TripPin(isOutlined, Modifier.size(LEGEND_PIN_SIZE))
    Text(
        text = stringResource(label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
    )
  }
}

private val LEGEND_PADDING = 6.dp
private val LEGEND_PIN_GAP = 4.dp
private val LEGEND_PIN_SIZE = 18.dp
