package com.example.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.local.DayWiseDatabase
import com.example.data.local.PreferencesRepository
import com.example.domain.DateUtils
import com.example.domain.FormatUtils
import com.example.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale

class DayWiseGlanceWidget : GlanceAppWidget() {

    companion object {
        const val ACTION_OPEN_HOME = "com.aistudio.daywise.ACTION_OPEN_HOME"
        const val ACTION_QUICK_ADD_EXPENSE = "com.aistudio.daywise.ACTION_QUICK_ADD_EXPENSE"
        const val EXTRA_OPEN_EXPENSE_SHEET = "extra_open_expense_sheet"

        private val COMPACT_SIZE = DpSize(120.dp, 120.dp)
        private val WIDE_SIZE = DpSize(220.dp, 110.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_SIZE, WIDE_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            loadWidgetSnapshot(context)
        }

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, snapshot = snapshot)
            }
        }
    }

    private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
        val db = DayWiseDatabase.getInstance(context.applicationContext)
        val prefs = PreferencesRepository(context.applicationContext).userPreferences.first()
        val habits = db.habitDao().observeAllHabits().first()
        val logs = db.habitDao().observeAllLogs().first()
        val expenses = db.expenseDao().observeAllExpenses().first()

        val todayKey = DateUtils.todayKey()
        val validHabitIds = habits.mapTo(mutableSetOf()) { it.id }
        val completedToday = logs.count { it.dayKey == todayKey && it.habitId in validHabitIds }
        val totalHabits = habits.size
        val progress = if (totalHabits > 0) (completedToday.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
        val spentToday = expenses.filter { it.dayKey == todayKey }.sumOf { it.amount }

        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (prefs.themeMode) {
            ThemeMode.SYSTEM -> systemNight
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

        val lang = prefs.language.code
        val locale = Locale(lang)
        val localizedConfig = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val localizedContext = context.createConfigurationContext(localizedConfig)

        val statusText = when {
            totalHabits == 0 -> localizedContext.getString(R.string.widget_no_habits)
            completedToday >= totalHabits -> localizedContext.getString(R.string.widget_all_done)
            else -> localizedContext.getString(R.string.widget_done_format, completedToday, totalHabits)
        }
        val spentFormatted = FormatUtils.formatAmount(spentToday, prefs.currency, lang)
        val spentText = localizedContext.getString(R.string.widget_spent_today_format, spentFormatted)
        val titleText = localizedContext.getString(R.string.widget_title)
        val addExpenseText = localizedContext.getString(R.string.widget_add_expense)

        val palette = if (isDark) WidgetPalette.Dark else WidgetPalette.Light

        // Pre-render the progress ring Bitmap once before provideContent (shared across SizeMode buckets)
        val ringBitmap = DayWiseWidgetRenderer.renderProgressRing(
            progress = progress,
            completedCount = completedToday,
            totalCount = totalHabits,
            trackColor = palette.ringTrackArgb,
            progressColor = palette.ringProgressArgb,
            primaryTextColor = palette.primaryTextArgb,
            secondaryTextColor = palette.secondaryTextArgb,
            sizePx = 220
        )

        return WidgetSnapshot(
            titleText = titleText,
            statusText = statusText,
            spentText = spentText,
            addExpenseText = addExpenseText,
            ringBitmap = ringBitmap,
            palette = palette
        )
    }

    @Composable
    private fun WidgetContent(context: Context, snapshot: WidgetSnapshot) {
        val size = LocalSize.current
        val isWide = size.width >= WIDE_SIZE.width

        val openHomeIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_HOME
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val quickExpenseIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_ADD_EXPENSE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EXPENSE_SHEET, true)
        }

        val p = snapshot.palette

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(p.background)
                .clickable(actionStartActivity(openHomeIntent))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isWide) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(snapshot.ringBitmap),
                        contentDescription = snapshot.statusText,
                        modifier = GlanceModifier.size(88.dp)
                    )

                    Spacer(modifier = GlanceModifier.width(14.dp))

                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DayWise",
                            style = TextStyle(
                                color = ColorProvider(p.accent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = snapshot.titleText,
                            style = TextStyle(
                                color = ColorProvider(p.primaryText),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "${snapshot.statusText} • ${snapshot.spentText}",
                            style = TextStyle(
                                color = ColorProvider(p.secondaryText),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(14.dp)
                                .background(p.accent)
                                .clickable(actionStartActivity(quickExpenseIntent))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = snapshot.addExpenseText,
                                style = TextStyle(
                                    color = ColorProvider(p.onAccent),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(snapshot.ringBitmap),
                        contentDescription = snapshot.statusText,
                        modifier = GlanceModifier.size(74.dp)
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(12.dp)
                            .background(p.accent)
                            .clickable(actionStartActivity(quickExpenseIntent))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snapshot.addExpenseText,
                            style = TextStyle(
                                color = ColorProvider(p.onAccent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class WidgetSnapshot(
    val titleText: String,
    val statusText: String,
    val spentText: String,
    val addExpenseText: String,
    val ringBitmap: Bitmap,
    val palette: WidgetPalette
)

private data class WidgetPalette(
    val background: Color,
    val accent: Color,
    val onAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val ringTrackArgb: Int,
    val ringProgressArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int
) {
    companion object {
        val Light = WidgetPalette(
            background = Color(0xFFFFFFFF),
            accent = Color(0xFF0F766E),
            onAccent = Color(0xFFFFFFFF),
            primaryText = Color(0xFF10201E),
            secondaryText = Color(0xFF4B635F),
            ringTrackArgb = 0xFFE0ECE9.toInt(),
            ringProgressArgb = 0xFF0F766E.toInt(),
            primaryTextArgb = 0xFF10201E.toInt(),
            secondaryTextArgb = 0xFF4B635F.toInt()
        )
        val Dark = WidgetPalette(
            background = Color(0xFF121C1C),
            accent = Color(0xFF2DD4BF),
            onAccent = Color(0xFF042F2E),
            primaryText = Color(0xFFE6F0EE),
            secondaryText = Color(0xFF93ABA7),
            ringTrackArgb = 0xFF233838.toInt(),
            ringProgressArgb = 0xFF2DD4BF.toInt(),
            primaryTextArgb = 0xFFE6F0EE.toInt(),
            secondaryTextArgb = 0xFF93ABA7.toInt()
        )
    }
}
