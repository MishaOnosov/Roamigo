// AI assistance was used for implementation support.
package com.swent.roamigo.shared

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.nunito
import org.jetbrains.compose.resources.Font

// The light half of the Coast palette, copied from the Android theme for the trial.
private val Colors =
    lightColorScheme(
        primary = Color(0xFF0B5E7A),
        onPrimary = Color(0xFFFBFCFD),
        secondary = Color(0xFFF2A65A),
        onSecondary = Color(0xFF14293A),
        background = Color(0xFFFBFCFD),
        surface = Color(0xFFFBFCFD),
        onSurface = Color(0xFF14293A),
        onSurfaceVariant = Color(0xFF526573),
    )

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
  MaterialTheme(colorScheme = Colors, typography = typography, content = content)
}
