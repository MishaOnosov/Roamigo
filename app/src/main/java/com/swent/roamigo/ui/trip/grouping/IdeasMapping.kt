// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.place.categorizeActivity
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.ui.trip.TripActivityState
import com.swent.roamigo.ui.trip.voting.SuggestionOutcome
import com.swent.roamigo.ui.trip.voting.SuggestionVotingState
import kotlin.math.abs

/**
 * The places suggested for the trip that are on no day yet, oldest first, from the plan's
 * [activityState] and what [voting] knows about the suggestions.
 *
 * Left out: rejected and converted suggestions, those in [hiddenActivityIds], whose removal is
 * pending, and places the plan already has. A suggestion whose vote is unknown stays, as does one
 * with a proposed time. A place suggested twice is listed once. [photos] and [descriptions] are by
 * activity ID.
 */
fun ideasOf(
    activityState: TripActivityState,
    voting: SuggestionVotingState = SuggestionVotingState(),
    hiddenActivityIds: Set<String> = emptySet(),
    photos: Map<String, PlacePhoto> = emptyMap(),
    descriptions: Map<String, String> = emptyMap(),
): List<PlaceSquareItem> {
  val activities =
      activityState.snapshot?.activities.orEmpty().filterNot { it.uid in hiddenActivityIds }
  val decided =
      voting.suggestions
          .filter {
            it.outcome == SuggestionOutcome.REJECTED || it.outcome == SuggestionOutcome.CONVERTED
          }
          .map { it.activity.uid }
          .toSet()
  val planned = activities.filter { it.activityType == ActivityType.ACCEPTED }.map { it.location }
  val listed = mutableListOf<TripLocation>()
  return activities
      .filter { it.activityType == ActivityType.SUGGESTION && it.uid !in decided }
      .sortedWith(compareBy<Activity> { it.creationTime }.thenBy { it.uid })
      .filter { suggestion ->
        val place = suggestion.location
        val isNew = (planned + listed).none { it.isSamePlaceAs(place) }
        if (isNew) listed += place
        isNew
      }
      .map { it.toSquare(photos[it.uid], descriptions[it.uid]) }
}

private fun Activity.toSquare(photo: PlacePhoto?, placeDescription: String?): PlaceSquareItem {
  // The activity's own description is what the author typed, not what the place is.
  val byName = categorizeActivity(name, placeDescription)
  return PlaceSquareItem(
      id = uid,
      name = name,
      category =
          if (byName == ActivityCategory.OTHER) categorizeActivity(location.name) else byName,
      detail = location.name.takeUnless { it.equals(name, ignoreCase = true) },
      photo = photo,
  )
}

/** Same name at nearly the same position, so that two branches of one chain stay apart. */
private fun TripLocation.isSamePlaceAs(other: TripLocation): Boolean =
    name.equals(other.name, ignoreCase = true) &&
        abs(latitude - other.latitude) < SAME_PLACE_DEGREES &&
        abs(longitude - other.longitude) < SAME_PLACE_DEGREES

// About a hundred metres.
private const val SAME_PLACE_DEGREES = 0.001
