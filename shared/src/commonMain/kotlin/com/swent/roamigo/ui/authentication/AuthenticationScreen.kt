// AI assistance was used for implementation support.
package com.swent.roamigo.ui.authentication

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.shared.resources.Res
import com.swent.roamigo.shared.resources.auth_amsterdam
import com.swent.roamigo.shared.resources.auth_barcelona
import com.swent.roamigo.shared.resources.auth_belem
import com.swent.roamigo.shared.resources.auth_benefit_find
import com.swent.roamigo.shared.resources.auth_benefit_find_title
import com.swent.roamigo.shared.resources.auth_benefit_plan
import com.swent.roamigo.shared.resources.auth_benefit_plan_title
import com.swent.roamigo.shared.resources.auth_benefit_vote
import com.swent.roamigo.shared.resources.auth_benefit_vote_title
import com.swent.roamigo.shared.resources.auth_brand
import com.swent.roamigo.shared.resources.auth_bridge
import com.swent.roamigo.shared.resources.auth_cancelled_description
import com.swent.roamigo.shared.resources.auth_credentials_failed
import com.swent.roamigo.shared.resources.auth_error_description
import com.swent.roamigo.shared.resources.auth_error_title
import com.swent.roamigo.shared.resources.auth_google_sign_in
import com.swent.roamigo.shared.resources.auth_heading
import com.swent.roamigo.shared.resources.auth_invalid_credential
import com.swent.roamigo.shared.resources.auth_lisbon
import com.swent.roamigo.shared.resources.auth_lx_factory
import com.swent.roamigo.shared.resources.auth_market
import com.swent.roamigo.shared.resources.auth_monte
import com.swent.roamigo.shared.resources.auth_network_error
import com.swent.roamigo.shared.resources.auth_no_credentials
import com.swent.roamigo.shared.resources.auth_porto
import com.swent.roamigo.shared.resources.auth_prague
import com.swent.roamigo.shared.resources.auth_rome
import com.swent.roamigo.shared.resources.auth_sign_in_cancelled
import com.swent.roamigo.shared.resources.auth_signing_in
import com.swent.roamigo.shared.resources.auth_tagline
import com.swent.roamigo.shared.resources.auth_terms
import com.swent.roamigo.shared.resources.auth_tram
import com.swent.roamigo.shared.resources.auth_try_again
import com.swent.roamigo.shared.resources.home_auth_amsterdam
import com.swent.roamigo.shared.resources.home_auth_barcelona
import com.swent.roamigo.shared.resources.home_auth_belem
import com.swent.roamigo.shared.resources.home_auth_bridge
import com.swent.roamigo.shared.resources.home_auth_lisbon
import com.swent.roamigo.shared.resources.home_auth_logo_mark
import com.swent.roamigo.shared.resources.home_auth_logo_wordmark
import com.swent.roamigo.shared.resources.home_auth_lx_factory
import com.swent.roamigo.shared.resources.home_auth_market
import com.swent.roamigo.shared.resources.home_auth_monte
import com.swent.roamigo.shared.resources.home_auth_porto
import com.swent.roamigo.shared.resources.home_auth_prague
import com.swent.roamigo.shared.resources.home_auth_rome
import com.swent.roamigo.shared.resources.home_auth_tram
import com.swent.roamigo.shared.resources.home_google_g
import com.swent.roamigo.shared.resources.home_ic_check
import com.swent.roamigo.shared.resources.home_ic_pin
import com.swent.roamigo.shared.resources.home_ic_users
import com.swent.roamigo.ui.theme.Lagoon
import com.swent.roamigo.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Connects [authRepository] to [AuthenticationScreen] and forwards successful sign-in.
 *
 * @param onSignInClick starts the platform's way of signing in on the screen's ViewModel.
 */
@Composable
fun AuthenticationRoute(
    authRepository: AuthRepository,
    onSignedIn: () -> Unit,
    onSignInClick: (AuthenticationViewModel) -> Unit,
    modifier: Modifier = Modifier,
    notice: String? = null,
) {
  val authViewModel = viewModel { AuthenticationViewModel(authRepository) }
  val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
  val currentOnSignedIn by rememberUpdatedState(onSignedIn)

  LaunchedEffect(uiState.user) { uiState.user?.let { currentOnSignedIn() } }

  AuthenticationScreen(
      uiState = uiState,
      onSignInClick = { onSignInClick(authViewModel) },
      modifier = modifier,
      notice = notice,
  )
}

/**
 * Renders authentication state and forwards the Google sign-in action to its owner.
 *
 * @param notice says above the button what is different about signing in, when something is.
 */
@Composable
fun AuthenticationScreen(
    uiState: AuthenticationUiState,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    notice: String? = null,
) {
  BoxWithConstraints(
      modifier
          .testTag(AuthenticationScreenTestTags.screen)
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
  ) {
    val density = LocalDensity.current
    var heroHeight by remember { mutableStateOf(0.dp) }
    // One row of photos leaves the text and the button closer on short screens.
    val showSights = maxHeight >= TALL_SCREEN_MIN_HEIGHT
    val contentMinHeight = (maxHeight - heroHeight).coerceAtLeast(0.dp)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
      AuthenticationHero(
          showSights = showSights,
          Modifier.onSizeChanged { heroHeight = with(density) { it.height.toDp() } },
      )
      Column(
          Modifier.fillMaxWidth()
              .heightIn(min = contentMinHeight)
              .padding(horizontal = Spacing.extraLarge, vertical = 28.dp),
          verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
              stringResource(Res.string.auth_heading),
              modifier = Modifier.testTag(AuthenticationScreenTestTags.heading),
              color = MaterialTheme.colorScheme.onSurface,
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
          )
          BenefitRow(
              painterResource(Res.drawable.home_ic_users),
              Res.string.auth_benefit_plan_title,
              Res.string.auth_benefit_plan,
          )
          BenefitRow(
              painterResource(Res.drawable.home_ic_check),
              Res.string.auth_benefit_vote_title,
              Res.string.auth_benefit_vote,
          )
          BenefitRow(
              painterResource(Res.drawable.home_ic_pin),
              Res.string.auth_benefit_find_title,
              Res.string.auth_benefit_find,
          )
        }
        Spacer(Modifier.height(Spacing.large))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          uiState.error?.let { AuthenticationFeedback(it) }
          notice?.let {
            Text(
                it,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
          }
          GoogleSignInButton(uiState, onSignInClick)
          Text(
              stringResource(Res.string.auth_terms),
              modifier = Modifier.fillMaxWidth(),
              textAlign = TextAlign.Center,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              style =
                  MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.85.sp),
          )
        }
      }
    }
  }
}

/** Below this window height the hero keeps a single row of photos. */
private val TALL_SCREEN_MIN_HEIGHT = 600.dp

/** One reason to use the app: a decorative [icon], a [title] and one line of [text]. */
@Composable
private fun BenefitRow(icon: Painter, title: StringResource, text: StringResource) {
  Row(
      Modifier.fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
          .heightIn(min = 56.dp)
          .padding(horizontal = Spacing.cardPadding, vertical = Spacing.small)
          .semantics(mergeDescendants = true) {},
      horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
        Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
      Icon(
          icon,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
    Column(Modifier.weight(1f)) {
      Text(
          stringResource(title),
          color = MaterialTheme.colorScheme.onSurface,
          style = MaterialTheme.typography.titleSmall,
      )
      Text(
          stringResource(text),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}

@Composable
private fun GoogleSignInButton(uiState: AuthenticationUiState, onSignInClick: () -> Unit) {
  OutlinedButton(
      onClick = onSignInClick,
      enabled = !uiState.isLoading && uiState.user == null,
      modifier =
          Modifier.testTag(AuthenticationScreenTestTags.signInButton)
              .fillMaxWidth()
              .heightIn(min = 60.dp),
      contentPadding = PaddingValues(horizontal = Spacing.screenPadding, vertical = 15.dp),
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
      colors =
          ButtonDefaults.outlinedButtonColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface,
          ),
  ) {
    if (uiState.isLoading) {
      val loadingDescription = stringResource(Res.string.auth_signing_in)
      CircularProgressIndicator(
          Modifier.testTag(AuthenticationScreenTestTags.loadingIndicator).size(22.dp).semantics {
            contentDescription = loadingDescription
          },
          color = MaterialTheme.colorScheme.primary,
          strokeWidth = 2.dp,
      )
    } else {
      Image(
          painterResource(Res.drawable.home_google_g),
          contentDescription = null,
          modifier = Modifier.padding(end = Spacing.small).size(20.dp),
      )
      val label =
          if (uiState.error != null && uiState.error != AuthenticationError.SIGN_IN_CANCELLED)
              Res.string.auth_try_again
          else Res.string.auth_google_sign_in
      Text(stringResource(label), textAlign = TextAlign.Center)
    }
  }
}

@Composable
private fun AuthenticationFeedback(error: AuthenticationError) {
  val cancelled = error == AuthenticationError.SIGN_IN_CANCELLED
  val shape = MaterialTheme.shapes.small
  val colors = MaterialTheme.colorScheme
  Column(
      Modifier.fillMaxWidth()
          .background(if (cancelled) colors.surfaceVariant else colors.errorContainer, shape)
          .border(1.dp, if (cancelled) colors.outlineVariant else colors.error, shape)
          .semantics { liveRegion = LiveRegionMode.Polite }
          .padding(horizontal = 17.dp, vertical = 15.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
        stringResource(
            if (cancelled) Res.string.auth_sign_in_cancelled else Res.string.auth_error_title
        ),
        color = if (cancelled) colors.onSurface else colors.onErrorContainer,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
    )
    val body =
        when (error) {
          AuthenticationError.SIGN_IN_CANCELLED -> Res.string.auth_cancelled_description
          AuthenticationError.SIGN_IN_FAILED -> Res.string.auth_error_description
          AuthenticationError.NO_CREDENTIALS -> Res.string.auth_no_credentials
          AuthenticationError.CREDENTIALS_FAILED -> Res.string.auth_credentials_failed
          AuthenticationError.NETWORK -> Res.string.auth_network_error
          AuthenticationError.INVALID_CREDENTIAL -> Res.string.auth_invalid_credential
        }
    Text(
        stringResource(body),
        modifier = Modifier.testTag(AuthenticationScreenTestTags.errorMessage),
        color = if (cancelled) colors.onSurfaceVariant else colors.onErrorContainer,
        style = MaterialTheme.typography.bodySmall,
    )
  }
}

@Composable
private fun AuthenticationHero(showSights: Boolean, modifier: Modifier = Modifier) {
  Column(
      modifier
          .fillMaxWidth()
          .clipToBounds()
          // The logo and the text are drawn for the brand slate, which is not the dark primary.
          .background(Lagoon)
          .padding(top = 14.dp, bottom = 36.dp),
  ) {
    TravelPhotoRow(
        listOf(
            Res.drawable.home_auth_lisbon to Res.string.auth_lisbon,
            Res.drawable.home_auth_porto to Res.string.auth_porto,
            Res.drawable.home_auth_barcelona to Res.string.auth_barcelona,
            Res.drawable.home_auth_prague to Res.string.auth_prague,
            Res.drawable.home_auth_rome to Res.string.auth_rome,
            Res.drawable.home_auth_amsterdam to Res.string.auth_amsterdam,
        ),
        offset = (-20).dp,
    )
    if (showSights) {
      Spacer(Modifier.height(Spacing.medium))
      TravelPhotoRow(
          listOf(
              Res.drawable.home_auth_belem to Res.string.auth_belem,
              Res.drawable.home_auth_market to Res.string.auth_market,
              Res.drawable.home_auth_lx_factory to Res.string.auth_lx_factory,
              Res.drawable.home_auth_monte to Res.string.auth_monte,
              Res.drawable.home_auth_tram to Res.string.auth_tram,
              Res.drawable.home_auth_bridge to Res.string.auth_bridge,
          ),
          offset = (-380).dp,
      )
    }
    Column(
        Modifier.padding(start = 28.dp, end = 28.dp, top = 17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Image(
            painterResource(Res.drawable.home_auth_logo_mark),
            contentDescription = null,
            modifier = Modifier.size(61.dp, 46.dp),
        )
        Image(
            painterResource(Res.drawable.home_auth_logo_wordmark),
            contentDescription = stringResource(Res.string.auth_brand),
            modifier = Modifier.size(91.dp, 24.dp),
        )
      }
      Text(
          stringResource(Res.string.auth_tagline),
          color = Color.White,
          style =
              MaterialTheme.typography.bodyLarge.copy(
                  fontSize = 18.sp,
                  lineHeight = 25.sp,
                  fontWeight = FontWeight.Medium,
              ),
      )
    }
  }
}

@Composable
private fun TravelPhotoRow(photos: List<Pair<DrawableResource, StringResource>>, offset: Dp) {
  // These deliberately cropped rows reproduce the collage without making it a scroll target.
  BoxWithConstraints(Modifier.fillMaxWidth().height(120.dp).clearAndSetSemantics {}) {
    val photoWidth = 150.dp
    val stride = photoWidth + Spacing.medium
    // Repeat the decorative collage far enough to cover the viewport after cropping.
    val photoCount = kotlin.math.ceil((maxWidth - offset + Spacing.medium) / stride).toInt()
    Row(
        Modifier.wrapContentWidth(Alignment.Start, unbounded = true)
            .requiredWidth(stride * photoCount - Spacing.medium)
            .offset(x = offset),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
      repeat(photoCount) { index ->
        val (image, label) = photos[index % photos.size]
        Box(Modifier.size(photoWidth, 120.dp).clip(RoundedCornerShape(18.dp))) {
          Image(
              painterResource(image),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
          )
          Text(
              stringResource(label),
              color = Color.White,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              modifier =
                  Modifier.align(Alignment.BottomStart)
                      .padding(Spacing.small)
                      .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                      .padding(horizontal = Spacing.small, vertical = 3.dp),
          )
        }
      }
    }
  }
}
