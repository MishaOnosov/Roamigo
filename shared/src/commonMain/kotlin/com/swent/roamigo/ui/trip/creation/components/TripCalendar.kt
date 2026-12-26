// AI assistance was used for implementation support.
// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation.components

import org.jetbrains.compose.resources.DrawableResource
import com.swent.roamigo.ui.trip.englishDateLocale
import com.swent.roamigo.ui.trip.currentDateLocale
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_next_month
import com.swent.roamigo.shared.resources.c2_previous_month
import com.swent.roamigo.shared.resources.ic_trip_chevron_left
import com.swent.roamigo.shared.resources.ic_trip_chevron_right
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.DateFormatter
import com.swent.roamigo.model.time.DateStyle
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.firstDayOfWeek
import com.swent.roamigo.model.time.isAfter
import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.narrowDayName
import com.swent.roamigo.ui.trip.creation.CreateTripUiState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.onDay
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/** Test tags of the trip calendar. */
object TripCalendarTestTags {
  const val PREVIOUS_MONTH = "c2_month_previous"
  const val NEXT_MONTH = "c2_month_next"

  /** The tag of the calendar cell of [date]. */
  fun dayFor(date: LocalDate): String = "c2_calendar_day_$date"
}

/** A month calendar in which the user chooses the first and the last day of the trip. */
@Composable
fun CalendarCard(
    state: CreateTripUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val monthFormatter = remember { DateFormatter.ofPattern("LLLL yyyy", englishDateLocale) }
  val dayDescriptionFormatter = remember {
    DateFormatter.ofLocalizedDate(DateStyle.FULL, englishDateLocale)
  }
  val daysInMonth = state.visibleMonth.numberOfDays
  val locale = currentDateLocale()
  val firstDayOfWeek = firstDayOfWeek(locale)
  val firstDayOffset =
      (state.visibleMonth.firstDay.dayOfWeek.isoDayNumber - firstDayOfWeek.isoDayNumber).mod(7)
  val weeks = (firstDayOffset + daysInMonth + 6) / 7
  val weekdayLabels =
      remember(locale) {
        (0..6).map { offset ->
          narrowDayName(
              DayOfWeek.entries[(firstDayOfWeek.ordinal + offset) % 7],
              englishDateLocale,
          )
        }
      }

  Column(
      modifier =
          Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(colors.surface)
              .border(BorderStroke(1.dp, colors.outlineVariant), RoundedCornerShape(18.dp))
              .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      CalendarMonthButton(
          description = stringResource(Res.string.c2_previous_month),
          tag = TripCalendarTestTags.PREVIOUS_MONTH,
          icon = Res.drawable.ic_trip_chevron_left,
          enabled = state.visibleMonth.isAfter(currentDay().yearMonth),
          onClick = onPreviousMonth,
      )
      Text(
          text = monthFormatter.format(state.visibleMonth.firstDay),
          style = MaterialTheme.typography.titleSmall,
          color = colors.onBackground,
      )
      CalendarMonthButton(
          description = stringResource(Res.string.c2_next_month),
          tag = TripCalendarTestTags.NEXT_MONTH,
          icon = Res.drawable.ic_trip_chevron_right,
          enabled = true,
          onClick = onNextMonth,
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
      weekdayLabels.forEach { day ->
        Box(modifier = Modifier.weight(1f).height(20.dp), contentAlignment = Alignment.Center) {
          Text(day, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
      }
    }
    repeat(weeks) { week ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(7) { dayOfWeek ->
          val dayNumber = week * 7 + dayOfWeek - firstDayOffset + 1
          if (dayNumber in 1..daysInMonth) {
            val date = state.visibleMonth.onDay(dayNumber)
            CalendarDay(
                date = date,
                startDate = state.startDate,
                endDate = state.endDate,
                dateDescription = dayDescriptionFormatter.format(date),
                onClick = onSelectDate,
                modifier = Modifier.weight(1f),
            )
          } else {
            Spacer(Modifier.weight(1f).height(38.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun CalendarMonthButton(
    description: String,
    tag: String,
    icon: DrawableResource,
    enabled: Boolean,
    onClick: () -> Unit,
) {
  Box(
      modifier =
          Modifier.minimumInteractiveComponentSize()
              .size(28.dp)
              .clip(CircleShape)
              .clickable(enabled = enabled, onClick = onClick)
              .semantics {
                contentDescription = description
                testTag = tag
              },
      contentAlignment = Alignment.Center,
  ) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint =
            if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    startDate: LocalDate?,
    endDate: LocalDate?,
    dateDescription: String,
    onClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
  val isPast = date.isBefore(currentDay())
  val isEndpoint = !isPast && (date == startDate || date == endDate)
  val inRange =
      !isPast && startDate != null && endDate != null && date > startDate && date < endDate
  val colors = MaterialTheme.colorScheme
  Box(
      modifier =
          modifier
              .height(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                  when {
                    isEndpoint -> colors.primary
                    inRange -> colors.primaryContainer
                    isPast -> colors.surfaceVariant
                    else -> colors.surface
                  }
              )
              // Today keeps a ring so that the past days are easy to tell from it.
              .border(
                  BorderStroke(
                      1.5.dp,
                      if (date == currentDay() && !isEndpoint) colors.primary
                      else Color.Transparent,
                  ),
                  RoundedCornerShape(10.dp),
              )
              .clickable(enabled = !isPast) { onClick(date) }
              .semantics {
                contentDescription = dateDescription
                selected = isEndpoint || inRange
                testTag = TripCalendarTestTags.dayFor(date)
              },
      contentAlignment = Alignment.Center,
  ) {
    Text(
        text = date.day.toString(),
        color =
            when {
              isEndpoint -> colors.onPrimary
              inRange -> colors.onPrimaryContainer
              isPast -> colors.onSurfaceVariant.copy(alpha = 0.55f)
              else -> colors.onBackground
            },
        style = MaterialTheme.typography.bodyMedium,
    )
  }
}
