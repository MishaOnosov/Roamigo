// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.time.plusMinutes
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.LocalTime

/** Something already on a day: when it starts, and when it ends if that is known. */
data class BusyTime(val start: LocalTime, val end: LocalTime? = null)

/**
 * A start time for one more activity on a day that already has [busy] ones: the first of the usual
 * times that leaves room around them, else the first free half hour of the daytime, else noon.
 */
fun suggestTime(busy: Collection<BusyTime>): LocalTime =
    USUAL_TIMES.firstOrNull { it.isFree(busy, ROOM_MINUTES) }
        ?: generateSequence(DAY_START) { it.plusMinutes(HALF_HOUR) }
            .takeWhile { it <= DAY_END }
            .firstOrNull { it.isFree(busy, HALF_HOUR) }
        ?: FALLBACK

// Both starts need the room between them, and nothing may start inside another activity.
private fun LocalTime.isFree(busy: Collection<BusyTime>, room: Long): Boolean = busy.all {
  val from = it.start.minutes() - room
  val until = maxOf(it.start.minutes() + room, it.end?.minutes() ?: 0)
  minutes() <= from || minutes() >= until
}

private fun LocalTime.minutes() = hour * 60L + minute

private const val ROOM_MINUTES = 90L
private const val HALF_HOUR = 30L
private val DAY_START = LocalTime(8, 0)
private val DAY_END = LocalTime(22, 0)
private val FALLBACK = LocalTime(12, 0)
private val USUAL_TIMES =
    listOf("09:00", "11:30", "15:00", "17:30", "20:00", "10:00", "13:00", "14:00", "16:00")
        .map(LocalTime::parse)
