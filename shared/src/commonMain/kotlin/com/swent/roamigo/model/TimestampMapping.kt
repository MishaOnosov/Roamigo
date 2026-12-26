// AI assistance was used for implementation support.
package com.swent.roamigo.model

import com.swent.roamigo.model.Timestamp
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Converts a domain date to the timestamp stored in Firestore. */
fun Instant.toFirebaseTimestamp(): Timestamp = Timestamp(epochSeconds, nanosecondsOfSecond)

/**
 * Converts a stored timestamp into the time value used by presentation code. Going through
 * [Timestamp.toDate] would discard sub-millisecond precision.
 */
fun Timestamp.toDomainInstant(): Instant =
    Instant.fromEpochSeconds(seconds, nanoseconds.toLong())

/** The stored timestamp as a date and time in [zone]. */
fun Timestamp.toLocalDateTime(zone: TimeZone): LocalDateTime =
    toDomainInstant().toLocalDateTime(zone)

/** The calendar day of the stored timestamp in [zone]. */
fun Timestamp.toLocalDate(zone: TimeZone): LocalDate = toLocalDateTime(zone).date
