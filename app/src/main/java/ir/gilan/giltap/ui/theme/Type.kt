package ir.gilan.giltap.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.gilan.giltap.R

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

/** Phonetic / romanization face. IPA-ready. */
val Gentium = FontFamily(
    Font(R.font.gentium_regular, FontWeight.Normal),
)

val GilTapTypography = Typography(
    // 38 / 800 — entry headword
    displayLarge = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 51.sp,
        letterSpacing = (-1).sp,
    ),
    // 16 / 800 — screen title
    titleLarge = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    // 17 / 800 — word row headword
    titleMedium = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Normal,
        fontSize = 10.5.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = FontWeight.Normal,
        fontSize = 9.5.sp,
        lineHeight = 14.sp,
    ),
)

/** Latin / IPA style: always LTR. */
val RomanStyle = TextStyle(
    fontFamily = Gentium,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    letterSpacing = 0.4.sp,
)
