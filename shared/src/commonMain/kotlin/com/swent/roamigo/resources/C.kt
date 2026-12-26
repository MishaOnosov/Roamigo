// AI assistance was used for implementation support.
package com.swent.roamigo.resources

import com.swent.roamigo.ui.friends.FriendsTestTags
import com.swent.roamigo.ui.heatmap.HeatmapTestTags
import com.swent.roamigo.ui.notifications.NotificationsTestTags
import com.swent.roamigo.ui.photos.PhotosTestTags
import com.swent.roamigo.ui.profile.ProfileTestTags
import kotlinx.datetime.LocalDate

// Like R, but C
object C {
  object Tag {
    const val vote_dialog = "vote_dialog"
    const val votes_hint = "votes_hint"
    const val votes_hint_dismiss = "votes_hint_dismiss"
    const val votes_hint_show = "votes_hint_show"
    const val votes_snackbar = "votes_snackbar"
    const val votes_heading = "votes_heading"
    const val votes_suggest = "votes_suggest"
    const val trip_ended_banner = "trip_ended_banner"
    const val trip_sharing_stop_error = "trip_sharing_stop_error"
    const val trip_sharing_stop_retry = "trip_sharing_stop_retry"
    const val trip_sync_status = "trip_sync_status"
    const val trip_sync_confirmation = "trip_sync_confirmation"
    const val trip_sync_last = "trip_sync_last"
    const val trip_share_button = "trip_share_button"
    const val trip_private_screen = "trip_private_screen"
    const val trip_private_back = "trip_private_back"
    const val vote_close_dialog = "vote_close_dialog"
    const val vote_close_confirm = "vote_close_confirm"
    const val vote_question = "vote_question"
    const val vote_submit = "vote_submit"

    fun voteOption(index: Int) = "vote_option_" + index

    fun voteAction(voteId: String) = "vote_action_" + voteId

    fun closeVote(voteId: String) = "close_vote_" + voteId

    fun unavailableSuggestionVote(id: String) = "unavailableSuggestionVote:$id"

    const val votes_decided_heading = "votes_decided_heading"
    const val votes_suggestions_heading = "votes_suggestions_heading"
    const val votes_unresolved_heading = "votes_unresolved_heading"

    fun closedVote(voteId: String) = "closed_vote_${voteId}"

    fun closedOption(voteId: String, optionId: String) = "closed_option_${voteId}_${optionId}"

    fun voteTie(voteId: String) = "vote_tie_${voteId}"

    fun decidedVote(voteId: String) = "decided_vote_${voteId}"

    fun decidedCheck(voteId: String) = "decided_check_${voteId}"

    fun decidedVoteCount(voteId: String) = "decided_vote_count_${voteId}"

    fun voters(voteId: String, optionId: String) = "voters_${voteId}_${optionId}"

    const val voter_list = "voter_list"

    fun voteCount(voteId: String, optionId: String) = "vote_count_${voteId}_${optionId}"

    fun voteBar(voteId: String, optionId: String) = "vote_bar_${voteId}_${optionId}"

    fun voteBarFill(voteId: String, optionId: String) = "vote_bar_fill_${voteId}_${optionId}"

    fun voteResult(optionId: String) = "vote_result_${optionId}"

    const val main_screen_container = "main_screen_container"

    const val permissions_title = "permissions_screen_title"
    const val permissions_row = "permissions_screen_row"
    const val permissions_continue = "permissions_screen_continue"

    const val profile_title = ProfileTestTags.profile_title
    const val profile_avatar = ProfileTestTags.profile_avatar
    const val profile_photo = ProfileTestTags.profile_photo
    const val profile_name = ProfileTestTags.profile_name
    const val profile_email = ProfileTestTags.profile_email
    const val profile_back = ProfileTestTags.profile_back
    const val profile_location_sharing_row = ProfileTestTags.profile_location_sharing_row
    const val profile_notifications_row = ProfileTestTags.profile_notifications_row
    const val profile_notifications_chevron = ProfileTestTags.profile_notifications_chevron
    const val profile_log_out = ProfileTestTags.profile_log_out
    const val profile_signing_out_progress = ProfileTestTags.profile_signing_out_progress
    const val trips_screen = "trips_screen"
    const val trips_main_trip_card = "trips_main_trip_card"
    const val trips_next_activity_card = "trips_next_activity_card"
    const val trips_invite_button = "trips_invite_button"
    const val trips_open_button = "trips_open_button"
    const val trips_new_trip_button = "trips_new_trip_button"
    const val trips_retry = "trips_retry"
    const val trips_empty = "trips_empty"
    const val trips_list = "trips_list"
    const val trips_navigation_trips = "trips_navigation_trips"
    const val trips_navigation_map = "trips_navigation_map"
    const val trips_navigation_photos = "trips_navigation_photos"
    const val trips_navigation_friends = "trips_navigation_friends"
    const val trips_profile_avatar = "trips_profile_avatar"
    const val trips_today = "trips_today"
    const val trips_main_trip_name = "trips_main_trip_name"
    const val trips_main_trip_dates = "trips_main_trip_dates"
    const val trips_member_avatars = "trips_member_avatars"
    const val trips_explored_world = "trips_explored_world"
    const val trips_profile_photo = "trips_profile_photo"

    const val friends_screen = FriendsTestTags.friends_screen
    const val notifications_screen = NotificationsTestTags.notifications_screen
    const val notifications_list = NotificationsTestTags.notifications_list
    const val notifications_row_prefix = NotificationsTestTags.notifications_row_prefix
    const val notifications_mark_read_prefix = NotificationsTestTags.notifications_mark_read_prefix
    const val friends_list = FriendsTestTags.friends_list
    const val friends_show_more = FriendsTestTags.friends_show_more
    const val friends_search_scope = FriendsTestTags.friends_search_scope
    const val friends_loading = FriendsTestTags.friends_loading
    const val friends_load_error = FriendsTestTags.friends_load_error
    const val friends_retry = FriendsTestTags.friends_retry
    const val friends_photo_prefix = FriendsTestTags.friends_photo_prefix
    const val friends_incoming_request_prefix = FriendsTestTags.friends_incoming_request_prefix
    const val friends_accept_prefix = FriendsTestTags.friends_accept_prefix
    const val friends_decline_prefix = FriendsTestTags.friends_decline_prefix
    const val friends_remove_prefix = FriendsTestTags.friends_remove_prefix
    const val friends_action_error = FriendsTestTags.friends_action_error
    const val friends_friend_row = FriendsTestTags.friends_friend_row
    const val friends_pending_request_row = FriendsTestTags.friends_pending_request_row
    const val friends_cancel_request_prefix = FriendsTestTags.friends_cancel_request_prefix
    const val friends_remove_confirm_dialog = FriendsTestTags.friends_remove_confirm_dialog
    const val friends_remove_confirm_action = FriendsTestTags.friends_remove_confirm_action
    const val friends_remove_dismiss_action = FriendsTestTags.friends_remove_dismiss_action
    const val friends_empty_state = FriendsTestTags.friends_empty_state
    const val friends_add_friend = FriendsTestTags.friends_add_friend
    const val trip_overview_members = "trip_overview_members"
    const val trip_overview_invite = "trip_overview_invite"
    const val trip_overview_places = "trip_overview_places"
    const val trip_overview_votes = "trip_overview_votes"
    const val trip_overview_photos = "trip_overview_photos"
    const val trip_overview_next_stop = "trip_overview_next_stop"
    const val trip_overview_directions = "trip_overview_directions"
    const val trip_overview_nothing_ahead = "trip_overview_nothing_ahead"
    const val trip_overview_map = "trip_overview_map"
    const val trip_add_button = "trip_add_button"
    const val trip_more_button = "trip_more_button"
    const val trip_options_sheet = "trip_options_sheet"
    const val trip_options_edit = "trip_options_edit"
    const val trip_options_members = "trip_options_members"
    const val trip_options_leave = "trip_options_leave"
    const val trip_leave_sheet = "trip_leave_sheet"
    const val trip_leave_error = "trip_leave_error"
    const val trip_leave_confirm = "trip_leave_confirm"
    const val trip_leave_stay = "trip_leave_stay"
    const val trip_edit_screen = "trip_edit_screen"
    const val trip_edit_cities_screen = "trip_edit_cities_screen"
    const val trip_edit_dates_screen = "trip_edit_dates_screen"
    const val trip_edit_status = "trip_edit_status"
    const val trip_edit_leave = "trip_edit_leave"
    const val trip_edit_name = "trip_edit_name"
    const val trip_edit_cities = "trip_edit_cities"
    const val trip_edit_dates = "trip_edit_dates"
    const val trip_edit_outside = "trip_edit_outside"
    const val trip_edit_error = "trip_edit_error"
    const val trip_edit_load_latest = "trip_edit_load_latest"
    const val trip_edit_save = "trip_edit_save"
    const val trip_edit_delete = "trip_edit_delete"
    const val trip_edit_done = "trip_edit_done"
    const val trip_edit_retry = "trip_edit_retry"
    const val trip_edit_back = "trip_edit_back"
    const val trip_edit_discard_confirm = "trip_edit_discard_confirm"
    const val trip_member_avatars = "trip_member_avatars"
    const val trip_add_sheet = "trip_add_sheet"
    const val trip_members_screen = "trip_members_screen"
    const val trip_members_back = "trip_members_back"
    const val trip_members_list = "trip_members_list"
    const val trip_members_refresh = "trip_members_refresh"
    const val trip_members_invite = "trip_members_invite"
    const val trip_members_delete = "trip_members_delete"
    const val trip_delete_confirm = "trip_delete_confirm"
    const val trip_members_row_prefix = "trip_members_row_"
    const val trip_members_remove_prefix = "trip_members_remove_"
    const val trip_members_remove_confirm = "trip_members_remove_confirm"
    const val trip_members_removing = "trip_members_removing"
    const val create_trip_discard_confirm = "create_trip_discard_confirm"
    const val vote_discard_confirm = "vote_discard_confirm"
    const val friends_search = FriendsTestTags.friends_search
    const val friends_search_back = FriendsTestTags.friends_search_back
    const val friends_directory_query = FriendsTestTags.friends_directory_query
    const val friends_directory_results = FriendsTestTags.friends_directory_results
    const val friends_directory_loading = FriendsTestTags.friends_directory_loading
    const val friends_directory_retry = FriendsTestTags.friends_directory_retry
    const val friends_directory_relationship_retry =
        FriendsTestTags.friends_directory_relationship_retry
    const val friends_directory_send_prefix = FriendsTestTags.friends_directory_send_prefix
    const val friends_directory_user_prefix = FriendsTestTags.friends_directory_user_prefix
    const val friends_directory_send_error = FriendsTestTags.friends_directory_send_error
    const val friends_directory_dismiss_error = FriendsTestTags.friends_directory_dismiss_error
    const val profile_log_out_confirm = ProfileTestTags.profile_log_out_confirm
    const val profile_delete_account = ProfileTestTags.profile_delete_account
    const val delete_account_screen = ProfileTestTags.delete_account_screen
    const val delete_account_close = ProfileTestTags.delete_account_close
    const val delete_account_delete = ProfileTestTags.delete_account_delete
    const val delete_account_keep = ProfileTestTags.delete_account_keep
    const val delete_account_confirm = ProfileTestTags.delete_account_confirm
    const val delete_account_progress = ProfileTestTags.delete_account_progress
    const val delete_account_error = ProfileTestTags.delete_account_error
    const val friends_avatar_prefix = FriendsTestTags.friends_avatar_prefix
    const val friends_view_map_prefix = FriendsTestTags.friends_view_map_prefix
    const val friends_shared_trip_prefix = FriendsTestTags.friends_shared_trip_prefix

    const val trip_history_screen = "trip_history_screen"
    const val trip_history_card_prefix = "trip_history_card_"
    const val trip_history_empty = "trip_history_empty"
    const val trip_history_loading = "trip_history_loading"
    const val trip_history_error = "trip_history_error"
    const val trip_history_back = "trip_history_back"
    const val trip_history_explored = "trip_history_explored"
    const val trip_history_world_map = HeatmapTestTags.trip_history_world_map
    const val trips_history_button = "trips_history_button"
    const val trips_join_button = "trips_join_button"
    const val invite_sheet = "invite_sheet"
    const val invite_code = "invite_code"
    const val weather_card = "weather_card"
    const val weather_chip = "weather_chip"
    const val weather_day_prefix = "weather_day_"
    const val weather_loading = "weather_loading"
    const val weather_retry = "weather_retry"
    const val weather_stale_notice = "weather_stale_notice"
    const val itinerary_screen = "itinerary_screen"
    const val itinerary_list = "itinerary_list"
    const val itinerary_offline_banner = "itinerary_offline_banner"
    const val itinerary_unplaced_failures = "itinerary_unplaced_failures"
    const val itinerary_retry = "itinerary_retry"
    const val itinerary_photo_credits = "itinerary_photo_credits"

    /** The button that sorts [day]. */
    fun itinerarySort(day: LocalDate) = "itinerary_sort_" + day

    /** The square that adds to [day]. */
    fun itineraryAdd(day: LocalDate) = "itinerary_add_" + day

    const val itinerary_waiting_suggestions = "itinerary_waiting_suggestions"
    const val itinerary_removal_snackbar = "itinerary_removal_snackbar"

    const val itinerary_suggest_place = "itinerary_suggest_place"
    const val itinerary_open_map = "itinerary_open_map"

    fun itineraryDay(day: LocalDate) = "itinerary_day_" + day

    fun itineraryActivity(activityId: String) = "itinerary_activity_" + activityId

    fun itinerarySyncFailure(activityId: String) = "itinerary_sync_failure_" + activityId

    const val invite_description = "invite_description"
    const val invite_share = "invite_share"
    const val invite_copy = "invite_copy"
    const val invite_stop = "invite_stop"
    const val invite_stop_confirm = "invite_stop_confirm"
    const val invite_stop_failed = "invite_stop_failed"
    const val invite_new_link = "invite_new_link"
    const val invite_retry = "invite_retry"
    const val join_screen = "join_screen"
    const val join_button = "join_button"
    const val join_retry = "join_retry"
    const val join_back = "join_back"
    const val join_code_dialog = "join_code_dialog"
    const val join_code_field = "join_code_field"
    const val join_code_submit = "join_code_submit"
    const val join_loading = "join_loading"
    const val join_message = "join_message"

    const val invite_link_tab = "invite_link_tab"
    const val invite_friends_tab = "invite_friends_tab"
    const val invite_friends_list = "invite_friends_list"
    const val invite_friend_row_prefix = "invite_friend_row_"
    const val invite_friend_send_prefix = "invite_friend_send_"
    const val invite_friend_revoke_prefix = "invite_friend_revoke_"

    const val direct_invite_loading = "direct_invite_loading"
    const val direct_invite_error = "direct_invite_error"
    const val direct_invite_action_error = "direct_invite_action_error"
    const val direct_invite_profile_feedback = "direct_invite_profile_feedback"
    const val direct_invite_refresh = "direct_invite_refresh"
    const val incoming_invites_screen = "incoming_invites_screen"
    const val incoming_invites_list = "incoming_invites_list"
    const val incoming_invites_profile = ProfileTestTags.incoming_invites_profile
    const val incoming_invites_row_prefix = "incoming_invites_row_"
    const val incoming_invites_accept_prefix = "incoming_invites_accept_"
    const val incoming_invites_decline_prefix = "incoming_invites_decline_"
    const val incoming_invites_recovery = "incoming_invites_recovery"
    const val incoming_invites_retry = "incoming_invites_retry"
    const val incoming_invites_dismiss = "incoming_invites_dismiss"
    const val trip_history_retry = "trip_history_retry"
    const val heatmap_screen = HeatmapTestTags.heatmap_screen
    const val heatmap_back = HeatmapTestTags.heatmap_back
    const val heatmap_empty = HeatmapTestTags.heatmap_empty
    const val heatmap_loading = HeatmapTestTags.heatmap_loading
    const val heatmap_error = HeatmapTestTags.heatmap_error
    const val heatmap_country_prefix = HeatmapTestTags.heatmap_country_prefix

    const val trip_map_map = "trip_map_map"
    const val trip_map_compass = "trip_map_compass"
    const val trip_map_scale_bar = "trip_map_scale_bar"
    const val trip_map_logo = "trip_map_logo"
    const val trip_map_sharing_banner = "trip_map_sharing_banner"
    const val trip_overview_row_prefix = "trip_overview_row_"
    const val trip_map_sharing_button = "trip_map_sharing_button"
    const val trip_map_sharing_loading = "trip_map_sharing_loading"
    const val trip_map_share_location_sheet = "trip_map_share_location_sheet"
    const val trip_map_share_location_continue = "trip_map_share_location_continue"
    const val trip_map_share_location_not_now = "trip_map_share_location_not_now"
    const val trip_map_location_denied_sheet = "trip_map_location_denied_sheet"
    const val trip_map_location_denied_got_it = "trip_map_location_denied_got_it"
    const val trip_map_location_blocked_sheet = "trip_map_location_blocked_sheet"
    const val trip_map_location_blocked_open_settings = "trip_map_location_blocked_open_settings"
    const val trip_map_location_blocked_not_now = "trip_map_location_blocked_not_now"
    // Followed by the member's user ID, which is case-sensitive and so kept as is.
    const val trip_map_member_marker_prefix = "trip_map_member_marker_"
    const val trip_map_member_label_prefix = "trip_map_member_label_"
    const val trip_map_member_photo_prefix = "trip_map_member_photo_"
    const val trip_map_member_initial_prefix = "trip_map_member_initial_"
    const val trip_map_member_default_avatar_prefix = "trip_map_member_default_avatar_"
    const val trip_map_my_location = "trip_map_my_location"
    const val trip_map_loading = "trip_map_loading"
    const val trip_map_error = "trip_map_error"
    const val trip_map_retry = "trip_map_retry"
    const val trip_map_retry_activities = "trip_map_retry_activities"
    const val trip_map_show_all_locations = "trip_map_show_all_locations"
    const val trip_map_offline = "trip_map_offline"
    const val trip_map_location_error = "trip_map_location_error"
    const val trip_map_photo_marker_prefix = "trip_map_photo_marker_"
    const val trip_map_photo_marker_count = "trip_map_photo_marker_count"
    const val trip_map_photos_loading = "trip_map_photos_loading"
    const val trip_map_photos_empty = "trip_map_photos_empty"
    const val trip_map_photos_error = "trip_map_photos_error"
    const val trip_map_retry_photos = "trip_map_retry_photos"
    const val trip_map_activity_popup = "trip_map_activity_popup"
    const val trip_map_activity_directions = "trip_map_activity_directions"
    const val trip_map_stop_close = "trip_map_stop_close"
    const val trip_map_legend = "trip_map_legend"
    const val photos_screen = PhotosTestTags.photos_screen
    const val photos_title = PhotosTestTags.photos_title
    const val photos_banner = PhotosTestTags.photos_banner
    const val photos_summary = PhotosTestTags.photos_summary
    const val photos_progress = PhotosTestTags.photos_progress
    const val photos_failed_banner = PhotosTestTags.photos_failed_banner
    const val photos_retry_all = PhotosTestTags.photos_retry_all
    const val photos_empty = PhotosTestTags.photos_empty
    const val photos_take_photo = PhotosTestTags.photos_take_photo
    const val photos_item_prefix = PhotosTestTags.photos_item_prefix
    const val photos_status_prefix = PhotosTestTags.photos_status_prefix
    const val photos_retry_prefix = PhotosTestTags.photos_retry_prefix
    const val photos_add_from_gallery = PhotosTestTags.photos_add_from_gallery
    const val photos_importing = PhotosTestTags.photos_importing
    const val photos_import_cancel = PhotosTestTags.photos_import_cancel
    const val photos_filters = PhotosTestTags.photos_filters
    const val photos_filter_all = PhotosTestTags.photos_filter_all
    const val photos_filter_day_prefix = PhotosTestTags.photos_filter_day_prefix
    const val photos_uploaded_prefix = PhotosTestTags.photos_uploaded_prefix
    const val photos_gallery_loading = PhotosTestTags.photos_gallery_loading
    const val photos_gallery_error = PhotosTestTags.photos_gallery_error
    const val photos_pending_error = PhotosTestTags.photos_pending_error
    const val photos_pending_retry = PhotosTestTags.photos_pending_retry
    const val photos_gallery_retry = PhotosTestTags.photos_gallery_retry

    const val photo_viewer = PhotosTestTags.photo_viewer
    const val photo_viewer_image = PhotosTestTags.photo_viewer_image
    const val photo_viewer_close = PhotosTestTags.photo_viewer_close
    const val photo_viewer_caption = PhotosTestTags.photo_viewer_caption
    const val photo_viewer_previous = PhotosTestTags.photo_viewer_previous
    const val photo_viewer_next = PhotosTestTags.photo_viewer_next
    const val photo_viewer_position = PhotosTestTags.photo_viewer_position

    const val camera_rationale_sheet = PhotosTestTags.camera_rationale_sheet
    const val camera_rationale_continue = PhotosTestTags.camera_rationale_continue
    const val camera_rationale_not_now = PhotosTestTags.camera_rationale_not_now
    const val camera_denied_sheet = PhotosTestTags.camera_denied_sheet
    const val camera_denied_got_it = PhotosTestTags.camera_denied_got_it
    const val camera_blocked_sheet = PhotosTestTags.camera_blocked_sheet
    const val camera_blocked_open_settings = PhotosTestTags.camera_blocked_open_settings
    const val camera_blocked_not_now = PhotosTestTags.camera_blocked_not_now

    const val photo_preview = PhotosTestTags.photo_preview
    const val photo_preview_image = PhotosTestTags.photo_preview_image
    const val photo_preview_close = PhotosTestTags.photo_preview_close
    const val photo_preview_offline = PhotosTestTags.photo_preview_offline
    const val photo_preview_from_gallery = PhotosTestTags.photo_preview_from_gallery
    const val photo_preview_note = PhotosTestTags.photo_preview_note
    const val photo_preview_save = PhotosTestTags.photo_preview_save
    const val photo_preview_retake = PhotosTestTags.photo_preview_retake
    const val photo_preview_error = PhotosTestTags.photo_preview_error
    const val photo_preview_date_unknown = PhotosTestTags.photo_preview_date_unknown
    const val photo_preview_location = PhotosTestTags.photo_preview_location
  }
}
