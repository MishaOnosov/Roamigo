// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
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
        listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
          Font(
              Res.font.nunito,
              weight = it,
              variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)),
          )
        }
    )

@Composable
internal fun RoamigoTheme(content: @Composable () -> Unit) {
  val family = nunito()
  val base = Typography()
  val typography =
      base.copy(
          displayLarge =
              base.displayLarge.copy(
                  fontFamily = family,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 40.sp,
                  lineHeight = 48.sp,
              ),
          titleMedium =
              base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
          titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
          bodyLarge = base.bodyLarge.copy(fontFamily = family),
          labelSmall = base.labelSmall.copy(fontFamily = family),
      )
  MaterialTheme(
      colorScheme = if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme,
      typography = typography,
      shapes = Shapes,
      content = content,
  )
}
