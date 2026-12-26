package com.swent.roamigo.ui.trip.history.components

import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trip_history_back
import com.swent.roamigo.shared.resources.trip_history_count
import com.swent.roamigo.shared.resources.trip_history_title
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.markNotImplemented

/** Displays the back action, screen title, and completed-trip count when available. */
@Composable
fun TripHistoryHeader(
    onBackClick: () -> Unit,
    completedTripCount: Int?,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(
        onClick = onBackClick,
        modifier = Modifier.testTag(C.Tag.trip_history_back).markNotImplemented(onBackClick),
    ) {
      Icon(
          TripIcons.AutoMirroredFilledArrowBack,
          contentDescription = stringResource(Res.string.trip_history_back),
      )
    }

    Column {
      Text(
          text = stringResource(Res.string.trip_history_title),
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.Bold,
      )
      if (completedTripCount != null) {
        Text(
            text =
                pluralStringResource(
                    Res.plurals.trip_history_count,
                    completedTripCount,
                    completedTripCount,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
