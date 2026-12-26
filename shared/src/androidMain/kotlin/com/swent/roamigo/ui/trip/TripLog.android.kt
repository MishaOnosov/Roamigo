// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import android.util.Log

actual fun logWarning(tag: String, message: String, error: Throwable) {
  Log.w(tag, message, error)
}
