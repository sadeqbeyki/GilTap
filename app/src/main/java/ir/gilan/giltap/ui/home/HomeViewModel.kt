package ir.gilan.giltap.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.gilan.giltap.data.DictionaryRepository
import ir.gilan.giltap.data.local.DialectEntity
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.data.local.LanguageEntity
import ir.gilan.giltap.data.prefs.UserPrefs
import ir.gilan.giltap.util.PersianText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeFilters(
    val query: String = "",
    val languageId: String? = null,
    val dialectId: String? = null,
    val tag: String? = null,
    val letter: String? = null,
)

data class HomeUiState(
    val loading: Boolean = true,
    val total: Int = 0,
    val reviewCount: Int = 0,
    val entries: List<EntryWithDetails> = emptyList(),
    val languages: List<LanguageEntity> = emptyList(),
    val dialects: List<DialectEntity> = emptyList(),
    val filters: HomeFilters = HomeFilters(),
    val availableLetters: Set<String> = emptySet(),
    val allTags: List<String> = emptyList(),
    val showTip: Boolean = true,
) {
    fun languageName(id: String): String =
        languages.firstOrNull { it.id == id }?.name ?: id

    fun dialectName(id: String): String =
        dialects.firstOrNull { it.id == id }?.name ?: id

    val activeDialectName: String
        get() = filters.dialectId?.let(::dialectName) ?: "همه گویش‌ها"

    val activeTagName: String
        get() = filters.tag ?: "موضوع"
}

class HomeViewModel(
    private val repository: DictionaryRepository,
    private val prefs: UserPrefs,
    seedReady: Flow<Boolean>,
) : ViewModel() {

    private val filters = MutableStateFlow(HomeFilters())

    private val entriesWithReady: Flow<Pair<List<EntryWithDetails>, Boolean>> =
        combine(repository.entries, seedReady) { entries, ready -> entries to ready }

    val uiState: StateFlow<HomeUiState> = combine(
        filters,
        entriesWithReady,
        repository.languages,
        repository.dialects,
        prefs.showQuickTip,
    ) { f, (entries, ready), languages, dialects, tip ->
        val visible = entries.filter { item -> passes(item, f) }
        HomeUiState(
            loading = !ready && entries.isEmpty(),
            total = entries.size,
            reviewCount = entries.count { it.entry.needsReview.isNotEmpty() },
            entries = visible,
            languages = languages,
            dialects = dialects,
            filters = f,
            availableLetters = entries.mapNotNull { it.entry.normalized.firstOrNull()?.toString() }.toSet(),
            allTags = entries.flatMap { it.tags }.distinct().sorted(),
            showTip = tip,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    private fun passes(item: EntryWithDetails, f: HomeFilters): Boolean {
        if (f.languageId != null && item.entry.languageId != f.languageId) return false
        if (f.dialectId != null && item.entry.dialectId != f.dialectId) return false
        if (f.tag != null && f.tag !in item.tags) return false
        if (f.letter != null) {
            val first = item.entry.normalized.firstOrNull()?.toString()
            if (first != f.letter) return false
        }
        if (f.query.isNotBlank() && !matches(item, f.query)) return false
        return true
    }

    private fun matches(item: EntryWithDetails, query: String): Boolean {
        val haystack = buildString {
            append(item.entry.headword).append(' ')
            append(item.entry.roman.orEmpty()).append(' ')
            item.senses.forEach {
                append(it.glossFa).append(' ')
                append(it.glossEn.orEmpty()).append(' ')
                append(it.definitionFa.orEmpty()).append(' ')
            }
            item.examples.forEach { append(it.textDialect).append(' ') }
            item.dialectForms.forEach { append(it.form).append(' ').append(it.roman.orEmpty()).append(' ') }
            append(item.entry.englishList().joinToString(" ")).append(' ')
            append(item.entry.tags.replace('|', ' ')).append(' ')
            append(item.entry.definition.orEmpty()).append(' ')
            append(item.entry.note.orEmpty())
        }
        return PersianText.matches(haystack, query)
    }

    fun setQuery(value: String) {
        filters.value = filters.value.copy(query = value)
    }

    fun setLanguage(id: String?) {
        filters.value = filters.value.copy(languageId = id, dialectId = null)
    }

    fun setDialect(id: String?) {
        filters.value = filters.value.copy(dialectId = id)
    }

    fun setTag(tag: String?) {
        filters.value = filters.value.copy(tag = tag)
    }

    fun toggleLetter(letter: String) {
        filters.value = filters.value.copy(
            letter = if (filters.value.letter == letter) null else letter,
        )
    }

    fun dismissTip() {
        viewModelScope.launch { prefs.dismissQuickTip() }
    }

    fun addDialect(languageId: String, name: String, region: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.dialects
            val id = "custom-" + System.currentTimeMillis()
            repository.addDialect(
                DialectEntity(
                    id = id,
                    languageId = languageId,
                    name = clean,
                    region = region.trim().ifEmpty { "—" },
                    isDefault = false,
                    isCustom = true,
                    sortOrder = 100 + existing.size,
                )
            )
            filters.value = filters.value.copy(languageId = languageId, dialectId = id)
        }
    }

    companion object {
        fun factory(
            repository: DictionaryRepository,
            prefs: UserPrefs,
            seedReady: Flow<Boolean>,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { HomeViewModel(repository, prefs, seedReady) }
            }
    }
}
