// AI assistance was used for implementation support.
package com.swent.roamigo.model.authentication

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.HttpsCallableReference
import com.google.firebase.functions.HttpsCallableResult
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class AccountDeletionServiceTest {
  private val callable = mock(HttpsCallableReference::class.java)
  private val functions =
      mock(FirebaseFunctions::class.java).also {
        val unlimited = mock(HttpsCallableReference::class.java)
        `when`(it.getHttpsCallable("deleteAccount")).thenReturn(unlimited)
        `when`(unlimited.withTimeout(9, TimeUnit.MINUTES)).thenReturn(callable)
      }
  private val service = AccountDeletionServiceFunctions { functions }

  private suspend fun failureOf(answer: Task<HttpsCallableResult>): Throwable? {
    `when`(callable.call()).thenReturn(answer)
    return runCatching { service.deleteAccount() }.exceptionOrNull()
  }

  private fun refusal(code: FirebaseFunctionsException.Code, cause: Throwable? = null) =
      mock(FirebaseFunctionsException::class.java).also {
        `when`(it.code).thenReturn(code)
        `when`(it.cause).thenReturn(cause)
      }

  @Test
  fun `deleting sends no user ID and waits as long as the function may run`() = runTest {
    assertNull(failureOf(Tasks.forResult(mock(HttpsCallableResult::class.java))))

    verify(callable).call()
  }

  @Test
  fun `refusals and failures say what they mean for the account`() = runTest {
    val expected =
        mapOf(
            FirebaseFunctionsException.Code.FAILED_PRECONDITION to
                AccountDeletionException.RecentSignInRequired::class,
            FirebaseFunctionsException.Code.UNAUTHENTICATED to
                AccountDeletionException.RecentSignInRequired::class,
            FirebaseFunctionsException.Code.NOT_FOUND to
                AccountDeletionException.NotAvailable::class,
            FirebaseFunctionsException.Code.INTERNAL to AccountDeletionException.Interrupted::class,
            FirebaseFunctionsException.Code.DEADLINE_EXCEEDED to
                AccountDeletionException.Interrupted::class,
        )
    expected.forEach { (code, type) ->
      val refusal = refusal(code)
      val error = failureOf(Tasks.forException(refusal))
      assertEquals(type, error?.let { it::class })
      assertSame(refusal, error?.cause)
    }
  }

  @Test
  fun `only a request that never left counts as offline`() = runTest {
    listOf(UnknownHostException(), ConnectException()).forEach {
      val error =
          failureOf(Tasks.forException(refusal(FirebaseFunctionsException.Code.INTERNAL, it)))
      assertTrue(error is AccountDeletionException.Offline)
    }
    listOf(SocketTimeoutException(), IOException("reset")).forEach {
      assertTrue(failureOf(Tasks.forException(it)) is AccountDeletionException.Interrupted)
    }
  }

  @Test
  fun `a session whose account is already gone counts as deleted`() = runTest {
    val gone = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "gone")
    assertNull(failureOf(Tasks.forException(gone)))
    assertNull(failureOf(Tasks.forException(IllegalStateException(gone))))

    val disabled = FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "disabled")
    assertTrue(failureOf(Tasks.forException(disabled)) is AccountDeletionException.Interrupted)
  }

  @Test
  fun `a cancelled call propagates the cancellation`() = runTest {
    assertTrue(failureOf(Tasks.forCanceled()) is CancellationException)
  }
}
