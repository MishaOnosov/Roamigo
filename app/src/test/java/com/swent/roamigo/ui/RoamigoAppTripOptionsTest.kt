// AI assistance was used for implementation support.
package com.swent.roamigo.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.destination.sampleDestinationRepository
import com.swent.roamigo.model.friends.FakeFriendRepository
import com.swent.roamigo.model.location.FakeLocationRepository
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.trip.FakeTripDeletionService
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TripChangeException
import com.swent.roamigo.model.trip.voting.InMemoryVoteRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinationsTestTags
import com.swent.roamigo.ui.trip.creation.components.TripCalendarTestTags
import com.swent.roamigo.ui.trip.options.lisbon
import com.swent.roamigo.ui.trip.options.lisbonAndPorto
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Editing and leaving a trip from its options, through the navigation of the whole app. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w600dp-h1200dp")
class RoamigoAppTripOptionsTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var navController: NavHostController
  private val today = currentDay()
  private val trip = lisbonAndPorto(today, today.plusDays(4), TimeZone.currentSystemDefault())
  private val location = FakeLocationRepository()
  private lateinit var trips: FakeTripRepository
  private val deletion = FakeTripDeletionService(onDeleted = { trips.removeTrip(it) })

  private fun openTrip(userId: String) {
    trips = FakeTripRepository(listOf(trip), currentUserId = userId)
    composeRule.setContent {
      navController = rememberNavController()
      RoamigoTheme {
        TestRoamigoApp(
            voteRepository = InMemoryVoteRepository(),
            tripRepository = trips,
            destinationRepository = sampleDestinationRepository(),
            authRepository =
                FakeAuthRepository(
                    AuthenticatedUser(userId, userId, null, null),
                    initiallySignedIn = true,
                ),
            friendRepository = FakeFriendRepository(userId, FakeFriendRepository.Store()),
            navController = navController,
            connectivityRepository = FakeConnectivityRepository(),
            locationRepository = location,
            tripDeletionService = deletion,
        )
      }
    }
    waitFor(C.Tag.trips_main_trip_card)
    composeRule.runOnUiThread { navController.navigate(Route.tripDetails(trip.uid)) }
    click(C.Tag.trip_more_button)
  }

  private fun waitFor(tag: String) =
      composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
      }

  private fun click(tag: String) {
    waitFor(tag)
    composeRule.onNodeWithTag(tag).performClick()
  }

  private fun waitForRoute(route: String) =
      composeRule.waitUntil(5_000) { navController.currentDestination?.route == route }

  @Test
  fun theOrganiserEditsTheTripAndTheTripScreenShowsIt() {
    openTrip("alex")
    composeRule.onNodeWithTag(C.Tag.trip_options_leave).assertDoesNotExist()
    click(C.Tag.trip_options_edit)
    waitForRoute(Route.EDIT_TRIP)

    waitFor(C.Tag.trip_edit_name)
    composeRule.onNodeWithTag(C.Tag.trip_edit_name).performTextReplacement("Porto and more")
    click(C.Tag.trip_edit_cities)
    click(SelectedDestinationsTestTags.removeFor(lisbon.destinationId.orEmpty()))
    click(C.Tag.trip_edit_done)
    click(C.Tag.trip_edit_dates)
    click(TripCalendarTestTags.dayFor(today))
    click(TripCalendarTestTags.dayFor(today))
    click(C.Tag.trip_edit_done)
    click(C.Tag.trip_edit_save)

    waitForRoute(Route.TRIP_DETAILS)
    composeRule.waitUntil(5_000) {
      composeRule.onAllNodesWithText("Porto and more").fetchSemanticsNodes().isNotEmpty()
    }
    val edit = trips.edits.single()
    assertEquals(listOf("Porto"), edit.destinations.map { it.name })
    assertEquals(edit.startDate, edit.endDate)
  }

  @Test
  fun leavingTheFormWithChangesAsksFirst() {
    openTrip("alex")
    click(C.Tag.trip_options_edit)
    waitFor(C.Tag.trip_edit_name)
    composeRule.onNodeWithTag(C.Tag.trip_edit_name).performTextReplacement("Porto")
    // Leaving the dates halfway restores them.
    click(C.Tag.trip_edit_dates)
    click(TripCalendarTestTags.dayFor(today))
    click(C.Tag.trip_edit_leave)

    click(C.Tag.trip_edit_leave)
    composeRule.onNodeWithText("Keep editing").performClick()
    click(C.Tag.trip_edit_leave)
    click(C.Tag.trip_edit_discard_confirm)

    waitForRoute(Route.TRIP_DETAILS)
    assertTrue(trips.edits.isEmpty())
  }

  @Test
  fun anUnchangedFormClosesAtOnce() {
    openTrip("alex")
    click(C.Tag.trip_options_edit)
    waitFor(C.Tag.trip_edit_name)
    click(C.Tag.trip_edit_leave)
    waitForRoute(Route.TRIP_DETAILS)
  }

  @Test
  fun theOrganiserDeletesTheTripFromTheForm() {
    openTrip("alex")
    click(C.Tag.trip_options_edit)
    click(C.Tag.trip_edit_delete)
    click(C.Tag.trip_delete_confirm)

    waitForRoute(Route.TRIPS)
    assertEquals(listOf(trip.uid), deletion.deleted)
    waitUntilTripsHomeIsEmpty()
  }

  @Test
  fun aMemberLeavesAndTripsHomeNoLongerShowsTheTrip() {
    openTrip("sam")
    composeRule.onNodeWithTag(C.Tag.trip_options_edit).assertDoesNotExist()
    click(C.Tag.trip_options_leave)
    composeRule.runOnIdle { trips.changeFailure = TripChangeException.Unavailable() }
    click(C.Tag.trip_leave_confirm)
    waitFor(C.Tag.trip_leave_error)
    assertEquals(Route.TRIP_DETAILS, navController.currentDestination?.route)

    composeRule.runOnIdle { trips.changeFailure = null }
    click(C.Tag.trip_leave_confirm)

    waitForRoute(Route.TRIPS)
    assertEquals(trip.uid, location.stopSharingCalls.last())
    assertEquals(2, trips.leaveCalls.size)
    composeRule.runOnIdle {
      assertNull(
          navController.currentBackStack.value.find { it.destination.route == Route.TRIP_DETAILS }
      )
    }
    waitUntilTripsHomeIsEmpty()
  }

  @Test
  fun theOptionsOpenTheMembersAndStayingKeepsTheTrip() {
    openTrip("sam")
    click(C.Tag.trip_options_leave)
    click(C.Tag.trip_leave_stay)
    composeRule.waitUntil(5_000) {
      composeRule.onAllNodesWithTag(C.Tag.trip_leave_sheet).fetchSemanticsNodes().isEmpty()
    }
    assertTrue(trips.leaveCalls.isEmpty())

    click(C.Tag.trip_more_button)
    click(C.Tag.trip_options_members)
    waitForRoute(Route.MEMBERS)
  }

  private fun waitUntilTripsHomeIsEmpty() =
      composeRule.waitUntil(5_000) {
        composeRule.onAllNodesWithTag(C.Tag.trips_main_trip_card).fetchSemanticsNodes().isEmpty()
      }
}
