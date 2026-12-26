// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import android.content.Context
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class TripCardsTest {
  @get:Rule val composeRule = createComposeRule()

  private fun marker(id: String, tripId: String, title: String, place: String) =
      TripMarkerUiState(
          id = id,
          tripId = tripId,
          title = title,
          locationName = place,
          latitude = 0.0,
          longitude = 0.0,
      )

  private val today = LocalDate(2026, 10, 9)

  private fun show(
      vararg markers: TripMarkerUiState,
      photos: Map<String, DestinationPhoto> = emptyMap(),
      onTripClick: (String) -> Unit = {},
  ) {
    composeRule.setContent {
      RoamigoTheme { TripCards(markers.toList(), photos, today, onTripClick) }
    }
  }

  private fun dated(start: LocalDate, end: LocalDate) =
      marker("a1", "trip-a", "Portugal", "Lisbon").copy(startDate = start, endDate = end)

  @Test
  fun eachTripGetsOneCardNamingItsCity() {
    show(marker("a1", "trip-a", "Portugal", "Lisbon"), marker("b1", "trip-b", "Japan", "Kyoto"))

    composeRule.onNodeWithTag(C.Tag.trip_overview_row_prefix + "trip-a").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_overview_row_prefix + "trip-b").assertIsDisplayed()
    composeRule.onNodeWithText("Lisbon").assertIsDisplayed()
    composeRule.onNodeWithText("Kyoto").assertIsDisplayed()
  }

  @Test
  fun clickingACardChoosesThatTrip() {
    val chosen = mutableListOf<String>()
    show(
        marker("a1", "trip-a", "Portugal", "Lisbon"),
        marker("b1", "trip-b", "Japan", "Kyoto"),
        onTripClick = { chosen += it },
    )

    composeRule.onNodeWithTag(C.Tag.trip_overview_row_prefix + "trip-b").performClick()

    assertEquals(listOf("trip-b"), chosen)
  }

  @Test
  fun aTripNamedAfterItsCityIsNotRepeatedOnItsCard() {
    show(marker("w1", "trip-w", "Warsaw", "Warsaw"))

    composeRule.onAllNodesWithText("Warsaw").assertCountEquals(1)
  }

  @Test
  fun anUpcomingTripSaysSoAndHowSoonItStarts() {
    show(dated(LocalDate(2026, 10, 12), LocalDate(2026, 10, 19)))

    composeRule.onNodeWithText("12 Oct – 19 Oct").assertIsDisplayed()
    composeRule.onNodeWithText("Upcoming, in 3 days").assertIsDisplayed()
  }

  @Test
  fun aTripFarAheadIsOnlyUpcoming() {
    show(dated(today.plusDays(SOON_DAYS + 1), today.plusDays(30)))

    composeRule.onNodeWithText("Upcoming").assertIsDisplayed()
  }

  @Test
  fun aTripEndingTodayIsInProgress() {
    show(dated(today.minusDays(2), today))

    composeRule.onNodeWithText("In progress").assertIsDisplayed()
  }

  @Test
  fun aTripOfAnotherYearIsPastAndShowsTheYear() {
    show(dated(LocalDate(2025, 5, 1), LocalDate(2025, 5, 1)))

    composeRule.onNodeWithText("1 May 2025").assertIsDisplayed()
    composeRule.onNodeWithText("Past").assertIsDisplayed()
  }

  @Test
  fun aTripWithoutDatesHasNoStatus() {
    show(marker("a1", "trip-a", "Portugal", "Lisbon"))

    composeRule.onNodeWithText("Upcoming").assertDoesNotExist()
    composeRule.onNodeWithText("Past").assertDoesNotExist()
  }

  private val photo =
      DestinationPhoto(
          // A local drawable: the test must not depend on the network.
          imageUrl = TEST_PHOTO_URI,
          creator = "Ann Photographer",
          sourceUrl = "https://commons/lisbon",
          license = "CC BY 4.0",
          licenseUrl = "https://license/by",
      )

  @Test
  fun aCardShowsThePhotoOfItsTripOrItsInitialAndOnlyAPhotoHasACredit() {
    show(
        marker("a1", "trip-a", "Portugal", "Lisbon"),
        marker("b1", "trip-b", "Japan", "Kyoto"),
        photos = mapOf("trip-a" to photo),
        onTripClick = {},
    )

    composeRule
        .onNodeWithTag(TripImageTestTags.photo("trip-a"), useUnmergedTree = true)
        .assertExists()
    composeRule
        .onNodeWithTag(TripImageTestTags.fallback("trip-a"), useUnmergedTree = true)
        .assertExists()
    composeRule
        .onNodeWithTag(TripImageTestTags.fallback("trip-b"), useUnmergedTree = true)
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(TripImageTestTags.photo("trip-b"), useUnmergedTree = true)
        .assertDoesNotExist()
    composeRule
        .onNodeWithTag(TripRowTestTags.credit("trip-a"), useUnmergedTree = true)
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(TripRowTestTags.credit("trip-b"), useUnmergedTree = true)
        .assertDoesNotExist()
  }

  @Test
  fun thePhotoCreditOpensWithoutOpeningTheTripAndCanBeClosed() {
    val opened = mutableListOf<String>()
    show(
        marker("a1", "trip-a", "Portugal", "Lisbon"),
        photos = mapOf("trip-a" to photo),
        onTripClick = { opened += it },
    )

    composeRule
        .onNodeWithTag(TripRowTestTags.credit("trip-a"), useUnmergedTree = true)
        .performClick()

    composeRule.onNodeWithText("Photo: Ann Photographer").assertIsDisplayed()
    composeRule.onNodeWithText("CC BY 4.0, Cropped for display").assertIsDisplayed()
    assertEquals(emptyList<String>(), opened)

    composeRule.onNodeWithText("Close").performClick()
    composeRule.onNodeWithText("Photo: Ann Photographer").assertDoesNotExist()
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  fun aPhotoThatLoadsIsDrawnInTheThumbnail() {
    show(
        marker("a1", "trip-a", "Portugal", "Lisbon"),
        photos = mapOf("trip-a" to photo),
        onTripClick = {},
    )

    // The fixture is solid magenta, so its centre pixel shows the image rather than the stock
    // placeholder or an empty box. The image loads off the main thread, hence the wait.
    composeRule.waitUntil(timeoutMillis = 5_000) { centrePixel("trip-a") == PHOTO_COLOR }
  }

  private fun centrePixel(tripId: String): Int {
    val bitmap =
        composeRule
            .onNodeWithTag(TripImageTestTags.photo(tripId), useUnmergedTree = true)
            .captureToImage()
            .asAndroidBitmap()
    return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
  }

  private companion object {
    val TEST_PHOTO_URI =
        "android.resource://${ApplicationProvider.getApplicationContext<Context>().packageName}/" +
            R.drawable.test_trip_photo
    const val PHOTO_COLOR = 0xFFFF00FF.toInt()
  }
}
