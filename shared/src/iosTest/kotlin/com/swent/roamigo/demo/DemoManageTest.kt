// AI assistance was used for implementation support.
package com.swent.roamigo.demo

import com.swent.roamigo.model.country.VisitedCountryRepository
import com.swent.roamigo.model.trip.TripDeletionException
import com.swent.roamigo.model.trip.inviting.InvitationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DemoManageTest {
  private val store = DemoTripStore()
  private val trips = DemoTripRepository(store)
  private val invitations = DemoInvitationService(store)

  private suspend fun tripIds() = trips.getTrips().map { it.uid }

  @Test
  fun theSampleCodeAndInvitationEachAddATrip() = runTest {
    assertFalse(invitations.preview(DEMO_JOIN_TOKEN).alreadyMember)

    val porto = invitations.accept(DEMO_JOIN_TOKEN)
    val barcelona = invitations.acceptDirectInvitation(DEMO_INVITATION)

    assertTrue(porto in tripIds() && barcelona in tripIds())
    assertTrue(invitations.listIncomingInvitations().isEmpty())
    trips.leaveTrip(porto)
    assertFalse(porto in tripIds())
    assertEquals(porto, invitations.accept(DEMO_JOIN_TOKEN))
  }

  @Test
  fun anOrganiserInvitesRemovesAndStopsTheLink() = runTest {
    val link = invitations.createLink(DEMO_TRIP_ID)
    assertEquals(link.token, invitations.createLink(DEMO_TRIP_ID).token)

    invitations.removeMember(DEMO_TRIP_ID, "demo-friend")
    val sent = invitations.sendDirectInvitation(DEMO_TRIP_ID, "demo-friend")
    assertEquals(listOf(sent), invitations.listSentInvitations(DEMO_TRIP_ID))
    assertFailsWith<InvitationException.Conflict> {
      invitations.sendDirectInvitation(DEMO_TRIP_ID, "demo-friend-2")
    }

    invitations.revokeLinks(DEMO_TRIP_ID)
    assertFailsWith<InvitationException.Invalid> { invitations.preview(link.token) }
  }

  @Test
  fun onlyTheOrganiserDeletesATrip() = runTest {
    val deletions = DemoStoreTripDeletionService(store)
    invitations.accept(DEMO_JOIN_TOKEN)

    assertFailsWith<TripDeletionException.NotAllowed> { deletions.deleteTrip("demo-porto") }
    deletions.deleteTrip(DEMO_TRIP_ID)

    assertFalse(DEMO_TRIP_ID in tripIds())
  }

  @Test
  fun thePastSampleTripsFillTheExploredWorld() = runTest {
    store.addPastTrips()
    store.addPastTrips()

    val counts = VisitedCountryRepository(trips, { it.countryCode }).visitCounts()

    assertEquals(mapOf("IT" to 1, "ES" to 1, "NL" to 1), counts)
  }
}
