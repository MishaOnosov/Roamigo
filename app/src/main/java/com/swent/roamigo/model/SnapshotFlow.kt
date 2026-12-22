package com.swent.roamigo.model

import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * A cold flow of the snapshots a Firestore listener delivers.
 *
 * [register] runs on each collection and attaches the given listener, for example
 * `snapshotFlow<QuerySnapshot>("...") { query.addSnapshotListener(MetadataChanges.INCLUDE, it) }`.
 * A listener error, or a missing snapshot reported with [missingSnapshotMessage], closes the flow
 * with that failure. The registration is removed when the collector stops.
 */
internal fun <S> snapshotFlow(
    missingSnapshotMessage: String,
    register: (EventListener<S>) -> ListenerRegistration,
): Flow<S> = callbackFlow {
  val registration =
      register(
          EventListener { snapshot, error ->
            when {
              error != null -> close(error)
              snapshot != null -> trySend(snapshot)
              else -> close(IllegalArgumentException(missingSnapshotMessage))
            }
          }
      )
  awaitClose { registration.remove() }
}
