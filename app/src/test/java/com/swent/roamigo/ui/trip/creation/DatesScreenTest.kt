// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.sampleDestination
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.minusMonths
import com.swent.roamigo.model.time.plusMonths
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.DateBoxesTestTags
import com.swent.roamigo.ui.trip.creation.components.DateSummary
import com.swent.roamigo.ui.trip.creation.components.DateSummaryTestTags
import com.swent.roamigo.ui.trip.creation.components.TripCalendarTestTags
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.onDay
import kotlinx.datetime.yearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatesScreenTest {
  @get:Rule val composeRule = createComposeRule()

  private val futureMonth = currentDay().yearMonth.plusMonths(1)

  @Test
  fun validDraftShowsOnlyDateControlsAndEnablesSettingThem() {
    showScreen()

    composeRule.onNodeWithTag(DatesScreenTestTags.SCREEN).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.PREVIOUS_MONTH).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.NEXT_MONTH).assertExists()
    // The flexible-dates switch and the solo/group choice had no effect and were removed.
    composeRule.onAllNodes(hasRole(Role.Switch)).assertCountEquals(0)
    composeRule.onAllNodes(hasRole(Role.RadioButton)).assertCountEquals(0)
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsEnabled()
  }

  @Test
  fun shortScreenCanScrollToTheDateSummaryWhileKeepingTheActionVisible() {
    showScreen(modifier = Modifier.size(width = 390.dp, height = 480.dp))

    composeRule
        .onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION)
        .assertIsDisplayed()
        .assertIsEnabled()
    composeRule
        .onNodeWithTag(DatesScreenTestTags.SCREEN)
        .performScrollToNode(hasTestTag(DateSummaryTestTags.DURATION_SUMMARY))
    composeRule.onNodeWithTag(DateSummaryTestTags.DURATION_SUMMARY).assertIsDisplayed()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsDisplayed()
  }

  @Test
  fun monthNavigationForwardsActionsAndRendersUpdatedMonthsAcrossYearBoundary() {
    val currentMonth = currentDay().yearMonth
    val december = YearMonth(currentMonth.year + 1, 12)
    val january = december.plusMonths(1)
    var state by mutableStateOf(validDraft().copy(visibleMonth = currentMonth))
    var previousRequests = 0
    var nextRequests = 0
    showScreen(
        state = { state },
        onPreviousMonth = { previousRequests++ },
        onNextMonth = { nextRequests++ },
    )

    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(currentMonth.onDay(1))).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.PREVIOUS_MONTH).assertIsNotEnabled()
    composeRule.onNodeWithTag(TripCalendarTestTags.NEXT_MONTH).performClick()
    composeRule.runOnIdle {
      assertEquals(1, nextRequests)
      state = state.copy(visibleMonth = december)
    }
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(december.onDay(1))).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.NEXT_MONTH).performClick()
    composeRule.runOnIdle {
      assertEquals(2, nextRequests)
      state = state.copy(visibleMonth = january)
    }
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(january.onDay(1))).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.PREVIOUS_MONTH).performClick()
    composeRule.runOnIdle {
      assertEquals(1, previousRequests)
      state = state.copy(visibleMonth = december)
    }
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(december.onDay(1))).assertExists()
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(january.onDay(1))).assertDoesNotExist()
  }

  @Test
  fun selectedDatesAcrossMonthsShowDateRangeAndInclusiveDuration() {
    val start = futureMonth.lastDay
    val end = futureMonth.plusMonths(1).onDay(2)
    val state = validDraft().copy(startDate = start, endDate = end)
    showScreen(state = { state })

    val context = ApplicationProvider.getApplicationContext<Context>()
    val withYear = needsYear(start, end)
    val expectedDuration =
        context.getString(
            R.string.c2_duration_summary,
            context.resources.getQuantityString(R.plurals.c2_trip_days, 3, 3),
            context.resources.getQuantityString(R.plurals.c2_trip_nights, 2, 2),
        )
    composeRule
        .onNodeWithTag(DateBoxesTestTags.FROM)
        .assertTextEquals("From", tripDay(start, withYear))
    composeRule.onNodeWithTag(DateBoxesTestTags.TO).assertTextEquals("To", tripDay(end, withYear))
    composeRule
        .onNodeWithTag(DateSummaryTestTags.DURATION_SUMMARY)
        .assertTextEquals(expectedDuration)
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsEnabled()
  }

  @Test
  fun bothEndsStayOnScreenWhileAnotherMonthIsShown() {
    val start = futureMonth.onDay(28)
    var state by
        mutableStateOf(
            validDraft().copy(startDate = start, endDate = start, isSelectingEndDate = true)
        )
    showScreen(state = { state })

    composeRule.runOnIdle { state = state.copy(visibleMonth = futureMonth.plusMonths(2)) }

    composeRule
        .onNodeWithTag(DateBoxesTestTags.FROM)
        .assertIsDisplayed()
        .assertTextEquals("From", tripDay(start, needsYear(start, start)))
    composeRule.onNodeWithTag(DateBoxesTestTags.TO).assertTextEquals("To", "Not chosen")
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsNotEnabled()
  }

  @Test
  fun withoutDatesBothBoxesAreEmptyAndTheyCannotBeSet() {
    showScreen(state = { CreateTripUiState() })

    composeRule.onNodeWithTag(DateBoxesTestTags.FROM).assertTextEquals("From", "Not chosen")
    composeRule.onNodeWithTag(DateBoxesTestTags.TO).assertTextEquals("To", "Not chosen")
    composeRule
        .onNodeWithTag(DateSummaryTestTags.DURATION_SUMMARY)
        .assertTextEquals("Select your start date")
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsNotEnabled()
  }

  @Test
  fun dateSelectionsAreForwardedWhileRangeIsIncomplete() {
    val selectedDates = mutableListOf<LocalDate>()
    val start = futureMonth.onDay(8)
    val state = validDraft().copy(startDate = start, endDate = start, isSelectingEndDate = true)
    showScreen(state = { state }, onSelectDate = selectedDates::add)

    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(start)).performClick()
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(futureMonth.onDay(12))).performClick()
    composeRule.onNodeWithTag(TripCalendarTestTags.dayFor(futureMonth.onDay(4))).performClick()

    composeRule.runOnIdle {
      assertEquals(listOf(start, futureMonth.onDay(12), futureMonth.onDay(4)), selectedDates)
    }
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsNotEnabled()
  }

  @Test
  fun pastCalendarDaysAreDisabledAndDoNotEmitSelection() {
    val pastMonth = currentDay().yearMonth.minusMonths(1)
    val selectedDates = mutableListOf<LocalDate>()
    showScreen(
        state = { validDraft().copy(visibleMonth = pastMonth) },
        onSelectDate = selectedDates::add,
    )

    composeRule
        .onNodeWithTag(TripCalendarTestTags.dayFor(pastMonth.onDay(1)))
        .assertIsNotEnabled()
        .performClick()

    composeRule.runOnIdle { assertTrue(selectedDates.isEmpty()) }
  }

  @Test
  fun clickingSetDatesEmitsCallbackAndKeepsTheActionEnabled() {
    var setRequests = 0
    showScreen(onSetDates = { setRequests++ })

    composeRule
        .onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION)
        .assertIsEnabled()
        .performClick()

    composeRule.runOnIdle { assertEquals(1, setRequests) }
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsEnabled()
  }

  @Test
  fun dateSummaryAppliesTheCallersModifier() {
    composeRule.setContent {
      RoamigoTheme { DateSummary(state = validDraft(), modifier = Modifier.testTag(SUMMARY_HOST)) }
    }

    composeRule.onNodeWithTag(SUMMARY_HOST).assertIsDisplayed()
    composeRule.onNodeWithTag(DateSummaryTestTags.DURATION_SUMMARY).assertIsDisplayed()
  }

  @Test
  fun quickChoicesSetAWholeRangeAndClearForgetsIt() {
    val ranges = mutableListOf<Pair<LocalDate, LocalDate>>()
    var cleared = 0
    composeRule.setContent {
      RoamigoTheme {
        DatesScreen(
            uiState = validDraft(),
            onBack = {},
            onClose = {},
            onSetDates = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onSelectDate = {},
            onSelectRange = { start, end -> ranges += start to end },
            onClear = { cleared++ },
        )
      }
    }

    composeRule.onNodeWithTag(DatesScreenTestTags.quick(QuickDates.ONE_WEEK)).performClick()
    composeRule.onNodeWithTag(DatesScreenTestTags.CLEAR).performClick()

    composeRule.runOnIdle {
      assertEquals(listOf(futureMonth.onDay(5) to futureMonth.onDay(11)), ranges)
      assertEquals(1, cleared)
    }
  }

  private fun showScreen(
      state: () -> CreateTripUiState = { validDraft() },
      modifier: Modifier = Modifier,
      onSetDates: () -> Unit = {},
      onPreviousMonth: () -> Unit = {},
      onNextMonth: () -> Unit = {},
      onSelectDate: (LocalDate) -> Unit = {},
  ) {
    composeRule.setContent {
      Box(modifier) {
        RoamigoTheme {
          DatesScreen(
              uiState = state(),
              onBack = {},
              onClose = {},
              onSetDates = onSetDates,
              onPreviousMonth = onPreviousMonth,
              onNextMonth = onNextMonth,
              onSelectDate = onSelectDate,
          )
        }
      }
    }
  }

  private fun validDraft() =
      CreateTripUiState(
          selectedDestinations = listOf(sampleDestination("Lisbon")),
          visibleMonth = futureMonth,
          startDate = futureMonth.onDay(5),
          endDate = futureMonth.onDay(8),
      )

  private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

  private companion object {
    const val SUMMARY_HOST = "date_summary_host"
  }
}
