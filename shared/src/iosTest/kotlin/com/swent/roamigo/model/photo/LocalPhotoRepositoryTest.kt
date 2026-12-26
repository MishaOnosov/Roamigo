// AI assistance was used for implementation support.
package com.swent.roamigo.model.photo

import com.swent.roamigo.device.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSUUID

class LocalPhotoRepositoryTest {
  private val tripId = "test-" + NSUUID().UUIDString
  private val repository = LocalPhotoRepository { "user" }
  private val created = mutableListOf<PhotoFile>()

  private fun photo(): PhotoFile =
      repository.newPhotoFile().also {
        created += it
        writeText(it.path, "picture")
      }

  @AfterTest
  fun cleanUp() {
    created.forEach(repository::discard)
  }

  @Test
  fun savedPhotosAreListedNewestFirstWithTheirDetails() = runTest {
    repository.savePhoto(tripId, photo(), 1_000, null)
    repository.savePhoto(tripId, photo(), 2_000, PhotoCoordinates(46.5, 6.6))

    val photos = repository.tripPhotos(tripId).first()

    assertEquals(listOf(2_000L, 1_000L), photos.map { it.takenAtMillis })
    assertEquals(PhotoCoordinates(46.5, 6.6), photos.first().position)
    assertEquals(null, photos.last().position)
    assertEquals("user", photos.first().uploadedBy)
    assertEquals("picture", photos.first().image.decodeToString())
  }

  @Test
  fun savingTheSameFileAgainKeepsOnePhoto() = runTest {
    val file = photo()

    repository.savePhoto(tripId, file, 1_000, null)
    repository.savePhoto(tripId, file, 1_000, null)

    assertEquals(1, repository.tripPhotos(tripId).first().size)
  }

  @Test
  fun aDiscardedPhotoLeavesTheGallery() = runTest {
    val file = photo()
    repository.savePhoto(tripId, file, 1_000, null)

    repository.discard(file)

    assertTrue(repository.tripPhotos(tripId).first().isEmpty())
    assertFalse(file.isOnDisk())
  }

  @Test
  fun anEmptyFileOrASignedOutUserSavesNothing() = runTest {
    val empty = repository.newPhotoFile().also { created += it }
    assertFailsWith<IllegalStateException> { repository.savePhoto(tripId, empty, 1_000, null) }

    val signedOut = LocalPhotoRepository { null }
    assertFailsWith<IllegalStateException> { signedOut.savePhoto(tripId, photo(), 1_000, null) }
  }

  @Test
  fun anotherUserDoesNotSeeThePhotos() = runTest {
    repository.savePhoto("private-trip", photo(), 1L, null)

    val other = LocalPhotoRepository { "someone-else" }

    assertEquals(emptyList(), other.tripPhotos("private-trip").first())
  }

  @Test
  fun deletingTheAccountRemovesThePhotos() = runTest {
    repository.savePhoto("deleted-trip", photo(), 1L, null)

    repository.deleteAll()

    assertEquals(emptyList(), repository.tripPhotos("deleted-trip").first())
  }
}
