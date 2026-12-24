// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.swent.roamigo.R
import com.swent.roamigo.RoamigoApplication
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.SuggestionVoteRepository
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.navigation.activityFormDay
import com.swent.roamigo.ui.navigation.activityFormTrip
import com.swent.roamigo.ui.navigation.activityId
import com.swent.roamigo.ui.navigation.isReadOnly
import com.swent.roamigo.ui.navigation.tripId
import com.swent.roamigo.ui.navigation.tripIdOrNull
import com.swent.roamigo.ui.trip.activity.ActivityFormMode
import com.swent.roamigo.ui.trip.activity.ActivityFormRoute
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip
import com.swent.roamigo.ui.trip.activity.EditActivityRoute
import com.swent.roamigo.ui.trip.addplaces.AddPlacesRoute
import com.swent.roamigo.ui.trip.itinerary.PendingActivityRemoval
import com.swent.roamigo.ui.trip.itinerary.activityRemovalUndoWindowMillis
import com.swent.roamigo.ui.trip.sortday.SortDayRoute
import com.swent.roamigo.ui.trip.suggestion.SuggestionFormRoute
import com.swent.roamigo.ui.trip.suggestion.SuggestionFormSession

/** The forms that add an activity or a suggestion to a trip, and the one that edits an activity. */
internal fun NavGraphBuilder.activityFormsGraph(env: NavGraphEnvironment) {
  val navController = env.navController
  composable(Route.NEW_ACTIVITY) { entry ->
    val tripId = entry.tripId()
    val trip = remember(entry) { entry.activityFormTrip() }
    val day = remember(entry) { entry.activityFormDay() }
    val places = rememberPlaceRepository(env.placeRepository)
    env.SignedIn {
      // Ignores a second ✕ or back during the exit animation, which would also pop the trip.
      val leave = dropUnlessResumed { navController.popBackStack() }
      ActivityFormRoute(
          activityRepository = env.activityRepository,
          tripRepository = env.tripRepository,
          placeRepository = places,
          mode = ActivityFormMode.Create(tripId, defaultDate = day),
          trip = trip,
          onClose = leave,
          onActivitySaved = { leave() },
          placePhotos = env.placePhotoRepository,
          popularPlaces = env.popularPlaceRepository,
          connectivityRepository = env.connectivityRepository,
      )
    }
  }
  composable(Route.ADD_PLACES) { entry ->
    val tripId = entry.tripId()
    val trip = remember(entry) { entry.activityFormTrip() }
    val day = remember(entry) { entry.activityFormDay() ?: trip.startDate }
    val places = rememberPlaceRepository(env.placeRepository)
    env.SignedIn {
      val leave = dropUnlessResumed { navController.popBackStack() }
      AddPlacesRoute(
          tripId = tripId,
          trip = trip,
          day = day,
          activityRepository = env.activityRepository,
          tripRepository = env.tripRepository,
          placeRepository = places,
          onClose = leave,
          onAdded = { leave() },
          onAddOne = { shown ->
            // The single form takes the grid's place, so Back returns to the trip.
            navController.navigate(Route.newActivity(tripId, trip, shown)) {
              popUpTo(Route.ADD_PLACES) { inclusive = true }
            }
          },
          popularPlaces = env.popularPlaceRepository,
          placePhotos = env.placePhotoRepository,
          connectivityRepository = env.connectivityRepository,
      )
    }
  }
  composable(Route.SORT_DAY) { entry ->
    val tripId = entry.tripId()
    val day = remember(entry) { requireNotNull(entry.activityFormDay()) }
    env.SignedIn {
      val leave = dropUnlessResumed { navController.popBackStack() }
      SortDayRoute(
          tripId = tripId,
          day = day,
          activityRepository = env.activityRepository,
          onClose = leave,
          placePhotos = env.placePhotoRepository,
      )
    }
  }
  composable(Route.NEW_SUGGESTION) { entry ->
    SuggestionDestination(
        entry,
        navController,
        env.authRepository,
        env.tripRepository,
        env.suggestionVoteRepository,
        rememberPlaceRepository(env.placeRepository),
    )
  }
  composable(Route.EDIT_ACTIVITY) { entry ->
    val tripId = entry.tripId()
    val activityId = entry.activityId()
    val trip = remember(entry) { entry.activityFormTrip() }
    val places = rememberPlaceRepository(env.placeRepository)
    val undoWindow = activityRemovalUndoWindowMillis()
    env.SignedIn {
      val leave = dropUnlessResumed { navController.popBackStack() }
      EditActivityRoute(
          activityRepository = env.activityRepository,
          tripRepository = env.tripRepository,
          placeRepository = places,
          tripId = tripId,
          activityId = activityId,
          trip = trip,
          onClose = leave,
          onActivitySaved = { leave() },
          onActivityDeleted = { activity ->
            env.activityRemovals.remove(
                PendingActivityRemoval(tripId, activity.uid, activity.name),
                undoWindow,
            )
            leave()
          },
      )
    }
  }
}

/** Returns [injected], or the app-wide place repository when none was injected. */
@Composable
internal fun rememberPlaceRepository(injected: PlaceRepository?): PlaceRepository {
  val context = LocalContext.current
  return injected
      ?: remember(context) { (context.applicationContext as RoamigoApplication).placeRepository }
}

internal fun NavHostController.openTripForm(
    origin: NavBackStackEntry,
    route: String,
): NavBackStackEntry? {
  // A second tap during the transition would stack another form above the first one.
  if (currentBackStackEntry != origin) return null
  navigate(route)
  return currentBackStackEntry
}

internal fun openSuggestionForm(
    origin: NavBackStackEntry,
    navController: NavHostController,
    author: String,
    trip: ActivityFormTrip,
) {
  val form =
      navController.openTripForm(origin, Route.newSuggestion(origin.tripId(), trip)) ?: return
  // Persist the opening account and entry rather than inferring them during restoration.
  form.savedStateHandle[SUGGESTION_ORIGIN_KEY] = origin.id
  form.savedStateHandle[SUGGESTION_AUTHOR_KEY] = author
}

@Composable
internal fun suggestionAwareVoteRead(
    entry: NavBackStackEntry,
    markRead: (() -> Unit)?,
): (() -> Unit)? {
  if (markRead == null) return null
  val suppressed = entry.savedStateHandle.getStateFlow(SUGGESTION_RETURN_KEY, false)
  val returningFromSuggestion by suppressed.collectAsStateWithLifecycle()
  if (returningFromSuggestion) return null
  return { if (!suppressed.value) markRead() }
}

@Composable
internal fun SuggestionDestination(
    entry: NavBackStackEntry,
    navController: NavHostController,
    authRepository: AuthRepository,
    tripRepository: TripRepository,
    repository: SuggestionVoteRepository,
    places: PlaceRepository,
) {
  val tripId = entry.tripId()
  val trip = remember(entry) { entry.activityFormTrip() }
  val session =
      SuggestionFormSession(
          authRepository,
          tripRepository,
          entry.savedStateHandle.get<String>(SUGGESTION_AUTHOR_KEY),
          readOnly = suggestionOrigin(entry, navController)?.isReadOnly() == true,
      )
  val leave = dropUnlessResumed {
    if (navController.currentBackStackEntry == entry) {
      val returnedToTrip =
          suggestionOrigin(entry, navController) != null && navController.popBackStack()
      if (!returnedToTrip) leaveForTrips(navController)
    }
  }
  SuggestionFormRoute(
      repository = repository,
      placeRepository = places,
      tripId = tripId,
      trip = trip,
      session = session,
      onClose = leave,
      isCurrent = { navController.currentBackStackEntry == entry },
      onAccountInvalidated = leaveInvalidSuggestion(navController, authRepository),
      onSaved = {
        // A confirmed write without a matching origin must not notify another trip.
        suggestionOrigin(entry, navController)?.let {
          it.savedStateHandle[SUGGESTION_CREATED_KEY] = session.userId
          // The automatic return to Votes is independent of the notification read action.
          if (it.destination.route == Route.TRIP_DETAILS_FOR_VOTE) {
            it.savedStateHandle[SUGGESTION_RETURN_KEY] = true
          }
        }
        leave()
      },
  )
}

internal fun leaveInvalidSuggestion(
    navController: NavHostController,
    authRepository: AuthRepository,
): () -> Unit = {
  if (authRepository.getCurrentUser() == null) redirectToAuthentication(navController)
  else leaveForTrips(navController)
}

internal fun consumeSuggestionResult(
    entry: NavBackStackEntry,
    authRepository: AuthRepository,
    context: Context,
): Boolean {
  val author = entry.savedStateHandle.get<String>(SUGGESTION_CREATED_KEY) ?: return false
  entry.savedStateHandle[SUGGESTION_CREATED_KEY] = null
  if (authRepository.getCurrentUser()?.uid != author) return false
  // Selecting Votes takes the Plan tab's Undo snackbar host out of composition.
  Toast.makeText(context, R.string.suggestion_added, Toast.LENGTH_SHORT).show()
  return true
}

internal fun suggestionOrigin(entry: NavBackStackEntry, navController: NavController) =
    navController.previousBackStackEntry?.takeIf {
      it.id == entry.savedStateHandle.get<String>(SUGGESTION_ORIGIN_KEY) &&
          it.tripIdOrNull() == entry.tripId() &&
          (it.destination.route == Route.TRIP_DETAILS ||
              it.destination.route == Route.TRIP_DETAILS_FOR_VOTE)
    }

/** The account that opened the form, stored on the suggestion form entry. */
internal const val SUGGESTION_AUTHOR_KEY = "suggestion_author"

/** The originating trip entry ID, stored on the suggestion form entry. */
internal const val SUGGESTION_ORIGIN_KEY = "suggestion_origin"

/** The author of the saved suggestion, stored on the trip entry until confirmation is consumed. */
internal const val SUGGESTION_CREATED_KEY = "suggestion_created"

/**
 * Stored on the notification trip entry so the automatic return to Votes leaves its highlighted
 * notification unread until the user explicitly selects Votes.
 */
internal const val SUGGESTION_RETURN_KEY = "suggestion_return"
