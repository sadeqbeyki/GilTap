package ir.gilan.giltap.data

/**
 * Editable core of one entry. Relations that this slice does not edit yet
 * (examples, verb tables, pronunciation notes) are kept untouched.
 */
data class EntryDraft(
    val headword: String,
    val roman: String?,
    val pos: String,
    val glossFa: String,
    val glossEn: String?,
    val definitionFa: String?,
    val note: String?,
    val plural: String?,
    val english: List<String>,
    val tags: List<String>,
)
