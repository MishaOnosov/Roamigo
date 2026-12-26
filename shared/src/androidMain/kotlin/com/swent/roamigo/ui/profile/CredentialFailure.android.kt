// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException

internal actual fun credentialFailureOf(error: Exception): CredentialFailure? =
    when (error) {
      is GetCredentialCancellationException -> CredentialFailure.CANCELLED
      is GetCredentialException -> CredentialFailure.FAILED
      else -> null
    }
