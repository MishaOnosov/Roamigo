// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
package com.swent.roamigo.ui.trip.creation

import com.swent.roamigo.model.destination.FakeDestinationRepository
import com.swent.roamigo.model.destination.sampleDestination
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.time.plusMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.onDay
import kotlinx.datetime.yearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateTripC2ViewModelTest {
  @Test
  fun aWholeRangeIsSetAtOnceAndShownAndCanBeCleared() {
    val viewModel = model()
    val start = currentDay().yearMonth.plusMonths(2).onDay(3)
    viewModel.selectDate(start.minusDays(1))

    viewModel.selectRange(start, start.plusDays(6))

    val chosen = viewModel.uiState.value
    assertEquals(start, chosen.startDate)
    assertEquals(start.plusDays(6), chosen.endDate)
    assertFalse(chosen.isSelectingEndDate)
    assertEquals(start.yearMonth, chosen.visibleMonth)

    viewModel.clearDates()

    assertNull(viewModel.uiState.value.startDate)
    assertNull(viewModel.uiState.value.endDate)
  }

  @Test
  fun aPastOrReversedRangeIsIgnored() {
    val viewModel = model()
    val today = currentDay()

    viewModel.selectRange(today.minusDays(1), today.plusDays(1))
    viewModel.selectRange(today.plusDays(3), today.plusDays(2))

    assertNull(viewModel.uiState.value.startDate)
  }

  private fun model() =
      createTestCreateTripViewModel(
          repository = com.swent.roamigo.model.trip.FakeTripRepository(),
          destinationRepository = FakeDestinationRepository(),
      )

  @Test
  fun noDatesAreChosenForTheUser() {
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )
    viewModel.toggleDestination(sampleDestination("Lisbon"))

    assertNull(viewModel.uiState.value.startDate)
    assertNull(viewModel.uiState.value.endDate)
    assertEquals(0L, viewModel.uiState.value.tripDays)
    assertEquals(0L, viewModel.uiState.value.tripNights)
    assertFalse(viewModel.uiState.value.canCreateTrip)

    viewModel.selectSampleDates()
    assertTrue(viewModel.uiState.value.canCreateTrip)
  }

  @Test
  fun calendarNavigationAndRangeSelectionHandleMonthAndYearBoundaries() {
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )
    val currentMonth = currentDay().yearMonth

    viewModel.showPreviousMonth()
    assertEquals(currentMonth, viewModel.uiState.value.visibleMonth)
    viewModel.showNextMonth()
    assertEquals(currentMonth.plusMonths(1), viewModel.uiState.value.visibleMonth)
    viewModel.showPreviousMonth()
    assertEquals(currentMonth, viewModel.uiState.value.visibleMonth)

    val start = LocalDate(currentDay().yearMonth.year + 1, 12, 31)
    val end = start.plusDays(2)
    viewModel.selectDate(start)
    viewModel.selectDate(end)

    assertEquals(start, viewModel.uiState.value.startDate)
    assertEquals(end, viewModel.uiState.value.endDate)
    assertEquals(3L, viewModel.uiState.value.tripDays)
    assertEquals(2L, viewModel.uiState.value.tripNights)
  }

  @Test
  fun selectingAnEarlierDateStartsANewRange() {
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )
    val firstStart = currentDay().yearMonth.plusMonths(1).onDay(8)
    viewModel.selectDate(firstStart)
    viewModel.selectDate(firstStart.plusDays(4))
    viewModel.selectDate(firstStart.minusDays(2))

    assertEquals(firstStart.minusDays(2), viewModel.uiState.value.startDate)
    assertEquals(firstStart.minusDays(2), viewModel.uiState.value.endDate)
    assertTrue(viewModel.uiState.value.isSelectingEndDate)
    assertFalse(viewModel.uiState.value.canCreateTrip)
  }

  @Test
  fun draftRemainsInvalidUntilBothDatesAreSelected() {
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )
    viewModel.toggleDestination(sampleDestination("Lisbon"))
    viewModel.selectDate(currentDay())

    assertTrue(viewModel.uiState.value.isSelectingEndDate)
    assertFalse(viewModel.uiState.value.canCreateTrip)
  }

  @Test
  fun pastDatesAreRejectedAndCannotMakeTheDraftCreatable() {
    val pastDate = currentDay().minusDays(1)
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )
    val originalState = viewModel.uiState.value

    viewModel.selectDate(pastDate)

    assertEquals(originalState, viewModel.uiState.value)
    val stateWithPastStart =
        originalState.copy(
            startDate = pastDate,
            endDate = currentDay().plusDays(1),
            selectedDestinations = listOf(sampleDestination("Lisbon")),
        )
    assertFalse(stateWithPastStart.canCreateTrip)
  }

  @Test
  fun destinationToggleRejectsBlankNamesAndAcceptsStructuredDestinations() {
    val viewModel =
        createTestCreateTripViewModel(
            repository = com.swent.roamigo.model.trip.FakeTripRepository(),
            destinationRepository = FakeDestinationRepository(),
        )

    viewModel.toggleDestination(sampleDestination("Lisbon").copy(name = "   "))
    assertTrue(viewModel.uiState.value.selectedDestinations.isEmpty())
    assertFalse(viewModel.uiState.value.canCreateTrip)

    viewModel.toggleDestination(sampleDestination("Lisbon"))
    assertEquals(listOf(sampleDestination("Lisbon")), viewModel.uiState.value.selectedDestinations)
  }
}
