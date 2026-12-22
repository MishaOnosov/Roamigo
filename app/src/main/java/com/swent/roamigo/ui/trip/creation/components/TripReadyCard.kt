// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.ui.components.markNotImplemented

/** A card of the trip-ready screen with a [title] and its [detail]. */
@Composable
internal fun TripReadyCard(
    title: String,
    detail: String,
    tag: String,
    onClick: (() -> Unit)?,
    icon: ImageVector? = null,
) {
  val actionModifier =
      onClick?.let {
        Modifier.markNotImplemented(it).clickable(role = Role.Button, onClick = it).semantics {
          testTag = "trip_ready_$tag"
        }
      } ?: Modifier
  Row(
      Modifier.fillMaxWidth()
          .then(actionModifier)
          .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
          .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (icon != null) {
      Box(
          Modifier.size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
      ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
      }
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
          title,
          Modifier.semantics { testTag = "trip_ready_${tag}_title" },
          style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
      )
      Text(
          detail,
          Modifier.semantics { testTag = "trip_ready_${tag}_detail" },
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
