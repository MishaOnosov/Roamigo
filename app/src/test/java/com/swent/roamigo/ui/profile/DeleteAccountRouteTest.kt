// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AccountDeletionException
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAccountDeletionService
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.authentication.FakeCredentialManager
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.location.FakeLocationRepository
import com.swent.roamigo.model.notification.FakeNotificationRepository
import com.swent.roamigo.resources.C
import com.swent.roamigo.ui.NavGraphEnvironment
import com.swent.roamigo.ui.navigation.Route
import com.swent.roamigo.ui.profileGraph
import com.swent.roamigo.ui.theme.RoamigoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class DeleteAccountRouteTest {
  @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val state = DeleteAccountUiState("alex@example.com")
  private val auth =
      FakeAuthRepository(
          AuthenticatedUser("alex", "Alex", "alex@example.com", null),
          initiallySignedIn = true,
      )
  private val credentials =
      FakeCredentialManager(ApplicationProvider.getApplicationContext<Context>())

  private fun node(tag: String) = composeRule.onNodeWithTag(tag)

  /** Opens Profile in its real navigation graph, with a stand-in for the welcome screen. */
  private fun openProfile(service: FakeAccountDeletionService) {
    composeRule.setContent {
      RoamigoTheme {
        val navController = rememberNavController()
        val env = mock(NavGraphEnvironment::class.java)
        `when`(env.navController).thenReturn(navController)
        `when`(env.authRepository).thenReturn(auth)
        `when`(env.notificationRepository).thenReturn(FakeNotificationRepository())
        `when`(env.locationRepository).thenReturn(FakeLocationRepository())
        `when`(env.connectivityRepository).thenReturn(FakeConnectivityRepository())
        `when`(env.credentialManager).thenReturn(credentials)
        `when`(env.getPendingJoinToken).thenReturn { null }
        `when`(env.onTripsClick).thenReturn {}
        `when`(env.onMapClick).thenReturn {}
        `when`(env.onFriendsClick).thenReturn {}
        `when`(env.endProfileSession).thenReturn { auth.signOut() }
        NavHost(navController, startDestination = Route.PROFILE) {
          profileGraph(env, service)
          composable(Route.AUTHENTICATION) { Box(Modifier.testTag(WELCOME)) }
        }
      }
    }
  }

  private fun confirmDeletion() {
    node(C.Tag.delete_account_delete).performClick()
    node(C.Tag.delete_account_confirm).performClick()
  }

  @Test
  fun keepingTheAccountReturnsToProfileWithoutARequest() {
    val service = FakeAccountDeletionService()
    openProfile(service)

    listOf(C.Tag.delete_account_keep, C.Tag.delete_account_close).forEach { leave ->
      node(C.Tag.profile_delete_account).performClick()
      node(C.Tag.delete_account_screen).assertIsDisplayed()
      node(leave).performClick()
      node(C.Tag.profile_name).assertIsDisplayed()
    }

    node(C.Tag.profile_delete_account).performClick()
    node(C.Tag.delete_account_delete).performClick()
    composeRule.onNodeWithText("Delete your account for good?").assertIsDisplayed()
    composeRule.onNode(hasText("Keep my account") and hasAnyAncestor(isDialog())).performClick()
    composeRule.onNodeWithText("Delete your account for good?").assertDoesNotExist()
    composeRule.runOnIdle {
      assertEquals(0, service.requests)
      assertEquals("alex", auth.getCurrentUser()?.uid)
    }
  }

  @Test
  fun aConfirmedDeletionSignsInAgainWhenAskedAndEndsOnTheWelcomeScreen() {
    val service = FakeAccountDeletionService(AccountDeletionException.RecentSignInRequired())
    openProfile(service)
    node(C.Tag.profile_delete_account).performClick()

    confirmDeletion()

    composeRule.waitUntil { auth.getCurrentUser() == null }
    node(WELCOME).assertExists()
    node(C.Tag.delete_account_screen).assertDoesNotExist()
    composeRule.runOnIdle {
      assertEquals(1, credentials.requests)
      assertEquals(1, auth.reauthentications)
      assertEquals(2, service.requests)
      assertNull(auth.getCurrentUser())
    }
  }

  @Test
  fun aFailureIsExplainedAndTheUserCanTryAgainOrLeave() {
    openProfile(FakeAccountDeletionService(AccountDeletionException.NotAvailable()))
    node(C.Tag.profile_delete_account).performClick()

    confirmDeletion()

    node(C.Tag.delete_account_error)
        .assertIsDisplayed()
        .assertTextEquals(composeRule.activity.getString(R.string.delete_account_not_available))
    node(C.Tag.delete_account_keep).performClick()
    node(C.Tag.profile_name).assertTextEquals("Alex")
  }

  @Test
  fun theUserCannotLeaveWhileDeletingNorAfterTheAccountIsGone() {
    val shown = mutableStateOf(state.copy(working = true))
    var leaves = 0
    var confirmations = 0
    composeRule.setContent {
      RoamigoTheme {
        DeleteAccountScreen(shown.value, { confirmations++ }, onKeepClick = { leaves++ })
      }
    }
    composeRule.onNodeWithText("Deleting your account…").assertIsDisplayed()
    node(C.Tag.delete_account_progress).assertExists()
    node(C.Tag.delete_account_delete).assertIsNotEnabled()
    node(C.Tag.delete_account_keep).assertIsNotEnabled()
    node(C.Tag.delete_account_close).assertIsNotEnabled()
    composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    composeRule.runOnIdle { assertEquals(false, composeRule.activity.isFinishing) }

    composeRule.runOnIdle { shown.value = state.copy(working = true, accountDeleted = true) }
    composeRule.onNodeWithText("Signing out…").assertIsDisplayed()

    composeRule.runOnIdle {
      shown.value =
          DeleteAccountUiState(
              email = null,
              accountDeleted = true,
              errorMessageRes = R.string.delete_account_sign_out_failed,
          )
    }
    node(C.Tag.delete_account_keep).assertDoesNotExist()
    composeRule.onNodeWithText("Finish signing out").performClick()
    // The account is gone, so there is nothing left to confirm.
    node(C.Tag.delete_account_confirm).assertDoesNotExist()
    composeRule.runOnIdle {
      assertEquals(1, confirmations)
      assertEquals(0, leaves)
    }
  }

  @Test
  @Config(qualifiers = "w320dp-h480dp")
  fun smallPortraitKeepsBothActionsReachable() = assertReachable()

  @Test
  @Config(qualifiers = "w480dp-h320dp-land")
  fun smallLandscapeKeepsBothActionsReachable() = assertReachable()

  private fun assertReachable() {
    composeRule.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
        RoamigoTheme {
          DeleteAccountScreen(
              state.copy(errorMessageRes = R.string.delete_account_offline),
              {},
              {},
          )
        }
      }
    }
    node(C.Tag.delete_account_delete).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    node(C.Tag.delete_account_keep).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    node(C.Tag.delete_account_error).assertIsDisplayed()
    composeRule
        .onNodeWithText("This can’t be undone", substring = true)
        .performScrollTo()
        .assertIsDisplayed()
  }

  private companion object {
    const val WELCOME = "welcome_stand_in"
  }
}
