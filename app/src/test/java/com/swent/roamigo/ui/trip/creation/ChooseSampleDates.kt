// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.TripCalendarTestTags

/** Dates a test can submit: a few days ahead, so they never fall in the past. */
internal fun CreateTripViewModel.selectSampleDates() {
  val start = currentDay().plusDays(7)
  selectDate(start)
  selectDate(start.plusDays(2))
}

/** On the new-trip form, chooses a one-day trip today in the calendar and returns to the form. */
internal fun ComposeTestRule.chooseSampleDates() {
  onNodeWithTag(PlanTripTestTags.DATES_FIELD).performClick()
  repeat(2) {
    onNodeWithTag(TripCalendarTestTags.dayFor(currentDay())).performScrollTo().performClick()
  }
  onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).performClick()
}
