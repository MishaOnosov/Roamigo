// AI assistance was used for implementation support.
package com.swent.roamigo.model

/** Writes a warning to the platform's log: Logcat on Android, the console on iOS. */
expect fun socialLogWarning(tag: String, message: String, error: Throwable)
