// AI assistance was used for implementation support.
@file:OptIn(ExperimentalUuidApi::class)

package com.swent.roamigo.ui.trip.sortday

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.swent.roamigo.ui.trip.logWarning
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.place.PlacePhotoRepository
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toLocalDateTime
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.DaySorter
import com.swent.roamigo.model.trip.DayStop
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.WalkingDaySorter
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.ActivitySnapshot
import com.swent.roamigo.model.trip.activity.toDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

/** One activity of the proposed order: its new [time], and [was] when that differs. */
data class SortRow(
    val id: String,
    val name: String,
    val time: LocalTime,
    val was: LocalTime?,
    val photoUrl: String? = null,
)

/** What the preview of a sorted day shows. */
sealed interface SortDayUiState {
  data object Loading : SortDayUiState

  /** The day's activities could not be read. */
  data object Unavailable : SortDayUiState

  /**
   * The proposed day. Nothing is stored until it is applied.
   *
   * @property failed how many moves were refused the last time it was applied.
   * @property done whether every move was stored, or saved to be sent.
   */
  data class Ready(
      val rows: List<SortRow>,
      val applying: Boolean = false,
      val failed: Int = 0,
      val done: Boolean = false,
  ) : SortDayUiState {
    val changes: Boolean
      get() = rows.any { it.was != null }
  }
}

/**
 * Proposes a new order for the activities of [day] with [sorter], and moves them to their new times
 * only when the user applies it. The proposal is made once, from the plan as it was when the screen
 * opened.
 */
class SortDayViewModel(
    private val tripId: String,
    private val day: LocalDate,
    private val activityRepository: ActivityRepository,
    private val sorter: DaySorter = WalkingDaySorter(),
    private val placePhotos: PlacePhotoRepository? = null,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
  private val _uiState = MutableStateFlow<SortDayUiState>(SortDayUiState.Loading)
  val uiState: StateFlow<SortDayUiState> = _uiState.asStateFlow()

  // The activities the proposal was made from, and one ID per move so that a retry is safe.
  private var activities: Map<String, Activity> = emptyMap()
  private val operations = mutableMapOf<String, String>()
  private val stored = mutableSetOf<String>()

  init {
    load()
  }

  /** Reads the day again and makes a new proposal. */
  fun load() {
    _uiState.value = SortDayUiState.Loading
    viewModelScope.launch {
      val snapshot =
          try {
            activityRepository.observeActivitySnapshots(tripId).first().payload()
          } catch (cancelled: CancellationException) {
            throw cancelled
          } catch (error: Exception) {
            logWarning(TAG, "Could not read the day to sort", error)
            null
          }
      if (snapshot == null) {
        _uiState.value = SortDayUiState.Unavailable
        return@launch
      }
      propose(snapshot)
    }
  }

  private fun TripReadResult<ActivitySnapshot>.payload(): ActivitySnapshot? =
      when (this) {
        is TripReadResult.ServerConfirmed -> value
        is TripReadResult.Cached -> value
        else -> null
      }

  private fun propose(snapshot: ActivitySnapshot) {
    val stops =
        snapshot.activities
            .filter { it.activityType == ActivityType.ACCEPTED }
            .mapNotNull { activity ->
              val start = activity.startTime?.toLocalDateTime(zone) ?: return@mapNotNull null
              if (start.date != day) return@mapNotNull null
              activity to DayStop(activity.uid, activity.name, activity.location, start.time)
            }
    activities = stops.associate { it.first.uid to it.first }
    val before = stops.associate { it.second.id to it.second.start }
    val rows =
        sorter.sort(stops.map { it.second }).map { stop ->
          val was = before.getValue(stop.id)
          SortRow(stop.id, stop.name, stop.start, was.takeIf { it != stop.start })
        }
    operations.clear()
    stored.clear()
    _uiState.value = SortDayUiState.Ready(rows)
    loadPhotos(rows)
  }

  private fun loadPhotos(rows: List<SortRow>) {
    val photos = placePhotos ?: return
    for (row in rows) {
      val activity = activities.getValue(row.id)
      viewModelScope.launch {
        val photo =
            photos.findPhoto(
                activity.location.name,
                activity.name,
                activity.location.latitude,
                activity.location.longitude,
            ) ?: return@launch
        _uiState.update { state ->
          if (state !is SortDayUiState.Ready) state
          else
              state.copy(
                  rows =
                      state.rows.map {
                        if (it.id == row.id) it.copy(photoUrl = photo.imageUrl) else it
                      }
              )
        }
      }
    }
  }

  /**
   * Moves the activities to their new times. A refused move does not stop the others, and applying
   * again only repeats those not stored yet.
   */
  fun apply() {
    val state = _uiState.value as? SortDayUiState.Ready ?: return
    if (state.applying || state.done || !state.changes) return
    _uiState.value = state.copy(applying = true, failed = 0)
    viewModelScope.launch {
      var failed = 0
      for (row in state.rows.filter { it.was != null && it.id !in stored }) {
        try {
          move(activities.getValue(row.id), row.time)
          stored += row.id
        } catch (cancelled: CancellationException) {
          throw cancelled
        } catch (callerBug: IllegalArgumentException) {
          throw callerBug
        } catch (error: Exception) {
          logWarning(TAG, "Could not move an activity", error)
          failed++
        }
      }
      _uiState.update {
        if (it is SortDayUiState.Ready)
            it.copy(applying = false, failed = failed, done = failed == 0)
        else it
      }
    }
  }

  // Only the times differ from the original, so another member's other edits are kept.
  private suspend fun move(activity: Activity, time: LocalTime) {
    val original = activity.toDraft()
    val start = day.atTime(time).toInstant(zone)
    val length =
        activity.endTime?.let { end ->
          activity.startTime?.let { (end.toDomainInstant() - it.toDomainInstant()) }
        }
    val draft = original.copy(startTime = start, endTime = length?.let { start + it })
    activityRepository.updateActivity(
        tripId,
        activity.uid,
        draft,
        original,
        operations.getOrPut(activity.uid) { Uuid.random().toString() },
    )
  }

  companion object {
    /** Builds the ViewModel that sorts [day] of [tripId]. */
    fun factory(
        tripId: String,
        day: LocalDate,
        activityRepository: ActivityRepository,
        placePhotos: PlacePhotoRepository?,
    ) = viewModelFactory {
      initializer { SortDayViewModel(tripId, day, activityRepository, placePhotos = placePhotos) }
    }
  }
}

private const val TAG = "SortDayViewModel"
