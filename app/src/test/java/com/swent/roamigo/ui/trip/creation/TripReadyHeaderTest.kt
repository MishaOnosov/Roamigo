// AI assistance was used for test development.
package com.swent.roamigo.ui.trip.creation

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.components.TripReadyHeader
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TripReadyHeaderTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun aTripWithoutAPhotoShowsAPlainBackgroundAndNotAnotherCity() {
    composeRule.setContent {
      RoamigoTheme { Box(Modifier.testTag("header")) { TripReadyHeader("12 – 19 Oct", null) } }
    }

    val image = composeRule.onNodeWithTag("header").captureToImage().asAndroidBitmap()
    // Above the text only a vertical gradient is drawn, so a row has one colour. A photo has many.
    val row = image.height / 4
    val reds = (0 until image.width).map { Color.red(image.getPixel(it, row)) }
    // Gradients are dithered, so neighbouring pixels may differ by a step or two.
    assertTrue("The row has several colours: $reds", reds.max() - reds.min() <= 3)
  }
}
