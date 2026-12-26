// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.map

import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.validCountryCodeOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.datetime.LocalDate

/** Where a trip stands, in the words the world map shows. */
enum class TripStage {
  UPCOMING,
  IN_PROGRESS,
  PAST,
}

/** The stage of a trip from [start] to [end] seen from [today], or null without both dates. */
fun tripStageOf(start: LocalDate?, end: LocalDate?, today: LocalDate): TripStage? {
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
fun countryCountOf(trips: List<Trip>): Int? {
  val codes = trips.flatMap { trip ->
    trip.destinations.map { it.countryCode.validCountryCodeOrNull() }
  }
  if (codes.isEmpty() || codes.any { it == null }) return null
  return codes.distinct().size
}

/** What the camera of the world map looks at. */
sealed interface WorldCamera {
  /** Several places fitted on the map, no closer than [maxZoom]. */
  data class Fit(val viewport: TripMapViewport, val maxZoom: Double) : WorldCamera

  /** One place: the trip whose card is open, or the city that several trips share. */
  data class Trip(val coordinate: MapCoordinate) : WorldCamera
}

/**
 * Looks at the selected trip; without one, at the trips of the opened pin ([groupTripIds]); and
 * otherwise at all trips.
 */
fun worldCameraOf(
    markers: List<TripMarkerUiState>,
    selectedTripId: String?,
    groupTripIds: List<String> = emptyList(),
): WorldCamera {
  val selected = markers.firstOrNull { it.tripId == selectedTripId }
  if (selected != null) return WorldCamera.Trip(selected.coordinate())
  val group = markers.filter { it.tripId in groupTripIds }
  return when {
    group.isEmpty() ->
        WorldCamera.Fit(tripMapViewportOf(markers.map { it.coordinate() }), WORLD_MAX_ZOOM)
    canSeparate(group) ->
        WorldCamera.Fit(tripMapViewportOf(group.map { it.coordinate() }), CLUSTER_MAX_ZOOM)
    else -> WorldCamera.Trip(group.first().coordinate())
  }
}

private fun TripMarkerUiState.coordinate() = MapCoordinate(latitude, longitude)

/**
 * One pin of the world map: one trip, or several that would cover each other at the current zoom.
 * It is drawn at the real place of its first trip.
 */
data class PinCluster(val markers: List<TripMarkerUiState>)

/**
 * Groups the trips whose pins would overlap at [zoom], rather than moving pins away from their
 * cities. The trip [firstId] leads its group, so the selected trip is drawn exactly on its city.
 */
fun clusterPins(
    markers: List<TripMarkerUiState>,
    zoom: Double,
    firstId: String? = null,
): List<PinCluster> {
  val worldSize = TILE_SIZE * 2.0.pow(zoom)
  val seeds = mutableListOf<Pair<Double, Double>>()
  val clusters = mutableListOf<MutableList<TripMarkerUiState>>()
  for (marker in markers.sortedByDescending { it.tripId == firstId }) {
    val x = (marker.longitude + 180.0) / 360.0 * worldSize
    val latitude = marker.latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE)
    val sine = sin(latitude * PI / 180)
    val y = (0.5 - ln((1 + sine) / (1 - sine)) / (4 * PI)) * worldSize
    val index = seeds.indexOfFirst { (seedX, seedY) ->
      // The map repeats east to west, so two pins either side of the date line are close.
      val straight = abs(x - seedX) % worldSize
      minOf(straight, worldSize - straight) < PIN_SPACING_X && abs(y - seedY) < PIN_SPACING_Y
    }
    if (index >= 0) {
      clusters[index] += marker
    } else {
      seeds += x to y
      clusters += mutableListOf(marker)
    }
  }
  return clusters.map { PinCluster(it) }
}

/**
 * Whether zooming in as far as the world map goes parts these trips. Trips to one city never part,
 * so they are chosen from a list instead.
 */
fun canSeparate(markers: List<TripMarkerUiState>): Boolean =
    clusterPins(markers, CLUSTER_MAX_ZOOM).size > 1

/** Width and height of the world at zoom 0, in the map's density-independent pixels. */
private const val TILE_SIZE = 512.0

// A pin with its city label, plus a small gap.
const val PIN_SPACING_X = 64.0
const val PIN_SPACING_Y = 80.0

/** The closest a tap on a pin of several trips zooms: a city and its surroundings. */
const val CLUSTER_MAX_ZOOM = 12.0

private const val MAX_MERCATOR_LATITUDE = 85.0

/** The closest the overview goes, so that even one trip is shown on a map of the world. */
const val WORLD_MAX_ZOOM = 3.0
