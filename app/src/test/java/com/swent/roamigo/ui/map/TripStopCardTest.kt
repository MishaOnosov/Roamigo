// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// British English gives a fixed day format and a 24-hour clock.
@Config(qualifiers = "en-rGB")
@RunWith(AndroidJUnit4::class)
class TripStopCardTest {
  @get:Rule val composeRule = createComposeRule()

  private var closed = 0

  private fun show(marker: TripMarkerUiState) {
    composeRule.setContent {
      RoamigoTheme { TripStopCard(marker = marker, onClose = { closed++ }) }
    }
  }

  @Test
  fun aSuggestionShowsItsPlaceProposedTimeAndDescription() {
    show(marker(TripMarkerKind.SUGGESTION, description = "Best pastries in town"))

    composeRule.onNodeWithText("Suggested").assertIsDisplayed()
    composeRule.onNodeWithText("Pastry tasting").assertIsDisplayed()
    composeRule.onNodeWithText("Belém").assertIsDisplayed()
    composeRule.onNodeWithText("Proposed for Sat, 12 Dec · 17:30").assertIsDisplayed()
    composeRule.onNodeWithText("Best pastries in town").assertIsDisplayed()
  }

  @Test
  fun aSuggestionWithoutProposedTimeShowsNoTime() {
    show(marker(TripMarkerKind.SUGGESTION, start = null))

    composeRule.onNodeWithText("Suggested").assertIsDisplayed()
    composeRule.onAllNodesWithText("Proposed", substring = true).assertCountEquals(0)
  }

  @Test
  fun anAcceptedActivityShowsItsTimeAsPlanned() {
    show(marker(TripMarkerKind.ACTIVITY))

    composeRule.onNodeWithText("Sat, 12 Dec · 17:30").assertIsDisplayed()
    composeRule.onAllNodesWithText("Suggested").assertCountEquals(0)
    composeRule.onAllNodesWithText("Proposed", substring = true).assertCountEquals(0)
  }

  @Test
  fun anActivityEndingTheSameDayShowsItsEndTime() {
    show(marker(TripMarkerKind.ACTIVITY, end = LocalDateTime.of(2026, 12, 12, 19, 0)))

    composeRule.onNodeWithText("Sat, 12 Dec · 17:30–19:00").assertIsDisplayed()
  }

  @Test
  fun anActivityEndingAnotherDayShowsItsEndDay() {
    show(marker(TripMarkerKind.ACTIVITY, end = LocalDateTime.of(2026, 12, 13, 10, 0)))

    composeRule.onNodeWithText("Sat, 12 Dec · 17:30 – Sun, 13 Dec · 10:00").assertIsDisplayed()
  }

  @Test
  fun aSuggestionProposesItsWholeTimeSpan() {
    show(marker(TripMarkerKind.SUGGESTION, end = LocalDateTime.of(2026, 12, 12, 19, 0)))

    composeRule.onNodeWithText("Proposed for Sat, 12 Dec · 17:30–19:00").assertIsDisplayed()
  }

  @Test
  fun aBlankDescriptionAddsNoEmptyLine() {
    show(marker(TripMarkerKind.SUGGESTION, description = BLANK_DESCRIPTION))

    composeRule.onNodeWithText("Pastry tasting").assertIsDisplayed()
    composeRule.onAllNodes(hasText(BLANK_DESCRIPTION)).assertCountEquals(0)
  }

  @Test
  fun aPlaceNamedLikeTheActivityIsShownOnce() {
    show(marker(TripMarkerKind.ACTIVITY, locationName = "pastry tasting"))

    composeRule.onAllNodesWithText("Pastry tasting", ignoreCase = true).assertCountEquals(1)
  }

  @Test
  fun anAcceptedActivityIsLabelledAsPlanned() {
    show(marker(TripMarkerKind.ACTIVITY))

    composeRule.onNodeWithText("Planned").assertIsDisplayed()
  }

  @Test
  fun theCardIsAnnouncedByItsNameAndReadsItsDetailsAsOneElement() {
    show(marker(TripMarkerKind.SUGGESTION))

    composeRule
        .onNodeWithTag(C.Tag.trip_map_activity_popup)
        .assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle,
                "Selected place: Pastry tasting",
            )
        )
    composeRule
        .onNodeWithText("Pastry tasting")
        .assertTextEquals(
            "Suggested",
            "Pastry tasting",
            "Belém",
            "Proposed for Sat, 12 Dec · 17:30",
        )
  }

  @Test
  fun theCloseButtonIsNamedAndClosesTheCard() {
    show(marker(TripMarkerKind.ACTIVITY))

    composeRule.onNodeWithContentDescription("Close place details").performClick()

    composeRule.runOnIdle { assertEquals(1, closed) }
  }

  private fun marker(
      kind: TripMarkerKind,
      locationName: String = "Belém",
      start: LocalDateTime? = LocalDateTime.of(2026, 12, 12, 17, 30),
      end: LocalDateTime? = null,
      description: String? = null,
  ) =
      TripMarkerUiState(
          id = "marker",
          tripId = "trip",
          title = "Pastry tasting",
          locationName = locationName,
          latitude = 38.7,
          longitude = -9.2,
          snippet = description,
          kind = kind,
          start = start,
          end = end,
      )

  private companion object {
    const val BLANK_DESCRIPTION = "   "
  }
}
