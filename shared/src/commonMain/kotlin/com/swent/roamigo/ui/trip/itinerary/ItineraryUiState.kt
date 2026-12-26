// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.itinerary

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.trip.activity.ActivitySyncFailure
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * What the Plan tab shows: the trip days, the accepted activities of the selected one, and how many
 * suggestions are waiting for votes.
 */
sealed interface ItineraryUiState {
  /** The activities are loading for the first time. */
  data object Loading : ItineraryUiState

  /** The activities could not be loaded and nothing is available to show. */
  data object Error : ItineraryUiState

  /** The current itinerary is unavailable offline. */
  data object Unavailable : ItineraryUiState

  /** The trip doesn't exist or isn't visible to the user, so there is no plan to retry. */
  data object TripNotFound : ItineraryUiState

  /** The trip has no locally available copy while offline. */
  data object TripUnavailableOffline : ItineraryUiState

  /**
   * The plan is available, possibly with an outdated or empty day.
   *
   * @property days every day offered as a chip, in calendar order.
   * @property selectedDay the day the plan opens on, or `null` when [days] is empty.
   * @property activitiesByDay the activities of each day that has some, ordered by start time.
   * @property hasActivities whether the trip has at least one activity on any day.
   * @property refreshFailed whether live updates of the activities stopped; the last known plan is
   *   still shown.
   * @property waitingSuggestions how many suggestions still have an open vote, or 0 while the votes
   *   are unknown: before they first load, or after their updates stopped.
   * @property unplacedFailures the operation IDs of the saved changes the server refused whose
   *   activity is not in the plan, such as a refused creation, told in one line.
   * @property dismissFailed whether the last dismissal of a refused change failed, told once until
   *   [ItineraryViewModel.onDismissFailureShown].
   */
  data class Ready(
      val days: List<LocalDate>,
      val selectedDay: LocalDate?,
      val activitiesByDay: Map<LocalDate, List<ItineraryActivity>>,
      val hasActivities: Boolean,
      val refreshFailed: Boolean = false,
      val waitingSuggestions: Int = 0,
      val unplacedFailures: Set<String> = emptySet(),
      val dismissFailed: Boolean = false,
  ) : ItineraryUiState {
    /** The activities of [selectedDay]. */
    val activities: List<ItineraryActivity>
      get() = activitiesByDay[selectedDay].orEmpty()
  }
}

/**
 * One row of the plan.
 *
 * @property id the activity ID, used to identify the row.
 * @property location the activity's place.
 * @property startTime the local start time in the plan's zone.
 * @property photo the photo of the place once found, or `null` while it loads and when none
 *   matches.
 * @property syncFailure why the server refused the latest change saved offline for this activity,
 *   shown under its row, or `null`.
 * @property status whether the plan everyone sees includes this activity as shown, or `null` while
 *   that is unknown.
 */
data class ItineraryActivity(
    val id: String,
    val name: String,
    val location: TripLocation,
    val startTime: LocalTime,
    val photo: PlacePhoto? = null,
    val syncFailure: ActivitySyncFailure? = null,
    val status: ItineraryActivityStatus? = null,
) {
  /** The name of the activity's place. */
  val locationName: String
    get() = location.name
}

/** How far an activity of the plan has reached the rest of the group. */
enum class ItineraryActivityStatus {
  /** Part of the group's plan, with no change waiting on this device. */
  CONFIRMED,

  /** A change made on this device still waits to be sent. */
  WAITING,

  /** The server refused the latest change made on this device. */
  REFUSED,
}
