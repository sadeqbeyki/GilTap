package ir.gilan.giltap.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.local.EntryRevisionEntity
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.util.PersianText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EntryUiState(
    val loading: Boolean = true,
    val entry: EntryWithDetails? = null,
    val languageName: String = "",
    val dialectName: String = "",
    val revisions: List<EntryRevisionEntity> = emptyList(),
)

class EntryViewModel(
    private val repository: DictionaryRepository,
    entryId: String,
) : ViewModel() {

    val state: StateFlow<EntryUiState> = combine(
        repository.entry(entryId),
        repository.languages,
        repository.dialects,
        repository.revisions(entryId),
    ) { entry, languages, dialects, revisions ->
        EntryUiState(
            loading = false,
            entry = entry,
            languageName = languages.firstOrNull { it.id == entry?.entry?.languageId }?.name.orEmpty(),
            dialectName = dialects.firstOrNull { it.id == entry?.entry?.dialectId }?.name.orEmpty(),
            revisions = revisions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EntryUiState(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun consumeMessage() {
        _message.value = null
    }

    fun decideForm(formId: Long, status: String) {
        val entry = state.value.entry ?: return
        viewModelScope.launch {
            val version = repository.setFormStatus(entry, formId, status)
            _message.value = when {
                version == null -> "تغییری اعمال نشد"
                status == "confirmed" -> "معادل تأیید شد · نسخهٔ ${fa(version)}"
                else -> "پیشنهاد رد شد · نسخهٔ ${fa(version)}"
            }
        }
    }

    fun restore(revision: EntryRevisionEntity) {
        val entry = state.value.entry ?: return
        viewModelScope.launch {
            val version = repository.restore(entry, revision)
            _message.value = if (version == null) {
                "این نسخه قابل بازگردانی نیست"
            } else {
                "نسخهٔ ${fa(revision.version)} بازگردانی شد · نسخهٔ تازه: ${fa(version)}"
            }
        }
    }

    private fun fa(value: Int): String = PersianText.toPersianDigits(value.toString())

    companion object {
        fun factory(repository: DictionaryRepository, entryId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { EntryViewModel(repository, entryId) }
            }
    }
}
