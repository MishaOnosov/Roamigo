// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityRepository

/**
 * Loads the accepted activity [activityId] of [tripId], then shows it in the activity form in Edit
 * mode.
 *
 * The form needs the stored activity to start: [ActivityFormMode.Edit] fills its fields, keeps an
 * unchanged start instant and the activity's length from it. So this route reads the activity first
 * and only then hands it to [ActivityFormRoute], which does everything else, including saving, the
 * place picker and the discard confirmation.
 *
 * @param trip the trip shown in the form header.
 * @param onClose called when the user leaves without saving, or when the activity cannot be opened.
 * @param onActivitySaved called once with the ID of the changed activity.
 * @param onActivityDeleted called once the user confirmed deleting the activity.
 */
@Composable
fun EditActivityRoute(
    activityRepository: ActivityRepository,
    tripRepository: TripRepository,
    placeRepository: PlaceRepository,
    tripId: String,
    activityId: String,
    trip: ActivityFormTrip,
    onClose: () -> Unit,
    onActivitySaved: (String) -> Unit,
    onActivityDeleted: (Activity) -> Unit,
    modifier: Modifier = Modifier,
) {
  EditActivityHost(activityRepository, tripId, activityId, onClose, modifier) { activity ->
    ActivityFormRoute(
        activityRepository = activityRepository,
        tripRepository = tripRepository,
        placeRepository = placeRepository,
        mode = ActivityFormMode.Edit(tripId, activity),
        trip = trip,
        onClose = onClose,
        onActivitySaved = onActivitySaved,
        modifier = modifier,
        onDelete = { onActivityDeleted(activity) },
    )
  }
}
