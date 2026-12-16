package com.example.droidscope.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// DroidScope palette — dark mode only, with softened (lower-saturation) accents for a calmer look.
val DsBackground = Color(0xFF080A12)
val DsCard = Color(0xFF111629)
val DsCardElevated = Color(0xFF171D35)
val DsStroke = Color(0xFF242B45)
val DsPurple = Color(0xFF9D85F2)
val DsBlue = Color(0xFF7D93E6)
val DsCyan = Color(0xFF72C6E0)
val DsGreen = Color(0xFF6FCBA8)
val DsOrange = Color(0xFFE8B47E)
val DsRed = Color(0xFFE38795)
val DsYellow = Color(0xFFE6CC7F)
val DsPink = Color(0xFFD08ACB)
val DsTextPrimary = Color(0xFFE3E6F0)
val DsTextSecondary = Color(0xFF959CB0)
/** Text/icons placed on accent-coloured buttons. */
val DsOnAccent = Color(0xFF141933)
val DsTextMuted = Color(0xFF5E6580)

val PrimaryGradient = Brush.horizontalGradient(listOf(DsPurple, DsBlue))
val PurpleCyanGradient = Brush.linearGradient(listOf(DsPurple, DsCyan))
