// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.R

/** Test tags of the trip-creation scaffold. */
internal object CreateTripScaffoldTestTags {
  const val PRIMARY_ACTION = "create_trip_primary_action"
  const val BACK = "create_trip_back"
  const val CLOSE = "create_trip_close"
}

/**
 * The frame of a step of the trip-creation flow: a top bar and a pinned primary action around
 * [content], which scrolls by itself so that both stay reachable on short screens.
 *
 * @param onBack Returns to the previous step; the button is hidden while it is null.
 * @param isBusy Shows progress in the primary action, which is then disabled.
 * @param message Says above the primary action why it did not work.
 */
@Composable
internal fun CreateTripScaffold(
    label: String,
    onClose: () -> Unit,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onBack: (() -> Unit)? = null,
    primaryActionEnabled: Boolean = true,
    navigationEnabled: Boolean = true,
    isBusy: Boolean = false,
    message: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Column(
      modifier =
          Modifier.fillMaxSize()
              .background(colors.background)
              .safeDrawingPadding()
              .imePadding()
              .padding(bottom = 20.dp),
  ) {
    // The buttons are 48dp targets around 36dp circles, so the bar is inset less than the content.
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
      if (onBack != null) {
        HeaderAction(
            label = stringResource(R.string.create_trip_back),
            icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            tag = CreateTripScaffoldTestTags.BACK,
            onClick = onBack,
            enabled = navigationEnabled,
        )
      }
      Text(
          label,
          style = MaterialTheme.typography.labelMedium,
          color = colors.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 6.dp),
      )
      HeaderAction(
          label = stringResource(R.string.close),
          icon = Icons.Outlined.Close,
          tag = CreateTripScaffoldTestTags.CLOSE,
          onClick = onClose,
          enabled = navigationEnabled,
      )
    }
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
        content = content,
    )
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (message != null) {
        Text(
            message,
            color = colors.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
      }
      PrimaryButton(
          onClick = onPrimaryAction,
          modifier =
              Modifier.fillMaxWidth().heightIn(min = 50.dp).semantics {
                testTag = CreateTripScaffoldTestTags.PRIMARY_ACTION
              },
          enabled = primaryActionEnabled && !isBusy,
          shape = MaterialTheme.shapes.extraSmall,
      ) {
        if (isBusy) {
          CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(8.dp))
        }
        Text(primaryActionLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

/** The heading of a step, placed inside its scrolling content. */
@Composable
internal fun CreateTripTitle(title: String, subtitle: String? = null) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
    if (subtitle != null) {
      Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun HeaderAction(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
  Box(
      modifier =
          Modifier.minimumInteractiveComponentSize()
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
              .semantics {
                contentDescription = label
                testTag = tag
              },
      contentAlignment = Alignment.Center,
  ) {
    Icon(
        icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(20.dp),
    )
  }
}
