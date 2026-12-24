// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.ui.trip.creation.Tripmate

/** Test tags of the selected destinations and tripmates. */
internal object SelectedDestinationsTestTags {
  const val REMOVE_PREFIX = "selected_destination_remove_"
  const val REMOVE_TRIPMATE_PREFIX = "selected_tripmate_remove_"
  const val ADD_STOP = "selected_destination_add"

  /** The tag of the button that removes the destination [destinationId]. */
  fun removeFor(destinationId: String): String = "$REMOVE_PREFIX${destinationId.lowercase()}"

  /** The tag of the button that removes the friend [userId]. */
  fun removeTripmateFor(userId: String): String = "$REMOVE_TRIPMATE_PREFIX$userId"
}

/**
 * The destinations already chosen in route order, each with a button to remove it, and [onAddStop]
 * to look for another. Nothing is shown before the first choice.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectedDestinations(
    destinations: List<Destination>,
    onRemove: (Destination) -> Unit,
    onAddStop: () -> Unit,
) {
  if (destinations.isEmpty()) return
  FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    destinations.forEachIndexed { index, destination ->
      if (index > 0) Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
      RemovableChip(
          label = destination.name,
          description =
              stringResource(
                  R.string.destination_remove_description,
                  destination.name,
                  destination.countryName,
              ),
          tag = SelectedDestinationsTestTags.removeFor(destination.stableId),
          onRemove = { onRemove(destination) },
      )
    }
    ActionChip(
        label = stringResource(R.string.create_trip_add_stop),
        icon = Icons.Outlined.Add,
        container = MaterialTheme.colorScheme.surfaceVariant,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onAddStop,
        modifier = Modifier.semantics { testTag = SelectedDestinationsTestTags.ADD_STOP },
    )
  }
}

/** The friends already chosen, each with a button to leave them out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectedTripmates(tripmates: List<Tripmate>, onRemove: (Tripmate) -> Unit) {
  if (tripmates.isEmpty()) return
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    tripmates.forEach { tripmate ->
      RemovableChip(
          label = tripmate.name,
          description = stringResource(R.string.tripmate_remove_description, tripmate.name),
          tag = SelectedDestinationsTestTags.removeTripmateFor(tripmate.userId),
          onRemove = { onRemove(tripmate) },
      )
    }
  }
}

@Composable
private fun RemovableChip(
    label: String,
    description: String,
    tag: String,
    onRemove: () -> Unit,
) =
    ActionChip(
        label = label,
        icon = Icons.Outlined.Close,
        container = MaterialTheme.colorScheme.primary,
        content = MaterialTheme.colorScheme.onPrimary,
        onClick = onRemove,
        modifier =
            Modifier.semantics {
              contentDescription = description
              testTag = tag
            },
    )

@Composable
private fun ActionChip(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Row(
      modifier
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .background(container)
          .clickable(role = Role.Button, onClick = onClick)
          .heightIn(min = 30.dp)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
        label,
        color = content,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.weight(1f, fill = false),
    )
    Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
  }
}
