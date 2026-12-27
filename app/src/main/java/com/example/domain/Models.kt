package com.example.domain

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalPhone
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class ThemeMode(val key: String, @StringRes val labelRes: Int) {
    SYSTEM("system", R.string.settings_theme_system),
    LIGHT("light", R.string.settings_theme_light),
    DARK("dark", R.string.settings_theme_dark);

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.find { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, @StringRes val labelRes: Int) {
    ENGLISH("en", R.string.settings_language_en),
    ARABIC("ar", R.string.settings_language_ar);

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.find { it.code == code } ?: ENGLISH
    }
}

enum class CurrencyOption(
    val code: String,
    val symbolEn: String,
    val symbolAr: String,
    @StringRes val labelRes: Int
) {
    EGP("EGP", "EGP", "ج.م", R.string.currency_egp),
    USD("USD", "$", "$", R.string.currency_usd),
    EUR("EUR", "€", "€", R.string.currency_eur),
    GBP("GBP", "£", "£", R.string.currency_gbp),
    SAR("SAR", "SAR", "ر.س", R.string.currency_sar),
    AED("AED", "AED", "د.إ", R.string.currency_aed),
    KWD("KWD", "KWD", "د.ك", R.string.currency_kwd);

    companion object {
        fun fromCode(code: String?): CurrencyOption = entries.find { it.code == code } ?: EGP
    }
}

enum class ExpenseCategory(
    val key: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    FOOD("FOOD", R.string.cat_food, Icons.Outlined.Restaurant),
    TRANSPORT("TRANSPORT", R.string.cat_transport, Icons.Outlined.DirectionsBus),
    SHOPPING("SHOPPING", R.string.cat_shopping, Icons.Outlined.ShoppingBag),
    BILLS("BILLS", R.string.cat_bills, Icons.AutoMirrored.Outlined.ReceiptLong),
    HEALTH("HEALTH", R.string.cat_health, Icons.Outlined.LocalHospital),
    ENTERTAINMENT("ENTERTAINMENT", R.string.cat_entertainment, Icons.Outlined.Movie),
    EDUCATION("EDUCATION", R.string.cat_education, Icons.Outlined.School),
    OTHER("OTHER", R.string.cat_other, Icons.Outlined.Category);

    companion object {
        fun fromKey(key: String?): ExpenseCategory = entries.find { it.key == key } ?: OTHER
    }
}

enum class HabitIcon(val key: String, val icon: ImageVector) {
    CHECK("CHECK", Icons.Outlined.CheckCircle),
    WATER("WATER", Icons.Outlined.WaterDrop),
    RUN("RUN", Icons.AutoMirrored.Outlined.DirectionsRun),
    FITNESS("FITNESS", Icons.Outlined.FitnessCenter),
    BOOK("BOOK", Icons.AutoMirrored.Outlined.MenuBook),
    JOURNAL("JOURNAL", Icons.Outlined.EditNote),
    MEDITATE("MEDITATE", Icons.Outlined.SelfImprovement),
    SLEEP("SLEEP", Icons.Outlined.Bedtime),
    SUN("SUN", Icons.Outlined.WbSunny),
    SAVINGS("SAVINGS", Icons.Outlined.Savings),
    SPA("SPA", Icons.Outlined.Spa),
    STUDY("STUDY", Icons.Outlined.AutoStories),
    MUSIC("MUSIC", Icons.Outlined.MusicNote),
    CALL("CALL", Icons.Outlined.LocalPhone);

    companion object {
        fun fromKey(key: String?): HabitIcon = entries.find { it.key == key } ?: CHECK
    }
}

enum class StatsPeriod(val days: Int, @StringRes val labelRes: Int) {
    WEEK(7, R.string.stats_period_7),
    MONTH(30, R.string.stats_period_30)
}

@Immutable
data class Habit(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String = "",
    val iconName: String = "CHECK",
    val targetDaysPerWeek: Int = 7,
    val createdAtDayKey: String = "",
    val createdAtMillis: Long = 0L
)

@Immutable
data class HabitLog(
    val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dayKey: String = "",
    val createdAtMillis: Long = 0L
)

@Immutable
data class Expense(
    val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val categoryKey: String = "OTHER",
    val note: String = "",
    val dayKey: String = "",
    val timestampMillis: Long = 0L
)

@Immutable
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currency: CurrencyOption = CurrencyOption.EGP,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val monthlyBudget: Double = 0.0
)

@Immutable
data class HabitWithStats(
    val habit: Habit,
    val isCompletedOnSelectedDay: Boolean,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedDaysSet: Set<String>
)

@Immutable
data class DayExpenseGroup(
    val dayKey: String,
    val totalAmount: Double,
    val expenses: List<Expense>
)

@Immutable
data class CategoryTotal(
    val category: ExpenseCategory,
    val amount: Double,
    val percentage: Float
)

@Immutable
data class DayCompletionPoint(
    val dayKey: String,
    val label: String,
    val ratio: Float,
    val completedCount: Int,
    val totalCount: Int
)

@Immutable
data class CalendarDayCell(
    val dayKey: String,
    val dayNumber: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val completionRatio: Float,
    val completedCount: Int,
    val totalHabits: Int
)
