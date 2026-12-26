// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

/** The picked file is an image, but larger than the app accepts. */
expect class PhotoTooLargeException(message: String) : Exception

/** Copies a photo the user picked on the phone into the app, so it can be shared like a new one. */
fun interface PhotoImporter {
  /**
   * Copies the image at [source] into [target]. Safe to call from the main thread.
   *
   * @param source the content URI the system photo picker returned.
   * @return when the photo was taken, in epoch milliseconds, or null if the file does not say so.
   * @throws PhotoTooLargeException if the image is too large to be shared.
   * @throws Exception if [source] cannot be read, or is not an image. [target] may then hold a part
   *   of it, and is the caller's to delete.
   */
  suspend fun import(source: String, target: PhotoFile): Long?
}
