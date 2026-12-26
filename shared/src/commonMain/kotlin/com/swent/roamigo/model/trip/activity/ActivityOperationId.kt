// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip.activity

/** Identifies an activity operation within a trip. Creations use a separate key space. */
data class ActivityOperationId(val id: String, val isCreation: Boolean)
