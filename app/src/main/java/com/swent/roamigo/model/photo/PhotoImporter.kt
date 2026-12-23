// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

import android.content.ContentResolver
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** The picked file is an image, but larger than the app accepts. */
class PhotoTooLargeException(message: String) : IOException(message)

/** Copies a photo the user picked on the phone into the app, so it can be shared like a new one. */
fun interface PhotoImporter {
  /**
   * Copies the image at [source] into [target]. Safe to call from the main thread.
   *
   * @param source the content URI the system photo picker returned.
   * @return when the photo was taken, in epoch milliseconds, or null if the file does not say so.
   * @throws PhotoTooLargeException if the image is too large to be shared.
   * @throws IOException if [source] cannot be read, or is not an image. [target] may then hold a
   *   part of it, and is the caller's to delete.
   */
  suspend fun import(source: String, target: File): Long?
}

/**
 * [PhotoImporter] that reads content URIs.
 *
 * The position in the file is never read: the photo picker normally removes it, and the app does
 * not ask for the permission that would keep it.
 *
 * @param maxBytes the largest file copied, so that a wrong pick cannot fill the storage.
 * @param maxPixels the largest image accepted, to bound the memory needed to decode it.
 */
class ContentPhotoImporter(
    private val contentResolver: ContentResolver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val clock: () -> Long = System::currentTimeMillis,
    private val maxBytes: Long = MAX_BYTES,
    private val maxPixels: Long = MAX_PIXELS,
) : PhotoImporter {

  // Interruptible, because a photo kept in the cloud may take long to arrive.
  override suspend fun import(source: String, target: File): Long? =
      runInterruptible(dispatcher) {
        open(Uri.parse(source)).use { copy(it, target) }
        checkImage(target)
        takenAtMillis(target)
      }

  private fun open(uri: Uri): InputStream =
      try {
        contentResolver.openInputStream(uri)
      } catch (e: SecurityException) {
        throw IOException("The app may no longer read the picked photo", e)
      } ?: throw IOException("The picked photo cannot be opened")

  private fun copy(input: InputStream, target: File) {
    target.outputStream().use { output ->
      val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
      var total = 0L
      while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        if (total > maxBytes) throw PhotoTooLargeException("The photo is over $maxBytes bytes")
        output.write(buffer, 0, read)
      }
    }
  }

  /** Decodes [file] at a small size, so that a damaged file fails here and not in the upload. */
  private fun checkImage(file: File) {
    try {
      ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val (width, height) = info.size.width to info.size.height
            if (width.toLong() * height > maxPixels) {
              throw PhotoTooLargeException("The photo is over $maxPixels pixels")
            }
            val sample = (max(width, height) / CHECK_EDGE).coerceAtLeast(1)
            decoder.setTargetSampleSize(sample)
          }
          .recycle()
    } catch (e: ImageDecoder.DecodeException) {
      throw IOException("The picked file is not a readable image", e)
    }
  }

  private fun takenAtMillis(file: File): Long? {
    val exif =
        try {
          ExifInterface(file.path)
        } catch (_: IOException) {
          // The image is fine, it only carries no metadata this device can read.
          return null
        }
    val taken = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return null
    val millis =
        try {
          val offset = exif.getAttribute(OFFSET_TIME_ORIGINAL)?.trim()?.takeIf { it.isNotEmpty() }
          // Without an offset the camera only wrote its own clock, most likely the phone's.
          val zone = offset?.let(ZoneOffset::of) ?: zone()
          LocalDateTime.parse(taken.trim(), EXIF_FORMAT).atZone(zone).toInstant().toEpochMilli()
        } catch (_: DateTimeException) {
          return null
        }
    // A camera whose clock was never set writes a date that says nothing.
    return millis.takeIf { it in EARLIEST_MILLIS..clock() }
  }

  companion object {
    /** More than the largest photos phones take today. */
    const val MAX_BYTES = 100L * 1024 * 1024

    /** Allows the 200 megapixel cameras of current phones. */
    const val MAX_PIXELS = 250_000_000L

    private const val CHECK_EDGE = 256

    // ExifInterface.TAG_OFFSET_TIME_ORIGINAL, which only exists as a constant since API 30.
    private const val OFFSET_TIME_ORIGINAL = "OffsetTimeOriginal"

    private val EXIF_FORMAT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    // The first digital cameras with EXIF came later than this.
    private val EARLIEST_MILLIS = Instant.parse("1990-01-01T00:00:00Z").toEpochMilli()
  }
}
