// AI assistance was used for implementation support.
package com.swent.roamigo.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * How many screens on show have a dark photo behind the status bar. During a transition two screens
 * are on show at once, so none of them may restore what it found when it appeared.
 */
private var photosBehindStatusBar = 0

/** Whether the status bar icons should be dark, as the theme wants them without a photo. */
internal fun darkStatusBarIcons(darkTheme: Boolean): Boolean =
    !darkTheme && photosBehindStatusBar == 0

/** Keeps the status bar icons light while a dark photo is behind them. */
@Composable
internal fun LightStatusBarContent() {
  val view = LocalView.current
  val window = (view.context as? Activity)?.window ?: return
  val darkTheme = isSystemInDarkTheme()
  DisposableEffect(window, darkTheme) {
    val controller = WindowCompat.getInsetsController(window, view)
    photosBehindStatusBar++
    controller.isAppearanceLightStatusBars = false
    onDispose {
      photosBehindStatusBar--
      controller.isAppearanceLightStatusBars = darkStatusBarIcons(darkTheme)
    }
  }
}
