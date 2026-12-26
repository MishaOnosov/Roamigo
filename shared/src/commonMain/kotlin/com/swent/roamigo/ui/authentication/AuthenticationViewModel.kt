// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.authentication.SignInCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Google credential acquisition and authentication without exposing provider users.
 *
 * Adapted from the SwEnt bootcamp:
 * https://github.com/swent-epfl/public/blob/main/bootcamp/deliverables/B3/1-Authentication.md
 */
class AuthenticationViewModel(private val repository: AuthRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(AuthenticationUiState(user = repository.getCurrentUser()))
  val uiState = _uiState.asStateFlow()

  /**
   * Asks the platform for a credential with [requestCredential], then authenticates it. The request
   * reports the failures it knows as [CredentialRequestException].
   */
  fun signIn(requestCredential: suspend () -> SignInCredential) {
    if (_uiState.value.isLoading || _uiState.value.user != null) return
    _uiState.update { it.copy(isLoading = true, error = null) }

    viewModelScope.launch {
      try {
        val user = repository.signInWithGoogle(requestCredential()).getOrThrow()
        _uiState.value = AuthenticationUiState(user = user)
      } catch (e: CredentialRequestException) {
        showFeedback(e.error)
      } catch (e: CancellationException) {
        _uiState.update { it.copy(isLoading = false) }
        throw e
      } catch (e: AuthException) {
        logSignInFailure("Repository sign-in failed", e)
        showFeedback(repositoryError(e))
      } catch (e: Exception) {
        logSignInFailure("Unexpected sign-in failure", e)
        showFeedback(AuthenticationError.SIGN_IN_FAILED)
      }
    }
  }

  private fun repositoryError(failure: AuthException): AuthenticationError =
      when (failure) {
        is AuthException.Network -> AuthenticationError.NETWORK
        is AuthException.InvalidCredential -> AuthenticationError.INVALID_CREDENTIAL
        is AuthException.Unknown -> AuthenticationError.SIGN_IN_FAILED
      }

  private fun showFeedback(error: AuthenticationError) {
    _uiState.value = AuthenticationUiState(error = error)
  }
}

/** Keeps the details of a failed sign-in in the platform log. */
internal expect fun logSignInFailure(message: String, error: Throwable)
