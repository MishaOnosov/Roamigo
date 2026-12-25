// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.UUID

/**
 * The folder holding photos until they are uploaded. It is private to the app, and the camera
 * writes into it through a `FileProvider`.
 *
 * @param directory created on first use.
 */
class PhotoFileStore(private val directory: File) {

  /** An empty file for a new photo. Its name is the photo's id, so the file and the id match. */
  fun newFile(): File {
    directory.mkdirs()
    return File(directory, "${UUID.randomUUID()}$EXTENSION")
  }

  /**
   * Whether [file] is directly in this folder, once links and ".." are resolved. A path that comes
   * from outside the app's own code is checked with this before anything reads or writes it.
   */
  fun isPhotoFile(file: File): Boolean =
      try {
        file.canonicalFile.parentFile == directory.canonicalFile
      } catch (_: IOException) {
        false
      }

  /** The photo id that [file] was named after by [newFile]. */
  fun idOf(file: File): String = file.name.removeSuffix(EXTENSION)

  /** The file that holds the bytes of [photo] while it waits to be uploaded. */
  fun fileOf(photo: PendingPhoto): File = File(directory, photo.fileName)

  /**
   * Deletes [file] if it is there. A file that is already gone is not an error, and neither is one
   * that cannot be deleted: it is only a photo that stays on the device a little longer.
   */
  fun delete(file: File) {
    try {
      Files.deleteIfExists(file.toPath())
    } catch (_: IOException) {
      // Nothing else can be done with it here.
    }
  }

  companion object {
    const val EXTENSION = ".jpg"
  }
}
