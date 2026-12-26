// AI assistance was used for implementation support.
package com.swent.roamigo.model

import com.google.firebase.Timestamp
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Converts a domain date to the timestamp stored in Firestore. */
internal fun Instant.toFirebaseTimestamp(): Timestamp = Timestamp(epochSeconds, nanosecondsOfSecond)

/**
 * Converts a stored timestamp into the time value used by presentation code. Going through
 * [Timestamp.toDate] would discard sub-millisecond precision.
 */
internal fun Timestamp.toDomainInstant(): Instant =
    Instant.fromEpochSeconds(seconds, nanoseconds.toLong())

/** The stored timestamp as a date and time in [zone]. */
internal fun Timestamp.toLocalDateTime(zone: TimeZone): LocalDateTime =
    toDomainInstant().toLocalDateTime(zone)

/** The calendar day of the stored timestamp in [zone]. */
internal fun Timestamp.toLocalDate(zone: TimeZone): LocalDate = toLocalDateTime(zone).date
