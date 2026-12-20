package com.swent.roamigo.ui.theme

import androidx.compose.ui.graphics.Color

// Roamigo palette from the Figma variables (brand/primary, bg/surface, accent/sun, ...): a slate
// brand on warm off-white surfaces with sun accents. Token names predate the slate rebrand, so
// Lagoon* is the slate brand and Canvas/Paper are the off-white backgrounds. Every text pair in the
// light and dark schemes meets WCAG AA (4.5:1), checked by ThemeContrastTest. Two values are
// darker than Figma so that they pass: InkMuted (Figma text/secondary #737b80 is 4.2:1 on
// bg/surface) and the dark primary (Figma #6f7e89 with on-brand text is 4.1:1).
val Lagoon = Color(0xFF404B53) // brand/primary
val LagoonPressed = Color(0xFF2C353B)
val LagoonMist = Color(0xFFECEEEC) // brand/soft
val LagoonLight = Color(0xFF8A99A4)
val Sun = Color(0xFFE2A04A) // accent/sun
val SunSoft = Color(0xFFFAF0DF) // accent/sun-soft
val SunText = Color(0xFF7A4B00)
val Coral = Color(0xFFB04A3A)
val CoralSoft = Color(0xFFFAEAE4)
val CoralText = Color(0xFF9E3216)
val Ink = Color(0xFF2C353B) // text/primary
val InkMuted = Color(0xFF5F686D) // text/secondary, darkened for AA
val Paper = Color(0xFFFDFDFA) // bg/surface, text/on-brand
val PaperSubtle = Color(0xFFF3F3EE) // bg/subtle
val Canvas = Color(0xFFFDFDFA)
val CanvasDeep = Color(0xFFECEEEC)
val Border = Color(0xFFE1E2DB) // border/default
val Danger = Color(0xFFC0392B)
val DangerSoft = Color(0xFFFBE4E0)

// Authentication feedback banners from Figma (2394:80 and 2398:85).
val AuthErrorSurface = Color(0xFFFBEAE8)
val AuthErrorBorder = Color(0xFFF0C4BF)
val AuthErrorTitle = Color(0xFF8C1D18)
val AuthErrorBody = Color(0xFF5A3B38)
val AuthNoticeSurface = Color(0xFFF0F1EE)
val AuthNoticeBorder = Color(0xFFDDE0E0)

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
