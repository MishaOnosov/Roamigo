// AI assistance was used for implementation support.
package com.swent.roamigo.model

actual fun socialLogWarning(tag: String, message: String, error: Throwable) {
  println("W/$tag: $message: $error")
}
