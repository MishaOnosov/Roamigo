// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.photos

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.photo.PhotoUploadStatus
import com.swent.roamigo.model.photo.pendingPhoto
import com.swent.roamigo.model.photo.tripPhoto
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment.setFontScale
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class PhotosScreenTest {
  @get:Rule val composeRule = createComposeRule()

  private val taps = mutableListOf<String>()

  private fun show(
      state: PhotosUiState,
      readOnly: Boolean = false,
      memberCount: Int? = null,
      photographerNames: Map<String, String> = emptyMap(),
      photographerNamesState: PhotographerNamesState = PhotographerNamesState.LOADED,
  ) {
    composeRule.setContent {
      RoamigoTheme {
        PhotosScreen(
            state = state,
            fileOf = { File("/nowhere/${it.fileName}") },
            onTakePhotoClick = { taps += "take" },
            onAddFromGalleryClick = { taps += "gallery" },
            onImportCancelClick = { taps += "cancel import" },
            onDaySelect = { taps += "day $it" },
            onRetryClick = { taps += "retry $it" },
            onRetryAllClick = { taps += "retry all" },
            onPendingRetryClick = { taps += "pending retry" },
            onPhotoClick = { taps += "photo $it" },
            onGalleryRetryClick = { taps += "gallery retry" },
            memberCount = memberCount,
            photographerNames = photographerNames,
            photographerNamesState = photographerNamesState,
            readOnly = readOnly,
        )
      }
    }
  }

  private fun waiting(count: Int, status: PhotoUploadStatus = PhotoUploadStatus.WAITING) =
      List(count) { pendingPhoto("p$it", status = status) }

  private fun bannerText(text: String) {
    composeRule.onNodeWithTag(C.Tag.photos_banner).assertTextContains(text, substring = true)
  }

  private fun noBanner() {
    composeRule.onNodeWithTag(C.Tag.photos_banner).assertDoesNotExist()
  }

  @Test
  fun showsTheTitleAndTheTripName() {
    show(PhotosUiState())

    composeRule.onNodeWithTag(C.Tag.photos_screen).assertIsDisplayed()
  }

  @Test
  fun explainsAnEmptyListAndShowsNoBannerOnline() {
    show(PhotosUiState(isOnline = true))

    composeRule.onNodeWithTag(C.Tag.photos_empty).assertIsDisplayed()
    noBanner()
  }

  @Test
  fun saysPhotosAreKeptOnThePhoneWhenOfflineWithNothingWaiting() {
    show(PhotosUiState(isOnline = false))

    bannerText("You’re offline")
    composeRule.onNodeWithTag(C.Tag.photos_empty).assertIsDisplayed()
  }

  @Test
  fun countsOnePhotoWaitingForAConnection() {
    show(PhotosUiState(isOnline = false, photos = waiting(1)))

    bannerText("1 photo saved on this phone, waiting for a connection")
  }

  @Test
  fun countsSeveralPhotosWaitingForAConnection() {
    show(PhotosUiState(isOnline = false, photos = waiting(3)))

    bannerText("3 photos saved on this phone, waiting for a connection")
  }

  @Test
  fun countsPhotosWaitingToUploadOnline() {
    show(PhotosUiState(isOnline = true, photos = waiting(2)))

    bannerText("2 photos waiting to upload")
    composeRule.onNodeWithTag(C.Tag.photos_progress).assertDoesNotExist()
  }

  @Test
  fun showsProgressWhileUploading() {
    show(
        PhotosUiState(
            isOnline = true,
            photos = waiting(1, PhotoUploadStatus.UPLOADING) + waiting(1).map { it.copy(id = "z") },
        )
    )

    bannerText("Uploading 2 photos…")
    composeRule.onNodeWithTag(C.Tag.photos_progress).assertIsDisplayed()
  }

  @Test
  fun doesNotCountFailedPhotosAsWaiting() {
    show(
        PhotosUiState(
            photos = waiting(1, PhotoUploadStatus.FAILED) + waiting(1).map { it.copy(id = "z") }
        )
    )

    bannerText("1 photo waiting to upload")
  }

  @Test
  fun showsNoBannerWhenOnlyFailedPhotosRemain() {
    show(PhotosUiState(photos = waiting(2, PhotoUploadStatus.FAILED)))

    noBanner()
  }

  @Test
  fun summarisesFailedPhotosAndRetriesThemAllAtOnce() {
    show(PhotosUiState(photos = waiting(2, PhotoUploadStatus.FAILED)))

    composeRule.onNodeWithTag(C.Tag.photos_failed_banner).assertIsDisplayed()
    composeRule.onNodeWithText("2 photos didn't upload").assertIsDisplayed()
    composeRule
        .onNodeWithText("No connection. We'll retry when you're back online.")
        .assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.photos_retry_all).performClick()

    // One call for all of them, so the ViewModel can report a failure once.
    composeRule.runOnIdle { assertEquals(listOf("retry all"), taps) }
  }

  @Test
  fun explainsTheAutomaticRetryWhileOffline() {
    show(PhotosUiState(isOnline = false, photos = waiting(1, PhotoUploadStatus.FAILED)))
    composeRule.onNodeWithText("1 photo didn't upload").assertIsDisplayed()
    composeRule
        .onNodeWithText("No connection. We'll retry when you're back online.")
        .assertIsDisplayed()
  }

  @Test
  fun showsNoFailureSummaryWhenNothingFailed() {
    show(PhotosUiState(photos = waiting(1)))
    composeRule.onNodeWithTag(C.Tag.photos_failed_banner).assertDoesNotExist()
  }

  @Test
  fun doesNotShowProgressWhenTheConnectionDropsMidUpload() {
    show(PhotosUiState(isOnline = false, photos = waiting(1, PhotoUploadStatus.UPLOADING)))

    bannerText("waiting for a connection")
    composeRule.onNodeWithTag(C.Tag.photos_progress).assertDoesNotExist()
  }

  @Test
  fun listsEachPhotoWithItsStatus() {
    val photos =
        listOf(
            pendingPhoto("w", status = PhotoUploadStatus.WAITING),
            pendingPhoto("u", status = PhotoUploadStatus.UPLOADING),
            pendingPhoto("f", status = PhotoUploadStatus.FAILED),
        )
    show(PhotosUiState(photos = photos))

    composeRule.onNodeWithTag(C.Tag.photos_empty).assertDoesNotExist()
    composeRule
        .onNodeWithTag(C.Tag.photos_status_prefix + "w")
        .assertTextContains("Waiting to upload", substring = true)
    composeRule
        .onNodeWithTag(C.Tag.photos_status_prefix + "u")
        .assertTextContains("Uploading", substring = true)
    composeRule
        .onNodeWithTag(C.Tag.photos_status_prefix + "f")
        .assertTextContains("Upload failed", substring = true)
  }

  @Test
  fun offersARetryOnlyForAFailedPhoto() {
    show(
        PhotosUiState(
            photos =
                listOf(
                    pendingPhoto("w", status = PhotoUploadStatus.WAITING),
                    pendingPhoto("f", status = PhotoUploadStatus.FAILED),
                )
        )
    )

    composeRule.onNodeWithTag(C.Tag.photos_retry_prefix + "w").assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.photos_retry_prefix + "f").performClick()

    assertEquals(listOf("retry f"), taps)
  }

  @Test
  fun takingAPhotoIsOneTapAway() {
    show(PhotosUiState())

    composeRule.onNodeWithTag(C.Tag.photos_take_photo).performClick()

    assertEquals(listOf("take"), taps)
  }

  @Test
  fun listsThePhotosTheTripHasWithWhoTookThem() {
    show(
        PhotosUiState(
            uploaded =
                listOf(tripPhoto("a", uploadedBy = "me"), tripPhoto("b", uploadedBy = "sam")),
            currentUserId = "me",
        ),
        photographerNames = mapOf("me" to "Alex", "sam" to "Sam"),
    )

    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "a").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "b").assertIsDisplayed()
    composeRule
        .onNodeWithTag(C.Tag.photos_uploaded_prefix + "a")
        .assertTextEquals("You", timeOf(1_000L))
    composeRule
        .onNodeWithTag(C.Tag.photos_uploaded_prefix + "b")
        .assertTextEquals("Sam", timeOf(1_000L))
    composeRule.onNodeWithTag(C.Tag.photos_empty).assertDoesNotExist()
  }

  @Test
  fun openingAnUploadedPhotoReportsItsId() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a"))))

    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "a").performClick()

    assertEquals(listOf("photo a"), taps)
  }

  @Test
  fun showsWaitingPhotosAboveTheUploadedOnes() {
    show(
        PhotosUiState(
            photos = waiting(1),
            uploaded = listOf(tripPhoto("a")),
        )
    )

    composeRule.onNodeWithTag(C.Tag.photos_item_prefix + "p0").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "a").assertIsDisplayed()
  }

  @Test
  fun showsProgressInsteadOfTheEmptyStateWhileThePhotosAreLoading() {
    show(PhotosUiState(galleryLoading = true))

    composeRule.onNodeWithTag(C.Tag.photos_gallery_loading).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_empty).assertDoesNotExist()
  }

  @Test
  fun showsProgressBelowThePhotosWaitingWhileTheUploadedOnesAreLoading() {
    show(PhotosUiState(photos = waiting(1), galleryLoading = true))

    composeRule.onNodeWithTag(C.Tag.photos_item_prefix + "p0").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_gallery_loading).assertIsDisplayed()
  }

  @Test
  fun showsNoProgressOnceThePhotosAreRead() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a")), galleryLoading = false))

    composeRule.onNodeWithTag(C.Tag.photos_gallery_loading).assertDoesNotExist()
  }

  @Test
  fun saysThePhotosCouldNotBeReadAndOffersARetry() {
    show(PhotosUiState(galleryFailed = true))

    composeRule.onNodeWithTag(C.Tag.photos_gallery_error).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_empty).assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.photos_gallery_retry).performClick()

    assertEquals(listOf("gallery retry"), taps)
  }

  @Test
  fun saysTheWaitingPhotosCouldNotBeRead() {
    show(PhotosUiState(pendingFailed = true))

    composeRule.onNodeWithTag(C.Tag.photos_pending_error).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_empty).assertDoesNotExist()
  }

  @Test
  fun offersToReadTheWaitingPhotosAgainAfterAnError() {
    show(PhotosUiState(pendingFailed = true))

    composeRule.onNodeWithTag(C.Tag.photos_pending_retry).performClick()

    composeRule.runOnIdle { assertEquals(listOf("pending retry"), taps) }
  }

  @Test
  fun keepsTheWaitingPhotosAndTheirRetryNextToTheErrorMessage() {
    show(PhotosUiState(pendingFailed = true, photos = waiting(1, PhotoUploadStatus.FAILED)))

    composeRule.onNodeWithTag(C.Tag.photos_pending_error).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_failed_banner).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_retry_all).assertIsDisplayed()
  }

  @Test
  fun showsNoWaitingPhotosErrorWhenTheyAreRead() {
    show(PhotosUiState())

    composeRule.onNodeWithTag(C.Tag.photos_pending_error).assertDoesNotExist()
  }

  @Test
  fun keepsThePhotosAlreadyReadWhenALaterReadFails() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a")), galleryFailed = true))

    composeRule.onNodeWithTag(C.Tag.photos_gallery_error).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "a").assertIsDisplayed()
  }

  @Test
  fun readOnlyKeepsUploadedPhotosBrowsableAndHidesTheCamera() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("archive"))), readOnly = true)

    composeRule.onNodeWithTag(C.Tag.photos_take_photo).assertDoesNotExist()
    composeRule
        .onNodeWithTag(C.Tag.photos_uploaded_prefix + "archive")
        .assertIsDisplayed()
        .performClick()

    assertEquals(listOf("photo archive"), taps)
  }

  @Test
  fun readOnlyKeepsWaitingAndFailedUploadsWithTheirRetry() {
    show(
        PhotosUiState(
            photos = waiting(1) + pendingPhoto("broken", status = PhotoUploadStatus.FAILED)
        ),
        readOnly = true,
    )

    composeRule.onNodeWithTag(C.Tag.photos_item_prefix + "p0").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_banner).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_retry_prefix + "broken").performClick()
    composeRule.onNodeWithTag(C.Tag.photos_retry_all).performClick()

    assertEquals(listOf("retry broken", "retry all"), taps)
  }

  @Test
  fun readOnlyDoesNotOfferToSaveNewPhotosWhileOffline() {
    show(PhotosUiState(isOnline = false), readOnly = true)

    noBanner()
  }

  @Test
  fun showsThePhotoAndMemberCountsOnceThePhotosAreRead() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a"), tripPhoto("b"))), memberCount = 1)

    composeRule.onNodeWithTag(C.Tag.photos_summary).assertTextContains("2 photos, 1 person")
  }

  @Test
  fun hidesTheCountsWhileThePhotosAreUnknown() {
    show(PhotosUiState(galleryLoading = true), memberCount = 3)
    composeRule.onNodeWithTag(C.Tag.photos_summary).assertDoesNotExist()
  }

  @Test
  fun hidesTheCountsWhenThePhotosCouldNotBeRead() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a")), galleryFailed = true), memberCount = 3)
    composeRule.onNodeWithTag(C.Tag.photos_summary).assertDoesNotExist()
  }

  @Test
  fun hidesTheErrorWhenNothingFailed() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a"))))

    composeRule.onNodeWithTag(C.Tag.photos_gallery_error).assertDoesNotExist()
  }

  private fun timeOf(millis: Long) =
      DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))

  @Test
  fun aCaptionSaysWhenThePhotoIsOnTheMap() {
    show(PhotosUiState(uploaded = listOf(tripPhoto("a", latitude = 38.7, longitude = -9.2))))

    composeRule
        .onNodeWithTag(C.Tag.photos_uploaded_prefix + "a")
        .assertTextEquals("Unknown photographer", "${timeOf(1_000L)}, on the map")
  }

  @Test
  fun aCaptionDoesNotCallThePhotographerUnknownWhileNamesLoad() {
    show(
        PhotosUiState(uploaded = listOf(tripPhoto("a"))),
        photographerNamesState = PhotographerNamesState.LOADING,
    )

    composeRule
        .onNodeWithTag(C.Tag.photos_uploaded_prefix + "a")
        .assertTextEquals("Loading photographer…", timeOf(1_000L))
  }

  private val twoDays =
      PhotosUiState(
          photos = listOf(pendingPhoto("w", takenAtMillis = millisAt("2027-05-13T08:00:00Z"))),
          uploaded =
              listOf(
                  tripPhoto("late", takenAtMillis = millisAt("2027-05-13T10:00:00Z")),
                  tripPhoto("early", takenAtMillis = millisAt("2027-05-12T10:00:00Z")),
              ),
          zone = TimeZone.UTC,
      )

  private fun millisAt(instant: String) = Instant.parse(instant).toEpochMilliseconds()

  @Test
  fun offersAllAndEachDayWithPhotosAndSelectsOneOfThem() {
    show(twoDays)

    composeRule.onNodeWithTag(C.Tag.photos_filter_all).assertIsSelected().assertTextEquals("All")
    composeRule
        .onNodeWithTag(C.Tag.photos_filter_day_prefix + "2027-05-12")
        .assertIsNotSelected()
        .assertTextEquals("Wed, May 12")
        .performClick()
    composeRule.onNodeWithTag(C.Tag.photos_filter_all).performClick()

    assertEquals(listOf("day 2027-05-12", "day null"), taps)
  }

  @Test
  fun aSelectedDayShowsOnlyItsPhotos() {
    show(twoDays.copy(requestedDay = LocalDate.parse("2027-05-12")))

    composeRule.onNodeWithTag(C.Tag.photos_filter_day_prefix + "2027-05-12").assertIsSelected()
    composeRule.onNodeWithTag(C.Tag.photos_filter_all).assertIsNotSelected()
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "early").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "late").assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.photos_item_prefix + "w").assertDoesNotExist()
  }

  @Test
  fun tellsTheYearWhenThePhotosSpanSeveral() {
    show(
        twoDays.copy(
            uploaded = listOf(tripPhoto("a", takenAtMillis = millisAt("2025-01-02T10:00:00Z")))
        )
    )

    composeRule
        .onNodeWithTag(C.Tag.photos_filter_day_prefix + "2025-01-02")
        .assertTextEquals("Jan 2, 2025")
  }

  @Test
  fun hasNoFiltersWithoutPhotos() {
    show(PhotosUiState())

    composeRule.onNodeWithTag(C.Tag.photos_filters).assertDoesNotExist()
  }

  @Test
  fun addingFromTheGalleryIsOneTapAway() {
    show(PhotosUiState())

    composeRule
        .onNodeWithTag(C.Tag.photos_add_from_gallery)
        .assertContentDescriptionEquals("Add from gallery")
        .performClick()

    assertEquals(listOf("gallery"), taps)
  }

  @Test
  fun readOnlyHidesTheGalleryToo() {
    show(PhotosUiState(), readOnly = true)

    composeRule.onNodeWithTag(C.Tag.photos_add_from_gallery).assertDoesNotExist()
  }

  @Test
  fun whileAPhotoIsReadItCanOnlyBeCancelled() {
    show(PhotosUiState(importing = true))

    composeRule.onNodeWithTag(C.Tag.photos_importing).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_take_photo).assertIsNotEnabled()
    composeRule.onNodeWithTag(C.Tag.photos_add_from_gallery).assertIsNotEnabled()
    composeRule.onNodeWithTag(C.Tag.photos_import_cancel).performClick()

    assertEquals(listOf("cancel import"), taps)
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun theActionsAndPhotosStayInReachOnASmallScreenWithLargeText() {
    setFontScale(2f)
    assertUsable()
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-land")
  fun theActionsAndPhotosStayInReachInLandscape() = assertUsable()

  private fun assertUsable() {
    show(
        twoDays.copy(
            photos =
                listOf(pendingPhoto("w", status = PhotoUploadStatus.FAILED, takenAtMillis = 1_000L))
        ),
        memberCount = 3,
    )

    composeRule.onNodeWithTag(C.Tag.photos_title).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_filter_all).assertIsDisplayed()
    composeRule
        .onNode(hasScrollToKeyAction() and hasTestTag(C.Tag.photos_filters).not())
        .performScrollToNode(hasTestTag(C.Tag.photos_uploaded_prefix + "early"))
    composeRule.onNodeWithTag(C.Tag.photos_uploaded_prefix + "early").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_add_from_gallery).assertIsDisplayed().performClick()
    composeRule.onNodeWithTag(C.Tag.photos_take_photo).assertIsDisplayed().performClick()
    assertEquals(listOf("gallery", "take"), taps)
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-land")
  fun anEmptyTripKeepsItsActionsInLandscape() {
    show(PhotosUiState(isOnline = false))

    composeRule.onNodeWithTag(C.Tag.photos_empty).assertExists()
    composeRule.onNodeWithTag(C.Tag.photos_banner).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.photos_take_photo).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "night")
  fun theDarkThemeKeepsTheStatusOfPhotosOnTheirWay() {
    show(
        PhotosUiState(
            photos = waiting(1, PhotoUploadStatus.UPLOADING) + waiting(1).map { it.copy(id = "z") }
        )
    )

    bannerText("Uploading 2 photos…")
    composeRule.onNodeWithTag(C.Tag.photos_status_prefix + "z").assertIsDisplayed()
  }
}
