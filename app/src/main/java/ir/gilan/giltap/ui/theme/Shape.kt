package ir.gilan.giltap.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val GilTapShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object Dimens {
    val screenPadding = 14.dp
    val cardGap = 9.dp
    val cardPaddingH = 12.dp
    val cardPaddingV = 11.dp
    val badgeRadius = 6.dp
    val fieldRadius = 12.dp
    val cardRadius = 16.dp
    val sheetRadius = 26.dp

    val space2 = 2.dp
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp

    val touchTarget = 48.dp
}
