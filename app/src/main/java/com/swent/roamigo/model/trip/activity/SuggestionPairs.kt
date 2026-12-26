// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip.activity

import com.google.firebase.Timestamp
import com.swent.roamigo.model.time.truncatedToMicros
import com.swent.roamigo.model.toDomainInstant
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteOption
import com.swent.roamigo.model.trip.voting.VoteStatus

/** Whether the user who sent the request, [currentUserId], is the one who wrote the suggestion. */
internal fun String.matchesSuggestionAuthor(currentUserId: String?): Boolean = this == currentUserId

/**
 * The suggestion and its initial vote, both created by [authorId], with the IDs [suggestionId] and
 * [voteId].
 */
internal fun ActivityDraft.newSuggestionPair(
    tripId: String,
    suggestionId: String,
    voteId: String,
    authorId: String,
    now: Timestamp = Timestamp.now(),
): SuggestionWithVote {
  val errors = validate(startRequired = false)
  if (errors.isNotEmpty()) throw ActivityCreationException.Validation(errors)
  // The Firestore repository stores the server's time instead, and returns this one only as an
  // estimate when it cannot read that back. Firestore keeps microseconds, so the estimate and the
  // in-memory values stay ones it could store. Both documents share it, as the rules require.
  val createdAt = Timestamp(now.seconds, now.nanoseconds / 1_000 * 1_000)
  val activity =
      copy(
              startTime = startTime?.truncatedToMicros(),
              endTime = endTime?.truncatedToMicros(),
          )
          .toActivity(suggestionId, tripId, authorId, createdAt, ActivityType.SUGGESTION)
          .copy(linkedVoteId = voteId)
  val vote =
      Vote(
          uid = voteId,
          tripId = tripId,
          question = activity.name,
          options = suggestionOptions,
          createdByUserId = authorId,
          status = VoteStatus.OPEN,
          creationTime = createdAt,
          closingTime = null,
          winningOptionId = null,
          suggestionId = suggestionId,
      )
  return SuggestionWithVote(activity, vote)
}

/**
 * Validates the identity, authorship, linkage and stored details of an existing suggestion and vote
 * pair, so an authorized retry returns the original pair without creating or overwriting either
 * document.
 */
internal fun storedSuggestionPair(
    activity: Activity?,
    vote: Vote?,
    tripId: String,
    suggestionId: String,
    voteId: String,
    authorId: String,
): SuggestionWithVote {
  if (
      (activity != null && activity.createdByUserId != authorId) ||
          (vote != null && vote.createdByUserId != authorId)
  ) {
    throw ActivityCreationException.PermissionDenied()
  }
  activity?.requireCreationMatch(authorId, ActivityType.SUGGESTION)
  if (activity == null || vote == null) throw ActivityCreationException.PairConflict()

  val linksMatch =
      activity.uid == suggestionId &&
          activity.tripId == tripId &&
          activity.linkedVoteId == voteId &&
          vote.uid == voteId &&
          vote.tripId == tripId &&
          vote.suggestionId == suggestionId
  val initialVoteMatches =
      vote.parentVoteId == null &&
          vote.round == 1 &&
          vote.question == activity.name &&
          vote.options == suggestionOptions &&
          vote.creationTime == activity.creationTime
  val openVoteHasNoOutcome =
      vote.status != VoteStatus.OPEN ||
          (vote.closingTime == null &&
              vote.winningOptionId == null &&
              vote.nextRoundVoteId == null &&
              vote.resolvedOptionId == null &&
              vote.resolvedByUserId == null)
  if (!linksMatch || !initialVoteMatches || !openVoteHasNoOutcome) {
    throw ActivityCreationException.PairConflict()
  }
  val storedDraft =
      ActivityDraft(
          name = activity.name,
          description = activity.description,
          location = activity.location,
          startTime = activity.startTime?.toDomainInstant(),
          endTime = activity.endTime?.toDomainInstant(),
      )
  if (storedDraft.validate(startRequired = false).isNotEmpty()) {
    throw ActivityCreationException.PairConflict()
  }
  return SuggestionWithVote(activity, vote)
}
