// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

actual fun logWarning(tag: String, message: String, error: Throwable) {
  println("W/$tag: $message: $error")
}
