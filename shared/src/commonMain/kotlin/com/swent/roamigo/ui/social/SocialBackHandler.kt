// AI assistance was used for implementation support.
package com.swent.roamigo.ui.social

import androidx.compose.runtime.Composable

/** Takes over the system's back action while [enabled], where the platform has one. */
@Composable expect fun SocialBackHandler(enabled: Boolean = true, onBack: () -> Unit)
