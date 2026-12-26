// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.model.photo

import android.content.Context
import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContentPhotoImporterTest {
  @get:Rule val folder = TemporaryFolder()

  private val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
  private val uri = Uri.parse("content://media/picker/0/photo/1")
  private val target by lazy { folder.newFile("target.jpg") }

  private fun importer(
      maxBytes: Long = ContentPhotoImporter.MAX_BYTES,
      maxPixels: Long = ContentPhotoImporter.MAX_PIXELS,
  ) =
      ContentPhotoImporter(
          resolver,
          Dispatchers.Unconfined,
          zone = { TimeZone.of("Europe/Lisbon") },
          clock = { millisAt("2027-06-01T00:00:00Z") },
          maxBytes = maxBytes,
          maxPixels = maxPixels,
      )

  private fun millisAt(instant: String) = Instant.parse(instant).toEpochMilliseconds()

  private fun jpeg(attributes: Map<String, String> = emptyMap()): ByteArray {
    val file = File(folder.root, "source.jpg")
    val bitmap = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888)
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    if (attributes.isNotEmpty()) {
      ExifInterface(file.path).apply {
        attributes.forEach { (tag, value) -> setAttribute(tag, value) }
        saveAttributes()
      }
    }
    return file.readBytes()
  }

  private fun import(bytes: ByteArray, importer: ContentPhotoImporter = importer()): Long? {
    shadowOf(resolver).registerInputStream(uri, ByteArrayInputStream(bytes))
    return runBlocking { importer.import(uri.toString(), target) }
  }

  private fun takenAt(date: String, vararg more: Pair<String, String>) =
      import(jpeg(mapOf(ExifInterface.TAG_DATETIME_ORIGINAL to date) + more))

  @Test
  fun copiesThePhotoAsItIs() {
    val bytes = jpeg()

    assertNull(import(bytes))

    assertArrayEquals(bytes, target.readBytes())
  }

  @Test
  fun readsWhenThePhotoWasTakenInTheDevicesZone() {
    assertEquals(millisAt("2027-05-12T08:41:00Z"), takenAt("2027:05:12 09:41:00"))
  }

  @Test
  fun usesTheZoneTheCameraWrote() {
    assertEquals(
        millisAt("2027-05-12T00:41:00Z"),
        takenAt("2027:05:12 09:41:00", "OffsetTimeOriginal" to "+09:00"),
    )
  }

  @Test
  fun ignoresADateThatCannotBeRight() {
    assertNull("never set", takenAt("0000:00:00 00:00:00"))
    assertNull("before digital cameras", takenAt("1980:01:01 00:00:00"))
    assertNull("in the future", takenAt("2030:01:01 00:00:00"))
    assertNull("not a date", takenAt("yesterday"))
  }

  @Test
  fun refusesAFileThatIsNotAnImage() {
    assertThrows(IOException::class.java) { import("%PDF-1.7".toByteArray()) }
    assertThrows(IOException::class.java) { import(ByteArray(0)) }
  }

  @Test
  fun refusesAFileThatIsTooLargeWithoutCopyingAllOfIt() {
    assertThrows(PhotoTooLargeException::class.java) {
      import(ByteArray(100_000), importer(maxBytes = 20_000))
    }

    assertTrue("${target.length()}", target.length() <= 20_000)
  }

  @Test
  fun refusesAnImageWithTooManyPixels() {
    assertThrows(PhotoTooLargeException::class.java) {
      import(jpeg(), importer(maxPixels = 600L * 400 - 1))
    }
  }

  @Test
  fun acceptsAnImageAtTheLimits() {
    val bytes = jpeg()

    import(bytes, importer(maxBytes = bytes.size.toLong(), maxPixels = 600L * 400))

    assertEquals(bytes.size.toLong(), target.length())
  }

  @Test
  fun refusesAPhotoTheAppMayNoLongerRead() {
    shadowOf(resolver).registerInputStreamSupplier(uri) { throw SecurityException("revoked") }

    assertThrows(IOException::class.java) {
      runBlocking { importer().import(uri.toString(), target) }
    }
  }

  @Test
  fun refusesAPhotoItsProviderCannotOpen() {
    shadowOf(resolver).registerInputStreamSupplier(uri) { null }

    assertThrows(IOException::class.java) {
      runBlocking { importer().import(uri.toString(), target) }
    }
  }
}
