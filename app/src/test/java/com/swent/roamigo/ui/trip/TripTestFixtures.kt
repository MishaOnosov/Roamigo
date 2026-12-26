// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trip

import com.google.firebase.Timestamp
import com.swent.roamigo.model.time.EPOCH
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripStatus
import java.util.Date
import kotlin.time.Instant

/**
 * A trip owned by "me" that starts at 23:30 UTC on 10 December 2026 (already the 11th in Zurich)
 * and ends at [end], for tests of what the trip screen derives from a trip.
 */
internal fun sharedStateTrip(
    end: Instant = Instant.parse("2026-12-20T12:00:00Z"),
    memberIds: List<String> = listOf("me", "friend"),
) =
    Trip(
        uid = "trip",
        name = "Lisbon",
        description = null,
        destinations = emptyList(),
        startDate = Timestamp(Date(Instant.parse("2026-12-10T23:30:00Z").toEpochMilliseconds())),
        endDate = Timestamp(Date(end.toEpochMilliseconds())),
        flexibleDates = false,
        travelMode = TravelMode.GROUP,
        travelerCount = memberIds.size,
        ownerId = "me",
        memberIds = memberIds,
        status = TripStatus.ACTIVE,
        createdAt = Timestamp(Instant.EPOCH.epochSeconds, 0),
    )
