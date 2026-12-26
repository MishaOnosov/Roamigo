// AI assistance was used for implementation support.
package com.swent.roamigo.model.place

import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCanonicalMapping

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun decomposed(text: String): String =
    (text as NSString).decomposedStringWithCanonicalMapping
