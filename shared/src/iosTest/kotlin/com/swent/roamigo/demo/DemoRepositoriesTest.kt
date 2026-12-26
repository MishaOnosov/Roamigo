// AI assistance was used for implementation support.
package com.swent.roamigo.demo

import com.swent.roamigo.model.Timestamp
import com.swent.roamigo.model.trip.voting.VoteBallot
import com.swent.roamigo.model.trip.voting.VoteStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DemoRepositoriesTest {

  @Test
  fun signingOutAndBackIn() = runTest {
    val auth = DemoAuthRepository()
    assertEquals(DemoUser, auth.observeCurrentUser().first())

    auth.signOut()
    assertNull(auth.getCurrentUser())

    auth.signInWithGoogle(DemoCredential())
    assertEquals(DemoUser, auth.getCurrentUser())
  }

  @Test
  fun aBallotReplacesTheSameMembersEarlierOne() = runTest {
    val votes = DemoVoteRepository()
    val vote = votes.observeVotes(DEMO_TRIP_ID).first().single()

    for (option in vote.options) {
      votes.submitBallot(
          DEMO_TRIP_ID,
          vote.uid,
          VoteBallot(DemoUser.uid, option.uid, Timestamp(0, 0)),
      )
    }

    val own =
        votes.observeBallots(DEMO_TRIP_ID, vote.uid).first().filter { it.userId == DemoUser.uid }
    assertEquals(vote.options.last().uid, own.single().optionId)
  }

  @Test
  fun aRevoteIsLinkedToItsClosedParent() = runTest {
    val votes = DemoVoteRepository()
    val parent = votes.observeVotes(DEMO_TRIP_ID).first().single()
    votes.closeVote(DEMO_TRIP_ID, parent.uid)

    DemoVoteResolutionService(votes).createRevote(DEMO_TRIP_ID, parent.uid, "round-2")

    val child = assertNotNull(votes.getVote(DEMO_TRIP_ID, "round-2"))
    assertEquals(VoteStatus.OPEN, child.status)
    assertEquals(2, child.round)
    assertEquals("round-2", votes.getVote(DEMO_TRIP_ID, parent.uid)?.nextRoundVoteId)
  }
}
