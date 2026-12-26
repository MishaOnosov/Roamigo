// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip.voting

import com.google.firebase.functions.FirebaseFunctions
import com.swent.roamigo.model.FUNCTIONS_REGION
import kotlinx.coroutines.tasks.await

/** [VoteResolutionService] backed by the Cloud Functions. */
internal class VoteResolutionServiceFunctions(
    private val functions: () -> FirebaseFunctions = {
      FirebaseFunctions.getInstance(FUNCTIONS_REGION)
    },
) : VoteResolutionService {
  override suspend fun createRevote(tripId: String, parentVoteId: String, voteId: String) {
    functions()
        .getHttpsCallable("createRevote")
        .call(mapOf("tripId" to tripId, "parentVoteId" to parentVoteId, "voteId" to voteId))
        .await()
  }

  override suspend fun resolveByOwner(tripId: String, voteId: String, optionId: String) {
    functions()
        .getHttpsCallable("resolveVoteByOwner")
        .call(mapOf("tripId" to tripId, "voteId" to voteId, "optionId" to optionId))
        .await()
  }
}
