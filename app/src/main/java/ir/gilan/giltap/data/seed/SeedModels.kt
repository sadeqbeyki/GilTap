package ir.gilan.giltap.data.seed

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SeedFile(
    val format: String = "",
    val version: Int = 2,
    val languages: List<SeedLanguage> = emptyList(),
    val dialects: List<SeedDialect> = emptyList(),
    val entries: List<SeedEntry> = emptyList(),
)

@Serializable
data class SeedLanguage(
    val id: String,
    val name: String,
    val code: String,
    val isBase: Boolean = false,
)

@Serializable
data class SeedDialect(
    val id: String,
    val name: String,
    val languageId: String,
    val region: String = "",
    val isDefault: Boolean = false,
    val isCustom: Boolean = false,
)

@Serializable
data class SeedEntry(
    val id: String,
    val headword: String,
    val roman: String? = null,
    val pos: String = "اسم",
    val gloss: String = "",
    val definition: String? = null,
    val tags: List<String> = emptyList(),
    val note: String? = null,
    val plural: String? = null,
    val needsReview: List<String> = emptyList(),
    @SerialName("dialectForms") val dialectForms: List<SeedDialectForm> = emptyList(),
    val examples: List<SeedExample> = emptyList(),
    val verbForms: SeedVerbForms? = null,
)

@Serializable
data class SeedDialectForm(
    val languageId: String,
    val dialectId: String,
    val form: String,
    val roman: String? = null,
    val status: String = "reported",
    val source: String? = null,
    val note: String? = null,
)

@Serializable
data class SeedExample(
    val textDialect: String,
    val textFa: String? = null,
)

@Serializable
data class SeedVerbForms(
    val infinitive: String? = null,
    val imperative2sg: String? = null,
    val imperative2pl: String? = null,
    val past: List<String> = emptyList(),
    val negativePast: List<String> = emptyList(),
    val interrogativePast: List<String> = emptyList(),
)

object SeedReader {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun load(context: Context): SeedFile {
        val text = context.assets.open("seed/dohezari-seed.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        return json.decodeFromString(SeedFile.serializer(), text)
    }
}
