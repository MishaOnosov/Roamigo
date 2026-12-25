// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CitiesTest {
  @Test
  fun aBlankSearchKeepsEveryCity() {
    assertEquals(SampleCities, SampleCities.matching("   "))
  }

  @Test
  fun citiesAreFoundByNameOrCountryWhateverTheCase() {
    assertEquals(listOf("Rome"), SampleCities.matching("rOm").map { it.name })
    assertEquals(listOf("Porto"), SampleCities.matching(" portugal ").map { it.name })
  }

  @Test
  fun anUnknownSearchFindsNothing() {
    assertTrue(SampleCities.matching("Atlantis").isEmpty())
  }
}
