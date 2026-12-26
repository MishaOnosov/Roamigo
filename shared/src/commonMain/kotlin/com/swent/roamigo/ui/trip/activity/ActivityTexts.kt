// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.activity

import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.activity_form_discard_message
import com.swent.roamigo.shared.resources.activity_form_error_place_invalid
import com.swent.roamigo.shared.resources.activity_form_time_dialog_title
import com.swent.roamigo.shared.resources.suggestion_already_saved
import com.swent.roamigo.shared.resources.suggestion_date_hint
import com.swent.roamigo.shared.resources.suggestion_invalid_request
import com.swent.roamigo.shared.resources.suggestion_missing_date
import com.swent.roamigo.shared.resources.suggestion_missing_name
import com.swent.roamigo.shared.resources.suggestion_missing_place
import com.swent.roamigo.shared.resources.suggestion_missing_time
import com.swent.roamigo.ui.trip.TripText

/** The form texts that code outside this module passes to shared fields or compares. */
object ActivityTexts {
  val discardMessage = TripText(Res.string.activity_form_discard_message)
  val invalidPlace = TripText(Res.string.activity_form_error_place_invalid)
  val timeDialogTitle = TripText(Res.string.activity_form_time_dialog_title)
  val suggestionDateHint = TripText(Res.string.suggestion_date_hint)
  val suggestionAlreadySaved = TripText(Res.string.suggestion_already_saved)
  val suggestionInvalidRequest = TripText(Res.string.suggestion_invalid_request)
  val suggestionMissingDate = TripText(Res.string.suggestion_missing_date)
  val suggestionMissingName = TripText(Res.string.suggestion_missing_name)
  val suggestionMissingPlace = TripText(Res.string.suggestion_missing_place)
  val suggestionMissingTime = TripText(Res.string.suggestion_missing_time)
}
