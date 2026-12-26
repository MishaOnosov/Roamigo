// AI assistance was used for implementation support.
package com.swent.roamigo.model.time

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/** A [Clock] that also says in which time zone its days are read. */
interface ZonedClock : Clock {
  val zone: TimeZone

  /** The current day in [zone]. */
  fun today(): LocalDate = todayIn(zone)

  companion object {
    /** The system clock in the device's zone, as it is when this is called. */
    fun systemDefaultZone(): ZonedClock = system(TimeZone.currentSystemDefault())

    fun systemUTC(): ZonedClock = system(TimeZone.UTC)

    fun system(zone: TimeZone): ZonedClock =
        object : ZonedClock {
          override val zone = zone

          override fun now() = Clock.System.now()
        }

    /** A clock that always reads [instant]. */
    fun fixed(instant: Instant, zone: TimeZone): ZonedClock =
        object : ZonedClock {
          override val zone = zone

          override fun now() = instant
        }
  }
}

/** The current day on the device. */
fun currentDay(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** One instant as read in one time zone, taken once so that a screen agrees with itself. */
data class ZonedMoment(val instant: Instant, val zone: TimeZone) {
  val dateTime: LocalDateTime
    get() = instant.toLocalDateTime(zone)

  val date: LocalDate
    get() = dateTime.date
}

/** What this clock reads now, in its zone. */
fun ZonedClock.moment(): ZonedMoment = ZonedMoment(now(), zone)
