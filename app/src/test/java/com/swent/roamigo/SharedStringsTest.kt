// AI assistance was used for implementation support.
package com.swent.roamigo

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedStringsTest {

  // Compose resources accept a name declared twice at build time, then crash the screen showing it.
  @Test
  fun sharedTextNamesAreDeclaredOnce() {
    val files =
        File("../shared/src/commonMain/composeResources/values")
            .listFiles { file -> file.extension == "xml" }
            .orEmpty()
    val declaration = Regex("""<(string|plurals|string-array)\s[^>]*?name="([^"]+)"""")

    val names = files.flatMap { file ->
      declaration.findAll(file.readText()).map { it.groupValues[1] + " " + it.groupValues[2] }
    }

    assertEquals(true, names.isNotEmpty())
    assertEquals(
        emptyList<String>(),
        names.groupBy { it }.filterValues { it.size > 1 }.keys.toList(),
    )
  }
}
