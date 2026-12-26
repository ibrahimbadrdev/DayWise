package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String = "",
    val iconName: String = "CHECK",
    val targetDaysPerWeek: Int = 7,
    val createdAtDayKey: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
