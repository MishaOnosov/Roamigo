// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

// Short forms of the kotlinx-datetime arithmetic the app uses often. Adding months keeps the day of
// the month where it exists and otherwise takes the month's last day.

fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

fun LocalDate.plusDays(days: Long): LocalDate = plus(days, DateTimeUnit.DAY)

fun LocalDate.minusDays(days: Int): LocalDate = minus(days, DateTimeUnit.DAY)

fun LocalDate.minusDays(days: Long): LocalDate = minus(days, DateTimeUnit.DAY)

fun LocalDate.plusMonths(months: Int): LocalDate = plus(months, DateTimeUnit.MONTH)

fun LocalDate.plusMonths(months: Long): LocalDate = plus(months, DateTimeUnit.MONTH)

fun LocalDate.minusMonths(months: Int): LocalDate = minus(months, DateTimeUnit.MONTH)

fun LocalDate.minusMonths(months: Long): LocalDate = minus(months, DateTimeUnit.MONTH)

fun LocalDate.isBefore(other: LocalDate): Boolean = this < other

fun LocalDate.isAfter(other: LocalDate): Boolean = this > other

fun LocalTime.isBefore(other: LocalTime): Boolean = this < other

fun LocalTime.isAfter(other: LocalTime): Boolean = this > other

fun LocalDateTime.isBefore(other: LocalDateTime): Boolean = this < other

fun LocalDateTime.isAfter(other: LocalDateTime): Boolean = this > other

fun Instant.isBefore(other: Instant): Boolean = this < other

fun Instant.isAfter(other: Instant): Boolean = this > other

fun YearMonth.isBefore(other: YearMonth): Boolean = this < other

fun YearMonth.isAfter(other: YearMonth): Boolean = this > other

fun YearMonth.plusMonths(months: Int): YearMonth = plus(months, DateTimeUnit.MONTH)

fun YearMonth.plusMonths(months: Long): YearMonth = plus(months, DateTimeUnit.MONTH)

fun YearMonth.minusMonths(months: Int): YearMonth = minus(months, DateTimeUnit.MONTH)

fun YearMonth.minusMonths(months: Long): YearMonth = minus(months, DateTimeUnit.MONTH)

fun Instant.plusSeconds(seconds: Int): Instant = this + seconds.seconds

fun Instant.plusSeconds(seconds: Long): Instant = this + seconds.seconds

fun Instant.minusSeconds(seconds: Int): Instant = this - seconds.seconds

fun Instant.minusSeconds(seconds: Long): Instant = this - seconds.seconds

fun Instant.plusMillis(millis: Long): Instant = this + millis.milliseconds

fun Instant.plusNanos(nanos: Long): Instant = this + nanos.nanoseconds

/** This instant without the digits below a microsecond, the precision Firestore keeps. */
fun Instant.truncatedToMicros(): Instant =
    Instant.fromEpochSeconds(epochSeconds, nanosecondsOfSecond / 1_000 * 1_000)

/** The day this instant falls on in [zone]. */
fun Instant.toLocalDate(zone: TimeZone): LocalDate = toLocalDateTime(zone).date

/** The wall-clock time of this instant in [zone]. */
fun Instant.toLocalTime(zone: TimeZone): LocalTime = toLocalDateTime(zone).time

/** 1970-01-01T00:00:00Z. */
val Instant.Companion.EPOCH: Instant
  get() = fromEpochSeconds(0)

private const val SECONDS_PER_DAY = 86_400L

/** The time of day [minutes] later, going round midnight. */
fun LocalTime.plusMinutes(minutes: Long): LocalTime =
    LocalTime.fromNanosecondOfDay(
        (toNanosecondOfDay() + (minutes * 60).mod(SECONDS_PER_DAY) * 1_000_000_000) %
            (SECONDS_PER_DAY * 1_000_000_000)
    )

fun LocalTime.minusMinutes(minutes: Long): LocalTime = plusMinutes(-minutes)
