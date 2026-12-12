package ir.gilan.giltap.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.data.DictionaryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val entries: Int = 0,
    val languages: Int = 0,
    val dialects: Int = 0,
)

class SettingsViewModel(repository: DictionaryRepository) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        repository.entries,
        repository.languages,
        repository.dialects,
    ) { entries, languages, dialects ->
        SettingsUiState(
            entries = entries.size,
            languages = languages.size,
            dialects = dialects.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    companion object {
        fun factory(repository: DictionaryRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { SettingsViewModel(repository) } }
    }
}
