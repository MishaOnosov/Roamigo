// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import java.io.File

actual typealias PhotoFile = File

actual val PhotoFile.filePath: String
  get() = path

actual fun PhotoFile.isOnDisk(): Boolean = exists()

actual fun photoFileOf(path: String): PhotoFile = File(path)
