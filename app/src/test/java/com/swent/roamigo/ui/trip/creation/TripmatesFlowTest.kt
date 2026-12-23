// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.destination.sampleDestination
import com.swent.roamigo.model.destination.sampleDestinationRepository
import com.swent.roamigo.model.friends.FakeFriendRepository
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.inviting.FakeTripInvitationService
import com.swent.roamigo.model.trip.inviting.InvitationException
import com.swent.roamigo.model.trip.voting.InMemoryVoteRepository
import com.swent.roamigo.model.users.FakeUserRepository
import com.swent.roamigo.model.users.User
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.TestRoamigoApp
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationCardTestTags
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinationsTestTags
import com.swent.roamigo.ui.trip.creation.components.TripmateInvitationsTestTags
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** From choosing a friend in the form to their invitation, through the app's own navigation. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class TripmatesFlowTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val invitations = FakeTripInvitationService()
  private val trips = FakeTripRepository(currentUserId = "alex")

  @Test
  fun aFailedInvitationKeepsTheTripAndCanBeRetried() {
    invitations.failure = InvitationException.Unavailable()
    openForm(friendsOfAlex("sam"))
    choose("Lisbon")
    composeRule.onNodeWithTag(PlanTripTestTags.TRIPMATES_FIELD).performClick()
    waitForTag(TripmatesTestTags.rowFor("sam"))
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("sam")).assertIsOff().performClick()
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("sam")).assertIsOn()
    clickPrimary()
    composeRule
        .onNodeWithTag(SelectedDestinationsTestTags.removeTripmateFor("sam"))
        .assertIsDisplayed()

    clickPrimary()

    waitForTag(TripmateInvitationsTestTags.FAILED)
    composeRule.onNodeWithTag(TripReadyTestTags.TITLE).assertIsDisplayed()
    composeRule
        .onNodeWithTag(TripmateInvitationsTestTags.FAILED)
        .assertTextContains("Sam", substring = true)
    composeRule.onNodeWithTag(TripmateInvitationsTestTags.OTHER_WAY).assertIsDisplayed()

    invitations.failure = null
    composeRule.onNodeWithTag(TripmateInvitationsTestTags.RETRY).performClick()

    waitForTag("trip_ready_invited_title")
    composeRule.onNodeWithText("Invited Sam").assertIsDisplayed()
    composeRule.onNodeWithTag(TripmateInvitationsTestTags.FAILED).assertDoesNotExist()
    val tripIds = runBlocking { trips.getTrips() }.map { it.uid }
    assertEquals(1, tripIds.size)
    assertTrue(invitations.directSentFor.all { it == tripIds.single() to "sam" })
  }

  @Test
  fun theInvitationSheetIsOfferedWhenAnInvitationFails() {
    invitations.failure = InvitationException.NotAllowed()
    openForm(friendsOfAlex("sam"))
    choose("Lisbon")
    composeRule.onNodeWithTag(PlanTripTestTags.TRIPMATES_FIELD).performClick()
    waitForTag(TripmatesTestTags.rowFor("sam"))
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("sam")).performClick()
    clickPrimary()
    clickPrimary()
    waitForTag(TripmateInvitationsTestTags.OTHER_WAY)

    composeRule.onNodeWithTag(TripmateInvitationsTestTags.OTHER_WAY).performClick()

    waitForTag(C.Tag.invite_sheet)
  }

  @Test
  fun withoutFriendsTheTripCanStillBeCreated() {
    openForm(FakeFriendRepository("alex"))
    choose("Lisbon")
    composeRule.onNodeWithTag(PlanTripTestTags.TRIPMATES_FIELD).performClick()
    waitForTag(TripmatesTestTags.MESSAGE)
    composeRule
        .onNodeWithTag(TripmatesTestTags.MESSAGE)
        .assertTextContains("share an invitation link", substring = true)
    composeRule.onNodeWithTag(TripmatesTestTags.RETRY).assertDoesNotExist()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.BACK).performClick()

    clickPrimary()

    waitForTag("trip_ready")
    composeRule.onNodeWithTag(TripReadyTestTags.INVITE_CARD).performScrollTo().assertIsDisplayed()
    assertTrue(invitations.directSentFor.isEmpty())
  }

  @Test
  fun removingAChosenFriendAndLeavingAsksFirst() {
    openForm(friendsOfAlex("sam"))
    choose("Lisbon")
    composeRule.onNodeWithTag(PlanTripTestTags.TRIPMATES_FIELD).performClick()
    waitForTag(TripmatesTestTags.rowFor("sam"))
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("sam")).performClick()
    // Back keeps the choice, and leaving asks before dropping it.
    composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.CLOSE).performClick()
    composeRule.onNodeWithText("Keep editing").performClick()

    composeRule.onNodeWithTag(SelectedDestinationsTestTags.removeTripmateFor("sam")).performClick()
    composeRule
        .onNodeWithTag(SelectedDestinationsTestTags.removeTripmateFor("sam"))
        .assertDoesNotExist()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.CLOSE).performClick()
    composeRule.onNodeWithTag(C.Tag.create_trip_discard_confirm).performClick()

    waitForTag(C.Tag.trips_new_trip_button)
  }

  @Test
  fun aFriendsListThatCannotBeLoadedExplainsAndRetries() {
    var retries = 0
    showTripmates(TripmatesUiState.Failed, onRetry = { retries++ })
    composeRule
        .onNodeWithTag(TripmatesTestTags.MESSAGE)
        .assertTextContains("create the trip now", substring = true)
    composeRule.onNodeWithTag(TripmatesTestTags.RETRY).performClick()
    assertEquals(1, retries)
  }

  @Test
  fun loadingFriendsShowsProgress() {
    showTripmates(TripmatesUiState.Loading)
    composeRule.onNodeWithTag(TripmatesTestTags.LOADING).assertIsDisplayed()
  }

  @Test
  fun aFullTripOffersNoOneElseAndMissingProfilesAreMentioned() {
    val chosen = (1..MAX_TRIPMATES).map { Tripmate("friend-$it", "Friend $it") }
    val other = Tripmate("other", "Other")
    showTripmates(
        TripmatesUiState.Ready(listOf(other) + chosen, someUnavailable = true),
        selected = chosen,
    )

    composeRule.onNodeWithTag(TripmatesTestTags.LIMIT).assertTextContains("9", substring = true)
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("other")).assertIsNotEnabled()
    composeRule.onNodeWithTag(TripmatesTestTags.rowFor("friend-1")).assertIsOn()
    composeRule
        .onNodeWithTag(TripmatesTestTags.LIST)
        .performScrollToNode(hasTestTag(TripmatesTestTags.MESSAGE))
    composeRule.onNodeWithTag(TripmatesTestTags.MESSAGE).assertIsDisplayed()
  }

  private fun showTripmates(
      state: TripmatesUiState,
      selected: List<Tripmate> = emptyList(),
      onRetry: () -> Unit = {},
  ) = composeRule.setContent {
    RoamigoTheme { TripmatesScreen(state, selected, {}, onRetry, {}, {}) }
  }

  private fun friendsOfAlex(vararg ids: String): FakeFriendRepository = runBlocking {
    val store = FakeFriendRepository.Store()
    val alex = FakeFriendRepository("alex", store)
    ids.forEach { id ->
      val request = FakeFriendRepository(id, store).sendFriendRequest("alex")
      alex.acceptFriendRequest(id, request.uid)
    }
    alex
  }

  private fun openForm(friends: FakeFriendRepository) {
    composeRule.setContent {
      RoamigoTheme {
        TestRoamigoApp(
            friendRepository = friends,
            voteRepository = InMemoryVoteRepository(),
            destinationRepository = sampleDestinationRepository(),
            tripRepository = trips,
            userRepository =
                FakeUserRepository(User("alex", "Alex", null), listOf(User("sam", "Sam", null))),
            invitationService = invitations,
            authRepository =
                FakeAuthRepository(
                    AuthenticatedUser("alex", "Alex", null, null),
                    initiallySignedIn = true,
                ),
        )
      }
    }
    waitForTag(C.Tag.trips_new_trip_button)
    composeRule.onNodeWithTag(C.Tag.trips_new_trip_button).performClick()
  }

  private fun choose(city: String) {
    composeRule.searchSampleDestinations()
    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(sampleDestination(city).stableId))
        .performClick()
    clickPrimary()
    composeRule.chooseSampleDates()
  }

  private fun clickPrimary() =
      composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).performClick()

  private fun waitForTag(tag: String) =
      composeRule.waitUntil(5_000) {
        composeRule
            .onAllNodesWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()
      }
}
