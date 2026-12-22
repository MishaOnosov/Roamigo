// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trips

import com.google.firebase.Timestamp
import com.swent.roamigo.model.atZone
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.model.trip.isCompletedOn
import com.swent.roamigo.model.trip.isOrganizer
import com.swent.roamigo.ui.trip.formatTripDateRange
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Converts a highlighted trip into the presentation model used by the main trip card.
 *
 * @param activities the activities belonging to the trip.
 * @param memberInitials the member initials displayed on the card.
 * @param memberCount how many members the trip has.
 * @param now the current date and time used to derive the trip status label.
 * @return the presentation model for the highlighted trip.
 * @receiver the trip being converted.
 */
internal fun Trip.toMainTripUiModel(
    activities: List<Activity>,
    memberInitials: List<String>,
    memberCount: Int,
    now: ZonedDateTime,
    currentUserId: String,
): MainTripUiModel {
  val start = startDate.atZone(now.zone)

  val end = endDate.atZone(now.zone)

  // Both the first and last calendar day belong to the trip.
  val durationDays =
      ChronoUnit.DAYS.between(
              start.toLocalDate(),
              end.toLocalDate(),
          )
          .toInt() + 1

  val stopCount = activities.count { activity -> activity.activityType == ActivityType.ACCEPTED }

  val badge =
      when (status) {
        TripStatus.ACTIVE -> MainTripBadge.InProgress

        TripStatus.PLANNED,
        TripStatus.COMPLETED -> {
          val daysUntilStart =
              ChronoUnit.DAYS.between(
                  now.toLocalDate(),
                  start.toLocalDate(),
              )

          when {
            daysUntilStart < 0 -> MainTripBadge.InProgress
            daysUntilStart == 0L -> MainTripBadge.StartsToday
            else -> MainTripBadge.StartsIn(daysUntilStart.toInt())
          }
        }
      }

  return MainTripUiModel(
      id = uid,
      name = name,
      dateRange = formatTripDateRange(start.toLocalDate(), end.toLocalDate(), TRIPS_HOME_LOCALE),
      durationDays = durationDays,
      stopCount = stopCount,
      memberInitials = memberInitials,
      badge = badge,
      canInvite = isOrganizer(currentUserId),
      memberCount = memberCount,
  )
}

/**
 * Summarises the completed trips among these, from the trips alone.
 *
 * Trips created before destinations stored their country need a network lookup, which the Trips
 * home does not make: the country count is then left out rather than shown too low.
 */
internal fun List<Trip>.toExploredWorldUiModel(now: ZonedDateTime): ExploredWorldUiModel {
  val completed = filter { it.isCompletedOn(now.toLocalDate(), now.zone) }
  val countryCodes = completed.flatMap { trip -> trip.destinations.map { it.countryCode } }
  return ExploredWorldUiModel(
      completedTripCount = completed.size,
      countryCount = countryCodes.toSet().size.takeIf { it > 0 && null !in countryCodes },
  )
}

/**
 * Converts an ongoing or upcoming trip into the secondary card's presentation model.
 *
 * @param memberCount the number of members belonging to the trip.
 * @param now the local date and time used for trip dates and the ongoing indicator.
 * @return the presentation model for the secondary trip.
 * @receiver the trip being converted.
 */
internal fun Trip.toOtherTripUiModel(
    memberCount: Int,
    now: ZonedDateTime,
): OtherTripUiModel {
  val start = startDate.toLocalDate(now.zone)

  val end = endDate.toLocalDate(now.zone)

  return OtherTripUiModel(
      id = uid,
      name = name,
      dateRange = formatTripDateRange(start, end, TRIPS_HOME_LOCALE),
      memberCount = memberCount,
      isInProgress = status == TripStatus.ACTIVE || !start.isAfter(now.toLocalDate()),
  )
}

/**
 * Converts an activity into the presentation model used by the "Next up" section.
 *
 * @param trip the trip used to derive the activity's trip-day number.
 * @param start when the activity starts; only scheduled activities are shown as next.
 * @param zoneId the time zone used when formatting the activity date and time.
 * @return the presentation model for the activity.
 * @receiver the activity being converted.
 */
internal fun Activity.toUiModel(
    trip: Trip,
    start: Timestamp,
    zoneId: ZoneId,
): ActivityCardUiModel {
  val activityDateTime = start.atZone(zoneId)

  val tripStartDate = trip.startDate.toLocalDate(zoneId)

  val dayNumber =
      ChronoUnit.DAYS.between(
              tripStartDate,
              activityDateTime.toLocalDate(),
          )
          .toInt() + 1

  val formatter =
      DateTimeFormatter.ofPattern(
          "EEE d MMM · HH:mm",
          TRIPS_HOME_LOCALE,
      )

  return ActivityCardUiModel(
      id = uid,
      name = name,
      subtitle = "Day $dayNumber · ${activityDateTime.format(formatter)}",
  )
}

/**
 * Locale of the dates on the Trips home. The greeting and the "Day" label are written in English
 * here, so the dates match them.
 */
internal val TRIPS_HOME_LOCALE: Locale = Locale.ENGLISH

/** Today's date as the Trips home header writes it, for example "Thursday, 3 December". */
internal val TODAY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMMM", TRIPS_HOME_LOCALE)

/**
 * Selects the greeting displayed in the screen header for the current time of day.
 *
 * @param now the current local date and time.
 * @return the greeting corresponding to the current time of day.
 */
internal fun greetingFor(now: ZonedDateTime): String =
    when (now.hour) {
      in 5..11 -> "Good morning"
      in 12..17 -> "Good afternoon"
      else -> "Good evening"
    }
