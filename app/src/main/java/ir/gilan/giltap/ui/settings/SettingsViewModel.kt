package ir.gilan.giltap.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.prefs.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val entries: Int = 0,
    val languages: Int = 0,
    val dialects: Int = 0,
    val hasGeminiKey: Boolean = false,
    val geminiModel: String = UserPrefs.DEFAULT_MODEL,
)

class SettingsViewModel(
    repository: DictionaryRepository,
    private val prefs: UserPrefs,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        repository.entries,
        repository.languages,
        repository.dialects,
        prefs.hasGeminiKey,
        prefs.geminiModel,
    ) { entries, languages, dialects, hasKey, model ->
        SettingsUiState(
            entries = entries.size,
            languages = languages.size,
            dialects = dialects.size,
            hasGeminiKey = hasKey,
            geminiModel = model,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun consumeMessage() {
        _message.value = null
    }

    fun saveGeminiKey(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) {
            _message.value = "کلید خالی است"
            return
        }
        viewModelScope.launch {
            val ok = prefs.saveGeminiKey(clean)
            _message.value = if (ok) {
                "کلید ذخیره شد؛ فقط روی همین دستگاه رمزگشایی می‌شود"
            } else {
                "ذخیرهٔ امن کلید ممکن نشد"
            }
        }
    }

    fun clearGeminiKey() {
        viewModelScope.launch {
            prefs.clearGeminiKey()
            _message.value = "کلید حذف شد"
        }
    }

    fun saveGeminiModel(model: String) {
        viewModelScope.launch {
            prefs.saveGeminiModel(model)
            _message.value = "نام مدل ذخیره شد"
        }
    }

    companion object {
        fun factory(repository: DictionaryRepository, prefs: UserPrefs): ViewModelProvider.Factory =
            viewModelFactory { initializer { SettingsViewModel(repository, prefs) } }
    }
}
