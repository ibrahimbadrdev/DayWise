package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DayCompletionCountRow(
    val dayKey: String,
    val completedCount: Int
)

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAtMillis ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query(
        "SELECT * FROM habit_logs " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey " +
            "ORDER BY dayKey ASC"
    )
    fun observeLogsInRange(startDayKey: String, endDayKey: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dayKey ASC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query(
        "SELECT dayKey, COUNT(*) AS completedCount FROM habit_logs " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey " +
            "GROUP BY dayKey"
    )
    fun observeCompletionCountsByDay(
        startDayKey: String,
        endDayKey: String
    ): Flow<List<DayCompletionCountRow>>

    @Query(
        "SELECT COUNT(*) FROM habit_logs " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey"
    )
    fun observeCompletionCountInRange(
        startDayKey: String,
        endDayKey: String
    ): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId AND dayKey = :dayKey")
    suspend fun countLog(habitId: Long, dayKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dayKey = :dayKey")
    suspend fun deleteLog(habitId: Long, dayKey: String)

    @Query("DELETE FROM habit_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()
}
