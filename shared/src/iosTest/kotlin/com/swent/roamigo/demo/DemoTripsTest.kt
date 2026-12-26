// AI assistance was used for implementation support.
package com.swent.roamigo.demo

import com.swent.roamigo.model.friends.FriendRepositoryException
import com.swent.roamigo.model.time.ZonedClock
import com.swent.roamigo.model.time.moment
import com.swent.roamigo.model.trip.activity.toDraft
import com.swent.roamigo.ui.trips.selectMainTrip
import com.swent.roamigo.ui.trips.selectNextActivity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DemoTripsTest {

  @Test
  fun theSampleDataGivesTripsHomeAMainTripWithSomethingNext() = runTest {
    val trips = DemoTripRepository(DemoTripStore())
    val now = ZonedClock.systemDefaultZone().moment()

    assertEquals(DEMO_TRIP_ID, selectMainTrip(trips.getTrips(), now)?.uid)
    assertNotNull(selectNextActivity(trips.getActivitiesForTrip(DEMO_TRIP_ID), now))
  }

  @Test
  fun anEditedActivityIsSeenByTheTripRepository() = runTest {
    val store = DemoTripStore()
    val activities = DemoActivityRepository(store)
    val first = activities.observeActivities(DEMO_TRIP_ID).first().first()

    activities.updateActivity(DEMO_TRIP_ID, first.uid, first.toDraft().copy(name = "Changed"))

    val names = DemoTripRepository(store).getActivitiesForTrip(DEMO_TRIP_ID).map { it.name }
    assertTrue("Changed" in names)
  }

  @Test
  fun acceptingTheSampleRequestAddsAFriendAndASecondAnswerConflicts() = runTest {
    val friends = DemoFriendRepository()
    val request = friends.observeIncomingRequests().first().single()

    friends.acceptFriendRequest(request.senderUserId, request.uid)

    assertEquals(3, friends.countFriends())
    assertFailsWith<FriendRepositoryException.Conflict> {
      friends.declineFriendRequest(request.senderUserId, request.uid)
    }
  }
}
