package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["dayKey"]),
        Index(value = ["categoryKey"]),
        Index(value = ["dayKey", "categoryKey"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amount: Double,
    val categoryKey: String,
    val note: String = "",
    val dayKey: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
