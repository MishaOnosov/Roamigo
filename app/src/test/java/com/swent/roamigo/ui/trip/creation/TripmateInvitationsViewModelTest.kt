// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation

import androidx.lifecycle.SavedStateHandle
import com.swent.roamigo.model.trip.inviting.FakeTripInvitationService
import com.swent.roamigo.model.trip.inviting.InvitationException
import com.swent.roamigo.model.trip.inviting.OutgoingTripInvitation
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripmateInvitationsViewModelTest {
  private val sam = Tripmate("sam", "Sam")
  private val mia = Tripmate("mia", "Mia")
  private val delegate = FakeTripInvitationService()
  private val failures = mutableMapOf<String, Exception>()
  private val service =
      object : TripInvitationService by delegate {
        override suspend fun sendDirectInvitation(
            tripId: String,
            inviteeUserId: String,
        ): OutgoingTripInvitation {
          failures[inviteeUserId]?.let { throw it }
          return delegate.sendDirectInvitation(tripId, inviteeUserId)
        }
      }

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  private fun handle(vararg tripmates: Tripmate) =
      SavedStateHandle().apply { saveTripmates(tripmates.toList()) }

  @Test
  fun everyChosenFriendIsInvitedToTheTrip() {
    val handle = handle(sam, mia)
    val viewModel = TripmateInvitationsViewModel("trip", service, handle)

    assertEquals(listOf("trip" to "sam", "trip" to "mia"), delegate.directSentFor)
    assertEquals(listOf(sam, mia), viewModel.uiState.value.invited)
    assertTrue(viewModel.uiState.value.waiting.isEmpty())
    assertFalse(viewModel.uiState.value.isSending)
    assertTrue(handle.readTripmates().isEmpty())
  }

  @Test
  fun aFailureKeepsOnlyThatFriendAndARetryInvitesOnlyThem() {
    failures["sam"] = InvitationException.Unavailable()
    val viewModel = TripmateInvitationsViewModel("trip", service, handle(sam, mia))
    assertEquals(listOf(sam), viewModel.uiState.value.waiting)
    assertEquals(listOf(mia), viewModel.uiState.value.invited)

    failures.clear()
    viewModel.send()

    assertTrue(viewModel.uiState.value.waiting.isEmpty())
    assertEquals(listOf("trip" to "mia", "trip" to "sam"), delegate.directSentFor)
  }

  @Test
  fun afterProcessDeathOnlyFriendsStillWaitingAreInvitedAgain() {
    failures["sam"] = InvitationException.Unavailable()
    val handle = handle(sam, mia)
    TripmateInvitationsViewModel("trip", service, handle)
    val restored = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
    failures.clear()
    delegate.directSentFor.clear()

    TripmateInvitationsViewModel("trip", service, restored)

    assertEquals(listOf("trip" to "sam"), delegate.directSentFor)
  }

  @Test
  fun aFriendWhoAlreadyJoinedNeedsNoInvitation() {
    failures["sam"] = InvitationException.Conflict()
    val viewModel = TripmateInvitationsViewModel("trip", service, handle(sam))
    assertTrue(viewModel.uiState.value.waiting.isEmpty())
  }

  @Test
  fun aCancelledTaskIsReportedAsAFailure() {
    failures["sam"] = CancellationException("task")
    val viewModel = TripmateInvitationsViewModel("trip", service, handle(sam))
    assertEquals(listOf(sam), viewModel.uiState.value.waiting)
    assertFalse(viewModel.uiState.value.isSending)
  }

  @Test
  fun aSecondRetryDoesNotStartWhileSending() {
    val gate = CompletableDeferred<Unit>()
    delegate.gate = gate
    val viewModel = TripmateInvitationsViewModel("trip", service, handle(sam))
    assertTrue(viewModel.uiState.value.isSending)

    viewModel.send()
    gate.complete(Unit)

    assertEquals(listOf("trip" to "sam"), delegate.directSentFor)
    assertEquals(listOf(sam), viewModel.uiState.value.invited)
  }

  @Test
  fun nobodyChosenSendsNothing() {
    val viewModel = TripmateInvitationsViewModel("trip", service, SavedStateHandle())
    assertEquals(TripmateInvitationsUiState(), viewModel.uiState.value)
    assertTrue(delegate.directSentFor.isEmpty())
  }
}
