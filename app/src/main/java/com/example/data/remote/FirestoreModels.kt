package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class HabitDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String = "",
    val iconName: String = "CHECK",
    val targetDaysPerWeek: Int = 7,
    val createdAtDayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitLogDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val categoryKey: String = "OTHER",
    val note: String = "",
    val dayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferencesDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = "system",
    val currencyCode: String = "EGP",
    val languageCode: String = "en",
    val monthlyBudget: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
