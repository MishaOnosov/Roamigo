// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.sampleDestination
import com.swent.roamigo.model.time.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SavedTripDraftTest {
  private val today = LocalDate(2026, 12, 3)

  @Test
  fun restoredCalendarOpensOnTheStartMonth() {
    val restored = restore(startDate = LocalDate(2027, 2, 10))

    assertEquals(YearMonth(2027, 2), restored.visibleMonth)
  }

  @Test
  fun pastDatesAreDroppedSoTheUserChoosesAgain() {
    val handle = savedDraft(startDate = LocalDate(2026, 10, 10))
    handle[CreateTripSavedStateKeys.SELECTING_END_DATE] = true

    val restored = (handle.restoreTripDraft(today) as SavedTripDraft.Restored).state

    assertNull(restored.startDate)
    assertNull(restored.endDate)
    assertFalse(restored.isSelectingEndDate)
    assertEquals(today.yearMonth, restored.visibleMonth)
    assertEquals(listOf(sampleDestination("Lisbon")), restored.selectedDestinations)
  }

  @Test
  fun draftWithoutDatesIsRestoredWithoutAny() {
    val handle = SavedStateHandle()
    handle.saveTripDraft(
        CreateTripUiState(selectedDestinations = listOf(sampleDestination("Lisbon")))
    )

    val restored = (handle.restoreTripDraft(today) as SavedTripDraft.Restored).state

    assertNull(restored.startDate)
    assertNull(restored.endDate)
    assertEquals(listOf(sampleDestination("Lisbon")), restored.selectedDestinations)
  }

  @Test
  fun aSingleSavedDateIsUnreadable() {
    val handle = savedDraft()
    handle.remove<Any?>(CreateTripSavedStateKeys.END_DATE)

    assertEquals(SavedTripDraft.Unreadable, handle.restoreTripDraft(today))
  }

  @Test
  fun startDateTodayIsKept() {
    val restored = restore(startDate = today)

    assertEquals(today, restored.startDate)
    assertEquals(today.plusDays(2), restored.endDate)
  }

  @Test
  fun nothingSavedRestoresNothing() {
    assertEquals(SavedTripDraft.None, SavedStateHandle().restoreTripDraft(today))
  }

  @Test
  fun endDateBeforeStartDateIsUnreadable() {
    assertUnreadable(CreateTripSavedStateKeys.END_DATE, "2027-01-01")
  }

  @Test
  fun destinationWithoutANameOrValidCoordinatesIsUnreadable() {
    assertUnreadable(CreateTripSavedStateKeys.DESTINATION_NAMES, arrayListOf(" "))
    assertUnreadable(CreateTripSavedStateKeys.DESTINATION_LATITUDES, doubleArrayOf(Double.NaN))
    assertUnreadable(
        CreateTripSavedStateKeys.DESTINATION_LONGITUDES,
        doubleArrayOf(Double.POSITIVE_INFINITY),
    )
  }

  @Test
  fun repeatedDestinationIsUnreadable() {
    val handle = savedDraft(listOf(sampleDestination("Lisbon"), sampleDestination("Porto")))
    handle[CreateTripSavedStateKeys.DESTINATION_IDS] =
        arrayListOf(sampleDestination("Lisbon").stableId, sampleDestination("Lisbon").stableId)

    assertEquals(SavedTripDraft.Unreadable, handle.restoreTripDraft(today))
  }

  @Test
  fun fieldOfTheWrongTypeIsUnreadable() {
    assertUnreadable(CreateTripSavedStateKeys.DESTINATION_NAMES, arrayListOf(1))
    assertUnreadable(CreateTripSavedStateKeys.SELECTING_END_DATE, "true")
  }

  @Test
  fun draftSavedBeforeTripmatesExistedIsRestoredWithoutAny() {
    val handle = savedDraft()
    handle.remove<Any?>(TRIPMATE_IDS_KEY)
    handle.remove<Any?>(TRIPMATE_NAMES_KEY)

    val restored = (handle.restoreTripDraft(today) as SavedTripDraft.Restored).state

    assertEquals(listOf(sampleDestination("Lisbon")), restored.selectedDestinations)
    assertEquals(emptyList<Tripmate>(), restored.selectedTripmates)
  }

  @Test
  fun unusableTripmatesDoNotCostTheRestOfTheDraft() {
    val handle = savedDraft()
    handle[TRIPMATE_IDS_KEY] = arrayListOf("sam", "mia")
    assertEquals(emptyList<Tripmate>(), handle.readTripmates())

    handle[TRIPMATE_NAMES_KEY] = arrayListOf<Any>("Sam", 1)
    val restored = (handle.restoreTripDraft(today) as SavedTripDraft.Restored).state

    assertEquals(listOf(Tripmate("sam", "Sam")), restored.selectedTripmates)
  }

  private fun assertUnreadable(key: String, value: Any) {
    val handle = savedDraft()
    handle[key] = value

    assertEquals(SavedTripDraft.Unreadable, handle.restoreTripDraft(today))
  }

  private fun savedDraft(
      destinations: List<Destination> = listOf(sampleDestination("Lisbon")),
      startDate: LocalDate = LocalDate(2027, 2, 10),
  ): SavedStateHandle =
      SavedStateHandle().apply {
        saveTripDraft(
            CreateTripUiState(
                selectedDestinations = destinations,
                startDate = startDate,
                endDate = startDate.plusDays(2),
            )
        )
      }

  private fun restore(startDate: LocalDate): CreateTripUiState {
    val saved = savedDraft(startDate = startDate).restoreTripDraft(today)
    return (saved as SavedTripDraft.Restored).state
  }
}
