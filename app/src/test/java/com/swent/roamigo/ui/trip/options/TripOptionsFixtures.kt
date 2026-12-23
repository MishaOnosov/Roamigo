// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import com.google.firebase.Timestamp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.toFirebaseTimestamp
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripStatus
import java.time.LocalDate
import java.time.ZoneId

internal val lisbon = TripLocation(38.72509, -9.1498, "Lisbon", "PT", "geonames:2267057")
internal val porto = TripLocation(41.14961, -8.61099, "Porto", "PT", "geonames:2735943")

/** The trip "Lisbon & Porto" that Alex organises for Sam and Mia, from [start] to [end]. */
internal fun lisbonAndPorto(start: LocalDate, end: LocalDate, zone: ZoneId) =
    Trip(
        uid = "trip",
        name = "Lisbon & Porto",
        description = null,
        destinations = listOf(lisbon, porto),
        startDate = start.atStartOfDay(zone).toInstant().toFirebaseTimestamp(),
        endDate = end.atStartOfDay(zone).toInstant().toFirebaseTimestamp(),
        flexibleDates = false,
        travelMode = TravelMode.GROUP,
        travelerCount = 3,
        ownerId = "alex",
        memberIds = listOf("alex", "sam", "mia"),
        status = TripStatus.PLANNED,
        createdAt = Timestamp(0, 0),
    )

/** An activity at noon on [day], or a suggestion without a time when it is `null`. */
internal fun plannedOn(
    day: LocalDate?,
    zone: ZoneId,
    type: ActivityType = ActivityType.ACCEPTED,
) =
    Activity(
        uid = "$type-$day",
        tripId = "trip",
        activityType = type,
        name = "Tram 28",
        description = null,
        location = lisbon,
        startTime = day?.atTime(12, 0)?.atZone(zone)?.toInstant()?.toFirebaseTimestamp(),
        endTime = null,
        createdByUserId = "alex",
        creationTime = Timestamp(0, 0),
        linkedVoteId = null,
    )
