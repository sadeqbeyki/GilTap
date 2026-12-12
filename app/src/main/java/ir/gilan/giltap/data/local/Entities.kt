package ir.gilan.giltap.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "languages")
data class LanguageEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val isBase: Boolean,
)

@Entity(
    tableName = "dialects",
    foreignKeys = [
        ForeignKey(
            entity = LanguageEntity::class,
            parentColumns = ["id"],
            childColumns = ["languageId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("languageId")],
)
data class DialectEntity(
    @PrimaryKey val id: String,
    val languageId: String,
    val name: String,
    val region: String,
    val isDefault: Boolean,
    val isCustom: Boolean,
    val sortOrder: Int,
)

@Entity(
    tableName = "entries",
    indices = [Index("languageId"), Index("dialectId"), Index("normalized")],
)
data class EntryEntity(
    @PrimaryKey val id: String,
    val headword: String,
    val normalized: String,
    val roman: String?,
    val romanStatus: String,
    val pos: String,
    val languageId: String,
    val dialectId: String,
    val region: String?,
    val plural: String?,
    val definition: String?,
    val note: String?,
    /** Relative path under filesDir, e.g. audio/usr-123/pronunciation.m4a */
    val audioPath: String?,
    /** Optional English equivalents, "|"-joined. Filled in a later phase. */
    val english: String?,
    /** "|"-joined tags. */
    val tags: String,
    /** "|"-joined checklist items. */
    val needsReview: String,
    val status: String,
    val version: Int,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun tagList(): List<String> = tags.split('|').filter { it.isNotBlank() }
    fun reviewList(): List<String> = needsReview.split('|').filter { it.isNotBlank() }
    fun englishList(): List<String> = english.orEmpty().split('|').filter { it.isNotBlank() }
}

@Entity(
    tableName = "senses",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("entryId")],
)
data class SenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String,
    val glossFa: String,
    val definitionFa: String?,
    /** English gloss, optional until the English phase lands. */
    val glossEn: String?,
    val sortOrder: Int,
)

@Entity(
    tableName = "examples",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("entryId")],
)
data class ExampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String,
    val textDialect: String,
    val textFa: String?,
    val sortOrder: Int,
)

@Entity(
    tableName = "dialect_forms",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("entryId")],
)
data class DialectFormEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String,
    val languageId: String,
    val dialectId: String,
    val form: String,
    val roman: String?,
    val status: String,
    val source: String?,
    val note: String?,
)

@Entity(
    tableName = "verb_forms",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class VerbFormEntity(
    @PrimaryKey val entryId: String,
    val infinitive: String?,
    val imperative2sg: String?,
    val imperative2pl: String?,
    /** JSON arrays of the six persons. */
    val past: String?,
    val negativePast: String?,
    val interrogativePast: String?,
)

data class EntryWithDetails(
    @Embedded val entry: EntryEntity,
    @Relation(parentColumn = "id", entityColumn = "entryId")
    val senses: List<SenseEntity>,
    @Relation(parentColumn = "id", entityColumn = "entryId")
    val examples: List<ExampleEntity>,
    @Relation(parentColumn = "id", entityColumn = "entryId")
    val dialectForms: List<DialectFormEntity>,
    @Relation(parentColumn = "id", entityColumn = "entryId")
    val verbForm: VerbFormEntity?,
) {
    val tags: List<String> get() = entry.tagList()
    val needsReview: List<String> get() = entry.reviewList()
}

/**
 * One immutable snapshot per save. `snapshot` is JSON produced by
 * [ir.gilan.giltap.data.revision.EntrySnapshot].
 */
@Entity(
    tableName = "entry_revisions",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("entryId")],
)
data class EntryRevisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: String,
    val version: Int,
    /** create | edit | restore | suggestion */
    val action: String,
    val summary: String,
    val snapshot: String,
    val createdAt: Long,
)
