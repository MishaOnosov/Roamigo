// Implemented with assistance from Claude (Anthropic) and OpenAI Codex.
package com.swent.roamigo.ui.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swent.roamigo.ui.theme.Spacing

/** Space between the top of the map and its first banner, and on the sides of the banners. */
internal val TripMapBannersPadding = Spacing.medium

/**
 * Padding of the Mapbox compass and scale bar, given the height of the banners stacked over the top
 * of the map, so that they stay visible and the compass can be tapped.
 *
 * The ornaments sit [Spacing.medium] below the last banner, or [Spacing.medium] from the top of the
 * map when no banner is shown, and [Spacing.medium] from its sides.
 *
 * @param bannersHeight height of the banners, without the padding around them, or zero if none.
 */
internal fun tripMapOrnamentPadding(bannersHeight: Dp): PaddingValues {
  val top =
      if (bannersHeight > 0.dp) TripMapBannersPadding + bannersHeight + Spacing.medium
      else Spacing.medium
  return PaddingValues(start = Spacing.medium, top = top, end = Spacing.medium)
}

/**
 * The height at the top of the map that the camera keeps free, so that the banners do not hide the
 * pins it frames. It is limited to a part of [mapHeight]: a short map would have no room left.
 */
internal fun tripMapCameraTopInset(bannersHeight: Dp, mapHeight: Dp): Dp =
    if (bannersHeight <= 0.dp) 0.dp
    else (TripMapBannersPadding + bannersHeight).coerceAtMost(mapHeight * MAX_CAMERA_TOP_INSET)

private const val MAX_CAMERA_TOP_INSET = 0.35f

/** Mapbox's default padding around its logo, kept so that the logo does not move. */
internal val MapboxLogoPadding = 4.dp

/**
 * Whether a Mapbox ornament of [ornamentHeight], placed with [padding] at the top of a map of
 * [mapHeight], ends at least [Spacing.medium] above the Mapbox logo at the bottom of the map and
 * the actions stacked over that logo.
 *
 * In a short map, such as in landscape on a small phone, the banners push the ornaments down onto
 * the logo, which must stay visible, or off the map. The ornaments are then left out rather than
 * drawn over the banners, the logo or the actions.
 *
 * @param padding padding of the ornament, from [tripMapOrnamentPadding].
 * @param logoAreaHeight height of the band kept free for the logo, from the bottom of the map.
 * @param bottomActionsHeight height of the snackbar and buttons at the bottom of the map, or zero
 *   if none is shown.
 */
internal fun tripMapOrnamentFits(
    padding: PaddingValues,
    ornamentHeight: Dp,
    mapHeight: Dp,
    logoAreaHeight: Dp,
    bottomActionsHeight: Dp,
): Boolean {
  val bottomContentTop = mapHeight - logoAreaHeight - bottomActionsHeight
  return padding.calculateTopPadding() + ornamentHeight + Spacing.medium <= bottomContentTop
}

/**
 * Whether the legend, stacked over the Mapbox logo and the actions, stays [Spacing.medium] below
 * the compass and scale bar. On a shorter map the legend is left out first, so that it never takes
 * the place of an ornament.
 *
 * @param ornamentsHeight height of the taller of the compass and the scale bar.
 * @param legendHeight height of the legend, or zero before it is first measured.
 */
internal fun tripMapLegendFits(
    padding: PaddingValues,
    ornamentsHeight: Dp,
    legendHeight: Dp,
    mapHeight: Dp,
    logoAreaHeight: Dp,
    bottomActionsHeight: Dp,
): Boolean =
    tripMapOrnamentFits(
        padding = padding,
        ornamentHeight = ornamentsHeight,
        mapHeight = mapHeight,
        logoAreaHeight = logoAreaHeight,
        bottomActionsHeight = bottomActionsHeight + legendHeight,
    )
