package org.des.vesta.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.des.vesta.R

// Shantell Sans for headers and titles
val ShantellSans = FontFamily(
    Font(R.font.shantell_sans, FontWeight.Normal),
    Font(R.font.shantell_sans, FontWeight.Medium),
    Font(R.font.shantell_sans, FontWeight.SemiBold),
    Font(R.font.shantell_sans, FontWeight.Bold),
    Font(R.font.shantell_sans, FontWeight.ExtraBold),
    Font(R.font.fallbackcyrillicheader, FontWeight.ExtraBold),
    Font(R.font.fallbackcyrillic, FontWeight.Normal)
)

// Patrick Hand for body and everything else
val PatrickHand = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal),
    Font(R.font.patrick_hand, FontWeight.Medium),
    Font(R.font.patrick_hand, FontWeight.SemiBold),
    Font(R.font.patrick_hand, FontWeight.Bold),
    Font(R.font.fallbackcyrillic, FontWeight.Normal)
)

val Typography = Typography(
    // Headers and Titles: Shantell Sans
    displayLarge = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 57.sp),
    displayMedium = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 45.sp),
    displaySmall = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp),
    headlineLarge = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp),
    headlineMedium = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp),
    headlineSmall = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = ShantellSans, fontWeight = FontWeight.Bold, fontSize = 14.sp),

    // Body and everything else: Patrick Hand
    bodyLarge = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Normal, fontSize = 18.sp),
    bodyMedium = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodySmall = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Medium, fontSize = 15.sp),
    labelMedium = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelSmall = TextStyle(fontFamily = PatrickHand, fontWeight = FontWeight.Medium, fontSize = 12.sp)
)
