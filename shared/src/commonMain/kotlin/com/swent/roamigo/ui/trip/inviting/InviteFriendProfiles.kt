// AI assistance was used for implementation support and code review.
package com.swent.roamigo.ui.trip.inviting

import com.swent.roamigo.model.trip.inviting.DirectInvitationKey
import com.swent.roamigo.model.trip.inviting.OutgoingTripInvitation
import com.swent.roamigo.model.users.User
import com.swent.roamigo.model.users.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Member status takes precedence over a pending invitation. */
data class InviteFriendRow(
    val userId: String,
    val name: String?,
    val photoUrl: String?,
    val isMember: Boolean,
    val pendingKey: DirectInvitationKey?,
) {
  /** A missing or blank name cannot identify a new invitation recipient. */
  val canSend: Boolean
    get() = !isMember && pendingKey == null && !name.isNullOrBlank()
}

/** Availability of identifiable recipients, independent of relationship and invitation loading. */
enum class ProfileAvailability {
  /** Every potential recipient is identifiable, or none remain. */
  COMPLETE,
  /** Only some potential recipients are identifiable. */
  PARTIAL,
  /** Potential recipients exist, but none are identifiable. */
  UNAVAILABLE,
}

/** Measures profile availability only for potential new invitation recipients. */
fun profileAvailability(rows: List<InviteFriendRow>): ProfileAvailability {
  val recipients = rows.filter { !it.isMember && it.pendingKey == null }
  val resolved = recipients.count { !it.name.isNullOrBlank() }
  return when {
    resolved == recipients.size -> ProfileAvailability.COMPLETE
    resolved == 0 -> ProfileAvailability.UNAVAILABLE
    else -> ProfileAvailability.PARTIAL
  }
}

/**
 * Profiles are optional presentation data. A failed lookup must not erase relationships or
 * confirmed invitation states. A cancelled task in an otherwise active scope remains retryable.
 */
suspend fun loadInviteProfiles(
    repository: UserRepository,
    ids: Set<String>,
): Map<String, User> {
  if (ids.isEmpty()) return emptyMap()
  return try {
    repository.getUsers(ids).associateBy { it.uid }
  } catch (cancelled: CancellationException) {
    currentCoroutineContext().ensureActive()
    emptyMap()
  } catch (_: Exception) {
    emptyMap()
  }
}

/** Maps current relationship IDs only, retaining membership and exact pending generations. */
fun inviteRows(
    ids: Set<String>,
    members: Set<String>,
    pending: Map<String, OutgoingTripInvitation>,
    profiles: Map<String, User>,
): List<InviteFriendRow> =
    ids.map { id ->
          InviteFriendRow(
              userId = id,
              name = profiles[id]?.displayName?.takeIf { it.isNotBlank() },
              photoUrl = profiles[id]?.profilePictureUrl?.takeIf { it.isNotBlank() },
              isMember = id in members,
              pendingKey = pending[id]?.key?.takeUnless { id in members },
          )
        }
        .sortedWith(
            compareBy({ it.name == null }, { it.name.orEmpty().lowercase() }, { it.userId })
        )
