// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip.activity

import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.validDocumentId
import com.swent.roamigo.model.trip.voting.Vote
import com.swent.roamigo.model.trip.voting.VoteOption

/**
 * A persisted suggestion and its initial vote, which may already have advanced to a later round.
 */
data class SuggestionWithVote(val activity: Activity, val vote: Vote)

/** Creates a suggestion together with the vote on it. */
fun interface SuggestionVoteRepository {
  /**
   * Creates both documents atomically for the signed-in trip member. Generate [suggestionId] once
   * per submission. A retry by the same author returns the stored pair regardless of [draft]. Begin
   * at the returned vote and follow [Vote.nextRoundVoteId] for the current round.
   *
   * The signed-in author must match [expectedAuthorId]. Implementations reject a missing or
   * mismatched account before dispatching the write and verify the account across asynchronous
   * transaction and result boundaries.
   *
   * @throws IllegalArgumentException for invalid Firestore IDs, including a suggestion ID too long
   *   to fit the reserved vote prefix.
   * @throws ActivityCreationException for validation, permission, persistence or pair conflicts.
   */
  suspend fun createSuggestionWithVote(
      tripId: String,
      suggestionId: String,
      draft: ActivityDraft,
      expectedAuthorId: String,
  ): SuggestionWithVote
}

const val SUGGESTION_VOTE_PREFIX = "suggestion-"
const val SUGGESTION_YES_OPTION_ID = "YES"
const val SUGGESTION_NO_OPTION_ID = "NO"
val suggestionOptions =
    listOf(VoteOption(SUGGESTION_YES_OPTION_ID, "Yes"), VoteOption(SUGGESTION_NO_OPTION_ID, "No"))

/** The initial vote ID is the literal prefix `suggestion-` followed by the activity document ID. */
fun initialSuggestionVoteId(suggestionId: String): String =
    validateFirestoreDocumentId(SUGGESTION_VOTE_PREFIX + validateFirestoreDocumentId(suggestionId))

/** Returns [id] if it is a valid Firestore document ID and throws otherwise. */
fun validateFirestoreDocumentId(id: String): String {
  validDocumentId(id)
  // Lone surrogates cannot be written as UTF-8.
  val bytes =
      try {
        id.encodeToByteArray(throwOnInvalidSequence = true)
      } catch (_: CharacterCodingException) {
        throw IllegalArgumentException("Document ID must be valid UTF-8")
      }
  require(bytes.size <= 1500 && !(id.startsWith("__") && id.endsWith("__"))) {
    "Invalid Firestore document ID"
  }
  return id
}
