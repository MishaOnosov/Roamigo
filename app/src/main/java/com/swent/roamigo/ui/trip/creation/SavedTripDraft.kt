// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationKind
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_COUNTRY_CODES
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_COUNTRY_NAMES
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_GEONAME_IDS
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_IDS
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_KINDS
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_LATITUDES
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_LONGITUDES
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.DESTINATION_NAMES
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.END_DATE
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.SELECTING_END_DATE
import com.swent.roamigo.ui.trip.creation.CreateTripSavedStateKeys.START_DATE
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

/** What [restoreTripDraft] found in a [SavedStateHandle]. */
internal sealed interface SavedTripDraft {
  /** No draft was saved. */
  data object None : SavedTripDraft

  /** A draft was saved but cannot be read back. */
  data object Unreadable : SavedTripDraft

  /** The saved selections, applied to a fresh [CreateTripUiState]. */
  data class Restored(val state: CreateTripUiState) : SavedTripDraft
}

/** [androidx.lifecycle.SavedStateHandle] keys of the trip-creation flow, shared with its tests. */
internal object CreateTripSavedStateKeys {
  const val START_DATE = "draft_start_date"
  const val END_DATE = "draft_end_date"
  const val SELECTING_END_DATE = "draft_selecting_end_date"
  const val DESTINATION_IDS = "draft_destination_ids"
  const val DESTINATION_KINDS = "draft_destination_kinds"
  const val DESTINATION_NAMES = "draft_destination_names"
  const val DESTINATION_COUNTRY_NAMES = "draft_destination_country_names"
  const val DESTINATION_COUNTRY_CODES = "draft_destination_country_codes"
  const val DESTINATION_LATITUDES = "draft_destination_latitudes"
  const val DESTINATION_LONGITUDES = "draft_destination_longitudes"
  const val DESTINATION_GEONAME_IDS = "draft_destination_geoname_ids"
  const val SUBMISSION_ID = "submission_id"
  const val SUBMISSION_ZONE = "submission_zone"
  const val CREATED_TRIP_ID = "created_trip_id"

  /** Keys of the flexible-dates and traveler choices that older versions saved; only cleared. */
  val REMOVED = listOf("draft_flexible_dates", "draft_travel_mode", "draft_traveler_count")

  /** Keys written by [saveTripDraft]. */
  val DRAFT =
      listOf(
          START_DATE,
          END_DATE,
          SELECTING_END_DATE,
          DESTINATION_IDS,
          DESTINATION_KINDS,
          DESTINATION_NAMES,
          DESTINATION_COUNTRY_NAMES,
          DESTINATION_COUNTRY_CODES,
          DESTINATION_LATITUDES,
          DESTINATION_LONGITUDES,
          DESTINATION_GEONAME_IDS,
          TRIPMATE_IDS_KEY,
          TRIPMATE_NAMES_KEY,
      )
}

/** Saves the user's selections from [state] so they survive process death. */
internal fun SavedStateHandle.saveTripDraft(state: CreateTripUiState) {
  val destinations = state.selectedDestinations
  if (state.startDate == null || state.endDate == null) {
    remove<String>(START_DATE)
    remove<String>(END_DATE)
  } else {
    this[START_DATE] = state.startDate.toString()
    this[END_DATE] = state.endDate.toString()
  }
  this[SELECTING_END_DATE] = state.isSelectingEndDate
  this[DESTINATION_IDS] = ArrayList(destinations.map { it.stableId })
  this[DESTINATION_KINDS] = ArrayList(destinations.map { it.kind.name })
  this[DESTINATION_NAMES] = ArrayList(destinations.map { it.name })
  this[DESTINATION_COUNTRY_NAMES] = ArrayList(destinations.map { it.countryName })
  this[DESTINATION_COUNTRY_CODES] = ArrayList(destinations.map { it.countryCode })
  this[DESTINATION_LATITUDES] = destinations.map { it.latitude }.toDoubleArray()
  this[DESTINATION_LONGITUDES] = destinations.map { it.longitude }.toDoubleArray()
  this[DESTINATION_GEONAME_IDS] = destinations.map { it.geonameId }.toIntArray()
  saveTripmates(state.selectedTripmates)
}

/**
 * Reads back the selections saved by [saveTripDraft], rejecting any that fail validation.
 *
 * @param today The first day the user can still pick; earlier saved dates are dropped.
 */
internal fun SavedStateHandle.restoreTripDraft(today: LocalDate): SavedTripDraft {
  if (CreateTripSavedStateKeys.DRAFT.none { contains(it) }) return SavedTripDraft.None
  return try {
    SavedTripDraft.Restored(readTripDraft(today))
  } catch (_: IllegalArgumentException) {
    SavedTripDraft.Unreadable
  } catch (_: IllegalStateException) {
    SavedTripDraft.Unreadable
  } catch (_: ClassCastException) {
    SavedTripDraft.Unreadable
  } catch (_: DateTimeException) {
    SavedTripDraft.Unreadable
  }
}

/** Removes the selections saved by [saveTripDraft]. */
internal fun SavedStateHandle.clearTripDraft() {
  (CreateTripSavedStateKeys.DRAFT + CreateTripSavedStateKeys.REMOVED).forEach { remove<Any?>(it) }
}

private fun SavedStateHandle.readTripDraft(today: LocalDate): CreateTripUiState {
  // A draft without dates saves neither of them; one alone means the draft is damaged.
  val dates =
      if (contains(START_DATE) || contains(END_DATE)) {
        LocalDate.parse(value<String>(START_DATE))..LocalDate.parse(value<String>(END_DATE))
      } else null
  require(dates == null || !dates.isEmpty())

  val ids = strings(DESTINATION_IDS)
  val kinds = strings(DESTINATION_KINDS)
  val names = strings(DESTINATION_NAMES)
  val countryNames = strings(DESTINATION_COUNTRY_NAMES)
  val countryCodes = strings(DESTINATION_COUNTRY_CODES)
  val latitudes = value<DoubleArray>(DESTINATION_LATITUDES)
  val longitudes = value<DoubleArray>(DESTINATION_LONGITUDES)
  val geonameIds = value<IntArray>(DESTINATION_GEONAME_IDS)
  require(
      listOf(
              kinds.size,
              names.size,
              countryNames.size,
              countryCodes.size,
              latitudes.size,
              longitudes.size,
              geonameIds.size,
          )
          .all { it == ids.size }
  )
  val destinations =
      ids.indices.map { index ->
        Destination(
                stableId = ids[index],
                kind = DestinationKind.valueOf(kinds[index]),
                name = names[index],
                countryName = countryNames[index],
                countryCode = countryCodes[index],
                latitude = latitudes[index],
                longitude = longitudes[index],
                geonameId = geonameIds[index],
            )
            .also {
              require(it.name.isNotBlank() && it.latitude.isFinite() && it.longitude.isFinite())
            }
      }
  require(destinations.distinctBy { it.stableId }.size == destinations.size)

  // Dates that have passed can no longer be picked, so the user chooses again.
  val kept = dates?.takeUnless { it.start.isBefore(today) }
  return CreateTripUiState(
      selectedDestinations = destinations,
      visibleMonth = YearMonth.from(kept?.start ?: today),
      startDate = kept?.start,
      endDate = kept?.endInclusive,
      isSelectingEndDate = kept != null && value(SELECTING_END_DATE),
      selectedTripmates = readTripmates(),
  )
}

private inline fun <reified T : Any> SavedStateHandle.value(key: String): T =
    checkNotNull(get<Any?>(key) as? T) { "Missing or invalid saved draft field $key" }

private fun SavedStateHandle.strings(key: String): List<String> =
    value<List<*>>(key).map { it as String }
