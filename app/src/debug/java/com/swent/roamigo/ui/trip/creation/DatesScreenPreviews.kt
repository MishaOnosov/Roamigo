// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.swent.roamigo.ui.theme.RoamigoTheme
import kotlinx.datetime.LocalDate

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DatesScreenPreview() {
  RoamigoTheme {
    DatesScreen(
        uiState =
            CreateTripUiState(
                startDate = LocalDate(2026, 10, 12),
                endDate = LocalDate(2026, 10, 19),
            ),
        onBack = {},
        onClose = {},
        onSetDates = {},
        onPreviousMonth = {},
        onNextMonth = {},
        onSelectDate = {},
    )
  }
}
