// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.model.authentication.AccountDeletionException
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.authentication.SignInCredential
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import com.swent.roamigo.model.socialLogWarning
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why deleting the account, or signing out after it, did not finish. */
enum class DeleteAccountError {
  OFFLINE,
  SESSION_CHANGED,
  NOT_AVAILABLE,
  SIGN_IN_FAILED,
  FAILED,
  SIGN_IN_CANCELLED,
  WRONG_ACCOUNT,
  SIGN_OUT_FAILED,
}

/**
 * @property working a deletion, or the sign-out that follows it, is running.
 * @property accountDeleted the server deleted the account; only this device's session may remain.
 * @property signedOut the session ended too, so there is nothing left to show.
 */
data class DeleteAccountUiState(
    val email: String?,
    val working: Boolean = false,
    val accountDeleted: Boolean = false,
    val signedOut: Boolean = false,
    val error: DeleteAccountError? = null,
)

/**
 * Deletes the account that opened the screen, asking for a new sign-in only when the server wants
 * one, then ends this device's session like a sign-out.
 *
 * Nothing changes on the device before the server confirms, so a failed attempt leaves the user
 * signed in and able to repeat it.
 *
 * @param locationRepository The app-wide instance, whose sharings are stopped before signing out.
 */
class DeleteAccountViewModel(
    private val authRepository: AuthRepository,
    private val deletionService: AccountDeletionService,
    private val connectivityRepository: ConnectivityRepository,
    private val locationRepository: LocationRepository,
    private val endSession: suspend () -> Result<Unit>,
) : ViewModel() {
  private val account = authRepository.getCurrentUser()
  private val _uiState = MutableStateFlow(DeleteAccountUiState(email = account?.email))
  val uiState = _uiState.asStateFlow()

  /**
   * Deletes the account, or only finishes signing out when it is already deleted.
   *
   * @param requestCredential Asks the user to pick their Google account again.
   */
  fun deleteAccount(requestCredential: suspend () -> SignInCredential) {
    if (_uiState.value.working || _uiState.value.signedOut) return
    _uiState.update { it.copy(working = true, error = null) }
    viewModelScope.launch {
      val error =
          (if (_uiState.value.accountDeleted) null else deletionError(requestCredential))
              ?: signOutError()
      _uiState.update { it.copy(working = false, error = error) }
    }
  }

  /** Runs the deletion and returns why it failed, or `null` once it is done. */
  private suspend fun deletionError(
      requestCredential: suspend () -> SignInCredential
  ): DeleteAccountError? {
    if (!connectivityRepository.isOnline.first()) return DeleteAccountError.OFFLINE
    // The server deletes whoever is signed in, which must still be who confirmed on this screen.
    if (account == null || authRepository.getCurrentUser()?.uid != account.uid) {
      return DeleteAccountError.SESSION_CHANGED
    }
    try {
      try {
        deletionService.deleteAccount()
      } catch (_: AccountDeletionException.RecentSignInRequired) {
        reauthenticationError(requestCredential)?.let {
          return it
        }
        deletionService.deleteAccount()
      }
    } catch (error: AccountDeletionException) {
      socialLogWarning(TAG, "Account deletion failed", error)
      return when (error) {
        is AccountDeletionException.Offline -> DeleteAccountError.OFFLINE
        is AccountDeletionException.NotAvailable -> DeleteAccountError.NOT_AVAILABLE
        is AccountDeletionException.RecentSignInRequired -> DeleteAccountError.SIGN_IN_FAILED
        is AccountDeletionException.Interrupted -> DeleteAccountError.FAILED
      }
    }
    _uiState.update { it.copy(accountDeleted = true) }
    return null
  }

  private suspend fun reauthenticationError(
      requestCredential: suspend () -> SignInCredential
  ): DeleteAccountError? {
    val credential =
        try {
          requestCredential()
        } catch (error: Exception) {
          when (credentialFailureOf(error)) {
            CredentialFailure.CANCELLED -> return DeleteAccountError.SIGN_IN_CANCELLED
            CredentialFailure.FAILED -> {
              socialLogWarning(TAG, "Credential acquisition failed", error)
              return DeleteAccountError.SIGN_IN_FAILED
            }
            null -> throw error
          }
        }
    val error = authRepository.reauthenticateWithGoogle(credential).exceptionOrNull() ?: return null
    socialLogWarning(TAG, "Reauthentication failed", error)
    return when (error) {
      is AuthException.DifferentAccount -> DeleteAccountError.WRONG_ACCOUNT
      is AuthException.Network -> DeleteAccountError.OFFLINE
      else -> DeleteAccountError.SIGN_IN_FAILED
    }
  }

  private suspend fun signOutError(): DeleteAccountError? {
    locationRepository.stopSharingBeforeSignOut()
    val error = endSession().exceptionOrNull()
    if (error == null) {
      _uiState.update { it.copy(signedOut = true) }
      return null
    }
    socialLogWarning(TAG, "Sign-out after account deletion failed", error)
    return DeleteAccountError.SIGN_OUT_FAILED
  }

  companion object {
    private const val TAG = "DeleteAccountViewModel"

    fun factory(
        authRepository: AuthRepository,
        deletionService: AccountDeletionService,
        connectivityRepository: ConnectivityRepository,
        locationRepository: LocationRepository,
        endSession: suspend () -> Result<Unit>,
    ): ViewModelProvider.Factory = viewModelFactory {
      initializer {
        DeleteAccountViewModel(
            authRepository,
            deletionService,
            connectivityRepository,
            locationRepository,
            endSession,
        )
      }
    }
  }
}
