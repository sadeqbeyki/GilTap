package ir.gilan.giltap.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.EntryDraft
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.util.PersianText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EditUiState(
    val loading: Boolean = true,
    val entry: EntryWithDetails? = null,
)

sealed interface EditEvent {
    data class Saved(val version: Int) : EditEvent
    data class FormUpdated(val version: Int) : EditEvent
    data object NoChange : EditEvent
    data class Failed(val reason: String) : EditEvent
}

class EditViewModel(
    private val repository: DictionaryRepository,
    entryId: String,
) : ViewModel() {

    val state: StateFlow<EditUiState> = repository.entry(entryId)
        .map { EditUiState(loading = false, entry = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EditUiState(),
        )

    private val _events = MutableStateFlow<EditEvent?>(null)
    val events: StateFlow<EditEvent?> = _events

    fun consumeEvent() {
        _events.value = null
    }

    fun save(draft: EntryDraft) {
        val entry = state.value.entry ?: return
        viewModelScope.launch {
            runCatching { repository.saveEntry(entry, draft) }
                .onSuccess { version ->
                    _events.value = if (version == null) EditEvent.NoChange else EditEvent.Saved(version)
                }
                .onFailure { _events.value = EditEvent.Failed("ذخیره نشد: ${it.message}") }
        }
    }

    fun decideForm(formId: Long, status: String) {
        val entry = state.value.entry ?: return
        viewModelScope.launch {
            runCatching { repository.setFormStatus(entry, formId, status) }
                .onSuccess { version ->
                    _events.value = if (version == null) {
                        EditEvent.NoChange
                    } else {
                        EditEvent.FormUpdated(version)
                    }
                }
                .onFailure { _events.value = EditEvent.Failed("ثبت معادل نشد") }
        }
    }

    companion object {
        fun factory(repository: DictionaryRepository, entryId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { EditViewModel(repository, entryId) }
            }
    }
}

/** Turns the text fields into a draft; separators are forgiving (، , |). */
fun buildDraft(
    headword: String,
    roman: String,
    pos: String,
    glossFa: String,
    glossEn: String,
    definitionFa: String,
    note: String,
    plural: String,
    english: String,
    tags: String,
): EntryDraft = EntryDraft(
    headword = headword,
    roman = roman,
    pos = pos,
    glossFa = glossFa,
    glossEn = glossEn,
    definitionFa = definitionFa,
    note = note,
    plural = plural,
    english = splitList(english),
    tags = splitList(tags),
)

fun splitList(raw: String): List<String> =
    raw.split('،', ',', '|')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

fun faVersion(version: Int): String = PersianText.toPersianDigits(version.toString())
