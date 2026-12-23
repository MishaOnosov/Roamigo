// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.grouping

import com.google.firebase.Timestamp
import com.swent.roamigo.model.TripLocation
import com.swent.roamigo.model.place.ActivityCategory
import com.swent.roamigo.model.place.PlacePhoto
import com.swent.roamigo.model.trip.Activity
import com.swent.roamigo.model.trip.ActivityType
import com.swent.roamigo.model.trip.activity.ActivitySnapshot
import com.swent.roamigo.model.trip.activity.ActivitySnapshotSource
import com.swent.roamigo.ui.trip.TripActivityState
import com.swent.roamigo.ui.trip.voting.SuggestionOutcome
import com.swent.roamigo.ui.trip.voting.SuggestionVoting
import com.swent.roamigo.ui.trip.voting.SuggestionVotingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdeasMappingTest {
  private fun activity(
      id: String,
      name: String = id,
      type: ActivityType = ActivityType.SUGGESTION,
      place: String = name,
      latitude: Double = 48.0,
      created: Long = 0,
  ) =
      Activity(
          uid = id,
          tripId = "trip",
          activityType = type,
          name = name,
          description = "Meet at the museum",
          location = TripLocation(latitude, 2.0, place),
          startTime = null,
          endTime = null,
          createdByUserId = "user",
          creationTime = Timestamp(created, 0),
      )

  private fun current(vararg activities: Activity) =
      TripActivityState.Current(
          ActivitySnapshot(activities.toList(), ActivitySnapshotSource.SERVER_CONFIRMED)
      )

  private fun voting(vararg outcomes: Pair<Activity, SuggestionOutcome>) =
      SuggestionVotingState(outcomes.map { SuggestionVoting(it.first, null, it.second) })

  @Test
  fun listsSuggestionsOldestFirstWithoutPlannedActivities() {
    val ideas =
        ideasOf(
            current(
                activity("later", created = 2),
                activity("planned", type = ActivityType.ACCEPTED),
                activity("first", created = 1),
            )
        )

    assertEquals(listOf("first", "later"), ideas.map { it.id })
  }

  @Test
  fun leavesOutRejectedConvertedAndHiddenSuggestions() {
    val rejected = activity("rejected")
    val converted = activity("converted")
    val hidden = activity("hidden")
    val approved = activity("approved")
    val open = activity("open")

    val ideas =
        ideasOf(
            current(rejected, converted, hidden, approved, open),
            voting(
                rejected to SuggestionOutcome.REJECTED,
                converted to SuggestionOutcome.CONVERTED,
                approved to SuggestionOutcome.APPROVED,
                open to SuggestionOutcome.OPEN,
            ),
            hiddenActivityIds = setOf("hidden"),
        )

    assertEquals(listOf("approved", "open"), ideas.map { it.id })
  }

  @Test
  fun leavesOutPlacesAlreadyPlannedOrListedButKeepsAnotherBranch() {
    val ideas =
        ideasOf(
            current(
                activity("planned", "Louvre", ActivityType.ACCEPTED),
                activity("same", "louvre"),
                activity("cafe", "Paul", created = 1),
                activity("twice", "Paul", created = 2),
                activity("branch", "Paul", latitude = 48.1, created = 3),
            )
        )

    assertEquals(listOf("cafe", "branch"), ideas.map { it.id })
  }

  @Test
  fun aSquareCarriesTheNamePlaceCategoryAndPhoto() {
    val photo = PlacePhoto("image", "source")

    val ideas =
        ideasOf(
            current(
                activity("a", "Sunday lunch", place = "Café de Flore"),
                activity("b", "Orsay", latitude = 49.0, created = 1),
            ),
            photos = mapOf("a" to photo),
            descriptions = mapOf("b" to "Art museum in Paris"),
        )

    assertEquals(
        listOf(
            PlaceSquareItem(
                "a",
                "Sunday lunch",
                ActivityCategory.FOOD_AND_DRINK,
                "Café de Flore",
                photo,
            ),
            PlaceSquareItem("b", "Orsay", ActivityCategory.MUSEUMS),
        ),
        ideas,
    )
  }

  @Test
  fun thereAreNoIdeasWithoutActivities() {
    assertTrue(ideasOf(TripActivityState.Loading).isEmpty())
    assertTrue(ideasOf(TripActivityState.Invalidated.SIGNED_OUT).isEmpty())
  }
}
