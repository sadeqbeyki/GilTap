package ir.gilan.giltap.ui.capture

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.audio.AudioRecorder
import ir.gilan.giltap.audio.AudioStore
import ir.gilan.giltap.audio.SpeechToText
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.NewEntryDraft
import ir.gilan.giltap.data.ai.GeminiClient
import ir.gilan.giltap.data.local.DialectEntity
import ir.gilan.giltap.data.prefs.UserPrefs
import ir.gilan.giltap.util.PersianText
import ir.gilan.giltap.util.QuickAddParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class CaptureStep { METHOD, VOICE, TYPE, REVIEW }

data class CaptureForm(
    val headword: String = "",
    val roman: String = "",
    val pos: String = "اسم",
    val glossFa: String = "",
    val glossEn: String = "",
    val definitionFa: String = "",
    val plural: String = "",
    val english: String = "",
    val tags: String = "",
    val note: String = "",
)

data class CaptureUiState(
    val step: CaptureStep = CaptureStep.METHOD,
    val recording: Boolean = false,
    val elapsedMs: Long = 0,
    val draftAudioPath: String? = null,
    val speechActive: Boolean = false,
    val transcript: String = "",
    val rawText: String = "",
    val form: CaptureForm = CaptureForm(),
    val dialects: List<DialectEntity> = emptyList(),
    val selectedDialectId: String = "dohezari",
    val hasGeminiKey: Boolean = false,
    val aiBusy: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val savedId: String? = null,
) {
    val selectedDialect: DialectEntity?
        get() = dialects.firstOrNull { it.id == selectedDialectId }

    val canSave: Boolean
        get() = form.headword.isNotBlank() && form.glossFa.isNotBlank() && !saving
}

class CaptureViewModel(
    context: Context,
    private val repository: DictionaryRepository,
    private val prefs: UserPrefs,
) : ViewModel() {

    private val _ui = MutableStateFlow(CaptureUiState())
    val ui: StateFlow<CaptureUiState> = _ui

    private val recorder = AudioRecorder(context)
    private val speech = SpeechToText(context).apply {
        onPartial = { text -> _ui.update { it.copy(transcript = text) } }
        onFinal = { text ->
            _ui.update {
                it.copy(
                    transcript = text,
                    rawText = text,
                    speechActive = false,
                    message = "متن شنیده شد؛ قبل از ادامه بازبینی کنید",
                )
            }
        }
        onError = { reason -> _ui.update { it.copy(speechActive = false, message = reason) } }
        onStateChange = { active -> _ui.update { it.copy(speechActive = active) } }
    }
    private val gemini = GeminiClient()
    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            repository.dialects.collect { dialects ->
                _ui.update { state ->
                    val selected = state.selectedDialectId
                        .takeIf { id -> dialects.any { it.id == id } }
                        ?: dialects.firstOrNull { it.isDefault }?.id
                        ?: dialects.firstOrNull()?.id
                        ?: "dohezari"
                    state.copy(dialects = dialects, selectedDialectId = selected)
                }
            }
        }
        viewModelScope.launch {
            prefs.hasGeminiKey.collect { hasKey -> _ui.update { it.copy(hasGeminiKey = hasKey) } }
        }
    }

    fun openVoice() {
        _ui.update { it.copy(step = CaptureStep.VOICE, message = null) }
    }

    fun openType() {
        _ui.update { it.copy(step = CaptureStep.TYPE, message = null) }
    }

    fun back() {
        val state = _ui.value
        val next = when (state.step) {
            CaptureStep.METHOD -> return
            CaptureStep.VOICE, CaptureStep.TYPE -> CaptureStep.METHOD
            CaptureStep.REVIEW -> if (state.rawText.isNotBlank()) CaptureStep.TYPE else CaptureStep.VOICE
        }
        if (state.step == CaptureStep.VOICE) {
            speech.cancel()
            if (state.recording) {
                ticker?.cancel()
                recorder.cancel()
                _ui.update { it.copy(recording = false, elapsedMs = 0, message = "ضبط صدا لغو شد") }
            }
        }
        _ui.update { it.copy(step = next) }
    }

    // ---- audio pronunciation -------------------------------------------------

    fun startRecording() {
        if (recorder.isRecording) return
        _ui.value.draftAudioPath?.let { AudioStore.deleteDraft(File(it)) }
        recorder.start()
            .onSuccess {
                _ui.update { state ->
                    state.copy(recording = true, elapsedMs = 0, draftAudioPath = null, message = null)
                }
                startTicker()
            }
            .onFailure { _ui.update { it.copy(message = "ضبط صدا شروع نشد: ${it.message}") } }
    }

    fun stopRecording() {
        ticker?.cancel()
        val file = recorder.stop()
        if (file == null) {
            _ui.update { it.copy(recording = false, message = "صدا ذخیره نشد؛ دوباره تلاش کنید") }
            return
        }
        _ui.update {
            it.copy(
                recording = false,
                draftAudioPath = file.absolutePath,
                message = "صدا روی گوشی ذخیره شد؛ هنگام ذخیرهٔ واژه به آن وصل می‌شود",
            )
        }
    }

    fun discardAudio() {
        val path = _ui.value.draftAudioPath ?: return
        AudioStore.deleteDraft(File(path))
        _ui.update { it.copy(draftAudioPath = null, message = "صدا حذف شد") }
    }

    // ---- speech to text ------------------------------------------------------

    fun startSpeech() {
        if (!speech.isAvailable()) {
            _ui.update { it.copy(message = "تشخیص گفتار روی این دستگاه در دسترس نیست؛ دستی بنویسید") }
            return
        }
        if (_ui.value.recording) {
            _ui.update { it.copy(message = "اول ضبط صدا را متوقف کنید") }
            return
        }
        speech.start()
    }

    fun stopSpeech() {
        speech.stop()
        val state = _ui.value
        if (state.rawText.isBlank() && state.transcript.isNotBlank()) {
            _ui.update { it.copy(rawText = state.transcript) }
        }
    }

    fun updateRawText(text: String) {
        _ui.update { it.copy(rawText = text) }
    }

    // ---- text → form ---------------------------------------------------------

    fun continueFromText() {
        val raw = _ui.value.rawText.trim()
        if (raw.isEmpty()) {
            _ui.update { it.copy(message = "متنی برای ادامه وجود ندارد") }
            return
        }
        val quick = QuickAddParser.parse(raw)
        if (quick != null) {
            _ui.update {
                it.copy(
                    step = CaptureStep.REVIEW,
                    form = it.form.copy(
                        headword = quick.headword,
                        glossFa = quick.glossFa,
                        pos = quick.pos,
                        tags = quick.tags.joinToString("، "),
                    ),
                    message = "از قالب سریع پر شد؛ بازبینی کنید",
                )
            }
            return
        }
        // Free text (or a voice transcript): keep it as a note, never guess fields.
        _ui.update {
            it.copy(
                step = CaptureStep.REVIEW,
                form = it.form.copy(
                    headword = it.form.headword,
                    glossFa = it.form.glossFa,
                    note = if (it.form.note.isBlank()) raw else it.form.note,
                ),
                message = "متن در «کاربرد و نکته» گذاشته شد؛ سرشناسه و معنی را کامل کنید",
            )
        }
    }

    fun updateForm(transform: (CaptureForm) -> CaptureForm) {
        _ui.update { it.copy(form = transform(it.form)) }
    }

    fun selectDialect(id: String) {
        _ui.update { it.copy(selectedDialectId = id) }
    }

    // ---- optional Gemini -----------------------------------------------------

    fun structureWithAi() {
        if (_ui.value.aiBusy) return
        val state = _ui.value
        if (!state.hasGeminiKey) {
            _ui.update { it.copy(message = "کلید Gemini در تنظیمات ثبت نشده است") }
            return
        }
        val source = buildString {
            val form = state.form
            if (form.headword.isNotBlank()) append("سرشناسه: ").append(form.headword).append('\n')
            if (form.glossFa.isNotBlank()) append("معنی: ").append(form.glossFa).append('\n')
            if (form.definitionFa.isNotBlank()) append("تعریف: ").append(form.definitionFa).append('\n')
            if (form.note.isNotBlank()) append("کاربرد: ").append(form.note).append('\n')
            if (form.tags.isNotBlank()) append("برچسب‌ها: ").append(form.tags).append('\n')
            if (state.rawText.isNotBlank()) append("متن خام: ").append(state.rawText).append('\n')
            if (state.transcript.isNotBlank() && state.transcript != state.rawText) {
                append("رونوشت صدا: ").append(state.transcript)
            }
        }.trim()
        if (source.isEmpty()) {
            _ui.update { it.copy(message = "چیزی برای فرستادن وجود ندارد") }
            return
        }

        _ui.update { it.copy(aiBusy = true, message = null) }
        viewModelScope.launch {
            val key = prefs.geminiKey()
            if (key.isNullOrBlank()) {
                _ui.update { it.copy(aiBusy = false, message = "کلید خوانده نشد؛ دوباره ذخیره کنید") }
                return@launch
            }
            val model = prefs.geminiModel.first()
            gemini.structure(key, model, source)
                .onSuccess { draft ->
                    _ui.update { state ->
                        state.copy(
                            aiBusy = false,
                            step = CaptureStep.REVIEW,
                            form = state.form.copy(
                                headword = draft.headword?.takeIf { it.isNotBlank() } ?: state.form.headword,
                                roman = draft.roman?.takeIf { it.isNotBlank() } ?: state.form.roman,
                                pos = draft.pos?.takeIf { it in QuickAddParser.PARTS_OF_SPEECH }
                                    ?: state.form.pos,
                                glossFa = draft.glossFa?.takeIf { it.isNotBlank() } ?: state.form.glossFa,
                                glossEn = draft.glossEn?.takeIf { it.isNotBlank() } ?: state.form.glossEn,
                                definitionFa = draft.definitionFa?.takeIf { it.isNotBlank() }
                                    ?: state.form.definitionFa,
                                plural = draft.plural?.takeIf { it.isNotBlank() } ?: state.form.plural,
                                english = draft.english.orEmpty().filter { it.isNotBlank() }
                                    .joinToString("، ")
                                    .ifBlank { state.form.english },
                                tags = draft.tags.orEmpty().filter { it.isNotBlank() }
                                    .joinToString("، ")
                                    .ifBlank { state.form.tags },
                                note = draft.note?.takeIf { it.isNotBlank() }
                                    ?: state.form.note.ifBlank { state.rawText },
                            ),
                            message = "پیشنهاد Gemini اعمال شد؛ همهٔ فیلدها را بازبینی کنید",
                        )
                    }
                }
                .onFailure { error ->
                    _ui.update {
                        it.copy(aiBusy = false, message = error.message ?: "ساختاردهی با Gemini ممکن نشد")
                    }
                }
        }
    }

    // ---- save ----------------------------------------------------------------

    fun save() {
        val state = _ui.value
        if (!state.canSave) {
            _ui.update { it.copy(message = "سرشناسه و معنی فارسی اجباری‌اند") }
            return
        }
        val dialect = state.selectedDialect
        _ui.update { it.copy(saving = true, message = null) }
        viewModelScope.launch {
            val draft = NewEntryDraft(
                headword = state.form.headword,
                roman = state.form.roman,
                pos = state.form.pos,
                glossFa = state.form.glossFa,
                glossEn = state.form.glossEn,
                definitionFa = state.form.definitionFa,
                plural = state.form.plural,
                english = splitList(state.form.english),
                tags = splitList(state.form.tags),
                note = state.form.note,
                languageId = dialect?.languageId ?: "gilaki",
                dialectId = dialect?.id ?: "dohezari",
                region = dialect?.region,
            )
            val audio = state.draftAudioPath?.let(::File)
            val id = repository.createEntry(draft, audio)
            _ui.update {
                if (id == null) {
                    it.copy(saving = false, message = "ذخیره نشد؛ دوباره تلاش کنید")
                } else {
                    it.copy(
                        saving = false,
                        savedId = id,
                        draftAudioPath = null,
                        message = "واژه ذخیره شد",
                    )
                }
            }
        }
    }

    fun consumeMessage() {
        _ui.update { it.copy(message = null) }
    }

    fun notify(text: String) {
        _ui.update { it.copy(message = text) }
    }

    fun consumeSaved() {
        _ui.update { it.copy(savedId = null) }
    }

    override fun onCleared() {
        ticker?.cancel()
        recorder.cancel()
        speech.destroy()
        val audio = _ui.value.draftAudioPath?.let(::File)
        if (_ui.value.savedId == null) AudioStore.deleteDraft(audio)
        super.onCleared()
    }

    private fun startTicker() {
        ticker?.cancel()
        val started = System.currentTimeMillis()
        ticker = viewModelScope.launch {
            while (true) {
                delay(100)
                val elapsed = System.currentTimeMillis() - started
                _ui.update { it.copy(elapsedMs = elapsed) }
                if (elapsed >= MAX_RECORDING_MS) {
                    stopRecording()
                    break
                }
            }
        }
    }

    private fun splitList(raw: String): List<String> =
        raw.split('،', ',', '|').map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        private const val MAX_RECORDING_MS = 120_000L

        fun factory(
            context: Context,
            repository: DictionaryRepository,
            prefs: UserPrefs,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CaptureViewModel(context.applicationContext, repository, prefs) }
        }
    }
}
