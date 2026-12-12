package ir.gilan.giltap.ui.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.gilan.giltap.ui.components.GvTipCard
import ir.gilan.giltap.ui.theme.GilTapTheme
import kotlinx.coroutines.launch

@Composable
fun CaptureScreen(onClose: () -> Unit) {
    val extras = GilTapTheme.colors
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun soon(label: String) {
        scope.launch { snackbar.showSnackbar("$label در فاز ۲ فعال می‌شود") }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "ثبت واژهٔ تازه",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Column(Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = "سریع‌ترین راه را انتخاب کنید",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))

                CaptureOption(
                    icon = Icons.Filled.Mic,
                    title = "می‌گویم",
                    subtitle = "تلفظ، معنی و کاربرد را به صدا بگو",
                    tint = MaterialTheme.colorScheme.primary,
                    tintBg = extras.greenTint,
                    onClick = { soon("ضبط صدا") },
                )
                Spacer(Modifier.height(9.dp))
                CaptureOption(
                    icon = Icons.Filled.Edit,
                    title = "می‌نویسم",
                    subtitle = "فرم کوتاه دستی یا قالب سریع",
                    tint = extras.info,
                    tintBg = extras.info.copy(alpha = 0.12f),
                    onClick = { soon("فرم دستی") },
                )
                Spacer(Modifier.height(9.dp))
                CaptureOption(
                    icon = Icons.Filled.PhotoCamera,
                    title = "از تصویر یا کاغذ",
                    subtitle = "به‌زودی — خواندن دست‌نویس",
                    tint = extras.gold,
                    tintBg = extras.goldTint,
                    onClick = { soon("خواندن تصویر") },
                )

                Spacer(Modifier.height(16.dp))
                GvTipCard(
                    text = "قالب سریع: واژه | معنی | مقوله | برچسب — یک خط کافی است.",
                    onDismiss = { },
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "در فاز ۱ فقط مرور و جستجو فعال است. ثبت و ویرایش در فاز ۲ می‌آید.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
}

@Composable
private fun CaptureOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    tintBg: Color,
    onClick: () -> Unit,
) {
    val extras = GilTapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tintBg,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
