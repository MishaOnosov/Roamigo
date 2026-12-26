// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

internal actual fun logSignInFailure(message: String, error: Throwable) {
  println("AuthenticationViewModel: $message: ${error.stackTraceToString()}")
}
