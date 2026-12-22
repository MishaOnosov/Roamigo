package com.swent.roamigo.ui

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.swent.roamigo.resources.C

/** The map and the photos have no tab row, so another section is reached by going back first. */
private fun ComposeTestRule.showTripTabs() {
  if (onAllNodesWithText("Itinerary").fetchSemanticsNodes().isEmpty()) {
    onNodeWithContentDescription("Back").performClick()
  }
}

fun ComposeTestRule.openItinerary() {
  showTripTabs()
  onNodeWithText("Itinerary").performClick()
}

fun ComposeTestRule.openTripMap() = openFromDetails(C.Tag.trip_overview_map)

fun ComposeTestRule.openTripPhotos() = openFromDetails(C.Tag.trip_overview_photos)

private fun ComposeTestRule.openFromDetails(tag: String) {
  showTripTabs()
  onNodeWithText("Details").performClick()
  onNodeWithTag(tag).performScrollTo().performClick()
}
