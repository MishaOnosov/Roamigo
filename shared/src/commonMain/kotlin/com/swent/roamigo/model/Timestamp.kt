// AI assistance was used for implementation support.
package com.swent.roamigo.model

/**
 * A moment as the database stores it. On Android this is Firebase's own class, so nothing there
 * has to convert.
 */
expect class Timestamp(seconds: Long, nanoseconds: Int) : Comparable<Timestamp> {
  val seconds: Long
  val nanoseconds: Int
}
