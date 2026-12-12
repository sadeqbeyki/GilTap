package ir.gilan.giltap.ui.entry

import android.content.Intent
import android.media.MediaPlayer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.gilan.giltap.data.local.DialectFormEntity
import ir.gilan.giltap.data.local.EntryRevisionEntity
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.ui.components.BadgeTone
import ir.gilan.giltap.ui.components.AutoFitSingleLineText
import ir.gilan.giltap.ui.components.GvBadge
import ir.gilan.giltap.ui.components.GvEmptyState
import ir.gilan.giltap.ui.components.GvSectionTitle
import ir.gilan.giltap.ui.components.fa
import ir.gilan.giltap.ui.theme.GilTapTheme
import ir.gilan.giltap.ui.theme.RomanStyle
import ir.gilan.giltap.util.Dates
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File


@Composable
fun EntryScreen(
    viewModel: EntryViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.consumeMessage()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                onBack = onBack,
                onEdit = onEdit,
            )

            val entry = state.entry
            if (entry == null) {
                GvEmptyState(
                    title = if (state.loading) "در حال بارگذاری…" else "واژه پیدا نشد",
                    body = "این واژه حذف شده یا شناسهٔ آن معتبر نیست.",
                    modifier = Modifier.padding(top = 40.dp),
                )
            } else {
                EntryContent(
                    entry = entry,
                    languageName = state.languageName,
                    dialectName = state.dialectName,
                    revisions = state.revisions,
                    onConfirmForm = { viewModel.decideForm(it, "confirmed") },
                    onRejectForm = { viewModel.decideForm(it, "rejected") },
                    onRestore = viewModel::restore,
                    onEdit = onEdit,
                    onPlayAudio = {
                        if (!playPronunciation(context, entry.entry.audioPath)) {
                            scope.launch {
                                snackbar.showSnackbar("صدای تلفظ برای این واژه ثبت نشده است")
                            }
                        }
                    },
                    onShare = {
                        val text = buildString {
                            append(entry.entry.headword)
                            entry.entry.roman?.let { append(" (").append(it).append(")") }
                            entry.senses.firstOrNull()?.glossFa?.let { append(" — ").append(it) }
                            append("\nگیل تپ")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "اشتراک واژه"))
                    },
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
private fun TopBar(onBack: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "بازگشت",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = "واژه",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "ویرایش",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EntryContent(
    entry: EntryWithDetails,
    languageName: String,
    dialectName: String,
    revisions: List<EntryRevisionEntity>,
    onConfirmForm: (Long) -> Unit,
    onRejectForm: (Long) -> Unit,
    onRestore: (EntryRevisionEntity) -> Unit,
    onEdit: () -> Unit,
    onPlayAudio: () -> Unit,
    onShare: () -> Unit,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    val e = entry.entry

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                AutoFitSingleLineText(
                    text = e.headword,
                    style = MaterialTheme.typography.displayLarge,
                    color = scheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                e.roman?.let {
                    Text(
                        text = it,
                        style = RomanStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(extras.greenTint)
                    .border(1.dp, extras.greenSoft.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onPlayAudio),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = if (e.audioPath != null) "پخش تلفظ" else "تلفظ ثبت نشده",
                    tint = if (e.audioPath != null) {
                        scheme.primary
                    } else {
                        scheme.onSurfaceVariant.copy(alpha = 0.5f)
                    },
                )
            }
        }

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            GvBadge(languageName, BadgeTone.Language)
            GvBadge(dialectName, BadgeTone.Dialect)
            e.region?.let { GvBadge(it, BadgeTone.Region) }
            GvBadge(e.pos, BadgeTone.Region)
            if (e.romanStatus == "approximate") {
                GvBadge("⚠ آوانگاری تقریبی", BadgeTone.Warn)
            }
        }

        GvSectionTitle("معنی")
        entry.senses.forEachIndexed { index, sense ->
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = scheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(extras.greenTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = fa(index + 1),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = sense.glossFa,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                        )
                    }
                    sense.definitionFa?.takeIf { it.isNotBlank() && it != sense.glossFa }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    sense.glossEn?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = "EN · $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    val examples = entry.examples
                    if (examples.isNotEmpty() && index == 0) {
                        Column(Modifier.padding(top = 8.dp)) {
                            examples.forEach { ex ->
                                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                    Box(
                                        Modifier
                                            .width(2.dp)
                                            .height(34.dp)
                                            .background(extras.greenSoft.copy(alpha = 0.35f)),
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Column {
                                        Text(
                                            text = ex.textDialect,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurface,
                                        )
                                        ex.textFa?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (index == 0 && examples.isEmpty()) {
                        Text(
                            text = "⚠ هنوز مثال و صدای نمونه ندارد — در فاز ۲ اضافه می‌شود",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.amber,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }

        e.note?.takeIf { it.isNotBlank() }?.let { note ->
            GvSectionTitle("کاربرد و نکته")
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = scheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                )
            }
        }

        val confirmed = entry.dialectForms.filter { it.status == "confirmed" }
        val suggested = entry.dialectForms.filter { it.status != "confirmed" && it.status != "rejected" }
        GvSectionTitle("معادل گویشی/زبانی · اختیاری")
        if (confirmed.isEmpty() && suggested.isEmpty()) {
            Text(
                text = "هنوز معادلی ثبت نشده است؛ این بخش می‌تواند خالی بماند.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        confirmed.forEach { form -> EquivalentRow(form) }
        suggested.forEach { form ->
            SuggestionCard(
                form = form,
                onConfirm = { onConfirmForm(form.id) },
                onReject = { onRejectForm(form.id) },
            )
        }

        if (e.plural != null || entry.verbForm != null) {
            GvSectionTitle("صرف و جمع")
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                e.plural?.let { FormRow("جمع", it) }
                entry.verbForm?.let { v ->
                    v.infinitive?.let { FormRow("مصدر", it) }
                    v.imperative2sg?.let { FormRow("امر مفرد", it) }
                    v.imperative2pl?.let { FormRow("امر جمع", it) }
                    ConjugationTable(v.past, v.negativePast, v.interrogativePast)
                }
            }
        }

        entry.needsReview.takeIf { it.isNotEmpty() }?.let { items ->
            GvSectionTitle("نیاز به بازبینی")
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = extras.amber.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, extras.amber.copy(alpha = 0.3f)),
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                    items.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = scheme.onSurface) }
                }
            }
        }

        val english = e.englishList()
        if (english.isNotEmpty()) {
            GvSectionTitle("معادل انگلیسی")
            Text(
                text = english.joinToString("، "),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
            )
        }

        if (revisions.isNotEmpty()) {
            GvSectionTitle("تاریخچه")
            revisions.forEachIndexed { index, revision ->
                RevisionRow(
                    revision = revision,
                    isCurrent = index == 0,
                    onRestore = { onRestore(revision) },
                )
            }
        }

        GvSectionTitle("منبع")
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = scheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(extras.bgAlt),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("د", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "گویشور دوهزاری · $dialectName",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "ثبت اولیه · نسخهٔ ${fa(e.version)} · رضایت ثبت نشده ⚠",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f).clickable(onClick = onEdit),
                shape = RoundedCornerShape(14.dp),
                color = scheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ویرایش", style = MaterialTheme.typography.bodySmall, color = scheme.onPrimary)
                }
            }
            Surface(
                modifier = Modifier.weight(1f).clickable(onClick = onShare),
                shape = RoundedCornerShape(14.dp),
                color = scheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        Text(
            text = "هر ویرایش، نسخهٔ جدید می‌سازد و قابل بازگردانی است.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

@Composable
private fun EquivalentRow(form: DialectFormEntity) {
    val extras = GilTapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 7.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(extras.greenTint.copy(alpha = 0.6f))
            .border(1.dp, extras.greenSoft.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GvBadge(if (form.languageId == "tabari") "طبری" else "گیلکی", BadgeTone.Gold)
        Spacer(Modifier.width(8.dp))
        Text(form.form, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        form.roman?.let {
            Spacer(Modifier.width(6.dp))
            Text(it, style = RomanStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Text("تأییدشده", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SuggestionCard(
    form: DialectFormEntity,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
) {
    val extras = GilTapTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 7.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(extras.goldTint.copy(alpha = 0.55f))
            .border(1.dp, extras.gold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GvBadge("تأییدنشده", BadgeTone.Gold)
            Spacer(Modifier.width(8.dp))
            Text(form.form, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            form.roman?.let {
                Spacer(Modifier.width(6.dp))
                Text(it, style = RomanStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        form.source?.let {
            Text(
                text = "منبع: $it",
                style = MaterialTheme.typography.labelSmall,
                color = extras.gold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onReject) {
                Text("رد", style = MaterialTheme.typography.labelMedium, color = extras.danger)
            }
            TextButton(onClick = onConfirm) {
                Text("تأیید معادل", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RevisionRow(
    revision: EntryRevisionEntity,
    isCurrent: Boolean,
    onRestore: () -> Unit,
) {
    val extras = GilTapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.line, RoundedCornerShape(12.dp))
            .padding(start = 11.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "نسخهٔ ${fa(revision.version)} · ${revision.summary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = Dates.jalaliDateTime(revision.createdAt) +
                    if (isCurrent) " · نسخهٔ کنونی" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!isCurrent) {
            TextButton(onClick = onRestore) {
                Text("بازگردانی", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun FormRow(label: String, value: String) {
    val extras = GilTapTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ConjugationTable(past: String?, negative: String?, interrogative: String?) {
    val persons = listOf("اول‌شخص مفرد", "دوم‌شخص مفرد", "سوم‌شخص مفرد", "اول‌شخص جمع", "دوم‌شخص جمع", "سوم‌شخص جمع")
    val positive = parseList(past)
    val neg = parseList(negative)
    val question = parseList(interrogative)
    if (positive.isEmpty() && neg.isEmpty() && question.isEmpty()) return

    val extras = GilTapTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row {
                Text("صیغه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                Text("مثبت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("منفی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("سؤالی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            }
            persons.forEachIndexed { i, person ->
                Row(Modifier.padding(top = 5.dp)) {
                    Text(person, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                    Text(positive.getOrNull(i).orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Text(neg.getOrNull(i).orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Text(question.getOrNull(i).orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun parseList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        Json.decodeFromString<List<String>>(raw)
    }.getOrDefault(emptyList())
}

/** Plays the entry's on-device pronunciation file; false when none exists. */
private fun playPronunciation(context: android.content.Context, relativePath: String?): Boolean {
    if (relativePath.isNullOrBlank()) return false
    val file = File(context.filesDir, relativePath)
    if (!file.exists()) return false
    return runCatching {
        MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener { it.release() }
            setOnErrorListener { player, _, _ ->
                player.release()
                true
            }
            prepare()
            start()
        }
    }.isSuccess
}
