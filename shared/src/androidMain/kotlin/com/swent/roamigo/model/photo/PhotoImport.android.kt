// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import java.io.IOException

actual class PhotoTooLargeException actual constructor(message: String) : IOException(message)
