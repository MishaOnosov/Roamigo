// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_duration_custom
import com.swent.roamigo.shared.resources.activity_form_duration_custom_description
import com.swent.roamigo.shared.resources.activity_form_duration_hours
import com.swent.roamigo.shared.resources.activity_form_duration_hours_long
import com.swent.roamigo.shared.resources.activity_form_duration_hours_minutes
import com.swent.roamigo.shared.resources.activity_form_duration_long
import com.swent.roamigo.shared.resources.activity_form_duration_minutes
import com.swent.roamigo.shared.resources.activity_form_duration_minutes_long
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripIcons
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The lengths offered as chips; any other length is chosen with the custom chip. */
val ACTIVITY_DURATION_PRESETS: List<Duration> = listOf(30.minutes, 60.minutes, 120.minutes)

/**
 * Lets the user pick how long the activity lasts among [ACTIVITY_DURATION_PRESETS], or type another
 * length with the custom chip. Tapping the selected preset again removes the end, since the end is
 * optional.
 *
 * A [duration] that is not a preset, typed or stored, is shown on the selected custom chip, so
 * editing an activity never hides or silently changes its length. Tapping that chip reopens the
 * dialog on the length, where it can be changed or removed.
 *
 * @param endText when the activity ends with the chosen duration, or `null` when unknown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityDurationChips(
    duration: Duration?,
    endText: String?,
    onDurationChange: (Duration?) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
  val custom = duration?.takeIf { it !in ACTIVITY_DURATION_PRESETS }
  var choosingCustom by rememberSaveable { mutableStateOf(false) }
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
    // Wraps instead of scrolling, so every choice stays visible on small displays.
    FlowRow(
        Modifier.testTag(ActivityFormTestTags.DURATION),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
      ACTIVITY_DURATION_PRESETS.forEach { choice ->
        val selected = choice == duration
        val description = durationDescription(choice)
        FilterChip(
            selected = selected,
            onClick = { onDurationChange(if (selected) null else choice) },
            label = { Text(durationLabel(choice)) },
            enabled = enabled,
            modifier =
                Modifier.testTag(ActivityFormTestTags.durationChip(choice)).semantics {
                  contentDescription = description
                },
        )
      }
      val customDescription =
          custom?.let { durationDescription(it) }
              ?: stringResource(Res.string.activity_form_duration_custom_description)
      FilterChip(
          selected = custom != null,
          onClick = { choosingCustom = true },
          label = {
            Text(
                custom?.let { durationLabel(it) }
                    ?: stringResource(Res.string.activity_form_duration_custom)
            )
          },
          leadingIcon =
              if (custom != null) null
              else {
                {
                  Icon(
                      TripIcons.OutlinedEdit,
                      contentDescription = null,
                      Modifier.size(FilterChipDefaults.IconSize),
                  )
                }
              },
          enabled = enabled,
          modifier =
              Modifier.testTag(ActivityFormTestTags.DURATION_CUSTOM).semantics {
                contentDescription = customDescription
              },
      )
    }
    if (endText != null) {
      Text(
          endText,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier =
              Modifier.testTag(ActivityFormTestTags.DURATION_END).semantics {
                liveRegion = LiveRegionMode.Polite
              },
      )
    }
  }
  if (choosingCustom) {
    ActivityDurationDialog(
        duration = duration,
        onPick = onDurationChange,
        onDismiss = { choosingCustom = false },
        onRemove = custom?.let { { onDurationChange(null) } },
    )
  }
}

/** A short chip label, such as "30 min", "2 h" or "1 h 30". */
@Composable
private fun durationLabel(duration: Duration): String {
  val (hours, minutes) = duration.toHoursAndMinutes()
  return when {
    hours == 0 -> stringResource(Res.string.activity_form_duration_minutes, minutes)
    minutes == 0 -> stringResource(Res.string.activity_form_duration_hours, hours)
    else ->
        stringResource(
            Res.string.activity_form_duration_hours_minutes,
            hours,
            minutes.toString().padStart(2, '0'),
        )
  }
}

/** The label read by accessibility services, with whole words instead of "h" and "min". */
@Composable
private fun durationDescription(duration: Duration): String {
  val (hours, minutes) = duration.toHoursAndMinutes()
  val hoursText = pluralStringResource(Res.plurals.activity_form_duration_hours_long, hours, hours)
  val minutesText =
      pluralStringResource(Res.plurals.activity_form_duration_minutes_long, minutes, minutes)
  return when {
    hours == 0 -> minutesText
    minutes == 0 -> hoursText
    else -> stringResource(Res.string.activity_form_duration_long, hoursText, minutesText)
  }
}

/**
 * Splits this duration into whole hours and the minutes past them. `toMinutesPart` would give the
 * minutes, but only from API 31.
 */
fun Duration.toHoursAndMinutes(): Pair<Int, Int> =
    inWholeHours.toInt() to (inWholeMinutes % MINUTES_PER_HOUR).toInt()

private const val MINUTES_PER_HOUR = 60L
