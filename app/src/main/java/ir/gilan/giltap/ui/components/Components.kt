package ir.gilan.giltap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.gilan.giltap.R
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.ui.theme.Dimens
import ir.gilan.giltap.ui.theme.GilTapTheme
import ir.gilan.giltap.ui.theme.GreenSoftLight
import ir.gilan.giltap.ui.theme.RomanStyle
import ir.gilan.giltap.util.PersianText

enum class BadgeTone { Language, Dialect, Region, Tag, Gold, Warn, Soft }

@Composable
fun GvBadge(
    text: String,
    tone: BadgeTone = BadgeTone.Tag,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, borderColor) = when (tone) {
        BadgeTone.Language -> Triple(scheme.primary, scheme.onPrimary, scheme.primary)
        BadgeTone.Dialect -> Triple(extras.greenTint, scheme.primary, scheme.primary.copy(alpha = 0.22f))
        BadgeTone.Region -> Triple(scheme.surfaceVariant, scheme.onSurfaceVariant, extras.line)
        BadgeTone.Tag -> Triple(extras.greenTint, scheme.primary, scheme.primary.copy(alpha = 0.18f))
        BadgeTone.Gold -> Triple(extras.goldTint, extras.gold, extras.gold.copy(alpha = 0.35f))
        BadgeTone.Warn -> Triple(extras.amber.copy(alpha = 0.12f), extras.amber, extras.amber.copy(alpha = 0.3f))
        BadgeTone.Soft -> Triple(Color.Transparent, scheme.onSurfaceVariant, extras.line)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.badgeRadius))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(Dimens.badgeRadius))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun GvChip(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (selected) scheme.primary else extras.line),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun GvSectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 16.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(GilTapTheme.colors.line),
        )
    }
}

@Composable
fun GvLogo(size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.32f).dp))
            .background(
                Brush.linearGradient(listOf(GreenSoftLight, Color(0xFF14503B)))
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_leaf_wave),
            contentDescription = null,
            tint = Color(0xFFFDF8E9),
            modifier = Modifier.size((size * 0.56f).dp),
        )
    }
}

@Composable
fun GvSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, extras.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(9.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = "جستجوی واژه، معنی یا آوانگاری…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "پاک کردن جستجو",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onValueChange("") }
                        .padding(5.dp),
                )
            }
        }
    }
}

@Composable
fun GvTipCard(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (MaterialTheme.colorScheme.background.luminanceIsDark()) extras.goldTint.copy(alpha = 0.5f) else Color(0xFFFFFDF4))
            .border(1.dp, extras.gold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = extras.gold,
            modifier = Modifier.size(15.dp).padding(top = 2.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "بستن راهنما",
            tint = extras.gold.copy(alpha = 0.7f),
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .padding(5.dp),
        )
    }
}

private fun Color.luminanceIsDark(): Boolean =
    (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GvWordRow(
    item: EntryWithDetails,
    languageName: String,
    dialectName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, extras.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = item.entry.headword,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    item.entry.roman?.let {
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = it,
                            style = RomanStyle,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = item.senses.firstOrNull()?.glossFa.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                FlowRow(
                    modifier = Modifier.padding(top = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GvBadge(languageName, BadgeTone.Language)
                    GvBadge(dialectName, BadgeTone.Dialect)
                    item.dialectForms
                        .filter { it.status == "reported" }
                        .firstOrNull()
                        ?.let { f ->
                            GvBadge("طبری ≈ ${f.form}", BadgeTone.Gold)
                        }
                    item.tags.firstOrNull()?.let { GvBadge(it, BadgeTone.Region) }
                    if (item.entry.roman.isNullOrBlank()) {
                        GvBadge("تلفظ؟", BadgeTone.Warn)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(extras.greenTint)
                    .border(1.dp, extras.greenSoft.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Filled.PlayArrow,
                    contentDescription = "پخش تلفظ ${item.entry.headword}",
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun GvBottomBar(
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    homeSelected: Boolean,
    settingsSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val extras = GilTapTheme.colors
    Box(modifier.fillMaxWidth().navigationBarsPadding()) {
        Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extras.line)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(74.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                GvTabItem(
                    label = "فرهنگ",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = homeSelected,
                    onClick = onHome,
                )
                Spacer(Modifier.width(64.dp))
                GvTabItem(
                    label = "تنظیمات",
                    icon = Icons.Filled.Settings,
                    selected = settingsSelected,
                    onClick = onSettings,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .size(54.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(GreenSoftLight, Color(0xFF15553F))))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "ثبت واژهٔ تازه",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun GvTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
fun GvEmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GvLogo(44)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

/** Keeps digits Persian in UI copy without pulling in formatting libs. */
fun fa(value: Int): String = PersianText.toPersianDigits(value.toString())
