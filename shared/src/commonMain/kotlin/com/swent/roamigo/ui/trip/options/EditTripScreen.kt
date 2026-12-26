// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import org.jetbrains.compose.resources.StringResource
import com.swent.roamigo.ui.trip.rememberTripDayFormatter
import com.swent.roamigo.ui.trip.currentScreenSize
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_trip_days
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.trip_delete_action
import com.swent.roamigo.shared.resources.trip_details_back
import com.swent.roamigo.shared.resources.trip_edit_back
import com.swent.roamigo.shared.resources.trip_edit_cities
import com.swent.roamigo.shared.resources.trip_edit_cities_empty
import com.swent.roamigo.shared.resources.trip_edit_cities_placeholder
import com.swent.roamigo.shared.resources.trip_edit_cities_too_many
import com.swent.roamigo.shared.resources.trip_edit_closed
import com.swent.roamigo.shared.resources.trip_edit_conflict
import com.swent.roamigo.shared.resources.trip_edit_date_range
import com.swent.roamigo.shared.resources.trip_edit_dates
import com.swent.roamigo.shared.resources.trip_edit_invalid
import com.swent.roamigo.shared.resources.trip_edit_load_failed
import com.swent.roamigo.shared.resources.trip_edit_load_latest
import com.swent.roamigo.shared.resources.trip_edit_loading
import com.swent.roamigo.shared.resources.trip_edit_name
import com.swent.roamigo.shared.resources.trip_edit_name_blank
import com.swent.roamigo.shared.resources.trip_edit_name_placeholder
import com.swent.roamigo.shared.resources.trip_edit_name_too_long
import com.swent.roamigo.shared.resources.trip_edit_not_allowed
import com.swent.roamigo.shared.resources.trip_edit_offline
import com.swent.roamigo.shared.resources.trip_edit_outside
import com.swent.roamigo.shared.resources.trip_edit_outside_unknown
import com.swent.roamigo.shared.resources.trip_edit_retry
import com.swent.roamigo.shared.resources.trip_edit_save
import com.swent.roamigo.shared.resources.trip_edit_saving
import com.swent.roamigo.shared.resources.trip_edit_subtitle
import com.swent.roamigo.shared.resources.trip_edit_title
import com.swent.roamigo.shared.resources.trip_edit_unconfirmed
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.components.DestructiveTextButton
import com.swent.roamigo.ui.components.PrimaryButton
import com.swent.roamigo.ui.components.TripActionButtonMinHeight
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.activity.FormTextField
import com.swent.roamigo.ui.trip.activity.PickerField
import kotlinx.datetime.daysUntil

/** Below this screen height, divided by the font scale, Delete scrolls with the fields. */
private const val SHORT_HEIGHT_DP = 600

/**
 * The form with the trip's name, cities and dates, and what saving them would leave outside.
 *
 * @param onLoadLatest reads the stored trip again after a conflict, dropping the changes.
 */
@Composable
fun EditTripScreen(
    form: EditTripForm,
    onNameChange: (String) -> Unit,
    onCitiesClick: () -> Unit,
    onDatesClick: () -> Unit,
    onSave: () -> Unit,
    onLoadLatest: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
  val enabled = !form.isSaving
  val short =
      currentScreenSize().heightDp / LocalDensity.current.fontScale < SHORT_HEIGHT_DP
  val delete: @Composable () -> Unit = {
    DestructiveTextButton(
        label = stringResource(Res.string.trip_delete_action),
        onClick = onDelete,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(C.Tag.trip_edit_delete),
    )
  }
  val failureInView = remember { BringIntoViewRequester() }
  // The failure is below the fields, so a small screen would not show it.
  LaunchedEffect(form.failure) { if (form.failure != null) failureInView.bringIntoView() }
  EditTripPage(
      title = stringResource(Res.string.trip_edit_title),
      subtitle = stringResource(Res.string.trip_edit_subtitle),
      icon = TripIcons.FilledClose,
      iconLabel = Res.string.close,
      onLeave = onClose,
      leaveEnabled = enabled,
      tag = C.Tag.trip_edit_screen,
      actions = {
        PrimaryButton(
            label =
                stringResource(
                    if (form.isSaving) Res.string.trip_edit_saving else Res.string.trip_edit_save
                ),
            onClick = onSave,
            enabled = form.canSave,
            tag = C.Tag.trip_edit_save,
        )
        if (!short) delete()
      },
  ) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
      FormTextField(
          label = stringResource(Res.string.trip_edit_name),
          placeholder = stringResource(Res.string.trip_edit_name_placeholder),
          value = form.edited.name,
          onValueChange = onNameChange,
          error =
              when {
                form.isNameBlank -> Res.string.trip_edit_name_blank
                form.isNameTooLong -> Res.string.trip_edit_name_too_long
                else -> null
              }?.let { stringResource(it) },
          enabled = enabled,
          tag = C.Tag.trip_edit_name,
      )
      PickerField(
          label = stringResource(Res.string.trip_edit_cities),
          value =
              form.edited.cities
                  .joinToString { it.name }
                  .ifEmpty { stringResource(Res.string.trip_edit_cities_placeholder) },
          icon = TripIcons.OutlinedLocationOn,
          onClick = onCitiesClick,
          enabled = enabled,
          tag = C.Tag.trip_edit_cities,
          isPlaceholder = form.edited.cities.isEmpty(),
          error =
              when {
                form.edited.cities.isEmpty() -> Res.string.trip_edit_cities_empty
                form.hasTooManyCities -> Res.string.trip_edit_cities_too_many
                else -> null
              }?.let { stringResource(it) },
      )
      PickerField(
          label = stringResource(Res.string.trip_edit_dates),
          value = form.edited.dateSummary(),
          icon = TripIcons.OutlinedCalendarToday,
          onClick = onDatesClick,
          enabled = enabled,
          tag = C.Tag.trip_edit_dates,
      )
      form.outsideNote()?.let { OutsideNote(it) }
      form.failure?.let {
        Column(Modifier.bringIntoViewRequester(failureInView)) { SaveFailure(it, onLoadLatest) }
      }
      if (short) delete()
    }
  }
}

/** The dates as "Sat 12 Oct – Sat 19 Oct, 8 days", in the order of the user's locale. */
@Composable
fun EditTripDetails.dateSummary(): String {
  val formatter = rememberTripDayFormatter()
  val days = startDate.daysUntil(endDate) + 1
  return stringResource(
      Res.string.trip_edit_date_range,
      formatter(startDate),
      formatter(endDate),
      pluralStringResource(Res.plurals.c2_trip_days, days, days),
  )
}

/** What the new dates do to the plan, or `null` when they leave every activity inside. */
@Composable
private fun EditTripForm.outsideNote(): String? {
  if (!datesChanged) return null
  val count = activitiesOutside ?: return stringResource(Res.string.trip_edit_outside_unknown)
  if (count == 0) return null
  return pluralStringResource(Res.plurals.trip_edit_outside, count, count)
}

@Composable
fun OutsideNote(text: String) {
  Text(
      text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier =
          Modifier.testTag(C.Tag.trip_edit_outside).semantics {
            liveRegion = LiveRegionMode.Polite
          },
  )
}

@Composable
private fun SaveFailure(failure: EditTripFailure, onLoadLatest: () -> Unit) {
  Text(
      stringResource(
          when (failure) {
            EditTripFailure.OFFLINE -> Res.string.trip_edit_offline
            EditTripFailure.CONFLICT -> Res.string.trip_edit_conflict
            EditTripFailure.NOT_ALLOWED -> Res.string.trip_edit_not_allowed
            EditTripFailure.CLOSED -> Res.string.trip_edit_closed
            EditTripFailure.INVALID -> Res.string.trip_edit_invalid
            EditTripFailure.UNCONFIRMED -> Res.string.trip_edit_unconfirmed
          }
      ),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.error,
      modifier =
          Modifier.testTag(C.Tag.trip_edit_error).semantics { liveRegion = LiveRegionMode.Polite },
  )
  if (failure == EditTripFailure.CONFLICT) {
    TextButton(onClick = onLoadLatest, modifier = Modifier.testTag(C.Tag.trip_edit_load_latest)) {
      Text(stringResource(Res.string.trip_edit_load_latest))
    }
  }
}

/** Shows that the trip is loading, or why it cannot be edited. */
@Composable
fun EditTripStatusScreen(
    state: EditTripUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
  val reason = (state as? EditTripUiState.Unavailable)?.reason
  Column(
      Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .verticalScroll(rememberScrollState())
          .padding(Spacing.screenPadding)
          .testTag(C.Tag.trip_edit_status),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (reason == null) {
      CircularProgressIndicator()
      Text(stringResource(Res.string.trip_edit_loading))
      return@Column
    }
    Text(
        stringResource(
            when (reason) {
              EditTripUnavailable.OFFLINE -> Res.string.trip_edit_offline
              EditTripUnavailable.FAILED -> Res.string.trip_edit_load_failed
              EditTripUnavailable.NOT_ALLOWED -> Res.string.trip_edit_not_allowed
              EditTripUnavailable.ENDED -> Res.string.trip_edit_closed
            }
        ),
        textAlign = TextAlign.Center,
    )
    if (reason == EditTripUnavailable.OFFLINE || reason == EditTripUnavailable.FAILED) {
      Button(onClick = onRetry, modifier = Modifier.testTag(C.Tag.trip_edit_retry)) {
        Text(stringResource(Res.string.trip_edit_retry))
      }
    }
    TextButton(onClick = onClose, modifier = Modifier.testTag(C.Tag.trip_edit_back)) {
      Text(stringResource(Res.string.trip_edit_back))
    }
  }
}

/** A page of the form: a way out beside its title, the [content], and [actions] pinned below. */
@Composable
fun EditTripPage(
    title: String,
    subtitle: String?,
    onLeave: () -> Unit,
    tag: String,
    icon: ImageVector = TripIcons.AutoMirroredFilledArrowBack,
    iconLabel: StringResource = Res.string.trip_details_back,
    leaveEnabled: Boolean = true,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit,
) {
  Column(
      Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .imePadding()
          .padding(vertical = Spacing.medium)
          .testTag(tag),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    Row(
        Modifier.padding(horizontal = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
          onClick = onLeave,
          enabled = leaveEnabled,
          modifier = Modifier.testTag(C.Tag.trip_edit_leave),
      ) {
        Icon(icon, contentDescription = stringResource(iconLabel))
      }
      Column(Modifier.weight(1f)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
          Text(
              subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    Column(Modifier.weight(1f).padding(horizontal = Spacing.screenPadding)) { content() }
    Column(Modifier.padding(horizontal = Spacing.screenPadding), content = actions)
  }
}

@Composable
fun PrimaryButton(label: String, onClick: () -> Unit, enabled: Boolean, tag: String) {
  PrimaryButton(
      onClick = onClick,
      enabled = enabled,
      modifier = Modifier.fillMaxWidth().heightIn(min = TripActionButtonMinHeight).testTag(tag),
      shape = MaterialTheme.shapes.small,
  ) {
    Text(label)
  }
}
