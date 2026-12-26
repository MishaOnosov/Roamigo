// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import android.util.Log

internal actual fun logSignInFailure(message: String, error: Throwable) {
  Log.w("AuthenticationViewModel", message, error)
}
