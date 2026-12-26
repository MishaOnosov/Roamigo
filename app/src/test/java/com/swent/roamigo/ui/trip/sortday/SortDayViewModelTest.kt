// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.sortday

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.time.plusSeconds
import com.swent.roamigo.model.time.toLocalTime
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.activity.ActivityChangeException
import com.swent.roamigo.model.trip.activity.ActivityDraft
import com.swent.roamigo.model.trip.activity.ActivityRepository
import com.swent.roamigo.model.trip.activity.FakeActivityRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SortDayViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val zone: TimeZone = TimeZone.UTC
  private val day = LocalDate(2027, 3, 1)

  @Before fun setUp() = Dispatchers.setMain(dispatcher)

  @After fun tearDown() = Dispatchers.resetMain()

  private class Refusing(private val delegate: FakeActivityRepository = FakeActivityRepository()) :
      ActivityRepository by delegate {
    val refused = mutableSetOf<String>()
    val updates = mutableListOf<Pair<String, String?>>()

    override suspend fun updateActivity(
        tripId: String,
        activityId: String,
        draft: ActivityDraft,
        original: ActivityDraft?,
        operationId: String?,
    ): Activity {
      updates += activityId to operationId
      if (activityId in refused) throw ActivityChangeException.PermissionDenied()
      return delegate.updateActivity(tripId, activityId, draft, original, operationId)
    }

    suspend fun starts(zone: TimeZone) =
        delegate.observeActivities("trip").first().associate {
          it.uid to it.startTime!!.toDomainInstant().toLocalTime(zone).toString()
        }

    suspend fun length(id: String): Duration =
        delegate
            .observeActivities("trip")
            .first()
            .first { it.uid == id }
            .let { (it.endTime!!.toDomainInstant() - it.startTime!!.toDomainInstant()) }
  }

  private fun repository() =
      Refusing().also { repository ->
        runBlocking {
          listOf(Triple("a", 0, 9), Triple("b", 5, 11), Triple("c", 1, 15)).forEach {
              (id, step, hour) ->
            val start = day.atTime(LocalTime(hour, 0)).toInstant(zone)
            repository.createActivity(
                "trip",
                id,
                ActivityDraft(
                    id,
                    null,
                    TripLocation(48.0 + step * 0.01, 2.0, id),
                    start,
                    start.plusSeconds(1800L * (step + 1)),
                ),
            )
          }
        }
      }

  private fun TestScope.model(repository: ActivityRepository) =
      SortDayViewModel("trip", day, repository, zone = zone).also { advanceUntilIdle() }

  private val SortDayViewModel.ready
    get() = uiState.value as SortDayUiState.Ready

  @Test
  fun nothingChangesUntilTheNewOrderIsApplied() = runTest {
    val repository = repository()
    val model = model(repository)

    assertEquals(listOf("a", "c", "b"), model.ready.rows.map { it.id })
    assertEquals(LocalTime(15, 0), model.ready.rows[1].was)
    assertTrue(repository.updates.isEmpty())

    model.apply()
    advanceUntilIdle()

    assertEquals(mapOf("a" to "09:00", "b" to "15:00", "c" to "11:00"), repository.starts(zone))
    // Each activity keeps its own length.
    assertEquals(180.minutes, repository.length("b"))
    assertTrue(model.ready.done)
  }

  @Test
  fun aRefusedMoveIsReportedAndOnlyItIsTriedAgainWithTheSameOperation() = runTest {
    val repository = repository().apply { refused += "b" }
    val model = model(repository)

    model.apply()
    advanceUntilIdle()

    assertEquals(1, model.ready.failed)
    assertFalse(model.ready.done)

    repository.refused.clear()
    model.apply()
    advanceUntilIdle()

    assertTrue(model.ready.done)
    assertEquals(3, repository.updates.size)
    assertEquals(repository.updates.filter { it.first == "b" }.distinct().size, 1)
  }

  @Test
  fun aDayThatCannotBeReadSaysSo() = runTest {
    val broken =
        object : ActivityRepository by FakeActivityRepository() {
          override fun observeActivitySnapshots(tripId: String) =
              kotlinx.coroutines.flow.flowOf(
                  com.swent.roamigo.model.trip.TripReadResult.UnavailableOffline
              )
        }

    assertEquals(SortDayUiState.Unavailable, model(broken).uiState.value)
  }
}
