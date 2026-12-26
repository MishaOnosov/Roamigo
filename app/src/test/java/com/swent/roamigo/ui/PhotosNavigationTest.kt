// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.Timestamp
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.destination.sampleDestinationRepository
import com.swent.roamigo.model.friends.FakeFriendRepository
import com.swent.roamigo.model.location.FakeLocationRepository
import com.swent.roamigo.model.photo.FakePhotoRepository
import com.swent.roamigo.model.photo.PhotoRepository
import com.swent.roamigo.model.photo.TripPhoto
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.model.trip.voting.InMemoryVoteRepository
import com.swent.roamigo.model.users.FakeUserRepository
import com.swent.roamigo.model.users.User
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.photos.TestPhotoRepository
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trips.TripsMessage
import com.swent.roamigo.ui.trips.TripsUiState
import java.io.IOException
import kotlin.time.Clock
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
class PhotosNavigationTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val tripId = "trip #1"
  private val tripName = "Lisbon & Porto / 2026?"
  private val connectivity = FakeConnectivityRepository()
  private lateinit var navController: NavHostController

  private fun openTrips(
      photoRepository: PhotoRepository = FakePhotoRepository(),
      memberIds: List<String> = listOf("owner", "member"),
  ) {
    val now = Clock.System.now().epochSeconds
    val trip = navigationTestTrip(tripId, tripName, memberIds)
    composeRule.setContent {
      navController = rememberNavController()
      RoamigoTheme {
        TestRoamigoApp(
            friendRepository = FakeFriendRepository("member"),
            userRepository = FakeUserRepository(User("member", "Member", null)),
            voteRepository = InMemoryVoteRepository(emptyList()),
            destinationRepository = sampleDestinationRepository(),
            tripRepository =
                FakeTripRepository(
                    trips =
                        listOf(
                            trip.copy(
                                uid = "other",
                                name = "Other trip",
                                startDate = Timestamp(now + 86400, 0),
                                endDate = Timestamp(now + 172800, 0),
                                status = TripStatus.PLANNED,
                            ),
                            trip,
                        )
                ),
            authRepository =
                FakeAuthRepository(
                    AuthenticatedUser("member", "Member", null, null),
                    initiallySignedIn = true,
                ),
            photoRepository = photoRepository,
            connectivityRepository = connectivity,
            locationRepository = FakeLocationRepository(),
            navController = navController,
        )
      }
    }
    composeRule.waitUntil {
      composeRule.onAllNodesWithTag(C.Tag.trips_main_trip_card).fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun openPhotos(
      photoRepository: PhotoRepository = FakePhotoRepository(),
      memberIds: List<String> = listOf("owner", "member"),
  ) {
    openTrips(photoRepository, memberIds)
    composeRule.onNodeWithTag(C.Tag.trips_main_trip_card).performClick()
    composeRule.onNodeWithText("Votes").performClick()
    composeRule.openTripPhotos()
  }

  @Test
  fun photosOnOtherScreensOpensThePhotosOfTheTripOnTheHomeCard() {
    openTrips()
    composeRule.onNodeWithTag(C.Tag.trips_navigation_friends).performClick()

    composeRule.onNodeWithTag(C.Tag.trips_navigation_photos).performClick()

    composeRule.onNodeWithTag(C.Tag.photos_screen).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trips_navigation_photos).assertIsSelected()
    composeRule.onNodeWithText(tripName).assertIsDisplayed()
    composeRule.runOnIdle {
      assertEquals(tripId, navController.currentBackStackEntry?.arguments?.getString("tripId"))
      assertEquals(Route.TRIPS, navController.previousBackStackEntry?.destination?.route)
    }
  }

  @Test
  fun photosAsksToChooseATripWhenTripsHomeIsNotBehindTheScreen() {
    openTrips()
    composeRule.runOnIdle {
      navController.navigate(Route.FRIENDS) { popUpTo(Route.TRIPS) { inclusive = true } }
    }

    composeRule.onNodeWithTag(C.Tag.trips_navigation_photos).performClick()

    composeRule.onNodeWithTag(C.Tag.trips_screen).assertIsDisplayed()
    assertEquals("Choose a trip to see its photos.", ShadowToast.getTextOfLatestToast())
  }

  @Test
  fun theMessageTellsLoadingAndFailedTripsFromHavingNone() {
    assertEquals(
        R.string.trips_photos_loading,
        noHomeTripMessage(TripsUiState(isLoading = true)),
    )
    assertEquals(
        R.string.trips_photos_load_error,
        noHomeTripMessage(TripsUiState(isLoading = false, errorMessage = TripsMessage.LoadFailed)),
    )
    assertEquals(R.string.trips_photos_no_trip, noHomeTripMessage(TripsUiState(isLoading = false)))
  }

  @Test
  fun thePhotosTabOfATripOpensItsPhotos() {
    openPhotos()

    composeRule.onNodeWithTag(C.Tag.photos_screen).assertIsDisplayed()
    composeRule.onNodeWithText(tripName).assertIsDisplayed()
    composeRule.runOnIdle {
      assertEquals(Route.TRIP_DETAILS, navController.currentBackStackEntry?.destination?.route)
      assertEquals(tripId, navController.currentBackStackEntry?.arguments?.getString("tripId"))
    }
  }

  @Test
  fun followsTheConnectionInjectedIntoTheApp() {
    connectivity.online.value = false
    openPhotos()

    composeRule.onNodeWithTag(C.Tag.photos_banner).assertIsDisplayed()
  }

  @Test
  fun galleryFailureKeepsTheTripHeaderVisible() {
    val repository =
        TestPhotoRepository(composeRule.activity.cacheDir).apply {
          galleryError = IOException("Gallery unavailable")
        }
    openPhotos(repository)

    composeRule.onNodeWithTag(C.Tag.photos_gallery_error).assertIsDisplayed()
    composeRule.onNodeWithText(tripName).assertIsDisplayed()
  }

  @Test
  fun photoSummaryTracksGalleryUpdatesAndCountsDistinctMembers() {
    val repository = FakePhotoRepository()
    openPhotos(repository, memberIds = listOf("owner", "member", "member"))

    composeRule.onNodeWithText("0 photos, 2 people").assertIsDisplayed()

    repository.setUploaded(listOf(TripPhoto("photo-1", "member", 0, null, byteArrayOf())))

    composeRule.onNodeWithText("1 photo, 2 people").assertIsDisplayed()
  }

  @Test
  fun switchingBackAcrossTripTabsKeepsTheTripAndBackButtonReturnsToTrips() {
    openPhotos()

    composeRule.openItinerary()
    composeRule.onNodeWithText("Votes").performClick()
    composeRule.openItinerary()
    composeRule.openTripPhotos()
    composeRule.onNodeWithTag(C.Tag.photos_screen).assertIsDisplayed()
    composeRule.onNodeWithText(tripName).assertIsDisplayed()
    composeRule.runOnIdle {
      assertEquals(Route.TRIP_DETAILS, navController.currentBackStackEntry?.destination?.route)
      assertEquals(tripId, navController.currentBackStackEntry?.arguments?.getString("tripId"))
    }

    composeRule
        .onNodeWithContentDescription(
            composeRule.activity.getString(com.swent.roamigo.R.string.trip_details_back)
        )
        .performClick()
    composeRule.onNodeWithContentDescription("Back").performClick()

    composeRule.onNodeWithTag(C.Tag.trips_screen).assertIsDisplayed()
  }

  @Test
  fun backFromPhotosReturnsToDetailsAndThenTrips() {
    openPhotos()

    composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    composeRule.onNodeWithTag(C.Tag.trip_overview_map).assertExists()
    composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

    composeRule.onNodeWithTag(C.Tag.trips_screen).assertIsDisplayed()
  }
}
