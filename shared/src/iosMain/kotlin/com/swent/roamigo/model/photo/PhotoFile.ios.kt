// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import platform.Foundation.NSFileManager

actual class PhotoFile(val path: String)

actual val PhotoFile.filePath: String
  get() = path

actual fun PhotoFile.isOnDisk(): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

actual fun photoFileOf(path: String): PhotoFile = PhotoFile(path)
