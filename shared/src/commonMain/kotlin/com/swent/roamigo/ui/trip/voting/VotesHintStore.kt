// Implemented with assistance from Claude (Anthropic).
package com.swent.roamigo.ui.trip.voting


/** Remembers whether the user has dismissed the hint that explains how votes work. */
interface VotesHintStore {
  /** Whether the user has already dismissed the hint. */
  fun isSeen(): Boolean

  /** Remembers that the user dismissed the hint. */
  fun markSeen()
}

/** A store for screens that never show the hint. */
object NoVotesHint : VotesHintStore {
  override fun isSeen() = true

  override fun markSeen() = Unit
}
