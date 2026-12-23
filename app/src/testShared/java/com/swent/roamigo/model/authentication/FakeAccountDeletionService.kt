// AI assistance was used for implementation support.
package com.swent.roamigo.model.authentication

import kotlinx.coroutines.CompletableDeferred

/** Records deletion requests. Each one fails with the next of [failures], then they succeed. */
internal class FakeAccountDeletionService(vararg failures: Exception) : AccountDeletionService {
  private val remainingFailures = failures.toMutableList()

  /** When set, a request waits for it. */
  var gate: CompletableDeferred<Unit>? = null

  var requests = 0
    private set

  override suspend fun deleteAccount() {
    requests++
    gate?.await()
    remainingFailures.removeFirstOrNull()?.let { throw it }
  }
}
