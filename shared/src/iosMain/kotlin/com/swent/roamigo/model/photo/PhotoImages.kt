// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFRelease
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

/** The same limit as the Android app, which keeps a photo inside one database document. */
private const val MAX_PHOTO_BYTES = 700_000

private const val MAX_SIDE = 1600.0
private const val MIN_SIDE = 400.0

/** Writes [image] to [path] as a JPEG within the size limit, turned the right way up. */
@OptIn(ExperimentalForeignApi::class)
internal fun writeCompressedPhoto(image: UIImage, path: String) {
  var side = MAX_SIDE
  while (side >= MIN_SIDE) {
    val (width, height) = image.size.useContents { width to height }
    val scale = minOf(1.0, side / maxOf(width, height, 1.0))
    val format = UIGraphicsImageRendererFormat().apply { this.scale = 1.0 }
    val scaled =
        UIGraphicsImageRenderer(size = CGSizeMake(width * scale, height * scale), format = format)
            .imageWithActions {
              image.drawInRect(CGRectMake(0.0, 0.0, width * scale, height * scale))
            }
    for (quality in listOf(0.85, 0.7, 0.55, 0.4)) {
      val data = UIImageJPEGRepresentation(scaled, quality) ?: continue
      if (data.length.toInt() <= MAX_PHOTO_BYTES) {
        check(data.writeToFile(path, atomically = true)) { "The photo could not be written" }
        return
      }
    }
    side /= 2
  }
  throw PhotoTooLargeException("The photo stays too large when compressed")
}

/** Copies a picked photo, given as a temporary file, into the app's own photo. */
@OptIn(ExperimentalForeignApi::class)
object FilePhotoImporter : PhotoImporter {
  override suspend fun import(source: String, target: PhotoFile): Long? =
      withContext(Dispatchers.IO) {
        try {
          val data = checkNotNull(NSData.dataWithContentsOfFile(source)) { "No photo to read" }
          val image = checkNotNull(UIImage(data = data)) { "Not a picture" }
          writeCompressedPhoto(image, target.path)
          takenAtMillis(data)
        } finally {
          NSFileManager.defaultManager.removeItemAtPath(source, null)
        }
      }
}

/** When the camera says the picture was taken, or null when the file does not say. */
@OptIn(ExperimentalForeignApi::class)
private fun takenAtMillis(data: NSData): Long? {
  @Suppress("UNCHECKED_CAST") val cfData = CFBridgingRetain(data) as CFDataRef?
  val source = CGImageSourceCreateWithData(cfData, null)
  CFRelease(cfData)
  if (source == null) return null
  val properties =
      CFBridgingRelease(CGImageSourceCopyPropertiesAtIndex(source, 0u, null)) as? Map<*, *>
  CFRelease(source)
  val exif = properties?.get("{Exif}") as? Map<*, *> ?: return null
  return exifTakenAtMillis(
      exif["DateTimeOriginal"] as? String,
      exif["OffsetTimeOriginal"] as? String,
      (NSDate().timeIntervalSince1970 * 1000).toLong(),
  )
}

/** The first digital cameras with EXIF came later than this (1990-01-01). */
private const val EARLIEST_TAKEN_MILLIS = 631_152_000_000L

/**
 * The instant an EXIF date names, read as on Android: in the offset the camera wrote, else in this
 * phone's zone, and null for a date no camera with a set clock would write.
 */
internal fun exifTakenAtMillis(taken: String?, offset: String?, nowMillis: Long): Long? {
  val date = taken?.trim() ?: return null
  val zone = offset?.trim()?.takeIf { it.isNotEmpty() }
  val formatter =
      NSDateFormatter().apply {
        locale = NSLocale(localeIdentifier = "en_US_POSIX")
        dateFormat = if (zone == null) "yyyy:MM:dd HH:mm:ss" else "yyyy:MM:dd HH:mm:ssxxx"
      }
  val parsed = formatter.dateFromString(date + zone.orEmpty()) ?: return null
  return (parsed.timeIntervalSince1970 * 1000).toLong().takeIf {
    it in EARLIEST_TAKEN_MILLIS..nowMillis
  }
}
