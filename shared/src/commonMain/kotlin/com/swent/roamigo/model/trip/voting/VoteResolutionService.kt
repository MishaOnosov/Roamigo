// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip.voting

/** Trusted tie validation and atomic persistence; callers never supply counts or owner identity. */
interface VoteResolutionService {
  /** Opens a new vote [voteId] under [parentVoteId] to break a tie. */
  suspend fun createRevote(tripId: String, parentVoteId: String, voteId: String)

  /** Resolves the tied vote [voteId] by the trip owner's choice [optionId]. */
  suspend fun resolveByOwner(tripId: String, voteId: String, optionId: String)
}
