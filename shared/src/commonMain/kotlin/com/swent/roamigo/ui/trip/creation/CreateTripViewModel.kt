// AI assistance was used for implementation support.
// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationConfigurationException
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.MAX_DESTINATION_RESULTS
import com.swent.roamigo.model.destination.MIN_DESTINATION_QUERY_LENGTH
import com.swent.roamigo.model.destination.PopularDestinations
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.isAfter
import com.swent.roamigo.model.time.isBefore
import com.swent.roamigo.model.time.minusMonths
import com.swent.roamigo.model.time.plusMonths
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.TripCreationException
import com.swent.roamigo.model.trip.TripDraft
import com.swent.roamigo.model.trip.TripRepository
import com.swent.roamigo.model.validCountryCodeOrNull
import com.swent.roamigo.ui.trip.TripText
import com.swent.roamigo.ui.trip.TripTexts
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth

/**
 * Everything the trip-creation flow shows: the destination search, the dates, the friends to invite
 * and the submission.
 */
data class CreateTripUiState(
    val destinationQuery: String = "",
    val destinations: List<Destination> = emptyList(),
    val selectedDestinations: List<Destination> = emptyList(),
    val destinationSearchStatus: DestinationSearchStatus = DestinationSearchStatus.INITIAL,
    val destinationSearchErrorRes: TripText? = null,
    val photosByDestinationId: Map<String, DestinationPhoto> = emptyMap(),
    /** Destinations whose photo lookup is over without a photo, so their card stops shimmering. */
    val destinationIdsWithoutPhoto: Set<String> = emptySet(),
    /** Cities offered before the user types anything. */
    val popularDestinations: List<Destination> = PopularDestinations.all,
    val visibleMonth: YearMonth = currentDay().yearMonth,
    /** `null` until the user picks it: no date is chosen for them. */
    val startDate: LocalDate? = null,
    /** Set together with [startDate]; equal to it while the end is still being picked. */
    val endDate: LocalDate? = null,
    val isSelectingEndDate: Boolean = false,
    /** Friends to invite once the trip exists; they are not part of the trip that is saved. */
    val selectedTripmates: List<Tripmate> = emptyList(),
    val isSubmitting: Boolean = false,
    val creationError: TripCreationException? = null,
    val createdTripId: String? = null,
    /** A saved draft could not be read back after the app restarted, so it was discarded. */
    val draftRestoreFailed: Boolean = false,
) {
  val visibleDestinations: List<Destination>
    get() = destinations

  /** Days of the chosen range, both ends included, or 0 while no date is chosen. */
  val tripDays: Long
    get() = if (startDate == null || endDate == null) 0 else tripNights + 1

  val tripNights: Long
    get() =
        if (startDate == null || endDate == null) 0
        else endDate.toEpochDays() - startDate.toEpochDays()

  /** Whether a results list, a message or the progress of a search is shown. */
  val isSearchingDestinations: Boolean
    get() = destinationSearchStatus != DestinationSearchStatus.INITIAL

  /** Whether leaving would lose something the user chose. */
  val hasChoices: Boolean
    get() = selectedDestinations.isNotEmpty() || selectedTripmates.isNotEmpty() || startDate != null

  val hasValidDates: Boolean
    get() =
        startDate != null &&
            endDate != null &&
            !isSelectingEndDate &&
            !startDate.isBefore(currentDay()) &&
            !endDate.isBefore(startDate)

  val canCreateTrip: Boolean
    get() =
        !isSubmitting && createdTripId == null && hasValidDates && selectedDestinations.isNotEmpty()
}

/**
 * Traveler count stored on new trips. The flow does not ask for it: members join through
 * invitations, and the Firestore rules require a count for a group trip.
 */
const val DEFAULT_GROUP_SIZE = 3

/** What the destination search is doing. */
enum class DestinationSearchStatus {
  INITIAL,
  LOADING,
  RESULTS,
  EMPTY,
  ERROR,
}

/** Holds the draft shared by the steps of the trip-creation flow. */
class CreateTripViewModel(
    private val repository: TripRepository,
    private val zoneId: TimeZone = TimeZone.currentSystemDefault(),
    private val destinationRepository: DestinationRepository,
    private val requestDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
  private var searchJob: Job? = null
  private val requestedPhotoIds = MutableStateFlow(emptySet<String>())
  private val _uiState = MutableStateFlow(restoreDraft())
  val uiState: StateFlow<CreateTripUiState> = _uiState.asStateFlow()
  // Only saved while the saved draft is the submitted one, so a restored ID always matches it.
  private var submissionId: String? = savedStateHandle[CreateTripSavedStateKeys.SUBMISSION_ID]
  // Keep the submitted draft separate from subsequent edits so retries retain the right ID.
  private var submittedDraft: TripDraft? = submissionId?.let {
    val submittedZone = runCatching {
      TimeZone.of(
          savedStateHandle.get<String>(CreateTripSavedStateKeys.SUBMISSION_ZONE) ?: zoneId.id
      )
    }
        .getOrDefault(zoneId)
    _uiState.value.toTripDraft(submittedZone)
  }

  private fun restoreDraft(): CreateTripUiState =
      when (val saved = savedStateHandle.restoreTripDraft(Clock.System.todayIn(zoneId))) {
        SavedTripDraft.None -> {
          // A submission saved without its draft cannot be matched to one, so it is dropped.
          clearSubmission()
          CreateTripUiState()
        }
        SavedTripDraft.Unreadable -> {
          val tripmates = savedStateHandle.readTripmates()
          savedStateHandle.clearTripDraft()
          clearSubmission()
          // A trip that was already created still opens, so it is never created twice.
          val createdTripId = savedStateHandle.get<String>(CreateTripSavedStateKeys.CREATED_TRIP_ID)
          CreateTripUiState(
              createdTripId = createdTripId,
              // The friends still have to be invited to a trip that exists.
              selectedTripmates = if (createdTripId == null) emptyList() else tripmates,
              draftRestoreFailed = createdTripId == null,
          )
        }
        is SavedTripDraft.Restored ->
            saved.state.copy(
                createdTripId = savedStateHandle[CreateTripSavedStateKeys.CREATED_TRIP_ID]
            )
      }

  private fun clearSubmission() {
    savedStateHandle.remove<String>(CreateTripSavedStateKeys.SUBMISSION_ID)
    savedStateHandle.remove<String>(CreateTripSavedStateKeys.SUBMISSION_ZONE)
  }

  /** Saves the current draft, retaining its ID for an unchanged retry. */
  @OptIn(ExperimentalUuidApi::class)
  fun createTrip() {
    val state = uiState.value
    if (!state.canCreateTrip) return
    val draft = state.toTripDraft(zoneId) ?: return
    val errors = draft.validate()
    if (errors.isNotEmpty()) {
      _uiState.update { it.copy(creationError = TripCreationException.Validation(errors)) }
      return
    }
    if (draft != submittedDraft) {
      submittedDraft = draft
      submissionId = Uuid.random().toString()
    }
    val tripId = requireNotNull(submissionId)
    savedStateHandle.saveTripDraft(state)
    savedStateHandle[CreateTripSavedStateKeys.SUBMISSION_ID] = tripId
    savedStateHandle[CreateTripSavedStateKeys.SUBMISSION_ZONE] = zoneId.id
    _uiState.update { it.copy(isSubmitting = true, creationError = null) }
    viewModelScope.launch {
      try {
        repository.createTrip(tripId, draft)
        savedStateHandle[CreateTripSavedStateKeys.CREATED_TRIP_ID] = tripId
        _uiState.update { it.copy(isSubmitting = false, createdTripId = tripId) }
      } catch (error: CancellationException) {
        _uiState.update { it.copy(isSubmitting = false) }
        throw error
      } catch (error: Exception) {
        _uiState.update {
          it.copy(
              isSubmitting = false,
              creationError =
                  error as? TripCreationException ?: TripCreationException.Unknown(error),
          )
        }
      }
    }
  }

  /** The trip described by this state, or `null` while its dates are not chosen. */
  private fun CreateTripUiState.toTripDraft(zone: TimeZone): TripDraft? {
    val start = startDate ?: return null
    val end = endDate ?: return null
    return TripDraft(
        name = selectedDestinations.joinToString(" → ") { it.name },
        destinations =
            selectedDestinations.map { destination ->
              TripLocation(
                  latitude = destination.latitude,
                  longitude = destination.longitude,
                  name = destination.name,
                  countryCode = destination.countryCode.validCountryCodeOrNull(),
                  destinationId = destination.stableId,
              )
            },
        startDate = start.atStartOfDayIn(zone),
        endDate = end.atStartOfDayIn(zone),
        flexibleDates = false,
        travelMode = TravelMode.GROUP,
        travelerCount = DEFAULT_GROUP_SIZE,
    )
  }

  private fun edit(update: (CreateTripUiState) -> CreateTripUiState) {
    val before = _uiState.value
    val after = _uiState.updateAndGet { state ->
      if (state.isSubmitting || state.createdTripId != null) state
      else update(state).copy(creationError = null, draftRestoreFailed = false)
    }
    if (after != before) saveDraft()
  }

  private fun saveDraft() {
    val state = uiState.value
    savedStateHandle.saveTripDraft(state)
    val id = submissionId
    val draft = state.toTripDraft(zoneId)
    if (id != null && draft != null && draft == submittedDraft) {
      savedStateHandle[CreateTripSavedStateKeys.SUBMISSION_ID] = id
    } else {
      savedStateHandle.remove<String>(CreateTripSavedStateKeys.SUBMISSION_ID)
    }
  }

  /** Searches for destinations matching [query] after a short pause. */
  fun updateDestinationQuery(query: String) {
    if (uiState.value.isSubmitting || uiState.value.createdTripId != null) return
    edit {
      it.copy(
          destinationQuery = query,
          destinations = emptyList(),
          destinationSearchErrorRes = null,
          destinationSearchStatus =
              if (query.trim().length < MIN_DESTINATION_QUERY_LENGTH)
                  DestinationSearchStatus.INITIAL
              else DestinationSearchStatus.LOADING,
      )
    }
    searchJob?.cancel()
    if (query.trim().length < MIN_DESTINATION_QUERY_LENGTH) return
    searchJob =
        viewModelScope.launch(requestDispatcher) {
          delay(DESTINATION_SEARCH_DEBOUNCE_MS.milliseconds)
          searchDestinations(query.trim())
        }
  }

  /** Selects [destination], or unselects it if it is already selected. */
  fun toggleDestination(destination: Destination) {
    if (
        destination.name.isBlank() ||
            !destination.latitude.isFinite() ||
            !destination.longitude.isFinite()
    )
        return
    edit { state ->
      val selected = state.selectedDestinations
      state.copy(
          selectedDestinations =
              if (selected.any { it.stableId == destination.stableId }) {
                selected.filterNot { it.stableId == destination.stableId }
              } else selected + destination
      )
    }
  }

  /** Removes [destination] from the selection. */
  fun removeDestination(destination: Destination) {
    edit { state ->
      state.copy(
          selectedDestinations =
              state.selectedDestinations.filterNot { it.stableId == destination.stableId }
      )
    }
  }

  /** Chooses [tripmate] to be invited, or leaves them out if already chosen. */
  fun toggleTripmate(tripmate: Tripmate) {
    edit { state ->
      val selected = state.selectedTripmates
      state.copy(
          selectedTripmates =
              when {
                selected.any { it.userId == tripmate.userId } ->
                    selected.filterNot { it.userId == tripmate.userId }
                selected.size < MAX_TRIPMATES -> selected + tripmate
                else -> selected
              }
      )
    }
  }

  /** Repeats the last destination search. */
  fun retryDestinationSearch() {
    if (uiState.value.isSubmitting || uiState.value.createdTripId != null) return
    val query = uiState.value.destinationQuery.trim()
    if (query.length < MIN_DESTINATION_QUERY_LENGTH) return
    searchJob?.cancel()
    searchJob = viewModelScope.launch(requestDispatcher) { searchDestinations(query) }
  }

  /** Asks for the photo of [destination], once. */
  fun requestDestinationPhoto(destination: Destination) {
    if (destination.stableId in requestedPhotoIds.getAndUpdate { it + destination.stableId }) return
    viewModelScope.launch(requestDispatcher) {
      try {
        val photo = destinationRepository.findPhoto(destination)
        if (photo == null) {
          // Asked again when the card comes back, in case the photo exists by then.
          requestedPhotoIds.update { it - destination.stableId }
          markPhotoLookupOver(destination)
        } else {
          _uiState.update { state ->
            state.copy(
                photosByDestinationId =
                    state.photosByDestinationId + (destination.stableId to photo),
                destinationIdsWithoutPhoto =
                    state.destinationIdsWithoutPhoto - destination.stableId,
            )
          }
        }
      } catch (cancelled: CancellationException) {
        requestedPhotoIds.update { it - destination.stableId }
        throw cancelled
      } catch (_: Exception) {
        requestedPhotoIds.update { it - destination.stableId }
        markPhotoLookupOver(destination)
      }
    }
  }

  private fun markPhotoLookupOver(destination: Destination) {
    _uiState.update {
      it.copy(destinationIdsWithoutPhoto = it.destinationIdsWithoutPhoto + destination.stableId)
    }
  }

  private suspend fun searchDestinations(query: String) {
    try {
      val results = destinationRepository.searchDestinations(query).take(MAX_DESTINATION_RESULTS)
      if (uiState.value.destinationQuery.trim() != query) return
      _uiState.update {
        it.copy(
            destinations = results,
            destinationSearchStatus =
                if (results.isEmpty()) DestinationSearchStatus.EMPTY
                else DestinationSearchStatus.RESULTS,
            destinationSearchErrorRes = null,
        )
      }
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (exception: Exception) {
      if (uiState.value.destinationQuery.trim() != query) return
      _uiState.update {
        it.copy(
            destinations = emptyList(),
            destinationSearchStatus = DestinationSearchStatus.ERROR,
            destinationSearchErrorRes =
                if (exception is DestinationConfigurationException)
                    TripTexts.destinationSearchNotConfigured
                else TripTexts.destinationSearchError,
        )
      }
    }
  }

  /** Shows the previous month, never one before the current month. */
  fun showPreviousMonth() {
    val currentMonth = currentDay().yearMonth
    edit { state ->
      if (state.visibleMonth.isAfter(currentMonth)) {
        state.copy(visibleMonth = state.visibleMonth.minusMonths(1))
      } else {
        state
      }
    }
  }

  /** Shows the next month. */
  fun showNextMonth() {
    edit { it.copy(visibleMonth = it.visibleMonth.plusMonths(1)) }
  }

  /** Chooses [date] as the start or the end of the trip; days in the past are ignored. */
  fun selectDate(date: LocalDate) {
    if (date.isBefore(currentDay())) return
    edit { state ->
      when {
        !state.isSelectingEndDate || state.startDate == null ->
            state.copy(
                startDate = date,
                endDate = date,
                isSelectingEndDate = true,
            )
        date.isBefore(state.startDate) -> state.copy(startDate = date, endDate = date)
        else -> state.copy(endDate = date, isSelectingEndDate = false)
      }
    }
  }

  /** Chooses both ends at once and shows the month of the first day; past ranges are ignored. */
  fun selectRange(start: LocalDate, end: LocalDate) {
    if (start.isBefore(currentDay()) || end.isBefore(start)) return
    edit {
      it.copy(
          startDate = start,
          endDate = end,
          isSelectingEndDate = false,
          visibleMonth = start.yearMonth,
      )
    }
  }

  /** Forgets the chosen dates. */
  fun clearDates() {
    edit { it.copy(startDate = null, endDate = null, isSelectingEndDate = false) }
  }
}

private const val DESTINATION_SEARCH_DEBOUNCE_MS = 300L
