// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.connectivity.ConnectivityRepository
import com.swent.roamigo.model.connectivity.DefaultConnectivityRepository
import com.swent.roamigo.model.location.LocationRepository

/**
 * [DeleteAccountRoute] with the Android parts: the user proves who they are with their Google
 * account.
 *
 * @param connectivityRepository The device's own connectivity when it is null.
 * @param credentialManager Asks for the Google account again; the system's own when it is null.
 */
@Composable
fun DeleteAccountRoute(
    authRepository: AuthRepository,
    deletionService: AccountDeletionService,
    locationRepository: LocationRepository,
    connectivityRepository: ConnectivityRepository?,
    credentialManager: CredentialManager?,
    endSession: suspend () -> Result<Unit>,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val connectivity =
      remember(context, connectivityRepository) {
        connectivityRepository ?: DefaultConnectivityRepository(context)
      }
  val webClientId = stringResource(R.string.default_web_client_id)
  val manager = credentialManager ?: remember(context) { CredentialManager.create(context) }
  DeleteAccountRoute(
      authRepository = authRepository,
      deletionService = deletionService,
      locationRepository = locationRepository,
      connectivityRepository = connectivity,
      requestCredential = {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        manager.getCredential(context, request).credential
      },
      endSession = endSession,
      onBack = onBack,
      onDeleted = onDeleted,
      modifier = modifier,
  )
}
