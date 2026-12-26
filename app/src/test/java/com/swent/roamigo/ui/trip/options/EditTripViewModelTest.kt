// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.options

import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.destination.PopularDestinations
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripChangeException
import com.swent.roamigo.model.trip.TripEdit
import com.swent.roamigo.model.trip.TripReadResult
import com.swent.roamigo.model.trip.TripRepository
import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditTripViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val zone = TimeZone.of("Europe/Zurich")
  private val today = LocalDate(2026, 9, 20)
  private val clock = ZonedClock.fixed(Instant.parse("2026-09-20T12:00:00Z"), zone)
  private val connectivity = FakeConnectivityRepository()
  private val trip = lisbonAndPorto(day(12), day(19), zone)

  private fun day(dayOfOctober: Int) = LocalDate(2026, 10, dayOfOctober)

  @Before fun setUp() = Dispatchers.setMain(dispatcher)

  @After fun tearDown() = Dispatchers.resetMain()

  private fun repository(stored: Trip = trip, activities: List<Activity> = emptyList()) =
      FakeTripRepository(listOf(stored), mapOf("trip" to activities), currentUserId = "alex")

  private fun TestScope.open(trips: TripRepository, userId: String = "alex"): EditTripViewModel =
      EditTripViewModel("trip", userId, trips, connectivity, null, clock).also {
        advanceUntilIdle()
      }

  private val EditTripViewModel.form
    get() = (uiState.value as EditTripUiState.Editing).form

  private val EditTripViewModel.unavailable
    get() = (uiState.value as EditTripUiState.Unavailable).reason

  @Test
  fun changesAreStoredWithTheVersionTheyAreBasedOn() =
      runTest(dispatcher) {
        val trips = repository(trip.copy(detailsVersion = 2))
        val model = open(trips)
        assertFalse(model.form.canSave)

        model.updateName("  Portugal  ")
        model.toggleCity(PopularDestinations.all.first { it.name == "Madrid" })
        model.toggleCity(lisbon.toDestination())
        model.selectDate(day(14))
        model.selectDate(day(16))
        assertTrue(model.form.canSave)
        model.save()
        advanceUntilIdle()

        assertEquals(EditTripUiState.Saved, model.uiState.value)
        val edit = trips.edits.single()
        assertEquals(2, edit.expectedVersion)
        assertEquals("Portugal", edit.name)
        assertEquals(listOf("Porto", "Madrid"), edit.destinations.map { it.name })
        assertEquals("ES", edit.destinations.last().countryCode)
        assertEquals(Instant.parse("2026-10-13T22:00:00Z"), edit.startDate)
        assertEquals(Instant.parse("2026-10-15T22:00:00Z"), edit.endDate)
      }

  @Test
  fun aNameChangeKeepsTheExactDatesAndCitiesOfTheTrip() =
      runTest(dispatcher) {
        // Stored by an organiser in Lisbon, so the days do not start at midnight in Zurich.
        val stored = lisbonAndPorto(day(12), day(19), TimeZone.of("Europe/Lisbon"))
        val trips = repository(stored)
        val model = open(trips)

        model.updateName("Portugal")
        model.save()
        advanceUntilIdle()

        val edit = trips.edits.single()
        assertEquals(stored.startDate.toDomainInstant(), edit.startDate)
        assertEquals(stored.endDate.toDomainInstant(), edit.endDate)
        assertEquals(stored.destinations, edit.destinations)
      }

  @Test
  fun theSameDetailsAreNotAChange() =
      runTest(dispatcher) {
        val model = open(repository())
        model.updateName(" Lisbon & Porto ")
        assertFalse(model.form.isChanged)
        model.save()
        assertFalse(model.form.isSaving)
      }

  @Test
  fun invalidDetailsCannotBeSaved() =
      runTest(dispatcher) {
        val model = open(repository())

        model.updateName(" ")
        assertTrue(model.form.isNameBlank && !model.form.canSave)
        model.updateName("x".repeat(101))
        assertTrue(model.form.isNameTooLong && !model.form.canSave)
        model.updateName("x".repeat(100))
        assertTrue(model.form.canSave)

        model.toggleCity(lisbon.toDestination())
        model.toggleCity(porto.toDestination())
        assertFalse(model.form.canSave)
        PopularDestinations.all.take(10).forEach(model::toggleCity)
        assertTrue(model.form.canSave)
        model.toggleCity(lisbon.toDestination())
        assertTrue(model.form.hasTooManyCities && !model.form.canSave)
      }

  @Test
  fun aLongStoredNameIsKeptWhileItIsNotChanged() =
      runTest(dispatcher) {
        val model = open(repository(trip.copy(name = "x".repeat(300))))
        model.selectDate(day(20))
        model.selectDate(day(21))
        assertTrue(model.form.canSave)
      }

  @Test
  fun aCityStoredWithoutAnIdCanBeRemoved() =
      runTest(dispatcher) {
        val legacy = lisbon.copy(destinationId = null, countryCode = null)
        val model = open(repository(trip.copy(destinations = listOf(legacy, porto))))
        model.toggleCity(legacy.toDestination())
        assertEquals(listOf(porto), model.form.edited.cities)
      }

  @Test
  fun theFormCountsThePlannedActivitiesOutsideTheNewDates() =
      runTest(dispatcher) {
        val activities =
            listOf(
                plannedOn(day(12), zone),
                plannedOn(day(15), zone),
                plannedOn(day(19), zone),
                plannedOn(day(12), zone, ActivityType.SUGGESTION),
                plannedOn(null, zone, ActivityType.SUGGESTION),
            )
        val model = open(repository(activities = activities))
        assertEquals(0, model.form.activitiesOutside)

        model.selectDate(day(14))
        model.selectDate(day(16))

        assertEquals(2, model.form.activitiesOutside)
      }

  @Test
  fun anUnreadablePlanLeavesTheCountUnknownInsteadOfZero() =
      runTest(dispatcher) {
        val failing =
            object : TripRepository by repository() {
              override suspend fun readActivitiesForTrip(tripId: String) =
                  throw IOException("unreadable")
            }
        val offline =
            object : TripRepository by repository() {
              override suspend fun readActivitiesForTrip(tripId: String) =
                  TripReadResult.UnavailableOffline
            }
        val cached =
            object : TripRepository by repository() {
              override suspend fun readActivitiesForTrip(tripId: String) =
                  TripReadResult.Cached(listOf(plannedOn(day(1), zone)))
            }
        assertNull(open(failing).form.activitiesOutside)
        assertNull(open(offline).form.activitiesOutside)
        assertEquals(1, open(cached).form.activitiesOutside)
      }

  @Test
  fun aNewRangeNeedsBothDaysAndIsUndoneWhenLeftHalfway() =
      runTest(dispatcher) {
        val model = open(repository())
        model.selectDate(day(20))
        assertTrue(model.form.pickingEnd && !model.form.canSave)
        // An earlier day starts the range again.
        model.selectDate(day(10))
        assertEquals(day(10), model.form.edited.startDate)
        assertTrue(model.form.pickingEnd)

        model.cancelUnfinishedDates()
        assertEquals(model.form.stored, model.form.edited)
        assertFalse(model.form.pickingEnd)

        model.selectDate(day(10))
        model.selectDate(day(11))
        model.cancelUnfinishedDates()
        assertEquals(day(10)..day(11), model.form.edited.run { startDate..endDate })
      }

  @Test
  fun aTripUnderWayOnlyChangesItsLastDay() =
      runTest(dispatcher) {
        val start = today.minusDays(3)
        val trips = repository(lisbonAndPorto(start, today.plusDays(2), zone))
        val model = open(trips)
        assertTrue(model.form.startLocked)

        model.selectDate(today.minusDays(1))
        assertFalse(model.form.isChanged)
        model.selectDate(today.plusDays(9))

        assertEquals(start..today.plusDays(9), model.form.edited.run { startDate..endDate })
        assertTrue(model.form.canSave)
      }

  @Test
  fun theCalendarStartsAtTheTripAndNeverGoesBeforeThisMonth() =
      runTest(dispatcher) {
        val model = open(repository())
        assertEquals(YearMonth(2026, 10), model.form.visibleMonth)
        repeat(3) { model.showPreviousMonth() }
        assertEquals(YearMonth(2026, 9), model.form.visibleMonth)
        model.showNextMonth()
        assertEquals(YearMonth(2026, 10), model.form.visibleMonth)
        assertFalse(model.form.isChanged)
      }

  @Test
  fun aConflictStopsSavingUntilTheLatestTripIsLoaded() =
      runTest(dispatcher) {
        val trips = repository()
        val model = open(trips)
        trips.updateTrip(
            TripEdit(
                "trip",
                0,
                "Other device",
                listOf(lisbon),
                trip.startDate.toDomainInstant(),
                trip.endDate.toDomainInstant(),
            )
        )

        model.updateName("Portugal")
        model.save()
        advanceUntilIdle()
        assertEquals(EditTripFailure.CONFLICT, model.form.failure)
        model.updateName("Portugal again")
        assertEquals(EditTripFailure.CONFLICT, model.form.failure)
        assertFalse(model.form.canSave)
        assertEquals("Other device", trips.getTrip("trip")?.name)

        model.load()
        advanceUntilIdle()
        assertEquals("Other device", model.form.edited.name)
        model.updateName("Portugal")
        model.save()
        advanceUntilIdle()
        assertEquals("Portugal", trips.getTrip("trip")?.name)
      }

  @Test
  fun eachFailureIsToldKeepsTheChangesAndCanBeRetried() =
      runTest(dispatcher) {
        val trips = repository()
        val model = open(trips)
        model.updateName("Portugal")
        mapOf(
                TripChangeException.NotAllowed() to EditTripFailure.NOT_ALLOWED,
                TripChangeException.Closed() to EditTripFailure.CLOSED,
                TripChangeException.Invalid() to EditTripFailure.INVALID,
                TripChangeException.Unavailable() to EditTripFailure.UNCONFIRMED,
            )
            .forEach { (error, failure) ->
              trips.changeFailure = error
              model.save()
              advanceUntilIdle()
              assertEquals(failure, model.form.failure)
              assertEquals("Portugal", model.form.edited.name)
            }

        trips.changeFailure = null
        model.save()
        advanceUntilIdle()
        // The retry repeats the same edit, which the server recognises if it was applied already.
        assertEquals(1, trips.edits.distinct().size)
        assertEquals(EditTripUiState.Saved, model.uiState.value)
        model.save()
        model.updateName("Too late")
        assertEquals(EditTripUiState.Saved, model.uiState.value)
      }

  @Test
  fun aSecondTapAndEditsWaitForTheRunningSave() =
      runTest(dispatcher) {
        val trips = repository().apply { changeGate = CompletableDeferred() }
        val model = open(trips)
        model.updateName("Portugal")
        model.save()
        model.save()
        model.updateName("Spain")
        advanceUntilIdle()
        assertTrue(model.form.isSaving)
        assertEquals("Portugal", trips.edits.single().name)
      }

  @Test
  fun offlineNothingIsReadOrSaved() =
      runTest(dispatcher) {
        val trips = repository()
        val model = open(trips)
        model.updateName("Portugal")
        connectivity.online.value = false
        model.save()
        advanceUntilIdle()
        assertEquals(EditTripFailure.OFFLINE, model.form.failure)
        assertTrue(trips.edits.isEmpty())

        val offline = open(trips)
        assertEquals(EditTripUnavailable.OFFLINE, offline.unavailable)
        connectivity.online.value = true
        offline.load()
        advanceUntilIdle()
        assertEquals("Lisbon & Porto", offline.form.edited.name)
      }

  @Test
  fun onlyTheOrganiserOfARunningTripGetsTheForm() =
      runTest(dispatcher) {
        assertEquals(EditTripUnavailable.NOT_ALLOWED, open(repository(), "sam").unavailable)
        assertEquals(EditTripUnavailable.NOT_ALLOWED, open(emptyRepository()).unavailable)
        val ended = lisbonAndPorto(today.minusDays(5), today.minusDays(1), zone)
        assertEquals(EditTripUnavailable.ENDED, open(repository(ended)).unavailable)
        val lastDay = lisbonAndPorto(today.minusDays(5), today, zone)
        assertTrue(open(repository(lastDay)).uiState.value is EditTripUiState.Editing)
        val broken =
            object : TripRepository by repository() {
              override suspend fun getCurrentTrip(tripId: String) = throw IOException("offline")
            }
        assertEquals(EditTripUnavailable.FAILED, open(broken).unavailable)
      }

  private fun emptyRepository() = FakeTripRepository(currentUserId = "alex")
}
