// AI assistance was used for implementation support.
package com.swent.roamigo.ui.map

import com.swent.roamigo.model.users.User

/**
 * How a trip member is shown on the map.
 *
 * @property displayName name of the member, or the first character of their user ID, uppercased,
 *   when their profile is missing or has no name.
 * @property initial uppercased first character of [displayName].
 * @property avatarUrl URL of the member's profile picture, or null when they have none, in which
 *   case the UI shows the default avatar.
 */
data class MemberDisplayInfo(
    val displayName: String,
    val initial: String,
    val avatarUrl: String?,
)

/** Includes fallback labels for authors. Null resolvedIds means no lookup has succeeded yet. */
data class TripMemberProfiles(
    val members: Map<String, MemberDisplayInfo>,
    val resolvedIds: Set<String>? = members.keys,
) {
  val resolved = resolvedIds?.let { ids -> members.filterKeys { it in ids } }
}

/**
 * Builds the display information of a trip member.
 *
 * @param userId identifier of the member.
 * @param user profile of the member, or null if it could not be found.
 * @return the member's name and avatar, falling back to their user ID's initial and the default
 *   avatar.
 */
fun memberDisplayInfo(userId: String, user: User?): MemberDisplayInfo {
  val displayName =
      user?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: userId.take(1).uppercase()
  return MemberDisplayInfo(
      displayName = displayName,
      initial = displayName.take(1).uppercase(),
      avatarUrl = user?.profilePictureUrl?.takeIf { it.isNotBlank() },
  )
}
