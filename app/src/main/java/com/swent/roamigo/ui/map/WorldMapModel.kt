// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.validCountryCodeOrNull
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/** Where a trip stands, in the words the world map shows. */
internal enum class TripStage {
  UPCOMING,
  IN_PROGRESS,
  PAST,
}

/** The stage of a trip from [start] to [end] seen from [today], or null without both dates. */
internal fun tripStageOf(start: LocalDate?, end: LocalDate?, today: LocalDate): TripStage? {
  if (start == null || end == null) return null
  return when (tripScheduleOf(start, end, today)) {
    TripSchedule.Past -> TripStage.PAST
    TripSchedule.InProgress -> TripStage.IN_PROGRESS
    is TripSchedule.StartsIn,
    TripSchedule.Planning -> TripStage.UPCOMING
  }
}

/**
 * The number of different countries the [trips] go to, or null when it cannot be told because a
 * destination has no country code (older trips and places picked on the map).
 */
internal fun countryCountOf(trips: List<Trip>): Int? {
  val codes = trips.flatMap { trip ->
    trip.destinations.map { it.countryCode.validCountryCodeOrNull() }
  }
  if (codes.isEmpty() || codes.any { it == null }) return null
  return codes.distinct().size
}

/** What the camera of the world map looks at. */
internal sealed interface WorldCamera {
  /** The world, fitted to every trip. */
  data class Overview(val viewport: TripMapViewport) : WorldCamera

  /** The one trip whose card is open. */
  data class Trip(val coordinate: MapCoordinate) : WorldCamera
}

/** Looks at the selected trip, or at all of them when none (or an unknown one) is selected. */
internal fun worldCameraOf(
    markers: List<TripMarkerUiState>,
    selectedTripId: String?,
): WorldCamera {
  val selected = markers.firstOrNull { it.tripId == selectedTripId }
  return if (selected != null) {
    WorldCamera.Trip(MapCoordinate(selected.latitude, selected.longitude))
  } else {
    WorldCamera.Overview(
        tripMapViewportOf(markers.map { MapCoordinate(it.latitude, it.longitude) })
    )
  }
}

/**
 * Where to draw each pin at [zoom] so that no pin hides another one: a pin that would cover an
 * earlier one is moved to the nearest free place around its city. The pin of [firstId] is placed
 * first, so the selected trip stays exactly on its city.
 *
 * Mapbox hides or stacks annotations that overlap, and two trips to the same city would never part
 * however far the map is zoomed in.
 *
 * @return the drawing coordinate of each marker, by marker trip ID.
 */
internal fun spreadPins(
    markers: List<TripMarkerUiState>,
    zoom: Double,
    firstId: String? = null,
): Map<String, MapCoordinate> {
  val worldSize = TILE_SIZE * 2.0.pow(zoom)
  val placed = mutableListOf<Pair<Double, Double>>()
  val result = LinkedHashMap<String, MapCoordinate>()

  fun isFree(x: Double, y: Double) = placed.none { (otherX, otherY) ->
    // The map repeats east to west, so two pins either side of the date line are close.
    val straight = abs(x - otherX) % worldSize
    minOf(straight, worldSize - straight) < PIN_SPACING_X && abs(y - otherY) < PIN_SPACING_Y
  }

  for (marker in markers.sortedByDescending { it.tripId == firstId }) {
    val x = (marker.longitude + 180.0) / 360.0 * worldSize
    val latitude = marker.latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE)
    val sine = sin(latitude * PI / 180)
    val y = (0.5 - ln((1 + sine) / (1 - sine)) / (4 * PI)) * worldSize
    if (isFree(x, y)) {
      placed += x to y
      result[marker.tripId] = MapCoordinate(marker.latitude, marker.longitude)
      continue
    }
    // Rings of places further and further out; each ring has more places than pins placed need.
    val (freeX, freeY) =
        generateSequence(1) { it + 1 }
            .flatMap { ring ->
              val places = ring * PLACES_PER_RING
              (0 until places).asSequence().map { place ->
                val angle = 2 * PI * place / places
                x + ring * PIN_SPACING_X * cos(angle) to y + ring * PIN_SPACING_Y * sin(angle)
              }
            }
            .first { (candidateX, candidateY) -> isFree(candidateX, candidateY) }
    placed += freeX to freeY
    result[marker.tripId] =
        MapCoordinate(
            latitude = atan(sinh(PI * (1 - 2 * freeY / worldSize))) * 180 / PI,
            longitude = freeX / worldSize * 360.0 - 180.0,
        )
  }
  return result
}

private fun sinh(value: Double) = (exp(value) - exp(-value)) / 2

/** Width and height of the world at zoom 0, in the map's density-independent pixels. */
private const val TILE_SIZE = 512.0

// A pin with its city label, plus a small gap.
internal const val PIN_SPACING_X = 64.0
internal const val PIN_SPACING_Y = 80.0

private const val PLACES_PER_RING = 8
private const val MAX_MERCATOR_LATITUDE = 85.0
