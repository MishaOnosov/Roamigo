// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AuthRepository

/** Signs in through Credential Manager and forwards successful sign-in. */
@Composable
fun AuthenticationRoute(
    authRepository: AuthRepository,
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
    credentialManager: CredentialManager? = null,
) {
  val context = LocalContext.current
  val manager = credentialManager ?: remember(context) { CredentialManager.create(context) }
  AuthenticationRoute(
      authRepository = authRepository,
      onSignedIn = onSignedIn,
      onSignInClick = { viewModel -> viewModel.signIn(context, manager) },
      modifier = modifier,
  )
}

/** Requests a Google account using the caller's activity context, then authenticates it. */
fun AuthenticationViewModel.signIn(context: Context, credentialManager: CredentialManager) =
    signIn {
      try {
        val option =
            GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id))
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        credentialManager.getCredential(context, request).credential
      } catch (e: GetCredentialCancellationException) {
        throw CredentialRequestException(AuthenticationError.SIGN_IN_CANCELLED, e)
      } catch (e: NoCredentialException) {
        throw CredentialRequestException(AuthenticationError.NO_CREDENTIALS, e)
      } catch (e: GetCredentialException) {
        Log.w("AuthenticationViewModel", "Credential acquisition failed", e)
        throw CredentialRequestException(AuthenticationError.CREDENTIALS_FAILED, e)
      }
    }
