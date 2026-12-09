package com.r3ap3redit.anisurgex.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import anisurge.composeapp.generated.resources.Res
import anisurge.composeapp.generated.resources.Poppins_Regular
import anisurge.composeapp.generated.resources.Poppins_Medium
import anisurge.composeapp.generated.resources.Poppins_SemiBold
import anisurge.composeapp.generated.resources.Poppins_Bold
import anisurge.composeapp.generated.resources.PlusJakartaSans_Variable
import org.jetbrains.compose.resources.Font

@Composable
fun PoppinsFamily() = FontFamily(
    Font(Res.font.Poppins_Regular,  FontWeight.Normal),
    Font(Res.font.Poppins_Medium,   FontWeight.Medium),
    Font(Res.font.Poppins_SemiBold, FontWeight.SemiBold),
    Font(Res.font.Poppins_Bold,     FontWeight.Bold),
)

/** Typography used by the Mizuki player prototype. The bundled variable font keeps
 * mobile and desktop metrics identical and works without a network font request. */
@Composable
fun PlusJakartaSansFamily() = FontFamily(
    Font(Res.font.PlusJakartaSans_Variable, FontWeight.Normal),
    Font(Res.font.PlusJakartaSans_Variable, FontWeight.Medium),
    Font(Res.font.PlusJakartaSans_Variable, FontWeight.SemiBold),
    Font(Res.font.PlusJakartaSans_Variable, FontWeight.Bold),
    Font(Res.font.PlusJakartaSans_Variable, FontWeight.ExtraBold),
)

@Composable
fun MizukiPlayerTypography(): Typography {
    val jakarta = PlusJakartaSansFamily()
    return Typography(
        headlineLarge = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 38.sp),
        headlineMedium = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
        headlineSmall = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        titleMedium = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp),
        labelSmall = TextStyle(fontFamily = jakarta, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
    )
}

@Composable
fun AnisugTypography(): Typography {
    val poppins = PoppinsFamily()
    return Typography(
        displayLarge   = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Bold,     fontSize = 57.sp),
        displayMedium  = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Bold,     fontSize = 45.sp),
        headlineLarge  = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Bold,     fontSize = 42.sp, letterSpacing = (-1.5).sp),
        headlineMedium = TextStyle(fontFamily = poppins, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
        headlineSmall  = TextStyle(fontFamily = poppins, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
        titleLarge     = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Bold,     fontSize = 22.sp),
        titleMedium    = TextStyle(fontFamily = poppins, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        titleSmall     = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Medium,   fontSize = 14.sp),
        bodyLarge      = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Normal,   fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium     = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Normal,   fontSize = 14.sp, lineHeight = 22.4.sp),
        bodySmall      = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Normal,   fontSize = 12.sp),
        labelLarge     = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Bold,     fontSize = 15.sp, letterSpacing = 0.5.sp),
        labelMedium    = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Medium,   fontSize = 13.sp),
        labelSmall     = TextStyle(fontFamily = poppins, fontWeight = FontWeight.Medium,   fontSize = 11.sp),
    )
}
