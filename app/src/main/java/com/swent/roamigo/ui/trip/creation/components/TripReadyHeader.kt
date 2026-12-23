// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.swent.roamigo.R
import com.swent.roamigo.ui.components.PhotoCreditsDialog
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.trip.creation.TripReadyTestTags

private const val HEADER_SCREEN_SHARE = 0.4f

/**
 * The header of the trip-ready screen: the destination photo, which can be tapped for its credits,
 * and the dates.
 */
@Composable
internal fun TripReadyHeader(dateSummary: String, photo: Bundle?) {
  var imageLoaded by remember(photo?.getString("url")) { mutableStateOf(false) }
  var showPhotoCredits by remember { mutableStateOf(false) }

  // A short screen keeps room for what comes below; large text may still make the header taller.
  val windowHeight = LocalWindowInfo.current.containerSize.height
  val height = with(LocalDensity.current) { (windowHeight * HEADER_SCREEN_SHARE).toDp() }
  Box(Modifier.fillMaxWidth().heightIn(min = height.coerceAtMost(330.dp))) {
    AsyncImage(
        model = photo?.getString("url"),
        contentDescription = null,
        // Never another city's photo. White text is drawn on it, so it is dark in both themes.
        placeholder = ColorPainter(Lagoon),
        error = ColorPainter(Lagoon),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
        onSuccess = { imageLoaded = photo != null },
        onError = { imageLoaded = false },
    )
    Box(
        Modifier.matchParentSize()
            .background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
            )
    )
    Column(
        Modifier.align(Alignment.BottomStart)
            .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
          Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
      ) {
        Icon(
            Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
      }
      Text(
          stringResource(R.string.trip_ready_title),
          modifier = Modifier.semantics { testTag = TripReadyTestTags.TITLE },
          color = Color.White,
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
          fontWeight = FontWeight.Bold,
      )
      Text(
          dateSummary,
          color = Color.White,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
          fontWeight = FontWeight.Medium,
      )
    }
    if (imageLoaded && photo != null)
        TextButton(
            onClick = { showPhotoCredits = true },
            modifier =
                Modifier.align(Alignment.TopEnd).semantics {
                  testTag = TripReadyTestTags.PHOTO_CREDITS
                },
        ) {
          Text(stringResource(R.string.trip_ready_photo_credit), color = Color.White)
        }
  }
  if (showPhotoCredits && photo != null) {
    PhotoCreditsDialog(
        title = photo.getString("title"),
        creator = photo.getString("creator"),
        credit = photo.getString("credit"),
        license = photo.getString("license").orEmpty(),
        sourceUrl = photo.getString("source"),
        licenseUrl = photo.getString("licenseUrl"),
        onDismiss = { showPhotoCredits = false },
    )
  }
}
