package ir.gilan.giltap.data

import android.content.Context
import ir.gilan.giltap.data.local.DialectEntity
import ir.gilan.giltap.data.local.DialectFormEntity
import ir.gilan.giltap.data.local.DictionaryDao
import ir.gilan.giltap.data.local.EntryEntity
import ir.gilan.giltap.data.local.EntryRevisionEntity
import ir.gilan.giltap.data.local.EntryWithDetails
import ir.gilan.giltap.data.local.LanguageEntity
import ir.gilan.giltap.data.revision.EntrySnapshot
import ir.gilan.giltap.data.revision.FormSnapshot
import ir.gilan.giltap.data.seed.SeedImporter
import ir.gilan.giltap.util.PersianText
import kotlinx.coroutines.flow.Flow

class DictionaryRepository(
    private val context: Context,
    private val dao: DictionaryDao,
) {
    val entries: Flow<List<EntryWithDetails>> = dao.observeEntries()
    val languages: Flow<List<LanguageEntity>> = dao.observeLanguages()
    val dialects: Flow<List<DialectEntity>> = dao.observeDialects()

    fun entry(id: String): Flow<EntryWithDetails?> = dao.observeEntry(id)

    fun revisions(id: String): Flow<List<EntryRevisionEntity>> = dao.observeRevisions(id)

    suspend fun addDialect(dialect: DialectEntity) = dao.insertDialects(listOf(dialect))

    suspend fun ensureSeed(): Int = SeedImporter(context, dao).importIfEmpty()

    /**
     * Saves the editable core and appends a revision. Returns the new version,
     * or null when nothing changed.
     */
    suspend fun saveEntry(entry: EntryWithDetails, draft: EntryDraft): Int? {
        val summary = describeChanges(entry, draft)
        if (summary == null) return null
        return writeRevision(entry, draft, action = "edit", summary = summary)
    }

    suspend fun restore(entry: EntryWithDetails, revision: EntryRevisionEntity): Int? {
        val snapshot = EntrySnapshot.parse(revision.snapshot) ?: return null
        val draft = EntryDraft(
            headword = snapshot.headword,
            roman = snapshot.roman,
            pos = snapshot.pos,
            glossFa = snapshot.glossFa,
            glossEn = snapshot.glossEn,
            definitionFa = snapshot.definitionFa,
            note = snapshot.note,
            plural = snapshot.plural,
            english = snapshot.english,
            tags = snapshot.tags,
        )
        // Equivalents keep their row ids; match them by language/dialect/form.
        val restoredForms = entry.dialectForms.map { current ->
            val match = snapshot.forms.firstOrNull {
                it.languageId == current.languageId &&
                    it.dialectId == current.dialectId &&
                    it.form == current.form
            }
            if (match == null) current else current.copy(status = match.status)
        }
        return writeRevision(
            entry = entry,
            draft = draft,
            action = "restore",
            summary = "بازگردانی نسخهٔ ${PersianText.toPersianDigits(revision.version.toString())}",
            forms = restoredForms,
        )
    }

    /**
     * Approve or reject a reported equivalent. Rejected rows stay in the
     * database but are filtered out of the UI for this entry.
     */
    suspend fun setFormStatus(
        entry: EntryWithDetails,
        formId: Long,
        status: String,
    ): Int? {
        val form = entry.dialectForms.firstOrNull { it.id == formId } ?: return null
        if (form.status == status) return null
        val now = System.currentTimeMillis()
        val nextVersion = entry.entry.version + 1
        val updatedForms = entry.dialectForms.map {
            if (it.id == formId) it.copy(status = status) else it
        }
        val snapshot = snapshotOf(
            entry = entry.entry.copy(version = nextVersion, updatedAt = now),
            forms = updatedForms,
            glossFa = entry.senses.firstOrNull()?.glossFa.orEmpty(),
            glossEn = entry.senses.firstOrNull()?.glossEn,
            definitionFa = entry.senses.firstOrNull()?.definitionFa,
        )
        val verb = if (status == "confirmed") "تأیید" else "رد"
        val revision = EntryRevisionEntity(
            entryId = entry.entry.id,
            version = nextVersion,
            action = "suggestion",
            summary = "$verb معادل «${form.form}»",
            snapshot = snapshot.toJson(),
            createdAt = now,
        )
        dao.saveFormStatusWithRevision(
            entryId = entry.entry.id,
            formId = formId,
            status = status,
            nextVersion = nextVersion,
            now = now,
            revision = revision,
        )
        return nextVersion
    }

    private suspend fun writeRevision(
        entry: EntryWithDetails,
        draft: EntryDraft,
        action: String,
        summary: String,
        forms: List<DialectFormEntity> = entry.dialectForms,
    ): Int {
        val now = System.currentTimeMillis()
        val headword = draft.headword.trim()
        val glossFa = draft.glossFa.trim()
        val glossEn = draft.glossEn?.trim()?.ifBlank { null }
        val definition = draft.definitionFa?.trim()?.ifBlank { null }
        val updated = entry.entry.copy(
            headword = headword,
            normalized = PersianText.normalize(headword),
            roman = draft.roman?.trim()?.ifBlank { null },
            pos = draft.pos.trim().ifBlank { "اسم" },
            plural = draft.plural?.trim()?.ifBlank { null },
            definition = definition,
            note = draft.note?.trim()?.ifBlank { null },
            english = draft.english.joinToString("|").ifBlank { null },
            tags = draft.tags.joinToString("|"),
            version = entry.entry.version + 1,
            updatedAt = now,
            status = entry.entry.status,
            romanStatus = entry.entry.romanStatus,
        )
        val snapshot = snapshotOf(
            entry = updated,
            forms = forms,
            glossFa = glossFa,
            glossEn = glossEn,
            definitionFa = definition,
        )
        val revision = EntryRevisionEntity(
            entryId = updated.id,
            version = updated.version,
            action = action,
            summary = summary,
            snapshot = snapshot.toJson(),
            createdAt = now,
        )
        dao.saveEntryWithRevision(
            entry = updated,
            glossFa = glossFa,
            definitionFa = definition,
            glossEn = glossEn,
            revision = revision,
            forms = forms,
        )
        return updated.version
    }

    private fun snapshotOf(
        entry: EntryEntity,
        forms: List<DialectFormEntity>,
        glossFa: String,
        glossEn: String?,
        definitionFa: String?,
    ): EntrySnapshot = EntrySnapshot(
        headword = entry.headword,
        roman = entry.roman,
        pos = entry.pos,
        glossFa = glossFa,
        glossEn = glossEn,
        definitionFa = definitionFa,
        note = entry.note,
        plural = entry.plural,
        english = entry.englishList(),
        tags = entry.tagList(),
        forms = forms.map { it.toSnapshot() },
    )

    private fun DialectFormEntity.toSnapshot() = FormSnapshot(
        languageId = languageId,
        dialectId = dialectId,
        form = form,
        roman = roman,
        status = status,
        source = source,
        note = note,
    )

    /** Human-readable change list, or null when the draft is identical. */
    private fun describeChanges(entry: EntryWithDetails, draft: EntryDraft): String? {
        val sense = entry.senses.firstOrNull()
        val changed = buildList {
            if (entry.entry.headword.trim() != draft.headword.trim()) add("سرشناسه")
            if ((entry.entry.roman.orEmpty().trim()) != (draft.roman.orEmpty().trim())) add("آوانگاری")
            if (entry.entry.pos != draft.pos) add("مقوله")
            if (sense?.glossFa.orEmpty().trim() != draft.glossFa.trim()) add("معنی")
            if ((sense?.glossEn.orEmpty().trim()) != (draft.glossEn.orEmpty().trim())) add("معادل انگلیسی")
            if ((sense?.definitionFa.orEmpty().trim()) != (draft.definitionFa.orEmpty().trim())) add("تعریف")
            if ((entry.entry.note.orEmpty().trim()) != (draft.note.orEmpty().trim())) add("نکته")
            if ((entry.entry.plural.orEmpty().trim()) != (draft.plural.orEmpty().trim())) add("جمع")
            if (entry.entry.englishList() != draft.english.filter { it.isNotBlank() }) add("واژه‌های انگلیسی")
            if (entry.tags != draft.tags.filter { it.isNotBlank() }) add("برچسب‌ها")
        }
        return if (changed.isEmpty()) null else "ویرایش: " + changed.joinToString("، ")
    }
}
