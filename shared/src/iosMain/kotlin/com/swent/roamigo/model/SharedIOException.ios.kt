// AI assistance was used for implementation support.
package com.swent.roamigo.model

actual open class SharedIOException actual constructor(message: String?, cause: Throwable?) :
    Exception(message, cause)
