// Implemented with assistance from OpenAI Codex.
package com.swent.roamigo.ui.trip

import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.model.sync.TripSentWork
import com.swent.roamigo.model.sync.TripSyncState
import com.swent.roamigo.model.sync.sentEdits
import com.swent.roamigo.model.time.EPOCH
import com.swent.roamigo.model.time.minusDays
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.theme.RoamigoTheme
import java.util.Date
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class TripScreenTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()
  private var selectedTab by mutableStateOf(TripSection.Detail)
  private var syncState by mutableStateOf<TripSyncState?>(TripSyncState.Synced)
  private var today by mutableStateOf(LocalDate(2026, 11, 5))
  private val zone = TimeZone.currentSystemDefault()
  private var lastConfirmedAt by mutableStateOf<Instant?>(null)
  private var sentConfirmation by mutableStateOf<TripSentWork?>(null)
  private var confirmationsShown = 0
  private var primaryClicks = 0
  private var tripsClicks = 0
  private var pauseClicks = 0
  private var membersClicks = 0
  private var addClicks = 0
  private var shareClicks = 0
  private var photosClicks = 0
  private var moreClicks = 0

  private fun show(
      isSharing: Boolean = false,
      name: String = "Lisbon & Porto",
      memberCount: Int = 2,
      withAddButton: Boolean = false,
      withoutTrip: Boolean = false,
      scrollingContent: Boolean = false,
      withShareButton: Boolean = false,
      withMoreButton: Boolean = false,
      sharingStopFailed: Boolean = false,
  ) {
    val date = LocalDate(2026, 11, 5)
    composeRule.setContent {
      RoamigoTheme {
        TripScreen(
            trip =
                if (withoutTrip) null
                else TripHeaderUiState(name, date, date.plusDays(3), memberCount),
            selectedTab = selectedTab,
            isSharing = isSharing,
            syncState = syncState,
            lastConfirmedAt = lastConfirmedAt,
            today = today,
            zone = zone,
            onBack = {},
            onTabSelected = { selectedTab = it },
            onPauseSharing = { pauseClicks++ },
            onMembersClick = { membersClicks++ },
            onTripsClick = { tripsClicks++ },
            onMapClick = {},
            onPhotosClick = { photosClicks++ },
            onFriendsClick = {},
            onAddClick = if (withAddButton) ({ addClicks++ }) else null,
            onShareClick = if (withShareButton) ({ shareClicks++ }) else null,
            onMoreClick = if (withMoreButton) ({ moreClicks++ }) else null,
            showEndedBanner = sharingStopFailed,
            onRetryStopSharing = if (sharingStopFailed) ({}) else null,
            sentConfirmation = sentConfirmation,
            onConfirmationShown = {
              confirmationsShown++
              sentConfirmation = null
            },
        ) {
          if (scrollingContent) {
            LazyColumn(Modifier.fillMaxSize()) { items(40) { Text("Row $it") } }
          } else {
            Button(onClick = { primaryClicks++ }) { Text("Primary action") }
          }
        }
      }
    }
  }

  @Test
  fun showsSyncedButHidesTheTimeUntilAPlanHasBeenConfirmed() {
    show()

    composeRule.onNodeWithText("Synced").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_sync_last).assertDoesNotExist()
  }

  @Test
  fun sameDaySyncShowsTheTimeWithoutTheDate() {
    val context = composeRule.activity
    Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
    val today = LocalDate(2026, 11, 5)
    lastConfirmedAt = today.atTime(LocalTime(9, 15)).toInstant(zone)
    this.today = today
    show()

    composeRule.onNodeWithText("09:15, available offline").assertIsDisplayed()
    composeRule
        .onNodeWithContentDescription("Trip plan last updated at 09:15, available offline")
        .assertIsDisplayed()
  }

  @Test
  fun theSyncStateAndItsTimeShareOneLine() {
    lastConfirmedAt = Instant.EPOCH
    show()

    val status = composeRule.onNodeWithTag(C.Tag.trip_sync_status).getUnclippedBoundsInRoot()
    val time = composeRule.onNodeWithTag(C.Tag.trip_sync_last).getUnclippedBoundsInRoot()
    assertEquals(status.top, time.top)
    assertTrue(status.right < time.left)
  }

  @Test
  fun theTimeStandsAloneUntilTheSyncStateIsKnown() {
    syncState = null
    lastConfirmedAt = Instant.EPOCH
    show()

    composeRule.onNodeWithText("Last synced", substring = true).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_sync_status).assertDoesNotExist()
  }

  @Test
  @Config(qualifiers = "en-rUS-w320dp-h480dp", fontScale = 1.5f)
  fun offlineStatusAndOlderTimeStayVisibleAcrossTabsOnANarrowScreen() {
    val context = composeRule.activity
    Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
    val today = LocalDate(2026, 11, 5)
    val earlier = today.minusDays(1).atTime(LocalTime(17, 5)).toInstant(zone)
    val date = DateFormat.getMediumDateFormat(context).format(Date(earlier.toEpochMilliseconds()))
    this.today = today
    show()
    composeRule.runOnIdle {
      syncState = TripSyncState.Offline(0)
      lastConfirmedAt = earlier
    }

    TripSection.entries.forEach { section ->
      composeRule.runOnIdle { selectedTab = section }
      composeRule.onNodeWithText("Offline").assertIsDisplayed()
      composeRule.onNodeWithText("last synced $date, 17:05").assertIsDisplayed()
      composeRule
          .onNodeWithContentDescription("Trip plan last updated at $date, 17:05")
          .assertIsDisplayed()
      composeRule.onNodeWithText("Primary action").assertIsDisplayed()
    }
  }

  @Test
  fun connectivityChipWaitsForTheFirstValueAndAnnouncesChanges() {
    show()

    composeRule
        .onNodeWithTag(C.Tag.trip_sync_status)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

    composeRule.runOnIdle { syncState = null }
    composeRule.onNodeWithTag(C.Tag.trip_sync_status).assertDoesNotExist()

    composeRule.runOnIdle { syncState = TripSyncState.Offline(0) }
    composeRule.onNodeWithText("Offline").assertIsDisplayed()
    composeRule
        .onNodeWithTag(C.Tag.trip_sync_status)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
  }

  @Test
  fun confirmationSaysWhatWasSentOnceThenReportsItShown() {
    show()

    composeRule.runOnIdle { sentConfirmation = TripSentWork(photos = 1) }
    composeRule.onNodeWithText("Back online, sent 1 photo").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Dismiss").performClick()

    composeRule.onNodeWithText("Back online, sent 1 photo").assertDoesNotExist()
    composeRule.runOnIdle { assertEquals(1, confirmationsShown) }
    composeRule.runOnIdle { sentConfirmation = sentEdits("edit") }
    composeRule.onNodeWithText("Back online, sent 1 plan change").assertIsDisplayed()
  }

  @Test
  fun nothingSentShowsNoConfirmation() {
    sentConfirmation = TripSentWork()
    show()

    composeRule.onNodeWithText("Back online", substring = true).assertDoesNotExist()
  }

  @Test
  fun chipCountsWaitingWorkOfflineThenShowsSyncingAndSynced() {
    syncState = TripSyncState.Offline(3)
    show()

    composeRule.onNodeWithText("Offline, 3 waiting").assertIsDisplayed()
    composeRule
        .onNodeWithContentDescription("Offline, 3 changes or photos waiting to be sent")
        .assertIsDisplayed()

    composeRule.runOnIdle { syncState = TripSyncState.Offline(1) }
    composeRule
        .onNodeWithContentDescription("Offline, 1 change or photo waiting to be sent")
        .assertIsDisplayed()

    composeRule.runOnIdle { syncState = TripSyncState.Syncing }
    composeRule.onNodeWithText("Syncing…").assertIsDisplayed()
    composeRule
        .onNodeWithTag(C.Tag.trip_sync_status)
        .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

    composeRule.runOnIdle { syncState = TripSyncState.Synced }
    composeRule.onNodeWithText("Synced").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Synced").assertIsDisplayed()
  }

  @Test
  fun syncChipLabelsEachStateForScreenReaders() {
    syncState = TripSyncState.Offline(0)
    show()
    assertChip(text = "Offline", description = "Offline")

    composeRule.runOnIdle { syncState = TripSyncState.Offline(1) }
    assertChip(
        text = "Offline, 1 waiting",
        description = "Offline, 1 change or photo waiting to be sent",
    )

    composeRule.runOnIdle { syncState = TripSyncState.Offline(2) }
    assertChip(
        text = "Offline, 2 waiting",
        description = "Offline, 2 changes or photos waiting to be sent",
    )

    composeRule.runOnIdle { syncState = TripSyncState.Syncing }
    assertChip(text = "Syncing…", description = "Syncing…")

    composeRule.runOnIdle { syncState = TripSyncState.NotSent(1) }
    assertChip(
        text = "1 not sent",
        description = "1 change or photo could not be sent, it will be tried again later",
    )

    composeRule.runOnIdle { syncState = TripSyncState.NotSent(3) }
    assertChip(
        text = "3 not sent",
        description = "3 changes or photos could not be sent, they will be tried again later",
    )

    composeRule.runOnIdle { syncState = TripSyncState.Synced }
    assertChip(text = "Synced", description = "Synced")
  }

  private fun assertChip(text: String, description: String) {
    composeRule
        .onNodeWithTag(C.Tag.trip_sync_status)
        .assertIsDisplayed()
        .assertTextEquals(text)
        .assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.ContentDescription,
                listOf(description),
            )
        )
  }

  @Test
  @Config(qualifiers = "en-rUS-w480dp-h320dp-land", fontScale = 1.5f)
  fun waitingCountStaysVisibleInLandscapeOnASmallDisplay() {
    syncState = TripSyncState.Offline(12)
    show(withAddButton = true)

    composeRule.onNodeWithText("Offline, 12 waiting").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed()
  }

  @Test
  fun syncDateUsesTheInjectedDayWhenItChanges() {
    Settings.System.putString(
        composeRule.activity.contentResolver,
        Settings.System.TIME_12_24,
        "24",
    )
    val firstDay = LocalDate(2026, 11, 5)
    val refreshedAt = firstDay.atTime(LocalTime(9, 15)).toInstant(zone)
    lastConfirmedAt = refreshedAt
    today = firstDay
    show()

    composeRule.onNodeWithText("09:15, available offline").assertIsDisplayed()

    val date =
        DateFormat.getMediumDateFormat(composeRule.activity)
            .format(Date(refreshedAt.toEpochMilliseconds()))
    composeRule.runOnIdle { today = firstDay.plusDays(1) }
    composeRule.onNodeWithText("$date, 09:15, available offline").assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun tripTabsAndPrimaryActionsStayReachableOnSmallDisplays() {
    show()

    composeRule.onNodeWithText("Itinerary").assertIsDisplayed().performClick().assertIsSelected()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag(C.Tag.trips_navigation_trips).assertIsDisplayed().performClick()

    composeRule.runOnIdle {
      assertEquals(TripSection.Itinerary, selectedTab)
      assertEquals(1, primaryClicks)
      assertEquals(1, tripsClicks)
    }
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp", fontScale = 1.5f)
  fun longNameManyMembersAndPauseSharingKeepTheHeaderUsableAtALargeFontScale() {
    show(
        isSharing = true,
        name = "A very long trip name across Portugal, Spain and the south of France",
        memberCount = 8,
        withAddButton = true,
    )

    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed().performClick()
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed().performClick()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed().performClick()
    composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
    composeRule.onNodeWithText("Itinerary").assertIsDisplayed().performClick().assertIsSelected()

    composeRule.runOnIdle {
      assertEquals(1, addClicks)
      assertEquals(1, pauseClicks)
      assertEquals(1, primaryClicks)
      assertEquals(TripSection.Itinerary, selectedTab)
    }
  }

  @Test
  @Config(qualifiers = "w400dp-h800dp")
  fun theTallHeaderCollapsesToItsActionsAsTheContentScrolls() {
    show(withAddButton = true, scrollingContent = true)
    val open = composeRule.onNodeWithText("Itinerary").getUnclippedBoundsInRoot().top

    composeRule.onNodeWithText("Row 0").performTouchInput { swipeUp() }

    assertTrue(composeRule.onNodeWithText("Itinerary").getUnclippedBoundsInRoot().top < open)
    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed().performClick()
    composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    composeRule.runOnIdle { assertEquals(1, addClicks) }
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
  fun headerActionsStayReachableAtTheLargestFontOnASmallDisplay() {
    show(withAddButton = true, withMoreButton = true, isSharing = true)

    composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_more_button).assertIsDisplayed()
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed()
  }

  @Test
  fun headerStaysTheSameOnEveryTab() {
    show()

    TripSection.entries
        .filter { it.isTab }
        .forEach { section ->
          composeRule.runOnIdle { selectedTab = section }
          composeRule.onNodeWithText("Lisbon & Porto").assertIsDisplayed()
          composeRule.onNodeWithText("Thu 5 Nov – Sun 8 Nov").assertIsDisplayed()
          composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
        }
  }

  @Test
  fun mapAndPhotosGetACompactRowInsteadOfTheHeaderAndTheTabs() {
    show(isSharing = true, withAddButton = true, withShareButton = true, sharingStopFailed = true)

    listOf(TripSection.Map, TripSection.Photos).forEach { section ->
      composeRule.runOnIdle { selectedTab = section }
      composeRule.onNodeWithText("Thu 5 Nov – Sun 8 Nov").assertDoesNotExist()
      composeRule.onNodeWithText("Itinerary").assertDoesNotExist()
      composeRule.onNodeWithTag(C.Tag.trip_share_button).assertDoesNotExist()
      composeRule.onNodeWithText("Lisbon & Porto").assertIsDisplayed()
      composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
      composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
      composeRule.onNodeWithText("Synced").assertIsDisplayed()
      composeRule.onNodeWithTag(C.Tag.trip_ended_banner).assertIsDisplayed()
      composeRule.onNodeWithTag(C.Tag.trip_sharing_stop_error).assertIsDisplayed()
    }

    // The map has its own way to pause sharing.
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed().performClick()
    composeRule.runOnIdle {
      assertEquals(1, pauseClicks)
      selectedTab = TripSection.Map
    }
    composeRule.onNodeWithText("Pause sharing").assertDoesNotExist()
  }

  @Test
  @Config(qualifiers = "w480dp-h320dp-land", fontScale = 2f)
  fun compactRowKeepsItsActionsInLandscapeWithLargeText() {
    selectedTab = TripSection.Photos
    show(isSharing = true)

    composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed()
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "en-rUS-w320dp-h480dp", fontScale = 2f)
  fun theLargestTextOnASmallScreenLeavesRoomForEverySection() {
    lastConfirmedAt = Instant.EPOCH
    show(withAddButton = true)

    TripSection.entries.forEach { section ->
      composeRule.runOnIdle { selectedTab = section }
      composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
      composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
      composeRule.onNodeWithTag(C.Tag.trip_sync_status).assertIsDisplayed()
      composeRule.onNodeWithTag(C.Tag.trip_sync_last).assertIsDisplayed()
      val top =
          composeRule
              .onNode(hasText("Primary action") and hasClickAction())
              .assertIsDisplayed()
              .getUnclippedBoundsInRoot()
              .top
      val bar = composeRule.onNodeWithTag(C.Tag.trips_navigation_trips).getUnclippedBoundsInRoot()
      assertTrue(bar.top - top > 180.dp)
    }

    composeRule.runOnIdle { selectedTab = TripSection.Detail }
    composeRule.onNodeWithText("Votes").performScrollTo().performClick().assertIsSelected()
  }

  @Test
  fun sharingCanBePausedBeforeTheTripHasLoaded() {
    show(isSharing = true, withoutTrip = true)

    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed().performClick()

    composeRule.runOnIdle { assertEquals(1, pauseClicks) }
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun shareIsOfferedOnlyToThoseWhoCanInvite() {
    show(withShareButton = true)

    composeRule
        .onNodeWithTag(C.Tag.trip_share_button)
        .assert(hasContentDescription("Invite people to this trip"))
        .performClick()

    composeRule.runOnIdle { assertEquals(1, shareClicks) }
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun shareIsHiddenFromThoseWhoCannotInvite() {
    show(isSharing = true)

    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()

    composeRule.onNodeWithTag(C.Tag.trip_share_button).assertDoesNotExist()
  }

  @Test
  fun theMemberAvatarsOpenTheMemberList() {
    show()

    composeRule.onNodeWithContentDescription("Members").performClick()

    composeRule.runOnIdle { assertEquals(1, membersClicks) }
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun aShortScreenKeepsTheMembersBesideTheNameAndLeavesShareToDetails() {
    show(isSharing = true, withShareButton = true, withAddButton = true)

    composeRule.onNodeWithTag(C.Tag.trip_share_button).assertDoesNotExist()
    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed()
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed()
    val members = composeRule.onNodeWithContentDescription("Members").getUnclippedBoundsInRoot()
    val dates = composeRule.onNodeWithText("Thu 5 Nov – Sun 8 Nov").getUnclippedBoundsInRoot()
    assertTrue(members.top < dates.bottom)
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-land")
  fun landscapeKeepsPauseSharingAndThePrimaryActionReachable() {
    selectedTab = TripSection.Votes
    lastConfirmedAt = Instant.EPOCH
    show(isSharing = true)

    composeRule.onNodeWithText("Synced").assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_sync_last).assertIsDisplayed()
    composeRule.onNodeWithText("Pause sharing").assertIsDisplayed().performClick()
    composeRule.onNodeWithText("Primary action").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag(C.Tag.trips_navigation_trips).assertIsDisplayed()

    composeRule.runOnIdle {
      assertEquals(1, pauseClicks)
      assertEquals(1, primaryClicks)
    }
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-land")
  fun landscapeWithoutLoadedTripStillShowsSyncStatus() {
    show(withoutTrip = true)

    composeRule.onNodeWithText("Synced").assertIsDisplayed()
  }

  @Test
  fun theBottomBarHighlightsTheSectionShown() {
    show()

    TripSection.entries.forEach { section ->
      composeRule.runOnIdle { selectedTab = section }
      val selected =
          when (section) {
            TripSection.Map -> C.Tag.trips_navigation_map
            TripSection.Photos -> C.Tag.trips_navigation_photos
            else -> C.Tag.trips_navigation_trips
          }
      listOf(
              C.Tag.trips_navigation_trips,
              C.Tag.trips_navigation_map,
              C.Tag.trips_navigation_photos,
              C.Tag.trips_navigation_friends,
          )
          .forEach { tag ->
            val item = composeRule.onNodeWithTag(tag)
            if (tag == selected) item.assertIsSelected() else item.assertIsNotSelected()
          }
    }
  }

  @Test
  fun photosInTheBottomBarAsksForThisTripsPhotos() {
    show()

    composeRule.onNodeWithTag(C.Tag.trips_navigation_photos).performClick()

    composeRule.runOnIdle { assertEquals(1, photosClicks) }
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun aRoomyHeaderShowsShareAddMoreAndTheMembers() {
    show(withShareButton = true, withAddButton = true, withMoreButton = true)

    composeRule.onNodeWithTag(C.Tag.trip_share_button).assertIsDisplayed()
    composeRule.onNodeWithTag(C.Tag.trip_add_button).assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
    composeRule.onNodeWithContentDescription("Trip options").assertIsDisplayed().performClick()

    composeRule.runOnIdle { assertEquals(1, moreClicks) }
  }

  @Test
  @Config(qualifiers = "w320dp-h800dp")
  fun aNarrowHeaderGivesTheRoomOfShareToTheName() {
    show(withShareButton = true, withAddButton = true, withMoreButton = true)

    composeRule.onNodeWithTag(C.Tag.trip_share_button).assertDoesNotExist()
    composeRule.onNodeWithContentDescription("Members").assertIsDisplayed()
    assertHeaderFits()
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun aSmallHeaderLeavesTheMembersToTheOptions() {
    show(withShareButton = true, withAddButton = true, withMoreButton = true)

    composeRule.onNodeWithContentDescription("Members").assertDoesNotExist()
    assertHeaderFits()
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  @Config(qualifiers = "w320dp-h480dp", fontScale = 2f)
  fun theLargestTextOnASmallScreenKeepsTheNameAndTheOptions() {
    show(withShareButton = true, withAddButton = true, withMoreButton = true)

    TripSection.entries.forEach { section ->
      composeRule.runOnIdle { selectedTab = section }
      assertHeaderFits()
    }
  }

  /** The actions stay on screen at full size, and the name keeps a third of a 320dp screen. */
  private fun assertHeaderFits() {
    listOf(C.Tag.trip_add_button, C.Tag.trip_more_button).forEach { tag ->
      composeRule.onNodeWithTag(tag).assertIsDisplayed().assertTouchWidthIsEqualTo(48.dp)
      assertTrue(composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().right <= 320.dp)
    }
    val back = composeRule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
    val add = composeRule.onNodeWithTag(C.Tag.trip_add_button).getUnclippedBoundsInRoot()
    assertTrue(add.left - back.right >= 106.dp)
  }
}
