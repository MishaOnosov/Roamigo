// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip.suggestion

import com.swent.roamigo.ui.trip.stringResource
import com.swent.roamigo.ui.trip.TripText
import com.swent.roamigo.ui.trip.rememberTripDayFormatter
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_description_placeholder
import com.swent.roamigo.shared.resources.activity_form_outside_trip
import com.swent.roamigo.shared.resources.activity_form_place_placeholder
import com.swent.roamigo.shared.resources.suggestion_added
import com.swent.roamigo.shared.resources.suggestion_date
import com.swent.roamigo.shared.resources.suggestion_description
import com.swent.roamigo.shared.resources.suggestion_name
import com.swent.roamigo.shared.resources.suggestion_name_hint
import com.swent.roamigo.shared.resources.suggestion_place
import com.swent.roamigo.shared.resources.suggestion_retry
import com.swent.roamigo.shared.resources.suggestion_saving
import com.swent.roamigo.shared.resources.suggestion_submit
import com.swent.roamigo.shared.resources.suggestion_time
import com.swent.roamigo.shared.resources.suggestion_trip_context
import com.swent.roamigo.shared.resources.trip_add_suggestion
import com.swent.roamigo.shared.resources.trip_add_suggestion_hint
import com.swent.roamigo.ui.trip.activity.ActivityFormContent
import com.swent.roamigo.ui.trip.activity.ActivityFormDateField
import com.swent.roamigo.ui.trip.activity.ActivityFormField
import com.swent.roamigo.ui.trip.activity.ActivityFormTestTags
import com.swent.roamigo.ui.trip.activity.ActivityFormTimeField
import com.swent.roamigo.ui.trip.activity.FormTextField
import com.swent.roamigo.ui.trip.activity.OutsideTripWarning
import com.swent.roamigo.ui.trip.activity.PickerField

/** Renders one suggestion draft and forwards actions to the caller. */
@Composable
fun SuggestionFormScreen(
    state: SuggestionFormUiState,
    onEdit: ((SuggestionFields) -> SuggestionFields) -> Unit,
    onPlace: () -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
) {
  val fields = state.fields
  val enabled = state.canSubmit
  ActivityFormContent(
      title = stringResource(Res.string.trip_add_suggestion),
      subtitle = stringResource(Res.string.suggestion_trip_context, state.trip.name),
      submitLabel =
          stringResource(
              when {
                state.saving -> Res.string.suggestion_saving
                state.submission.retryable -> Res.string.suggestion_retry
                else -> Res.string.suggestion_submit
              }
          ),
      enabled = enabled,
      isSaving = state.saving,
      failure = state.submission.message,
      onSubmit = onSubmit,
      onClose = onClose,
      closeEnabled = state.canClose,
  ) {
    FormTextField(
        stringResource(Res.string.suggestion_name),
        stringResource(Res.string.suggestion_name_hint),
        fields.name,
        { name -> onEdit { it.copy(name = name) } },
        state.errorFor(ActivityFormField.NAME)?.let { stringResource(it) },
        enabled,
        ActivityFormTestTags.NAME,
    )
    PickerField(
        stringResource(Res.string.suggestion_place),
        fields.place?.name ?: stringResource(Res.string.activity_form_place_placeholder),
        TripIcons.OutlinedLocationOn,
        onPlace,
        enabled,
        ActivityFormTestTags.PLACE,
        isPlaceholder = fields.place == null,
        error = state.errorFor(ActivityFormField.PLACE)?.let { stringResource(it) },
    )
    ActivityFormDateField(
        date = fields.date,
        onDateChange = { date -> onEdit { it.copy(date = date) } },
        enabled = enabled,
        initialDate = state.trip.startDate,
        label = TripText(Res.string.suggestion_date),
        error = state.errorFor(ActivityFormField.DATE),
        onClear = { onEdit { it.copy(date = null) } },
    )
    if (state.outsideTrip) {
      val dayFormat = rememberTripDayFormatter()
      OutsideTripWarning(
          stringResource(
              Res.string.activity_form_outside_trip,
              dayFormat(state.trip.startDate),
              dayFormat(state.trip.endDate),
          )
      )
    }
    ActivityFormTimeField(
        fields.time,
        { time -> onEdit { it.copy(time = time) } },
        enabled,
        state.errorFor(ActivityFormField.TIME),
        label = TripText(Res.string.suggestion_time),
    )
    FormTextField(
        stringResource(Res.string.suggestion_description),
        stringResource(Res.string.activity_form_description_placeholder),
        fields.description,
        { description -> onEdit { it.copy(description = description) } },
        state.errorFor(ActivityFormField.DESCRIPTION)?.let { stringResource(it) },
        enabled,
        ActivityFormTestTags.DESCRIPTION,
        singleLine = false,
    )
    Text(
        stringResource(Res.string.trip_add_suggestion_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (state.submission == SuggestionSubmission.FINISHED) {
      Text(stringResource(Res.string.suggestion_added), style = MaterialTheme.typography.bodyMedium)
    }
  }
}
