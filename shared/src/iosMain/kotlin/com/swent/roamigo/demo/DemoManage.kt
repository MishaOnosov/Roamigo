// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.toFirebaseTimestamp
import com.swent.roamigo.model.trip.MAX_GROUP_TRAVELER_COUNT
import com.swent.roamigo.model.trip.TravelMode
import com.swent.roamigo.model.trip.Trip
import com.swent.roamigo.model.trip.TripDeletionException
import com.swent.roamigo.model.trip.TripDeletionService
import com.swent.roamigo.model.trip.TripStatus
import com.swent.roamigo.model.trip.inviting.DirectInvitationKey
import com.swent.roamigo.model.trip.inviting.IncomingTripInvitation
import com.swent.roamigo.model.trip.inviting.InvitationException
import com.swent.roamigo.model.trip.inviting.InvitationLink
import com.swent.roamigo.model.trip.inviting.InvitationPreview
import com.swent.roamigo.model.trip.inviting.OutgoingTripInvitation
import com.swent.roamigo.model.trip.inviting.TripInvitationService
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.flow.update

/** The code of the sample link to a trip the demo user is not on yet. */
const val DEMO_JOIN_TOKEN = "roamigo-demo-porto-2026"

/** The invitation from a friend that the demo user can accept or decline. */
val DEMO_INVITATION = DirectInvitationKey("demo-invitation", "demo-invitation-request")

private val Porto = TripLocation(41.1579, -8.6291, "Porto", "PT")
private val Barcelona = TripLocation(41.3874, 2.1686, "Barcelona", "ES")
private val Amsterdam = TripLocation(52.3676, 4.9041, "Amsterdam", "NL")

private fun sampleTrip(
    id: String,
    name: String,
    city: TripLocation,
    start: Instant,
    end: Instant,
    ownerId: String,
    memberIds: List<String>,
) =
    Trip(
        uid = id,
        name = name,
        description = null,
        destinations = listOf(city),
        startDate = start.toFirebaseTimestamp(),
        endDate = end.toFirebaseTimestamp(),
        flexibleDates = false,
        travelMode = TravelMode.GROUP,
        travelerCount = memberIds.size,
        ownerId = ownerId,
        memberIds = memberIds,
        status = TripStatus.PLANNED,
        createdAt = (start - 30.days).toFirebaseTimestamp(),
    )

/**
 * Adds trips that are over, for the history and the explored world. Adding twice changes nothing.
 */
fun DemoTripStore.addPastTrips(now: Instant = Clock.System.now()) {
  val everyone = listOf(DemoUser.uid, "demo-friend", "demo-friend-2")
  val past =
      listOf(
          sampleTrip(
              "demo-past-barcelona",
              "Barcelona weekend",
              Barcelona,
              now - 200.days,
              now - 197.days,
              DemoUser.uid,
              everyone,
          ),
          sampleTrip(
              "demo-past-amsterdam",
              "Amsterdam canals",
              Amsterdam,
              now - 420.days,
              now - 416.days,
              "demo-friend",
              listOf("demo-friend", DemoUser.uid),
          ),
      )
  trips.update { all -> all + past.filter { trip -> all.none { it.uid == trip.uid } } }
}

/** Deletes trips of [store] for good; only their organiser may. */
class DemoStoreTripDeletionService(private val store: DemoTripStore) : TripDeletionService {
  override suspend fun deleteTrip(tripId: String) {
    val trip = store.trips.value.firstOrNull { it.uid == tripId } ?: return
    if (trip.ownerId != DemoUser.uid) throw TripDeletionException.NotAllowed()
    store.trips.update { all -> all.filterNot { it.uid == tripId } }
  }
}

/**
 * Invitation links and direct invitations over the trips of [store], held in memory. It starts with
 * one invitation from a friend and one link, [DEMO_JOIN_TOKEN], each to a trip the demo user can
 * join.
 */
class DemoInvitationService(
    private val store: DemoTripStore,
    private val now: Instant = Clock.System.now(),
) : TripInvitationService {
  /** The trips of other people, listed among the trips of [store] only once joined. */
  private val elsewhere =
      listOf(
              sampleTrip(
                  "demo-porto",
                  "Porto with Alex",
                  Porto,
                  now + 20.days,
                  now + 24.days,
                  "demo-friend",
                  listOf("demo-friend"),
              ),
              sampleTrip(
                  "demo-barcelona",
                  "Barcelona long weekend",
                  Barcelona,
                  now + 60.days,
                  now + 63.days,
                  "demo-friend",
                  listOf("demo-friend", "demo-friend-2"),
              ),
          )
          .associateBy { it.uid }

  private val links = mutableMapOf(DEMO_JOIN_TOKEN to "demo-porto")
  private val sent = mutableListOf<OutgoingTripInvitation>()
  private var incoming =
      listOf(
          IncomingTripInvitation(
              DEMO_INVITATION,
              "demo-barcelona",
              "Barcelona long weekend",
              "demo-friend",
              "Alex Martin",
              now + 7.days,
          )
      )
  private var requests = 0

  override suspend fun createLink(tripId: String): InvitationLink {
    organised(tripId)
    val token =
        links.entries.firstOrNull { it.value == tripId }?.key
            ?: newToken().also { links[it] = tripId }
    return InvitationLink(token, now + 7.days)
  }

  override suspend fun preview(token: String): InvitationPreview {
    val trip = links[token]?.let(::find) ?: throw InvitationException.Invalid()
    return InvitationPreview(
        trip.uid,
        trip.name,
        if (trip.ownerId == DemoUser.uid) DemoUser.displayName else "Alex Martin",
        DemoUser.uid in trip.memberIds,
    )
  }

  override suspend fun accept(token: String): String =
      join(links[token] ?: throw InvitationException.Invalid())

  override suspend fun revokeLinks(tripId: String) {
    organised(tripId)
    links.entries.removeAll { it.value == tripId }
  }

  override suspend fun removeMember(tripId: String, memberId: String) {
    val trip = organised(tripId)
    if (memberId == trip.ownerId) throw InvitationException.Conflict()
    store.trips.update { all ->
      all.map { if (it.uid == tripId) it.copy(memberIds = it.memberIds - memberId) else it }
    }
  }

  override suspend fun sendDirectInvitation(
      tripId: String,
      inviteeUserId: String,
  ): OutgoingTripInvitation {
    val trip = organised(tripId)
    if (inviteeUserId == DemoUser.uid) throw InvitationException.Invalid()
    if (inviteeUserId in trip.memberIds) throw InvitationException.Conflict()
    sent
        .firstOrNull { it.tripId == tripId && it.inviteeUserId == inviteeUserId }
        ?.let {
          return it
        }
    val invitation =
        OutgoingTripInvitation(
            DirectInvitationKey("demo-sent-$tripId-$inviteeUserId", "demo-send-${++requests}"),
            tripId,
            inviteeUserId,
            now + 7.days,
        )
    sent += invitation
    return invitation
  }

  override suspend fun listIncomingInvitations(): List<IncomingTripInvitation> = incoming

  override suspend fun listSentInvitations(tripId: String): List<OutgoingTripInvitation> {
    organised(tripId)
    return sent.filter { it.tripId == tripId }
  }

  override suspend fun acceptDirectInvitation(key: DirectInvitationKey): String {
    val invitation = incoming.firstOrNull { it.key == key } ?: throw InvitationException.Invalid()
    val tripId = join(invitation.tripId)
    incoming = incoming - invitation
    return tripId
  }

  override suspend fun declineDirectInvitation(key: DirectInvitationKey) {
    incoming = incoming.filterNot { it.key == key }
  }

  override suspend fun revokeDirectInvitation(key: DirectInvitationKey) {
    sent.removeAll { it.key == key }
  }

  private fun find(tripId: String): Trip? =
      store.trips.value.firstOrNull { it.uid == tripId } ?: elsewhere[tripId]

  private fun organised(tripId: String): Trip =
      find(tripId)?.takeIf { it.ownerId == DemoUser.uid } ?: throw InvitationException.NotAllowed()

  private fun join(tripId: String): String {
    val trip = find(tripId) ?: throw InvitationException.Invalid()
    if (DemoUser.uid in trip.memberIds) return tripId
    if (trip.memberIds.size >= MAX_GROUP_TRAVELER_COUNT) throw InvitationException.Full()
    val joined = trip.copy(memberIds = trip.memberIds + DemoUser.uid)
    store.trips.update { all -> all.filterNot { it.uid == tripId } + joined }
    return tripId
  }

  // 22 characters, as long as the tokens of the real function.
  private fun newToken(): String {
    val alphabet = ('a'..'z') + ('A'..'Z') + ('0'..'9')
    return buildString { repeat(22) { append(alphabet.random(Random)) } }
  }
}
