// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The states of the world map screen, over Mapbox's static placeholder. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class TripOverviewMapScreenStateTest {
  @get:Rule val composeRule = createComposeRule()

  private val marker =
      TripMarkerUiState(
          id = "m",
          tripId = "trip-a",
          title = "Winter break",
          locationName = "Paris",
          latitude = 48.85,
          longitude = 2.35,
          startDate = LocalDate(2026, 12, 28),
          endDate = LocalDate(2027, 1, 3),
      )
  private val state = mutableStateOf(TripOverviewMapUiState())
  private val selected = mutableListOf<String>()
  private val opened = mutableListOf<String>()
  private var closed = 0
  private var retries = 0

  private fun show(initial: TripOverviewMapUiState, fontScale: Float = 1f) {
    state.value = initial
    composeRule.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(
          LocalInspectionMode provides true,
          LocalDensity provides Density(density.density, fontScale),
      ) {
        RoamigoTheme {
          TripOverviewMapScreen(
              uiState = state.value,
              onOpenTrip = { opened += it },
              onSelectTrip = { selected += it },
              onCloseTrip = { closed++ },
              onRetry = { retries++ },
              clock = ZonedClock.fixed(Instant.parse("2026-12-23T12:00:00Z"), TimeZone.UTC),
          )
        }
      }
    }
  }

  private val loaded = TripOverviewMapUiState(markers = listOf(marker), countryCount = 1)

  @Test
  fun theTitleCountsTripsAndCountries() {
    show(loaded)

    composeRule.onNodeWithText("Your world").assertIsDisplayed()
    composeRule.onNodeWithText("1 trip, 1 country").assertIsDisplayed()
  }

  @Test
  fun theTitleLeavesOutCountriesThatAreNotKnown() {
    show(loaded.copy(countryCount = null))

    composeRule.onNodeWithText("1 trip").assertIsDisplayed()
  }

  @Test
  fun beingOfflineIsSaid() {
    show(loaded.copy(isOffline = true))

    composeRule.onNodeWithText("Offline, showing saved trips").assertIsDisplayed()
  }

  @Test
  fun loadingAndEmptyStatesHaveNoCountsOrPanel() {
    show(TripOverviewMapUiState(isLoading = true))

    composeRule.onNodeWithText("Loading trip destinations…").assertIsDisplayed()
    composeRule.onNodeWithText("0 trips").assertDoesNotExist()

    composeRule.runOnIdle { state.value = TripOverviewMapUiState() }

    composeRule.onNodeWithText("No trip destinations yet").assertIsDisplayed()
    composeRule.onNodeWithTag(WorldMapTestTags.TRIP_LIST).assertDoesNotExist()
    composeRule.onNodeWithTag(WorldMapTestTags.SHOW_ALL).assertDoesNotExist()
  }

  @Test
  fun anErrorCanBeRetried() {
    show(TripOverviewMapUiState(errorMessage = "Backend unavailable"))

    composeRule.onNodeWithText("Retry").performClick()

    assertEquals(1, retries)
  }

  @Test
  fun choosingACardAsksForThatTrip() {
    show(loaded)

    composeRule.onNodeWithTag(C.Tag.trip_overview_row_prefix + "trip-a").performClick()

    assertEquals(listOf("trip-a"), selected)
  }

  @Test
  fun theSelectedCardShowsDatesAndOpensOrCloses() {
    show(loaded.copy(selectedTripId = "trip-a"))

    composeRule.onNodeWithTag(WorldMapTestTags.TRIP_LIST).assertDoesNotExist()
    composeRule.onNodeWithText("28 Dec 2026 – 3 Jan 2027, 7 days").assertIsDisplayed()
    composeRule.onNodeWithText("Upcoming, in 5 days").assertIsDisplayed()
    composeRule.onNodeWithTag(WorldMapTestTags.OPEN_TRIP).performClick()
    composeRule.onNodeWithTag(WorldMapTestTags.CLOSE).performClick()

    assertEquals(listOf("trip-a"), opened)
    assertEquals(1, closed)
  }

  @Test
  fun tripsThatShareACityAreListedOnTheirOwn() {
    val again = marker.copy(tripId = "trip-b", title = "Spring break")
    val elsewhere = marker.copy(tripId = "trip-c", title = "Japan", longitude = 139.0)
    show(
        TripOverviewMapUiState(
            markers = listOf(marker, again, elsewhere),
            groupTripIds = listOf("trip-a", "trip-b"),
        )
    )

    composeRule.onNodeWithText("2 trips near Paris").assertIsDisplayed()
    composeRule.onNodeWithText("Japan").assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.trip_overview_row_prefix + "trip-a").performClick()

    assertEquals(listOf("trip-a"), selected)
    composeRule.onNodeWithTag(WorldMapTestTags.ALL_TRIPS).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun openTripStaysInReachOnASmallScreenWithLargeText() {
    show(loaded.copy(selectedTripId = "trip-a"), fontScale = 2f)

    composeRule.onNodeWithTag(WorldMapTestTags.OPEN_TRIP).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-land")
  fun landscapeShowsTheListAndThenTheCardBesideTheMap() {
    show(loaded, fontScale = 2f)

    composeRule.onNodeWithTag(WorldMapTestTags.TRIP_LIST).assertIsDisplayed()

    composeRule.runOnIdle { state.value = loaded.copy(selectedTripId = "trip-a") }

    composeRule.onNodeWithTag(WorldMapTestTags.OPEN_TRIP).assertIsDisplayed()
  }
}
