// AI assistance was used for implementation support.
package com.swent.roamigo.model

/** A failed read or write. On Android this is `java.io.IOException`, which callers there catch. */
expect open class SharedIOException(message: String?, cause: Throwable?) : Exception
