package com.example.droidscope.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.droidscope.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, weight: FontWeight, line: Int = (size * 1.35).toInt()) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

// Bold: screen titles / headings · SemiBold: card titles & metrics · Medium: labels & buttons · Regular: descriptions
val Typography = Typography(
    displayLarge = style(44, FontWeight.Bold),
    displayMedium = style(36, FontWeight.Bold),
    displaySmall = style(30, FontWeight.Bold),
    headlineLarge = style(28, FontWeight.Bold),
    headlineMedium = style(24, FontWeight.Bold),
    headlineSmall = style(20, FontWeight.Bold),
    titleLarge = style(20, FontWeight.Bold),
    titleMedium = style(16, FontWeight.SemiBold),
    titleSmall = style(14, FontWeight.SemiBold),
    bodyLarge = style(16, FontWeight.Normal),
    bodyMedium = style(14, FontWeight.Normal),
    bodySmall = style(12, FontWeight.Normal),
    labelLarge = style(15, FontWeight.Medium),
    labelMedium = style(13, FontWeight.Medium),
    labelSmall = style(11, FontWeight.Medium),
)
