// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.friends.FriendRepository
import com.swent.roamigo.model.friends.FriendRepositoryException
import com.swent.roamigo.model.friends.FriendRequest
import com.swent.roamigo.model.friends.FriendRequestStatus
import com.swent.roamigo.model.friends.Friendship
import com.swent.roamigo.model.friends.otherUserId
import com.swent.roamigo.model.notification.Notification
import com.swent.roamigo.model.notification.NotificationEvent
import com.swent.roamigo.model.notification.NotificationRepository
import com.swent.roamigo.model.users.User
import com.swent.roamigo.model.users.UserRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private val DemoUsers =
    listOf(
        User(DemoUser.uid, "Demo Traveller", null),
        User("demo-friend", "Alex Martin", null),
        User("demo-friend-2", "Sam Keller", null),
        User("demo-stranger", "Noa Rossi", null),
    )

/** The sample people; the current one is [DemoUser]. */
class DemoUserRepository : UserRepository {
  override suspend fun getCurrentUser(): User = DemoUsers.first()

  override suspend fun getUsers(userIds: Set<String>): List<User> = DemoUsers.filter {
    it.uid in userIds
  }

  override suspend fun searchUsers(query: String): List<User> = DemoUsers.filter {
    it.uid != DemoUser.uid && it.displayName.contains(query.trim(), ignoreCase = true)
  }

  override suspend fun publishCurrentUser() = Unit
}

/** Two friends and one incoming request of [DemoUser], held in memory. */
class DemoFriendRepository : FriendRepository {
  private val requests =
      MutableStateFlow(
          listOf(
              request("demo-request-1", "demo-friend", FriendRequestStatus.ACCEPTED),
              request("demo-request-2", "demo-friend-2", FriendRequestStatus.ACCEPTED),
              request("demo-request-3", "demo-stranger", FriendRequestStatus.PENDING),
          )
      )

  private var sent = 0

  override suspend fun getFriends(): List<Friendship> = friendships(requests.value)

  override fun observeFriends(): Flow<List<Friendship>> = requests.map(::friendships)

  override fun observeIncomingRequests(): Flow<List<FriendRequest>> = requests.map { all ->
    all.filter { it.isPending && it.recipientUserId == DemoUser.uid }
  }

  override fun observeOutgoingRequests(): Flow<List<FriendRequest>> = requests.map { all ->
    all.filter { it.isPending && it.senderUserId == DemoUser.uid }
  }

  override suspend fun sendFriendRequest(otherUserId: String): FriendRequest {
    val existing =
        requests.value.firstOrNull {
          it.status != FriendRequestStatus.DECLINED && it.other == otherUserId
        }
    if (existing != null) {
      if (existing.isPending && existing.recipientUserId == DemoUser.uid) {
        acceptFriendRequest(otherUserId, existing.uid)
        return requests.value.first { it.uid == existing.uid }
      }
      return existing
    }
    val request =
        FriendRequest(
            uid = "demo-sent-${++sent}",
            senderUserId = DemoUser.uid,
            recipientUserId = otherUserId,
            status = FriendRequestStatus.PENDING,
            createdAt = Clock.System.now(),
        )
    requests.update { it + request }
    return request
  }

  override suspend fun acceptFriendRequest(otherUserId: String, requestId: String): Friendship {
    answer(otherUserId, requestId, FriendRequestStatus.ACCEPTED)
    return friendships(requests.value).first { it.uid == requestId }
  }

  override suspend fun declineFriendRequest(otherUserId: String, requestId: String) =
      answer(otherUserId, requestId, FriendRequestStatus.DECLINED)

  override suspend fun cancelFriendRequest(otherUserId: String, requestId: String) {
    val request = find(otherUserId, requestId) ?: return
    if (!request.isPending || request.senderUserId != DemoUser.uid) {
      throw FriendRepositoryException.Conflict()
    }
    requests.update { it - request }
  }

  override suspend fun removeFriend(otherUserId: String, friendshipId: String) {
    val current =
        requests.value.firstOrNull {
          it.status != FriendRequestStatus.DECLINED && it.other == otherUserId
        } ?: return
    if (current.uid != friendshipId || current.status != FriendRequestStatus.ACCEPTED) {
      throw FriendRepositoryException.Conflict()
    }
    requests.update { it - current }
  }

  private fun answer(otherUserId: String, requestId: String, answer: FriendRequestStatus) {
    val request = find(otherUserId, requestId)
    if (request?.status == answer && request.recipientUserId == DemoUser.uid) return
    if (request == null || !request.isPending || request.recipientUserId != DemoUser.uid) {
      throw FriendRepositoryException.Conflict()
    }
    val answered = request.copy(status = answer, respondedAt = Clock.System.now())
    requests.update { all -> all.map { if (it == request) answered else it } }
  }

  private fun find(otherUserId: String, requestId: String): FriendRequest? =
      requests.value.firstOrNull { it.uid == requestId && it.other == otherUserId }

  private val FriendRequest.isPending
    get() = status == FriendRequestStatus.PENDING

  private val FriendRequest.other
    get() = if (senderUserId == DemoUser.uid) recipientUserId else senderUserId

  private fun friendships(all: List<FriendRequest>): List<Friendship> =
      all.filter { it.status == FriendRequestStatus.ACCEPTED }
          .map {
            Friendship(it.uid, it.senderUserId, it.recipientUserId, checkNotNull(it.respondedAt))
          }
          .filter { it.otherUserId(DemoUser.uid) != null }

  private fun request(id: String, from: String, status: FriendRequestStatus): FriendRequest {
    val now = Clock.System.now()
    return FriendRequest(
        uid = id,
        senderUserId = from,
        recipientUserId = DemoUser.uid,
        status = status,
        createdAt = now - 2.days,
        respondedAt = if (status == FriendRequestStatus.PENDING) null else now - 1.days,
    )
  }
}

/** Unread notifications about the sample vote and the sample invitation. */
class DemoNotificationRepository : NotificationRepository {
  private val notifications =
      MutableStateFlow(
          listOf(
              Notification(
                  uid = "demo-notification",
                  recipientUserId = DemoUser.uid,
                  event = NotificationEvent.TripVoteCreated(DEMO_TRIP_ID, "demo-vote"),
                  createdAt = Clock.System.now() - 1.hours,
                  isRead = false,
              ),
              Notification(
                  uid = "demo-invitation-notification",
                  recipientUserId = DemoUser.uid,
                  event =
                      NotificationEvent.TripInvitationReceived(
                          invitationId = DEMO_INVITATION.invitationId,
                          requestId = DEMO_INVITATION.requestId,
                          inviterUserId = "demo-friend",
                          tripName = "Barcelona long weekend",
                          inviterName = "Alex Martin",
                      ),
                  createdAt = Clock.System.now() - 3.hours,
                  isRead = false,
              ),
          )
      )

  override fun observeNotifications(): Flow<List<Notification>> = notifications

  override fun observeUnreadCount(): Flow<Int> = notifications.map { all ->
    all.count { !it.isRead }
  }

  override suspend fun markAsRead(notificationId: String) {
    notifications.update { all ->
      all.map { if (it.uid == notificationId) it.copy(isRead = true) else it }
    }
  }
}
