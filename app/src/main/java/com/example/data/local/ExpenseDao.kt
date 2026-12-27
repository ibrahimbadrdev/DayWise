package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DayTotalRow(
    val dayKey: String,
    val totalAmount: Double
)

data class CategoryTotalRow(
    val categoryKey: String,
    val totalAmount: Double
)

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dayKey DESC, timestampMillis DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey " +
            "ORDER BY dayKey DESC, timestampMillis DESC"
    )
    fun observeExpensesInRange(startDayKey: String, endDayKey: String): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT COALESCE(SUM(amount), 0.0) FROM expenses " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey"
    )
    fun observeTotalInRange(startDayKey: String, endDayKey: String): Flow<Double>

    @Query(
        "SELECT dayKey, SUM(amount) AS totalAmount FROM expenses " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey " +
            "GROUP BY dayKey " +
            "ORDER BY dayKey DESC"
    )
    fun observeDailyTotalsInRange(
        startDayKey: String,
        endDayKey: String
    ): Flow<List<DayTotalRow>>

    @Query(
        "SELECT categoryKey, SUM(amount) AS totalAmount FROM expenses " +
            "WHERE dayKey BETWEEN :startDayKey AND :endDayKey " +
            "GROUP BY categoryKey " +
            "ORDER BY totalAmount DESC"
    )
    fun observeCategoryTotalsInRange(
        startDayKey: String,
        endDayKey: String
    ): Flow<List<CategoryTotalRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()
}
