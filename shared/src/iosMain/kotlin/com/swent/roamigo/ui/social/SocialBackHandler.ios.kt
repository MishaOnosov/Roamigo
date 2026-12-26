// AI assistance was used for implementation support.
package com.swent.roamigo.ui.social

import androidx.compose.runtime.Composable

/** iOS has no system back button: screens are left with their own back and close actions. */
@Composable actual fun SocialBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
