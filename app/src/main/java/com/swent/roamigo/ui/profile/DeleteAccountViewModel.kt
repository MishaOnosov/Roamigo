// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import android.util.Log
import androidx.annotation.StringRes
import androidx.credentials.Credential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AccountDeletionException
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    @StringRes val errorMessageRes: Int? = null,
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
  fun deleteAccount(requestCredential: suspend () -> Credential) {
    if (_uiState.value.working || _uiState.value.signedOut) return
    _uiState.update { it.copy(working = true, errorMessageRes = null) }
    viewModelScope.launch {
      val error =
          (if (_uiState.value.accountDeleted) null else deletionError(requestCredential))
              ?: signOutError()
      _uiState.update { it.copy(working = false, errorMessageRes = error) }
    }
  }

  /**
   * Runs the deletion and returns the string resource of its failure, or `null` once it is done.
   */
  private suspend fun deletionError(requestCredential: suspend () -> Credential): Int? {
    if (!connectivityRepository.isOnline.first()) return R.string.delete_account_offline
    // The server deletes whoever is signed in, which must still be who confirmed on this screen.
    if (account == null || authRepository.getCurrentUser()?.uid != account.uid) {
      return R.string.delete_account_session_changed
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
      Log.w(TAG, "Account deletion failed", error)
      return when (error) {
        is AccountDeletionException.Offline -> R.string.delete_account_offline
        is AccountDeletionException.NotAvailable -> R.string.delete_account_not_available
        is AccountDeletionException.RecentSignInRequired -> R.string.delete_account_sign_in_failed
        is AccountDeletionException.Interrupted -> R.string.delete_account_failed
      }
    }
    _uiState.update { it.copy(accountDeleted = true) }
    return null
  }

  private suspend fun reauthenticationError(requestCredential: suspend () -> Credential): Int? {
    val credential =
        try {
          requestCredential()
        } catch (_: GetCredentialCancellationException) {
          return R.string.delete_account_sign_in_cancelled
        } catch (error: GetCredentialException) {
          Log.w(TAG, "Credential acquisition failed", error)
          return R.string.delete_account_sign_in_failed
        }
    val error = authRepository.reauthenticateWithGoogle(credential).exceptionOrNull() ?: return null
    Log.w(TAG, "Reauthentication failed", error)
    return when (error) {
      is AuthException.DifferentAccount -> R.string.delete_account_wrong_account
      is AuthException.Network -> R.string.delete_account_offline
      else -> R.string.delete_account_sign_in_failed
    }
  }

  private suspend fun signOutError(): Int? {
    locationRepository.stopSharingBeforeSignOut()
    val error = endSession().exceptionOrNull()
    if (error == null) {
      _uiState.update { it.copy(signedOut = true) }
      return null
    }
    Log.w(TAG, "Sign-out after account deletion failed", error)
    return R.string.delete_account_sign_out_failed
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
