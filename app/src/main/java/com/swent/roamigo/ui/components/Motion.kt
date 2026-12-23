// AI assistance was used for implementation support.
@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.swent.roamigo.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

// Compose scales every animation here, delays included, by the system animator duration setting.

/** The layout in which the trip card grows into the trip screen; `null` without one. */
internal val LocalSharedTripScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The visibility of the current destination, which drives the shared trip bounds. */
internal val LocalTripVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Marks the card and the header of the trip [tripId] as the same surface between two screens. */
@Composable
internal fun Modifier.sharedTripBounds(tripId: String?): Modifier {
  val shared = LocalSharedTripScope.current
  val visibility = LocalTripVisibilityScope.current
  if (shared == null || visibility == null || tripId == null) return this
  return with(shared) {
    this@sharedTripBounds.sharedBounds(rememberSharedContentState("trip-$tripId"), visibility)
  }
}

/**
 * Fades and lifts a card into place the first time it is shown, each [index] a little after the one
 * above it. Cards further down appear at once, so scrolling never waits for them.
 */
@Composable
internal fun Modifier.entrance(index: Int): Modifier {
  var entered by rememberSaveable { mutableStateOf(index > LAST_STAGGERED_INDEX) }
  val progress = remember { Animatable(if (entered) 1f else 0f) }
  LaunchedEffect(Unit) {
    entered = true
    progress.animateTo(1f, tween(ENTRANCE_MILLIS, delayMillis = index * STAGGER_MILLIS))
  }
  return graphicsLayer {
    alpha = progress.value
    translationY = (1f - progress.value) * ENTRANCE_OFFSET.toPx()
  }
}

/** Shrinks a button while it is pressed and gives a light tick when the press completes. */
@Composable
internal fun Modifier.pressFeedback(source: InteractionSource): Modifier {
  val pressed by source.collectIsPressedAsState()
  val haptics = LocalHapticFeedback.current
  LaunchedEffect(source, haptics) {
    source.interactions.collect {
      if (it is PressInteraction.Release) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    }
  }
  val scale by
      animateFloatAsState(
          if (pressed) PRESSED_SCALE else 1f,
          spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
          label = "press scale",
      )
  return graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/** The filled button of a screen's main action, with [pressFeedback]. */
@Composable
internal fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
  val source = remember { MutableInteractionSource() }
  Button(
      onClick = onClick,
      modifier = modifier.pressFeedback(source),
      enabled = enabled,
      shape = shape,
      colors = colors,
      contentPadding = contentPadding,
      interactionSource = source,
      content = content,
  )
}

private const val ENTRANCE_MILLIS = 320
private const val STAGGER_MILLIS = 60
private const val LAST_STAGGERED_INDEX = 6
private const val PRESSED_SCALE = 0.96f
private val ENTRANCE_OFFSET = 32.dp
