package ir.gilan.giltap.util

/**
 * Parser for the dismissible in-app cheat sheet:
 * `واژه | معنی | مقوله | برچسب`
 *
 * It is deliberately forgiving: `،` and `,` separate tags, an unknown part of
 * speech falls back to «اسم», and empty leading/trailing spaces are ignored.
 */
object QuickAddParser {

    val PARTS_OF_SPEECH = listOf("اسم", "فعل", "صفت", "قید", "ضمیر", "حرف", "عبارت")

    data class Parsed(
        val headword: String,
        val glossFa: String,
        val pos: String,
        val tags: List<String>,
    )

    fun parse(raw: String): Parsed? {
        val parts = raw.split('|', '｜').map { it.trim() }
        if (parts.size < 2) return null
        val headword = parts[0]
        val gloss = parts[1]
        if (headword.isEmpty() || gloss.isEmpty()) return null

        val pos = parts.getOrNull(2)
            ?.takeIf { it in PARTS_OF_SPEECH }
            ?: "اسم"
        val tags = parts.getOrNull(3)
            ?.split('،', ',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        return Parsed(
            headword = PersianText.tidySpaces(headword),
            glossFa = PersianText.tidySpaces(gloss),
            pos = pos,
            tags = tags,
        )
    }

    fun looksLikeQuickAdd(raw: String): Boolean =
        (raw.contains('|') || raw.contains('｜')) && parse(raw) != null
}
