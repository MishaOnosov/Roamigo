// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip.suggestion

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.activity.ActivityFormError
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private val trip = ActivityFormTrip("Lisbon", LocalDate(2026, 10, 10), LocalDate(2026, 10, 15))
private val scheduled =
    SuggestionFields(
        name = "Explore the market",
        place = TripLocation(38.7071, -9.1456, "Time Out Market, Lisbon"),
        date = trip.startDate,
        time = LocalTime(12, 30),
        description = "Try the local pastries",
    )

@Composable
private fun SuggestionPreview(state: SuggestionFormUiState) {
  RoamigoTheme { SuggestionFormScreen(state, {}, {}, {}, {}) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun EmptySuggestionPreview() = SuggestionPreview(SuggestionFormUiState(trip))

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Preview(showBackground = true, widthDp = 640, heightDp = 360)
@Composable
internal fun ScheduledSuggestionPreview() =
    SuggestionPreview(SuggestionFormUiState(trip, scheduled))

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun PartialScheduleSuggestionPreview() =
    SuggestionPreview(
        SuggestionFormUiState(
            trip,
            scheduled.copy(time = null),
            errors = listOf(ActivityFormError.MISSING_TIME),
        )
    )

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun SavingSuggestionPreview() =
    SuggestionPreview(SuggestionFormUiState(trip, scheduled, SuggestionSubmission.SAVING))

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
internal fun FailedSuggestionPreview() =
    SuggestionPreview(SuggestionFormUiState(trip, scheduled, SuggestionSubmission.NETWORK))
