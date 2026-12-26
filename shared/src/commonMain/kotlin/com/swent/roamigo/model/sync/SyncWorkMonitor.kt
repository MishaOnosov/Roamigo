// AI assistance was used for implementation support.
package com.swent.roamigo.model.sync

import kotlinx.coroutines.flow.Flow

/**
 * Whether each background job that sends a user's offline work is scheduled or running.
 *
 * The two jobs are reported apart because each one only sends its own kind of work: an activity job
 * does not upload a photo, and a photo job does not send an itinerary change.
 *
 * @property activityActive the user's job that replays queued activity creations and changes.
 * @property photoActive the job that uploads the queued photos.
 */
data class SyncWorkState(val activityActive: Boolean, val photoActive: Boolean)

/** Tells whether the background jobs that send a user's offline work are scheduled or running. */
fun interface SyncWorkMonitor {
  /** Emits the state of the sync jobs of [userId], then again on every change. */
  fun state(userId: String): Flow<SyncWorkState>
}
