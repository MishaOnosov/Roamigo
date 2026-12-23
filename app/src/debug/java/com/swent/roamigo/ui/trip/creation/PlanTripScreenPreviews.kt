// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.swent.roamigo.ui.theme.RoamigoTheme

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PlanTripScreenPreview() {
  RoamigoTheme {
    PlanTripScreen(
        uiState = CreateTripUiState(),
        onClose = {},
        onQueryChange = {},
        onToggleDestination = {},
        onRemoveDestination = {},
        onRetrySearch = {},
        onRequestPhoto = {},
        onOpenDates = {},
        onOpenTripmates = {},
        onRemoveTripmate = {},
        onStartPlanning = {},
        onSignIn = {},
    )
  }
}
