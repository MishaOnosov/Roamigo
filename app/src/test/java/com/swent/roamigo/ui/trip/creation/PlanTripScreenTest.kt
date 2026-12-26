// Author : Constantin Dunoyer de Segonzac
// Co-author : ChatGPT-Codex
// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.creation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.destination.Destination
import com.swent.roamigo.model.destination.DestinationKind
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.model.destination.DestinationRepository
import com.swent.roamigo.model.destination.FakeDestinationRepository
import com.swent.roamigo.model.destination.PopularDestinations
import com.swent.roamigo.model.friends.FakeFriendRepository
import com.swent.roamigo.model.time.currentDay
import com.swent.roamigo.model.time.plusDays
import com.swent.roamigo.model.trip.FakeTripRepository
import com.swent.roamigo.model.trip.TripCreationException
import com.swent.roamigo.model.users.FakeUserRepository
import com.swent.roamigo.model.users.User
import com.swent.roamigo.ui.components.PHOTO_SHIMMER_TAG
import com.swent.roamigo.ui.components.PhotoCreditsDialogTestTags
import com.swent.roamigo.ui.theme.RoamigoTheme
import com.swent.roamigo.ui.trip.creation.components.CreateTripScaffoldTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationCardTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationScreenTestTags
import com.swent.roamigo.ui.trip.creation.components.DestinationSearchBarTestTags
import com.swent.roamigo.ui.trip.creation.components.SelectedDestinationsTestTags
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A phone-sized screen, so that the popular cities below the form are on it. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class PlanTripScreenTest {
  @get:Rule val composeRule = createComposeRule()

  @Test
  fun loadingSearchExposesProgressUntilRepositoryCompletes() {
    val paris = destination("paris-fr", "Paris", "France", "FR", 2988507)
    val response = CompletableDeferred<List<Destination>>()
    val repository = FakeDestinationRepository(search = { response.await() })
    showRoute(repository)

    search("Paris")
    waitForTag(DestinationScreenTestTags.LOADING)
    composeRule.onNodeWithTag(DestinationScreenTestTags.LOADING).assertIsDisplayed()

    response.complete(listOf(paris))
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))
    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(paris.stableId))
        .assertIsDisplayed()
    composeRule.onNodeWithTag(DestinationScreenTestTags.LOADING).assertDoesNotExist()
  }

  @Test
  fun cardsShimmerWhileTheirPhotoIsStillBeingFound() {
    val paris = destination("geonames:2988507", "Paris", "France", "FR", 2988507)
    showRoute(
        FakeDestinationRepository(search = { listOf(paris) }, photo = { awaitCancellation() })
    )

    search("Paris")
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))

    // The card merges its children, so the shimmer is only visible in the unmerged tree.
    composeRule.onAllNodesWithTag(PHOTO_SHIMMER_TAG, useUnmergedTree = true)[0].assertIsDisplayed()
  }

  @Test
  fun popularDestinationsAreOfferedBeforeTyping() {
    showRoute(FakeDestinationRepository())
    val london = PopularDestinations.all.first { it.name == "London" }

    composeRule.onNodeWithText("Or swipe for ideas").assertIsDisplayed()
    composeRule
        .onNodeWithTag(
            DestinationCardTestTags.forDestination(PopularDestinations.all.first().stableId)
        )
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(london.stableId))
        .performClick()

    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertTextEquals("London")
  }

  @Test
  fun popularCardsShimmerWhileTheirPhotoIsStillBeingFound() {
    showRoute(FakeDestinationRepository(photo = { awaitCancellation() }))

    composeRule.onAllNodesWithTag(PHOTO_SHIMMER_TAG, useUnmergedTree = true)[0].assertIsDisplayed()
  }

  @Test
  fun cardsStopShimmeringWhenTheLookupFindsNoPhoto() {
    showRoute(FakeDestinationRepository(photo = { null }))

    composeRule.waitUntil(5_000) {
      composeRule
          .onAllNodesWithTag(PHOTO_SHIMMER_TAG, useUnmergedTree = true)
          .fetchSemanticsNodes()
          .isEmpty()
    }
  }

  @Test
  fun popularDestinationsComeFromTheState() {
    val lisbon = destination("geonames:2267057", "Lisbon", "Portugal", "PT", 2267057)
    showScreen(CreateTripUiState(popularDestinations = listOf(lisbon)))

    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(lisbon.stableId))
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(
            DestinationCardTestTags.forDestination(PopularDestinations.all.first().stableId)
        )
        .assertDoesNotExist()
  }

  @Test
  fun aCardStopsShimmeringOnceItsLookupEndedWithoutAPhoto() {
    val lisbon = destination("geonames:2267057", "Lisbon", "Portugal", "PT", 2267057)
    showScreen(
        CreateTripUiState(
            popularDestinations = listOf(lisbon),
            destinationIdsWithoutPhoto = setOf(lisbon.stableId),
        )
    )

    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(lisbon.stableId))
        .assertIsDisplayed()
    composeRule.onAllNodesWithTag(PHOTO_SHIMMER_TAG, useUnmergedTree = true).assertCountEquals(0)
  }

  @Test
  fun typingReplacesPopularDestinationsWithSearchResults() {
    val paris = destination("geonames:2988507", "Paris", "France", "FR", 2988507)
    showRoute(FakeDestinationRepository(search = { listOf(paris) }))

    search("Paris")
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))

    composeRule.onNodeWithText("Or swipe for ideas").assertDoesNotExist()
  }

  @Test
  fun recoverableErrorCanRetryAndSuccessfulSearchShowsStableIdCard() {
    var shouldFail = true
    val paris = destination("geonames:2988507", "Paris", "France", "FR", 2988507)
    val repository =
        FakeDestinationRepository(
            search = {
              if (shouldFail) throw IllegalStateException("temporarily unavailable")
              listOf(paris)
            },
        )
    showRoute(repository)

    search("Paris")
    waitForTag(DestinationScreenTestTags.ERROR)
    composeRule.onNodeWithTag(DestinationScreenTestTags.ERROR).assertIsDisplayed()

    shouldFail = false
    composeRule.onNodeWithTag(DestinationScreenTestTags.RETRY).performClick()
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))

    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(paris.stableId))
        .assertIsDisplayed()
    composeRule.onNodeWithTag(DestinationScreenTestTags.ERROR).assertDoesNotExist()
    assertEquals(listOf("Paris", "Paris"), repository.searchQueries)
  }

  @Test
  fun visibleCardsRequestPhotosLazilyAndPhotoCreditIsAccessible() {
    val destinations = (1..20).map { destination("city-$it", "City $it") }
    val photo =
        DestinationPhoto(
            imageUrl =
                "android.resource://com.swent.roamigo/${com.swent.roamigo.R.drawable.auth_lisbon}",
            creator = "A. Photographer",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Example.jpg",
            license = "CC BY-SA 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            title = "City skyline",
            credit = "© A. Photographer",
        )
    val repository =
        FakeDestinationRepository(
            search = { destinations },
            photo = { if (it.stableId == destinations.first().stableId) photo else null },
        )
    showRoute(repository)

    search("City")
    waitForTag(DestinationCardTestTags.photoCreditsFor(destinations.first().stableId))

    composeRule
        .onNodeWithTag(DestinationCardTestTags.photoCreditsFor(destinations.first().stableId))
        .assertExists()
        .assertHasClickAction()
        .performClick()
    composeRule.onNodeWithText("City skyline").assertIsDisplayed()
    composeRule.onNodeWithText("Photo: A. Photographer").assertIsDisplayed()
    composeRule.onNodeWithText("© A. Photographer").assertIsDisplayed()
    composeRule.onNodeWithText("CC BY-SA 4.0, Cropped for display").assertIsDisplayed()
    composeRule.onNodeWithText("View original").assertHasClickAction()
    composeRule.onNodeWithText("View license").assertHasClickAction()
    assertFalse(repository.photoRequests.any { it.stableId == destinations.last().stableId })
    composeRule.onNodeWithTag(PhotoCreditsDialogTestTags.CLOSE).performClick()
    // While searching the primary action only returns to the form.
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).performClick()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertDoesNotExist()
  }

  @Test
  fun creditsHideLicenseLinkWhenUrlIsMissing() {
    val city = destination("paris-fr", "Paris", "France", "FR", 2988507)
    val photo =
        DestinationPhoto(
            imageUrl =
                "android.resource://com.swent.roamigo/${com.swent.roamigo.R.drawable.auth_lisbon}",
            creator = "Photographer",
            sourceUrl = "https://example.org/photo",
            license = "CC BY 4.0",
            licenseUrl = null,
        )
    showScreen(
        CreateTripUiState(
            destinations = listOf(city),
            destinationSearchStatus = DestinationSearchStatus.RESULTS,
            photosByDestinationId = mapOf(city.stableId to photo),
        )
    )
    waitForTag(DestinationCardTestTags.photoCreditsFor(city.stableId))
    composeRule.onNodeWithTag(DestinationCardTestTags.photoCreditsFor(city.stableId)).performClick()
    composeRule.onNodeWithText("View original").assertHasClickAction()
    composeRule.onNodeWithText("View license").assertDoesNotExist()
    composeRule.onNodeWithText("CC BY 4.0, Cropped for display").assertIsDisplayed()
  }

  @Test
  fun failedPhotoDoesNotDisplayAttributionOverPlaceholder() {
    val city = destination("paris-fr", "Paris", "France", "FR", 2988507)
    val photo =
        DestinationPhoto(
            imageUrl = "file:///no-such-destination-image.jpg",
            creator = "A. Photographer",
            sourceUrl = "https://example.org/photo",
            license = "CC BY 4.0",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        )
    showScreen(
        CreateTripUiState(
            destinations = listOf(city),
            destinationSearchStatus = DestinationSearchStatus.RESULTS,
            photosByDestinationId = mapOf(city.stableId to photo),
        )
    )

    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(city.stableId))
        .assertIsDisplayed()
    composeRule
        .onNodeWithTag(DestinationCardTestTags.photoCreditsFor(city.stableId))
        .assertDoesNotExist()
  }

  @Test
  fun publicDomainPhotoCreditsUseFallbackCreatorAndHideDuplicateCredit() {
    val city = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    val photo =
        DestinationPhoto(
            imageUrl =
                "android.resource://com.swent.roamigo/${com.swent.roamigo.R.drawable.auth_lisbon}",
            creator = null,
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Lisbon.jpg",
            license = "Public domain",
            licenseUrl = "https://creativecommons.org/publicdomain/mark/1.0/",
            credit = "Public domain",
        )
    showScreen(
        CreateTripUiState(
            destinations = listOf(city),
            destinationSearchStatus = DestinationSearchStatus.RESULTS,
            photosByDestinationId = mapOf(city.stableId to photo),
        )
    )

    waitForTag(DestinationCardTestTags.photoCreditsFor(city.stableId))
    composeRule.onNodeWithTag(DestinationCardTestTags.photoCreditsFor(city.stableId)).performClick()

    composeRule.onNodeWithText("Public domain").assertIsDisplayed()
    composeRule.onNodeWithText("Photo: Public domain").assertIsDisplayed()
    composeRule.onNodeWithText("Photo: ").assertDoesNotExist()
  }

  @Test
  fun noResultsAndRemovalKeepOtherSelectedDestination() {
    val paris = destination("paris-fr", "Paris", "France", "FR", 2988507)
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    val repository =
        FakeDestinationRepository(
            search = { if (it == "all") listOf(paris, lisbon) else emptyList() },
        )
    showRoute(repository)
    search("all")
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))
    composeRule.onNodeWithTag(DestinationCardTestTags.forDestination(paris.stableId)).performClick()
    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(lisbon.stableId))
        .performClick()

    composeRule.onNodeWithTag(DestinationSearchBarTestTags.SEARCH_FIELD).performTextClearance()
    search("No matching city")
    waitForTag(DestinationScreenTestTags.EMPTY)
    composeRule.onNodeWithTag(DestinationScreenTestTags.EMPTY).assertIsDisplayed()
    composeRule.onNodeWithTag(SelectedDestinationsTestTags.removeFor(paris.stableId)).performClick()

    composeRule
        .onNodeWithTag(SelectedDestinationsTestTags.removeFor(paris.stableId))
        .assertDoesNotExist()
    composeRule
        .onNodeWithTag(SelectedDestinationsTestTags.removeFor(lisbon.stableId))
        .assertIsDisplayed()
  }

  @Test
  fun discardedDraftTellsTheUser() {
    showScreen(CreateTripUiState(draftRestoreFailed = true))

    composeRule.onNodeWithTag(DestinationScreenTestTags.DRAFT_RESTORE_ERROR).assertIsDisplayed()
  }

  @Test
  fun unreadableDraftAfterARestartReturnsToTheForm() {
    val handle = SavedStateHandle()
    val firstProcess =
        object : ViewModelStoreOwner {
          override val viewModelStore = ViewModelStore()
        }
    val restartedProcess =
        object : ViewModelStoreOwner {
          override val viewModelStore = ViewModelStore()
        }
    var restarted by mutableStateOf(false)
    val london = PopularDestinations.all.first { it.name == "London" }
    composeRule.setContent {
      CompositionLocalProvider(
          LocalViewModelStoreOwner provides if (restarted) restartedProcess else firstProcess
      ) {
        RoamigoTheme {
          CreateTripRoute(
              tripRepository = FakeTripRepository(),
              destinationRepository = FakeDestinationRepository(),
              friendRepository = FakeFriendRepository("alex"),
              userRepository = FakeUserRepository(User("alex", "Alex", null)),
              currentUserId = "alex",
              savedStateHandle = handle,
              onClose = {},
              onSignIn = {},
              onTripCreated = { _, _, _ -> },
          )
        }
      }
    }
    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(london.stableId))
        .performClick()
    composeRule.onNodeWithTag(PlanTripTestTags.DATES_FIELD).performClick()
    composeRule.onNodeWithTag(DatesScreenTestTags.SCREEN).assertExists()

    // A new ViewModel store stands for the restarted process; the dates step stays selected.
    composeRule.runOnIdle {
      handle[CreateTripSavedStateKeys.START_DATE] = "not a date"
      restarted = true
    }

    composeRule.onNodeWithTag(DestinationScreenTestTags.DRAFT_RESTORE_ERROR).assertIsDisplayed()
    composeRule.onNodeWithTag(DatesScreenTestTags.SCREEN).assertDoesNotExist()
  }

  @Test
  fun eachCreationErrorShowsItsMessageAndTheMatchingAction() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    var error by mutableStateOf<TripCreationException?>(null)
    var signIns = 0
    var starts = 0
    showScreen(onSignIn = { signIns++ }, onStartPlanning = { starts++ }) {
      val day = currentDay().plusDays(1)
      CreateTripUiState(
          selectedDestinations = listOf(lisbon),
          startDate = day,
          endDate = day,
          creationError = error,
      )
    }

    val start = R.string.create_trip_start_planning
    val cases =
        listOf(
            TripCreationException.NotAuthenticated() to
                (R.string.create_trip_auth_error to R.string.create_trip_sign_in),
            TripCreationException.PermissionDenied() to
                (R.string.create_trip_permission_error to start),
            TripCreationException.Validation(emptyList()) to
                (R.string.create_trip_validation_error to start),
            TripCreationException.Network() to
                (R.string.create_trip_network_error to R.string.create_trip_retry),
            TripCreationException.Unknown(null) to
                (R.string.create_trip_unknown_error to R.string.create_trip_retry),
        )
    cases.forEach { (exception, expected) ->
      val (message, action) = expected
      composeRule.runOnIdle { error = exception }
      composeRule.onNodeWithText(context.getString(message)).assertIsDisplayed()
      composeRule
          .onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION)
          .assertTextEquals(context.getString(action))
          .performClick()
    }
    assertEquals(1, signIns)
    assertEquals(4, starts)
  }

  @Test
  fun datesFieldAsksWhenYouAreGoingUntilDatesAreChosen() {
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    showScreen(CreateTripUiState(selectedDestinations = listOf(lisbon)))

    composeRule
        .onNodeWithTag(PlanTripTestTags.DATES_FIELD)
        .assertTextEquals("When", "When are you going?")
    // The field can be scrolled away, so the button asks for the dates too.
    composeRule
        .onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION)
        .assertTextEquals("Choose dates")
        .assertIsEnabled()
  }

  @Test
  fun datesFieldShowsTheRangeAndAsksForAMissingEndDate() {
    val start = currentDay().plusDays(1)
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    var state by
        mutableStateOf(
            CreateTripUiState(
                selectedDestinations = listOf(lisbon),
                startDate = start,
                endDate = start.plusDays(7),
            )
        )
    showScreen { state }
    composeRule
        .onNodeWithTag(PlanTripTestTags.DATES_FIELD)
        .assertTextEquals("When", tripDateRange(start, start.plusDays(7)), "8 days")

    composeRule.runOnIdle { state = state.copy(endDate = start, isSelectingEndDate = true) }

    composeRule
        .onNodeWithTag(PlanTripTestTags.DATES_FIELD)
        .assertTextContains("choose an end date", substring = true)
    composeRule.onNodeWithTag(PlanTripTestTags.PRIVACY_NOTE).assertIsDisplayed()
  }

  @Test
  fun submittingShowsProgressAndDisablesTheForm() {
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    showScreen(CreateTripUiState(selectedDestinations = listOf(lisbon), isSubmitting = true))

    listOf(
            CreateTripScaffoldTestTags.PRIMARY_ACTION,
            CreateTripScaffoldTestTags.CLOSE,
            PlanTripTestTags.DATES_FIELD,
            PlanTripTestTags.TRIPMATES_FIELD,
        )
        .forEach { composeRule.onNodeWithTag(it).assertIsNotEnabled() }
  }

  @Test
  fun clearingTheSearchReturnsToTheFormAndAddStopFocusesIt() {
    val paris = destination("paris-fr", "Paris", "France", "FR", 2988507)
    showRoute(FakeDestinationRepository(search = { listOf(paris) }))
    search("Paris")
    waitForTag(DestinationCardTestTags.forDestination(paris.stableId))
    composeRule.onNodeWithTag(PlanTripTestTags.DATES_FIELD).assertDoesNotExist()
    composeRule.onNodeWithTag(DestinationCardTestTags.forDestination(paris.stableId)).performClick()

    composeRule.onNodeWithTag(DestinationSearchBarTestTags.CLEAR).performClick()

    composeRule.onNodeWithTag(DestinationSearchBarTestTags.CLEAR).assertDoesNotExist()
    composeRule.onNodeWithTag(PlanTripTestTags.DATES_FIELD).assertDoesNotExist()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).performClick()
    composeRule.onNodeWithTag(PlanTripTestTags.DATES_FIELD).assertIsDisplayed()
    composeRule.onNodeWithTag(SelectedDestinationsTestTags.ADD_STOP).performClick()
    composeRule.onNodeWithTag(DestinationSearchBarTestTags.SEARCH_FIELD).assertIsFocused()
  }

  @Test
  fun backFromTheChosenCityReturnsToThePickerAndContinueComesBack() {
    showRoute(FakeDestinationRepository())
    val london = PopularDestinations.all.first { it.name == "London" }
    val card = DestinationCardTestTags.forDestination(london.stableId)
    composeRule.onNodeWithTag(card).performClick()

    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.BACK).performClick()

    composeRule
        .onNodeWithTag(SelectedDestinationsTestTags.removeFor(london.stableId))
        .assertIsDisplayed()
    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).performClick()
    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertTextEquals("London")
  }

  @Test
  fun backWhileAddingAStopReturnsToTheChosenCity() {
    showRoute(FakeDestinationRepository())
    val first = PopularDestinations.all.first()
    composeRule.onNodeWithTag(DestinationCardTestTags.forDestination(first.stableId)).performClick()
    composeRule.onNodeWithTag(SelectedDestinationsTestTags.ADD_STOP).performClick()
    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertDoesNotExist()

    Espresso.pressBack()

    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertTextEquals(first.name)
  }

  @Test
  fun aSecondStopIsListedAndEitherCanBeRemoved() {
    showRoute(FakeDestinationRepository())
    val (first, second) = PopularDestinations.all.take(2)
    composeRule.onNodeWithTag(DestinationCardTestTags.forDestination(first.stableId)).performClick()
    composeRule.onNodeWithTag(SelectedDestinationsTestTags.ADD_STOP).performClick()

    composeRule
        .onNodeWithTag(DestinationCardTestTags.forDestination(second.stableId))
        .performClick()

    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertTextEquals(first.name)
    composeRule.onNodeWithTag(SelectedDestinationsTestTags.removeFor(first.stableId)).performClick()
    composeRule.onNodeWithTag(PlanTripTestTags.CITY).assertTextEquals(second.name)
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun primaryActionStaysReachableOnAShortScreenWithLargeText() {
    val lisbon = destination("lisbon-pt", "Lisbon", "Portugal", "PT", 2267057)
    val state =
        CreateTripUiState(
            selectedDestinations = listOf(lisbon),
            creationError = TripCreationException.Network(),
        )
    composeRule.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
        RoamigoTheme { TestPlanTripScreen(state) }
      }
    }

    composeRule.onNodeWithTag(CreateTripScaffoldTestTags.PRIMARY_ACTION).assertIsDisplayed()
    composeRule
        .onNodeWithTag(PlanTripTestTags.CONTENT)
        .performScrollToNode(hasTestTag(PlanTripTestTags.TRIPMATES_FIELD))
    composeRule.onNodeWithTag(PlanTripTestTags.TRIPMATES_FIELD).assertIsDisplayed()
  }

  private fun showRoute(repository: DestinationRepository) {
    val trips = FakeTripRepository()
    val savedStateHandle = SavedStateHandle()
    composeRule.setContent {
      RoamigoTheme {
        CreateTripRoute(
            tripRepository = trips,
            destinationRepository = repository,
            friendRepository = FakeFriendRepository("alex"),
            userRepository = FakeUserRepository(User("alex", "Alex", null)),
            currentUserId = "alex",
            savedStateHandle = savedStateHandle,
            onClose = {},
            onSignIn = {},
            onTripCreated = { _, _, _ -> },
        )
      }
    }
  }

  private fun showScreen(state: CreateTripUiState) = showScreen { state }

  private fun showScreen(
      onSignIn: () -> Unit = {},
      onStartPlanning: () -> Unit = {},
      state: () -> CreateTripUiState,
  ) {
    composeRule.setContent {
      RoamigoTheme { TestPlanTripScreen(state(), onSignIn, onStartPlanning) }
    }
  }

  @Composable
  private fun TestPlanTripScreen(
      state: CreateTripUiState,
      onSignIn: () -> Unit = {},
      onStartPlanning: () -> Unit = {},
  ) =
      PlanTripScreen(
          uiState = state,
          onClose = {},
          onQueryChange = {},
          onToggleDestination = {},
          onRemoveDestination = {},
          onRetrySearch = {},
          onRequestPhoto = {},
          onOpenDates = {},
          onOpenTripmates = {},
          onRemoveTripmate = {},
          onStartPlanning = onStartPlanning,
          onSignIn = onSignIn,
      )

  private fun search(query: String) {
    composeRule.onNodeWithTag(DestinationSearchBarTestTags.SEARCH_FIELD).performTextInput(query)
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
  }

  private fun waitForTag(tag: String) {
    composeRule.waitUntil(5_000) {
      composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun destination(
      stableId: String,
      name: String = "Sample City",
      countryName: String = "Sample Country",
      countryCode: String = "SC",
      geonameId: Int = 1,
  ) =
      Destination(
          stableId = stableId,
          kind = DestinationKind.CITY,
          name = name,
          countryName = countryName,
          countryCode = countryCode,
          latitude = 10.0,
          longitude = 20.0,
          geonameId = geonameId,
      )
}
