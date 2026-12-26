// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

/** Asks for the waiting photos to be uploaded as soon as the device is online. */
fun interface PhotoScheduler {
  /** Asks for the upload of the waiting photos to run as soon as possible. */
  fun schedule()
}
