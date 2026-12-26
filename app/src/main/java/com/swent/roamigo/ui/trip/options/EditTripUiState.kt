// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationKind
import com.swent.roamigo.model.trip.MAX_DESTINATIONS
import com.swent.roamigo.model.trip.MAX_TRIP_NAME_LENGTH
import com.swent.roamigo.model.validCountryCodeOrNull
import java.util.Locale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** What the form that edits a trip shows. */
internal sealed interface EditTripUiState {
  /** The stored trip is being read. */
  data object Loading : EditTripUiState

  /** The trip cannot be edited; [reason] says why. */
  data class Unavailable(val reason: EditTripUnavailable) : EditTripUiState

  /** The form. */
  data class Editing(val form: EditTripForm) : EditTripUiState

  /** The changes are stored; the screen leaves. */
  data object Saved : EditTripUiState
}

/** Why the form cannot open. */
internal enum class EditTripUnavailable {
  /** The device is offline. An edit is based on the stored trip, so it needs a connection. */
  OFFLINE,

  /** Reading the trip failed; trying again may work. */
  FAILED,

  /** The trip is gone, or this user is not its organiser. */
  NOT_ALLOWED,

  /** The trip has ended, so it is read-only. */
  ENDED,
}

/** Why the last attempt to save failed. */
internal enum class EditTripFailure {
  OFFLINE,
  CONFLICT,
  NOT_ALLOWED,
  CLOSED,
  INVALID,
  UNCONFIRMED,
}

/** The details the organiser edits: what is stored, and what they want instead. */
internal data class EditTripDetails(
    val name: String,
    val cities: List<TripLocation>,
    val startDate: LocalDate,
    val endDate: LocalDate,
)

/**
 * The state of the form.
 *
 * @property stored the details the edit started from.
 * @property edited the details as changed so far.
 * @property startLocked whether the trip is under way, so that its first day can no longer change.
 * @property pickingEnd whether the first day of a new range is chosen and the last one is not.
 * @property visibleMonth the month the calendar shows.
 * @property plannedDays the day of each planned activity, or `null` when they could not be read.
 */
internal data class EditTripForm(
    val stored: EditTripDetails,
    val edited: EditTripDetails = stored,
    val startLocked: Boolean = false,
    val pickingEnd: Boolean = false,
    val visibleMonth: YearMonth = stored.startDate.yearMonth,
    val plannedDays: List<LocalDate>? = emptyList(),
    val isSaving: Boolean = false,
    val failure: EditTripFailure? = null,
) {
  /** Whether anything differs from the stored trip. */
  val isChanged: Boolean
    get() = edited != stored && edited.copy(name = edited.name.trim()) != stored

  val datesChanged: Boolean
    get() = edited.startDate != stored.startDate || edited.endDate != stored.endDate

  val isNameBlank: Boolean
    get() = edited.name.isBlank()

  /** A longer name made from the cities at creation is kept while it is not changed. */
  val isNameTooLong: Boolean
    get() = edited.name.trim().length > MAX_TRIP_NAME_LENGTH && edited.name.trim() != stored.name

  val hasTooManyCities: Boolean
    get() = edited.cities.size > MAX_DESTINATIONS

  /** How many planned activities the edited dates leave out, or `null` when unknown. */
  val activitiesOutside: Int?
    get() = plannedDays?.count { it !in edited.startDate..edited.endDate }

  val canSave: Boolean
    get() =
        isChanged &&
            !isSaving &&
            !pickingEnd &&
            !isNameBlank &&
            !isNameTooLong &&
            edited.cities.isNotEmpty() &&
            !hasTooManyCities &&
            // Another attempt from the same version would only be refused again.
            failure != EditTripFailure.CONFLICT
}

/**
 * The city of a stored trip as the destination components show it. A city stored without its id
 * gets one from its name and place, which only has to be the same each time.
 */
internal fun TripLocation.toDestination(): Destination =
    Destination(
        stableId = destinationId ?: "stored:$name:$latitude:$longitude",
        kind = DestinationKind.CITY,
        name = name,
        countryName =
            countryCode?.let { Locale.Builder().setRegion(it).build().displayCountry }.orEmpty(),
        countryCode = countryCode.orEmpty(),
        latitude = latitude,
        longitude = longitude,
        // Only a photo lookup needs it, and a city of the trip is only shown as a chip.
        geonameId = 0,
    )

/** The city as it is stored in a trip, the same way as when the trip was created. */
internal fun Destination.toTripLocation(): TripLocation =
    TripLocation(
        latitude = latitude,
        longitude = longitude,
        name = name,
        countryCode = countryCode.validCountryCodeOrNull(),
        destinationId = stableId,
    )
