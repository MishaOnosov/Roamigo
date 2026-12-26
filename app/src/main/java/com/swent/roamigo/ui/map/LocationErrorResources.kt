// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import androidx.annotation.StringRes
import com.swent.roamigo.R

/** Localized message of [LocationUiState.shownError], or null if there is none. */
@get:StringRes
val LocationUiState.errorMessageRes: Int?
  get() =
      when (shownError) {
        LocationError.PERMISSION_REQUIRED -> R.string.trip_map_error_permission_required
        LocationError.LOCATION_DISABLED -> R.string.trip_map_error_location_disabled
        LocationError.SHARING_FAILED -> R.string.trip_map_error_sharing_failed
        LocationError.LOCATIONS_UNAVAILABLE -> R.string.trip_map_error_locations_unavailable
        null -> null
      }

/** Label of the action that fixes the error shown, or null if it has none. */
@get:StringRes
val LocationUiState.errorActionLabelRes: Int?
  get() = R.string.trip_map_turn_on_location.takeIf { canTurnOnLocation }
