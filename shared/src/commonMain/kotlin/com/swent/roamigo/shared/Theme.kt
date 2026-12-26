// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.nunito
import com.swent.roamigo.ui.theme.DarkColorScheme
import com.swent.roamigo.ui.theme.LightColorScheme
import com.swent.roamigo.ui.theme.Shapes
import org.jetbrains.compose.resources.Font

/** Keeps white text readable even over a white photo. */
internal val photoShade =
    Brush.verticalGradient(listOf(Color(0x9906171F), Color(0x9906171F), Color(0xE606171F)))

@Composable
private fun nunito(): FontFamily =
    FontFamily(
        listOf(
                FontWeight.Normal,
                FontWeight.Medium,
                FontWeight.SemiBold,
                FontWeight.Bold,
                FontWeight.ExtraBold,
            )
            .map {
              Font(
                  Res.font.nunito,
                  weight = it,
                  variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)),
              )
            }
    )

/** The same type scale as the Android app's `Typography`. */
@Composable
private fun roamigoTypography(): Typography {
  val family = nunito()

  fun style(size: Int, weight: FontWeight, lineHeight: TextUnit = TextUnit.Unspecified) =
      TextStyle(
          fontFamily = family,
          fontWeight = weight,
          fontSize = size.sp,
          lineHeight = lineHeight,
          letterSpacing = 0.sp,
      )

  return Typography(
      displayLarge = style(40, FontWeight.ExtraBold),
      displayMedium = style(34, FontWeight.ExtraBold),
      displaySmall = style(30, FontWeight.ExtraBold),
      headlineLarge = style(32, FontWeight.ExtraBold),
      headlineMedium = style(30, FontWeight.ExtraBold),
      headlineSmall = style(24, FontWeight.ExtraBold),
      titleLarge = style(30, FontWeight.ExtraBold),
      titleMedium = style(16, FontWeight.SemiBold),
      titleSmall = style(15, FontWeight.SemiBold),
      bodyLarge = style(15, FontWeight.Normal, 20.25.sp),
      bodyMedium = style(14, FontWeight.Normal, 18.9.sp),
      bodySmall = style(12, FontWeight.Normal, 16.2.sp),
      labelLarge = style(15, FontWeight.SemiBold),
      labelMedium = style(12, FontWeight.Medium),
      labelSmall = style(11, FontWeight.Medium),
  )
}

@Composable
internal fun RoamigoTheme(content: @Composable () -> Unit) {
  MaterialTheme(
      colorScheme = if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme,
      typography = roamigoTypography(),
      shapes = Shapes,
      content = content,
  )
}
