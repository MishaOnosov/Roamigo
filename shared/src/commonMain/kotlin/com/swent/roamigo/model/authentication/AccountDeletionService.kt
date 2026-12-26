// AI assistance was used for implementation support.
package com.swent.roamigo.model.authentication

/** Why an account could not be deleted, in terms the screen can explain. */
sealed class AccountDeletionException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

  /** The last sign-in is too old. Nothing was deleted; sign in again, then repeat the request. */
  class RecentSignInRequired(cause: Throwable? = null) :
      AccountDeletionException("A recent sign-in is required", cause)

  /** The server could not be reached, so nothing was deleted. */
  class Offline(cause: Throwable? = null) :
      AccountDeletionException("Account deletion needs a connection", cause)

  /** The server has no account deletion yet, so nothing was deleted. */
  class NotAvailable(cause: Throwable? = null) :
      AccountDeletionException("Account deletion is not deployed", cause)

  /** The deletion stopped, or its answer was lost. Some data may be gone; repeating is safe. */
  class Interrupted(cause: Throwable? = null) :
      AccountDeletionException("Account deletion did not finish", cause)
}

/** Deletes accounts. A client cannot reach all of its data, so this goes through the server. */
fun interface AccountDeletionService {

  /**
   * Deletes the data and then the sign-in account of the signed-in user, always their own.
   *
   * Repeating it finishes an interrupted deletion, and succeeds when the account is already gone.
   * This device stays signed in until the caller ends its session.
   *
   * @throws AccountDeletionException when the account was not, or not fully, deleted.
   */
  suspend fun deleteAccount()
}
