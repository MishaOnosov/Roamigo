// AI assistance was used for implementation support.
package com.swent.roamigo.device

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

/** The contents of the file at [path], or null if it cannot be read. */
@OptIn(ExperimentalForeignApi::class)
internal fun readBytes(path: String): ByteArray? {
  val data = NSData.dataWithContentsOfFile(path) ?: return null
  val bytes = ByteArray(data.length.toInt())
  if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
  return bytes
}

/** Writes [text] to the file at [path], and tells whether it worked. */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
internal fun writeText(path: String, text: String): Boolean =
    NSString.create(string = text).writeToFile(path, true, NSUTF8StringEncoding, null)
