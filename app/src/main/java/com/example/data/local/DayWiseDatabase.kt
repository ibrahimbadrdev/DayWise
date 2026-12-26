package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class, ExpenseEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DayWiseDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: DayWiseDatabase? = null

        fun getInstance(context: Context): DayWiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayWiseDatabase::class.java,
                    "daywise_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
