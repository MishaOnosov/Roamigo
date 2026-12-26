// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import com.swent.roamigo.ui.trip.logWarning
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.minusMonths
import com.swent.roamigo.model.time.plusMonths
import com.swent.roamigo.model.time.toLocalDate
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.toLocalDate
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripChangeException
import com.swent.roamigo.model.trip.TripDeletionService
import com.swent.roamigo.model.trip.TripEdit
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.trip.isCompletedOn
import com.swent.roamigo.model.trip.isOrganizer
import com.swent.roamigo.ui.trip.members.TripDeletion
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.yearMonth

/**
 * Edits the name, cities and dates of [tripId], which only its organiser may do.
 *
 * The form starts from the trip the server has, and the save tells which version that was, so an
 * edit made on another device meanwhile is reported instead of overwritten. Nothing is queued: both
 * reading and saving need a connection. Dates use the [clock]'s zone, as when the trip was created.
 */
class EditTripViewModel(
    private val tripId: String,
    private val currentUserId: String,
    private val tripRepository: TripRepository,
    private val connectivityRepository: ConnectivityRepository,
    deletionService: TripDeletionService?,
    private val clock: ZonedClock = ZonedClock.systemDefaultZone(),
) : ViewModel() {
  private val _uiState = MutableStateFlow<EditTripUiState>(EditTripUiState.Loading)
  val uiState: StateFlow<EditTripUiState> = _uiState.asStateFlow()

  /** The deletion of the trip, offered on the same form. */
  val deletion = TripDeletion(tripId, deletionService, viewModelScope)

  private var loadJob: Job? = null
  private var storedTrip: Trip? = null

  // The range before the user started to pick another one, restored if they leave halfway.
  private var rangeBeforePicking: ClosedRange<LocalDate>? = null

  init {
    load()
  }

  /** Reads the stored trip again and starts over from it, dropping what was not saved. */
  fun load() {
    loadJob?.cancel()
    _uiState.value = EditTripUiState.Loading
    rangeBeforePicking = null
    loadJob = viewModelScope.launch {
      _uiState.value =
          try {
            if (connectivityRepository.isOnline.first()) read()
            else EditTripUiState.Unavailable(EditTripUnavailable.OFFLINE)
          } catch (error: CancellationException) {
            throw error
          } catch (error: Exception) {
            logWarning(TAG, "Could not read the trip to edit", error)
            EditTripUiState.Unavailable(EditTripUnavailable.FAILED)
          }
    }
  }

  private suspend fun read(): EditTripUiState {
    val trip = tripRepository.getCurrentTrip(tripId)
    if (trip == null || !trip.isOrganizer(currentUserId)) {
      return EditTripUiState.Unavailable(EditTripUnavailable.NOT_ALLOWED)
    }
    val today = clock.today()
    if (trip.isCompletedOn(today, clock.zone)) {
      return EditTripUiState.Unavailable(EditTripUnavailable.ENDED)
    }
    storedTrip = trip
    val start = trip.startDate.toLocalDate(clock.zone)
    return EditTripUiState.Editing(
        EditTripForm(
            stored =
                EditTripDetails(
                    trip.name,
                    trip.destinations,
                    start,
                    trip.endDate.toLocalDate(clock.zone),
                ),
            startLocked = start.isBefore(today),
            // The calendar does not go back before the current month.
            visibleMonth = maxOf(start, today).yearMonth,
            plannedDays = readPlannedDays(),
        )
    )
  }

  /** The days of the accepted activities, which the plan shows, or `null` when they are unknown. */
  private suspend fun readPlannedDays(): List<LocalDate>? {
    val result =
        try {
          tripRepository.readActivitiesForTrip(tripId)
        } catch (error: CancellationException) {
          throw error
        } catch (error: Exception) {
          logWarning(TAG, "Could not read the activities of the trip", error)
          return null
        }
    val activities =
        when (result) {
          is TripReadResult.ServerConfirmed -> result.value
          is TripReadResult.Cached -> result.value
          else -> return null
        }
    return activities
        .filter { it.activityType == ActivityType.ACCEPTED }
        .mapNotNull { it.startTime?.toLocalDate(clock.zone) }
  }

  /** Changes the name of the trip. */
  fun updateName(name: String) = edit { it.copy(edited = it.edited.copy(name = name)) }

  /** Adds [destination] after the other cities, or removes it if the trip already has it. */
  fun toggleCity(destination: Destination) = edit { form ->
    val cities = form.edited.cities
    val others = cities.filterNot { it.toDestination().stableId == destination.stableId }
    val changed = if (others.size < cities.size) others else cities + destination.toTripLocation()
    form.copy(edited = form.edited.copy(cities = changed))
  }

  /** Shows the month before, never one before the current month. */
  fun showPreviousMonth() = edit { form ->
    if (form.visibleMonth > clock.today().yearMonth) {
      form.copy(visibleMonth = form.visibleMonth.minusMonths(1))
    } else form
  }

  /** Shows the month after. */
  fun showNextMonth() = edit { it.copy(visibleMonth = it.visibleMonth.plusMonths(1)) }

  /**
   * Chooses [date] as the first or the last day, as when creating a trip. Once the trip is under
   * way its first day is fixed, so a tap chooses the last one. Days in the past are ignored.
   */
  fun selectDate(date: LocalDate) {
    if (date.isBefore(clock.today())) return
    edit { form ->
      val dates = form.edited
      when {
        form.startLocked -> form.copy(edited = dates.copy(endDate = date))
        !form.pickingEnd -> {
          rangeBeforePicking = dates.startDate..dates.endDate
          form.copy(edited = dates.copy(startDate = date, endDate = date), pickingEnd = true)
        }
        date.isBefore(dates.startDate) ->
            form.copy(edited = dates.copy(startDate = date, endDate = date))
        else -> form.copy(edited = dates.copy(endDate = date), pickingEnd = false)
      }
    }
  }

  /** Restores the dates from before a range whose last day was never chosen. */
  fun cancelUnfinishedDates() = edit { form ->
    val range = rangeBeforePicking
    if (!form.pickingEnd || range == null) form
    else {
      form.copy(
          edited = form.edited.copy(startDate = range.start, endDate = range.endInclusive),
          pickingEnd = false,
      )
    }
  }

  /** Stores the changes. Repeating it after an unconfirmed answer is safe. */
  fun save() {
    val form = (_uiState.value as? EditTripUiState.Editing)?.form ?: return
    val trip = storedTrip ?: return
    if (!form.canSave) return
    edit { it.copy(isSaving = true) }
    viewModelScope.launch {
      val failure =
          if (!connectivityRepository.isOnline.first()) EditTripFailure.OFFLINE
          else store(form.toTripEdit(trip))
      _uiState.value =
          if (failure == null) EditTripUiState.Saved
          else EditTripUiState.Editing(form.copy(failure = failure))
    }
  }

  private suspend fun store(edit: TripEdit): EditTripFailure? =
      try {
        tripRepository.updateTrip(edit)
        null
      } catch (error: TripChangeException) {
        when (error) {
          is TripChangeException.NotAllowed -> EditTripFailure.NOT_ALLOWED
          is TripChangeException.Conflict -> EditTripFailure.CONFLICT
          is TripChangeException.Closed -> EditTripFailure.CLOSED
          is TripChangeException.Invalid -> EditTripFailure.INVALID
          is TripChangeException.Unavailable -> EditTripFailure.UNCONFIRMED
        }
      }

  private fun EditTripForm.toTripEdit(trip: Trip): TripEdit {
    // A day that did not change keeps its instant, which may be midnight in another zone.
    val start =
        if (edited.startDate == stored.startDate) trip.startDate.toDomainInstant()
        else edited.startDate.toInstant()
    val end =
        if (edited.endDate == stored.endDate) trip.endDate.toDomainInstant()
        else edited.endDate.toInstant()
    return TripEdit(
        tripId = trip.uid,
        expectedVersion = trip.detailsVersion,
        name = edited.name.trim(),
        destinations = edited.cities,
        startDate = start,
        // Midnight here can be before a start kept from a zone to the west, on the same day.
        endDate = maxOf(start, end),
    )
  }

  private fun LocalDate.toInstant(): Instant = atStartOfDayIn(clock.zone)

  /**
   * Applies [change] to the form unless it is being saved. The last failure no longer holds then,
   * except a conflict, which lasts until the stored trip is read again.
   */
  private fun edit(change: (EditTripForm) -> EditTripForm) = _uiState.update { state ->
    if (state is EditTripUiState.Editing && !state.form.isSaving) {
      val conflict = state.form.failure.takeIf { it == EditTripFailure.CONFLICT }
      EditTripUiState.Editing(change(state.form).copy(failure = conflict))
    } else state
  }

  companion object {
    private const val TAG = "EditTripViewModel"

    /** Builds the ViewModel of [EditTripRoute]. */
    fun factory(
        tripId: String,
        currentUserId: String,
        tripRepository: TripRepository,
        connectivityRepository: ConnectivityRepository,
        deletionService: TripDeletionService?,
        clock: ZonedClock,
    ) = viewModelFactory {
      initializer {
        EditTripViewModel(
            tripId,
            currentUserId,
            tripRepository,
            connectivityRepository,
            deletionService,
            clock,
        )
      }
    }
  }
}
