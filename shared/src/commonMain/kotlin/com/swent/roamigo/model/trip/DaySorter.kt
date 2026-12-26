// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.hasValidCoordinates
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.datetime.LocalTime

/** An activity of one day, as far as ordering the day is concerned. */
data class DayStop(
    val id: String,
    val name: String,
    val location: TripLocation,
    val start: LocalTime,
)

/**
 * Proposes a better order for the stops of one day. Behind an interface so that another way of
 * ordering, such as an on-device model, can take its place.
 */
interface DaySorter {
  /**
   * The [stops] in their new order. Each takes one of the day's existing start times: the result
   * has the same stops and the same start times as [stops], in time order. It is [stops] in time
   * order when no better order is found.
   */
  fun sort(stops: List<DayStop>): List<DayStop>
}

/**
 * Orders a day to walk less, measured in a straight line. The first stop stays first. A stop that
 * reads like a meal keeps to meal times: it only moves to a start time of its own meal, and moves
 * to one when it is at none.
 */
class WalkingDaySorter : DaySorter {
  override fun sort(stops: List<DayStop>): List<DayStop> {
    val current = stops.sortedBy { it.start }
    if (current.size < 2) return current
    val slots = current.map { it.start }
    val best =
        if (current.size <= MAX_EXHAUSTIVE) bestOfAll(current, slots)
        else improveBySwaps(current, slots)
    return best.mapIndexed { index, stop -> stop.copy(start = slots[index]) }
  }

  // Matching the names is the slow part, and every order tried asks again.
  private val meals = mutableMapOf<DayStop, List<ClosedRange<LocalTime>>>()

  private data class Cost(val mealsOutOfTime: Int, val meters: Double)

  // A shorter walk must be worth the change: a few metres are not.
  private fun Cost.beats(other: Cost) =
      mealsOutOfTime < other.mealsOutOfTime ||
          (mealsOutOfTime == other.mealsOutOfTime && meters < other.meters - WORTH_METERS)

  private fun cost(order: List<DayStop>, slots: List<LocalTime>) =
      Cost(
          order.indices.count { !atItsMealTime(order[it], slots[it]) },
          order.zipWithNext().sumOf { (from, to) -> meters(from.location, to.location) },
      )

  private fun mayTake(stop: DayStop, slot: LocalTime): Boolean =
      slot == stop.start || (hasPlace(stop) && atItsMealTime(stop, slot))

  private fun hasPlace(stop: DayStop) = stop.location.hasValidCoordinates()

  private fun atItsMealTime(stop: DayStop, slot: LocalTime): Boolean {
    val meals = meals.getOrPut(stop) { mealsOf(stop) ?: ANY_TIME }
    return meals.any { slot >= it.start && slot <= it.endInclusive }
  }

  private val ANY_TIME = listOf(LocalTime(0, 0)..LocalTime(23, 59, 59, 999_999_999))

  // The meals a stop can stand for, or null when its name is not about eating.
  private fun mealsOf(stop: DayStop): List<ClosedRange<LocalTime>>? =
      when {
        BREAKFAST_WORDS.containsMatchIn(stop.name) -> listOf(BREAKFAST)
        LUNCH_WORDS.containsMatchIn(stop.name) -> listOf(LUNCH)
        DINNER_WORDS.containsMatchIn(stop.name) -> listOf(DINNER)
        // A restaurant without a meal in its name keeps the meal it is planned at.
        EATING_WORDS.containsMatchIn(stop.name) ->
            listOf(LUNCH, DINNER)
                .filter { stop.start >= it.start && stop.start <= it.endInclusive }
                .ifEmpty { listOf(LUNCH, DINNER) }
        else -> null
      }

  private fun bestOfAll(current: List<DayStop>, slots: List<LocalTime>): List<DayStop> {
    var best = current
    var bestCost = cost(current, slots)
    val order = mutableListOf(current.first())
    val left = current.drop(1).toMutableList()
    fun extend() {
      if (left.isEmpty()) {
        val found = cost(order, slots)
        if (found.beats(bestCost)) {
          best = order.toList()
          bestCost = found
        }
        return
      }
      for (index in left.indices) {
        val stop = left[index]
        if (!mayTake(stop, slots[order.size])) continue
        left.removeAt(index)
        order.add(stop)
        extend()
        order.removeAt(order.lastIndex)
        left.add(index, stop)
      }
    }
    extend()
    return best
  }

  // Too many orders to try them all, so two stops are exchanged for as long as that helps.
  private fun improveBySwaps(current: List<DayStop>, slots: List<LocalTime>): List<DayStop> {
    var best = current
    var bestCost = cost(current, slots)
    var improved = true
    while (improved) {
      improved = false
      for (first in 1 until best.size) {
        for (second in first + 1 until best.size) {
          if (!mayTake(best[first], slots[second]) || !mayTake(best[second], slots[first])) continue
          val order = best.toMutableList()
          order[first] = best[second]
          order[second] = best[first]
          val found = cost(order, slots)
          if (found.beats(bestCost)) {
            best = order
            bestCost = found
            improved = true
          }
        }
      }
    }
    return best
  }

  /** The great-circle distance in metres, or zero when a place has no usable coordinates. */
  private fun meters(from: TripLocation, to: TripLocation): Double {
    if (!from.hasValidCoordinates() || !to.hasValidCoordinates()) return 0.0
    val latitudeDelta = (to.latitude - from.latitude) * (PI / 180)
    val longitudeDelta = (to.longitude - from.longitude) * (PI / 180)
    val haversine =
        sin(latitudeDelta / 2).pow(2) +
            cos(from.latitude * (PI / 180)) *
                cos(to.latitude * (PI / 180)) *
                sin(longitudeDelta / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(min(1.0, haversine)))
  }

  private companion object {
    const val MAX_EXHAUSTIVE = 9
    const val WORTH_METERS = 100.0
    const val EARTH_RADIUS_METERS = 6_371_000.0
    val BREAKFAST = LocalTime(7, 0)..LocalTime(10, 30)
    val LUNCH = LocalTime(11, 30)..LocalTime(14, 30)
    val DINNER = LocalTime(18, 0)..LocalTime(22, 0)

    fun words(pattern: String) = Regex("\\b($pattern)\\b", RegexOption.IGNORE_CASE)

    val BREAKFAST_WORDS = words("breakfast|brunch")
    val LUNCH_WORDS = words("lunch")
    val DINNER_WORDS = words("dinner|supper")
    val EATING_WORDS = words("restaurant|bistro|brasserie|trattoria|pizzeria|food|eat|meal")
  }
}
