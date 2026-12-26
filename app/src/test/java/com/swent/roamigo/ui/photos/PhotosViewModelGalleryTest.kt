// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import android.os.Parcel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.photo.FakePhotoImporter
import com.swent.roamigo.model.photo.FakePhotoLocator
import com.swent.roamigo.model.photo.PhotoTooLargeException
import com.swent.roamigo.model.photo.tripPhoto
import java.io.IOException
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Photos picked from the gallery, and the day filter. The camera is in PhotosViewModelTest. */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class PhotosViewModelGalleryTest {
  @get:Rule val folder = TemporaryFolder()

  private val dispatcher = UnconfinedTestDispatcher()
  private val importer = FakePhotoImporter()
  private val locator = FakePhotoLocator()
  private val effects = mutableListOf<PhotosEffect>()
  private var handle = SavedStateHandle()
  private lateinit var repository: TestPhotoRepository
  private lateinit var viewModel: PhotosViewModel

  private val state
    get() = viewModel.uiState.value

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
    repository = TestPhotoRepository(folder.newFolder())
    viewModel = newModel()
  }

  @After fun tearDown() = Dispatchers.resetMain()

  private fun newModel(): PhotosViewModel =
      PhotosViewModel(
              repository,
              FakeConnectivityRepository(),
              "trip",
              locator,
              importer,
              savedStateHandle = handle,
              clock = { NOW },
              zone = { TimeZone.UTC },
          )
          .also { model ->
            model.effects.onEach { effects += it }.launchIn(CoroutineScope(dispatcher))
          }

  /** What Android does on process death: the saved state goes through a Parcel and comes back. */
  private fun restartProcess() {
    val parcel = Parcel.obtain()
    parcel.writeBundle(handle.savedStateProvider().saveState())
    parcel.setDataPosition(0)
    handle = SavedStateHandle.createHandle(parcel.readBundle(javaClass.classLoader), null)
    parcel.recycle()
    viewModel = newModel()
  }

  @Test
  fun aPickedPhotoIsPreviewedAndSavedWithItsDateAndNoLocation() {
    importer.takenAtMillis = 5_000L

    viewModel.onAddFromGalleryClick()
    viewModel.onPhotoPicked(SOURCE)

    assertEquals(listOf<PhotosEffect>(PhotosEffect.PickPhoto), effects)
    val file = importer.targets.single()
    assertEquals(file, state.preview)
    assertTrue(state.previewFromGallery)
    assertFalse(state.importing)

    viewModel.onSave()

    assertEquals(SavedPhoto(file, 5_000L, null), repository.savedPhotos.single())
    assertNull(state.preview)
    assertFalse(state.previewFromGallery)
  }

  // Another app can seed the saved state through an intent, so nothing in it is trusted.

  @Test
  fun aSavedImportNeverWritesOutsideThePhotoFolder() {
    val outside = folder.newFile("preferences.xml").apply { writeText("keep") }
    handle = SavedStateHandle(mapOf("import_source" to SOURCE, "import_file" to outside.path))

    viewModel = newModel()

    assertTrue(importer.targets.isEmpty())
    assertEquals("keep", outside.readText())
    assertFalse(state.importing)
    assertNull(handle.get<String>("import_file"))
  }

  @Test
  fun aSavedImportOnlyReadsContentAddresses() {
    val target = repository.newPhotoFile()
    handle =
        SavedStateHandle(
            mapOf("import_source" to "file:///data/secret", "import_file" to target.path)
        )

    viewModel = newModel()

    assertTrue(importer.targets.isEmpty())
    assertFalse(state.importing)
  }

  @Test
  fun aSavedPreviewOrCaptureOutsideThePhotoFolderIsForgotten() {
    val outside = folder.newFile("preferences.xml").apply { writeText("keep") }
    handle = SavedStateHandle(mapOf("preview_file" to outside.path, "capture_file" to outside.path))

    viewModel = newModel()
    viewModel.onRetake()

    assertNull(state.preview)
    assertEquals("keep", outside.readText())
  }

  @Test
  fun aPickedPhotoWithoutADateGetsTheCurrentOne() {
    viewModel.onPhotoPicked(SOURCE)
    viewModel.onSave()

    assertEquals(NOW, repository.savedPhotos.single().takenAtMillis)
  }

  @Test
  fun aPreviewWithoutADateSaysSoUntilItCloses() {
    viewModel.onPhotoPicked(SOURCE)
    assertTrue(state.previewDateUnknown)

    restartProcess()
    assertTrue(state.previewDateUnknown)

    viewModel.onPreviewClosed()
    assertFalse(state.previewDateUnknown)

    importer.takenAtMillis = 5_000L
    viewModel.onPhotoPicked(SOURCE)
    assertFalse(state.previewDateUnknown)
  }

  @Test
  fun thePhonesOwnPositionIsNeverReadForAPickedPhoto() {
    viewModel.onPhotoPicked(SOURCE)
    // Neither turning the location on, nor saving, gives it one.
    viewModel.onLocationPermissionChecked(true)
    viewModel.onSave()

    assertTrue(locator.timeouts.isEmpty())
    assertNull(repository.savedPhotos.single().coordinates)
  }

  @Test
  fun aCancelledPickDoesNothing() {
    viewModel.onPhotoPicked(null)

    assertTrue(importer.sources.isEmpty())
    assertTrue(repository.created.isEmpty())
    assertNull(state.preview)
  }

  @Test
  fun anUnreadablePhotoIsReportedAndItsFileDeleted() {
    importer.error = IOException("not an image")

    viewModel.onPhotoPicked(SOURCE)

    assertEquals(listOf<PhotosEffect>(PhotosEffect.ImportFailed(tooLarge = false)), effects)
    assertNull(state.preview)
    assertFalse(state.importing)
    assertFalse(importer.targets.single().exists())
  }

  @Test
  fun aTooLargePhotoIsReportedAsSuchAndAnotherCanBePicked() {
    importer.error = PhotoTooLargeException("big")
    viewModel.onPhotoPicked(SOURCE)
    assertEquals(listOf<PhotosEffect>(PhotosEffect.ImportFailed(tooLarge = true)), effects)

    importer.error = null
    viewModel.onPhotoPicked(SOURCE)

    assertEquals(importer.targets.last(), state.preview)
  }

  @Test
  fun onlyOnePhotoIsReadAtATime() {
    val gate = CompletableDeferred<Unit>().also { importer.gate = it }
    viewModel.onPhotoPicked(SOURCE)
    assertTrue(state.importing)

    viewModel.onAddFromGalleryClick()
    viewModel.onPhotoPicked("content://other")
    viewModel.onTakePhotoClick(permissionGranted = true)

    assertTrue(effects.isEmpty())
    gate.complete(Unit)
    assertEquals(listOf(SOURCE), importer.sources)
    assertEquals(importer.targets.single(), state.preview)
    // Neither may a second pick replace the photo in the preview.
    viewModel.onPhotoPicked("content://other")
    assertEquals(listOf(SOURCE), importer.sources)
  }

  @Test
  fun cancellingAReadDropsThePhotoAndItsFile() {
    val gate = CompletableDeferred<Unit>().also { importer.gate = it }
    viewModel.onPhotoPicked(SOURCE)

    viewModel.onImportCancelled()
    gate.complete(Unit)

    assertFalse(state.importing)
    assertNull(state.preview)
    assertTrue(effects.isEmpty())
    assertFalse(importer.targets.single().exists())
  }

  @Test
  fun leavingTheScreenWhileReadingDeletesTheFile() {
    importer.gate = CompletableDeferred()
    viewModel.onPhotoPicked(SOURCE)

    ViewModelStore().apply { put("photos", viewModel) }.clear()

    assertFalse(importer.targets.single().exists())
  }

  @Test
  fun choosingAnotherPhotoDropsThisOneAndOpensThePicker() {
    viewModel.onPhotoPicked(SOURCE)
    val file = importer.targets.single()

    viewModel.onRetake()

    assertEquals(listOf<PhotosEffect>(PhotosEffect.PickPhoto), effects)
    assertNull(state.preview)
    assertFalse(file.exists())
  }

  @Test
  fun aPreviewedGalleryPhotoSurvivesProcessDeath() {
    importer.takenAtMillis = 5_000L
    viewModel.onPhotoPicked(SOURCE)

    restartProcess()

    assertTrue(state.previewFromGallery)
    viewModel.onSave()
    assertEquals(
        SavedPhoto(importer.targets.single(), 5_000L, null),
        repository.savedPhotos.single(),
    )
    assertTrue(locator.timeouts.isEmpty())
  }

  @Test
  fun aReadStoppedByProcessDeathStartsAgainIntoTheSameFile() {
    importer.gate = CompletableDeferred()
    viewModel.onPhotoPicked(SOURCE)
    importer.gate = null

    restartProcess()

    assertEquals(listOf(SOURCE, SOURCE), importer.sources)
    assertEquals(1, importer.targets.distinct().size)
    assertEquals(importer.targets.last(), state.preview)
  }

  private val firstDay = LocalDate.parse("1970-01-01")
  private val secondDay = LocalDate.parse("1970-01-02")
  private val dayMillis = 24 * 60 * 60 * 1000L
  private val onTwoDays =
      listOf(tripPhoto("b", takenAtMillis = dayMillis), tripPhoto("a", takenAtMillis = 1_000L))

  @Test
  fun filtersByDayAndBackToAll() {
    repository.uploaded.value = onTwoDays
    assertEquals(listOf(firstDay, secondDay), state.days)

    viewModel.onDaySelected(secondDay)
    assertEquals(secondDay, state.selectedDay)
    assertEquals(listOf("b"), state.visibleUploaded.map { it.id })
    // The trip's total does not follow the filter.
    assertEquals(2, state.photoCount)

    viewModel.onDaySelected(null)
    assertEquals(listOf("b", "a"), state.visibleUploaded.map { it.id })
  }

  @Test
  fun theDayIsKeptAcrossProcessDeath() {
    repository.uploaded.value = onTwoDays
    viewModel.onDaySelected(secondDay)

    restartProcess()

    assertEquals(secondDay, state.selectedDay)
  }

  @Test
  fun showsAllOnceTheSelectedDayHasNoPhotoLeft() {
    repository.uploaded.value = onTwoDays
    viewModel.onDaySelected(secondDay)

    repository.uploaded.value = onTwoDays.drop(1)

    assertNull(state.selectedDay)
    assertEquals(listOf("a"), state.visibleUploaded.map { it.id })
  }

  private companion object {
    const val SOURCE = "content://media/picker/0/photo/1"
    const val NOW = 9_000L
  }
}
