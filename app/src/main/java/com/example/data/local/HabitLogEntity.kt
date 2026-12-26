package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "dayKey"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dayKey"), Index("habitId")]
)
data class HabitLogEntity(
    val habitId: Long,
    val dayKey: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)
