// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.ui.theme.RoamigoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rUS-w390dp-h844dp")
class GroupedPlacesTest {
  @get:Rule val composeRule = createComposeRule()

  private val tower = PlaceSquareItem("tower", "Eiffel Tower", ActivityCategory.SIGHTS)
  private val church = PlaceSquareItem("church", "Notre-Dame", ActivityCategory.SIGHTS)
  private val orsay =
      PlaceSquareItem(
          "orsay",
          "Orsay",
          ActivityCategory.MUSEUMS,
          "Art museum",
          PlacePhoto("image", "source"),
      )
  private val places = listOf(orsay, tower, church)

  private fun showGrid(fontScale: Float = 1f, onPhotoCredit: ((String) -> Unit)? = null) {
    composeRule.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
        RoamigoTheme {
          var selected by remember { mutableStateOf<ActivityCategory?>(null) }
          var ticked by remember { mutableStateOf(emptySet<String>()) }
          Column {
            CategoryFilterChips(categoriesOf(places), selected, { selected = it })
            GroupedPlaceGrid(
                places,
                selected,
                ticked,
                { ticked = if (it in ticked) ticked - it else ticked + it },
                onPhotoCredit = onPhotoCredit,
            )
          }
        }
      }
    }
  }

  @Test
  fun groupsKeepTheOrderOfTheCategories() {
    assertEquals(
        listOf(
            ActivityCategory.SIGHTS to listOf(tower, church),
            ActivityCategory.MUSEUMS to listOf(orsay),
        ),
        groupByCategory(places),
    )
  }

  @Test
  fun tappingASquareTicksAndUnticksIt() {
    showGrid()
    val square = composeRule.onNodeWithText("Eiffel Tower")

    square.assertIsOff()
    square.performClick().assertIsOn()
    square.performClick().assertIsOff()
  }

  @Test
  fun aChipKeepsOnlyItsGroup() {
    showGrid()
    composeRule.onNode(isHeading() and hasText("Sights")).assertExists()

    composeRule.onNode(hasText("Museums") and !isHeading()).performClick().assertIsSelected()

    composeRule.onNodeWithText("Orsay").assertIsDisplayed()
    composeRule.onNodeWithText("Eiffel Tower").assertDoesNotExist()
  }

  @Test
  fun thePhotoCreditIsASeparateAction() {
    val credited = mutableListOf<String>()
    showGrid(onPhotoCredit = { credited += it })

    composeRule.onNodeWithContentDescription("Orsay", substring = true).performClick()

    assertEquals(listOf("orsay"), credited)
    composeRule.onNodeWithText("Orsay").assertIsOff()
  }

  @Test
  fun squaresSitInTwoColumns() {
    showGrid()

    val first = composeRule.onNodeWithText("Eiffel Tower").getBoundsInRoot()
    val second = composeRule.onNodeWithText("Notre-Dame").getBoundsInRoot()

    assertEquals(first.top, second.top)
  }

  @Test
  @Config(qualifiers = "en-rUS-w320dp-h480dp")
  fun twiceTheTextSizeOnASmallScreenGivesOneColumnThatStillTicks() {
    showGrid(fontScale = 2f)

    val square = composeRule.onNodeWithText("Eiffel Tower")
    val bounds = square.getBoundsInRoot()
    assertTrue(bounds.right - bounds.left > 240.dp)
    square.performClick().assertIsOn()
  }

  @Test
  fun theIdeasRowCountsItsIdeasAndReportsTheTappedOne() {
    val tapped = mutableListOf<String>()
    composeRule.setContent { RoamigoTheme { IdeasRow(places.take(2), { tapped += it }) } }

    composeRule.onNodeWithText("2 saved, not on a day yet").assertIsDisplayed()
    composeRule.onNodeWithText("Eiffel Tower").performScrollTo().performClick()

    assertEquals(listOf("tower"), tapped)
  }

  @Test
  fun theIdeasRowIsHiddenWithoutIdeas() {
    composeRule.setContent { RoamigoTheme { IdeasRow(emptyList(), {}) } }

    composeRule.onNodeWithText("Ideas").assertDoesNotExist()
  }
}
