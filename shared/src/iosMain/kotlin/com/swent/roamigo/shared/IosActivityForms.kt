// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.savedstate.read
import com.swent.roamigo.demo.DemoActivityPlaceRepository
import com.swent.roamigo.demo.DemoActivityPopularPlaceRepository
import com.swent.roamigo.demo.DemoSuggestionVoteRepository
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlaceCandidate
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_place_empty
import com.swent.roamigo.shared.resources.activity_place_picker_cancel
import com.swent.roamigo.shared.resources.activity_place_picker_title
import com.swent.roamigo.shared.resources.activity_place_search
import com.swent.roamigo.ui.theme.Spacing
import com.swent.roamigo.ui.trip.TripIcons
import com.swent.roamigo.ui.trip.activity.ActivityFormHost
import com.swent.roamigo.ui.trip.activity.ActivityFormMode
import com.swent.roamigo.ui.trip.activity.ActivityFormTrip
import com.swent.roamigo.ui.trip.activity.EditActivityHost
import com.swent.roamigo.ui.trip.activity.FormPlacePicker
import com.swent.roamigo.ui.trip.activity.PlacePickerRequest
import com.swent.roamigo.ui.trip.addplaces.AddPlacesRoute
import com.swent.roamigo.ui.trip.itinerary.ActivityRemovalViewModel
import com.swent.roamigo.ui.trip.itinerary.PendingActivityRemoval
import com.swent.roamigo.ui.trip.itinerary.activityRemovalUndoWindowMillis
import com.swent.roamigo.ui.trip.sortday.SortDayRoute
import com.swent.roamigo.ui.trip.suggestion.SuggestionFormHost
import com.swent.roamigo.ui.trip.suggestion.SuggestionFormSession
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** What the activity screens of the iOS app need beyond the app's repositories. */
internal class IosActivityForms(dependencies: IosDependencies) {
  val placeRepository = DemoActivityPlaceRepository()
  val popularPlaces = DemoActivityPopularPlaceRepository()
  val suggestionRepository =
      DemoSuggestionVoteRepository(dependencies.tripStore, dependencies.voteRepository)

  /** Removed activities, held for Undo for as long as the app is shown. */
  val removals =
      ActivityRemovalViewModel(dependencies.activityRepository, dependencies.authRepository)

  /** Set when a suggestion was saved, so that the trip page shows the votes. */
  var suggestionAdded by mutableStateOf(false)

  // Replace with the map picker once iOS has one.
  val placePicker: FormPlacePicker = { request, onPlacePicked, onCancel ->
    SamplePlacePicker(placeRepository, request, onPlacePicked, onCancel)
  }
}

/** The destinations that add, edit, suggest and sort activities. */
internal object IosActivityRoute {
  const val NEW = "trip/{tripId}/new_activity/{day}"
  const val EDIT = "trip/{tripId}/activity/{activityId}"
  const val ADD_PLACES = "trip/{tripId}/add_places/{day}"
  const val SORT_DAY = "trip/{tripId}/sort_day/{day}"
  const val SUGGESTION = "trip/{tripId}/suggestion"

  fun newActivity(tripId: String, day: LocalDate) = "trip/$tripId/new_activity/$day"

  fun edit(tripId: String, activityId: String) = "trip/$tripId/activity/$activityId"

  fun addPlaces(tripId: String, day: LocalDate) = "trip/$tripId/add_places/$day"

  fun sortDay(tripId: String, day: LocalDate) = "trip/$tripId/sort_day/$day"

  fun suggestion(tripId: String) = "trip/$tripId/suggestion"
}

private fun NavBackStackEntry.argument(name: String): String =
    arguments?.read { getString(name) }.orEmpty()

internal fun NavGraphBuilder.activityScreens(
    navController: NavHostController,
    dependencies: IosDependencies,
) {
  composable(IosActivityRoute.NEW) { entry ->
    val tripId = entry.argument("tripId")
    val leave = dropUnlessResumed { navController.popBackStack() }
    WithFormTrip(tripId, dependencies) { trip ->
      ActivityFormHost(
          activityRepository = dependencies.activityRepository,
          tripRepository = dependencies.tripRepository,
          mode = ActivityFormMode.Create(tripId, LocalDate.parse(entry.argument("day"))),
          trip = trip,
          onClose = leave,
          onActivitySaved = { leave() },
          placePicker = dependencies.activityForms.placePicker,
          connectivityRepository = dependencies.connectivityRepository,
      )
    }
  }
  composable(IosActivityRoute.EDIT) { entry ->
    val tripId = entry.argument("tripId")
    val leave = dropUnlessResumed { navController.popBackStack() }
    val undoWindow = activityRemovalUndoWindowMillis()
    WithFormTrip(tripId, dependencies) { trip ->
      Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        EditActivityHost(
            activityRepository = dependencies.activityRepository,
            tripId = tripId,
            activityId = entry.argument("activityId"),
            onClose = leave,
        ) { activity ->
          ActivityFormHost(
              activityRepository = dependencies.activityRepository,
              tripRepository = dependencies.tripRepository,
              mode = ActivityFormMode.Edit(tripId, activity),
              trip = trip,
              onClose = leave,
              onActivitySaved = { leave() },
              placePicker = dependencies.activityForms.placePicker,
              onDelete = {
                dependencies.activityForms.removals.remove(
                    PendingActivityRemoval(tripId, activity.uid, activity.name),
                    undoWindow,
                )
                leave()
              },
          )
        }
      }
    }
  }
  composable(IosActivityRoute.ADD_PLACES) { entry ->
    val tripId = entry.argument("tripId")
    val leave = dropUnlessResumed { navController.popBackStack() }
    WithFormTrip(tripId, dependencies) { trip ->
      AddPlacesRoute(
          tripId = tripId,
          trip = trip,
          day = LocalDate.parse(entry.argument("day")),
          activityRepository = dependencies.activityRepository,
          tripRepository = dependencies.tripRepository,
          placeRepository = dependencies.activityForms.placeRepository,
          onClose = leave,
          onAdded = { leave() },
          onAddOne = { shown ->
            // The single form takes the grid's place, so going back returns to the trip.
            navController.navigate(IosActivityRoute.newActivity(tripId, shown)) {
              popUpTo(IosActivityRoute.ADD_PLACES) { inclusive = true }
            }
          },
          popularPlaces = dependencies.activityForms.popularPlaces,
          connectivityRepository = dependencies.connectivityRepository,
      )
    }
  }
  composable(IosActivityRoute.SORT_DAY) { entry ->
    val leave = dropUnlessResumed { navController.popBackStack() }
    SortDayRoute(
        tripId = entry.argument("tripId"),
        day = LocalDate.parse(entry.argument("day")),
        activityRepository = dependencies.activityRepository,
        onClose = leave,
    )
  }
  composable(IosActivityRoute.SUGGESTION) { entry ->
    val tripId = entry.argument("tripId")
    val leave = dropUnlessResumed { navController.popBackStack() }
    val userId = dependencies.authRepository.getCurrentUser()?.uid
    WithFormTrip(tripId, dependencies) { trip ->
      SuggestionFormHost(
          repository = dependencies.activityForms.suggestionRepository,
          tripId = tripId,
          trip = trip,
          onClose = leave,
          isCurrent = { navController.currentBackStackEntry == entry },
          onSaved = {
            dependencies.activityForms.suggestionAdded = true
            leave()
          },
          session =
              SuggestionFormSession(
                  dependencies.authRepository,
                  dependencies.tripRepository,
                  userId,
              ),
          onAccountInvalidated = leave,
          placePicker = dependencies.activityForms.placePicker,
      )
    }
  }
}

/** Shows [content] with the header details of the trip, once they are read. */
@Composable
private fun WithFormTrip(
    tripId: String,
    dependencies: IosDependencies,
    content: @Composable (ActivityFormTrip) -> Unit,
) {
  val trip by
      produceState<ActivityFormTrip?>(null, tripId) {
        val zone = ZonedClock.systemDefaultZone().zone
        value =
            dependencies.tripRepository.getTrip(tripId)?.let {
              ActivityFormTrip(
                  it.name,
                  it.startDate.toLocalDate(zone),
                  it.endDate.toLocalDate(zone),
              )
            }
      }
  trip?.let { content(it) }
}

/** A search of the sample places, until iOS has the map picker. */
@Composable
private fun SamplePlacePicker(
    places: DemoActivityPlaceRepository,
    request: PlacePickerRequest,
    onPlacePicked: (TripLocation) -> Unit,
    onCancel: () -> Unit,
) {
  var query by rememberSaveable { mutableStateOf("") }
  val results by
      produceState(emptyList<PlaceCandidate>(), query) {
        value =
            places.searchPlaces(
                query,
                request.searchArea?.proximity,
                request.searchArea?.countryCodes.orEmpty(),
            )
      }
  var picking by rememberSaveable { mutableStateOf<String?>(null) }
  LaunchedEffect(picking) {
    val chosen = results.firstOrNull { it.id == picking } ?: return@LaunchedEffect
    onPlacePicked(places.resolvePlace(chosen).toTripLocation())
  }
  Column(
      Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .imePadding()
          .padding(horizontal = Spacing.screenPadding, vertical = Spacing.medium),
      verticalArrangement = Arrangement.spacedBy(Spacing.medium),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
          stringResource(Res.string.activity_place_picker_title),
          Modifier.weight(1f).semantics { heading() },
          style = MaterialTheme.typography.headlineSmall,
      )
      IconButton(onCancel) {
        Icon(
            TripIcons.FilledClose,
            contentDescription = stringResource(Res.string.activity_place_picker_cancel),
        )
      }
    }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(Res.string.activity_place_search)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (results.isEmpty()) Text(stringResource(Res.string.activity_place_empty))
    LazyColumn {
      items(results, key = { it.id }) { candidate ->
        Column(
            Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable { picking = candidate.id }
                .padding(vertical = Spacing.small)
        ) {
          Text(candidate.name, style = MaterialTheme.typography.titleMedium)
          candidate.address?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
