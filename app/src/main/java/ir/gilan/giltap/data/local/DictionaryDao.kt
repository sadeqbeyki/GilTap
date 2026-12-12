package ir.gilan.giltap.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DictionaryDao {

    @Transaction
    @Query("SELECT * FROM entries ORDER BY normalized ASC")
    fun observeEntries(): Flow<List<EntryWithDetails>>

    @Transaction
    @Query("SELECT * FROM entries WHERE id = :id")
    fun observeEntry(id: String): Flow<EntryWithDetails?>

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun countEntries(): Int

    @Query("SELECT * FROM languages ORDER BY isBase DESC, id ASC")
    fun observeLanguages(): Flow<List<LanguageEntity>>

    @Query("SELECT * FROM dialects ORDER BY sortOrder ASC, name ASC")
    fun observeDialects(): Flow<List<DialectEntity>>

    @Query("SELECT COUNT(*) FROM languages")
    suspend fun countLanguages(): Int

    // ---- editing & history ----

    @Query("SELECT * FROM entry_revisions WHERE entryId = :entryId ORDER BY version DESC, id DESC")
    fun observeRevisions(entryId: String): Flow<List<EntryRevisionEntity>>

    @Update
    suspend fun updateEntry(entry: EntryEntity)

    @Query(
        "UPDATE senses SET glossFa = :glossFa, definitionFa = :definitionFa, glossEn = :glossEn " +
            "WHERE entryId = :entryId AND sortOrder = 0"
    )
    suspend fun updateFirstSense(
        entryId: String,
        glossFa: String,
        definitionFa: String?,
        glossEn: String?,
    )

    @Query("UPDATE dialect_forms SET status = :status WHERE id = :id")
    suspend fun updateFormStatus(id: Long, status: String)

    @Query("UPDATE entries SET version = :version, updatedAt = :now WHERE id = :id")
    suspend fun bumpVersion(id: String, version: Int, now: Long)

    @Insert
    suspend fun insertRevision(revision: EntryRevisionEntity): Long

    @Transaction
    suspend fun insertNewEntry(
        entry: EntryEntity,
        sense: SenseEntity,
        revision: EntryRevisionEntity,
    ) {
        insertEntries(listOf(entry))
        insertSenses(listOf(sense))
        insertRevision(revision)
    }

    @Transaction
    suspend fun saveEntryWithRevision(
        entry: EntryEntity,
        glossFa: String,
        definitionFa: String?,
        glossEn: String?,
        revision: EntryRevisionEntity,
        forms: List<DialectFormEntity> = emptyList(),
    ) {
        updateEntry(entry)
        updateFirstSense(entry.id, glossFa, definitionFa, glossEn)
        forms.forEach { updateFormStatus(it.id, it.status) }
        insertRevision(revision)
    }

    @Transaction
    suspend fun saveFormStatusWithRevision(
        entryId: String,
        formId: Long,
        status: String,
        nextVersion: Int,
        now: Long,
        revision: EntryRevisionEntity,
    ) {
        updateFormStatus(formId, status)
        bumpVersion(entryId, nextVersion, now)
        insertRevision(revision)
    }

    // ---- seed writes ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLanguages(items: List<LanguageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDialects(items: List<DialectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(items: List<EntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSenses(items: List<SenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamples(items: List<ExampleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDialectForms(items: List<DialectFormEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerbForms(items: List<VerbFormEntity>)

    @Insert
    suspend fun insertRevisions(items: List<EntryRevisionEntity>)

    @Transaction
    suspend fun insertSeed(
        languages: List<LanguageEntity>,
        dialects: List<DialectEntity>,
        entries: List<EntryEntity>,
        senses: List<SenseEntity>,
        examples: List<ExampleEntity>,
        forms: List<DialectFormEntity>,
        verbs: List<VerbFormEntity>,
        revisions: List<EntryRevisionEntity> = emptyList(),
    ) {
        insertLanguages(languages)
        insertDialects(dialects)
        insertEntries(entries)
        insertSenses(senses)
        insertExamples(examples)
        insertDialectForms(forms)
        insertVerbForms(verbs)
        if (revisions.isNotEmpty()) insertRevisions(revisions)
    }
}
