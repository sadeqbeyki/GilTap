package ir.gilan.giltap.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse

/**
 * یک واژهٔ سرشناسه هرگز نباید وسط کلمه بشکند (مثل «آتِ» / «ن»).
 * متن را در یک خط می‌سنجد و اگر جا نشد، فونت را پله‌پله کوچک می‌کند.
 */
@Composable
fun AutoFitSingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = style.fontSize.takeOrElse { 38.sp },
    minFontSize: TextUnit = 18.sp,
) {
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier) {
        val available = constraints.maxWidth
        val fitted = remember(text, style, available, maxFontSize, minFontSize) {
            var size = maxFontSize
            fun widthAt(candidate: TextUnit): Int = measurer.measure(
                text = AnnotatedString(text),
                style = style.copy(fontSize = candidate, lineHeight = TextUnit.Unspecified),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            ).size.width

            while (widthAt(size) > available && size.value > minFontSize.value) {
                size = (size.value - 1f).sp
            }
            size
        }

        Text(
            text = text,
            style = style.copy(
                fontSize = fitted,
                lineHeight = (fitted.value * 1.28f).sp,
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
