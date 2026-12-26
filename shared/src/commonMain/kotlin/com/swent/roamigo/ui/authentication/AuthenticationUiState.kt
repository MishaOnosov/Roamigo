// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import com.swent.roamigo.model.authentication.AuthenticatedUser

/** What went wrong with a sign-in; the screen words it. */
enum class AuthenticationError {
  SIGN_IN_CANCELLED,
  NO_CREDENTIALS,
  CREDENTIALS_FAILED,
  NETWORK,
  INVALID_CREDENTIAL,
  SIGN_IN_FAILED,
}

/** The platform could not hand over a credential, for the reason [error] names. */
class CredentialRequestException(val error: AuthenticationError, cause: Throwable? = null) :
    Exception(cause)

/**
 * Represents the UI state for authentication.
 *
 * Adapted from the SwEnt bootcamp:
 * https://github.com/swent-epfl/public/blob/main/bootcamp/deliverables/B3/1-Authentication.md
 *
 * @property isLoading Whether an authentication operation is in progress.
 * @property user The currently signed-in account, or null when not signed in.
 * @property error Why the last sign-in failed, or null when there is no error.
 */
data class AuthenticationUiState(
    val isLoading: Boolean = false,
    val user: AuthenticatedUser? = null,
    val error: AuthenticationError? = null,
)
