package ir.gilan.giltap.ui.capture

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.gilan.giltap.data.local.DialectEntity
import ir.gilan.giltap.ui.components.BadgeTone
import ir.gilan.giltap.ui.components.GvBadge
import ir.gilan.giltap.ui.components.GvChip
import ir.gilan.giltap.ui.components.GvSectionTitle
import ir.gilan.giltap.ui.components.GvTipCard
import ir.gilan.giltap.ui.theme.GilTapTheme
import ir.gilan.giltap.util.QuickAddParser

@Composable
fun CaptureScreen(
    viewModel: CaptureViewModel,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val extras = GilTapTheme.colors
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var pendingVoice by remember { mutableStateOf(false) }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingVoice) viewModel.openVoice()
        else if (!granted) viewModel.notify("برای ضبط صدا اجازهٔ میکروفون لازم است؛ می‌توانید دستی بنویسید")
        pendingVoice = false
    }

    LaunchedEffect(state.message) {
        val text = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.consumeMessage()
    }
    LaunchedEffect(state.savedId) {
        val id = state.savedId ?: return@LaunchedEffect
        viewModel.consumeSaved()
        onSaved(id)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            val title = when (state.step) {
                CaptureStep.METHOD -> "ثبت واژهٔ تازه"
                CaptureStep.VOICE -> "می‌گویم"
                CaptureStep.TYPE -> "می‌نویسم"
                CaptureStep.REVIEW -> "بازبینی و ذخیره"
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (state.step == CaptureStep.METHOD) onClose() else viewModel.back()
                    },
                ) {
                    Icon(
                        imageVector = if (state.step == CaptureStep.METHOD) {
                            Icons.Filled.Close
                        } else {
                            Icons.AutoMirrored.Filled.ArrowBack
                        },
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (state.step == CaptureStep.REVIEW) {
                        Text(
                            text = "پیش‌نویس · پس از ذخیره قابل ویرایش است",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            when (state.step) {
                CaptureStep.METHOD -> MethodStep(
                    onVoice = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.openVoice()
                        } else {
                            pendingVoice = true
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onType = viewModel::openType,
                    onImage = { },
                )

                CaptureStep.VOICE -> VoiceStep(state = state, viewModel = viewModel)
                CaptureStep.TYPE -> TypeStep(state = state, viewModel = viewModel)
                CaptureStep.REVIEW -> ReviewStep(state = state, viewModel = viewModel)
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
}

@Composable
private fun MethodStep(
    onVoice: () -> Unit,
    onType: () -> Unit,
    onImage: () -> Unit,
) {
    val extras = GilTapTheme.colors
    var imageMessage by remember { mutableStateOf(false) }
    var tipVisible by remember { mutableStateOf(true) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = "سریع‌ترین راه را انتخاب کنید",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))

        CaptureOption(
            icon = Icons.Filled.Mic,
            title = "می‌گویم",
            subtitle = "تلفظ را ضبط کن یا متن را بگو",
            tint = MaterialTheme.colorScheme.primary,
            tintBg = extras.greenTint,
            onClick = onVoice,
        )
        Spacer(Modifier.height(9.dp))
        CaptureOption(
            icon = Icons.Filled.Edit,
            title = "می‌نویسم",
            subtitle = "قالب سریع یا فرم کامل",
            tint = extras.info,
            tintBg = extras.info.copy(alpha = 0.12f),
            onClick = onType,
        )
        Spacer(Modifier.height(9.dp))
        CaptureOption(
            icon = Icons.Filled.PhotoCamera,
            title = "از تصویر یا کاغذ",
            subtitle = "به‌زودی — خواندن دست‌نویس",
            tint = extras.gold,
            tintBg = extras.goldTint,
            onClick = { imageMessage = true },
        )
        if (imageMessage) {
            Text(
                text = "خواندن تصویر هنوز فعال نیست؛ از صدا یا نوشتن استفاده کنید.",
                style = MaterialTheme.typography.labelSmall,
                color = extras.amber,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        if (tipVisible) {
            GvTipCard(
                text = "قالب سریع: واژه | معنی | مقوله | برچسب — یک خط کافی است.",
                onDismiss = { tipVisible = false },
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "صدا روی گوشی می‌ماند. بدون اینترنت هم می‌توانید واژه بسازید.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun VoiceStep(state: CaptureUiState, viewModel: CaptureViewModel) {
    val extras = GilTapTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = "دو ابزار جدا: ضبط تلفظ برای خودِ واژه، و گفتن متن برای تبدیل به نوشتار.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GvSectionTitle("۱ · ضبط تلفظ (اختیاری)")
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (state.recording) {
                        formatDuration(state.elapsedMs)
                    } else if (state.draftAudioPath != null) {
                        "صدا آماده است ✓"
                    } else {
                        "تا ۲ دقیقه"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.recording) extras.danger else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.recording) extras.danger.copy(alpha = 0.12f) else extras.greenTint
                        )
                        .clickable {
                            if (state.recording) viewModel.stopRecording() else viewModel.startRecording()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.recording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (state.recording) "توقف ضبط" else "شروع ضبط",
                        tint = if (state.recording) extras.danger else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = if (state.recording) "برای پایان ضربه بزنید" else "برای ضبط ضربه بزنید",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (state.draftAudioPath != null && !state.recording) {
                    TextButton(onClick = viewModel::discardAudio) {
                        Text("حذف صدا", color = extras.danger)
                    }
                }
            }
        }

        GvSectionTitle("۲ · گفتن متن (روی دستگاه)")
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, extras.line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = "واژه، معنی و کاربرد را بگویید؛ اگر مدل فارسی نصب باشد، همین‌جا نوشته می‌شود.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.speechActive) extras.goldTint else extras.greenTint,
                        modifier = Modifier.clickable {
                            if (state.speechActive) viewModel.stopSpeech() else viewModel.startSpeech()
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (state.speechActive) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (state.speechActive) extras.gold else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.speechActive) "پایان شنیدن" else "شروع شنیدن",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (state.transcript.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "شنیده شد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (state.speechActive || state.transcript.isNotBlank()) {
                    Text(
                        text = state.transcript.ifBlank { "در حال شنیدن…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        GvSectionTitle("متن پیش‌نویس")
        OutlinedTextField(
            value = state.rawText,
            onValueChange = viewModel::updateRawText,
            placeholder = { Text("این‌جا بنویسید یا متن شنیده‌شده را اصلاح کنید") },
            minLines = 3,
            maxLines = 8,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().imePadding(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            if (state.hasGeminiKey) {
                TextButton(onClick = viewModel::structureWithAi, enabled = !state.aiBusy) {
                    Text(if (state.aiBusy) "در حال ساختاردهی…" else "ساختاردهی با Gemini")
                }
            }
            TextButton(
                onClick = viewModel::continueFromText,
                enabled = state.rawText.isNotBlank(),
            ) {
                Text("ادامه", fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = if (state.hasGeminiKey) {
                "Gemini فقط وقتی خودتان بزنید اجرا می‌شود و چیزی را خودکار ذخیره نمی‌کند."
            } else {
                "بدون کلید Gemini هم می‌توانید متن را دستی در فرم بازبینی کامل کنید."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TypeStep(state: CaptureUiState, viewModel: CaptureViewModel) {
    var tipVisible by remember { mutableStateOf(true) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp)
            .imePadding(),
    ) {
        Text(
            text = "قالب سریع: واژه | معنی | مقوله | برچسب",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "مثال: پیجه | علف چریدن | اسم | دام، کشاورزی",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp, bottom = 8.dp),
        )
        OutlinedTextField(
            value = state.rawText,
            onValueChange = viewModel::updateRawText,
            placeholder = { Text("واژه | معنی | مقوله | برچسب") },
            minLines = 4,
            maxLines = 10,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "مقوله‌های مجاز: " + QuickAddParser.PARTS_OF_SPEECH.joinToString("، "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            if (state.hasGeminiKey) {
                TextButton(onClick = viewModel::structureWithAi, enabled = !state.aiBusy) {
                    Text(if (state.aiBusy) "در حال ساختاردهی…" else "ساختاردهی با Gemini")
                }
            }
            TextButton(
                onClick = viewModel::continueFromText,
                enabled = state.rawText.isNotBlank(),
            ) {
                Text("ادامه", fontWeight = FontWeight.Bold)
            }
        }
        if (tipVisible) {
            GvTipCard(
                text = "اگر فقط یک جملهٔ آزاد نوشتید، در «کاربرد و نکته» می‌نشیند و خودتان سرشناسه و معنی را کامل می‌کنید.",
                onDismiss = { tipVisible = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewStep(state: CaptureUiState, viewModel: CaptureViewModel) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    val form = state.form

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
            .imePadding(),
    ) {
        if (state.draftAudioPath != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(extras.greenTint.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .border(1.dp, extras.greenSoft.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Mic,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "تلفظ ضبط شد و با ذخیره به واژه وصل می‌شود",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = viewModel::discardAudio) {
                    Text("حذف", color = extras.danger)
                }
            }
        }

        CaptureField(
            label = "سرشناسهٔ دوهزاری *",
            value = form.headword,
            onValueChange = { value -> viewModel.updateForm { it.copy(headword = value) } },
            singleLine = true,
        )
        CaptureField(
            label = "آوانگاری (لاتین)",
            value = form.roman,
            onValueChange = { value -> viewModel.updateForm { it.copy(roman = value) } },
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
            QuickAddParser.PARTS_OF_SPEECH.forEach { option ->
                GvChip(
                    text = option,
                    selected = form.pos == option,
                    onClick = { viewModel.updateForm { it.copy(pos = option) } },
                )
            }
        }

        Text(
            text = "گویش",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.dialects.forEach { dialect ->
                DialectChip(
                    dialect = dialect,
                    selected = state.selectedDialectId == dialect.id,
                    onClick = { viewModel.selectDialect(dialect.id) },
                )
            }
        }

        GvSectionTitle("معنی")
        CaptureField(
            label = "معنی فارسی *",
            value = form.glossFa,
            onValueChange = { value -> viewModel.updateForm { it.copy(glossFa = value) } },
        )
        CaptureField(
            label = "معادل انگلیسی (اختیاری)",
            value = form.glossEn,
            onValueChange = { value -> viewModel.updateForm { it.copy(glossEn = value) } },
            keyboardType = KeyboardType.Ascii,
        )
        CaptureField(
            label = "توضیح بیشتر",
            value = form.definitionFa,
            onValueChange = { value -> viewModel.updateForm { it.copy(definitionFa = value) } },
            minLines = 2,
        )

        GvSectionTitle("جزئیات")
        CaptureField(
            label = "جمع",
            value = form.plural,
            onValueChange = { value -> viewModel.updateForm { it.copy(plural = value) } },
            singleLine = true,
        )
        CaptureField(
            label = "واژه‌های انگلیسی",
            value = form.english,
            onValueChange = { value -> viewModel.updateForm { it.copy(english = value) } },
            singleLine = true,
            hint = "با «،» جدا کنید",
        )
        CaptureField(
            label = "برچسب‌ها",
            value = form.tags,
            onValueChange = { value -> viewModel.updateForm { it.copy(tags = value) } },
            singleLine = true,
            hint = "مثلاً ابزار، کشاورزی",
        )
        CaptureField(
            label = "کاربرد و نکته",
            value = form.note,
            onValueChange = { value -> viewModel.updateForm { it.copy(note = value) } },
            minLines = 3,
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.hasGeminiKey) {
                TextButton(onClick = viewModel::structureWithAi, enabled = !state.aiBusy) {
                    Text(if (state.aiBusy) "…" else "بازچینش با Gemini")
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (state.canSave) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.clickable(enabled = state.canSave) { viewModel.save() },
            ) {
                Text(
                    text = if (state.saving) "در حال ذخیره…" else "ذخیرهٔ واژه",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                )
            }
        }
        Text(
            text = "این واژه به‌صورت پیش‌نویس ذخیره می‌شود و از صفحهٔ واژه قابل ویرایش است.",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }
}

@Composable
private fun DialectChip(
    dialect: DialectEntity,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extras = GilTapTheme.colors
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) scheme.primary else scheme.surface)
            .border(
                1.dp,
                if (selected) scheme.primary else extras.line,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GvBadge(
            text = if (dialect.languageId == "tabari") "طبری" else "گیلکی",
            tone = BadgeTone.Gold,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = dialect.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
    }
}

@Composable
private fun CaptureField(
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

private fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    val raw = "%02d:%02d".format(java.util.Locale.US, minutes, seconds)
    return ir.gilan.giltap.util.PersianText.toPersianDigits(raw)
}
