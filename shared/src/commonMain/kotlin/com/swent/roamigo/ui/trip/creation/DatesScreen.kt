// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.c2_clear
import com.swent.roamigo.shared.resources.c2_set_dates
import com.swent.roamigo.shared.resources.c2_title
import com.swent.roamigo.shared.resources.close
import com.swent.roamigo.shared.resources.create_trip_back
import com.swent.roamigo.shared.resources.create_trip_going_to
import com.swent.roamigo.ui.trip.TripIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.ui.theme.LightStatusBarContent
import com.swent.roamigo.ui.trip.creation.components.CalendarCard
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.DateBoxes
import com.swent.roamigo.ui.trip.creation.components.DateSummary
import com.swent.roamigo.ui.trip.creation.components.PhotoAction
import com.swent.roamigo.ui.trip.creation.components.TripButton
import com.swent.roamigo.ui.trip.creation.components.TripPhoto
import kotlinx.datetime.LocalDate

/**
 * Renders date selection from [uiState] over the photo of the first chosen city, and forwards user
 * actions.
 *
 * @param onSelectRange sets both ends at once, for the quick choices.
 * @param onClear forgets the chosen dates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatesScreen(
    uiState: CreateTripUiState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onSetDates: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSelectRange: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onClear: () -> Unit = {},
    onRequestPhoto: () -> Unit = {},
) {
  val city = uiState.selectedDestinations.firstOrNull()
  val photo = city?.let { uiState.photosByDestinationId[it.stableId] }
  LaunchedEffect(city?.stableId) { onRequestPhoto() }
  LightStatusBarContent()
  TripPhoto(
      photo = photo,
      topBar = { credits ->
        PhotoAction(
            label = stringResource(Res.string.create_trip_back),
            icon = TripIcons.AutoMirroredOutlinedArrowBack,
            tag = CreateTripScaffoldTestTags.BACK,
            onClick = onBack,
        )
        credits()
        PhotoAction(
            label = stringResource(Res.string.close),
            icon = TripIcons.OutlinedClose,
            tag = CreateTripScaffoldTestTags.CLOSE,
            onClick = onClose,
        )
      },
  ) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
      // A short screen needs all of its height for the calendar.
      val roomForCity = maxHeight >= CITY_HEADLINE_MIN_HEIGHT
      Column(Modifier.fillMaxSize()) {
        if (roomForCity && city != null) {
          Column(Modifier.padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 16.dp)) {
            Text(
                stringResource(Res.string.create_trip_going_to),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                city.name,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
          }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        ) {
          Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp)) {
            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState())
                    .testTag(DatesScreenTestTags.SCREEN)
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.c2_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (uiState.startDate != null) {
                  TextButton(
                      onClick = onClear,
                      modifier = Modifier.testTag(DatesScreenTestTags.CLEAR),
                  ) {
                    Text(stringResource(Res.string.c2_clear))
                  }
                }
              }
              // Above the calendar, so both ends stay in view while the months change.
              DateBoxes(
                  start = uiState.startDate,
                  end = uiState.endDate.takeUnless { uiState.isSelectingEndDate },
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickDates.entries.forEach { choice ->
                  SuggestionChip(
                      onClick = {
                        val (start, end) = choice.range(currentDay(), uiState.startDate)
                        onSelectRange(start, end)
                      },
                      label = { Text(stringResource(choice.label)) },
                      shape = CircleShape,
                      modifier = Modifier.testTag(DatesScreenTestTags.quick(choice)),
                  )
                }
              }
              CalendarCard(
                  state = uiState,
                  onPreviousMonth = onPreviousMonth,
                  onNextMonth = onNextMonth,
                  onSelectDate = onSelectDate,
              )
              DateSummary(state = uiState)
            }
            TripButton(
                text = stringResource(Res.string.c2_set_dates),
                onClick = onSetDates,
                enabled = uiState.hasValidDates,
                container = MaterialTheme.colorScheme.secondary,
                content = MaterialTheme.colorScheme.onSecondary,
                modifier =
                    Modifier.padding(vertical = 12.dp)
                        .testTag(CreateTripScaffoldTestTags.PRIMARY_ACTION),
            )
          }
        }
      }
    }
  }
}

private val CITY_HEADLINE_MIN_HEIGHT = 640.dp

/** Test tags of [DatesScreen]. */
object DatesScreenTestTags {
  const val SCREEN = "c2_screen"
  const val CLEAR = "c2_clear"

  /** The tag of the chip of [choice]. */
  fun quick(choice: QuickDates): String = "c2_quick_${choice.name.lowercase()}"
}
