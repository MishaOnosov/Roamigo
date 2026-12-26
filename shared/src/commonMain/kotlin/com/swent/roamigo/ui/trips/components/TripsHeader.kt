package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.trips_greeting
import com.swent.roamigo.shared.resources.trips_open_profile
import com.swent.roamigo.shared.resources.trips_title
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.image.RemoteImage
import org.jetbrains.compose.resources.stringResource

/**
 * Displays the Trips Home title and profile shortcut.
 *
 * @param todayLabel today's date, or blank when the main trip card already says how soon it is.
 * @param onPhoto whether the header is drawn over a photo, which needs light text.
 */
@Composable
fun TripsHeader(
    greeting: String,
    todayLabel: String,
    userName: String,
    userInitial: String,
    photoUrl: String? = null,
    onProfileClick: () -> Unit,
    onPhoto: Boolean = false,
) {
  val strong = if (onPhoto) PhotoTextColor else MaterialTheme.colorScheme.onBackground
  val muted = if (onPhoto) PhotoTextColor else MaterialTheme.colorScheme.onSurfaceVariant
  Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      if (greeting.isNotBlank() && userName.isNotBlank()) {
        Text(
            text =
                stringResource(
                    Res.string.trips_greeting,
                    greeting,
                    userName,
                ),
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
        )

        Spacer(modifier = Modifier.height(2.dp))
      }

      Text(
          text = stringResource(Res.string.trips_title),
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.Bold,
          color = strong,
      )

      if (todayLabel.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = todayLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
            modifier = Modifier.testTag(C.Tag.trips_today),
        )
      }
    }

    if (userInitial.isNotBlank()) {
      val openProfileLabel = stringResource(Res.string.trips_open_profile)
      Surface(
          onClick = onProfileClick,
          modifier =
              Modifier.size(40.dp).markNotImplemented(onProfileClick).semantics {
                testTag = C.Tag.trips_profile_avatar
                contentDescription = openProfileLabel
              },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
              text = userInitial,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondary,
          )
          if (!photoUrl.isNullOrBlank()) {
            RemoteImage(
                url = photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.fillMaxSize().clip(CircleShape).testTag(C.Tag.trips_profile_photo),
            )
          }
        }
      }
    }
  }
}
