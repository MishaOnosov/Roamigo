// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.suggestion

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.ui.trip.activity.ActivityFormError
import com.swent.roamigo.ui.trip.activity.ActivityFormField
import com.swent.roamigo.ui.trip.activity.ActivityFormFixtures.day
import com.swent.roamigo.ui.trip.activity.ActivityFormFixtures.place
import com.swent.roamigo.ui.trip.activity.ActivityFormFixtures.trip
import com.swent.roamigo.ui.trip.activity.ActivityTexts
import com.swent.roamigo.ui.trip.activity.restoreDraft
import com.swent.roamigo.ui.trip.activity.storeDraft
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionFormFoundationTest {
  @Test
  fun absentDraftAndSavedUnscheduledOrPartialDraftsRestoreSeparately() {
    assertNull(SavedStateHandle().restoreDraft())
    val draft = SuggestionFields(name = "Market", place = place.copy(countryCode = "PT"))
    for (fields in listOf(draft, draft.copy(date = day), draft.copy(time = LocalTime(12, 0)))) {
      val handle = SavedStateHandle()
      handle.storeDraft(fields)
      val restored = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
      assertEquals(fields, restored.restoreDraft())
    }
  }

  @Test
  fun submissionStatusControlsEditingClosingAndDiscard() {
    val initial = SuggestionFormUiState(trip)
    assertTrue(initial.canSubmit)
    assertTrue(initial.canClose)
    assertFalse(initial.needsDiscard)

    val draft = initial.copy(fields = SuggestionFields(name = "Market"))
    assertTrue(draft.needsDiscard)
    val saving = draft.copy(submission = SuggestionSubmission.SAVING)
    assertTrue(saving.saving)
    assertFalse(saving.canSubmit)
    assertFalse(saving.canClose)

    val saved =
        draft.copy(
            submission = SuggestionSubmission.SAVED,
            pendingResult = SuggestionFormResult.Saved("market"),
        )
    assertFalse(saved.canClose)
    assertFalse(saved.canSubmit)
    assertEquals("market", (saved.pendingResult as SuggestionFormResult.Saved).suggestionId)
    val finished = saved.copy(submission = SuggestionSubmission.FINISHED, pendingResult = null)
    assertTrue(finished.canClose)
    assertFalse(finished.needsDiscard)
    assertNull(finished.pendingResult)

    assertTrue(draft.copy(submission = SuggestionSubmission.NETWORK).canSubmit)
    assertFalse(draft.copy(submission = SuggestionSubmission.CONFLICT).canSubmit)
  }

  @Test
  fun outsideTripWarningUsesInclusiveTripDatesAndIgnoresAnAbsentDate() {
    val initial = SuggestionFormUiState(trip)
    assertFalse(initial.outsideTrip)
    assertTrue(
        initial.copy(fields = SuggestionFields(date = trip.startDate.minusDays(1))).outsideTrip
    )
    assertFalse(initial.copy(fields = SuggestionFields(date = trip.startDate)).outsideTrip)
    assertFalse(initial.copy(fields = SuggestionFields(date = trip.endDate)).outsideTrip)
    assertTrue(initial.copy(fields = SuggestionFields(date = trip.endDate.plusDays(1))).outsideTrip)
  }

  @Test
  fun fieldErrorsUseSuggestionWordingAndRetainSharedErrors() {
    val state =
        SuggestionFormUiState(
            trip,
            errors =
                listOf(
                    ActivityFormError.BLANK_NAME,
                    ActivityFormError.MISSING_PLACE,
                    ActivityFormError.MISSING_TIME,
                    ActivityFormError.MISSING_DATE,
                ),
        )
    assertEquals(ActivityTexts.suggestionMissingName, state.errorFor(ActivityFormField.NAME))
    assertEquals(ActivityTexts.suggestionMissingPlace, state.errorFor(ActivityFormField.PLACE))
    assertEquals(ActivityTexts.suggestionMissingTime, state.errorFor(ActivityFormField.TIME))
    assertEquals(ActivityTexts.suggestionMissingDate, state.errorFor(ActivityFormField.DATE))
    assertNull(state.errorFor(ActivityFormField.DESCRIPTION))
    assertEquals(
        ActivityTexts.invalidPlace,
        state
            .copy(errors = listOf(ActivityFormError.INVALID_PLACE))
            .errorFor(ActivityFormField.PLACE),
    )
  }
}
