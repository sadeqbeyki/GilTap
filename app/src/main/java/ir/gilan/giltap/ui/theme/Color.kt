package ir.gilan.giltap.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Light tokens (docs/10-design-system.md) ----
val BgLight = Color(0xFFF6F2E8)
val BgAltLight = Color(0xFFEEE7D8)
val SurfaceLight = Color(0xFFFFFDF8)
val InkLight = Color(0xFF1D2A23)
val MutedLight = Color(0xFF6B7A70)
val LineLight = Color(0xFFE5DCCB)
val GreenLight = Color(0xFF1E6B4F)
val GreenSoftLight = Color(0xFF2B8A64)
val GreenTintLight = Color(0xFFE7F0E6)
val GoldLight = Color(0xFFB9791F)
val GoldTintLight = Color(0xFFF7EEDA)
val DangerLight = Color(0xFFB4432F)
val AmberLight = Color(0xFFA87516)
val InfoLight = Color(0xFF315D7D)

// ---- Dark tokens ----
val BgDark = Color(0xFF101713)
val BgAltDark = Color(0xFF16201A)
val SurfaceDark = Color(0xFF18231D)
val InkDark = Color(0xFFE8F0EA)
val MutedDark = Color(0xFF9DAEA3)
val LineDark = Color(0xFF2A3830)
val GreenDark = Color(0xFF5CBE95)
val GreenSoftDark = Color(0xFF46A57D)
val GreenTintDark = Color(0xFF1C3128)
val GoldDark = Color(0xFFD6A14F)
val GoldTintDark = Color(0xFF2E2718)
val DangerDark = Color(0xFFE0705A)
val AmberDark = Color(0xFFE3AE52)
val InfoDark = Color(0xFF7FB0D0)

/**
 * Semantic colors that are not part of [androidx.compose.material3.ColorScheme].
 * Access through [GilTapColors] via `GilTapTheme.colors`.
 */
data class GilTapColors(
    val bgAlt: Color,
    val line: Color,
    val greenSoft: Color,
    val greenTint: Color,
    val gold: Color,
    val goldTint: Color,
    val amber: Color,
    val danger: Color,
    val info: Color,
    val onGreen: Color,
)

val LightGilTapColors = GilTapColors(
    bgAlt = BgAltLight,
    line = LineLight,
    greenSoft = GreenSoftLight,
    greenTint = GreenTintLight,
    gold = GoldLight,
    goldTint = GoldTintLight,
    amber = AmberLight,
    danger = DangerLight,
    info = InfoLight,
    onGreen = Color.White,
)

val DarkGilTapColors = GilTapColors(
    bgAlt = BgAltDark,
    line = LineDark,
    greenSoft = GreenSoftDark,
    greenTint = GreenTintDark,
    gold = GoldDark,
    goldTint = GoldTintDark,
    amber = AmberDark,
    danger = DangerDark,
    info = InfoDark,
    onGreen = Color(0xFF08130E),
)
