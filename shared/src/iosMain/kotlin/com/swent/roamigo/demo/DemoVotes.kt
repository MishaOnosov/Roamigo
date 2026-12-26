// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.Timestamp
import com.swent.roamigo.model.trip.voting.BallotSnapshot
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteBallot
import com.swent.roamigo.model.trip.voting.VoteOption
import com.swent.roamigo.model.trip.voting.VoteRepository
import com.swent.roamigo.model.trip.voting.VoteResolutionService
import com.swent.roamigo.model.trip.voting.VoteSnapshot
import com.swent.roamigo.model.trip.voting.VoteSnapshotSource
import com.swent.roamigo.model.trip.voting.VoteStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** The trip the sample votes belong to. */
const val DEMO_TRIP_ID = "demo-trip"

private val DemoVote =
    Vote(
        uid = "demo-vote",
        tripId = DEMO_TRIP_ID,
        question = "Where do we eat tonight?",
        options = listOf(VoteOption("tapas", "Tapas bar"), VoteOption("market", "Food market")),
        createdByUserId = DemoUser.uid,
        status = VoteStatus.OPEN,
        creationTime = Timestamp(1_780_000_000, 0),
        closingTime = null,
        winningOptionId = null,
    )

/**
 * In-memory votes and ballots, starting with one open vote of [DEMO_TRIP_ID]. Its snapshots count
 * as server-confirmed so that screens show results. It checks no permissions.
 */
class DemoVoteRepository(private val members: Set<String> = setOf(DemoUser.uid, "demo-friend")) :
    VoteRepository {
  private val votes = MutableStateFlow(mapOf(DemoVote.key to DemoVote))
  private val ballots =
      MutableStateFlow(
          mapOf(
              DemoVote.key to
                  mapOf("demo-friend" to VoteBallot("demo-friend", "market", DemoVote.creationTime))
          )
      )

  private val Vote.key
    get() = tripId to uid

  override suspend fun createVote(vote: Vote) {
    // Repeating a creation keeps the stored vote, as the real repository does.
    votes.update { if (vote.key in it) it else it + (vote.key to vote) }
  }

  override suspend fun createRevote(vote: Vote) {
    val parentId = requireNotNull(vote.parentVoteId)
    votes.update {
      val parent = requireNotNull(it[vote.tripId to parentId])
      it + (vote.key to vote) + (parent.key to parent.copy(nextRoundVoteId = vote.uid))
    }
  }

  override suspend fun resolveByOwner(
      tripId: String,
      voteId: String,
      optionId: String,
      userId: String,
  ) = change(tripId, voteId) { it.copy(resolvedOptionId = optionId, resolvedByUserId = userId) }

  override suspend fun getVote(tripId: String, voteId: String): Vote? =
      votes.value[tripId to voteId]

  override fun observeVote(tripId: String, voteId: String): Flow<Vote?> =
      votes.map { it[tripId to voteId] }.distinctUntilChanged()

  override suspend fun closeVote(tripId: String, voteId: String) =
      change(tripId, voteId) {
        check(it.status == VoteStatus.OPEN) { "Vote is not open" }
        it.copy(status = VoteStatus.CLOSED)
      }

  override fun observeVotes(tripId: String): Flow<List<Vote>> =
      votes.map { all -> all.values.filter { it.tripId == tripId } }.distinctUntilChanged()

  override fun observeVoteSnapshots(tripId: String): Flow<VoteSnapshot> =
      observeVotes(tripId).map { VoteSnapshot(it, VoteSnapshotSource.SERVER_CONFIRMED) }

  override suspend fun submitBallot(tripId: String, voteId: String, ballot: VoteBallot) {
    ballots.update {
      val key = tripId to voteId
      it + (key to it[key].orEmpty() + (ballot.userId to ballot))
    }
  }

  override fun observeBallots(tripId: String, voteId: String): Flow<List<VoteBallot>> =
      ballots.map { it[tripId to voteId]?.values?.toList().orEmpty() }.distinctUntilChanged()

  override fun observeBallotSnapshots(tripId: String, voteId: String): Flow<BallotSnapshot> =
      observeBallots(tripId, voteId).map { BallotSnapshot(it, VoteSnapshotSource.SERVER_CONFIRMED) }

  override fun observeFinalBallotSnapshots(tripId: String, voteId: String): Flow<BallotSnapshot> =
      observeBallotSnapshots(tripId, voteId)

  override fun observeConfirmedMemberIds(tripId: String): Flow<Set<String>?> =
      MutableStateFlow(members)

  private fun change(tripId: String, voteId: String, transform: (Vote) -> Vote) {
    votes.update {
      val vote = requireNotNull(it[tripId to voteId]) { "Vote not found" }
      it + (vote.key to transform(vote))
    }
  }
}

/** Settles ties directly in [repository], where the app asks a Cloud Function to do it. */
class DemoVoteResolutionService(private val repository: DemoVoteRepository) :
    VoteResolutionService {
  override suspend fun createRevote(tripId: String, parentVoteId: String, voteId: String) {
    val parent = requireNotNull(repository.getVote(tripId, parentVoteId)) { "Vote not found" }
    repository.createRevote(
        parent.copy(
            uid = voteId,
            status = VoteStatus.OPEN,
            parentVoteId = parentVoteId,
            nextRoundVoteId = null,
            round = parent.round + 1,
            suggestionId = null,
        )
    )
  }

  override suspend fun resolveByOwner(tripId: String, voteId: String, optionId: String) =
      repository.resolveByOwner(tripId, voteId, optionId, DemoUser.uid)
}
