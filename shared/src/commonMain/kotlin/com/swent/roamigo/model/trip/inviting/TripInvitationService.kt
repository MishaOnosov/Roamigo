// AI assistance was used for implementation support and code review.
package com.swent.roamigo.model.trip.inviting

import kotlin.time.Instant

/**
 * A link anyone can use to join a trip, until [expiresAt] or until the organiser revokes it.
 * [expiresAt] is null when the backend did not say.
 */
data class InvitationLink(val token: String, val expiresAt: Instant? = null)

/** What a person sees before joining: the trip is not readable to them yet. */
data class InvitationPreview(
    val tripId: String,
    val tripName: String,
    val inviterName: String?,
    val alreadyMember: Boolean,
)

/** Why an invitation operation failed, in terms the screens can explain. */
sealed class InvitationException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

  /**
   * The invitation or request is invalid, unknown, expired, revoked or obsolete. The backend
   * intentionally does not distinguish unusable invitation tokens.
   */
  class Invalid(cause: Throwable? = null) : InvitationException("Invitation not valid", cause)

  /** The trip already has the maximum number of members. */
  class Full(cause: Throwable? = null) : InvitationException("Trip is full", cause)

  /** The authenticated user is not authorized to perform this operation. */
  class NotAllowed(cause: Throwable? = null) : InvitationException("Not allowed", cause)

  /**
   * The current trip state prevents the operation. Sending a direct invitation to an existing trip
   * member currently fails with this exception.
   */
  class Conflict(cause: Throwable? = null) :
      InvitationException("Invitation conflicts with current trip membership", cause)

  /** The request did not get an answer, or failed for a reason the user cannot fix. */
  class Unavailable(cause: Throwable? = null) : InvitationException("Unavailable", cause)
}

/**
 * Invitations to a trip. They are created, read and accepted by trusted functions, because joining
 * a trip changes its members, which clients cannot write themselves.
 */
interface TripInvitationService {

  /** The organiser's current link for [tripId]; asking again returns it while it is valid. */
  suspend fun createLink(tripId: String): InvitationLink

  /**
   * Who invited the user to which trip. It works for people who are not on the trip and cannot read
   * it yet. Throws [InvitationException.Invalid] for an unknown, stopped or expired link.
   */
  suspend fun preview(token: String): InvitationPreview

  /** Adds the signed-in user to the trip, and returns its ID. Joining twice changes nothing. */
  suspend fun accept(token: String): String

  /** Revokes every link of [tripId]. Members who already joined stay on the trip. */
  suspend fun revokeLinks(tripId: String)

  /**
   * Takes [memberId] off [tripId]; only the organiser may, and never themselves. Removing someone
   * who is already gone succeeds, so a retry is safe. Their votes and photos stay.
   *
   * Throws [InvitationException.NotAllowed] for anyone but the organiser and
   * [InvitationException.Conflict] when [memberId] is the organiser.
   */
  suspend fun removeMember(tripId: String, memberId: String)

  /**
   * Sends or retrieves the current eligible invitation for this friend and trip.
   *
   * Callers should only offer invitations to established friends who are not already trip members,
   * excluding the organizer themselves.
   *
   * Throws [InvitationException.Conflict] if the invitee is already a member,
   * [InvitationException.NotAllowed] if ownership or friendship requirements are not met, and
   * [InvitationException.Invalid] for invalid arguments, including self-invitations.
   *
   * Eligibility is always revalidated by the backend.
   */
  suspend fun sendDirectInvitation(
      tripId: String,
      inviteeUserId: String,
  ): OutgoingTripInvitation

  /** Retrieves all usable incoming invitations for the authenticated user. */
  suspend fun listIncomingInvitations(): List<IncomingTripInvitation>

  /** Retrieves all usable outgoing invitations for the organizer's trip. */
  suspend fun listSentInvitations(tripId: String): List<OutgoingTripInvitation>

  /** Accepts this invitation generation and returns the joined trip ID. */
  suspend fun acceptDirectInvitation(key: DirectInvitationKey): String

  /** Declines this invitation generation without joining the trip. */
  suspend fun declineDirectInvitation(key: DirectInvitationKey)

  /** Revokes this invitation generation without modifying trip membership. */
  suspend fun revokeDirectInvitation(key: DirectInvitationKey)
}
