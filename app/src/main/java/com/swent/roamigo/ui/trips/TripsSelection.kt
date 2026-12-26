// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trips

import com.swent.roamigo.model.time.ZonedMoment
import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.model.trip.isCompletedOn
import com.swent.roamigo.model.trip.sortedByStartDate
import kotlin.time.Duration.Companion.seconds

/**
 * Selects the trip that should be highlighted on the Trips Home screen.
 *
 * An active trip takes priority, followed by an ongoing trip and then the closest upcoming trip.
 * End dates determine eligibility, even when the stored status is already COMPLETED.
 *
 * @param trips the trips available to the current user.
 * @param now the current date and time used to determine trip eligibility.
 * @return the trip to highlight, or `null` when no eligible trip exists.
 */
internal fun selectMainTrip(
    trips: List<Trip>,
    now: ZonedMoment,
): Trip? {
  val eligibleTrips = trips.filter { !it.isCompletedOn(now.date, now.zone) }
  val activeTrip =
      eligibleTrips
          .filter { trip -> trip.status == TripStatus.ACTIVE }
          .maxByOrNull { trip -> trip.startDate.seconds }

  if (activeTrip != null) {
    return activeTrip
  }

  return eligibleTrips
      .filter { trip ->
        val tripStartDate = trip.startDate.toLocalDate(now.zone)

        tripStartDate.isBefore(now.date)
      }
      .maxByOrNull { trip -> trip.startDate.seconds }
      ?: eligibleTrips.minByOrNull { trip -> trip.startDate.seconds }
}

/**
 * Selects the closest accepted activity that has not started yet.
 *
 * Suggested activities, activities without a start time, and accepted activities in the past are
 * excluded.
 *
 * @param activities the activities belonging to the highlighted trip.
 * @param now the current date and time used to determine whether an activity is upcoming.
 * @return the closest eligible activity, or `null` when none exists.
 */
internal fun selectNextActivity(
    activities: List<Activity>,
    now: ZonedMoment,
): Activity? =
    activities
        .mapNotNull { activity -> activity.startTime?.let { start -> activity to start } }
        .filter { (activity, start) ->
          activity.activityType == ActivityType.ACCEPTED &&
              !start.toDomainInstant().isBefore(now.instant)
        }
        .minByOrNull { (_, start) -> start }
        ?.first

/**
 * Selects the remaining ongoing and upcoming trips that are not currently highlighted.
 *
 * The returned trips are ordered chronologically by start date.
 *
 * @param trips the trips available to the current user.
 * @param mainTrip the currently highlighted trip, or `null` when none is highlighted.
 * @param now the current date and time used to determine trip eligibility.
 * @return the remaining eligible trips in chronological order.
 */
internal fun selectOtherTrips(
    trips: List<Trip>,
    mainTrip: Trip?,
    now: ZonedMoment,
): List<Trip> =
    trips
        .filter { trip -> trip.uid != mainTrip?.uid && !trip.isCompletedOn(now.date, now.zone) }
        .sortedByStartDate()
