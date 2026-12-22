package com.swent.roamigo.model

import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class SnapshotFlowTest {
  private val registration = mock(ListenerRegistration::class.java)
  private var listener: EventListener<String>? = null

  private val flow =
      snapshotFlow<String>("Missing snapshot") {
        listener = it
        registration
      }

  @Test
  fun registersOnlyOnCollectionAndEmitsSnapshots() =
      runTest(UnconfinedTestDispatcher()) {
        assertEquals(null, listener)
        val received = mutableListOf<String>()
        val job = launch { flow.toList(received) }
        listener!!.onEvent("one", null)
        listener!!.onEvent("two", null)
        assertEquals(listOf("one", "two"), received)
        verify(registration, never()).remove()
        job.cancel()
        verify(registration).remove()
      }

  @Test
  fun listenerErrorClosesFlowWithThatErrorAndRemovesRegistration() =
      runTest(UnconfinedTestDispatcher()) {
        val error =
            FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        var failure: Throwable? = null
        val job = launch { failure = runCatching { flow.first() }.exceptionOrNull() }
        listener!!.onEvent(null, error)
        job.join()
        assertSame(error, failure)
        verify(registration).remove()
      }

  @Test
  fun missingSnapshotClosesFlowWithConfiguredMessage() =
      runTest(UnconfinedTestDispatcher()) {
        var failure: Throwable? = null
        val job = launch { failure = runCatching { flow.first() }.exceptionOrNull() }
        listener!!.onEvent(null, null)
        job.join()
        assertTrue(failure is IllegalArgumentException)
        assertEquals("Missing snapshot", failure!!.message)
        verify(registration).remove()
      }
}
