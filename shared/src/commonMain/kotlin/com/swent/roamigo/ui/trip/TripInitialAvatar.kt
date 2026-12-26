// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.image.RemoteImage
import com.swent.roamigo.ui.theme.FriendAvatarBlue
import com.swent.roamigo.ui.theme.FriendAvatarGreen
import com.swent.roamigo.ui.theme.FriendAvatarRose
import com.swent.roamigo.ui.theme.Paper

private val defaultAvatarSize = 48.dp
private val compactAvatarSize = 40.dp
private val avatarBorderWidth = 2.dp
private val avatarInitialFontSize = 16.8.sp
private val friendAvatarColors = listOf(FriendAvatarBlue, FriendAvatarRose, FriendAvatarGreen)

/**
 * The initial of [displayName] on a colour picked from [userId], with the photo over it. The same
 * avatar as `InitialAvatar` of the friends screens, which are not in the shared module yet.
 */
@Composable
fun TripInitialAvatar(
    displayName: String,
    userId: String,
    profilePictureUrl: String? = null,
    size: Dp? = null,
    compact: Boolean = false,
) {
  val initial = displayName.trim().firstOrNull()?.uppercase() ?: "?"
  val avatarColor = friendAvatarColors[(userId.hashCode() ushr 2) % friendAvatarColors.size]
  val border =
      if (compact)
          Modifier.border(avatarBorderWidth, MaterialTheme.colorScheme.surface, CircleShape)
      else Modifier
  Box(
      modifier =
          Modifier.size(size ?: if (compact) compactAvatarSize else defaultAvatarSize)
              .background(color = avatarColor, shape = CircleShape)
              .then(border)
              .testTag(C.Tag.friends_avatar_prefix + userId),
      contentAlignment = Alignment.Center,
  ) {
    Text(
        text = initial,
        style =
            if (compact)
                MaterialTheme.typography.titleMedium.copy(
                    fontSize = avatarInitialFontSize,
                    fontWeight = FontWeight.Bold,
                )
            else MaterialTheme.typography.titleMedium,
        color = Paper,
    )
    if (profilePictureUrl != null) {
      RemoteImage(
          url = profilePictureUrl,
          contentDescription = null,
          modifier =
              Modifier.matchParentSize()
                  .clip(CircleShape)
                  .testTag(C.Tag.friends_photo_prefix + userId),
      )
    }
  }
}
