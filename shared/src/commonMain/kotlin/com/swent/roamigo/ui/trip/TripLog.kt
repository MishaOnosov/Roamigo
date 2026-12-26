// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

/** Records a failure the user is not told about. */
expect fun logWarning(tag: String, message: String, error: Throwable)
