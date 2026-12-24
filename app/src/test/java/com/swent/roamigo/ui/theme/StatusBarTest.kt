// AI assistance was used for implementation support.
package com.swent.roamigo.ui.theme

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.ui.trip.creation.components.photoShadeStops
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatusBarTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val darkIcons
    get() = composeRule.runOnIdle {
      val window = composeRule.activity.window
      WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

  @Test
  fun theIconsStayLightWhileAnyPhotoIsOnShow() {
    var first by mutableStateOf(true)
    var second by mutableStateOf(false)
    composeRule.setContent {
      if (first) LightStatusBarContent()
      if (second) LightStatusBarContent()
    }

    // A transition: the next screen appears before the one left behind is gone.
    composeRule.runOnIdle { second = true }
    composeRule.runOnIdle { first = false }
    assertFalse(darkIcons)

    composeRule.runOnIdle { second = false }
    assertTrue(darkIcons)
  }

  @Test
  fun whiteTextOnThePhotoShadeIsReadableOverAWhitePhoto() {
    for (stop in photoShadeStops) {
      val behind = stop.compositeOver(Color.White)
      val contrast = 1.05f / (behind.luminance() + 0.05f)
      assertTrue("$stop gives $contrast", contrast >= 4.5f)
    }
  }
}
