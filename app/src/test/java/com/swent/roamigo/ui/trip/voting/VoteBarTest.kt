// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting

import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.Timestamp
import com.swent.roamigo.model.trip.voting.VoteBallot
import com.swent.roamigo.model.trip.voting.VoteResult
import com.swent.roamigo.model.trip.voting.VoteStatus
import com.swent.roamigo.model.trip.voting.calculateVoteResult
import com.swent.roamigo.model.users.User
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.map.memberDisplayInfo
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.voting.components.VoteBar
import com.swent.roamigo.ui.trip.voting.components.VoteCard
import com.swent.roamigo.ui.trip.voting.components.VoteResultContent
import com.swent.roamigo.ui.trip.voting.components.VoteTurnout
import com.swent.roamigo.ui.trip.voting.components.voteShare
import com.swent.roamigo.ui.trip.voting.components.voteTurnout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-mdpi")
class VoteBarTest {
  // Stands for a device whose animations are turned off in the system settings.
  @get:Rule
  val composeRule =
      createComposeRule(
          object : MotionDurationScale {
            override val scaleFactor = 0f
          }
      )
  private val vote = interactionVote()

  private fun ballots(vararg choices: String) = choices.mapIndexed { index, option ->
    VoteBallot("member-$index", option, Timestamp(1, 0))
  }

  private fun width(tag: String) =
      composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width

  private fun bar(option: String) = width(C.Tag.voteBar(vote.uid, option))

  private fun fill(option: String) = width(C.Tag.voteBarFill(vote.uid, option))

  private fun summary(result: VoteResult) =
      LiveVoteSummary(
          result.counts,
          result.currentUserOptionId != null,
          optionByVoter = result.optionByVoter,
          currentUserOptionId = result.currentUserOptionId,
      )

  @Test
  fun shareIsThePartOfTheBallotsCastAndZeroBeforeAnyone() {
    assertEquals(0f, voteShare(0, 0))
    assertEquals(0.75f, voteShare(3, 4))
    assertEquals(1f, voteShare(2, 2))
  }

  @Test
  fun turnoutNeedsConfirmedVotersAndMembersWhoWereAsked() {
    val result = calculateVoteResult(vote.options, ballots("a", "b"))
    val members = setOf("member-0", "member-1", "absent")
    assertEquals(VoteTurnout(2, 3), voteTurnout(result, members))
    assertNull(voteTurnout(result, null))
    assertNull(voteTurnout(result, emptySet()))
    assertNull("a voter has left", voteTurnout(result, setOf("member-0", "absent")))
    assertNull(voteTurnout(VoteResult(result.counts, result.winningOptionIds), members))
  }

  @Test
  fun barJumpsToItsPlaceWhenAnimationsAreOff() {
    var count by mutableIntStateOf(1)
    composeRule.setContent { RoamigoTheme { VoteBar(vote.uid, "a", count, 4) } }
    assertEquals(bar("a") / 4, fill("a"), 1f)
    composeRule.mainClock.autoAdvance = false
    composeRule.runOnIdle { count = 4 }
    composeRule.waitForIdle()
    // Far less than the animation would take.
    composeRule.mainClock.advanceTimeBy(100)
    assertEquals(bar("a"), fill("a"), 1f)
  }

  @Test
  fun liveBarsShareOneScaleBesideTheVotersAndNameTheUsersChoice() {
    val result = calculateVoteResult(vote.options, ballots("a", "a", "a"), "member-0")
    val profiles =
        listOf("member-0" to "Alex", "member-1" to "Sam", "member-2" to "Mia").associate {
            (id, name) ->
          id to memberDisplayInfo(id, User(id, name, null))
        }
    composeRule.setContent {
      CompositionLocalProvider(LocalVoterProfiles provides profiles) {
        RoamigoTheme { VoteCard(vote, {}, summary = summary(result)) }
      }
    }
    composeRule.onNodeWithTag(C.Tag.voters(vote.uid, "a")).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.voters(vote.uid, "b")).assertDoesNotExist()
    // "b" has no voters to show, yet its bar must not be longer than the one it is compared with.
    assertEquals(bar("a"), bar("b"), 0.5f)
    assertEquals(bar("a"), fill("a"), 0.5f)
    assertEquals(0f, fill("b"), 0.5f)
    composeRule.onNodeWithText("Market · your vote").assertIsDisplayed()
    composeRule.onNodeWithText("Restaurant").assertIsDisplayed()
  }

  @Test
  fun aCardWhoseBallotsHaveNotLoadedShowsNeitherCountsNorBars() {
    composeRule.setContent { RoamigoTheme { VoteCard(vote, {}) } }
    composeRule
        .onNodeWithTag(C.Tag.voteCount(vote.uid, "a"), useUnmergedTree = true)
        .assertTextEquals("—")
    composeRule
        .onNodeWithTag(C.Tag.voteBar(vote.uid, "a"), useUnmergedTree = true)
        .assertDoesNotExist()
  }

  @Test
  fun tiedAndFinalResultsShowTheirShares() {
    val closed = vote.copy(status = VoteStatus.CLOSED)
    composeRule.setContent {
      RoamigoTheme {
        VoteCard(
            closed,
            {},
            finalResult = calculateVoteResult(vote.options, ballots("a", "b")),
        )
      }
    }
    assertEquals(bar("a") / 2, fill("a"), 1f)
    assertEquals(bar("b") / 2, fill("b"), 1f)
  }

  @Test
  fun resultDetailShowsTheShareOfEveryOption() {
    composeRule.setContent {
      RoamigoTheme {
        Surface {
          VoteResultContent(
              vote.copy(status = VoteStatus.CLOSED),
              calculateVoteResult(vote.options, ballots("a", "a", "a", "b")),
          )
        }
      }
    }
    assertEquals(bar("a") * 3 / 4, fill("a"), 1f)
    assertEquals(bar("b") / 4, fill("b"), 1f)
  }

  @Test
  fun votingFormShowsTheShareOfEveryOption() {
    composeRule.setContent {
      RoamigoTheme {
        VoteScreen(
            VoteUiState.Ready(vote, voteCounts = mapOf("a" to 1, "b" to 3)),
            {},
            {},
            {},
            {},
        )
      }
    }
    assertTrue(fill("b") > fill("a"))
    assertEquals(bar("a") / 4, fill("a"), 1f)
  }
}
