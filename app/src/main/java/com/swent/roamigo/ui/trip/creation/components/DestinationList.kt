// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trip.creation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.ui.trip.creation.CreateTripUiState
import com.swent.roamigo.ui.trip.creation.fullWidthItem

/** A titled group of [destinations] as photo cards, used for popular cities and search results. */
internal fun LazyGridScope.destinationCards(
    @StringRes title: Int,
    destinations: List<Destination>,
    uiState: CreateTripUiState,
    onToggleDestination: (Destination) -> Unit,
    onRequestPhoto: (Destination) -> Unit,
) {
  fullWidthItem("cards_title_$title") {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
  }
  items(destinations, key = { it.stableId }) { destination ->
    DestinationCard(
        destination = destination,
        selected = uiState.selectedDestinations.any { it.stableId == destination.stableId },
        photo = uiState.photosByDestinationId[destination.stableId],
        photoUnavailable = destination.stableId in uiState.destinationIdsWithoutPhoto,
        onRequestPhoto = { onRequestPhoto(destination) },
        onClick = { onToggleDestination(destination) },
    )
  }
}
