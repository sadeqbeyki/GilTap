package ir.gilan.giltap.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LanguageEntity::class,
        DialectEntity::class,
        EntryEntity::class,
        SenseEntity::class,
        ExampleEntity::class,
        DialectFormEntity::class,
        VerbFormEntity::class,
        EntryRevisionEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dictionaryDao(): DictionaryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * v2 adds version history plus the English columns that the later
         * "English equivalents" phase fills in.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN english TEXT")
                db.execSQL("ALTER TABLE senses ADD COLUMN glossEn TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `entry_revisions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entryId` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `action` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `snapshot` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`entryId`) REFERENCES `entries`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_entry_revisions_entryId` " +
                        "ON `entry_revisions` (`entryId`)"
                )
            }
        }

        /** v3 stores the on-device pronunciation recording for each entry. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN audioPath TEXT")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "giltap.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
