// AI assistance was used for implementation support.
package com.swent.roamigo.ui.trip.creation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.swent.roamigo.ui.theme.LagoonLight
import com.swent.roamigo.ui.theme.Sun
import com.swent.roamigo.ui.theme.SunSoft
import kotlin.random.Random

private const val PIECES = 60
private const val FALL_MILLIS = 2600

/** The last part of the fall, during which the pieces fade out. */
private const val FADE_PART = 0.25f

private data class Piece(val x: Float, val y: Float, val turn: Float, val color: Color)

/** Confetti that falls once over the top of the screen and fades away. It is decoration only. */
@Composable
internal fun Confetti(modifier: Modifier = Modifier) {
  // Saved so that turning the phone does not celebrate again.
  var fallen by rememberSaveable { mutableStateOf(false) }
  val progress = remember { Animatable(if (fallen) 1f else 0f) }
  LaunchedEffect(Unit) {
    progress.animateTo(1f, tween(FALL_MILLIS, easing = LinearOutSlowInEasing))
    fallen = true
  }
  val pieces = remember {
    val random = Random(7)
    val colors = listOf(Sun, SunSoft, LagoonLight, Color(0xFFE0897C), Color.White)
    List(PIECES) {
      Piece(random.nextFloat(), random.nextFloat(), random.nextFloat() * 180f, colors[it % 5])
    }
  }
  Canvas(modifier.fillMaxSize()) {
    // Gone by the end, so that nothing stays over the title and the buttons.
    val alpha = ((1f - progress.value) / FADE_PART).coerceIn(0f, 1f)
    if (alpha == 0f) return@Canvas
    pieces.forEach { piece ->
      // Every piece starts above the screen and ends in the upper half.
      val end = piece.y * size.height * 0.5f
      val start = end - size.height * 0.6f
      val y = start + (end - start) * progress.value
      val x = piece.x * size.width
      val box = Size(7.dp.toPx(), 12.dp.toPx())
      rotate(piece.turn + 360f * progress.value, Offset(x, y)) {
        drawRoundRect(piece.color, Offset(x, y), box, CornerRadius(2.dp.toPx()), alpha = alpha)
      }
    }
  }
}
