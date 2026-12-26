package com.swent.roamigo.ui.trips.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.swent.roamigo.model.destination.DestinationPhoto
import com.swent.roamigo.resources.C
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.home_ic_add
import com.swent.roamigo.shared.resources.home_trip_ready_photo_credit
import com.swent.roamigo.shared.resources.home_trips_duration_days
import com.swent.roamigo.shared.resources.home_trips_invite
import com.swent.roamigo.shared.resources.home_trips_stop_count
import com.swent.roamigo.shared.resources.trips_in_progress
import com.swent.roamigo.shared.resources.trips_more_members
import com.swent.roamigo.shared.resources.trips_open_today
import com.swent.roamigo.shared.resources.trips_open_trip
import com.swent.roamigo.shared.resources.trips_starts_in_days
import com.swent.roamigo.shared.resources.trips_starts_today
import com.swent.roamigo.shared.resources.trips_traveler_count
import com.swent.roamigo.ui.components.PhotoCreditsDialog
import com.swent.roamigo.ui.components.markNotImplemented
import com.swent.roamigo.ui.components.sharedTripBounds
import com.swent.roamigo.ui.trips.HomeHeroPhoto
import com.swent.roamigo.ui.trips.MainTripBadge
import com.swent.roamigo.ui.trips.MainTripUiModel
import com.swent.roamigo.ui.trips.TripsPhotoButton
import com.swent.roamigo.ui.trips.WeatherChipUiModel
import com.swent.roamigo.ui.trips.homeScreenHeightDp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Displays the featured trip, its details, and invite action. */
@Composable
fun MainTripCard(
    trip: MainTripUiModel,
    image: (@Composable (Modifier) -> Unit)?,
    photo: DestinationPhoto? = null,
    onInviteClick: () -> Unit,
    onOpenTrip: () -> Unit,
    photoAttempt: Int = 0,
    onPhotoLoadError: (DestinationPhoto) -> Unit = {},
    weather: WeatherChipUiModel? = null,
    header: (@Composable () -> Unit)? = null,
) {
  // With a header the card is the top of the screen: edge to edge, under the status bar.
  val hero = header != null
  val shape =
      if (hero) RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
      else MaterialTheme.shapes.large
  var imageLoaded by remember(photo?.imageUrl, photoAttempt) { mutableStateOf(false) }
  var showCredits by remember(photo?.imageUrl) { mutableStateOf(false) }
  // The header lies over the card, not inside it, so it is not read or tapped as part of the card.
  var headerHeight by remember { mutableIntStateOf(0) }
  Box(Modifier.fillMaxWidth()) {
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .sharedTripBounds(trip.id)
                .shadow(14.dp, shape)
                .clip(shape)
                .clickable(onClick = onOpenTrip)
                .semantics { testTag = C.Tag.trips_main_trip_card }
    ) {
      TripImage(image = image, modifier = Modifier.matchParentSize())
      if (photo != null) {
        key(photoAttempt) {
          HomeHeroPhoto(
              url = photo.imageUrl,
              modifier = Modifier.matchParentSize(),
              onSuccess = { imageLoaded = true },
              onError = {
                imageLoaded = false
                onPhotoLoadError(photo)
              },
          )
        }
      }

      // The card grows with its text, so nothing is cut at large font sizes.
      Column(
          modifier = Modifier.fillMaxWidth().heightIn(min = heroHeight(hero)),
          verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Above the scrim, which starts higher than the text and would dim the badge.
        Column(Modifier.zIndex(1f).fillMaxWidth()) {
          if (header != null) {
            Spacer(Modifier.height(with(LocalDensity.current) { headerHeight.toDp() }))
          }
          Row(
              modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, end = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Box(modifier = Modifier.weight(1f).padding(top = 12.dp, end = 8.dp)) {
              trip.badge?.let { TripBadge(it) }
            }
            if (imageLoaded && photo != null) PhotoCreditsButton(onClick = { showCredits = true })
          }
        }

        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .photoTextScrim()
                    .padding(start = 20.dp, top = SCRIM_PADDING, end = 20.dp, bottom = 14.dp)
        ) {
          Text(
              text = trip.name,
              modifier = Modifier.testTag(C.Tag.trips_main_trip_name),
              style =
                  if (hero) MaterialTheme.typography.displayLarge
                  else MaterialTheme.typography.displayMedium,
              color = PhotoTextColor,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
          )

          Spacer(modifier = Modifier.height(4.dp))

          val durationText =
              pluralStringResource(
                  Res.plurals.home_trips_duration_days,
                  trip.durationDays,
                  trip.durationDays,
              )

          val stopsText =
              pluralStringResource(
                  Res.plurals.home_trips_stop_count,
                  trip.stopCount,
                  trip.stopCount,
              )

          Text(
              text = "${trip.dateRange}, $durationText, $stopsText",
              modifier = Modifier.testTag(C.Tag.trips_main_trip_dates),
              style = MaterialTheme.typography.bodyMedium,
              color = PhotoTextColor,
          )

          Spacer(modifier = Modifier.height(4.dp))

          CardFooter(
              weather = weather?.let { chip -> { WeatherChip(chip) } },
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              MemberAvatars(trip.memberInitials, trip.memberCount)

              if (trip.canInvite) {
                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    onClick = onInviteClick,
                    modifier =
                        Modifier.markNotImplemented(onInviteClick).semantics {
                          testTag = C.Tag.trips_invite_button
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                  Row(
                      modifier =
                          Modifier.padding(
                              horizontal = 12.dp,
                              vertical = 6.dp,
                          ),
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.home_ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = stringResource(Res.string.home_trips_invite),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }

          if (hero) {
            Spacer(modifier = Modifier.height(14.dp))
            TripsPhotoButton(
                text =
                    stringResource(
                        if (
                            trip.badge == MainTripBadge.InProgress ||
                                trip.badge == MainTripBadge.StartsToday
                        )
                            Res.string.trips_open_today
                        else Res.string.trips_open_trip
                    ),
                onClick = onOpenTrip,
                container = MaterialTheme.colorScheme.secondary,
                content = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag(C.Tag.trips_open_button),
            )
          }
        }
      }
    }
    if (header != null) {
      val scrim = MaterialTheme.colorScheme.scrim
      Box(
          Modifier.fillMaxWidth()
              .background(
                  Brush.verticalGradient(
                      listOf(scrim.copy(alpha = PHOTO_TEXT_SCRIM_ALPHA), scrim.copy(alpha = 0f))
                  )
              )
              .onSizeChanged { headerHeight = it.height }
              .statusBarsPadding()
              .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp)
      ) {
        header()
      }
    }
  }
  if (showCredits && photo != null && imageLoaded) {
    PhotoCreditsDialog(
        title = photo.title,
        creator = photo.creator,
        credit = photo.credit,
        license = photo.license,
        sourceUrl = photo.sourceUrl,
        licenseUrl = photo.licenseUrl,
        onDismiss = { showCredits = false },
    )
  }
}

/** Most of a tall screen, and less on a short one so the next activity stays in view. */
@Composable
private fun heroHeight(edgeToEdge: Boolean): Dp {
  val screen = homeScreenHeightDp()
  return if (edgeToEdge) (screen * 0.68f).dp.coerceIn(320.dp, 620.dp)
  else (screen * 0.45f).dp.coerceIn(192.dp, 400.dp)
}

/** How soon the trip starts, or that it is under way. */
@Composable
private fun TripBadge(badge: MainTripBadge) {
  Surface(
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Text(
        text =
            when (badge) {
              MainTripBadge.InProgress -> stringResource(Res.string.trips_in_progress)
              MainTripBadge.StartsToday -> stringResource(Res.string.trips_starts_today)
              is MainTripBadge.StartsIn ->
                  pluralStringResource(Res.plurals.trips_starts_in_days, badge.days, badge.days)
            },
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
    )
  }
}

/** Opens the credits of the photo. It sits above the scrim, so it brings its own background. */
@Composable
private fun PhotoCreditsButton(onClick: () -> Unit) {
  Box(
      modifier =
          Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.scrim.copy(alpha = PHOTO_TEXT_SCRIM_ALPHA))
              .clickable(role = Role.Button, onClick = onClick)
              .padding(horizontal = 10.dp, vertical = 5.dp)
  ) {
    Text(
        text = stringResource(Res.string.home_trip_ready_photo_credit),
        style = MaterialTheme.typography.labelSmall,
        color = PhotoTextColor,
    )
  }
}

/**
 * Overlapping circles with the initials of the first members, and how many more there are. Members
 * without a known name have no initial and are only counted.
 */
@Composable
private fun MemberAvatars(initials: List<String>, memberCount: Int) {
  if (initials.isEmpty()) return

  val travelers = pluralStringResource(Res.plurals.trips_traveler_count, memberCount, memberCount)
  Row(
      modifier =
          Modifier.clearAndSetSemantics {
            contentDescription = travelers
            testTag = C.Tag.trips_member_avatars
          },
      horizontalArrangement = Arrangement.spacedBy((-8).dp),
  ) {
    val colors = MaterialTheme.colorScheme
    initials.forEachIndexed { index, initial ->
      when (index % 3) {
        0 -> MemberCircle(initial, colors.secondary, colors.onSecondary)
        1 -> MemberCircle(initial, colors.primary, colors.onPrimary)
        else -> MemberCircle(initial, colors.tertiary, colors.onTertiary)
      }
    }
    val others = memberCount - initials.size
    if (others > 0) {
      MemberCircle(
          stringResource(Res.string.trips_more_members, others),
          colors.surfaceVariant,
          colors.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MemberCircle(text: String, color: Color, contentColor: Color) {
  // The circle follows the font size, so its text is not cut when the user enlarges it.
  val size = with(LocalDensity.current) { maxOf(32.dp, 28.sp.toDp()) }
  Box(
      modifier =
          Modifier.size(size)
              .clip(CircleShape)
              .background(color)
              .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
      contentAlignment = Alignment.Center,
  ) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
        maxLines = 1,
    )
  }
}

/**
 * Text over a photo is light in both schemes: the scrim under it is dark in both, while the "on"
 * roles of the dark scheme are dark.
 */
val PhotoTextColor = Color.White

/** Darkens even a white photo enough for [PhotoTextColor] to reach 4.5:1 on it. */
const val PHOTO_TEXT_SCRIM_ALPHA = 0.6f

/** The space kept above the text, by the end of which the scrim is at its full strength. */
private val SCRIM_PADDING = 28.dp

/** How far above that space the scrim starts, so that it fades in without a visible edge. */
private val SCRIM_OVERHANG = 56.dp

/**
 * Darkens what is behind the text. It is drawn from the height of the text, not of the card, so
 * that all of the text is on the full scrim at any font size.
 */
@Composable
private fun Modifier.photoTextScrim(): Modifier {
  val scrim = MaterialTheme.colorScheme.scrim
  return drawBehind {
    val top = -SCRIM_OVERHANG.toPx()
    drawRect(
        Brush.verticalGradient(
            listOf(scrim.copy(alpha = 0f), scrim.copy(alpha = PHOTO_TEXT_SCRIM_ALPHA)),
            startY = top,
            endY = SCRIM_PADDING.toPx(),
        ),
        topLeft = Offset(0f, top),
        size = Size(size.width, size.height - top),
    )
  }
}

/**
 * The avatars and the invite button, and the weather chip at the far end of the same row when there
 * is room for it. On a narrow screen or at a large font the chip moves to a second line below, at
 * the far end, so it never covers the invite button and is not lost for the people who use those
 * settings.
 */
@Composable
private fun CardFooter(
    weather: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
  Layout(
      content = {
        Box { actions() }
        weather?.let { Box { it() } }
      },
      modifier = modifier.fillMaxWidth(),
  ) { measurables, constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val main = measurables[0].measure(loose)
    val chip = measurables.getOrNull(1)?.measure(loose)
    val gap = 12.dp.roundToPx()
    val beside = chip == null || main.width + gap + chip.width <= constraints.maxWidth
    val height =
        when {
          chip == null -> main.height
          beside -> maxOf(main.height, chip.height)
          else -> main.height + gap + chip.height
        }
    layout(constraints.maxWidth, height) {
      if (chip == null || beside) {
        main.placeRelative(0, (height - main.height) / 2)
        chip?.placeRelative(constraints.maxWidth - chip.width, (height - chip.height) / 2)
      } else {
        main.placeRelative(0, 0)
        chip.placeRelative(constraints.maxWidth - chip.width, main.height + gap)
      }
    }
  }
}
