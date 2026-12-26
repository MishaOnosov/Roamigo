// AI assistance was used for implementation support and code review.
package com.swent.roamigo.model.trip.inviting

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.swent.roamigo.model.FUNCTIONS_REGION
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Calls a Cloud Function by name and returns the data it answered with. */
internal fun interface CallableInvoker {
  /** Calls a Cloud Function by [name] with string [arguments] and returns its decoded result. */
  suspend fun call(name: String, arguments: Map<String, String>): Any?
}

/** The callable functions of the real project, in the region the backend is deployed to. */
internal class FirebaseCallableInvoker(
    private val functions: () -> FirebaseFunctions = {
      FirebaseFunctions.getInstance(FUNCTIONS_REGION)
    },
) : CallableInvoker {

  override suspend fun call(name: String, arguments: Map<String, String>): Any? =
      try {
        functions().getHttpsCallable(name).call(arguments).await().getData()
      } catch (exception: FirebaseFunctionsException) {
        throw invitationExceptionFor(exception.code, exception)
      }
}

private val directInvitationIdPattern = Regex("[a-f0-9]{64}")

// Upper bound of a Firestore timestamp, expressed in milliseconds.
private const val MAX_EXPIRATION_MILLIS = 253_402_300_799_999.0

/** The [TripInvitationService] that calls the trusted Cloud Functions. */
internal class TripInvitationServiceFunctions(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val currentUser: () -> FirebaseUser? = { FirebaseAuth.getInstance().currentUser },
    private val invoker: CallableInvoker = FirebaseCallableInvoker(),
) : TripInvitationService {

  override suspend fun createLink(tripId: String): InvitationLink {
    val data = call("createTripInvitation", mapOf("tripId" to tripId))
    // An answer without a usable expiry still gives a working link; the screen just cannot date it.
    val expiresAt =
        (data["expirationTime"] as? Number)?.toLong()?.let(Instant::fromEpochMilliseconds)
    return InvitationLink(token = data.string("token"), expiresAt = expiresAt)
  }

  override suspend fun preview(token: String): InvitationPreview {
    val data = call("previewTripInvitation", mapOf("token" to token))
    return InvitationPreview(
        tripId = data.string("tripId"),
        tripName = data.string("tripName"),
        inviterName = (data["inviterName"] as? String)?.takeIf { it.isNotBlank() },
        alreadyMember = data["alreadyMember"] == true,
    )
  }

  override suspend fun accept(token: String): String =
      call("acceptTripInvitation", mapOf("token" to token)).string("tripId")

  override suspend fun revokeLinks(tripId: String) {
    call("revokeTripInvitations", mapOf("tripId" to tripId))
  }

  override suspend fun removeMember(tripId: String, memberId: String) {
    call("removeTripMember", mapOf("tripId" to tripId, "memberId" to memberId))
  }

  override suspend fun sendDirectInvitation(
      tripId: String,
      inviteeUserId: String,
  ): OutgoingTripInvitation = directOperation { user ->
    val data =
        directCall(
            user,
            "sendDirectTripInvitation",
            mapOf("tripId" to tripId, "inviteeUserId" to inviteeUserId),
        )

    OutgoingTripInvitation(
        key = data.invitationKey(),
        tripId = tripId,
        inviteeUserId = inviteeUserId,
        expiresAt = data.expiration(),
    )
  }

  override suspend fun listIncomingInvitations(): List<IncomingTripInvitation> =
      directOperation { user ->
        readAll(user, "listIncomingDirectTripInvitations", emptyMap()) { data ->
          IncomingTripInvitation(
              key = data.invitationKey(),
              tripId = data.documentId("tripId"),
              tripName = data.string("tripName"),
              inviterUserId = data.documentId("inviterUserId"),
              inviterName = (data["inviterName"] as? String)?.takeIf { it.isNotBlank() },
              expiresAt = data.expiration(),
          )
        }
      }

  override suspend fun listSentInvitations(tripId: String): List<OutgoingTripInvitation> =
      directOperation { user ->
        readAll(user, "listSentDirectTripInvitations", mapOf("tripId" to tripId)) { data ->
          OutgoingTripInvitation(
              key = data.invitationKey(),
              tripId = tripId,
              inviteeUserId = data.documentId("inviteeUserId"),
              expiresAt = data.expiration(),
          )
        }
      }

  override suspend fun acceptDirectInvitation(key: DirectInvitationKey): String =
      respond("acceptDirectTripInvitation", key)

  override suspend fun declineDirectInvitation(key: DirectInvitationKey) {
    respond("declineDirectTripInvitation", key)
  }

  override suspend fun revokeDirectInvitation(key: DirectInvitationKey) {
    respond("revokeDirectTripInvitation", key)
  }

  private suspend fun respond(name: String, key: DirectInvitationKey): String =
      directOperation { user ->
        directCall(
                user,
                name,
                mapOf(
                    "invitationId" to key.invitationId,
                    "requestId" to key.requestId,
                ),
            )
            .documentId("tripId")
      }

  /**
   * Keeps a multi-call operation within the same authenticated session. Each callable checks the
   * session before and after its request.
   */
  private suspend fun <T> directOperation(block: suspend (FirebaseUser) -> T): T {
    val user = currentUser() ?: throw InvitationException.NotAllowed()

    val result =
        withContext(dispatcher) { block(user) } // NOSONAR: keeps parsing off the main thread

    // The account may have changed while returning to the caller's dispatcher.
    ensureSession(user)
    return result
  }

  private fun ensureSession(user: FirebaseUser) {
    if (currentUser() !== user) {
      throw InvitationException.NotAllowed()
    }
  }

  private suspend fun directCall(
      user: FirebaseUser,
      name: String,
      arguments: Map<String, String>,
  ): Map<*, *> {
    currentCoroutineContext().ensureActive()
    ensureSession(user)

    val data =
        try {
          call(name, arguments)
        } catch (exception: CancellationException) {
          // A Firebase task can be cancelled while the caller is still active.
          currentCoroutineContext().ensureActive()
          throw InvitationException.Unavailable(exception)
        } catch (exception: InvitationException) {
          throw exception
        } catch (exception: Exception) {
          throw InvitationException.Unavailable(exception)
        }

    currentCoroutineContext().ensureActive()
    ensureSession(user)
    return data
  }

  /**
   * A filtered page may contain no invitations and still have a continuation cursor. Only a null
   * cursor marks the end of retrieval.
   */
  private suspend fun <T> readAll(
      user: FirebaseUser,
      name: String,
      arguments: Map<String, String>,
      parse: (Map<*, *>) -> T,
  ): List<T> {
    val result = mutableListOf<T>()
    var cursor: String? = null

    do {
      val page =
          directCall(
              user,
              name,
              cursor?.let { arguments + ("cursor" to it) } ?: arguments,
          )

      val rows = page["invitations"] as? List<*> ?: throw InvitationException.Unavailable()

      rows.forEach { row ->
        result += parse(row as? Map<*, *> ?: throw InvitationException.Unavailable())
      }

      if (!page.containsKey("nextCursor")) {
        throw InvitationException.Unavailable()
      }

      val next = page["nextCursor"]

      // The backend orders document IDs lexicographically. A non-advancing
      // cursor indicates a malformed response and must not cause a loop.
      cursor =
          when {
            next == null -> null
            next is String &&
                directInvitationIdPattern.matches(next) &&
                (cursor == null || next > cursor) -> next
            else -> throw InvitationException.Unavailable()
          }
    } while (cursor != null)

    return result
  }

  // Direct invitation responses have a stricter contract than public links:
  // their identifiers, generation and expiration are required.
  // Validate these fields at the service boundary rather than exposing
  // incomplete or malformed invitations to callers.
  private fun Map<*, *>.invitationKey(): DirectInvitationKey {
    val id = string("invitationId")

    if (!directInvitationIdPattern.matches(id)) {
      throw InvitationException.Unavailable()
    }

    return DirectInvitationKey(
        invitationId = id,
        requestId = documentId("requestId"),
    )
  }

  private fun Map<*, *>.documentId(key: String): String =
      string(key).also {
        if ('/' in it || it == "." || it == "..") {
          throw InvitationException.Unavailable()
        }
      }

  private fun Map<*, *>.expiration(): Instant {
    val millis =
        (this["expirationTime"] as? Number)?.toDouble() ?: throw InvitationException.Unavailable()

    if (millis !in 1.0..MAX_EXPIRATION_MILLIS || millis % 1.0 != 0.0) {
      throw InvitationException.Unavailable()
    }

    return Instant.fromEpochMilliseconds(millis.toLong())
  }

  private suspend fun call(name: String, arguments: Map<String, String>): Map<*, *> =
      invoker.call(name, arguments) as? Map<*, *> ?: throw InvitationException.Unavailable()

  private fun Map<*, *>.string(key: String): String =
      (this[key] as? String)?.takeIf { it.isNotBlank() } ?: throw InvitationException.Unavailable()
}

/** Maps a Cloud Functions error code to the failure the screens explain. */
internal fun invitationExceptionFor(
    code: FirebaseFunctionsException.Code,
    cause: Throwable? = null,
): InvitationException =
    when (code) {
      FirebaseFunctionsException.Code.NOT_FOUND,
      FirebaseFunctionsException.Code.INVALID_ARGUMENT -> InvitationException.Invalid(cause)

      FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> InvitationException.Full(cause)

      FirebaseFunctionsException.Code.PERMISSION_DENIED,
      FirebaseFunctionsException.Code.UNAUTHENTICATED -> InvitationException.NotAllowed(cause)

      FirebaseFunctionsException.Code.FAILED_PRECONDITION -> InvitationException.Conflict(cause)

      else -> InvitationException.Unavailable(cause)
    }
