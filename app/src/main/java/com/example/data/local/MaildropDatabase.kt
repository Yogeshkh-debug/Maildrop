package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TempAccountEntity::class,
        EmailMessageEntity::class,
        GmailAliasEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MaildropDatabase : RoomDatabase() {
    abstract fun tempAccountDao(): TempAccountDao
    abstract fun emailMessageDao(): EmailMessageDao
    abstract fun gmailAliasDao(): GmailAliasDao

    companion object {
        @Volatile
        private var INSTANCE: MaildropDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE temp_accounts ADD COLUMN isSaved INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE temp_accounts ADD COLUMN savedAt INTEGER")
            }
        }

        fun getInstance(context: Context): MaildropDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaildropDatabase::class.java,
                    "maildrop_cache.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
