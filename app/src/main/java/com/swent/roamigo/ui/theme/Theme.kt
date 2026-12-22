// AI assistance was used for implementation support.
package com.swent.roamigo.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

internal val LightColorScheme =
    lightColorScheme(
        primary = Lagoon,
        onPrimary = Paper,
        primaryContainer = LagoonMist,
        onPrimaryContainer = LagoonPressed,
        secondary = Sun,
        onSecondary = Ink,
        secondaryContainer = SunSoft,
        onSecondaryContainer = SunText,
        tertiary = Coral,
        onTertiary = Paper,
        tertiaryContainer = CoralSoft,
        onTertiaryContainer = CoralText,
        error = Danger,
        onError = Paper,
        errorContainer = DangerSoft,
        onErrorContainer = CoralText,
        background = Canvas,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = PaperSubtle,
        onSurfaceVariant = InkMuted,
        surfaceTint = Lagoon,
        surfaceDim = CanvasDeep,
        surfaceBright = Paper,
        surfaceContainerLowest = Paper,
        surfaceContainerLow = Paper,
        surfaceContainer = PaperSubtle,
        surfaceContainerHigh = CanvasDeep,
        surfaceContainerHighest = CanvasDeep,
        outline = InkMuted,
        outlineVariant = Border,
        inverseSurface = Ink,
        inverseOnSurface = Paper,
        inversePrimary = LagoonLight,
    )

/** Dark palette from the "Dark mode" frames of the Figma file (bg/surface #191d21 and so on). */
internal val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF8A99A4),
        onPrimary = Color(0xFF191D21),
        primaryContainer = Color(0xFF2A3137),
        onPrimaryContainer = Color(0xFFE9ECEE),
        secondary = Color(0xFFE2A04A),
        onSecondary = Color(0xFF191D21),
        secondaryContainer = Color(0xFF3A2E1B),
        onSecondaryContainer = Color(0xFFE8BC74),
        tertiary = Color(0xFFE0897C),
        onTertiary = Color(0xFF191D21),
        tertiaryContainer = Color(0xFF3A2421),
        onTertiaryContainer = Color(0xFFF0B0A6),
        error = Color(0xFFF0948A),
        onError = Color(0xFF191D21),
        errorContainer = Color(0xFF3A1F1D),
        onErrorContainer = Color(0xFFF5B5AD),
        background = Color(0xFF191D21),
        onBackground = Color(0xFFE9ECEE),
        surface = Color(0xFF191D21),
        onSurface = Color(0xFFE9ECEE),
        surfaceVariant = Color(0xFF22272C),
        onSurfaceVariant = Color(0xFF9AA1A5),
        surfaceTint = Color(0xFF8A99A4),
        surfaceDim = Color(0xFF14171A),
        surfaceBright = Color(0xFF2A3137),
        surfaceContainerLowest = Color(0xFF14171A),
        surfaceContainerLow = Color(0xFF191D21),
        surfaceContainer = Color(0xFF22272C),
        surfaceContainerHigh = Color(0xFF2A3137),
        surfaceContainerHighest = Color(0xFF30363C),
        outline = Color(0xFF6B757C),
        outlineVariant = Color(0xFF30363C),
        inverseSurface = Color(0xFFE9ECEE),
        inverseOnSurface = Color(0xFF191D21),
        inversePrimary = Color(0xFF404B53),
    )

/** Applies the Roamigo colours, typography and shapes to [content]. */
@Composable
fun RoamigoTheme(content: @Composable () -> Unit) {
  val darkTheme = isSystemInDarkTheme()
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as Activity).window
      WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
    }
  }

  MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = Shapes,
      content = content,
  )
}
