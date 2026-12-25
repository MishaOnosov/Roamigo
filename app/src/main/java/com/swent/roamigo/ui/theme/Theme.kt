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

/** The dark side of the Coast palette. */
internal val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF6CC3DF),
        onPrimary = Color(0xFF0F1A21),
        primaryContainer = Color(0xFF20323D),
        onPrimaryContainer = Color(0xFFE8F0F4),
        secondary = Color(0xFFF2A65A),
        onSecondary = Color(0xFF0F1A21),
        secondaryContainer = Color(0xFF4A2A1A),
        onSecondaryContainer = Color(0xFFFFC3A1),
        tertiary = Color(0xFFE0897C),
        onTertiary = Color(0xFF0F1A21),
        tertiaryContainer = Color(0xFF3A2421),
        onTertiaryContainer = Color(0xFFF0B0A6),
        error = Color(0xFFF0948A),
        onError = Color(0xFF0F1A21),
        errorContainer = Color(0xFF3A1F1D),
        onErrorContainer = Color(0xFFF5B5AD),
        background = Color(0xFF0F1A21),
        onBackground = Color(0xFFE8F0F4),
        surface = Color(0xFF0F1A21),
        onSurface = Color(0xFFE8F0F4),
        surfaceVariant = Color(0xFF18262F),
        onSurfaceVariant = Color(0xFFA3B4BE),
        surfaceTint = Color(0xFF6CC3DF),
        surfaceDim = Color(0xFF0A1319),
        surfaceBright = Color(0xFF20323D),
        surfaceContainerLowest = Color(0xFF0A1319),
        surfaceContainerLow = Color(0xFF0F1A21),
        surfaceContainer = Color(0xFF18262F),
        surfaceContainerHigh = Color(0xFF20323D),
        surfaceContainerHighest = Color(0xFF2B3F4B),
        outline = Color(0xFF6F8592),
        outlineVariant = Color(0xFF2B3F4B),
        inverseSurface = Color(0xFFE8F0F4),
        inverseOnSurface = Color(0xFF0F1A21),
        inversePrimary = Color(0xFF0B5E7A),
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
      WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
          darkStatusBarIcons(darkTheme)
    }
  }

  MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = Shapes,
      content = content,
  )
}
