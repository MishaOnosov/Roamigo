// AI assistance was used for implementation support.
package com.swent.roamigo.model

import android.util.Log

actual fun socialLogWarning(tag: String, message: String, error: Throwable) {
  Log.w(tag, message, error)
}
