// AI assistance was used for test development.
package com.swent.roamigo.ui.trip.details

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.itinerary.TripLoadError
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class TripDetailsTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val clicks = mutableListOf<String>()

  private fun show(
      state: TripDetailsUiState,
      memberCount: Int? = 3,
      isSharing: Boolean = false,
      canInvite: Boolean = true,
      tripError: TripLoadError? = null,
  ) {
    composeRule.setContent {
      RoamigoTheme {
        TripDetailsScreen(
            state = state,
            memberCount = memberCount,
            tripError = tripError,
            onRetryTrip = { clicks += "retry" },
            isSharing = isSharing,
            onMembersClick = { clicks += "members" },
            onInviteClick = { clicks += "invite" }.takeIf { canInvite },
            onPlacesClick = { clicks += "places" },
            onVotesClick = { clicks += "votes" },
            onPhotosClick = { clicks += "photos" },
            onMapClick = { clicks += "map" },
        )
      }
    }
  }

  @Test
  fun theNextStopOpensDirectionsToItInAnotherApp() {
    val opened = mutableListOf<String>()
    composeRule.setContent {
      RoamigoTheme {
        TripDetailsScreen(
            state = TripDetailsUiState(nextStop = stop),
            memberCount = 3,
            tripError = null,
            onRetryTrip = {},
            isSharing = false,
            onMembersClick = {},
            onInviteClick = null,
            onPlacesClick = {},
            onVotesClick = {},
            onPhotosClick = {},
            onMapClick = {},
            uriNavigator = { opened += it.toString() },
        )
      }
    }

    composeRule.onNodeWithText("11:30").assertIsDisplayed()
    composeRule.onNodeWithText("Sacré-Cœur").assertIsDisplayed()
    tap(C.Tag.trip_overview_directions)

    assertEquals(1, opened.size)
    assertTrue(opened.single(), opened.single().startsWith("geo:0,0?q=48.8867,2.3431"))
  }

  @Test
  fun withNothingAheadItSaysSoAndLeadsToThePlan() {
    show(TripDetailsUiState(nothingAhead = true))

    composeRule.onNodeWithTag(C.Tag.trip_overview_directions).assertDoesNotExist()
    tap(C.Tag.trip_overview_nothing_ahead)

    assertEquals(listOf("places"), clicks)
  }

  @Test
  fun aTripThatCannotBePlannedDoesNotOfferToAddPlaces() {
    composeRule.setContent {
      RoamigoTheme {
        TripDetailsScreen(
            state = TripDetailsUiState(nothingAhead = true),
            memberCount = 3,
            tripError = null,
            onRetryTrip = {},
            isSharing = false,
            onMembersClick = {},
            onInviteClick = null,
            onPlacesClick = {},
            onVotesClick = {},
            onPhotosClick = {},
            onMapClick = {},
            canPlan = false,
        )
      }
    }

    composeRule.onNodeWithTag(C.Tag.trip_overview_nothing_ahead).assertDoesNotExist()
  }

  private val stop =
      NextStop(
          "stop",
          "trip",
          "Sacré-Cœur",
          "Montmartre",
          48.8867,
          2.3431,
          LocalDateTime(2026, 12, 24, 11, 30),
      )

  private fun tap(tag: String) = composeRule.onNodeWithTag(tag).performScrollTo().performClick()

  @Test
  fun showsTheCountsAndEachCardLeadsToItsPart() {
    show(
        TripDetailsUiState(
            suggestedPlaces = 14,
            placesAwaitingVotes = 6,
            openVotes = 2,
            voteClosesToday = true,
        ),
        isSharing = true,
    )

    composeRule.onNodeWithText("3 travelers, you’re sharing location").assertIsDisplayed()
    composeRule.onNodeWithText("14 suggested, 6 waiting for votes").assertIsDisplayed()
    composeRule.onNodeWithText("2 open, closes today").assertIsDisplayed()

    listOf(
            C.Tag.trip_overview_members,
            C.Tag.trip_overview_invite,
            C.Tag.trip_overview_places,
            C.Tag.trip_overview_votes,
            C.Tag.trip_overview_photos,
            C.Tag.trip_overview_map,
        )
        .forEach { tap(it) }

    assertEquals(listOf("members", "invite", "places", "votes", "photos", "map"), clicks)
  }

  @Test
  fun saysWhenCountsCannotBeReadAndHidesInviteFromMembersWhoCannot() {
    show(TripDetailsUiState(loadFailed = true), canInvite = false)

    composeRule.onNodeWithTag(C.Tag.trip_overview_invite).assertDoesNotExist()
    composeRule.onNodeWithText("3 travelers").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_overview_votes).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun theMapButtonSitsAtTheBottomWhenThereIsRoom() {
    show(TripDetailsUiState())

    val root = composeRule.onRoot().getUnclippedBoundsInRoot()
    val button = composeRule.onNodeWithTag(C.Tag.trip_overview_map).getUnclippedBoundsInRoot()
    val photos = composeRule.onNodeWithTag(C.Tag.trip_overview_photos).getUnclippedBoundsInRoot()
    assertTrue(root.bottom - button.bottom < 24.dp)
    assertTrue(button.top - photos.bottom > 100.dp)
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
  fun theMapButtonScrollsWithTheCardsOnAShortScreenWithLargeText() {
    show(TripDetailsUiState(suggestedPlaces = 14, placesAwaitingVotes = 6, openVotes = 2))

    composeRule.onNodeWithTag(C.Tag.trip_overview_map).assertIsNotDisplayed()
    tap(C.Tag.trip_overview_map)
    composeRule.onNodeWithTag(C.Tag.trip_overview_map).assertIsDisplayed()

    assertEquals(listOf("map"), clicks)
  }

  @Test
  fun keepsPhotosAndMapReachableWhenTheTripCannotBeRead() {
    show(
        TripDetailsUiState(),
        memberCount = null,
        tripError = TripLoadError.UNAVAILABLE_OFFLINE,
    )

    tap(C.Tag.trip_overview_photos)
    tap(C.Tag.trip_overview_map)

    assertEquals(listOf("photos", "map"), clicks)
  }
}
