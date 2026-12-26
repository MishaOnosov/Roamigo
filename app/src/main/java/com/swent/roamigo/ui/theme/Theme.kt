// AI assistance was used for implementation support.
package com.swent.roamigo.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.swent.roamigo.ui.trips.LocalPhotoStatusBar

/** Applies the Roamigo colours, typography and shapes to [content]. */
@Composable
fun RoamigoTheme(content: @Composable () -> Unit) {
  val darkTheme = isSystemInDarkTheme()
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as Activity).window
      WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
          darkStatusBarIcons(darkTheme)
    }
  }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, shapes = Shapes) {
    CompositionLocalProvider(
        LocalPhotoStatusBar provides { LightStatusBarContent() },
        content = content,
    )
  }
}
