// AI assistance was used for implementation support.
package com.swent.roamigo.ui.profile

import android.os.Bundle
import androidx.credentials.Credential
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.swent.roamigo.R
import com.swent.roamigo.model.authentication.AccountDeletionException
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAccountDeletionService
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.connectivity.FakeConnectivityRepository
import com.swent.roamigo.model.location.FakeLocationRepository
import com.swent.roamigo.model.location.LocationSharingException
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val alex = AuthenticatedUser("alex", "Alex", "alex@example.com", null)
  private val auth = FakeAuthRepository(alex, initiallySignedIn = true)
  private val connectivity = FakeConnectivityRepository()
  private val locations = FakeLocationRepository()
  private val events = mutableListOf<String>()
  private var credentialRequests = 0
  private var credentialFailure: Exception? = null
  private val requestCredential: suspend () -> Credential = {
    credentialRequests++
    credentialFailure?.let { throw it }
    CustomCredential("google", Bundle())
  }

  @Before fun setUp() = Dispatchers.setMain(dispatcher)

  @After fun tearDown() = Dispatchers.resetMain()

  private fun viewModel(service: FakeAccountDeletionService) =
      DeleteAccountViewModel(auth, service, connectivity, locations) {
        events += "session ended after ${service.requests} request(s)"
        auth.signOut()
      }

  /** Confirms once and checks that a failure with [message] left the device signed in. */
  private fun assertFails(service: FakeAccountDeletionService, message: Int) =
      runTest(dispatcher) {
        val viewModel = viewModel(service)
        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()

        assertEquals(
            DeleteAccountUiState("alex@example.com", errorMessageRes = message),
            viewModel.uiState.value,
        )
        assertEquals("alex", auth.getCurrentUser()?.uid)
        assertEquals(0, locations.stopAllSharingCalls)
        assertTrue(events.isEmpty())
      }

  @Test
  fun `the session ends only after the server deleted the account`() =
      runTest(dispatcher) {
        val service = FakeAccountDeletionService().apply { gate = CompletableDeferred() }
        val viewModel = viewModel(service)

        viewModel.deleteAccount(requestCredential)
        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.working)
        assertEquals("alex", auth.getCurrentUser()?.uid)
        assertEquals(0, locations.stopAllSharingCalls)

        service.gate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(
            DeleteAccountUiState("alex@example.com", accountDeleted = true, signedOut = true),
            viewModel.uiState.value,
        )
        assertEquals(1, service.requests)
        assertEquals(1, locations.stopAllSharingCalls)
        assertEquals(listOf("session ended after 1 request(s)"), events)
        assertNull(auth.getCurrentUser())
        assertEquals(0, credentialRequests)

        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()
        assertEquals(1, service.requests)
      }

  @Test
  fun `without a connection nothing is sent`() {
    connectivity.online.value = false
    val service = FakeAccountDeletionService()
    assertFails(service, R.string.delete_account_offline)
    assertEquals(0, service.requests)
  }

  @Test
  fun `each failure of the server has its own message`() {
    assertFails(
        FakeAccountDeletionService(AccountDeletionException.Offline()),
        R.string.delete_account_offline,
    )
    assertFails(
        FakeAccountDeletionService(AccountDeletionException.NotAvailable()),
        R.string.delete_account_not_available,
    )
    assertFails(
        FakeAccountDeletionService(AccountDeletionException.Interrupted()),
        R.string.delete_account_failed,
    )
  }

  @Test
  fun `an interrupted deletion can be repeated`() =
      runTest(dispatcher) {
        val service = FakeAccountDeletionService(AccountDeletionException.Interrupted())
        val viewModel = viewModel(service)
        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.accountDeleted)

        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.signedOut)
        assertNull(viewModel.uiState.value.errorMessageRes)
        assertEquals(2, service.requests)
      }

  @Test
  fun `an old sign-in is renewed once and the deletion repeated`() =
      runTest(dispatcher) {
        val service = FakeAccountDeletionService(AccountDeletionException.RecentSignInRequired())
        val viewModel = viewModel(service)

        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.signedOut)
        assertEquals(1, auth.reauthentications)
        assertEquals(2, service.requests)
      }

  @Test
  fun `a server that keeps asking for a sign-in does not loop`() {
    assertFails(
        FakeAccountDeletionService(
            AccountDeletionException.RecentSignInRequired(),
            AccountDeletionException.RecentSignInRequired(),
        ),
        R.string.delete_account_sign_in_failed,
    )
    assertEquals(1, credentialRequests)
  }

  @Test
  fun `a sign-in that is not renewed deletes nothing`() {
    fun assertNotRenewed(message: Int) {
      val service = FakeAccountDeletionService(AccountDeletionException.RecentSignInRequired())
      assertFails(service, message)
      assertEquals(1, service.requests)
    }

    credentialFailure = GetCredentialCancellationException()
    assertNotRenewed(R.string.delete_account_sign_in_cancelled)
    credentialFailure = NoCredentialException()
    assertNotRenewed(R.string.delete_account_sign_in_failed)
    credentialFailure = null
    auth.reauthenticationFailure = AuthException.DifferentAccount()
    assertNotRenewed(R.string.delete_account_wrong_account)
    auth.reauthenticationFailure = AuthException.Network(IOException())
    assertNotRenewed(R.string.delete_account_offline)
    auth.reauthenticationFailure = AuthException.Unknown()
    assertNotRenewed(R.string.delete_account_sign_in_failed)
  }

  @Test
  fun `another account that signed in meanwhile is not deleted`() =
      runTest(dispatcher) {
        val service = FakeAccountDeletionService()
        val viewModel = viewModel(service)
        auth.setCurrentAccount(AuthenticatedUser("sam", "Sam", null, null))

        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()

        assertEquals(0, service.requests)
        assertEquals(
            R.string.delete_account_session_changed,
            viewModel.uiState.value.errorMessageRes,
        )
      }

  @Test
  fun `a failed sign-out is finished without deleting again`() =
      runTest(dispatcher) {
        val service = FakeAccountDeletionService()
        val viewModel = viewModel(service)
        locations.stopAllSharingError = LocationSharingException("no longer a member")
        auth.signOutFailure = IllegalStateException("cache in use")

        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()
        assertEquals(
            DeleteAccountUiState(
                "alex@example.com",
                accountDeleted = true,
                errorMessageRes = R.string.delete_account_sign_out_failed,
            ),
            viewModel.uiState.value,
        )

        auth.signOutFailure = null
        connectivity.online.value = false
        viewModel.deleteAccount(requestCredential)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.signedOut)
        assertEquals(1, service.requests)
      }
}
