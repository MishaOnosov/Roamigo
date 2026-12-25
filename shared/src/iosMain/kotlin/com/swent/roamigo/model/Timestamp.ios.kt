// AI assistance was used for implementation support.
package com.swent.roamigo.model

actual data class Timestamp
actual constructor(actual val seconds: Long, actual val nanoseconds: Int) : Comparable<Timestamp> {
  override fun compareTo(other: Timestamp): Int =
      compareValuesBy(this, other, Timestamp::seconds, Timestamp::nanoseconds)
}
