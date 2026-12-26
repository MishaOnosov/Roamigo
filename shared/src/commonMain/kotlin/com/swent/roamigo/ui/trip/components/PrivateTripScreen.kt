// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.components

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_private_back
import com.swent.roamigo.shared.resources.trip_private_description
import com.swent.roamigo.shared.resources.trip_private_members_only
import com.swent.roamigo.shared.resources.trip_private_members_only_detail
import com.swent.roamigo.shared.resources.trip_private_title
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.theme.Spacing

/**
 * Shown instead of a trip the signed-in user is not a member of. It takes nothing of the trip, so
 * it cannot reveal its name.
 */
@Composable
fun PrivateTripScreen(onBackToTrips: () -> Unit, modifier: Modifier = Modifier) {
  BoxWithConstraints(
      modifier.fillMaxSize().safeDrawingPadding().testTag(C.Tag.trip_private_screen)
  ) {
    // The button sits at the bottom, and scrolls with the text when they do not both fit.
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .heightIn(min = maxHeight)
            .padding(horizontal = Spacing.screenPadding)
            .padding(top = 20.dp, bottom = Spacing.large),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
          Modifier.padding(bottom = Spacing.large),
          verticalArrangement = Arrangement.spacedBy(Spacing.large),
      ) {
        Text(
            stringResource(Res.string.trip_private_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            stringResource(Res.string.trip_private_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MembersOnlyCard()
      }
      TripActionButton(
          onClick = onBackToTrips,
          modifier = Modifier.testTag(C.Tag.trip_private_back),
      ) {
        Text(stringResource(Res.string.trip_private_back))
      }
    }
  }
}

@Composable
private fun MembersOnlyCard() {
  Surface(
      Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Row(
        Modifier.padding(Spacing.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
          Modifier.size(44.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(TripIcons.OutlinedLock, contentDescription = null, Modifier.size(22.dp))
        }
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(Res.string.trip_private_members_only),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            stringResource(Res.string.trip_private_members_only_detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
