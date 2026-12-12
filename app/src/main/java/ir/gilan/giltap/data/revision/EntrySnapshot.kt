package ir.gilan.giltap.data.revision

import ir.gilan.giltap.data.local.EntryWithDetails
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class FormSnapshot(
    val languageId: String,
    val dialectId: String,
    val form: String,
    val roman: String? = null,
    val status: String = "reported",
    val source: String? = null,
    val note: String? = null,
)

@Serializable
data class ExampleSnapshot(
    val textDialect: String,
    val textFa: String? = null,
)

/**
 * Everything a revision needs to be shown in history and (partly) restored.
 * Backward compatible: unknown keys are ignored, missing ones get defaults.
 */
@Serializable
data class EntrySnapshot(
    val format: Int = 1,
    val headword: String,
    val roman: String? = null,
    val pos: String = "اسم",
    val glossFa: String = "",
    val glossEn: String? = null,
    val definitionFa: String? = null,
    val note: String? = null,
    val plural: String? = null,
    val audioPath: String? = null,
    val english: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val forms: List<FormSnapshot> = emptyList(),
    val examples: List<ExampleSnapshot> = emptyList(),
) {
    fun toJson(): String = JSON.encodeToString(this)

    companion object {
        private val JSON = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun of(entry: EntryWithDetails): EntrySnapshot = EntrySnapshot(
            headword = entry.entry.headword,
            roman = entry.entry.roman,
            pos = entry.entry.pos,
            glossFa = entry.senses.firstOrNull()?.glossFa.orEmpty(),
            glossEn = entry.senses.firstOrNull()?.glossEn,
            definitionFa = entry.senses.firstOrNull()?.definitionFa ?: entry.entry.definition,
            note = entry.entry.note,
            plural = entry.entry.plural,
            audioPath = entry.entry.audioPath,
            english = entry.entry.englishList(),
            tags = entry.tags,
            forms = entry.dialectForms.map {
                FormSnapshot(
                    languageId = it.languageId,
                    dialectId = it.dialectId,
                    form = it.form,
                    roman = it.roman,
                    status = it.status,
                    source = it.source,
                    note = it.note,
                )
            },
            examples = entry.examples.map {
                ExampleSnapshot(textDialect = it.textDialect, textFa = it.textFa)
            },
        )

        fun parse(raw: String): EntrySnapshot? =
            runCatching { JSON.decodeFromString<EntrySnapshot>(raw) }.getOrNull()
    }
}
