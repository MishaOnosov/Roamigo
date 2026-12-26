// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_dialog_cancel
import com.swent.roamigo.shared.resources.activity_form_dialog_confirm
import com.swent.roamigo.shared.resources.activity_form_duration_dialog_title
import com.swent.roamigo.shared.resources.activity_form_duration_remove
import com.swent.roamigo.shared.resources.activity_form_no_saved_places
import com.swent.roamigo.shared.resources.activity_form_saved_places
import com.swent.roamigo.shared.resources.activity_form_time_dialog_title
import com.swent.roamigo.shared.resources.activity_form_time_use_clock
import com.swent.roamigo.shared.resources.activity_form_time_use_keyboard
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.is24HourClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.jetbrains.compose.resources.stringResource

/** A time picker opened on an activity without a time starts at this hour. */
private const val DEFAULT_PICKER_HOUR = 9

/** Lets the user pick one of the trip's saved places. */
@Composable
fun SavedPlacesDialog(
    places: List<TripLocation>,
    onSelect: (TripLocation) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  AlertDialog(
      modifier = modifier.testTag(ActivityFormTestTags.SAVED_PLACES_DIALOG),
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.activity_form_saved_places)) },
      text = {
        if (places.isEmpty()) {
          Text(stringResource(Res.string.activity_form_no_saved_places))
        } else {
          LazyColumn(Modifier.heightIn(max = 240.dp)) {
            itemsIndexed(places) { index, place ->
              TextButton(
                  onClick = { onSelect(place) },
                  modifier = Modifier.testTag(ActivityFormTestTags.savedPlace(index)),
              ) {
                Text(place.name)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = onDismiss) {
          Text(stringResource(Res.string.activity_form_dialog_cancel))
        }
      },
  )
}

/** Lets the user choose the day of the activity, starting on [date]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDateDialog(
    date: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  // The Material date picker works with midnight UTC for each day.
  val pickerState = rememberDatePickerState(date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
  DatePickerDialog(
      onDismissRequest = onDismiss,
      confirmButton = {
        TextButton(
            onClick = {
              pickerState.selectedDateMillis?.let {
                onPick(Instant.fromEpochMilliseconds(it).toLocalDate(TimeZone.UTC))
              }
              onDismiss()
            },
            // Typed text that is not a valid date leaves no selection to confirm.
            enabled = pickerState.selectedDateMillis != null,
        ) {
          Text(stringResource(Res.string.activity_form_dialog_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) {
          Text(stringResource(Res.string.activity_form_dialog_cancel))
        }
      },
      modifier = modifier.testTag(ActivityFormTestTags.DATE_DIALOG),
  ) {
    DatePicker(pickerState)
  }
}

/**
 * Lets the user choose the start time, starting on [time] or at 9:00 when there is none. The user
 * can switch between the clock and typing the time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityTimeDialog(
    time: LocalTime?,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val pickerState =
      rememberTimePickerState(
          initialHour = time?.hour ?: DEFAULT_PICKER_HOUR,
          initialMinute = time?.minute ?: 0,
          is24Hour = is24HourClock(),
      )
  // Typing is the default: the dial starts at 9:00 and takes several taps to set a minute.
  var typing by rememberSaveable { mutableStateOf(true) }
  TimePickerDialog(
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.activity_form_time_dialog_title)) },
      modeToggleButton = {
        IconButton(
            onClick = { typing = !typing },
            modifier = Modifier.testTag(ActivityFormTestTags.TIME_MODE),
        ) {
          if (typing) {
            Icon(
                TripIcons.OutlinedSchedule,
                stringResource(Res.string.activity_form_time_use_clock),
            )
          } else {
            Icon(
                TripIcons.OutlinedKeyboard,
                stringResource(Res.string.activity_form_time_use_keyboard),
            )
          }
        }
      },
      confirmButton = {
        TextButton(
            onClick = {
              onPick(LocalTime(pickerState.hour, pickerState.minute))
              onDismiss()
            }
        ) {
          Text(stringResource(Res.string.activity_form_dialog_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) {
          Text(stringResource(Res.string.activity_form_dialog_cancel))
        }
      },
      modifier = modifier.testTag(ActivityFormTestTags.TIME_DIALOG),
  ) {
    if (typing) TimeInput(pickerState) else TimePicker(pickerState)
  }
}

/** A custom duration picker without a duration starts at one hour. */
private val DEFAULT_CUSTOM_DURATION: Duration = 1.hours

/** The longest duration the time input can show: 23 h 59. */
private val MAX_CUSTOM_DURATION: Duration = 1.days - 1.minutes

/**
 * Lets the user type how long the activity lasts, in hours and minutes, starting on [duration] or
 * one hour. A zero length cannot be confirmed, since an activity without an end has no duration.
 * The input stops at 23 h 59, so a longer [duration] starts there instead of failing.
 *
 * @param onRemove removes the end instead, offered when the dialog edits an existing length.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDurationDialog(
    duration: Duration?,
    onPick: (Duration) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
  val (initialHours, initialMinutes) =
      minOf(duration ?: DEFAULT_CUSTOM_DURATION, MAX_CUSTOM_DURATION).toHoursAndMinutes()
  // In 24-hour mode the time input reads as hours and minutes, up to 23 h 59.
  val pickerState =
      rememberTimePickerState(
          initialHour = initialHours,
          initialMinute = initialMinutes,
          is24Hour = true,
      )
  val picked = pickerState.hour.hours + pickerState.minute.minutes
  TimePickerDialog(
      onDismissRequest = onDismiss,
      title = { Text(stringResource(Res.string.activity_form_duration_dialog_title)) },
      confirmButton = {
        TextButton(
            onClick = {
              onPick(picked)
              onDismiss()
            },
            enabled = picked != Duration.ZERO,
        ) {
          Text(stringResource(Res.string.activity_form_dialog_confirm))
        }
      },
      dismissButton = {
        Row {
          onRemove?.let { remove ->
            TextButton(
                onClick = {
                  remove()
                  onDismiss()
                }
            ) {
              Text(stringResource(Res.string.activity_form_duration_remove))
            }
          }
          TextButton(onClick = onDismiss) {
            Text(stringResource(Res.string.activity_form_dialog_cancel))
          }
        }
      },
      modifier = modifier.testTag(ActivityFormTestTags.DURATION_DIALOG),
  ) {
    TimeInput(pickerState)
  }
}
