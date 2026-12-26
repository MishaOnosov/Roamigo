// AI assistance was used for test development.
package com.swent.roamigo.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.time.plusSeconds
import com.swent.roamigo.model.weather.DailyForecast
import com.swent.roamigo.model.weather.WeatherCondition
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.heatmap.DottedWorldMap
import com.swent.roamigo.ui.trip.details.ForecastUiState
import com.swent.roamigo.ui.trip.details.TripForecastCard
import com.swent.roamigo.ui.trip.inviting.JoinTripScreen
import com.swent.roamigo.ui.trip.inviting.JoinTripUiState
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * In dark mode, what sits behind theme-coloured text must follow the theme: a fixed light fill
 * would leave light text on a light background.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "night")
class DarkModeSurfacesTest {
  @get:Rule val composeRule = createComposeRule()

  /** The colour just inside the left edge of the node, halfway down: its fill, clear of content. */
  private fun fillOf(tag: String): Int {
    val bitmap =
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).captureToImage().asAndroidBitmap()
    return bitmap.getPixel(4, bitmap.height / 2)
  }

  @Test
  fun theJoinScreenHasADarkBackground() {
    composeRule.setContent {
      RoamigoTheme {
        JoinTripScreen(JoinTripUiState.Invalid, onJoin = {}, onRetry = {}, onClose = {})
      }
    }

    assertEquals(DarkColorScheme.background.toArgb(), fillOf(C.Tag.join_screen))
  }

  @Test
  fun theWorldMapLegendSitsOnADarkCard() {
    composeRule.setContent { RoamigoTheme { DottedWorldMap(emptyMap(), Modifier.testTag("map")) } }

    assertEquals(DarkColorScheme.surfaceVariant.toArgb(), fillOf("map"))
  }

  @Test
  fun theSavedForecastNoticeSitsOnADarkFill() {
    val day = DailyForecast(LocalDate(2026, 12, 1), WeatherCondition.SUNNY, 16, 10, 5)
    val fetchedAt = Instant.parse("2026-11-23T08:00:00Z")
    composeRule.setContent {
      RoamigoTheme {
        TripForecastCard(
            ForecastUiState.Ready(listOf(day), fetchedAt, fromCache = true),
            city = "Lisbon",
            onRetry = {},
            now = fetchedAt.plusSeconds(7200),
        )
      }
    }

    assertEquals(
        DarkColorScheme.secondaryContainer.toArgb(),
        fillOf(C.Tag.weather_stale_notice),
    )
  }
}
