// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

/** A file on this device holding a photo. On Android it is `java.io.File`. */
expect class PhotoFile

/** Where the file is. */
expect val PhotoFile.filePath: String

/** Whether the file exists. */
expect fun PhotoFile.isOnDisk(): Boolean

/** The file at [path]. */
expect fun photoFileOf(path: String): PhotoFile
