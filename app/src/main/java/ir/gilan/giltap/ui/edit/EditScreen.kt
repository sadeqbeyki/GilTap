package ir.gilan.giltap.ui.edit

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.gilan.giltap.data.local.DialectFormEntity
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.ui.components.BadgeTone
import ir.gilan.giltap.ui.components.GvBadge
import ir.gilan.giltap.ui.components.GvChip
import ir.gilan.giltap.ui.components.GvSectionTitle
import ir.gilan.giltap.ui.theme.GilTapTheme

private val POS_OPTIONS = listOf("اسم", "فعل", "صفت", "قید", "ضمیر", "حرف", "عبارت")

@Composable
fun EditScreen(
    viewModel: EditViewModel,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val event by viewModel.events.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(event) {
        when (val e = event) {
            is EditEvent.Saved -> {
                saving = false
                snackbar.showSnackbar("ذخیره شد · نسخهٔ ${faVersion(e.version)}")
                viewModel.consumeEvent()
                onSaved()
            }

            is EditEvent.FormUpdated -> {
                snackbar.showSnackbar("معادل به‌روز شد · نسخهٔ ${faVersion(e.version)}")
                viewModel.consumeEvent()
            }

            EditEvent.NoChange -> {
                saving = false
                snackbar.showSnackbar("چیزی تغییر نکرده است")
                viewModel.consumeEvent()
            }

            is EditEvent.Failed -> {
                saving = false
                snackbar.showSnackbar(e.reason)
                viewModel.consumeEvent()
            }

            null -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            val entry = state.entry
            val form = entry?.let { remember(it.entry.id) { EditForm(it) } }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن بدون ذخیره",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "ویرایش واژه",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "نسخهٔ ${faVersion(entry?.entry?.version ?: 1)} · هر ذخیره نسخهٔ تازه می‌سازد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val canSave = form != null &&
                    form.headword.isNotBlank() &&
                    form.gloss.isNotBlank() &&
                    !saving
                TextButton(
                    onClick = {
                        if (form == null) return@TextButton
                        saving = true
                        viewModel.save(
                            buildDraft(
                                headword = form.headword,
                                roman = form.roman,
                                pos = form.pos,
                                glossFa = form.gloss,
                                glossEn = form.glossEn,
                                definitionFa = form.definition,
                                note = form.note,
                                plural = form.plural,
                                english = form.english,
                                tags = form.tags,
                            )
                        )
                    },
                    enabled = canSave,
                ) {
                    Text(
                        text = if (saving) "در حال ذخیره…" else "ذخیره",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (entry == null || form == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.loading) "در حال بارگذاری…" else "واژه پیدا نشد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                EditBody(
                    form = form,
                    entry = entry,
                    onDecideForm = viewModel::decideForm,
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditBody(
    form: EditForm,
    entry: EntryWithDetails,
    onDecideForm: (Long, String) -> Unit,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
    ) {
        Field(
            label = "سرشناسهٔ دوهزاری *",
            value = form.headword,
            onValueChange = { form.headword = it },
            singleLine = true,
        )
        Field(
            label = "آوانگاری (لاتین)",
            value = form.roman,
            onValueChange = { form.roman = it },
            singleLine = true,
            keyboardType = KeyboardType.Ascii,
        )

        Text(
            text = "مقوله",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            POS_OPTIONS.forEach { option ->
                GvChip(
                    text = option,
                    selected = form.pos == option,
                    onClick = { form.pos = option },
                )
            }
        }

        GvSectionTitle("معنی")
        Field(
            label = "معنی فارسی *",
            value = form.gloss,
            onValueChange = { form.gloss = it },
        )
        Field(
            label = "معادل انگلیسی (اختیاری)",
            value = form.glossEn,
            onValueChange = { form.glossEn = it },
            keyboardType = KeyboardType.Ascii,
        )
        Field(
            label = "توضیح بیشتر",
            value = form.definition,
            onValueChange = { form.definition = it },
            minLines = 2,
        )

        GvSectionTitle("جزئیات")
        Field(
            label = "جمع",
            value = form.plural,
            onValueChange = { form.plural = it },
            singleLine = true,
        )
        Field(
            label = "واژه‌های انگلیسی",
            value = form.english,
            onValueChange = { form.english = it },
            singleLine = true,
            hint = "با «،» جدا کنید",
        )
        Field(
            label = "برچسب‌ها",
            value = form.tags,
            onValueChange = { form.tags = it },
            singleLine = true,
            hint = "مثلاً ابزار، کشاورزی",
        )
        Field(
            label = "کاربرد و نکته",
            value = form.note,
            onValueChange = { form.note = it },
            minLines = 3,
        )

        val forms = entry.dialectForms.filter { it.status != "rejected" }
        GvSectionTitle("معادل‌های گویشی/زبانی")
        if (forms.isEmpty()) {
            Text(
                text = "هنوز معادلی ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        forms.forEach { item ->
            EditFormRow(item = item, onDecide = onDecideForm)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .background(extras.greenTint.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .border(1.dp, extras.greenSoft.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = "هر ذخیره یک نسخهٔ تازه می‌سازد؛ از بخش «تاریخچه» در صفحهٔ واژه می‌توانید نسخهٔ قبلی را بازگردانید.",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = false,
    minLines: Int = 1,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (hint != null) {
            @Composable { Text(hint) }
        } else {
            null
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else 6,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun EditFormRow(
    item: DialectFormEntity,
    onDecide: (Long, String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extras = GilTapTheme.colors
    val confirmed = item.status == "confirmed"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .background(scheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, extras.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GvBadge(
            text = if (item.languageId == "tabari") "طبری" else "گیلکی",
            tone = BadgeTone.Gold,
        )
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.form,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
            )
            Text(
                text = if (confirmed) "تأییدشده" else "پیشنهاد از منابع · تأییدنشده",
                style = MaterialTheme.typography.labelSmall,
                color = if (confirmed) scheme.primary else extras.gold,
            )
        }
        if (!confirmed) {
            TextButton(onClick = { onDecide(item.id, "rejected") }) {
                Text("رد", style = MaterialTheme.typography.labelMedium, color = extras.danger)
            }
            TextButton(onClick = { onDecide(item.id, "confirmed") }) {
                Text("تأیید", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private class EditForm(entry: EntryWithDetails) {
    var headword by mutableStateOf(entry.entry.headword)
    var roman by mutableStateOf(entry.entry.roman.orEmpty())
    var pos by mutableStateOf(entry.entry.pos)
    var gloss by mutableStateOf(entry.senses.firstOrNull()?.glossFa.orEmpty())
    var glossEn by mutableStateOf(entry.senses.firstOrNull()?.glossEn.orEmpty())
    var definition by mutableStateOf(
        entry.senses.firstOrNull()?.definitionFa ?: entry.entry.definition.orEmpty()
    )
    var note by mutableStateOf(entry.entry.note.orEmpty())
    var plural by mutableStateOf(entry.entry.plural.orEmpty())
    var english by mutableStateOf(entry.entry.englishList().joinToString("، "))
    var tags by mutableStateOf(entry.tags.joinToString("، "))
}
