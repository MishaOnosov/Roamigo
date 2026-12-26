// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.addplaces

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.hasValidCoordinates
import com.swent.roamigo.model.place.MIN_PLACE_QUERY_LENGTH
import com.swent.roamigo.model.place.PlaceCandidate
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.place.PlaceRepository
import com.swent.roamigo.model.place.PlaceSearchArea
import com.swent.roamigo.model.place.PopularPlaceRepository
import com.swent.roamigo.model.place.placeSearchAreaOf
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toLocalDateTime
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.BusyTime
import com.swent.roamigo.model.trip.MAX_LOCATION_NAME_LENGTH
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.activity.ActivityCreationException
import com.swent.roamigo.model.trip.activity.ActivityDraft
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.MAX_ACTIVITY_NAME_LENGTH
import com.swent.roamigo.model.trip.suggestTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import org.json.JSONArray
import org.json.JSONObject

/**
 * A square of the grid. A search result has no [location] until it is ticked, when [candidate] is
 * resolved into one.
 */
data class PlaceTile(
    val id: String,
    val name: String,
    val detail: String? = null,
    val photoUrl: String? = null,
    val location: TripLocation? = null,
    val candidate: PlaceCandidate? = null,
)

/**
 * A ticked place: where and when it goes. [activityId] is chosen once, so that adding again after a
 * failure can never add the place twice.
 */
data class PlacePick(
    val tileId: String,
    val activityId: String,
    val location: TripLocation,
    val day: LocalDate,
    val time: LocalTime,
    val photoUrl: String? = null,
    val status: PickStatus = PickStatus.PENDING,
)

/** How far a ticked place has got. */
enum class PickStatus {
  PENDING,
  ADDED,
  FAILED,
}

/** What the search field is doing. */
enum class AddSearchStatus {
  IDLE,
  LOADING,
  RESULTS,
  EMPTY,
  ERROR,
}

/** What the screen for adding several places shows. */
data class AddPlacesUiState(
    val days: List<LocalDate>,
    val day: LocalDate,
    val city: String? = null,
    val query: String = "",
    val searchStatus: AddSearchStatus = AddSearchStatus.IDLE,
    val suggestions: List<PlaceTile> = emptyList(),
    val suggestionsLoading: Boolean = true,
    val results: List<PlaceTile> = emptyList(),
    val picks: List<PlacePick> = emptyList(),
    val resolvingId: String? = null,
    /** True after a ticked search result could not be looked up. */
    val resolveFailed: Boolean = false,
    val online: Boolean = true,
    val saving: Boolean = false,
    /** True after an add in which at least one place was refused. */
    val addFailed: Boolean = false,
    /** True once every ticked place is in the plan, or saved to be sent to it. */
    val done: Boolean = false,
    val plannedNames: Set<String> = emptySet(),
) {
  /** The ticked places still to add. */
  val pending: List<PlacePick>
    get() = picks.filter { it.status != PickStatus.ADDED }

  /**
   * The squares shown: the search results while searching, else the suggestions, after the ticked
   * places that are in neither, so that a tick never leaves the screen.
   */
  val tiles: List<PlaceTile>
    get() {
      // A search can still find a planned place, for a second visit.
      val listed =
          if (searchStatus == AddSearchStatus.IDLE)
              suggestions.filterNot { it.name.lowercase() in plannedNames }
          else results
      val listedIds = listed.map { it.id }.toSet()
      val kept =
          picks
              .filterNot { it.tileId in listedIds }
              .map {
                PlaceTile(
                    it.tileId,
                    it.location.name,
                    photoUrl = it.photoUrl,
                    location = it.location,
                )
              }
      return kept + listed
    }
}

/**
 * Lets the user tick several places for the days of [tripId] and adds them together.
 *
 * The places are the best known ones of the trip's first city, or search results. Each tick gets a
 * free start time on its day, which the user can change. Adding goes through [activityRepository],
 * which keeps what cannot be sent yet and sends it later.
 */
class AddPlacesViewModel(
    private val tripId: String,
    private val days: List<LocalDate>,
    initialDay: LocalDate,
    private val activityRepository: ActivityRepository,
    private val tripRepository: TripRepository,
    private val placeRepository: PlaceRepository,
    private val savedState: SavedStateHandle,
    private val popularPlaces: PopularPlaceRepository? = null,
    private val placePhotos: PlacePhotoRepository? = null,
    private val connectivity: ConnectivityRepository? = null,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
  private val _uiState =
      MutableStateFlow(
          AddPlacesUiState(
              days = days,
              day =
                  savedState.get<String>(KEY_DAY)?.let(LocalDate::parse)?.takeIf { it in days }
                      ?: initialDay.takeIf { it in days }
                      ?: days.first(),
              picks = restorePicks(),
          )
      )
  val uiState: StateFlow<AddPlacesUiState> = _uiState.asStateFlow()

  // What each day already holds, so that suggested times leave room for it.
  private var planned: Map<LocalDate, List<BusyTime>> = emptyMap()
  private var area: PlaceSearchArea? = null
  private var searchJob: Job? = null

  init {
    observePlan()
    loadSuggestions()
    connectivity?.let { network ->
      viewModelScope.launch {
        network.isOnline.collect { online -> _uiState.update { it.copy(online = online) } }
      }
    }
  }

  private fun observePlan() {
    viewModelScope.launch {
      activityRepository
          .observeActivitySnapshots(tripId)
          // Without the plan the times are only less well placed, so adding still works.
          .catch { Log.w(TAG, "Could not read the plan", it) }
          .collect { read ->
            val snapshot =
                when (read) {
                  is TripReadResult.ServerConfirmed -> read.value
                  is TripReadResult.Cached -> read.value
                  else -> return@collect
                }
            val names =
                snapshot.activities
                    .filter { it.activityType == ActivityType.ACCEPTED }
                    .map { it.location.name.lowercase() }
                    .toSet()
            _uiState.update { it.copy(plannedNames = names) }
            planned =
                snapshot.activities
                    .filter { it.activityType == ActivityType.ACCEPTED }
                    .mapNotNull { activity ->
                      val start =
                          activity.startTime?.toLocalDateTime(zone) ?: return@mapNotNull null
                      val end =
                          activity.endTime?.toLocalDateTime(zone)?.takeIf { it.date == start.date }
                      start.date to BusyTime(start.time, end?.time)
                    }
                    .groupBy({ it.first }, { it.second })
          }
    }
  }

  private fun loadSuggestions() {
    viewModelScope.launch {
      val destinations =
          try {
            tripRepository.getTrip(tripId)?.destinations.orEmpty()
          } catch (cancelled: CancellationException) {
            throw cancelled
          } catch (error: Exception) {
            Log.w(TAG, "Could not read the trip", error)
            emptyList()
          }
      area = placeSearchAreaOf(destinations)
      val city = area?.city
      _uiState.update { it.copy(city = city) }
      // It never throws, apart from cancellation, and gives nothing while offline.
      val popular =
          city
              ?.let { popularPlaces?.popularPlaces(it, area?.cityCountryCode, area?.proximity) }
              .orEmpty()
      val tiles = popular.mapNotNull { found ->
        val location = found.place.toTripLocation().usable() ?: return@mapNotNull null
        PlaceTile(
            "popular:${found.place.name}",
            location.name,
            found.description,
            found.photo.imageUrl,
            location,
        )
      }
      // With no suggestion the trip's own places are still something to tick.
      val shown = tiles.ifEmpty {
        destinations.distinct().mapNotNull { destination ->
          destination.usable()?.let {
            PlaceTile(
                "saved:${it.name}:${it.latitude},${it.longitude}",
                it.name,
                location = it,
            )
          }
        }
      }
      _uiState.update { it.copy(suggestions = shown, suggestionsLoading = false) }
    }
  }

  /** Shows [day], to which the next ticks go. */
  fun selectDay(day: LocalDate) {
    if (day !in days) return
    savedState[KEY_DAY] = day.toString()
    _uiState.update { it.copy(day = day) }
  }

  /** Searches for [input] after a short pause; a short text shows the suggestions again. */
  fun updateQuery(input: String) {
    val query = input.take(MAX_QUERY_LENGTH)
    _uiState.update { it.copy(query = query, resolveFailed = false) }
    search(query.trim(), pause = SEARCH_PAUSE_MILLIS)
  }

  /** Repeats the last search. */
  fun retrySearch() = search(_uiState.value.query.trim(), pause = 0)

  private fun search(query: String, pause: Long) {
    searchJob?.cancel()
    if (query.length < MIN_PLACE_QUERY_LENGTH) {
      _uiState.update { it.copy(searchStatus = AddSearchStatus.IDLE, results = emptyList()) }
      return
    }
    _uiState.update { it.copy(searchStatus = AddSearchStatus.LOADING, results = emptyList()) }
    searchJob = viewModelScope.launch {
      delay(pause)
      runSearch(query)
    }
  }

  private suspend fun runSearch(query: String) {
    try {
      val found = placeRepository.searchPlaces(query, area?.proximity, area?.countryCodes.orEmpty())
      val tiles =
          found
              .filter { it.id.isNotBlank() && it.name.isNotBlank() }
              .distinctBy { it.id }
              .map { PlaceTile("search:${it.id}", it.name, it.address, candidate = it) }
      // A re-search after a tick is not cancelled by typing, so it can answer late.
      if (query != _uiState.value.query.trim()) return
      _uiState.update {
        it.copy(
            results = tiles,
            searchStatus = if (tiles.isEmpty()) AddSearchStatus.EMPTY else AddSearchStatus.RESULTS,
        )
      }
      addPhotos(query, tiles)
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (error: Exception) {
      Log.w(TAG, "Place search failed", error)
      _uiState.update { it.copy(searchStatus = AddSearchStatus.ERROR) }
    }
  }

  private suspend fun addPhotos(query: String, tiles: List<PlaceTile>) {
    val photos = placePhotos ?: return
    val near = area?.proximity ?: return
    if (tiles.isEmpty()) return
    val found = photos.findPhotos(query, near.latitude, near.longitude, tiles.map { it.name })
    val urls = tiles.zip(found).associate { (tile, photo) -> tile.id to photo?.imageUrl }
    _uiState.update { state ->
      state.copy(results = state.results.map { it.copy(photoUrl = urls[it.id] ?: it.photoUrl) })
    }
  }

  /** Ticks the square of [tile] for the shown day, or unticks it. */
  fun toggle(tile: PlaceTile) {
    val state = _uiState.value
    if (state.saving || state.resolvingId != null) return
    val picked = state.picks.find { it.tileId == tile.id }
    if (picked != null) {
      // What is already in the plan stays there; it is removed from the plan itself.
      if (picked.status != PickStatus.ADDED) setPicks(state.picks - picked)
      return
    }
    val location = tile.location
    if (location != null) pick(tile, location) else resolve(tile)
  }

  private fun resolve(tile: PlaceTile) {
    val candidate = tile.candidate ?: return
    _uiState.update { it.copy(resolvingId = tile.id, resolveFailed = false) }
    viewModelScope.launch {
      try {
        val location =
            requireNotNull(placeRepository.resolvePlace(candidate).toTripLocation().usable())
        pick(tile, location)
        _uiState.update { it.copy(resolvingId = null) }
        // Looking a result up ends the provider's search session, so the next tick needs a new
        // search, whose results keep their IDs and so their ticks.
        val query = _uiState.value.query.trim()
        if (query.length >= MIN_PLACE_QUERY_LENGTH) runSearch(query)
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (error: Exception) {
        Log.w(TAG, "Could not look the place up", error)
        _uiState.update { it.copy(resolvingId = null, resolveFailed = true) }
      }
    }
  }

  private fun pick(tile: PlaceTile, location: TripLocation) {
    val state = _uiState.value
    val day = state.day
    val busy =
        planned[day].orEmpty() + state.pending.filter { it.day == day }.map { BusyTime(it.time) }
    val pick =
        PlacePick(
            tile.id,
            UUID.randomUUID().toString(),
            location,
            day,
            suggestTime(busy),
            tile.photoUrl,
        )
    setPicks(state.picks + pick)
  }

  /** Moves the ticked place of [tileId] to [time]. */
  fun updateTime(tileId: String, time: LocalTime) {
    val state = _uiState.value
    if (state.saving) return
    setPicks(
        state.picks.map {
          if (it.tileId == tileId && it.status != PickStatus.ADDED) it.copy(time = time) else it
        }
    )
  }

  /**
   * Adds every ticked place that is not in the plan yet. A refused one does not stop the others; it
   * stays ticked to be tried again with the same ID.
   */
  fun addAll() {
    val state = _uiState.value
    if (state.saving || state.resolvingId != null || state.pending.isEmpty()) return
    _uiState.update { it.copy(saving = true, addFailed = false) }
    viewModelScope.launch {
      try {
        for (pick in state.pending) {
          val status =
              try {
                save(pick)
                PickStatus.ADDED
              } catch (cancelled: CancellationException) {
                throw cancelled
              } catch (callerBug: IllegalArgumentException) {
                throw callerBug
              } catch (error: Exception) {
                Log.w(TAG, "Could not add a place", error)
                PickStatus.FAILED
              }
          setPicks(
              _uiState.value.picks.map {
                if (it.tileId == pick.tileId) it.copy(status = status) else it
              }
          )
        }
        _uiState.update {
          it.copy(done = it.pending.isEmpty(), addFailed = it.pending.isNotEmpty())
        }
      } finally {
        _uiState.update { it.copy(saving = false) }
      }
    }
  }

  private suspend fun save(pick: PlacePick) {
    val start = pick.day.atTime(pick.time).toInstant(zone)
    val draft =
        ActivityDraft(
            pick.location.name.take(MAX_ACTIVITY_NAME_LENGTH).trim(),
            description = null,
            pick.location,
            start,
            endTime = null,
        )
    val stored = activityRepository.createActivity(tripId, pick.activityId, draft)
    // An earlier attempt that reached the server is returned as it was, so a time changed since
    // then is written as an edit.
    if (stored.startTime?.toDomainInstant() != start) {
      try {
        activityRepository.updateActivity(tripId, pick.activityId, draft)
      } catch (error: Exception) {
        if (error is CancellationException) throw error
        throw ActivityCreationException.Unknown(error)
      }
    }
  }

  private fun setPicks(picks: List<PlacePick>) {
    savedState[KEY_PICKS] = encode(picks)
    _uiState.update { it.copy(picks = picks, addFailed = false) }
  }

  private fun encode(picks: List<PlacePick>): String =
      JSONArray(
              picks.map {
                JSONObject()
                    .put("tile", it.tileId)
                    .put("id", it.activityId)
                    .put("name", it.location.name)
                    .put("lat", it.location.latitude)
                    .put("lon", it.location.longitude)
                    .putOpt("country", it.location.countryCode)
                    .put("day", it.day.toString())
                    .put("time", it.time.toString())
                    .putOpt("photo", it.photoUrl)
                    .put("status", it.status.name)
              }
          )
          .toString()

  private fun restorePicks(): List<PlacePick> {
    val saved = savedState.get<String>(KEY_PICKS) ?: return emptyList()
    val array = JSONArray(saved)
    return (0 until array.length()).map { index ->
      val pick = array.getJSONObject(index)
      PlacePick(
          pick.getString("tile"),
          pick.getString("id"),
          TripLocation(
              pick.getDouble("lat"),
              pick.getDouble("lon"),
              pick.getString("name"),
              pick.optString("country").takeIf(String::isNotEmpty),
          ),
          LocalDate.parse(pick.getString("day")),
          LocalTime.parse(pick.getString("time")),
          pick.optString("photo").takeIf(String::isNotEmpty),
          PickStatus.valueOf(pick.getString("status")),
      )
    }
  }

  companion object {
    /** Builds the ViewModel of one opening of the screen. */
    fun factory(
        tripId: String,
        days: List<LocalDate>,
        initialDay: LocalDate,
        activityRepository: ActivityRepository,
        tripRepository: TripRepository,
        placeRepository: PlaceRepository,
        popularPlaces: PopularPlaceRepository?,
        placePhotos: PlacePhotoRepository?,
        connectivity: ConnectivityRepository?,
    ) = viewModelFactory {
      initializer {
        AddPlacesViewModel(
            tripId,
            days,
            initialDay,
            activityRepository,
            tripRepository,
            placeRepository,
            createSavedStateHandle(),
            popularPlaces,
            placePhotos,
            connectivity,
        )
      }
    }
  }
}

// A longer name would be refused when the activity is saved.
private fun TripLocation.usable(): TripLocation? =
    copy(name = name.trim().take(MAX_LOCATION_NAME_LENGTH).trim()).takeIf {
      it.name.isNotEmpty() && it.hasValidCoordinates()
    }

private const val TAG = "AddPlacesViewModel"
private const val KEY_DAY = "add_places_day"
private const val KEY_PICKS = "add_places_picks"
private const val MAX_QUERY_LENGTH = 100
private const val SEARCH_PAUSE_MILLIS = 300L
