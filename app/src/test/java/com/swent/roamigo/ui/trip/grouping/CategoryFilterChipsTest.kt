// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.swent.roamigo.model.place.ActivityCategory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CategoryFilterChipsTest {
  @get:Rule val composeRule = createComposeRule()

  @Test
  fun theChosenCategoryIsSelectedAndAllClearsIt() {
    val chosen = mutableListOf<ActivityCategory?>()
    composeRule.setContent {
      CategoryFilterChips(
          listOf(ActivityCategory.SIGHTS, ActivityCategory.MUSEUMS),
          selected = ActivityCategory.SIGHTS,
          onSelect = { chosen += it },
      )
    }

    composeRule.onNodeWithText("Sights").assertIsSelected()
    composeRule.onNodeWithText("Museums").performClick()
    composeRule.onNodeWithText("All").performClick()

    assertEquals(listOf(ActivityCategory.MUSEUMS, null), chosen)
  }
}
