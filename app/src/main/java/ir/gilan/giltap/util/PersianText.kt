package ir.gilan.giltap.util

/**
 * Normalization used for both storage (`entries.normalized`) and search queries.
 * Rules documented in docs/03-data-and-search.md.
 */
object PersianText {

    private val DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val TATWEEL = Regex("\\u0640")
    private val SPACES = Regex("\\s+")

    private val DIGIT_MAP = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
    )

    fun normalize(input: String): String {
        var s = input.trim().lowercase()
        s = s.replace('\u064A', '\u06CC') // ي -> ی
            .replace('\u0649', '\u06CC') // ى -> ی
            .replace('\u0643', '\u06A9') // ك -> ک
            .replace('\u0629', '\u0647') // ة -> ه
            .replace('\u0623', '\u0627') // أ -> ا
            .replace('\u0625', '\u0627') // إ -> ا
            .replace('\u0622', '\u0627') // آ -> ا
            .replace('\u0624', '\u0648') // ؤ -> و
            .replace('\u0626', '\u06CC') // ئ -> ی
            .replace('\u200C', ' ') // ZWNJ -> space
        s = DIACRITICS.replace(s, "")
        s = TATWEEL.replace(s, "")
        s = buildString(s.length) {
            for (ch in s) append(DIGIT_MAP[ch] ?: ch)
        }
        return SPACES.replace(s, " ").trim()
    }

    /** Collapses runs of whitespace but keeps diacritics and letter forms intact. */
    fun tidySpaces(input: String): String = SPACES.replace(input.trim(), " ")

    fun toPersianDigits(input: String): String = buildString(input.length) {        for (ch in input) {
            append(
                when (ch) {
                    '0' -> '۰'; '1' -> '۱'; '2' -> '۲'; '3' -> '۳'; '4' -> '۴'
                    '5' -> '۵'; '6' -> '۶'; '7' -> '۷'; '8' -> '۸'; '9' -> '۹'
                    else -> ch
                }
            )
        }
    }

    /** True when [haystack] contains every whitespace-separated token of [query]. */
    fun matches(haystack: String, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        val h = normalize(haystack)
        return q.split(' ').all { token -> h.contains(token) }
    }
}
