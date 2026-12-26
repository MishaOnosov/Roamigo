// AI assistance was used for implementation support.
package com.swent.roamigo.model.authentication

import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.swent.roamigo.model.FUNCTIONS_REGION
import java.net.ConnectException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * The [AccountDeletionService] that calls the `deleteAccount` Cloud Function.
 *
 * @param functions the callable functions of the project; tests replace them to control the answer.
 */
class AccountDeletionServiceFunctions(
    private val functions: () -> FirebaseFunctions = {
      FirebaseFunctions.getInstance(FUNCTIONS_REGION)
    },
) : AccountDeletionService {

  override suspend fun deleteAccount() {
    try {
      functions()
          .getHttpsCallable("deleteAccount")
          .withTimeout(TIMEOUT_MINUTES, TimeUnit.MINUTES)
          .call()
          .await()
    } catch (error: CancellationException) {
      throw error
    } catch (error: Exception) {
      if (!error.saysAccountIsGone()) throw accountDeletionExceptionFor(error)
    }
  }

  private companion object {
    /** The function's own limit; the default of 70 seconds is too short for many photos. */
    const val TIMEOUT_MINUTES = 9L
  }
}

private fun Throwable.causes(): Sequence<Throwable> = generateSequence(this) { it.cause }

// The session's token can only be renewed while the account exists. When an earlier request deleted
// it but the answer was lost, the next one fails like this before it is sent.
private fun Throwable.saysAccountIsGone(): Boolean =
    causes().any {
      it is FirebaseAuthInvalidUserException && it.errorCode == "ERROR_USER_NOT_FOUND"
    }

/** Maps a failed call to what it means for the account. */
internal fun accountDeletionExceptionFor(error: Exception): AccountDeletionException {
  // These two are the only network errors that prove the request never reached the server.
  if (error.causes().any { it is UnknownHostException || it is ConnectException }) {
    return AccountDeletionException.Offline(error)
  }
  return when ((error as? FirebaseFunctionsException)?.code) {
    FirebaseFunctionsException.Code.FAILED_PRECONDITION,
    FirebaseFunctionsException.Code.UNAUTHENTICATED ->
        AccountDeletionException.RecentSignInRequired(error)
    FirebaseFunctionsException.Code.NOT_FOUND -> AccountDeletionException.NotAvailable(error)
    else -> AccountDeletionException.Interrupted(error)
  }
}
