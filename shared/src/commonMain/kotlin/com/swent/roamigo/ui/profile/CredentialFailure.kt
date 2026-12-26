// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

/** How asking the user for a credential can fail. */
internal enum class CredentialFailure {
  CANCELLED,
  FAILED,
}

/** What [error] says about a credential request, or null when it is not about one. */
internal expect fun credentialFailureOf(error: Exception): CredentialFailure?
