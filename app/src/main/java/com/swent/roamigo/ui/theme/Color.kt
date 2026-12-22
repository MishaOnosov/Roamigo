package com.swent.roamigo.ui.theme

import androidx.compose.ui.graphics.Color

// The Coast palette ("Colour palettes" page of the Figma file): a deep sea blue brand with peach
// accents on cool near-white surfaces. Every text pair in the light and dark schemes meets WCAG AA
// (4.5:1), checked by ThemeContrastTest.
val Lagoon = Color(0xFF0B5E7A)
val LagoonPressed = Color(0xFF084A61)
val LagoonMist = Color(0xFFDFEBF0)
val LagoonLight = Color(0xFF6CC3DF)
val Sun = Color(0xFFF2A65A)
val SunSoft = Color(0xFFFFE3D3)
val SunText = Color(0xFF7A3413)
val Coral = Color(0xFFB04A3A)
val CoralSoft = Color(0xFFFAEAE4)
val CoralText = Color(0xFF9E3216)
val Ink = Color(0xFF14293A)
val InkMuted = Color(0xFF526573)
val Paper = Color(0xFFFBFCFD)
val PaperSubtle = Color(0xFFEEF3F6)
val Canvas = Color(0xFFFBFCFD)
val CanvasDeep = Color(0xFFDFEBF0)
val Border = Color(0xFFDAE2E7)
val Danger = Color(0xFFC0392B)
val DangerSoft = Color(0xFFFBE4E0)

// Authentication feedback banners from Figma (2394:80 and 2398:85).
val AuthErrorSurface = Color(0xFFFBEAE8)
val AuthErrorBorder = Color(0xFFF0C4BF)
val AuthErrorTitle = Color(0xFF8C1D18)
val AuthErrorBody = Color(0xFF5A3B38)
val AuthNoticeSurface = Color(0xFFEEF3F6)
val AuthNoticeBorder = Color(0xFFDAE2E7)

// Material has no success role; keep this semantic token separate from its accent roles.
val Success = Color(0xFF1F7A4D)
val SuccessSurface = Color(0xFFDFF3E8)

// Something is waiting on the user or the connection, but nothing is wrong yet.
val Warning = Color(0xFF8F5A00)
val WarningSurface = Color(0xFFFDF3E1)
val WarningBorder = Color(0xFFF0DCB0)

// The user's own position on maps, kept apart from the palette so it never reads as a member.
val MyLocationBlue = Color(0xFF1A73E8)

// Friend avatar colors inspired by the Friends Figma design.
val FriendAvatarBlue = Color(0xFF4676A8)
val FriendAvatarRose = Color(0xFFA85071)
val FriendAvatarGreen = Color(0xFF507F60)

// Closed-vote tie notice from Figma S30 (2398:313).
val VoteTieSurface = Color(0xFFFDF3E1)
val VoteTieBorder = Color(0xFFF0DCB0)
val VoteTieContent = Color(0xFF6B4A0F)
