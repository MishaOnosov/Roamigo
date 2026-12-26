// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.runtime.Composable
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlaceSearchArea

/**
 * What a form knows when it opens its place picker.
 *
 * @property initialLocation the place chosen so far, or `null`.
 * @property searchArea where the trip goes, or `null` to search everywhere.
 * @property initialQuery the best guess of what the user is looking for, possibly blank.
 */
data class PlacePickerRequest(
    val initialLocation: TripLocation?,
    val searchArea: PlaceSearchArea? = null,
    val initialQuery: String = "",
)

/**
 * The full screen place picker a form shows over itself. Each platform brings its own: it answers
 * with the chosen place through `onPlacePicked`, or leaves through `onCancel`.
 */
typealias FormPlacePicker =
    @Composable
    (
        request: PlacePickerRequest,
        onPlacePicked: (TripLocation) -> Unit,
        onCancel: () -> Unit,
    ) -> Unit
