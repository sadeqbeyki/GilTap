package ir.gilan.giltap.data.seed

import android.content.Context
import ir.gilan.giltap.data.local.DialectEntity
import ir.gilan.giltap.data.local.DialectFormEntity
import ir.gilan.giltap.data.local.DictionaryDao
import ir.gilan.giltap.data.local.EntryEntity
import ir.gilan.giltap.data.local.EntryRevisionEntity
import ir.gilan.giltap.data.local.ExampleEntity
import ir.gilan.giltap.data.local.LanguageEntity
import ir.gilan.giltap.data.local.SenseEntity
import ir.gilan.giltap.data.local.VerbFormEntity
import ir.gilan.giltap.data.revision.EntrySnapshot
import ir.gilan.giltap.data.revision.ExampleSnapshot
import ir.gilan.giltap.data.revision.FormSnapshot
import ir.gilan.giltap.util.PersianText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Loads `assets/seed/dohezari-seed.json` once, on first launch.
 * Every row is a draft — the seed never marks anything verified.
 */
class SeedImporter(
    private val context: Context,
    private val dao: DictionaryDao,
) {

    private val json = Json

    suspend fun importIfEmpty(): Int {
        val existing = dao.countEntries()
        if (existing > 0) return existing

        val seed = SeedReader.load(context)
        val now = System.currentTimeMillis()

        val languages = seed.languages.map {
            LanguageEntity(
                id = it.id,
                name = it.name,
                code = it.code,
                isBase = it.isBase,
            )
        }

        val dialects = seed.dialects.mapIndexed { index, d ->
            DialectEntity(
                id = d.id,
                languageId = d.languageId,
                name = d.name,
                region = d.region,
                isDefault = d.isDefault,
                isCustom = d.isCustom,
                sortOrder = index,
            )
        }
        val dialectRegions = dialects.associate { it.id to it.region }

        val entries = mutableListOf<EntryEntity>()
        val senses = mutableListOf<SenseEntity>()
        val examples = mutableListOf<ExampleEntity>()
        val forms = mutableListOf<DialectFormEntity>()
        val verbs = mutableListOf<VerbFormEntity>()
        val revisions = mutableListOf<EntryRevisionEntity>()

        seed.entries.forEach { e ->
            entries += EntryEntity(
                id = e.id,
                headword = e.headword,
                normalized = PersianText.normalize(e.headword),
                roman = e.roman,
                romanStatus = "approximate",
                pos = e.pos,
                languageId = "gilaki",
                dialectId = "dohezari",
                region = dialectRegions["dohezari"] ?: "دوهزار",
                plural = e.plural,
                definition = e.definition,
                note = e.note,
                audioPath = null,
                english = null,
                tags = e.tags.joinToString("|"),
                needsReview = e.needsReview.joinToString("|"),
                status = "draft",
                version = 1,
                createdAt = now,
                updatedAt = now,
            )

            senses += SenseEntity(
                entryId = e.id,
                glossFa = e.gloss,
                definitionFa = e.definition,
                glossEn = null,
                sortOrder = 0,
            )

            e.examples.forEachIndexed { index, ex ->
                examples += ExampleEntity(
                    entryId = e.id,
                    textDialect = ex.textDialect,
                    textFa = ex.textFa,
                    sortOrder = index,
                )
            }

            e.dialectForms.forEach { f ->
                forms += DialectFormEntity(
                    entryId = e.id,
                    languageId = f.languageId,
                    dialectId = f.dialectId,
                    form = f.form,
                    roman = f.roman,
                    status = f.status,
                    source = f.source,
                    note = f.note,
                )
            }

            e.verbForms?.let { v ->
                verbs += VerbFormEntity(
                    entryId = e.id,
                    infinitive = v.infinitive,
                    imperative2sg = v.imperative2sg,
                    imperative2pl = v.imperative2pl,
                    past = v.past.takeIf { it.isNotEmpty() }?.let { json.encodeToString(it) },
                    negativePast = v.negativePast.takeIf { it.isNotEmpty() }?.let { json.encodeToString(it) },
                    interrogativePast = v.interrogativePast.takeIf { it.isNotEmpty() }?.let { json.encodeToString(it) },
                )
            }

            revisions += EntryRevisionEntity(
                entryId = e.id,
                version = 1,
                action = "create",
                summary = "ایجاد واژه",
                snapshot = EntrySnapshot(
                    headword = e.headword,
                    roman = e.roman,
                    pos = e.pos,
                    glossFa = e.gloss,
                    definitionFa = e.definition,
                    note = e.note,
                    plural = e.plural,
                    tags = e.tags,
                    forms = e.dialectForms.map {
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
                    examples = e.examples.map {
                        ExampleSnapshot(textDialect = it.textDialect, textFa = it.textFa)
                    },
                ).toJson(),
                createdAt = now,
            )
        }

        dao.insertSeed(
            languages = languages,
            dialects = dialects,
            entries = entries,
            senses = senses,
            examples = examples,
            forms = forms,
            verbs = verbs,
            revisions = revisions,
        )
        return entries.size
    }
}
