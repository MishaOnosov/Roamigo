// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

/** iOS has no credential picker yet, so no error is known to come from one. */
internal actual fun credentialFailureOf(error: Exception): CredentialFailure? = null
