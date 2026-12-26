// AI assistance was used for implementation support.
package com.swent.roamigo.model.trip

/**
 * Returns [id] if it can name a Firestore document, and throws otherwise. An ID with a slash would
 * address another collection.
 */
fun validDocumentId(id: String): String {
  require(id.isNotBlank() && '/' !in id && id != "." && id != "..") {
    "Expected a non-blank Firestore document ID without path separators"
  }
  return id
}
