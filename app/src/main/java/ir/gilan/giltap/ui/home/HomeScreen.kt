package ir.gilan.giltap.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.gilan.giltap.ui.components.BadgeTone
import ir.gilan.giltap.ui.components.GvBadge
import ir.gilan.giltap.ui.components.GvChip
import ir.gilan.giltap.ui.components.GvEmptyState
import ir.gilan.giltap.ui.components.GvLogo
import ir.gilan.giltap.ui.components.GvSearchField
import ir.gilan.giltap.ui.components.GvTipCard
import ir.gilan.giltap.ui.components.GvWordRow
import ir.gilan.giltap.ui.components.fa
import ir.gilan.giltap.ui.theme.Dimens
import ir.gilan.giltap.ui.theme.GilTapTheme

private val PERSIAN_ALPHABET = listOf(
    "ا", "ب", "پ", "ت", "ث", "ج", "چ", "ح", "خ", "د", "ذ", "ر", "ز", "ژ",
    "س", "ش", "ص", "ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ک", "گ", "ل", "م",
    "ن", "و", "ه", "ی",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onQueryChange: (String) -> Unit,
    onLanguage: (String?) -> Unit,
    onDialect: (String?) -> Unit,
    onTag: (String?) -> Unit,
    onLetter: (String) -> Unit,
    onDismissTip: () -> Unit,
    onEntryClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAdd: () -> Unit,
    onAddDialect: (languageId: String, name: String, region: String) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 96.dp,
) {
    var showDialects by remember { mutableStateOf(false) }
    var showTags by remember { mutableStateOf(false) }
    var showAddDialect by remember { mutableStateOf(false) }

    val extras = GilTapTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Header(onOpenSettings = onOpenSettings)

        Column(Modifier.padding(horizontal = Dimens.screenPadding)) {
            GvSearchField(
                value = state.filters.query,
                onValueChange = onQueryChange,
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                item {
                    GvChip(
                        text = "همه",
                        selected = state.filters.languageId == null &&
                            state.filters.dialectId == null &&
                            state.filters.tag == null,
                        onClick = {
                            onLanguage(null)
                            onTag(null)
                        },
                    )
                }
                items(state.languages, key = { it.id }) { language ->
                    GvChip(
                        text = language.name,
                        selected = state.filters.languageId == language.id,
                        onClick = { onLanguage(language.id) },
                    )
                }
                item {
                    GvChip(
                        text = state.activeDialectName + " ▾",
                        selected = state.filters.dialectId != null,
                        onClick = { showDialects = true },
                    )
                }
                item {
                    GvChip(
                        text = (state.filters.tag ?: "موضوع") + " ▾",
                        selected = state.filters.tag != null,
                        onClick = { showTags = true },
                    )
                }
                item {
                    GvChip(text = "+ گویش", onClick = { showAddDialect = true })
                }
            }

            Spacer(Modifier.height(2.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(PERSIAN_ALPHABET) { letter ->
                    val available = letter in state.availableLetters
                    val active = state.filters.letter == letter
                    Box(
                        modifier = Modifier
                            .size(width = 23.dp, height = 26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) extras.greenTint else Color.Transparent)
                            .clickable(enabled = available) { onLetter(letter) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                active -> MaterialTheme.colorScheme.primary
                                available -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            if (state.reviewCount > 0) {
                IncompleteBanner(
                    count = state.reviewCount,
                    onClick = {
                        state.entries.firstOrNull { it.needsReview.isNotEmpty() }
                            ?.let { onEntryClick(it.entry.id) }
                    },
                )
                Spacer(Modifier.height(10.dp))
            }

            if (state.showTip) {
                GvTipCard(
                    text = "قالب افزودن سریع: واژه | معنی | مقوله | برچسب — یک خط بنویسید، اپ خودش فیلدها را پر می‌کند.",
                    onDismiss = onDismissTip,
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = 2.dp,
                bottom = bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.cardGap),
        ) {
            when {
                state.loading -> item {
                    Text(
                        text = "در حال آماده‌سازی واژه‌ها…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        textAlign = TextAlign.Center,
                    )
                }

                state.entries.isEmpty() -> item {
                    GvEmptyState(
                        title = "واژه‌ای پیدا نشد",
                        body = "جستجو یا فیلتر را تغییر دهید.",
                    )
                }

                else -> items(state.entries, key = { it.entry.id }) { item ->
                    GvWordRow(
                        item = item,
                        languageName = state.languageName(item.entry.languageId),
                        dialectName = state.dialectName(item.entry.dialectId),
                        onClick = { onEntryClick(item.entry.id) },
                    )
                }
            }
        }
    }

    if (showDialects) {
        ModalBottomSheet(onDismissRequest = { showDialects = false }) {
            PickerSheet(
                title = "انتخاب گویش",
                subtitle = "گویش‌ها زیر هر زبان گروه‌بندی شده‌اند",
                onDismiss = { showDialects = false },
            ) {
                PickerRow(
                    label = "همه گویش‌ها",
                    selected = state.filters.dialectId == null,
                    onClick = {
                        onDialect(null)
                        showDialects = false
                    },
                )
                state.languages.forEach { language ->
                    Text(
                        text = language.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                    )
                    state.dialects
                        .filter { it.languageId == language.id }
                        .forEach { dialect ->
                            PickerRow(
                                label = dialect.name + " · " + dialect.region,
                                selected = state.filters.dialectId == dialect.id,
                                onClick = {
                                    onDialect(dialect.id)
                                    onLanguage(language.id)
                                    showDialects = false
                                },
                            )
                        }
                }
            }
        }
    }

    if (showTags) {
        ModalBottomSheet(onDismissRequest = { showTags = false }) {
            PickerSheet(
                title = "موضوع",
                subtitle = "برچسب‌های موجود در فرهنگ",
                onDismiss = { showTags = false },
            ) {
                PickerRow(
                    label = "همه موضوع‌ها",
                    selected = state.filters.tag == null,
                    onClick = {
                        onTag(null)
                        showTags = false
                    },
                )
                state.allTags.forEach { tag ->
                    PickerRow(
                        label = tag,
                        selected = state.filters.tag == tag,
                        onClick = {
                            onTag(tag)
                            showTags = false
                        },
                    )
                }
            }
        }
    }

    if (showAddDialect) {
        AddDialectSheet(
            languages = state.languages.map { it.id to it.name },
            onDismiss = { showAddDialect = false },
            onAdd = { languageId, name, region ->
                onAddDialect(languageId, name, region)
                showAddDialect = false
            },
        )
    }
}

@Composable
private fun Header(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GvLogo(40)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "گیل تپ",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "فرهنگ گیلکی · طبری",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "تنظیمات",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun IncompleteBanner(count: Int, onClick: () -> Unit) {
    val extras = GilTapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(extras.greenTint.copy(alpha = 0.65f))
            .border(1.dp, extras.greenSoft.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "${fa(count)} واژهٔ ناتمام",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "تلفظ و مثال این واژه‌ها هنوز ثبت نشده",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PickerSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 26.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun PickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) GvBadge("انتخاب‌شده", BadgeTone.Language)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDialectSheet(
    languages: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onAdd: (languageId: String, name: String, region: String) -> Unit,
) {
    var languageId by remember { mutableStateOf(languages.firstOrNull()?.first ?: "gilaki") }
    var name by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 26.dp)) {
            Text(
                text = "افزودن گویش",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "گویش تازه زیر کدام زبان ثبت شود؟",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                languages.forEach { (id, label) ->
                    GvChip(
                        text = label,
                        selected = languageId == id,
                        onClick = { languageId = id },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("نام گویش") },
                placeholder = { Text("مثلاً دوهزار بالا") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text("منطقه (اختیاری)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onAdd(languageId, name, region) },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("افزودن و انتخاب", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "گویش تازه با نشان «سفارشی» ذخیره می‌شود. گویش‌های پیش‌فرض حذف نمی‌شوند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
