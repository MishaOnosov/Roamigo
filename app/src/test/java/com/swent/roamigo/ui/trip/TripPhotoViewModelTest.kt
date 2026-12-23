// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripPhotoViewModelTest {
  private val photo = DestinationPhoto("https://example.test/a.jpg", null, "source", "CC0", null)
  private val lisbon = TripLocation(38.72, -9.14, "Lisbon", "PT", destinationId = "lisbon")
  private var lookups = 0
  private var fails = false

  private val repository =
      object : DestinationRepository {
        override suspend fun searchDestinations(query: String) = emptyList<Destination>()

        override suspend fun findPhoto(destination: Destination): DestinationPhoto? = null

        override suspend fun findCachedPhoto(destinationId: String): DestinationPhoto? {
          lookups++
          if (fails) throw IOException("offline")
          return photo.takeIf { destinationId == "lisbon" }
        }
      }

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun findsThePhotoOnceAndDropsItForAnotherDestination() {
    val model = TripPhotoViewModel(repository)

    model.load(lisbon)
    model.load(lisbon)
    assertEquals(photo, model.photo.value)
    assertEquals(1, lookups)

    model.load(lisbon.copy(name = "Porto", destinationId = "porto"))
    assertNull(model.photo.value)
  }

  @Test
  fun aFailedLookupLeavesNoPhotoAndCanBeRetried() {
    val model = TripPhotoViewModel(repository)
    fails = true
    model.load(lisbon)
    assertNull(model.photo.value)

    fails = false
    model.load(lisbon)
    assertEquals(photo, model.photo.value)
  }
}
