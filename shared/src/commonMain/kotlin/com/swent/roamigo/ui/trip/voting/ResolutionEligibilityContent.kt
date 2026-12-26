// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.voting

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.vote_resolution_checking
import com.swent.roamigo.shared.resources.vote_resolution_eligibility_error
import com.swent.roamigo.shared.resources.vote_resolution_ended
import com.swent.roamigo.shared.resources.vote_resolution_not_member
import com.swent.roamigo.shared.resources.vote_resolution_read_only
import com.swent.roamigo.shared.resources.vote_resolution_trip_missing
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import com.swent.roamigo.ui.trip.voting.components.VoteErrorContent

/** Feedback is scoped to resolution; the ordinary vote list remains usable. */
@Composable
fun ResolutionEligibilityContent(eligibility: ResolutionEligibility, onRetry: () -> Unit) {
  when (eligibility) {
    ResolutionEligibility.Loading -> Text(stringResource(Res.string.vote_resolution_checking))
    is ResolutionEligibility.Failed ->
        VoteErrorContent(
            if (eligibility.missingTrip) stringResource(Res.string.vote_resolution_trip_missing)
            else stringResource(Res.string.vote_resolution_eligibility_error),
            onRetry,
        )
    is ResolutionEligibility.Ready ->
        eligibility.restriction?.let {
          Text(
              stringResource(
                  when (it) {
                    ResolutionRestriction.READ_ONLY -> Res.string.vote_resolution_read_only
                    ResolutionRestriction.NOT_MEMBER -> Res.string.vote_resolution_not_member
                    ResolutionRestriction.ENDED -> Res.string.vote_resolution_ended
                  }
              )
          )
        }
  }
}
