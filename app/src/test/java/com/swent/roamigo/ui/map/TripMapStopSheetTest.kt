// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.google.firebase.Timestamp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Where [TripMapScreen] puts the card of the selected stop, the legend and the sharing button on
 * screens of different sizes. The map is Mapbox's static placeholder, as in
 * [TripMapScreenOverlayTest]; [TripMapOrnamentsTest] checks the logo and ornaments on a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w900dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TripMapStopSheetTest {
  @get:Rule val composeRule = createComposeRule()

  private val planned =
      TripMarkerUiState(
          id = "planned",
          tripId = "trip",
          title = "Explore LX Factory",
          locationName = "LX Factory",
          latitude = 38.7034,
          longitude = -9.1787,
          snippet = "Meet at the main gate",
          kind = TripMarkerKind.ACTIVITY,
          start = LocalDateTime(2026, 12, 12, 17, 30),
      )
  private val suggested =
      planned.copy(id = "suggested", title = "Visit Belém", kind = TripMarkerKind.SUGGESTION)
  private val state = mutableStateOf(loaded(listOf(planned, suggested)))
  private var closed = 0
  private var turnedOn = 0
  private val routes = mutableListOf<TripMarkerUiState>()

  @Test
  fun theMapFillsTheScreenDownToTheSharingButton() {
    show(PHONE)

    val map = bounds(C.Tag.trip_map_map)
    assertEquals(0.dp, map.left)
    assertEquals(0.dp, map.top)
    assertEquals(PHONE.width, map.right)
    assertTrue(map.bottom <= bounds(C.Tag.trip_map_sharing_button).top)
  }

  @Test
  fun selectingAStopOpensItsCardBetweenTheMapAndTheSharingButton() {
    show(PHONE)
    composeRule.onNodeWithTag(C.Tag.trip_map_activity_popup).assertDoesNotExist()

    select(planned)

    val card = bounds(C.Tag.trip_map_activity_popup)
    assertEquals(card.top, bounds(C.Tag.trip_map_map).bottom)
    assertTrue(card.bottom <= bounds(C.Tag.trip_map_sharing_button).top)

    composeRule.onNodeWithTag(C.Tag.trip_map_activity_directions).performClick()
    composeRule.onNodeWithTag(C.Tag.trip_map_sharing_button).performClick()
    composeRule.onNodeWithTag(C.Tag.trip_map_stop_close).performClick()
    composeRule.runOnIdle {
      assertEquals(listOf(planned), routes)
      assertEquals(1, turnedOn)
      assertEquals(1, closed)
    }
  }

  @Test
  fun aReadOnlyMapStillOffersTheRoute() {
    show(PHONE, readOnly = true)
    assertEquals(PHONE.height, bounds(C.Tag.trip_map_map).bottom)

    select(planned)

    composeRule.onNodeWithTag(C.Tag.trip_map_sharing_button).assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.trip_map_activity_directions).performClick()
    composeRule.runOnIdle { assertEquals(listOf(planned), routes) }
  }

  @Test
  fun aSmallScreenWithLargeTextKeepsTheActionsReachable() {
    show(SMALL_PHONE, fontScale = 2f)
    select(planned)

    assertActionsReachable(SMALL_PHONE)
    // Enough of the map is left for the sharing chip.
    assertTrue(bounds(C.Tag.trip_map_map).height >= 100.dp)
  }

  @Test
  fun landscapeOpensTheCardBesideTheMap() {
    show(LANDSCAPE)
    select(planned)

    val map = bounds(C.Tag.trip_map_map)
    assertEquals(LANDSCAPE.height, map.height)
    assertEquals(map.right, bounds(C.Tag.trip_map_activity_popup).left)
    assertActionsReachable(LANDSCAPE)
  }

  @Test
  fun landscapeWithLargeTextKeepsTheActionsReachable() {
    show(LANDSCAPE, fontScale = 2f)
    select(planned)

    assertActionsReachable(LANDSCAPE)
  }

  @Test
  fun aMapTooShortAboveTheSharingButtonGoesBesideIt() {
    show(LANDSCAPE)

    assertEquals(LANDSCAPE.height, bounds(C.Tag.trip_map_map).height)
    assertTrue(bounds(C.Tag.trip_map_sharing_button).left >= bounds(C.Tag.trip_map_map).right)
  }

  @Test
  fun theLegendIsShownOnlyWhileBothKindsAreOnTheMap() {
    show(PHONE)
    composeRule
        .onNodeWithTag(C.Tag.trip_map_legend)
        .assertIsDisplayed()
        .assertTextEquals("Planned", "Suggested")

    composeRule.runOnIdle { state.value = loaded(listOf(planned)) }
    composeRule.onNodeWithTag(C.Tag.trip_map_legend).assertDoesNotExist()

    composeRule.runOnIdle { state.value = loaded(listOf(suggested)) }
    composeRule.onNodeWithTag(C.Tag.trip_map_legend).assertDoesNotExist()
  }

  @Test
  fun aShortMapLeavesTheLegendOut() {
    show(LANDSCAPE)

    composeRule.onNodeWithTag(C.Tag.trip_map_legend).assertDoesNotExist()
  }

  @Test
  fun aShortMapDropsTheNoPhotosPillWhileACardIsOpen() {
    state.value = state.value.copy(photosLoadState = PhotosLoadState.LOADED)
    show(SMALL_PHONE)
    composeRule.onNodeWithTag(C.Tag.trip_map_photos_empty).assertIsDisplayed()

    select(planned)

    composeRule.onNodeWithTag(C.Tag.trip_map_photos_empty).assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.trip_map_sharing_banner).assertIsDisplayed()
  }

  private fun assertActionsReachable(screen: DpSize) {
    composeRule
        .onNodeWithTag(C.Tag.trip_map_activity_directions)
        .also { if (screenFontScale >= 1.3f) it.performScrollTo() }
        .assertIsDisplayed()
        .performClick()
    composeRule.onNodeWithTag(C.Tag.trip_map_stop_close).assertIsDisplayed().performClick()
    composeRule.onNodeWithTag(C.Tag.trip_map_sharing_button).assertIsDisplayed().performClick()
    composeRule.runOnIdle {
      assertEquals(listOf(planned), routes)
      assertEquals(1, closed)
      assertEquals(1, turnedOn)
    }
    val button = bounds(C.Tag.trip_map_sharing_button)
    assertTrue(button.bottom <= screen.height && button.right <= screen.width)
  }

  private fun select(marker: TripMarkerUiState) {
    composeRule.runOnIdle { state.value = state.value.copy(selectedActivityId = marker.id) }
  }

  private var screenFontScale = 1f

  private fun show(screen: DpSize, fontScale: Float = 1f, readOnly: Boolean = false) {
    screenFontScale = fontScale
    composeRule.setContent {
      RoamigoTheme {
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalDensity provides Density(LocalDensity.current.density, fontScale),
        ) {
          Box(Modifier.size(screen)) {
            TripMapScreen(
                uiState = state.value,
                isSharing = false,
                onRetry = {},
                onRetryActivities = {},
                onTurnOnSharing = { turnedOn++ },
                onPauseSharing = {},
                onActivityPopupDismiss = { closed++ },
                onDirectionsClick = { routes += it },
                readOnly = readOnly,
            )
          }
        }
      }
    }
  }

  private fun bounds(tag: String): DpRect =
      composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

  private fun loaded(markers: List<TripMarkerUiState>) =
      TripMapUiState.Loaded(
          trip =
              Trip(
                  uid = "trip",
                  name = "Lisbon",
                  description = null,
                  destinations = listOf(TripLocation(38.7223, -9.1393, "Lisbon")),
                  startDate = Timestamp(0, 0),
                  endDate = Timestamp(0, 0),
                  flexibleDates = false,
                  travelMode = TravelMode.GROUP,
                  travelerCount = 1,
                  ownerId = "member",
                  memberIds = listOf("member"),
                  status = TripStatus.PLANNED,
                  createdAt = Timestamp(0, 0),
              ),
          viewport = TripMapViewport.Centered(38.7223, -9.1393),
          members = emptyMap(),
          activityMarkers = markers,
          activitiesLoadState = ActivitiesLoadState.LOADED,
          photosLoadState = PhotosLoadState.LOADING,
      )

  private companion object {
    val PHONE = DpSize(411.dp, 780.dp)
    // What the system bars and the trip header leave of a 320x480 dp phone, and of a 640x360 dp
    // one in landscape.
    val SMALL_PHONE = DpSize(320.dp, 330.dp)
    val LANDSCAPE = DpSize(640.dp, 135.dp)
  }
}
