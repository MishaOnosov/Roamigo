// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trips

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trips.components.MainTripCard
import com.swent.roamigo.ui.trips.components.PHOTO_TEXT_SCRIM_ALPHA
import com.swent.roamigo.ui.trips.components.PhotoTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The main trip card, the "Other trips" section and the header of the Trips home. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp")
class TripsHomeLayoutTest {
  @get:Rule val rule = createComposeRule()

  private val trip =
      MainTripUiModel(
          "main",
          "Lisbon & Porto",
          "12 – 19 Oct",
          8,
          14,
          listOf("A", "S", "M"),
          MainTripBadge.StartsIn(3),
          canInvite = true,
      )
  private val berlin = OtherTripUiModel("berlin", "Berlin weekend", "3 – 5 Nov", 2)

  private fun show(
      state: TripsUiState,
      fontScale: Float = 1f,
      onJoinClick: (() -> Unit)? = {},
      onExploredWorldClick: (() -> Unit)? = {},
  ) {
    rule.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
        RoamigoTheme {
          TripsScreen(
              state,
              onJoinClick = onJoinClick,
              onExploredWorldClick = onExploredWorldClick,
          )
        }
      }
    }
  }

  private fun contrast(a: Color, b: Color): Float {
    val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
  }

  @Test
  fun theScrimMakesTheTextReadableEvenOnAWhitePhoto() {
    val behindText = Color.Black.copy(alpha = PHOTO_TEXT_SCRIM_ALPHA).compositeOver(Color.White)

    assertTrue(contrast(PhotoTextColor, behindText) >= 4.5f)
  }

  @Test fun theTextOnTheMainCardIsReadableInTheLightScheme() = assertCardTextIsReadable()

  @Test
  @Config(qualifiers = "w411dp-h891dp-night")
  fun theTextOnTheMainCardIsReadableInTheDarkScheme() = assertCardTextIsReadable()

  /** Compares the colour of the texts with the pixels drawn beside them, in the card's padding. */
  private fun assertCardTextIsReadable() {
    rule.setContent { RoamigoTheme { MainTripCard(trip, null, null, {}, {}) } }
    val card = rule.onNodeWithTag(C.Tag.trips_main_trip_card)
    val pixels = card.captureToImage().toPixelMap()
    val cardTop = card.fetchSemanticsNode().boundsInRoot.top

    for (tag in listOf(C.Tag.trips_main_trip_name, C.Tag.trips_main_trip_dates)) {
      val node = rule.onNodeWithTag(tag, useUnmergedTree = true)
      val layouts = mutableListOf<TextLayoutResult>()
      node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
      val textColor = layouts.single().layoutInput.style.color
      val bounds = node.fetchSemanticsNode().boundsInRoot
      for (y in (bounds.top - cardTop).toInt()..(bounds.bottom - cardTop).toInt()) {
        for (x in listOf(8, pixels.width - 8)) {
          val ratio = contrast(textColor, pixels[x, y])
          assertTrue("$tag is $ratio:1 at $x,$y", ratio >= 4.5f)
        }
      }
    }
  }

  @Test
  fun theScrimDoesNotDimTheCountdownBadge() {
    var badgeColor = Color.Unspecified
    rule.setContent {
      RoamigoTheme {
        badgeColor = MaterialTheme.colorScheme.secondaryContainer
        MainTripCard(trip, null, null, {}, {})
      }
    }
    val pixels = rule.onNodeWithTag(C.Tag.trips_main_trip_card).captureToImage().toPixelMap()

    // Inside the badge, which starts 20 dp from both edges, and left of its text.
    assertEquals(badgeColor, pixels[24, 29])
  }

  @Test
  fun membersBeyondTheInitialsAreCounted() {
    show(TripsUiState(isLoading = false, mainTrip = trip.copy(memberCount = 5)))

    rule.onNodeWithTag(C.Tag.trips_member_avatars, useUnmergedTree = true).run {
      assertIsDisplayed()
      assertContentDescriptionEquals("5 travelers")
    }
  }

  @Test
  fun withoutKnownInitialsThereAreNoMemberCircles() {
    show(TripsUiState(isLoading = false, mainTrip = trip.copy(memberInitials = emptyList())))

    rule.onNodeWithTag(C.Tag.trips_member_avatars, useUnmergedTree = true).assertDoesNotExist()
  }

  private fun assertExploredWorldSays(explored: ExploredWorldUiModel, text: String) {
    var opened = 0
    show(
        TripsUiState(isLoading = false, mainTrip = trip, exploredWorld = explored),
        onExploredWorldClick = { opened++ },
    )
    rule.onNodeWithTag(C.Tag.trips_list).performScrollToNode(hasTestTag(C.Tag.trips_explored_world))
    rule.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
    rule.onNodeWithTag(C.Tag.trips_explored_world).performClick()

    assertEquals(1, opened)
  }

  @Test
  fun exploredWorldShowsCountriesAndTripsAndOpens() =
      assertExploredWorldSays(ExploredWorldUiModel(3, 7), "7 countries · 3 trips")

  @Test
  fun exploredWorldShowsOnlyTripsWhenACountryIsUnknown() =
      assertExploredWorldSays(ExploredWorldUiModel(1, null), "1 trip")

  @Test
  fun exploredWorldSaysWhenNothingWasVisitedYet() =
      assertExploredWorldSays(
          ExploredWorldUiModel(0, null),
          "No visited countries to display yet",
      )

  @Test
  fun exploredWorldIsHiddenWithoutADestinationToOpen() {
    show(
        TripsUiState(
            isLoading = false,
            mainTrip = trip,
            exploredWorld = ExploredWorldUiModel(3, 7),
        ),
        onExploredWorldClick = null,
    )

    rule.onNodeWithTag(C.Tag.trips_explored_world).assertDoesNotExist()
  }

  @Test
  fun aNewUserSeesOneEmptyStateWithTheJoinAction() {
    var joined = 0
    show(
        TripsUiState(isLoading = false, exploredWorld = ExploredWorldUiModel(0, null)),
        onJoinClick = { joined++ },
    )

    rule.onNodeWithTag(C.Tag.trips_explored_world).assertDoesNotExist()
    rule.onNodeWithTag(C.Tag.trips_join_button).performClick()
    assertEquals(1, joined)
  }

  @Test
  fun someoneWithOnlyCompletedTripsStillGetsTheExploredWorld() {
    show(TripsUiState(isLoading = false, exploredWorld = ExploredWorldUiModel(2, 1)))

    rule.onNodeWithText("1 country · 2 trips", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun theActionsMoveBelowTheHeadingWithLargeTextOnASmallScreen() {
    show(
        TripsUiState(isLoading = false, mainTrip = trip, otherTrips = listOf(berlin)),
        fontScale = 2f,
    )

    rule.onNodeWithTag(C.Tag.trips_new_trip_button).assertIsDisplayed()
    for (tag in listOf(C.Tag.trips_join_button, C.Tag.trips_history_button)) {
      rule.onNodeWithTag(C.Tag.trips_list).performScrollToNode(hasTestTag(tag))
      rule.onNodeWithTag(tag).assertIsDisplayed()
    }
    val heading = mutableListOf<TextLayoutResult>()
    rule.onNodeWithText("Other trips").performSemanticsAction(
        SemanticsActions.GetTextLayoutResult
    ) {
      it(heading)
    }
    assertEquals(1, heading.single().lineCount)
  }
}
