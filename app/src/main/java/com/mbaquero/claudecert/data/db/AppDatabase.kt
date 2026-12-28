package com.mbaquero.claudecert.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v2: multiple-response questions (sets of correct and selected options). */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE question ADD COLUMN correctIndices TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE practice_response ADD COLUMN selectedIndices TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE practice_response ADD COLUMN correctIndices TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE exam_response ADD COLUMN correctDisplayIndices TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE exam_response ADD COLUMN selectedDisplayIndices TEXT NOT NULL DEFAULT ''")
    }
}

@Database(
    entities = [
        ImportedDocumentEntity::class, TopicEntity::class, TheoryBlockEntity::class, QuestionEntity::class,
        AnswerOptionEntity::class, PracticeSessionEntity::class, PracticeResponseEntity::class,
        ExamAttemptEntity::class, ExamResponseEntity::class, QuestionStatEntity::class,
        BookmarkEntity::class, ReadingProgressEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun practiceDao(): PracticeDao
    abstract fun examDao(): ExamDao
    abstract fun statsDao(): StatsDao
    abstract fun userDao(): UserDao

    companion object {
        const val VERSION = 2
        const val NAME = "claude_cert.db"

        /**
         * Explicit migrations only: user history must never be dropped by a destructive fallback.
         * Add new migrations here when the schema version increases.
         */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
