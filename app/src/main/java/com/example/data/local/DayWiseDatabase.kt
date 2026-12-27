package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class, ExpenseEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DayWiseDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: DayWiseDatabase? = null

        /**
         * Non-destructive migration adding covering indexes for date-range & category GROUP BY queries.
         * Preserves all existing saved habits, habit logs, and expenses.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expenses_categoryKey` ON `expenses` (`categoryKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_expenses_dayKey_categoryKey` ON `expenses` (`dayKey`, `categoryKey`)"
                )
            }
        }

        fun getInstance(context: Context): DayWiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayWiseDatabase::class.java,
                    "daywise_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
