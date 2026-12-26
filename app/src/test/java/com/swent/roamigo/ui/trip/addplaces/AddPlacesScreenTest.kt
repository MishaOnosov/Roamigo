// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.addplaces

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.ui.theme.RoamigoTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rUS-w320dp-h480dp")
class AddPlacesScreenTest {
  @get:Rule val composeRule = createComposeRule()

  private val day = LocalDate(2027, 3, 1)
  private val tile =
      PlaceTile("popular:Louvre", "Louvre", location = TripLocation(48.86, 2.33, "Louvre"))
  private val pick =
      PlacePick(tile.id, "id", tile.location!!, day, LocalTime(9, 0), status = PickStatus.FAILED)

  private fun show(state: AddPlacesUiState, edited: MutableList<PlacePick> = mutableListOf()) {
    composeRule.setContent {
      RoamigoTheme { AddPlacesScreen(state, {}, {}, {}, {}, { edited += it }, {}, {}, {}) }
    }
  }

  @Test
  fun nothingTickedLeavesNothingToAdd() {
    show(AddPlacesUiState(listOf(day), day, suggestions = listOf(tile)))

    composeRule.onNodeWithTag(AddPlacesTestTags.CONFIRM).assertIsDisplayed().assertIsNotEnabled()
  }

  @Test
  fun aRefusedPlaceSaysSoAndItsTimeCanStillBeChanged() {
    val edited = mutableListOf<PlacePick>()
    show(
        AddPlacesUiState(
            listOf(day),
            day,
            suggestions = listOf(tile),
            picks = listOf(pick),
            addFailed = true,
        ),
        edited,
    )

    composeRule
        .onNodeWithText("1 place could not be added. It stays ticked so you can try again.")
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(AddPlacesTestTags.GRID)
        .performScrollToNode(hasTestTag(AddPlacesTestTags.tile(tile.id)))
    composeRule.onNodeWithTag(AddPlacesTestTags.tile(tile.id)).assertIsOn()
    composeRule
        .onNodeWithTag(AddPlacesTestTags.GRID)
        .performScrollToNode(hasTestTag(AddPlacesTestTags.time(tile.id)))
    composeRule
        .onNodeWithTag(AddPlacesTestTags.time(tile.id))
        .assertTextContains("Not added", substring = true)
        .performClick()
    composeRule.onNodeWithTag(AddPlacesTestTags.CONFIRM).assertTextContains("Add 1 place")

    composeRule.runOnIdle { assertEquals(listOf(pick), edited) }
  }
}
