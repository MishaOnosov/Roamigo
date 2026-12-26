// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.CreateTripUiState
import com.swent.roamigo.ui.trip.creation.DestinationSearchStatus
import com.swent.roamigo.ui.trip.creation.components.DestinationScreenTestTags
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class TripOptionsScreensTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val clicks = mutableListOf<String>()
  private val start = LocalDate(2030, 10, 12)
  private val stored =
      EditTripDetails("Lisbon & Porto", listOf(lisbon, porto), start, start.plusDays(7))

  private fun show(content: @Composable () -> Unit) = composeRule.setContent {
    RoamigoTheme(content)
  }

  private fun node(tag: String) = composeRule.onNodeWithTag(tag)

  private fun text(id: Int) = composeRule.activity.getString(id)

  private fun showForm(form: EditTripForm) = show {
    EditTripScreen(
        form = form,
        onNameChange = { clicks += "name $it" },
        onCitiesClick = { clicks += "cities" },
        onDatesClick = { clicks += "dates" },
        onSave = { clicks += "save" },
        onLoadLatest = { clicks += "latest" },
        onDelete = { clicks += "delete" },
        onClose = { clicks += "close" },
    )
  }

  @Test
  fun theOrganiserIsOfferedEditingAndNotLeaving() {
    show {
      TripOptionsSheet(
          "Lisbon & Porto",
          3,
          { clicks += "dismiss" },
          { clicks += "edit" },
          { clicks += "members" },
          null,
      )
    }

    node(C.Tag.trip_options_leave).assertDoesNotExist()
    composeRule.onNodeWithText("3 members", useUnmergedTree = true).assertExists()
    node(C.Tag.trip_options_members).performClick()
    node(C.Tag.trip_options_edit).assertHasClickAction().performClick()

    assertEquals(listOf("dismiss", "members", "dismiss", "edit"), clicks)
  }

  @Test
  @Config(qualifiers = "w480dp-h320dp-land", fontScale = 2f)
  fun aMemberCanReachLeavingOnASmallLandscapeScreenWithLargeText() {
    show { TripOptionsContent("Lisbon & Porto", 3, null, {}, { clicks += "leave" }) }

    node(C.Tag.trip_options_edit).assertDoesNotExist()
    node(C.Tag.trip_options_leave).performScrollTo().assertIsDisplayed().performClick()

    assertEquals(listOf("leave"), clicks)
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
  fun leavingIsConfirmedOnASmallScreenWithLargeText() {
    show {
      LeaveTripContent(
          LeaveTripUiState.Asking("Lisbon & Porto", failure = LeaveTripFailure.UNCONFIRMED),
          { clicks += "leave" },
          { clicks += "stay" },
      )
    }

    composeRule.onNodeWithText("Leave Lisbon & Porto?").assertExists()
    node(C.Tag.trip_leave_error).assertTextEquals(text(R.string.trip_leave_failed))
    node(C.Tag.trip_leave_confirm).performScrollTo().performClick()
    node(C.Tag.trip_leave_stay).performScrollTo().performClick()

    assertEquals(listOf("leave", "stay"), clicks)
  }

  @Test
  fun aRunningRequestCannotBeRepeatedOrCancelled() {
    show { LeaveTripContent(LeaveTripUiState.Asking("Lisbon", isLeaving = true), {}, {}) }

    node(C.Tag.trip_leave_confirm).assertIsNotEnabled().assertTextEquals("Leaving…")
    node(C.Tag.trip_leave_stay).assertIsNotEnabled()
  }

  @Test
  fun aRefusedOrganiserIsNotOfferedAnotherAttempt() {
    show {
      LeaveTripContent(
          LeaveTripUiState.Asking("Lisbon", failure = LeaveTripFailure.NOT_ALLOWED),
          {},
          {},
      )
    }

    node(C.Tag.trip_leave_error).assertTextEquals(text(R.string.trip_leave_not_allowed))
    node(C.Tag.trip_leave_confirm).assertDoesNotExist()
  }

  @Test
  fun offlineLeavingSaysThatNothingChanged() {
    show {
      LeaveTripContent(
          LeaveTripUiState.Asking("Lisbon", failure = LeaveTripFailure.OFFLINE),
          {},
          {},
      )
    }
    node(C.Tag.trip_leave_error).assertTextEquals(text(R.string.trip_leave_offline))
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
  fun everyFieldAndActionOfTheFormIsReachableOnASmallScreenWithLargeText() {
    showForm(EditTripForm(stored, stored.copy(name = "Portugal")))

    node(C.Tag.trip_edit_save).assertIsDisplayed().performClick()
    node(C.Tag.trip_edit_name).performScrollTo().performTextInput("!")
    node(C.Tag.trip_edit_cities).performScrollTo().performClick()
    node(C.Tag.trip_edit_dates).performScrollTo().performClick()
    node(C.Tag.trip_edit_delete).performScrollTo().performClick()
    node(C.Tag.trip_edit_leave).performClick()

    assertEquals(
        listOf("save", "cities", "dates", "delete", "close"),
        clicks - "name !Portugal" - "name Portugal!",
    )
  }

  @Test
  fun anUnchangedFormShowsTheTripAndHasNothingToSave() {
    showForm(EditTripForm(stored, plannedDays = listOf(start.minusDays(1))))

    composeRule.onNodeWithText("Lisbon, Porto", useUnmergedTree = true).assertIsDisplayed()
    composeRule
        .onNodeWithText("Sat, Oct 12 – Sat, Oct 19, 8 days", useUnmergedTree = true)
        .assertIsDisplayed()
    node(C.Tag.trip_edit_outside).assertDoesNotExist()
    node(C.Tag.trip_edit_save).assertIsNotEnabled()
    node(C.Tag.trip_edit_delete).assertIsDisplayed().assertIsEnabled()
  }

  @Test
  fun newDatesSayHowManyActivitiesTheyLeaveOutside() {
    showForm(
        EditTripForm(
            stored,
            stored.copy(startDate = start.plusDays(1)),
            plannedDays = listOf(start, start, start.plusDays(2)),
        )
    )
    node(C.Tag.trip_edit_outside)
        .assertTextEquals(
            "2 activities are outside the new dates. They stay in the trip until you move them."
        )
  }

  @Test
  fun datesThatFitEveryActivitySayNothing() {
    showForm(
        EditTripForm(stored, stored.copy(endDate = start.plusDays(8)), plannedDays = listOf(start))
    )
    node(C.Tag.trip_edit_outside).assertDoesNotExist()
  }

  @Test
  fun anUnreadablePlanIsToldInsteadOfCountedAsEmpty() {
    showForm(EditTripForm(stored, stored.copy(endDate = start), plannedDays = null))
    node(C.Tag.trip_edit_outside).assertTextEquals(text(R.string.trip_edit_outside_unknown))
  }

  @Test
  fun invalidFieldsSayWhatToChange() {
    showForm(EditTripForm(stored, stored.copy(name = "", cities = emptyList())))
    composeRule.onNodeWithText(text(R.string.trip_edit_name_blank)).assertIsDisplayed()
    composeRule.onNodeWithText(text(R.string.trip_edit_cities_empty)).assertIsDisplayed()
  }

  @Test
  fun tooLongANameAndTooManyCitiesAreTold() {
    showForm(
        EditTripForm(stored, stored.copy(name = "x".repeat(101), cities = List(11) { lisbon }))
    )
    composeRule.onNodeWithText(text(R.string.trip_edit_name_too_long)).assertExists()
    composeRule.onNodeWithText(text(R.string.trip_edit_cities_too_many)).assertExists()
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun aConflictOffersTheLatestVersionInsteadOfSaving() {
    showForm(
        EditTripForm(stored, stored.copy(name = "Portugal"), failure = EditTripFailure.CONFLICT)
    )
    node(C.Tag.trip_edit_error).assertTextEquals(text(R.string.trip_edit_conflict))
    node(C.Tag.trip_edit_save).assertIsNotEnabled()
    node(C.Tag.trip_edit_load_latest).performScrollTo().performClick()
    assertEquals(listOf("latest"), clicks)
  }

  @Test
  fun everyOtherFailureHasItsOwnMessage() {
    var failure by mutableStateOf(EditTripFailure.OFFLINE)
    show {
      EditTripScreen(
          EditTripForm(stored, stored.copy(name = "Portugal"), failure = failure),
          {},
          {},
          {},
          {},
          {},
          {},
          {},
      )
    }
    mapOf(
            EditTripFailure.OFFLINE to R.string.trip_edit_offline,
            EditTripFailure.NOT_ALLOWED to R.string.trip_edit_not_allowed,
            EditTripFailure.CLOSED to R.string.trip_edit_closed,
            EditTripFailure.INVALID to R.string.trip_edit_invalid,
            EditTripFailure.UNCONFIRMED to R.string.trip_edit_unconfirmed,
        )
        .forEach { (shown, message) ->
          composeRule.runOnIdle { failure = shown }
          node(C.Tag.trip_edit_error).assertTextEquals(text(message))
          node(C.Tag.trip_edit_load_latest).assertDoesNotExist()
        }
  }

  @Test
  fun aRunningSaveHoldsTheWholeForm() {
    showForm(EditTripForm(stored, stored.copy(name = "Portugal"), isSaving = true))
    node(C.Tag.trip_edit_save).assertIsNotEnabled().assertTextEquals("Saving…")
    listOf(
            C.Tag.trip_edit_leave,
            C.Tag.trip_edit_name,
            C.Tag.trip_edit_cities,
            C.Tag.trip_edit_dates,
            C.Tag.trip_edit_delete,
        )
        .forEach { node(it).assertIsNotEnabled() }
  }

  @Test
  fun theStatusScreenRetriesOnlyWhatCanWorkLater() {
    var state by mutableStateOf<EditTripUiState>(EditTripUiState.Loading)
    show { EditTripStatusScreen(state, { clicks += "retry" }, { clicks += "back" }) }
    composeRule.onNodeWithText(text(R.string.trip_edit_loading)).assertIsDisplayed()

    mapOf(
            EditTripUnavailable.OFFLINE to R.string.trip_edit_offline,
            EditTripUnavailable.FAILED to R.string.trip_edit_load_failed,
        )
        .forEach { (reason, message) ->
          composeRule.runOnIdle { state = EditTripUiState.Unavailable(reason) }
          composeRule.onNodeWithText(text(message)).assertIsDisplayed()
          node(C.Tag.trip_edit_retry).performClick()
        }
    mapOf(
            EditTripUnavailable.NOT_ALLOWED to R.string.trip_edit_not_allowed,
            EditTripUnavailable.ENDED to R.string.trip_edit_closed,
        )
        .forEach { (reason, message) ->
          composeRule.runOnIdle { state = EditTripUiState.Unavailable(reason) }
          composeRule.onNodeWithText(text(message)).assertIsDisplayed()
          node(C.Tag.trip_edit_retry).assertDoesNotExist()
          node(C.Tag.trip_edit_back).performClick()
        }
    assertEquals(listOf("retry", "retry", "back", "back"), clicks)
  }

  @Test
  fun theCitySearchTellsEachOutcome() {
    var search by mutableStateOf(CreateTripUiState())
    show {
      EditCitiesScreen(
          cities = emptyList(),
          search = search,
          onQueryChange = {},
          onToggleCity = { clicks += it.name },
          onRetry = { clicks += "retry" },
          onRequestPhoto = {},
          onDone = {},
      )
    }
    node(C.Tag.trip_edit_done).assertIsNotEnabled()

    composeRule.runOnIdle {
      search = CreateTripUiState(destinationSearchStatus = DestinationSearchStatus.LOADING)
    }
    node(DestinationScreenTestTags.LOADING).assertIsDisplayed()
    composeRule.runOnIdle {
      search = CreateTripUiState(destinationSearchStatus = DestinationSearchStatus.EMPTY)
    }
    node(DestinationScreenTestTags.EMPTY).assertIsDisplayed()
    composeRule.runOnIdle {
      search = CreateTripUiState(destinationSearchStatus = DestinationSearchStatus.ERROR)
    }
    node(DestinationScreenTestTags.ERROR).assertIsDisplayed()
    node(DestinationScreenTestTags.RETRY).performClick()
    composeRule.runOnIdle {
      search =
          CreateTripUiState(
              destinationSearchStatus = DestinationSearchStatus.RESULTS,
              destinations = listOf(porto.toDestination()),
          )
    }
    composeRule.onNodeWithText("Porto", useUnmergedTree = true).assertExists()
    assertEquals(listOf("retry"), clicks)
  }

  @Test
  fun theDatesPageSaysWhichDayCanBeChosen() {
    var form by mutableStateOf(EditTripForm(stored))
    show { EditDatesScreen(form, {}, {}, {}, {}) }

    composeRule.onNodeWithText(text(R.string.trip_edit_dates_subtitle)).assertIsDisplayed()
    composeRule.runOnIdle { form = EditTripForm(stored, pickingEnd = true) }
    composeRule.onNodeWithText(text(R.string.c2_select_end_date)).assertIsDisplayed()
    node(C.Tag.trip_edit_done).assertIsNotEnabled()
    composeRule.runOnIdle { form = EditTripForm(stored, startLocked = true) }
    composeRule.onNodeWithText(text(R.string.trip_edit_dates_started)).assertIsDisplayed()
    node(C.Tag.trip_edit_done).assertIsEnabled()
  }
}
