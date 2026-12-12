package ir.gilan.giltap.data

/**
 * Everything needed to create a brand-new Dohezari entry. Only [headword] and
 * [glossFa] are required; the rest can stay empty and be completed later.
 */
data class NewEntryDraft(
    val headword: String,
    val roman: String? = null,
    val pos: String = "اسم",
    val glossFa: String,
    val glossEn: String? = null,
    val definitionFa: String? = null,
    val plural: String? = null,
    val english: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val note: String? = null,
    val languageId: String = "gilaki",
    val dialectId: String = "dohezari",
    val region: String? = null,
)
