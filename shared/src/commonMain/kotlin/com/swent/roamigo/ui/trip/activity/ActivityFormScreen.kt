// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import com.swent.roamigo.ui.trip.stringResource
import com.swent.roamigo.ui.trip.TripText
import com.swent.roamigo.ui.trip.rememberTripTimeFormatter
import com.swent.roamigo.ui.trip.rememberTripDayFormatter
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_edit
import com.swent.roamigo.shared.resources.activity_form_add
import com.swent.roamigo.shared.resources.activity_form_adding
import com.swent.roamigo.shared.resources.activity_form_date
import com.swent.roamigo.shared.resources.activity_form_delete
import com.swent.roamigo.shared.resources.activity_form_description
import com.swent.roamigo.shared.resources.activity_form_description_placeholder
import com.swent.roamigo.shared.resources.activity_form_duration
import com.swent.roamigo.shared.resources.activity_form_duration_ends_at
import com.swent.roamigo.shared.resources.activity_form_duration_ends_on
import com.swent.roamigo.shared.resources.activity_form_name
import com.swent.roamigo.shared.resources.activity_form_name_placeholder
import com.swent.roamigo.shared.resources.activity_form_outside_trip
import com.swent.roamigo.shared.resources.activity_form_place
import com.swent.roamigo.shared.resources.activity_form_place_placeholder
import com.swent.roamigo.shared.resources.activity_form_save_changes
import com.swent.roamigo.shared.resources.activity_form_subtitle
import com.swent.roamigo.shared.resources.activity_form_time
import com.swent.roamigo.shared.resources.activity_form_time_clear
import com.swent.roamigo.shared.resources.activity_form_time_placeholder
import com.swent.roamigo.shared.resources.activity_form_title_new
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.suggestion_clear_date
import com.swent.roamigo.shared.resources.suggestion_date_hint
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.components.TripActionButton
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.theme.Warning
import kotlin.time.Duration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** Size of the progress indicator inside the primary action. */
private val PROGRESS_SIZE = 24.dp

/** Stroke width of the progress indicator inside the primary action. */
private val PROGRESS_STROKE_WIDTH = 2.dp

/** Lines the header subtitle may take before a long trip name is cut short. */
private const val SUBTITLE_MAX_LINES = 2

/** Renders the activity form from [state] and forwards every change and action. */
@Composable
fun ActivityFormScreen(
    state: ActivityFormUiState,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime?) -> Unit,
    onDurationChange: (Duration?) -> Unit,
    onPlaceClick: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val fields = state.fields
  val enabled = state.canSave
  val dayFormat = rememberTripDayFormatter()
  ActivityFormContent(
      title =
          stringResource(
              if (state.isEdit) Res.string.activity_edit else Res.string.activity_form_title_new
          ),
      subtitle =
          stringResource(
              Res.string.activity_form_subtitle,
              state.trip.name,
              dayFormat(fields.date),
          ),
      submitLabel =
          stringResource(
              when {
                state.isEdit -> Res.string.activity_form_save_changes
                state.isSaving -> Res.string.activity_form_adding
                else -> Res.string.activity_form_add
              }
          ),
      enabled = enabled,
      isSaving = state.isSaving,
      failure = state.failure?.message,
      onSubmit = onSave,
      onClose = onClose,
      modifier = modifier,
      afterFields = {
        if (state.isEdit) {
          // Kept apart from the primary action, as in UX-26, so a delete is never a mistaken tap.
          TripActionButton(
              onClick = onDelete,
              outlined = true,
              modifier = Modifier.testTag(ActivityFormTestTags.DELETE).markNotImplemented(onDelete),
          ) {
            Text(stringResource(Res.string.activity_form_delete))
          }
        }
      },
  ) {
    FormTextField(
        label = stringResource(Res.string.activity_form_name),
        placeholder = stringResource(Res.string.activity_form_name_placeholder),
        value = fields.name,
        onValueChange = onNameChange,
        error = state.errorFor(ActivityFormField.NAME)?.message?.let { stringResource(it) },
        enabled = enabled,
        tag = ActivityFormTestTags.NAME,
    )
    ActivityFormDateField(fields.date, onDateChange, enabled, initialDate = fields.date)
    if (state.isOutsideTrip) {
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
        onTimeChange,
        enabled,
        state.errorFor(ActivityFormField.TIME)?.message,
    )
    ActivityFormDurationField(
        duration = fields.duration,
        end = state.end,
        endsOnAnotherDay = state.endsOnAnotherDay,
        onDurationChange = onDurationChange,
        enabled = enabled,
        error = state.errorFor(ActivityFormField.DURATION)?.message,
    )
    PickerField(
        label = stringResource(Res.string.activity_form_place),
        value = fields.place?.name ?: stringResource(Res.string.activity_form_place_placeholder),
        isPlaceholder = fields.place == null,
        icon = TripIcons.OutlinedLocationOn,
        onClick = onPlaceClick,
        enabled = enabled,
        tag = ActivityFormTestTags.PLACE,
        error = state.errorFor(ActivityFormField.PLACE)?.message?.let { stringResource(it) },
    )
    FormTextField(
        label = stringResource(Res.string.activity_form_description),
        placeholder = stringResource(Res.string.activity_form_description_placeholder),
        value = fields.description,
        onValueChange = onDescriptionChange,
        error = state.errorFor(ActivityFormField.DESCRIPTION)?.message?.let { stringResource(it) },
        enabled = enabled,
        tag = ActivityFormTestTags.DESCRIPTION,
        singleLine = false,
    )
  }
}

/**
 * Hosts an activity or suggestion form with scrolling fields and a pinned primary action.
 *
 * [fields] supplies the fields in reading order and can include explanatory text or additional
 * scheduling fields. [afterFields] puts feature-specific actions below any save failure and inside
 * the scroll area. [failure] identifies the message to bring into view when saving fails.
 * [closeEnabled] lets a feature hold the form open while its confirmed result is pending.
 */
@Composable
fun ActivityFormContent(
    title: String,
    subtitle: String,
    submitLabel: String,
    enabled: Boolean,
    isSaving: Boolean,
    failure: TripText?,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    closeEnabled: Boolean = !isSaving,
    afterFields: @Composable () -> Unit = {},
    fields: @Composable () -> Unit,
) {
  val failureRequester = remember { BringIntoViewRequester() }
  // The failure sits below the fields, so show it when a save fails while the user is further up.
  LaunchedEffect(failure) { if (failure != null) failureRequester.bringIntoView() }
  Column(
      modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .imePadding()
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium)
          .testTag(ActivityFormTestTags.SCREEN),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    // Only the primary action stays pinned: with the keyboard open, little height is left for the
    // fields.
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      Header(title, subtitle, closeEnabled = closeEnabled, onClose = onClose)
      fields()
      failure?.let {
        ErrorText(
            stringResource(it),
            Modifier.bringIntoViewRequester(failureRequester).testTag(ActivityFormTestTags.FAILURE),
        )
      }
      afterFields()
    }
    PrimaryButton(
        onClick = onSubmit,
        enabled = enabled,
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = TripActionButtonMinHeight)
                .testTag(ActivityFormTestTags.SUBMIT),
        shape = MaterialTheme.shapes.small,
    ) {
      if (isSaving) {
        CircularProgressIndicator(
            Modifier.size(PROGRESS_SIZE),
            strokeWidth = PROGRESS_STROKE_WIDTH,
        )
        Spacer(Modifier.width(Spacing.small))
      }
      Text(submitLabel)
    }
  }
}

/**
 * Shows a day and commits changes only on confirmation. [initialDate] only seeds an empty picker.
 * Supply [onClear] for a form that can return to an empty date.
 */
@Composable
fun ActivityFormDateField(
    date: LocalDate?,
    onDateChange: (LocalDate) -> Unit,
    enabled: Boolean,
    initialDate: LocalDate,
    label: TripText = TripText(Res.string.activity_form_date),
    error: TripText? = null,
    onClear: (() -> Unit)? = null,
) {
  val dayFormat = rememberTripDayFormatter()
  var pickingDate by rememberSaveable { mutableStateOf(false) }
  PickerField(
      label = stringResource(label),
      value =
          date?.let(dayFormat)
              ?: stringResource(Res.string.suggestion_date_hint),
      isPlaceholder = date == null,
      icon = null,
      onClick = { pickingDate = true },
      enabled = enabled,
      tag = ActivityFormTestTags.DATE,
      error = error?.let { stringResource(it) },
      trailing =
          if (date != null && onClear != null) {
            {
              IconButton(onClick = onClear, enabled = enabled) {
                Icon(TripIcons.FilledClose, stringResource(Res.string.suggestion_clear_date))
              }
            }
          } else null,
  )
  if (pickingDate) {
    ActivityDateDialog(date ?: initialDate, onDateChange, onDismiss = { pickingDate = false })
  }
}

/**
 * Shows the optional duration chips and, once the start is known, when the activity ends. The day
 * of [end] is shown too when [endsOnAnotherDay].
 */
@Composable
fun ActivityFormDurationField(
    duration: Duration?,
    end: LocalDateTime?,
    endsOnAnotherDay: Boolean,
    onDurationChange: (Duration?) -> Unit,
    enabled: Boolean,
    error: TripText?,
    modifier: Modifier = Modifier,
) {
  val timeFormat = rememberTripTimeFormatter()
  val dayFormat = rememberTripDayFormatter()
  LabeledField(
      stringResource(Res.string.activity_form_duration),
      error?.let { stringResource(it) },
      announceLabel = true,
      modifier = modifier,
  ) {
    ActivityDurationChips(
        duration = duration,
        endText =
            end?.let {
              if (endsOnAnotherDay) {
                stringResource(
                    Res.string.activity_form_duration_ends_on,
                    dayFormat(it.date),
                    timeFormat(it.time),
                )
              } else {
                stringResource(
                    Res.string.activity_form_duration_ends_at,
                    timeFormat(it.time),
                )
              }
            },
        onDurationChange = onDurationChange,
        enabled = enabled,
    )
  }
}

/** Shows a start time, with the option to clear a chosen value or open the time picker. */
@Composable
fun ActivityFormTimeField(
    time: LocalTime?,
    onTimeChange: (LocalTime?) -> Unit,
    enabled: Boolean,
    error: TripText?,
    label: TripText = TripText(Res.string.activity_form_time),
) {
  val timeFormat = rememberTripTimeFormatter()
  var pickingTime by rememberSaveable { mutableStateOf(false) }
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    PickerField(
        label = stringResource(label),
        value =
            time?.let(timeFormat)
                ?: stringResource(Res.string.activity_form_time_placeholder),
        isPlaceholder = time == null,
        icon = null,
        onClick = { pickingTime = true },
        enabled = enabled,
        tag = ActivityFormTestTags.TIME,
        error = error?.let { stringResource(it) },
        trailing =
            if (time == null) null
            else {
              {
                IconButton(
                    onClick = { onTimeChange(null) },
                    enabled = enabled,
                    modifier = Modifier.testTag(ActivityFormTestTags.TIME_CLEAR),
                ) {
                  Icon(TripIcons.FilledClose, stringResource(Res.string.activity_form_time_clear))
                }
              }
            },
    )
    // A tap on a usual time replaces the dialog, which is the longest step of the form.
    if (time == null) {
      FlowRow(
          Modifier.testTag(ActivityFormTestTags.TIME_SUGGESTIONS),
          horizontalArrangement = Arrangement.spacedBy(Spacing.small),
      ) {
        SUGGESTED_START_TIMES.forEach { suggestion ->
          SuggestionChip(
              onClick = { onTimeChange(suggestion) },
              label = { Text(timeFormat(suggestion)) },
              enabled = enabled,
              modifier = Modifier.testTag(ActivityFormTestTags.timeSuggestion(suggestion)),
          )
        }
      }
    }
  }
  if (pickingTime) {
    ActivityTimeDialog(time, onTimeChange, onDismiss = { pickingTime = false })
  }
}

/** Start times offered as one-tap choices while none is chosen: morning to evening. */
private val SUGGESTED_START_TIMES: List<LocalTime> =
    listOf(9, 10, 12, 15, 18).map { LocalTime(it, 0) }

@Composable
private fun Header(title: String, subtitle: String, closeEnabled: Boolean, onClose: () -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      Text(
          title,
          style = MaterialTheme.typography.headlineLarge,
      )
      Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 13.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = SUBTITLE_MAX_LINES,
          overflow = TextOverflow.Ellipsis,
      )
    }
    IconButton(
        onClick = onClose,
        enabled = closeEnabled,
        modifier = Modifier.testTag(ActivityFormTestTags.CLOSE),
    ) {
      Icon(TripIcons.FilledClose, stringResource(Res.string.close))
    }
  }
}

/** Announces that the chosen day is outside the trip without blocking submission. */
@Composable
fun OutsideTripWarning(text: String) {
  Row(
      Modifier.fillMaxWidth().testTag(ActivityFormTestTags.OUTSIDE_TRIP).semantics(
          mergeDescendants = true
      ) {
        liveRegion = LiveRegionMode.Polite
      },
      horizontalArrangement = Arrangement.spacedBy(Spacing.small),
  ) {
    Icon(TripIcons.OutlinedInfo, contentDescription = null, tint = Warning)
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
    )
  }
}
