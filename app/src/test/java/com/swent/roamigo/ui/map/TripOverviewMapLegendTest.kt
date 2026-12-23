// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The legend of the map of all trips, over Mapbox's static placeholder. */
@RunWith(AndroidJUnit4::class)
class TripOverviewMapLegendTest {
  @get:Rule val composeRule = createComposeRule()

  private val today = LocalDate.of(2026, 12, 6)
  private val past = marker("past", today.minusDays(1))
  private val endingToday = marker("ending", today)
  private val undated = marker("undated", null)

  @Test
  fun pastAndUpcomingTripsShowTheLegend() {
    show(past, endingToday)

    composeRule
        .onNodeWithTag(C.Tag.trip_map_legend)
        .assertIsDisplayed()
        .assertTextEquals("Upcoming", "Past")
  }

  @Test
  fun onlyPastTripsShowNoLegend() {
    show(past)

    composeRule.onNodeWithTag(C.Tag.trip_map_legend).assertDoesNotExist()
  }

  @Test
  fun tripsThatHaveNotEndedShowNoLegend() {
    show(endingToday, undated)

    composeRule.onNodeWithTag(C.Tag.trip_map_legend).assertDoesNotExist()
  }

  private fun show(vararg markers: TripMarkerUiState) {
    composeRule.setContent {
      CompositionLocalProvider(LocalInspectionMode provides true) {
        RoamigoTheme {
          TripOverviewMapScreen(
              uiState = TripOverviewMapUiState(markers = markers.toList()),
              onMarkerClick = {},
              clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC),
          )
        }
      }
    }
  }

  private fun marker(id: String, end: LocalDate?) =
      TripMarkerUiState(
          id = id,
          tripId = id,
          title = id,
          locationName = id,
          latitude = 0.0,
          longitude = 0.0,
          startDate = end?.minusDays(5),
          endDate = end,
      )
}
