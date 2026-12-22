// AI assistance was used for implementation support.
package com.swent.roamigo.ui

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModelProvider
import com.swent.roamigo.R
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.trips.TripsUiState
import com.swent.roamigo.ui.trips.TripsViewModel

/**
 * Opens the photos of the trip shown on the Trips home card, or tells why there is none.
 *
 * The trip comes from the state Trips home already holds, so the button always agrees with the card
 * and reads nothing itself.
 */
internal fun openHomeTripPhotos(env: NavGraphEnvironment) {
  val home = homeTripsState(env)
  val tripId = home?.mainTrip?.id
  if (tripId != null) {
    navigateRoot(env.navController, Route.tripPhotos(tripId))
    return
  }
  // Without Trips home behind this screen, as after opening a link, the user chooses the trip
  // there.
  if (home == null) leaveForTrips(env.navController)
  Toast.makeText(env.context, noHomeTripMessage(home), Toast.LENGTH_LONG).show()
}

@StringRes
internal fun noHomeTripMessage(home: TripsUiState?): Int =
    when {
      home == null -> R.string.trips_photos_choose_trip
      home.isLoading -> R.string.trips_photos_loading
      home.errorMessage != null -> R.string.trips_photos_load_error
      else -> R.string.trips_photos_no_trip
    }

/**
 * What Trips home shows, or `null` when it is not on the back stack.
 *
 * It is the ViewModel of `TripsRoute`: same owner, class and default key. It is only created here
 * when the process was restored on another screen, and Trips home then uses this one.
 */
private fun homeTripsState(env: NavGraphEnvironment): TripsUiState? {
  val entry =
      try {
        env.navController.getBackStackEntry(Route.TRIPS)
      } catch (_: IllegalArgumentException) {
        return null
      }
  val factory =
      TripsViewModel.factory(
          tripRepository = env.tripRepository,
          userRepository = env.userRepository,
          destinationRepository = env.destinationRepository,
          authRepository = env.authRepository,
          weatherRepository = env.weatherRepository,
      )
  return ViewModelProvider.create(entry, factory)[TripsViewModel::class].uiState.value
}
