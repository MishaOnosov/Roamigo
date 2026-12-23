// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import android.app.Activity
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.swent.roamigo.R
import com.swent.roamigo.ui.components.PhotoCreditsDialog
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.trip.creation.TripReadyTestTags

/** Darkens a photo towards the bottom so that white text on it stays readable. */
internal val photoShade =
    Brush.verticalGradient(listOf(Color(0x4006171F), Color(0x6606171F), Color(0xE606171F)))

/** The frosted fill of controls drawn on a photo. */
internal val glass = Color.White.copy(alpha = 0.2f)

/**
 * A full-screen city photo with [topBar] over it and [content] below. The photo can be credited
 * from the button handed to [topBar]; without a photo the background is plain, never another city.
 */
@Composable
internal fun TripPhoto(
    photo: Bundle?,
    topBar: @Composable (credits: @Composable () -> Unit) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
  var imageLoaded by remember(photo?.getString("url")) { mutableStateOf(false) }
  var showPhotoCredits by remember { mutableStateOf(false) }
  Box(Modifier.fillMaxSize()) {
    AsyncImage(
        model = photo?.getString("url"),
        contentDescription = null,
        // White text is drawn on it, so it is dark in both themes.
        placeholder = ColorPainter(Lagoon),
        error = ColorPainter(Lagoon),
        fallback = ColorPainter(Lagoon),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        onSuccess = { imageLoaded = photo != null },
        onError = { imageLoaded = false },
    )
    Box(Modifier.fillMaxSize().background(photoShade))
    Column(
        Modifier.fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
      Row(
          Modifier.fillMaxWidth().padding(horizontal = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
      ) {
        topBar {
          if (imageLoaded && photo != null) {
            TextButton(
                onClick = { showPhotoCredits = true },
                modifier = Modifier.semantics { testTag = TripReadyTestTags.PHOTO_CREDITS },
            ) {
              Text(stringResource(R.string.trip_ready_photo_credit), color = Color.White)
            }
          } else {
            Spacer(Modifier.width(1.dp))
          }
        }
      }
      content()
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

/** A round button drawn over a photo, such as back or close. */
@Composable
internal fun PhotoAction(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    enabled: Boolean = true,
) {
  Box(
      Modifier.padding(4.dp)
          .size(48.dp)
          .clip(CircleShape)
          .background(tint.copy(alpha = 0.18f))
          .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
          .semantics {
            contentDescription = label
            testTag = tag
          },
      contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = null, tint = tint)
  }
}

/** The large pill button that moves the trip forward. */
@Composable
internal fun TripButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
) {
  Button(
      onClick = onClick,
      enabled = enabled && !busy,
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
      modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
  ) {
    if (busy) {
      CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
      Spacer(Modifier.width(8.dp))
    }
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
  }
}

/** Keeps the status bar icons light while a dark photo is behind them. */
@Composable
internal fun LightStatusBarContent() {
  val view = LocalView.current
  val window = (view.context as? Activity)?.window ?: return
  DisposableEffect(window) {
    val controller = WindowCompat.getInsetsController(window, view)
    val darkIcons = controller.isAppearanceLightStatusBars
    controller.isAppearanceLightStatusBars = false
    onDispose { controller.isAppearanceLightStatusBars = darkIcons }
  }
}
