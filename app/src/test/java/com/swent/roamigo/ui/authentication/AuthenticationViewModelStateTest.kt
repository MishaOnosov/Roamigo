// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.FakeAuthRepository
import com.swent.roamigo.model.authentication.FakeCredentialManager
import kotlinx.coroutines.CancellationException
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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthenticationViewModelStateTest {
  private val dispatcher = StandardTestDispatcher()
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val user = AuthenticatedUser("test-user", "Test User", null, null)
  private val repository = FakeAuthRepository(user)
  private val manager = FakeCredentialManager(context)

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun credentialFailuresStopLoadingAndClearFeedbackOnRetry() =
      runTest(dispatcher) {
        listOf(
                GetCredentialCancellationException() to AuthenticationError.SIGN_IN_CANCELLED,
                NoCredentialException() to AuthenticationError.NO_CREDENTIALS,
                GetCredentialUnknownException("Technical details") to
                    AuthenticationError.CREDENTIALS_FAILED,
                IllegalStateException("Technical details") to AuthenticationError.SIGN_IN_FAILED,
            )
            .forEach { (failure, message) ->
              val viewModel = AuthenticationViewModel(FakeAuthRepository(user))
              manager.failure = failure
              viewModel.signIn(context, manager)
              advanceUntilIdle()
              assertEquals(
                  AuthenticationUiState(error = message),
                  viewModel.uiState.value,
              )

              manager.failure = null
              manager.pendingResponse = CompletableDeferred()
              viewModel.signIn(context, manager)
              assertEquals(AuthenticationUiState(isLoading = true), viewModel.uiState.value)
              advanceUntilIdle()
              manager.pendingResponse!!.complete(manager.response)
              advanceUntilIdle()
              assertEquals(AuthenticationUiState(user = user), viewModel.uiState.value)
              manager.pendingResponse = null
            }
      }

  @Test
  fun repositoryFailuresSelectMessagesAndClearFeedbackOnRetry() =
      runTest(dispatcher) {
        val cause = IllegalStateException("Technical details")
        listOf(
                AuthException.Network(cause) to AuthenticationError.NETWORK,
                AuthException.InvalidCredential(cause) to AuthenticationError.INVALID_CREDENTIAL,
                AuthException.Unknown(cause) to AuthenticationError.SIGN_IN_FAILED,
                cause to AuthenticationError.SIGN_IN_FAILED,
            )
            .forEach { (failure, message) ->
              val failingRepository = FakeAuthRepository(user).apply { this.failure = failure }
              val viewModel = AuthenticationViewModel(failingRepository)
              viewModel.signIn(context, manager)
              advanceUntilIdle()
              assertEquals(
                  AuthenticationUiState(error = message),
                  viewModel.uiState.value,
              )

              failingRepository.failure = null
              manager.pendingResponse = CompletableDeferred()
              viewModel.signIn(context, manager)
              assertEquals(AuthenticationUiState(isLoading = true), viewModel.uiState.value)
              advanceUntilIdle()
              manager.pendingResponse!!.complete(manager.response)
              advanceUntilIdle()
              assertEquals(AuthenticationUiState(user = user), viewModel.uiState.value)
              manager.pendingResponse = null
            }
      }

  @Test
  fun coroutineCancellationFromEitherSourceDoesNotShowAnError() =
      runTest(dispatcher) {
        val viewModel = AuthenticationViewModel(repository)
        manager.failure = CancellationException()
        viewModel.signIn(context, manager)
        advanceUntilIdle()
        assertEquals(AuthenticationUiState(), viewModel.uiState.value)

        manager.failure = null
        repository.failure = CancellationException()
        viewModel.signIn(context, manager)
        advanceUntilIdle()
        assertEquals(AuthenticationUiState(), viewModel.uiState.value)
      }

  @Test
  fun duplicateRequestsAreIgnoredWhileLoadingAndAfterSuccess() =
      runTest(dispatcher) {
        manager.pendingResponse = CompletableDeferred()
        val viewModel = AuthenticationViewModel(repository)
        viewModel.signIn(context, manager)
        viewModel.signIn(context, manager)
        advanceUntilIdle()
        assertEquals(1, manager.requests)
        assertEquals(AuthenticationUiState(isLoading = true), viewModel.uiState.value)
        manager.pendingResponse!!.complete(manager.response)
        advanceUntilIdle()
        viewModel.signIn(context, manager)
        advanceUntilIdle()
        assertEquals(1, manager.requests)
        assertEquals(AuthenticationUiState(user = user), viewModel.uiState.value)
      }
}
