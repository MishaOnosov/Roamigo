// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** A field of the new-trip form that shows its value and opens a step of its own. */
@Composable
internal fun PlanTripField(
    icon: ImageVector,
    text: String,
    clickLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    highlighted: Boolean = false,
) {
  val colors = MaterialTheme.colorScheme
  val content = if (highlighted) colors.primary else colors.onSurfaceVariant
  Row(
      modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.extraSmall)
          .background(colors.surfaceVariant)
          .then(
              if (highlighted)
                  Modifier.border(2.dp, colors.primary, MaterialTheme.shapes.extraSmall)
              else Modifier
          )
          .clickable(
              enabled = enabled,
              onClickLabel = clickLabel,
              role = Role.Button,
              onClick = onClick,
          )
          .semantics { description?.let { contentDescription = it } }
          .heightIn(min = 48.dp)
          .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
        icon,
        contentDescription = null,
        tint = content,
        modifier = Modifier.size(20.dp),
    )
    Text(text, color = content, style = MaterialTheme.typography.bodyLarge)
  }
}
